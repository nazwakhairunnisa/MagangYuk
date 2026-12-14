package com.kel5.magangyuk.ui.mitra.magang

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
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kel5.magangyuk.data.local.entity.LaporanEntity
import com.kel5.magangyuk.data.local.entity.StatusReview
import com.kel5.magangyuk.ui.common.ChipTone
import com.kel5.magangyuk.ui.common.StatusChip
import com.kel5.magangyuk.ui.theme.ActionGreen
import com.kel5.magangyuk.ui.theme.ActionRed
import com.kel5.magangyuk.ui.theme.CreamLight
import com.kel5.magangyuk.ui.theme.CreamYellow
import com.kel5.magangyuk.ui.theme.GrayCream
import com.kel5.magangyuk.ui.theme.Navy
import com.kel5.magangyuk.ui.theme.StatusGrayText
import com.kel5.magangyuk.ui.theme.White
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TabLaporan(
    laporan: LaporanEntity?,
    wajibLaporan: Boolean,        // dari lowongan.wajibLaporanMitra
    bisaBeriNilai: Boolean,       // dari tanggal: selama magang sampai 1 minggu setelah selesai
    onLihat: (String) -> Unit,
    onSetujuiClick: () -> Unit,   // membuka popup Setujui
    onRevisiClick: () -> Unit,    // membuka popup Revisi (catatan diisi di popup)
    onBeriNilai: () -> Unit,
    sudahDinilai: Boolean = false,   // true -> tombol jadi "Edit Nilai"
    batasNilai: LocalDate? = null    // tanggal terakhir boleh menilai (selesai + 7 hari)
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        KartuLaporan(
            laporan = laporan,
            wajibLaporan = wajibLaporan,
            onLihat = onLihat,
            onSetujuiClick = onSetujuiClick,
            onRevisiClick = onRevisiClick
        )
        // Tombol nilai tidak bergantung status laporan (keputusan desain nomor 2)
        KartuBeriNilai(
            enabled = bisaBeriNilai,
            sudahDinilai = sudahDinilai,
            batasNilai = batasNilai,
            onClick = onBeriNilai
        )
    }
}

@Composable
private fun KartuLaporan(
    laporan: LaporanEntity?,
    wajibLaporan: Boolean,
    onLihat: (String) -> Unit,
    onSetujuiClick: () -> Unit,
    onRevisiClick: () -> Unit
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
            if (wajibLaporan) StatusChip("Wajib", ChipTone.YELLOW)
        }

        when {
            !wajibLaporan -> PesanKosong(
                judul = "Laporan tidak diwajibkan oleh perusahaan.",
                isi = "Peserta magang pada posisi ini tidak memiliki kewajiban pengunggahan laporan akhir ke pihak mitra."
            )
            laporan == null -> PesanKosong(
                judul = "Belum ada laporan.",
                isi = "Mahasiswa belum mengunggah laporan akhir."
            )
            else -> IsiLaporan(laporan, onLihat, onSetujuiClick, onRevisiClick)
        }
    }
}

