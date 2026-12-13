package com.kel5.magangyuk.ui.dosen.penilaian

object DosenPenilaianRoutes {
    const val ARG_MAGANG_ID = "id"
    const val ARG_BUKA_FORM = "beriNilai"

    const val DETAIL = "dosen/penilaian/detail/{$ARG_MAGANG_ID}?$ARG_BUKA_FORM={$ARG_BUKA_FORM}"

    fun detail(magangId: Long, bukaFormNilai: Boolean = false) =
        "dosen/penilaian/detail/$magangId?$ARG_BUKA_FORM=$bukaFormNilai"
}