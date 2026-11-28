package com.nmusic.ultimate.converter

/**
 * Options selected by user in the Download / Convert bottom sheet.
 */
data class ConvertOptions(
    val audioFormat: AudioFormat = AudioFormat.MP3,
    val videoFormat: VideoFormat? = null,   // null = audio only
    val bitrateKbps: Int = 192,
    val sampleRate: Int = 44100,
    val mono: Boolean = false,
    val startMs: Long = 0,
    val endMs: Long = -1,                   // -1 = full length
    val outputFileName: String? = null,
    val isRemuxOnly: Boolean = false,       // true = no re-encode when possible
    val qualityLabel: String = "Best"       // for original / video quality
)

/**
 * Download mode chosen in the bottom sheet.
 */
enum class DownloadMode {
    ORIGINAL,           // no conversion
    AUDIO,              // extract + convert to audio format
    VIDEO,              // download as video container
    DOWNLOAD_AND_CONVERT,
    LOCAL_CONVERT       // convert local file
}
