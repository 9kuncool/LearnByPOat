package com.example.noai_test_app.data

import com.google.gson.JsonElement
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {
    // === 0. Auth (ยืนยันตัวตน) ===
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @POST("api/auth/login")
    suspend fun loginApi(@Body request: LoginRequest): LoginResponse

    @POST("auth/refresh")
    suspend fun refreshToken(@Body request: RefreshTokenRequest): RefreshTokenResponse

    @POST("api/auth/refresh")
    suspend fun refreshApiToken(@Body request: RefreshTokenRequest): RefreshTokenResponse

    @GET("auth/me")
    suspend fun getAuthMe(): UserMeResponse

    @GET("api/auth/me")
    suspend fun getApiAuthMe(): UserMeResponse

    // === 1. Customers (ผู้ใช้น้ำ) ===
    @GET("customers")
    suspend fun getCustomersRaw(
        @Query("search") search: String? = null,
        @Query("status") status: String? = null,
        @Query("customer_type") customerType: String? = null,
        @Query("tenant_id") tenantId: String? = null,
        @Query("limit") limit: Int? = null,
        @Query("offset") offset: Int? = null
    ): JsonElement

    @GET("api/customers")
    suspend fun getApiCustomersRaw(
        @Query("search") search: String? = null,
        @Query("status") status: String? = null,
        @Query("customer_type") customerType: String? = null,
        @Query("tenant_id") tenantId: String? = null,
        @Query("limit") limit: Int? = null,
        @Query("offset") offset: Int? = null
    ): JsonElement

    @GET("customers/{id}")
    suspend fun getCustomerById(@Path("id") id: String): Customer

    @POST("customers")
    suspend fun createCustomer(@Body customer: Customer): Customer

    @PUT("customers/{id}")
    suspend fun updateCustomer(@Path("id") id: String, @Body customer: Customer): Customer

    @PATCH("customers/{id}")
    suspend fun patchCustomer(@Path("id") id: String, @Body customer: Map<String, @JvmSuppressWildcards Any?>): Customer

    // === 2. Meters (มิเตอร์น้ำ) ===
    @GET("meters")
    suspend fun getMeters(): JsonElement

    @GET("meters/customer/{customerId}")
    suspend fun getMetersByCustomer(@Path("customerId") customerId: String): JsonElement

    @POST("meters")
    suspend fun addMeter(@Body request: AddMeterRequest): Any

    // === 3. Readings (การจดหน่วยน้ำ) ===
    @GET("readings")
    suspend fun getReadings(): JsonElement

    @GET("readings/meter/{meterId}/latest")
    suspend fun getLatestReading(@Path("meterId") meterId: String): JsonElement

    @POST("readings")
    suspend fun recordReading(@Body request: RecordReadingRequest): Any

    // === 4. Bills (บิลค่าน้ำ) ===
    @GET("bills")
    suspend fun getBills(): JsonElement

    @GET("bills/customer/{customerId}")
    suspend fun getBillsByCustomer(@Path("customerId") customerId: String): JsonElement

    @POST("bills/generate")
    suspend fun generateBill(@Body request: GenerateBillRequest): Any

    @POST("bills/{id}/pay")
    suspend fun payBill(@Path("id") id: String): Any
}
