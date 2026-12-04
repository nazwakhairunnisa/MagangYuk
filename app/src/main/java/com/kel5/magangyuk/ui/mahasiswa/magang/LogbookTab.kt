package com.kel5.magangyuk.ui.mahasiswa.magang

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kel5.magangyuk.ui.common.AppButton
import com.kel5.magangyuk.ui.common.AppButtonStyle
import com.kel5.magangyuk.ui.common.AppTextField
import com.kel5.magangyuk.ui.common.ConfirmDialog
import com.kel5.magangyuk.ui.common.InfoTag
import com.kel5.magangyuk.ui.common.TagTone
import com.kel5.magangyuk.ui.theme.*
import com.kel5.magangyuk.util.TanggalFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

// Bungkusan semua aksi dari ViewModel. Dibuat lewat LogbookViewModel.actions() di bawah.
class LogbookActions(
    val onTambahClick: () -> Unit,
    val onFormTutup: () -> Unit,
    val onTanggalChange: (LocalDate) -> Unit,
    val onDeskripsiChange: (String) -> Unit,
    val onJamMasukChange: (String) -> Unit,
    val onJamKeluarChange: (String) -> Unit,
    val onSimpanClick: () -> Unit,
    val onSimpanKonfirmasi: () -> Unit,
    val onKonfirmasiBatal: () -> Unit
)

fun LogbookViewModel.actions() = LogbookActions(
    onTambahClick = ::onTambahClick,
    onFormTutup = ::onFormTutup,
    onTanggalChange = ::onTanggalChange,
    onDeskripsiChange = ::onDeskripsiChange,
    onJamMasukChange = ::onJamMasukChange,
    onJamKeluarChange = ::onJamKeluarChange,
    onSimpanClick = ::onSimpanClick,
    onSimpanKonfirmasi = ::onSimpanKonfirmasi,
    onKonfirmasiBatal = ::onKonfirmasiBatal
)

// ====================== DAFTAR ======================

// Extension pada LazyListScope: item-item ini langsung masuk ke LazyColumn milik MagangScreen,
// jadi seluruh halaman tetap satu daftar yang bisa di-scroll.
fun LazyListScope.logbookItems(state: LogbookUiState) {
    item {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Riwayat Catatan Harian",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Navy,
                modifier = Modifier.weight(1f)
            )
            InfoTag(text = "${state.entri.size} Entri Tersimpan")
        }
    }

    if (state.entri.isEmpty()) {
        if (!state.memuat) {
            item {
                Text(
                    text = if (state.bisaUbah) "Belum ada catatan harian. Ketuk Tambah Logbook untuk mulai."
                    else "Belum ada catatan harian.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StatusGrayText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                )
            }
        }
    } else {
        // key = id: Compose bisa membedakan item saat daftar berubah
        items(state.entri, key = { it.id }) { KartuLogbook(it) }
    }
}

