package com.kel5.magangyuk.data.repository

import android.database.sqlite.SQLiteConstraintException
import com.kel5.magangyuk.data.local.dao.MagangDao
import com.kel5.magangyuk.data.local.dao.PresensiDao
import com.kel5.magangyuk.data.local.entity.PresensiEntity
import com.kel5.magangyuk.util.StatusMagang
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

sealed class HasilPresensi {
    data object Berhasil : HasilPresensi()
    data class Gagal(val pesan: String) : HasilPresensi()
}

class PresensiRepository(
    private val presensiDao: PresensiDao,
    private val magangDao: MagangDao
) {
    private val formatJam = DateTimeFormatter.ofPattern("HH:mm")

    fun observeRiwayat(magangId: Long): Flow<List<PresensiEntity>> =
        presensiDao.observeRiwayat(magangId)

    // presensi hanya selama periode magang, maks 1 kali per hari.
    // Presensi tidak mengubah status yang melibatkan pihak lain, jadi tidak ada notifikasi.
    suspend fun catat(magangId: Long, lokasi: String): HasilPresensi {
        val periode = magangDao.getPeriode(magangId)
            ?: return HasilPresensi.Gagal("Data magang tidak ditemukan")

        val sekarang = LocalDateTime.now()
        val status = StatusMagang.dari(
            LocalDate.parse(periode.tglMulai),
            LocalDate.parse(periode.tglSelesai),
            sekarang.toLocalDate()
        )
        if (status != StatusMagang.AKTIF_BERJALAN) {
            return HasilPresensi.Gagal("Presensi hanya bisa dilakukan selama periode magang")
        }

        return try {
            presensiDao.insert(
                PresensiEntity(
                    magangId = magangId,
                    tanggal = sekarang.toLocalDate().toString(),   // "yyyy-MM-dd"
                    jamHadir = sekarang.format(formatJam),         // "HH:mm"
                    lokasi = lokasi
                )
            )
            HasilPresensi.Berhasil
        } catch (e: SQLiteConstraintException) {
            // Index unik (magangId, tanggal) menolak presensi kedua di hari yang sama
            HasilPresensi.Gagal("Kamu sudah presensi hari ini")
        }
    }
}