package com.example.noai_test_app

import android.os.Bundle

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import android.app.Application
import androidx.lifecycle.ViewModelProvider
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.noai_test_app.model.House
import com.example.noai_test_app.model.HouseStatus
import com.example.noai_test_app.screens.EmployeeScreen
import com.example.noai_test_app.screens.HouseDetailScreen
import com.example.noai_test_app.screens.LoginScreen
import com.example.noai_test_app.screens.SyncScreen
import com.example.noai_test_app.ui.theme.NoAI_test_AppTheme

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.example.noai_test_app.components.TokenTimerDisplay
import com.example.noai_test_app.data.RetrofitClient
import com.example.noai_test_app.data.TokenManager
import kotlinx.coroutines.launch

class HouseListActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RetrofitClient.init(this)
        enableEdgeToEdge()
        setContent {
            NoAI_test_AppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.White
                ) {
                    MainAppScreen(modifier = Modifier.fillMaxSize())
                }
            }
        }
    }
}

@Composable
fun MainAppScreen(modifier: Modifier = Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val tokenManager = remember { TokenManager(context) }
    val tokenState by tokenManager.accessToken.collectAsState(initial = null)
    val coroutineScope = rememberCoroutineScope()

    var showSessionExpiredDialog by remember { mutableStateOf(false) }

    // ตั้งค่า Callback เมื่อ Session หมดอายุ (HTTP 401) ให้แสดง Pop-up แจ้งเตือน
    androidx.compose.runtime.LaunchedEffect(Unit) {
        RetrofitClient.setOnSessionExpiredListener {
            showSessionExpiredDialog = true
        }
    }

    // Pop-up แจ้งเตือนเมื่อ Session หมดอายุ (HTTP 401)
    if (showSessionExpiredDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = {
                showSessionExpiredDialog = false
                coroutineScope.launch {
                    tokenManager.clearTokens()
                }
            },
            title = {
                Text(
                    text = "⚠️ หมดเวลาการใช้งาน",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = Color(0xFFB71C1C)
                )
            },
            text = {
                Text(
                    text = "เซสชันของคุณหมดอายุแล้ว (HTTP 401) กรุณาเข้าสู่ระบบใหม่อีกครั้งเพื่อใช้งานต่อ",
                    fontSize = 15.sp,
                    color = Color.Black
                )
            },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = {
                        showSessionExpiredDialog = false
                        coroutineScope.launch {
                            tokenManager.clearTokens()
                        }
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFD32F2F)
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "เข้าสู่ระบบใหม่",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            },
            shape = RoundedCornerShape(16.dp),
            containerColor = Color.White
        )
    }

    val isLoggedIn = !tokenState.isNullOrBlank()

    if (!isLoggedIn) {
        LoginScreen(
            onLoginSuccess = { /* DataStore จะอัปเดต tokenState ให้สลับหน้าอัตโนมัติ */ },
            modifier = modifier,
        )
    } else {
        MainAuthenticatedScreen(
            onLogout = {
                coroutineScope.launch {
                    tokenManager.clearTokens()
                }
            },
            modifier = modifier,
        )
    }
}

