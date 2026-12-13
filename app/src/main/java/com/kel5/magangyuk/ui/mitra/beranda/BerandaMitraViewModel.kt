package com.kel5.magangyuk.ui.mitra.beranda

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kel5.magangyuk.MagangYukApp
import com.kel5.magangyuk.data.repository.BerandaMitraData
import com.kel5.magangyuk.data.repository.BerandaMitraRepository
import com.kel5.magangyuk.data.session.SessionManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// Satu objek yang dibaca layar. data = null selama masih memuat.
data class BerandaMitraUiState(
    val data: BerandaMitraData? = null,
    val loading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class BerandaMitraViewModel(
    repository: BerandaMitraRepository,
    sessionManager: SessionManager
) : ViewModel() {

    // flatMapLatest: kalau sesi berganti (logout / login akun lain), aliran data
    // lama dibuang dan diganti yang baru. Penting karena demo satu HP banyak role.
    val uiState: StateFlow<BerandaMitraUiState> = sessionManager.session
        .flatMapLatest { session ->
            if (session == null) flowOf(BerandaMitraUiState(data = null, loading = false))
            else repository.observeBeranda(session.userId)
                .map { BerandaMitraUiState(data = it, loading = false) }
        }
        // WhileSubscribed(5000): aliran berhenti 5 detik setelah layar ditinggal,
        // jadi hemat baterai tapi nggak reload saat layar diputar.
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BerandaMitraUiState())
}

class BerandaMitraViewModelFactory(
    private val app: MagangYukApp
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        BerandaMitraViewModel(app.berandaMitraRepository, app.sessionManager) as T
}