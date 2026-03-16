# ResQ — ระบบช่วยเหลือฉุกเฉิน

แอปพลิเคชัน Android สำหรับส่งสัญญาณ SOS ฉุกเฉิน พร้อมระบบตรวจจับอุบัติเหตุและโหมดแจ้งเหตุลับ

---

## ฟีเจอร์หลัก

| ฟีเจอร์ | รายละเอียด |
|---|---|
| SOS ด้วยตนเอง | กดปุ่ม SOS นับถอยหลัง 5 วิ ส่ง SMS + บันทึก Firebase |
| Auto SOS | ตรวจจับแรงกระแทกผ่าน Accelerometer (>2.5G) นับถอยหลัง 10 วิ |
| Hidden SOS (ปุ่มเสียง) | กดปุ่มลดเสียง 5 ครั้งภายใน 2 วิ |
| Hidden SOS (เสียง) | พูดคำสั่งลับที่กำหนดเอง |
| Safe Place | แสดงโรงพยาบาล ตำรวจ กู้ภัยใกล้เคียงจาก OSM |
| โปรไฟล์ฉุกเฉิน | บันทึกชื่อ หมู่เลือด ประวัติการแพ้ยา ผู้ติดต่อฉุกเฉิน |

---

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material 3
- **Auth:** Firebase Authentication
- **Database:** Firebase Realtime Database
- **Location:** Google Play Services Location
- **Maps:** Google Maps + OSM Overpass API
- **HTTP:** OkHttp3
- **Min SDK:** 24 (Android 7.0)
- **Target SDK:** 36

---

## โครงสร้างโปรเจกต์

```
app/src/main/java/
├── com/example/resq/
│   └── MainActivity.kt          # Entry point, nav controller
├── ui/
│   ├── LoginScreen.kt
│   ├── Registerscreen.kt
│   ├── SOSScreen.kt
│   ├── SafePlaceScreen.kt
│   ├── SafePlacePopup.kt
│   ├── SettingsScreen.kt
│   └── ResQBottomNav.kt
└── logic/
    ├── AutoSosService.kt         # Foreground service ตรวจจับแรงกระแทก
    ├── HiddenSos.kt              # Foreground service ปุ่มเสียง/คำสั่งเสียง
    ├── SOSManager.kt             # ส่ง SMS, ดึงสถานที่จาก OSM
    ├── LocationHelper.kt         # GPS + Geocoder
    ├── SettingsManager.kt        # SharedPrefs + Firebase sync
    └── BootReceiver.kt           # รัน service หลัง reboot
```

---

## การติดตั้ง

### 1. Clone โปรเจกต์

```bash
git clone <repo-url>
cd resq
```

### 2. ตั้งค่า Firebase

- ดาวน์โหลด `google-services.json` จาก Firebase Console
- วางไว้ที่ `app/google-services.json`
- เปิด Realtime Database และ Authentication (Email/Password)

### 3. ตั้งค่า Google Maps API Key

สร้างไฟล์ `local.properties` ที่ root โปรเจกต์:

```properties
MAPS_API_KEY=your_api_key_here
```

### 4. Build และรัน

```bash
./gradlew assembleDebug
```

---

## Permissions ที่ใช้

| Permission | เหตุผล |
|---|---|
| `ACCESS_FINE_LOCATION` | ดึงพิกัด GPS |
| `SEND_SMS` | ส่ง SOS ไปผู้ติดต่อฉุกเฉิน |
| `RECORD_AUDIO` | คำสั่งเสียงลับ |
| `FOREGROUND_SERVICE` | รัน AutoSos และ HiddenSos ใน background |
| `RECEIVE_BOOT_COMPLETED` | เริ่ม service หลัง reboot |
| `POST_NOTIFICATIONS` | แจ้งเตือนเหตุฉุกเฉิน |
| `VIBRATE` | สั่นเมื่อส่ง SOS |

---

## เอกสารเพิ่มเติม

- [SRS — Software Requirements Specification](DOC/SRS_ResQ_Emergency_App.md)
- [Test Plan](DOC/TEST_PLAN.md)

---

## Branch

| Branch | รายละเอียด |
|---|---|
| `main` | โค้ดหลัก stable |
| `zeydfix` | แก้ไข bug foreground service, manifest, settings sync |
