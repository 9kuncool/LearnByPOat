package com.example.noai_test_app.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.noai_test_app.data.TokenManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale

@Composable
fun TokenTimerDisplay(
    modifier: Modifier = Modifier,
    onTokenExpired: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val tokenManager = remember { TokenManager(context) }
    val savedAt by tokenManager.tokenSavedAt.collectAsState(initial = null)
    var remainingSeconds by remember { mutableLongStateOf(3600L) }

    LaunchedEffect(savedAt) {
        val startTime = savedAt ?: return@LaunchedEffect
        val durationMs = 3600_000L // 1 ชั่วโมง (3,600 วินาที)
        while (isActive) {
            val now = System.currentTimeMillis()
            val remainingMs = (startTime + durationMs) - now
            if (remainingMs <= 0L) {
                remainingSeconds = 0L
                // เมื่อเวลาหมดอายุ (00:00) ให้สั่ง Auto Logout ทันที
                onTokenExpired?.invoke() ?: tokenManager.clearTokens()
                break
            } else {
                remainingSeconds = remainingMs / 1000L
                delay(1000L)
            }
        }
    }

    val hours = remainingSeconds / 3600
    val minutes = (remainingSeconds % 3600) / 60
    val seconds = remainingSeconds % 60

    val timeText = if (hours > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    Text(
        text = timeText,
        color = Color.White,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier
    )
}
