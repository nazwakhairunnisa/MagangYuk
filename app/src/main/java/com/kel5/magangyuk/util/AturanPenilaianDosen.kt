package com.kel5.magangyuk.util

import java.time.LocalDate

object AturanPenilaianDosen {

    // Mahasiswa boleh unggah laporan sampai 1 minggu setelah periode selesai
    const val BATAS_UNGGAH_LAPORAN_HARI = 7L

    // Dosen boleh menilai sampai 2 minggu setelah periode magang selesai.
    // Sengaja 7 hari lebih panjang dari batas unggah, supaya laporan yang masuk
    // di hari terakhir tetap punya waktu minimal 7 hari untuk dinilai.
    const val JENDELA_NILAI_DOSEN_HARI = 14L

    fun batasUnggahLaporan(selesai: LocalDate): LocalDate =
        selesai.plusDays(BATAS_UNGGAH_LAPORAN_HARI)

    fun batasNilai(selesai: LocalDate): LocalDate =
        selesai.plusDays(JENDELA_NILAI_DOSEN_HARI)

    // Jendela penilaian dosen: dari tanggal mulai sampai batasNilai (tanggal batas masih dihitung)
    fun dalamJendelaNilai(
        mulai: LocalDate,
        selesai: LocalDate,
        hariIni: LocalDate = LocalDate.now()
    ): Boolean = !hariIni.isBefore(mulai) && !hariIni.isAfter(batasNilai(selesai))
}