package com.example.noai_test_app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.noai_test_app.data.AppDatabase
import com.example.noai_test_app.data.HouseEntity
import com.example.noai_test_app.data.PostMeterRequest
import com.example.noai_test_app.data.RetrofitClient
import com.example.noai_test_app.example2.House
import com.example.noai_test_app.example2.HouseStatus
import com.example.noai_test_app.example2.calcBill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HouseViewModel(application: Application) : AndroidViewModel(application) {
    private val houseDao = AppDatabase.getDatabase(application).houseDao()

    private val _housesList = mutableStateListOf<House>()
    val housesList: List<House> get() = _housesList

    var isSyncing by mutableStateOf(false)
        private set

    var syncMessage by mutableStateOf<String?>(null)
        private set

    init {
        viewModelScope.launch(Dispatchers.IO) {
            if (houseDao.getCount() == 0) {
                AppDatabase.populateInitialData(houseDao)
            }
            houseDao.getAllHouses().collectLatest { entities ->
                withContext(Dispatchers.Main) {
                    _housesList.clear()
                    _housesList.addAll(entities.map { it.toHouse() })
                }
            }
        }
    }

    fun updateHouse(updatedHouse: House) {
        viewModelScope.launch(Dispatchers.IO) {
            // เมื่ออัปเดตข้อมูลบ้านใหม่หรือแก้ไข ให้กำหนดเป็นยังไม่ส่ง (isSynced = false) เพื่อรอ Sync ขึ้นเซิร์ฟเวอร์
            val houseToSave = updatedHouse.copy(isSynced = false)
            houseDao.updateHouse(HouseEntity.fromHouse(houseToSave))
        }
    }

    suspend fun getHouseByNumber(houseNumber: String): House? {
        return withContext(Dispatchers.IO) {
            houseDao.getHouseByNumber(houseNumber)?.toHouse()
        }
    }

    // Suspend function สำหรับคำนวณและบันทึกข้อมูลพร้อมหน่วงเวลา
    suspend fun calculateAndSaveMeter(house: House, thisMonthVal: Int): Pair<House, Int>? {
        android.util.Log.d("WaterMeterApp", "[ViewModel] calculateAndSaveMeter: เริ่มหน่วงเวลา 2 วินาที (บ้านเลขที่: ${house.houseNumber}, เดือนนี้: $thisMonthVal)...")
        kotlinx.coroutines.delay(2000)

        val bill = calcBill(house.lastMonthReading, thisMonthVal)
        if (bill != -1 && thisMonthVal >= house.lastMonthReading) {
            val updatedHouse = house.copy(
                status = HouseStatus.RECORDED,
                currentMonthReading = thisMonthVal,
                calculatedBill = bill,
                isSynced = false
            )
            updateHouse(updatedHouse)
            android.util.Log.d("WaterMeterApp", "[ViewModel] calculateAndSaveMeter: คำนวณค่าน้ำสำเร็จ ($bill บาท) และบันทึกลง Room DB เรียบร้อย")
            return Pair(updatedHouse, bill)
        }
        android.util.Log.w("WaterMeterApp", "[ViewModel] calculateAndSaveMeter: คำนวณค่าน้ำไม่สำเร็จ (ข้อมูลไม่ถูกต้อง)")
        return null
    }

    // ฟังก์ชันส่งข้อมูลเลขมิเตอร์ที่จดแล้วขึ้น jsonplaceholder (POST)
    fun syncUnsyncedData() {
        viewModelScope.launch(Dispatchers.IO) {
            android.util.Log.d("WaterMeterApp", "=== [Sync] เริ่มต้นกดปุ่ม 'ส่งข้อมูลทั้งหมดขึ้นเซิร์ฟเวอร์' ===")
            withContext(Dispatchers.Main) {
                isSyncing = true
                syncMessage = null
            }

            try {
                val unsyncedList = houseDao.getUnsyncedHouses()
                android.util.Log.d("WaterMeterApp", "[Sync] พบรายการบ้านที่ยังไม่ได้ส่ง (Unsynced): ${unsyncedList.size} รายการ")

                if (unsyncedList.isEmpty()) {
                    android.util.Log.d("WaterMeterApp", "[Sync] ไม่มีรายการค้างส่ง ข้อมูลซิงค์ครบถ้วนแล้ว")
                    withContext(Dispatchers.Main) {
                        syncMessage = "ℹ️ ไม่มีข้อมูลที่ต้องส่ง (ส่งครบทุกรายการแล้ว)"
                        isSyncing = false
                    }
                    return@launch
                }

                val syncedNumbers = mutableListOf<String>()

                for (entity in unsyncedList) {
                    val house = entity.toHouse()
                    val request = PostMeterRequest(
                        title = "บ้านเลขที่ ${house.houseNumber} (${house.status.label})",
                        body = "เจ้าของ: ${house.ownerName}, มิเตอร์เดือนนี้: ${house.currentMonthReading ?: "N/A"}, ค่าน้ำ: ${house.calculatedBill ?: 0} บาท, หมายเหตุ: ${house.note ?: "-"}"
                    )

                    android.util.Log.d("WaterMeterApp", "[Sync] กำลัง POST ข้อมูลบ้านเลขที่ ${house.houseNumber} ไปยัง jsonplaceholder...")
                    // POST ไปยัง jsonplaceholder.typicode.com/posts
                    val response = RetrofitClient.apiService.postMeterData(request)
                    if (response.id > 0) {
                        syncedNumbers.add(house.houseNumber)
                        android.util.Log.d("WaterMeterApp", "[Sync] ✅ ส่งบ้านเลขที่ ${house.houseNumber} สำเร็จ! (Post ID: ${response.id})")
                    }
                }

                if (syncedNumbers.isNotEmpty()) {
                    houseDao.markAsSynced(syncedNumbers)
                    android.util.Log.d("WaterMeterApp", "[Sync] อัปเดตสถานะใน Room DB เป็น 'ส่งแล้ว' (isSynced = true) จำนวน ${syncedNumbers.size} รายการ")
                }

                withContext(Dispatchers.Main) {
                    syncMessage = "✅ ส่งข้อมูลสำเร็จแล้ว ${syncedNumbers.size} รายการ (ขึ้น 'ส่งแล้ว')"
                    isSyncing = false
                    android.util.Log.d("WaterMeterApp", "=== [Sync] จบกระบวนการส่งข้อมูลสำเร็จ ===")
                }
            } catch (e: Exception) {
                android.util.Log.e("WaterMeterApp", "[Sync] ❌ เกิดข้อผิดพลาดในการส่งข้อมูล (โหมด Offline): ${e.message}", e)
                withContext(Dispatchers.Main) {
                    syncMessage = "⚠️ ไม่มีอินเทอร์เน็ต - ข้อมูลถูกเก็บบันทึกไว้ในเครื่องเรียบร้อยแล้ว รอส่งใหม่เมื่อมีเน็ต"
                    isSyncing = false
                    android.util.Log.d("WaterMeterApp", "=== [Sync] จบกระบวนการ (โหมด Offline: เก็บข้อมูลไว้ในเครื่องรอส่งใหม่) ===")
                }
            }
        }
    }

    fun clearSyncMessage() {
        syncMessage = null
    }
}
