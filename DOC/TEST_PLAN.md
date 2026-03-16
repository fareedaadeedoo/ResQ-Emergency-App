# TEST PLAN — ResQ Emergency Android Application

**เวอร์ชันเอกสาร:** 1.1
**วันที่:** 2026-03-17
**แอปพลิเคชัน:** ResQ Emergency Android App
**แพลตฟอร์ม:** Android (Kotlin + Jetpack Compose)
**ผู้จัดทำ:** QA Team

---

## สารบัญ

1. [ภาพรวมและขอบเขต](#1-ภาพรวมและขอบเขต)
2. [สภาพแวดล้อมสำหรับทดสอบ](#2-สภาพแวดล้อมสำหรับทดสอบ)
3. [นิยามระดับ Priority และ Environment](#3-นิยามระดับ-priority-และ-environment)
4. [TC-AUTH: Login / Register](#4-tc-auth--login--register)
5. [TC-SOS: SOS Manual](#5-tc-sos--sos-manual)
6. [TC-AUTO: Auto SOS (Accelerometer)](#6-tc-auto--auto-sos-accelerometer)
7. [TC-VOL: Hidden SOS Volume](#7-tc-vol--hidden-sos-volume)
8. [TC-VOICE: Hidden SOS Voice Command](#8-tc-voice--hidden-sos-voice-command)
9. [TC-SAFE: Safe Place Screen](#9-tc-safe--safe-place-screen)
10. [TC-SET: Settings](#10-tc-set--settings)
11. [TC-OFFLINE: Offline Testing](#11-tc-offline--offline-testing)
12. [TC-KNOWN: Known Issues Regression](#12-tc-known--known-issues-regression)
13. [สรุปจำนวน Test Cases](#13-สรุปจำนวน-test-cases)

---

## 1. ภาพรวมและขอบเขต

### 1.1 วัตถุประสงค์
เอกสารนี้ครอบคลุมแผนการทดสอบฟีเจอร์ทั้งหมดของ ResQ Emergency Android App เพื่อตรวจสอบความถูกต้อง ความเสถียร และความปลอดภัยก่อน Release

### 1.2 ขอบเขตการทดสอบ (In Scope)
- การ Login / Register ด้วย Firebase Auth
- SOS Manual (กดปุ่ม + countdown + SMS + Firebase)
- Auto SOS จาก Accelerometer
- Hidden SOS ผ่านปุ่มเสียงและ Voice Command
- Safe Place Screen (OSM Overpass API)
- Settings และการบันทึกข้อมูลผู้ใช้
- การทดสอบออฟไลน์
- Known Issues ที่ระบุไว้จาก Code Review

### 1.3 นอกขอบเขต (Out of Scope)
- Backend Firebase Security Rules
- Performance Load Testing
- Penetration Testing
- iOS Platform

---

## 2. สภาพแวดล้อมสำหรับทดสอบ

### 2.1 Android Emulator (AVD)
| ความสามารถ | สถานะ |
|---|---|
| UI / Navigation | ได้ |
| Firebase Auth / Database | ได้ |
| OSM API (Online) | ได้ |
| SMS (จำลอง) | ได้บางส่วน (ต้องใช้ Android Studio SMS Panel) |
| Accelerometer | ได้บางส่วน (ต้องใช้ Extended Controls > Virtual Sensors) |
| ปุ่มลดเสียง Hardware | ไม่ได้ (ต้องใช้ Device จริง) |
| Microphone / Voice | ได้บางส่วน (ขึ้นกับ host machine) |
| GPS | ได้ (ต้อง inject location ใน Extended Controls) |
| Google Maps App | ไม่ได้ (ต้องติดตั้งแยก หรือใช้ Device จริง) |

### 2.2 Physical Device (แนะนำ)
- Android 10 ขึ้นไป
- ใส่ SIM Card ที่ใช้งานได้สำหรับทดสอบ SMS
- ติดตั้ง Google Maps
- เปิด Location Services

### 2.3 Test Data
| ข้อมูล | ค่าสำหรับทดสอบ |
|---|---|
| Email ถูกต้อง | `test_resq@example.com` |
| Password ถูกต้อง | `Test1234!` |
| Email ผิดรูปแบบ | `notanemail`, `@`, `test@` |
| Password สั้นเกิน | `123` |
| เบอร์โทรฉุกเฉิน | เบอร์จริงของทีม QA |
| พิกัดทดสอบ | 13.7563° N, 100.5018° E (กรุงเทพฯ) |

---

## 3. นิยามระดับ Priority และ Environment

### Priority
| ระดับ | ความหมาย |
|---|---|
| **High** | ฟีเจอร์หลักที่กระทบความปลอดภัยชีวิต ต้องผ่านก่อน Release |
| **Medium** | ฟีเจอร์สำคัญที่กระทบ UX อย่างมีนัยสำคัญ |
| **Low** | ฟีเจอร์เสริม หรือ edge case ที่เกิดได้น้อย |

### Environment
| สัญลักษณ์ | ความหมาย |
|---|---|
| `[EMU]` | ทดสอบบน Android Emulator ได้ |
| `[DEV]` | ต้องใช้ Physical Device จริงเท่านั้น |
| `[EMU/DEV]` | ทดสอบได้ทั้งสองแบบ |

---

## 4. TC-AUTH — Login / Register

### TC-AUTH-001: Login ด้วย Email และ Password ที่ถูกต้อง
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Precondition:** มีบัญชีผู้ใช้ที่ลงทะเบียนแล้วใน Firebase
- **Steps:**
  1. เปิดแอป
  2. กรอก Email: `test_resq@example.com`
  3. กรอก Password: `Test1234!`
  4. กดปุ่ม "เข้าสู่ระบบ"
- **Expected Result:** เข้าสู่หน้าหลัก (Home Screen) สำเร็จ ไม่มี error message

---

### TC-AUTH-002: Login ด้วย Password ผิด
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Precondition:** มีบัญชีผู้ใช้ที่ลงทะเบียนแล้ว
- **Steps:**
  1. กรอก Email ถูกต้อง
  2. กรอก Password ผิด: `WrongPass999`
  3. กดปุ่ม "เข้าสู่ระบบ"
- **Expected Result:** แสดง error message "รหัสผ่านไม่ถูกต้อง" ไม่เข้าสู่หน้าหลัก

---

### TC-AUTH-003: Login ด้วย Email ที่ไม่ได้ลงทะเบียน
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. กรอก Email: `nonexistent@example.com`
  2. กรอก Password ใดก็ได้
  3. กดปุ่ม "เข้าสู่ระบบ"
- **Expected Result:** แสดง error message "ไม่พบบัญชีผู้ใช้นี้"

---

### TC-AUTH-004: Login ด้วย Email ผิดรูปแบบ
- **Priority:** Medium | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. กรอก Email: `notanemail`
  2. กรอก Password ใดก็ได้
  3. กดปุ่ม "เข้าสู่ระบบ"
- **Expected Result:** แสดง error message หรือ field validation error ก่อนส่งคำขอไปยัง Firebase

---

### TC-AUTH-005: Login ด้วย Field ว่างเปล่า
- **Priority:** Medium | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. ไม่กรอกข้อมูลใด ๆ
  2. กดปุ่ม "เข้าสู่ระบบ"
- **Expected Result:** แสดง validation error สำหรับทั้ง Email และ Password field ไม่เกิด crash

---

### TC-AUTH-006: Register บัญชีใหม่ด้วยข้อมูลถูกต้อง
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. กดปุ่ม "สมัครสมาชิก"
  2. กรอก Email ใหม่ที่ยังไม่ได้ใช้
  3. กรอก Password: `NewPass456!`
  4. ยืนยัน Password
  5. กดปุ่ม "สมัคร"
- **Expected Result:** สร้างบัญชีสำเร็จ เข้าสู่หน้าหลักหรือหน้า Setup Profile อัตโนมัติ

---

### TC-AUTH-007: Register ด้วย Email ที่มีอยู่แล้ว
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. ไปที่หน้า Register
  2. กรอก Email ที่ลงทะเบียนแล้ว: `test_resq@example.com`
  3. กรอก Password และยืนยัน
  4. กดปุ่ม "สมัคร"
- **Expected Result:** แสดง error message "Email นี้ถูกใช้งานแล้ว"

---

### TC-AUTH-008: Register ด้วย Password ที่สั้นเกินไป
- **Priority:** Medium | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. ไปที่หน้า Register
  2. กรอก Email ใหม่
  3. กรอก Password: `123`
  4. กดปุ่ม "สมัคร"
- **Expected Result:** แสดง error message "Password ต้องมีความยาวอย่างน้อย 6 ตัวอักษร" (Firebase requirement)

---

### TC-AUTH-009: Register ด้วย Password ที่ไม่ตรงกัน (Confirm Password)
- **Priority:** Medium | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. กรอก Password: `Test1234!`
  2. กรอก Confirm Password: `Test5678!`
  3. กดปุ่ม "สมัคร"
- **Expected Result:** แสดง error "รหัสผ่านไม่ตรงกัน" ไม่ส่งคำขอไปยัง Firebase

---

### TC-AUTH-010: Logout และ Login ใหม่
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. Login เข้าสู่ระบบ
  2. ไปที่ Settings > กด Logout
  3. ยืนยัน Logout
  4. Login ด้วยบัญชีเดิมอีกครั้ง
- **Expected Result:** Logout สำเร็จ กลับไปหน้า Login, Login ใหม่ได้สำเร็จ ข้อมูล Settings ที่บันทึกไว้ยังคงอยู่

---

### TC-AUTH-011: ปิดแอปแล้วเปิดใหม่ขณะ Login อยู่ (Session Persistence)
- **Priority:** Medium | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. Login สำเร็จ
  2. Force close แอป
  3. เปิดแอปใหม่
- **Expected Result:** เข้าสู่หน้าหลักโดยตรง ไม่ต้อง Login ซ้ำ

---

### TC-AUTH-012: Login ขณะไม่มีอินเทอร์เน็ต
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. ปิด WiFi / Mobile Data
  2. พยายาม Login
- **Expected Result:** แสดง error message "ไม่มีการเชื่อมต่ออินเทอร์เน็ต" ไม่เกิด crash

---

## 5. TC-SOS — SOS Manual

### TC-SOS-001: กดปุ่ม SOS และรอ Countdown ครบ 5 วินาที
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Precondition:** Login แล้ว, มีผู้ติดต่อฉุกเฉิน 1 คนขึ้นไปใน Settings, เปิด Location
- **Steps:**
  1. กดปุ่ม SOS ขนาดใหญ่บนหน้าหลัก
  2. รอ countdown 5 วินาที
  3. ไม่กดยกเลิก
- **Expected Result:**
  - แสดง countdown 5, 4, 3, 2, 1
  - ส่ง SMS ไปยังผู้ติดต่อทุกคน
  - บันทึกข้อมูล SOS event ลง Firebase Realtime Database
  - เริ่มค้นหาโรงพยาบาลจาก OSM Overpass API
  - แสดงหน้า SOS Active หรือ Safe Place results

---

### TC-SOS-002: กดปุ่ม SOS แล้วกดยกเลิกก่อน Countdown หมด
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. กดปุ่ม SOS
  2. ระหว่าง countdown (เช่น วินาทีที่ 3) กดปุ่ม "ยกเลิก"
- **Expected Result:** ยกเลิก countdown, ไม่ส่ง SMS, ไม่บันทึก Firebase, กลับสู่หน้าหลัก

---

### TC-SOS-003: ตรวจสอบเนื้อหา SMS ที่ส่ง
- **Priority:** High | **Environment:** `[DEV]`
- **Precondition:** ใส่ SIM Card จริง, มีผู้ติดต่อฉุกเฉินพร้อมเบอร์โทรจริง
- **Steps:**
  1. กดปุ่ม SOS และรอ countdown ครบ
  2. ตรวจสอบ SMS ที่ได้รับที่เบอร์ผู้ติดต่อ
- **Expected Result:** SMS มีข้อความฉุกเฉิน พร้อมพิกัด GPS (ละติจูด/ลองจิจูด) หรือ Google Maps link, ชื่อผู้ส่ง

---

### TC-SOS-004: ส่ง SOS ขณะไม่มี GPS Signal
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. ปิด Location Services หรือตั้งค่าให้ไม่มีพิกัด
  2. กดปุ่ม SOS และรอ countdown ครบ
- **Expected Result:** ส่ง SMS ได้แต่ระบุใน SMS ว่า "ไม่สามารถระบุตำแหน่งได้" หรือส่งพิกัดล่าสุดที่รู้จัก, ไม่เกิด crash

---

### TC-SOS-005: ส่ง SOS ขณะไม่มีผู้ติดต่อฉุกเฉิน
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. ลบผู้ติดต่อทั้งหมดออกจาก Settings
  2. กดปุ่ม SOS
- **Expected Result:** แสดง warning "กรุณาเพิ่มผู้ติดต่อฉุกเฉินก่อนใช้งาน SOS" หรือ disable ปุ่ม SOS

---

### TC-SOS-006: ส่ง SOS ขณะไม่มีอินเทอร์เน็ต (SMS เท่านั้น)
- **Priority:** High | **Environment:** `[DEV]`
- **Steps:**
  1. ปิด WiFi และ Mobile Data (คงไว้เฉพาะ SMS)
  2. กดปุ่ม SOS และรอ countdown ครบ
- **Expected Result:** ส่ง SMS ได้สำเร็จ, Firebase อาจ fail แต่ต้อง queue หรือแจ้งเตือนผู้ใช้, ไม่เกิด crash

---

### TC-SOS-007: ตรวจสอบการบันทึก SOS ลง Firebase
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. กดปุ่ม SOS และรอ countdown ครบ
  2. ตรวจสอบ Firebase Realtime Database Console
- **Expected Result:** มีข้อมูล SOS event บันทึกใน path ที่ถูกต้อง ประกอบด้วย timestamp, location, user ID

---

### TC-SOS-008: กดปุ่ม SOS ซ้ำ ๆ หลายครั้งเร็ว ๆ (Rapid Tap)
- **Priority:** Medium | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. กดปุ่ม SOS อย่างรวดเร็ว 5 ครั้งติดต่อกัน
- **Expected Result:** Countdown เริ่มเพียงครั้งเดียว ไม่เกิด duplicate SMS หรือ duplicate Firebase entries

---

### TC-SOS-009: ส่ง SOS ไปยังผู้ติดต่อ 5 คน (จำนวนสูงสุด)
- **Priority:** Medium | **Environment:** `[DEV]`
- **Precondition:** เพิ่มผู้ติดต่อครบ 5 คนใน Settings
- **Steps:**
  1. กดปุ่ม SOS และรอ countdown ครบ
- **Expected Result:** ส่ง SMS ครบทั้ง 5 คน ไม่มีคนใดถูกข้าม

---

### TC-SOS-010: SOS ขณะแอปอยู่ใน Background
- **Priority:** Medium | **Environment:** `[DEV]`
- **Steps:**
  1. เริ่ม SOS countdown
  2. กด Home button ทันที (แอปไปอยู่ Background)
  3. รอ countdown ครบ
- **Expected Result:** SMS ยังส่งสำเร็จ หรือมี notification แจ้งให้ผู้ใช้กลับมาแอป

---

### TC-SOS-011: แสดงผล Hospital จาก OSM หลัง SOS
- **Priority:** Medium | **Environment:** `[EMU/DEV]` (ต้องออนไลน์)
- **Steps:**
  1. กดปุ่ม SOS และรอ countdown ครบ
  2. สังเกตผลลัพธ์หลัง SOS ส่ง
- **Expected Result:** แสดงรายชื่อโรงพยาบาลที่อยู่ใกล้ พร้อมระยะทาง มีตัวเลือกโทรหรือนำทาง

---

## 6. TC-AUTO — Auto SOS (Accelerometer)

### TC-AUTO-001: แรงสั่นสะเทือนเกิน G-force Threshold (> 12.0f) ขณะ Service เปิด
- **Priority:** High | **Environment:** `[DEV]` (แนะนำ), `[EMU]` (ใช้ Virtual Sensors)
- **Precondition:** เปิด Auto SOS Service ใน Settings
- **Steps:**
  1. ตรวจสอบว่า Auto SOS เปิดอยู่
  2. เขย่าโทรศัพท์แรง ๆ (Device) หรือปรับค่า Accelerometer ใน Extended Controls > Virtual Sensors (Emulator) ให้ค่าเกิน 12.0f
- **Expected Result:** แสดง countdown 10 วินาที บน UI พร้อมปุ่มยกเลิก

---

### TC-AUTO-002: กด Cancel ระหว่าง Auto SOS Countdown
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. Trigger Auto SOS (G-force > 12.0f)
  2. กดปุ่ม "ยกเลิก" ระหว่าง countdown 10 วินาที
- **Expected Result:** ยกเลิก countdown, ไม่ส่ง SMS, ไม่บันทึก Firebase

---

### TC-AUTO-003: รอ Auto SOS Countdown ครบ 10 วินาที
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. Trigger Auto SOS
  2. ไม่กดยกเลิก รอจนครบ 10 วินาที
- **Expected Result:** ส่ง SMS อัตโนมัติ, บันทึก Firebase, เหมือน Manual SOS

---

### TC-AUTO-004: ปิด Auto SOS Service แล้วเขย่าโทรศัพท์
- **Priority:** High | **Environment:** `[DEV]`
- **Steps:**
  1. ไป Settings > ปิด Auto SOS toggle
  2. เขย่าโทรศัพท์แรง ๆ
- **Expected Result:** ไม่เกิด Auto SOS countdown ไม่มีอะไรเกิดขึ้น

---

### TC-AUTO-005: แรงสั่นสะเทือนต่ำกว่า Threshold (ไม่เกิน 12.0f)
- **Priority:** Medium | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. เปิด Auto SOS Service
  2. เขย่าโทรศัพท์เบา ๆ (หรือตั้งค่า G-force ไว้ที่ 8.0f ใน Emulator)
- **Expected Result:** ไม่เกิด Auto SOS countdown

---

### TC-AUTO-006: เขย่าแล้วหยุด แล้วเขย่าใหม่ระหว่าง Countdown
- **Priority:** Medium | **Environment:** `[DEV]`
- **Steps:**
  1. Trigger Auto SOS countdown
  2. ระหว่าง countdown เขย่าซ้ำอีกครั้ง
- **Expected Result:** Countdown ไม่ reset หรือ duplicate, จัดการ event ได้อย่างถูกต้อง

---

### TC-AUTO-007: Auto SOS ขณะหน้าจอล็อก
- **Priority:** High | **Environment:** `[DEV]`
- **Steps:**
  1. เปิด Auto SOS Service
  2. ล็อกหน้าจอโทรศัพท์
  3. เขย่าโทรศัพท์แรง ๆ
- **Expected Result:** แสดง countdown บน Lock Screen หรือส่ง SOS อัตโนมัติโดยไม่ต้องปลดล็อก

---

### TC-AUTO-008: Auto SOS ขณะแอปถูกปิดสนิท (Process Killed)
- **Priority:** Medium | **Environment:** `[DEV]`
- **Steps:**
  1. เปิด Auto SOS Service
  2. Swipe ปิดแอปจาก Recent Apps
  3. เขย่าโทรศัพท์
- **Expected Result:** หาก Service เป็น Foreground Service ควรยังทำงาน, หากไม่ใช่ให้ระบุพฤติกรรมที่คาดหวัง

---

## 7. TC-VOL — Hidden SOS Volume

### TC-VOL-001: กดลดเสียง 5 ครั้งภายใน 2 วินาที
- **Priority:** High | **Environment:** `[DEV]` (ต้องใช้ Hardware Volume Button)
- **Precondition:** เปิด Volume SOS Service ใน Settings
- **Steps:**
  1. กดปุ่มลดเสียง 5 ครั้งติดต่อกันภายใน 2 วินาที
- **Expected Result:** Trigger SOS (countdown หรือส่งทันที ขึ้นอยู่กับ implementation)

---

### TC-VOL-002: กดลดเสียง 4 ครั้ง (ไม่ถึง Threshold)
- **Priority:** High | **Environment:** `[DEV]`
- **Steps:**
  1. กดปุ่มลดเสียง 4 ครั้งภายใน 2 วินาที
- **Expected Result:** ไม่เกิด SOS เสียงลดลงตามปกติ

---

### TC-VOL-003: กดลดเสียง 5 ครั้งแต่ช้าเกิน 2 วินาที
- **Priority:** High | **Environment:** `[DEV]`
- **Steps:**
  1. กดปุ่มลดเสียงครั้งที่ 1–3 ภายใน 1 วินาที
  2. หยุดพัก แล้วกดครั้งที่ 4–5 หลังจาก 2 วินาทีผ่านไปแล้ว
- **Expected Result:** ไม่เกิด SOS เนื่องจาก window 2 วินาที reset แล้ว

---

### TC-VOL-004: ปิด Volume SOS แล้วกดลดเสียง 5 ครั้ง
- **Priority:** High | **Environment:** `[DEV]`
- **Steps:**
  1. ปิด Volume SOS toggle ใน Settings
  2. กดลดเสียง 5 ครั้งเร็ว ๆ
- **Expected Result:** ไม่เกิด SOS เสียงลดลงตามปกติ

---

### TC-VOL-005: กดลดเสียงขณะแอปอยู่ใน Background
- **Priority:** High | **Environment:** `[DEV]`
- **Steps:**
  1. เปิด Volume SOS Service
  2. กด Home ให้แอปไปอยู่ Background
  3. กดลดเสียง 5 ครั้งเร็ว ๆ
- **Expected Result:** Trigger SOS ได้แม้แอปอยู่ Background

---

### TC-VOL-006: กดลดเสียงขณะหน้าจอล็อก
- **Priority:** High | **Environment:** `[DEV]`
- **Steps:**
  1. เปิด Volume SOS Service
  2. ล็อกหน้าจอ
  3. กดลดเสียง 5 ครั้งเร็ว ๆ
- **Expected Result:** Trigger SOS ได้โดยไม่ต้องปลดล็อก

---

### TC-VOL-007: กดลดเสียงระหว่างกำลัง Countdown SOS อยู่แล้ว
- **Priority:** Low | **Environment:** `[DEV]`
- **Steps:**
  1. Trigger SOS (Manual หรือ Auto) จนแสดง countdown
  2. กดลดเสียง 5 ครั้งเร็ว ๆ
- **Expected Result:** ไม่เกิด duplicate SOS หรือ countdown ซ้อน

---

## 8. TC-VOICE — Hidden SOS Voice Command

> **อัปเดต v1.1:** Voice Command implement แล้วด้วย `SpeechRecognizer` จริง รองรับ `th-TH` ฟังต่อเนื่อง restart ทุก 1.5s (BUG-001 แก้แล้ว)

### TC-VOICE-001: เปิด Voice SOS Toggle ใน Settings
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. ไปที่ Settings
  2. เปิด Voice SOS toggle
  3. บันทึก Settings
- **Expected Result:** Toggle เปิดได้ แอปเริ่มฟังเสียงผ่าน SpeechRecognizer ทันที, ไม่ crash

---

### TC-VOICE-002: ทดสอบ Voice Command ขณะ Service เปิด ✅ (BUG-001 แก้แล้ว)
- **Priority:** High | **Environment:** `[DEV]`
- **Steps:**
  1. เปิด Voice SOS toggle และตั้งค่าคำสั่งเสียงลับ เช่น "ช่วยด้วย"
  2. พูดคำสั่งเสียงลับชัดเจน
- **Expected Result:** แอปตรวจจับคำสั่งและ trigger SOS: ส่ง SMS, บันทึก Firebase, สั่น, แสดง Notification

---

### TC-VOICE-003: ขออนุญาต Microphone Permission
- **Priority:** Medium | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. เปิด Voice SOS toggle ครั้งแรก
- **Expected Result:** แอปขอ RECORD_AUDIO permission ถ้ายังไม่ได้รับอนุญาต

---

### TC-VOICE-004: ปฏิเสธ Microphone Permission
- **Priority:** Medium | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. ปฏิเสธ RECORD_AUDIO permission
  2. พยายามเปิด Voice SOS
- **Expected Result:** แสดง explanation dialog หรือ redirect ไปยัง App Settings ไม่เกิด crash

---

## 9. TC-SAFE — Safe Place Screen

### TC-SAFE-001: เข้าหน้า Safe Place และโหลดข้อมูลสำเร็จ
- **Priority:** High | **Environment:** `[EMU/DEV]` (ต้องออนไลน์)
- **Precondition:** เปิด Location Services, มีอินเทอร์เน็ต
- **Steps:**
  1. ไปที่หน้า Safe Place
  2. รอโหลดข้อมูล
- **Expected Result:** แสดงรายชื่อสถานที่ใกล้เคียง (โรงพยาบาล, ตำรวจ, ดับเพลิง, ฯลฯ) พร้อมชื่อและระยะทาง

---

### TC-SAFE-002: Filter หมวดหมู่ "โรงพยาบาล"
- **Priority:** High | **Environment:** `[EMU/DEV]` (ต้องออนไลน์)
- **Steps:**
  1. เข้าหน้า Safe Place
  2. กด Filter "โรงพยาบาล"
- **Expected Result:** แสดงเฉพาะสถานที่ประเภท hospital/clinic ข้อมูลอื่นหายไปจากรายการ

---

### TC-SAFE-003: Filter หมวดหมู่ "ตำรวจ"
- **Priority:** High | **Environment:** `[EMU/DEV]` (ต้องออนไลน์)
- **Steps:**
  1. เข้าหน้า Safe Place
  2. กด Filter "ตำรวจ"
- **Expected Result:** แสดงเฉพาะสถานีตำรวจ

---

### TC-SAFE-004: Filter ครบทั้ง 5 หมวดหมู่
- **Priority:** Medium | **Environment:** `[EMU/DEV]` (ต้องออนไลน์)
- **Steps:**
  1. ทดสอบ Filter แต่ละอันจากทั้ง 5 หมวด: โรงพยาบาล, ตำรวจ, ดับเพลิง และหมวดที่เหลือ
- **Expected Result:** แต่ละ Filter แสดงข้อมูลตรงประเภทที่เลือก

---

### TC-SAFE-005: กดปุ่ม "โทร" จากรายการสถานที่
- **Priority:** High | **Environment:** `[DEV]`
- **Steps:**
  1. เข้าหน้า Safe Place
  2. เลือกสถานที่ที่มีเบอร์โทร
  3. กดปุ่ม "โทร"
- **Expected Result:** เปิดแอป Phone Dialer พร้อมเบอร์โทรที่กรอกไว้ล่วงหน้า

---

### TC-SAFE-006: กดปุ่ม "นำทาง" จากรายการสถานที่
- **Priority:** High | **Environment:** `[DEV]` (ต้องติดตั้ง Google Maps)
- **Steps:**
  1. เข้าหน้า Safe Place
  2. กดปุ่ม "นำทาง" ของสถานที่ใดก็ได้
- **Expected Result:** เปิด Google Maps App พร้อม destination ที่ตั้งค่าไว้
- **Known Issue Reference:** KC-001 (crash ถ้าไม่มี Google Maps)

---

### TC-SAFE-007: กดปุ่ม "นำทาง" เมื่อไม่มี Google Maps ติดตั้ง
- **Priority:** High | **Environment:** `[EMU]` (Emulator ปกติไม่มี Google Maps)
- **Steps:**
  1. ถอนการติดตั้ง Google Maps (หรือใช้ Emulator ที่ไม่มี)
  2. กดปุ่ม "นำทาง"
- **Expected Result:** แสดง dialog เลือก app อื่น หรือแจ้งเตือน "ต้องติดตั้ง Google Maps" ไม่เกิด crash (ActivityNotFoundException)
- **Known Issue Reference:** KC-001

---

### TC-SAFE-008: Safe Place ขณะออฟไลน์
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. ปิดอินเทอร์เน็ต
  2. เข้าหน้า Safe Place
- **Expected Result:** แสดง error message "ไม่มีการเชื่อมต่อ กรุณาเปิดอินเทอร์เน็ต" หรือแสดงข้อมูล cache ล่าสุด ไม่เกิด crash
- **Known Issue Reference:** KC-005

---

### TC-SAFE-009: ไม่มี Location Permission
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. ปฏิเสธ Location Permission
  2. เข้าหน้า Safe Place
- **Expected Result:** แสดง dialog ขอ permission หรือแสดงผลลัพธ์ด้วยพิกัดเริ่มต้น ไม่เกิด crash

---

### TC-SAFE-010: ไม่มีสถานที่ใกล้เคียงในรัศมีที่กำหนด
- **Priority:** Low | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. ตั้งพิกัด GPS ไปยังพื้นที่ห่างไกล (เช่น กลางทะเล)
  2. เข้าหน้า Safe Place
- **Expected Result:** แสดงข้อความ "ไม่พบสถานที่ในบริเวณนี้" ไม่แสดงรายการว่างโดยไม่อธิบาย

---

### TC-SAFE-011: Refresh ข้อมูล Safe Place
- **Priority:** Medium | **Environment:** `[EMU/DEV]` (ต้องออนไลน์)
- **Steps:**
  1. เข้าหน้า Safe Place แล้วโหลดข้อมูล
  2. เปลี่ยนพิกัด GPS
  3. กด Refresh (ถ้ามี) หรือออกแล้วกลับเข้ามาใหม่
- **Expected Result:** ข้อมูลอัปเดตตามพิกัดใหม่

---

## 10. TC-SET — Settings

### TC-SET-001: บันทึกชื่อและข้อมูลโปรไฟล์
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. ไปที่ Settings > Profile
  2. กรอกชื่อ, อายุ, หมู่เลือด, ข้อมูลสุขภาพ
  3. กด Save
- **Expected Result:** ข้อมูลบันทึกสำเร็จ แสดงใน UI และ sync ขึ้น Firebase

---

### TC-SET-002: เพิ่มผู้ติดต่อฉุกเฉิน 1 คน
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. ไปที่ Settings > ผู้ติดต่อฉุกเฉิน
  2. กด "เพิ่มผู้ติดต่อ"
  3. กรอกชื่อและเบอร์โทร
  4. กด Save
- **Expected Result:** ผู้ติดต่อปรากฏในรายการ ข้อมูลบันทึกลง Firebase

---

### TC-SET-003: เพิ่มผู้ติดต่อครบ 5 คน (จำนวนสูงสุด)
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. เพิ่มผู้ติดต่อจนครบ 5 คน
- **Expected Result:** เพิ่มได้ครบ 5 คน ปุ่ม "เพิ่มผู้ติดต่อ" ถูก disable หรือซ่อนหลังจากครบ 5 คน

---

### TC-SET-004: พยายามเพิ่มผู้ติดต่อคนที่ 6
- **Priority:** Medium | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. เพิ่มผู้ติดต่อครบ 5 คนแล้ว
  2. พยายามเพิ่มคนที่ 6
- **Expected Result:** แสดง error "สามารถเพิ่มผู้ติดต่อได้สูงสุด 5 คน" หรือปุ่มถูก disable

---

### TC-SET-005: ลบผู้ติดต่อฉุกเฉิน
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. Swipe หรือกดปุ่ม Delete บนผู้ติดต่อ
  2. ยืนยันการลบ
- **Expected Result:** ผู้ติดต่อหายจากรายการและลบออกจาก Firebase

---

### TC-SET-006: แก้ไขข้อมูลผู้ติดต่อ
- **Priority:** Medium | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. กดแก้ไขผู้ติดต่อ
  2. เปลี่ยนชื่อหรือเบอร์โทร
  3. กด Save
- **Expected Result:** ข้อมูลอัปเดตใน UI และ Firebase

---

### TC-SET-007: เพิ่มผู้ติดต่อด้วยเบอร์โทรผิดรูปแบบ
- **Priority:** Medium | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. กรอกเบอร์โทร: `abc`, `12`, `!@#$%`
  2. กด Save
- **Expected Result:** แสดง validation error "เบอร์โทรศัพท์ไม่ถูกต้อง"

---

### TC-SET-008: Toggle Auto SOS On/Off
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. เปิด Auto SOS toggle
  2. ปิด Auto SOS toggle
- **Expected Result:** Toggle สลับสถานะได้ถูกต้อง บันทึกค่าลง Firebase และค่ายังคงอยู่หลัง restart แอป

---

### TC-SET-009: Toggle Volume SOS On/Off
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. เปิด/ปิด Volume SOS toggle
- **Expected Result:** Toggle สลับสถานะได้ ค่าถูกบันทึกและคงอยู่หลัง restart แอป

---

### TC-SET-010: ข้อมูล Settings คงอยู่หลัง App Restart
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. ตั้งค่า Settings ทั้งหมด (โปรไฟล์, ผู้ติดต่อ, toggles)
  2. Force close แอป
  3. เปิดแอปใหม่
  4. ตรวจสอบ Settings
- **Expected Result:** ข้อมูลทุกอย่างยังคงอยู่ครบถ้วน

---

### TC-SET-011: ข้อมูล Settings sync กลับมาหลัง Login ใหม่
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. ตั้งค่า Settings ครบ
  2. Logout
  3. Login ด้วยบัญชีเดิม
  4. ตรวจสอบ Settings
- **Expected Result:** ข้อมูลทุกอย่าง restore กลับมาจาก Firebase ครบถ้วน

---

### TC-SET-012: บันทึก Settings ขณะออฟไลน์
- **Priority:** Medium | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. ปิดอินเทอร์เน็ต
  2. แก้ไข Settings และกด Save
- **Expected Result:** บันทึกลง local storage ได้ เมื่อออนไลน์อีกครั้ง sync ขึ้น Firebase อัตโนมัติ หรือแจ้งเตือนผู้ใช้

---

### TC-SET-013: เลือกหมู่เลือดทุกประเภท
- **Priority:** Low | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. ทดสอบเลือก A, B, O, AB (บวก/ลบ) ทุกประเภท
  2. กด Save ในแต่ละครั้ง
- **Expected Result:** บันทึกหมู่เลือดทุกประเภทได้ถูกต้อง

---

## 11. TC-OFFLINE — Offline Testing

### TC-OFFLINE-001: เปิดแอปขณะออฟไลน์ (มี Session อยู่แล้ว)
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. Login แล้ว Force close แอป
  2. ปิดอินเทอร์เน็ต
  3. เปิดแอป
- **Expected Result:** แอปเปิดได้ เข้าสู่หน้าหลัก แสดงข้อมูล cached, บางฟีเจอร์อาจ disable

---

### TC-OFFLINE-002: SOS Manual ขณะออฟไลน์ (SMS ยังส่งได้)
- **Priority:** High | **Environment:** `[DEV]`
- **Steps:**
  1. ปิด WiFi / Mobile Data (คงสัญญาณ cellular ไว้)
  2. กดปุ่ม SOS
- **Expected Result:** ส่ง SMS สำเร็จ แจ้งเตือนผู้ใช้ว่า Firebase บันทึกไม่ได้ในขณะนี้

---

### TC-OFFLINE-003: Auto SOS ขณะออฟไลน์
- **Priority:** High | **Environment:** `[DEV]`
- **Precondition:** เปิด Auto SOS, ออฟไลน์
- **Steps:**
  1. Trigger Auto SOS
  2. รอ countdown ครบ
- **Expected Result:** ส่ง SMS ได้ถ้ามีสัญญาณ cellular, Firebase sync เมื่อออนไลน์อีกครั้ง

---

### TC-OFFLINE-004: หน้า Safe Place ขณะออฟไลน์
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. ปิดอินเทอร์เน็ต
  2. เข้าหน้า Safe Place
- **Expected Result:** แสดงข้อความ error ที่เข้าใจง่าย ไม่เกิด crash
- **Known Issue Reference:** KC-005

---

### TC-OFFLINE-005: กลับมาออนไลน์หลังจากออฟไลน์นาน
- **Priority:** Medium | **Environment:** `[EMU/DEV]`
- **Steps:**
  1. ออฟไลน์และใช้งานแอปสักพัก
  2. เปิดอินเทอร์เน็ตกลับ
- **Expected Result:** แอป sync ข้อมูลที่ค้างอยู่โดยอัตโนมัติ ไม่ต้อง restart

---

### TC-OFFLINE-006: ทดสอบ Location ขณะออฟไลน์
- **Priority:** Medium | **Environment:** `[DEV]`
- **Steps:**
  1. ปิดอินเทอร์เน็ต
  2. ตรวจสอบว่า GPS ยังทำงาน
- **Expected Result:** GPS ยังให้พิกัดได้ (ไม่พึ่ง Network Location) SOS ยังแนบพิกัดไปใน SMS ได้

---

## 12. TC-KNOWN — Known Issues Regression

> Test Cases ชุดนี้ทดสอบ Known Issues ที่พบจาก Code Review โดยตรง

### TC-KNOWN-001 (KC-001): Crash เมื่อกดนำทางแต่ไม่มี Google Maps ✅ แก้แล้ว (BUG-003)
- **Priority:** High | **Environment:** `[EMU]` หรือ `[DEV]` ที่ถอนการติดตั้ง Google Maps
- **Description:** เพิ่ม `resolveActivity()` check แล้ว — fallback เปิด browser แทน
- **Steps:**
  1. ถอนการติดตั้ง Google Maps
  2. กดปุ่ม "นำทาง" ใน Safe Place หรือหลัง SOS
- **Expected Result:** เปิด browser ไปยัง `google.com/maps/dir/...` แทน ไม่ crash
- **Regression:** ตรวจสอบว่ายังทำงานปกติเมื่อมี Google Maps อยู่ด้วย

---

### TC-KNOWN-002 (KC-002): Voice Command ไม่ได้ implement จริง ✅ แก้แล้ว (BUG-001)
- **Priority:** High | **Environment:** `[DEV]`
- **Description:** Implement SpeechRecognizer จริงแล้ว รองรับ th-TH
- **Steps:**
  1. เปิด Voice SOS toggle และตั้งคำสั่งลับ
  2. พูดคำสั่งเสียงลับ
- **Expected Result:** SOS trigger ทำงาน — ส่ง SMS, สั่น, แสดง Notification
- **Regression:** ทดสอบว่าพูดคำอื่นที่ไม่ใช่คำสั่งลับแล้วไม่ trigger

---

### TC-KNOWN-003 (KC-003): `auto_sos_enabled` ไม่ restore หลัง Logout/Login ✅ แก้แล้ว (BUG-002)
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Description:** `syncFromCloud()` restore `auto_sos_enabled` แล้ว
- **Steps:**
  1. เปิด Auto SOS
  2. Logout
  3. Login ด้วยบัญชีเดิม
  4. ตรวจสอบ Auto SOS toggle
- **Expected Result:** Auto SOS toggle แสดงค่าเดิมที่ตั้งไว้ก่อน logout

---

### TC-KNOWN-004 (KC-004): Firebase Data Inconsistency — 2 Save Paths ✅ แก้แล้ว (BUG-004)
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Description:** `saveProfile()` บันทึก `autoSosEnabled` แล้ว — 1 path เดียว
- **Steps:**
  1. บันทึก Settings ทั้งหมด
  2. ตรวจสอบ Firebase Console
- **Expected Result:** ทุก field รวมถึง `autoSosEnabled` ปรากฏใน Firebase node เดียวกัน

---

### TC-KNOWN-005 (KC-005): Safe Place ไม่มี Offline Cache
- **Priority:** Medium | **Environment:** `[EMU/DEV]`
- **Description:** Safe Place ดึงข้อมูลจาก OSM Overpass API ทุกครั้ง ไม่มี cache
- **Steps:**
  1. เข้าหน้า Safe Place ขณะออนไลน์ รอโหลด
  2. ปิดอินเทอร์เน็ต
  3. ออกจากหน้า Safe Place แล้วกลับเข้า
- **Expected Result (หลัง Fix):** แสดงข้อมูล cache ล่าสุด พร้อมระบุเวลาที่ cache
- **Current Behavior:** แสดง error ทันที ไม่มี cache

---

### TC-KNOWN-006 (KC-006): Google Maps API Key Hardcoded
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Description:** API Key ถูก hardcode ใน AndroidManifest.xml ซึ่งเป็นความเสี่ยงด้านความปลอดภัย
- **Steps:**
  1. ตรวจสอบ AndroidManifest.xml หรือ APK decompile
- **Expected Result (หลัง Fix):** API Key ถูกอ่านจาก `local.properties` หรือ Environment Variable ไม่ปรากฏใน source code
- **Current Behavior:** API Key ปรากฏใน AndroidManifest.xml โดยตรง

---

### TC-KNOWN-007: Race Condition ระหว่าง SOS Types
- **Priority:** Medium | **Environment:** `[DEV]`
- **Description:** ทดสอบว่าเกิด race condition เมื่อ Manual SOS และ Auto SOS trigger พร้อมกัน
- **Steps:**
  1. เริ่ม Manual SOS countdown
  2. ระหว่างนั้น Trigger Auto SOS (เขย่าโทรศัพท์)
- **Expected Result:** จัดการได้ถูกต้อง ส่ง SOS เพียงครั้งเดียว ไม่เกิด duplicate

---

### TC-KNOWN-008: Volume SOS และ Manual SOS พร้อมกัน
- **Priority:** Medium | **Environment:** `[DEV]`
- **Description:** กด Volume SOS ขณะ Manual SOS countdown กำลังทำงาน
- **Steps:**
  1. กดปุ่ม SOS บนหน้าหลัก (countdown เริ่ม)
  2. กดลดเสียง 5 ครั้งเร็ว ๆ
- **Expected Result:** ไม่เกิด duplicate SOS

---

## 13. TC-REG — Regression Tests (v1.1)

> ทดสอบหลังแก้ไข Bug เพื่อยืนยันว่าการแก้ไขทำงานถูกต้องและไม่ทำให้ฟีเจอร์อื่นพัง

### TC-REG-001: Voice SpeechRecognizer ฟังเสียงต่อเนื่อง (BUG-001)
- **Priority:** High | **Environment:** `[DEV]`
- **Steps:** เปิด Voice SOS → รอ 30 วิ → พูดคำสั่งลับ
- **Expected Result:** SOS trigger แม้ฟังมาสักพักแล้ว (restart loop ทำงาน)

### TC-REG-002: Auto SOS ยังอยู่หลัง Logout/Login (BUG-002)
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Steps:** เปิด Auto SOS → Logout → Login → เช็ค toggle
- **Expected Result:** Auto SOS toggle = ON

### TC-REG-003: นำทาง Fallback ไป Browser (BUG-003)
- **Priority:** High | **Environment:** `[EMU]`
- **Steps:** ถอน Google Maps → กดนำทาง
- **Expected Result:** เปิด browser, ไม่ crash

### TC-REG-004: Firebase มี autoSosEnabled field (BUG-004)
- **Priority:** Medium | **Environment:** `[EMU/DEV]`
- **Steps:** บันทึก Settings → เปิด Firebase Console
- **Expected Result:** field `autoSosEnabled` ปรากฏใน `/users/{uid}/`

### TC-REG-005: SOS ส่ง SMS ได้เมื่อออฟไลน์ (BUG-005)
- **Priority:** High | **Environment:** `[DEV]`
- **Steps:** ปิด WiFi/Data → กด SOS
- **Expected Result:** SMS ส่งได้ (cellular), popup แสดง fallback message

### TC-REG-006: Auto SOS ไม่ trigger จากเดินปกติ (BUG-006)
- **Priority:** High | **Environment:** `[DEV]`
- **Steps:** เดิน/วิ่ง/วางโทรศัพท์บนโต๊ะ
- **Expected Result:** ไม่มี Emergency Notification

### TC-REG-007: Hidden SOS ส่ง 1669 ถ้าไม่มีผู้ติดต่อ (BUG-007)
- **Priority:** High | **Environment:** `[DEV]`
- **Steps:** ลบผู้ติดต่อทั้งหมด → trigger Hidden SOS
- **Expected Result:** SMS ส่งไป 1669

### TC-REG-008: Logout หยุด Location Updates (BUG-009)
- **Priority:** Medium | **Environment:** `[EMU/DEV]`
- **Steps:** Login → เห็น Location update → Logout → เช็ค Logcat
- **Expected Result:** ไม่มี Location callback หลัง logout

### TC-REG-009: เบอร์ต่างประเทศใน SMS (BUG-010)
- **Priority:** Medium | **Environment:** `[DEV]`
- **Steps:** เพิ่ม Emergency Contact เบอร์ `+66812345678` → trigger SOS
- **Expected Result:** SMS ส่งไปที่ `+66812345678` ได้สำเร็จ

### TC-REG-010: ลืมรหัสผ่านส่งอีเมลได้ (BUG-012)
- **Priority:** High | **Environment:** `[EMU/DEV]`
- **Steps:** Login screen → กรอก Email → กด "ลืมรหัสผ่าน"
- **Expected Result:** Toast "ส่งอีเมลรีเซ็ตรหัสผ่านแล้ว", รับอีเมลจริง

---

## 14. สรุปจำนวน Test Cases

| หมวด | จำนวน TC | High | Medium | Low |
|---|---|---|---|---|
| TC-AUTH: Login/Register | 12 | 7 | 5 | 0 |
| TC-SOS: SOS Manual | 11 | 7 | 4 | 0 |
| TC-AUTO: Auto SOS | 8 | 5 | 3 | 0 |
| TC-VOL: Hidden SOS Volume | 7 | 6 | 0 | 1 |
| TC-VOICE: Voice Command | 4 | 2 | 2 | 0 |
| TC-SAFE: Safe Place | 11 | 6 | 3 | 2 |
| TC-SET: Settings | 13 | 7 | 5 | 1 |
| TC-OFFLINE: Offline Testing | 6 | 4 | 2 | 0 |
| TC-KNOWN: Known Issues | 8 | 5 | 3 | 0 |
| TC-REG: Regression (v1.1) | 10 | 7 | 3 | 0 |
| **รวมทั้งหมด** | **90** | **56** | **30** | **4** |

---

## ภาคผนวก A — Checklist ก่อนเริ่มทดสอบ

- [ ] ติดตั้ง Android Emulator (AVD) API Level 29+
- [ ] ติดตั้ง Physical Device (Android 10+) พร้อม SIM
- [ ] ตั้งค่า Firebase Test Project แยกจาก Production
- [ ] มีบัญชีทดสอบใน Firebase Auth
- [ ] เพิ่มเบอร์โทร QA Team เป็น Emergency Contact
- [ ] ติดตั้ง Google Maps บน Physical Device
- [ ] เปิด Location Services และอนุญาต SMS Permission
- [ ] บันทึก Firebase Database Console URL สำหรับตรวจสอบ

---

## ภาคผนวก B — Test Execution Log Template

| TC ID | ชื่อ Test Case | Environment | วันที่ทดสอบ | ผู้ทดสอบ | ผลลัพธ์ | หมายเหตุ |
|---|---|---|---|---|---|---|
| TC-AUTH-001 | Login ด้วยข้อมูลถูกต้อง | EMU | | | Pass/Fail | |
| TC-SOS-001 | กด SOS รอ countdown ครบ | DEV | | | Pass/Fail | |
| ... | | | | | | |

---

## ภาคผนวก C — Bug Report Template

```
Bug ID: BUG-XXXX
TC Reference: TC-XXX-XXX
วันที่พบ: YYYY-MM-DD
ผู้รายงาน:
Environment: Emulator / Physical Device (รุ่น: )
Android Version:
Priority: High / Medium / Low

Steps to Reproduce:
1.
2.
3.

Expected Result:
Actual Result:
Screenshot/Video: [แนบไฟล์]
Log (Logcat): [แนบ log ที่เกี่ยวข้อง]
```

---

*เอกสารนี้จัดทำโดย QA Team | ResQ Emergency Android App | Version 1.0 | 2026-03-17*
