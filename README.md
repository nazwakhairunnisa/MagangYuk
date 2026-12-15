# 🎓 MagangYuk - Platform Manajemen Program Magang Komprehensif

<p align="center">
  <b>Aplikasi Android Multi-Role untuk Pengelolaan Siklus Magang Mahasiswa dari Pencarian, Pendaftaran, Logbook, Presensi, hingga Penilaian Akhir.</b>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Kotlin-100%25-purple?style=flat-square&logo=kotlin" alt="Kotlin">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%25203-blue?style=flat-square&logo=jetpackcompose" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/Architecture-MVVM%20%2B%20Repository-orange?style=flat-square" alt="MVVM">
  <img src="https://img.shields.io/badge/Database-Room%20DB-green?style=flat-square&logo=sqlite" alt="Room">
  <img src="https://img.shields.io/badge/Platform-Android-brightgreen?style=flat-square&logo=android" alt="Android">
</p>

---

## 📖 Tentang Aplikasi

**MagangYuk** adalah solusi aplikasi mobile berbasis Android yang dirancang khusus untuk menjembatani institusi pendidikan (kampus), mahasiswa, dan perusahaan (mitra industri) dalam mengelola program magang secara terintegrasi. Aplikasi ini mendukung **multi-role** (Mahasiswa, Perusahaan/Mitra, dan Kampus/Dosen Pembimbing) dalam satu ekosistem aplikasi yang mulus.

---

## 👥 Role & Fitur Utama

### 1. 🧑‍🎓 Mahasiswa
* **Pencarian & Filter Lowongan:** Mencari lowongan magang berdasarkan kategori, lokasi, jenis pekerjaan, stipend/gaji, serta fitur *bookmark* lowongan favorit.
* **Pendaftaran Lowongan:** Mengisi formulir lamaran magang, melampirkan dokumen/CV, dan melacak status lamaran secara real-time.
* **Tawaran Magang:** Menerima atau menolak tawaran magang langsung dari perusahaan mitra.
* **Manajemen Magang Aktif (`Magang Saya`):**
  * **Presensi Kehadiran:** Melakukan absensi harian dengan dukungan lokasi GPS (*Play Services Location*).
  * **Logbook Harian:** Mencatat aktivitas dan progres harian selama magang.
  * **Pengunggahan Laporan:** Mengirim laporan mingguan/bulanan/akhir kepada pembimbing.
  * **Penilaian & Feedback:** Melihat nilai dan ulasan dari Pembimbing Lapangan (Mitra) maupun Dosen Pembimbing.

### 2. 🏢 Perusahaan / Mitra (Pembimbing Lapangan)
* **Manajemen Lowongan:** Membuat, memperbarui, mempublikasikan, atau menutup lowongan magang perusahaan.
* **Seleksi Pelamar:** Meninjau profil mahasiswa pelamar, melihat CV/dokumen, serta memberikan keputusan (Terima, Tolak, atau Kirim Tawaran).
* **Pemantauan Aktivitas Magang:**
  * Memeriksa logbook dan presensi kehadiran mahasiswa bimbingan di perusahaan.
  * Meninjau dan memberikan review/persetujuan pada laporan magang mahasiswa.
* **Penilaian Magang:** Memberikan penilaian komprehensif (aspek kinerja, kedisiplinan, kompetensi) kepada mahasiswa magang.

### 3. 👨‍🏫 Kampus / Dosen Pembimbing
* **Dashboard Monitoring:** Memantau daftar mahasiswa bimbingan yang sedang melaksanakan magang di berbagai mitra.
* **Pemantauan Progres Bimbingan:** Meninjau logbook kegiatan dan laporan akademik mahasiswa bimbingan.
* **Penilaian & Feedback Akademik:** Memberikan penilaian akhir dan catatan bimbingan dari sudut pandang institusi pendidikan.

---

## 🛠️ Tech Stack & Arsitektur

* **Bahasa Pemrograman:** [Kotlin](https://kotlinlang.org/)
* **Antarmuka Pengguna (UI):** [Jetpack Compose](https://developer.android.com/jetpack/compose) dengan **Material 3 (M3)** & Material Icons Extended.
* **Arsitektur Aplikasi:** **MVVM (Model-View-ViewModel)** dengan Repository Pattern untuk pemisahan concern yang bersih.
* **Penyimpanan Lokal:** 
  * **Room Database** (Entities, DAOs, Relational Queries, dan `DatabaseSeeder` untuk inisialisasi data dummy otomatis).
  * **DataStore Preferences** untuk manajemen sesi login & preferensi pengguna.
* **Navigasi & Asinkronus:** 
  * **Navigation Compose** untuk navigasi antar layar berbasis tipe yang aman.
  * **Kotlin Coroutines & Flow** untuk operasi asinkronus reaktif.
* **Layanan Pendukung:** **Google Play Services Location** untuk fitur presensi berbasis lokasi.

---

## 📁 Struktur Proyek

```text
com.kel5.magangyuk/
│
├── data/
│   ├── local/            # Room Database (AppDatabase, DAOs, Entities, DatabaseSeeder)
│   ├── repository/       # Repositories (Auth, Lamaran, Lowongan, Laporan, Magang, Presensi, etc.)
│   └── session/          # SessionManager (DataStore-based user session handling)
│
├── notification/         # NotificationHelper & Push/In-app notification utilities
│
├── ui/
│   ├── auth/             # LoginScreen, SplashScreen & ViewModels
│   ├── common/           # Komponen UI reusable (AppButton, AppTextField, BottomNavBar, Chips, Dialogs)
│   ├── mahasiswa/        # Fitur Mahasiswa (Beranda, Lowongan, Lamaran, Magang/Logbook/Laporan/Penilaian, Presensi)
│   ├── mitra/            # Fitur Perusahaan/Mitra (Beranda, Lowongan, Pelamar, Magang/Presensi/Logbook/Laporan/Nilai)
│   └── dosen/            # Fitur Kampus/Dosen (Beranda, Bimbingan, Penilaian, DetailPenilaian)
│
├── MagangYukApp.kt       # Application class
└── MainActivity.kt       # Single Activity hosting Navigation Compose
```

---

## 🚀 Memulai (Getting Started)

### Prasyarat
* **Android Studio** (Koala, Jellyfish, Ladybug, atau versi terbaru).
* **JDK 11** atau lebih baru.
* **Android SDK** (Compile SDK & Target SDK 37, Min SDK 26).

### Cara Menjalankan Project
1. **Clone Repository** atau ekstrak project ke direktori lokal Anda.
2. Buka **Android Studio**, pilih *Open an Existing Project*, dan arahkan ke folder `D:/MagangYuk`.
3. Tunggu proses **Gradle Sync** selesai mengunduh dependensi.
4. Hubungkan perangkat Android fisik (dengan USB Debugging aktif) atau jalankan **Android Emulator** (API level 26+).
5. Klik tombol **Run (`▶`)** di Android Studio untuk membangun dan menginstal aplikasi ke perangkat.

---

## 💡 Akun Demo & Database Seeder
Aplikasi ini dilengkapi dengan **DatabaseSeeder** yang otomatis mengisi data awal (*mock data*) pada Room Database saat pertama kali aplikasi dijalankan, sehingga Anda dapat langsung menguji fungsionalitas untuk setiap role (Mahasiswa, Mitra/Perusahaan, dan Dosen Pembimbing) tanpa perlu registrasi manual.

---

## 👥 Tim Pengembang
* **Kelompok 5 - MagangYuk Team**
* Dikembangkan dengan ❤️ menggunakan Kotlin & Jetpack Compose di Android Studio.
