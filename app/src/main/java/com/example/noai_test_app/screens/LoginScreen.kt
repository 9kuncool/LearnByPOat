package com.example.noai_test_app.screens

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.noai_test_app.data.LoginRequest
import com.example.noai_test_app.data.RetrofitClient
import com.example.noai_test_app.data.TokenManager
import com.example.noai_test_app.ui.theme.NoAI_test_AppTheme
import kotlinx.coroutines.launch

@Composable
fun rememberIsNetworkAvailable(): Boolean {
    val context = LocalContext.current
    var isConnected by remember { mutableStateOf(isNetworkConnected(context)) }

    DisposableEffect(context) {
        val connectivityManager = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                isConnected = true
            }
            override fun onLost(network: Network) {
                isConnected = isNetworkConnected(context)
            }
        }

        try {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager?.registerNetworkCallback(request, callback)
        } catch (_: Exception) {
            isConnected = isNetworkConnected(context)
        }

        onDispose {
            try {
                connectivityManager?.unregisterNetworkCallback(callback)
            } catch (_: Exception) {}
        }
    }

    return isConnected
}

private fun isNetworkConnected(context: android.content.Context): Boolean {
    val connectivityManager = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
    val activeNetwork = connectivityManager.activeNetwork ?: return false
    val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
           (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
}

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val tokenManager = remember { TokenManager(context) }
    val isNetworkAvailable = rememberIsNetworkAvailable()

    // ถ้ากำหนดเป็น false จะข้ามหน้า Login และเข้าสู่ระบบทันที
    val showLoginScreen = true

    if (!showLoginScreen) {
        LaunchedEffect(Unit) {
            onLoginSuccess()
        }
        return
    }

    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var isPasswordVisible by rememberSaveable { mutableStateOf(false) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var isLoading by rememberSaveable { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    val shakeOffset = remember { Animatable(0f) }
    val haptic = LocalHapticFeedback.current

    val triggerError: (String) -> Unit = { message ->
        errorMessage = message
        username = ""
        password = ""
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        coroutineScope.launch {
            shakeOffset.snapTo(0f)
            shakeOffset.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 400
                    0.0f at 0
                    (-10.0f) at 50
                    10.0f at 100
                    (-8.0f) at 150
                    8.0f at 200
                    (-4.0f) at 250
                    4.0f at 300
                    0.0f at 400
                }
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // App Header / Title
        Text(
            text = "เข้าสู่ระบบ",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Blue,
            textAlign = TextAlign.Center
        )
        Text(
            text = "ระบบบันทึกมิเตอร์น้ำ",
            fontSize = 16.sp,
            color = Color.Gray,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
        )

        // First-time Login Internet Notice Banner (แสดงเฉพาะกรณีไม่มีการเชื่อมต่ออินเทอร์เน็ต)
        if (!isNetworkAvailable) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0))
            ) {
                Text(
                    text = "⚠️ การเข้าสู่ระบบครั้งแรกต้องเชื่อมต่ออินเทอร์เน็ต",
                    color = Color(0xFFE65100),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                )
            }
        }

        // Inputs Container (Username & Password with Shake Effect)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(x = shakeOffset.value.dp)
        ) {
            // Username Input
            OutlinedTextField(
                value = username,
                onValueChange = { input ->
                    username = input
                    errorMessage = null
                },
                label = { Text("ชื่อผู้ใช้ (Username)") },
                placeholder = { Text("กรอกชื่อผู้ใช้") },
                singleLine = true,
                enabled = !isLoading,
                isError = errorMessage != null,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.Black,
                    focusedBorderColor = Color.Blue,
                    unfocusedBorderColor = Color.Blue,
                    focusedLabelColor = Color.Blue,
                    unfocusedLabelColor = Color.Gray,
                    errorBorderColor = Color.Red,
                    errorLabelColor = Color.Red
                ),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Password Input
            OutlinedTextField(
                value = password,
                onValueChange = { input ->
                    password = input
                    errorMessage = null
                },
                label = { Text("รหัสผ่าน (Password)") },
                placeholder = { Text("กรอกรหัสผ่าน") },
                singleLine = true,
                enabled = !isLoading,
                isError = errorMessage != null,
                visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    Text(
                        text = if (isPasswordVisible) "ซ่อน" else "แสดง",
                        color = Color.Blue,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable { if (!isLoading) isPasswordVisible = !isPasswordVisible }
                            .padding(horizontal = 12.dp)
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.Black,
                    focusedBorderColor = Color.Blue,
                    unfocusedBorderColor = Color.Blue,
                    focusedLabelColor = Color.Blue,
                    unfocusedLabelColor = Color.Gray,
                    errorBorderColor = Color.Red,
                    errorLabelColor = Color.Red
                ),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
        }

        // Error Message Display
        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
            ) {
                Text(
                    text = errorMessage!!,
                    color = Color(0xFFB71C1C),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Login Button
        Button(
            onClick = {
                val inputUsername = username.trim()
                val inputPassword = password.trim()

                when {
                    inputUsername.isEmpty() || inputPassword.isEmpty() -> {
                        triggerError("⚠️ กรุณากรอกชื่อผู้ใช้และรหัสผ่านให้ครบถ้วน")
                    }
                    username.contains(" ") || password.contains(" ") -> {
                        triggerError("⚠️ ชื่อผู้ใช้และรหัสผ่านต้องไม่มีช่องว่าง (Space)")
                    }
                    else -> {
                        errorMessage = null
                        isLoading = true
                        coroutineScope.launch {
                            val request = LoginRequest(username = inputUsername, password = inputPassword)
                            var isLoginSuccess = false

                            // ยิง API เข้าสู่ระบบ
                            try {
                                val response = try {
                                    RetrofitClient.apiService.login(request)
                                } catch (_: Exception) {
                                    RetrofitClient.apiService.loginApi(request)
                                }

                                val token = response.token ?: response.accessToken
                                if (!token.isNullOrBlank()) {
                                    val jwtObtInfo = com.example.noai_test_app.data.parseObtInfoFromJwt(token)
                                    var finalObtId = response.getEffectiveObtId() ?: jwtObtInfo.first
                                    var finalObtName = response.getEffectiveObtName() ?: jwtObtInfo.second
                                    var finalUserId = response.user?.id
                                    var finalUsername = response.user?.username ?: inputUsername

                                    // 1. บันทึก Token เบื้องต้นเพื่อให้ Retrofit Interceptor ใช้ Bearer Token ในการเรียก /auth/me
                                    tokenManager.saveTokens(
                                        accessToken = token,
                                        refreshToken = response.refreshToken,
                                        userId = finalUserId,
                                        username = finalUsername,
                                        obtId = finalObtId,
                                        obtName = finalObtName
                                    )

                                    // 2. เรียก GET /auth/me (หรือ /api/auth/me) เพื่อดึงโปรไฟล์และ อบต. ล่าสุดของผู้ใช้
                                    try {
                                        val meResponse = try {
                                            RetrofitClient.apiService.getAuthMe()
                                        } catch (_: Exception) {
                                            RetrofitClient.apiService.getApiAuthMe()
                                        }
                                        val meObtId = meResponse.getEffectiveObtId()
                                        val meObtName = meResponse.getEffectiveObtName()
                                        val meUsername = meResponse.getEffectiveUsername()
                                        val meUserId = meResponse.getEffectiveUserId()

                                        if (!meObtId.isNullOrBlank()) finalObtId = meObtId
                                        if (!meObtName.isNullOrBlank()) finalObtName = meObtName
                                        if (!meUsername.isNullOrBlank()) finalUsername = meUsername
                                        if (!meUserId.isNullOrBlank()) finalUserId = meUserId

                                        tokenManager.saveTokens(
                                            accessToken = token,
                                            refreshToken = response.refreshToken,
                                            userId = finalUserId,
                                            username = finalUsername,
                                            obtId = finalObtId,
                                            obtName = finalObtName
                                        )
                                        Log.d("LoginScreen", "✅ GET /auth/me Success! User: $finalUsername, OBT: $finalObtName ($finalObtId)")
                                    } catch (e: Exception) {
                                        Log.w("LoginScreen", "⚠️ GET /auth/me Failed or Not Implemented Yet: ${e.message}")
                                    }

                                    isLoginSuccess = true
                                    Log.d("LoginScreen", "✅ API Login Complete! Token: $token, OBT: $finalObtName ($finalObtId)")
                                }
                            } catch (e: Exception) {
                                Log.d("LoginScreen", "⚠️ Server API Login Failed or Offline: ${e.localizedMessage}")
                            }

                            isLoading = false
                            if (isLoginSuccess) {
                                onLoginSuccess()
                            } else {
                                triggerError("⚠️ ชื่อผู้ใช้หรือรหัสผ่านไม่ถูกต้อง หรือไม่สามารถเชื่อมต่อเซิร์ฟเวอร์ได้")
                            }
                        }
                    }
                }
            },
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Blue,
                disabledContainerColor = Color.Blue.copy(alpha = 0.6f)
            )
        ) {
            if (isLoading) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "กำลังเข้าสู่ระบบ...",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            } else {
                Text(
                    text = "เข้าสู่ระบบ",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun LoginScreenPreview() {
    NoAI_test_AppTheme {
        LoginScreen(onLoginSuccess = {})
    }
}

