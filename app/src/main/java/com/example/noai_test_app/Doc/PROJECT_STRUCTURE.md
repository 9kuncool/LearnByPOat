# 📂 โครงสร้างซอร์สโค้ดโปรเจกต์ (Project Source Code Directory Tree)

เอกสารนี้อธิบายโครงสร้างซอร์สโค้ดทั้งหมดภายในแพ็กเกจ `com.example.noai_test_app` (ไม่รวมโฟลเดอร์ `Doc/`) ในรูปแบบ **Directory Tree** พร้อมคำอธิบายหน้าที่ของแต่ละไฟล์อย่างละเอียด

---

## 🌳 โครงสร้างต้นไม้ (Directory Tree)

```text
com/example/noai_test_app/
│
├── HouseListActivity.kt            <-- Activity หลักของแอปพลิเคชัน (จัดทำ Navigation, BottomBar, TopBar, Pop-up 401, รายการบ้าน)
├── HouseViewModel.kt               <-- ViewModel หลักสำหรับจัดการสเตตข้อมูลบ้าน, ดึงข้อมูลจาก API, ซิงค์ข้อมูล, คำนวณค่าน้ำ
├── UserViewModel.kt                <-- ViewModel สำหรับจัดการข้อมูลลูกค้า/ผู้ใช้น้ำ (ดึงจาก API และแคชไว้ใน Room)
│
├── components/                     <-- โฟลเดอร์รวม UI Components ย่อยที่ใช้ซ้ำ
│   └── TokenTimerDisplay.kt        <-- คอมโพเนนต์แสดงผลเวลานับถอยหลังของ Token และส่งสัญญาณ Logout เมื่อหมดเวลา
│
├── data/                           <-- โฟลเดอร์จัดการชั้นข้อมูล (Data Layer / Database & Network)
│   ├── ApiService.kt               <-- Retrofit Interface กำหนด API Endpoints (Auth, Customers, Meters, Readings, Bills)
│   ├── AppDatabase.kt              <-- Room Database Singleton class สำหรับสร้างฐานข้อมูลในเครื่อง
│   ├── Customer.kt                 <-- Data Models และ Parser สกัดข้อมูล JSON จาก API (Customer, Meter, Reading, Bill, Login)
│   ├── HouseDao.kt                 <-- Room DAO Interface สำหรับ Query / Insert / Update / MarkSynced ข้อมูลบ้าน
│   ├── HouseEntity.kt              <-- Room Entity ตารางบ้านน้ำใน Local Database
│   ├── RetrofitClient.kt           <-- Singleton ตั้งค่า Retrofit, OkHttp Interceptors, Preemptive Refresh, Authenticator, IP Auto-Detect
│   ├── TokenManager.kt             <-- Class จัดเก็บและจัดการ Access Token, Refresh Token ลงใน DataStore Preferences
│   ├── User.kt                     <-- Data Model ชั้น UI สำหรับแสดงผลข้อมูลผู้ใช้น้ำ
│   ├── UserDao.kt                  <-- Room DAO Interface สำหรับจัดการข้อมูลผู้ใช้
│   └── UserEntity.kt               <-- Room Entity ตารางผู้ใช้น้ำใน Local Database
│
├── model/                          <-- โฟลเดอร์ Domain Models และ Business Logic
│   ├── House.kt                    <-- Domain Model ข้อมูลบ้านน้ำที่ใช้ประมวลผลในชั้น UI/ViewModel
│   ├── HouseStatus.kt              <-- Enum กำหนดสถานะบ้าน (RECORDED="จดแล้ว", UNRECORDED="ยังไม่จด", UNREADABLE="อ่านไม่ได้")
│   └── WaterCalculator.kt          <-- ฟังก์ชัน `calcBill()` คำนวณค่าน้ำตามอัตราก้าวหน้า (Progressive Rate)
│
├── screens/                        <-- โฟลเดอร์รวมหน้าจอหลักของแอปพลิเคชัน (Jetpack Compose Screens)
│   ├── EmployeeScreen.kt           <-- หน้าจอข้อมูลพนักงาน (แสดงโปรไฟล์พนักงานที่เข้าสู่ระบบ, สถานะการเชื่อมต่อ API, ปุ่ม Logout)
│   ├── HouseDetailScreen.kt        <-- หน้าจอรายละเอียดและบันทึกค่าน้ำ (กรอกเลขมิเตอร์เดือนนี้, คำนวณค่าน้ำสด, บันทึกลง Room)
│   ├── LoginScreen.kt              <-- หน้าจอเข้าสู่ระบบ (รองรับยิง API จริง และ Fallback เป็น Mock Login admin/123456)
│   └── SyncScreen.kt               <-- หน้าจอซิงค์ข้อมูล (เลือกลิสต์รายการบ้านที่ยังไม่ได้ส่ง แล้วยิง POST ขึ้นเซิร์ฟเวอร์)
│
└── ui/theme/                       <-- โฟลเดอร์ตั้งค่าธีมสไตล์ (Material Design 3 Theme)
    ├── Color.kt                    <-- กำหนดโทนสีต่างๆ ที่ใช้ในแอปพลิเคชัน
    ├── Theme.kt                    <-- ตั้งค่า MaterialTheme (Light/Dark Theme)
    └── Type.kt                     <-- กำหนดสไตล์แบบอักษร (Typography)
```

