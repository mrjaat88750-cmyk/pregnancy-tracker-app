package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.remote.FirebaseConfigHelper
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.tasks.await

object NotificationHelper {
    const val CHANNEL_PACKS = "testcircle_packs"
    const val CHANNEL_REMINDERS = "testcircle_reminders"
    const val CHANNEL_SECURITY = "testcircle_security"

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channels = listOf(
                NotificationChannel(
                    CHANNEL_PACKS,
                    "Testing Packs & Feedback",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Updates when testing packs open, fill up, start, complete, or receive feedback."
                },
                NotificationChannel(
                    CHANNEL_REMINDERS,
                    "Daily Testing Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Reminders for daily voluntary check-ins during active 14-day testing packs."
                },
                NotificationChannel(
                    CHANNEL_SECURITY,
                    "Account & Security",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Important account security and policy notifications."
                }
            )
            manager.createNotificationChannels(channels)
        }
    }

    fun showNotification(
        context: Context,
        title: String,
        body: String,
        channelId: String = CHANNEL_PACKS,
        notificationId: Int = (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    suspend fun syncFcmTokenSafely(context: Context, db: FirebaseFirestore) {
        if (FirebaseApp.getApps(context.applicationContext).isEmpty()) return
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: return
        try {
            val token = FirebaseMessaging.getInstance().token.await()
            if (token.isNotBlank()) {
                db.collection("users").document(uid)
                    .update(
                        mapOf(
                            "fcmToken" to token,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .await()
            }
        } catch (e: Exception) {
            // FCM may require Firebase Console activation; fail gracefully without crashing
            Log.w("TestCircleFCM", "FCM token sync unavailable: ${e.message}")
        }
    }
}

class TestCircleMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        if (!FirebaseConfigHelper.inspect(applicationContext).isConfigured) return
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: return
        val db = runCatching { FirebaseConfigHelper.getFirestore(applicationContext) }.getOrNull() ?: return
        db.collection("users").document(uid)
            .update(
                mapOf(
                    "fcmToken" to token,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .addOnFailureListener { e ->
                Log.w("TestCircleFCM", "Failed to save refreshed FCM token: ${e.message}")
            }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val title = remoteMessage.notification?.title ?: remoteMessage.data["title"] ?: return
        val body = remoteMessage.notification?.body ?: remoteMessage.data["body"] ?: return
        val type = remoteMessage.data["type"] ?: ""
        val channel = when (type) {
            "DAILY_REMINDER", "PACK_STARTING" -> NotificationHelper.CHANNEL_REMINDERS
            "SECURITY_UPDATE" -> NotificationHelper.CHANNEL_SECURITY
            else -> NotificationHelper.CHANNEL_PACKS
        }
        NotificationHelper.showNotification(applicationContext, title, body, channel)
    }
}
