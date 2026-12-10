package com.kel5.magangyuk.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.kel5.magangyuk.data.local.entity.PenilaianMitraEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PenilaianMitraDao {

    // null = mitra belum memberi nilai
    @Query("SELECT * FROM penilaian_mitra WHERE magangId = :magangId")
    fun observeByMagang(magangId: Long): Flow<PenilaianMitraEntity?>

    @Query("SELECT * FROM penilaian_mitra WHERE magangId = :magangId")
    suspend fun getByMagang(magangId: Long): PenilaianMitraEntity?

    // magangId adalah primary key: kirim pertama = baris baru,
    // edit = baris yang sama diganti (aturan: bisa diedit sampai 1 minggu setelah magang selesai)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun simpan(penilaian: PenilaianMitraEntity)
}