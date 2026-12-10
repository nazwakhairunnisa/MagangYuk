package com.kel5.magangyuk.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.kel5.magangyuk.data.local.entity.LogbookEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LogbookDao {

    @Query("SELECT * FROM logbook WHERE magangId = :magangId ORDER BY tanggal DESC")
    fun observeByMagang(magangId: Long): Flow<List<LogbookEntity>>

    // Tiga fungsi di bawah dipakai sisi mahasiswa (tambah, edit, hapus logbook)
    @Insert
    suspend fun insert(logbook: LogbookEntity): Long

    @Update
    suspend fun update(logbook: LogbookEntity)

    @Delete
    suspend fun delete(logbook: LogbookEntity)
}