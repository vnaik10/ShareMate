package com.example.sharemate.fcm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.sharemate.MainActivity
import com.example.sharemate.R
import androidx.core.net.toUri

/**
 * Utility for building and showing system-tray push notifications.
 *
 * - Creates a single notification channel "ShareMate Activity"
 * - Uses data payloads to build rich notifications with deep links
 * - Groups notifications from the same space to reduce clutter
 */
object NotificationBuilderUtil {

    private const val CHANNEL_ID = "sharemate_activity"
    private const val CHANNEL_NAME = "ShareMate Activity"
    private const val CHANNEL_DESCRIPTION = "Expense & settlement updates from your spaces"
    private const val GROUP_KEY = "com.example.sharemate.EXPENSE_GROUP"

    /**
     * Ensures the notification channel exists. Safe to call repeatedly —
     * Android ignores duplicate channel creation.
     */
    fun createNotificationChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = CHANNEL_DESCRIPTION
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 200, 100, 200)
            setShowBadge(true)
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    /**
     * Builds and displays a push notification from FCM data payload.
     *
     * @param type   notification type (e.g. "EXPENSE_ADDED", "SETTLEMENT_PAID")
     * @param title  notification title
     * @param body   notification body text
     * @param spaceId    for deep linking
     * @param spaceName  for deep linking
     * @param context    application context
     */
    fun showNotification(
        context: Context,
        type: String,
        title: String,
        body: String,
        spaceId: String? = null,
        spaceName: String? = null
    ) {
        createNotificationChannel(context)

        // Build deep link intent
        val intent = if (!spaceId.isNullOrBlank() && !spaceName.isNullOrBlank()) {
            // Deep link to the specific space
            Intent(
                Intent.ACTION_VIEW,
                "sharemate://space/$spaceId/$spaceName".toUri()
            ).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        } else {
            // Fallback: just open the app
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            System.currentTimeMillis().toInt(), // unique request code
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_ONE_SHOT
        )

        val defaultSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        // Choose icon tint based on type
        val iconColor = when (type) {
            "SETTLEMENT_PAID" -> 0xFF4CAF50.toInt()  // Green
            "EXPENSE_DELETED" -> 0xFFE05C5C.toInt()  // Red
            "FRIEND_REQUEST"  -> 0xFF2196F3.toInt()  // Blue
            else              -> 0xFFD4873A.toInt()   // Gold (default)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setSound(defaultSound)
            .setVibrate(longArrayOf(0, 200, 100, 200))
            .setColor(iconColor)
            .setGroup(GROUP_KEY)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .build()

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.notify(System.currentTimeMillis().toInt(), notification)
    }
}