@Composable
fun MainAuthenticatedScreen(
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HouseViewModel = if (androidx.compose.ui.platform.LocalInspectionMode.current) {
        val context = androidx.compose.ui.platform.LocalContext.current
        val previewApp = object : Application() {
            init {
                attachBaseContext(context)
            }
        }
        viewModel(
            factory = object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                    val vm = HouseViewModel(previewApp)
                    if (vm.housesList.isEmpty()) {
                        (vm.housesList as? MutableList<House>)?.addAll(
                            listOf(
                                House("105/2", "สมชาย ใจดี", HouseStatus.RECORDED, lastMonthReading = 100, currentMonthReading = 115, calculatedBill = 85),
                                House("101/1", "สมหญิง รักเรียน", HouseStatus.UNRECORDED, lastMonthReading = 120),
                                House("110/5", "วิชัย กล้าหาญ", HouseStatus.UNREADABLE, note = "มิเตอร์ชำรุด / มองไม่เห็นตัวเลข")
                            )
                        )
                    }
                    return vm as T
                }
            }
        )
    } else {
        viewModel()
    },
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0: หน้ารายการ, 1: หน้าส่งข้อมูล, 2: ข้อมูลพนักงาน
    var selectedHouseNumber by rememberSaveable { mutableStateOf<String?>(null) }

    val houses = viewModel.housesList
    val selectedHouse = houses.find { it.houseNumber == selectedHouseNumber }

    if (selectedHouse != null) {
        BackHandler {
            selectedHouseNumber = null
        }
        HouseDetailScreen(
            house = selectedHouse,
            onBackClick = { selectedHouseNumber = null },
            onSaveSuccess = {},
            viewModel = viewModel,
            modifier = modifier,
        )
    } else {
        val isRotating = viewModel.isLoading || viewModel.isSyncing
        val infiniteTransition = rememberInfiniteTransition(label = "fab_rotation")
        val rotationAngle by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000, easing = LinearEasing)
            ),
            label = "fab_angle"
        )

        if (viewModel.showUpdateSuccessDialog && selectedTab != 1) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { viewModel.dismissUpdateSuccessDialog() },
                title = {
                    Text(
                        text = viewModel.lastSyncSuccessTitle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color(0xFF2E7D32)
                    )
                },
                text = {
                    val syncTimeSuffix = viewModel.lastSyncTimeFormatted?.let { "\n(เวลา: $it)" } ?: ""
                    Text(
                        text = "${viewModel.lastSyncSuccessMessage}$syncTimeSuffix",
                        fontSize = 15.sp,
                        color = Color.Black
                    )
                },
                confirmButton = {
                    androidx.compose.material3.TextButton(
                        onClick = { viewModel.dismissUpdateSuccessDialog() }
                    ) {
                        Text(
                            text = "ตกลง",
                            fontWeight = FontWeight.Bold,
                            color = Color.Blue
                        )
                    }
                },
                shape = RoundedCornerShape(16.dp),
                containerColor = Color.White
            )
        }

        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = Color.White,
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        if (!isRotating) {
                            if (selectedTab == 1) {
                                viewModel.syncUnsyncedData()
                            } else {
                                viewModel.fetchHousesFromApi(isManual = true)
                            }
                        }
                    },
                    shape = CircleShape,
                    containerColor = Color.Blue,
                    contentColor = Color.White
                ) {
                    Icon(
                        imageVector = if (selectedTab == 1) Icons.Default.Send else Icons.Default.Refresh,
                        contentDescription = if (selectedTab == 1) "ส่งข้อมูลขึ้นเซิร์ฟเวอร์" else "ดึงข้อมูลล่าสุด",
                        tint = Color.White,
                        modifier = Modifier.rotate(if (isRotating) rotationAngle else 0f)
                    )
                }
            },
            bottomBar = {
                NavigationBar(
                    containerColor = Color.White,
                ) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(imageVector = Icons.Default.List, contentDescription = "รายการ") },
                        label = { Text("รายการ", color = Color.Black) },
                        colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.Black,
                            unselectedIconColor = Color.Gray,
                            selectedTextColor = Color.Black,
                            unselectedTextColor = Color.Black,
                            indicatorColor = Color.White.copy(alpha = 0.3f)
                        )
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(imageVector = Icons.Default.Send, contentDescription = "ส่งข้อมูล") },
                        label = { Text("ส่งข้อมูล", color = Color.Black) },
                        colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.Black,
                            unselectedIconColor = Color.Gray,
                            selectedTextColor = Color.Black,
                            unselectedTextColor = Color.Black,
                            indicatorColor = Color.White.copy(alpha = 0.3f)
                        )
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(imageVector = Icons.Default.Person, contentDescription = "พนักงาน") },
                        label = { Text("พนักงาน", color = Color.Black) },
                        colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.Black,
                            unselectedIconColor = Color.Gray,
                            selectedTextColor = Color.Black,
                            unselectedTextColor = Color.Black,
                            indicatorColor = Color.White.copy(alpha = 0.3f)
                        )
                    )
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {
                when (selectedTab) {
                    0 -> HouseListScreenContent(
                        viewModel = viewModel,
                        onHouseClick = { houseNumber -> selectedHouseNumber = houseNumber }
                    )
                    1 -> SyncScreen(
                        viewModel = viewModel
                    )
                    2 -> {
                        val context = androidx.compose.ui.platform.LocalContext.current
                        val tokenManager = remember { TokenManager(context) }
                        val usernameState by tokenManager.username.collectAsState(initial = null)
                        EmployeeScreen(
                            username = usernameState,
                            onLogout = {
                                viewModel.clearLocalData()
                                onLogout()
                            }
                        )
                    }
                }
            }
        }
    }
}


