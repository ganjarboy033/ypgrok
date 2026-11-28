package com.nmusic.ultimate.storage

import android.content.Context
import android.os.Environment
import java.io.File

/**
 * Manages the NMusic folder hierarchy and user-selected download locations.
 *
 * Default structure:
 * NMusic/
 * ├── Downloads/
 * │   ├── Original/
 * │   ├── Audio/
 * │   │   ├── MP3/ M4A/ AAC/ WAV/ FLAC/ Other/
 * │   ├── Video/
 * │   │   ├── MP4/ MKV/ Other/
 * │   └── Converted/
 * ├── Music/
 * ├── Videos/
 * └── Temp/
 */
object FolderManager {

    private const val ROOT = "NMusic"
    private const val PREF = "nmusic_folders"

    fun defaultRoot(context: Context): File {
        val base = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        return File(base, ROOT).also { if (!it.exists()) it.mkdirs() }
    }

    fun ensureStructure(context: Context) {
        val root = defaultRoot(context)
        listOf(
            "Downloads/Original",
            "Downloads/Audio/MP3",
            "Downloads/Audio/M4A",
            "Downloads/Audio/AAC",
            "Downloads/Audio/WAV",
            "Downloads/Audio/FLAC",
            "Downloads/Audio/Other",
            "Downloads/Video/MP4",
            "Downloads/Video/MKV",
            "Downloads/Video/Other",
            "Downloads/Converted",
            "Music",
            "Videos",
            "Temp"
        ).forEach { rel ->
            File(root, rel).mkdirs()
        }
    }

    /** Relative path used with MediaStore.Downloads.RELATIVE_PATH */
    fun relativePathForAudio(formatExt: String): String {
        val sub = when (formatExt.lowercase()) {
            "mp3" -> "MP3"
            "m4a" -> "M4A"
            "aac" -> "AAC"
            "wav" -> "WAV"
            "flac" -> "FLAC"
            else -> "Other"
        }
        return "Download/$ROOT/Downloads/Audio/$sub"
    }

    fun relativePathForVideo(formatExt: String): String {
        val sub = when (formatExt.lowercase()) {
            "mp4" -> "MP4"
            "mkv" -> "MKV"
            else -> "Other"
        }
        return "Download/$ROOT/Downloads/Video/$sub"
    }

    fun relativePathOriginal(): String = "Download/$ROOT/Downloads/Original"
    fun relativePathConverted(): String = "Download/$ROOT/Downloads/Converted"
    fun relativePathMusic(): String = "Download/$ROOT/Music"

    fun getCustomRoot(context: Context): String? {
        return context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getString("custom_root_uri", null)
    }

    fun setCustomRoot(context: Context, treeUri: String?) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit().putString("custom_root_uri", treeUri).apply()
    }

    /** Avoid duplicate file names by appending (1), (2), ... */
    fun uniqueName(dir: File, desired: String): String {
        val f = File(dir, desired)
        if (!f.exists()) return desired
        val dot = desired.lastIndexOf('.')
        val base = if (dot > 0) desired.substring(0, dot) else desired
        val ext = if (dot > 0) desired.substring(dot) else ""
        var i = 1
        while (true) {
            val candidate = "$base ($i)$ext"
            if (!File(dir, candidate).exists()) return candidate
            i++
        }
    }
}
