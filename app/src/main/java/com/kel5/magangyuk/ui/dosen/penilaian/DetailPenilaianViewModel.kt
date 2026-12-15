package com.kel5.magangyuk.ui.dosen.penilaian

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kel5.magangyuk.data.local.dao.DetailPenilaianItem
import com.kel5.magangyuk.data.local.entity.LaporanEntity
import com.kel5.magangyuk.data.local.entity.LogbookEntity
import com.kel5.magangyuk.data.local.entity.PenilaianDosenEntity
import com.kel5.magangyuk.data.local.entity.PenilaianMitraEntity
import com.kel5.magangyuk.data.local.entity.StatusReview
import com.kel5.magangyuk.data.repository.DetailPenilaianDosenRepository
import com.kel5.magangyuk.data.repository.HasilReview
import com.kel5.magangyuk.util.AturanPenilaianDosen
import com.kel5.magangyuk.util.StatusMagang
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class DialogReview { SETUJUI, REVISI }

// Dialog yang sedang tampil + hasil aksi (Toast sekali pakai)
data class AksiReviewState(
    val dialog: DialogReview? = null,
    val memproses: Boolean = false,
    val pesan: String? = null
)

// Isian form Nilai Akademik. Teks disimpan sebagai String supaya gampang dipakai TextField.
data class FormNilaiDosenState(
    val terbuka: Boolean = false,
    val nilai: String = "",
    val feedback: String = "",
    val errorNilai: Boolean = false,
    val errorFeedback: Boolean = false,
    val konfirmasi: Boolean = false,    // dialog "Yakin kirim nilai?"
    val menyimpan: Boolean = false,
    val pesanError: String? = null      // pesan dari Repository, misal "Penilaian sudah ditutup"
)

data class DetailPenilaianUiState(
    val memuat: Boolean = true,
    val tidakDitemukan: Boolean = false,
    val nama: String = "",
    val nim: String = "",
    val perusahaan: String = "",
    val posisi: String = "",
    val periode: String = "",
    val statusMagang: StatusMagang = StatusMagang.AKTIF_BERJALAN,
    val batasNilai: String = "",
    val logbook: List<LogbookEntity> = emptyList(),
    val laporan: LaporanEntity? = null,
    val nilaiMitra: PenilaianMitraEntity? = null,
    val nilaiDosen: PenilaianDosenEntity? = null,
    val bisaMenilai: Boolean = false,   // laporan sudah ada + masih dalam jendela
    val petunjukNilai: String = "",     // alasan kalau tombol nonaktif
    val aksi: AksiReviewState = AksiReviewState(),
    val form: FormNilaiDosenState = FormNilaiDosenState()
)

private data class DataDetail(
    val detail: DetailPenilaianItem?,
    val logbook: List<LogbookEntity>,
    val laporan: LaporanEntity?,
    val nilaiMitra: PenilaianMitraEntity?,
    val nilaiDosen: PenilaianDosenEntity?
)

