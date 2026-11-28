# NMusic — Nexora Music

NMusic is a rebranded integration foundation built from the supplied YTPro Android project and NexorConverter audio conversion engine.

## Included in this source
- Existing YTPro WebView-based YouTube browsing/streaming implementation retained.
- Native converter screen integrated into the same Android application.
- MP3 (LAME JNI), M4A/AAC and WAV conversion paths from NexorConverter.
- Converter output folder: `Download/NMusic/Musik`.
- Application ID: `com.nexora.nmusic`.
- Release build workflow: `.github/workflows/build.yml`.

## Build
GitHub Actions runs `setup_lame.sh`, installs Android SDK 34 / CMake 3.22.1, then builds `assembleRelease` with Java 17 and Gradle 8.7.

## Important implementation notes
This is an initial source integration, not a claim that every planned feature is complete. The original YTPro playback implementation remains WebView-based. The converter is available from the `⇄ Convert` button. Advanced native media-library playback, full download-resolution selection (including 4K/8K), actual decoder FPS/codec/bitrate overlay, equalizer, and full media-session controls remain future integration work. Resolution choices must reflect formats actually offered by the source and device decoder capability.

Respect the original project licenses and third-party service terms. Do not bypass YouTube access controls or service restrictions.

## Integrated download workflow (updated)
- The in-player download format action now opens a native NMusic choice sheet.
- `Download Original` uses the existing Android DownloadManager path.
- `Download + Convert Audio` downloads into `Download/NMusic/Incoming/`, then opens the native converter with the selected MP3/M4A/AAC/WAV output and bitrate.
- `Convert File Lokal` opens the existing multi-file SAF picker in the converter.
- Converter output folder can be changed to a relative folder under `Download/` from the converter screen.
- The standalone top-right converter shortcut was removed; conversion is reached through the download workflow or local-file choice.
- Bitrate choices now include 32–320 kbps where the selected encoder supports bitrate control.

The project does not include Nimiyo APK/source code. Therefore no Nimiyo player code was copied or falsely represented as integrated. The existing YTPro WebView/background playback implementation is retained. A dedicated native local music-player module remains a separate integration task once Nimiyo source code or a clearly licensed player module is supplied.

The integrated download-and-convert flow supports audio extraction/conversion only for downloaded media containing a decodable audio track. It does not claim full video transcoding. Supported output formats are limited to the implemented MP3, M4A, AAC (ADTS), and WAV encoders; unsupported formats are intentionally not shown as working options.
