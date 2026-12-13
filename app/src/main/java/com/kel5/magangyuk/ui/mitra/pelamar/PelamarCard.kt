package com.kel5.magangyuk.ui.mitra.pelamar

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
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kel5.magangyuk.data.local.entity.StatusLamaran
import com.kel5.magangyuk.data.local.model.PelamarItem
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

// Warna dari spesifikasi bagian A
private val Navy = Color(0xFF1E2837)
private val KremKuning = Color(0xFFF0E4A2)
private val KremMuda = Color(0xFFF6F3EC)

// Warna chip status (spesifikasi A.2): latar muda + teks tua
private data class WarnaChip(val latar: Color, val teks: Color)

private fun chipUntuk(status: StatusLamaran): Pair<String, WarnaChip> = when (status) {
    StatusLamaran.MENUNGGU -> "Menunggu" to WarnaChip(Color(0xFFFFF3C4), Color(0xFF8A6D00))
    StatusLamaran.DITERIMA -> "Diterima" to WarnaChip(Color(0xFFD9F2E0), Color(0xFF1E7A3C))
    StatusLamaran.DIKONFIRMASI -> "Dikonfirmasi" to WarnaChip(Color(0xFFD9F2E0), Color(0xFF1E7A3C))
    StatusLamaran.DITOLAK -> "Ditolak" to WarnaChip(Color(0xFFFDE0E0), Color(0xFFB42318))
    StatusLamaran.DIBATALKAN -> "Dibatalkan" to WarnaChip(Color(0xFFE5E5E5), Color(0xFF5F6368))
    StatusLamaran.KEDALUWARSA -> "Kedaluwarsa" to WarnaChip(Color(0xFFE5E5E5), Color(0xFF5F6368))
}

// Teks kecil di kiri bawah card, mengikuti Figma
private fun labelFooter(status: StatusLamaran): String = when (status) {
    StatusLamaran.MENUNGGU -> "CV & Portofolio"
    StatusLamaran.DITERIMA, StatusLamaran.DIKONFIRMASI -> "Siap Ditempatkan"
    else -> "Arsip Seleksi"
}

// "DP" dari "Dimas Pratama": huruf pertama dua kata pertama
private fun inisial(nama: String): String =
    nama.trim().split(" ").filter { it.isNotBlank() }.take(2)
        .joinToString("") { it.first().uppercase() }

// Contoh hasil: "10 Agt 2026"
private fun formatTanggal(millis: Long): String =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale("id", "ID"))
        .format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))

@Composable
fun PelamarCard(
    item: PelamarItem,
    onDetail: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (teksStatus, warna) = chipUntuk(item.status)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Baris atas: avatar inisial, nama + NIM/prodi, chip status
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(44.dp).clip(CircleShape).background(KremKuning),
                    contentAlignment = Alignment.Center
                ) {
                    Text(inisial(item.nama), color = Navy, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        item.nama, color = Navy, fontWeight = FontWeight.Bold,
                        fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${item.nim} · ${item.prodi}", color = Color(0xFF5F6368),
                        fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    teksStatus, color = warna.teks, fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(warna.latar)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Spacer(Modifier.height(12.dp))

            // Kotak info kecil (F6F3EC): posisi dan tanggal kirim
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(KremMuda)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BarisInfo("Posisi Magang", item.posisi)
                BarisInfo("Tanggal Registrasi", "Dikirim ${formatTanggal(item.tglKirim)}", tebal = false)
            }

            Spacer(Modifier.height(12.dp))

            // Baris bawah: label status kiri, tombol Detail kanan
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (item.status == StatusLamaran.MENUNGGU) {
                        Icon(
                            imageVector = Icons.Filled.AttachFile,
                            contentDescription = null,
                            tint = Color(0xFF5F6368),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(labelFooter(item.status), color = Color(0xFF5F6368), fontSize = 13.sp)
                }
                Button(
                    onClick = onDetail,
                    colors = ButtonDefaults.buttonColors(containerColor = Navy, contentColor = Color.White),
                    shape = RoundedCornerShape(50)
                ) {
                    Text("Detail", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun BarisInfo(label: String, nilai: String, tebal: Boolean = true) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        // Dinaikkan dari 12sp ke 13sp supaya lebih terbaca
        Text(label, color = Color(0xFF5F6368), fontSize = 13.sp)
        Text(
            nilai,
            color = Navy,
            fontSize = 13.sp,
            fontWeight = if (tebal) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF6F3EC)
@Composable
private fun PelamarCardPreview() {
    PelamarCard(
        item = PelamarItem(
            lamaranId = 1, lowonganId = 1, mahasiswaId = 1,
            nama = "Dimas Pratama", nim = "231402078",
            prodi = "Teknologi Informasi", fakultas = "Ilmu Komputer",
            email = "dimas@students.usu.ac.id", posisi = "Business Development",
            telepon = "081234567890", tglKirim = System.currentTimeMillis(),
            tglDiterima = null, status = StatusLamaran.MENUNGGU,
            cvPath = "cv.pdf", ktmPath = null
        ),
        onDetail = {},
        modifier = Modifier.padding(16.dp)
    )
}