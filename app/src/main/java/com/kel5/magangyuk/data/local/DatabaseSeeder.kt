package com.kel5.magangyuk.data.local

import android.util.Log
import androidx.room.withTransaction
import com.kel5.magangyuk.data.local.entity.DosenEntity
import com.kel5.magangyuk.data.local.entity.JenisLowongan
import com.kel5.magangyuk.data.local.entity.LamaranEntity
import com.kel5.magangyuk.data.local.entity.LowonganEntity
import com.kel5.magangyuk.data.local.entity.MahasiswaEntity
import com.kel5.magangyuk.data.local.entity.MagangEntity
import com.kel5.magangyuk.data.local.entity.MitraEntity
import com.kel5.magangyuk.data.local.entity.ModeKerja
import com.kel5.magangyuk.data.local.entity.PenilaianDosenEntity
import com.kel5.magangyuk.data.local.entity.PenilaianMitraEntity
import com.kel5.magangyuk.data.local.entity.PresensiEntity
import com.kel5.magangyuk.data.local.entity.Role
import com.kel5.magangyuk.data.local.entity.StatusLamaran
import com.kel5.magangyuk.data.local.entity.UserEntity
import com.kel5.magangyuk.util.PasswordHasher
import java.time.LocalDate
import com.kel5.magangyuk.data.local.entity.LaporanEntity
import com.kel5.magangyuk.data.local.entity.LogbookEntity
import kotlin.coroutines.cancellation.CancellationException

// Id akun hasil seed, dipakai untuk membuat data contoh lain
private data class IdAkun(
    val mhs1: Long, val mhs2: Long, val mhs3: Long,
    val mitra1: Long, val mitra2: Long,
    val dosen: Long
)

// Data masih dummy dan sewaktu-waktu ada data asli tinggal ubah saja
object DatabaseSeeder {
    // Password dummy untuk semua akun seed, hanya untuk demo/tugas
    private const val DEFAULT_PASSWORD = "password123"

