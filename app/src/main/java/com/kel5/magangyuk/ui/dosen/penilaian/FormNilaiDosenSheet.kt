package com.kel5.magangyuk.ui.dosen.penilaian

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kel5.magangyuk.ui.common.AppButton
import com.kel5.magangyuk.ui.common.AppTextField
import com.kel5.magangyuk.ui.common.ConfirmDialog
import com.kel5.magangyuk.ui.theme.ActionRed
import com.kel5.magangyuk.ui.theme.GrayCream
import com.kel5.magangyuk.ui.theme.Navy
import com.kel5.magangyuk.ui.theme.StatusGrayText
import com.kel5.magangyuk.ui.theme.White

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormNilaiDosenSheet(
    state: DetailPenilaianUiState,
    onNilaiChange: (String) -> Unit,
    onFeedbackChange: (String) -> Unit,
    onKirim: () -> Unit,
    onKonfirmasiBatal: () -> Unit,
    onKonfirmasiKirim: () -> Unit,
    onDismiss: () -> Unit
) {
    val form = state.form
    // skipPartiallyExpanded: sheet langsung terbuka penuh
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // kirim nilai pakai popup konfirmasi
    if (form.konfirmasi) {
        ConfirmDialog(
            title = "Kirim nilai akademik?",
            message = "Yakin kirim nilai untuk ${state.nama}? Nilai masih bisa diedit sampai ${state.batasNilai}.",
            onConfirm = onKonfirmasiKirim,
            onDismiss = onKonfirmasiBatal
        )
    }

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
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Nilai Akademik - ${state.nama}",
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
                    Icon(Icons.Default.Close, contentDescription = "Tutup", tint = Navy, modifier = Modifier.size(18.dp))
                }
            }

            AppTextField(
                value = form.nilai,
                onValueChange = onNilaiChange,
                label = "Nilai Akademik (0-100) *",
                error = if (form.errorNilai) "Isi angka 0-100" else null,
                keyboardType = KeyboardType.Number,
                modifier = Modifier.fillMaxWidth()
            )

            AppTextField(
                value = form.feedback,
                onValueChange = onFeedbackChange,
                label = "Feedback *",
                placeholder = "Tulis feedback singkat untuk mahasiswa",
                error = if (form.errorFeedback) "Wajib diisi" else null,
                imeAction = ImeAction.Default,
                singleLine = false,
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Info, contentDescription = null, tint = StatusGrayText, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Dapat diedit sampai ${state.batasNilai}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusGrayText
                )
            }

            // Pesan dari Repository, misal "Penilaian sudah ditutup"
            form.pesanError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = ActionRed)
            }

            AppButton(
                text = "Kirim Penilaian",
                onClick = onKirim,
                trailingIcon = Icons.AutoMirrored.Filled.Send,
                loading = form.menyimpan,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}