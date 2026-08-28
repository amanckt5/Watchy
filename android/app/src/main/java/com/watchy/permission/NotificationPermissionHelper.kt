package com.watchy.permission

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/**
 * Notification permission & channel architecture for Android 9 (API 28) through Android 17 (API 37).
 *
 * Handles difference between Android 9-12 (granted at install) and Android 13+ (POST_NOTIFICATIONS runtime permission).
 */
object NotificationPermissionHelper {

    const val PERMISSION_POST_NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS"

    // Confirmed notification channel IDs for future push/FCM features
    const val CHANNEL_ID_PARTY_INVITES = "watchy_party_invites"
    const val CHANNEL_ID_CHAT_MENTIONS = "watchy_chat_mentions"
    const val CHANNEL_ID_PLAYBACK = "watchy_media_playback"

    /**
     * Checks if notifications are enabled for Watchy.
     * Works seamlessly across Android 9 through Android 17.
     */
    fun areNotificationsEnabled(context: Context): Boolean {
        val managerCompat = NotificationManagerCompat.from(context)
        if (!managerCompat.areNotificationsEnabled()) {
            return false
        }

        return if (Build.VERSION.SDK_INT >= 33) {
            ContextCompat.checkSelfPermission(
                context,
                PERMISSION_POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Returns true if this device requires the POST_NOTIFICATIONS runtime permission (Android 13+ / API 33+).
     */
    fun isRuntimePermissionRequired(): Boolean {
        return Build.VERSION.SDK_INT >= 33
    }

    /**
     * Creates an Intent to navigate directly to Watchy's Notification Settings.
     */
    fun createNotificationSettingsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * Prepares standard notification channels on Android 8.0+ (API 26+).
     * Call when initializing notification services, without showing UI prompts.
     */
    fun createNotificationChannels(context: Context) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val channels = listOf(
            NotificationChannel(
                CHANNEL_ID_PLAYBACK,
                "Media Playback",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Active watch party background audio & media controls"
                setShowBadge(false)
            },
            NotificationChannel(
                CHANNEL_ID_PARTY_INVITES,
                "Party Invites",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Invites to join friend watch parties"
                enableVibration(true)
            },
            NotificationChannel(
                CHANNEL_ID_CHAT_MENTIONS,
                "Chat Mentions & DMs",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Mentions in Global Chat and direct messages"
            }
        )

        channels.forEach { channel ->
            notificationManager.createNotificationChannel(channel)
        }
    }
}
