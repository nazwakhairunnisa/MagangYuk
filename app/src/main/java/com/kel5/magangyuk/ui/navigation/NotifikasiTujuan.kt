package com.kel5.magangyuk.ui.navigation

import com.kel5.magangyuk.data.local.entity.Role
import com.kel5.magangyuk.data.local.entity.TipeNotifikasi
import com.kel5.magangyuk.ui.dosen.penilaian.DosenPenilaianRoutes

// Sisi dosen sudah menuju Detail Penilaian. Sisi mitra dan mahasiswa belum ada layar detailnya,
// jadi masih ke menu induk. Setiap kali detailnya selesai dibuat, ganti baris yang bersangkutan.
// Role ikut dicek karena LAPORAN_DIUNGGAH dikirim ke dosen DAN mitra, tujuannya beda.
// refId = id objek terkait (magangId untuk LAPORAN_* dan MAGANG_SELESAI, lamaranId untuk LAMARAN_*)
fun notifikasiTujuan(role: Role, tipe: TipeNotifikasi, refId: Long? = null): String = when (tipe) {
    // Mitra
    TipeNotifikasi.LAMARAN_BARU,                // TODO: Detail Pelamar
    TipeNotifikasi.TAWARAN_DIKONFIRMASI,
    TipeNotifikasi.TAWARAN_DITOLAK -> Routes.Mitra.PELAMAR

    // Mahasiswa: menu Lamaran
    TipeNotifikasi.LAMARAN_DITERIMA,
    TipeNotifikasi.LAMARAN_DITOLAK,
    TipeNotifikasi.TAWARAN_KEDALUWARSA -> Routes.Mahasiswa.LAMARAN

    // Dosen: Detail Penilaian. Mitra: menu Magang (TODO: Detail Magang)
    TipeNotifikasi.LAPORAN_DIUNGGAH ->
        if (role == Role.DOSEN) detailPenilaianAtauMenu(refId) else Routes.Mitra.MAGANG

    // Mahasiswa: menu Magang (TODO: buka tab Laporan / Penilaian)
    TipeNotifikasi.LAPORAN_DISETUJUI,
    TipeNotifikasi.LAPORAN_REVISI,
    TipeNotifikasi.NILAI_MITRA_TERKIRIM,
    TipeNotifikasi.NILAI_DOSEN_TERKIRIM -> Routes.Mahasiswa.MAGANG

    // Dosen
    TipeNotifikasi.MAGANG_SELESAI -> detailPenilaianAtauMenu(refId)
}

private fun detailPenilaianAtauMenu(refId: Long?): String =
    if (refId != null) DosenPenilaianRoutes.detail(refId) else Routes.Dosen.PENILAIAN