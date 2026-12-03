package com.kel5.magangyuk.ui.mitra.pelamar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kel5.magangyuk.MagangYukApp
import com.kel5.magangyuk.data.local.entity.StatusLamaran
import com.kel5.magangyuk.data.local.model.PelamarItem
import com.kel5.magangyuk.util.BerkasHelper
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val Navy = Color(0xFF1E2837)
private val KremKuning = Color(0xFFF0E4A2)
private val KremMuda = Color(0xFFF6F3EC)
private val AbuKrem = Color(0xFFEBE8E1)
private val AbuTeks = Color(0xFF5F6368)
private val Hijau = Color(0xFF1E7A3C)
private val Merah = Color(0xFFB42318)

@Composable
fun DetailPelamarScreen(
    lamaranId: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val app = LocalContext.current.applicationContext as MagangYukApp
    val vm: DetailPelamarViewModel = viewModel(
        key = "detail_pelamar_$lamaranId",
        factory = DetailPelamarViewModelFactory(app, lamaranId)
    )
    val state by vm.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Ubah hasil BerkasHelper jadi pesan Snackbar (null = tidak perlu pesan)
    fun pesanBerkas(hasil: BerkasHelper.Hasil, berhasil: String?): String? = when (hasil) {
        BerkasHelper.Hasil.BERHASIL -> berhasil
        BerkasHelper.Hasil.TIDAK_ADA -> "File tidak ditemukan"
        BerkasHelper.Hasil.TIDAK_ADA_APLIKASI -> "Tidak ada aplikasi untuk membuka file ini"
        BerkasHelper.Hasil.GAGAL -> "Gagal memproses file"
    }
    val tampilPesan: (String?) -> Unit = { pesan ->
        if (pesan != null) scope.launch { snackbar.showSnackbar(pesan) }
    }

    // Tampilkan pesan hasil Terima/Tolak sekali, lalu kosongkan
    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            snackbar.showSnackbar(it)
            vm.pesanDibaca()
        }
    }

    var tampilTerima by remember { mutableStateOf(false) }
    var tampilTolak by remember { mutableStateOf(false) }

    val item = state.pelamar
    val bisaProses = item?.status == StatusLamaran.MENUNGGU && !state.memproses
    val kuotaPenuh = state.sisaKuota <= 0

    if (tampilTerima && item != null) {
        DialogKeputusan(
            terima = true,
            nama = item.nama,
            posisi = item.posisi,
            onBatal = { tampilTerima = false },
            onYa = {
                tampilTerima = false
                vm.terima()
            }
        )
    }

    if (tampilTolak && item != null) {
        DialogKeputusan(
            terima = false,
            nama = item.nama,
            posisi = item.posisi,
            onBatal = { tampilTolak = false },
            onYa = {
                tampilTolak = false
                vm.tolak()
            }
        )
    }

    Scaffold(
        modifier = modifier,
        containerColor = KremMuda,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { HeaderDetail(onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { tampilTolak = true },
                    enabled = bisaProses,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = Merah, contentColor = Color.White)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tolak", fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = { tampilTerima = true },
                    enabled = bisaProses && !kuotaPenuh,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = Hijau, contentColor = Color.White)
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (kuotaPenuh && item?.status == StatusLamaran.MENUNGGU) "Kuota penuh" else "Terima",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    ) { padding ->
        if (item == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text(
                    if (state.loading) "Memuat..." else "Pelamar tidak ditemukan",
                    color = AbuTeks, fontSize = 14.sp
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                KartuData(item)
                KartuDokumen(
                    item = item,
                    onLihat = { path -> tampilPesan(pesanBerkas(BerkasHelper.lihat(context, path), null)) },
                    onUnduh = { path -> tampilPesan(pesanBerkas(BerkasHelper.unduh(context, path), "Tersimpan di folder Download")) }
                )
                BannerKuota(state.sisaKuota, state.totalKuota)
            }
        }
    }
}

@Composable
private fun HeaderDetail(onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Navy)
            .statusBarsPadding()
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = KremKuning)
        }
        Text("Detail Pelamar", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun KartuData(item: PelamarItem) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(48.dp).clip(CircleShape).background(KremKuning),
                contentAlignment = Alignment.Center
            ) {
                Text(inisial(item.nama), color = Navy, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.nama, color = Navy, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Work, contentDescription = null, tint = Navy, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(item.posisi, color = Navy, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            ChipStatus(item.status)
        }

        BarisData("NIM", item.nim)
        BarisData("Program Studi", item.prodi)
        BarisData("Fakultas", item.fakultas)
        BarisData("Email", item.email)
        BarisData("Nomor Telepon", item.telepon)
        BarisData("Tanggal Melamar", tanggalLengkap(item.tglKirim))
    }
}

