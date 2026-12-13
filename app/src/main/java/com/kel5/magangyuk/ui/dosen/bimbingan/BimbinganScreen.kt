package com.kel5.magangyuk.ui.dosen.bimbingan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kel5.magangyuk.MagangYukApp
import com.kel5.magangyuk.ui.common.ChipTone
import com.kel5.magangyuk.ui.common.EmptyState
import com.kel5.magangyuk.ui.common.InfoBanner
import com.kel5.magangyuk.ui.common.InitialAvatar
import com.kel5.magangyuk.ui.common.StatusChip
import com.kel5.magangyuk.ui.navigation.LocalUserId
import com.kel5.magangyuk.ui.theme.*
import com.kel5.magangyuk.util.StatusMagang

@Composable
fun BimbinganRoute(modifier: Modifier = Modifier) {
    val app = LocalContext.current.applicationContext as MagangYukApp
    val dosenId = LocalUserId.current

    val viewModel: BimbinganViewModel = viewModel(
        key = "bimbingan_$dosenId",
        factory = BimbinganViewModel.factory(app.bimbinganRepository, dosenId)
    )
    val state by viewModel.uiState.collectAsState()

    BimbinganScreen(state = state, modifier = modifier)
}

@Composable
fun BimbinganScreen(
    state: BimbinganUiState,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize().background(CreamLight)) {
        when {
            state.memuat -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Navy)
            }

            state.grup.isEmpty() -> {
                Box(Modifier.padding(16.dp)) { BimbinganHeader() }
                EmptyState(
                    icon = Icons.Default.People,
                    text = "Belum ada mahasiswa bimbingan"
                )
            }

            else -> LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "header") { BimbinganHeader() }

                state.grup.forEach { grup ->
                    // Header perusahaan + jumlah mahasiswa
                    item(key = "perusahaan-${grup.namaPerusahaan}") {
                        GrupHeader(grup.namaPerusahaan, grup.mahasiswa.size)
                    }
                    // key harus unik antar SEMUA item di LazyColumn, makanya diberi awalan
                    items(grup.mahasiswa, key = { "magang-${it.magangId}" }) { item ->
                        MahasiswaCard(item)
                    }
                }
            }
        }
    }
}

@Composable
private fun BimbinganHeader() {
    Column {
        Text(
            text = "Mahasiswa Bimbingan",
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = Navy
        )
        Text(
            text = "Daftar mahasiswa yang kamu bimbing. Hanya untuk dilihat.",
            style = MaterialTheme.typography.bodyMedium,
            color = StatusGrayText,
            modifier = Modifier.padding(top = 4.dp)
        )
        InfoBanner(
            text = "Menu ini bersifat informatif (read-only). Mahasiswa terdaftar otomatis sesuai SK Pembimbingan Kampus.",
            modifier = Modifier.padding(top = 16.dp)
        )
    }
}

@Composable
private fun GrupHeader(namaPerusahaan: String, jumlah: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = namaPerusahaan,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = Navy,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "$jumlah mahasiswa",
            style = MaterialTheme.typography.labelMedium,
            color = StatusGrayText,
            modifier = Modifier
                .padding(start = 8.dp)
                .background(GrayCream, RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun MahasiswaCard(item: BimbinganUiItem) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InitialAvatar(name = item.nama, size = 44.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.nama,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Navy,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "NIM ${item.nim}",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusGrayText
                    )
                }
                StatusChip(text = labelStatus(item.status), tone = toneStatus(item.status))
            }
            Row(
                modifier = Modifier.padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.School,
                    contentDescription = null,
                    tint = StatusGrayText,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = item.prodi,
                    style = MaterialTheme.typography.bodyMedium,
                    color = StatusGrayText
                )
            }
        }
    }
}

private fun labelStatus(status: StatusMagang) = when (status) {
    StatusMagang.BELUM_MULAI -> "Belum Mulai"
    StatusMagang.AKTIF_BERJALAN -> "Aktif Berjalan"
    StatusMagang.SELESAI -> "Selesai"
}

// TODO: samakan dengan pemetaan di menu Magang mahasiswa, terutama warna "Selesai"
private fun toneStatus(status: StatusMagang) = when (status) {
    StatusMagang.BELUM_MULAI -> ChipTone.GRAY
    StatusMagang.AKTIF_BERJALAN -> ChipTone.BLUE
    StatusMagang.SELESAI -> ChipTone.GREEN
}