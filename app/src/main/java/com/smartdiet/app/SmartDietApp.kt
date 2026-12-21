package com.smartdiet.app

import android.app.Application
import com.smartdiet.app.data.AppDatabase
import com.smartdiet.app.data.PrefsManager

class SmartDietApp : Application() {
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
