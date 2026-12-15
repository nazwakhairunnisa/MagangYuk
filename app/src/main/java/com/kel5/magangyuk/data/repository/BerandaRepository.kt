package com.kel5.magangyuk.data.repository

import com.kel5.magangyuk.data.local.dao.LamaranItem
import com.kel5.magangyuk.data.local.dao.LowonganUntukMahasiswa
import com.kel5.magangyuk.data.local.dao.MagangSayaItem
import com.kel5.magangyuk.data.local.dao.MahasiswaDao // SESUAIKAN kalau package-nya beda
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Data diri singkat untuk sapaan dan rekomendasi
data class ProfilSingkat(val nama: String, val prodi: String)

class BerandaRepository(
    private val mahasiswaDao: MahasiswaDao,
    private val lowonganMahasiswaRepository: LowonganMahasiswaRepository,
    private val lamaranRepository: LamaranRepository,
    private val magangRepository: MagangRepository
) {
    suspend fun getProfilSingkat(mahasiswaId: Long): ProfilSingkat? =
        mahasiswaDao.findByUserId(mahasiswaId)?.let { ProfilSingkat(it.nama, it.prodi) }

    fun observeLowonganAktif(mahasiswaId: Long): Flow<List<LowonganUntukMahasiswa>> =
        lowonganMahasiswaRepository.observeDaftar(mahasiswaId).map { daftar ->
            daftar
                .filter { it.status == StatusLowongan.AKTIF } // buang yang Kuota Penuh
                .map { it.data }                              // kembalikan ke tipe lama
        }

    fun observeLamaran(mahasiswaId: Long): Flow<List<LamaranItem>> =
        lamaranRepository.observeLamaranSaya(mahasiswaId)

    fun observeMagang(mahasiswaId: Long): Flow<MagangSayaItem?> =
        magangRepository.observeMagangSaya(mahasiswaId)

    // Bookmark dari kartu rekomendasi: pakai fungsi yang sama dengan menu Lowongan
    suspend fun setBookmark(mahasiswaId: Long, lowonganId: Long, simpan: Boolean) =
        lowonganMahasiswaRepository.setBookmark(mahasiswaId, lowonganId, simpan)
}