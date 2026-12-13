package com.kel5.magangyuk.ui.dosen.penilaian

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kel5.magangyuk.data.local.entity.LaporanEntity
import com.kel5.magangyuk.data.local.entity.PenilaianDosenEntity
import com.kel5.magangyuk.data.local.entity.StatusReview
import com.kel5.magangyuk.ui.common.AppButton
import com.kel5.magangyuk.ui.common.AppButtonStyle
import com.kel5.magangyuk.ui.common.ChipTone
import com.kel5.magangyuk.ui.common.StatusChip
import com.kel5.magangyuk.ui.mitra.magang.infoFile
import com.kel5.magangyuk.ui.theme.CreamLight
import com.kel5.magangyuk.ui.theme.CreamYellow
import com.kel5.magangyuk.ui.theme.GrayCream
import com.kel5.magangyuk.ui.theme.Navy
import com.kel5.magangyuk.ui.theme.StatusGrayText
import com.kel5.magangyuk.ui.theme.StatusRedBg
import com.kel5.magangyuk.ui.theme.ActionRed
import com.kel5.magangyuk.ui.theme.White
import com.kel5.magangyuk.util.NilaiCalculator
import java.io.File

@Composable
fun DosenTabLaporan(
    laporan: LaporanEntity?,
    nilaiDosen: PenilaianDosenEntity?,
    bisaMenilai: Boolean,
    petunjukNilai: String,
    onLihat: (String) -> Unit,
    onSetujui: () -> Unit,
    onRevisi: () -> Unit,
    onBeriNilai: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        KartuLaporan(laporan, onLihat, onSetujui, onRevisi)
        KartuNilaiDosen(nilaiDosen, bisaMenilai, petunjukNilai, onBeriNilai)
    }
}

@Composable
private fun KartuLaporan(
    laporan: LaporanEntity?,
    onLihat: (String) -> Unit,
    onSetujui: () -> Unit,
    onRevisi: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(White, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Laporan Akhir Mahasiswa",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Navy
            )
            // Laporan wajib untuk dosen
            StatusChip("Wajib", ChipTone.YELLOW)
        }

        if (laporan == null) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier.size(56.dp).background(CreamLight, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Description, contentDescription = null, tint = StatusGrayText)
                }
                Text("Belum ada laporan.", fontWeight = FontWeight.Bold, color = Navy)
                Text(
                    text = "Mahasiswa belum mengunggah laporan akhir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusGrayText,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            IsiLaporan(laporan, onLihat, onSetujui, onRevisi)
        }
    }
}

@Composable
private fun IsiLaporan(
    laporan: LaporanEntity,
    onLihat: (String) -> Unit,
    onSetujui: () -> Unit,
    onRevisi: () -> Unit
) {
    // Baris file: ikon PDF, nama, info, tombol Lihat
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CreamLight, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(40.dp).background(StatusRedBg, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Description, contentDescription = null, tint = ActionRed)
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                text = File(laporan.filePath).name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = Navy,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(infoFile(laporan), style = MaterialTheme.typography.bodySmall, color = StatusGrayText)
        }
        Row(
            modifier = Modifier
                .background(GrayCream, RoundedCornerShape(50))
                .clickable { onLihat(laporan.filePath) }
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Visibility, contentDescription = null, tint = Navy, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("Lihat", style = MaterialTheme.typography.labelMedium, color = Navy)
        }
    }

    // Status review dari dosen
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Status Verifikasi:", style = MaterialTheme.typography.bodySmall, color = StatusGrayText)
        when (laporan.statusDosen) {
            StatusReview.MENUNGGU -> StatusChip("Menunggu", ChipTone.YELLOW)
            StatusReview.REVISI -> StatusChip("Revisi", ChipTone.RED)
            StatusReview.DISETUJUI -> StatusChip("Disetujui", ChipTone.GREEN)
        }
    }

    when (laporan.statusDosen) {
        StatusReview.MENUNGGU -> {
            // Pengingat aja. Catatan revisi diisi di popup yang terbuka saat tombol Revisi ditekan
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Info, contentDescription = null, tint = StatusGrayText, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Catatan wajib diisi jika meminta revisi laporan akhir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusGrayText
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AppButton("Revisi", onSetujuiRevisi(onRevisi), Modifier.weight(1f), AppButtonStyle.DESTRUCTIVE)
                AppButton("Setujui", onSetujui, Modifier.weight(1f), AppButtonStyle.POSITIVE)
            }
        }
        StatusReview.REVISI -> {
            if (!laporan.catatanDosen.isNullOrBlank()) {
                Text(
                    text = "Catatan: ${laporan.catatanDosen}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Navy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CreamLight, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                )
            }
            Text(
                text = "Menunggu mahasiswa mengunggah ulang laporan.",
                style = MaterialTheme.typography.bodySmall,
                color = StatusGrayText
            )
        }
        StatusReview.DISETUJUI -> Unit
    }
}

private fun onSetujuiRevisi(onRevisi: () -> Unit): () -> Unit = onRevisi

@Composable
private fun KartuNilaiDosen(
    nilaiDosen: PenilaianDosenEntity?,
    bisaMenilai: Boolean,
    petunjuk: String,
    onBeriNilai: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(White, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (nilaiDosen != null) {
            // Sudah dinilai: tampil "Penilaian Dosen"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Penilaian Dosen",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )
                NilaiPill(NilaiCalculator.format(nilaiDosen.nilaiAkademik.toDouble()))
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CreamLight, RoundedCornerShape(12.dp))
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Nilai Akademik", style = MaterialTheme.typography.bodySmall, color = StatusGrayText)
                Text(
                    text = NilaiCalculator.format(nilaiDosen.nilaiAkademik.toDouble()),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = Navy
                )
                Text("Keseluruhan Nilai Mahasiswa", style = MaterialTheme.typography.bodySmall, color = StatusGrayText)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CreamLight, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Description, contentDescription = null, tint = Navy, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Feedback Pembimbing", fontWeight = FontWeight.Bold, color = Navy)
                }
                Text(
                    text = "“${nilaiDosen.feedback}”",
                    style = MaterialTheme.typography.bodyMedium,
                    fontStyle = FontStyle.Italic,
                    color = Navy
                )
            }
            if (bisaMenilai) {
                AppButton("Edit Nilai Akademik", onBeriNilai, Modifier.fillMaxWidth())
            }
            Text(petunjuk, style = MaterialTheme.typography.bodySmall, color = StatusGrayText)
        } else {
            // Belum dinilai: kartu "Penilaian Akhir Magang" + tombol (nonaktif kalau belum boleh)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(40.dp).background(CreamYellow, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = Navy)
                }
                Column(Modifier.padding(start = 12.dp)) {
                    Text("Penilaian Akhir Magang", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Navy)
                    Text("Nilai akademik dan feedback pembimbing", style = MaterialTheme.typography.bodySmall, color = StatusGrayText)
                }
            }
            AppButton("Beri Nilai Akademik", onBeriNilai, Modifier.fillMaxWidth(), enabled = bisaMenilai)
            Text(petunjuk, style = MaterialTheme.typography.bodySmall, color = StatusGrayText)
        }
    }
}