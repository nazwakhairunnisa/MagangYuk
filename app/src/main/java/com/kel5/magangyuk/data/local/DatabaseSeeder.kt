package com.kel5.magangyuk.data.local

import android.util.Log
import androidx.room.withTransaction
import com.kel5.magangyuk.data.local.entity.BookmarkEntity
import com.kel5.magangyuk.data.local.entity.DosenEntity
import com.kel5.magangyuk.data.local.entity.JenisLowongan
import com.kel5.magangyuk.data.local.entity.LamaranEntity
import com.kel5.magangyuk.data.local.entity.LaporanEntity
import com.kel5.magangyuk.data.local.entity.LogbookEntity
import com.kel5.magangyuk.data.local.entity.LowonganEntity
import com.kel5.magangyuk.data.local.entity.MagangEntity
import com.kel5.magangyuk.data.local.entity.MahasiswaEntity
import com.kel5.magangyuk.data.local.entity.MitraEntity
import com.kel5.magangyuk.data.local.entity.ModeKerja
import com.kel5.magangyuk.data.local.entity.NotifikasiEntity
import com.kel5.magangyuk.data.local.entity.PenilaianDosenEntity
import com.kel5.magangyuk.data.local.entity.PenilaianMitraEntity
import com.kel5.magangyuk.data.local.entity.PresensiEntity
import com.kel5.magangyuk.data.local.entity.Role
import com.kel5.magangyuk.data.local.entity.StatusLamaran
import com.kel5.magangyuk.data.local.entity.StatusReview
import com.kel5.magangyuk.data.local.entity.TipeNotifikasi
import com.kel5.magangyuk.data.local.entity.UserEntity
import com.kel5.magangyuk.util.PasswordHasher
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException

// ---------------------------------------------------------------------------
// Holder id hasil seed. Dipakai supaya data yang saling berhubungan
// (misalnya notifikasi -> lamaran) bisa menunjuk id yang benar.
// ---------------------------------------------------------------------------
private data class IdAkun(
    val mhs1: Long, val mhs2: Long, val mhs3: Long,
    val mitra1: Long, val mitra2: Long,
    val dosen: Long
)

private data class IdLamaran(
    val budiAndroid: Long, val budiBackend: Long, val budiUiux: Long,
    val sariBackend: Long, val sariUiux: Long
)

private data class IdMagang(val magangId: Long, val mahasiswaId: Long)

private data class IdBimbingan(
    val aulia: IdMagang, val rizky: IdMagang, val maya: IdMagang, val tono: IdMagang
)

private data class Mhs(val id: Long, val telepon: String)

private data class IdDemo(
    val mitra3: Long,
    val nadia: Long, val rafi: Long,
    val lowonganDevops: Long, val lowonganDataAnalyst: Long,
    val intanAndroid: Long, val fikriNetwork: Long, val rafiNetwork: Long,
    val lestariVideo: Long, val dinaBi: Long, val yogaDataAnalyst: Long
)

/*
 * AKUN DEMO (semua password: password123)
 *
 * Mahasiswa (login pakai NIM)
 *   221402001 Budi    : ada tawaran (sisa 2 hari) + 1 menunggu. Demo terima/tolak tawaran
 *   221402002 Sari    : lamaran Dibatalkan / Kedaluwarsa / Menunggu. Demo filter menu Lamaran
 *   231402003 Alam    : magang Aktif Berjalan, nilai mitra + dosen lengkap (nilai akhir 87,65)
 *   231402050 Nadia   : bersih, belum ada lamaran. AKUN UNTUK DEMO LIVE (lamar -> mitra terima)
 *   221401020 Dina    : 3 lamaran aktif -> tombol "Batas 3 lamaran aktif tercapai"
 *   221402070 Rafi    : tawaran hampir habis (sisa 1 hari)
 *   231402045 Aulia   : magang berjalan, laporan sudah disetujui mitra, menunggu dosen
 *   231402101 Rizky   : magang selesai 3 hari lalu, laporan REVISI, nilai mitra sudah masuk
 *
 * Mitra (login pakai email perusahaan)
 *   hrd@teknusa.co.id       PT Teknologi Nusantara (banyak pelamar, ada lowongan kuota penuh)
 *   hrd@mediakreatif.co.id  CV Media Kreatif
 *   hrd@sinardata.co.id     PT Sinar Data Analitika
 *
 * Dosen (login pakai NIDN)
 *   0101018801 Dr. Rina Lestari, M.Kom.
 */
// Data masih dummy dan sewaktu-waktu ada data asli tinggal ubah saja
object DatabaseSeeder {
    // Password dummy untuk semua akun seed, hanya untuk demo/tugas
    private const val DEFAULT_PASSWORD = "password123"

    private const val LOKASI_TEKNUSA = "Medan, Sumatera Utara (PT Teknologi Nusantara)"
    private const val LOKASI_MEDIA = "Medan, Sumatera Utara (CV Media Kreatif)"

    private const val HARI = 24L * 60 * 60 * 1000

