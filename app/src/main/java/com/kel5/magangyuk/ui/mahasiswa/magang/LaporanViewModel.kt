package com.kel5.magangyuk.ui.mahasiswa.magang

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kel5.magangyuk.data.local.entity.LaporanEntity
import com.kel5.magangyuk.data.local.entity.StatusReview
import com.kel5.magangyuk.data.repository.DataLaporan
import com.kel5.magangyuk.data.repository.HasilUnggahLaporan
import com.kel5.magangyuk.data.repository.InputLaporan
import com.kel5.magangyuk.data.repository.LaporanRepository
import com.kel5.magangyuk.data.repository.MagangRepository
import com.kel5.magangyuk.data.repository.dalamBatasUnggahLaporan
import com.kel5.magangyuk.data.repository.perluRevisi
import com.kel5.magangyuk.data.repository.validasiFileLaporan
import com.kel5.magangyuk.data.repository.validasiFormLaporan
import com.kel5.magangyuk.ui.common.ChipTone
import com.kel5.magangyuk.util.FileStorage
import com.kel5.magangyuk.util.FileTerpilih
import com.kel5.magangyuk.util.TanggalFormat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

// ---------- Model tampilan (sudah diformat, siap tampil) ----------

data class FileLaporanUi(
    val judul: String,
    val infoText: String,     // "2,4 MB • Diunggah 28 September 2026"
    val filePath: String
)

// Satu baris review (dosen atau mitra)
data class ReviewUi(
    val label: String,
    val tone: ChipTone,
    val keterangan: String?,      // teks abu di bawah chip
    val catatanRevisi: String?    // hanya terisi saat Revisi (blok merah dengan garis kiri)
)

enum class TombolLaporan { TIDAK_ADA, UNGGAH, UNGGAH_ULANG }

data class LaporanFormState(
    val judul: String = "",
    val file: FileTerpilih? = null,
    val catatan: String = "",
    val errors: Map<String, String> = emptyMap(),   // kunci: "judul", "file"
    val ulang: Boolean = false,                     // true = judul sheet "Unggah Ulang"
    val konfirmasi: Boolean = false,
    val mengirim: Boolean = false
)

data class LaporanUiState(
    val memuat: Boolean = true,
    val magangId: Long? = null,
    val namaPerusahaan: String = "",
    val mitraWajib: Boolean = false,
    val file: FileLaporanUi? = null,          // null = belum diunggah
    val reviewDosen: ReviewUi? = null,
    val reviewMitra: ReviewUi? = null,        // null = belum ada file atau mitra tidak mewajibkan
    val tombol: TombolLaporan = TombolLaporan.TIDAK_ADA,
    val keteranganTutup: String? = null,      // alasan kenapa belum bisa unggah
    val form: LaporanFormState? = null,       // null = sheet tertutup
    val pesan: String? = null                 // tampil sekali sebagai Toast
)

