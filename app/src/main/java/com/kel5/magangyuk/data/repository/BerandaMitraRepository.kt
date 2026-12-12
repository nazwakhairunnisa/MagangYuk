package com.kel5.magangyuk.data.repository

import com.kel5.magangyuk.data.local.dao.LamaranDao
import com.kel5.magangyuk.data.local.dao.LowonganDao
import com.kel5.magangyuk.data.local.dao.MagangDao
import com.kel5.magangyuk.data.local.dao.MagangMitraItem
import com.kel5.magangyuk.data.local.dao.MitraDao
import com.kel5.magangyuk.data.local.entity.StatusLamaran
import com.kel5.magangyuk.data.local.model.PelamarItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

// Semua data yang dibutuhkan satu layar Beranda Mitra, dibungkus jadi satu objek.
data class BerandaMitraData(
    val lowonganAktif: Int,
    val pelamarBaru: Int,
    val magangAktif: Int,
    val daftarPelamarBaru: List<PelamarItem>,      // maks 5
    val daftarMagangAktif: List<MagangMitraItem>,  // maks 5
    val namaPerusahaan: String = ""                // tampil di bawah judul "Beranda"
)

class BerandaMitraRepository(
    private val lowonganDao: LowonganDao,
    private val lamaranDao: LamaranDao,
    private val magangDao: MagangDao,
    private val mitraDao: MitraDao,
    // dipakai ulang supaya aturan "Aktif/Tutup" sama persis dengan menu Lowongan
    private val lowonganRepository: LowonganRepository
) {

    fun observeBeranda(mitraId: Long): Flow<BerandaMitraData> {
        val hariIni = LocalDate.now()
        val hariIniTeks = hariIni.toString() // format "yyyy-MM-dd"

        // 1) Lowongan Aktif: hitung status tiap lowongan, ambil yang AKTIF
        val lowonganAktif = lowonganDao.observeByMitra(mitraId).map { daftar ->
            daftar.count {
                lowonganRepository.hitungStatus(it.lowongan, it.terisi, hariIni) == StatusLowongan.AKTIF
            }
        }

        // 2) Dua angka dari query yang tadi kita tambah di DAO
        val pelamarBaru = lamaranDao.observeJumlahPelamarBaru(mitraId)
        val magangAktif = magangDao.observeJumlahMagangAktif(mitraId, hariIniTeks)

        // 3) Dua daftar singkat: pakai ulang query yang sudah ada, saring di sini
        val daftarPelamar = lamaranDao.observePelamarByMitra(mitraId, null).map { daftar ->
            daftar.filter { it.status == StatusLamaran.MENUNGGU }.take(5) // sudah urut terbaru
        }
        val daftarMagang = magangDao.observeMagangByMitra(mitraId).map { daftar ->
            daftar.filter { sedangBerjalan(it.tglMulai, it.tglSelesai, hariIni) }.take(5)
        }

        // 4) Nama perusahaan: findByUserId itu suspend (sekali ambil, bukan Flow),
        // jadi dibungkus flow { } supaya bisa digabung dengan aliran lain.
        val namaPerusahaan = flow {
            emit(mitraDao.findByUserId(mitraId)?.namaPerusahaan ?: "")
        }

        // combine hanya menerima sampai 5 aliran sekaligus, jadi kita gabung dua tahap:
        // tahap 1 menggabung lima data utama, tahap 2 menempelkan nama perusahaan.
        val dataUtama = combine(
            lowonganAktif, pelamarBaru, magangAktif, daftarPelamar, daftarMagang
        ) { la, pb, ma, dp, dm ->
            BerandaMitraData(la, pb, ma, dp, dm)
        }
        return combine(dataUtama, namaPerusahaan) { data, nama ->
            data.copy(namaPerusahaan = nama)
        }
    }

    private fun sedangBerjalan(mulai: String, selesai: String, hariIni: LocalDate): Boolean {
        val m = runCatching { LocalDate.parse(mulai) }.getOrNull() ?: return false
        val s = runCatching { LocalDate.parse(selesai) }.getOrNull() ?: return false
        return !hariIni.isBefore(m) && !hariIni.isAfter(s)
    }
}