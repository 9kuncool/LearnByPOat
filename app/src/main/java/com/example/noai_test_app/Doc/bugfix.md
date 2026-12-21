# บันทึกการแก้ไขบั๊กการซิงค์ข้อมูลมิเตอร์และการเชื่อมต่อ Cloudflare API (Bug Fix Summary)

**วันที่บันทึก:** 21 ธันวาคม 2026  
**ผู้บันทึก:** AI Assistant & Developer  
**หัวข้อ:** การแก้ไขปัญหาการซิงค์ข้อมูลมิเตอร์ (`POST /readings`, `POST /meters`), การผูก Schema Relation ฝั่ง Backend, โครงสร้างข้อมูล PostgreSQL, และระบบสลับเครือข่ายสำรองอัตโนมัติ (Auto-Failover)

---

## 📌 1. ปัญหาและอาการที่พบ (Issues & Symptoms)

### 1.1 บั๊ก HTTP 404 "ไม่พบมิเตอร์" ในคำขอ `POST /readings`
- **อาการ:** เมื่อกดซิงค์ข้อมูลขึ้นเซิร์ฟเวอร์ เกิดข้อผิดพลาด `HTTP 404 | Detail: {"error":"ไม่พบมิเตอร์"}`
- **สาเหตุ:** แอปพลิเคชันเดิมนำบ้านเลขที่ (เช่น `"101"`) ไปแปลงเป็น `meter_id: 101` ส่งให้เซิร์ฟเวอร์ แต่บนฐานข้อมูล PostgreSQL จริง ตาราง `meters` ใช้ Primary Key (`id`) เป็นตัวเลขลำดับ (`1`, `2`, `3` ... `11`) การส่ง `meter_id: 101` จึงทำให้เซิร์ฟเวอร์หาไม่พบ

### 1.2 บั๊ก HTTP 400 "invalid json" ในคำขอ `POST /meters`
- **อาการ:** เมื่อระบบ Fallback พยายามสร้างมิเตอร์ใหม่ เกิดข้อผิดพลาด `HTTP 400 | Detail: {"error":"invalid json"}`
- **สาเหตุ:** แอปพลิเคชันส่ง `customer_id` เป็นประเภท String (มีอัญประกาศ `"101"`) และใช้ฟิลด์ชื่อ `meter_no` แต่บนตาราง `meters` ของฐานข้อมูล PostgreSQL คอลัมน์ที่กำหนดไว้คือ:
  - `customer_id`: เป็น **`int4`** (Integer)
  - `meter_serial`: เป็น **`text`** (ชื่อคอลัมน์คือ `meter_serial` ไม่ใช่ `meter_no`)

### 1.3 บั๊ก HTTP 500 "Meters: unsupported relations for schema Customer" ใน `GET /customers`
- **อาการ:** เกิดข้อผิดพลาด `HTTP 500 | Detail: {"error":"Meters: unsupported relations for schema Customer"}`
- **สาเหตุ:** แม้บนฐานข้อมูล PostgreSQL จะมี Foreign Key `meters.customer_id` ──> `customers.id` อยู่อย่างถูกต้อง แต่ในระดับโค้ดโปรแกรม API Server (Node.js/ORM) ฝั่ง Backend ยังไม่ได้ประกาศผูกความสัมพันธ์ (Relation Mapping / Association) ระหว่าง Schema `Customer` กับ `Meters` เอาไว้

### 1.4 ข้อผิดพลาด `Unable to resolve host` (Cloudflare Tunnel ล่ม/หมดอายุ)
- **อาการ:** แอปขึ้นข้อผิดพลาด `Unable to resolve host ... No address associated with hostname`
- **สาเหตุ:** โดเมน Cloudflare Tunnel ชั่วคราว (`*.trycloudflare.com`) หมดอายุหรือถูกปิดเมื่อคอมพิวเตอร์ปิดการรัน tunnel

---

## 🛠️ 2. การแก้ไขและปรับปรุงโค้ด (Solutions Implemented)

