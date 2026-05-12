package com.example.ro

import android.app.Application
import com.example.ro.api.ApiClient

class RuralOpsApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ApiClient.init(this)
    }
}
