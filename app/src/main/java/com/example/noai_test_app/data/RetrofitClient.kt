package com.example.noai_test_app.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    // BASE_URL สำหรับเชื่อมต่อเซิร์ฟเวอร์
    const val BASE_URL = "http://172.16.20.35:3001/"

    private var tokenProvider: (suspend () -> String?)? = null
    private var onSessionExpiredListener: (() -> Unit)? = null

    /**
     * กำหนด TokenManager เพื่อดึง Token ไปแนบใน Auth Header
     */
    fun init(tokenManager: TokenManager) {
        this.tokenProvider = { tokenManager.getAccessTokenSync() }
    }

    /**
     * กำหนด Context เพื่อสร้าง TokenManager สำหรับดึง Token
     */
    fun init(context: Context) {
        val tm = TokenManager(context.applicationContext)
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

    // Interceptor สำหรับแนบ Header Authorization: Bearer <token>
    private val authInterceptor = Interceptor { chain ->
        val originalRequest = chain.request()
        val requestBuilder = originalRequest.newBuilder()

        val token = tokenProvider?.let { provider ->
            runBlocking { provider() }
        }

        if (!token.isNullOrBlank()) {
            if (token.startsWith("mock_")) {
                Log.d("WaterMeterApp_API", "🧪 [MOCK MODE] กำลังใช้ Mock Token สำหรับทดสอบ (ไม่แนบ Header ไปเซิร์ฟเวอร์จริง)")
            } else {
                requestBuilder.header("Authorization", "Bearer $token")
                Log.d("WaterMeterApp_API", "🔑 [AUTH HEADER] แนบ Bearer Token เรียบร้อยแล้ว")
            }
        }

        chain.proceed(requestBuilder.build())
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
        if (response.code() == 401) {
            Log.e("WaterMeterApp_API", "🚨 [AUTH EXPIRED] HTTP 401 Unauthorized -> Session หมดอายุ กำลัง Auto Logout...")
            onSessionExpiredListener?.invoke()
        } else if (!response.isSuccessful) {
            val errorBodyPeek = try { response.peekBody(1024 * 1024).string() } catch (_: Exception) { "" }
            Log.e("WaterMeterApp_API", "⚠️ [SERVER ERROR] Status Code: ${response.code()} | Message: ${response.message()} | Detail: $errorBodyPeek")
        } else {
            Log.d("WaterMeterApp_API", "✅ [SERVER SUCCESS] HTTP ${response.code()}")
        }
        Log.d("WaterMeterApp_API", "==================================================")
        response
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(customLoggingInterceptor)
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
