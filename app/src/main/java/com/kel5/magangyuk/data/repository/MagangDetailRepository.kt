package com.kel5.magangyuk.data.repository

import androidx.room.withTransaction
import com.kel5.magangyuk.data.local.AppDatabase
import com.kel5.magangyuk.data.local.dao.MagangDetailItem
import com.kel5.magangyuk.data.local.entity.LaporanEntity
import com.kel5.magangyuk.data.local.entity.LogbookEntity
import com.kel5.magangyuk.data.local.entity.PresensiEntity
import com.kel5.magangyuk.data.local.entity.StatusReview
import com.kel5.magangyuk.data.local.entity.TipeNotifikasi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

// Hasil tombol Setujui / Revisi, dibaca ViewModel untuk menentukan pesan ke layar
enum class HasilReview { SUKSES, CATATAN_KOSONG, TIDAK_BERLAKU, TIDAK_DITEMUKAN }

class MagangDetailRepository(
    private val database: AppDatabase,
    private val notifikasiRepository: NotifikasiRepository
) {
    private val magangDao = database.magangDao()
    private val presensiDao = database.presensiDao()
    private val logbookDao = database.logbookDao()
    private val laporanDao = database.laporanDao()

    fun observeDetail(magangId: Long): Flow<MagangDetailItem?> =
        magangDao.observeDetail(magangId)

    fun observePresensi(magangId: Long): Flow<List<PresensiEntity>> =
        presensiDao.observeByMagang(magangId)

    fun observeLogbook(magangId: Long): Flow<List<LogbookEntity>> =
        logbookDao.observeByMagang(magangId)

    fun observeLaporan(magangId: Long): Flow<LaporanEntity?> =
        laporanDao.observeByMagang(magangId)

    // Catatan boleh kosong kalau disetujui
    suspend fun setujuiLaporan(magangId: Long, catatan: String?): HasilReview =
        review(magangId, StatusReview.DISETUJUI, catatan)

    // Catatan wajib diisi kalau revisi (spesifikasi E.5)
    suspend fun revisiLaporan(magangId: Long, catatan: String): HasilReview =
        review(magangId, StatusReview.REVISI, catatan)

    // Ubah status dan kirim notifikasi dalam satu transaksi,
    // jadi kalau salah satu gagal, dua-duanya dibatalkan
    private suspend fun review(
        magangId: Long,
        status: StatusReview,
        catatan: String?
    ): HasilReview = database.withTransaction {
        val revisi = status == StatusReview.REVISI
        if (revisi && catatan.isNullOrBlank()) {
            return@withTransaction HasilReview.CATATAN_KOSONG
        }

        val detail = magangDao.observeDetail(magangId).first()
            ?: return@withTransaction HasilReview.TIDAK_DITEMUKAN
        val laporan = laporanDao.observeByMagang(magangId).first()
            ?: return@withTransaction HasilReview.TIDAK_DITEMUKAN

        // Hanya laporan yang diwajibkan mitra dan masih Menunggu yang bisa direview
        if (!detail.wajibLaporanMitra || laporan.statusMitra != StatusReview.MENUNGGU) {
            return@withTransaction HasilReview.TIDAK_BERLAKU
        }

        laporanDao.updateReviewMitra(magangId, status, catatan?.takeIf { it.isNotBlank() })

        notifikasiRepository.kirim(
            userId = detail.mahasiswaId,
            tipe = if (revisi) TipeNotifikasi.LAPORAN_REVISI else TipeNotifikasi.LAPORAN_DISETUJUI,
            judul = if (revisi) "Laporan perlu revisi" else "Laporan disetujui",
            pesan = if (revisi) "Laporanmu perlu revisi dari mitra." else "Laporanmu disetujui oleh mitra.",
            refId = magangId
        )
        HasilReview.SUKSES
    }
}