package com.kel5.magangyuk.ui.mitra.magang

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kel5.magangyuk.data.local.entity.LogbookEntity
import com.kel5.magangyuk.ui.common.EmptyState
import com.kel5.magangyuk.ui.common.InfoTag
import com.kel5.magangyuk.ui.common.TagTone
import com.kel5.magangyuk.ui.theme.CreamYellow
import com.kel5.magangyuk.ui.theme.GrayCream
import com.kel5.magangyuk.ui.theme.Navy
import com.kel5.magangyuk.ui.theme.StatusGrayText
import com.kel5.magangyuk.ui.theme.White
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TabLogbook(logbook: List<LogbookEntity>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Catatan Harian",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )
                Text(
                    text = "${logbook.size} Entri",
                    style = MaterialTheme.typography.labelMedium,
                    color = StatusGrayText,
                    modifier = Modifier
                        .background(GrayCream, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            // Penanda bahwa mitra hanya melihat logbook (read-only)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Visibility,
                    contentDescription = null,
                    tint = StatusGrayText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Mode Mitra",
                    style = MaterialTheme.typography.labelMedium,
                    color = StatusGrayText
                )
            }
        }

        if (logbook.isEmpty()) {
            EmptyState(icon = Icons.Default.DateRange, text = "Belum ada catatan harian")
        } else {
            logbook.forEach { LogbookCard(it) }
        }

        KartuPemberitahuanMitra()
    }
}

@Composable
private fun LogbookCard(item: LogbookEntity) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(White, RoundedCornerShape(16.dp))
            .padding(16.dp),                       // sebelumnya 14.dp
        verticalArrangement = Arrangement.spacedBy(12.dp)   // sebelumnya 10.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)               // sebelumnya 32.dp
                        .background(GrayCream, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = null,
                        tint = Navy,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = formatTanggalLogbook(item.tanggal),
                    style = MaterialTheme.typography.bodyLarge,   // 16sp
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )
            }
            // Pill jam ungu muda, formatnya "08.00 - 17.00" seperti di Figma
            InfoTag(
                text = "${item.jamMasuk.replace(':', '.')} - ${item.jamKeluar.replace(':', '.')}",
                tone = TagTone.PURPLE
            )
        }

        Text(
            text = item.deskripsi,
            style = MaterialTheme.typography.bodyMedium,
            lineHeight = 22.sp,                    // jarak antar baris lebih lega
            color = Navy
        )
    }
}

// Kartu info statis di bawah daftar logbook, tanpa data dari database
@Composable
private fun KartuPemberitahuanMitra() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(GrayCream, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(CreamYellow, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = Navy,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.padding(start = 12.dp)) {
            Text(
                text = "Pemberitahuan Mitra",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = Navy
            )
            Text(
                text = "Logbook ini diisi langsung oleh peserta magang dan dapat ditinjau kapan saja untuk evaluasi berkala.",
                style = MaterialTheme.typography.bodySmall,
                color = StatusGrayText
            )
        }
    }
}

private fun formatTanggalLogbook(tanggal: String): String =
    runCatching {
        LocalDate.parse(tanggal)
            .format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("id", "ID")))
    }.getOrDefault(tanggal)