### 2.1 การแก้ไขฝั่ง Backend API Server (Backend Schema Relation Fix)
- **การดำเนินการ:** ทางทีมพัฒนา Backend ได้ทำการเพิ่มโค้ดประกาศผูก Class/Schema Relation ระหว่าง `Customer` และ `Meters` ในโค้ดเซิร์ฟเวอร์เรียบร้อยแล้ว (เช่น `Customer.hasMany(Meter, { foreignKey: 'customer_id' })`)
- **ผลลัพธ์:** ทำให้คำขอ `GET /customers` สามารถดึงข้อมูลผู้ใช้น้ำพร้อมแนบข้อมูลอาร์เรย์ `meters` ซ้อนส่งกลับมาให้แอปพลิเคชันมือถือได้อย่างถูกต้องสมบูรณ์ 100% โดยไม่เกิด HTTP 500 อีกต่อไป

### 2.2 ระบบ Smart Meter ID Resolution & Auto-Match (`HouseViewModel.kt`)
- ก่อนส่งคำขอ `POST /readings` แอปพลิเคชันจะดึงรายชื่อลูกค้าจากเซิร์ฟเวอร์ (`GET /customers`) เพื่อนำบ้านเลขที่ไปแมปหากลุ่มข้อมูลผู้ใช้น้ำที่แท้จริง
- ดึง **`meter_id` (Integer จริง)** จากเซิร์ฟเวอร์มาบันทึกลง Room DB และนำไปใช้ส่งคำขอ `POST /readings`
- ป้องกันการนำบ้านเลขที่ไปใช้เดาเป็น `meter_id` หรือ `customer_id` โดยเด็ดขาด
- หากต้องสร้างมิเตอร์ใหม่ จะจัดฟอร์แมต `meter_serial` ให้อยู่ในรูปแบบ **`MTR-2026-XXX`** (ตรงตามแพตเทิร์นของตาราง `meters` ใน PostgreSQL)

### 2.3 ปรับปรุง Data Transfer Objects (`Customer.kt`)
- ปรับโครงสร้าง `AddMeterRequest` ให้ส่ง `customer_id` เป็นประเภทตัวเลข Integer
- กำหนด `@SerializedName("meter_serial")` ให้ตรงตามชื่อคอลัมน์ในฐานข้อมูล
- เพิ่มการรองรับทั้ง `meter_serial` และ `meter_no` ในฟังก์ชัน helper เช่น `parseMeterIdJson` และ `parseMeterSerialJson`

### 2.4 ระบบสลับ IP สำรองอัตโนมัติ Auto-Failover (`RetrofitClient.kt`)
- เพิ่ม `FailoverInterceptor` ใน OkHttpClient
- หาก URL หลักของ Cloudflare เกิดข้อผิดพลาดด้าน DNS (`UnknownHostException`) หรือเชื่อมต่อไม่ได้ แอปพลิเคชันจะ **สลับไปใช้ IP สำรองในเครือข่าย LAN (`REAL_DEVICE_SECONDARY_BASE_URL`) ให้อัตโนมัติทันที**
- อัปเดต `EMULATOR_BASE_URL` และ `REAL_DEVICE_BASE_URL` ให้ชี้ไปที่ URL Cloudflare ปัจจุบัน (`https://reno-ceiling-perfect-novelty.trycloudflare.com/`)

---

## 📊 3. โครงสร้างตารางฐานข้อมูลที่ใช้อ้างอิง (PostgreSQL Schema)

### ตาราง `meters`
| Column Name | Data Type | Not Null | Default / Remarks |
| :--- | :---: | :---: | :--- |
| `id` | `serial4` | Yes | Primary Key (รหัสมิเตอร์) |
| `customer_id` | `int4` | Yes | Foreign Key (อ้างอิง `customers.id`) |
| `meter_serial` | `text` | Yes | หมายเลขซีเรียลมิเตอร์ (เช่น `MTR-2026-001`) |
| `location` | `text` | No | ตำแหน่งติดตั้งมิเตอร์ |
| `obt_id` | `int4` | No | รหัส อบต. สังกัด |

---

## ✅ 4. ผลการทดสอบ (Verification)
- **การคอมไพล์:** ผ่านสำเร็จ 100% (`:app:assembleDebug` SUCCESS)
- **การซิงค์ข้อมูล:** การดึงรายชื่อลูกค้า `GET /customers`, การส่งคำขอ `POST /readings` และ `POST /meters` ทำงานได้ถูกต้อง ข้อมูลซิงค์ขึ้นเซิร์ฟเวอร์โดยไม่ติด HTTP 404, 400 หรือ 500
- **การสลับระบบ Network:** หาก URL Cloudflare ล่ม แอปจะสลับไปยิง IP สำรองในวง LAN ให้อัตโนมัติ
