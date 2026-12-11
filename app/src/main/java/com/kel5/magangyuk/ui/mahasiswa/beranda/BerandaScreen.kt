package com.kel5.magangyuk.ui.mahasiswa.beranda

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kel5.magangyuk.MagangYukApp
import com.kel5.magangyuk.data.local.entity.StatusLamaran
import com.kel5.magangyuk.ui.common.AppButton
import com.kel5.magangyuk.ui.common.ChipTone
import com.kel5.magangyuk.ui.common.InitialAvatar
import com.kel5.magangyuk.ui.common.StatusChip
import com.kel5.magangyuk.ui.mahasiswa.lowongan.LowonganCard
import com.kel5.magangyuk.ui.navigation.LocalUserId
import com.kel5.magangyuk.ui.theme.*
import com.kel5.magangyuk.util.StatusMagang
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun BerandaRoute(
    onLihatSemuaLowongan: () -> Unit,
    onLihatSemuaLamaran: () -> Unit,        // dipakai "Lihat semua" Lamaran DAN tombol Lihat Tawaran
    onLihatMagang: () -> Unit,
    onDetailLowongan: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val app = LocalContext.current.applicationContext as MagangYukApp
    val mahasiswaId = LocalUserId.current
    val viewModel: BerandaViewModel = viewModel(
        key = "beranda_$mahasiswaId",
        factory = BerandaViewModel.factory(mahasiswaId, app.berandaRepository)
    )
    val state by viewModel.uiState.collectAsState()

    BerandaScreen(
        state = state,
        onLihatSemuaLowongan = onLihatSemuaLowongan,
        onLihatSemuaLamaran = onLihatSemuaLamaran,
        onLihatMagang = onLihatMagang,
        onDetailLowongan = onDetailLowongan,
        onBookmark = viewModel::toggleBookmark,
        modifier = modifier
    )
}

