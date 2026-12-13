package com.kel5.magangyuk.data.repository

import com.kel5.magangyuk.data.local.dao.BimbinganItem
import com.kel5.magangyuk.data.local.dao.DosenDao
import kotlinx.coroutines.flow.Flow

// Menu Bimbingan read-only: hanya membaca, tidak mengubah status, jadi tidak ada notifikasi.
class BimbinganRepository(private val dosenDao: DosenDao) {
    fun observeBimbingan(dosenId: Long): Flow<List<BimbinganItem>> =
        dosenDao.observeBimbingan(dosenId)
}