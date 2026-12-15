package com.kel5.magangyuk.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.kel5.magangyuk.data.local.entity.DosenEntity
import com.kel5.magangyuk.data.local.entity.StatusReview
import kotlinx.coroutines.flow.Flow

// Hasil JOIN untuk Menu Bimbingan: satu baris = satu mahasiswa bimbingan.
// Tanggal dibawa mentah, status magang dihitung di ViewModel lewat StatusMagang.dari(...)
data class BimbinganItem(
    val magangId: Long,
    val namaMahasiswa: String,
    val nim: String,
    val prodi: String,
    val namaPerusahaan: String,
    val tglMulai: String,       // "yyyy-MM-dd"
    val tglSelesai: String
)

data class PenilaianDosenItem(
    val magangId: Long,
    val namaMahasiswa: String,
    val nim: String,
    val namaPerusahaan: String,
    val tglMulai: String,
    val tglSelesai: String,
    val sudahUnggahLaporan: Boolean,
    val nilaiDosen: Int?,
    val nilaiMitra: Double?,     // rata-rata 4 aspek, sama seperti query sisi mitra
    val statusReviewDosen: StatusReview?
)

// Header Detail Penilaian. Nilai mitra, nilai dosen, dll diambil lewat flow terpisah di repository.
data class DetailPenilaianItem(
    val magangId: Long,
    val mahasiswaId: Long,       // penerima notifikasi
    val namaMahasiswa: String,
    val nim: String,
    val namaPerusahaan: String,
    val posisi: String,
    val tglMulai: String,
    val tglSelesai: String
)

// Magang yang perlu dikabari ke dosen: periode lewat, belum dinilai dosen
data class MagangSelesaiItem(
    val magangId: Long,
    val dosenId: Long,
    val namaMahasiswa: String,
    val tglSelesai: String
)

// Bahan Beranda Dosen.
data class BerandaDosenItem(
    val magangId: Long,
    val namaMahasiswa: String,
    val namaPerusahaan: String,
    val tglMulai: String,
    val tglSelesai: String,
    val statusReviewDosen: StatusReview?,   // null = laporan belum diunggah
    val nilaiDosen: Int?                    // null = belum dinilai
)

private const val SQL_DETAIL_PENILAIAN = """
    SELECT m.id AS magangId,
           m.mahasiswaId AS mahasiswaId,
           mh.nama AS namaMahasiswa,
           mh.nim AS nim,
           mt.namaPerusahaan AS namaPerusahaan,
           l.posisi AS posisi,
           l.tglMulai AS tglMulai,
           l.tglSelesai AS tglSelesai
    FROM magang m
    JOIN mahasiswa mh ON mh.userId = m.mahasiswaId
    JOIN lowongan l ON l.id = m.lowonganId
    JOIN mitra mt ON mt.userId = l.mitraId
    WHERE m.id = :magangId AND m.dosenId = :dosenId
"""

@Dao
interface DosenDao {
    // Dipakai seed untuk mengisi data awal dosen
    @Insert
    suspend fun insert(dosen: DosenEntity)

    // Ambil data dosen berdasarkan id akunnya (users.id)
    @Query("SELECT * FROM dosen WHERE userId = :userId LIMIT 1")
    suspend fun findByUserId(userId: Long): DosenEntity?

    // Dipakai saat simpan Profil. Yang boleh diubah user hanya telepon dan email;
    // pembatasan itu dijaga di Repository/ViewModel.
    @Update
    suspend fun update(dosen: DosenEntity)

    // Semua magang yang dibimbing satu dosen.
    @Query(
        """
        SELECT m.id AS magangId,
               mh.nama AS namaMahasiswa,
               mh.nim AS nim,
               mh.prodi AS prodi,
               mt.namaPerusahaan AS namaPerusahaan,
               l.tglMulai AS tglMulai,
               l.tglSelesai AS tglSelesai
        FROM magang m
        JOIN mahasiswa mh ON mh.userId = m.mahasiswaId
        JOIN lowongan l ON l.id = m.lowonganId
        JOIN mitra mt ON mt.userId = l.mitraId
        WHERE m.dosenId = :dosenId
        ORDER BY mt.namaPerusahaan ASC, mh.nama ASC
        """
    )
    fun observeBimbingan(dosenId: Long): Flow<List<BimbinganItem>>

