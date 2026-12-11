package com.kel5.magangyuk.ui.mitra.magang

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kel5.magangyuk.data.local.entity.PresensiEntity
import com.kel5.magangyuk.ui.common.ChipTone
import com.kel5.magangyuk.ui.common.EmptyState
import com.kel5.magangyuk.ui.common.StatusChip
import com.kel5.magangyuk.ui.theme.CreamLight
import com.kel5.magangyuk.ui.theme.GrayCream
import com.kel5.magangyuk.ui.theme.Navy
import com.kel5.magangyuk.ui.theme.StatusGrayText
import com.kel5.magangyuk.ui.theme.White
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun TabPresensi(presensi: List<PresensiEntity>) {
    // Dihitung ulang setiap daftar berubah. Tidak disimpan di database.
    val terlambat = presensi.count { isTerlambat(it.jamHadir) }
    val tepatWaktu = presensi.size - terlambat

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Satu kartu putih, dua kolom: Tepat Waktu | Terlambat (disorot krem)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(White, RoundedCornerShape(16.dp))
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatItem(label = "Tepat Waktu", value = tepatWaktu, background = Color.Transparent)
            StatItem(label = "Terlambat", value = terlambat, background = CreamLight)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Riwayat Presensi",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Navy
            )
            Text(
                text = "${presensi.size} Hari",
                style = MaterialTheme.typography.labelMedium,
                color = StatusGrayText,
                modifier = Modifier
                    .background(GrayCream, RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        if (presensi.isEmpty()) {
            EmptyState(icon = Icons.Default.DateRange, text = "Belum ada presensi")
        } else {
            presensi.forEach { PresensiCard(it) }
        }
    }
}

// Satu kolom statistik. RowScope supaya bisa pakai weight(1f) (lebar dibagi rata).
@Composable
private fun RowScope.StatItem(label: String, value: Int, background: Color) {
    Column(
        modifier = Modifier
            .weight(1f)
            .background(background, RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,   // 12sp, lebih kecil dari sebelumnya
            color = StatusGrayText,
            textAlign = TextAlign.Center
        )
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleMedium,  // 16sp, tidak lagi 22sp
            fontWeight = FontWeight.Bold,
            color = Navy
        )
    }
}

@Composable
private fun PresensiCard(item: PresensiEntity) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(White, RoundedCornerShape(16.dp))
            .padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = Navy,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatTanggal(item.tanggal),
                    style = MaterialTheme.typography.bodyLarge,   // 16sp
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )
            }
            StatusChip("Sudah Hadir", ChipTone.GREEN)
        }

        // Kotak jam hadir (krem muda, sesuai komponen kotak info)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CreamLight, RoundedCornerShape(10.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.AccessTime,
                contentDescription = null,
                tint = Navy,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Hadir: ${item.jamHadir}",
                style = MaterialTheme.typography.bodyMedium,   // 14sp
                fontWeight = FontWeight.SemiBold,
                color = Navy
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = StatusGrayText,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = item.lokasi,
                style = MaterialTheme.typography.bodySmall,
                color = StatusGrayText
            )
        }
    }
}

// "2026-08-12" -> "Rabu, 12 Agustus 2026"
private fun formatTanggal(tanggal: String): String =
    runCatching {
        LocalDate.parse(tanggal)
            .format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale("id", "ID")))
    }.getOrDefault(tanggal)

// Batas tepat waktu: jam 08:00 ke bawah = tepat waktu, lewat dari itu = terlambat
private val BATAS_TEPAT_WAKTU = LocalTime.of(8, 0)

// Menghitung dari jamHadir saja, jadi tabel presensi tidak perlu diubah.
// replace('.', ':') supaya format "08.02" maupun "08:02" sama-sama terbaca.
// Kalau format jam tidak terbaca, dianggap tidak terlambat (aman, tidak crash).
internal fun isTerlambat(jamHadir: String): Boolean =
    runCatching {
        LocalTime.parse(jamHadir.trim().replace('.', ':')).isAfter(BATAS_TEPAT_WAKTU)
    }.getOrDefault(false)