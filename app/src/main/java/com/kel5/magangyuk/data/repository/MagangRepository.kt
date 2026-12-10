package com.kel5.magangyuk.data.repository

import com.kel5.magangyuk.data.local.dao.MagangDao
import com.kel5.magangyuk.data.local.dao.MagangMitraItem
import com.kel5.magangyuk.data.local.dao.MagangSayaItem
import kotlinx.coroutines.flow.Flow

class MagangRepository(private val magangDao: MagangDao) {

    fun observeMagangSaya(mahasiswaId: Long): Flow<MagangSayaItem?> =
        magangDao.observeMagangSaya(mahasiswaId)

    fun observeMagangByMitra(mitraId: Long): Flow<List<MagangMitraItem>> =
        magangDao.observeMagangByMitra(mitraId)
}