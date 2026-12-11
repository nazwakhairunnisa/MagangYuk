package com.kel5.magangyuk.data.repository

import com.kel5.magangyuk.data.local.dao.MagangDao
import com.kel5.magangyuk.data.local.dao.MagangMitraItem
import com.kel5.magangyuk.data.local.dao.MagangSayaItem
import com.kel5.magangyuk.data.local.dao.PresensiDao
import com.kel5.magangyuk.data.local.entity.PresensiEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class MagangRepository(
    private val magangDao: MagangDao,
    private val presensiDao: PresensiDao
) {
    fun observeMagangSaya(mahasiswaId: Long): Flow<MagangSayaItem?> =
        magangDao.observeMagangSaya(mahasiswaId)

    // Presensi hari ini (null = belum presensi), untuk kartu "Presensi Hari Ini"
    fun observePresensiHariIni(magangId: Long): Flow<PresensiEntity?> =
        presensiDao.observeByTanggal(magangId, LocalDate.now().toString())

    // Daftar magang di sisi mitra
    fun observeMagangByMitra(mitraId: Long): Flow<List<MagangMitraItem>> =
        magangDao.observeMagangByMitra(mitraId)
}