    // LEFT JOIN: mahasiswa tanpa laporan/nilai tetap muncul, kolomnya null
    @Query(
        """
        SELECT m.id AS magangId,
               mh.nama AS namaMahasiswa,
               mh.nim AS nim,
               mt.namaPerusahaan AS namaPerusahaan,
               l.tglMulai AS tglMulai,
               l.tglSelesai AS tglSelesai,
               (lp.id IS NOT NULL) AS sudahUnggahLaporan,
               pd.nilaiAkademik AS nilaiDosen,
               (pm.kedisiplinan + pm.kerjaSama + pm.keterampilan + pm.hasilKerja) / 4.0 AS nilaiMitra,
               lp.statusDosen AS statusReviewDosen
        FROM magang m
        JOIN mahasiswa mh ON mh.userId = m.mahasiswaId
        JOIN lowongan l ON l.id = m.lowonganId
        JOIN mitra mt ON mt.userId = l.mitraId
        LEFT JOIN laporan lp ON lp.magangId = m.id
        LEFT JOIN penilaian_dosen pd ON pd.magangId = m.id
        LEFT JOIN penilaian_mitra pm ON pm.magangId = m.id
        WHERE m.dosenId = :dosenId
        ORDER BY mh.nama ASC
        """
    )
    fun observePenilaian(dosenId: Long): Flow<List<PenilaianDosenItem>>

    @Query(SQL_DETAIL_PENILAIAN)
    fun observeDetailPenilaian(magangId: Long, dosenId: Long): Flow<DetailPenilaianItem?>

    @Query(SQL_DETAIL_PENILAIAN)
    suspend fun getDetailPenilaian(magangId: Long, dosenId: Long): DetailPenilaianItem?

    // Tanggal berformat yyyy-MM-dd, jadi perbandingan teks (<, >=) sama dengan perbandingan tanggal.
    // NOT EXISTS = belum ada baris di penilaian_dosen untuk magang ini.
    @Query(
        """
        SELECT m.id AS magangId,
               m.dosenId AS dosenId,
               mh.nama AS namaMahasiswa,
               l.tglSelesai AS tglSelesai
        FROM magang m
        JOIN mahasiswa mh ON mh.userId = m.mahasiswaId
        JOIN lowongan l ON l.id = m.lowonganId
        WHERE m.dosenId IS NOT NULL
          AND l.tglSelesai < :hariIni
          AND l.tglSelesai >= :batasBawah
          AND NOT EXISTS (SELECT 1 FROM penilaian_dosen pd WHERE pd.magangId = m.id)
        """
    )
    suspend fun getMagangSelesaiBelumDinilai(hariIni: String, batasBawah: String): List<MagangSelesaiItem>

    @Query("SELECT nama FROM dosen WHERE userId = :userId")
    fun observeNama(userId: Long): Flow<String?>

    @Query(
        """
        SELECT m.id AS magangId,
               mh.nama AS namaMahasiswa,
               mt.namaPerusahaan AS namaPerusahaan,
               l.tglMulai AS tglMulai,
               l.tglSelesai AS tglSelesai,
               lp.statusDosen AS statusReviewDosen,
               pd.nilaiAkademik AS nilaiDosen
        FROM magang m
        JOIN mahasiswa mh ON mh.userId = m.mahasiswaId
        JOIN lowongan l ON l.id = m.lowonganId
        JOIN mitra mt ON mt.userId = l.mitraId
        LEFT JOIN laporan lp ON lp.magangId = m.id
        LEFT JOIN penilaian_dosen pd ON pd.magangId = m.id
        WHERE m.dosenId = :dosenId
        ORDER BY mh.nama ASC
        """
    )
    fun observeBeranda(dosenId: Long): Flow<List<BerandaDosenItem>>
}