@Composable
private fun BarisData(label: String, nilai: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = AbuTeks, fontSize = 13.sp)
        Spacer(Modifier.width(12.dp))
        Text(
            nilai, color = Navy, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

@Composable
private fun KartuDokumen(
    item: PelamarItem,
    onLihat: (String) -> Unit,
    onUnduh: (String) -> Unit
) {
    val jumlah = if (item.ktmPath != null) 2 else 1
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Dokumen Pelamar", color = Navy, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text("$jumlah Berkas Terlampir", color = AbuTeks, fontSize = 12.sp)
        }
        BarisDokumen(item.cvPath, "PDF", Color(0xFFFDE0E0), Merah, onLihat, onUnduh)
        item.ktmPath?.let {
            BarisDokumen(it, "Kartu Mahasiswa", Color(0xFFDCE9FB), Color(0xFF1D4ED8), onLihat, onUnduh)
        }
    }
}

@Composable
private fun BarisDokumen(
    path: String,
    jenis: String,
    latarIcon: Color,
    warnaIcon: Color,
    onLihat: (String) -> Unit,
    onUnduh: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(KremMuda)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(latarIcon),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Description, contentDescription = null, tint = warnaIcon)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                File(path).name, color = Navy, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text("${ukuranFile(path)} • $jenis", color = AbuTeks, fontSize = 11.sp)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            "Lihat", color = Navy, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(AbuKrem)
                .clickable { onLihat(path) }
                .padding(horizontal = 12.dp, vertical = 6.dp)
        )
        Spacer(Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(AbuKrem)
                .clickable { onUnduh(path) },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Download, contentDescription = "Unduh", tint = Navy, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun BannerKuota(sisa: Int, total: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AbuKrem)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Info, contentDescription = null, tint = Navy, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "Sisa kuota: $sisa dari $total slot tersedia",
                color = Navy, fontSize = 13.sp, fontWeight = FontWeight.SemiBold
            )
            Text("Slot langsung ditahan 3 hari jika diterima", color = AbuTeks, fontSize = 11.sp)
        }
        Box(Modifier.size(8.dp).clip(CircleShape).background(if (sisa > 0) Hijau else Merah))
    }
}

@Composable
private fun ChipStatus(status: StatusLamaran) {
    val (teks, latar, warna) = when (status) {
        StatusLamaran.MENUNGGU -> Triple("Menunggu", Color(0xFFFFF3C4), Color(0xFF8A6D00))
        StatusLamaran.DITERIMA -> Triple("Diterima", Color(0xFFD9F2E0), Hijau)
        StatusLamaran.DIKONFIRMASI -> Triple("Dikonfirmasi", Color(0xFFD9F2E0), Hijau)
        StatusLamaran.DITOLAK -> Triple("Ditolak", Color(0xFFFDE0E0), Merah)
        StatusLamaran.DIBATALKAN -> Triple("Dibatalkan", Color(0xFFE5E5E5), AbuTeks)
        StatusLamaran.KEDALUWARSA -> Triple("Kedaluwarsa", Color(0xFFE5E5E5), AbuTeks)
    }
    Text(
        teks, color = warna, fontSize = 12.sp, fontWeight = FontWeight.Medium,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(latar)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

// "DP" dari "Dimas Pratama"
private fun inisial(nama: String): String =
    nama.trim().split(" ").filter { it.isNotBlank() }.take(2)
        .joinToString("") { it.first().uppercase() }

// Contoh hasil: "10 Agustus 2026"
private fun tanggalLengkap(millis: Long): String =
    DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("id", "ID"))
        .format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))

// Ukuran file dari penyimpanan internal, contoh: "2.1 MB"
private fun ukuranFile(path: String): String {
    val byte = File(path).length()
    return when {
        byte <= 0L -> "-"
        byte < 1_048_576L -> String.format(Locale.US, "%.0f KB", byte / 1024.0)
        else -> String.format(Locale.US, "%.1f MB", byte / 1_048_576.0)
    }
}