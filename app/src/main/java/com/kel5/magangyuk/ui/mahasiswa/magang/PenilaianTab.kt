package com.kel5.magangyuk.ui.mahasiswa.magang

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.kel5.magangyuk.ui.common.ChipTone
import com.kel5.magangyuk.ui.common.EmptyState
import com.kel5.magangyuk.ui.common.StatusChip
import com.kel5.magangyuk.ui.theme.*
import com.kel5.magangyuk.util.NilaiCalculator
import kotlin.math.roundToInt

fun LazyListScope.penilaianItems(state: PenilaianUiState) {
    if (state.memuat) return

    if (state.belumAdaNilai) {
        item {
            EmptyState(
                icon = Icons.Default.Assessment,
                text = "Belum ada penilaian",
                modifier = Modifier.padding(vertical = 24.dp)
            )
        }
        return
    }

    // Kartu hanya muncul untuk pihak yang sudah mengirim nilai
    state.mitra?.let { item { KartuNilaiMitra(it) } }
    state.dosen?.let { item { KartuNilaiDosen(it) } }
    item { KartuNilaiAkhir(state.nilaiAkhirText) }
}

// ---------- Kartu ----------

@Composable
private fun KartuNilaiMitra(nilai: NilaiMitraUi) {
    KartuPenilaian {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Penilaian Mitra",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Navy
                )
                ChipPerusahaan(nilai.namaPerusahaan)
            }
            SkorPill(nilai.nilaiText)
        }

        // Grid 2 kolom: bagi 4 aspek jadi 2 baris. IntrinsicSize.Min membuat
        // dua kotak dalam satu baris sama tinggi walau teks keterangannya beda panjang.
        nilai.aspek.chunked(2).forEach { baris ->
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                baris.forEach { KotakAspek(it, Modifier.weight(1f).fillMaxHeight()) }
            }
        }

        KotakCatatan(judul = "Catatan Evaluasi", isi = nilai.catatan)
    }
}

@Composable
private fun KartuNilaiDosen(nilai: NilaiDosenUi) {
    KartuPenilaian {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Penilaian Dosen",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Navy,
                modifier = Modifier.weight(1f)
            )
            SkorPill(nilai.nilaiText)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(CreamLight, RoundedCornerShape(16.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Nilai Akademik", style = MaterialTheme.typography.bodyMedium, color = StatusGrayText)
            Text(
                text = nilai.nilaiText,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = Navy
            )
            Text(
                text = "Keseluruhan Nilai Mahasiswa",
                style = MaterialTheme.typography.bodySmall,
                color = StatusGrayText,
                textAlign = TextAlign.Center
            )
        }

        KotakCatatan(judul = "Feedback Pembimbing", isi = nilai.feedback)
    }
}

@Composable
private fun KartuNilaiAkhir(nilaiAkhirText: String?) {
    // Keterangan bobot diambil dari konstanta, jadi ikut berubah kalau bobot diganti
    val bobotMitra = (NilaiCalculator.BOBOT_MITRA * 100).roundToInt()
    val bobotDosen = (NilaiCalculator.BOBOT_DOSEN * 100).roundToInt()

    KartuPenilaian {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Nilai Akhir",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Navy
                )
                Text(
                    text = "$bobotMitra% nilai mitra + $bobotDosen% nilai dosen",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusGrayText
                )
            }

            if (nilaiAkhirText != null) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = nilaiAkhirText,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = Navy
                        )
                        Text(
                            text = "/100",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusGrayText,
                            modifier = Modifier.padding(start = 2.dp, bottom = 4.dp)
                        )
                    }
                    StatusChip(text = "Dinilai", tone = ChipTone.GREEN)
                }
            } else {
                Text(
                    text = "Menunggu penilaian lainnya",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StatusGrayText,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun KartuPenilaian(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
private fun SkorPill(nilaiText: String) {
    Row(
        modifier = Modifier
            .background(LightPurple, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = nilaiText,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = Navy
        )
        Text(
            text = "/100",
            style = MaterialTheme.typography.bodySmall,
            color = StatusGrayText,
            modifier = Modifier.padding(start = 2.dp, bottom = 3.dp)
        )
    }
}

@Composable
private fun ChipPerusahaan(nama: String) {
    Row(
        modifier = Modifier
            .background(GrayCream, RoundedCornerShape(50.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Business,
            contentDescription = null,
            tint = Navy,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = nama,
            style = MaterialTheme.typography.labelMedium,
            color = Navy,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun KotakAspek(aspek: AspekUi, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(CreamLight, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(aspek.label, style = MaterialTheme.typography.bodyMedium, color = StatusGrayText)
        Text(
            text = aspek.nilaiText,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = Navy
        )
        Text(aspek.keterangan, style = MaterialTheme.typography.bodySmall, color = StatusGrayText)
    }
}

// Dipakai untuk "Catatan Evaluasi" (mitra) dan "Feedback Pembimbing" (dosen)
@Composable
private fun KotakCatatan(judul: String, isi: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CreamLight, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Description,
                contentDescription = null,
                tint = Navy,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = judul,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Navy
            )
        }
        Text(
            text = "\u201C$isi\u201D",
            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
            color = Navy
        )
    }
}