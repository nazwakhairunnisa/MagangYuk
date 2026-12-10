package com.kel5.magangyuk.ui.mahasiswa.magang

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kel5.magangyuk.data.repository.DataPenilaian
import com.kel5.magangyuk.data.repository.MagangRepository
import com.kel5.magangyuk.data.repository.PenilaianRepository
import com.kel5.magangyuk.util.NilaiCalculator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

// ---------- Model tampilan (sudah diformat, siap tampil) ----------

data class AspekUi(
    val label: String,
    val nilaiText: String,
    val keterangan: String
)

data class NilaiMitraUi(
    val namaPerusahaan: String,
    val nilaiText: String,    // rata-rata 4 aspek, "88,75"
    val aspek: List<AspekUi>,
    val catatan: String
)

data class NilaiDosenUi(
    val nilaiText: String,
    val feedback: String
)

data class PenilaianUiState(
    val memuat: Boolean = true,
    val mitra: NilaiMitraUi? = null,     // null = mitra belum mengirim
    val dosen: NilaiDosenUi? = null,     // null = dosen belum mengirim
    val nilaiAkhirText: String? = null   // null = belum bisa dihitung (butuh keduanya)
) {
    val belumAdaNilai: Boolean get() = mitra == null && dosen == null
}

class PenilaianViewModel(
    magangRepository: MagangRepository,
    penilaianRepository: PenilaianRepository,
    mahasiswaId: Long
) : ViewModel() {

    // Tab ini read-only, jadi cukup satu aliran dari database (tanpa state aksi/form).
    // flatMapLatest: begitu data magang berubah, pindah mendengarkan penilaian magang itu.
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<PenilaianUiState> = magangRepository.observeMagangSaya(mahasiswaId)
        .flatMapLatest { magang ->
            if (magang == null) flowOf(PenilaianUiState(memuat = false))
            else penilaianRepository.observe(magang.id)
                .map { it.keUi(magang.namaPerusahaan) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PenilaianUiState())

    companion object {
        fun factory(
            magangRepository: MagangRepository,
            penilaianRepository: PenilaianRepository,
            mahasiswaId: Long
        ) = viewModelFactory {
            initializer { PenilaianViewModel(magangRepository, penilaianRepository, mahasiswaId) }
        }
    }
}

// ---------- Fungsi bantu ----------

private fun DataPenilaian.keUi(namaPerusahaan: String): PenilaianUiState {
    val m = mitra   // salin ke variabel lokal supaya Kotlin yakin tidak berubah (smart cast)
    val d = dosen

    val rataMitra = m?.let {
        NilaiCalculator.rataMitra(it.kedisiplinan, it.kerjaSama, it.keterampilan, it.hasilKerja)
    }

    return PenilaianUiState(
        memuat = false,
        mitra = if (m != null && rataMitra != null) NilaiMitraUi(
            namaPerusahaan = namaPerusahaan,
            nilaiText = NilaiCalculator.format(rataMitra),
            aspek = listOf(
                AspekUi("Kedisiplinan", m.kedisiplinan.toString(), "Kehadiran & ketepatan waktu"),
                AspekUi("Kerja Sama", m.kerjaSama.toString(), "Komunikasi & kolaborasi"),
                AspekUi("Keterampilan", m.keterampilan.toString(), "Penguasaan tugas & skill"),
                AspekUi("Hasil Kerja", m.hasilKerja.toString(), "Kualitas & ketepatan target")
            ),
            catatan = m.catatan
        ) else null,
        dosen = d?.let { NilaiDosenUi(it.nilaiAkademik.toString(), it.feedback) },
        // Nilai akhir hanya dihitung kalau KEDUANYA sudah terkirim
        nilaiAkhirText = if (rataMitra != null && d != null)
            NilaiCalculator.format(NilaiCalculator.nilaiAkhir(rataMitra, d.nilaiAkademik.toDouble()))
        else null
    )
}