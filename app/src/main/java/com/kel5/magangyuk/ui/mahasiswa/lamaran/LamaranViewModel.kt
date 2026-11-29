package com.kel5.magangyuk.ui.mahasiswa.lamaran

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kel5.magangyuk.data.local.dao.LamaranItem
import com.kel5.magangyuk.data.local.entity.StatusLamaran
import com.kel5.magangyuk.data.repository.BATAS_KONFIRMASI_HARI
import com.kel5.magangyuk.data.repository.HasilTawaran
import com.kel5.magangyuk.data.repository.LamaranRepository
import com.kel5.magangyuk.data.repository.SATU_HARI_MS
import com.kel5.magangyuk.data.repository.TawaranRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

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

enum class JenisTawaran { TERIMA, TOLAK }

// Dialog konfirmasi yang sedang tampil (null = tidak ada dialog)
data class DialogTawaran(
    val lamaranId: Long,
    val posisi: String,
    val namaPerusahaan: String,
    val jenis: JenisTawaran
)

// Semua state yang berkaitan dengan aksi Terima/Tolak
data class AksiTawaranState(
    val dialog: DialogTawaran? = null,
    val memproses: Boolean = false,   // true saat transaksi berjalan (tombol dinonaktifkan)
    val pesan: String? = null         // hasil aksi, tampil sekali sebagai Toast
)

data class LamaranUiState(
    val memuat: Boolean = true,
    val filter: FilterLamaran = FilterLamaran.SEMUA,
    val semua: List<LamaranUiItem> = emptyList(),
    val aksi: AksiTawaranState = AksiTawaranState()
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
    private val tawaranRepository: TawaranRepository,
    private val mahasiswaId: Long
) : ViewModel() {

    private val filter = MutableStateFlow(FilterLamaran.SEMUA)
    private val aksi = MutableStateFlow(AksiTawaranState())

    // combine: tiap kali data Room, filter, ATAU state aksi berubah, blok ini jalan ulang.
    val uiState: StateFlow<LamaranUiState> = combine(
        repository.observeLamaranSaya(mahasiswaId),
        filter,
        aksi
    ) { daftar, f, a ->
        val sekarang = System.currentTimeMillis()
        LamaranUiState(
            memuat = false,
            filter = f,
            semua = daftar.map { it.keUi(sekarang) },
            aksi = a
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LamaranUiState())

    init {
        // Cek kedaluwarsa saat data dimuat. Hasilnya otomatis muncul lewat Flow Room.
        viewModelScope.launch { tawaranRepository.periksaKedaluwarsa() }
    }

    fun onFilterChange(baru: FilterLamaran) {
        filter.value = baru
    }

    fun onTerimaClick(lamaranId: Long) = bukaDialog(lamaranId, JenisTawaran.TERIMA)
    fun onTolakClick(lamaranId: Long) = bukaDialog(lamaranId, JenisTawaran.TOLAK)

    private fun bukaDialog(lamaranId: Long, jenis: JenisTawaran) {
        val item = uiState.value.semua.firstOrNull { it.id == lamaranId } ?: return
        aksi.update {
            it.copy(dialog = DialogTawaran(item.id, item.posisi, item.namaPerusahaan, jenis))
        }
    }

    fun onDialogDismiss() {
        // Saat sedang memproses, dialog tidak boleh ditutup
        if (!aksi.value.memproses) aksi.update { it.copy(dialog = null) }
    }

    fun onDialogConfirm() {
        val dialog = aksi.value.dialog ?: return
        if (aksi.value.memproses) return   // cegah tap ganda
        aksi.update { it.copy(memproses = true) }

        viewModelScope.launch {
            val hasil = try {
                when (dialog.jenis) {
                    JenisTawaran.TERIMA -> tawaranRepository.terima(dialog.lamaranId, mahasiswaId)
                    JenisTawaran.TOLAK -> tawaranRepository.tolak(dialog.lamaranId, mahasiswaId)
                }
            } catch (e: CancellationException) {
                throw e   // pembatalan coroutine harus diteruskan, bukan ditelan
            } catch (e: Exception) {
                HasilTawaran.Gagal("Terjadi kesalahan. Coba lagi.")
            }

            val pesan = when (hasil) {
                is HasilTawaran.Berhasil ->
                    if (dialog.jenis == JenisTawaran.TERIMA) "Tawaran diterima. Magangmu sudah dibuat!"
                    else "Tawaran ditolak."
                is HasilTawaran.Gagal -> hasil.pesan
            }
            aksi.value = AksiTawaranState(pesan = pesan)   // dialog tutup, memproses selesai

            // Gagal biasanya karena data sudah basi (mis. waktu habis), sinkronkan lagi
            if (hasil is HasilTawaran.Gagal) tawaranRepository.periksaKedaluwarsa()
        }
    }

    fun onPesanDibaca() {
        aksi.update { it.copy(pesan = null) }
    }

    companion object {
        fun factory(
            repository: LamaranRepository,
            tawaranRepository: TawaranRepository,
            mahasiswaId: Long
        ) = viewModelFactory {
            initializer { LamaranViewModel(repository, tawaranRepository, mahasiswaId) }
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