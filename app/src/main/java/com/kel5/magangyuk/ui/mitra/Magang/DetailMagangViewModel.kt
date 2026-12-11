package com.kel5.magangyuk.ui.mitra.magang

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kel5.magangyuk.MagangYukApp
import com.kel5.magangyuk.data.local.dao.MagangDetailItem
import com.kel5.magangyuk.data.local.entity.LaporanEntity
import com.kel5.magangyuk.data.local.entity.LogbookEntity
import com.kel5.magangyuk.data.local.entity.PresensiEntity
import com.kel5.magangyuk.data.repository.HasilReview
import com.kel5.magangyuk.data.repository.MagangDetailRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DetailMagangUiState(
    val detail: MagangDetailItem? = null,
    val presensi: List<PresensiEntity> = emptyList(),
    val logbook: List<LogbookEntity> = emptyList(),
    val laporan: LaporanEntity? = null,
    val loading: Boolean = true
)

class DetailMagangViewModel(
    private val repository: MagangDetailRepository,
    private val magangId: Long
) : ViewModel() {

    // combine: tiap kali salah satu dari empat sumber data berubah,
    // keempatnya digabung ulang jadi satu state untuk layar
    val uiState: StateFlow<DetailMagangUiState> = combine(
        repository.observeDetail(magangId),
        repository.observePresensi(magangId),
        repository.observeLogbook(magangId),
        repository.observeLaporan(magangId)
    ) { detail, presensi, logbook, laporan ->
        DetailMagangUiState(
            detail = detail,
            presensi = presensi,
            logbook = logbook,
            laporan = laporan,
            loading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DetailMagangUiState())

    // viewModelScope.launch: jalankan di coroutine, hasilnya dikirim balik lewat callback
    fun setujui(catatan: String, onSelesai: (HasilReview) -> Unit) {
        viewModelScope.launch {
            onSelesai(repository.setujuiLaporan(magangId, catatan.ifBlank { null }))
        }
    }

    fun revisi(catatan: String, onSelesai: (HasilReview) -> Unit) {
        viewModelScope.launch {
            onSelesai(repository.revisiLaporan(magangId, catatan))
        }
    }
}

class DetailMagangViewModelFactory(
    private val app: MagangYukApp,
    private val magangId: Long
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        DetailMagangViewModel(app.magangDetailRepository, magangId) as T
}