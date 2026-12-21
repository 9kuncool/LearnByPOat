package com.example.noai_test_app.data

import android.os.Build
import android.content.Context
import android.util.Log
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    /**
     * ฟังก์ชันตรวจสอบว่ารันบน Android Emulator หรือไม่
     */
    fun isEmulator(): Boolean {
        return (Build.FINGERPRINT.startsWith("generic")
                || Build.FINGERPRINT.startsWith("unknown")
                || Build.MODEL.contains("google_sdk")
                || Build.MODEL.contains("Emulator")
                || Build.MODEL.contains("Android SDK built for x86")
                || Build.MANUFACTURER.contains("Genymotion")
                || (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
                || "google_sdk" == Build.PRODUCT
                || Build.HARDWARE.contains("goldfish")
                || Build.HARDWARE.contains("ranchu"))
    }

    // ค่า URL หลักและสำรองสำหรับสภาพแวดล้อมต่างๆ
    const val EMULATOR_BASE_URL = "https://reno-ceiling-perfect-novelty.trycloudflare.com/"
    const val REAL_DEVICE_BASE_URL = "https://reno-ceiling-perfect-novelty.trycloudflare.com/"
    const val REAL_DEVICE_SECONDARY_BASE_URL = "http://172.16.20.32:3001/"

    // กำหนด Custom BASE_URL หากต้องการระบุ IP ด้วยตนเอง
    var customBaseUrl: String? = null

    // BASE_URL สำหรับเชื่อมต่อเซิร์ฟเวอร์ (สลับอัตโนมัติตามประเภทอุปกรณ์ หรือใช้ customBaseUrl หากมีการกำหนด)
    val BASE_URL: String
        get() = customBaseUrl ?: if (isEmulator()) {
            EMULATOR_BASE_URL.also {
                Log.d("WaterMeterApp_API", "📱 [DEVICE DETECT] ตรวจพบ Android Emulator -> ใช้ BASE_URL: $it")
            }
        } else {
            REAL_DEVICE_BASE_URL.also {
                Log.d("WaterMeterApp_API", "📱 [DEVICE DETECT] ตรวจพบ มือถือเครื่องจริง -> ใช้ BASE_URL: $it (สำรอง: $REAL_DEVICE_SECONDARY_BASE_URL)")
            }
        }

    private var tokenProvider: (suspend () -> String?)? = null
    private var tokenManagerProvider: TokenManager? = null
    private var onSessionExpiredListener: (() -> Unit)? = null

    /**
     * กำหนด TokenManager เพื่อดึง Token ไปแนบใน Auth Header
     */
    fun init(tokenManager: TokenManager) {
        this.tokenManagerProvider = tokenManager
        this.tokenProvider = { tokenManager.getAccessTokenSync() }
    }

    /**
     * กำหนด Context เพื่อสร้าง TokenManager สำหรับดึง Token
     */
    fun init(context: Context) {
        val tm = TokenManager(context.applicationContext)
        this.tokenManagerProvider = tm
        this.tokenProvider = { tm.getAccessTokenSync() }
    }

    /**
     * กำหนด Callback สำหรับจัดการ Session หมดอายุ (HTTP 401 Unauthorized)
     */
    fun setOnSessionExpiredListener(listener: () -> Unit) {
        this.onSessionExpiredListener = listener
    }

    /**
     * กำหนด Lambda ดึง Token โดยตรง
     */
    fun setTokenProvider(provider: suspend () -> String?) {
        this.tokenProvider = provider
    }

    /**
     * ขอต่อเวลาการใช้งานบน Demand (เมื่อผู้ใช้กดปุ่มต่อเวลา)
     */
    suspend fun refreshTokensOnDemand(tokenManager: TokenManager): Boolean {
        val currentRefreshToken = tokenManager.getRefreshTokenSync()
        if (!currentRefreshToken.isNullOrBlank() && !currentRefreshToken.startsWith("mock_")) {
            val refreshResult = try {
                val req = RefreshTokenRequest(currentRefreshToken)
                try {
                    apiService.refreshToken(req)
                } catch (_: Exception) {
                    apiService.refreshApiToken(req)
                }
            } catch (e: Exception) {
                Log.e("WaterMeterApp_API", "❌ [ON DEMAND REFRESH ERROR] ${e.localizedMessage}")
                null
            }

            val newAccessToken = refreshResult?.token ?: refreshResult?.accessToken
            if (!newAccessToken.isNullOrBlank()) {
                val updatedRefreshToken = refreshResult?.refreshToken ?: currentRefreshToken
                tokenManager.saveTokens(
                    accessToken = newAccessToken,
                    refreshToken = updatedRefreshToken
                )
                Log.d("WaterMeterApp_API", "⏱️ [ON DEMAND REFRESH SUCCESS] ต่อเวลาสำเร็จผ่าน API!")
                return true
            }
        }

        // หากไม่มี Refresh Token หรือเป็น Mock Token ให้รีเซ็ตเวลาในเครื่องแทน
        tokenManager.updateTokenSavedAt()
        Log.d("WaterMeterApp_API", "⏱️ [ON DEMAND REFRESH] รีเซ็ตเวลานับถอยหลังในเครื่องสำเร็จ!")
        return true
    }

    /**
     * ตรวจสอบว่า Access Token หมดอายุหรือใกล้หมดอายุ (เหลือน้อยกว่า 5 นาที) หรือไม่
     */
    fun isTokenNearExpiration(token: String, savedAt: Long? = null, thresholdSeconds: Long = 300): Boolean {
        if (token.isBlank() || token.startsWith("mock_")) return false

        // 1. ลองถอดรหัส JWT Payload เพื่ออ่านค่า exp claim
        try {
            val parts = token.split(".")
            if (parts.size >= 2) {
                val payloadJson = String(
                    android.util.Base64.decode(
                        parts[1],
                        android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING
                    ),
                    Charsets.UTF_8
                )
                val jsonObj = org.json.JSONObject(payloadJson)
                if (jsonObj.has("exp")) {
                    val expSeconds = jsonObj.getLong("exp")
                    val currentSeconds = System.currentTimeMillis() / 1000
                    val remainingSeconds = expSeconds - currentSeconds
                    if (remainingSeconds <= thresholdSeconds) {
                        Log.d("WaterMeterApp_API", "⏰ [JWT EXP CHECK] Token เหลือเวลาใช้งาน $remainingSeconds วินาที (น้อยกว่า $thresholdSeconds วินาที) -> ถือว่าใกล้หมดอายุ")
                        return true
                    }
                    return false
                }
            }
        } catch (_: Exception) { }

        // 2. หากไม่สามารถแกะ JWT ได้ ให้คำนวณจากเวลาที่บันทึก (ถ้าเกิน 15 นาทีถือว่าใกล้หมดอายุ)
        if (savedAt != null && savedAt > 0) {
            val elapsedMillis = System.currentTimeMillis() - savedAt
            val fifteenMinutesMillis = 15 * 60 * 1000L
            if (elapsedMillis >= fifteenMinutesMillis) {
                Log.d("WaterMeterApp_API", "⏰ [SAVED AT CHECK] บันทึก Token มาแล้ว ${elapsedMillis / 1000} วินาที -> ถือว่าใกล้หมดอายุ")
                return true
            }
        }

        return false
    }

    /**
     * ยิง POST /auth/refresh เพื่อขอ Access Token ใหม่ล่วงหน้า
     */
    private fun performPreemptiveRefresh(): String? {
        val currentRefreshToken = tokenManagerProvider?.let { tm ->
            runBlocking { tm.getRefreshTokenSync() }
        }

        if (currentRefreshToken.isNullOrBlank() || currentRefreshToken.startsWith("mock_")) {
            return null
        }

        val refreshResult = runBlocking {
            try {
                val req = RefreshTokenRequest(currentRefreshToken)
                try {
                    apiService.refreshToken(req)
                } catch (_: Exception) {
                    apiService.refreshApiToken(req)
                }
            } catch (e: Exception) {
                Log.e("WaterMeterApp_API", "❌ [PREEMPTIVE REFRESH ERROR] ${e.localizedMessage}")
                null
            }
        }

        val newAccessToken = refreshResult?.token ?: refreshResult?.accessToken
        if (!newAccessToken.isNullOrBlank()) {
            val updatedRefreshToken = refreshResult?.refreshToken ?: currentRefreshToken
            runBlocking {
                tokenManagerProvider?.saveTokens(
                    accessToken = newAccessToken,
                    refreshToken = updatedRefreshToken
                )
            }
            return newAccessToken
        }
        return null
    }

    // Interceptor สำหรับแนบ Header Authorization: Bearer <token> (พร้อม Preemptive Refresh)
    private val authInterceptor = Interceptor { chain ->
        val originalRequest = chain.request()
        val requestBuilder = originalRequest.newBuilder()

        var token = tokenProvider?.let { provider ->
            runBlocking { provider() }
        }

        val path = originalRequest.url().encodedPath()
        val isLoginOrRefreshEndpoint = path.contains("auth/login") || path.contains("login") || path.contains("auth/refresh") || path.contains("refresh")

        if (!token.isNullOrBlank() && !isLoginOrRefreshEndpoint && !token.startsWith("mock_")) {
            val savedAt = tokenManagerProvider?.let { tm ->
                runBlocking { tm.getTokenSavedAtSync() }
            }

            // ตรวจเช็กหาก Token ใกล้หมดอายุ ให้ยิง POST /auth/refresh ล่วงหน้าก่อนส่ง Request
            if (isTokenNearExpiration(token, savedAt)) {
                Log.d("WaterMeterApp_API", "⏳ [PREEMPTIVE REFRESH] Access Token ใกล้หมดอายุ -> กำลังส่ง POST /auth/refresh ขอ Token ใหม่ล่วงหน้า...")
                val newAccessToken = performPreemptiveRefresh()
                if (!newAccessToken.isNullOrBlank()) {
                    token = newAccessToken
                    Log.d("WaterMeterApp_API", "✅ [PREEMPTIVE REFRESH SUCCESS] อัปเดต Access Token ใหม่สำเร็จล่วงหน้า!")
                } else {
                    Log.e("WaterMeterApp_API", "⚠️ [PREEMPTIVE REFRESH FAILED] ไม่สามารถขอ Token ใหม่ล่วงหน้าได้ -> ส่ง Token เดิมลองยิงดู")
                }
            }

            requestBuilder.header("Authorization", "Bearer $token")
            Log.d("WaterMeterApp_API", "🔑 [AUTH HEADER] แนบ Bearer Token เรียบร้อยแล้ว")
        } else if (!token.isNullOrBlank() && token.startsWith("mock_")) {
            Log.d("WaterMeterApp_API", "🧪 [MOCK MODE] กำลังใช้ Mock Token สำหรับทดสอบ (ไม่แนบ Header ไปเซิร์ฟเวอร์จริง)")
        }

        chain.proceed(requestBuilder.build())
    }

    // Authenticator ดักจับ HTTP 401 เพื่อยิง POST /auth/refresh อัตโนมัติเป็นแนวป้องกันสุดท้าย
    private val tokenAuthenticator = Authenticator { _, response ->
        val path = response.request().url().encodedPath()
        if (path.contains("auth/login") || path.contains("login") || path.contains("auth/refresh") || path.contains("refresh")) {
            Log.e("WaterMeterApp_API", "🚨 [AUTH EXPIRED] เกิด 401 ใน Endpoint ยืนยันตัวตน -> บังคับ Session Expired")
            onSessionExpiredListener?.invoke()
            return@Authenticator null
        }

        if (responseCount(response) >= 2) {
            Log.e("WaterMeterApp_API", "🚨 [REFRESH FAILED] ยิง Refresh Token ซ้ำแล้วแต่ยังได้ 401 -> บังคับ Session Expired")
            onSessionExpiredListener?.invoke()
            return@Authenticator null
        }

        Log.d("WaterMeterApp_API", "🔄 [HTTP 401 FALLBACK] พบบอก Access Token หมดอายุ -> กำลังยิง POST /auth/refresh เพื่อขอ Token ใหม่...")

        val currentRefreshToken = tokenManagerProvider?.let { tm ->
            runBlocking { tm.getRefreshTokenSync() }
        }

        if (currentRefreshToken.isNullOrBlank() || currentRefreshToken.startsWith("mock_")) {
            Log.e("WaterMeterApp_API", "🚨 [REFRESH FAILED] ไม่พบ Refresh Token หรือเป็น Mock Token -> บังคับ Session Expired")
            onSessionExpiredListener?.invoke()
            return@Authenticator null
        }

        val refreshResult = runBlocking {
            try {
                val req = RefreshTokenRequest(currentRefreshToken)
                try {
                    apiService.refreshToken(req)
                } catch (_: Exception) {
                    apiService.refreshApiToken(req)
                }
            } catch (e: Exception) {
                Log.e("WaterMeterApp_API", "❌ [REFRESH API ERROR] ยิง /auth/refresh ล้มเหลว: ${e.localizedMessage}")
                null
            }
        }

        val newAccessToken = refreshResult?.token ?: refreshResult?.accessToken
        if (!newAccessToken.isNullOrBlank()) {
            val updatedRefreshToken = refreshResult?.refreshToken ?: currentRefreshToken
            Log.d("WaterMeterApp_API", "✅ [REFRESH SUCCESS] ได้รับ Access Token ใหม่เรียบร้อยแล้ว -> ทำการ Retry คำขอเดิมให้อัตโนมัติ")
            runBlocking {
                tokenManagerProvider?.saveTokens(
                    accessToken = newAccessToken,
                    refreshToken = updatedRefreshToken
                )
            }

            return@Authenticator response.request().newBuilder()
                .header("Authorization", "Bearer $newAccessToken")
                .build()
        } else {
            Log.e("WaterMeterApp_API", "🚨 [REFRESH REJECTED] Refresh Token ไม่ถูกต้องหรือหมดอายุแล้ว -> บังคับ Session Expired")
            onSessionExpiredListener?.invoke()
            return@Authenticator null
        }
    }

    private fun responseCount(response: Response): Int {
        var result = 1
        var currentResponse = response.priorResponse()
        while (currentResponse != null) {
            result++
            currentResponse = currentResponse.priorResponse()
        }
        return result
    }

    private val customLoggingInterceptor = Interceptor { chain ->
        val request = chain.request()
        Log.d("WaterMeterApp_API", "==================================================")
        Log.d("WaterMeterApp_API", "🚀 [REQUEST] ${request.method()} ${request.url()}")

        val requestBodyString = try {
            val copy = request.newBuilder().build()
            val buffer = okio.Buffer()
            copy.body()?.writeTo(buffer)
            buffer.readUtf8()
        } catch (_: Exception) { "" }

        if (requestBodyString.isNotBlank()) {
            Log.d("WaterMeterApp_API", "📦 [REQUEST BODY] $requestBodyString")
        }

        val response: Response = try {
            chain.proceed(request)
        } catch (e: Exception) {
            Log.e("WaterMeterApp_API", "❌ [NETWORK/SERVER ERROR] ${request.url()} -> Error: ${e.localizedMessage}")
            throw e
        }

        Log.d("WaterMeterApp_API", "📥 [RESPONSE] HTTP Status Code: ${response.code()} (${request.url()})")
        val responseBodyPeek = try { response.peekBody(1024 * 1024).string() } catch (_: Exception) { "" }
        if (response.code() == 401) {
            Log.e("WaterMeterApp_API", "🚨 [HTTP 401] Access Token หมดอายุ -> OkHttp Authenticator จะส่ง /auth/refresh เบื้องหลัง")
        } else if (!response.isSuccessful) {
            if (responseBodyPeek.contains("unsupported relations for schema Customer")) {
                Log.w("WaterMeterApp_API", "ℹ️ [SERVER NOTE] GET /customers เซิร์ฟเวอร์ยังไม่ได้ผูก Schema มิเตอร์ -> แอปสลับใช้การดึงมิเตอร์สำรองให้อัตโนมัติ")
            } else {
                Log.e("WaterMeterApp_API", "⚠️ [SERVER ERROR] Status Code: ${response.code()} | Message: ${response.message()} | Detail: $responseBodyPeek")
            }
        } else {
            Log.d("WaterMeterApp_API", "✅ [SERVER SUCCESS] HTTP ${response.code()} | Response Body: $responseBodyPeek")
        }
        Log.d("WaterMeterApp_API", "==================================================")
        response
    }

    private val failoverInterceptor = Interceptor { chain ->
        val originalRequest = chain.request()
        try {
            chain.proceed(originalRequest)
        } catch (e: Exception) {
            val isHostError = e is java.net.UnknownHostException || e is java.net.ConnectException
            val fallbackUrlStr = REAL_DEVICE_SECONDARY_BASE_URL
            val currentUrlStr = originalRequest.url().toString()

            if (isHostError && fallbackUrlStr.isNotBlank() && !currentUrlStr.startsWith(fallbackUrlStr)) {
                Log.w("WaterMeterApp_API", "⚠️ [FAILOVER] ไม่สามารถเชื่อมต่อ ${originalRequest.url().host()} -> กำลังลองสลับไปใช้ IP สำรอง ($fallbackUrlStr)...")
                try {
                    val fallbackHttpUrl = okhttp3.HttpUrl.parse(fallbackUrlStr)
                    if (fallbackHttpUrl != null) {
                        val newUrl = originalRequest.url().newBuilder()
                            .scheme(fallbackHttpUrl.scheme())
                            .host(fallbackHttpUrl.host())
                            .port(fallbackHttpUrl.port())
                            .build()
                        val newRequest = originalRequest.newBuilder().url(newUrl).build()
                        val fallbackResponse = chain.proceed(newRequest)
                        Log.d("WaterMeterApp_API", "✅ [FAILOVER SUCCESS] เชื่อมต่อ IP สำรอง ($fallbackUrlStr) สำเร็จ!")
                        return@Interceptor fallbackResponse
                    }
                } catch (fallbackEx: Exception) {
                    Log.e("WaterMeterApp_API", "❌ [FAILOVER FAILED] เชื่อมต่อ IP สำรองล้มเหลว: ${fallbackEx.message}")
                }
            }
            throw e
        }
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(failoverInterceptor)
        .addInterceptor(authInterceptor)
        .addInterceptor(customLoggingInterceptor)
        .authenticator(tokenAuthenticator)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    val apiService: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
