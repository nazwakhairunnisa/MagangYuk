package com.kel5.magangyuk.ui.mitra.beranda

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kel5.magangyuk.data.local.dao.MagangMitraItem
import com.kel5.magangyuk.data.local.model.PelamarItem
import com.kel5.magangyuk.ui.common.ChipTone
import com.kel5.magangyuk.ui.common.InitialAvatar
import com.kel5.magangyuk.ui.common.StatusChip
import com.kel5.magangyuk.ui.theme.CreamLight
import com.kel5.magangyuk.ui.theme.CreamYellow
import com.kel5.magangyuk.ui.theme.Navy
import com.kel5.magangyuk.ui.theme.StatusBlueText
import com.kel5.magangyuk.ui.theme.StatusGrayText
import com.kel5.magangyuk.ui.theme.White
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun BerandaMitraScreen(
    viewModel: BerandaMitraViewModel,
    onLihatSemuaPelamar: () -> Unit,
    onLihatSemuaMagang: () -> Unit
) {
    // collectAsState: ubah StateFlow jadi "state Compose". Tiap isinya berubah,
    // layar otomatis digambar ulang.
    val state by viewModel.uiState.collectAsState()
    val data = state.data

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamLight)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        HeaderBeranda(namaPerusahaan = data?.namaPerusahaan.orEmpty())

        // data == null berarti masih memuat (atau sesi kosong): tampilkan header saja
        if (data != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatBox("Lowongan Aktif", data.lowonganAktif, Modifier.weight(1f))
                StatBox("Pelamar Baru", data.pelamarBaru, Modifier.weight(1f))
                StatBox("Magang Aktif", data.magangAktif, Modifier.weight(1f))
            }

            // ---- Pelamar Baru ----
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "Pelamar Baru",
                    pill = if (data.pelamarBaru > 0) "${data.pelamarBaru} belum diproses" else null,
                    showDot = false,
                    onLihatSemua = onLihatSemuaPelamar
                )
                if (data.daftarPelamarBaru.isEmpty()) {
                    TeksKosong("Belum ada pelamar baru")
                } else {
                    data.daftarPelamarBaru.forEach { PelamarCard(it) }
                }
            }

            // ---- Mahasiswa Magang Aktif ----
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "Mahasiswa Magang Aktif",
                    pill = null,
                    showDot = true,
                    onLihatSemua = onLihatSemuaMagang
                )
                if (data.daftarMagangAktif.isEmpty()) {
                    TeksKosong("Belum ada mahasiswa magang aktif")
                } else {
                    data.daftarMagangAktif.forEach { MagangCard(it) }
                }
            }
        }
    }
}

@Composable
private fun HeaderBeranda(namaPerusahaan: String) {
    Row(verticalAlignment = Alignment.Top) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Beranda",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Navy
            )
            if (namaPerusahaan.isNotBlank()) {
                Text(
                    text = namaPerusahaan,
                    style = MaterialTheme.typography.bodyMedium,
                    color = StatusGrayText
                )
            }
        }
        Box(
            modifier = Modifier.size(44.dp).background(CreamYellow, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Business, contentDescription = null, tint = Navy)
        }
    }
}

@Composable
private fun StatBox(label: String, angka: Int, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$angka",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Navy
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = StatusGrayText
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    pill: String?,
    showDot: Boolean,
    onLihatSemua: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Navy
        )
        if (pill != null) {
            Spacer(Modifier.width(8.dp))
            StatusChip(text = pill, tone = ChipTone.YELLOW)
        }
        if (showDot) {
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(8.dp).background(StatusBlueText, CircleShape))
        }
        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier.clickable(onClick = onLihatSemua),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Lihat semua",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = Navy
            )
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Navy,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun PelamarCard(p: PelamarItem) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InitialAvatar(name = p.nama, highlighted = false)
            Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(
                    text = p.nama,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )
                Text(
                    text = "${p.nim} · ${p.posisi}",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusGrayText
                )
                Text(
                    text = formatTanggal(millisKeTanggal(p.tglKirim)),
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusGrayText.copy(alpha = 0.7f)
                )
            }
            StatusChip(text = "Menunggu", tone = ChipTone.YELLOW)
        }
    }
}

@Composable
private fun MagangCard(m: MagangMitraItem) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InitialAvatar(name = m.namaMahasiswa, highlighted = true)
            Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(
                    text = m.namaMahasiswa,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )
                Text(
                    text = m.posisi,
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusGrayText
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = StatusGrayText,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = formatPeriode(m.tglMulai, m.tglSelesai),
                        style = MaterialTheme.typography.labelSmall,
                        color = Navy
                    )
                }
            }
            StatusChip(text = "Aktif Berjalan", tone = ChipTone.BLUE)
        }
    }
}

@Composable
private fun TeksKosong(teks: String) {
    Text(
        text = teks,
        style = MaterialTheme.typography.bodyMedium,
        color = StatusGrayText,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

// ---- Format tanggal ----
// Nama bulan ditulis manual supaya persis seperti Figma ("Agt", bukan "Agu"
// seperti bawaan Java), dan tidak bergantung bahasa HP.
private val NAMA_BULAN = listOf(
    "Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agt", "Sep", "Okt", "Nov", "Des"
)

private fun formatTanggal(d: LocalDate): String =
    "${d.dayOfMonth} ${NAMA_BULAN[d.monthValue - 1]} ${d.year}"

// tglKirim di PelamarItem bertipe Long (milidetik), jadi diubah dulu ke LocalDate
private fun millisKeTanggal(ms: Long): LocalDate =
    Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()

// "2026-08-01", "2026-09-30" -> "1 Agt - 30 Sep 2026"
private fun formatPeriode(mulai: String, selesai: String): String {
    val m = runCatching { LocalDate.parse(mulai) }.getOrNull()
    val s = runCatching { LocalDate.parse(selesai) }.getOrNull()
    if (m == null || s == null) return "-"
    val awal = if (m.year == s.year) "${m.dayOfMonth} ${NAMA_BULAN[m.monthValue - 1]}" else formatTanggal(m)
    return "$awal - ${formatTanggal(s)}"
}