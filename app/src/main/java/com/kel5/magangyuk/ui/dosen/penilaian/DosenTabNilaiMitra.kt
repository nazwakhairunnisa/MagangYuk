package com.kel5.magangyuk.ui.dosen.penilaian

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kel5.magangyuk.data.local.entity.PenilaianMitraEntity
import com.kel5.magangyuk.ui.common.EmptyState
import com.kel5.magangyuk.ui.common.TagTone
import com.kel5.magangyuk.ui.theme.CreamLight
import com.kel5.magangyuk.ui.theme.Navy
import com.kel5.magangyuk.ui.theme.StatusGrayText
import com.kel5.magangyuk.ui.theme.White
import com.kel5.magangyuk.util.NilaiCalculator

// Read-only: dosen hanya melihat nilai dan catatan dari mitra
@Composable
fun DosenTabNilaiMitra(nilai: PenilaianMitraEntity?) {
    if (nilai == null) {
        EmptyState(
            icon = Icons.Default.Star,
            text = "Belum ada penilaian dari mitra",
            modifier = Modifier.height(200.dp)
        )
        return
    }

    val rata = NilaiCalculator.rataMitra(
        nilai.kedisiplinan, nilai.kerjaSama, nilai.keterampilan, nilai.hasilKerja
    )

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
                text = "Penilaian Mitra",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Navy
            )
            NilaiPill(NilaiCalculator.format(rata))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CreamLight, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BarisAspek("Kedisiplinan", nilai.kedisiplinan)
            BarisAspek("Kerja Sama", nilai.kerjaSama)
            BarisAspek("Keterampilan", nilai.keterampilan)
            BarisAspek("Hasil Kerja", nilai.hasilKerja)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CreamLight, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Catatan Evaluasi Mitra", fontWeight = FontWeight.Bold, color = Navy)
            Text(
                text = "“${nilai.catatan}”",
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                color = Navy
            )
        }
    }
}

@Composable
private fun BarisAspek(label: String, nilai: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = StatusGrayText)
        Text(nilai.toString(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = Navy)
    }
}

@Composable
internal fun NilaiPill(nilai: String) {
    Row(
        modifier = Modifier
            .background(TagTone.PURPLE.background, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = nilai,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = Navy
        )
        Text(
            text = " /100",
            style = MaterialTheme.typography.bodySmall,
            color = StatusGrayText,
            modifier = Modifier.padding(bottom = 3.dp)
        )
    }
}