---

## 📝 คำอธิบายรายละเอียดของแต่ละไฟล์ (File Details)

### 📌 1. ไฟล์หลักใน Root Package (`com.example.noai_test_app/`)
* **`HouseListActivity.kt`** : จุดเริ่มต้นหลักของแอปพลิเคชัน (ComponentActivity) ทำหน้าที่ควบคุม Navigation สลับหน้าจอ (`MainAppScreen`), แถบ Bottom Navigation Bar (รายการ, ส่งข้อมูล, พนักงาน), แสดงผล Pop-up แจ้งเตือนเมื่อ HTTP 401 หมดเวลาการใช้งาน และการ์ดแสดงสถานะ API/เวลาซิงค์ล่าสุด
* **`HouseViewModel.kt`** : ViewModel ศูนย์กลางการจัดการข้อมูลบ้านน้ำ (Offline-First Architecture) ดึงข้อมูลจาก API (`GET /customers`), คำนวณค่าน้ำ, บันทึกลง Room DB, ซิงค์ข้อมูลขึ้นเซิร์ฟเวอร์ (`POST /readings`), และบันทึกเวลาที่ซิงค์สำเร็จล่าสุดลง `SharedPreferences`
* **`UserViewModel.kt`** : ViewModel จัดการรายชื่อผู้ใช้น้ำ ดึงข้อมูลจาก API และมีระบบ Fallback อ่านข้อมูลแคชจาก Room Database หากแอปอยู่ในสถานะออฟไลน์

---

### 🧩 2. โฟลเดอร์ `components/` (Shared UI Components)
* **`TokenTimerDisplay.kt`** : สวิตช์แสดงผลเวลานับถอยหลังของ Access Token บน Top App Bar แบบนับถอยหลังสด และส่งสัญญาณเพื่อสั่ง Logout เมื่อ Token หมดเวลา

---

