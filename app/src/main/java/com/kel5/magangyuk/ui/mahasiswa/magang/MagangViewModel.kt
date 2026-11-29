package com.kel5.magangyuk.ui.mahasiswa.magang

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kel5.magangyuk.data.local.dao.MagangSayaItem
import com.kel5.magangyuk.data.repository.MagangRepository
import com.kel5.magangyuk.util.SemesterCalculator
import com.kel5.magangyuk.util.StatusMagang
import com.kel5.magangyuk.util.TanggalFormat
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

// Kartu "Presensi Hari Ini". Sementara selalu "belum absen".
// TODO(feature/mhs-presensi): isi dari data presensi hari ini.
data class PresensiHariIniUi(
    val sudahHadir: Boolean = false,
    val lokasi: String? = null
)

// Versi siap tampil dari MagangSayaItem
data class MagangUi(
    val id: Long,
    val posisi: String,
    val namaPerusahaan: String,
    val periodeText: String,      // "1 Agt - 30 Sep 2026 (Durasi 2 Bulan)"
    val pembimbingText: String,   // "Budi Santoso, Divisi Bisnis"
    val dosenText: String,
    val status: StatusMagang,
    val semester: Int?            // hanya terisi saat Aktif Berjalan
)

data class MagangUiState(
    val memuat: Boolean = true,
    val magang: MagangUi? = null,   // null setelah memuat = belum punya magang
    val presensiHariIni: PresensiHariIniUi = PresensiHariIniUi()
)

class MagangViewModel(
    repository: MagangRepository,
    mahasiswaId: Long
) : ViewModel() {

    // map: setiap kali Room mengirim data baru, ubah jadi UiState.
    // stateIn: ubah Flow biasa jadi StateFlow yang selalu punya nilai terakhir,
    // berhenti 5 detik setelah layar tidak dilihat (hemat resource).
    val uiState: StateFlow<MagangUiState> = repository.observeMagangSaya(mahasiswaId)
        .map { item ->
            MagangUiState(memuat = false, magang = item?.keUi(LocalDate.now()))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MagangUiState())

    companion object {
        fun factory(repository: MagangRepository, mahasiswaId: Long) = viewModelFactory {
            initializer { MagangViewModel(repository, mahasiswaId) }
        }
    }
}

private fun MagangSayaItem.keUi(hariIni: LocalDate): MagangUi {
    val mulai = LocalDate.parse(tglMulai)       // format "yyyy-MM-dd" (ISO)
    val selesai = LocalDate.parse(tglSelesai)
    val status = StatusMagang.dari(mulai, selesai, hariIni)

    return MagangUi(
        id = id,
        posisi = posisi,
        namaPerusahaan = namaPerusahaan,
        periodeText = "${TanggalFormat.rentang(mulai, selesai)} " +
                "(Durasi ${TanggalFormat.durasiBulan(mulai, selesai)} Bulan)",
        pembimbingText = "$pembimbingLapangan, Divisi $divisi",
        dosenText = namaDosen ?: "belum ditetapkan",
        status = status,
        // Semester hanya ditampilkan saat magang berjalan
        semester = if (status == StatusMagang.AKTIF_BERJALAN) {
            SemesterCalculator.fromNim(nim, hariIni)
        } else null
    )
}