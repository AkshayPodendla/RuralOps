package com.example.ro.api

import android.content.Context
import android.content.Intent
import com.example.ro.BuildConfig
import com.example.ro.SessionManager
import com.google.gson.Gson
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {

    private const val PREFS_NAME = "ro_api"
    private const val KEY_API_BASE_URL_OVERRIDE = "apiBaseUrlOverride"

    @Volatile
    private var appContext: Context? = null

    private val gson = Gson()

    private val okHttpClient: OkHttpClient by lazy {
        val builder = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)

        if (BuildConfig.DEBUG) {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.HEADERS
            }
            builder.addInterceptor(logging)
        }

        // Add Auth Interceptor for handling 401/403 and Refresh Token
        appContext?.let {
            builder.addInterceptor(AuthInterceptor(it))
        }

        builder.build()
    }

    @Volatile
    private var retrofit: Retrofit? = null

    @Volatile
    private var service: RuralOpsApi? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun getCurrentBaseUrl(): String = resolveBaseUrl()

    fun setBaseUrlOverride(baseUrlOrBlank: String) {
        val normalized = normalizeBaseUrl(baseUrlOrBlank.trim())
        val ctx = appContext
        if (ctx != null) {
            val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (normalized.isBlank()) {
                prefs.edit().remove(KEY_API_BASE_URL_OVERRIDE).apply()
            } else {
                prefs.edit().putString(KEY_API_BASE_URL_OVERRIDE, normalized).apply()
            }
        }

        synchronized(this) {
            retrofit = null
            service = null
        }
    }

    val api: RuralOpsApi
        get() = service ?: synchronized(this) {
            service ?: buildService().also { service = it }
        }

    private fun buildService(): RuralOpsApi {
        val r = Retrofit.Builder()
            .baseUrl(resolveBaseUrl())
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        retrofit = r
        return r.create(RuralOpsApi::class.java)
    }

    private fun resolveBaseUrl(): String {
        val ctx = appContext
        val override = if (ctx != null) {
            ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_API_BASE_URL_OVERRIDE, null)
        } else {
            null
        }
        return normalizeBaseUrl(override ?: BuildConfig.API_BASE_URL)
    }

    private fun normalizeBaseUrl(raw: String): String {
        if (raw.isBlank()) return ""
        val trimmed = raw.trim()
        val withSlash = if (trimmed.endsWith("/")) trimmed else "$trimmed/"
        return withSlash
    }

    /**
     * Interceptor to handle Token Refresh automatically on 401/403 errors.
     */
    class AuthInterceptor(private val context: Context) : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val request = chain.request()
            var response = chain.proceed(request)

            // If we get a 401 (Unauthorized) or 403 (Forbidden), try to refresh the token
            if (response.code == 401 || response.code == 403) {
                val sessionManager = SessionManager(context)
                val refreshToken = sessionManager.getRefreshToken()

                if (!refreshToken.isNullOrBlank()) {
                    synchronized(this) {
                        // Check if token was already refreshed by another thread
                        val currentToken = sessionManager.getAccessToken()
                        val requestToken = request.header("Authorization")?.replace("Bearer ", "")
                        
                        if (requestToken != null && requestToken != currentToken) {
                            // Token was already refreshed, retry with current one
                            response.close()
                            val newRequest = request.newBuilder()
                                .header("Authorization", "Bearer $currentToken")
                                .build()
                            return chain.proceed(newRequest)
                        }

                        // Perform synchronous refresh
                        val newTokens = performTokenRefresh(refreshToken)
                        if (newTokens != null) {
                            // Save new tokens
                            sessionManager.saveLogin(
                                newTokens.accessToken,
                                newTokens.refreshToken ?: refreshToken,
                                sessionManager.getActiveRole() ?: "",
                                sessionManager.getAccountId() ?: "",
                                sessionManager.getVillageId()
                            )

                            // Retry the failed request with the new token
                            response.close()
                            val newRequest = request.newBuilder()
                                .header("Authorization", "Bearer ${newTokens.accessToken}")
                                .build()
                            return chain.proceed(newRequest)
                        } else {
                            // Refresh failed - clear session
                            sessionManager.clear()
                        }
                    }
                }
            }

            return response
        }

        private fun performTokenRefresh(refreshToken: String): RefreshTokenResponse? {
            return try {
                val baseUrl = ApiClient.getCurrentBaseUrl()
                val client = OkHttpClient.Builder()
                    .connectTimeout(10, TimeUnit.SECONDS)
                    .build()

                val requestBody = Gson().toJson(RefreshTokenRequest(refreshToken))
                    .toRequestBody("application/json".toMediaType())

                val refreshRequest = Request.Builder()
                    .url("${baseUrl}auth/refresh")
                    .post(requestBody)
                    .build()

                val response = client.newCall(refreshRequest).execute()
                if (response.isSuccessful) {
                    val body = response.body?.string()
                    Gson().fromJson(body, RefreshTokenResponse::class.java)
                } else {
                    null
                }
            } catch (e: Exception) {
                null
            }
        }
    }
}
