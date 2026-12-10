package com.kel5.magangyuk.ui.mahasiswa.magang

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kel5.magangyuk.ui.common.AppButton
import com.kel5.magangyuk.ui.common.AppButtonStyle
import com.kel5.magangyuk.ui.common.AppTextField
import com.kel5.magangyuk.ui.common.ChipTone
import com.kel5.magangyuk.ui.common.ConfirmDialog
import com.kel5.magangyuk.ui.common.StatusChip
import com.kel5.magangyuk.ui.theme.*
import com.kel5.magangyuk.util.BerkasHelper
import com.kel5.magangyuk.util.FileTerpilih
import java.util.Locale

class LaporanActions(
    val onUnggahClick: () -> Unit,
    val onFormTutup: () -> Unit,
    val onJudulChange: (String) -> Unit,
    val onCatatanChange: (String) -> Unit,
    val onFileDipilih: (Uri?) -> Unit,
    val onKirimClick: () -> Unit,
    val onKirimKonfirmasi: () -> Unit,
    val onKonfirmasiBatal: () -> Unit
)

fun LaporanViewModel.actions() = LaporanActions(
    onUnggahClick = ::onUnggahClick,
    onFormTutup = ::onFormTutup,
    onJudulChange = ::onJudulChange,
    onCatatanChange = ::onCatatanChange,
    onFileDipilih = ::onFileDipilih,
    onKirimClick = ::onKirimClick,
    onKirimKonfirmasi = ::onKirimKonfirmasi,
    onKonfirmasiBatal = ::onKonfirmasiBatal
)

// ====================== DAFTAR ======================

fun LazyListScope.laporanItems(state: LaporanUiState, actions: LaporanActions) {
    item {
        Column {
            Text(
                text = "Laporan Akhir",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Navy
            )
        }
    }
    if (state.memuat) return

    val file = state.file
    if (file == null) {
        item { KartuBelumUnggah(state, actions) }
    } else {
        item { KartuFile(file) }
        state.reviewDosen?.let { item { KartuReview("Dosen Pembimbing", Icons.Default.School, it) } }
        state.reviewMitra?.let { item { KartuReview("Mitra", Icons.Default.Business, it) } }
        // Satu tombol untuk satu file, muncul kalau dosen/mitra meminta revisi
        if (state.tombol == TombolLaporan.UNGGAH_ULANG) {
            item {
                AppButton(
                    text = "Unggah Ulang",
                    onClick = actions.onUnggahClick,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
    if (!state.mitraWajib) {
        item { KartuMitraTidakWajib(state.namaPerusahaan) }
    }
}

@Composable
private fun KartuBelumUnggah(state: LaporanUiState, actions: LaporanActions) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.Description, null, tint = StatusGrayText, modifier = Modifier.size(40.dp))
            Text(
                text = "Belum ada laporan akhir.",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Navy
            )
            Text(
                text = "Laporan wajib diunggah untuk dosen pembimbing." +
                        if (state.mitraWajib) " Perusahaan juga meminta laporan ini." else "",
                style = MaterialTheme.typography.bodyMedium,
                color = StatusGrayText,
                textAlign = TextAlign.Center
            )
            if (state.tombol == TombolLaporan.UNGGAH) {
                AppButton(
                    text = "Unggah Laporan",
                    onClick = actions.onUnggahClick,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
            } else state.keteranganTutup?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = StatusRedText)
            }
        }
    }
}

@Composable
private fun KartuFile(file: FileLaporanUi) {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Lencana "PDF"
            Box(
                modifier = Modifier.size(48.dp).background(StatusRedBg, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "PDF",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = StatusRedText
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.judul,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Navy,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = file.infoText,
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusGrayText
                )
            }
            // Ikon mata = lihat, ikon unduh = salin ke folder Download. Pakai BerkasHelper yang sudah ada.
            IconButton(onClick = { context.tampilkanHasil(BerkasHelper.lihat(context, file.filePath)) }) {
                Icon(Icons.Default.Visibility, contentDescription = "Lihat laporan", tint = Navy)
            }
            IconButton(onClick = {
                context.tampilkanHasil(
                    BerkasHelper.unduh(context, file.filePath),
                    suksesText = "Tersimpan di folder Download"
                )
            }) {
                Icon(Icons.Default.Download, contentDescription = "Unduh laporan", tint = Navy)
            }
        }
    }
}

@Composable
private fun KartuReview(judul: String, ikon: ImageVector, review: ReviewUi) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(ikon, contentDescription = null, tint = Navy, modifier = Modifier.size(24.dp))
                Text(
                    text = judul,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Navy,
                    modifier = Modifier.weight(1f)
                )
                StatusChip(text = review.label, tone = review.tone)
            }
            review.keterangan?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = StatusGrayText)
            }
            review.catatanRevisi?.let { CatatanRevisi(it) }
        }
    }
}

