package com.kel5.magangyuk.data.repository

import androidx.room.withTransaction
import com.kel5.magangyuk.data.local.AppDatabase
import com.kel5.magangyuk.data.local.dao.BerandaDosenItem
import com.kel5.magangyuk.data.local.dao.PenilaianDosenItem
import com.kel5.magangyuk.data.local.entity.TipeNotifikasi
import com.kel5.magangyuk.util.AturanPenilaianDosen
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class PenilaianDosenRepository(
    private val database: AppDatabase,
    private val notifikasiRepository: NotifikasiRepository
) {
    private val dosenDao = database.dosenDao()

    fun observePenilaian(dosenId: Long): Flow<List<PenilaianDosenItem>> =
        dosenDao.observePenilaian(dosenId)

    fun observeNamaDosen(dosenId: Long): Flow<String?> = dosenDao.observeNama(dosenId)

    fun observeBeranda(dosenId: Long): Flow<List<BerandaDosenItem>> =
        dosenDao.observeBeranda(dosenId)

    // Dicek saat data dimuat (bukan background job). Aman dipanggil berkali-kali:
    // kirimSekali melewati kombinasi (userId, tipe, refId) yang sudah pernah dikirim.
    suspend fun periksaMagangSelesai() {
        val hariIni = LocalDate.now()
        // Jendela nilai dosen = selesai + 14 hari, jadi yang selesai lebih dari 14 hari lalu diabaikan
        val batasBawah = hariIni.minusDays(AturanPenilaianDosen.JENDELA_NILAI_DOSEN_HARI)

        database.withTransaction {
            dosenDao.getMagangSelesaiBelumDinilai(hariIni.toString(), batasBawah.toString())
                .forEach { m ->
                    val batasNilai = AturanPenilaianDosen.batasNilai(LocalDate.parse(m.tglSelesai))
                    notifikasiRepository.kirimSekali(
                        userId = m.dosenId,
                        tipe = TipeNotifikasi.MAGANG_SELESAI,
                        judul = "Magang selesai",
                        pesan = "Magang ${m.namaMahasiswa} selesai. Beri nilai sebelum ${tanggalPendek(batasNilai)}.",
                        refId = m.magangId
                    )
                }
        }
    }

    private fun tanggalPendek(tgl: LocalDate): String {
        val bulan = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agt", "Sep", "Okt", "Nov", "Des")
        return "${tgl.dayOfMonth} ${bulan[tgl.monthValue - 1]} ${tgl.year}"
    }
}