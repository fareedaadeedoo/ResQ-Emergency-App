# Software Requirements Specification (SRS)
## ResQ — ระบบช่วยเหลือฉุกเฉิน (Emergency Assistance Application)

**เวอร์ชัน:** 1.1
**วันที่:** 17 มีนาคม 2569 (อัปเดต: 17 มีนาคม 2569)
**Platform:** Android (Kotlin + Jetpack Compose)

---

## 1. บทนำ (Introduction)

### 1.1 วัตถุประสงค์ (Purpose)

เอกสารนี้อธิบาย Software Requirements Specification (SRS) ของแอปพลิเคชัน **ResQ** ซึ่งเป็นระบบช่วยเหลือฉุกเฉินบน Android ที่ออกแบบมาเพื่อช่วยชีวิตผู้ใช้ในสถานการณ์ฉุกเฉิน โดยครอบคลุมฟังก์ชันการทำงาน ข้อกำหนดด้านระบบ และสถาปัตยกรรมของแอป

### 1.2 ขอบเขต (Scope)

ResQ เป็นแอปพลิเคชัน Android ที่มีความสามารถหลักดังนี้:
- ส่งสัญญาณ SOS ฉุกเฉินพร้อมพิกัดและข้อมูลทางการแพทย์
- ตรวจจับอุบัติเหตุอัตโนมัติผ่าน Accelerometer
- โหมดแจ้งเหตุลับ (Hidden SOS) ผ่านปุ่มลดเสียงหรือคำสั่งเสียง
- แสดงสถานที่ปลอดภัยใกล้เคียง (โรงพยาบาล ตำรวจ กู้ภัย)
- บริหารจัดการโปรไฟล์ผู้ใช้และผู้ติดต่อฉุกเฉิน

### 1.3 ผู้ใช้เป้าหมาย (Target Users)

- บุคคลทั่วไปที่ต้องการระบบความปลอดภัยติดตัว
- ผู้สูงอายุหรือผู้ที่มีความเสี่ยงด้านสุขภาพ
- นักเดินทางหรือผู้ขับขี่ยานพาหนะ

---

## 2. ภาพรวมระบบ (System Overview)

### 2.1 สถาปัตยกรรม (Architecture)

```
┌─────────────────────────────────────────────────────────┐
│                    ResQ Android App                     │
├─────────────────┬───────────────────┬───────────────────┤
│   UI Layer      │   Logic Layer     │   Data Layer      │
│                 │                   │                   │
│ - LoginScreen   │ - AutoSosService  │ - Firebase Auth   │
│ - RegisterScreen│ - HiddenSos       │ - Firebase RTDB   │
│ - SOSScreen     │ - SOSManager      │ - SharedPrefs     │
│ - SafePlaceScreen│ - LocationHelper │ - OSM Overpass API│
│ - SettingsScreen│ - SettingsManager │ - Google Maps API │
│ - SafePlacePopup│                   │                   │
│ - ResQBottomNav │                   │                   │
└─────────────────┴───────────────────┴───────────────────┘
```

### 2.2 โครงสร้าง Package

```
com.example.resq/
├── MainActivity.kt              # Entry point, Navigation host
├── logic/
│   ├── AutoSosService.kt        # Foreground service ตรวจจับแรงกระแทก
│   ├── HiddenSos.kt             # Service สำหรับ Hidden SOS
│   ├── InnerSosReceiver.kt      # BroadcastReceiver ยกเลิก SOS
│   ├── LocationHelper.kt        # จัดการ GPS และแปลงพิกัดเป็นที่อยู่
│   ├── SOSManager.kt            # ส่ง SMS และค้นหาสถานที่ใกล้เคียง
│   └── SettingsManager.kt       # จัดการการตั้งค่าและ sync ข้อมูล
└── ui/
    ├── LoginScreen.kt
    ├── Registerscreen.kt
    ├── SOSScreen.kt
    ├── SafePlaceScreen.kt
    ├── SafePlacePopup.kt
    ├── SettingsScreen.kt
    ├── ResQBottomNav.kt
    └── theme/
        ├── Color.kt
        ├── Theme.kt
        └── Type.kt
```

