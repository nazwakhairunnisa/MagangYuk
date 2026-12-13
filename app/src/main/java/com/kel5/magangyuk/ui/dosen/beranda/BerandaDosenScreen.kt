package com.kel5.magangyuk.ui.dosen.beranda

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kel5.magangyuk.MagangYukApp
import com.kel5.magangyuk.ui.common.ChipTone
import com.kel5.magangyuk.ui.common.InitialAvatar
import com.kel5.magangyuk.ui.common.StatusChip
import com.kel5.magangyuk.ui.navigation.LocalUserId
import com.kel5.magangyuk.ui.theme.*

@Composable
fun BerandaDosenRoute(
    onDetail: (Long) -> Unit,
    onLihatSemua: () -> Unit,
    modifier: Modifier = Modifier
) {
    val app = LocalContext.current.applicationContext as MagangYukApp
    val dosenId = LocalUserId.current

    val viewModel: BerandaDosenViewModel = viewModel(
        key = "beranda_dosen_$dosenId",
        factory = BerandaDosenViewModel.factory(app.penilaianDosenRepository, dosenId)
    )
    val state by viewModel.uiState.collectAsState()

    BerandaDosenScreen(state, onDetail, onLihatSemua, modifier)
}

@Composable
fun BerandaDosenScreen(
    state: BerandaDosenUiState,
    onDetail: (Long) -> Unit,
    onLihatSemua: () -> Unit,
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
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "judul") {
            Column {
                Text(
                    text = "Beranda",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = Navy
                )
                if (state.nama.isNotBlank()) {
                    Text(
                        text = state.nama,
                        style = MaterialTheme.typography.bodyMedium,
                        color = StatusGrayText,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        item(key = "ringkasan") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KotakAngka(state.sedangBerjalan, "Sedang Berjalan")
                KotakAngka(state.perluDinilai, "Perlu Dinilai")
                KotakAngka(state.sudahDinilai, "Sudah Dinilai")
            }
        }

        // ---------- Perlu Tindakan ----------
        item(key = "judul-tindakan") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Notifications, contentDescription = null, tint = Navy, modifier = Modifier.size(20.dp))
                Text(
                    text = "Perlu Tindakan",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Navy,
                    modifier = Modifier.weight(1f)
                )
                if (state.totalTindakan > 0) {
                    Text(
                        text = state.totalTindakan.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = StatusYellowText,
                        modifier = Modifier
                            .background(StatusYellowBg, RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
        item(key = "kartu-tindakan") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(White, RoundedCornerShape(20.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                if (state.tindakan.isEmpty()) {
                    Text(
                        text = "Tidak ada yang perlu ditindak saat ini.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = StatusGrayText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                    )
                } else {
                    state.tindakan.forEachIndexed { i, t ->
                        if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(CreamLight))
                        BarisTindakan(t, onClick = { onDetail(t.magangId) })
                    }
                }
            }
        }

        // ---------- Progres Mahasiswa ----------
        item(key = "judul-progres") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = Navy, modifier = Modifier.size(20.dp))
                Text(
                    text = "Progres Mahasiswa",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Navy,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Lihat Semua",
                    style = MaterialTheme.typography.bodySmall,
                    color = Navy,
                    modifier = Modifier.clickable(onClick = onLihatSemua).padding(4.dp)
                )
            }
        }
        if (state.progres.isEmpty()) {
            item(key = "kosong-progres") {
                Text(
                    text = "Belum ada mahasiswa yang sedang magang.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StatusGrayText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                )
            }
        } else {
            items(state.progres, key = { "progres-${it.magangId}" }) { KartuProgres(it) }
        }
    }
}

// RowScope supaya bisa pakai weight(1f): tiga kotak sama lebar
@Composable
private fun RowScope.KotakAngka(angka: Int, label: String) {
    Column(
        modifier = Modifier
            .weight(1f)
            .background(White, RoundedCornerShape(16.dp))
            .padding(horizontal = 8.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = angka.toString(),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = Navy
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = StatusGrayText,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun BarisTindakan(item: TindakanUi, onClick: () -> Unit) {
    val review = item.jenis == JenisTindakan.REVIEW_LAPORAN
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(if (review) GrayCream else StatusRedBg, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (review) Icons.Default.Description else Icons.Default.Warning,
                contentDescription = null,
                tint = if (review) Navy else ActionRed,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = item.teks,
            style = MaterialTheme.typography.bodyMedium,
            color = Navy,
            modifier = Modifier.weight(1f)
        )
        if (review) StatusChip("Menunggu", ChipTone.YELLOW)
        else StatusChip("Belum Dinilai", ChipTone.GRAY)
    }
}

@Composable
private fun KartuProgres(item: ProgresUi) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(White, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            InitialAvatar(name = item.nama, size = 44.dp)
            Column {
                Text(
                    text = item.nama,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Navy
                )
                Text(item.perusahaan, style = MaterialTheme.typography.bodySmall, color = StatusGrayText)
            }
        }
        // Bar progres digambar manual: kotak abu, di dalamnya kotak navy selebar persentase
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .background(GrayCream, RoundedCornerShape(50))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((item.persen / 100f).coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(Navy, RoundedCornerShape(50))
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = "Hari ke-${item.hariKe} dari ${item.totalHari}",
                style = MaterialTheme.typography.bodySmall,
                color = StatusGrayText
            )
            Text(
                text = "${item.persen}%",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = Navy
            )
        }
    }
}