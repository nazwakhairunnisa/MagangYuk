package com.kel5.magangyuk.data.repository

import com.kel5.magangyuk.data.local.dao.MagangDao
import com.kel5.magangyuk.data.local.dao.MagangSayaItem
import kotlinx.coroutines.flow.Flow

class MagangRepository(private val magangDao: MagangDao) {

    // Flow: otomatis menyiarkan data baru kalau tabel berubah
    // (misalnya setelah tawaran diterima, layar langsung berisi).
    fun observeMagangSaya(mahasiswaId: Long): Flow<MagangSayaItem?> =
        magangDao.observeMagangSaya(mahasiswaId)
}