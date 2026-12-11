package com.kel5.magangyuk.data.repository

import com.kel5.magangyuk.data.local.dao.MagangDao
import com.kel5.magangyuk.data.local.dao.PenilaianDao
import com.kel5.magangyuk.data.local.entity.PenilaianDosenEntity
import com.kel5.magangyuk.data.local.entity.PenilaianMitraEntity
import com.kel5.magangyuk.data.local.entity.TipeNotifikasi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.time.LocalDate

data class DataPenilaian(
    val mitra: PenilaianMitraEntity?,
    val dosen: PenilaianDosenEntity?
)

class PenilaianRepository(
    private val dao: PenilaianDao,
    private val magangDao: MagangDao,
    private val notifikasiRepository: NotifikasiRepository
) {

    fun observe(magangId: Long): Flow<DataPenilaian> =
        combine(dao.observeMitra(magangId), dao.observeDosen(magangId)) { mitra, dosen ->
            DataPenilaian(mitra, dosen)
        }

    fun observeMitra(magangId: Long): Flow<PenilaianMitraEntity?> = dao.observeMitra(magangId)

    suspend fun kirimNilaiMitra(
        magangId: Long,
        kedisiplinan: Int,
        kerjaSama: Int,
        keterampilan: Int,
        hasilKerja: Int,
        catatan: String
    ): Result<Unit> {
        val aspek = listOf(kedisiplinan, kerjaSama, keterampilan, hasilKerja)
        if (aspek.any { it !in 0..100 }) {
            return Result.failure(IllegalArgumentException("Nilai harus 0-100"))
        }
        if (catatan.isBlank()) {
            return Result.failure(IllegalArgumentException("Wajib diisi"))
        }
        val periode = magangDao.getPeriode(magangId)
            ?: return Result.failure(IllegalStateException("Magang tidak ditemukan"))

        // Boleh menilai dari tanggal mulai sampai 7 hari setelah tanggal selesai
        val hariIni = LocalDate.now()
        val mulai = LocalDate.parse(periode.tglMulai)
        val batas = LocalDate.parse(periode.tglSelesai).plusDays(7)
        if (hariIni.isBefore(mulai) || hariIni.isAfter(batas)) {
            return Result.failure(IllegalStateException("Penilaian sudah ditutup"))
        }

        // Cek dulu apakah ini pengiriman pertama, supaya edit tidak mengirim notifikasi lagi
        val sudahAda = dao.observeMitra(magangId).first() != null
        dao.upsertMitra(
            PenilaianMitraEntity(
                magangId = magangId,
                kedisiplinan = kedisiplinan,
                kerjaSama = kerjaSama,
                keterampilan = keterampilan,
                hasilKerja = hasilKerja,
                catatan = catatan.trim(),
                tglKirim = System.currentTimeMillis()
            )
        )

        if (!sudahAda) {
            val mahasiswaId = magangDao.getMahasiswaId(magangId)
            if (mahasiswaId != null) {
                notifikasiRepository.kirim(
                    userId = mahasiswaId,
                    tipe = TipeNotifikasi.NILAI_MITRA_TERKIRIM,
                    judul = "Nilai dari mitra",
                    pesan = "Nilai dari mitra sudah tersedia.",
                    refId = magangId
                )
            }
        }
        return Result.success(Unit)
    }
}