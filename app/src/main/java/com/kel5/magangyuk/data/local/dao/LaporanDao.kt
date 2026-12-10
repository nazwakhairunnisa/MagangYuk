package com.kel5.magangyuk.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.kel5.magangyuk.data.local.entity.LaporanEntity
import com.kel5.magangyuk.data.local.entity.StatusReview
import kotlinx.coroutines.flow.Flow

// "Konteks" = info tentang magang yang dibutuhkan tab Laporan, tapi tidak ada di tabel laporan.
// Hasil JOIN beberapa tabel, jadi bukan entity. Room mengisi data class ini
// berdasarkan nama kolom (AS ...) yang sama dengan nama properti.
data class LaporanKonteks(
    val magangId: Long,
    val namaMahasiswa: String,
    val posisi: String,
    val namaPerusahaan: String,
    val tglMulai: String,        // "yyyy-MM-dd"
    val tglSelesai: String,
    val dosenUserId: Long?,      // id akun dosen penerima notifikasi (null = belum ditetapkan)
    val mitraUserId: Long,       // id akun mitra (lowongan.mitraId = mitra.userId)
    val wajibLaporanMitra: Boolean
)

// Dipakai dua kali (Flow dan suspend), ditulis sekali supaya tidak beda
private const val SQL_KONTEKS = """
    SELECT m.id AS magangId,
           mhs.nama AS namaMahasiswa,
           l.posisi AS posisi,
           mt.namaPerusahaan AS namaPerusahaan,
           l.tglMulai AS tglMulai,
           l.tglSelesai AS tglSelesai,
           m.dosenId AS dosenUserId,
           l.mitraId AS mitraUserId,
           l.wajibLaporanMitra AS wajibLaporanMitra
    FROM magang m
    JOIN lowongan l ON l.id = m.lowonganId
    JOIN mahasiswa mhs ON mhs.userId = m.mahasiswaId
    JOIN mitra mt ON mt.userId = l.mitraId
"""

@Dao
interface LaporanDao {

    @Query("SELECT * FROM laporan WHERE magangId = :magangId LIMIT 1")
    fun observeByMagang(magangId: Long): Flow<LaporanEntity?>

    @Query("SELECT * FROM laporan WHERE magangId = :magangId LIMIT 1")
    suspend fun getByMagang(magangId: Long): LaporanEntity?

    @Query(SQL_KONTEKS + " WHERE m.id = :magangId")
    fun observeKonteks(magangId: Long): Flow<LaporanKonteks?>

    @Query(SQL_KONTEKS + " WHERE m.id = :magangId")
    suspend fun getKonteks(magangId: Long): LaporanKonteks?

    @Insert
    suspend fun insert(laporan: LaporanEntity): Long

    // Unggah ulang = update baris yang sama (index unik magangId)
    @Update
    suspend fun update(laporan: LaporanEntity)

    // Review dari mitra (Setujui / Revisi), dipakai di Detail Magang sisi mitra
    @Query("UPDATE laporan SET statusMitra = :status, catatanMitra = :catatan WHERE magangId = :magangId")
    suspend fun updateReviewMitra(magangId: Long, status: StatusReview, catatan: String?)

    // Review dari dosen, dipakai nanti di sisi Dosen
    @Query("UPDATE laporan SET statusDosen = :status, catatanDosen = :catatan WHERE magangId = :magangId")
    suspend fun updateReviewDosen(magangId: Long, status: StatusReview, catatan: String?)
}