@Composable
private fun PesanKosong(judul: String, isi: String) {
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
        Text(
            text = judul,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = Navy,
            textAlign = TextAlign.Center
        )
        Text(
            text = isi,
            style = MaterialTheme.typography.bodySmall,
            color = StatusGrayText,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun IsiLaporan(
    laporan: LaporanEntity,
    onLihat: (String) -> Unit,
    onSetujuiClick: () -> Unit,
    onRevisiClick: () -> Unit
) {
    // Tombol Revisi/Setujui hanya muncul selama status review mitra masih Menunggu
    val bisaReview = laporan.statusMitra == StatusReview.MENUNGGU

    // Baris file: ikon PDF, nama, info, tombol Lihat
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CreamLight, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(Color(0xFFFDE0E0), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Description, contentDescription = null, tint = ActionRed)
        }
        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                text = File(laporan.filePath).name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = Navy,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = infoFile(laporan),
                style = MaterialTheme.typography.bodySmall,
                color = StatusGrayText
            )
        }
        Row(
            modifier = Modifier
                .background(GrayCream, RoundedCornerShape(50))
                .clickable { onLihat(laporan.filePath) }
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Visibility,
                contentDescription = null,
                tint = Navy,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("Lihat", style = MaterialTheme.typography.labelMedium, color = Navy)
        }
    }

    // Status verifikasi dari mitra
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Status Verifikasi:",
            style = MaterialTheme.typography.bodySmall,
            color = StatusGrayText
        )
        when (laporan.statusMitra) {
            StatusReview.MENUNGGU -> StatusChip("Menunggu", ChipTone.YELLOW)
            StatusReview.REVISI -> StatusChip("Revisi", ChipTone.RED)
            StatusReview.DISETUJUI -> StatusChip("Disetujui", ChipTone.GREEN)
        }
    }

    if (bisaReview) {
        // Pengingat saja. Catatan revisi diisi di popup yang terbuka saat tombol Revisi ditekan
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = StatusGrayText,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Catatan wajib diisi jika meminta revisi laporan akhir.",
                style = MaterialTheme.typography.bodySmall,
                color = StatusGrayText
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = onRevisiClick,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = ActionRed, contentColor = White)
            ) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Revisi")
            }
            Button(
                onClick = onSetujuiClick,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = ActionGreen, contentColor = White)
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Setujui")
            }
        }
    } else if (!laporan.catatanMitra.isNullOrBlank()) {
        // Sudah direview: catatan tampil saja (tidak bisa diubah)
        Text(
            text = "Catatan: ${laporan.catatanMitra}",
            style = MaterialTheme.typography.bodySmall,
            color = Navy,
            modifier = Modifier
                .fillMaxWidth()
                .background(CreamLight, RoundedCornerShape(12.dp))
                .padding(12.dp)
        )
    }
}

@Composable
private fun KartuBeriNilai(
    enabled: Boolean,
    sudahDinilai: Boolean,
    batasNilai: LocalDate?,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(White, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(40.dp).background(CreamYellow, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Star, contentDescription = null, tint = Navy)
            }
            Column(modifier = Modifier.padding(start = 12.dp)) {
                Text(
                    text = "Penilaian Akhir Magang",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )
                Text(
                    text = "Penilaian soft skill & performa kerja total",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusGrayText
                )
            }
        }
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = Navy, contentColor = White)
        ) {
            Icon(Icons.Default.AssignmentTurnedIn, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (sudahDinilai) "Edit Nilai" else "Beri Nilai Mahasiswa")
        }
        // Teks batas: berubah sesuai tombol masih aktif atau sudah terkunci
        if (batasNilai != null) {
            Text(
                text = if (enabled) "Batas penilaian sampai ${formatTanggalBatas(batasNilai)}."
                else "Batas penilaian sudah lewat (${formatTanggalBatas(batasNilai)}).",
                style = MaterialTheme.typography.bodySmall,
                color = StatusGrayText
            )
        }
    }
}

// Contoh hasil: "30 Nov 2026"
private fun formatTanggalBatas(tanggal: LocalDate): String {
    val bulan = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agt", "Sep", "Okt", "Nov", "Des")
    return "${tanggal.dayOfMonth} ${bulan[tanggal.monthValue - 1]} ${tanggal.year}"
}

// Contoh hasil: "2.4 MB · Diunggah 28 Sep 2026". File seed belum ada -> hanya tanggal
internal fun infoFile(laporan: LaporanEntity): String {
    val ukuran = ukuranFile(laporan.filePath)
    val tanggal = Instant.ofEpochMilli(laporan.tglUnggah)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale("id", "ID")))
    return if (ukuran == "-") "Diunggah $tanggal" else "$ukuran · Diunggah $tanggal"
}

private fun ukuranFile(path: String): String {
    val byte = File(path).length()
    return when {
        byte <= 0L -> "-"
        byte < 1_048_576L -> String.format(Locale.US, "%.0f KB", byte / 1024.0)
        else -> String.format(Locale.US, "%.1f MB", byte / 1_048_576.0)
    }
}