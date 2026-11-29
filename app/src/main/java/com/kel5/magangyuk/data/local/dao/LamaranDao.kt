package com.kel5.magangyuk.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.kel5.magangyuk.data.local.entity.LamaranEntity
import com.kel5.magangyuk.data.local.entity.StatusLamaran
import kotlinx.coroutines.flow.Flow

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
}
