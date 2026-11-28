package com.nmusic.ultimate.download

import android.app.Service
import android.content.Intent
import android.os.IBinder

/** Optional foreground service wrapper if you need persistent notification for long queues. */
class DownloadService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
}
