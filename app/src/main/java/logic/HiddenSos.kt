package com.example.resq.logic

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.*
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationCompat
import com.example.resq.MainActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import java.text.SimpleDateFormat
import java.util.*

class HiddenSos : Service() {
    private lateinit var settingsManager: SettingsManager
    private lateinit var sosManager: SOSManager
    private lateinit var locationHelper: LocationHelper
    private val CHANNEL_ID = "HIDDEN_SOS_CHANNEL"

    private var speechRecognizer: SpeechRecognizer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var isListening = false

    override fun onCreate() {
        super.onCreate()
        settingsManager = SettingsManager(this)
        sosManager = SOSManager(this)
        locationHelper = LocationHelper(this)
        createNotificationChannel()
        startForeground(1003, createStickyNotification())
    }

    private fun createStickyNotification(): android.app.Notification {
        return androidx.core.app.NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("ResQ Guard")
            .setContentText("ระบบแจ้งเหตุลับกำลังทำงาน")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setOngoing(true)
            .build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            "TRIGGER_SOS" -> {
                Log.d("HiddenSos", "SOS Triggered!")
                locationHelper.fetchCurrentLocation { _ -> triggerSosLogic() }
            }
            "START_VOICE_LISTEN" -> startVoiceListening()
            "STOP_VOICE_LISTEN"  -> stopVoiceListening()
        }
        return START_STICKY
    }

    // --- Voice Command: เริ่มฟัง ---
    private fun startVoiceListening() {
        if (!settingsManager.isHiddenVoiceEnabled) return
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Log.w("HiddenSos", "Speech recognition ไม่รองรับในอุปกรณ์นี้")
            return
        }
        // เช็ค RECORD_AUDIO permission — ถ้าไม่มีแจ้ง notification แทน crash เงียบ
        if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            showPermissionNotification()
            return
        }
        if (isListening) return

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this)
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val secretCmd = settingsManager.secretVoiceCommand.lowercase().trim()
                val detected = matches?.any { it.lowercase().contains(secretCmd) } == true
                if (detected) {
                    Log.d("HiddenSos", "คำสั่งเสียงลับตรงกัน: $secretCmd")
                    locationHelper.fetchCurrentLocation { _ -> triggerSosLogic() }
                }
                // ฟังซ้ำอย่างต่อเนื่อง
                scheduleRestart()
            }

            override fun onError(error: Int) {
                Log.w("HiddenSos", "Voice error: $error")
                scheduleRestart()
            }

            override fun onReadyForSpeech(params: Bundle?) { isListening = true }
            override fun onEndOfSpeech() { isListening = false }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val listenIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "th-TH")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
        }
        speechRecognizer?.startListening(listenIntent)
    }

    private fun scheduleRestart() {
        isListening = false
        if (settingsManager.isHiddenVoiceEnabled) {
            handler.postDelayed({ startVoiceListening() }, 1500)
        }
    }

    private fun stopVoiceListening() {
        handler.removeCallbacksAndMessages(null)
        speechRecognizer?.destroy()
        speechRecognizer = null
        isListening = false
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
        if (contacts.isEmpty() || contacts.all { it.second.isBlank() }) {
            sosManager.sendSmsToEmergencyContact("1669", lat, lng, realBlood, realMedicalInfo)
        } else {
            contacts.forEach { contact ->
                if (contact.second.isNotEmpty()) {
                    sosManager.sendSmsToEmergencyContact(
                        contact.second, lat, lng, realBlood, realMedicalInfo
                    )
                }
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

    private fun showPermissionNotification() {
        val intent = Intent(this, MainActivity::class.java)
        val pending = PendingIntent.getActivity(this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("คำสั่งเสียงลับใช้งานไม่ได้")
            .setContentText("กรุณาอนุญาต Microphone ใน App Settings เพื่อเปิดใช้งาน")
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .notify(1002, notification)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        stopVoiceListening()
        super.onDestroy()
    }
}