# 📌 คู่มือ Tag Logcat เกี่ยวกับ API และ Authentication

เอกสารนี้รวบรวม **Logcat Tags** ทั้งหมดที่เกี่ยวข้องกับระบบ API, Network Request, JWT Token และการซิงค์ข้อมูลภายในแอปพลิเคชัน

---

## 🏷️ รายการ Logcat Tags ในโปรเจค

### 1. `WaterMeterApp_API`
- **ไฟล์ที่ใช้งาน**: `com/example/noai_test_app/data/RetrofitClient.kt`
- **คำอธิบาย**: บันทึกรายละเอียดการยิง HTTP Request/Response ผ่าน OkHttp Interceptor
- **ข้อมูลที่แสดง**:
  - 🚀 `[REQUEST] <METHOD> <URL>` - ข้อมูล Request Endpoint
  - 📦 `[REQUEST BODY]` - Payload ข้อมูลที่ส่งไป
  - 🔑 `[AUTH HEADER]` - การแนบ Bearer Token เข้ากับ Header
  - 🧪 `[MOCK MODE]` - แจ้งเตือนเมื่อใช้ Mock Token ในการทดสอบ
  - 📥 `[RESPONSE]` - Status Code ตอบกลับจาก Server
  - ✅ `[SERVER SUCCESS]` - HTTP 200/201 Success
  - 🚨 `[AUTH EXPIRED]` - HTTP 401 Unauthorized (Session หมดอายุ/Auto Logout)
  - ⚠️ `[SERVER ERROR]` / ❌ `[NETWORK/SERVER ERROR]` - เกิดข้อผิดพลาดของระบบ/เครือข่าย

---

### 2. `WaterMeterApp`
- **ไฟล์ที่ใช้งาน**: `HouseViewModel.kt`, `HouseDetailScreen.kt`
- **คำอธิบาย**: บันทึกการประมวลผลทางธุรกิจ, การดึงข้อมูล API และกระบวนการซิงค์ข้อมูล (Sync)
- **ข้อมูลที่แสดง**:
  - `[API]` - เรียกดึงรายชื่อลูกค้า `GET /customers` หรือ `/api/customers`
  - `[Sync]` - กระบวนการส่งข้อมูลบ้านที่บันทึกไว้ขึ้นเซิร์ฟเวอร์ด้วย `POST`
  - `[ViewModel]` - คำนวณค่าน้ำและบันทึกลง Room Database
  - `❌ [SERVER ERROR DETECTED]` - ข้อผิดพลาดเมื่อส่งข้อมูลไม่สำเร็จ

---

### 3. `LoginScreen`
- **ไฟล์ที่ใช้งาน**: `screens/LoginScreen.kt`
- **คำอธิบาย**: บันทึกสถานะกระบวนการเข้าสู่ระบบ (Login)
- **ข้อมูลที่แสดง**:
  - ✅ `API Login Success! Token: <token>` - เข้าสู่ระบบผ่าน API เซิร์ฟเวอร์จริงสำเร็จ
  - ✅ `Mock Login Success! Token: <mock_token>` - เข้าสู่ระบบด้วย Mock Account (`admin / 123456`)
  - ⚠️ `Server API Login Failed or Offline` - ไม่สามารถเชื่อมต่อ API เซิร์ฟเวอร์ได้

---

### 4. `TokenManager`
- **ไฟล์ที่ใช้งาน**: `data/TokenManager.kt`
- **คำอธิบาย**: บันทึกการจัดเก็บ Access Token เข้าสู่ DataStore Preferences
- **ข้อมูลที่แสดง**:
  - 🔑 `Token saved successfully! Token: <token>` - บันทึก Token ลงเครื่องสำเร็จ

---

## 🔍 การ Filter ใน Android Studio Logcat

พิมพ์ข้อความค้นหาช่อง Filter ในหน้าต่าง Logcat ของ Android Studio:

```text
tag:WaterMeterApp_API | tag:WaterMeterApp | tag:LoginScreen | tag:TokenManager
```

หรือค้นหาเฉพาะคำว่า:
```text
package:mine tag:WaterMeterApp_API
```
