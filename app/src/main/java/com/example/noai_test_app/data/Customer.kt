package com.example.noai_test_app.data

import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

fun parseCustomersJson(jsonElement: JsonElement): List<Customer> {
    val gson = Gson()
    return try {
        if (jsonElement.isJsonObject && jsonElement.asJsonObject.has("data")) {
            val dataElement = jsonElement.asJsonObject.get("data")
            if (dataElement.isJsonArray) {
                gson.fromJson(dataElement, Array<Customer>::class.java).toList()
            } else {
                emptyList()
            }
        } else if (jsonElement.isJsonArray) {
            gson.fromJson(jsonElement.asJsonArray, Array<Customer>::class.java).toList()
        } else {
            emptyList()
        }
    } catch (_: Exception) {
        emptyList()
    }
}

data class ReadingData(
    val prevReading: Int? = null,
    val currReading: Int? = null,
    val unitsUsed: Int? = null
)

fun parseMeterIdJson(jsonElement: JsonElement): String? {
    return try {
        val obj = if (jsonElement.isJsonObject && jsonElement.asJsonObject.has("data")) {
            val dataVal = jsonElement.asJsonObject.get("data")
            if (dataVal.isJsonObject) {
                dataVal.asJsonObject
            } else if (dataVal.isJsonArray && dataVal.asJsonArray.size() > 0) {
                dataVal.asJsonArray.get(0).asJsonObject
            } else {
                null
            }
        } else if (jsonElement.isJsonObject) {
            jsonElement.asJsonObject
        } else if (jsonElement.isJsonArray && jsonElement.asJsonArray.size() > 0) {
            jsonElement.asJsonArray.get(0).asJsonObject
        } else {
            null
        }

        obj?.let {
            if (it.has("id") && !it.get("id").isJsonNull) {
                it.get("id").asString
            } else if (it.has("meter_id") && !it.get("meter_id").isJsonNull) {
                it.get("meter_id").asString
            } else if (it.has("meter_serial") && !it.get("meter_serial").isJsonNull) {
                it.get("meter_serial").asString
            } else if (it.has("meter_no") && !it.get("meter_no").isJsonNull) {
                it.get("meter_no").asString
            } else {
                null
            }
        }
    } catch (_: Exception) {
        null
    }
}

fun parseMeterSerialJson(jsonElement: JsonElement): String? {
    return try {
        val obj = if (jsonElement.isJsonObject && jsonElement.asJsonObject.has("data")) {
            val dataVal = jsonElement.asJsonObject.get("data")
            if (dataVal.isJsonObject) {
                dataVal.asJsonObject
            } else if (dataVal.isJsonArray && dataVal.asJsonArray.size() > 0) {
                dataVal.asJsonArray.get(0).asJsonObject
            } else {
                null
            }
        } else if (jsonElement.isJsonObject) {
            jsonElement.asJsonObject
        } else if (jsonElement.isJsonArray && jsonElement.asJsonArray.size() > 0) {
            jsonElement.asJsonArray.get(0).asJsonObject
        } else {
            null
        }

        obj?.let {
            if (it.has("meter_serial") && !it.get("meter_serial").isJsonNull) {
                it.get("meter_serial").asString
            } else if (it.has("meter_no") && !it.get("meter_no").isJsonNull) {
                it.get("meter_no").asString
            } else {
                null
            }
        }
    } catch (_: Exception) {
        null
    }
}

fun parseLatestReadingDetails(jsonElement: JsonElement): ReadingData? {
    return try {
        val obj = if (jsonElement.isJsonObject && jsonElement.asJsonObject.has("data")) {
            val dataVal = jsonElement.asJsonObject.get("data")
            if (dataVal.isJsonObject) dataVal.asJsonObject else null
        } else if (jsonElement.isJsonObject) {
            jsonElement.asJsonObject
        } else {
            null
        }

        obj?.let {
            val prev = if (it.has("prev_reading") && !it.get("prev_reading").isJsonNull) it.get("prev_reading").asInt
                       else if (it.has("last_month_reading") && !it.get("last_month_reading").isJsonNull) it.get("last_month_reading").asInt
                       else null

            val curr = if (it.has("curr_reading") && !it.get("curr_reading").isJsonNull) it.get("curr_reading").asInt
                       else if (it.has("reading_value") && !it.get("reading_value").isJsonNull) it.get("reading_value").asInt
                       else null

            val units = if (it.has("units_used") && !it.get("units_used").isJsonNull) it.get("units_used").asInt
                        else if (prev != null && curr != null && curr >= prev) (curr - prev)
                        else null

            ReadingData(prevReading = prev, currReading = curr, unitsUsed = units)
        }
    } catch (_: Exception) {
        null
    }
}