    // suspend = harus dipanggil dari coroutine (akses database tidak boleh di thread utama)
    suspend fun seedIfEmpty(db: AppDatabase) {
        val jumlah = db.userDao().count()
        if (jumlah > 0) return

        try {
            db.withTransaction {
                val akun = seedAkun(db)
                val lowonganIds = seedLowongan(db, akun.mitra1, akun.mitra2)
                val lamaran = seedLamaran(db, akun, lowonganIds)
                val magangAlam = seedMagang(db, akun)
                val bimbingan = seedBimbinganContoh(db, akun)
                val demo = seedDemoTambahan(db, akun, lowonganIds)
                seedBookmark(db, akun, lowonganIds, demo)
                seedNotifikasi(db, akun, lamaran, magangAlam, bimbingan, demo)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("DatabaseSeeder", "Seed gagal", e)
        }
    }

    private suspend fun seedAkun(db: AppDatabase): IdAkun {
        // 1. Dosen dulu, supaya id-nya bisa dipakai sebagai dosenId mahasiswa
        val dosenId = buatUser(db, Role.DOSEN, "0101018801")
        db.dosenDao().insert(
            DosenEntity(
                userId = dosenId,
                nama = "Dr. Rina Lestari, M.Kom.",
                nidn = "0101018801",
                jurusan = "Teknologi Informasi",
                telepon = "081200000001",
                email = "rina.lestari@kampus.ac.id"
            )
        )

        // 2. Mahasiswa
        val mhs1 = buatUser(db, Role.MAHASISWA, "221402001")
        db.mahasiswaDao().insert(
            MahasiswaEntity(
                userId = mhs1,
                nama = "Budi Santoso",
                nim = "221402001",
                prodi = "Teknologi Informasi",
                fakultas = "Ilmu Komputer dan Teknologi Informasi",
                telepon = "081211110001",
                email = "budi.santoso@students.kampus.ac.id",
                dosenId = dosenId
            )
        )
        val mhs2 = buatUser(db, Role.MAHASISWA, "221402002")
        db.mahasiswaDao().insert(
            MahasiswaEntity(
                userId = mhs2,
                nama = "Sari Wulandari",
                nim = "221402002",
                prodi = "Teknologi Informasi",
                fakultas = "Ilmu Komputer dan Teknologi Informasi",
                telepon = "081211110002",
                email = "sari.wulandari@students.kampus.ac.id",
                dosenId = dosenId
            )
        )
        val mhs3 = buatUser(db, Role.MAHASISWA, "231402003")
        db.mahasiswaDao().insert(
            MahasiswaEntity(
                userId = mhs3,
                nama = "Alam Ramadhan",
                nim = "231402003",
                prodi = "Teknologi Informasi",
                fakultas = "Ilmu Komputer dan Teknologi Informasi",
                telepon = "081211110003",
                email = "alam.ramadhan@students.kampus.ac.id",
                dosenId = dosenId
            )
        )

        // 3. Mitra (perusahaan)
        val mitra1 = buatUser(db, Role.MITRA, "hrd@teknusa.co.id")
        db.mitraDao().insert(
            MitraEntity(
                userId = mitra1,
                namaPerusahaan = "PT Teknologi Nusantara",
                bidangUsaha = "Pengembangan Perangkat Lunak",
                alamat = "Jl. Gatot Subroto No. 10, Medan",
                deskripsi = "Perusahaan pengembang aplikasi mobile dan web.",
                telepon = "061111111",
                email = "hrd@teknusa.co.id",
                website = "https://teknusa.co.id"
            )
        )
        val mitra2 = buatUser(db, Role.MITRA, "hrd@mediakreatif.co.id")
        db.mitraDao().insert(
            MitraEntity(
                userId = mitra2,
                namaPerusahaan = "CV Media Kreatif",
                bidangUsaha = "Desain dan Multimedia",
                alamat = "Jl. Sisingamangaraja No. 25, Medan",
                deskripsi = "Studio desain grafis dan produksi konten digital.",
                telepon = "061222222",
                email = "hrd@mediakreatif.co.id",
                website = null
            )
        )

        return IdAkun(mhs1, mhs2, mhs3, mitra1, mitra2, dosenId)
    }

    // Contoh lowongan. Tanggal dihitung dari hari ini supaya lowongan selalu berstatus Aktif.
    private suspend fun seedLowongan(db: AppDatabase, mitra1: Long, mitra2: Long): List<Long> {
        val today = LocalDate.now()
        // Batas daftar harus sebelum tanggal mulai (aturan spesifikasi E.3)
        val batasDaftar = today.plusDays(14).toString()
        val tglMulai = today.plusDays(21).toString()
        val tglSelesai = today.plusDays(21 + 60).toString() // durasi sekitar 2 bulan

        val idAndroid = db.lowonganDao().insert(
            LowonganEntity(
                mitraId = mitra1,
                posisi = "Android Developer Intern",
                divisi = "Mobile Development",
                deskripsi = "Membantu tim membangun dan merawat aplikasi Android.",
                persyaratan = "Menguasai dasar Kotlin dan Jetpack Compose.",
                jurusan = "Teknologi Informasi",
                kuota = 2,
                lokasi = "Medan",
                mode = ModeKerja.HYBRID,
                jenis = JenisLowongan.PAID,
                tglMulai = tglMulai,
                tglSelesai = tglSelesai,
                batasDaftar = batasDaftar,
                pembimbingLapangan = "Andi Pratama",
                wajibKtm = true,
                wajibLaporanMitra = true
            )
        )
        val idBackend = db.lowonganDao().insert(
            LowonganEntity(
                mitraId = mitra1,
                posisi = "Backend Developer Intern",
                divisi = "Web Development",
                deskripsi = "Membuat dan menguji REST API untuk produk web perusahaan.",
                persyaratan = "Memahami dasar database dan REST API.",
                jurusan = "Teknologi Informasi",
                kuota = 1,
                lokasi = "Medan",
                mode = ModeKerja.ONSITE,
                jenis = JenisLowongan.PAID,
                tglMulai = tglMulai,
                tglSelesai = tglSelesai,
                batasDaftar = batasDaftar,
                pembimbingLapangan = "Dewi Anggraini"
            )
        )
        val idUiux = db.lowonganDao().insert(
            LowonganEntity(
                mitraId = mitra2,
                posisi = "UI/UX Designer Intern",
                divisi = "Desain",
                deskripsi = "Membuat desain antarmuka dan prototipe untuk proyek klien.",
                persyaratan = "Bisa memakai Figma dan memahami dasar UX.",
                jurusan = null, // terbuka untuk semua jurusan
                kuota = 3,
                lokasi = "Medan",
                mode = ModeKerja.ONLINE,
                jenis = JenisLowongan.UNPAID,
                tglMulai = tglMulai,
                tglSelesai = tglSelesai,
                batasDaftar = batasDaftar,
                pembimbingLapangan = "Rudi Hartono",
                wajibKtm = true
            )
        )
        return listOf(idAndroid, idBackend, idUiux)
    }

    // Buat satu akun di tabel users dan kembalikan id-nya.
    // Password di-hash dulu, yang disimpan bukan password asli.
    private suspend fun buatUser(db: AppDatabase, role: Role, loginId: String): Long {
        return db.userDao().insert(
            UserEntity(
                role = role,
                loginId = loginId,
                passwordHash = PasswordHasher.hash(DEFAULT_PASSWORD)
            )
        )
    }

    private suspend fun seedLamaran(db: AppDatabase, akun: IdAkun, lowongan: List<Long>): IdLamaran {
        val (idAndroid, idBackend, idUiux) = lowongan

        val dao = db.lamaranDao()
        val sekarang = System.currentTimeMillis()

        fun buatLamaran(
            idMahasiswa: Long,
            telepon: String,
            idLowongan: Long,
            status: StatusLamaran,
            hariLalu: Int,
            tglDiterima: Long? = null,
            pakaiKtm: Boolean = false
        ) = LamaranEntity(
            mahasiswaId = idMahasiswa,
            lowonganId = idLowongan,
            tglKirim = sekarang - hariLalu * HARI,
            status = status,
            tglDiterima = tglDiterima,
            telepon = telepon,
            cvPath = "seed/cv_dummy.pdf",   // file dummy, belum ada isinya
            // Lowongan yang mewajibkan KTM (Android dan UI/UX) diberi KTM dummy
            ktmPath = if (pakaiKtm) "seed/ktm_dummy.pdf" else null
        )

        val teleponBudi = "081211110001"
        val teleponSari = "081211110002"

        // Budi: Diterima (1 hari lalu -> "Sisa 2 hari"), Menunggu, Ditolak
        val budiAndroid = dao.insert(
            buatLamaran(akun.mhs1, teleponBudi, idAndroid, StatusLamaran.DITERIMA, 3,
                tglDiterima = sekarang - 1 * HARI, pakaiKtm = true)
        )
        val budiBackend = dao.insert(
            buatLamaran(akun.mhs1, teleponBudi, idBackend, StatusLamaran.MENUNGGU, 3)
        )
        val budiUiux = dao.insert(
            buatLamaran(akun.mhs1, teleponBudi, idUiux, StatusLamaran.DITOLAK, 6, pakaiKtm = true)
        )

        // Sari: Dibatalkan, Kedaluwarsa (tawaran 7 hari lalu, lewat 3 hari), Menunggu
        dao.insert(
            buatLamaran(akun.mhs2, teleponSari, idAndroid, StatusLamaran.DIBATALKAN, 8, pakaiKtm = true)
        )
        val sariBackend = dao.insert(
            buatLamaran(akun.mhs2, teleponSari, idBackend, StatusLamaran.KEDALUWARSA, 10,
                tglDiterima = sekarang - 7 * HARI)
        )
        val sariUiux = dao.insert(
            buatLamaran(akun.mhs2, teleponSari, idUiux, StatusLamaran.MENUNGGU, 2, pakaiKtm = true)
        )

        return IdLamaran(budiAndroid, budiBackend, budiUiux, sariBackend, sariUiux)
    }

    // Satu mahasiswa (Alam) yang sudah magang dan sedang berjalan,
    // supaya Menu Magang bisa diuji. Lowongannya sudah lewat batas daftar, jadi tidak tampil di daftar Lowongan.
    // Mengembalikan magangId Alam (dipakai untuk notifikasi).
    private suspend fun seedMagang(db: AppDatabase, akun: IdAkun): Long {
        val today = LocalDate.now()
        val sekarang = System.currentTimeMillis()

        val idLowongan = db.lowonganDao().insert(
            LowonganEntity(
                mitraId = akun.mitra1,
                posisi = "Data Analyst Intern",
                divisi = "Data",
                deskripsi = "Membantu tim menganalisis data penjualan dan membuat laporan.",
                persyaratan = "Memahami dasar SQL dan statistik.",
                jurusan = "Teknologi Informasi",
                kuota = 1,
                lokasi = "Medan",
                mode = ModeKerja.ONSITE,
                jenis = JenisLowongan.PAID,
                tglMulai = today.minusDays(30).toString(),
                tglSelesai = today.plusDays(30).toString(),
                batasDaftar = today.minusDays(40).toString(),
                pembimbingLapangan = "Maya Putri",
                wajibLaporanMitra = true
            )
        )
        val idLamaran = db.lamaranDao().insert(
            LamaranEntity(
                mahasiswaId = akun.mhs3,
                lowonganId = idLowongan,
                tglKirim = sekarang - 45 * HARI,
                status = StatusLamaran.DIKONFIRMASI,
                tglDiterima = sekarang - 40 * HARI,
                telepon = "081211110003",
                cvPath = "seed/cv_dummy.pdf"
            )
        )
        val idMagang = db.magangDao().insert(
            MagangEntity(
                lamaranId = idLamaran,
                mahasiswaId = akun.mhs3,
                lowonganId = idLowongan,
                dosenId = akun.dosen
            )
        )

        // Presensi 8 hari terakhir (sampai kemarin), logbook 5 hari terakhir
        seedIsiMagang(
            db, idMagang, LOKASI_TEKNUSA,
            akhir = today.minusDays(1), jumlahPresensi = 8,
            kegiatan = KEGIATAN_DATA, jumlahLogbook = 5
        )

        // Laporan akhir, review dosen dan mitra masih Menunggu (supaya bisa didemokan Setujui/Revisi)
        tambahLaporanContoh(db, idMagang, judul = "Laporan Akhir Magang: Analisis Data Penjualan", unggahHariLalu = 1)

        // Nilai contoh. Angkanya sama dengan Figma: mitra 88,75, dosen 86 -> akhir 87,65
        db.penilaianDao().upsertMitra(
            PenilaianMitraEntity(
                magangId = idMagang,
                kedisiplinan = 90, kerjaSama = 88, keterampilan = 92, hasilKerja = 85,
                catatan = "Mahasiswa menunjukkan etos kerja tinggi dan cepat beradaptasi dengan ritme tim.",
                tglKirim = sekarang
            )
        )
        db.penilaianDao().upsertDosen(
            PenilaianDosenEntity(
                magangId = idMagang,
                nilaiAkademik = 86,
                feedback = "Laporan dan logbook rapi. Pertahankan konsistensi dan perdalam analisis.",
                tglKirim = sekarang
            )
        )
        return idMagang
    }

    // Kumpulan kegiatan logbook. Dipakai bergantian (minimal 10 karakter sesuai aturan form).
    private val KEGIATAN_DATA = listOf(
        "Membersihkan dan menormalisasi data penjualan bulanan dari beberapa cabang memakai SQL.",
        "Membuat dashboard ringkasan penjualan per wilayah dan mempresentasikannya ke tim.",
        "Menganalisis tren penjualan kuartalan dan menyusun rekomendasi awal untuk supervisor.",
        "Rapat mingguan bersama supervisor divisi data dan evaluasi hasil analisis.",
        "Validasi kualitas data hasil ekspor sistem kasir dan perbaikan query laporan."
    )
    private val KEGIATAN_TEKNIS = listOf(
        "Mempelajari struktur proyek dan alur Git tim, lalu menyiapkan lingkungan pengembangan.",
        "Memperbaiki bug tampilan pada halaman utama aplikasi dan menulis unit test sederhana.",
        "Mengimplementasikan fitur pencarian pada modul daftar produk dan mengikuti code review.",
        "Mengikuti sprint planning dan menyelesaikan tiket prioritas minggu ini.",
        "Menguji integrasi API dan mendokumentasikan hasil pengujian."
    )
    private val KEGIATAN_DESAIN = listOf(
        "Riset referensi visual dan menyusun moodboard untuk proyek klien baru.",
        "Membuat draf desain konten media sosial untuk kampanye bulan ini.",
        "Merevisi aset visual berdasarkan masukan klien dan menyiapkan file final.",
        "Briefing mingguan bersama tim kreatif dan pembagian tugas produksi.",
        "Menyusun kalender konten dan menjadwalkan publikasi."
    )

    // Presensi dan logbook contoh untuk satu magang, mundur dari tanggal [akhir].
    // Presensi sekali per hari (tanpa absen pulang), logbook satu entri per tanggal.
    // [akhir] sengaja kemarin untuk magang berjalan, supaya presensi hari ini masih bisa dites.
    private suspend fun seedIsiMagang(
        db: AppDatabase,
        magangId: Long,
        lokasi: String,
        akhir: LocalDate,
        jumlahPresensi: Int,
        kegiatan: List<String>,
        jumlahLogbook: Int
    ) {
        val jamHadir = listOf("08:02", "08:00", "08:05", "07:58", "08:01", "08:10", "07:55", "08:03")
        for (i in 0 until jumlahPresensi) {
            db.presensiDao().insert(
                PresensiEntity(
                    magangId = magangId,
                    tanggal = akhir.minusDays(i.toLong()).toString(),
                    jamHadir = jamHadir[i % jamHadir.size],
                    lokasi = lokasi
                )
            )
        }
        for (i in 0 until jumlahLogbook) {
            db.logbookDao().insert(
                LogbookEntity(
                    magangId = magangId,
                    tanggal = akhir.minusDays(i.toLong()).toString(),
                    deskripsi = kegiatan[i % kegiatan.size],
                    jamMasuk = "08:00",
                    jamKeluar = if (i % 2 == 0) "17:00" else "16:30"
                )
            )
        }
    }

    // Contoh untuk Menu Bimbingan dan Menu Penilaian dosen.
    // Tanggal dihitung dari hari ini supaya semua kasus selalu cocok, kapan pun app dijalankan.
    // Semua lowongan di sini sudah lewat batas daftar, jadi tidak muncul di daftar Lowongan mahasiswa.
    private suspend fun seedBimbinganContoh(db: AppDatabase, akun: IdAkun): IdBimbingan {
        val today = LocalDate.now()
        val sekarang = System.currentTimeMillis()

        fun lowongan(
            mitraId: Long,
            posisi: String,
            divisi: String,
            mulai: LocalDate,
            selesai: LocalDate,
            wajibLaporan: Boolean = false
        ) = LowonganEntity(
            mitraId = mitraId,
            posisi = posisi,
            divisi = divisi,
            deskripsi = "Lowongan contoh untuk pengujian Menu Bimbingan dan Penilaian.",
            persyaratan = "-",
            jurusan = null,
            kuota = 3,
            lokasi = "Medan",
            mode = ModeKerja.ONSITE,
            jenis = JenisLowongan.PAID,
            tglMulai = mulai.toString(),
            tglSelesai = selesai.toString(),
            batasDaftar = today.minusDays(40).toString(),
            pembimbingLapangan = "Pembimbing Contoh",
            wajibLaporanMitra = wajibLaporan
        )

        val dao = db.lowonganDao()
        // Sedang berjalan (berjalan1 mewajibkan laporan ke mitra)
        val lowonganBerjalan1 = dao.insert(lowongan(akun.mitra1, "Software Engineer Intern", "Engineering", today.minusDays(30), today.plusDays(30), wajibLaporan = true))
        val lowonganBerjalan2 = dao.insert(lowongan(akun.mitra2, "Content Designer Intern", "Desain", today.minusDays(30), today.plusDays(30)))
        // Selesai 3 hari lalu (masih dalam batas unggah laporan dan jendela nilai)
        val lowonganSelesai = dao.insert(lowongan(akun.mitra1, "QA Intern", "Quality", today.minusDays(90), today.minusDays(3)))
        // Selesai 20 hari lalu (lewat batas unggah 7 hari dan jendela nilai 14 hari)
        val lowonganLewat = dao.insert(lowongan(akun.mitra2, "Support Intern", "Layanan", today.minusDays(120), today.minusDays(20)))
        // Belum mulai
        val lowonganBelumMulai = dao.insert(lowongan(akun.mitra1, "Data Entry Intern", "Operasional", today.plusDays(10), today.plusDays(70)))

        // Aktif (belum ada laporan): Dimas, Siti, Putri, Fajar. Semuanya punya presensi dan logbook.
        val dimas = tambahMagangContoh(db, akun.dosen, lowonganBerjalan1, "Dimas Pratama", "231402078", "Teknologi Informasi")
        seedIsiMagang(db, dimas.magangId, LOKASI_TEKNUSA, today.minusDays(1), 6, KEGIATAN_TEKNIS, 4)
        val siti = tambahMagangContoh(db, akun.dosen, lowonganBerjalan2, "Siti Nurhaliza", "231401012", "Sistem Informasi")
        seedIsiMagang(db, siti.magangId, LOKASI_MEDIA, today.minusDays(1), 5, KEGIATAN_DESAIN, 3)
        val putri = tambahMagangContoh(db, akun.dosen, lowonganBerjalan2, "Putri Anjani", "231403033", "Teknologi Informasi")
        seedIsiMagang(db, putri.magangId, LOKASI_MEDIA, today.minusDays(1), 4, KEGIATAN_DESAIN, 3)
        val fajar = tambahMagangContoh(db, akun.dosen, lowonganBerjalan2, "Fajar Ramadhan", "231402089", "Teknologi Informasi")
        seedIsiMagang(db, fajar.magangId, LOKASI_MEDIA, today.minusDays(1), 5, KEGIATAN_DESAIN, 2)

        // Aulia (berjalan): laporan sudah disetujui MITRA, menunggu review DOSEN.
        // Mitra bisa demo Beri Nilai, dosen bisa demo Setujui/Revisi.
        val aulia = tambahMagangContoh(db, akun.dosen, lowonganBerjalan1, "Aulia Rahma", "231402045", "Teknologi Informasi")
        seedIsiMagang(db, aulia.magangId, LOKASI_TEKNUSA, today.minusDays(1), 8, KEGIATAN_TEKNIS, 5)
        tambahLaporanContoh(
            db, aulia.magangId, judul = "Laporan Akhir Magang: Pengembangan Fitur Aplikasi",
            statusMitra = StatusReview.DISETUJUI, unggahHariLalu = 2
        )

        // Rizky (selesai 3 hari lalu): laporan diminta REVISI oleh dosen (demo Unggah Ulang),
        // nilai mitra sudah masuk, nilai dosen belum -> dosen bisa demo Beri Nilai Akademik.
        val rizky = tambahMagangContoh(db, akun.dosen, lowonganSelesai, "Rizky Hakim", "231402101", "Teknologi Informasi")
        seedIsiMagang(db, rizky.magangId, LOKASI_TEKNUSA, today.minusDays(4), 7, KEGIATAN_TEKNIS, 5)
        tambahLaporanContoh(
            db, rizky.magangId, judul = "Laporan Akhir Magang: Pengujian Perangkat Lunak",
            statusDosen = StatusReview.REVISI,
            catatanDosen = "Tambahkan bab kesimpulan dan lampirkan hasil pengujian dalam bentuk tabel.",
            unggahHariLalu = 3
        )
        db.penilaianDao().upsertMitra(
            PenilaianMitraEntity(
                magangId = rizky.magangId,
                kedisiplinan = 88, kerjaSama = 90, keterampilan = 85, hasilKerja = 87,
                catatan = "Teliti dalam pengujian dan komunikatif. Perlu lebih proaktif saat menemukan kendala.",
                tglKirim = sekarang - 1 * HARI
            )
        )

        // Menunggu Laporan: selesai 3 hari lalu, belum unggah laporan
        val maya = tambahMagangContoh(db, akun.dosen, lowonganSelesai, "Maya Sari", "231402115", "Teknologi Informasi")
        seedIsiMagang(db, maya.magangId, LOKASI_TEKNUSA, today.minusDays(4), 5, KEGIATAN_TEKNIS, 3)

        // Ditutup: selesai 20 hari lalu, laporan ada tapi tidak sempat dinilai
        val tono = tambahMagangContoh(db, akun.dosen, lowonganLewat, "Tono Prakoso", "231402120", "Teknologi Informasi")
        seedIsiMagang(db, tono.magangId, LOKASI_MEDIA, today.minusDays(21), 5, KEGIATAN_DESAIN, 4)
        tambahLaporanContoh(db, tono.magangId, judul = "Laporan Akhir Magang: Layanan Pelanggan", unggahHariLalu = 25)

        // Belum Mulai (tanpa presensi dan logbook, memang belum waktunya)
        tambahMagangContoh(db, akun.dosen, lowonganBelumMulai, "Hendra Wijaya", "231402110", "Teknologi Informasi")

        // Tuntas: Alam (dari seedMagang, sudah punya nilai dosen dan mitra)
        return IdBimbingan(aulia, rizky, maya, tono)
    }

    private suspend fun tambahLaporanContoh(
        db: AppDatabase,
        magangId: Long,
        judul: String = "Laporan Akhir Magang",
        statusDosen: StatusReview = StatusReview.MENUNGGU,
        catatanDosen: String? = null,
        statusMitra: StatusReview = StatusReview.MENUNGGU,
        catatanMitra: String? = null,
        unggahHariLalu: Int = 0
    ) {
        db.laporanDao().insert(
            LaporanEntity(
                magangId = magangId,
                judul = judul,
                filePath = "seed/laporan_dummy.pdf",   // file dummy, belum ada isinya
                tglUnggah = System.currentTimeMillis() - unggahHariLalu * HARI,
                statusDosen = statusDosen,
                catatanDosen = catatanDosen,
                statusMitra = statusMitra,
                catatanMitra = catatanMitra
            )
        )
    }

    // Satu mahasiswa baru (tanpa lamaran/magang)
    private suspend fun tambahMahasiswa(
        db: AppDatabase,
        dosenId: Long,
        nama: String,
        nim: String,
        prodi: String
    ): Mhs {
        val telepon = "0812${nim.takeLast(8)}"
        val userId = buatUser(db, Role.MAHASISWA, nim)
        db.mahasiswaDao().insert(
            MahasiswaEntity(
                userId = userId,
                nama = nama,
                nim = nim,
                prodi = prodi,
                fakultas = "Ilmu Komputer dan Teknologi Informasi",
                telepon = telepon,
                email = "${nama.lowercase().replace(" ", ".")}@students.kampus.ac.id",
                dosenId = dosenId
            )
        )
        return Mhs(userId, telepon)
    }

    // Satu lamaran untuk mahasiswa yang dibuat lewat tambahMahasiswa
    private suspend fun tambahLamaran(
        db: AppDatabase,
        mhs: Mhs,
        lowonganId: Long,
        status: StatusLamaran,
        hariLalu: Int,
        diterimaHariLalu: Int? = null,
        pakaiKtm: Boolean = false
    ): Long {
        val sekarang = System.currentTimeMillis()
        return db.lamaranDao().insert(
            LamaranEntity(
                mahasiswaId = mhs.id,
                lowonganId = lowonganId,
                tglKirim = sekarang - hariLalu * HARI,
                status = status,
                tglDiterima = diterimaHariLalu?.let { sekarang - it * HARI },
                telepon = mhs.telepon,
                cvPath = "seed/cv_dummy.pdf",
                ktmPath = if (pakaiKtm) "seed/ktm_dummy.pdf" else null
            )
        )
    }

    // Satu mahasiswa baru + lamaran Dikonfirmasi + magangnya
    private suspend fun tambahMagangContoh(
        db: AppDatabase,
        dosenId: Long,
        lowonganId: Long,
        nama: String,
        nim: String,
        prodi: String
    ): IdMagang {
        val mhs = tambahMahasiswa(db, dosenId, nama, nim, prodi)
        val lamaranId = tambahLamaran(
            db, mhs, lowonganId, StatusLamaran.DIKONFIRMASI,
            hariLalu = 45, diterimaHariLalu = 40
        )
        val magangId = db.magangDao().insert(
            MagangEntity(
                lamaranId = lamaranId,
                mahasiswaId = mhs.id,
                lowonganId = lowonganId,
                dosenId = dosenId
            )
        )
        return IdMagang(magangId, mhs.id)
    }

    // -----------------------------------------------------------------------
    // DATA TAMBAHAN UNTUK DEMO
    // Mitra ketiga, lowongan aktif yang beragam (filter jurusan/lokasi/jenis/mode),
    // pelamar untuk tiap mitra, kasus kuota penuh, lowongan ditutup manual,
    // dan mahasiswa dengan skenario khusus.
    // -----------------------------------------------------------------------
    private suspend fun seedDemoTambahan(
        db: AppDatabase,
        akun: IdAkun,
        lowongan: List<Long>
    ): IdDemo {
        val today = LocalDate.now()
        val idAndroid = lowongan[0] // Android Developer Intern (dari seedLowongan)

        // Mitra ketiga
        val mitra3 = buatUser(db, Role.MITRA, "hrd@sinardata.co.id")
        db.mitraDao().insert(
            MitraEntity(
                userId = mitra3,
                namaPerusahaan = "PT Sinar Data Analitika",
                bidangUsaha = "Analitik Data dan Konsultasi Bisnis",
                alamat = "Jl. Imam Bonjol No. 7, Medan",
                deskripsi = "Konsultan analitik data untuk perusahaan ritel dan perbankan.",
                telepon = "061333333",
                email = "hrd@sinardata.co.id",
                website = "https://sinardata.co.id"
            )
        )

        // Lowongan aktif: batas daftar [batasHari] hari lagi, mulai seminggu setelahnya, durasi 2 bulan
        suspend fun lowonganAktif(
            mitraId: Long,
            posisi: String,
            divisi: String,
            deskripsi: String,
            persyaratan: String,
            jurusan: String?,
            kuota: Int,
            lokasi: String,
            mode: ModeKerja,
            jenis: JenisLowongan,
            batasHari: Long,
            pembimbing: String,
            wajibKtm: Boolean = false,
            wajibLaporan: Boolean = false,
            ditutupManual: Boolean = false
        ): Long {
            val batas = today.plusDays(batasHari)
            val mulai = batas.plusDays(7)
            return db.lowonganDao().insert(
                LowonganEntity(
                    mitraId = mitraId,
                    posisi = posisi,
                    divisi = divisi,
                    deskripsi = deskripsi,
                    persyaratan = persyaratan,
                    jurusan = jurusan,
                    kuota = kuota,
                    lokasi = lokasi,
                    mode = mode,
                    jenis = jenis,
                    tglMulai = mulai.toString(),
                    tglSelesai = mulai.plusDays(60).toString(),
                    batasDaftar = batas.toString(),
                    pembimbingLapangan = pembimbing,
                    wajibKtm = wajibKtm,
                    wajibLaporanMitra = wajibLaporan,
                    ditutupManual = ditutupManual
                )
            )
        }

        // --- Mitra 1: PT Teknologi Nusantara ---
        val devops = lowonganAktif(
            akun.mitra1, "DevOps Intern", "Infrastruktur",
            "Membantu mengelola server, pipeline CI/CD, dan monitoring aplikasi.",
            "Paham dasar Linux, Git, dan Docker.",
            "Teknologi Informasi", 2, "Medan", ModeKerja.ONSITE, JenisLowongan.PAID, 20, "Hendri Saputra"
        )
        val techWriter = lowonganAktif(
            akun.mitra1, "Technical Writer Intern", "Dokumentasi",
            "Menyusun dokumentasi teknis, panduan pengguna, dan catatan rilis produk.",
            "Mampu menulis runtut dan rapi dalam Bahasa Indonesia, Bahasa Inggris dasar.",
            "Sistem Informasi", 1, "Medan", ModeKerja.HYBRID, JenisLowongan.UNPAID, 25, "Lina Marlina"
        )
        // Kuota 1 sudah terisi tawaran (Rafi) -> otomatis Tutup, tombol Terima untuk Fikri "Kuota penuh"
        val network = lowonganAktif(
            akun.mitra1, "Network Engineer Intern", "Jaringan",
            "Membantu konfigurasi dan pemeliharaan jaringan kantor serta server.",
            "Memahami dasar jaringan komputer (TCP/IP, routing).",
            "Teknologi Informasi", 1, "Medan", ModeKerja.ONSITE, JenisLowongan.PAID, 12, "Bambang Irawan"
        )

        // --- Mitra 2: CV Media Kreatif ---
        val video = lowonganAktif(
            akun.mitra2, "Video Editor Intern", "Produksi",
            "Mengedit video konten klien dan menyiapkan aset motion sederhana.",
            "Menguasai Premiere Pro atau DaVinci Resolve.",
            null, 2, "Medan", ModeKerja.HYBRID, JenisLowongan.PAID, 18, "Sinta Dewi"
        )
        val sosmed = lowonganAktif(
            akun.mitra2, "Social Media Specialist Intern", "Konten Digital",
            "Merencanakan dan mengelola konten media sosial klien.",
            "Aktif di media sosial dan paham dasar copywriting.",
            null, 3, "Medan", ModeKerja.ONLINE, JenisLowongan.UNPAID, 15, "Raka Aditya"
        )
        // Ditutup manual, tanpa pelamar -> bisa dipakai demo tombol Hapus (belum ada pelamar)
        lowonganAktif(
            akun.mitra2, "Content Writer Intern", "Konten Digital",
            "Menulis artikel blog dan naskah konten untuk klien.",
            "Gemar menulis dan teliti dalam penyuntingan.",
            null, 2, "Medan", ModeKerja.ONLINE, JenisLowongan.UNPAID, 15, "Raka Aditya",
            ditutupManual = true
        )

        // --- Mitra 3: PT Sinar Data Analitika ---
        val dataAnalyst = lowonganAktif(
            mitra3, "Data Analyst Intern", "Analitik Data",
            "Mengolah data klien, membuat visualisasi, dan menyusun laporan analisis.",
            "Memahami SQL, Excel, dan dasar statistik.",
            "Teknologi Informasi", 2, "Medan", ModeKerja.HYBRID, JenisLowongan.PAID, 22, "Hasan Basri",
            wajibKtm = true, wajibLaporan = true
        )
        val bi = lowonganAktif(
            mitra3, "Business Intelligence Intern", "Business Intelligence",
            "Membangun dashboard BI untuk memantau kinerja bisnis klien.",
            "Mengenal Power BI atau Looker Studio.",
            "Sistem Informasi", 1, "Jakarta Selatan", ModeKerja.ONLINE, JenisLowongan.PAID, 16, "Maria Ulfa"
        )
        val itSupport = lowonganAktif(
            mitra3, "IT Support Intern", "Layanan TI",
            "Membantu penanganan tiket dukungan teknis dan perawatan perangkat kantor.",
            "Teliti, komunikatif, dan paham dasar troubleshooting komputer.",
            null, 2, "Deli Serdang", ModeKerja.ONSITE, JenisLowongan.UNPAID, 10, "Joko Susilo"
        )

        // --- Mahasiswa dan lamaran ---
        val dosen = akun.dosen

        // Nadia: bersih, tanpa lamaran. Akun utama untuk demo live (lamar -> mitra terima).
        val nadia = tambahMahasiswa(db, dosen, "Nadia Putri", "231402050", "Teknologi Informasi")

        // Rafi: tawaran Network hampir habis (diterima 2 hari lalu -> sisa 1 hari), slot kuota ditahan
        val rafi = tambahMahasiswa(db, dosen, "Rafi Maulana", "221402070", "Teknologi Informasi")
        val rafiNetwork = tambahLamaran(db, rafi, network, StatusLamaran.DITERIMA, 5, diterimaHariLalu = 2)

        // Fikri: pelamar Menunggu di lowongan yang kuotanya sudah penuh
        val fikri = tambahMahasiswa(db, dosen, "Fikri Hidayat", "231402066", "Teknologi Informasi")
        val fikriNetwork = tambahLamaran(db, fikri, network, StatusLamaran.MENUNGGU, 1)

        // Dina: 3 lamaran aktif (Menunggu) -> batas 3 lamaran tercapai
        val dina = tambahMahasiswa(db, dosen, "Dina Maharani", "221401020", "Sistem Informasi")
        tambahLamaran(db, dina, techWriter, StatusLamaran.MENUNGGU, 2)
        val dinaBi = tambahLamaran(db, dina, bi, StatusLamaran.MENUNGGU, 2)
        tambahLamaran(db, dina, itSupport, StatusLamaran.MENUNGGU, 1)

        // Intan: dua pelamar Menunggu di mitra 1
        val intan = tambahMahasiswa(db, dosen, "Intan Permata", "241402010", "Teknologi Informasi")
        val intanAndroid = tambahLamaran(db, intan, idAndroid, StatusLamaran.MENUNGGU, 1, pakaiKtm = true)
        tambahLamaran(db, intan, devops, StatusLamaran.MENUNGGU, 1)

        // Yoga: Menunggu di mitra 3 + satu Ditolak (supaya kartu "Diputuskan" mitra tidak kosong)
        val yoga = tambahMahasiswa(db, dosen, "Yoga Pratama", "231401044", "Sistem Informasi")
        val yogaDataAnalyst = tambahLamaran(db, yoga, dataAnalyst, StatusLamaran.MENUNGGU, 2, pakaiKtm = true)
        tambahLamaran(db, yoga, itSupport, StatusLamaran.DITOLAK, 6)

        // Lestari: dua pelamar Menunggu di mitra 2
        val lestari = tambahMahasiswa(db, dosen, "Lestari Ayu", "241401005", "Sistem Informasi")
        val lestariVideo = tambahLamaran(db, lestari, video, StatusLamaran.MENUNGGU, 1)
        tambahLamaran(db, lestari, sosmed, StatusLamaran.MENUNGGU, 3)

        return IdDemo(
            mitra3 = mitra3,
            nadia = nadia.id, rafi = rafi.id,
            lowonganDevops = devops, lowonganDataAnalyst = dataAnalyst,
            intanAndroid = intanAndroid, fikriNetwork = fikriNetwork, rafiNetwork = rafiNetwork,
            lestariVideo = lestariVideo, dinaBi = dinaBi, yogaDataAnalyst = yogaDataAnalyst
        )
    }

    // Bookmark contoh supaya ikon bookmark di daftar Lowongan sudah terisi
    private suspend fun seedBookmark(
        db: AppDatabase,
        akun: IdAkun,
        lowongan: List<Long>,
        demo: IdDemo
    ) {
        val idAndroid = lowongan[0]
        // Nadia: tiga lowongan tersimpan
        db.bookmarkDao().insert(BookmarkEntity(mahasiswaId = demo.nadia, lowonganId = idAndroid))
        db.bookmarkDao().insert(BookmarkEntity(mahasiswaId = demo.nadia, lowonganId = demo.lowonganDevops))
        db.bookmarkDao().insert(BookmarkEntity(mahasiswaId = demo.nadia, lowonganId = demo.lowonganDataAnalyst))
        // Budi: dua lowongan tersimpan
        db.bookmarkDao().insert(BookmarkEntity(mahasiswaId = akun.mhs1, lowonganId = demo.lowonganDataAnalyst))
        db.bookmarkDao().insert(BookmarkEntity(mahasiswaId = akun.mhs1, lowonganId = demo.lowonganDevops))
    }

    // Notifikasi contoh, dimasukkan langsung lewat DAO (bukan lewat NotifikasiRepository),
    // jadi TIDAK memunculkan notifikasi status bar saat seed.
    // Notifikasi MAGANG_SELESAI dan TAWARAN_KEDALUWARSA sengaja ikut di-seed: app akan membuatnya sendiri
    // saat data dimuat, dan karena kombinasi (userId, tipe, refId) sudah ada, tidak akan dobel.
    private suspend fun seedNotifikasi(
        db: AppDatabase,
        akun: IdAkun,
        lamaran: IdLamaran,
        magangAlam: Long,
        bimbingan: IdBimbingan,
        demo: IdDemo
    ) {
        val sekarang = System.currentTimeMillis()
        val menit = 60_000L
        val jam = 60 * menit
        val today = LocalDate.now()
        val formatTanggal = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("id", "ID"))
        fun tgl(d: LocalDate): String = d.format(formatTanggal)

        suspend fun kirim(
            userId: Long,
            tipe: TipeNotifikasi,
            judul: String,
            pesan: String,
            refId: Long,
            lalu: Long,
            dibaca: Boolean = false
        ) {
            db.notifikasiDao().insert(
                NotifikasiEntity(
                    userId = userId,
                    tipe = tipe,
                    judul = judul,
                    pesan = pesan,
                    refId = refId,
                    dibaca = dibaca,
                    tglBuat = sekarang - lalu
                )
            )
        }

        // ---------- Mahasiswa ----------
        // Budi: tawaran masuk (batas konfirmasi = diterima 1 hari lalu + 3 hari) dan satu penolakan lama
        kirim(akun.mhs1, TipeNotifikasi.LAMARAN_DITERIMA, "Lamaran diterima",
            "Lamaran di PT Teknologi Nusantara diterima. Konfirmasi sebelum ${tgl(today.plusDays(2))}.",
            lamaran.budiAndroid, 1 * 24 * jam)
        kirim(akun.mhs1, TipeNotifikasi.LAMARAN_DITOLAK, "Lamaran belum diterima",
            "Lamaran di CV Media Kreatif belum diterima.",
            lamaran.budiUiux, 4 * 24 * jam, dibaca = true)

        // Sari: tawaran kedaluwarsa
        kirim(akun.mhs2, TipeNotifikasi.TAWARAN_KEDALUWARSA, "Tawaran kedaluwarsa",
            "Tawaran dari PT Teknologi Nusantara kedaluwarsa.",
            lamaran.sariBackend, 4 * 24 * jam)

        // Rafi: tawaran hampir habis (diterima 2 hari lalu -> batas besok)
        kirim(demo.rafi, TipeNotifikasi.LAMARAN_DITERIMA, "Lamaran diterima",
            "Lamaran di PT Teknologi Nusantara diterima. Konfirmasi sebelum ${tgl(today.plusDays(1))}.",
            demo.rafiNetwork, 2 * 24 * jam)

        // Alam: kedua nilai sudah terkirim
        kirim(akun.mhs3, TipeNotifikasi.NILAI_MITRA_TERKIRIM, "Nilai dari mitra tersedia",
            "Nilai dari mitra sudah tersedia.", magangAlam, 3 * jam)
        kirim(akun.mhs3, TipeNotifikasi.NILAI_DOSEN_TERKIRIM, "Nilai dari dosen tersedia",
            "Nilai dari dosen sudah tersedia.", magangAlam, 2 * jam)

        // Aulia: laporan disetujui mitra
        kirim(bimbingan.aulia.mahasiswaId, TipeNotifikasi.LAPORAN_DISETUJUI, "Laporan disetujui",
            "Laporanmu disetujui oleh mitra.", bimbingan.aulia.magangId, 5 * jam)

        // Rizky: laporan perlu revisi dan nilai mitra masuk
        kirim(bimbingan.rizky.mahasiswaId, TipeNotifikasi.LAPORAN_REVISI, "Laporan perlu revisi",
            "Laporanmu perlu revisi dari dosen.", bimbingan.rizky.magangId, 1 * 24 * jam)
        kirim(bimbingan.rizky.mahasiswaId, TipeNotifikasi.NILAI_MITRA_TERKIRIM, "Nilai dari mitra tersedia",
            "Nilai dari mitra sudah tersedia.", bimbingan.rizky.magangId, 1 * 24 * jam, dibaca = true)

        // ---------- Mitra 1: PT Teknologi Nusantara ----------
        kirim(akun.mitra1, TipeNotifikasi.LAMARAN_BARU, "Pelamar baru",
            "Intan Permata melamar posisi Android Developer Intern.", demo.intanAndroid, 30 * menit)
        kirim(akun.mitra1, TipeNotifikasi.LAMARAN_BARU, "Pelamar baru",
            "Fikri Hidayat melamar posisi Network Engineer Intern.", demo.fikriNetwork, 1 * 24 * jam)
        kirim(akun.mitra1, TipeNotifikasi.LAMARAN_BARU, "Pelamar baru",
            "Budi Santoso melamar posisi Backend Developer Intern.", lamaran.budiBackend, 3 * 24 * jam, dibaca = true)
        kirim(akun.mitra1, TipeNotifikasi.LAPORAN_DIUNGGAH, "Laporan diunggah",
            "Alam Ramadhan mengunggah laporan akhir.", magangAlam, 1 * 24 * jam)
        kirim(akun.mitra1, TipeNotifikasi.LAPORAN_DIUNGGAH, "Laporan diunggah",
            "Aulia Rahma mengunggah laporan akhir.", bimbingan.aulia.magangId, 2 * 24 * jam, dibaca = true)

        // ---------- Mitra 2: CV Media Kreatif ----------
        kirim(akun.mitra2, TipeNotifikasi.LAMARAN_BARU, "Pelamar baru",
            "Lestari Ayu melamar posisi Video Editor Intern.", demo.lestariVideo, 1 * jam)
        kirim(akun.mitra2, TipeNotifikasi.LAMARAN_BARU, "Pelamar baru",
            "Sari Wulandari melamar posisi UI/UX Designer Intern.", lamaran.sariUiux, 2 * 24 * jam, dibaca = true)

        // ---------- Mitra 3: PT Sinar Data Analitika ----------
        kirim(demo.mitra3, TipeNotifikasi.LAMARAN_BARU, "Pelamar baru",
            "Yoga Pratama melamar posisi Data Analyst Intern.", demo.yogaDataAnalyst, 2 * jam)
        kirim(demo.mitra3, TipeNotifikasi.LAMARAN_BARU, "Pelamar baru",
            "Dina Maharani melamar posisi Business Intelligence Intern.", demo.dinaBi, 2 * 24 * jam)

        // ---------- Dosen ----------
        kirim(akun.dosen, TipeNotifikasi.LAPORAN_DIUNGGAH, "Laporan diunggah",
            "Alam Ramadhan mengunggah laporan akhir.", magangAlam, 1 * 24 * jam)
        kirim(akun.dosen, TipeNotifikasi.LAPORAN_DIUNGGAH, "Laporan diunggah",
            "Aulia Rahma mengunggah laporan akhir.", bimbingan.aulia.magangId, 2 * 24 * jam)
        kirim(akun.dosen, TipeNotifikasi.LAPORAN_DIUNGGAH, "Laporan diunggah",
            "Rizky Hakim mengunggah laporan akhir.", bimbingan.rizky.magangId, 3 * 24 * jam, dibaca = true)
        // Batas nilai = tanggal selesai + 7 hari
        kirim(akun.dosen, TipeNotifikasi.MAGANG_SELESAI, "Magang selesai",
            "Magang Rizky Hakim selesai. Beri nilai sebelum ${tgl(today.plusDays(4))}.",
            bimbingan.rizky.magangId, 3 * 24 * jam)
        kirim(akun.dosen, TipeNotifikasi.MAGANG_SELESAI, "Magang selesai",
            "Magang Maya Sari selesai. Beri nilai sebelum ${tgl(today.plusDays(4))}.",
            bimbingan.maya.magangId, 3 * 24 * jam)
        kirim(akun.dosen, TipeNotifikasi.MAGANG_SELESAI, "Magang selesai",
            "Magang Tono Prakoso selesai. Beri nilai sebelum ${tgl(today.minusDays(13))}.",
            bimbingan.tono.magangId, 20 * 24 * jam, dibaca = true)
    }
}