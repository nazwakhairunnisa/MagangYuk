package com.kel5.magangyuk.util

import java.math.BigDecimal
import java.math.RoundingMode

// Satu-satunya tempat rumus nilai. Mitra, dosen, dan mahasiswa memakai file ini.
object NilaiCalculator {
    const val BOBOT_MITRA = 0.6
    const val BOBOT_DOSEN = 0.4

    // Nilai mitra = rata-rata 4 aspek
    fun rataMitra(kedisiplinan: Int, kerjaSama: Int, keterampilan: Int, hasilKerja: Int): Double =
        (kedisiplinan + kerjaSama + keterampilan + hasilKerja) / 4.0

    // Nilai akhir dihitung dari rata-rata mitra yang belum dibulatkan
    fun nilaiAkhir(nilaiMitra: Double, nilaiDosen: Double): Double =
        BOBOT_MITRA * nilaiMitra + BOBOT_DOSEN * nilaiDosen

    // Maksimal 2 desimal, nol di belakang dibuang: 90.0 -> "90", 88.75 -> "88,75"
    fun format(nilai: Double): String =
        BigDecimal.valueOf(nilai)
            .setScale(2, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
            .replace('.', ',')
}