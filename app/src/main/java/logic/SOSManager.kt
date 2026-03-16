package com.example.resq.logic

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.telephony.SmsManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.maps.model.LatLng
import okhttp3.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.*

data class PlaceItem(
    val name: String,
    val latLng: LatLng,
    val distance: Double,
    val phone: String = ""  // "" = ไม่มีเบอร์จาก OSM → SafePlaceScreen จะ fallback ตามประเภทสถานที่
)

class SOSManager(private val context: Context) {

    private val CACHE_VERSION = 2  // เพิ่มทุกครั้งที่ format ข้อมูลเปลี่ยน
    private val prefs: SharedPreferences = context.getSharedPreferences("ResQ_PlaceCache_v$CACHE_VERSION", Context.MODE_PRIVATE)
    private val CACHE_TTL_MS = 5 * 60 * 1000L  // cache 5 นาที

    companion object {
        // Singleton OkHttpClient — reuse connection pool ทุก request
        private val httpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .build()
        }
    }

    private fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return r * (2 * atan2(sqrt(a), sqrt(1 - a)))
    }

    // --- Cache helpers ---
    private fun cacheKey(category: String, lat: Double, lng: Double): String {
        // round ทศนิยม 2 ตำแหน่ง (~1km) เพื่อให้ cache hit เมื่อขยับเล็กน้อย
        val roundLat = Math.round(lat * 100).toDouble() / 100
        val roundLng = Math.round(lng * 100).toDouble() / 100
        return "cache_${category}_${roundLat}_${roundLng}"
    }

    private fun readCache(key: String): List<PlaceItem>? {
        val ts = prefs.getLong("${key}_ts", 0L)
        if (System.currentTimeMillis() - ts > CACHE_TTL_MS) return null
        val json = prefs.getString(key, null) ?: return null
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                PlaceItem(
                    name     = o.getString("name"),
                    latLng   = LatLng(o.getDouble("lat"), o.getDouble("lng")),
                    distance = o.getDouble("dist"),
                    phone    = o.getString("phone")
                )
            }
        } catch (e: Exception) { null }
    }

    private fun writeCache(key: String, places: List<PlaceItem>) {
        val arr = JSONArray()
        places.forEach { p ->
            arr.put(JSONObject().apply {
                put("name",  p.name)
                put("lat",   p.latLng.latitude)
                put("lng",   p.latLng.longitude)
                put("dist",  p.distance)
                put("phone", p.phone)
            })
        }
        prefs.edit()
            .putString(key, arr.toString())
            .putLong("${key}_ts", System.currentTimeMillis())
            .apply()
    }

    fun sendSmsToEmergencyContact(phoneNumber: String, lat: Double, lng: Double,
                                   bloodType: String = "ไม่ระบุ", medicalNotes: String = "ไม่มีข้อมูล",
                                   onSent: ((success: Boolean) -> Unit)? = null) {
        if (phoneNumber.isBlank()) return
        try {
            val mapsUrl = "https://www.google.com/maps?q=$lat,$lng"
            val message = "🚨 [ResQ SOS] ขอความช่วยเหลือ! ตำแหน่ง: $mapsUrl เลือด: $bloodType ประวัติ: $medicalNotes"
            val smsManager: SmsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                context.getSystemService(SmsManager::class.java)
            else @Suppress("DEPRECATION") SmsManager.getDefault()

            val action = "SMS_SENT_${phoneNumber}_${System.currentTimeMillis()}"
            val sentPI = PendingIntent.getBroadcast(context, 0,
                Intent(action), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT)

            // รับผล sent
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context, intent: Intent) {
                    val success = resultCode == android.app.Activity.RESULT_OK
                    Log.d("SOS_DEBUG", "SMS to $phoneNumber: ${if (success) "สำเร็จ" else "ล้มเหลว ($resultCode)"}")
                    onSent?.invoke(success)
                    ctx.unregisterReceiver(this)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                context.registerReceiver(receiver, IntentFilter(action), Context.RECEIVER_NOT_EXPORTED)
            else
                context.registerReceiver(receiver, IntentFilter(action))

            val parts = smsManager.divideMessage(message)
            val sentList = ArrayList(parts.map { sentPI })
            smsManager.sendMultipartTextMessage(phoneNumber, null, parts, sentList, null)
        } catch (e: Exception) {
            Log.e("SOS_DEBUG", "SMS Error: ${e.message}")
            onSent?.invoke(false)
        }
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
                    val phone = top.phone.ifBlank { "1669" }
                    onResult(top.name, phone, top.latLng.latitude, top.latLng.longitude)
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

    // ⚙️ ฟังก์ชันหลัก
    fun fetchNearbyPlaces(
        category: String,
        userLat: Double,
        userLng: Double,
        isMultiple: Boolean = false,
        onResult: (List<PlaceItem>) -> Unit
    ) {
        // 1. คืน cache ทันทีถ้ายังไม่หมดอายุ
        val key = cacheKey(category, userLat, userLng)
        val cached = readCache(key)
        if (cached != null) {
            Handler(Looper.getMainLooper()).post { onResult(cached) }
            return
        }

        // 2. ยิง API — ใช้ nwr แทน node+way+relation (1 block ลด overhead)
        //    out center 100 จำกัด 100 results, qt เรียงแบบ quadtile (เร็วกว่า sort ฝั่ง server)
        val operator = if (isMultiple) "~" else "="
        val query = """
            [out:json][timeout:20];
            nwr["amenity"$operator"$category"](around:5000,$userLat,$userLng);
            out center 100 qt;
        """.trimIndent()

        val url = "https://overpass-api.de/api/interpreter?data=${URLEncoder.encode(query, "UTF-8")}"
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "ResQ-App-v2")
            .build()

        httpClient.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                // คืน cache เก่า (ถ้ามี) แม้หมดอายุแล้วดีกว่าไม่มีอะไร
                val stale = prefs.getString(key, null)
                val fallback = if (stale != null) readCacheRaw(stale, userLat, userLng) else emptyList()
                Handler(Looper.getMainLooper()).post { onResult(fallback) }
            }

            override fun onResponse(call: Call, response: Response) {
                val responseData = response.body?.string() ?: ""
                val foundPlaces = mutableListOf<PlaceItem>()
                try {
                    val elements = JSONObject(responseData).optJSONArray("elements")
                    if (elements != null) {
                        for (i in 0 until elements.length()) {
                            val item = elements.getJSONObject(i)
                            val tags = item.optJSONObject("tags")

                            val nameTh   = tags?.optString("name:th")
                            val nameMain = tags?.optString("name")
                            val finalName = when {
                                !nameTh.isNullOrBlank()   -> nameTh
                                !nameMain.isNullOrBlank() -> nameMain
                                else -> "จุดช่วยเหลือ"
                            }

                            val hLat = if (item.has("lat")) item.getDouble("lat")
                                       else item.optJSONObject("center")?.optDouble("lat") ?: 0.0
                            val hLng = if (item.has("lon")) item.getDouble("lon")
                                       else item.optJSONObject("center")?.optDouble("lon") ?: 0.0

                            if (hLat != 0.0) {
                                var phone = tags?.optString("phone") ?: tags?.optString("contact:phone") ?: ""
                                phone = phone.split(",")[0].split(";")[0].trim()
                                val hasPlus = phone.startsWith("+")
                                phone = phone.replace(Regex("[^0-9]"), "")
                                if (hasPlus) phone = "+$phone"
                                if (phone.replace("+", "").length < 3) phone = "1669"

                                foundPlaces.add(PlaceItem(finalName, LatLng(hLat, hLng),
                                    calculateDistance(userLat, userLng, hLat, hLng), phone))
                            }
                        }
                    }
                    val sorted = foundPlaces.sortedBy { it.distance }
                    writeCache(key, sorted)
                    Handler(Looper.getMainLooper()).post { onResult(sorted) }
                } catch (e: Exception) {
                    Handler(Looper.getMainLooper()).post { onResult(emptyList()) }
                }
            }
        })
    }

    private fun readCacheRaw(json: String, userLat: Double, userLng: Double): List<PlaceItem> {
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                PlaceItem(o.getString("name"), LatLng(o.getDouble("lat"), o.getDouble("lng")),
                    o.getDouble("dist"), o.getString("phone"))
            }
        } catch (e: Exception) { emptyList() }
    }
}