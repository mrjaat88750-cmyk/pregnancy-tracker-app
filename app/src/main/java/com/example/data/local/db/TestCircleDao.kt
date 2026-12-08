package com.example.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TestCircleDao {

    @Query("SELECT * FROM local_check_ins WHERE userId = :userId AND packId = :packId ORDER BY dayNumber ASC")
    fun observeCheckInsForPack(userId: String, packId: String): Flow<List<LocalCheckInEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCheckIn(entity: LocalCheckInEntity)

    @Query("SELECT * FROM local_test_timers WHERE userId = :userId")
    fun observeTimersForUser(userId: String): Flow<List<LocalTestTimerEntity>>

    @Query("SELECT * FROM local_test_timers WHERE userId = :userId AND appId = :appId LIMIT 1")
    suspend fun getTimer(userId: String, appId: String): LocalTestTimerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTimer(entity: LocalTestTimerEntity)

    @Query("DELETE FROM local_test_timers WHERE userId = :userId AND appId = :appId")
    suspend fun deleteTimer(userId: String, appId: String)

    @Query("SELECT * FROM local_notifications WHERE userId = :userId ORDER BY createdAtMillis DESC LIMIT 40")
    fun observeNotifications(userId: String): Flow<List<LocalNotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotification(entity: LocalNotificationEntity)

    @Query("UPDATE local_notifications SET readFlag = 1 WHERE id = :id")
    suspend fun markNotificationRead(id: String)

    @Query("UPDATE local_notifications SET readFlag = 1 WHERE userId = :userId")
    suspend fun markAllNotificationsRead(userId: String)

    @Query("SELECT * FROM local_testing_history WHERE userId = :userId ORDER BY createdAtMillis DESC LIMIT 60")
    fun observeTestingHistory(userId: String): Flow<List<LocalTestingHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTestingHistory(entity: LocalTestingHistoryEntity)

    @Query("DELETE FROM local_notifications WHERE createdAtMillis < :cutoffMillis")
    suspend fun deleteExpiredNotifications(cutoffMillis: Long)

    @Query("DELETE FROM local_check_ins WHERE createdAtMillis < :cutoffMillis")
    suspend fun deleteExpiredCheckIns(cutoffMillis: Long)

    @Query("DELETE FROM local_test_timers WHERE updatedAtMillis < :cutoffMillis")
    suspend fun deleteExpiredTimers(cutoffMillis: Long)

    @Query("DELETE FROM local_testing_history WHERE createdAtMillis < :cutoffMillis")
    suspend fun deleteExpiredTestingHistory(cutoffMillis: Long)
}
