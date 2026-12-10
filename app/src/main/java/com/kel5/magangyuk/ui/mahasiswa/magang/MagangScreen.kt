package com.kel5.magangyuk.ui.mahasiswa.magang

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kel5.magangyuk.MagangYukApp
import com.kel5.magangyuk.ui.common.ChipTone
import com.kel5.magangyuk.ui.common.EmptyState
import com.kel5.magangyuk.ui.common.SegmentedToggle
import com.kel5.magangyuk.ui.common.StatusChip
import com.kel5.magangyuk.ui.navigation.LocalUserId
import com.kel5.magangyuk.ui.theme.*
import com.kel5.magangyuk.util.StatusMagang
import android.widget.Toast
import androidx.compose.runtime.LaunchedEffect
import com.kel5.magangyuk.ui.common.AddFab

private val TAB_MAGANG = listOf("Logbook", "Proposal", "Penilaian")

@Composable
fun MagangRoute(
    onPresensiClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = context.applicationContext as MagangYukApp
    val mahasiswaId = LocalUserId.current

    val viewModel: MagangViewModel = viewModel(
        key = "magang_$mahasiswaId",
        factory = MagangViewModel.factory(app.magangRepository, mahasiswaId)
    )
    val logbookViewModel: LogbookViewModel = viewModel(
        key = "logbook_$mahasiswaId",
        factory = LogbookViewModel.factory(app.magangRepository, app.logbookRepository, mahasiswaId)
    )
    val laporanViewModel: LaporanViewModel = viewModel(
        key = "laporan_$mahasiswaId",
        factory = LaporanViewModel.factory(
            app.magangRepository, app.laporanRepository, app.fileStorage, mahasiswaId
        )
    )
    val penilaianViewModel: PenilaianViewModel = viewModel(
        key = "penilaian_$mahasiswaId",
        factory = PenilaianViewModel.factory(
            app.magangRepository, app.penilaianRepository, mahasiswaId
        )
    )
    val state by viewModel.uiState.collectAsState()
    val logbookState by logbookViewModel.uiState.collectAsState()
    val laporanState by laporanViewModel.uiState.collectAsState()
    val penilaianState by penilaianViewModel.uiState.collectAsState()

    // Tampilkan pesan sekali, lalu hapus dari state (pola sama dengan PresensiRoute)
    LaunchedEffect(logbookState.pesan) {
        logbookState.pesan?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            logbookViewModel.onPesanDibaca()
        }
    }
    LaunchedEffect(laporanState.pesan) {
        laporanState.pesan?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            laporanViewModel.onPesanDibaca()
        }
    }


    MagangScreen(
        state = state,
        logbookState = logbookState,
        logbookActions = logbookViewModel.actions(),
        onPresensiClick = onPresensiClick,
        laporanState = laporanState,
        laporanActions = laporanViewModel.actions(),
        penilaianState = penilaianState,
        modifier = modifier
    )
}

// Stateless: hanya menggambar state yang diberikan
@Composable
fun MagangScreen(
    state: MagangUiState,
    logbookState: LogbookUiState,
    logbookActions: LogbookActions,
    laporanState: LaporanUiState,
    laporanActions: LaporanActions,
    penilaianState: PenilaianUiState,
    onPresensiClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val magang = state.magang
    // rememberSaveable: tab yang dipilih tidak hilang saat layar diputar
    var tabIndex by rememberSaveable { mutableStateOf(0) }

    Box(modifier = modifier.fillMaxSize().background(CreamLight)) {
        when {
            state.memuat -> CircularProgressIndicator(
                color = Navy,
                modifier = Modifier.align(Alignment.Center)
            )
            magang == null -> EmptyState(
                icon = Icons.Default.Work,
                text = "Belum ada magang aktif. Cek status lamaranmu."
            )
            else -> MagangContent(
                magang = magang,
                presensi = state.presensiHariIni,
                tabIndex = tabIndex,
                onTabChange = { tabIndex = it },
                logbookState = logbookState,
                laporanState = laporanState,
                laporanActions = laporanActions,
                penilaianState = penilaianState,
                onPresensiClick = onPresensiClick
            )
        }

        // FAB hanya di tab Logbook dan saat magang Aktif Berjalan
        if (magang != null && tabIndex == 0 && logbookState.bisaUbah) {
            AddFab(
                text = "Tambah Logbook",
                onClick = logbookActions.onTambahClick,
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
            )
        }
        laporanState.form?.let { form ->
            LaporanFormSheet(form = form, actions = laporanActions)
        }
    }

    // Sheet muncul selama form != null
    logbookState.form?.let { form ->
        LogbookFormSheet(
            form = form,
            mulai = logbookState.mulai,
            selesai = logbookState.selesai,
            actions = logbookActions
        )
    }
}

