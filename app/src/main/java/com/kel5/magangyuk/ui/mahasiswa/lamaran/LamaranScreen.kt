package com.kel5.magangyuk.ui.mahasiswa.lamaran

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.kel5.magangyuk.data.local.entity.StatusLamaran
import com.kel5.magangyuk.data.repository.MAKS_LAMARAN_AKTIF
import com.kel5.magangyuk.ui.common.AppButton
import com.kel5.magangyuk.ui.common.AppButtonStyle
import com.kel5.magangyuk.ui.common.ChipTone
import com.kel5.magangyuk.ui.common.EmptyState
import com.kel5.magangyuk.ui.common.FilterChipItem
import com.kel5.magangyuk.ui.common.InitialAvatar
import com.kel5.magangyuk.ui.common.StatusChip
import com.kel5.magangyuk.ui.common.WarningBanner
import com.kel5.magangyuk.ui.theme.*

@Composable
fun LamaranRoute(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val app = context.applicationContext as MagangYukApp

    val session by app.sessionManager.session.collectAsState(initial = null)
    val mahasiswaId = session?.userId ?: return

    val viewModel: LamaranViewModel = viewModel(
        key = "lamaran_$mahasiswaId",
        factory = LamaranViewModel.factory(
            app.lamaranRepository,
            app.tawaranRepository,
            mahasiswaId
        )
    )
    val state by viewModel.uiState.collectAsState()

    // Tampilkan hasil aksi sekali, lalu hapus dari state supaya tidak muncul ulang
    // (misalnya saat layar diputar).
    LaunchedEffect(state.aksi.pesan) {
        state.aksi.pesan?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.onPesanDibaca()
        }
    }

    // Dialog tampil kalau state.aksi.dialog tidak null
    state.aksi.dialog?.let { dialog ->
        TawaranDialog(
            dialog = dialog,
            memproses = state.aksi.memproses,
            onConfirm = viewModel::onDialogConfirm,
            onDismiss = viewModel::onDialogDismiss
        )
    }

    LamaranScreen(
        state = state,
        onFilterChange = viewModel::onFilterChange,
        onTerimaTawaran = viewModel::onTerimaClick,
        onTolakTawaran = viewModel::onTolakClick,
        modifier = modifier
    )
}

@Composable
fun LamaranScreen(
    state: LamaranUiState,
    onFilterChange: (FilterLamaran) -> Unit,
    onTerimaTawaran: (Long) -> Unit,
    onTolakTawaran: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize().background(CreamLight)) {
        // Judul, subjudul, pill jumlah lamaran aktif
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp)) {
            Text(
                text = "Lamaran Saya",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = Navy
            )
            Text(
                text = "Pantau status lamaran dan tawaran magangmu.",
                style = MaterialTheme.typography.bodyMedium,
                color = StatusGrayText,
                modifier = Modifier.padding(top = 4.dp)
            )
            Text(
                text = "${state.jumlahAktif} dari $MAKS_LAMARAN_AKTIF lamaran aktif",
                style = MaterialTheme.typography.labelLarge,
                color = Navy,
                modifier = Modifier
                    .padding(top = 12.dp)
                    .background(GrayCream, RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        // Chip filter, bisa digeser kiri-kanan
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterLamaran.entries.forEach { f ->
                FilterChipItem(
                    text = f.label,
                    selected = state.filter == f,
                    onClick = { onFilterChange(f) }
                )
            }
        }

        when {
            state.memuat -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Navy)
            }
            state.tampil.isEmpty() -> EmptyState(
                icon = Icons.Default.Email,
                text = if (state.semua.isEmpty()) "Belum ada lamaran. Yuk cari lowongan!"
                else "Tidak ada lamaran dengan status ini."
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // key = id: Compose bisa membedakan item saat daftar berubah/difilter
                items(state.tampil, key = { it.id }) { item ->
                    LamaranCard(
                        item = item,
                        onTerima = { onTerimaTawaran(item.id) },
                        onTolak = { onTolakTawaran(item.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LamaranCard(
    item: LamaranUiItem,
    onTerima: () -> Unit,
    onTolak: () -> Unit
) {
    // Avatar krem untuk yang masih "hidup", abu untuk yang sudah selesai/gagal
    val aktif = item.status == StatusLamaran.MENUNGGU ||
            item.status == StatusLamaran.DITERIMA ||
            item.status == StatusLamaran.DIKONFIRMASI

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InitialAvatar(name = item.namaPerusahaan, highlighted = aktif, size = 48.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.posisi,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Navy,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.namaPerusahaan,
                        style = MaterialTheme.typography.bodyMedium,
                        color = StatusGrayText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = StatusGrayText,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Dikirim ${item.tglKirimText}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StatusGrayText
                )
            }

            // Bagian tawaran: hanya untuk status Diterima
            if (item.status == StatusLamaran.DITERIMA && item.sisaHari != null) {
                if (item.sisaHari > 0) {
                    WarningBanner(
                        text = "Sisa ${item.sisaHari} hari untuk konfirmasi tawaran",
                        modifier = Modifier.padding(top = 12.dp)
                    )
                    Row(
                        modifier = Modifier.padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AppButton(
                            text = "Terima Tawaran",
                            onClick = onTerima,
                            style = AppButtonStyle.POSITIVE,
                            modifier = Modifier.weight(1f)
                        )
                        AppButton(
                            text = "Tolak Tawaran",
                            onClick = onTolak,
                            style = AppButtonStyle.DESTRUCTIVE_OUTLINE,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    // Waktu habis tapi belum diproses jadi Kedaluwarsa (ditangani di langkah berikutnya)
                    WarningBanner(
                        text = "Waktu konfirmasi tawaran sudah habis",
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }
        }
    }
}

private fun labelStatus(status: StatusLamaran) = when (status) {
    StatusLamaran.MENUNGGU -> "Menunggu"
    StatusLamaran.DITERIMA -> "Diterima"
    StatusLamaran.DIKONFIRMASI -> "Dikonfirmasi"
    StatusLamaran.DITOLAK -> "Ditolak"
    StatusLamaran.DIBATALKAN -> "Dibatalkan"
    StatusLamaran.KEDALUWARSA -> "Kedaluwarsa"
}

// Warna sesuai spesifikasi A.2
private fun toneStatus(status: StatusLamaran) = when (status) {
    StatusLamaran.MENUNGGU -> ChipTone.YELLOW
    StatusLamaran.DITERIMA, StatusLamaran.DIKONFIRMASI -> ChipTone.GREEN
    StatusLamaran.DITOLAK -> ChipTone.RED
    StatusLamaran.DIBATALKAN, StatusLamaran.KEDALUWARSA -> ChipTone.GRAY
}