@Composable
fun HouseListScreenContent(
    viewModel: HouseViewModel,
    onHouseClick: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val tokenManager = remember { TokenManager(context) }
    val storedObtName by tokenManager.obtName.collectAsState(initial = null)
    val storedObtId by tokenManager.obtId.collectAsState(initial = null)
    val obtBadgeText = when {
        !storedObtName.isNullOrBlank() -> storedObtName
        !storedObtId.isNullOrBlank() -> "อบต. รหัส $storedObtId"
        else -> null
    }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedStatusFilter by rememberSaveable { mutableStateOf<HouseStatus?>(null) }

    val houses = viewModel.housesList
    val filteredHouses = houses.filter { house ->
        val matchesSearch = house.houseNumber.contains(searchQuery, ignoreCase = true) ||
                house.ownerName.contains(searchQuery, ignoreCase = true) ||
                house.status.label.contains(searchQuery, ignoreCase = true)
        val matchesStatus = (selectedStatusFilter == null) || (house.status == selectedStatusFilter)
        matchesSearch && matchesStatus
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
    ) {
        // Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Blue)
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (obtBadgeText != null) "รายการบ้าน - $obtBadgeText" else "รายการบ้าน",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            TokenTimerDisplay(
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }

        // API Connection Status Banner
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "🌐 เชื่อมต่อ API: ${com.example.noai_test_app.data.RetrofitClient.BASE_URL}",
                    fontSize = 12.sp,
                    color = Color(0xFF0D47A1),
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                viewModel.lastSyncTimeFormatted?.let { syncTime ->
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "🕒 ซิงค์ข้อมูลล่าสุด: $syncTime",
                        fontSize = 11.sp,
                        color = Color(0xFF1565C0),
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("ค้นหาบ้านเลขที่, ชื่อเจ้าของ, สถานะ...") },
            singleLine = true,
            textStyle = TextStyle(color = Color.Black, fontSize = 16.sp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.Black,
                unfocusedTextColor = Color.Black
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )

        // Status Filter Dropdown
        var filterExpanded by rememberSaveable { mutableStateOf(false) }
        val filters = listOf(
            null to "ทั้งหมด",
            HouseStatus.UNRECORDED to "ยังไม่จด",
            HouseStatus.RECORDED to "จดแล้ว",
            HouseStatus.UNREADABLE to "อ่านไม่ได้"
        )
        val currentSelectedLabel = filters.find { it.first == selectedStatusFilter }?.second ?: "ทั้งหมด"
        val currentCount = if (selectedStatusFilter == null) houses.size else houses.count { it.status == selectedStatusFilter }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .shadow(2.dp, RoundedCornerShape(12.dp))
                .background(Color(0xFFF5F5F5), RoundedCornerShape(12.dp))
                .clickable { filterExpanded = true }
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "สถานะ: $currentSelectedLabel ($currentCount)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                Text(text = "▼", fontSize = 12.sp, color = Color.Gray)
            }

            DropdownMenu(
                expanded = filterExpanded,
                onDismissRequest = { filterExpanded = false },
                modifier = Modifier.background(Color.White)
            ) {
                filters.forEach { (status, label) ->
                    val count = if (status == null) houses.size else houses.count { it.status == status }
                    DropdownMenuItem(
                        text = { Text("$label ($count)", color = Color.Black) },
                        onClick = {
                            selectedStatusFilter = status
                            filterExpanded = false
                        }
                    )
                }
            }
        }

        // API Error Banner
        if (viewModel.apiError != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3CD))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = viewModel.apiError!!,
                        color = Color(0xFF856404),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    androidx.compose.material3.OutlinedButton(
                        onClick = { viewModel.fetchHousesFromApi() },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Text("ลองใหม่", fontSize = 12.sp, color = Color.Blue)
                    }
                }
            }
        }

        // Loading Indicator
        if (viewModel.isLoading && houses.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    androidx.compose.material3.CircularProgressIndicator(color = Color.Blue)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("กำลังดึงข้อมูลบ้านจาก API...", fontSize = 14.sp, color = Color.Gray)
                }
            }
        } else if (filteredHouses.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (houses.isEmpty()) "ไม่พบข้อมูลบ้าน (กรุณาตรวจสอบการเชื่อมต่อ API)" else "ไม่พบข้อมูลบ้านที่ตรงกับการค้นหา",
                    fontSize = 14.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            // House List
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White),
            ) {
                items(filteredHouses) { house ->
                    HouseItem(
                        house = house,
                    ) {
                        onHouseClick(house.houseNumber)
                    }
                }
            }
        }
    }
}

