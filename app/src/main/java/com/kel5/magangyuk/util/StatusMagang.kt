package com.kel5.magangyuk.util

import java.time.LocalDate

// Status magang dihitung dari tanggal, tidak disimpan di database.
enum class StatusMagang {
    BELUM_MULAI, AKTIF_BERJALAN, SELESAI;

    companion object {
        // hariIni dijadikan parameter supaya gampang dites dengan tanggal buatan
        fun dari(
            tglMulai: LocalDate,
            tglSelesai: LocalDate,
            hariIni: LocalDate = LocalDate.now()
        ): StatusMagang = when {
            hariIni.isBefore(tglMulai) -> BELUM_MULAI
            hariIni.isAfter(tglSelesai) -> SELESAI
            else -> AKTIF_BERJALAN   // tanggal mulai dan selesai sama-sama masih dihitung aktif
        }
    }
}