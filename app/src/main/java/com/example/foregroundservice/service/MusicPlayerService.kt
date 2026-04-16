package com.example.foregroundservice.service

import android.app.Service
import android.content.Intent
import android.media.MediaPlayer
import android.os.Binder
import android.os.IBinder
import android.util.Log
import com.example.foregroundservice.R
import com.example.foregroundservice.utils.NotificationHelper

class MusicPlayerService : Service() {

    companion object {
        private const val TAG = "MusicPlayerService"
        const val ACTION_PLAY = "ACTION_PLAY"
        const val ACTION_PAUSE = "ACTION_PAUSE"
        const val ACTION_STOP = "ACTION_STOP"
    }

    inner class MusicBinder : Binder() {
        fun getService(): MusicPlayerService = this@MusicPlayerService
    }

    private val binder = MusicBinder()
    private var mediaPlayer: MediaPlayer? = null
    private var isPlaying = false

    var onPlaybackStateChanged: ((Boolean) -> Unit)? = null
    var onProgressChanged: ((Int, Int) -> Unit)? = null

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "MusicPlayerService created")
        NotificationHelper.createAllChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = NotificationHelper.buildMusicNotification(
            context = this,
            isPlaying = false
        )
        startForeground(NotificationHelper.MUSIC_NOTIFICATION_ID, notification)

        when (intent?.action) {
            ACTION_PLAY -> playMusic()
            ACTION_PAUSE -> pauseMusic()
            ACTION_STOP -> {
                stopMusic()
                stopSelf()
            }
        }

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder = binder

    fun playMusic() {
        try {
            if (mediaPlayer == null) {
                mediaPlayer = MediaPlayer.create(this, R.raw.sample_music)
                mediaPlayer?.isLooping = true

                mediaPlayer?.setOnCompletionListener {
                    isPlaying = false
                    onPlaybackStateChanged?.invoke(false)
                }
            }

            if (mediaPlayer?.isPlaying == false) {
                mediaPlayer?.start()
                isPlaying = true
                onPlaybackStateChanged?.invoke(true)
                updateNotification(isPlaying = true)
                Log.d(TAG, "Music started playing")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error playing music: ${e.message}")
        }
    }

    fun pauseMusic() {
        if (mediaPlayer?.isPlaying == true) {
            mediaPlayer?.pause()
            isPlaying = false
            onPlaybackStateChanged?.invoke(false)
            updateNotification(isPlaying = false)
            Log.d(TAG, "Music paused")
        }
    }

    fun stopMusic() {
        mediaPlayer?.apply {
            if (isPlaying) stop()
            reset()
            release()
        }
        mediaPlayer = null
        isPlaying = false
        onPlaybackStateChanged?.invoke(false)
        Log.d(TAG, "Music stopped")
    }

    fun isCurrentlyPlaying(): Boolean = isPlaying

    fun getCurrentPosition(): Int = mediaPlayer?.currentPosition ?: 0

    fun getDuration(): Int = mediaPlayer?.duration ?: 0

    fun seekTo(position: Int) {
        mediaPlayer?.seekTo(position)
    }

    private fun updateNotification(isPlaying: Boolean) {
        val notification = NotificationHelper.buildMusicNotification(
            context = this,
            isPlaying = isPlaying
        )
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
        notificationManager.notify(NotificationHelper.MUSIC_NOTIFICATION_ID, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        stopMusic()
        Log.d(TAG, "MusicPlayerService destroyed")
    }
}
