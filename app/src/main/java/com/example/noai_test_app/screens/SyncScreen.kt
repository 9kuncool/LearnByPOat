package com.example.noai_test_app.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.noai_test_app.HouseViewModel
import com.example.noai_test_app.components.TokenTimerDisplay
import com.example.noai_test_app.model.HouseStatus

@Composable
fun SyncScreen(viewModel: HouseViewModel) {
    val houses = viewModel.housesList
    val unsyncedHouses = houses.filter { (!it.isSynced) && (it.status != HouseStatus.UNRECORDED) }

    // State สำหรับเก็บรายการบ้านเลขที่ที่เลือกส่ง
    var selectedHouseNumbers by remember(unsyncedHouses) {
        mutableStateOf(unsyncedHouses.map { it.houseNumber }.toSet())
    }

    val allSelected = unsyncedHouses.isNotEmpty() && selectedHouseNumbers.size == unsyncedHouses.size

    // Popup AlertDialog เมื่อส่งข้อมูลสำเร็จในหน้า SyncScreen
    if (viewModel.showUpdateSuccessDialog) {
        AlertDialog(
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
                TextButton(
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Top Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Blue)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "หน้าส่งข้อมูล (Sync)",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            TokenTimerDisplay(
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
        ) {
            // Summary Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "สถานะการซิงค์ข้อมูล",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "รายการที่รอส่งขึ้นเซิร์ฟเวอร์: ${unsyncedHouses.size} รายการ",
                        fontSize = 15.sp,
                        color = if (unsyncedHouses.isNotEmpty()) Color(0xFFE65100) else Color(0xFF1B5E20),
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "เลือกแล้ว: ${selectedHouseNumbers.size} รายการ",
                        fontSize = 14.sp,
                        color = Color.Blue,
                        fontWeight = FontWeight.Bold
                    )
                    viewModel.lastSyncTimeFormatted?.let { syncTime ->
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "🕒 ซิงค์ข้อมูลล่าสุด: $syncTime",
                            fontSize = 13.sp,
                            color = Color.Gray,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (viewModel.syncMessage != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (viewModel.syncMessage!!.contains("✅")) Color(0xFFE8F5E9) else Color(0xFFFFF3CD)
                    )
                ) {
                    Text(
                        text = viewModel.syncMessage!!,
                        color = Color.Black,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Sync Action Button
            Button(
                onClick = { viewModel.syncUnsyncedData(selectedHouseNumbers) },
                enabled = selectedHouseNumbers.isNotEmpty() && !viewModel.isSyncing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Blue)
            ) {
                if (viewModel.isSyncing) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "กำลังส่งข้อมูล...", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Text(
                        text = if (selectedHouseNumbers.isEmpty()) "โปรดเลือกรายการที่ต้องการส่ง" else "ส่งข้อมูลที่เลือก (${selectedHouseNumbers.size} รายการ)",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Select All Header Row
            if (unsyncedHouses.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            selectedHouseNumbers = if (allSelected) {
                                emptySet()
                            } else {
                                unsyncedHouses.map { it.houseNumber }.toSet()
                            }
                        }
                    ) {
                        Checkbox(
                            checked = allSelected,
                            onCheckedChange = { checked ->
                                selectedHouseNumbers = if (checked) {
                                    unsyncedHouses.map { it.houseNumber }.toSet()
                                } else {
                                    emptySet()
                                }
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = Color.Blue,
                                checkmarkColor = Color.White
                            )
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "เลือกทั้งหมด",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    }

                    Text(
                        text = "เลือกแล้ว ${selectedHouseNumbers.size}/${unsyncedHouses.size} รายการ",
                        fontSize = 13.sp,
                        color = Color.Gray,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            if (unsyncedHouses.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "ไม่มีรายการค้างส่ง",
                        fontSize = 14.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(unsyncedHouses) { house ->
                        val isItemSelected = selectedHouseNumbers.contains(house.houseNumber)

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    selectedHouseNumbers = if (isItemSelected) {
                                        selectedHouseNumbers - house.houseNumber
                                    } else {
                                        selectedHouseNumbers + house.houseNumber
                                    }
                                },
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isItemSelected) Color(0xFFE3F2FD) else Color.White
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isItemSelected,
                                    onCheckedChange = { checked ->
                                        selectedHouseNumbers = if (checked) {
                                            selectedHouseNumbers + house.houseNumber
                                        } else {
                                            selectedHouseNumbers - house.houseNumber
                                        }
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = Color.Blue,
                                        checkmarkColor = Color.White
                                    )
                                )

                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 8.dp)
                                    ) {
                                        Text(
                                            text = "บ้านเลขที่: ${house.houseNumber}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = Color.Black
                                        )
                                        Text(
                                            text = "เจ้าของ: ${house.ownerName}",
                                            fontSize = 12.sp,
                                            color = Color.DarkGray
                                        )
                                        Text(
                                            text = "เดือนก่อน: ${house.lastMonthReading} ➔ เดือนนี้: ${house.currentMonthReading ?: "-"} หน่วย",
                                            fontSize = 12.sp,
                                            color = Color.Gray
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .background(Color(0xFFFFF3E0), shape = RoundedCornerShape(12.dp))
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "ยังไม่ส่ง 📤",
                                            color = Color(0xFFE65100),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