### 2.3 Technology Stack

| ส่วนประกอบ | เทคโนโลยี |
|---|---|
| Language | Kotlin |
| UI Framework | Jetpack Compose (Material 3) |
| Authentication | Firebase Authentication |
| Database | Firebase Realtime Database |
| Location | Google Play Services FusedLocationProvider |
| Nearby Places | OpenStreetMap Overpass API |
| Navigation | Google Maps Intent |
| HTTP Client | OkHttp3 |
| Crash Detection | Android SensorManager (Accelerometer) |

---

## 3. ข้อกำหนดเชิงฟังก์ชัน (Functional Requirements)

### 3.1 ระบบการยืนยันตัวตน (Authentication)

#### FR-AUTH-01: เข้าสู่ระบบ (Login)
- **ที่มา:** `ui/LoginScreen.kt`
- ผู้ใช้กรอก Email และ Password เพื่อเข้าสู่ระบบ
- ระบบ authenticate ผ่าน Firebase Authentication (`signInWithEmailAndPassword`)
- เมื่อ Login สำเร็จ ระบบดึงข้อมูลโปรไฟล์จาก Firebase Cloud มาลงเครื่อง (`syncFromCloud`)
- แสดง loading indicator ระหว่างรอผลลัพธ์
- แสดงข้อความ error หากเข้าสู่ระบบไม่สำเร็จ
- มีลิงก์ "ลืมรหัสผ่าน" (ยังไม่ได้ implement)

#### FR-AUTH-02: สมัครสมาชิก (Register)
- **ที่มา:** `ui/Registerscreen.kt`
- ผู้ใช้กรอก ชื่อ-นามสกุล, Email, Password, ยืนยัน Password
- ตรวจสอบ validation:
  - ชื่อต้องไม่ว่างเปล่า
  - Email ต้องไม่ว่างเปล่า
  - Password ต้องมีอย่างน้อย 6 ตัวอักษร
  - Password และ Confirm Password ต้องตรงกัน (แสดงขอบสีแดงเมื่อไม่ตรงกัน)
- สร้าง account ผ่าน `createUserWithEmailAndPassword`
- บันทึกข้อมูลเริ่มต้น (`name`, `email`, `bloodType: ""`, `medicalInfo: ""`) ลง Firebase RTDB

#### FR-AUTH-03: ออกจากระบบ (Logout)
- **ที่มา:** `ui/SettingsScreen.kt`, `logic/SettingsManager.kt`
- ล้างข้อมูลทั้งหมดใน SharedPreferences (`clearAllData`)
- หยุด Services ทั้งหมด (AutoSosService, HiddenSos)
- Sign out จาก Firebase Auth

---

### 3.2 หน้า SOS หลัก (SOS Screen)

#### FR-SOS-01: ปุ่ม SOS แบบ Manual
- **ที่มา:** `ui/SOSScreen.kt`, `MainActivity.kt`
- แสดงปุ่มวงกลมสีแดงขนาดใหญ่พร้อม animation กระพริบ
- แสดงตำแหน่งปัจจุบันของผู้ใช้แบบ Real-time (อัปเดตทุก 3-5 วินาที)
- เมื่อผู้ใช้กดปุ่ม SOS ระบบจะ **นับถอยหลัง 5 วินาที** พร้อม countdown circle animation
- ผู้ใช้สามารถกดปุ่ม "ยกเลิก" เพื่อหยุดการส่งได้

#### FR-SOS-02: การส่งสัญญาณ SOS
- **ที่มา:** `MainActivity.kt` (onSosClick callback), `logic/SOSManager.kt`
- เมื่อ countdown ครบ 5 วินาที ระบบจะ:
  1. ดึงข้อมูลสุขภาพผู้ใช้จาก Firebase (`name`, `bloodType`, `medicalInfo`)
  2. บันทึก alert ลง Firebase RTDB ที่ path `emergency_alerts/{yyyy-MM-dd}/{HH:mm:ss}` พร้อม status `MANUAL_SOS_CLICKED`
  3. ส่ง SMS หาผู้ติดต่อฉุกเฉินทุกคน (หรือ 1669 หากไม่มีผู้ติดต่อ)
  4. ค้นหาโรงพยาบาลที่ใกล้ที่สุดผ่าน OSM Overpass API
  5. แสดง popup นำทางไปยังโรงพยาบาล

