package com.kel5.magangyuk.ui.mahasiswa.beranda

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kel5.magangyuk.data.local.dao.LowonganUntukMahasiswa
import com.kel5.magangyuk.data.local.entity.StatusLamaran
import com.kel5.magangyuk.data.repository.BerandaRepository
import com.kel5.magangyuk.util.StatusMagang
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// Batas konfirmasi tawaran: 3 hari
// SESUAIKAN: kalau TawaranRepository sudah punya konstanta ini, pakai itu supaya tidak ada dua sumber.
private const val BATAS_TAWARAN_MS = 3L * 24 * 60 * 60 * 1000

data class LamaranRingkas(
    val id: Long,
    val posisi: String,
    val namaPerusahaan: String,
    val status: StatusLamaran
)

// sealed interface = "hanya boleh salah satu dari bentuk ini".
// Cocok karena kartu status isinya Tawaran ATAU Magang.
sealed interface KartuStatus {
    data class Tawaran(
        val posisi: String,
        val namaPerusahaan: String,
        val batasKonfirmasi: LocalDate,
        val sisaHari: Int
    ) : KartuStatus

    data class Magang(
        val posisi: String,
        val namaPerusahaan: String,
        val status: StatusMagang
    ) : KartuStatus
}

data class BerandaUiState(
    val isLoading: Boolean = true,
    val namaDepan: String = "",
    val jumlahLowonganTerbuka: Int = 0,
    val jumlahLamaranAktif: Int = 0,
    val kartuStatus: KartuStatus? = null,   // null = bagian disembunyikan
    val lamaranTerbaru: List<LamaranRingkas> = emptyList(),
    val rekomendasi: List<LowonganUntukMahasiswa> = emptyList()
)

class BerandaViewModel(
    private val mahasiswaId: Long,
    private val repository: BerandaRepository
) : ViewModel() {

    // Profil dibaca sekali. flow { } = Flow dingin: baru jalan saat ada yang mengamati.
    private val profil = flow { emit(repository.getProfilSingkat(mahasiswaId)) }

    // combine: setiap salah satu dari 4 sumber berubah, blok di bawah dihitung ulang.
    // Jadi habis terima tawaran di menu Lamaran, Beranda ikut berubah tanpa dimuat manual.
    val uiState: StateFlow<BerandaUiState> = combine(
        repository.observeLowonganAktif(mahasiswaId),
        repository.observeLamaran(mahasiswaId),
        repository.observeMagang(mahasiswaId),
        profil
    ) { lowongan, lamaran, magang, profil ->
        val sekarang = System.currentTimeMillis()

        // Tawaran yang masih berlaku. Tawaran yang sudah lewat 3 hari disaring di sini,
        // karena pengecekan kedaluwarsa di database hanya jalan saat app dibuka.
        val tawaran = lamaran.filter {
            it.status == StatusLamaran.DITERIMA &&
                    it.tglDiterima != null &&
                    it.tglDiterima + BATAS_TAWARAN_MS > sekarang
        }

        val kartu: KartuStatus? = when {
            // Magang menang atas tawaran (seharusnya tidak pernah bersamaan, hanya pengaman)
            magang != null -> KartuStatus.Magang(
                posisi = magang.posisi,
                namaPerusahaan = magang.namaPerusahaan,
                status = StatusMagang.dari(
                    LocalDate.parse(magang.tglMulai),
                    LocalDate.parse(magang.tglSelesai),
                    LocalDate.now()
                )
            )
            else -> tawaran
                .minByOrNull { it.tglDiterima!! }   // paling dulu diterima = paling mendesak
                ?.let { t ->
                    val batas = t.tglDiterima!! + BATAS_TAWARAN_MS
                    val sisaMs = batas - sekarang
                    KartuStatus.Tawaran(
                        posisi = t.posisi,
                        namaPerusahaan = t.namaPerusahaan,
                        batasKonfirmasi = Instant.ofEpochMilli(batas)
                            .atZone(ZoneId.systemDefault()).toLocalDate(),
                        // pembulatan ke atas: sisa 1,2 hari ditampilkan "2 hari"
                        sisaHari = ((sisaMs + 86_399_999L) / 86_400_000L).toInt()
                    )
                }
        }

        // Rekomendasi: jurusan cocok prodi didahulukan, sisanya mengisi sampai 5 (ASUMSI, tunggu konfirmasi)
        val prodi = profil?.prodi
        val (cocok, lain) = lowongan.partition {
            prodi != null && it.lowongan.jurusan.equals(prodi, ignoreCase = true)
        }

        BerandaUiState(
            isLoading = false,
            namaDepan = profil?.nama?.trim()?.substringBefore(" ").orEmpty(),
            jumlahLowonganTerbuka = lowongan.size,
            // Sama dengan aturan countAktif di DAO: MENUNGGU + DITERIMA yang belum dikonfirmasi
            jumlahLamaranAktif = lamaran.count { it.status == StatusLamaran.MENUNGGU } + tawaran.size,
            kartuStatus = kartu,
            // observeLamaranSaya sudah urut terbaru dulu (ORDER BY tglKirim DESC)
            lamaranTerbaru = lamaran.take(3).map {
                LamaranRingkas(it.id, it.posisi, it.namaPerusahaan, it.status)
            },
            rekomendasi = (cocok + lain).take(5)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BerandaUiState()
    )

    fun toggleBookmark(lowonganId: Long, simpan: Boolean) {
        viewModelScope.launch { repository.setBookmark(mahasiswaId, lowonganId, simpan) }
    }

    companion object {
        fun factory(mahasiswaId: Long, repository: BerandaRepository) = viewModelFactory {
            initializer { BerandaViewModel(mahasiswaId, repository) }
        }
    }
}