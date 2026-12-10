package com.kel5.magangyuk.ui.mahasiswa.magang

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kel5.magangyuk.data.local.dao.MagangSayaItem
import com.kel5.magangyuk.data.local.entity.LogbookEntity
import com.kel5.magangyuk.data.repository.HasilLogbook
import com.kel5.magangyuk.data.repository.LogbookRepository
import com.kel5.magangyuk.data.repository.MagangRepository
import com.kel5.magangyuk.util.StatusMagang
import com.kel5.magangyuk.util.TanggalFormat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeParseException

// Satu card di daftar (sudah diformat, siap tampil)
data class LogbookUi(
    val id: Long,
    val tanggalText: String,   // "14 Agustus 2026"
    val jamText: String,       // "08.00 - 17.00"
    val deskripsi: String
)

// Isi form + pesan error tiap field
data class LogbookFormState(
    val tanggal: LocalDate = LocalDate.now(),
    val deskripsi: String = "",
    val jamMasuk: String = "",      // "HH:mm", kosong = belum dipilih
    val jamKeluar: String = "",
    val errTanggal: String? = null,
    val errDeskripsi: String? = null,
    val errJamMasuk: String? = null,
    val errJamKeluar: String? = null,
    val konfirmasiSimpan: Boolean = false,   // true = dialog "Yakin simpan?" tampil
    val menyimpan: Boolean = false
) {
    val adaError: Boolean
        get() = errTanggal != null || errDeskripsi != null ||
                errJamMasuk != null || errJamKeluar != null
}

data class LogbookUiState(
    val memuat: Boolean = true,
    val magangId: Long? = null,
    val entri: List<LogbookUi> = emptyList(),
    // Tambah logbook hanya boleh saat status magang Aktif Berjalan
    val bisaUbah: Boolean = false,
    val mulai: LocalDate? = null,     // batas bawah date picker
    val selesai: LocalDate? = null,   // batas atas date picker (digabung dengan hari ini oleh layar)
    val form: LogbookFormState? = null,   // null = sheet tertutup
    val pesan: String? = null             // tampil sekali sebagai Toast
)

