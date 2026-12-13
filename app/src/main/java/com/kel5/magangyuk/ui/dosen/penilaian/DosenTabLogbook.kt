package com.kel5.magangyuk.ui.dosen.penilaian

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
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
import com.kel5.magangyuk.ui.theme.GrayCream
import com.kel5.magangyuk.ui.theme.Navy
import com.kel5.magangyuk.ui.theme.StatusGrayText
import com.kel5.magangyuk.ui.theme.White
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DosenTabLogbook(logbook: List<LogbookEntity>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
            // Penanda read-only buat logbook
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Visibility, contentDescription = null, tint = StatusGrayText, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Hanya untuk dilihat", style = MaterialTheme.typography.labelMedium, color = StatusGrayText)
            }
        }

        if (logbook.isEmpty()) {
            EmptyState(
                icon = Icons.Default.DateRange,
                text = "Belum ada catatan harian",
                modifier = Modifier.height(200.dp)
            )
        } else {
            logbook.forEach { LogbookCard(it) }
        }
    }
}

@Composable
private fun LogbookCard(item: LogbookEntity) {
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
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(36.dp).background(GrayCream, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.DateRange, contentDescription = null, tint = Navy, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = formatTanggalLogbook(item.tanggal),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )
            }
            InfoTag(
                text = "${item.jamMasuk.replace(':', '.')} - ${item.jamKeluar.replace(':', '.')}",
                tone = TagTone.PURPLE
            )
        }
        Text(
            text = item.deskripsi,
            style = MaterialTheme.typography.bodyMedium,
            lineHeight = 22.sp,
            color = Navy
        )
    }
}

private fun formatTanggalLogbook(tanggal: String): String =
    runCatching {
        LocalDate.parse(tanggal).format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("id", "ID")))
    }.getOrDefault(tanggal)