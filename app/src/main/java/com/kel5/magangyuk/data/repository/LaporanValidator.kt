package com.kel5.magangyuk.data.repository

import com.kel5.magangyuk.data.local.entity.LaporanEntity
import com.kel5.magangyuk.data.local.entity.StatusReview
import com.kel5.magangyuk.util.FileTerpilih
import java.time.LocalDate

// Batas ukuran laporan dan batas waktu unggah
const val MAKS_UKURAN_LAPORAN_BYTE = 10L * 1024 * 1024
const val BATAS_HARI_UNGGAH_LAPORAN = 7L   // 1 minggu setelah periode magang selesai

fun validasiJudulLaporan(judul: String): String? =
    if (judul.isBlank()) "Wajib diisi" else null

fun validasiFileLaporan(file: FileTerpilih?): String? = when {
    file == null -> "Wajib diisi"
    !file.isPdf() -> "Laporan harus berformat PDF"   // isPdf() dari LamaranValidator.kt
    file.ukuranByte > MAKS_UKURAN_LAPORAN_BYTE -> "Ukuran laporan maksimal 10 MB"
    else -> null
}

fun validasiFormLaporan(judul: String, file: FileTerpilih?): Map<String, String> {
    val errors = mutableMapOf<String, String>()
    validasiJudulLaporan(judul)?.let { errors["judul"] = it }
    validasiFileLaporan(file)?.let { errors["file"] = it }
    return errors
}

// Boleh unggah sejak magang mulai sampai 1 minggu setelah selesai
fun dalamBatasUnggahLaporan(mulai: LocalDate, selesai: LocalDate, hariIni: LocalDate): Boolean =
    !hariIni.isBefore(mulai) && !hariIni.isAfter(selesai.plusDays(BATAS_HARI_UNGGAH_LAPORAN))

// Unggah ulang hanya boleh kalau ada yang meminta revisi.
// Status mitra hanya dihitung kalau lowongan mewajibkan laporan ke mitra.
fun LaporanEntity.perluRevisi(mitraWajib: Boolean): Boolean =
    statusDosen == StatusReview.REVISI || (mitraWajib && statusMitra == StatusReview.REVISI)