#### FR-SOS-03: ข้อความ SMS ฉุกเฉิน
- **ที่มา:** `logic/SOSManager.kt` (sendSmsToEmergencyContact)
- รูปแบบข้อความ: `"🚨 [ResQ SOS] ขอความช่วยเหลือ! ตำแหน่ง: https://www.google.com/maps?q={lat},{lng} เลือด: {bloodType} ประวัติ: {medicalNotes}"`
- รองรับการแบ่งข้อความยาวเป็นหลาย parts (`divideMessage`)

---

### 3.3 ระบบตรวจจับอุบัติเหตุอัตโนมัติ (Auto SOS Service)

#### FR-AUTO-01: ตรวจจับแรงกระแทก
- **ที่มา:** `logic/AutoSosService.kt`
- เป็น Foreground Service ทำงานตลอดเวลา แม้ app จะอยู่ Background
- ใช้ `SensorManager` ตรวจสอบค่า Accelerometer อย่างต่อเนื่อง
- คำนวณแรง G-force: `√(x² + y² + z²)`
- Threshold: `12.0f` m/s² (ประมาณ 1.2G)
- เมื่อตรวจพบแรงกระแทกเกิน threshold จะแสดง Emergency Notification

#### FR-AUTO-02: การนับถอยหลัง Auto SOS
- **ที่มา:** `logic/AutoSosService.kt` (showEmergencyPopUp)
- แสดง Notification แบบ Ongoing พร้อมปุ่ม "ยกเลิก"
- นับถอยหลัง **10 วินาที** โดยอัปเดต Notification ทุกวินาที
- ผู้ใช้กดปุ่ม "ยกเลิก" ใน Notification เพื่อหยุดการส่ง (ผ่าน `InnerSosReceiver`)
- หาก countdown ครบจะเรียก `sendAutoSos()`

#### FR-AUTO-03: ส่ง Auto SOS
- **ที่มา:** `logic/AutoSosService.kt` (sendAutoSos)
- ดึงพิกัดปัจจุบัน บันทึก Firebase alert ด้วย status `AUTO_CRASH_DETECTED`
- ส่ง SMS หาผู้ติดต่อฉุกเฉิน
- สั่นโทรศัพท์ 1 วินาที (รองรับ Android S+ และเวอร์ชันเก่า)

---

### 3.4 โหมดแจ้งเหตุลับ (Hidden SOS)

#### FR-HIDDEN-01: กดปุ่มลดเสียง
- **ที่มา:** `MainActivity.kt` (onKeyDown)
- ตรวจจับการกด `KEYCODE_VOLUME_DOWN` 5 ครั้งภายใน **2 วินาที**
- ทำงานเฉพาะเมื่อ `isHiddenVolumeEnabled = true`
- ส่ง Intent `TRIGGER_SOS` ไปยัง `HiddenSos` Service ทันที

#### FR-HIDDEN-02: คำสั่งเสียงลับ
- **ที่มา:** `logic/SettingsManager.kt`, `logic/HiddenSos.kt`
- รองรับการตั้งค่าประโยคลับ (ค่าเริ่มต้น: "ช่วยด้วย")
- ทำงานผ่าน `HiddenSos` Service (voice recognition ตั้งค่าผ่าน Settings)

#### FR-HIDDEN-03: การส่ง Hidden SOS
- **ที่มา:** `logic/HiddenSos.kt` (triggerSosLogic)
- บันทึก Firebase alert ด้วย status `HIDDEN_SOS_ACTIVATED`
- ส่ง SMS หาผู้ติดต่อฉุกเฉินทุกคน
- แสดง full-screen Emergency Notification
- สั่นโทรศัพท์ 0.5 วินาที

---

### 3.5 สถานที่ปลอดภัย (Safe Place Screen)

