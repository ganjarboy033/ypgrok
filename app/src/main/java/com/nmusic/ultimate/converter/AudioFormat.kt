package com.nmusic.ultimate.converter

/**
 * Supported output formats. Only formats that the engine can actually produce are listed.
 */
enum class AudioFormat(
    val extension: String,
    val mime: String,
    val displayName: String
) {
    MP3("mp3", "audio/mpeg", "MP3"),
    M4A("m4a", "audio/mp4", "M4A"),
    AAC("aac", "audio/aac", "AAC"),
    WAV("wav", "audio/wav", "WAV"),
    // FLAC / OGG / OPUS require additional encoders; add when native support is ready
}

enum class VideoFormat(
    val extension: String,
    val mime: String,
    val displayName: String
) {
    MP4("mp4", "video/mp4", "MP4"),
    MKV("mkv", "video/x-matroska", "MKV"),
    WEBM("webm", "video/webm", "WebM")
}

/** Common audio bitrates (kbps) */
object AudioBitrates {
    val MP3 = listOf(32, 48, 64, 96, 128, 160, 192, 224, 256, 320)
    val AAC = listOf(64, 96, 128, 160, 192, 256, 320)
}

/** Sample rates the converter supports */
object SampleRates {
    val ALL = listOf(22050, 44100, 48000, 96000)
}
