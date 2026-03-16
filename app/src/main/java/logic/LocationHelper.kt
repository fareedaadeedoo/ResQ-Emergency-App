package com.example.resq.logic

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.os.Looper
import com.google.android.gms.location.*
import com.google.android.gms.tasks.CancellationTokenSource
import java.util.Locale

class LocationHelper(private val context: Context) {
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
    var lastLocation: Location? = null
    private var locationCallback: LocationCallback? = null

    // 1. 🟢 ระบบดึงพิกัดต่อเนื่อง (สำหรับโชว์ในหน้า SOS ให้ตัวเลขขยับตามการเดิน)
    @SuppressLint("MissingPermission")
    fun startLocationUpdates(onLocationResult: (String) -> Unit) {
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000)
            .setWaitForAccurateLocation(false)
            .setMinUpdateIntervalMillis(3000)
            .build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                val location = locationResult.lastLocation ?: return
                lastLocation = location
                convertToAddress(location, onLocationResult)
            }
        }

        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            locationCallback!!,
            Looper.getMainLooper()
        )
    }

    // 2. 🔵 ระบบดึงพิกัดครั้งเดียว (สำหรับ AutoSosService หรือปุ่มกด SOS)
    @SuppressLint("MissingPermission")
    fun fetchCurrentLocation(onLocationResult: (String) -> Unit) {
        val cts = CancellationTokenSource()
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
            .addOnSuccessListener { location: Location? ->
                if (location != null) {
                    lastLocation = location
                    convertToAddress(location, onLocationResult)
                } else {
                    onLocationResult("ไม่สามารถระบุตำแหน่งได้")
                }
            }
            .addOnFailureListener {
                onLocationResult("เกิดข้อผิดพลาดในการดึงตำแหน่ง")
            }
    }

    // 3. 🔴 หยุดการอัปเดตเพื่อประหยัดแบตเตอรี่
    fun stopLocationUpdates() {
        locationCallback?.let {
            fusedLocationClient.removeLocationUpdates(it)
            locationCallback = null
        }
    }

    // 4. 🟡 ฟังก์ชันแปลง Lat/Lng เป็นที่อยู่ภาษาไทย
    private fun convertToAddress(location: Location, onResult: (String) -> Unit) {
        try {
            val geocoder = Geocoder(context, Locale("th", "TH"))
            // ใน Android เวอร์ชันใหม่ๆ แนะนำให้เช็ค Geocoder.isPresent()
            val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
            if (!addresses.isNullOrEmpty()) {
                val address = addresses[0]
                val fullAddress = address.getAddressLine(0) ?: "พิกัด: ${location.latitude}, ${location.longitude}"
                onResult(fullAddress)
            } else {
                onResult("พิกัด: ${location.latitude}, ${location.longitude}")
            }
        } catch (e: Exception) {
            onResult("พิกัด: ${location.latitude}, ${location.longitude}")
        }
    }
}