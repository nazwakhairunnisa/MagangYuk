package com.kel5.magangyuk.data.local.dao

import com.kel5.magangyuk.data.local.entity.StatusLamaran

// Hasil gabungan 3 tabel (lamaran + lowongan + mitra) khusus untuk card di menu Lamaran.
// Nama properti sama dengan alias kolom di query (AS id, AS posisi, dst).
data class LamaranItem(
    val id: Long,
    val posisi: String,
    val namaPerusahaan: String,
    val tglKirim: Long,
    val status: StatusLamaran,
    val tglDiterima: Long?
)

// Hasil query getTawaranInfo / getTawaranKedaluwarsa
data class TawaranInfo(
    val id: Long,
    val mahasiswaId: Long,
    val lowonganId: Long,
    val mitraId: Long,
    val posisi: String,
    val namaPerusahaan: String,
    val status: StatusLamaran,
    val tglDiterima: Long?
)