package com.example.foregroundservice.utils

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.foregroundservice.R
import com.example.foregroundservice.ui.MainActivity

object NotificationHelper {

    const val MUSIC_CHANNEL_ID = "music_player_channel"
    const val MUSIC_NOTIFICATION_ID = 1001

    const val GPS_CHANNEL_ID = "gps_tracking_channel"
    const val GPS_NOTIFICATION_ID = 1002

    fun createAllChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(NotificationManager::class.java)

            val musicChannel = NotificationChannel(
                MUSIC_CHANNEL_ID,
                "Music Player",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Music playback notification"
                setShowBadge(false)
            }

            val gpsChannel = NotificationChannel(
                GPS_CHANNEL_ID,
                "GPS Tracking",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "GPS location tracking notification"
                setShowBadge(false)
            }

            notificationManager.createNotificationChannel(musicChannel)
            notificationManager.createNotificationChannel(gpsChannel)
        }
    }

    fun buildMusicNotification(
        context: Context,
        songTitle: String = "Sample Song",
        artist: String = "Local Artist",
        isPlaying: Boolean = true
    ): Notification {
        val pendingIntent = buildMainActivityIntent(context)

        return NotificationCompat.Builder(context, MUSIC_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_play)
            .setContentTitle(if (isPlaying) "▶ $songTitle" else "⏸ $songTitle")
            .setContentText(artist)
            .setSubText("Music Player")
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .build()
    }

    fun buildGpsNotification(
        context: Context,
        locationText: String = "Tracking your location..."
    ): Notification {
        val pendingIntent = buildMainActivityIntent(context)

        return NotificationCompat.Builder(context, GPS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_location)
            .setContentTitle("📍 GPS Tracking Active")
            .setContentText(locationText)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_LOCATION_SHARING)
            .build()
    }

    private fun buildMainActivityIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        return PendingIntent.getActivity(context, 0, intent, flags)
    }
}
