package com.spesasmart.app

import android.app.Application
import com.spesasmart.app.data.AppDatabase
import com.spesasmart.app.data.PrefsManager

class SpesaSmartApp : Application() {
    lateinit var database: AppDatabase
        private set
    lateinit var prefs: PrefsManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        prefs = PrefsManager(this)
    }
}
