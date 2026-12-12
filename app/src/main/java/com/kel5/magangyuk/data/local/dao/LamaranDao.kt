package com.kel5.magangyuk.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.kel5.magangyuk.data.local.entity.LamaranEntity
import com.kel5.magangyuk.data.local.entity.StatusLamaran
import kotlinx.coroutines.flow.Flow
import com.kel5.magangyuk.data.local.model.PelamarItem

@Dao
interface LamaranDao {

    // Sudah pernah melamar lowongan ini? (status apa pun, sesuai aturan "tidak boleh dobel")
    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM lamaran
            WHERE mahasiswaId = :mahasiswaId AND lowonganId = :lowonganId
        )
        """
    )
    suspend fun sudahMelamar(mahasiswaId: Long, lowonganId: Long): Boolean

    // Lamaran aktif = MENUNGGU atau DITERIMA (tawaran belum dikonfirmasi).
    // DIKONFIRMASI tidak dihitung karena sudah jadi magang.
    @Query(
        """
        SELECT COUNT(*) FROM lamaran
        WHERE mahasiswaId = :mahasiswaId AND status IN ('MENUNGGU', 'DITERIMA')
        """
    )
    suspend fun countAktif(mahasiswaId: Long): Int

    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM lamaran
            WHERE mahasiswaId = :mahasiswaId AND lowonganId = :lowonganId
        )
        """
    )
    fun observeSudahMelamar(mahasiswaId: Long, lowonganId: Long): Flow<Boolean>

    @Query(
        """
        SELECT COUNT(*) FROM lamaran
        WHERE mahasiswaId = :mahasiswaId AND status IN ('MENUNGGU', 'DITERIMA')
        """
    )
    fun observeCountAktif(mahasiswaId: Long): Flow<Int>

    // Mengembalikan id lamaran baru. Kalau (mahasiswaId, lowonganId) sudah ada,
    // Room melempar SQLiteConstraintException karena index unik di entity.
    @Insert
    suspend fun insert(lamaran: LamaranEntity): Long

    // INNER JOIN: sambungkan lamaran -> lowongan (ambil posisi) -> mitra (ambil nama PT).
    @Query(
        """
        SELECT l.id AS id,
               lw.posisi AS posisi,
               m.namaPerusahaan AS namaPerusahaan,
               l.tglKirim AS tglKirim,
               l.status AS status,
               l.tglDiterima AS tglDiterima
        FROM lamaran l
        INNER JOIN lowongan lw ON lw.id = l.lowonganId
        INNER JOIN mitra m ON m.userId = lw.mitraId
        WHERE l.mahasiswaId = :mahasiswaId
        ORDER BY l.tglKirim DESC
        """
    )
    fun observeLamaranSaya(mahasiswaId: Long): Flow<List<LamaranItem>>

    // Satu lamaran lengkap dengan id mitra + nama PT (buat validasi dan isi notifikasi)
    @Query(
        """
        SELECT l.id AS id, l.mahasiswaId AS mahasiswaId, l.lowonganId AS lowonganId,
               lw.mitraId AS mitraId, lw.posisi AS posisi,
               m.namaPerusahaan AS namaPerusahaan,
               l.status AS status, l.tglDiterima AS tglDiterima
        FROM lamaran l
        INNER JOIN lowongan lw ON lw.id = l.lowonganId
        INNER JOIN mitra m ON m.userId = lw.mitraId
        WHERE l.id = :lamaranId
        """
    )
    suspend fun getTawaranInfo(lamaranId: Long): TawaranInfo?

    @Query("UPDATE lamaran SET status = :status WHERE id = :lamaranId")
    suspend fun updateStatus(lamaranId: Long, status: StatusLamaran)

    // Batalkan lamaran aktif lain milik mahasiswa yang sama (kecuali yang baru diterima)
    @Query(
        """
        UPDATE lamaran SET status = 'DIBATALKAN'
        WHERE mahasiswaId = :mahasiswaId AND id != :kecualiId
          AND status IN ('MENUNGGU', 'DITERIMA')
        """
    )
    suspend fun batalkanAktifLain(mahasiswaId: Long, kecualiId: Long): Int

    // Semua tawaran (semua mahasiswa) yang tglDiterima-nya sudah lewat batas
    @Query(
        """
        SELECT l.id AS id, l.mahasiswaId AS mahasiswaId, l.lowonganId AS lowonganId,
               lw.mitraId AS mitraId, lw.posisi AS posisi,
               m.namaPerusahaan AS namaPerusahaan,
               l.status AS status, l.tglDiterima AS tglDiterima
        FROM lamaran l
        INNER JOIN lowongan lw ON lw.id = l.lowonganId
        INNER JOIN mitra m ON m.userId = lw.mitraId
        WHERE l.status = 'DITERIMA' AND l.tglDiterima IS NOT NULL AND l.tglDiterima <= :batas
        """
    )
    suspend fun getTawaranKedaluwarsa(batas: Long): List<TawaranInfo>

    // Daftar pelamar untuk satu mitra, terbaru di atas.
    // lowonganId = null -> semua lowongan milik mitra (filter dropdown "Semua")
    @Query(
        """
        SELECT la.id AS lamaranId, la.lowonganId AS lowonganId, la.mahasiswaId AS mahasiswaId,
               m.nama AS nama, m.nim AS nim, m.prodi AS prodi,
               m.fakultas AS fakultas, m.email AS email,
               lo.posisi AS posisi,
               la.telepon AS telepon, la.tglKirim AS tglKirim,
               la.tglDiterima AS tglDiterima, la.status AS status,
               la.cvPath AS cvPath, la.ktmPath AS ktmPath
        FROM lamaran la
        INNER JOIN mahasiswa m ON m.userId = la.mahasiswaId
        INNER JOIN lowongan lo ON lo.id = la.lowonganId
        WHERE lo.mitraId = :mitraId
          AND (:lowonganId IS NULL OR la.lowonganId = :lowonganId)
        ORDER BY la.tglKirim DESC
        """
    )
    fun observePelamarByMitra(mitraId: Long, lowonganId: Long?): Flow<List<PelamarItem>>

    // Satu lamaran apa adanya, dipakai Repository untuk cek lowongan dan penerima notifikasi
    @Query("SELECT * FROM lamaran WHERE id = :id")
    suspend fun getById(id: Long): LamaranEntity?

    // Mitra menekan Terima: status jadi DITERIMA, catat waktu untuk hitung batas 3 hari.
    // Hanya jalan kalau status masih MENUNGGU. Return = jumlah baris yang berubah (1 atau 0).
    @Query(
        """
        UPDATE lamaran SET status = 'DITERIMA', tglDiterima = :waktu
        WHERE id = :id AND status = 'MENUNGGU'
        """
    )
    suspend fun terima(id: Long, waktu: Long): Int

    // Mitra menekan Tolak. Syarat MENUNGGU sama seperti di atas.
    @Query("UPDATE lamaran SET status = 'DITOLAK' WHERE id = :id AND status = 'MENUNGGU'")
    suspend fun tolak(id: Long): Int

    @Query(
        """
        SELECT la.id AS lamaranId, la.lowonganId AS lowonganId, la.mahasiswaId AS mahasiswaId,
               m.nama AS nama, m.nim AS nim, m.prodi AS prodi,
               m.fakultas AS fakultas, m.email AS email,
               lo.posisi AS posisi,
               la.telepon AS telepon, la.tglKirim AS tglKirim,
               la.tglDiterima AS tglDiterima, la.status AS status,
               la.cvPath AS cvPath, la.ktmPath AS ktmPath
        FROM lamaran la
        INNER JOIN mahasiswa m ON m.userId = la.mahasiswaId
        INNER JOIN lowongan lo ON lo.id = la.lowonganId
        WHERE la.id = :lamaranId AND lo.mitraId = :mitraId
        """
    )
    fun observePelamarById(mitraId: Long, lamaranId: Long): Flow<PelamarItem?>

    // BARU (Beranda Mitra): jumlah pelamar baru = lamaran MENUNGGU di lowongan milik mitra ini.
    // Pakai Flow supaya angka di Beranda ikut berubah otomatis saat ada lamaran baru.
    @Query(
        """
        SELECT COUNT(*) FROM lamaran
        INNER JOIN lowongan ON lowongan.id = lamaran.lowonganId
        WHERE lowongan.mitraId = :mitraId AND lamaran.status = 'MENUNGGU'
        """
    )
    fun observeJumlahPelamarBaru(mitraId: Long): Flow<Int>
}