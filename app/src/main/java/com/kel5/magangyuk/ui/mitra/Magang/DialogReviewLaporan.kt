package com.kel5.magangyuk.ui.mitra.magang

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.kel5.magangyuk.data.local.entity.LaporanEntity
import com.kel5.magangyuk.ui.theme.ActionGreen
import com.kel5.magangyuk.ui.theme.ActionRed
import com.kel5.magangyuk.ui.theme.CreamLight
import com.kel5.magangyuk.ui.theme.Navy
import com.kel5.magangyuk.ui.theme.StatusGrayText
import com.kel5.magangyuk.ui.theme.StatusGreenBg
import com.kel5.magangyuk.ui.theme.StatusGreenText
import com.kel5.magangyuk.ui.theme.StatusRedBg
import com.kel5.magangyuk.ui.theme.StatusYellowBg
import com.kel5.magangyuk.ui.theme.StatusYellowText
import com.kel5.magangyuk.ui.theme.White
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.window.DialogProperties
import java.io.File

private val GarisTepi = Color(0xFFD0CDC6)

@Composable
fun DialogSetujuiLaporan(
    laporan: LaporanEntity,
    onBatal: () -> Unit,
    onYa: () -> Unit
) {
    KerangkaPopup(onBatal) {
        LingkaranIkon(latar = StatusGreenBg, ikon = Icons.Default.Check, warna = ActionGreen)
        JudulPopup("Setujui laporan ini?", "Laporan akan ditandai disetujui oleh mitra.")

        // Baris file, sama seperti di tab Laporan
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
                    .background(StatusRedBg, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Description, contentDescription = null, tint = ActionRed)
            }
            Column(modifier = Modifier.padding(start = 12.dp)) {
                Text(
                    text = File(laporan.filePath).name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )
                Text(
                    text = infoFile(laporan),
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusGrayText
                )
            }
        }

        // Kotak info hijau
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CreamLight, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = StatusGreenText,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Setelah disetujui, laporan tidak dapat diubah kembali dan Anda dapat melanjutkan ke pengisian nilai akhir.",
                style = MaterialTheme.typography.bodySmall,
                color = StatusGreenText
            )
        }

        BarisTombol(teksYa = "Ya, Setujui", warnaYa = ActionGreen, onBatal = onBatal, onYa = onYa)
    }
}

@Composable
fun DialogRevisiLaporan(
    catatanAwal: String,
    onBatal: () -> Unit,
    onYa: (String) -> Unit
) {
    var catatan by remember { mutableStateOf(catatanAwal) }
    var error by remember { mutableStateOf(false) }

    KerangkaPopup(onBatal) {
        LingkaranIkon(latar = StatusRedBg, ikon = Icons.Default.Edit, warna = ActionRed)
        JudulPopup("Minta revisi laporan?", "Mahasiswa akan diminta mengunggah ulang laporan.")

        // Label dengan tanda bintang merah
        Text(
            text = buildAnnotatedString {
                append("Catatan Revisi ")
                withStyle(SpanStyle(color = ActionRed)) { append("*") }
            },
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Navy,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = catatan,
            onValueChange = {
                catatan = it
                error = false
            },
            modifier = Modifier.fillMaxWidth(),
            minLines = 4,
            isError = error,
            placeholder = {
                Text(
                    "Tuliskan poin perbaikan atau materi yang harus direvisi oleh mahasiswa...",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusGrayText
                )
            },
            supportingText = {
                if (error) Text("Catatan wajib diisi", color = ActionRed)
            },
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = White,
                unfocusedContainerColor = White,
                errorContainerColor = White,
                focusedBorderColor = Navy,
                unfocusedBorderColor = GarisTepi,
                errorBorderColor = ActionRed,
                cursorColor = Navy,
                focusedTextColor = Navy,
                unfocusedTextColor = Navy
            )
        )

        // Kotak peringatan kuning
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(StatusYellowBg, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = StatusYellowText,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Notifikasi permintaan revisi beserta catatan akan langsung dikirimkan ke mahasiswa.",
                style = MaterialTheme.typography.bodySmall,
                color = StatusYellowText
            )
        }

        BarisTombol(
            teksYa = "Ya, Minta Revisi",
            warnaYa = ActionRed,
            onBatal = onBatal,
            onYa = { if (catatan.isBlank()) error = true else onYa(catatan.trim()) }
        )
    }
}

// Kerangka bersama kedua popup: kartu putih bersudut bulat di tengah layar
@Composable
private fun KerangkaPopup(onBatal: () -> Unit, isi: @Composable ColumnScope.() -> Unit) {
    // usePlatformDefaultWidth = false: popup boleh selebar layar (dikurangi margin),
    // tidak dipaksa sempit oleh bawaan Android
    Dialog(
        onDismissRequest = onBatal,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        // Teks di dalam popup dinaikkan satu tingkat supaya terbaca seperti di Figma
        MaterialTheme(
            typography = MaterialTheme.typography.copy(
                titleMedium = MaterialTheme.typography.titleLarge,
                bodySmall = MaterialTheme.typography.bodyMedium,
                labelMedium = MaterialTheme.typography.bodyMedium
            )
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .fillMaxWidth()
                    .background(White, RoundedCornerShape(24.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                content = isi
            )
        }
    }
}

@Composable
private fun JudulPopup(judul: String, keterangan: String) {
    Text(
        text = judul,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = Navy,
        textAlign = TextAlign.Center
    )
    Text(
        text = keterangan,
        style = MaterialTheme.typography.bodySmall,
        color = StatusGrayText,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun LingkaranIkon(latar: Color, ikon: ImageVector, warna: Color) {
    Box(
        modifier = Modifier.size(56.dp).background(latar, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(ikon, contentDescription = null, tint = warna)
    }
}

@Composable
private fun BarisTombol(
    teksYa: String,
    warnaYa: Color,
    onBatal: () -> Unit,
    onYa: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // contentPadding kecil + maxLines = 1 supaya teks tombol tidak turun baris
        OutlinedButton(
            onClick = onBatal,
            modifier = Modifier.weight(1f).height(48.dp),
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, GarisTepi),
            contentPadding = PaddingValues(horizontal = 8.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Navy)
        ) { Text("Batal", maxLines = 1) }
        Button(
            onClick = onYa,
            modifier = Modifier.weight(1f).height(48.dp),
            shape = RoundedCornerShape(50),
            contentPadding = PaddingValues(horizontal = 8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = warnaYa, contentColor = White)
        ) { Text(teksYa, maxLines = 1) }
    }
}