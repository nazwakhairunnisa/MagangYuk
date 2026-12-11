package com.kel5.magangyuk.ui.mitra.magang

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kel5.magangyuk.MagangYukApp
import com.kel5.magangyuk.data.local.dao.MagangMitraItem
import com.kel5.magangyuk.data.repository.MagangRepository
import com.kel5.magangyuk.data.session.SessionManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class MagangMitraUiState(
    val items: List<MagangMitraItem> = emptyList(),
    val loading: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class MagangMitraViewModel(
    repository: MagangRepository,
    sessionManager: SessionManager
) : ViewModel() {

    val uiState: StateFlow<MagangMitraUiState> = sessionManager.session
        .flatMapLatest { session ->
            if (session == null) flowOf(emptyList())
            else repository.observeMagangByMitra(session.userId)
        }
        .map { MagangMitraUiState(items = it, loading = false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MagangMitraUiState())
}

class MagangMitraViewModelFactory(
    private val app: MagangYukApp
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        MagangMitraViewModel(app.magangRepository, app.sessionManager) as T
}