package com.kel5.magangyuk.data.local.model

import com.kel5.magangyuk.data.local.entity.StatusLamaran

// Hasil JOIN lamaran + mahasiswa + lowongan.
// Bukan tabel: Room cuma mengisi class ini dari hasil query,
// jadi nama properti harus sama dengan nama kolom (atau alias) di SELECT.
data class PelamarItem(
    val lamaranId: Long,
    val lowonganId: Long,
    val mahasiswaId: Long,
    // dari tabel mahasiswa
    val nama: String,
    val nim: String,
    val prodi: String,
    val fakultas: String,
    val email: String,
    // dari tabel lowongan
    val posisi: String,
    // dari tabel lamaran
    val telepon: String,
    val tglKirim: Long,
    val tglDiterima: Long?,
    val status: StatusLamaran,
    val cvPath: String,
    val ktmPath: String?
)