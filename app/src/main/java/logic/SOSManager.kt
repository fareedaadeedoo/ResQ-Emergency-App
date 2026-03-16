package com.example.resq.logic

import android.content.Context
import android.telephony.SmsManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.maps.model.LatLng
import okhttp3.*
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import kotlin.math.*

data class PlaceItem(
    val name: String,
    val latLng: LatLng,
    val distance: Double,
    val phone: String = "1669"
)

class SOSManager(private val context: Context) {

    private fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return r * (2 * atan2(sqrt(a), sqrt(1 - a)))
    }

    fun sendSmsToEmergencyContact(phoneNumber: String, lat: Double, lng: Double, bloodType: String = "ไม่ระบุ", medicalNotes: String = "ไม่มีข้อมูล") {
        if (phoneNumber.isBlank()) return
        try {
            val mapsUrl = "https://www.google.com/maps?q=$lat,$lng"
            val message = "🚨 [ResQ SOS] ขอความช่วยเหลือ! ตำแหน่ง: $mapsUrl เลือด: $bloodType ประวัติ: $medicalNotes"
            val smsManager: SmsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(SmsManager::class.java)
            } else { @Suppress("DEPRECATION") SmsManager.getDefault() }

            val parts = smsManager.divideMessage(message)
            smsManager.sendMultipartTextMessage(phoneNumber, null, parts, null, null)
        } catch (e: Exception) { Log.e("SOS_DEBUG", "SMS Error: ${e.message}") }
    }

    // ✨ [แก้ไขจุดนี้] เรียกใช้ fetchNearbyPlaces แบบระบุชื่อ Parameter ให้ชัดเจน
    fun fetchNearestHospitalOSM(userLat: Double, userLng: Double, onResult: (String, String, Double, Double) -> Unit) {
        fetchNearbyPlaces(
            category = "hospital",
            userLat = userLat,
            userLng = userLng,
            isMultiple = false,
            onResult = { places ->
                if (places.isNotEmpty()) {
                    val top = places[0]
                    onResult(top.name, top.phone, top.latLng.latitude, top.latLng.longitude)
                } else {
                    onResult("ไม่พบโรงพยาบาลใกล้เคียง", "1669", 0.0, 0.0)
                }
            }
        )
    }

    fun fetchAllSafePlaces(userLat: Double, userLng: Double, onResult: (List<PlaceItem>) -> Unit) {
        fetchNearbyPlaces(
            category = "hospital|police|townhall|fire_station",
            userLat = userLat,
            userLng = userLng,
            isMultiple = true,
            onResult = onResult
        )
    }

    // ⚙️ ฟังก์ชันหลัก (จัดลำดับ Parameter ใหม่ให้ Lambda อยู่ท้ายสุด)
    fun fetchNearbyPlaces(
        category: String,
        userLat: Double,
        userLng: Double,
        isMultiple: Boolean = false,
        onResult: (List<PlaceItem>) -> Unit
    ) {
        val client = OkHttpClient()
        val operator = if (isMultiple) "~" else "="
        val query = """
            [out:json][timeout:15];
            (node["amenity"$operator"$category"](around:15000,$userLat,$userLng);
             way["amenity"$operator"$category"](around:15000,$userLat,$userLng);
             relation["amenity"$operator"$category"](around:15000,$userLat,$userLng););
            out center;
        """.trimIndent()

        val url = "https://overpass-api.de/api/interpreter?data=${URLEncoder.encode(query, "UTF-8")}"
        val request = Request.Builder().url(url).header("User-Agent", "ResQ-App-v2").build()

        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                Handler(Looper.getMainLooper()).post { onResult(emptyList()) }
            }

            override fun onResponse(call: Call, response: Response) {
                val responseData = response.body?.string() ?: ""
                val foundPlaces = mutableListOf<PlaceItem>()
                try {
                    val json = JSONObject(responseData)
                    val elements = json.optJSONArray("elements")
                    if (elements != null) {
                        for (i in 0 until elements.length()) {
                            val item = elements.getJSONObject(i)
                            val tags = item.optJSONObject("tags")

                            val nameTh = tags?.optString("name:th")
                            val nameMain = tags?.optString("name")
                            val finalName = when {
                                !nameTh.isNullOrBlank() -> nameTh
                                !nameMain.isNullOrBlank() -> nameMain
                                else -> "จุดช่วยเหลือ"
                            }

                            val hLat = if (item.has("lat")) item.getDouble("lat") else item.optJSONObject("center")?.optDouble("lat") ?: 0.0
                            val hLng = if (item.has("lon")) item.getDouble("lon") else item.optJSONObject("center")?.optDouble("lon") ?: 0.0

                            if (hLat != 0.0) {
                                var phone = tags?.optString("phone") ?: tags?.optString("contact:phone") ?: "1669"
                                phone = phone.split(",")[0].split(";")[0].replace(Regex("[^0-9]"), "")
                                if (phone.length < 3) phone = "1669"

                                val dist = calculateDistance(userLat, userLng, hLat, hLng)
                                foundPlaces.add(PlaceItem(finalName, LatLng(hLat, hLng), dist, phone))
                            }
                        }
                    }
                    Handler(Looper.getMainLooper()).post {
                        onResult(foundPlaces.sortedBy { it.distance })
                    }
                } catch (e: Exception) {
                    Handler(Looper.getMainLooper()).post { onResult(emptyList()) }
                }
            }
        })
    }
}