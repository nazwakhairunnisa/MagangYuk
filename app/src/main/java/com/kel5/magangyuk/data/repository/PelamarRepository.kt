package com.kel5.magangyuk.data.repository

import androidx.room.withTransaction
import com.kel5.magangyuk.data.local.AppDatabase
import com.kel5.magangyuk.data.local.entity.StatusLamaran
import com.kel5.magangyuk.data.local.entity.TipeNotifikasi
import com.kel5.magangyuk.data.local.model.PelamarItem
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// Hasil dari tombol Terima / Tolak, dibaca ViewModel untuk menentukan pesan ke layar
sealed class HasilKeputusan {
    object Sukses : HasilKeputusan()
    object KuotaPenuh : HasilKeputusan()
    // Status lamaran sudah bukan MENUNGGU (misalnya sudah diproses di layar lain)
    object TidakBerlaku : HasilKeputusan()
    // Lamaran tidak ada, atau bukan milik mitra ini
    object TidakDitemukan : HasilKeputusan()
}

class PelamarRepository(
    private val database: AppDatabase,
    private val notifikasiRepository: NotifikasiRepository
) {
    private val lamaranDao = database.lamaranDao()
    private val lowonganDao = database.lowonganDao()
    private val mitraDao = database.mitraDao()

    companion object {
        // Batas konfirmasi tawaran (spesifikasi: 3 hari)
        const val BATAS_TAWARAN_HARI = 3L
    }

    // lowonganId = null -> semua lowongan milik mitra
    fun observePelamar(mitraId: Long, lowonganId: Long?): Flow<List<PelamarItem>> =
        lamaranDao.observePelamarByMitra(mitraId, lowonganId)

    fun observeDetail(mitraId: Long, lamaranId: Long): Flow<PelamarItem?> =
        lamaranDao.observePelamarById(mitraId, lamaranId)

    suspend fun hitungSisaKuota(lowonganId: Long): Pair<Int, Int> {
        val lowongan = lowonganDao.getById(lowonganId) ?: return 0 to 0
        val terisi = lowonganDao.countTerisi(lowonganId)
        return (lowongan.kuota - terisi).coerceAtLeast(0) to lowongan.kuota
    }

    suspend fun terima(mitraId: Long, lamaranId: Long): HasilKeputusan =
        database.withTransaction {
            val lamaran = lamaranDao.getById(lamaranId)
                ?: return@withTransaction HasilKeputusan.TidakDitemukan
            val lowongan = lowonganDao.getById(lamaran.lowonganId)
            if (lowongan == null || lowongan.mitraId != mitraId) {
                return@withTransaction HasilKeputusan.TidakDitemukan
            }
            if (lamaran.status != StatusLamaran.MENUNGGU) {
                return@withTransaction HasilKeputusan.TidakBerlaku
            }
            // Slot dihitung saat Terima. Penuh -> tidak boleh menerima lagi.
            if (lowonganDao.countTerisi(lowongan.id) >= lowongan.kuota) {
                return@withTransaction HasilKeputusan.KuotaPenuh
            }

            val sekarang = System.currentTimeMillis()
            // 0 baris berubah = status keburu berubah, jangan kirim notifikasi
            if (lamaranDao.terima(lamaranId, sekarang) == 0) {
                return@withTransaction HasilKeputusan.TidakBerlaku
            }

            val namaPt = mitraDao.findByUserId(mitraId)?.namaPerusahaan ?: "perusahaan"
            val batas = sekarang + BATAS_TAWARAN_HARI * 24 * 60 * 60 * 1000
            notifikasiRepository.kirim(
                userId = lamaran.mahasiswaId,
                tipe = TipeNotifikasi.LAMARAN_DITERIMA,
                judul = "Lamaran diterima",
                pesan = "Lamaran di $namaPt diterima. Konfirmasi sebelum ${formatTanggal(batas)}.",
                refId = lamaranId
            )
            HasilKeputusan.Sukses
        }

    suspend fun tolak(mitraId: Long, lamaranId: Long): HasilKeputusan =
        database.withTransaction {
            val lamaran = lamaranDao.getById(lamaranId)
                ?: return@withTransaction HasilKeputusan.TidakDitemukan
            val lowongan = lowonganDao.getById(lamaran.lowonganId)
            if (lowongan == null || lowongan.mitraId != mitraId) {
                return@withTransaction HasilKeputusan.TidakDitemukan
            }
            if (lamaranDao.tolak(lamaranId) == 0) {
                return@withTransaction HasilKeputusan.TidakBerlaku
            }

            val namaPt = mitraDao.findByUserId(mitraId)?.namaPerusahaan ?: "perusahaan"
            notifikasiRepository.kirim(
                userId = lamaran.mahasiswaId,
                tipe = TipeNotifikasi.LAMARAN_DITOLAK,
                judul = "Lamaran belum diterima",
                pesan = "Lamaran di $namaPt belum diterima.",
                refId = lamaranId
            )
            HasilKeputusan.Sukses
        }

    // Contoh hasil: "2 Des 2026"
    private fun formatTanggal(millis: Long): String =
        DateTimeFormatter.ofPattern("d MMM yyyy", Locale("id", "ID"))
            .format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))
}