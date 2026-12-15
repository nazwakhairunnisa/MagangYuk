package com.kel5.magangyuk.ui.dosen.penilaian

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kel5.magangyuk.MagangYukApp
import com.kel5.magangyuk.ui.common.AppButton
import com.kel5.magangyuk.ui.common.ChipTone
import com.kel5.magangyuk.ui.common.EmptyState
import com.kel5.magangyuk.ui.common.InitialAvatar
import com.kel5.magangyuk.ui.common.StatusChip
import com.kel5.magangyuk.ui.navigation.LocalUserId
import com.kel5.magangyuk.ui.theme.*
import com.kel5.magangyuk.util.NilaiCalculator

@Composable
fun PenilaianRoute(
    // TODO: sambungkan ke rute Detail Penilaian dan Form Nilai Akademik saat dua layar itu dibuat
    onDetail: (Long) -> Unit = {},
    onBeriNilai: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val app = LocalContext.current.applicationContext as MagangYukApp
    val dosenId = LocalUserId.current

    val viewModel: PenilaianViewModel = viewModel(
        key = "penilaian_dosen_$dosenId",
        factory = PenilaianViewModel.factory(app.penilaianDosenRepository, dosenId)
    )
    val state by viewModel.uiState.collectAsState()

    PenilaianScreen(state, onDetail, onBeriNilai, modifier)
}

@Composable
fun PenilaianScreen(
    state: PenilaianUiState,
    onDetail: (Long) -> Unit,
    onBeriNilai: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (state.memuat) {
        Box(modifier.fillMaxSize().background(CreamLight), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Navy)
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(CreamLight),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "judul") {
            Column {
                Text(
                    text = "Penilaian",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = Navy
                )
                Text(
                    text = "Pantau penyelesaian magang dan beri nilai akademik.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StatusGrayText,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        item(key = "ringkasan") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RingkasanCard("Sedang Berjalan", state.sedangBerjalan, StatusBlueText, "Aktif", ChipTone.BLUE)
                RingkasanCard("Perlu Dinilai", state.perluDinilai, StatusYellowText, "Segera", ChipTone.YELLOW)
                RingkasanCard("Sudah Dinilai", state.sudahDinilai, StatusGreenText, "Tuntas", ChipTone.GREEN)
            }
        }

        item(key = "judul-daftar") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Daftar Mahasiswa Bimbingan",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Navy
                )
                Text(
                    text = "${state.items.size} Mahasiswa",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusGrayText
                )
            }
        }

        if (state.items.isEmpty()) {
            item(key = "kosong") {
                // tinggi dibatasi karena item LazyColumn tidak punya tinggi tak terbatas
                EmptyState(
                    icon = Icons.Default.Star,
                    text = "Belum ada mahasiswa bimbingan",
                    modifier = Modifier.height(240.dp)
                )
            }
        } else {
            items(state.items, key = { "magang-${it.magangId}" }) { item ->
                PenilaianCard(
                    item = item,
                    onDetail = { onDetail(item.magangId) },
                    onBeriNilai = { onBeriNilai(item.magangId) }
                )
            }
        }
    }
}

// RowScope: supaya bisa pakai weight(1f), tiga kartu sama lebar
@Composable
private fun RowScope.RingkasanCard(
    label: String,
    angka: Int,
    warnaAngka: Color,
    chipText: String,
    tone: ChipTone
) {
    Column(
        modifier = Modifier
            .weight(1f)
            .background(White, RoundedCornerShape(16.dp))
            .padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = StatusGrayText,
            textAlign = TextAlign.Center
        )
        Text(
            text = angka.toString(),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = warnaAngka
        )
        StatusChip(text = chipText, tone = tone)
    }
}

@Composable
private fun PenilaianCard(
    item: PenilaianUiItem,
    onDetail: () -> Unit,
    onBeriNilai: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                InitialAvatar(name = item.nama, size = 44.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.nama,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Navy
                    )
                    Text(
                        text = "${item.nim} · ${item.namaPerusahaan}",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusGrayText
                    )
                }
            }

            // Chip status + keterangan batas waktu (kalau ada) di bawahnya
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StatusChip(text = labelStatus(item.status), tone = toneStatus(item.status))
                item.keterangan?.let {
                    Text(text = it, style = MaterialTheme.typography.bodySmall, color = StatusGrayText)
                }
            }

            // Kotak Dosen | Mitra | Akhir hanya untuk yang sudah dinilai dosen
            if (item.status == StatusPenilaian.TUNTAS) {
                NilaiBox(item)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AppButton(text = "Detail", onClick = onDetail, modifier = Modifier.weight(1f))
                if (item.bisaBeriNilai) {
                    // Tombol sekunder abu krem (Figma). Dibuat lokal, AppButton belum punya gaya ini.
                    Button(
                        onClick = onBeriNilai,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = GrayCream, contentColor = Navy)
                    ) { Text("Beri Nilai") }
                }
            }
        }
    }
}

@Composable
private fun NilaiBox(item: PenilaianUiItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CreamLight, RoundedCornerShape(12.dp))
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NilaiKolom("Dosen", item.nilaiDosen?.let { NilaiCalculator.format(it.toDouble()) } ?: "-", Navy)
        Box(Modifier.width(1.dp).height(32.dp).background(GrayCream))
        NilaiKolom("Mitra", item.nilaiMitra?.let { NilaiCalculator.format(it) } ?: "-", Navy)
        Box(Modifier.width(1.dp).height(32.dp).background(GrayCream))
        NilaiKolom("Akhir", item.nilaiAkhir?.let { NilaiCalculator.format(it) } ?: "-", StatusGreenText)
    }
}

@Composable
private fun RowScope.NilaiKolom(label: String, nilai: String, warna: Color) {
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = StatusGrayText)
        Text(
            text = nilai,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = warna
        )
    }
}

private fun labelStatus(status: StatusPenilaian) = when (status) {
    StatusPenilaian.BELUM_MULAI -> "● Belum Mulai"
    StatusPenilaian.AKTIF -> "● Aktif"
    StatusPenilaian.PERLU_DINILAI -> "● Perlu Dinilai"
    StatusPenilaian.MENUNGGU_REVIEW -> "● Menunggu Review"
    StatusPenilaian.MENUNGGU_REVISI -> "● Menunggu Laporan Revisi"
    StatusPenilaian.MENUNGGU_LAPORAN -> "● Menunggu Laporan"
    StatusPenilaian.DITUTUP -> "● Ditutup"
    StatusPenilaian.TUNTAS -> "● Tuntas"
}

private fun toneStatus(status: StatusPenilaian) = when (status) {
    StatusPenilaian.BELUM_MULAI, StatusPenilaian.MENUNGGU_LAPORAN -> ChipTone.GRAY
    StatusPenilaian.AKTIF -> ChipTone.BLUE
    StatusPenilaian.PERLU_DINILAI -> ChipTone.YELLOW
    StatusPenilaian.MENUNGGU_REVIEW -> ChipTone.YELLOW
    StatusPenilaian.DITUTUP, StatusPenilaian.MENUNGGU_REVISI -> ChipTone.RED
    StatusPenilaian.TUNTAS -> ChipTone.GREEN
}