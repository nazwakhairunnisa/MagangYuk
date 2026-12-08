package com.kel5.magangyuk.data.repository

import com.kel5.magangyuk.data.local.dao.PenilaianDao
import com.kel5.magangyuk.data.local.entity.PenilaianDosenEntity
import com.kel5.magangyuk.data.local.entity.PenilaianMitraEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

// Dua penilaian yang sifatnya terpisah. Masing-masing bisa null (belum dikirim).
data class DataPenilaian(
    val mitra: PenilaianMitraEntity?,
    val dosen: PenilaianDosenEntity?
)

class PenilaianRepository(private val dao: PenilaianDao) {

    // combine: tunggu dua aliran, lalu gabungkan. Kalau salah satu berubah, hasil gabungan dikirim ulang.
    fun observe(magangId: Long): Flow<DataPenilaian> =
        combine(dao.observeMitra(magangId), dao.observeDosen(magangId)) { mitra, dosen ->
            DataPenilaian(mitra, dosen)
        }
}