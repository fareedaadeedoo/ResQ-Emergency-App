package com.example.resq.logic

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.*
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.resq.MainActivity
// แก้ไขการ Import Firebase ให้ถูกต้องตาม Dependency
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import java.text.SimpleDateFormat
import java.util.*

// หมายเหตุ: ต้องมั่นใจว่าในโฟลเดอร์ logic มีไฟล์ SettingsManager, SOSManager และ LocationHelper อยู่ด้วยนะครับ
// ถ้าไม่มี 3 ไฟล์นี้ ตัวแปรด้านล่างจะแดงแน่นอน

class HiddenSos : Service() {
    private lateinit var settingsManager: SettingsManager
    private lateinit var sosManager: SOSManager
    private lateinit var locationHelper: LocationHelper
    private val CHANNEL_ID = "HIDDEN_SOS_CHANNEL"

    override fun onCreate() {
        super.onCreate()
        settingsManager = SettingsManager(this)
        sosManager = SOSManager(this)
        locationHelper = LocationHelper(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "TRIGGER_SOS") {
            Log.d("HiddenSos", "SOS Triggered!")
            locationHelper.fetchCurrentLocation { _ ->
                triggerSosLogic()
            }
        }
        return START_STICKY
    }

    private fun triggerSosLogic() {
        // เช็คการ Login
        val auth = FirebaseAuth.getInstance()
        val user = auth.currentUser

        if (user == null) {
            Log.e("HiddenSos", "User not logged in!")
            return
        }

        val lat = locationHelper.lastLocation?.latitude ?: 0.0
        val lng = locationHelper.lastLocation?.longitude ?: 0.0

        val realName = settingsManager.getUserName()
        val realBlood = settingsManager.getUserBlood()
        val realMedicalInfo = settingsManager.getMedicalInfo()

        val dateFolder = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val timeKey = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

        val alertData = mapOf(
            "uid" to user.uid,
            "userName" to realName,
            "status" to "HIDDEN_SOS_ACTIVATED",
            "medicalInfo" to realMedicalInfo,
            "location" to mapOf("lat" to lat, "lng" to lng),
            "timestamp" to ServerValue.TIMESTAMP
        )

        // เรียก Database
        FirebaseDatabase.getInstance().getReference("emergency_alerts")
            .child(dateFolder).child(timeKey).setValue(alertData)

        val contacts = settingsManager.getEmergencyContacts()
        contacts.forEach { contact ->
            if (contact.second.isNotEmpty()) {
                sosManager.sendSmsToEmergencyContact(
                    contact.second, lat, lng, realBlood, realMedicalInfo
                )
            }
        }

        showEmergencyNotification()

        // ระบบสั่น
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(500)
        }
    }

    private fun showEmergencyNotification() {
        val notificationIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(this, 0, notificationIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("🚨 ส่งสัญญาณขอความช่วยเหลือแล้ว")
            .setContentText("ระบบส่งตำแหน่งและข้อมูลของคุณให้ผู้ติดต่อแล้ว")
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setFullScreenIntent(pendingIntent, true)
            .setAutoCancel(true)
            .build()

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(1001, notification)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "Emergency Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "แจ้งเตือนเหตุฉุกเฉิน"
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}