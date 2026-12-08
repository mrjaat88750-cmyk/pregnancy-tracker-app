package com.example.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "local_check_ins")
data class LocalCheckInEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val packId: String,
    val appId: String,
    val dayNumber: Int,
    val functionalityNotes: String,
    val usabilityFeedback: String,
    val bugsEncountered: String,
    val suggestions: String,
    val createdAtMillis: Long
)

@Entity(
    tableName = "local_test_timers",
    primaryKeys = ["userId", "appId"]
)
data class LocalTestTimerEntity(
    val userId: String,
    val appId: String,
    val step1Installed: Boolean = false,
    val activeSessionStartedAtMillis: Long = 0L,
    val accumulatedSeconds: Int = 0,
    val step2Completed: Boolean = false,
    val verifiedReviewHash: String = "",
    val ocrSnippet: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_notifications")
data class LocalNotificationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val type: String,
    val title: String,
    val body: String,
    val relatedId: String = "",
    val sparksAmount: Int = 0,
    val readFlag: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_testing_history")
data class LocalTestingHistoryEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val appId: String,
    val appName: String,
    val packageName: String,
    val eventType: String,
    val coinsDelta: Int = 0,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)
