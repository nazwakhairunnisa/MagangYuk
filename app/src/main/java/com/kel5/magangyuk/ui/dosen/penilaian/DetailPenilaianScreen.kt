package com.kel5.magangyuk.ui.dosen.penilaian

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kel5.magangyuk.MagangYukApp
import com.kel5.magangyuk.ui.common.ChipTone
import com.kel5.magangyuk.ui.common.ConfirmDialog
import com.kel5.magangyuk.ui.common.ConfirmStyle
import com.kel5.magangyuk.ui.common.EmptyState
import com.kel5.magangyuk.ui.common.InitialAvatar
import com.kel5.magangyuk.ui.common.SegmentedToggle
import com.kel5.magangyuk.ui.common.StatusChip
import com.kel5.magangyuk.ui.mitra.magang.DialogRevisiLaporan
import com.kel5.magangyuk.ui.navigation.LocalUserId
import com.kel5.magangyuk.ui.theme.*
import com.kel5.magangyuk.util.BerkasHelper
import com.kel5.magangyuk.util.StatusMagang

@Composable
fun DetailPenilaianRoute(
    magangId: Long,
    bukaFormNilai: Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as MagangYukApp
    val dosenId = LocalUserId.current

    val viewModel: DetailPenilaianViewModel = viewModel(
        key = "detail_penilaian_${dosenId}_$magangId",
        factory = DetailPenilaianViewModel.factory(app.detailPenilaianDosenRepository, dosenId, magangId)
    )
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(state.aksi.pesan) {
        state.aksi.pesan?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.onPesanDibaca()
        }
    }

    var bukaOtomatis by rememberSaveable { mutableStateOf(bukaFormNilai) }
    LaunchedEffect(state.memuat) {
        if (bukaOtomatis && !state.memuat) {
            bukaOtomatis = false
            viewModel.bukaForm()
        }
    }

    when (state.aksi.dialog) {
        DialogReview.SETUJUI -> ConfirmDialog(
            title = "Setujui laporan ini?",
            message = "Laporan akan ditandai disetujui oleh dosen. Setelah disetujui, laporan tidak dapat diubah kembali.",
            confirmText = "Ya, Setujui",
            style = ConfirmStyle.POSITIVE,
            onConfirm = viewModel::onSetujuiConfirm,
            onDismiss = viewModel::onDialogDismiss
        )
        // Dialog revisi milik sisi mitra, isinya generik (catatan wajib diisi)
        DialogReview.REVISI -> DialogRevisiLaporan(
            catatanAwal = "",
            onBatal = viewModel::onDialogDismiss,
            onYa = viewModel::onRevisiConfirm
        )
        null -> Unit
    }

    if (state.form.terbuka) {
        FormNilaiDosenSheet(
            state = state,
            onNilaiChange = viewModel::ubahNilai,
            onFeedbackChange = viewModel::ubahFeedback,
            onKirim = viewModel::onKirimClick,
            onKonfirmasiBatal = viewModel::onKonfirmasiBatal,
            onKonfirmasiKirim = viewModel::onKonfirmasiKirim,
            onDismiss = viewModel::tutupForm
        )
    }

    DetailPenilaianScreen(
        state = state,
        tabAwal = if (bukaFormNilai) 1 else 0,   // langsung ke tab Laporan kalau datang dari "Beri Nilai"
        onBack = onBack,
        onLihat = { path ->
            val pesan = when (BerkasHelper.lihat(context, path)) {
                BerkasHelper.Hasil.BERHASIL -> null
                BerkasHelper.Hasil.TIDAK_ADA -> "File tidak ditemukan"
                BerkasHelper.Hasil.TIDAK_ADA_APLIKASI -> "Tidak ada aplikasi untuk membuka file ini"
                BerkasHelper.Hasil.GAGAL -> "Gagal memproses file"
            }
            if (pesan != null) Toast.makeText(context, pesan, Toast.LENGTH_SHORT).show()
        },
        onSetujui = viewModel::onSetujuiClick,
        onRevisi = viewModel::onRevisiClick,
        onBeriNilai = viewModel::bukaForm
    )
}

@Composable
fun DetailPenilaianScreen(
    state: DetailPenilaianUiState,
    tabAwal: Int,
    onBack: () -> Unit,
    onLihat: (String) -> Unit,
    onSetujui: () -> Unit,
    onRevisi: () -> Unit,
    onBeriNilai: () -> Unit
) {
    var tab by rememberSaveable { mutableIntStateOf(tabAwal) }

    Column(Modifier.fillMaxSize().background(CreamLight)) {
        DetailTopBar(onBack)

        when {
            state.memuat -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Navy)
            }
            state.tidakDitemukan -> EmptyState(
                icon = Icons.Default.People,
                text = "Data mahasiswa tidak ditemukan"
            )
            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                HeaderMahasiswa(state)
                SegmentedToggle(
                    options = listOf("Logbook", "Laporan", "Nilai Mitra"),
                    selectedIndex = tab,
                    onSelect = { tab = it }
                )
                when (tab) {
                    0 -> DosenTabLogbook(state.logbook)
                    1 -> DosenTabLaporan(
                        laporan = state.laporan,
                        nilaiDosen = state.nilaiDosen,
                        bisaMenilai = state.bisaMenilai,
                        petunjukNilai = state.petunjukNilai,
                        onLihat = onLihat,
                        onSetujui = onSetujui,
                        onRevisi = onRevisi,
                        onBeriNilai = onBeriNilai
                    )
                    else -> DosenTabNilaiMitra(state.nilaiMitra)
                }
            }
        }
    }
}

@Composable
private fun DetailTopBar(onBack: () -> Unit) {
    Surface(color = Navy, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = CreamYellow)
            }
            Text(
                text = "Detail Mahasiswa",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = CreamYellow
            )
        }
    }
}

@Composable
private fun HeaderMahasiswa(state: DetailPenilaianUiState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(White, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            InitialAvatar(name = state.nama, size = 48.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    text = state.nama,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Navy
                )
                Text("NIM ${state.nim}", style = MaterialTheme.typography.bodySmall, color = StatusGrayText)
            }
            StatusChip(labelMagang(state.statusMagang), toneMagang(state.statusMagang))
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CreamLight, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Business, contentDescription = null, tint = StatusGrayText, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = state.perusahaan,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = Navy
                )
            }
            Text("Posisi: ${state.posisi}", style = MaterialTheme.typography.bodySmall, color = Navy)
            Text("Periode: ${state.periode}", style = MaterialTheme.typography.bodySmall, color = Navy)
        }
    }
}

// TODO: samakan dengan pemetaan di BimbinganScreen (ada duplikat kecil)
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