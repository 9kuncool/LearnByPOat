# Data Dictionary (พจนานุกรมข้อมูล) - ระบบ Waterbill

เอกสารสรุปโครงสร้างตาราง ชนิดข้อมูล (Data Type) และเงื่อนไขของฐานข้อมูล PostgreSQL (`public@waterbill`) ทั้ง 5 ตาราง

---

## 1. ตาราง `users` (ผู้ใช้งานระบบ / เจ้าหน้าที่)
เก็บข้อมูลบัญชีผู้ใช้สำหรับเข้าสู่ระบบและสิทธิ์การใช้งาน

| ลำดับ | Column Name | Data Type | Not Null | Default | คำอธิบาย |
| :---: | :--- | :--- | :---: | :--- | :--- |
| 1 | `id` | `serial4` | Yes | `nextval('users_id_seq')` | รหัสผู้ใช้งาน (Primary Key) |
| 2 | `username` | `varchar(100)` | Yes | - | ชื่อบัญชีผู้ใช้สำหรับเข้าสู่ระบบ |
| 3 | `password` | `varchar(255)` | Yes | - | รหัสผ่าน (ที่เข้ารหัสแล้ว) |
| 4 | `role` | `varchar(50)` | No | `'staff'` | บทบาท/สิทธิ์การใช้งาน (ค่าเริ่มต้นคือ `'staff'`) |
| 5 | `created_at` | `timestamptz` | No | `CURRENT_TIMESTAMP` | วันเวลาที่สร้างบัญชี |
| 6 | `updated_at` | `timestamptz` | No | `CURRENT_TIMESTAMP` | วันเวลาที่แก้ไขข้อมูลล่าสุด |

---

## 2. ตาราง `customers` (ข้อมูลผู้ใช้น้ำ)
เก็บข้อมูลส่วนตัวและที่อยู่ของลูกค้าที่ขอใช้น้ำประปา

| ลำดับ | Column Name | Data Type | Not Null | Default | คำอธิบาย |
| :---: | :--- | :--- | :---: | :--- | :--- |
| 1 | `id` | `serial4` | Yes | `nextval('customers_id_seq')` | รหัสผู้ใช้น้ำ (Primary Key) |
| 2 | `full_name` | `text` | Yes | - | ชื่อ-นามสกุล ของผู้ใช้น้ำ |
| 3 | `phone` | `text` | Yes | - | เบอร์โทรศัพท์ติดต่อ |
| 4 | `address` | `text` | No | - | ที่อยู่ติดตั้งมิเตอร์ / บ้านเลขที่ |
| 5 | `obt_id` | `int4` | No | - | รหัส อบต. สังกัด (Foreign Key อ้างอิง `obts.id`) |

---

## 3. ตาราง `meters` (ข้อมูลมิเตอร์น้ำ)
เก็บข้อมูลมิเตอร์น้ำที่ผูกกับผู้ใช้น้ำแต่ละราย (1 ลูกค้า มีได้หลายมิเตอร์)

| ลำดับ | Column Name | Data Type | Not Null | Default | คำอธิบาย |
| :---: | :--- | :--- | :---: | :--- | :--- |
| 1 | `id` | `serial4` | Yes | `nextval('meters_id_seq')` | รหัสมิเตอร์ในระบบ (Primary Key) |
| 2 | `customer_id` | `int4` | Yes | - | รหัสผู้ใช้น้ำเจ้าของมิเตอร์ (Foreign Key อ้างอิง `customers.id`) |
| 3 | `meter_serial` | `text` | Yes | - | หมายเลขซีเรียลบนตัวมิเตอร์น้ำ |
| 4 | `location` | `text` | No | - | ตำแหน่งหรือจุดที่ติดตั้งมิเตอร์ |
| 5 | `obt_id` | `int4` | No | - | รหัส อบต. สังกัด (Foreign Key อ้างอิง `obts.id`) |

---

## 4. ตาราง `readings` (บันทึกการจดหน่วยน้ำ)
เก็บประวัติการจดเลขมิเตอร์น้ำในแต่ละรอบเดือน

| ลำดับ | Column Name | Data Type | Not Null | Default | คำอธิบาย |
| :---: | :--- | :--- | :---: | :--- | :--- |
| 1 | `id` | `serial4` | Yes | `nextval('readings_id_seq')` | รหัสรายการจดหน่วย (Primary Key) |
| 2 | `meter_id` | `int4` | Yes | - | รหัสมิเตอร์ที่ทำการจด (Foreign Key อ้างอิง `meters.id`) |
| 3 | `billing_month` | `text` | Yes | - | รอบเดือนที่จดหน่วยน้ำ (เช่น `'2026-12'`) |
| 4 | `prev_reading` | `int4` | Yes | - | เลขมิเตอร์ครั้งก่อน |
| 5 | `curr_reading` | `int4` | Yes | - | เลขมิเตอร์ครั้งปัจจุบัน |
| 6 | `units_used` | `int4` | Yes | - | จำนวนหน่วยน้ำที่ใช้ไป (`curr_reading - prev_reading`) |

---

## 5. ตาราง `bills` (บิลเรียกเก็บค่าน้ำ)
เก็บข้อมูลใบแจ้งหนี้ค่าน้ำที่สร้างจากผลการจดหน่วยน้ำ

| ลำดับ | Column Name | Data Type | Not Null | Default | คำอธิบาย |
| :---: | :--- | :--- | :---: | :--- | :--- |
| 1 | `id` | `serial4` | Yes | `nextval('bills_id_seq')` | เลขที่บิลค่าน้ำ (Primary Key) |
| 2 | `reading_id` | `int4` | Yes | - | รหัสการจดหน่วยน้ำที่ใช้ออกบิล (Foreign Key อ้างอิง `readings.id`) |
| 3 | `amount` | `int4` | Yes | - | ยอดเงินค่าน้ำที่ต้องชำระ |
| 4 | `status` | `text` | Yes | `'UNPAID'` | สถานะการชำระเงิน (ค่าเริ่มต้นคือ `'UNPAID'`) |
| 5 | `due_date` | `timestamptz` | No | - | วันครบกำหนดชำระเงิน |
| 6 | `paid_date` | `timestamptz` | No | - | วันเวลาที่ลูกค้าชำระเงินเรียบร้อยแล้ว |

---

## 6. ตาราง `obts` (ข้อมูลองค์กรปกครองส่วนท้องถิ่น / อบต.)
เก็บข้อมูล อบต. แต่ละพื้นที่สำหรับแยกการจัดการผู้ใช้น้ำของเจ้าหน้าที่แต่ละเขต

| ลำดับ | Column Name | Data Type | Not Null | Default | คำอธิบาย |
| :---: | :--- | :--- | :---: | :--- | :--- |
| 1 | `id` | `serial4` | Yes | `nextval('obts_id_seq')` | รหัส อบต. (Primary Key) |
| 2 | `name` | `text` | Yes | - | ชื่อองค์กรปกครองส่วนท้องถิ่น / อบต. |
| 3 | `province` | `text` | No | - | ชื่อจังหวัด |
| 4 | `created_at` | `timestamptz` | No | `CURRENT_TIMESTAMP` | วันเวลาที่บันทึกข้อมูล |