data class CustomerListResponse(
    @SerializedName("data") val data: List<Customer>? = emptyList(),
    @SerializedName("message") val message: String? = null,
    @SerializedName("status") val status: String? = null
)

data class CustomerSingleResponse(
    @SerializedName("data") val data: Customer? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("status") val status: String? = null
)

data class BillDto(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("amount") val amount: Double? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("due_date") val dueDate: String? = null,
    @SerializedName("paid_date") val paidDate: String? = null
)

data class ReadingDto(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("billing_month") val billingMonth: String? = null,
    @SerializedName("prev_reading") val prevReading: Int? = null,
    @SerializedName("curr_reading") val currReading: Int? = null,
    @SerializedName("units_used") val unitsUsed: Int? = null,
    @SerializedName("bill") val bill: BillDto? = null
)

data class MeterDto(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("meter_serial") val meterSerial: String? = null,
    @SerializedName("location") val location: String? = null,
    @SerializedName("readings") val readings: List<ReadingDto>? = emptyList()
)

data class Customer(
    @SerializedName("id") val id: String? = null,
    @SerializedName("tenant_id") val tenantId: String? = null,
    @SerializedName("customer_no") val customerNo: String? = null,
    @SerializedName("full_name") val fullName: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("first_name") val firstName: String? = null,
    @SerializedName("last_name") val lastName: String? = null,
    @SerializedName("owner_name") val ownerName: String? = null,
    @SerializedName("customer_name") val customerName: String? = null,
    @SerializedName("national_id") val nationalId: String? = null,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("address") val address: String? = null,
    @SerializedName("postal_code") val postalCode: String? = null,
    @SerializedName("monthly_usage") val monthlyUsage: Int? = null,
    @SerializedName("prev_reading") val prevReading: Int? = null,
    @SerializedName("last_month_reading") val lastMonthReading: Int? = null,
    @SerializedName("last_reading") val lastReading: Int? = null,
    @SerializedName("previous_reading") val previousReading: Int? = null,
    @SerializedName("customer_type") val customerType: String? = "individual",
    @SerializedName("status") val status: String? = "active",
    @SerializedName("meters") val meters: List<MeterDto>? = emptyList()
) {
    fun getEffectiveOwnerName(): String {
        val compositeName = if (!firstName.isNullOrBlank() || !lastName.isNullOrBlank()) {
            listOfNotNull(firstName, lastName).joinToString(" ").trim()
        } else null

        val candidates = listOfNotNull(fullName, name, compositeName, ownerName, customerName)
            .map { it.trim() }
            .filter { it.isNotBlank() }

        return candidates.firstOrNull() ?: "ไม่ระบุชื่อ"
    }
    fun getPrimaryMeterId(): String? {
        val meterIntId = meters?.firstOrNull()?.id
        return meterIntId?.toString() ?: meters?.firstOrNull()?.meterSerial
    }

    fun getEffectiveLastReading(): Int {
        val nestedPrev = meters?.firstOrNull()?.readings?.firstOrNull()?.prevReading
        val candidates = listOfNotNull(nestedPrev, prevReading, lastMonthReading, lastReading, previousReading, monthlyUsage)
        return candidates.firstOrNull() ?: 0
    }

    fun getEffectiveCurrReading(): Int? {
        return meters?.firstOrNull()?.readings?.firstOrNull()?.currReading
    }

    fun getEffectiveBillAmount(): Int? {
        val billAmt = meters?.firstOrNull()?.readings?.firstOrNull()?.bill?.amount
        return billAmt?.toInt()
    }
}

data class AddMeterRequest(
    @SerializedName("customer_id") val customerId: Any? = null,
    @SerializedName("meter_serial") val meterSerial: String? = null,
    @SerializedName("meter_no") val meterNo: String? = null,
    @SerializedName("location") val location: String? = null,
    @SerializedName("installation_date") val installationDate: String? = null
)

