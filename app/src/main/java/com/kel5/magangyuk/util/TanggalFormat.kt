package com.kel5.magangyuk.util

import java.time.LocalDate
import java.time.Period

object TanggalFormat {

    // Ditulis manual supaya singkatannya pasti "Agt" seperti di Figma
    private val BULAN_PENDEK = listOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agt", "Sep", "Okt", "Nov", "Des"
    )

    // 2026-08-01 -> "1 Agt 2026"
    fun pendek(tgl: LocalDate) =
        "${tgl.dayOfMonth} ${BULAN_PENDEK[tgl.monthValue - 1]} ${tgl.year}"

    // Satu tahun: "1 Agt - 30 Sep 2026". Beda tahun: "1 Des 2026 - 28 Feb 2027"
    fun rentang(mulai: LocalDate, selesai: LocalDate): String {
        val awal = if (mulai.year == selesai.year) {
            "${mulai.dayOfMonth} ${BULAN_PENDEK[mulai.monthValue - 1]}"
        } else {
            pendek(mulai)
        }
        return "$awal - ${pendek(selesai)}"
    }

    // Durasi dalam bulan, dibulatkan: sisa 15 hari atau lebih dihitung satu bulan. Minimal 1.
    // plusDays(1) karena tanggal selesai ikut dihitung (1 Agt - 30 Sep = tepat 2 bulan).
    fun durasiBulan(mulai: LocalDate, selesai: LocalDate): Int {
        val p = Period.between(mulai, selesai.plusDays(1))
        val bulan = p.toTotalMonths().toInt() + if (p.days >= 15) 1 else 0
        return bulan.coerceAtLeast(1)
    }
}