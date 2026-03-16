package com.example.resq

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.resq.logic.*
import ui.*
import ui.theme.ResQTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : ComponentActivity() {

    private var volumeClickCount = 0
    private var lastClickTime: Long = 0

    //  ส่วนที่ 1: ตรวจจับการกดปุ่มลดเสียง 5 ครั้งเพื่อ Trigger SOS แบบลับ (Hidden SOS)
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val settingsManager = SettingsManager(this)
        if (settingsManager.isHiddenVolumeEnabled && keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            val currentTime = System.currentTimeMillis()
            if (currentTime - lastClickTime < 2000) volumeClickCount++ else volumeClickCount = 1
            lastClickTime = currentTime
            if (volumeClickCount >= 5) {
                // ส่ง Action ไปยัง Service เพื่อทำงานทันที
                startService(Intent(this, HiddenSos::class.java).apply { action = "TRIGGER_SOS" })
                volumeClickCount = 0
                Toast.makeText(this, "เปิดใช้งาน SOS แบบลับแล้ว", Toast.LENGTH_SHORT).show()
            }
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen() // แสดง Splash Screen ตอนเริ่มแอป
        super.onCreate(savedInstanceState)
        setContent {
            ResQTheme {
                val auth = remember { FirebaseAuth.getInstance() }
                var firebaseUser by remember { mutableStateOf(auth.currentUser) }

                //  ส่วนที่ 2: จัดการสถานะการเข้าสู่ระบบ (Login State)
                DisposableEffect(auth) {
                    val listener = FirebaseAuth.AuthStateListener { fb -> firebaseUser = fb.currentUser }
                    auth.addAuthStateListener(listener)
                    onDispose { auth.removeAuthStateListener(listener) }
                }

                var authScreen by remember { mutableStateOf("login") }

                if (firebaseUser == null) {
                    when (authScreen) {
                        "login" -> LoginScreen(
                            onLoginSuccess = { },
                            onNavigateToRegister = { authScreen = "register" }
                        )
                        "register" -> RegisterScreen(
                            onRegisterSuccess = { },
                            onBackToLogin = { authScreen = "login" }
                        )
                    }
                } else {
                    // เข้าสู่หน้าหลักของแอป
                    MainAppContent(auth, firebaseUser!!) { locationHelperRef ->
                        locationHelperRef.stopLocationUpdates()
                        auth.signOut()
                        firebaseUser = null
                    }
                }
            }
        }
    }

    @Composable
    fun MainAppContent(auth: FirebaseAuth, user: com.google.firebase.auth.FirebaseUser, onSignOut: (LocationHelper) -> Unit) {
        val context = LocalContext.current
        val userDb          = FirebaseDatabase.getInstance().getReference("users")
        val alertsDb        = FirebaseDatabase.getInstance().getReference("emergency_alerts")
        val settingsManager = remember { SettingsManager(context) }
        val locationHelper  = remember { LocationHelper(context) }
        val sosManager      = remember { SOSManager(context) }

        var currentAddress     by remember { mutableStateOf("กำลังรอพิกัด...") }
        var showHospitalDialog by remember { mutableStateOf(false) }
        var hospitalName       by remember { mutableStateOf("กำลังค้นหาโรงพยาบาล...") }
        var hospitalPhone      by remember { mutableStateOf("1669") }
        var hospitalLat        by remember { mutableDoubleStateOf(0.0) }
        var hospitalLng        by remember { mutableDoubleStateOf(0.0) }

        // พิกัดเริ่มต้น (Default: กรุงเทพฯ)
        var lastLat            by remember { mutableDoubleStateOf(13.7563) }
        var lastLng            by remember { mutableDoubleStateOf(100.5018) }
        var selectedTab        by remember { mutableIntStateOf(0) }

        val permissionLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { _ -> }

        // ส่วนที่ 3: ระบบอัปเดตตำแหน่ง (Location Updates) แบบ Real-time
        DisposableEffect(Unit) {
            locationHelper.startLocationUpdates { address ->
                currentAddress = address
                locationHelper.lastLocation?.let { loc ->
                    lastLat = loc.latitude
                    lastLng = loc.longitude
                }
            }
            onDispose {
                locationHelper.stopLocationUpdates()
            }
        }

        // ส่วนที่ 4: เริ่มต้นระบบความปลอดภัย (Permissions & Background Services)
        LaunchedEffect(Unit) {
            // ขอสิทธิ์การใช้งานที่จำเป็น
            val perms = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.SEND_SMS, Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) perms.add(Manifest.permission.POST_NOTIFICATIONS)
            permissionLauncher.launch(perms.toTypedArray())

            // ✨ [Fix] สั่งรัน Service ใหม่ตามค่าที่ผู้ใช้ตั้งไว้ (แก้บั๊ก Hidden SOS ปิดเอง)
            if (settingsManager.isAutoSosEnabled) {
                context.startService(Intent(context, AutoSosService::class.java))
            }
            if (settingsManager.isHiddenVoiceEnabled || settingsManager.isHiddenVolumeEnabled) {
                context.startService(Intent(context, HiddenSos::class.java))
            }
        }

        Scaffold(
            bottomBar = { ResQBottomNav(selectedIndex = selectedTab, onTabSelected = { selectedTab = it }) }
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                when (selectedTab) {
                    // 🚨 หน้า SOS: สำหรับกดขอความช่วยเหลือด้วยตนเอง
                    0 -> SOSScreen(
                        locationText = currentAddress,
                        onSosClick = {
                            showHospitalDialog = true
                            hospitalName = "กำลังค้นหาโรงพยาบาลใกล้ที่สุด..."

                            // ใช้ Local Cache ก่อนเสมอ — ส่ง SMS ได้แม้ออฟไลน์
                            val cachedName    = settingsManager.getUserName().ifBlank { "ไม่ระบุชื่อ" }
                            val cachedBlood   = settingsManager.getUserBlood().ifBlank { "ไม่ระบุ" }
                            val cachedMedical = settingsManager.getMedicalInfo().ifBlank { "ไม่มีข้อมูล" }

                            val dateFolder = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                            val timeKey    = SimpleDateFormat("HH:mm:ss",   Locale.getDefault()).format(Date())

                            // ส่ง SMS ทันทีจาก local cache (ไม่ต้องรอ Firebase)
                            val contacts = settingsManager.getEmergencyContacts()
                            if (contacts.isEmpty() || contacts.all { it.second.isBlank() }) {
                                sosManager.sendSmsToEmergencyContact("1669", lastLat, lastLng, cachedBlood, cachedMedical)
                            } else {
                                contacts.forEach { if (it.second.isNotEmpty())
                                    sosManager.sendSmsToEmergencyContact(it.second, lastLat, lastLng, cachedBlood, cachedMedical)
                                }
                            }

                            // บันทึก Firebase (async — ไม่บล็อก ถ้าออฟไลน์จะ queue ไว้)
                            userDb.child(user.uid).get()
                                .addOnSuccessListener { snapshot ->
                                    val name      = snapshot.child("name").value?.toString()      ?: cachedName
                                    val bloodType = snapshot.child("bloodType").value?.toString() ?: cachedBlood
                                    val medical   = snapshot.child("medicalInfo").value?.toString() ?: cachedMedical
                                    alertsDb.child(dateFolder).child(timeKey).setValue(mapOf(
                                        "uid" to user.uid, "userName" to name, "bloodType" to bloodType,
                                        "medicalInfo" to medical, "address" to currentAddress,
                                        "location" to mapOf("lat" to lastLat, "lng" to lastLng),
                                        "status" to "MANUAL_SOS_CLICKED", "timestamp" to ServerValue.TIMESTAMP
                                    ))
                                }
                                .addOnFailureListener {
                                    // ออฟไลน์: บันทึกด้วยข้อมูล local cache แทน
                                    alertsDb.child(dateFolder).child(timeKey).setValue(mapOf(
                                        "uid" to user.uid, "userName" to cachedName, "bloodType" to cachedBlood,
                                        "medicalInfo" to cachedMedical, "address" to currentAddress,
                                        "location" to mapOf("lat" to lastLat, "lng" to lastLng),
                                        "status" to "MANUAL_SOS_CLICKED", "timestamp" to ServerValue.TIMESTAMP
                                    ))
                                }

                            // ค้นหาโรงพยาบาล — fallback ทันทีถ้า OSM ไม่ตอบ
                            sosManager.fetchNearestHospitalOSM(lastLat, lastLng) { name, phone, lat, lng ->
                                if (name == "ไม่พบโรงพยาบาลใกล้เคียง" || lat == 0.0) {
                                    hospitalName  = "โรงพยาบาลใกล้เคียง (ไม่มีอินเทอร์เน็ต)"
                                    hospitalPhone = "1669"
                                    hospitalLat   = 0.0
                                    hospitalLng   = 0.0
                                } else {
                                    hospitalName  = name
                                    hospitalPhone = phone
                                    hospitalLat   = lat
                                    hospitalLng   = lng
                                }
                            }
                        }
                    )

                    // 🛡หน้า SafePlace: รายการสถานที่ปลอดภัย (โรงพยาบาล/ตำรวจ/กู้ภัย)
                    1 -> SafePlaceScreen(userLat = lastLat, userLng = lastLng)

                    //  หน้า Settings: ตั้งค่าแอปและจัดการผู้ติดต่อ
                    2 -> SettingsScreen(onSignOut = { onSignOut(locationHelper) })
                }

                //  Popup นำทางไปยังโรงพยาบาล (จะเด้งขึ้นมาเมื่อกด SOS)
                if (showHospitalDialog) {
                    SafePlacePopup(
                        show = showHospitalDialog,
                        hospitalName = hospitalName,
                        hospitalPhone = hospitalPhone,
                        targetLat = hospitalLat,
                        targetLng = hospitalLng,
                        onDismiss = { showHospitalDialog = false }
                    )
                }
            }
        }
    }
}