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
import com.example.noai_test_app.data.RetrofitClient
import com.example.noai_test_app.model.House
import com.example.noai_test_app.model.HouseStatus
import com.example.noai_test_app.model.calcBill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HouseViewModel(application: Application) : AndroidViewModel(application) {
    private val houseDao = AppDatabase.getDatabase(application).houseDao()
    private val tokenManager = com.example.noai_test_app.data.TokenManager(application)

    private val _housesList = mutableStateListOf<House>()
    val housesList: List<House> get() = _housesList

    var isSyncing by mutableStateOf(false)
        private set

    var syncMessage by mutableStateOf<String?>(null)
        private set

    var apiError by mutableStateOf<String?>(null)
        private set

    var isLoading by mutableStateOf(false)
        private set

    var showUpdateSuccessDialog by mutableStateOf(false)
        private set

    var lastSyncSuccessTitle by mutableStateOf("✅ ซิงค์ข้อมูลสำเร็จ")
        private set

    var lastSyncSuccessMessage by mutableStateOf("อัปเดตข้อมูลล่าสุดแล้ว")
        private set

    private val prefs = application.getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE)

    var lastSyncTimeFormatted by mutableStateOf<String?>(
        prefs.getString("last_sync_time", null)
    )
        private set

    fun updateLastSyncTime() {
        val formatted = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm:ss", java.util.Locale.forLanguageTag("th-TH")).format(java.util.Date())
        lastSyncTimeFormatted = formatted
        prefs.edit().putString("last_sync_time", formatted).apply()
    }

    fun dismissUpdateSuccessDialog() {
        showUpdateSuccessDialog = false
    }

    fun triggerUpdateSuccessDialog(title: String = "✅ ซิงค์ข้อมูลสำเร็จ", message: String = "อัปเดตข้อมูลล่าสุดแล้ว") {
        lastSyncSuccessTitle = title
        lastSyncSuccessMessage = message
        updateLastSyncTime()
        showUpdateSuccessDialog = true
    }

    init {
        observeHouses()
        fetchHousesFromApi()
    }

    private fun observeHouses() {
        viewModelScope.launch(Dispatchers.IO) {
            tokenManager.obtId.collectLatest { currentObtId ->
                houseDao.getHousesByObtId(currentObtId).collectLatest { entities ->
                    withContext(Dispatchers.Main) {
                        _housesList.clear()
                        _housesList.addAll(entities.map { it.toHouse() })
                    }
                }
            }
        }
    }

    fun fetchHousesFromApi(isManual: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                isLoading = true
                apiError = null
            }
            try {
                var currentObtId = tokenManager.getObtIdSync()
                if (currentObtId.isNullOrBlank()) {
                    try {
                        val meResponse = try {
                            RetrofitClient.apiService.getAuthMe()
                        } catch (_: Exception) {
                            RetrofitClient.apiService.getApiAuthMe()
                        }
                        val meObtId = meResponse.getEffectiveObtId()
                        val meObtName = meResponse.getEffectiveObtName()
                        if (!meObtId.isNullOrBlank()) {
                            currentObtId = meObtId
                            val token = tokenManager.getAccessTokenSync()
                            if (!token.isNullOrBlank()) {
                                tokenManager.saveTokens(
                                    accessToken = token,
                                    refreshToken = tokenManager.getRefreshTokenSync(),
                                    obtId = meObtId,
                                    obtName = meObtName
                                )
                            }
                        }
                    } catch (_: Exception) {}
                }

                android.util.Log.d("WaterMeterApp", "[API] กำลังเรียก GET /customers (obtId: $currentObtId)...")
                val jsonElement = try {
                    try {
                        RetrofitClient.apiService.getCustomersRaw(tenantId = currentObtId)
                    } catch (_: Exception) {
                        RetrofitClient.apiService.getApiCustomersRaw(tenantId = currentObtId)
                    }
                } catch (e: Exception) {
                    android.util.Log.w("WaterMeterApp", "[API] ⚠️ ดึงข้อมูลด้วย tenant_id ไม่สำเร็จ กำลังลองดึงแบบไม่ระบุ tenant_id fallback: ${e.message}")
                    try {
                        RetrofitClient.apiService.getCustomersRaw(tenantId = null)
                    } catch (_: Exception) {
                        RetrofitClient.apiService.getApiCustomersRaw(tenantId = null)
                    }
                }
                val apiCustomers = com.example.noai_test_app.data.parseCustomersJson(jsonElement)
                android.util.Log.d("WaterMeterApp", "[API] 📥 ได้รับข้อมูลลูกค้าจำนวน ${apiCustomers.size} รายการจาก GET /customers:")
                apiCustomers.forEachIndexed { idx, c ->
                    val hNum = c.customerNo?.ifBlank { c.address } ?: c.address ?: "N/A"
                    val oName = c.getEffectiveOwnerName()
                    val pMeter = c.getPrimaryMeterId() ?: "ไม่มีมิเตอร์แนบมา"
                    android.util.Log.d("WaterMeterApp", "  [$idx] customer_id: ${c.id} | บ้านเลขที่ (address/no): $hNum | ชื่อ: $oName | meter_id: $pMeter")
                }

                if (apiCustomers.isNotEmpty()) {
                    val fetchedHouses = apiCustomers.map { c ->
                        val houseNum = c.customerNo?.ifBlank { c.address } ?: c.address ?: "N/A"
                        val customerId = c.id?.ifBlank { houseNum } ?: houseNum

                        // 1. ดึงข้อมูลมิเตอร์น้ำของผู้ใช้น้ำคนนี้ (จาก JSON ซ้อนกัน หรือยิง GET /meters/customer/{customerId})
                        val primaryMeterId = c.getPrimaryMeterId()
                        val realMeterId = try {
                            if (!primaryMeterId.isNullOrBlank()) {
                                primaryMeterId
                            } else {
                                val meterElement = RetrofitClient.apiService.getMetersByCustomer(customerId)
                                val parsedMeterId = com.example.noai_test_app.data.parseMeterIdJson(meterElement)
                                val parsedSerial = com.example.noai_test_app.data.parseMeterSerialJson(meterElement)
                                android.util.Log.d("WaterMeterApp", "[API] 📥 GET /meters/customer/$customerId -> meter_id: $parsedMeterId | meter_serial: $parsedSerial | Response: $meterElement")
                                parsedMeterId
                            }
                        } catch (e: Exception) {
                            android.util.Log.w("WaterMeterApp", "[API] ⚠️ เรียก GET /meters/customer/$customerId ล้มเหลว: ${e.message}")
                            null
                        }

                        // 2. ดึงเลขมิเตอร์ล่าสุดผ่าน GET /readings/meter/{meterId}/latest
                        val targetMeterId = realMeterId ?: customerId
                        val readingData = try {
                            val readingElement = RetrofitClient.apiService.getLatestReading(targetMeterId)
                            com.example.noai_test_app.data.parseLatestReadingDetails(readingElement)
                        } catch (_: Exception) {
                            try {
                                val readingElement = RetrofitClient.apiService.getLatestReading(houseNum)
                                com.example.noai_test_app.data.parseLatestReadingDetails(readingElement)
                            } catch (_: Exception) {
                                null
                            }
                        }

                        val prevReading = readingData?.prevReading ?: c.getEffectiveLastReading()
                        val currReading = readingData?.currReading ?: c.getEffectiveCurrReading()

                        val calculatedBillFromLogic = if (currReading != null && currReading >= prevReading) calcBill(prevReading, currReading) else null
                        val bill = c.getEffectiveBillAmount() ?: calculatedBillFromLogic
                        val houseStatus = if (currReading != null || bill != null) HouseStatus.RECORDED else HouseStatus.UNRECORDED

                        HouseEntity(
                            houseNumber = houseNum,
                            ownerName = c.getEffectiveOwnerName(),
                            status = houseStatus.name,
                            lastMonthReading = prevReading,
                            currentMonthReading = currReading,
                            calculatedBill = if (bill != null && bill >= 0) bill else null,
                            note = null,
                            isSynced = bill != null,
                            meterId = realMeterId,
                            obtId = currentObtId ?: c.tenantId
                        )
                    }
                    for (entity in fetchedHouses) {
                        val existing = houseDao.getHouseByNumber(entity.houseNumber)
                        if (existing == null) {
                            houseDao.insertHouse(entity)
                        } else {
                            val updatedOwnerName = if (entity.ownerName != "ไม่ระบุชื่อ" && entity.ownerName.isNotBlank()) entity.ownerName else existing.ownerName
                            val updatedStatus = if (entity.status == HouseStatus.RECORDED.name) entity.status else existing.status
                            val updatedCurrReading = if (entity.currentMonthReading != null) entity.currentMonthReading else existing.currentMonthReading
                            val updatedBill = if (entity.calculatedBill != null) entity.calculatedBill else existing.calculatedBill
                            val updatedMeterId = entity.meterId ?: existing.meterId

                            houseDao.updateHouse(
                                existing.copy(
                                    ownerName = updatedOwnerName,
                                    status = updatedStatus,
                                    lastMonthReading = entity.lastMonthReading,
                                    currentMonthReading = updatedCurrReading,
                                    calculatedBill = updatedBill,
                                    meterId = updatedMeterId
                                )
                            )
                        }
                    }
                    withContext(Dispatchers.Main) {
                        apiError = null
                        updateLastSyncTime()
                        if (isManual) {
                            lastSyncSuccessTitle = "✅ ดึงข้อมูลสำเร็จ"
                            lastSyncSuccessMessage = "อัปเดตข้อมูลล่าสุดจากเซิร์ฟเวอร์เรียบร้อยแล้ว"
                            showUpdateSuccessDialog = true
                        }
                    }
                } else if (houseDao.getCount() == 0) {
                    withContext(Dispatchers.Main) {
                        apiError = "ℹ️ เชื่อมต่อ API สำเร็จ แต่ไม่พบข้อมูลผู้ใช้น้ำในเซิร์ฟเวอร์ (0 รายการ)"
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("WaterMeterApp", "[API] ❌ เรียก GET customers ล้มเหลว: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    apiError = "⚠️ ไม่สามารถเชื่อมต่อ API (${RetrofitClient.BASE_URL}) ได้: ${e.localizedMessage ?: "เกิดข้อผิดพลาดในการเชื่อมต่อเครือข่าย"}"
                }
            } finally {
                withContext(Dispatchers.Main) {
                    isLoading = false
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

    // ฟังก์ชันส่งข้อมูลเลขมิเตอร์ที่จดแล้วขึ้น API /readings (รองรับระบุรายการที่เลือก)
    fun syncUnsyncedData(targetHouseNumbers: Set<String>? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            android.util.Log.d("WaterMeterApp", "=== [Sync] เริ่มต้นกดปุ่มส่งข้อมูลขึ้นเซิร์ฟเวอร์ ===")
            withContext(Dispatchers.Main) {
                isSyncing = true
                syncMessage = null
            }

            try {
                val allUnsynced = houseDao.getUnsyncedHouses()
                val unsyncedList = if (targetHouseNumbers != null) {
                    allUnsynced.filter { targetHouseNumbers.contains(it.houseNumber) }
                } else {
                    allUnsynced
                }
                android.util.Log.d("WaterMeterApp", "[Sync] พบรายการบ้านที่ส่ง: ${unsyncedList.size} รายการ")

                if (unsyncedList.isEmpty()) {
                    android.util.Log.d("WaterMeterApp", "[Sync] ไม่มีรายการค้างส่ง")
                    withContext(Dispatchers.Main) {
                        syncMessage = "ℹ️ ไม่มีข้อมูลที่ต้องส่ง (โปรดเลือกรายการที่ต้องการส่ง)"
                        isSyncing = false
                    }
                    return@launch
                }

                val syncedNumbers = mutableListOf<String>()
                val billingMonthFormatted = java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.US).format(java.util.Date())
                val currentObtId = tokenManager.getObtIdSync()

                for (entity in unsyncedList) {
                    val house = entity.toHouse()
                    val houseNum = house.houseNumber.trim()

                    // 1. ดึง meter_id จาก Room DB ก่อน
                    var resolvedMeterIdInt: Int? = house.meterId?.toIntOrNull()

                    // 2. หากยังไม่มี meter_id ใน Room DB ให้ดึงข้อมูลลูกค้าจากเซิร์ฟเวอร์เพื่อจับคู่บ้านเลขที่กับ customer_id และ meter_id จริง
                    if (resolvedMeterIdInt == null) {
                        try {
                            val customersJson = try {
                                RetrofitClient.apiService.getCustomersRaw(tenantId = currentObtId)
                            } catch (_: Exception) {
                                try {
                                    RetrofitClient.apiService.getCustomersRaw(tenantId = null)
                                } catch (_: Exception) {
                                    RetrofitClient.apiService.getApiCustomersRaw(tenantId = null)
                                }
                            }
                            val customersList = com.example.noai_test_app.data.parseCustomersJson(customersJson)
                            val cleanHouseNum = houseNum.split(" ").firstOrNull()?.trim() ?: houseNum

                            val matchedCustomer = customersList.firstOrNull { c ->
                                c.customerNo?.trim() == houseNum || 
                                c.address?.trim() == houseNum || 
                                c.id?.trim() == houseNum ||
                                c.customerNo?.trim() == cleanHouseNum ||
                                c.address?.trim() == cleanHouseNum
                            }

                            if (matchedCustomer != null) {
                                val custId = matchedCustomer.id?.ifBlank { houseNum } ?: houseNum

                                // 2.1 อ่าน meter_id จาก customer object ก่อน
                                var serverMeterId = matchedCustomer.getPrimaryMeterId()?.toIntOrNull()

                                // 2.2 หากไม่มีใน customer object ให้ยิง GET /meters/customer/{customerId}
                                if (serverMeterId == null) {
                                    try {
                                        val meterElement = RetrofitClient.apiService.getMetersByCustomer(custId)
                                        val parsedMeterIdStr = com.example.noai_test_app.data.parseMeterIdJson(meterElement)
                                        val parsedSerial = com.example.noai_test_app.data.parseMeterSerialJson(meterElement)
                                        android.util.Log.d("WaterMeterApp", "[Sync] 📥 GET /meters/customer/$custId -> meter_id: $parsedMeterIdStr | meter_serial: $parsedSerial | Response: $meterElement")
                                        serverMeterId = parsedMeterIdStr?.toIntOrNull()
                                    } catch (e: Exception) {
                                        android.util.Log.w("WaterMeterApp", "[Sync] ⚠️ GET /meters/customer/$custId ล้มเหลว: ${e.message}")
                                    }
                                }

                                if (serverMeterId != null) {
                                    resolvedMeterIdInt = serverMeterId
                                    houseDao.updateHouse(entity.copy(meterId = serverMeterId.toString()))
                                    android.util.Log.d("WaterMeterApp", "[Sync] 🎯 ค้นพบ meter_id จริงจากเซิร์ฟเวอร์: $serverMeterId (บ้าน $houseNum, customer_id: $custId)")
                                }
                            }
                        } catch (e: Exception) {
                            android.util.Log.w("WaterMeterApp", "[Sync] ⚠️ ไม่สามารถค้นหาข้อมูลมิเตอร์จากเซิร์ฟเวอร์ได้: ${e.message}")
                        }
                    }

                    if (resolvedMeterIdInt == null) {
                        throw IllegalStateException("ไม่พบข้อมูลมิเตอร์ของบ้านเลขที่ $houseNum ในระบบเซิร์ฟเวอร์ (โปรดกด 'ดึงข้อมูลจาก API' เพื่อโหลดมิเตอร์จริงก่อนส่ง)")
                    }

                    // 3. ตรวจสอบเลขมิเตอร์ล่าสุดจากเซิร์ฟเวอร์ก่อนส่ง
                    val serverLatestReading = try {
                        val readingElement = RetrofitClient.apiService.getLatestReading(resolvedMeterIdInt.toString())
                        com.example.noai_test_app.data.parseLatestReadingDetails(readingElement)
                    } catch (_: Exception) {
                        null
                    }

                    val serverLastReading = serverLatestReading?.currReading ?: serverLatestReading?.prevReading
                    val realPrevReading = if (serverLastReading != null && serverLastReading > house.lastMonthReading) {
                        serverLastReading
                    } else {
                        house.lastMonthReading
                    }

                    val currentReading = house.currentMonthReading
                    val effectiveCurrReading = currentReading ?: realPrevReading
                    val calculatedUnits = if (currentReading != null && currentReading >= realPrevReading) {
                        currentReading - realPrevReading
                    } else 0

                    val request = com.example.noai_test_app.data.RecordReadingRequest(
                        meterId = resolvedMeterIdInt,
                        billingMonth = billingMonthFormatted,
                        prevReading = realPrevReading,
                        currReading = effectiveCurrReading,
                        unitsUsed = calculatedUnits
                    )

                    android.util.Log.d("WaterMeterApp", "[Sync] กำลัง POST ข้อมูลบ้านเลขที่ ${house.houseNumber} (meter_id: $resolvedMeterIdInt, billing_month: $billingMonthFormatted, prev: $realPrevReading, curr: $effectiveCurrReading, units: $calculatedUnits) ไปยัง API /readings...")

                    RetrofitClient.apiService.recordReading(request)
                    syncedNumbers.add(house.houseNumber)
                    android.util.Log.d("WaterMeterApp", "[Sync] ✅ ส่งบ้านเลขที่ ${house.houseNumber} สำเร็จ!")
                }

                if (syncedNumbers.isNotEmpty()) {
                    houseDao.markAsSynced(syncedNumbers)
                    android.util.Log.d("WaterMeterApp", "[Sync] อัปเดตสถานะใน Room DB เป็น 'ส่งแล้ว' (isSynced = true) จำนวน ${syncedNumbers.size} รายการ")
                }

                withContext(Dispatchers.Main) {
                    syncMessage = "✅ ส่งข้อมูลสำเร็จแล้ว ${syncedNumbers.size} รายการ (ขึ้น 'ส่งแล้ว')"
                    lastSyncSuccessTitle = "✅ ส่งข้อมูลสำเร็จ"
                    lastSyncSuccessMessage = "ส่งข้อมูลขึ้นเซิร์ฟเวอร์เรียบร้อยแล้ว (${syncedNumbers.size} รายการ)"
                    updateLastSyncTime()
                    showUpdateSuccessDialog = true
                    isSyncing = false
                    android.util.Log.d("WaterMeterApp", "=== [Sync] จบกระบวนการส่งข้อมูลสำเร็จ ===")
                }
            } catch (e: retrofit2.HttpException) {
                val statusCode = e.code()
                val rawErrorBody = try { e.response()?.errorBody()?.string() } catch (_: Exception) { null }
                val parsedDetail = try {
                    if (!rawErrorBody.isNullOrBlank()) {
                        val jsonObj = org.json.JSONObject(rawErrorBody)
                        when {
                            jsonObj.has("message") -> jsonObj.getString("message")
                            jsonObj.has("error") -> jsonObj.getString("error")
                            jsonObj.has("msg") -> jsonObj.getString("msg")
                            else -> rawErrorBody
                        }
                    } else null
                } catch (_: Exception) {
                    rawErrorBody
                }

                var displayDetail = parsedDetail?.ifBlank { null } ?: rawErrorBody?.ifBlank { null } ?: e.message()
                if (statusCode == 422 && displayDetail.contains("น้อยกว่าเดือนก่อน")) {
                    displayDetail = "เลขมิเตอร์ที่จดน้อยกว่าหรือเท่ากับเลขมิเตอร์ล่าสุดในระบบเซิร์ฟเวอร์ (โปรดแก้ไขเลขมิเตอร์ให้มากกว่าเดือนก่อน)"
                }
                android.util.Log.e("WaterMeterApp", "❌ [SERVER ERROR DETECTED] Status Code: $statusCode | Detail: $displayDetail", e)
                withContext(Dispatchers.Main) {
                    syncMessage = "⚠️ Server Error ($statusCode): $displayDetail"
                    isSyncing = false
                }
            } catch (e: Exception) {
                android.util.Log.e("WaterMeterApp", "[Sync] ❌ เกิดข้อผิดพลาดในการส่งข้อมูล: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    val errDetail = e.localizedMessage ?: "ไม่สามารถเชื่อมต่อเซิร์ฟเวอร์ได้"
                    syncMessage = "⚠️ ส่งไม่สำเร็จ ($errDetail) - ข้อมูลบันทึกปลอดภัยอยู่ในเครื่องแล้ว รอส่งใหม่เมื่อมีเน็ต"
                    isSyncing = false
                }
            }
        }
    }

    fun clearSyncMessage() {
        syncMessage = null
    }

    fun clearLocalData() {
        viewModelScope.launch(Dispatchers.IO) {
            android.util.Log.d("WaterMeterApp", "🧹 [Logout] ทำการล้างข้อมูลทั้งหมดในเครื่อง (Room DB + DataStore + Prefs)...")
            houseDao.clearAllHouses()
            tokenManager.clearTokens()
            prefs.edit().remove("last_sync_time").apply()
            withContext(Dispatchers.Main) {
                _housesList.clear()
                lastSyncTimeFormatted = null
                apiError = null
                syncMessage = null
                android.util.Log.d("WaterMeterApp", "✅ [Logout] ล้างข้อมูลในเครื่องสำเร็จแล้ว")
            }
        }
    }
}
