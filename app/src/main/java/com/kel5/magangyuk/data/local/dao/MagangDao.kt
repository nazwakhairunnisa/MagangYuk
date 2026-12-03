package com.kel5.magangyuk.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.kel5.magangyuk.data.local.entity.MagangEntity
import kotlinx.coroutines.flow.Flow

// Hasil gabungan beberapa tabel untuk layar Magang Saya.
data class MagangSayaItem(
    val id: Long,
    val posisi: String,
    val divisi: String,
    val namaPerusahaan: String,
    val tglMulai: String,           // "yyyy-MM-dd"
    val tglSelesai: String,
    val pembimbingLapangan: String,
    val nim: String,                // untuk menghitung semester
    val namaDosen: String?          // null kalau dosen belum ditetapkan
)

// Periode magang saja, dipakai untuk memvalidasi presensi
data class PeriodeMagang(
    val tglMulai: String,
    val tglSelesai: String
)
@Dao
interface MagangDao {

    // Dipakai untuk kondisi tombol "Kamu sudah memiliki magang"
    @Query("SELECT EXISTS(SELECT 1 FROM magang WHERE mahasiswaId = :mahasiswaId)")
    suspend fun punyaMagang(mahasiswaId: Long): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM magang WHERE mahasiswaId = :mahasiswaId)")
    fun observePunyaMagang(mahasiswaId: Long): Flow<Boolean>

    // Dipakai saat mahasiswa menerima tawaran. Index unik lamaranId mencegah magang ganda.
    @Insert
    suspend fun insert(magang: MagangEntity): Long

    // Magang milik satu mahasiswa. Flow<...?> : null = belum punya magang.
    // LIMIT 1 karena aturan: satu mahasiswa hanya boleh punya satu magang.
    @Query(
        """
        SELECT m.id AS id,
               l.posisi AS posisi,
               l.divisi AS divisi,
               mt.namaPerusahaan AS namaPerusahaan,
               l.tglMulai AS tglMulai,
               l.tglSelesai AS tglSelesai,
               l.pembimbingLapangan AS pembimbingLapangan,
               mh.nim AS nim,
               d.nama AS namaDosen
        FROM magang m
        JOIN lowongan l ON l.id = m.lowonganId
        JOIN mitra mt ON mt.userId = l.mitraId
        JOIN mahasiswa mh ON mh.userId = m.mahasiswaId
        LEFT JOIN dosen d ON d.userId = m.dosenId
        WHERE m.mahasiswaId = :mahasiswaId
        LIMIT 1
        """
    )
    fun observeMagangSaya(mahasiswaId: Long): Flow<MagangSayaItem?>

    @Query(
        """
        SELECT l.tglMulai AS tglMulai, l.tglSelesai AS tglSelesai
        FROM magang m
        JOIN lowongan l ON l.id = m.lowonganId
        WHERE m.id = :magangId
        """
    )
    suspend fun getPeriode(magangId: Long): PeriodeMagang?
}