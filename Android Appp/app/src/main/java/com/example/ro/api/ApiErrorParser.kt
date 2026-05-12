package com.example.ro.api

import com.google.gson.Gson
import retrofit2.Response

object ApiErrorParser {

    private val gson = Gson()

    fun message(response: Response<*>): String {
        val raw = try {
            response.errorBody()?.string()
        } catch (_: Exception) {
            null
        }

        if (raw.isNullOrBlank()) return "Server error: ${response.code()}"

        // Backend typically returns: { "error": "...", "message": "..." }
        val parsed = try {
            gson.fromJson(raw, ApiError::class.java)
        } catch (_: Exception) {
            null
        }

        return parsed?.message?.takeIf { it.isNotBlank() } ?: raw
    }
}
