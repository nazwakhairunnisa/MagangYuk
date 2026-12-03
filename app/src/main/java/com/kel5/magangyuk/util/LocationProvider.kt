package com.kel5.magangyuk.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale
import kotlin.coroutines.resume

// Hasil dibuat sealed class supaya ViewModel wajib menangani semua kemungkinan
sealed class HasilLokasi {
    data class Berhasil(val teks: String) : HasilLokasi()
    data object IzinDitolak : HasilLokasi()
    data object LokasiMati : HasilLokasi()
    data object Gagal : HasilLokasi()
}

class LocationProvider(private val context: Context) {

    // Fused Location Provider = "pintu tunggal" dari Google yang memilih sendiri
    // sumber terbaik (GPS, WiFi, sinyal seluler) untuk menebak posisi.
    private val fused = LocationServices.getFusedLocationProviderClient(context)

    // Izin boleh salah satu: FINE (akurat) atau COARSE (perkiraan)
    fun sudahDiizinkan(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED

    // Toggle "Lokasi" di pengaturan HP. LocationManagerCompat supaya aman di API 26-27.
    private fun lokasiAktif(): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return LocationManagerCompat.isLocationEnabled(lm)
    }

    suspend fun ambilLokasi(): HasilLokasi {
        if (!sudahDiizinkan()) return HasilLokasi.IzinDitolak
        if (!lokasiAktif()) return HasilLokasi.LokasiMati
        val lokasi = ambilKoordinat() ?: return HasilLokasi.Gagal
        return HasilLokasi.Berhasil(namaTempat(lokasi.latitude, lokasi.longitude))
    }

    // API Google memakai callback (listener)
    // coroutine berhenti menunggu sampai listener memanggil resume().
    // Izin sudah dicek di ambilLokasi(), jadi peringatan lint aman diabaikan.
    @SuppressLint("MissingPermission")
    private suspend fun ambilKoordinat(): Location? =
        suspendCancellableCoroutine { cont ->
            val token = CancellationTokenSource()
            // Kalau coroutine dibatalkan (user keluar layar), hentikan pencarian lokasi juga
            cont.invokeOnCancellation { token.cancel() }

            fused.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, token.token)
                .addOnSuccessListener { cont.resume(it) }   // it bisa null
                .addOnFailureListener { cont.resume(null) }
        }

    // Koordinat -> nama tempat. Kalau gagal (misal tidak ada internet), pakai koordinat.
    private suspend fun namaTempat(lat: Double, lng: Double): String =
        withContext(Dispatchers.IO) {   // Geocoder memblokir thread, jangan di main thread
            val koordinat = String.format(Locale.US, "%.5f, %.5f", lat, lng)
            if (!Geocoder.isPresent()) {
                koordinat
            } else {
                try {
                    @Suppress("DEPRECATION")   // versi sinkron, tetap jalan di semua API
                    val alamat = Geocoder(context, Locale.forLanguageTag("id-ID"))
                        .getFromLocation(lat, lng, 1)
                        ?.firstOrNull()
                    val teks = listOfNotNull(alamat?.thoroughfare, alamat?.subLocality, alamat?.locality)
                        .joinToString(", ")
                    teks.ifBlank { koordinat }
                } catch (e: IOException) {
                    koordinat
                }
            }
        }
}