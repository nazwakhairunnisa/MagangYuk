package com.kel5.magangyuk.ui.dosen.bimbingan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kel5.magangyuk.data.local.dao.BimbinganItem
import com.kel5.magangyuk.data.repository.BimbinganRepository
import com.kel5.magangyuk.util.StatusMagang
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

// Satu kartu mahasiswa
data class BimbinganUiItem(
    val magangId: Long,
    val nama: String,
    val nim: String,
    val prodi: String,
    val status: StatusMagang
)

// Satu kelompok = satu perusahaan + mahasiswanya
data class BimbinganGrup(
    val namaPerusahaan: String,
    val mahasiswa: List<BimbinganUiItem>
)

data class BimbinganUiState(
    val memuat: Boolean = true,
    val grup: List<BimbinganGrup> = emptyList()
)

class BimbinganViewModel(
    repository: BimbinganRepository,
    dosenId: Long
) : ViewModel() {

    val uiState: StateFlow<BimbinganUiState> = repository.observeBimbingan(dosenId)
        .map { daftar -> BimbinganUiState(memuat = false, grup = daftar.keGrup()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000), // berhenti 5 detik setelah layar ditutup
            initialValue = BimbinganUiState()
        )

    companion object {
        fun factory(repository: BimbinganRepository, dosenId: Long) = viewModelFactory {
            initializer { BimbinganViewModel(repository, dosenId) }
        }
    }
}

// groupBy menjaga urutan dari query (sudah ORDER BY perusahaan, nama)
private fun List<BimbinganItem>.keGrup(): List<BimbinganGrup> =
    groupBy { it.namaPerusahaan }
        .map { (perusahaan, daftar) ->
            BimbinganGrup(perusahaan, daftar.map { it.keUi() })
        }

private fun BimbinganItem.keUi() = BimbinganUiItem(
    magangId = magangId,
    nama = namaMahasiswa,
    nim = nim,
    prodi = prodi,
    // Status tidak disimpan di database, dihitung dari tanggal
    status = StatusMagang.dari(LocalDate.parse(tglMulai), LocalDate.parse(tglSelesai))
)