package com.kel5.magangyuk.ui.mahasiswa.presensi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kel5.magangyuk.data.local.dao.MagangSayaItem
import com.kel5.magangyuk.data.local.entity.PresensiEntity
import com.kel5.magangyuk.data.repository.HasilPresensi
import com.kel5.magangyuk.data.repository.MagangRepository
import com.kel5.magangyuk.data.repository.PresensiRepository
import com.kel5.magangyuk.util.HasilLokasi
import com.kel5.magangyuk.util.LocationProvider
import com.kel5.magangyuk.util.StatusMagang
import com.kel5.magangyuk.util.TanggalFormat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class RiwayatPresensiUi(
    val id: Long,
    val tanggalText: String,   // "14 Agt 2026"
    val jam: String,           // "08:03"
    val lokasi: String
)

data class PresensiUiState(
    val memuat: Boolean = true,
    val magangId: Long? = null,
    val namaPerusahaan: String = "",
    val jamHariIni: String? = null,   // "08.02", terisi kalau sudah presensi hari ini
    val tanggalHariIniText: String = "",
    val statusMagang: StatusMagang? = null,
    val sudahHadir: Boolean = false,
    val lokasiHariIni: String? = null,
    val riwayat: List<RiwayatPresensiUi> = emptyList(),
    val memproses: Boolean = false,   // true saat mencari lokasi / menyimpan
    val pesan: String? = null         // tampil sekali sebagai Toast
) {
    // Tombol aktif hanya kalau: ada magang, sedang berjalan, belum hadir, tidak sedang memproses
    val bisaPresensi: Boolean
        get() = magangId != null &&
                statusMagang == StatusMagang.AKTIF_BERJALAN &&
                !sudahHadir && !memproses
}

class PresensiViewModel(
    magangRepository: MagangRepository,
    private val presensiRepository: PresensiRepository,
    private val locationProvider: LocationProvider,
    mahasiswaId: Long
) : ViewModel() {

    // Bungkus data dari database, dan state aksi yang hanya hidup di ViewModel
    private data class DataPresensi(val magang: MagangSayaItem?, val riwayat: List<PresensiEntity>)
    private data class Aksi(val memproses: Boolean = false, val pesan: String? = null)

    private val aksi = MutableStateFlow(Aksi())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val data = magangRepository.observeMagangSaya(mahasiswaId)
        .flatMapLatest { magang ->
            if (magang == null) flowOf(DataPresensi(null, emptyList()))
            else presensiRepository.observeRiwayat(magang.id).map { DataPresensi(magang, it) }
        }

    val uiState: StateFlow<PresensiUiState> = combine(data, aksi) { d, a ->
        val hariIni = LocalDate.now()
        val magang = d.magang
        val presensiHariIni = d.riwayat.firstOrNull { it.tanggal == hariIni.toString() }

        PresensiUiState(
            memuat = false,
            magangId = magang?.id,
            namaPerusahaan = magang?.namaPerusahaan.orEmpty(),
            tanggalHariIniText = TanggalFormat.lengkap(hariIni),
            statusMagang = magang?.let {
                StatusMagang.dari(LocalDate.parse(it.tglMulai), LocalDate.parse(it.tglSelesai), hariIni)
            },
            sudahHadir = presensiHariIni != null,
            lokasiHariIni = presensiHariIni?.lokasi,
            jamHariIni = presensiHariIni?.jamHadir?.replace(':', '.'),
            riwayat = d.riwayat.map {
                RiwayatPresensiUi(
                    id = it.id,
                    tanggalText = TanggalFormat.lengkap(LocalDate.parse(it.tanggal)),
                    jam = it.jamHadir.replace(':', '.'),
                    lokasi = it.lokasi
                )
            },
            memproses = a.memproses,
            pesan = a.pesan
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PresensiUiState())

    // Dipanggil layar SETELAH izin lokasi dipastikan diberikan
    fun onPresensiClick() {
        val state = uiState.value
        val magangId = state.magangId ?: return
        if (!state.bisaPresensi) return   // cegah tap ganda

        aksi.update { it.copy(memproses = true) }

        viewModelScope.launch {
            val pesan = try {
                when (val lokasi = locationProvider.ambilLokasi()) {
                    is HasilLokasi.Berhasil ->
                        when (val hasil = presensiRepository.catat(magangId, lokasi.teks)) {
                            HasilPresensi.Berhasil -> "Presensi tercatat. Semangat magangnya!"
                            is HasilPresensi.Gagal -> hasil.pesan
                        }
                    HasilLokasi.IzinDitolak -> "Izin lokasi diperlukan untuk presensi"
                    HasilLokasi.LokasiMati -> "Aktifkan lokasi untuk absen"
                    HasilLokasi.Gagal -> "Lokasi belum ditemukan. Coba lagi di tempat terbuka."
                }
            } catch (e: CancellationException) {
                throw e   // pembatalan coroutine harus diteruskan, bukan ditelan
            } catch (e: Exception) {
                "Terjadi kesalahan. Coba lagi."
            }
            aksi.value = Aksi(pesan = pesan)   // memproses selesai
        }
    }

    // Dipanggil layar kalau user menolak dialog izin lokasi
    fun onIzinDitolak() {
        aksi.update { it.copy(pesan = "Izin lokasi diperlukan untuk presensi") }
    }

    fun onPesanDibaca() {
        aksi.update { it.copy(pesan = null) }
    }

    companion object {
        fun factory(
            magangRepository: MagangRepository,
            presensiRepository: PresensiRepository,
            locationProvider: LocationProvider,
            mahasiswaId: Long
        ) = viewModelFactory {
            initializer {
                PresensiViewModel(magangRepository, presensiRepository, locationProvider, mahasiswaId)
            }
        }
    }
}