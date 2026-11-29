# NMusic integration status

This package builds on the supplied NMusic project. Existing YouTube/WebView, Gemini, background playback, native LAME/MediaCodec converter, and download hooks are retained.

## Integrated in this revision

- Download button calls the native download-options sheet through `Android.downloadOptions(...)`.
- Download choices: original download, download then convert audio, or open local-file converter.
- Download-and-convert lets the user choose MP3, M4A/AAC, AAC/ADTS, or WAV and a supported bitrate (32–320 kbps) plus the mono option in the converter.
- After a queued download completes, NMusic posts a notification. Tapping it opens the converter with the selected file and preset. This avoids trying to launch an Activity directly from a background broadcast receiver.
- Converter continues to accept one or multiple local audio/video files and extracts the audio track for supported audio output formats.
- Added a lightweight native local music library using Android MediaStore and MediaPlayer. It supports library scan, search, favorites, queue order, previous/next, shuffle, repeat-one, background playback service, MediaSession, and notification controls.
- Added a small music-player shortcut over the existing WebView. No wholesale redesign of the existing browser UI was made.
- Added Android 13+ `READ_MEDIA_AUDIO` permission and runtime permission handling; Android 10–12 use `READ_EXTERNAL_STORAGE`.

## Important boundaries

- The Nimiyo APK/source project was not present among the files available for this edit. Therefore this revision does **not** claim to contain Nimiyo's original player code. It adds a lightweight native NMusic player using Android platform APIs instead. If Nimiyo's source is provided later, its player module can be evaluated for replacement or selective integration.
- The converter currently exposes formats implemented by this project: MP3 (LAME), M4A/AAC, AAC/ADTS, and WAV. FLAC, OGG, OPUS, AIFF, and video transcoding are not advertised as implemented because the required encoders/muxing pipelines are not present in the supplied source.
- The converter is an audio-track converter. It does not re-encode the video stream.
- Build verification could not be completed in this environment because Gradle 8.7 was not cached and `services.gradle.org` was unreachable. XML files were parsed successfully, but an Android build and device runtime test are still required.
