package com.kel5.magangyuk.data.repository

import androidx.room.withTransaction
import com.kel5.magangyuk.data.local.AppDatabase
import com.kel5.magangyuk.data.local.dao.DetailPenilaianItem
import com.kel5.magangyuk.data.local.entity.LaporanEntity
import com.kel5.magangyuk.data.local.entity.LogbookEntity
import com.kel5.magangyuk.data.local.entity.PenilaianDosenEntity
import com.kel5.magangyuk.data.local.entity.PenilaianMitraEntity
import com.kel5.magangyuk.data.local.entity.StatusReview
import com.kel5.magangyuk.data.local.entity.TipeNotifikasi
import com.kel5.magangyuk.util.AturanPenilaianDosen
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.time.LocalDate

class DetailPenilaianDosenRepository(
    private val database: AppDatabase,
    private val notifikasiRepository: NotifikasiRepository
) {
    private val dosenDao = database.dosenDao()
    private val laporanDao = database.laporanDao()
    private val logbookDao = database.logbookDao()
    private val penilaianDao = database.penilaianDao()

    // ---- Baca (read-only) ----
    fun observeDetail(magangId: Long, dosenId: Long): Flow<DetailPenilaianItem?> =
        dosenDao.observeDetailPenilaian(magangId, dosenId)

    fun observeLogbook(magangId: Long): Flow<List<LogbookEntity>> =
        logbookDao.observeByMagang(magangId)

    fun observeLaporan(magangId: Long): Flow<LaporanEntity?> =
        laporanDao.observeByMagang(magangId)

    fun observeNilaiMitra(magangId: Long): Flow<PenilaianMitraEntity?> =
        penilaianDao.observeMitra(magangId)

    fun observeNilaiDosen(magangId: Long): Flow<PenilaianDosenEntity?> =
        penilaianDao.observeDosen(magangId)

    // ---- Review laporan (Setujui / Revisi) ----
    suspend fun reviewLaporan(
        magangId: Long,
        dosenId: Long,
        status: StatusReview,
        catatan: String?
    ): HasilReview = database.withTransaction {
        val revisi = status == StatusReview.REVISI
        // Catatan wajib kalau revisi (spesifikasi F.4)
        if (revisi && catatan.isNullOrBlank()) return@withTransaction HasilReview.CATATAN_KOSONG

        val detail = dosenDao.getDetailPenilaian(magangId, dosenId)
            ?: return@withTransaction HasilReview.TIDAK_DITEMUKAN
        val laporan = laporanDao.getByMagang(magangId)
            ?: return@withTransaction HasilReview.TIDAK_DITEMUKAN

        // Hanya yang masih Menunggu yang bisa direview
        if (laporan.statusDosen != StatusReview.MENUNGGU) {
            return@withTransaction HasilReview.TIDAK_BERLAKU
        }

        laporanDao.updateReviewDosen(magangId, status, catatan?.takeIf { it.isNotBlank() })

        notifikasiRepository.kirim(
            userId = detail.mahasiswaId,
            tipe = if (revisi) TipeNotifikasi.LAPORAN_REVISI else TipeNotifikasi.LAPORAN_DISETUJUI,
            judul = if (revisi) "Laporan perlu revisi" else "Laporan disetujui",
            pesan = if (revisi) "Laporanmu perlu revisi dari dosen." else "Laporanmu disetujui oleh dosen.",
            refId = magangId
        )
        HasilReview.SUKSES
    }

    // ---- Nilai akademik (kirim pertama dan edit) ----
    suspend fun kirimNilaiDosen(
        magangId: Long,
        dosenId: Long,
        nilai: Int,
        feedback: String
    ): Result<Unit> = database.withTransaction {
        if (nilai !in 0..100) return@withTransaction gagal("Nilai harus 0-100")
        if (feedback.isBlank()) return@withTransaction gagal("Wajib diisi")

        val detail = dosenDao.getDetailPenilaian(magangId, dosenId)
            ?: return@withTransaction gagal("Magang tidak ditemukan")

        // dosen baru bisa menilai setelah laporan diunggah
        val laporan = laporanDao.getByMagang(magangId)
            ?: return@withTransaction gagal("Laporan akhir belum diunggah")
        // Dosen harus menyetujui laporan dulu sebelum menilai
        if (laporan.statusDosen != StatusReview.DISETUJUI) {
            return@withTransaction gagal("Setujui laporan terlebih dahulu sebelum menilai.")
        }
        // Batas waktu dosen: sampai selesai + 14 hari (AturanPenilaianDosen)
        val dalamJendela = AturanPenilaianDosen.dalamJendelaNilai(
            LocalDate.parse(detail.tglMulai),
            LocalDate.parse(detail.tglSelesai)
        )
        if (!dalamJendela) return@withTransaction gagal("Penilaian sudah ditutup")

        // Cek dulu apakah ini pengiriman pertama, supaya edit tidak mengirim notifikasi lagi
        val sudahAda = penilaianDao.observeDosen(magangId).first() != null
        penilaianDao.upsertDosen(
            PenilaianDosenEntity(
                magangId = magangId,
                nilaiAkademik = nilai,
                feedback = feedback.trim(),
                tglKirim = System.currentTimeMillis()
            )
        )

        if (!sudahAda) {
            notifikasiRepository.kirim(
                userId = detail.mahasiswaId,
                tipe = TipeNotifikasi.NILAI_DOSEN_TERKIRIM,
                judul = "Nilai dari dosen",
                pesan = "Nilai dari dosen sudah tersedia.",
                refId = magangId
            )
        }
        Result.success(Unit)
    }

    private fun gagal(pesan: String) = Result.failure<Unit>(IllegalStateException(pesan))
}