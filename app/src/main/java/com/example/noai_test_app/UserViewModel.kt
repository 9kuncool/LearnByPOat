package com.example.noai_test_app

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.noai_test_app.data.AppDatabase
import com.example.noai_test_app.data.RetrofitClient
import com.example.noai_test_app.data.User
import com.example.noai_test_app.data.UserEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class UserViewModel(application: Application) : AndroidViewModel(application) {
    private val userDao = AppDatabase.getDatabase(application).userDao()

    private val _usersList = mutableStateListOf<User>()
    val usersList: List<User> get() = _usersList

    var offlineMessage by mutableStateOf<String?>(null)
        private set

    var apiError by mutableStateOf<String?>(null)
        private set

    var isLoading by mutableStateOf(false)
        private set

    init {
        fetchUsers()
    }

    fun fetchUsers() {
        viewModelScope.launch(Dispatchers.IO) {
            withContext(Dispatchers.Main) {
                isLoading = true
                apiError = null
            }
            try {
                // 1. พยายามเรียก GET /customers หรือ /api/customers จาก API Server
                val jsonElement = try {
                    RetrofitClient.apiService.getCustomersRaw()
                } catch (_: Exception) {
                    RetrofitClient.apiService.getApiCustomersRaw()
                }
                val customers = com.example.noai_test_app.data.parseCustomersJson(jsonElement)
                val fetchedUsers = customers.mapIndexed { index, c ->
                    User(
                        id = index + 1,
                        name = c.fullName ?: "ไม่ระบุชื่อ",
                        username = c.customerNo ?: "N/A",
                        email = c.email ?: "-",
                        phone = c.phone ?: "-",
                        website = "ประเภท: ${c.customerType ?: "individual"} | ใช้น้ำ: ${c.monthlyUsage ?: 0} หน่วย"
                    )
                }

                userDao.insertAll(fetchedUsers.map { UserEntity.fromUser(it) })

                withContext(Dispatchers.Main) {
                    _usersList.clear()
                    _usersList.addAll(fetchedUsers)
                    offlineMessage = null
                    apiError = null
                }
            } catch (e: Exception) {
                // 2. หากไม่สามารถดึงจาก API ได้ ให้ดึงจากข้อมูลแคชใน Room DB
                val cachedEntities = userDao.getAllUsersSync()
                withContext(Dispatchers.Main) {
                    _usersList.clear()
                    _usersList.addAll(cachedEntities.map { it.toUser() })
                    apiError = "⚠️ ไม่สามารถเชื่อมต่อ API (http://10.0.2.2:8000/api/customers) ได้: ${e.localizedMessage ?: "ข้อผิดพลาดในการเชื่อมต่อเครือข่าย"}"
                    offlineMessage = "⚠️ ไม่สามารถเชื่อมต่อ API (http://10.0.2.2:8000/api/customers) - กำลังแสดงข้อมูลแคชล่าสุดในเครื่อง"
                }
            } finally {
                withContext(Dispatchers.Main) {
                    isLoading = false
                }
            }
        }
    }
}
