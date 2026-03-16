package com.example.resq.logic

import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import org.json.JSONArray
import org.json.JSONObject

class SettingsManager(private val context: Context) {
    private val sharedPref = context.getSharedPreferences("ResQ_Medical_Prefs", Context.MODE_PRIVATE)
    private val database = FirebaseDatabase.getInstance().getReference("users")
    private val auth = FirebaseAuth.getInstance()

    // --- ส่วนจัดการ Auto SOS ---
    var isAutoSosEnabled: Boolean
        get() = sharedPref.getBoolean("auto_sos_enabled", false)
        private set(value) = sharedPref.edit().putBoolean("auto_sos_enabled", value).apply()

    fun setAutoSos(enabled: Boolean) {
        isAutoSosEnabled = enabled
        val intent = Intent(context, AutoSosService::class.java)
        if (enabled) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
            else context.startService(intent)
        } else {
            context.stopService(intent)
        }
    }

    // --- 🤫 ส่วนจัดการ Hidden SOS ---
    var isHiddenVolumeEnabled: Boolean
        get() = sharedPref.getBoolean("hidden_volume_enabled", false)
        set(value) = sharedPref.edit().putBoolean("hidden_volume_enabled", value).apply()

    var isHiddenVoiceEnabled: Boolean
        get() = sharedPref.getBoolean("hidden_voice_enabled", false)
        set(value) {
            sharedPref.edit().putBoolean("hidden_voice_enabled", value).apply()
            updateHiddenSosService(value)
        }

    var secretVoiceCommand: String
        get() = sharedPref.getString("secret_voice_command", "ช่วยด้วย") ?: "ช่วยด้วย"
        set(value) = sharedPref.edit().putString("secret_voice_command", value).apply()

    // บันทึกเฉพาะ SharedPrefs โดยไม่ start/stop service (ใช้ใน LaunchedEffect sync)
    fun saveHiddenVoiceEnabledLocal(value: Boolean) {
        sharedPref.edit().putBoolean("hidden_voice_enabled", value).apply()
    }

    private fun updateHiddenSosService(enabled: Boolean) {
        val intent = Intent(context, HiddenSos::class.java)
        if (enabled) {
            context.startService(intent)
            context.startService(Intent(context, HiddenSos::class.java).apply { action = "START_VOICE_LISTEN" })
        } else {
            context.startService(Intent(context, HiddenSos::class.java).apply { action = "STOP_VOICE_LISTEN" })
        }
    }

    // --- 🌟 ส่วนบันทึกโปรไฟล์และ Sync Cloud ---
    fun saveProfile(name: String, blood: String, medical: String, contacts: List<Pair<String, String>>) {
        // 1. บันทึกลงเครื่อง (Local Cache)
        val contactsArray = JSONArray()
        contacts.forEach { (cName, cPhone) ->
            val obj = JSONObject().apply {
                put("name", cName); put("phone", cPhone)
            }
            contactsArray.put(obj)
        }

        sharedPref.edit().apply {
            putString("user_name", name)
            putString("user_blood", blood)
            putString("medical_info", medical)
            putString("emergency_contacts", contactsArray.toString())
            // ✨ บันทึกสถานะสวิตช์ลงเครื่องด้วยทุกครั้งที่เซฟโปรไฟล์
            putBoolean("hidden_volume_enabled", isHiddenVolumeEnabled)
            putBoolean("hidden_voice_enabled", isHiddenVoiceEnabled)
            apply()
        }

        // 2. บันทึกลง Cloud (Firebase)
        val userId = auth.currentUser?.uid
        if (userId != null) {
            val userMap = mapOf(
                "name" to name,
                "bloodType" to blood,
                "medicalInfo" to medical,
                "emergencyContacts" to contacts.map { mapOf("name" to it.first, "phone" to it.second) },
                "autoSosEnabled" to isAutoSosEnabled,
                "hiddenVolumeEnabled" to isHiddenVolumeEnabled,
                "hiddenVoiceEnabled" to isHiddenVoiceEnabled,
                "secretVoiceCommand" to secretVoiceCommand,
                "lastUpdated" to ServerValue.TIMESTAMP
            )
            database.child(userId).updateChildren(userMap)
        }
    }

    // --- ส่วนดึงข้อมูล (Getters) ---
    fun getUserName() = sharedPref.getString("user_name", "") ?: ""
    fun getUserBlood() = sharedPref.getString("user_blood", "A") ?: "A"
    fun getMedicalInfo() = sharedPref.getString("medical_info", "") ?: ""

    fun getEmergencyContacts(): List<Pair<String, String>> {
        val json = sharedPref.getString("emergency_contacts", "[]") ?: "[]"
        val list = mutableListOf<Pair<String, String>>()
        try {
            val arr = JSONArray(json)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(obj.getString("name") to obj.getString("phone"))
            }
        } catch (e: Exception) { Log.e("SettingsManager", "Error parsing contacts") }
        return list
    }

    // ✅ ล้างข้อมูลในเครื่องเมื่อ Logout
    fun clearAllData() {
        sharedPref.edit().clear().apply()
        context.stopService(Intent(context, AutoSosService::class.java))
        context.stopService(Intent(context, HiddenSos::class.java))
    }

    // ✨ [ฟังก์ชันสำคัญ] ดึงข้อมูลจาก Firebase กลับมาลงเครื่องหลัง Login
    fun syncFromCloud(onComplete: () -> Unit = {}) {
        val userId = auth.currentUser?.uid ?: run { onComplete(); return }
        database.child(userId).get().addOnSuccessListener { snapshot ->
            if (snapshot.exists()) {
                val editor = sharedPref.edit()
                // ดึงข้อมูลพื้นฐาน
                editor.putString("user_name", snapshot.child("name").value?.toString() ?: "")
                editor.putString("user_blood", snapshot.child("bloodType").value?.toString() ?: "A")
                editor.putString("medical_info", snapshot.child("medicalInfo").value?.toString() ?: "")

                // ดึงสถานะ Hidden SOS และ Auto SOS
                val autoSosEnabled = snapshot.child("autoSosEnabled").getValue(Boolean::class.java) ?: false
                val volEnabled = snapshot.child("hiddenVolumeEnabled").getValue(Boolean::class.java) ?: false
                val voiceEnabled = snapshot.child("hiddenVoiceEnabled").getValue(Boolean::class.java) ?: false
                editor.putBoolean("auto_sos_enabled", autoSosEnabled)
                editor.putBoolean("hidden_volume_enabled", volEnabled)
                editor.putBoolean("hidden_voice_enabled", voiceEnabled)

                // ดึงคำสั่งเสียงลับ
                editor.putString("secret_voice_command", snapshot.child("secretVoiceCommand").value?.toString() ?: "ช่วยด้วย")

                // ดึงรายชื่อผู้ติดต่อ
                val cloudContacts = snapshot.child("emergencyContacts").children
                val contactsArray = JSONArray()
                cloudContacts.forEach { contactSnap ->
                    val obj = JSONObject().apply {
                        put("name", contactSnap.child("name").value?.toString() ?: "")
                        put("phone", contactSnap.child("phone").value?.toString() ?: "")
                    }
                    contactsArray.put(obj)
                }
                editor.putString("emergency_contacts", contactsArray.toString())

                editor.apply()
                Log.d("SettingsManager", "Sync จาก Cloud สำเร็จ!")
            }
            onComplete()
        }.addOnFailureListener {
            Log.e("SettingsManager", "Sync ล้มเหลว: ${it.message}")
            onComplete()
        }
    }
}