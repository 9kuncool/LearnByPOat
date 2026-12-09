package com.example.noai_test_app.data

import android.util.Log
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    // BASE_URL สำหรับเชื่อมต่อเซิร์ฟเวอร์
    const val BASE_URL = "http://172.16.20.35:3001/"

    private val customLoggingInterceptor = Interceptor { chain ->
        val request = chain.request()
        Log.d("WaterMeterApp_API", "==================================================")
        Log.d("WaterMeterApp_API", "🚀 [REQUEST] ${request.method()} ${request.url()}")
        
        val response: Response = try {
            chain.proceed(request)
        } catch (e: Exception) {
            Log.e("WaterMeterApp_API", "❌ [NETWORK/SERVER ERROR] ${request.url()} -> Error: ${e.localizedMessage}")
            throw e
        }

        Log.d("WaterMeterApp_API", "📥 [RESPONSE] HTTP Status Code: ${response.code()} (${request.url()})")
        if (!response.isSuccessful) {
            Log.e("WaterMeterApp_API", "⚠️ [SERVER ERROR] Status Code: ${response.code()} | Message: ${response.message()}")
        } else {
            Log.d("WaterMeterApp_API", "✅ [SERVER SUCCESS] HTTP ${response.code()}")
        }
        Log.d("WaterMeterApp_API", "==================================================")
        response
    }

    private val okHttpClient = OkHttpClient.Builder()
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
