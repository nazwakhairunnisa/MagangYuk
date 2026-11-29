package com.kel5.magangyuk.ui.mahasiswa.lamaran

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.kel5.magangyuk.ui.theme.*

// Dialog konfirmasi Terima/Tolak tawaran (Figma "pop_up_tawaran").
// Dipisah dari ConfirmDialog karena isinya lebih kaya: ikon, kotak info, banner.
@Composable
fun TawaranDialog(
    dialog: DialogTawaran,
    memproses: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val terima = dialog.jenis == JenisTawaran.TERIMA
    val warna = if (terima) ActionGreen else ActionRed

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(White, RoundedCornerShape(28.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Ikon bulat: warna aksi dengan latar transparan
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(warna.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (terima) Icons.Default.Check else Icons.Default.Close,
                    contentDescription = null,
                    tint = warna,
                    modifier = Modifier.size(32.dp)
                )
            }

            Text(
                text = if (terima) "Terima tawaran magang?" else "Tolak tawaran magang?",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Navy,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp)
            )

            // Kotak info posisi + PT
            Column(
                modifier = Modifier
                    .padding(top = 16.dp)
                    .fillMaxWidth()
                    .background(CreamLight, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(dialog.posisi, style = MaterialTheme.typography.titleMedium, color = Navy,
                    textAlign = TextAlign.Center)
                Text(dialog.namaPerusahaan, style = MaterialTheme.typography.bodyMedium,
                    color = StatusGrayText, textAlign = TextAlign.Center)
            }

            // Banner peringatan. Terima = kuning (sesuai Figma). Tolak = merah (belum ada di Figma)
            Text(
                text = if (terima) "Lamaran aktif lainnya akan otomatis dibatalkan."
                else "Tawaran yang ditolak tidak bisa dikembalikan.",
                style = MaterialTheme.typography.labelLarge,
                color = if (terima) StatusYellowText else ActionRed,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(top = 12.dp)
                    .fillMaxWidth()
                    .background(
                        if (terima) StatusYellowBg else ActionRed.copy(alpha = 0.10f),
                        RoundedCornerShape(16.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 14.dp)
            )

            Row(
                modifier = Modifier.padding(top = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onDismiss,
                    enabled = !memproses,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = GrayCream, contentColor = Navy),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Batal") }

                Button(
                    onClick = onConfirm,
                    enabled = !memproses,   // dinonaktifkan saat transaksi berjalan
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = warna, contentColor = White),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text(if (terima) "Ya, Terima" else "Ya, Tolak") }
            }
        }
    }
}