class LaporanViewModel(
    magangRepository: MagangRepository,
    private val laporanRepository: LaporanRepository,
    private val fileStorage: FileStorage,
    mahasiswaId: Long
) : ViewModel() {

    private data class Aksi(val form: LaporanFormState? = null, val pesan: String? = null)

    private val aksi = MutableStateFlow(Aksi())

    // Ikuti magang milik mahasiswa, lalu ikuti laporan magang itu
    @OptIn(ExperimentalCoroutinesApi::class)
    private val data: Flow<DataLaporan?> = magangRepository.observeMagangSaya(mahasiswaId)
        .flatMapLatest { magang ->
            if (magang == null) flowOf<DataLaporan?>(null)
            else laporanRepository.observe(magang.id)
        }

    val uiState: StateFlow<LaporanUiState> = combine(data, aksi) { d, a ->
        val konteks = d?.konteks
        val laporan = d?.laporan
        if (konteks == null) {
            LaporanUiState(memuat = false, form = a.form, pesan = a.pesan)
        } else {
            val hariIni = LocalDate.now()
            val mulai = LocalDate.parse(konteks.tglMulai)
            val selesai = LocalDate.parse(konteks.tglSelesai)
            val dalamBatas = dalamBatasUnggahLaporan(mulai, selesai, hariIni)
            val mitraWajib = konteks.wajibLaporanMitra

            LaporanUiState(
                memuat = false,
                magangId = konteks.magangId,
                namaPerusahaan = konteks.namaPerusahaan,
                mitraWajib = mitraWajib,
                file = laporan?.keFileUi(),
                reviewDosen = laporan?.let {
                    reviewUi(it.statusDosen, it.catatanDosen, "dosen pembimbing")
                },
                reviewMitra = if (laporan != null && mitraWajib) {
                    reviewUi(laporan.statusMitra, laporan.catatanMitra, "pembimbing lapangan")
                } else null,
                tombol = when {
                    !dalamBatas -> TombolLaporan.TIDAK_ADA
                    laporan == null -> TombolLaporan.UNGGAH
                    laporan.perluRevisi(mitraWajib) -> TombolLaporan.UNGGAH_ULANG
                    else -> TombolLaporan.TIDAK_ADA
                },
                keteranganTutup = when {
                    laporan != null || dalamBatas -> null
                    hariIni.isBefore(mulai) -> "Laporan bisa diunggah setelah magang dimulai."
                    else -> "Batas unggah laporan sudah lewat."
                },
                form = a.form,
                pesan = a.pesan
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LaporanUiState())

    // ---------- Form ----------

    fun onUnggahClick() {
        val s = uiState.value
        if (s.tombol == TombolLaporan.TIDAK_ADA) return
        aksi.update {
            it.copy(form = LaporanFormState(judul = s.file?.judul.orEmpty(), ulang = s.file != null))
        }
    }

    fun onFormTutup() {
        aksi.update { it.copy(form = null) }
    }

    // Error sebuah field hilang begitu field itu diubah
    fun onJudulChange(teks: String) = ubahForm { it.copy(judul = teks, errors = it.errors - "judul") }
    fun onCatatanChange(teks: String) = ubahForm { it.copy(catatan = teks) }

    // uri == null artinya user menutup picker tanpa memilih -> abaikan
    fun onFileDipilih(uri: Uri?) {
        if (uri == null) return
        val file = fileStorage.baca(uri)
        val error = validasiFileLaporan(file)
        ubahForm {
            if (error == null) it.copy(file = file, errors = it.errors - "file")
            else it.copy(file = null, errors = it.errors + ("file" to error))   // file ditolak
        }
    }

    private fun ubahForm(transform: (LaporanFormState) -> LaporanFormState) {
        aksi.update { a -> a.copy(form = a.form?.let(transform)) }
    }

    // ---------- Kirim: validasi -> dialog konfirmasi -> Repository ----------

    fun onKirimClick() {
        val form = uiState.value.form ?: return
        if (form.mengirim) return
        val errors = validasiFormLaporan(form.judul, form.file)
        ubahForm { it.copy(errors = errors, konfirmasi = errors.isEmpty()) }
    }

    fun onKonfirmasiBatal() = ubahForm { it.copy(konfirmasi = false) }

    fun onKirimKonfirmasi() {
        val s = uiState.value
        val form = s.form ?: return
        val magangId = s.magangId ?: return
        if (form.mengirim) return   // cegah tap ganda

        ubahForm { it.copy(konfirmasi = false, mengirim = true) }

        viewModelScope.launch {
            when (val hasil = laporanRepository.unggah(
                magangId, InputLaporan(form.judul, form.file, form.catatan)
            )) {
                // Aksi() baru: form = null, sheet menutup
                HasilUnggahLaporan.Sukses -> aksi.value = Aksi(pesan = "Laporan terkirim")
                is HasilUnggahLaporan.GagalField -> ubahForm {
                    it.copy(mengirim = false, errors = hasil.errors)
                }
                is HasilUnggahLaporan.Gagal -> aksi.update {
                    it.copy(form = it.form?.copy(mengirim = false), pesan = hasil.pesan)
                }
            }
        }
    }

    fun onPesanDibaca() {
        aksi.update { it.copy(pesan = null) }
    }

    companion object {
        fun factory(
            magangRepository: MagangRepository,
            laporanRepository: LaporanRepository,
            fileStorage: FileStorage,
            mahasiswaId: Long
        ) = viewModelFactory {
            initializer {
                LaporanViewModel(magangRepository, laporanRepository, fileStorage, mahasiswaId)
            }
        }
    }
}

// ---------- Fungsi bantu ----------

private fun LaporanEntity.keFileUi(): FileLaporanUi {
    val tgl = Instant.ofEpochMilli(tglUnggah).atZone(ZoneId.systemDefault()).toLocalDate()
    // Data seed hanya punya nama file palsu, jadi ukuran hanya tampil kalau file aslinya ada
    val ukuran = File(filePath).takeIf { it.exists() }?.length()
    val info = buildString {
        if (ukuran != null) append("${formatUkuran(ukuran)} • ")
        append("Diunggah ${TanggalFormat.panjang(tgl)}")
    }
    return FileLaporanUi(judul = judul, infoText = info, filePath = filePath)
}

private fun formatUkuran(byte: Long): String =
    if (byte >= 1024 * 1024) {
        String.format(Locale.forLanguageTag("id-ID"), "%.1f MB", byte / (1024.0 * 1024.0))
    } else "${byte / 1024} KB"

private fun reviewUi(status: StatusReview, catatan: String?, peninjau: String): ReviewUi =
    when (status) {
        StatusReview.MENUNGGU -> ReviewUi(
            "Menunggu", ChipTone.YELLOW, "Menunggu peninjauan oleh $peninjau.", null
        )
        StatusReview.REVISI -> ReviewUi(
            "Revisi", ChipTone.RED, null,
            "Catatan: ${catatan?.takeIf { it.isNotBlank() } ?: "Tidak ada catatan."}"
        )
        StatusReview.DISETUJUI -> ReviewUi(
            "Disetujui", ChipTone.GREEN, "Laporan sudah disetujui $peninjau.", null
        )
    }