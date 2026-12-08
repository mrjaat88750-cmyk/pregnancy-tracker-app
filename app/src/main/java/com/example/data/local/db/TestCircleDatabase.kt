package com.example.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LocalCheckInEntity::class,
        LocalTestTimerEntity::class,
        LocalNotificationEntity::class,
        LocalTestingHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class TestCircleDatabase : RoomDatabase() {
    abstract fun testCircleDao(): TestCircleDao

    companion object {
        @Volatile
        private var INSTANCE: TestCircleDatabase? = null

        fun getInstance(context: Context): TestCircleDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TestCircleDatabase::class.java,
                    "testcircle_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