class DetailPenilaianViewModel(
    private val repository: DetailPenilaianDosenRepository,
    private val dosenId: Long,
    private val magangId: Long
) : ViewModel() {

    private val aksi = MutableStateFlow(AksiReviewState())
    private val form = MutableStateFlow(FormNilaiDosenState())

    private val data = combine(
        repository.observeDetail(magangId, dosenId),
        repository.observeLogbook(magangId),
        repository.observeLaporan(magangId),
        repository.observeNilaiMitra(magangId),
        repository.observeNilaiDosen(magangId)
    ) { d, lb, lp, nm, nd -> DataDetail(d, lb, lp, nm, nd) }

    val uiState: StateFlow<DetailPenilaianUiState> = combine(data, aksi, form) { d, a, f ->
        d.keUi(a, f)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailPenilaianUiState())

    // ---------- Review laporan ----------
    fun onSetujuiClick() = bukaDialog(DialogReview.SETUJUI)
    fun onRevisiClick() = bukaDialog(DialogReview.REVISI)

    private fun bukaDialog(jenis: DialogReview) {
        if (uiState.value.laporan?.statusDosen == StatusReview.MENUNGGU) {
            aksi.update { it.copy(dialog = jenis) }
        }
    }

    fun onDialogDismiss() {
        if (!aksi.value.memproses) aksi.update { it.copy(dialog = null) }
    }

    fun onSetujuiConfirm() = review(StatusReview.DISETUJUI, null)
    fun onRevisiConfirm(catatan: String) = review(StatusReview.REVISI, catatan)

    private fun review(status: StatusReview, catatan: String?) {
        if (aksi.value.memproses) return   // cegah tap ganda
        aksi.update { it.copy(memproses = true) }
        viewModelScope.launch {
            val hasil: HasilReview? = try {
                repository.reviewLaporan(magangId, dosenId, status, catatan)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            val pesan = when (hasil) {
                HasilReview.SUKSES ->
                    if (status == StatusReview.DISETUJUI) "Laporan disetujui." else "Permintaan revisi terkirim."
                HasilReview.CATATAN_KOSONG -> "Catatan revisi wajib diisi."
                HasilReview.TIDAK_BERLAKU -> "Laporan ini sudah direview."
                HasilReview.TIDAK_DITEMUKAN -> "Data tidak ditemukan."
                null -> "Terjadi kesalahan. Coba lagi."
            }
            aksi.value = AksiReviewState(pesan = pesan)   // dialog tutup, memproses selesai
        }
    }

    fun onPesanDibaca() = aksi.update { it.copy(pesan = null) }

    // ---------- Form Nilai Akademik ----------
    fun bukaForm() {
        val s = uiState.value
        if (!s.bisaMenilai) return
        // Kalau sudah pernah dinilai, isian diisi nilai lama (mode edit)
        form.value = FormNilaiDosenState(
            terbuka = true,
            nilai = s.nilaiDosen?.nilaiAkademik?.toString().orEmpty(),
            feedback = s.nilaiDosen?.feedback.orEmpty()
        )
    }

    fun tutupForm() {
        if (!form.value.menyimpan) form.value = FormNilaiDosenState()
    }

    fun ubahNilai(teks: String) {
        // Hanya angka, maksimal 3 digit
        val bersih = teks.filter { it.isDigit() }.take(3)
        form.update { it.copy(nilai = bersih, errorNilai = false, pesanError = null) }
    }

    fun ubahFeedback(teks: String) =
        form.update { it.copy(feedback = teks, errorFeedback = false, pesanError = null) }

    // Tekan Kirim: validasi dulu, kalau lolos baru tanya "Yakin?"
    fun onKirimClick() {
        val f = form.value
        if (f.menyimpan) return
        val nilai = f.nilai.toIntOrNull()?.takeIf { it in 0..100 }
        val feedbackKosong = f.feedback.isBlank()
        if (nilai == null || feedbackKosong) {
            form.update { it.copy(errorNilai = nilai == null, errorFeedback = feedbackKosong) }
            return
        }
        form.update { it.copy(konfirmasi = true, pesanError = null) }
    }

    fun onKonfirmasiBatal() = form.update { it.copy(konfirmasi = false) }

    fun onKonfirmasiKirim() {
        val f = form.value
        val nilai = f.nilai.toIntOrNull() ?: return
        if (f.menyimpan) return
        form.update { it.copy(konfirmasi = false, menyimpan = true) }
        viewModelScope.launch {
            val hasil: Result<Unit> = try {
                repository.kirimNilaiDosen(magangId, dosenId, nilai, f.feedback)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure<Unit>(e)
            }
            if (hasil.isSuccess) {
                form.value = FormNilaiDosenState()   // sheet tertutup
                aksi.update { it.copy(pesan = "Nilai akademik terkirim.") }
            } else {
                form.update {
                    it.copy(
                        menyimpan = false,
                        pesanError = hasil.exceptionOrNull()?.message ?: "Terjadi kesalahan. Coba lagi."
                    )
                }
            }
        }
    }

    companion object {
        fun factory(repository: DetailPenilaianDosenRepository, dosenId: Long, magangId: Long) =
            viewModelFactory { initializer { DetailPenilaianViewModel(repository, dosenId, magangId) } }
    }
}

private fun DataDetail.keUi(aksi: AksiReviewState, form: FormNilaiDosenState): DetailPenilaianUiState {
    val item = detail ?: return DetailPenilaianUiState(
        memuat = false, tidakDitemukan = true, aksi = aksi, form = form
    )
    val hariIni = LocalDate.now()
    val mulai = LocalDate.parse(item.tglMulai)
    val selesai = LocalDate.parse(item.tglSelesai)

    val adaLaporan = laporan != null
    val statusReview = laporan?.statusDosen
    val disetujui = statusReview == StatusReview.DISETUJUI
    val dalamJendela = AturanPenilaianDosen.dalamJendelaNilai(mulai, selesai, hariIni)
    val batas = formatTanggal(AturanPenilaianDosen.batasNilai(selesai))

    return DetailPenilaianUiState(
        memuat = false,
        nama = item.namaMahasiswa,
        nim = item.nim,
        perusahaan = item.namaPerusahaan,
        posisi = item.posisi,
        periode = periodeText(mulai, selesai),
        statusMagang = StatusMagang.dari(mulai, selesai, hariIni),
        batasNilai = batas,
        logbook = logbook.sortedByDescending { it.tanggal },   // terbaru di atas (format yyyy-MM-dd)
        laporan = laporan,
        nilaiMitra = nilaiMitra,
        nilaiDosen = nilaiDosen,
        bisaMenilai = adaLaporan && disetujui && dalamJendela,
        petunjukNilai = when {
            !adaLaporan -> "Tersedia setelah mahasiswa mengunggah laporan akhir."
            !dalamJendela -> "Batas penilaian sudah lewat ($batas)."
            statusReview == StatusReview.REVISI -> "Menunggu mahasiswa mengunggah ulang laporan hasil revisi."
            !disetujui -> "Setujui laporan terlebih dahulu untuk membuka penilaian."
            else -> "Dapat dinilai dan diedit sampai $batas."
        },
        aksi = aksi,
        form = form
    )
}

// Contoh: "1 Agt - 30 Sep 2026 (Durasi 2 Bulan)"
private fun periodeText(mulai: LocalDate, selesai: LocalDate): String {
    val durasi = maxOf(ChronoUnit.MONTHS.between(mulai, selesai.plusDays(1)), 1L)
    val awal = if (mulai.year == selesai.year) {
        "${mulai.dayOfMonth} ${NAMA_BULAN[mulai.monthValue - 1]}"
    } else formatTanggal(mulai)
    return "$awal - ${formatTanggal(selesai)} (Durasi $durasi Bulan)"
}