// Card tidak bisa diketuk: logbook final setelah disimpan
@Composable
private fun KartuLogbook(item: LogbookUi) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = null,
                    tint = Navy,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = item.tanggalText,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Navy,
                    modifier = Modifier.weight(1f)
                )
                InfoTag(text = item.jamText, tone = TagTone.PURPLE)
            }
            Text(
                text = item.deskripsi,
                style = MaterialTheme.typography.bodyMedium,
                color = StatusGrayText,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

// ====================== FORM (BOTTOM SHEET) ======================

private enum class PickerJam { MASUK, KELUAR }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogbookFormSheet(
    form: LogbookFormState,
    mulai: LocalDate?,
    selesai: LocalDate?,
    actions: LogbookActions
) {
    // State kecil yang cuma urusan tampilan, jadi cukup di sini (bukan di ViewModel)
    var tampilkanTanggal by remember { mutableStateOf(false) }
    var pickerJam by remember { mutableStateOf<PickerJam?>(null) }

    ModalBottomSheet(
        onDismissRequest = { if (!form.menyimpan) actions.onFormTutup() },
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
                text = "Tambah Logbook",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = Navy
            )

            // Field tanggal: AppTextField belum punya mode "klik saja", jadi kita tutup
            // dengan Box transparan yang menangkap klik. Efeknya keyboard tidak muncul.
            Box {
                AppTextField(
                    value = TanggalFormat.panjang(form.tanggal),
                    onValueChange = {},
                    label = "Tanggal",
                    error = form.errTanggal
                )
                Box(Modifier.matchParentSize().clickable { tampilkanTanggal = true })
            }

            AppTextField(
                value = form.deskripsi,
                onValueChange = actions.onDeskripsiChange,
                label = "Deskripsi Kegiatan",
                placeholder = "Tulis kegiatan yang kamu kerjakan hari ini",
                error = form.errDeskripsi,
                singleLine = false,
                minLines = 3
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f)) {
                    AppTextField(
                        value = form.jamMasuk.replace(':', '.'),
                        onValueChange = {},
                        label = "Jam Masuk",
                        placeholder = "Pilih jam",
                        error = form.errJamMasuk
                    )
                    Box(Modifier.matchParentSize().clickable { pickerJam = PickerJam.MASUK })
                }
                Box(Modifier.weight(1f)) {
                    AppTextField(
                        value = form.jamKeluar.replace(':', '.'),
                        onValueChange = {},
                        label = "Jam Keluar",
                        placeholder = "Pilih jam",
                        error = form.errJamKeluar
                    )
                    Box(Modifier.matchParentSize().clickable { pickerJam = PickerJam.KELUAR })
                }
            }

            AppButton(
                text = "Simpan",
                onClick = actions.onSimpanClick,
                loading = form.menyimpan,
                modifier = Modifier.fillMaxWidth()
            )
            AppButton(
                text = "Batal",
                onClick = actions.onFormTutup,
                style = AppButtonStyle.NEUTRAL_OUTLINE,
                enabled = !form.menyimpan,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (tampilkanTanggal) {
        PilihTanggalDialog(
            awal = form.tanggal,
            mulai = mulai,
            selesai = selesai,
            onPilih = actions.onTanggalChange,
            onTutup = { tampilkanTanggal = false }
        )
    }

    pickerJam?.let { jenis ->
        PilihJamDialog(
            awal = if (jenis == PickerJam.MASUK) form.jamMasuk else form.jamKeluar,
            jamDefault = if (jenis == PickerJam.MASUK) 8 else 17,   // sesuai contoh Figma 08.00 - 17.00
            onPilih = {
                if (jenis == PickerJam.MASUK) actions.onJamMasukChange(it)
                else actions.onJamKeluarChange(it)
            },
            onTutup = { pickerJam = null }
        )
    }

    if (form.konfirmasiSimpan) {
        ConfirmDialog(
            title = "Simpan logbook?",
            message = "Yakin simpan? Logbook tidak bisa diubah atau dihapus setelah disimpan.",
            onConfirm = actions.onSimpanKonfirmasi,
            onDismiss = actions.onKonfirmasiBatal,
            confirmText = "Simpan"
        )
    }
}

// ---------- Dialog pilih tanggal ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PilihTanggalDialog(
    awal: LocalDate,
    mulai: LocalDate?,
    selesai: LocalDate?,
    onPilih: (LocalDate) -> Unit,
    onTutup: () -> Unit
) {
    val hariIni = LocalDate.now()
    // Batas atas = yang lebih awal antara akhir periode dan hari ini (tidak boleh masa depan)
    val batasAtas = if (selesai != null && selesai.isBefore(hariIni)) selesai else hariIni

    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = awal.keMillis(),
        selectableDates = object : SelectableDates {
            // Tanggal yang tidak lolos dibuat abu-abu dan tidak bisa dipilih
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val tgl = utcTimeMillis.keTanggal()
                return (mulai == null || !tgl.isBefore(mulai)) && !tgl.isAfter(batasAtas)
            }
        }
    )

    DatePickerDialog(
        onDismissRequest = onTutup,
        confirmButton = {
            TextButton(onClick = {
                pickerState.selectedDateMillis?.let { onPilih(it.keTanggal()) }
                onTutup()
            }) { Text("Pilih", color = Navy) }
        },
        dismissButton = { TextButton(onClick = onTutup) { Text("Batal", color = StatusGrayText) } }
    ) {
        DatePicker(state = pickerState)
    }
}

// DatePicker bekerja dengan milidetik di zona UTC. Kedua fungsi ini menerjemahkannya.
private fun Long.keTanggal(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

private fun LocalDate.keMillis(): Long =
    atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

// ---------- Dialog pilih jam ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PilihJamDialog(
    awal: String,          // "HH:mm" atau kosong
    jamDefault: Int,
    onPilih: (String) -> Unit,
    onTutup: () -> Unit
) {
    val jamAwal = try { LocalTime.parse(awal) } catch (e: Exception) { LocalTime.of(jamDefault, 0) }
    val pickerState = rememberTimePickerState(
        initialHour = jamAwal.hour,
        initialMinute = jamAwal.minute,
        is24Hour = false
    )

    AlertDialog(
        onDismissRequest = onTutup,
        containerColor = White,
        title = { Text("Pilih jam", style = MaterialTheme.typography.titleLarge, color = Navy) },
        text = { TimePicker(state = pickerState) },
        confirmButton = {
            Button(
                onClick = {
                    onPilih("%02d:%02d".format(pickerState.hour, pickerState.minute))   // "08:00"
                    onTutup()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Navy, contentColor = CreamYellow)
            ) { Text("Pilih") }
        },
        dismissButton = { TextButton(onClick = onTutup) { Text("Batal", color = StatusGrayText) } }
    )
}