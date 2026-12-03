package com.kel5.magangyuk.ui.mahasiswa.presensi

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kel5.magangyuk.MagangYukApp
import com.kel5.magangyuk.ui.common.ChipTone
import com.kel5.magangyuk.ui.common.EmptyState
import com.kel5.magangyuk.ui.common.InfoTag
import com.kel5.magangyuk.ui.common.StatusChip
import com.kel5.magangyuk.ui.common.TagTone
import com.kel5.magangyuk.ui.navigation.LocalUserId
import com.kel5.magangyuk.ui.theme.*
import com.kel5.magangyuk.util.StatusMagang

@Composable
fun PresensiRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = context.applicationContext as MagangYukApp

    val mahasiswaId = LocalUserId.current

    val viewModel: PresensiViewModel = viewModel(
        key = "presensi_$mahasiswaId",
        factory = PresensiViewModel.factory(
            app.magangRepository,
            app.presensiRepository,
            app.locationProvider,
            mahasiswaId
        )
    )
    val state by viewModel.uiState.collectAsState()

    val izinLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { hasil ->
        // Di Android 12+ user bisa memberi lokasi "perkiraan" saja, itu cukup. Jadi cukup satu yang true.
        if (hasil.values.any { it }) viewModel.onPresensiClick() else viewModel.onIzinDitolak()
    }

    // Tampilkan hasil aksi sekali, lalu hapus dari state (pola yang sama dengan LamaranRoute)
    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.onPesanDibaca()
        }
    }

    PresensiScreen(
        state = state,
        onPresensiClick = {
            if (app.locationProvider.sudahDiizinkan()) {
                viewModel.onPresensiClick()
            } else {
                izinLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        },
        onBack = onBack,
        modifier = modifier
    )
}

// Stateless: hanya menggambar state yang diberikan
@Composable
fun PresensiScreen(
    state: PresensiUiState,
    onPresensiClick: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize().background(CreamLight)) {
        PresensiTopBar(onBack)

        when {
            state.memuat -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Navy)
            }
            state.magangId == null -> EmptyState(
                icon = Icons.Default.Work,
                text = "Belum ada magang aktif. Cek status lamaranmu."
            )
            else -> PresensiContent(state, onPresensiClick)
        }
    }
}

@Composable
private fun PresensiTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp)
            .background(Navy)
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Kembali",
                tint = CreamYellow
            )
        }
        Text(
            text = "Presensi",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = CreamYellow,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}

@Composable
private fun PresensiContent(
    state: PresensiUiState,
    onPresensiClick: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Presensi Magang",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = Navy
                )
                Text(
                    text = state.tanggalHariIniText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = StatusGrayText,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        item { KartuStatusHariIni(state) }

        item {
            Button(
                onClick = onPresensiClick,
                enabled = state.bisaPresensi,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Navy,
                    contentColor = White,
                    disabledContainerColor = GrayCream,
                    disabledContentColor = StatusGrayText
                ),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Text(
                    text = if (state.memproses) "Mencari lokasi..." else "Presensi Sekarang",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Riwayat Absen",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Navy,
                    modifier = Modifier.weight(1f)
                )
                InfoTag(text = "${state.riwayat.size} Hari Tercatat")
            }
        }

        if (state.riwayat.isEmpty()) {
            item {
                Text(
                    text = "Belum ada riwayat presensi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StatusGrayText,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        } else {
            // key = id: Compose bisa membedakan item saat daftar berubah
            items(state.riwayat, key = { it.id }) { item -> KartuRiwayat(item) }
        }
    }
}

@Composable
private fun KartuStatusHariIni(state: PresensiUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Hanya dua chip: Belum Absen (merah) dan Sudah Hadir (hijau)
                StatusChip(
                    text = if (state.sudahHadir) "Sudah Hadir" else "Belum Absen",
                    tone = if (state.sudahHadir) ChipTone.GREEN else ChipTone.RED
                )
                Spacer(Modifier.weight(1f))
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = StatusGrayText,
                    modifier = Modifier.size(24.dp)
                )
            }

            Text(
                text = "Status Presensi Hari Ini",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Navy,
                modifier = Modifier.padding(top = 12.dp)
            )
            BarisLokasi(
                teks = "Lokasi: ${state.lokasiHariIni ?: "belum tercatat"}",
                modifier = Modifier.padding(top = 4.dp)
            )

            Text(
                text = teksInfo(state),
                style = MaterialTheme.typography.bodyMedium,
                color = Navy,
                modifier = Modifier
                    .padding(top = 16.dp)
                    .fillMaxWidth()
                    .background(CreamLight, RoundedCornerShape(16.dp))
                    .padding(16.dp)
            )
        }
    }
}

private fun teksInfo(state: PresensiUiState): String = when {
    state.sudahHadir -> "Presensi hari ini sudah tercatat pukul ${state.jamHariIni}."
    state.statusMagang == StatusMagang.BELUM_MULAI ->
        "Magang belum dimulai. Presensi bisa dilakukan saat periode magang berjalan."
    state.statusMagang == StatusMagang.SELESAI ->
        "Periode magang sudah selesai, presensi tidak bisa dilakukan lagi."
    else -> "Silakan lakukan presensi saat tiba di lokasi magang ${state.namaPerusahaan}."
}

@Composable
private fun KartuRiwayat(item: RiwayatPresensiUi) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Tanggal di kiri, jam di kanan sebagai pill ungu (sama seperti kartu logbook)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = item.tanggalText,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Navy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)   // tanggal mengisi sisa ruang, pill tetap di ujung kanan
                )
                InfoTag(text = item.jam, tone = TagTone.PURPLE)
            }

            BarisLokasi(teks = item.lokasi, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

// Ikon pin + teks lokasi, dipakai di kartu status dan kartu riwayat
@Composable
private fun BarisLokasi(teks: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Default.LocationOn,
            contentDescription = null,
            tint = StatusGrayText,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = teks,
            style = MaterialTheme.typography.bodyMedium,
            color = StatusGrayText,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}