#### FR-SAFE-01: ดึงข้อมูลสถานที่ใกล้เคียง
- **ที่มา:** `ui/SafePlaceScreen.kt`, `logic/SOSManager.kt`
- ดึงข้อมูลจาก OSM Overpass API ในรัศมี 15 กิโลเมตร
- ประเภทสถานที่: `hospital | police | townhall | fire_station`
- แสดงชื่อภาษาไทยก่อน (tag: `name:th`) หรือชื่อสากล (tag: `name`)
- เรียงลำดับตามระยะทางจากน้อยไปมาก (Haversine formula)

#### FR-SAFE-02: Filter ตามหมวดหมู่
- **ที่มา:** `ui/SafePlaceScreen.kt` (PlaceCategory enum)
- กรองได้ 5 หมวด: ทั้งหมด, สถานพยาบาล, สถานีตำรวจ, กู้ภัย/ดับเพลิง, จุดปลอดภัย
- ใช้ Filter Chips แบบ horizontal scrollable

#### FR-SAFE-03: การแสดงรายการสถานที่
- **ที่มา:** `ui/SafePlaceScreen.kt` (SafePlaceItemCard)
- แสดงชื่อ, ระยะทาง, ไอคอนตามประเภท
- เบอร์โทรอัจฉริยะ: วิเคราะห์จากชื่อสถานที่
  - ตำรวจ → 191
  - กู้ภัย/ดับเพลิง → 199
  - โรงพยาบาล/คลินิก → 1669
  - Default → 1669
- ปุ่ม "โทร" (เปิด Phone Dialer)
- ปุ่ม "นำทาง" (เปิด Google Maps Navigation)

---

### 3.6 การตั้งค่า (Settings Screen)

#### FR-SET-01: ข้อมูลส่วนตัว
- **ที่มา:** `ui/SettingsScreen.kt`
- แก้ไข ชื่อ-นามสกุล, หมู่เลือด (Dropdown: A, B, AB, O, A+, A-, B+, B-, O+, O-), ข้อมูลทางการแพทย์
- โหมด View/Edit ตรงกลาง Toggle ด้วยปุ่มที่ด้านล่าง

#### FR-SET-02: ผู้ติดต่อฉุกเฉิน
- เพิ่มได้สูงสุด **5 คน** (ชื่อ + เบอร์โทรศัพท์)
- ลบรายการได้ (แสดงปุ่ม Delete เฉพาะเมื่อมีมากกว่า 1 คน)

#### FR-SET-03: ระบบความปลอดภัย
- Toggle: **ตรวจจับแรงกระแทกอัตโนมัติ** (เปิด/ปิด AutoSosService)
- Checkbox: **กดปุ่มลดเสียง 5 ครั้ง** (isHiddenVolumeEnabled)
- Checkbox: **ใช้คำสั่งเสียงลับ** (isHiddenVoiceEnabled) พร้อมช่องกรอกประโยคลับ

#### FR-SET-04: Sync ข้อมูล
- บันทึกทั้ง Local (SharedPreferences) และ Cloud (Firebase RTDB) พร้อมกัน
- ดึงข้อมูลจาก Firebase ทุกครั้งที่เข้าหน้า Settings (`LaunchedEffect`)

---

### 3.7 ระบบ Location

#### FR-LOC-01: อัปเดตตำแหน่งแบบ Real-time
- **ที่มา:** `logic/LocationHelper.kt` (startLocationUpdates)
- อัปเดตทุก 5 วินาที (Minimum interval: 3 วินาที)
- Priority: HIGH_ACCURACY (GPS + Network)

#### FR-LOC-02: ดึงตำแหน่งครั้งเดียว
- **ที่มา:** `logic/LocationHelper.kt` (fetchCurrentLocation)
- สำหรับ AutoSosService และ Hidden SOS
- ใช้ `getCurrentLocation` พร้อม `CancellationTokenSource`

#### FR-LOC-03: แปลงพิกัดเป็นที่อยู่
- ใช้ Android `Geocoder` ภาษาไทย (`Locale("th", "TH")`)
- Fallback: แสดงพิกัด Lat/Lng ดิบหาก Geocoding ล้มเหลว

---

## 4. ข้อกำหนดที่ไม่ใช่เชิงฟังก์ชัน (Non-Functional Requirements)

### 4.1 ความน่าเชื่อถือ (Reliability)

