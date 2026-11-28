package com.fmp.findmyphone

import android.app.Application
import com.google.firebase.FirebaseApp

class FmpApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            FirebaseApp.initializeApp(this)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
