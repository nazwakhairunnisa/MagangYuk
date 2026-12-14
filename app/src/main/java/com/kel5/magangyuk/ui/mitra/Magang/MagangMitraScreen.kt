package com.kel5.magangyuk.ui.mitra.magang

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Lock
import com.kel5.magangyuk.data.local.dao.MagangMitraItem
import com.kel5.magangyuk.data.local.entity.StatusReview
import com.kel5.magangyuk.ui.common.ChipTone
import com.kel5.magangyuk.ui.common.EmptyState
import com.kel5.magangyuk.ui.common.InitialAvatar
import com.kel5.magangyuk.ui.common.SearchBar
import com.kel5.magangyuk.ui.common.StatusChip
import com.kel5.magangyuk.ui.common.TagTone
import com.kel5.magangyuk.ui.theme.CreamLight
import com.kel5.magangyuk.ui.theme.GrayCream
import com.kel5.magangyuk.ui.theme.Navy
import com.kel5.magangyuk.ui.theme.StatusGrayText
import com.kel5.magangyuk.ui.theme.White
import com.kel5.magangyuk.util.StatusMagang
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

// Ukuran teks layar ini. Kalau ada yang terasa kurang pas, cukup ubah angkanya di sini.
private val UkJudul = 24.sp       // "Mahasiswa Magang"
private val UkSubjudul = 14.sp    // "Pantau presensi, ..."
private val UkNama = 16.sp        // nama mahasiswa di card
private val UkKecil = 12.sp       // NIM, tanggal, dan pill di card
private val UkChip = 13.sp        // chip filter dan tombol Detail