| ข้อกำหนด | รายละเอียด |
|---|---|
| NFR-REL-01 | AutoSosService ใช้ `START_STICKY` รีสตาร์ทอัตโนมัติเมื่อ OS kill process |
| NFR-REL-02 | HiddenSos Service ใช้ `START_STICKY` เช่นกัน |
| NFR-REL-03 | Local cache (SharedPreferences) ทำให้ใช้งานข้อมูลได้แม้ออฟไลน์ |
| NFR-REL-04 | Fallback เบอร์ 1669 เมื่อไม่พบผู้ติดต่อฉุกเฉิน |

### 4.2 ความปลอดภัย (Security)

| ข้อกำหนด | รายละเอียด |
|---|---|
| NFR-SEC-01 | Firebase Auth จัดการ session token |
| NFR-SEC-02 | HiddenSos Service (`exported=false`) ป้องกันการเรียกจากภายนอก |
| NFR-SEC-03 | `InnerSosReceiver` (`exported=false`) เฉพาะ app ใช้ได้ |
| NFR-SEC-04 | ล้าง SharedPreferences ทันทีเมื่อ Logout |
| ⚠️ หมายเหตุ | Google Maps API Key ถูก hardcode ใน `AndroidManifest.xml` — ควรย้ายไป secrets file |

### 4.3 ประสิทธิภาพ (Performance)

| ข้อกำหนด | รายละเอียด |
|---|---|
| NFR-PERF-01 | Accelerometer ใช้ `SENSOR_DELAY_UI` ลด CPU load |
| NFR-PERF-02 | OSM API timeout: 15 วินาที |
| NFR-PERF-03 | OkHttp ใช้ async `enqueue` ไม่บล็อก Main Thread |

### 4.4 ความสามารถในการใช้งาน (Usability)

| ข้อกำหนด | รายละเอียด |
|---|---|
| NFR-USE-01 | แอปแสดงผลเฉพาะแนวตั้ง (Portrait only) |
| NFR-USE-02 | Activity แสดงได้เหนือ Lock Screen (`showWhenLocked=true`, `turnScreenOn=true`) |
| NFR-USE-03 | Splash Screen แสดงตอนเริ่มต้น |
| NFR-USE-04 | Bottom Navigation 3 แท็บ (SOS, SafePlace, Settings) |

---

## 5. สิทธิ์การใช้งาน (Permissions)

| Permission | การใช้งาน |
|---|---|
| `ACCESS_FINE_LOCATION` | GPS แบบแม่นยำ |
| `ACCESS_COARSE_LOCATION` | GPS แบบคร่าว |
| `SEND_SMS` | ส่ง SMS ฉุกเฉิน |
| `RECORD_AUDIO` | คำสั่งเสียงลับ (Hidden Voice SOS) |
| `READ_PHONE_STATE` | อ่านสถานะโทรศัพท์ |
| `INTERNET` | Firebase, OSM API, Google Maps |
| `VIBRATE` | สั่นเตือนเมื่อส่ง SOS |
| `FOREGROUND_SERVICE` | AutoSosService |
| `FOREGROUND_SERVICE_SPECIAL_USE` | Crash detection background |
| `POST_NOTIFICATIONS` | แจ้งเตือน Emergency |
| `WAKE_LOCK` | ล็อกหน้าจอไม่ให้ปิด |
| `DISABLE_KEYGUARD` | ปลดล็อกหน้าจออัตโนมัติ |

---

## 6. โครงสร้างข้อมูล Firebase (Data Structure)

### 6.1 Users Collection

```
/users/{uid}/
  ├── name: String
  ├── email: String
  ├── bloodType: String               # "A", "B", "AB", "O", "A+", ...
  ├── medicalInfo: String             # โรคประจำตัว / การแพ้ยา
  ├── autoSosEnabled: Boolean
  ├── hiddenVolumeEnabled: Boolean
  ├── hiddenVoiceEnabled: Boolean
  ├── secretVoiceCommand: String      # ค่าเริ่มต้น: "ช่วยด้วย"
  ├── lastUpdated: ServerTimestamp
  └── emergencyContacts: [
        { name: String, phone: String },
        ...
      ]
```

