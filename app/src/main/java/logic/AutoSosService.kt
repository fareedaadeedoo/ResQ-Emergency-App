package com.example.resq.logic

import android.annotation.SuppressLint
import android.app.*
import android.content.*
import android.hardware.*
import android.os.*
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.sqrt

class AutoSosService : Service(), SensorEventListener {
    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private val IMPACT_THRESHOLD = 25.0f  // เพิ่มจาก 12 → 25 m/s² (~2.5G) ลด false positive
    private val COOLDOWN_MS = 3000L       // หลัง trigger ต้องรอ 3 วิก่อน detect ใหม่
    private var lastImpactTime = 0L
    private var isCountingDown = false
    private var countDownTimer: CountDownTimer? = null

    override fun onCreate() {
        super.onCreate()
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
        startForeground(99, createStickyNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "RESET_SOS_STATE") {
            countDownTimer?.cancel()
            isCountingDown = false
        }
        return START_STICKY
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_ACCELEROMETER && !isCountingDown) {
            val gForce = sqrt(event.values[0] * event.values[0] +
                    event.values[1] * event.values[1] +
                    event.values[2] * event.values[2])
            val now = System.currentTimeMillis()
            if (gForce > IMPACT_THRESHOLD && (now - lastImpactTime) > COOLDOWN_MS) {
                lastImpactTime = now
                showEmergencyPopUp()
            }
        }
    }

    @SuppressLint("NotificationPermission")
    private fun showEmergencyPopUp() {
        isCountingDown = true
        val channelId = "emergency_popup_channel"
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Emergency Alert", NotificationManager.IMPORTANCE_HIGH)
            notificationManager.createNotificationChannel(channel)
        }

        val cancelIntent = Intent(this, InnerSosReceiver::class.java).apply {
            action = "CANCEL_SOS_ACTION"
        }
        val cancelPendingIntent = PendingIntent.getBroadcast(
            this, 0, cancelIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("🚨 ตรวจพบแรงกระแทก!")
            .setContentText("ระบบจะส่ง SOS อัตโนมัติใน 10 วินาที")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "ยกเลิก", cancelPendingIntent)

        notificationManager.notify(100, builder.build())

        countDownTimer = object : CountDownTimer(10000, 1000) {
            override fun onTick(ms: Long) {
                builder.setContentText("กำลังส่ง SOS ใน ${ms / 1000} วินาที...")
                notificationManager.notify(100, builder.build())
            }
            override fun onFinish() {
                sendAutoSos()
                notificationManager.cancel(100)
                isCountingDown = false
            }
        }.start()
    }

    private fun sendAutoSos() {
        val user = FirebaseAuth.getInstance().currentUser ?: return
        val settingsManager = SettingsManager(this)
        val sosManager = SOSManager(this)
        val locationHelper = LocationHelper(this)

        // ✅ แก้ปัญหา Unresolved reference โดยดึงพิกัดจาก LocationHelper
        locationHelper.fetchCurrentLocation { address ->
            val currentLat = locationHelper.lastLocation?.latitude ?: 0.0
            val currentLng = locationHelper.lastLocation?.longitude ?: 0.0

            val dateFolder = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val timeKey = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

            FirebaseDatabase.getInstance().getReference("users").child(user.uid).get()
                .addOnSuccessListener { snapshot ->
                    val name = snapshot.child("name").value?.toString() ?: "ไม่ระบุ"
                    val blood = snapshot.child("bloodType").value?.toString() ?: "ไม่ระบุ"
                    val medical = snapshot.child("medicalInfo").value?.toString() ?: "ไม่มีข้อมูล"

                    val alertData = mapOf(
                        "uid" to user.uid,
                        "userName" to name,
                        "bloodType" to blood,
                        "medicalInfo" to medical,
                        "location" to mapOf("lat" to currentLat, "lng" to currentLng),
                        "address" to address,
                        "status" to "AUTO_CRASH_DETECTED",
                        "timestamp" to ServerValue.TIMESTAMP
                    )

                    FirebaseDatabase.getInstance().getReference("emergency_alerts")
                        .child(dateFolder).child(timeKey).setValue(alertData)

                    // ส่ง SMS
                    val contacts = settingsManager.getEmergencyContacts()
                    if (contacts.isEmpty()) {
                        sosManager.sendSmsToEmergencyContact("1669", currentLat, currentLng, blood, medical)
                    } else {
                        contacts.forEach { contact ->
                            if (contact.second.isNotEmpty()) {
                                sosManager.sendSmsToEmergencyContact(contact.second, currentLat, currentLng, blood, medical)
                            }
                        }
                    }

                    // ✅ แก้ไขปัญหาการสั่น (Vibrator) ให้รองรับทุกเวอร์ชัน
                    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                        vibratorManager.defaultVibrator
                    } else {
                        @Suppress("DEPRECATION")
                        getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vibrator.vibrate(VibrationEffect.createOneShot(1000, VibrationEffect.DEFAULT_AMPLITUDE))
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(1000)
                    }

                    Toast.makeText(this, "ส่ง SOS อัตโนมัติแล้ว", Toast.LENGTH_LONG).show()
                }
        }
    }

    private fun createStickyNotification(): Notification {
        val channelId = "auto_sos_service"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(channelId, "ResQ Guard", NotificationManager.IMPORTANCE_LOW))
        }
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("ResQ Active")
            .setContentText("ระบบตรวจจับอุบัติเหตุกำลังทำงาน")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setOngoing(true)
            .build()
    }

    override fun onBind(intent: Intent?) = null
    override fun onAccuracyChanged(s: Sensor?, a: Int) {}
    override fun onDestroy() {
        sensorManager.unregisterListener(this)
        countDownTimer?.cancel()
        super.onDestroy()
    }
}

class InnerSosReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == "CANCEL_SOS_ACTION") {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(100)

            val resetIntent = Intent(context, AutoSosService::class.java).apply {
                action = "RESET_SOS_STATE"
            }
            context.startService(resetIntent)
            Toast.makeText(context, "ยกเลิกการส่ง SOS แล้ว", Toast.LENGTH_SHORT).show()
        }
    }
}