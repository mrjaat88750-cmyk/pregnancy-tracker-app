package com.example

import android.app.Application
import com.example.data.remote.FirebaseConfigHelper
import com.example.notifications.NotificationHelper

class TestCircleApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseConfigHelper.ensureInitialized(this)
        NotificationHelper.createNotificationChannels(this)
    }
}