    // suspend = harus dipanggil dari coroutine (akses database tidak boleh di thread utama)
    suspend fun seedIfEmpty(db: AppDatabase) {
        val jumlah = db.userDao().count()
        if (jumlah > 0) return

        try {
            db.withTransaction {
                val akun = seedAkun(db)
                val lowonganIds = seedLowongan(db, akun.mitra1, akun.mitra2)
                seedLamaran(db, akun, lowonganIds)
                seedMagang(db, akun)
                seedBimbinganContoh(db, akun)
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

    private suspend fun seedLamaran(db: AppDatabase, akun: IdAkun, lowongan: List<Long>) {
        val (idAndroid, idBackend, idUiux) = lowongan
        val idBudi = akun.mhs1
        val idSari = akun.mhs2

        val dao = db.lamaranDao()
        val hari = 24L * 60 * 60 * 1000
        val sekarang = System.currentTimeMillis()

        fun buatLamaran(
            idMahasiswa: Long,
            idLowongan: Long,
            status: StatusLamaran,
            hariLalu: Int,
            tglDiterima: Long? = null
        ) = LamaranEntity(
            mahasiswaId = idMahasiswa,
            lowonganId = idLowongan,
            tglKirim = sekarang - hariLalu * hari,
            status = status,
            tglDiterima = tglDiterima,
            telepon = "081211110001",
            cvPath = "seed/cv_dummy.pdf"   // file dummy, belum ada isinya
        )

        // Budi: Diterima (1 hari lalu -> "Sisa 2 hari"), Menunggu, Ditolak
        dao.insert(buatLamaran(idBudi, idAndroid, StatusLamaran.DITERIMA, hariLalu = 3, tglDiterima = sekarang - 1 * hari))
        dao.insert(buatLamaran(idBudi, idBackend, StatusLamaran.MENUNGGU, hariLalu = 3))
        dao.insert(buatLamaran(idBudi, idUiux, StatusLamaran.DITOLAK, hariLalu = 6))

        // Sari: Dibatalkan, Kedaluwarsa, Menunggu
        dao.insert(buatLamaran(idSari, idAndroid, StatusLamaran.DIBATALKAN, hariLalu = 8))
        dao.insert(buatLamaran(idSari, idBackend, StatusLamaran.KEDALUWARSA, hariLalu = 10))
        dao.insert(buatLamaran(idSari, idUiux, StatusLamaran.MENUNGGU, hariLalu = 2))
    }

    // Satu mahasiswa (Alam) yang sudah magang dan sedang berjalan,
    // supaya Menu Magang bisa diuji. Lowongannya sudah lewat batas daftar, jadi tidak tampil di daftar Lowongan.
    private suspend fun seedMagang(db: AppDatabase, akun: IdAkun) {
        val today = LocalDate.now()
        val hari = 24L * 60 * 60 * 1000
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
                tglKirim = sekarang - 45 * hari,
                status = StatusLamaran.DIKONFIRMASI,
                tglDiterima = sekarang - 40 * hari,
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

        seedIsiMagang(db, idMagang)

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
    }

    // Presensi, logbook, dan laporan contoh untuk satu magang.
    // Tanggal dihitung dari hari ini dan semuanya berada di dalam periode magang.
    // Presensi hanya sampai kemarin, supaya tombol presensi hari ini tetap bisa dites.
    private suspend fun seedIsiMagang(db: AppDatabase, magangId: Long) {
        val today = LocalDate.now()
        val lokasi = "Medan, Sumatera Utara (PT Teknologi Nusantara)"

        // Presensi 4 hari terakhir, sekali per hari
        val jamHadir = listOf("08:02", "08:00", "08:05", "08:01")
        for (i in 1..4) {
            db.presensiDao().insert(
                PresensiEntity(
                    magangId = magangId,
                    tanggal = today.minusDays(i.toLong()).toString(),
                    jamHadir = jamHadir[i - 1],
                    lokasi = lokasi
                )
            )
        }

        // Logbook 3 hari terakhir, satu entri per tanggal
        val kegiatan = listOf(
            "Riset kompetitor industri edutech dan analisis strategi penetapan harga pasar untuk program B2B serta menyiapkan ringkasan presentasi tim.",
            "Penyusunan proposal penawaran kemitraan B2B untuk program akselerasi.",
            "Briefing mingguan bersama supervisor divisi bisnis dan evaluasi leads."
        )
        for (i in 1..3) {
            db.logbookDao().insert(
                LogbookEntity(
                    magangId = magangId,
                    tanggal = today.minusDays(i.toLong()).toString(),
                    deskripsi = kegiatan[i - 1],
                    jamMasuk = "08:00",
                    jamKeluar = "17:00"
                )
            )
        }

        // Laporan akhir, status review dosen dan mitra masih Menunggu (nilai bawaan)
        db.laporanDao().insert(
            LaporanEntity(
                magangId = magangId,
                judul = "Laporan Akhir Magang",
                filePath = "seed/laporan_dummy.pdf",   // file dummy, belum ada isinya
                tglUnggah = System.currentTimeMillis()
            )
        )
    }

    // Contoh untuk Menu Bimbingan dan Menu Penilaian dosen.
    // Tanggal dihitung dari hari ini supaya semua kasus selalu cocok, kapan pun app dijalankan.
    // Semua lowongan di sini sudah lewat batas daftar, jadi tidak muncul di daftar Lowongan mahasiswa.
    private suspend fun seedBimbinganContoh(db: AppDatabase, akun: IdAkun) {
        val today = LocalDate.now()

        fun lowongan(
            mitraId: Long,
            posisi: String,
            divisi: String,
            mulai: LocalDate,
            selesai: LocalDate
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
            pembimbingLapangan = "Pembimbing Contoh"
        )

        val dao = db.lowonganDao()
        // Sedang berjalan
        val lowonganBerjalan1 = dao.insert(lowongan(akun.mitra1, "Software Engineer Intern", "Engineering", today.minusDays(30), today.plusDays(30)))
        val lowonganBerjalan2 = dao.insert(lowongan(akun.mitra2, "Content Designer Intern", "Desain", today.minusDays(30), today.plusDays(30)))
        // Selesai 3 hari lalu (masih dalam batas unggah laporan dan jendela nilai)
        val lowonganSelesai = dao.insert(lowongan(akun.mitra1, "QA Intern", "Quality", today.minusDays(90), today.minusDays(3)))
        // Selesai 20 hari lalu (lewat batas unggah 7 hari dan jendela nilai 14 hari)
        val lowonganLewat = dao.insert(lowongan(akun.mitra2, "Support Intern", "Layanan", today.minusDays(120), today.minusDays(20)))
        // Belum mulai
        val lowonganBelumMulai = dao.insert(lowongan(akun.mitra1, "Data Entry Intern", "Operasional", today.plusDays(10), today.plusDays(70)))

        // Aktif (belum ada laporan): Dimas, Siti, Putri, Fajar
        tambahMagangContoh(db, akun.dosen, lowonganBerjalan1, "Dimas Pratama", "231402078", "Teknologi Informasi")
        tambahMagangContoh(db, akun.dosen, lowonganBerjalan2, "Siti Nurhaliza", "231401012", "Sistem Informasi")
        tambahMagangContoh(db, akun.dosen, lowonganBerjalan2, "Putri Anjani", "231403033", "Teknologi Informasi")
        tambahMagangContoh(db, akun.dosen, lowonganBerjalan2, "Fajar Ramadhan", "231402089", "Teknologi Informasi")

        // Perlu Dinilai: laporan sudah ada, satu masih berjalan, satu sudah selesai 3 hari lalu
        val magangAulia = tambahMagangContoh(db, akun.dosen, lowonganBerjalan1, "Aulia Rahma", "231402045", "Teknologi Informasi")
        tambahLaporanContoh(db, magangAulia)
        val magangRizky = tambahMagangContoh(db, akun.dosen, lowonganSelesai, "Rizky Hakim", "231402101", "Teknologi Informasi")
        tambahLaporanContoh(db, magangRizky)

        // Menunggu Laporan: selesai 3 hari lalu, belum unggah laporan
        tambahMagangContoh(db, akun.dosen, lowonganSelesai, "Maya Sari", "231402115", "Teknologi Informasi")

        // Ditutup: selesai 20 hari lalu, laporan ada tapi tidak sempat dinilai
        val magangTono = tambahMagangContoh(db, akun.dosen, lowonganLewat, "Tono Prakoso", "231402120", "Teknologi Informasi")
        tambahLaporanContoh(db, magangTono)

        // Belum Mulai
        tambahMagangContoh(db, akun.dosen, lowonganBelumMulai, "Hendra Wijaya", "231402110", "Teknologi Informasi")

        // Tuntas: Alam (dari seedMagang, sudah punya nilai dosen dan mitra)
    }

    private suspend fun tambahLaporanContoh(db: AppDatabase, magangId: Long) {
        db.laporanDao().insert(
            LaporanEntity(
                magangId = magangId,
                judul = "Laporan Akhir Magang",
                filePath = "seed/laporan_dummy.pdf",
                tglUnggah = System.currentTimeMillis()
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
    ): Long {
        val sekarang = System.currentTimeMillis()
        val hari = 24L * 60 * 60 * 1000

        val userId = buatUser(db, Role.MAHASISWA, nim)
        db.mahasiswaDao().insert(
            MahasiswaEntity(
                userId = userId,
                nama = nama,
                nim = nim,
                prodi = prodi,
                fakultas = "Ilmu Komputer dan Teknologi Informasi",
                telepon = "0812${nim.takeLast(8)}",
                email = "${nama.lowercase().replace(" ", ".")}@students.kampus.ac.id",
                dosenId = dosenId
            )
        )
        val lamaranId = db.lamaranDao().insert(
            LamaranEntity(
                mahasiswaId = userId,
                lowonganId = lowonganId,
                tglKirim = sekarang - 45 * hari,
                status = StatusLamaran.DIKONFIRMASI,
                tglDiterima = sekarang - 40 * hari,
                telepon = "0812${nim.takeLast(8)}",
                cvPath = "seed/cv_dummy.pdf"
            )
        )
        return db.magangDao().insert(
            MagangEntity(
                lamaranId = lamaranId,
                mahasiswaId = userId,
                lowonganId = lowonganId,
                dosenId = dosenId
            )
        )
    }
}