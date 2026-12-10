package com.kel5.magangyuk.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.kel5.magangyuk.data.local.entity.LogbookEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LogbookDao {

    // "yyyy-MM-dd" bisa diurutkan sebagai teks, jadi DESC = terbaru di atas.
    @Query("SELECT * FROM logbook WHERE magangId = :magangId ORDER BY tanggal DESC")
    fun observeByMagang(magangId: Long): Flow<List<LogbookEntity>>

    // Untuk cek "satu entri per tanggal". Hasil > 0 berarti tanggal itu sudah terisi.
    @Query("SELECT COUNT(*) FROM logbook WHERE magangId = :magangId AND tanggal = :tanggal")
    suspend fun countByTanggal(magangId: Long, tanggal: String): Int

    @Insert
    suspend fun insert(logbook: LogbookEntity): Long
}