@Composable
private fun CatatanRevisi(teks: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)   // supaya garis kiri setinggi isi
            .background(StatusRedBg, RoundedCornerShape(12.dp))
    ) {
        Box(modifier = Modifier.width(4.dp).fillMaxHeight().background(StatusRedText))
        Text(
            text = teks,
            style = MaterialTheme.typography.bodyMedium,
            color = Navy,
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Composable
private fun KartuMitraTidakWajib(namaPerusahaan: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Business, null, tint = StatusGrayText, modifier = Modifier.size(24.dp))
                Text(
                    text = "Mitra",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = StatusGrayText,
                    modifier = Modifier.weight(1f)
                )
                StatusChip(text = "Tidak Diwajibkan", tone = ChipTone.GRAY)
            }
            Text(namaPerusahaan, style = MaterialTheme.typography.bodyMedium, color = StatusGrayText)
            Text(
                "Perusahaan tidak meminta laporan akhir untuk lowongan ini.",
                style = MaterialTheme.typography.bodyMedium,
                color = StatusGrayText
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CreamLight, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.CheckCircle, null, tint = StatusGreenText, modifier = Modifier.size(20.dp))
                Text(
                    "Syarat laporan untuk mitra otomatis terpenuhi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StatusGrayText
                )
            }
        }
    }
}

// Toast untuk hasil buka/unduh file (BerkasHelper.Hasil)
private fun Context.tampilkanHasil(hasil: BerkasHelper.Hasil, suksesText: String? = null) {
    val teks = when (hasil) {
        BerkasHelper.Hasil.BERHASIL -> suksesText ?: return
        BerkasHelper.Hasil.TIDAK_ADA -> "File tidak ditemukan"
        BerkasHelper.Hasil.TIDAK_ADA_APLIKASI -> "Tidak ada aplikasi untuk membuka file ini"
        BerkasHelper.Hasil.GAGAL -> "Gagal memproses file"
    }
    Toast.makeText(this, teks, Toast.LENGTH_SHORT).show()
}

// ====================== FORM (BOTTOM SHEET) ======================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaporanFormSheet(form: LaporanFormState, actions: LaporanActions) {
    // File picker bawaan Android. Hanya menampilkan PDF.
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        actions.onFileDipilih(uri)
    }

    ModalBottomSheet(
        onDismissRequest = { if (!form.mengirim) actions.onFormTutup() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = CreamLight
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (form.ulang) "Unggah Ulang Laporan" else "Unggah Laporan",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Navy
            )

            AppTextField(
                value = form.judul,
                onValueChange = actions.onJudulChange,
                label = "Judul Laporan",
                placeholder = "Contoh: Laporan Akhir Magang",
                error = form.errors["judul"]
            )

            KolomUnggahFile(
                label = "File Laporan (PDF)",
                file = form.file,
                error = form.errors["file"],
                enabled = !form.mengirim,
                onClick = { picker.launch(arrayOf("application/pdf")) }
            )

            AppTextField(
                value = form.catatan,
                onValueChange = actions.onCatatanChange,
                label = "Catatan Singkat (opsional)",
                placeholder = "Tulis catatan untuk pereview",
                singleLine = false,
                minLines = 3
            )

            AppButton(
                text = "Kirim",
                onClick = actions.onKirimClick,
                loading = form.mengirim,
                modifier = Modifier.fillMaxWidth()
            )
            AppButton(
                text = "Batal",
                onClick = actions.onFormTutup,
                style = AppButtonStyle.NEUTRAL_OUTLINE,
                enabled = !form.mengirim,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (form.konfirmasi) {
        ConfirmDialog(
            title = if (form.ulang) "Unggah ulang laporan?" else "Kirim laporan?",
            message = if (form.ulang) {
                "Yakin unggah ulang? Status review dosen dan mitra kembali ke Menunggu."
            } else {
                "Yakin kirim laporan akhir ini?"
            },
            onConfirm = actions.onKirimKonfirmasi,
            onDismiss = actions.onKonfirmasiBatal,
            confirmText = "Kirim"
        )
    }
}

@Composable
private fun KolomUnggahFile(
    label: String,
    file: FileTerpilih?,
    error: String?,
    enabled: Boolean,
    onClick: () -> Unit
) {
    // Border: merah kalau ada error, selain itu navy
    val warnaGaris = if (error != null) StatusRedText else Navy

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = Navy
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(White)
                // drawBehind menggambar di belakang isi. Kita pakai untuk garis putus-putus,
                // karena Modifier.border bawaan hanya bisa garis penuh.
                .drawBehind {
                    drawRoundRect(
                        color = warnaGaris,
                        cornerRadius = CornerRadius(16.dp.toPx()),
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f))
                        )
                    )
                }
                .clickable(enabled = enabled, onClick = onClick)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            if (file == null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.UploadFile,
                        contentDescription = null,
                        tint = Navy,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "Ketuk untuk memilih file PDF",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Navy
                    )
                    Text(
                        text = "Format PDF, maks. 10 MB",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusGrayText
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Lencana "PDF", sama dengan kartu file di daftar
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(StatusRedBg, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "PDF",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = StatusRedText
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = file.nama,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Navy,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = ukuranText(file.ukuranByte),
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusGrayText
                        )
                    }
                    Text(
                        text = "Ganti",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Navy
                    )
                }
            }
        }

        // Pesan error field: teks merah di bawah kotak (spesifikasi bagian B)
        if (error != null) {
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = StatusRedText
            )
        }
    }
}

// -1 artinya ukuran tidak diketahui (lihat FileTerpilih)
private fun ukuranText(byte: Long): String = when {
    byte < 0 -> "Ukuran tidak diketahui"
    byte >= 1024 * 1024 -> String.format(Locale.forLanguageTag("id-ID"), "%.1f MB", byte / (1024.0 * 1024.0))
    else -> "${byte / 1024} KB"
}