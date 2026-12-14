package com.kel5.magangyuk.ui.mitra.magang

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kel5.magangyuk.MagangYukApp
import com.kel5.magangyuk.data.local.dao.MagangDetailItem
import com.kel5.magangyuk.data.repository.HasilReview
import com.kel5.magangyuk.ui.common.ChipTone
import com.kel5.magangyuk.ui.common.InitialAvatar
import com.kel5.magangyuk.ui.common.SegmentedToggle
import com.kel5.magangyuk.ui.common.StatusChip
import com.kel5.magangyuk.ui.theme.CreamLight
import com.kel5.magangyuk.ui.theme.CreamYellow
import com.kel5.magangyuk.ui.theme.Navy
import com.kel5.magangyuk.ui.theme.StatusGrayText
import com.kel5.magangyuk.ui.theme.White
import com.kel5.magangyuk.util.BerkasHelper
import com.kel5.magangyuk.util.StatusMagang
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private val TABS = listOf("Presensi", "Logbook", "Laporan")

@Composable
fun DetailMagangScreen(
    magangId: Long,
    onBack: () -> Unit
) {
    val app = LocalContext.current.applicationContext as MagangYukApp
    // key dipakai supaya tiap magangId punya ViewModel sendiri
    val viewModel: DetailMagangViewModel = viewModel(
        key = "detail_magang_$magangId",
        factory = DetailMagangViewModelFactory(app, magangId)
    )
    val state by viewModel.uiState.collectAsState()
    // rememberSaveable: tab yang dipilih tidak hilang saat layar diputar
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val context = LocalContext.current

    // Mengamati nilai mitra untuk magang ini. null = belum dinilai
    val nilaiMitra by remember(magangId) {
        app.penilaianRepository.observeMitra(magangId)
    }.collectAsState(initial = null)

    // true = popup terbuka
    var dialogSetujui by remember { mutableStateOf(false) }
    var dialogRevisi by remember { mutableStateOf(false) }
    var sheetNilai by remember { mutableStateOf(false) }

    fun tampilPesan(pesan: String) =
        Toast.makeText(context, pesan, Toast.LENGTH_SHORT).show()

    if (dialogSetujui) {
        state.laporan?.let { laporan ->
            DialogSetujuiLaporan(
                laporan = laporan,
                onBatal = { dialogSetujui = false },
                onYa = {
                    dialogSetujui = false
                    viewModel.setujui("") { tampilPesan(pesanReview(it, "Laporan disetujui")) }
                }
            )
        }
    }

    if (dialogRevisi) {
        DialogRevisiLaporan(
            catatanAwal = "",
            onBatal = { dialogRevisi = false },
            onYa = { catatan ->
                dialogRevisi = false
                viewModel.revisi(catatan) { tampilPesan(pesanReview(it, "Permintaan revisi terkirim")) }
            }
        )
    }

    // Popup form nilai mitra
    if (sheetNilai) {
        FormNilaiMitraSheet(
            magangId = magangId,
            onDismiss = { sheetNilai = false }
        )
    }

    Scaffold(
        containerColor = CreamLight,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { HeaderDetailMagang(onBack) }
    ) { padding ->
        val detail = state.detail
        if (detail == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text(
                    text = if (state.loading) "Memuat..." else "Data magang tidak ditemukan",
                    color = StatusGrayText,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                KartuInfoMagang(detail)
                SegmentedToggle(
                    options = TABS,
                    selectedIndex = tab,
                    onSelect = { tab = it }
                )
                when (tab) {
                    0 -> TabPresensi(state.presensi)
                    1 -> TabLogbook(state.logbook)
                    else -> TabLaporan(
                        laporan = state.laporan,
                        wajibLaporan = detail.wajibLaporanMitra,
                        bisaBeriNilai = bisaBeriNilai(detail),
                        onLihat = { path ->
                            val pesan = when (BerkasHelper.lihat(context, path)) {
                                BerkasHelper.Hasil.BERHASIL -> null
                                BerkasHelper.Hasil.TIDAK_ADA -> "File tidak ditemukan"
                                BerkasHelper.Hasil.TIDAK_ADA_APLIKASI -> "Tidak ada aplikasi untuk membuka file ini"
                                BerkasHelper.Hasil.GAGAL -> "Gagal memproses file"
                            }
                            if (pesan != null) tampilPesan(pesan)
                        },
                        onSetujuiClick = { dialogSetujui = true },
                        onRevisiClick = { dialogRevisi = true },
                        onBeriNilai = { sheetNilai = true },
                        sudahDinilai = nilaiMitra != null,
                        // Batas menilai = tanggal selesai + 7 hari (sama dengan aturan bisaBeriNilai)
                        batasNilai = LocalDate.parse(detail.tglSelesai).plusDays(7))
                }
            }
        }
    }
}

