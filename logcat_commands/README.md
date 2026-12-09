# 📁 โฟลเดอร์เก็บไฟล์คำสั่ง Logcat เกี่ยวกับ API

โฟลเดอร์นี้รวบรวมคู่มือและชุดคำสั่งสำหรับติดตามตรวจสอบ (Debug) การทำงานของระบบ **API, Interceptor, Access Token และการ Sync ข้อมูล** ผ่าน Logcat

---

## 📄 รายชื่อไฟล์ในโฟลเดอร์นี้

1. **[api_logcat_tags.md](api_logcat_tags.md)**
   - รายละเอียด Logcat Tag ทั้งหมด (`WaterMeterApp_API`, `WaterMeterApp`, `LoginScreen`, `TokenManager`)
   - รูปแบบข้อความและตัวอย่างที่ใช้ในระบบ

2. **[adb_logcat_commands.txt](adb_logcat_commands.txt)**
   - รวมคำสั่ง `adb logcat` สำหรับใช้งานใน Terminal / PowerShell / Command Prompt

---

## 💡 วิธีเปิดดู Logcat ใน Android Studio
1. เปิดแถบ **Logcat** ที่ด้านล่างของ Android Studio
2. ในช่องค้นหา ให้วางฟิลเตอร์ดังนี้:
   `tag:WaterMeterApp_API | tag:WaterMeterApp | tag:LoginScreen | tag:TokenManager`
