package com.kel5.magangyuk.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.kel5.magangyuk.data.local.entity.PresensiEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PresensiDao {

    // Kalau (magangId, tanggal) sudah ada, index unik membuat insert melempar
    // SQLiteConstraintException. Itu jaring pengaman "maks 1 presensi per hari".
    @Insert
    suspend fun insert(presensi: PresensiEntity): Long

    // Presensi hari tertentu (untuk kartu di menu Magang). null = belum presensi.
    @Query("SELECT * FROM presensi WHERE magangId = :magangId AND tanggal = :tanggal LIMIT 1")
    fun observeByTanggal(magangId: Long, tanggal: String): Flow<PresensiEntity?>

    // Riwayat terbaru di atas. Format "yyyy-MM-dd" bisa diurutkan sebagai teks.
    @Query("SELECT * FROM presensi WHERE magangId = :magangId ORDER BY tanggal DESC")
    fun observeRiwayat(magangId: Long): Flow<List<PresensiEntity>>
}