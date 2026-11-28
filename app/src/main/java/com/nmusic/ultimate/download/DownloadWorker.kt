package com.nmusic.ultimate.download

import android.content.Context
import android.net.Uri
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.nmusic.ultimate.converter.ConverterEngine
import com.nmusic.ultimate.converter.DownloadMode
import com.nmusic.ultimate.storage.FolderManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Background worker for download / convert tasks.
 * Currently implements local convert path fully.
 * For remote YouTube URLs, a stream extractor (e.g. NewPipe Extractor) should be plugged in
 * to obtain direct media URLs, then the same converter pipeline is used.
 */
class DownloadWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val id = inputData.getString(KEY_ID) ?: return@withContext Result.failure()
        val title = inputData.getString(KEY_TITLE) ?: "Media"
        val localUriStr = inputData.getString(KEY_LOCAL_URI)
        val modeName = inputData.getString(KEY_MODE) ?: DownloadMode.AUDIO.name
        val formatOrdinal = inputData.getInt(KEY_FORMAT, 0)
        val bitrate = inputData.getInt(KEY_BITRATE, 192)
        val mono = inputData.getBoolean(KEY_MONO, false)

        DownloadRepository.update(id) { it.copy(status = DownloadStatus.RUNNING, progress = 0) }

        try {
            if (localUriStr != null) {
                // Local file convert path (fully working)
                val uri = Uri.parse(localUriStr)
                val format = com.nmusic.ultimate.converter.AudioFormat.entries[formatOrdinal]
                val rel = FolderManager.relativePathForAudio(format.extension)
                val out = ConverterEngine.convert(
                    applicationContext,
                    uri,
                    format,
                    bitrate,
                    mono,
                    44100,
                    rel,
                    title,
                    { pct ->
                        DownloadRepository.update(id) { it.copy(progress = pct) }
                        setProgressAsync(Data.Builder().putInt("progress", pct).build())
                    }
                )
                DownloadRepository.update(id) {
                    it.copy(
                        status = DownloadStatus.COMPLETED,
                        progress = 100,
                        outputPath = out?.toString()
                    )
                }
                Result.success()
            } else {
                // Remote URL path – placeholder.
                // Plug NewPipe Extractor or similar here to resolve stream URLs,
                // then download bytes and feed to ConverterEngine.
                DownloadRepository.update(id) {
                    it.copy(
                        status = DownloadStatus.FAILED,
                        errorMessage = "Remote stream extraction not yet wired. Use Convert Local File or add extractor."
                    )
                }
                Result.failure()
            }
        } catch (e: InterruptedException) {
            DownloadRepository.update(id) { it.copy(status = DownloadStatus.CANCELLED) }
            Result.failure()
        } catch (e: Exception) {
            DownloadRepository.update(id) {
                it.copy(status = DownloadStatus.FAILED, errorMessage = e.message)
            }
            Result.failure()
        }
    }

    companion object {
        const val KEY_ID = "id"
        const val KEY_TITLE = "title"
        const val KEY_LOCAL_URI = "local_uri"
        const val KEY_MODE = "mode"
        const val KEY_FORMAT = "format"
        const val KEY_BITRATE = "bitrate"
        const val KEY_MONO = "mono"

        fun enqueue(context: Context, item: DownloadItem) {
            val data = Data.Builder()
                .putString(KEY_ID, item.id)
                .putString(KEY_TITLE, item.title)
                .putString(KEY_LOCAL_URI, item.localUri)
                .putString(KEY_MODE, item.mode.name)
                .putInt(KEY_FORMAT, item.options.audioFormat.ordinal)
                .putInt(KEY_BITRATE, item.options.bitrateKbps)
                .putBoolean(KEY_MONO, item.options.mono)
                .build()

            val request = OneTimeWorkRequestBuilder<DownloadWorker>()
                .setInputData(data)
                .addTag(item.id)
                .build()

            WorkManager.getInstance(context).enqueue(request)
        }
    }
}
