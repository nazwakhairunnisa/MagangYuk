package com.kel5.magangyuk.data.repository

import android.database.sqlite.SQLiteConstraintException
import com.kel5.magangyuk.data.local.dao.LogbookDao
import com.kel5.magangyuk.data.local.entity.LogbookEntity
import kotlinx.coroutines.flow.Flow

sealed interface HasilLogbook {
    object Berhasil : HasilLogbook
    data class Gagal(val pesan: String) : HasilLogbook
}

class LogbookRepository(private val dao: LogbookDao) {

    fun observe(magangId: Long): Flow<List<LogbookEntity>> = dao.observeByMagang(magangId)

    suspend fun simpan(entri: LogbookEntity): HasilLogbook {
        if (dao.countByTanggal(entri.magangId, entri.tanggal) > 0) {
            return HasilLogbook.Gagal("Sudah ada entri di tanggal ini")
        }
        return try {
            dao.insert(entri)
            HasilLogbook.Berhasil
        } catch (e: SQLiteConstraintException) {
            // Jaring pengaman: index unik (magangId, tanggal) di database menolak duplikat
            HasilLogbook.Gagal("Sudah ada entri di tanggal ini")
        }
    }
}