@Composable
private fun MagangContent(
    magang: MagangUi,
    presensi: PresensiHariIniUi,
    tabIndex: Int,
    onTabChange: (Int) -> Unit,
    logbookState: LogbookUiState,
    laporanState: LaporanUiState,
    laporanActions: LaporanActions,
    penilaianState: PenilaianUiState,
    onPresensiClick: () -> Unit
) {
    LazyColumn(
        // bottom 88dp: ruang kosong supaya card terakhir tidak tertutup FAB
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { JudulMagang(magang.status, magang.semester) }
        item { KartuPosisi(magang) }

        if (magang.status == StatusMagang.AKTIF_BERJALAN) {
            item { KartuPresensi(presensi, onPresensiClick) }
        }

        item {
            SegmentedToggle(
                options = TAB_MAGANG,
                selectedIndex = tabIndex,
                onSelect = onTabChange
            )
        }

        when (tabIndex) {
            0 -> logbookItems(logbookState)
            1 -> laporanItems(laporanState, laporanActions)   // tab Proposal
            else -> penilaianItems(penilaianState) // tab Penilaian
            }
        }
    }


@Composable
private fun JudulMagang(status: StatusMagang, semester: Int?) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Magang Saya",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = Navy,
                modifier = Modifier.weight(1f)
            )
            StatusChip(text = labelStatus(status, semester), tone = toneStatus(status))
        }
        Text(
            text = "Pantau progres penugasan dan catatan harian magangmu.",
            style = MaterialTheme.typography.bodyMedium,
            color = StatusGrayText,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun KartuPosisi(magang: MagangUi) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(56.dp).background(CreamYellow, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Business,
                        contentDescription = null,
                        tint = Navy,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = magang.posisi,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Navy,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = magang.namaPerusahaan,
                        style = MaterialTheme.typography.bodyMedium,
                        color = StatusGrayText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Kotak info F6F3EC (CreamLight): Periode, Pembimbing, Dosen
            Column(
                modifier = Modifier
                    .padding(top = 16.dp)
                    .fillMaxWidth()
                    .background(CreamLight, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                BarisInfo("Periode", magang.periodeText)
                BarisInfo("Pembimbing", magang.pembimbingText)
                BarisInfo("Dosen", magang.dosenText)
            }
        }
    }
}

@Composable
private fun BarisInfo(label: String, isi: String) {
    Text(
        text = "$label: $isi",
        style = MaterialTheme.typography.bodyMedium,
        color = Navy
    )
}

@Composable
private fun KartuPresensi(presensi: PresensiHariIniUi, onClick: () -> Unit) {
    val bgIkon = if (presensi.sudahHadir) StatusGreenBg else StatusRedBg
    val warnaIkon = if (presensi.sudahHadir) StatusGreenText else StatusRedText

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(48.dp).background(bgIkon, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = warnaIkon,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Presensi Hari Ini",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Navy
                )
                Text(
                    text = "Lokasi: ${presensi.lokasi ?: "belum tercatat"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StatusGrayText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusChip(
                text = if (presensi.sudahHadir) "Sudah Hadir" else "Belum Absen",
                tone = if (presensi.sudahHadir) ChipTone.GREEN else ChipTone.RED
            )
            // Panah ini nanti membuka halaman Presensi
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = StatusGrayText
            )
        }
    }
}

private fun labelStatus(status: StatusMagang, semester: Int?) = when (status) {
    StatusMagang.BELUM_MULAI -> "Belum Mulai"
    StatusMagang.AKTIF_BERJALAN ->
        if (semester != null) "Aktif Berjalan - Sem $semester" else "Aktif Berjalan"
    StatusMagang.SELESAI -> "Selesai"
}

private fun toneStatus(status: StatusMagang) = when (status) {
    StatusMagang.BELUM_MULAI -> ChipTone.GRAY
    StatusMagang.AKTIF_BERJALAN -> ChipTone.BLUE
    StatusMagang.SELESAI -> ChipTone.GREEN
}