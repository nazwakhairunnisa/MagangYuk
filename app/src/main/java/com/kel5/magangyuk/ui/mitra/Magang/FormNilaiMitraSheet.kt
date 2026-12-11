package com.kel5.magangyuk.ui.mitra.magang

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.clip
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kel5.magangyuk.MagangYukApp
import com.kel5.magangyuk.ui.common.AppButton
import com.kel5.magangyuk.ui.common.AppTextField
import com.kel5.magangyuk.ui.theme.ActionRed
import com.kel5.magangyuk.ui.theme.GrayCream
import com.kel5.magangyuk.ui.theme.Navy
import com.kel5.magangyuk.ui.theme.StatusGrayText
import com.kel5.magangyuk.ui.theme.White
import java.util.Locale

// Popup form nilai mitra (bottom sheet). Dibuka dari tombol "Beri Nilai" di Detail Magang.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormNilaiMitraSheet(
    magangId: Long,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as MagangYukApp
    // key: tiap magangId punya ViewModel sendiri
    val viewModel: NilaiMitraViewModel = viewModel(
        key = "nilai_mitra_$magangId",
        factory = NilaiMitraViewModelFactory(app, magangId)
    )
    val state by viewModel.uiState.collectAsState()
    // skipPartiallyExpanded: sheet langsung terbuka penuh, tidak setengah-setengah
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()   // isi naik saat keyboard muncul
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Judul + tombol tutup
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Penilaian Akhir - ${state.namaMahasiswa}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Navy,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "NIM ${state.nim} · ${state.posisi}",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusGrayText
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(GrayCream)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Tutup",
                        tint = Navy,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Empat aspek, dua kolom per baris
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                KolomNilai(
                    label = "Kedisiplinan",
                    keterangan = "Kehadiran & ketepatan waktu",
                    value = state.kedisiplinan,
                    salah = AspekNilai.KEDISIPLINAN in state.errorAspek,
                    onChange = { viewModel.ubahNilai(AspekNilai.KEDISIPLINAN, it) },
                    modifier = Modifier.weight(1f)
                )
                KolomNilai(
                    label = "Kerja Sama",
                    keterangan = "Komunikasi & kolaborasi",
                    value = state.kerjaSama,
                    salah = AspekNilai.KERJA_SAMA in state.errorAspek,
                    onChange = { viewModel.ubahNilai(AspekNilai.KERJA_SAMA, it) },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                KolomNilai(
                    label = "Keterampilan",
                    keterangan = "Penguasaan tugas & skill",
                    value = state.keterampilan,
                    salah = AspekNilai.KETERAMPILAN in state.errorAspek,
                    onChange = { viewModel.ubahNilai(AspekNilai.KETERAMPILAN, it) },
                    modifier = Modifier.weight(1f)
                )
                KolomNilai(
                    label = "Hasil Kerja",
                    keterangan = "Kualitas & ketepatan target",
                    value = state.hasilKerja,
                    salah = AspekNilai.HASIL_KERJA in state.errorAspek,
                    onChange = { viewModel.ubahNilai(AspekNilai.HASIL_KERJA, it) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Kotak rata-rata, berubah otomatis saat mengetik
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GrayCream, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.BarChart,
                    contentDescription = null,
                    tint = Navy,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Nilai Mitra (rata-rata)",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Navy,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = state.rataRata?.let { String.format(Locale.US, "%.2f / 100", it) } ?: "- / 100",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = Navy
                )
            }

            AppTextField(
                value = state.catatan,
                onValueChange = viewModel::ubahCatatan,
                label = "Catatan Evaluasi *",
                placeholder = "Tulis evaluasi singkat untuk mahasiswa",
                error = if (state.errorCatatan) "Wajib diisi" else null,
                imeAction = ImeAction.Default,
                singleLine = false,
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Info,
                    contentDescription = null,
                    tint = StatusGrayText,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Dapat diedit sampai 7 hari setelah magang selesai.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusGrayText
                )
            }

            // Pesan dari Repository, misal "Penilaian sudah ditutup"
            state.pesanError?.let {
                Text(text = it, style = MaterialTheme.typography.bodySmall, color = ActionRed)
            }

            AppButton(
                text = "Kirim Penilaian",
                onClick = {
                    viewModel.kirim {
                        Toast.makeText(context, "Penilaian terkirim", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }
                },
                trailingIcon = Icons.AutoMirrored.Filled.Send,
                loading = state.menyimpan,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// Satu kolom: field angka + keterangan kecil di bawahnya
@Composable
private fun KolomNilai(
    label: String,
    keterangan: String,
    value: String,
    salah: Boolean,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AppTextField(
            value = value,
            onValueChange = onChange,
            label = label,
            error = if (salah) "Isi angka 0-100" else null,
            keyboardType = KeyboardType.Number
        )
        Text(
            text = keterangan,
            style = MaterialTheme.typography.bodySmall,
            color = StatusGrayText
        )
    }
}