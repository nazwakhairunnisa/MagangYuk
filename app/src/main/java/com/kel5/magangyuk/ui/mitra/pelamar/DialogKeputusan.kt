package com.kel5.magangyuk.ui.mitra.pelamar

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

private val Navy = Color(0xFF1E2837)
private val KremKuning = Color(0xFFF0E4A2)
private val KremMuda = Color(0xFFF6F3EC)
private val AbuTeks = Color(0xFF5F6368)
private val Hijau = Color(0xFF1E7A3C)
private val HijauMuda = Color(0xFFD9F2E0)
private val Merah = Color(0xFFB42318)
private val MerahMuda = Color(0xFFFDE0E0)

// Satu dialog untuk dua aksi: terima = true (hijau), terima = false (merah, untuk Tolak)
@Composable
fun DialogKeputusan(
    terima: Boolean,
    nama: String,
    posisi: String,
    onBatal: () -> Unit,
    onYa: () -> Unit
) {
    val warna = if (terima) Hijau else Merah
    val warnaMuda = if (terima) HijauMuda else MerahMuda

    Dialog(onDismissRequest = onBatal) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Lingkaran ikon di atas
            Box(
                modifier = Modifier.size(56.dp).clip(CircleShape).background(warnaMuda),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier.size(28.dp).clip(CircleShape).background(warna),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (terima) Icons.Filled.Check else Icons.Filled.Close,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                if (terima) "Terima pelamar ini?" else "Tolak pelamar ini?",
                color = Navy, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))

            // Kotak pelamar: avatar inisial + nama + posisi
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(KremMuda)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(KremKuning),
                    contentAlignment = Alignment.Center
                ) {
                    Text(inisial(nama), color = Navy, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(nama, color = Navy, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(posisi, color = Navy, fontSize = 12.sp)
                }
            }

            // Kotak kuning info slot: hanya untuk Terima
            if (terima) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFFFF3C4))
                        .padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Filled.Info, contentDescription = null,
                        tint = Color(0xFF8A6D00), modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Slot kuota akan ditahan selama 3 hari sampai mahasiswa mengonfirmasi tawaran.",
                        color = Color(0xFF8A6D00), fontSize = 12.sp
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onBatal,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, Color(0xFFE5E5E5)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Navy)
                ) {
                    Text("Batal", fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = onYa,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = warna, contentColor = Color.White)
                ) {
                    Text(if (terima) "Ya, Terima" else "Ya, Tolak", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// "DP" dari "Dimas Pratama"
private fun inisial(nama: String): String =
    nama.trim().split(" ").filter { it.isNotBlank() }.take(2)
        .joinToString("") { it.first().uppercase() }