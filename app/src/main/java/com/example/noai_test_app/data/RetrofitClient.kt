package com.example.noai_test_app.data

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    // 1. หากรันแอปบน Android Emulator (ใน Android Studio): ให้ใช้ http://10.0.2.2:8000/
    // 2. หากรันแอปบน "มือถือจริง": ให้เปลี่ยนเป็น IP เครื่องคอมพิวเตอร์ของคุณ (ตรวจสอบด้วย ipconfig ใน cmd) 10.152.253.31
//    private const val BASE_URL = "http://10.152.253.31:8000/"
    // 3. เปลี่ยนเป็น IP เครื่องธาม
    const val BASE_URL = "http://172.16.20.35:3001/"

    val apiService: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
