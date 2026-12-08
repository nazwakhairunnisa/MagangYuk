package com.kel5.magangyuk.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.kel5.magangyuk.data.local.entity.PenilaianDosenEntity
import com.kel5.magangyuk.data.local.entity.PenilaianMitraEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PenilaianDao {

    // Flow<Entity?>: Room mengirim ulang setiap kali baris berubah.
    // Kalau barisnya belum ada, nilainya null (bukan error).
    @Query("SELECT * FROM penilaian_mitra WHERE magangId = :magangId")
    fun observeMitra(magangId: Long): Flow<PenilaianMitraEntity?>

    @Query("SELECT * FROM penilaian_dosen WHERE magangId = :magangId")
    fun observeDosen(magangId: Long): Flow<PenilaianDosenEntity?>

    // Primary key = magangId, jadi REPLACE otomatis berfungsi sebagai "kirim atau edit".
    // Tab mahasiswa tidak memakainya. Ini untuk seed sekarang dan form nilai milik B nanti.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMitra(nilai: PenilaianMitraEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDosen(nilai: PenilaianDosenEntity)
}