### 6.2 Emergency Alerts Collection

```
/emergency_alerts/{yyyy-MM-dd}/{HH:mm:ss}/
  ├── uid: String
  ├── userName: String
  ├── bloodType: String
  ├── medicalInfo: String
  ├── address: String
  ├── location: { lat: Double, lng: Double }
  ├── status: String    # "MANUAL_SOS_CLICKED" | "AUTO_CRASH_DETECTED" | "HIDDEN_SOS_ACTIVATED"
  └── timestamp: ServerTimestamp
```

---

## 7. Flow การทำงานหลัก (Key Workflows)

### 7.1 Manual SOS Flow

```
ผู้ใช้กดปุ่ม SOS
    → นับถอยหลัง 5 วินาที
    → [ยกเลิก?] → หยุดนับ
    → ดึงข้อมูลสุขภาพจาก Firebase
    → บันทึก emergency_alert (MANUAL_SOS_CLICKED)
    → ส่ง SMS หาผู้ติดต่อทุกคน
    → ค้นหาโรงพยาบาลใกล้สุด (OSM API)
    → แสดง SafePlacePopup พร้อมปุ่มนำทาง
```

### 7.2 Auto Crash Detection Flow

```
AutoSosService (Foreground) ทำงานตลอด
    → วัด G-force ทุก tick
    → G-force > 25.0f? (threshold ใหม่หลัง BUG-006)
    → แสดง Emergency Notification (นับถอยหลัง 10 วินาที)
    → [กด "ยกเลิก"?] → InnerSosReceiver → RESET_SOS_STATE
    → ครบ 10 วินาที → sendAutoSos()
        → ดึงพิกัด + ข้อมูล Firebase
        → บันทึก alert (AUTO_CRASH_DETECTED)
        → ส่ง SMS + สั่นโทรศัพท์
```

### 7.3 Hidden SOS (Volume) Flow

```
ผู้ใช้กดปุ่มลดเสียง
    → MainActivity.onKeyDown()
    → isHiddenVolumeEnabled?
    → นับการกดภายใน 2 วินาที
    → กดครบ 5 ครั้ง?
    → Intent TRIGGER_SOS → HiddenSos Service
    → fetchCurrentLocation()
    → บันทึก alert (HIDDEN_SOS_ACTIVATED)
    → ส่ง SMS + แสดง Full-Screen Notification + สั่น
```

### 7.4 Authentication Flow

```
เปิดแอป
    → InstallSplashScreen
    → ตรวจสอบ FirebaseAuth.currentUser
    → currentUser == null?
        → LoginScreen / RegisterScreen
        → Login สำเร็จ → syncFromCloud() → MainAppContent
    → currentUser != null?
        → MainAppContent โดยตรง
        → ขอ Permissions (Location, SMS, Audio, Notifications)
        → เริ่ม Services ตามการตั้งค่า
```

---

## 8. ข้อจำกัดและปัญหาที่ทราบ (Known Issues & Constraints)

| # | รายการ | ระดับ | สถานะ |
|---|---|---|---|
| 1 | Google Maps API Key ถูก hardcode ใน `AndroidManifest.xml` | Medium | ⚠️ ยังไม่แก้ (BUG-008) |
| 2 | ฟีเจอร์ "ลืมรหัสผ่าน" ยังไม่ได้ implement | Low | ✅ แก้แล้ว (BUG-012) |
| 3 | Hidden Voice Command ยังไม่มี SpeechRecognizer จริง | Medium | ✅ แก้แล้ว (BUG-001) |
| 4 | `usesCleartextTraffic="true"` ใน Manifest | Low | ✅ แก้แล้ว (BUG-013) |
| 5 | Impact threshold 12.0f trigger ผิดพลาด | Medium | ✅ แก้แล้ว → 25.0f + cooldown 3s (BUG-006) |
| 6 | ไม่มี Rate Limiting สำหรับ OSM API calls | Low | ⚠️ ยังไม่แก้ |

---

## 9. สรุปฟีเจอร์ (Feature Summary)

