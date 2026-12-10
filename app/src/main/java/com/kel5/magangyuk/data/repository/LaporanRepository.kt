package com.kel5.magangyuk.data.repository

import androidx.room.withTransaction
import com.kel5.magangyuk.data.local.AppDatabase
import com.kel5.magangyuk.data.local.dao.LaporanKonteks
import com.kel5.magangyuk.data.local.entity.LaporanEntity
import com.kel5.magangyuk.data.local.entity.StatusReview
import com.kel5.magangyuk.data.local.entity.TipeNotifikasi
import com.kel5.magangyuk.util.FileStorage
import com.kel5.magangyuk.util.FileTerpilih
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate

// Dua sumber data digabung jadi satu: laporan (null = belum diunggah) + konteks magang
data class DataLaporan(val laporan: LaporanEntity?, val konteks: LaporanKonteks?)

data class InputLaporan(val judul: String, val file: FileTerpilih?, val catatan: String)

sealed class HasilUnggahLaporan {
    object Sukses : HasilUnggahLaporan()
    data class GagalField(val errors: Map<String, String>) : HasilUnggahLaporan()
    data class Gagal(val pesan: String) : HasilUnggahLaporan()
}

class LaporanRepository(
    private val db: AppDatabase,
    private val notifikasiRepository: NotifikasiRepository,
    private val fileStorage: FileStorage
) {
    private val laporanDao = db.laporanDao()

    // combine: kalau salah satu sumber berubah, hasil gabungan dikirim ulang
    fun observe(magangId: Long): Flow<DataLaporan> =
        combine(
            laporanDao.observeByMagang(magangId),
            laporanDao.observeKonteks(magangId)
        ) { laporan, konteks -> DataLaporan(laporan, konteks) }

    // Unggah pertama dan unggah ulang memakai fungsi yang sama
    suspend fun unggah(magangId: Long, input: InputLaporan): HasilUnggahLaporan {
        // Validasi field dulu (murah, tanpa transaksi)
        val errors = validasiFormLaporan(input.judul, input.file)
        if (errors.isNotEmpty()) return HasilUnggahLaporan.GagalField(errors)

        // Dicatat supaya salinan baru bisa dihapus kalau gagal,
        // dan file lama bisa dihapus kalau berhasil
        var salinan: String? = null
        var fileLama: String? = null

        return try {
            val hasil: HasilUnggahLaporan = db.withTransaction {
                // ---- Validasi ulang aturan bisnis, dibaca ulang dari database ----
                val konteks = laporanDao.getKonteks(magangId)
                    ?: return@withTransaction HasilUnggahLaporan.Gagal("Data magang tidak ditemukan")
                val lama = laporanDao.getByMagang(magangId)

                val pelanggaran = when {
                    !dalamBatasUnggahLaporan(
                        LocalDate.parse(konteks.tglMulai),
                        LocalDate.parse(konteks.tglSelesai),
                        LocalDate.now()
                    ) -> "Di luar batas waktu unggah laporan"
                    lama != null && !lama.perluRevisi(konteks.wajibLaporanMitra) ->
                        "Laporan hanya bisa diunggah ulang saat diminta revisi"
                    else -> null
                }
                if (pelanggaran != null) {
                    return@withTransaction HasilUnggahLaporan.Gagal(pelanggaran)
                }

                // ---- Aman: salin file, simpan, kirim notifikasi ----
                val path = fileStorage.salin(input.file!!, "laporan", "laporan_$magangId")
                    .also { salinan = it }
                fileLama = lama?.filePath

                val baru = LaporanEntity(
                    id = lama?.id ?: 0,            // id lama dipertahankan = update baris yang sama
                    magangId = magangId,
                    judul = input.judul.trim(),
                    filePath = path,
                    catatan = input.catatan.trim().ifBlank { null },
                    tglUnggah = System.currentTimeMillis(),
                    // Unggah (ulang) mengembalikan SEMUA status ke Menunggu
                    statusDosen = StatusReview.MENUNGGU,
                    catatanDosen = null,
                    statusMitra = StatusReview.MENUNGGU,
                    catatanMitra = null
                )
                if (lama == null) laporanDao.insert(baru) else laporanDao.update(baru)

                // Notifikasi LAPORAN_DIUNGGAH: dosen selalu, mitra hanya jika diwajibkan.
                // refId = magangId (data model)
                val aksi = if (lama == null) "mengunggah" else "mengunggah ulang"
                val pesan = "${konteks.namaMahasiswa} $aksi laporan akhir."
                konteks.dosenUserId?.let {
                    notifikasiRepository.kirim(
                        it, TipeNotifikasi.LAPORAN_DIUNGGAH, "Laporan akhir diunggah", pesan, magangId
                    )
                }
                if (konteks.wajibLaporanMitra) {
                    notifikasiRepository.kirim(
                        konteks.mitraUserId, TipeNotifikasi.LAPORAN_DIUNGGAH,
                        "Laporan akhir diunggah", pesan, magangId
                    )
                }
                HasilUnggahLaporan.Sukses
            }

            if (hasil is HasilUnggahLaporan.Sukses) fileLama?.let(fileStorage::hapus)
            else salinan?.let(fileStorage::hapus)
            hasil
        } catch (e: CancellationException) {
            salinan?.let(fileStorage::hapus)
            throw e   // pembatalan coroutine harus diteruskan
        } catch (e: Exception) {
            salinan?.let(fileStorage::hapus)
            HasilUnggahLaporan.Gagal("Gagal mengirim laporan. Coba lagi.")
        }
    }
}