package com.kel5.magangyuk.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.kel5.magangyuk.data.local.entity.MagangEntity
import com.kel5.magangyuk.data.local.entity.StatusReview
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

// Hasil gabungan untuk daftar Magang di sisi mitra.
data class MagangMitraItem(
    val id: Long,
    val namaMahasiswa: String,
    val nim: String,
    val prodi: String,
    val posisi: String,
    val tglMulai: String,
    val tglSelesai: String,
    val wajibLaporanMitra: Boolean,
    val statusLaporanMitra: StatusReview?,
    val nilaiMitra: Double?
)

// Data header halaman Detail Magang (sisi mitra)
data class MagangDetailItem(
    val id: Long,
    val mahasiswaId: Long,          // penerima notifikasi saat laporan direview
    val namaMahasiswa: String,
    val nim: String,
    val posisi: String,
    val tglMulai: String,
    val tglSelesai: String,
    val wajibLaporanMitra: Boolean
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

    // Semua magang di lowongan milik satu mitra, dengan status laporan dan nilai rata-rata.
    @Query(
        """
        SELECT m.id AS id,
               mh.nama AS namaMahasiswa,
               mh.nim AS nim,
               mh.prodi AS prodi,
               l.posisi AS posisi,
               l.tglMulai AS tglMulai,
               l.tglSelesai AS tglSelesai,
               l.wajibLaporanMitra AS wajibLaporanMitra,
               lp.statusMitra AS statusLaporanMitra,
               (pm.kedisiplinan + pm.kerjaSama + pm.keterampilan + pm.hasilKerja) / 4.0 AS nilaiMitra
        FROM magang m
        JOIN lowongan l ON l.id = m.lowonganId
        JOIN mahasiswa mh ON mh.userId = m.mahasiswaId
        LEFT JOIN laporan lp ON lp.magangId = m.id
        LEFT JOIN penilaian_mitra pm ON pm.magangId = m.id
        WHERE l.mitraId = :mitraId
        ORDER BY l.tglMulai DESC
        """
    )
    fun observeMagangByMitra(mitraId: Long): Flow<List<MagangMitraItem>>

    @Query(
        """
        SELECT m.id AS id,
               m.mahasiswaId AS mahasiswaId,
               mh.nama AS namaMahasiswa,
               mh.nim AS nim,
               l.posisi AS posisi,
               l.tglMulai AS tglMulai,
               l.tglSelesai AS tglSelesai,
               l.wajibLaporanMitra AS wajibLaporanMitra
        FROM magang m
        JOIN lowongan l ON l.id = m.lowonganId
        JOIN mahasiswa mh ON mh.userId = m.mahasiswaId
        WHERE m.id = :magangId
        LIMIT 1
        """
    )
    fun observeDetail(magangId: Long): Flow<MagangDetailItem?>

    @Query(
        """
        SELECT l.tglMulai AS tglMulai, l.tglSelesai AS tglSelesai
        FROM magang m
        JOIN lowongan l ON l.id = m.lowonganId
        WHERE m.id = :magangId
        """
    )
    suspend fun getPeriode(magangId: Long): PeriodeMagang?

    @Query("SELECT mahasiswaId FROM magang WHERE id = :magangId")
    suspend fun getMahasiswaId(magangId: Long): Long?

    // BARU (Beranda Mitra): jumlah mahasiswa yang magangnya sedang berjalan.
    // Aktif = hari ini berada di dalam periode lowongan (tglMulai s/d tglSelesai).
    // hariIni dikirim dari Repository dengan format "yyyy-MM-dd".
    @Query(
        """
        SELECT COUNT(*) FROM magang m
        JOIN lowongan l ON l.id = m.lowonganId
        WHERE l.mitraId = :mitraId
          AND :hariIni BETWEEN l.tglMulai AND l.tglSelesai
        """
    )
    fun observeJumlahMagangAktif(mitraId: Long, hariIni: String): Flow<Int>
}