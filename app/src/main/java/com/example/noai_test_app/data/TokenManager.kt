package com.example.noai_test_app.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "auth_token_prefs")

class TokenManager(private val context: Context) {

    companion object {
        private val ACCESS_TOKEN_KEY = stringPreferencesKey("access_token")
        private val REFRESH_TOKEN_KEY = stringPreferencesKey("refresh_token")
        private val USER_ID_KEY = stringPreferencesKey("user_id")
        private val USERNAME_KEY = stringPreferencesKey("username")
        private val OBT_ID_KEY = stringPreferencesKey("obt_id")
        private val OBT_NAME_KEY = stringPreferencesKey("obt_name")
        private val TOKEN_SAVED_AT_KEY = androidx.datastore.preferences.core.longPreferencesKey("token_saved_at")
    }

    // Flow สำหรับติดตามการเปลี่ยนแปลงของ Access Token
    val accessToken: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[ACCESS_TOKEN_KEY]
    }

    // Flow สำหรับติดตามการเปลี่ยนแปลงของ Refresh Token
    val refreshToken: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[REFRESH_TOKEN_KEY]
    }

    // Flow สำหรับดูข้อมูล Username
    val username: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[USERNAME_KEY]
    }

    // Flow สำหรับดูข้อมูล อบต. ID
    val obtId: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[OBT_ID_KEY]
    }

    // Flow สำหรับดูข้อมูล ชื่อ อบต.
    val obtName: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[OBT_NAME_KEY]
    }

    // Flow สำหรับเวลาที่บันทึก Token
    val tokenSavedAt: Flow<Long?> = context.dataStore.data.map { preferences ->
        preferences[TOKEN_SAVED_AT_KEY]
    }

    // บันทึก Token และข้อมูลโปรไฟล์เข้าสู่ DataStore
    suspend fun saveTokens(
        accessToken: String,
        refreshToken: String? = null,
        userId: String? = null,
        username: String? = null,
        obtId: String? = null,
        obtName: String? = null
    ) {
        context.dataStore.edit { preferences ->
            preferences[ACCESS_TOKEN_KEY] = accessToken
            refreshToken?.let { preferences[REFRESH_TOKEN_KEY] = it }
            userId?.let { preferences[USER_ID_KEY] = it }
            username?.let { preferences[USERNAME_KEY] = it }
            obtId?.let { preferences[OBT_ID_KEY] = it }
            obtName?.let { preferences[OBT_NAME_KEY] = it }
            preferences[TOKEN_SAVED_AT_KEY] = System.currentTimeMillis()
        }
        Log.d("TokenManager", "🔑 Token and OBT info saved successfully! Token: $accessToken, OBT: $obtName ($obtId)")
    }

    // ดึง Access Token แบบ Synchronous/One-shot สำหรับใช้งานใน Retrofit Interceptor
    suspend fun getAccessTokenSync(): String? {
        val preferences = context.dataStore.data.firstOrNull()
        return preferences?.get(ACCESS_TOKEN_KEY)
    }

    // ดึง Refresh Token แบบ Synchronous
    suspend fun getRefreshTokenSync(): String? {
        val preferences = context.dataStore.data.firstOrNull()
        return preferences?.get(REFRESH_TOKEN_KEY)
    }

    // ดึง User ID แบบ Synchronous
    suspend fun getUserIdSync(): String? {
        val preferences = context.dataStore.data.firstOrNull()
        return preferences?.get(USER_ID_KEY)
    }

    // ดึง Username แบบ Synchronous
    suspend fun getUsernameSync(): String? {
        val preferences = context.dataStore.data.firstOrNull()
        return preferences?.get(USERNAME_KEY)
    }

    // ดึง OBT ID แบบ Synchronous
    suspend fun getObtIdSync(): String? {
        val preferences = context.dataStore.data.firstOrNull()
        return preferences?.get(OBT_ID_KEY)
    }

    // ดึง OBT Name แบบ Synchronous
    suspend fun getObtNameSync(): String? {
        val preferences = context.dataStore.data.firstOrNull()
        return preferences?.get(OBT_NAME_KEY)
    }

    // ดึงเวลาที่บันทึก Token แบบ Synchronous
    suspend fun getTokenSavedAtSync(): Long? {
        val preferences = context.dataStore.data.firstOrNull()
        return preferences?.get(TOKEN_SAVED_AT_KEY)
    }

    // อัปเดตเวลาการใช้งานเพื่อต่อเวลา (Extend Session)
    suspend fun updateTokenSavedAt() {
        context.dataStore.edit { preferences ->
            preferences[TOKEN_SAVED_AT_KEY] = System.currentTimeMillis()
        }
        Log.d("TokenManager", "⏱️ Session extended successfully!")
    }

    // ลบข้อมูล Token ทั้งหมด (Logout)
    suspend fun clearTokens() {
        context.dataStore.edit { preferences ->
            preferences.clear()
        }
    }
}
