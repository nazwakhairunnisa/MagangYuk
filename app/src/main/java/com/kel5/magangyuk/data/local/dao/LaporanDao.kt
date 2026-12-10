package com.kel5.magangyuk.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.kel5.magangyuk.data.local.entity.LaporanEntity
import com.kel5.magangyuk.data.local.entity.StatusReview
import kotlinx.coroutines.flow.Flow

@Dao
interface LaporanDao {

    // null = mahasiswa belum mengunggah laporan
    @Query("SELECT * FROM laporan WHERE magangId = :magangId LIMIT 1")
    fun observeByMagang(magangId: Long): Flow<LaporanEntity?>

    // Unggah pertama dan unggah ulang: magangId unik, jadi baris lama diganti
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun simpan(laporan: LaporanEntity): Long

    // Review dari mitra (Setujui / Revisi)
    @Query("UPDATE laporan SET statusMitra = :status, catatanMitra = :catatan WHERE magangId = :magangId")
    suspend fun updateReviewMitra(magangId: Long, status: StatusReview, catatan: String?)

    // Review dari dosen, dipakai nanti di sisi Dosen
    @Query("UPDATE laporan SET statusDosen = :status, catatanDosen = :catatan WHERE magangId = :magangId")
    suspend fun updateReviewDosen(magangId: Long, status: StatusReview, catatan: String?)
}