### 🗄️ 3. โฟลเดอร์ `data/` (Data Access Layer)
* **`ApiService.kt`** : Retrofit Interface สำหรับระบุ Endpoints ในการเชื่อมต่อ API ทั้งหมด เช่น `/auth/login`, `/auth/refresh`, `/customers`, `/meters`, `/readings`, `/bills`
* **`AppDatabase.kt`** : Class Singleton ของ Room Database สำหรับสร้างและเปิดใช้งานฐานข้อมูล SQLite ภายในเครื่อง
* **`Customer.kt`** : Data Transfer Objects (DTOs) และ Helper Functions เช่น `parseCustomersJson()`, `LoginRequest`, `LoginResponse`, `RefreshTokenRequest`, `RefreshTokenResponse`, `RecordReadingRequest`
* **`HouseDao.kt`** : Data Access Object (DAO) กำหนดคำสั่ง SQL สำหรับ Query, Insert, Update ข้อมูลบ้าน และเปลี่ยนสถานะ `isSynced`
* **`HouseEntity.kt`** : Data Class ตาราง `houses` ใน Room Database ภายในเครื่อง
* **`RetrofitClient.kt`** : Singleton ตั้งค่าระบบ Network ทั้งหมด รองรับการสลับ IP อัตโนมัติ (Emulator `10.0.2.2` vs มือถือจริง `172.16.10.32`), การทำ **Preemptive Refresh Token** ก่อนหมดอายุ, การใช้ `OkHttp Authenticator` ดักจับ HTTP 401 และการแนบ `Bearer Token` ใน Request Header
* **`TokenManager.kt`** : Class บริหารจัดการบันทึก อ่าน และลบ Access Token, Refresh Token, User ID, Username ลงใน Jetpack DataStore Preferences
* **`User.kt`** : Data Class โมเดลผู้ใช้สำหรับชั้น UI
* **`UserDao.kt`** : Room DAO สำหรับจัดการตาราง `users`
* **`UserEntity.kt`** : Data Class ตาราง `users` ใน Room Database

---

### 💡 4. โฟลเดอร์ `model/` (Domain Layer & Business Logic)
* **`House.kt`** : Domain Model ข้อมูลบ้านที่ใช้แสดงผลในแอปพลิเคชัน
* **`HouseStatus.kt`** : Enum ประเภทสถานะการจดมิเตอร์ ได้แก่ `RECORDED` (จดแล้ว), `UNRECORDED` (ยังไม่จด), `UNREADABLE` (อ่านไม่ได้)
* **`WaterCalculator.kt`** : ฟังก์ชัน `calcBill(prevReading, currReading)` บรรจุตรรกะคำนวณค่าน้ำแบบขั้นบันได (Progressive Rate)

---

### 📱 5. โฟลเดอร์ `screens/` (Jetpack Compose UI Screens)
* **`EmployeeScreen.kt`** : หน้าจอโปรไฟล์พนักงาน แสดงชื่อผู้ใช้งานที่ล็อกอินเข้ามา, IP เซิร์ฟเวอร์ปัจจุบัน และปุ่มกดออกจากระบบ
* **`HouseDetailScreen.kt`** : หน้าจอกรอกเลขมิเตอร์น้ำของบ้านแต่ละหลัง มีระบบคำนวณค่าน้ำสดทันที, หน่วงเวลาบันทึก 2 วินาที (Coroutine) พร้อมปุ่มบันทึกลง Room DB
* **`LoginScreen.kt`** : หน้าจอเข้าสู่ระบบ ป้องกันปัญหาสเปซว่าง, รองรับยิง API จริง และมีระบบ Fallback เป็น Mock Account (`admin / 123456`) ยามไม่มีเน็ต
* **`SyncScreen.kt`** : หน้าจอส่งข้อมูลค้างส่ง แสดงรายการบ้านที่จดแล้วแต่ยังไม่ได้ส่งขึ้นเซิร์ฟเวอร์ (`isSynced = false`), รองรับปุ่มกด "เลือกทั้งหมด" และยิง POST ขึ้น API

---

### 🎨 6. โฟลเดอร์ `ui/theme/` (Design System & Styling)
* **`Color.kt`** : กำหนดจานสี (Color Palette) หลักของแอปพลิเคชัน
* **`Theme.kt`** : กำหนด MaterialTheme ปรับแต่งโทนสี Light Mode และ Dark Mode
* **`Type.kt`** : กำหนดสไตล์ฟอนต์ ข้อความ และความหนาบางของตัวอักษร
