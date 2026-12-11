package com.kel5.magangyuk.ui.mitra.magang

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kel5.magangyuk.MagangYukApp
import com.kel5.magangyuk.data.repository.MagangDetailRepository
import com.kel5.magangyuk.data.repository.PenilaianRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AspekNilai { KEDISIPLINAN, KERJA_SAMA, KETERAMPILAN, HASIL_KERJA }

data class NilaiMitraUiState(
    val namaMahasiswa: String = "",
    val nim: String = "",
    val posisi: String = "",
    // Isian disimpan sebagai teks supaya mudah dipakai TextField
    val kedisiplinan: String = "",
    val kerjaSama: String = "",
    val keterampilan: String = "",
    val hasilKerja: String = "",
    val catatan: String = "",
    val rataRata: Double? = null,
    val sudahAda: Boolean = false,
    val menyimpan: Boolean = false,
    val errorAspek: Set<AspekNilai> = emptySet(),
    val errorCatatan: Boolean = false,
    val pesanError: String? = null
)

class NilaiMitraViewModel(
    private val penilaianRepository: PenilaianRepository,
    private val magangDetailRepository: MagangDetailRepository,
    private val magangId: Long
) : ViewModel() {

    private val _uiState = MutableStateFlow(NilaiMitraUiState())
    val uiState: StateFlow<NilaiMitraUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            // first(): ambil nilai sekarang saja, tidak perlu mengamati terus
            val detail = magangDetailRepository.observeDetail(magangId).first()
            val lama = penilaianRepository.observeMitra(magangId).first()
            _uiState.update {
                it.copy(
                    namaMahasiswa = detail?.namaMahasiswa.orEmpty(),
                    nim = detail?.nim.orEmpty(),
                    posisi = detail?.posisi.orEmpty(),
                    kedisiplinan = lama?.kedisiplinan?.toString().orEmpty(),
                    kerjaSama = lama?.kerjaSama?.toString().orEmpty(),
                    keterampilan = lama?.keterampilan?.toString().orEmpty(),
                    hasilKerja = lama?.hasilKerja?.toString().orEmpty(),
                    catatan = lama?.catatan.orEmpty(),
                    sudahAda = lama != null
                ).hitungRataRata()
            }
        }
    }

    fun ubahNilai(aspek: AspekNilai, teks: String) {
        // Hanya angka, maksimal 3 digit: mustahil mengetik 10000000000
        val bersih = teks.filter { it.isDigit() }.take(3)
        _uiState.update {
            when (aspek) {
                AspekNilai.KEDISIPLINAN -> it.copy(kedisiplinan = bersih)
                AspekNilai.KERJA_SAMA -> it.copy(kerjaSama = bersih)
                AspekNilai.KETERAMPILAN -> it.copy(keterampilan = bersih)
                AspekNilai.HASIL_KERJA -> it.copy(hasilKerja = bersih)
            }.copy(errorAspek = it.errorAspek - aspek, pesanError = null).hitungRataRata()
        }
    }

    fun ubahCatatan(teks: String) {
        _uiState.update { it.copy(catatan = teks, errorCatatan = false, pesanError = null) }
    }

    fun kirim(onSelesai: () -> Unit) {
        val s = _uiState.value
        val nilai = mapOf(
            AspekNilai.KEDISIPLINAN to s.kedisiplinan.toIntOrNull(),
            AspekNilai.KERJA_SAMA to s.kerjaSama.toIntOrNull(),
            AspekNilai.KETERAMPILAN to s.keterampilan.toIntOrNull(),
            AspekNilai.HASIL_KERJA to s.hasilKerja.toIntOrNull()
        )
        // Aspek salah = kosong atau di luar 0-100
        val aspekSalah = nilai.filter { (_, v) -> v == null || v !in 0..100 }.keys
        val catatanKosong = s.catatan.isBlank()
        if (aspekSalah.isNotEmpty() || catatanKosong) {
            _uiState.update { it.copy(errorAspek = aspekSalah, errorCatatan = catatanKosong) }
            return
        }
        _uiState.update { it.copy(menyimpan = true, pesanError = null) }
        viewModelScope.launch {
            val hasil = penilaianRepository.kirimNilaiMitra(
                magangId = magangId,
                kedisiplinan = nilai.getValue(AspekNilai.KEDISIPLINAN)!!,
                kerjaSama = nilai.getValue(AspekNilai.KERJA_SAMA)!!,
                keterampilan = nilai.getValue(AspekNilai.KETERAMPILAN)!!,
                hasilKerja = nilai.getValue(AspekNilai.HASIL_KERJA)!!,
                catatan = s.catatan
            )
            hasil.onSuccess {
                _uiState.update { it.copy(menyimpan = false) }
                onSelesai()
            }.onFailure { e ->
                _uiState.update { it.copy(menyimpan = false, pesanError = e.message) }
            }
        }
    }

    // Rata-rata hanya dihitung kalau keempat aspek valid
    private fun NilaiMitraUiState.hitungRataRata(): NilaiMitraUiState {
        val angka = listOf(kedisiplinan, kerjaSama, keterampilan, hasilKerja).map { it.toIntOrNull() }
        val valid = angka.all { it != null && it in 0..100 }
        return copy(rataRata = if (valid) angka.filterNotNull().average() else null)
    }
}

class NilaiMitraViewModelFactory(
    private val app: MagangYukApp,
    private val magangId: Long
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        NilaiMitraViewModel(app.penilaianRepository, app.magangDetailRepository, magangId) as T
}