package com.kel5.magangyuk.data.repository

import androidx.room.withTransaction
import com.kel5.magangyuk.data.local.AppDatabase
import com.kel5.magangyuk.data.local.dao.TawaranInfo
import com.kel5.magangyuk.data.local.entity.MagangEntity
import com.kel5.magangyuk.data.local.entity.StatusLamaran
import com.kel5.magangyuk.data.local.entity.TipeNotifikasi

// Batas konfirmasi tawaran (3 hari). Dipakai Repository dan ViewModel.
const val BATAS_KONFIRMASI_HARI = 3
const val SATU_HARI_MS = 24L * 60 * 60 * 1000

// Hasil operasi: Berhasil, atau Gagal beserta pesan untuk ditampilkan ke user
sealed class HasilTawaran {
    object Berhasil : HasilTawaran()
    data class Gagal(val pesan: String) : HasilTawaran()
}

class TawaranRepository(
    private val db: AppDatabase,
    private val notifikasi: NotifikasiRepository
) {

    // Mahasiswa menerima tawaran. Semua langkah dalam SATU transaksi: gagal satu = batal semua.
    suspend fun terima(lamaranId: Long, mahasiswaId: Long): HasilTawaran = db.withTransaction {
        val info = db.lamaranDao().getTawaranInfo(lamaranId)
            ?: return@withTransaction HasilTawaran.Gagal("Lamaran tidak ditemukan.")
        cekTawaranMasihBerlaku(info, mahasiswaId)?.let {
            return@withTransaction HasilTawaran.Gagal(it)
        }
        if (db.magangDao().punyaMagang(mahasiswaId)) {
            return@withTransaction HasilTawaran.Gagal("Kamu sudah memiliki magang.")
        }

        val mhs = db.mahasiswaDao().findByUserId(mahasiswaId)

        // 1. Lamaran ini jadi Dikonfirmasi (slot tetap terpakai)
        db.lamaranDao().updateStatus(lamaranId, StatusLamaran.DIKONFIRMASI)
        // 2. Magang terbentuk; dosen pembimbing diambil dari data mahasiswa
        db.magangDao().insert(
            MagangEntity(
                lamaranId = lamaranId,
                mahasiswaId = mahasiswaId,
                lowonganId = info.lowonganId,
                dosenId = mhs?.dosenId
            )
        )
        // 3. Lamaran aktif lain dibatalkan -> slot di perusahaan lain otomatis kembali
        db.lamaranDao().batalkanAktifLain(mahasiswaId, kecualiId = lamaranId)
        // 4. Notifikasi ke mitra (paling akhir, setelah semua perubahan data aman)
        notifikasi.kirim(
            userId = info.mitraId,
            tipe = TipeNotifikasi.TAWARAN_DIKONFIRMASI,
            judul = "Tawaran dikonfirmasi",
            pesan = "${mhs?.nama ?: "Mahasiswa"} menerima tawaran posisi ${info.posisi}.",
            refId = lamaranId
        )
        HasilTawaran.Berhasil
    }

    // Mahasiswa menolak tawaran -> status Ditolak, slot kembali otomatis
    suspend fun tolak(lamaranId: Long, mahasiswaId: Long): HasilTawaran = db.withTransaction {
        val info = db.lamaranDao().getTawaranInfo(lamaranId)
            ?: return@withTransaction HasilTawaran.Gagal("Lamaran tidak ditemukan.")
        cekTawaranMasihBerlaku(info, mahasiswaId)?.let {
            return@withTransaction HasilTawaran.Gagal(it)
        }
        val mhs = db.mahasiswaDao().findByUserId(mahasiswaId)

        db.lamaranDao().updateStatus(lamaranId, StatusLamaran.DITOLAK)
        notifikasi.kirim(
            userId = info.mitraId,
            tipe = TipeNotifikasi.TAWARAN_DITOLAK,
            judul = "Tawaran ditolak",
            pesan = "${mhs?.nama ?: "Mahasiswa"} menolak tawaran posisi ${info.posisi}.",
            refId = lamaranId
        )
        HasilTawaran.Berhasil
    }

    // Dipanggil saat data dimuat (bukan background job). Semua tawaran yang lewat 3 hari jadi kadaluwarsa
    suspend fun periksaKedaluwarsa() {
        val batas = System.currentTimeMillis() - BATAS_KONFIRMASI_HARI * SATU_HARI_MS
        db.withTransaction {
            db.lamaranDao().getTawaranKedaluwarsa(batas).forEach { t ->
                db.lamaranDao().updateStatus(t.id, StatusLamaran.KEDALUWARSA)
                notifikasi.kirimSekali(
                    userId = t.mahasiswaId,
                    tipe = TipeNotifikasi.TAWARAN_KEDALUWARSA,
                    judul = "Tawaran kedaluwarsa",
                    pesan = "Tawaran dari ${t.namaPerusahaan} kedaluwarsa.",
                    refId = t.id
                )
            }
        }
    }

    // Validasi ulang saat tombol ditekan (data bisa berubah sejak layar dibuka).
    // Mengembalikan pesan error, atau null kalau semuanya aman.
    private fun cekTawaranMasihBerlaku(info: TawaranInfo, mahasiswaId: Long): String? {
        if (info.mahasiswaId != mahasiswaId) return "Lamaran ini bukan milikmu."
        if (info.status != StatusLamaran.DITERIMA) return "Tawaran ini sudah tidak aktif."
        val diterima = info.tglDiterima ?: return "Tawaran ini sudah tidak aktif."
        val batas = diterima + BATAS_KONFIRMASI_HARI * SATU_HARI_MS
        if (System.currentTimeMillis() >= batas) return "Waktu konfirmasi tawaran sudah habis."
        return null
    }
}