package com.nmusic.ultimate.download

import com.nmusic.ultimate.converter.AudioFormat
import com.nmusic.ultimate.converter.ConvertOptions
import com.nmusic.ultimate.converter.DownloadMode
import java.util.UUID

enum class DownloadStatus {
    QUEUED, RUNNING, PAUSED, COMPLETED, FAILED, CANCELLED
}

data class DownloadItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val sourceUrl: String? = null,          // YouTube / web URL
    val localUri: String? = null,           // for local convert
    val thumbnailUrl: String? = null,
    val mode: DownloadMode,
    val options: ConvertOptions,
    var status: DownloadStatus = DownloadStatus.QUEUED,
    var progress: Int = 0,                  // 0-100
    var speedBps: Long = 0,
    var etaSeconds: Long = -1,
    var fileSizeBytes: Long = -1,
    var outputPath: String? = null,
    var errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

/** Simple in-memory + SharedPreferences backed store for demo. Replace with Room for production. */
object DownloadRepository {
    private val items = mutableListOf<DownloadItem>()
    private val listeners = mutableListOf<(List<DownloadItem>) -> Unit>()

    fun all(): List<DownloadItem> = items.toList()

    fun active(): List<DownloadItem> = items.filter {
        it.status == DownloadStatus.QUEUED || it.status == DownloadStatus.RUNNING || it.status == DownloadStatus.PAUSED
    }

    fun completed(): List<DownloadItem> = items.filter { it.status == DownloadStatus.COMPLETED }
    fun failed(): List<DownloadItem> = items.filter { it.status == DownloadStatus.FAILED }

    fun add(item: DownloadItem) {
        items.add(0, item)
        notifyListeners()
    }

    fun update(id: String, block: (DownloadItem) -> DownloadItem) {
        val idx = items.indexOfFirst { it.id == id }
        if (idx >= 0) {
            items[idx] = block(items[idx])
            notifyListeners()
        }
    }

    fun remove(id: String) {
        items.removeAll { it.id == id }
        notifyListeners()
    }

    fun clearFinished() {
        items.removeAll { it.status == DownloadStatus.COMPLETED || it.status == DownloadStatus.FAILED || it.status == DownloadStatus.CANCELLED }
        notifyListeners()
    }

    fun observe(listener: (List<DownloadItem>) -> Unit) {
        listeners.add(listener)
        listener(all())
    }

    fun removeObserver(listener: (List<DownloadItem>) -> Unit) {
        listeners.remove(listener)
    }

    private fun notifyListeners() {
        val snapshot = all()
        listeners.forEach { it(snapshot) }
    }
}
