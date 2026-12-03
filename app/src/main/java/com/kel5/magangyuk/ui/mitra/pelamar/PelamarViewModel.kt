package com.kel5.magangyuk.ui.mitra.pelamar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kel5.magangyuk.MagangYukApp
import com.kel5.magangyuk.data.local.entity.StatusLamaran
import com.kel5.magangyuk.data.local.model.PelamarItem
import com.kel5.magangyuk.data.repository.LowonganRepository
import com.kel5.magangyuk.data.repository.PelamarRepository
import com.kel5.magangyuk.data.session.SessionManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// Satu pilihan di dropdown filter lowongan
data class OpsiLowongan(val id: Long, val posisi: String)

data class PelamarUiState(
    val pelamar: List<PelamarItem> = emptyList(),
    val opsiLowongan: List<OpsiLowongan> = emptyList(),
    // null = "Semua lowongan"
    val filterLowonganId: Long? = null,
    val loading: Boolean = true
) {
    // Tiga kartu info di bagian atas layar (dihitung dari daftar yang sedang tampil)
    val masuk: Int get() = pelamar.size
    val menunggu: Int get() = pelamar.count { it.status == StatusLamaran.MENUNGGU }
    val diputuskan: Int get() = pelamar.count {
        it.status == StatusLamaran.DITERIMA ||
                it.status == StatusLamaran.DIKONFIRMASI ||
                it.status == StatusLamaran.DITOLAK
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class PelamarViewModel(
    private val pelamarRepository: PelamarRepository,
    private val lowonganRepository: LowonganRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _state = MutableStateFlow(PelamarUiState())
    val state: StateFlow<PelamarUiState> = _state.asStateFlow()

    // Pilihan dropdown disimpan di sini. Setiap kali berubah, query daftar diganti otomatis.
    private val filterId = MutableStateFlow<Long?>(null)

    init {
        viewModelScope.launch {
            val mitraId = sessionManager.session.first()?.userId ?: return@launch

            // Alur 1: isi dropdown dari lowongan milik mitra ini
            launch {
                lowonganRepository.observeByMitra(mitraId).collect { daftar ->
                    val opsi = daftar.map { OpsiLowongan(it.lowongan.id, it.lowongan.posisi) }
                    _state.update { s -> s.copy(opsiLowongan = opsi) }
                }
            }

            // Alur 2: daftar pelamar. flatMapLatest = kalau filter berubah,
            // berhenti mengamati query lama dan pindah ke query baru.
            filterId
                .flatMapLatest { id -> pelamarRepository.observePelamar(mitraId, id) }
                .collect { daftar ->
                    _state.update { s -> s.copy(pelamar = daftar, loading = false) }
                }
        }
    }

    fun pilihFilter(lowonganId: Long?) {
        filterId.value = lowonganId
        _state.update { s -> s.copy(filterLowonganId = lowonganId) }
    }
}

class PelamarViewModelFactory(
    private val app: MagangYukApp
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        PelamarViewModel(
            app.pelamarRepository,
            app.lowonganRepository,
            app.sessionManager
        ) as T
}