package com.kel5.magangyuk.ui.dosen.penilaian

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kel5.magangyuk.data.local.dao.PenilaianDosenItem
import com.kel5.magangyuk.data.local.entity.StatusReview
import com.kel5.magangyuk.data.repository.PenilaianDosenRepository
import com.kel5.magangyuk.util.AturanPenilaianDosen
import com.kel5.magangyuk.util.NilaiCalculator
import com.kel5.magangyuk.util.StatusMagang
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

// Satu mahasiswa = satu status yang menjawab "apa yang harus dilakukan dosen?"
enum class StatusPenilaian {
    BELUM_MULAI, AKTIF, MENUNGGU_REVIEW, PERLU_DINILAI, MENUNGGU_REVISI, MENUNGGU_LAPORAN, DITUTUP, TUNTAS
}

data class PenilaianUiItem(
    val magangId: Long,
    val nama: String,
    val nim: String,
    val namaPerusahaan: String,
    val status: StatusPenilaian,
    val keterangan: String?,         // baris kecil di bawah chip (batas waktu), boleh kosong
    val dalamPeriode: Boolean,       // untuk hitungan kartu "Sedang Berjalan"
    val nilaiDosen: Int?,
    val nilaiMitra: Double?,
    val nilaiAkhir: Double?,         // hanya terisi kalau dua nilai sudah ada
    val bisaBeriNilai: Boolean
)

data class PenilaianUiState(
    val memuat: Boolean = true,
    val sedangBerjalan: Int = 0,
    val perluDinilai: Int = 0,
    val sudahDinilai: Int = 0,
    val items: List<PenilaianUiItem> = emptyList()
)

class PenilaianViewModel(
    repository: PenilaianDosenRepository,
    dosenId: Long
) : ViewModel() {

    val uiState: StateFlow<PenilaianUiState> = repository.observePenilaian(dosenId)
        .map { daftar ->
            val hariIni = LocalDate.now()
            val items = daftar.map { it.keUi(hariIni) }
            PenilaianUiState(
                memuat = false,
                sedangBerjalan = items.count { it.dalamPeriode },
                perluDinilai = items.count { it.status == StatusPenilaian.PERLU_DINILAI },
                sudahDinilai = items.count { it.status == StatusPenilaian.TUNTAS },
                items = items
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PenilaianUiState())

    init {
        // Cek notifikasi "magang selesai" saat data dimuat
        viewModelScope.launch { repository.periksaMagangSelesai() }
    }

    companion object {
        fun factory(repository: PenilaianDosenRepository, dosenId: Long) = viewModelFactory {
            initializer { PenilaianViewModel(repository, dosenId) }
        }
    }
}

private fun PenilaianDosenItem.keUi(hariIni: LocalDate): PenilaianUiItem {
    val mulai = LocalDate.parse(tglMulai)
    val selesai = LocalDate.parse(tglSelesai)
    val statusMagang = StatusMagang.dari(mulai, selesai, hariIni)
    val dalamPeriode = statusMagang == StatusMagang.AKTIF_BERJALAN
    val sudahDinilai = nilaiDosen != null
    val dalamJendela = AturanPenilaianDosen.dalamJendelaNilai(mulai, selesai, hariIni)
    val batasUnggahLewat = hariIni.isAfter(AturanPenilaianDosen.batasUnggahLaporan(selesai))

    // Dicek berurutan, yang pertama cocok menang
    val status = when {
        sudahDinilai -> StatusPenilaian.TUNTAS
        statusMagang == StatusMagang.BELUM_MULAI -> StatusPenilaian.BELUM_MULAI
        sudahUnggahLaporan ->
            when {
                !dalamJendela -> StatusPenilaian.DITUTUP
                statusReviewDosen == StatusReview.REVISI -> StatusPenilaian.MENUNGGU_REVISI
                statusReviewDosen == StatusReview.DISETUJUI -> StatusPenilaian.PERLU_DINILAI
                else -> StatusPenilaian.MENUNGGU_REVIEW
            }
        // Di bawah ini laporan belum ada
        dalamPeriode -> StatusPenilaian.AKTIF
        !batasUnggahLewat -> StatusPenilaian.MENUNGGU_LAPORAN
        else -> StatusPenilaian.DITUTUP
    }

    val keterangan = when (status) {
        StatusPenilaian.PERLU_DINILAI ->
            "Batas penilaian: ${formatTanggal(AturanPenilaianDosen.batasNilai(selesai))}"
        StatusPenilaian.MENUNGGU_LAPORAN ->
            "Batas unggah laporan: ${formatTanggal(AturanPenilaianDosen.batasUnggahLaporan(selesai))}"
        StatusPenilaian.MENUNGGU_REVIEW -> "Laporan menunggu review dosen"
        StatusPenilaian.MENUNGGU_REVISI ->
            "Menunggu mahasiswa unggah ulang laporan"
        StatusPenilaian.DITUTUP ->
            if (sudahUnggahLaporan) "Batas penilaian sudah lewat"
            else "Laporan tidak diunggah sampai batas waktu"
        else -> null
    }

    val akhir = if (nilaiDosen != null && nilaiMitra != null)
        NilaiCalculator.nilaiAkhir(nilaiMitra, nilaiDosen.toDouble())
    else null

    return PenilaianUiItem(
        magangId = magangId,
        nama = namaMahasiswa,
        nim = nim,
        namaPerusahaan = namaPerusahaan,
        status = status,
        keterangan = keterangan,
        dalamPeriode = dalamPeriode,
        nilaiDosen = nilaiDosen,
        nilaiMitra = nilaiMitra,
        nilaiAkhir = akhir,
        // Aturan sederhana yang gampang dijelaskan: chip "Perlu Dinilai" = ada tombol
        bisaBeriNilai = status == StatusPenilaian.PERLU_DINILAI
    )
}

internal val NAMA_BULAN = listOf(
    "Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agt", "Sep", "Okt", "Nov", "Des"
)

// Ditulis manual supaya singkatannya pasti "Agt", sama seperti layar lain
internal fun formatTanggal(tgl: LocalDate): String =
    "${tgl.dayOfMonth} ${NAMA_BULAN[tgl.monthValue - 1]} ${tgl.year}"