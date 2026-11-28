package com.kel5.magangyuk.ui.mahasiswa.lamaran

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kel5.magangyuk.data.local.dao.LamaranItem
import com.kel5.magangyuk.data.local.entity.StatusLamaran
import com.kel5.magangyuk.data.repository.LamaranRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.ZoneId

// Batas konfirmasi tawaran (spesifikasi: 3 hari). Nanti dipindah ke data/repository
// saat kita mengerjakan cek kedaluwarsa.
private const val BATAS_KONFIRMASI_HARI = 3
private const val SATU_HARI_MS = 24L * 60 * 60 * 1000

// Chip filter. Sesuai spesifikasi D.5: Lainnya = Dibatalkan + Kedaluwarsa.
enum class FilterLamaran(val label: String) {
    SEMUA("Semua"),
    MENUNGGU("Menunggu"),
    DITERIMA("Diterima"),
    DITOLAK("Ditolak"),
    LAINNYA("Lainnya");

    fun cocok(status: StatusLamaran): Boolean = when (this) {
        SEMUA -> true
        MENUNGGU -> status == StatusLamaran.MENUNGGU
        // Asumsi: yang sudah Dikonfirmasi ikut tab "Diterima" (spesifikasi tidak menyebut)
        DITERIMA -> status == StatusLamaran.DITERIMA || status == StatusLamaran.DIKONFIRMASI
        DITOLAK -> status == StatusLamaran.DITOLAK
        LAINNYA -> status == StatusLamaran.DIBATALKAN || status == StatusLamaran.KEDALUWARSA
    }
}

// Versi siap tampil dari LamaranItem
data class LamaranUiItem(
    val id: Long,
    val posisi: String,
    val namaPerusahaan: String,
    val tglKirimText: String,       // "8 Agt 2026"
    val status: StatusLamaran,
    val sisaHari: Int?              // hanya terisi untuk status DITERIMA (tawaran)
)

data class LamaranUiState(
    val memuat: Boolean = true,
    val filter: FilterLamaran = FilterLamaran.SEMUA,
    val semua: List<LamaranUiItem> = emptyList()
) {
    // Dihitung dari data, bukan disimpan, supaya tidak mungkin tidak sinkron
    val tampil: List<LamaranUiItem> get() = semua.filter { filter.cocok(it.status) }
    val jumlahAktif: Int
        get() = semua.count {
            it.status == StatusLamaran.MENUNGGU || it.status == StatusLamaran.DITERIMA
        }
}

class LamaranViewModel(
    repository: LamaranRepository,
    mahasiswaId: Long
) : ViewModel() {

    private val filter = MutableStateFlow(FilterLamaran.SEMUA)

    // combine: tiap kali data Room ATAU filter berubah, blok ini jalan ulang.
    // stateIn: ubah Flow biasa jadi StateFlow yang selalu punya nilai terakhir.
    // WhileSubscribed(5_000): berhenti mengamati 5 detik setelah layar ditinggalkan.
    val uiState: StateFlow<LamaranUiState> = combine(
        repository.observeLamaranSaya(mahasiswaId),
        filter
    ) { daftar, f ->
        val sekarang = System.currentTimeMillis()
        LamaranUiState(
            memuat = false,
            filter = f,
            semua = daftar.map { it.keUi(sekarang) }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LamaranUiState())

    fun onFilterChange(baru: FilterLamaran) {
        filter.value = baru
    }

    companion object {
        fun factory(repository: LamaranRepository, mahasiswaId: Long) = viewModelFactory {
            initializer { LamaranViewModel(repository, mahasiswaId) }
        }
    }
}

private fun LamaranItem.keUi(sekarang: Long) = LamaranUiItem(
    id = id,
    posisi = posisi,
    namaPerusahaan = namaPerusahaan,
    tglKirimText = formatTanggalPendek(tglKirim),
    status = status,
    sisaHari = if (status == StatusLamaran.DITERIMA && tglDiterima != null) {
        hitungSisaHari(tglDiterima, sekarang)
    } else null
)

// Dibulatkan ke atas: sisa 1,2 hari tampil "2 hari". Minimal 0.
private fun hitungSisaHari(tglDiterima: Long, sekarang: Long): Int {
    val batas = tglDiterima + BATAS_KONFIRMASI_HARI * SATU_HARI_MS
    val sisaMs = batas - sekarang
    return if (sisaMs <= 0) 0 else ((sisaMs + SATU_HARI_MS - 1) / SATU_HARI_MS).toInt()
}

private val NAMA_BULAN = listOf(
    "Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agt", "Sep", "Okt", "Nov", "Des"
)

// Ditulis manual (bukan SimpleDateFormat) supaya singkatannya pasti "Agt" seperti di Figma
private fun formatTanggalPendek(millis: Long): String {
    val tgl = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
    return "${tgl.dayOfMonth} ${NAMA_BULAN[tgl.monthValue - 1]} ${tgl.year}"
}