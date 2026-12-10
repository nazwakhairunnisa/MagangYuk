package com.kel5.magangyuk.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.kel5.magangyuk.data.local.entity.PresensiEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PresensiDao {

    // Riwayat presensi satu magang, terbaru di atas
    @Query("SELECT * FROM presensi WHERE magangId = :magangId ORDER BY tanggal DESC")
    fun observeByMagang(magangId: Long): Flow<List<PresensiEntity>>

    // Dipakai sisi mahasiswa. Index unik (magangId, tanggal) mencegah presensi ganda.
    @Insert
    suspend fun insert(presensi: PresensiEntity): Long
}