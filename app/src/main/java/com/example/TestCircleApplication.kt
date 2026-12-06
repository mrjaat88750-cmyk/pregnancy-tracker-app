package com.example

import android.app.Application
import com.example.notifications.NotificationHelper

class TestCircleApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannels(this)
    }
}
