package com.nmusic.ultimate

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.nmusic.ultimate.storage.FolderManager

class NMusicApp : Application() {
    override fun onCreate() {
        super.onCreate()
        createChannels()
        FolderManager.ensureStructure(this)
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(
                    "playback",
                    "Music Playback",
                    NotificationManager.IMPORTANCE_LOW
                ).apply { setShowBadge(false) }
            )
            nm.createNotificationChannel(
                NotificationChannel(
                    "download",
                    "Downloads",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }
    }
}
