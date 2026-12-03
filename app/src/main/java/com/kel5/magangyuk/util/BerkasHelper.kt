package com.kel5.magangyuk.util

import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File

// Membuka dan mengunduh file yang tersimpan di penyimpanan internal app
object BerkasHelper {

    enum class Hasil { BERHASIL, TIDAK_ADA, TIDAK_ADA_APLIKASI, GAGAL }

    // Lihat: buka file lewat aplikasi lain (PDF viewer, galeri).
    // Aplikasi lain tidak boleh membaca penyimpanan internal kita langsung,
    // jadi FileProvider membuat alamat (URI) sementara yang boleh dibaca.
    fun lihat(context: Context, path: String): Hasil {
        val file = File(path)
        // Data seed hanya punya nama file palsu, jadi file aslinya tidak ada
        if (!file.exists()) return Hasil.TIDAK_ADA

        val uri = FileProvider.getUriForFile(
            context, "${context.packageName}.fileprovider", file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeDari(file))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            Hasil.BERHASIL
        } catch (e: ActivityNotFoundException) {
            // Tidak ada aplikasi yang bisa membuka jenis file ini
            Hasil.TIDAK_ADA_APLIKASI
        }
    }

    // Unduh: salin file ke folder Download di HP lewat MediaStore.
    // Android 10 ke atas tidak butuh izin penyimpanan untuk cara ini.
    fun unduh(context: Context, path: String): Hasil {
        val file = File(path)
        if (!file.exists()) return Hasil.TIDAK_ADA
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return Hasil.GAGAL

        return try {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, file.name)
                put(MediaStore.Downloads.MIME_TYPE, mimeDari(file))
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return Hasil.GAGAL
            resolver.openOutputStream(uri)?.use { keluar ->
                file.inputStream().use { masuk -> masuk.copyTo(keluar) }
            }
            Hasil.BERHASIL
        } catch (e: Exception) {
            Hasil.GAGAL
        }
    }

    // Jenis file ditebak dari ekstensinya
    private fun mimeDari(file: File): String = when (file.extension.lowercase()) {
        "pdf" -> "application/pdf"
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        else -> "*/*"
    }
}