@Composable
fun HouseItem(house: House, onClick: () -> Unit) {
    val (statusText, statusTextColor, statusBgColor) = when (house.status) {
        HouseStatus.RECORDED -> Triple("จดแล้ว", Color(0xFF1B5E20), Color(0xFFE8F5E9))
        HouseStatus.UNRECORDED -> Triple("ยังไม่จด", Color(0xFF616161), Color(0xFFF5F5F5))
        HouseStatus.UNREADABLE -> Triple("อ่านไม่ได้", Color(0xFFB71C1C), Color(0xFFFFEBEE))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = "บ้านเลขที่: ${house.houseNumber}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (house.status != HouseStatus.UNRECORDED) {
                        val (syncText, syncColor, syncBg) = if (house.isSynced) {
                            Triple("ส่งแล้ว ✅", Color(0xFF1B5E20), Color(0xFFE8F5E9))
                        } else {
                            Triple("ยังไม่ส่ง 📤", Color(0xFFE65100), Color(0xFFFFF3E0))
                        }
                        Box(
                            modifier = Modifier
                                .background(color = syncBg, shape = RoundedCornerShape(16.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = syncText,
                                color = syncColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .background(
                                color = statusBgColor,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = statusText,
                            color = statusTextColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "เจ้าของบ้าน: ${house.ownerName}",
                fontSize = 14.sp,
                color = Color.DarkGray
            )
            Spacer(modifier = Modifier.height(4.dp))

            val isRecorded = (house.status == HouseStatus.RECORDED) && (house.currentMonthReading != null)
            if (isRecorded) {
                val curr = house.currentMonthReading!!
                val prev = house.lastMonthReading
                val unitsUsed = if (curr >= prev) (curr - prev) else 0
                val bill = house.calculatedBill ?: com.example.noai_test_app.model.calcBill(prev, curr)

                Text(
                    text = "มิเตอร์เดือนก่อน: $prev | เดือนนี้: $curr หน่วย",
                    fontSize = 13.sp,
                    color = Color.DarkGray
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "ใช้น้ำไป: $unitsUsed หน่วย",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1565C0)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "ยอดค่าน้ำ: $bill บาท",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2E7D32)
                )
            } else {
                Text(
                    text = "มิเตอร์เดือนก่อน: ${house.lastMonthReading} หน่วย",
                    fontSize = 13.sp,
                    color = Color.Gray
                )
                if (!house.note.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "หมายเหตุ: ${house.note}",
                        fontSize = 13.sp,
                        color = Color(0xFFB71C1C)
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HouseListAppPreview() {
    NoAI_test_AppTheme {
        MainAuthenticatedScreen(onLogout = {})
    }
}
