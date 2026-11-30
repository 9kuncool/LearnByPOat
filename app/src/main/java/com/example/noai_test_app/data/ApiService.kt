package com.example.noai_test_app.data

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

data class PostMeterRequest(
    val title: String,
    val body: String,
    val userId: Int = 1
)

data class PostMeterResponse(
    val id: Int,
    val title: String,
    val body: String,
    val userId: Int
)

interface ApiService {
    @GET("users")
    suspend fun getUsers(): List<User>

    @POST("posts")
    suspend fun postMeterData(@Body request: PostMeterRequest): PostMeterResponse
}
