package com.kel5.magangyuk

import android.app.Application
import android.util.Log
import com.kel5.magangyuk.data.local.AppDatabase
import com.kel5.magangyuk.data.local.DatabaseSeeder
import com.kel5.magangyuk.data.repository.AuthRepository
import com.kel5.magangyuk.data.repository.BerandaRepository
import com.kel5.magangyuk.data.repository.BimbinganRepository
import com.kel5.magangyuk.data.repository.DetailPenilaianDosenRepository
import com.kel5.magangyuk.data.repository.LamaranRepository
import com.kel5.magangyuk.data.repository.LaporanRepository
import com.kel5.magangyuk.data.repository.LogbookRepository
import com.kel5.magangyuk.data.repository.NotifikasiRepository
import com.kel5.magangyuk.data.session.SessionManager
import com.kel5.magangyuk.notification.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import com.kel5.magangyuk.data.repository.LowonganRepository
import com.kel5.magangyuk.data.repository.LowonganMahasiswaRepository
import com.kel5.magangyuk.data.repository.MagangRepository
import com.kel5.magangyuk.data.repository.PresensiRepository
import com.kel5.magangyuk.data.repository.ProfilRepository
import com.kel5.magangyuk.data.repository.TawaranRepository
import com.kel5.magangyuk.util.FileStorage
import com.kel5.magangyuk.util.LocationProvider
import com.kel5.magangyuk.data.repository.PelamarRepository
import com.kel5.magangyuk.data.repository.MagangDetailRepository
import com.kel5.magangyuk.data.repository.PenilaianDosenRepository
import com.kel5.magangyuk.data.repository.PenilaianRepository
import com.kel5.magangyuk.data.repository.BerandaMitraRepository

// Dijalankan Android satu kali setiap app dimulai, sebelum layar pertama muncul
class MagangYukApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val sessionManager: SessionManager by lazy { SessionManager(this) }

    // Satu AuthRepository untuk seluruh app (dipakai Splash dan Login)
    val authRepository: AuthRepository by lazy {
        AuthRepository(database.userDao(), sessionManager)
    }

    // Pintu tunggal untuk membuat notifikasi, dibuat sekali untuk seluruh app
    val notifikasiRepository: NotifikasiRepository by lazy {
        NotifikasiRepository(this, database.notifikasiDao())
    }

    // Dipakai layar Profil (satu repository untuk ketiga role)
    val profilRepository: ProfilRepository by lazy {
        ProfilRepository(
            database.mahasiswaDao(),
            database.mitraDao(),
            database.dosenDao()
        )
    }

    val lowonganRepository: LowonganRepository by lazy {
        LowonganRepository(database.lowonganDao())
    }

    val lowonganMahasiswaRepository: LowonganMahasiswaRepository by lazy {
        LowonganMahasiswaRepository(
            database.lowonganDao(),
            database.bookmarkDao(),
            database.lamaranDao(),
            database.magangDao(),
            lowonganRepository
        )
    }

    val berandaRepository: BerandaRepository by lazy {
        BerandaRepository(
            database.mahasiswaDao(),
            lowonganMahasiswaRepository,
            lamaranRepository,
            magangRepository
        )
    }

    val fileStorage: FileStorage by lazy { FileStorage(this) }

    val lamaranRepository: LamaranRepository by lazy {
        LamaranRepository(database, lowonganRepository, notifikasiRepository, fileStorage)
    }

    val magangRepository: MagangRepository by lazy {
        MagangRepository(database.magangDao(), database.presensiDao())
    }

    val presensiRepository: PresensiRepository by lazy {
        PresensiRepository(database.presensiDao(), database.magangDao())
    }

    val logbookRepository: LogbookRepository by lazy {
        LogbookRepository(database.logbookDao())
    }

    val locationProvider: LocationProvider by lazy { LocationProvider(this) }

    val laporanRepository: LaporanRepository by lazy {
        LaporanRepository(database, notifikasiRepository, fileStorage)
    }

    val penilaianRepository: PenilaianRepository by lazy {
        PenilaianRepository(database.penilaianDao(), database.magangDao(), notifikasiRepository)
    }

    // Isi detail satu magang (presensi, logbook, laporan) untuk sisi mitra
    val magangDetailRepository: MagangDetailRepository by lazy {
        MagangDetailRepository(database, notifikasiRepository)
    }

    // Menu Bimbingan dosen (read-only)
    val bimbinganRepository: BimbinganRepository by lazy {
        BimbinganRepository(database.dosenDao())
    }

    val penilaianDosenRepository: PenilaianDosenRepository by lazy {
        PenilaianDosenRepository(database, notifikasiRepository)
    }

    // Detail Penilaian dosen: review laporan + nilai akademik
    val detailPenilaianDosenRepository: DetailPenilaianDosenRepository by lazy {
        DetailPenilaianDosenRepository(database, notifikasiRepository)
    }

    // Splash menunggu tiket ini selesai (join) sebelum mengecek sesi,
    // supaya login pertama tidak gagal karena data belum terisi.
    lateinit var seedJob: Job
        private set

    override fun onCreate() {
        super.onCreate()

        // Buat channel notifikasi (satu channel: magangyuk_default)
        NotificationHelper.createChannel(this)

        // Isi data awal di thread IO. seedIfEmpty melewati proses kalau akun sudah ada.
        seedJob = CoroutineScope(Dispatchers.IO).launch {
            DatabaseSeeder.seedIfEmpty(database)
            // Cek tawaran kedaluwarsa saat app dibuka (spesifikasi: dicek saat data dimuat,
            // tanpa background job). Harus setelah seed supaya tabelnya sudah terisi.
            tawaranRepository.periksaKedaluwarsa()
            // Notifikasi dosen: magang selesai tapi belum dinilai (tanpa dobel)
            penilaianDosenRepository.periksaMagangSelesai()
        }
    }

    // Terima/tolak tawaran + cek kedaluwarsa
    val tawaranRepository: TawaranRepository by lazy {
        TawaranRepository(database, notifikasiRepository)
    }

    // Daftar pelamar + Terima/Tolak (sisi mitra)
    val pelamarRepository: PelamarRepository by lazy {
        PelamarRepository(database, notifikasiRepository)
    }

    // BARU: data untuk layar Beranda Mitra (3 angka + 2 daftar singkat)
    val berandaMitraRepository: BerandaMitraRepository by lazy {
        BerandaMitraRepository(
            database.lowonganDao(),
            database.lamaranDao(),
            database.magangDao(),
            database.mitraDao(),   // untuk nama perusahaan
            lowonganRepository
        )
    }

}