| หมวดหมู่ | ฟีเจอร์ | สถานะ |
|---|---|---|
| Auth | Login ด้วย Email/Password | ✅ สมบูรณ์ |
| Auth | Register บัญชีใหม่ | ✅ สมบูรณ์ |
| Auth | ลืมรหัสผ่าน | ✅ สมบูรณ์ (BUG-012) |
| SOS | Manual SOS + Countdown 5s | ✅ สมบูรณ์ |
| SOS | ส่ง SMS พร้อมพิกัด + ข้อมูลสุขภาพ | ✅ สมบูรณ์ |
| SOS | บันทึก Alert ลง Firebase | ✅ สมบูรณ์ |
| SOS | ค้นหาโรงพยาบาลใกล้สุด | ✅ สมบูรณ์ |
| Auto SOS | ตรวจจับแรงกระแทกผ่าน Accelerometer | ✅ สมบูรณ์ |
| Auto SOS | นับถอยหลัง 10s + ยกเลิกได้ | ✅ สมบูรณ์ |
| Hidden SOS | กดปุ่มลดเสียง 5 ครั้ง | ✅ สมบูรณ์ |
| Hidden SOS | คำสั่งเสียงลับ | ✅ สมบูรณ์ (BUG-001) |
| Safe Place | แสดงสถานที่ปลอดภัยใกล้เคียง | ✅ สมบูรณ์ |
| Safe Place | Filter ตามหมวดหมู่ | ✅ สมบูรณ์ |
| Safe Place | โทร + นำทาง | ✅ สมบูรณ์ |
| Settings | จัดการโปรไฟล์ + ข้อมูลสุขภาพ | ✅ สมบูรณ์ |
| Settings | ผู้ติดต่อฉุกเฉินสูงสุด 5 คน | ✅ สมบูรณ์ |
| Settings | Sync Firebase ↔ Local | ✅ สมบูรณ์ |

---

---

## 10. Changelog

| เวอร์ชัน | วันที่ | รายการ |
|---|---|---|
| 1.0 | 17 มีนาคม 2569 | สร้างเอกสารครั้งแรกจาก code analysis |
| 1.1 | 17 มีนาคม 2569 | แก้ไข Bug 12 รายการ (BUG-001 ถึง BUG-013 ยกเว้น BUG-008) |

### รายละเอียดการแก้ไข v1.1

| Bug | ไฟล์ | การแก้ไข |
|---|---|---|
| BUG-001 | `HiddenSos.kt`, `SettingsManager.kt` | Implement SpeechRecognizer จริง รองรับ th-TH, ฟังต่อเนื่อง |
| BUG-002 | `SettingsManager.kt` | `syncFromCloud()` restore `auto_sos_enabled` |
| BUG-003 | `SafePlacePopup.kt`, `SafePlaceScreen.kt` | `resolveActivity()` check + browser fallback |
| BUG-004 | `SettingsManager.kt` | `saveProfile()` เพิ่ม `autoSosEnabled` ใน Firebase |
| BUG-005 | `MainActivity.kt` | SMS จาก local cache ก่อน, `addOnFailureListener`, OSM fallback |
| BUG-006 | `AutoSosService.kt` | threshold 12.0f → 25.0f, cooldown 3000ms |
| BUG-007 | `HiddenSos.kt` | fallback SMS ไป 1669 ถ้าไม่มีผู้ติดต่อ |
| BUG-009 | `MainActivity.kt`, `SettingsScreen.kt` | `onSignOut` callback หยุด LocationHelper |
| BUG-010 | `SOSManager.kt` | เก็บ `+` prefix สำหรับเบอร์ต่างประเทศ |
| BUG-011 | `LocationHelper.kt` | Geocoder ย้ายไป background thread |
| BUG-012 | `LoginScreen.kt` | implement `sendPasswordResetEmail` |
| BUG-013 | `AndroidManifest.xml`, `network_security_config.xml` | จำกัด cleartext เฉพาะ overpass-api.de |

---

*เอกสารนี้สร้างจากการวิเคราะห์ source code ของ ResQ Emergency App โดยตรง*
*วันที่สร้าง: 17 มีนาคม 2569 | อัปเดตล่าสุด: 17 มีนาคม 2569 (v1.1)*
