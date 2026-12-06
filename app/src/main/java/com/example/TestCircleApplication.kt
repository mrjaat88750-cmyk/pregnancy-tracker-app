package com.example

import android.app.Application
import com.example.notifications.NotificationHelper
import com.google.firebase.FirebaseApp

class TestCircleApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        }
        NotificationHelper.createNotificationChannels(this)
    }
}
