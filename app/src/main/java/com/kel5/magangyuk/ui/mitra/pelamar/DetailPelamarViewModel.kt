package com.kel5.magangyuk.ui.mitra.pelamar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kel5.magangyuk.MagangYukApp
import com.kel5.magangyuk.data.local.model.PelamarItem
import com.kel5.magangyuk.data.repository.HasilKeputusan
import com.kel5.magangyuk.data.repository.PelamarRepository
import com.kel5.magangyuk.data.session.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DetailPelamarState(
    val pelamar: PelamarItem? = null,
    val sisaKuota: Int = 0,
    val totalKuota: Int = 0,
    val loading: Boolean = true,
    val memproses: Boolean = false,
    val pesan: String? = null
)

class DetailPelamarViewModel(
    private val lamaranId: Long,
    private val repository: PelamarRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _state = MutableStateFlow(DetailPelamarState())
    val state: StateFlow<DetailPelamarState> = _state.asStateFlow()

    private var mitraId: Long = 0L

    init {
        viewModelScope.launch {
            mitraId = sessionManager.session.first()?.userId ?: return@launch
            repository.observeDetail(mitraId, lamaranId).collect { item ->
                val (sisa, total) = if (item != null) {
                    repository.hitungSisaKuota(item.lowonganId)
                } else {
                    0 to 0
                }
                _state.update {
                    it.copy(pelamar = item, sisaKuota = sisa, totalKuota = total, loading = false)
                }
            }
        }
    }

    fun terima() = proses { repository.terima(mitraId, lamaranId) to "Pelamar diterima" }

    fun tolak() = proses { repository.tolak(mitraId, lamaranId) to "Pelamar ditolak" }

    fun pesanDibaca() {
        _state.update { it.copy(pesan = null) }
    }

    private fun proses(aksi: suspend () -> Pair<HasilKeputusan, String>) {
        if (_state.value.memproses || mitraId == 0L) return
        _state.update { it.copy(memproses = true) }
        viewModelScope.launch {
            val (hasil, pesanSukses) = aksi()
            val pesan = when (hasil) {
                is HasilKeputusan.Sukses -> pesanSukses
                is HasilKeputusan.KuotaPenuh -> "Kuota penuh"
                is HasilKeputusan.TidakBerlaku -> "Status pelamar sudah berubah"
                is HasilKeputusan.TidakDitemukan -> "Pelamar tidak ditemukan"
            }
            _state.update { it.copy(memproses = false, pesan = pesan) }
        }
    }
}

class DetailPelamarViewModelFactory(
    private val app: MagangYukApp,
    private val lamaranId: Long
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        DetailPelamarViewModel(lamaranId, app.pelamarRepository, app.sessionManager) as T
}