@Composable
fun MagangMitraScreen(
    viewModel: MagangMitraViewModel,
    onDetail: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var query by remember { mutableStateOf("") }
    // Filter yang dipilih disimpan sebagai nomor urut supaya tidak hilang saat layar diputar
    var filterIndex by rememberSaveable { mutableIntStateOf(0) }
    val daftarFilter = FilterMagang.values().toList()
    val filterAktif = daftarFilter[filterIndex]

    val items = state.items.filter {
        cocok(it, filterAktif) &&
                (query.isBlank() ||
                        it.namaMahasiswa.contains(query, ignoreCase = true) ||
                        it.posisi.contains(query, ignoreCase = true))
    }
    val jumlahAktif = state.items.count { statusMagang(it) == StatusMagang.AKTIF_BERJALAN }

    Column(modifier = Modifier.fillMaxSize().background(CreamLight)) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Mahasiswa Magang",
                    fontSize = UkJudul,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )
                // Titik di depan teks meniru chip "• 3 Aktif" di Figma
                StatusChip(text = "● $jumlahAktif Aktif", tone = ChipTone.YELLOW)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Pantau presensi, logbook, dan penilaian peserta magang.",
                fontSize = UkSubjudul,
                lineHeight = 20.sp,
                color = StatusGrayText
            )
            Spacer(modifier = Modifier.height(12.dp))
            SearchBar(
                query = query,
                onQueryChange = { query = it },
                placeholder = "Cari mahasiswa..."
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Empat chip filter. contentPadding membuat chip pertama rata dengan card,
        // tapi barisnya tetap bisa digeser sampai ke tepi layar.
        // Angka di chip dihitung dari semua magang, tidak ikut berubah saat mencari.
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(daftarFilter) { index, filter ->
                val jumlah = state.items.count { cocok(it, filter) }
                ChipFilter(
                    text = "${filter.label} ($jumlah)",
                    aktif = index == filterIndex,
                    onClick = { filterIndex = index }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (items.isEmpty() && !state.loading) {
            EmptyState(
                icon = Icons.Default.People,
                text = when {
                    query.isNotBlank() -> "Mahasiswa tidak ditemukan"
                    filterAktif == FilterMagang.SEMUA -> "Belum ada mahasiswa magang"
                    else -> "Tidak ada mahasiswa pada filter ini"
                }
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(items, key = { it.id }) { item ->
                    MagangMitraCard(item = item, onDetail = { onDetail(item.id) })
                }
            }
        }
    }
}

private enum class FilterMagang(val label: String) {
    SEMUA("Semua"),
    PERLU_DINILAI("Perlu Dinilai"),
    LAPORAN_MASUK("Laporan Masuk"),
    SELESAI("Selesai")
}

// Menentukan apakah satu magang masuk ke filter tertentu
private fun cocok(item: MagangMitraItem, filter: FilterMagang): Boolean = when (filter) {
    FilterMagang.SEMUA -> true
    FilterMagang.PERLU_DINILAI -> item.nilaiMitra == null && masaPenilaian(item)
    // Laporan sudah diunggah, diwajibkan mitra, dan belum direview mitra
    FilterMagang.LAPORAN_MASUK ->
        item.wajibLaporanMitra && item.statusLaporanMitra == StatusReview.MENUNGGU
    FilterMagang.SELESAI -> statusMagang(item) == StatusMagang.SELESAI
}

// Masa penilaian: selama magang sampai 1 minggu setelah selesai (sama dengan aturan tombol Beri Nilai)
private fun masaPenilaian(item: MagangMitraItem): Boolean {
    val hariIni = LocalDate.now()
    return !hariIni.isBefore(LocalDate.parse(item.tglMulai)) &&
            !hariIni.isAfter(LocalDate.parse(item.tglSelesai).plusDays(7))
}

// Chip filter: navy kalau aktif, abu krem kalau tidak
@Composable
private fun ChipFilter(
    text: String,
    aktif: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (aktif) Navy else GrayCream)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = UkChip,
            fontWeight = FontWeight.SemiBold,
            color = if (aktif) White else Navy,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MagangMitraCard(
    item: MagangMitraItem,
    onDetail: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Avatar di kiri; nama, NIM/prodi, dan tag posisi sejajar dalam satu kolom di kanannya
            Row(verticalAlignment = Alignment.Top) {
                InitialAvatar(name = item.namaMahasiswa, size = 44.dp)
                Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(
                        text = item.namaMahasiswa,
                        fontSize = UkNama,
                        fontWeight = FontWeight.Bold,
                        color = Navy
                    )
                    Text(
                        text = "NIM ${item.nim} • ${item.prodi}",
                        fontSize = UkKecil,
                        color = StatusGrayText
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    PillTeks(text = item.posisi, tone = TagTone.NEUTRAL)
                }
            }

            // Chip Laporan (hanya jika diwajibkan mitra) dan chip Nilai.
            // FlowRow: kalau tidak muat satu baris, pill turun ke baris berikutnya.
            // Nilai berwarna ungu hanya kalau sudah ada nilainya.
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (item.wajibLaporanMitra) {
                    PillTeks(
                        text = "Laporan: " + labelLaporan(item.statusLaporanMitra),
                        tone = TagTone.NEUTRAL,
                        icon = if (item.statusLaporanMitra == StatusReview.DISETUJUI)
                            Icons.Default.CheckCircle else Icons.Default.Description
                    )
                }
                // Penilaian ditutup = belum ada nilai DAN sudah lewat 1 minggu setelah tanggal selesai
                val penilaianDitutup = item.nilaiMitra == null &&
                        LocalDate.now().isAfter(LocalDate.parse(item.tglSelesai).plusDays(7))

                if (item.nilaiMitra != null) {
                    PillTeks(
                        text = "Nilai: " + String.format(Locale("id", "ID"), "%.2f", item.nilaiMitra),
                        tone = TagTone.PURPLE,
                        icon = Icons.Default.Star
                    )
                } else if (penilaianDitutup) {
                    PillTeks("Penilaian ditutup", TagTone.NEUTRAL, Icons.Default.Lock)
                } else {
                    PillTeks("Belum dinilai", TagTone.NEUTRAL, Icons.Default.Star)
                }
            }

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
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = StatusGrayText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formatPeriode(item.tglMulai, item.tglSelesai),
                        fontSize = UkKecil,
                        color = StatusGrayText
                    )
                }
                Button(
                    onClick = onDetail,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Navy, contentColor = White)
                ) {
                    Text("Detail", fontSize = UkChip, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// Pill dengan ukuran teks sendiri (komponen InfoTag bawaan terlalu kecil untuk layar ini).
// Ikon di kiri bersifat opsional, warna latar mengikuti TagTone.
@Composable
private fun PillTeks(text: String, tone: TagTone, icon: ImageVector? = null) {
    Row(
        modifier = Modifier
            .background(tone.background, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Navy,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(text, fontSize = UkKecil, fontWeight = FontWeight.Medium, color = Navy)
    }
}

private fun labelLaporan(status: StatusReview?): String = when (status) {
    null -> "Belum diunggah"
    StatusReview.MENUNGGU -> "Menunggu"
    StatusReview.REVISI -> "Revisi"
    StatusReview.DISETUJUI -> "Disetujui"
}

private fun statusMagang(item: MagangMitraItem): StatusMagang =
    StatusMagang.dari(LocalDate.parse(item.tglMulai), LocalDate.parse(item.tglSelesai))

// Contoh hasil: "1 Agt 2025 - 31 Okt 2025 (3 Bulan)"
private fun formatPeriode(mulai: String, selesai: String): String {
    val bulan = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agt", "Sep", "Okt", "Nov", "Des")
    val m = LocalDate.parse(mulai)
    val s = LocalDate.parse(selesai)
    val durasi = maxOf(ChronoUnit.MONTHS.between(m, s.plusDays(1)), 1L)
    return "${m.dayOfMonth} ${bulan[m.monthValue - 1]} ${m.year} - " +
            "${s.dayOfMonth} ${bulan[s.monthValue - 1]} ${s.year} ($durasi Bulan)"
}