data class RecordReadingRequest(
    @SerializedName("meter_id") val meterId: Int? = null,
    @SerializedName("billing_month") val billingMonth: String? = null,
    @SerializedName("prev_reading") val prevReading: Int? = null,
    @SerializedName("curr_reading") val currReading: Int? = null,
    @SerializedName("units_used") val unitsUsed: Int? = null
)

data class GenerateBillRequest(
    @SerializedName("customer_id") val customerId: String,
    @SerializedName("month") val month: Int,
    @SerializedName("year") val year: Int
)

data class LoginRequest(
    @SerializedName("username") val username: String,
    @SerializedName("password") val password: String
)

data class LoginResponse(
    @SerializedName("token") val token: String? = null,
    @SerializedName("access_token") val accessToken: String? = null,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("user") val user: UserDto? = null,
    @SerializedName("obt_id") val obtId: String? = null,
    @SerializedName("tenant_id") val tenantId: String? = null,
    @SerializedName("obt_name") val obtName: String? = null,
    @SerializedName("obt") val obt: ObtDto? = null
) {
    fun getEffectiveObtId(): String? = obtId ?: tenantId ?: obt?.id?.toString() ?: user?.getEffectiveObtId()
    fun getEffectiveObtName(): String? = obtName ?: obt?.name ?: user?.getEffectiveObtName()
}

data class UserMeResponse(
    @SerializedName("id") val id: String? = null,
    @SerializedName("username") val username: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("role") val role: String? = null,
    @SerializedName("obt_id") val obtId: String? = null,
    @SerializedName("tenant_id") val tenantId: String? = null,
    @SerializedName("obt_name") val obtName: String? = null,
    @SerializedName("obt") val obt: ObtDto? = null,
    @SerializedName("user") val user: UserDto? = null,
    @SerializedName("data") val data: UserDto? = null
) {
    fun getEffectiveObtId(): String? = obtId ?: tenantId ?: obt?.id?.toString() ?: user?.getEffectiveObtId() ?: data?.getEffectiveObtId()
    fun getEffectiveObtName(): String? = obtName ?: obt?.name ?: user?.getEffectiveObtName() ?: data?.getEffectiveObtName()
    fun getEffectiveUsername(): String? = username ?: user?.username ?: data?.username
    fun getEffectiveUserId(): String? = id ?: user?.id ?: data?.id
}

fun parseObtInfoFromJwt(jwtToken: String?): Pair<String?, String?> {
    if (jwtToken.isNullOrBlank()) return Pair(null, null)
    return try {
        val parts = jwtToken.split(".")
        if (parts.size >= 2) {
            val payloadBase64 = parts[1]
            val decodedBytes = android.util.Base64.decode(payloadBase64, android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING)
            val jsonString = String(decodedBytes, Charsets.UTF_8)
            val jsonObj = org.json.JSONObject(jsonString)

            val obtId = when {
                jsonObj.has("obt_id") && !jsonObj.isNull("obt_id") -> jsonObj.optString("obt_id")
                jsonObj.has("tenant_id") && !jsonObj.isNull("tenant_id") -> jsonObj.optString("tenant_id")
                jsonObj.has("obtId") && !jsonObj.isNull("obtId") -> jsonObj.optString("obtId")
                else -> null
            }
            val obtName = when {
                jsonObj.has("obt_name") && !jsonObj.isNull("obt_name") -> jsonObj.optString("obt_name")
                jsonObj.has("obtName") && !jsonObj.isNull("obtName") -> jsonObj.optString("obtName")
                else -> null
            }
            Pair(obtId, obtName)
        } else {
            Pair(null, null)
        }
    } catch (_: Exception) {
        Pair(null, null)
    }
}

data class RefreshTokenRequest(
    @SerializedName("refresh_token") val refreshToken: String
)

data class RefreshTokenResponse(
    @SerializedName("token") val token: String? = null,
    @SerializedName("access_token") val accessToken: String? = null,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    @SerializedName("message") val message: String? = null
)

data class UserDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("username") val username: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("role") val role: String? = null,
    @SerializedName("obt_id") val obtId: String? = null,
    @SerializedName("tenant_id") val tenantId: String? = null,
    @SerializedName("obt_name") val obtName: String? = null,
    @SerializedName("obt") val obt: ObtDto? = null
) {
    fun getEffectiveObtId(): String? = obtId ?: tenantId ?: obt?.id?.toString()
    fun getEffectiveObtName(): String? = obtName ?: obt?.name
}

data class ObtDto(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("province") val province: String? = null
)

