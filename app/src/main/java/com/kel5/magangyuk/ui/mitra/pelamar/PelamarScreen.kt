package com.kel5.magangyuk.ui.mitra.pelamar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kel5.magangyuk.MagangYukApp
import androidx.compose.foundation.layout.width
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

private val Navy = Color(0xFF1E2837)
private val KremMuda = Color(0xFFF6F3EC)
private val AbuTeks = Color(0xFF5F6368)

@Composable
fun PelamarScreen(
    onDetail: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val app = LocalContext.current.applicationContext as MagangYukApp
    val vm: PelamarViewModel = viewModel(factory = PelamarViewModelFactory(app))
    val state by vm.state.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(KremMuda)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Text("Daftar Pelamar", color = Navy, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))

        FilterLowongan(
            opsi = state.opsiLowongan,
            terpilihId = state.filterLowonganId,
            onPilih = vm::pilihFilter
        )

        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KartuAngka("Masuk", state.masuk, Navy, Modifier.weight(1f))
            KartuAngka("Menunggu", state.menunggu, Color(0xFF8A6D00), Modifier.weight(1f))
            KartuAngka("Diputuskan", state.diputuskan, Color(0xFF1E7A3C), Modifier.weight(1f))
        }

        Spacer(Modifier.height(12.dp))

        if (!state.loading && state.pelamar.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Belum ada pelamar", color = AbuTeks, fontSize = 14.sp)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(state.pelamar, key = { it.lamaranId }) { item ->
                    PelamarCard(item = item, onDetail = { onDetail(item.lamaranId) })
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun FilterLowongan(
    opsi: List<OpsiLowongan>,
    terpilihId: Long?,
    onPilih: (Long?) -> Unit
) {
    var terbuka by remember { mutableStateOf(false) }
    // Menyimpan lebar Row (dalam dp) supaya menu bisa selebar field
    var lebarField by remember { mutableStateOf(Dp.Unspecified) }
    val density = LocalDensity.current
    val teks = opsi.firstOrNull { it.id == terpilihId }?.posisi ?: "Semua Lowongan"

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // onSizeChanged memberi ukuran dalam pixel, kita ubah ke dp
                .onSizeChanged { lebarField = with(density) { it.width.toDp() } }
                .clip(RoundedCornerShape(50))
                .background(Color.White)
                .clickable { terbuka = true }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(teks, color = Navy, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = AbuTeks)
        }
        DropdownMenu(
            expanded = terbuka,
            onDismissRequest = { terbuka = false },
            shape = RoundedCornerShape(12.dp),
            containerColor = Color.White,
            modifier = if (lebarField != Dp.Unspecified) Modifier.width(lebarField * 0.60f) else Modifier
        ) {
            DropdownMenuItem(
                text = { Text("Semua Lowongan") },
                onClick = { onPilih(null); terbuka = false }
            )
            opsi.forEach { o ->
                DropdownMenuItem(
                    text = { Text(o.posisi) },
                    onClick = { onPilih(o.id); terbuka = false }
                )
            }
        }
    }
}

@Composable
private fun KartuAngka(label: String, angka: Int, warna: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = AbuTeks, fontSize = 12.sp)
        Text(angka.toString(), color = warna, fontSize = 24.sp, fontWeight = FontWeight.Bold)
    }
}