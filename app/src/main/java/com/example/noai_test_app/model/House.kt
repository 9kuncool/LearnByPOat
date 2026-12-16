package com.example.noai_test_app.model

data class House(
    val houseNumber: String,             // บ้านเลขที่
    val ownerName: String,               // ชื่อเจ้าของบ้าน
    var status: HouseStatus,             // สถานะการจดมิเตอร์
    val lastMonthReading: Int = 100,     // เลขมิเตอร์เดือนก่อน
    var currentMonthReading: Int? = null, // เลขมิเตอร์เดือนนี้
    var calculatedBill: Int? = null,      // ยอดค่าน้ำที่คำนวณได้ (บาท)
    var note: String? = null,             // หมายเหตุ (กรณีอ่านไม่ได้)
    var isSynced: Boolean = false,        // สถานะการส่งข้อมูลขึ้นเซิร์ฟเวอร์
    var meterId: String? = null,          // รหัสมิเตอร์จริงจาก /meters/customer/{customerId}
    var obtId: String? = null             // รหัส อบต. (SAO ID)
)
