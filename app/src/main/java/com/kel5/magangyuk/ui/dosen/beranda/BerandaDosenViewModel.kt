package com.kel5.magangyuk.ui.dosen.beranda

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kel5.magangyuk.data.local.dao.BerandaDosenItem
import com.kel5.magangyuk.data.local.entity.StatusReview
import com.kel5.magangyuk.data.repository.PenilaianDosenRepository
import com.kel5.magangyuk.ui.dosen.penilaian.formatTanggal
import com.kel5.magangyuk.util.AturanPenilaianDosen
import com.kel5.magangyuk.util.StatusMagang
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

private const val MAKS_TINDAKAN = 5
private const val MAKS_PROGRES = 3

enum class JenisTindakan { REVIEW_LAPORAN, BELUM_DINILAI }

data class TindakanUi(
    val key: String,
    val magangId: Long,
    val teks: String,
    val jenis: JenisTindakan
)

data class ProgresUi(
    val magangId: Long,
    val nama: String,
    val perusahaan: String,
    val hariKe: Int,
    val totalHari: Int,
    val persen: Int
)

data class BerandaDosenUiState(
    val memuat: Boolean = true,
    val nama: String = "",
    val sedangBerjalan: Int = 0,
    val perluDinilai: Int = 0,
    val sudahDinilai: Int = 0,
    val totalTindakan: Int = 0,
    val tindakan: List<TindakanUi> = emptyList(),
    val progres: List<ProgresUi> = emptyList()
)

class BerandaDosenViewModel(
    private val repository: PenilaianDosenRepository,
    dosenId: Long
) : ViewModel() {

    val uiState: StateFlow<BerandaDosenUiState> = combine(
        repository.observeNamaDosen(dosenId),
        repository.observeBeranda(dosenId)
    ) { nama, daftar -> daftar.keUi(nama.orEmpty()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BerandaDosenUiState())

    init {
        viewModelScope.launch { repository.periksaMagangSelesai() }
    }

    companion object {
        fun factory(repository: PenilaianDosenRepository, dosenId: Long) = viewModelFactory {
            initializer { BerandaDosenViewModel(repository, dosenId) }
        }
    }
}

private fun List<BerandaDosenItem>.keUi(nama: String): BerandaDosenUiState {
    val hariIni = LocalDate.now()
    val review = mutableListOf<TindakanUi>()
    val belumDinilai = mutableListOf<TindakanUi>()
    val progres = mutableListOf<ProgresUi>()
    var jumlahPerluDinilai = 0
    var jumlahSudahDinilai = 0

    forEach { m ->
        val mulai = LocalDate.parse(m.tglMulai)
        val selesai = LocalDate.parse(m.tglSelesai)
        val status = StatusMagang.dari(mulai, selesai, hariIni)
        val sudahDinilai = m.nilaiDosen != null
        if (sudahDinilai) jumlahSudahDinilai++
        else if (m.statusReviewDosen != null &&            // laporan sudah diunggah
            AturanPenilaianDosen.dalamJendelaNilai(mulai, selesai, hariIni)
        ) jumlahPerluDinilai++

        // Progres: hanya yang sedang dalam periode
        if (status == StatusMagang.AKTIF_BERJALAN) {
            val total = (ChronoUnit.DAYS.between(mulai, selesai) + 1).toInt()
            val hariKe = (ChronoUnit.DAYS.between(mulai, hariIni) + 1).toInt()
            progres += ProgresUi(
                magangId = m.magangId,
                nama = m.namaMahasiswa,
                perusahaan = m.namaPerusahaan,
                hariKe = hariKe,
                totalHari = total,
                persen = (hariKe * 100f / total).roundToInt()
            )
        }

        // Laporan menunggu review dosen (yang sudah dinilai dianggap beres)
        if (m.statusReviewDosen == StatusReview.MENUNGGU && !sudahDinilai) {
            review += TindakanUi(
                key = "review-${m.magangId}",
                magangId = m.magangId,
                teks = "Laporan ${m.namaMahasiswa} menunggu review",
                jenis = JenisTindakan.REVIEW_LAPORAN
            )
        }

        // Selesai, belum dinilai, jendela 14 hari masih terbuka
        if (status == StatusMagang.SELESAI && !sudahDinilai &&
            AturanPenilaianDosen.dalamJendelaNilai(mulai, selesai, hariIni)
        ) {
            val batas = formatTanggal(AturanPenilaianDosen.batasNilai(selesai))
            belumDinilai += TindakanUi(
                key = "nilai-${m.magangId}",
                magangId = m.magangId,
                teks = "${m.namaMahasiswa} belum dinilai - batas $batas",
                jenis = JenisTindakan.BELUM_DINILAI
            )
        }
    }

    val semuaTindakan = review + belumDinilai
    return BerandaDosenUiState(
        memuat = false,
        nama = nama,
        sedangBerjalan = progres.size,
        perluDinilai = jumlahPerluDinilai,
        sudahDinilai = jumlahSudahDinilai,
        totalTindakan = semuaTindakan.size,
        tindakan = semuaTindakan.take(MAKS_TINDAKAN),
        progres = progres.take(MAKS_PROGRES)
    )
}