// Stateless: hanya menggambar state
@Composable
private fun BerandaScreen(
    state: BerandaUiState,
    onLihatSemuaLowongan: () -> Unit,
    onLihatSemuaLamaran: () -> Unit,
    onLihatMagang: () -> Unit,
    onDetailLowongan: (Long) -> Unit,
    onBookmark: (Long, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    if (state.isLoading) {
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
        item {
            Column {
                Text(
                    text = "Halo, ${state.namaDepan}",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = Navy
                )
                Text(
                    text = "Temukan dan pantau magangmu di satu tempat.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StatusGrayText
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RingkasanCard(
                    label = "Lowongan Terbuka",
                    angka = state.jumlahLowonganTerbuka.toString(),
                    suffix = null,
                    ikon = { IkonBulat(Icons.Default.Work, CreamYellow, Navy) },
                    modifier = Modifier.weight(1f)
                )
                RingkasanCard(
                    label = "Lamaran Aktif",
                    angka = state.jumlahLamaranAktif.toString(),
                    suffix = "/3",
                    ikon = { IkonBulat(Icons.AutoMirrored.Filled.Send, StatusBlueBg, StatusBlueText) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // null -> tidak ada item sama sekali, jadi bagian ini hilang
        state.kartuStatus?.let { kartu ->
            item { KartuStatusMagang(kartu, onLihatSemuaLamaran, onLihatMagang) }
        }

        if (state.lamaranTerbaru.isNotEmpty()) {
            item { JudulBagian("Lamaran Saya", onLihatSemuaLamaran) }
            items(state.lamaranTerbaru, key = { "lamaran-${it.id}" }) { BarisLamaran(it) }
        }

        // Spesifikasi diam soal ini saat mahasiswa sudah magang, jadi tetap tampil.
        // Kalau tim sepakat menyembunyikan: bungkus dengan `if (state.kartuStatus !is KartuStatus.Magang)`
        if (state.rekomendasi.isNotEmpty()) {
            item { JudulBagian("Rekomendasi Lowongan", onLihatSemuaLowongan) }
            items(state.rekomendasi, key = { "rek-${it.lowongan.id}" }) { item ->
                LowonganCard(
                    item = item,
                    onDetailClick = { onDetailLowongan(item.lowongan.id) },
                    onBookmarkClick = { onBookmark(item.lowongan.id, !item.dibookmark) }
                )
            }
        }
    }
}

@Composable
private fun IkonBulat(ikon: androidx.compose.ui.graphics.vector.ImageVector, bg: Color, tint: Color) {
    Box(Modifier.size(36.dp).background(bg, CircleShape), contentAlignment = Alignment.Center) {
        Icon(ikon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun RingkasanCard(
    label: String,
    angka: String,
    suffix: String?,
    ikon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.bodyMedium, color = StatusGrayText,
                    modifier = Modifier.weight(1f))
                ikon()
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(angka, style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold), color = Navy)
                if (suffix != null) {
                    Text(suffix, style = MaterialTheme.typography.titleMedium, color = StatusGrayText,
                        modifier = Modifier.padding(start = 2.dp, bottom = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun KartuStatusMagang(
    kartu: KartuStatus,
    onLihatTawaran: () -> Unit,
    onLihatMagang: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            when (kartu) {
                is KartuStatus.Tawaran -> {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("TAWARAN MAGANG", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = StatusGreenText, modifier = Modifier.weight(1f))
                        StatusChip("Sisa ${kartu.sisaHari} hari", ChipTone.YELLOW)
                    }
                    IsiKartu(kartu.posisi, kartu.namaPerusahaan)
                    Spacer(Modifier.size(12.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Schedule, null, tint = StatusGrayText, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Konfirmasi sebelum ${kartu.batasKonfirmasi.format(FORMAT_TANGGAL)}",
                            style = MaterialTheme.typography.bodyMedium, color = StatusGrayText,
                            modifier = Modifier.weight(1f)
                        )
                        AppButton("Lihat Tawaran", onLihatTawaran)
                    }
                }
                is KartuStatus.Magang -> {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("MAGANG SAYA", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = Navy, modifier = Modifier.weight(1f))
                        StatusChip(labelMagang(kartu.status), toneMagang(kartu.status))
                    }
                    IsiKartu(kartu.posisi, kartu.namaPerusahaan)
                    Spacer(Modifier.size(12.dp))
                    AppButton("Lihat Magang", onLihatMagang)
                }
            }
        }
    }
}

@Composable
private fun IsiKartu(posisi: String, perusahaan: String) {
    Text(posisi, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Navy)
    Text(perusahaan, style = MaterialTheme.typography.bodyMedium, color = StatusGrayText)
}

@Composable
private fun JudulBagian(judul: String, onLihatSemua: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(judul, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = Navy, modifier = Modifier.weight(1f))
        TextButton(onClick = onLihatSemua) { Text("Lihat semua", color = Navy) }
    }
}

@Composable
private fun BarisLamaran(l: LamaranRingkas) {
    // Avatar krem untuk lamaran yang masih "hidup", abu untuk yang sudah berakhir (mengikuti Figma)
    val hidup = l.status in listOf(StatusLamaran.MENUNGGU, StatusLamaran.DITERIMA, StatusLamaran.DIKONFIRMASI)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            InitialAvatar(name = l.namaPerusahaan, highlighted = hidup, size = 48.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(l.posisi, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Navy, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(l.namaPerusahaan, style = MaterialTheme.typography.bodyMedium,
                    color = StatusGrayText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            StatusChip(labelLamaran(l.status), toneLamaran(l.status))
        }
    }
}

// ---- Pemetaan status -> teks & warna ----
// SESUAIKAN: kalau menu Lamaran sudah punya fungsi serupa, pindahkan ke ui/common dan pakai bersama.
private val FORMAT_TANGGAL = DateTimeFormatter.ofPattern("d MMM yyyy", Locale("id", "ID"))

private fun labelLamaran(s: StatusLamaran) = when (s) {
    StatusLamaran.MENUNGGU -> "Menunggu"
    StatusLamaran.DITERIMA -> "Diterima"
    StatusLamaran.DIKONFIRMASI -> "Dikonfirmasi"
    StatusLamaran.DITOLAK -> "Ditolak"
    StatusLamaran.DIBATALKAN -> "Dibatalkan"
    StatusLamaran.KEDALUWARSA -> "Kedaluwarsa"
}

private fun toneLamaran(s: StatusLamaran) = when (s) {
    StatusLamaran.MENUNGGU -> ChipTone.YELLOW
    StatusLamaran.DITERIMA, StatusLamaran.DIKONFIRMASI -> ChipTone.GREEN
    StatusLamaran.DITOLAK -> ChipTone.RED
    StatusLamaran.DIBATALKAN, StatusLamaran.KEDALUWARSA -> ChipTone.GRAY
}

// Sama dengan labelStatus/toneStatus di MagangScreen (yang private), tanpa semester.
private fun labelMagang(s: StatusMagang) = when (s) {
    StatusMagang.BELUM_MULAI -> "Belum Mulai"
    StatusMagang.AKTIF_BERJALAN -> "Aktif Berjalan"
    StatusMagang.SELESAI -> "Selesai"
}

private fun toneMagang(s: StatusMagang) = when (s) {
    StatusMagang.BELUM_MULAI -> ChipTone.GRAY
    StatusMagang.AKTIF_BERJALAN -> ChipTone.BLUE
    StatusMagang.SELESAI -> ChipTone.GREEN
}