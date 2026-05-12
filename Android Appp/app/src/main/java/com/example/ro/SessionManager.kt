package com.example.ro

import android.content.Context

class SessionManager(context: Context) {

    private val prefs = context.getSharedPreferences("ro_session", Context.MODE_PRIVATE)

    fun saveLogin(
        accessToken: String,
        refreshToken: String?,
        activeRole: String,
        accountId: String,
        villageId: String?
    ) {
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, accessToken)
            .putString(KEY_REFRESH_TOKEN, refreshToken)
            .putString(KEY_ACTIVE_ROLE, activeRole)
            .putString(KEY_ACCOUNT_ID, accountId)
            .putString(KEY_VILLAGE_ID, villageId)
            .apply()
    }

    fun saveCitizenName(name: String?) {
        prefs.edit()
            .putString(KEY_CITIZEN_NAME, name)
            .apply()
    }
    
    fun saveEmail(email: String?) {
        prefs.edit().putString(KEY_EMAIL, email).apply()
    }
    
    fun savePhone(phone: String?) {
        prefs.edit().putString(KEY_PHONE, phone).apply()
    }

    fun getCitizenName(): String? = prefs.getString(KEY_CITIZEN_NAME, null)

    fun getAccessToken(): String? = prefs.getString(KEY_ACCESS_TOKEN, null)

    fun getRefreshToken(): String? = prefs.getString(KEY_REFRESH_TOKEN, null)

    fun getActiveRole(): String? = prefs.getString(KEY_ACTIVE_ROLE, null)

    fun getAccountId(): String? = prefs.getString(KEY_ACCOUNT_ID, null)

    fun getVillageId(): String? = prefs.getString(KEY_VILLAGE_ID, null)
    
    fun getEmail(): String? = prefs.getString(KEY_EMAIL, null)
    
    fun getPhone(): String? = prefs.getString(KEY_PHONE, null)

    fun clear() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val KEY_ACCESS_TOKEN = "accessToken"
        private const val KEY_REFRESH_TOKEN = "refreshToken"
        private const val KEY_ACTIVE_ROLE = "activeRole"
        private const val KEY_ACCOUNT_ID = "accountId"
        private const val KEY_VILLAGE_ID = "villageId"
        private const val KEY_CITIZEN_NAME = "citizenName"
        private const val KEY_EMAIL = "email"
        private const val KEY_PHONE = "phone"
    }
}