// Ubah hasil review jadi teks Toast
private fun pesanReview(hasil: HasilReview, sukses: String): String = when (hasil) {
    HasilReview.SUKSES -> sukses
    HasilReview.CATATAN_KOSONG -> "Catatan wajib diisi"
    HasilReview.TIDAK_BERLAKU -> "Laporan sudah tidak bisa direview"
    HasilReview.TIDAK_DITEMUKAN -> "Data tidak ditemukan"
}

@Composable
private fun HeaderDetailMagang(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Navy)
            .statusBarsPadding()
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = CreamYellow)
        }
        Text(
            text = "Detail Pelamar",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = CreamYellow
        )
    }
}

@Composable
private fun KartuInfoMagang(detail: MagangDetailItem) {
    val mulai = LocalDate.parse(detail.tglMulai)
    val selesai = LocalDate.parse(detail.tglSelesai)
    val status = StatusMagang.dari(mulai, selesai)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(White, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            InitialAvatar(name = detail.namaMahasiswa, size = 56.dp)
            Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(
                    text = detail.namaMahasiswa,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )
                Text(
                    text = "NIM ${detail.nim}",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusGrayText
                )
            }
            when (status) {
                StatusMagang.BELUM_MULAI -> StatusChip("Belum Mulai", ChipTone.GRAY)
                StatusMagang.AKTIF_BERJALAN -> StatusChip("Aktif Berjalan", ChipTone.BLUE)
                StatusMagang.SELESAI -> StatusChip("Selesai", ChipTone.GREEN)
            }
        }

        // Kotak kecil krem muda, sesuai komponen "kotak info" di spesifikasi
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CreamLight, RoundedCornerShape(10.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Posisi: ${detail.posisi}",
                style = MaterialTheme.typography.bodySmall,
                fontSize = 13.sp,
                color = Navy
            )
            Text(
                text = "Periode: ${formatPeriode(mulai, selesai)}",
                style = MaterialTheme.typography.bodySmall,
                fontSize = 13.sp,
                color = Navy
            )
        }
    }
}

@Composable
private fun TabPlaceholder(teks: String) {
    Text(text = teks, color = StatusGrayText, style = MaterialTheme.typography.bodyMedium)
}

// Contoh hasil: "1 Agt - 30 Sep 2026 (Durasi 2 Bulan)"
private fun formatPeriode(mulai: LocalDate, selesai: LocalDate): String {
    val bulan = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agt", "Sep", "Okt", "Nov", "Des")
    val durasi = maxOf(ChronoUnit.MONTHS.between(mulai, selesai.plusDays(1)), 1L)
    val awal = if (mulai.year == selesai.year) {
        "${mulai.dayOfMonth} ${bulan[mulai.monthValue - 1]}"
    } else {
        "${mulai.dayOfMonth} ${bulan[mulai.monthValue - 1]} ${mulai.year}"
    }
    val akhir = "${selesai.dayOfMonth} ${bulan[selesai.monthValue - 1]} ${selesai.year}"
    return "$awal - $akhir (Durasi $durasi Bulan)"
}

private fun bisaBeriNilai(detail: MagangDetailItem): Boolean {
    val hariIni = LocalDate.now()
    return !hariIni.isBefore(LocalDate.parse(detail.tglMulai)) &&
            !hariIni.isAfter(LocalDate.parse(detail.tglSelesai).plusDays(7))
}