class LogbookViewModel(
    magangRepository: MagangRepository,
    private val logbookRepository: LogbookRepository,
    mahasiswaId: Long
) : ViewModel() {

    // data = dari database. aksi = state yang hanya hidup di ViewModel. combine = gabungkan.
    private data class DataLogbook(val magang: MagangSayaItem?, val entri: List<LogbookEntity>)
    private data class Aksi(val form: LogbookFormState? = null, val pesan: String? = null)

    private val aksi = MutableStateFlow(Aksi())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val data = magangRepository.observeMagangSaya(mahasiswaId)
        .flatMapLatest { magang ->
            if (magang == null) flowOf(DataLogbook(null, emptyList()))
            else logbookRepository.observe(magang.id).map { DataLogbook(magang, it) }
        }

    val uiState: StateFlow<LogbookUiState> = combine(data, aksi) { d, a ->
        val mulai = d.magang?.let { LocalDate.parse(it.tglMulai) }
        val selesai = d.magang?.let { LocalDate.parse(it.tglSelesai) }
        val status = if (mulai != null && selesai != null) {
            StatusMagang.dari(mulai, selesai, LocalDate.now())
        } else null

        LogbookUiState(
            memuat = false,
            magangId = d.magang?.id,
            entri = d.entri.map { it.keUi() },
            bisaUbah = status == StatusMagang.AKTIF_BERJALAN,
            mulai = mulai,
            selesai = selesai,
            form = a.form,
            pesan = a.pesan
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LogbookUiState())

    // ---------- Form ----------

    fun onTambahClick() {
        if (!uiState.value.bisaUbah) return
        aksi.update { it.copy(form = LogbookFormState(tanggal = LocalDate.now())) }
    }

    fun onFormTutup() {
        aksi.update { it.copy(form = null) }
    }

    // Error sebuah field hilang begitu field itu diubah
    fun onTanggalChange(tanggal: LocalDate) = ubahForm { it.copy(tanggal = tanggal, errTanggal = null) }
    fun onDeskripsiChange(teks: String) = ubahForm { it.copy(deskripsi = teks, errDeskripsi = null) }
    fun onJamMasukChange(jam: String) = ubahForm { it.copy(jamMasuk = jam, errJamMasuk = null, errJamKeluar = null) }
    fun onJamKeluarChange(jam: String) = ubahForm { it.copy(jamKeluar = jam, errJamKeluar = null) }

    private fun ubahForm(transform: (LogbookFormState) -> LogbookFormState) {
        aksi.update { a -> a.copy(form = a.form?.let(transform)) }
    }

    // ---------- Simpan: validasi -> dialog konfirmasi -> insert ----------

    // Langkah 1: tombol Simpan ditekan. Kalau valid, tampilkan dialog.
    fun onSimpanClick() {
        val state = uiState.value
        val form = state.form ?: return
        if (!state.bisaUbah || form.menyimpan) return

        val hasil = validasi(form, state.mulai, state.selesai)
        aksi.update { it.copy(form = if (hasil.adaError) hasil else hasil.copy(konfirmasiSimpan = true)) }
    }

    fun onKonfirmasiBatal() = ubahForm { it.copy(konfirmasiSimpan = false) }

    // Langkah 2: user menekan "Ya" di dialog
    fun onSimpanKonfirmasi() {
        val state = uiState.value
        val form = state.form ?: return
        val magangId = state.magangId ?: return
        if (!state.bisaUbah || form.menyimpan) return   // cegah tap ganda

        aksi.update { it.copy(form = form.copy(konfirmasiSimpan = false, menyimpan = true)) }

        viewModelScope.launch {
            try {
                val entri = LogbookEntity(
                    magangId = magangId,
                    tanggal = form.tanggal.toString(),   // "yyyy-MM-dd"
                    deskripsi = form.deskripsi.trim(),
                    jamMasuk = form.jamMasuk,
                    jamKeluar = form.jamKeluar
                )
                when (val hasil = logbookRepository.simpan(entri)) {
                    // form = null -> sheet menutup
                    HasilLogbook.Berhasil -> aksi.value = Aksi(pesan = "Logbook tersimpan")
                    is HasilLogbook.Gagal -> aksi.update {
                        it.copy(form = form.copy(menyimpan = false, errTanggal = hasil.pesan))
                    }
                }
            } catch (e: CancellationException) {
                throw e   // pembatalan coroutine harus diteruskan, bukan ditelan
            } catch (e: Exception) {
                aksi.update {
                    it.copy(form = form.copy(menyimpan = false), pesan = "Terjadi kesalahan. Coba lagi.")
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
            logbookRepository: LogbookRepository,
            mahasiswaId: Long
        ) = viewModelFactory {
            initializer { LogbookViewModel(magangRepository, logbookRepository, mahasiswaId) }
        }
    }
}

// ---------- Fungsi bantu ----------

private fun LogbookEntity.keUi() = LogbookUi(
    id = id,
    tanggalText = TanggalFormat.panjang(LocalDate.parse(tanggal)),
    jamText = "${jamMasuk.replace(':', '.')} - ${jamKeluar.replace(':', '.')}",
    deskripsi = deskripsi
)

// Validasi murni: terima form, kembalikan form yang sama dengan pesan error terisi.
private fun validasi(
    form: LogbookFormState,
    mulai: LocalDate?,
    selesai: LocalDate?,
    hariIni: LocalDate = LocalDate.now()
): LogbookFormState {
    val errTanggal = when {
        (mulai != null && form.tanggal.isBefore(mulai)) ||
                (selesai != null && form.tanggal.isAfter(selesai)) -> "Tanggal di luar periode magang"
        form.tanggal.isAfter(hariIni) -> "Tidak boleh tanggal di masa depan"
        else -> null
    }

    val deskripsi = form.deskripsi.trim()
    val errDeskripsi = when {
        deskripsi.isEmpty() -> "Wajib diisi"
        deskripsi.length < 10 -> "Minimal 10 karakter"
        else -> null
    }

    val masuk = parseJam(form.jamMasuk)
    val keluar = parseJam(form.jamKeluar)
    val errMasuk = if (masuk == null) "Wajib diisi" else null
    val errKeluar = when {
        keluar == null -> "Wajib diisi"
        masuk != null && !keluar.isAfter(masuk) -> "Harus setelah jam masuk"
        else -> null
    }

    return form.copy(
        errTanggal = errTanggal,
        errDeskripsi = errDeskripsi,
        errJamMasuk = errMasuk,
        errJamKeluar = errKeluar
    )
}

private fun parseJam(teks: String): LocalTime? =
    try { LocalTime.parse(teks) } catch (e: DateTimeParseException) { null }