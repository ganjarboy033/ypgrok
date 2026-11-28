# NMusic Ultimate

**Smart Downloader • Multi-Format Converter • Lightweight Music Player**

YMusic-style experience: stream YouTube / YouTube Music (WebView, ad-light), download + convert in one flow, local music player, custom folders.

## Architecture (lightweight)

| Module | Role |
|--------|------|
| `browser` | WebView Explore (YouTube / YT Music), download FAB |
| `download` | BottomSheet (Original / Audio / Video / Convert), queue, WorkManager |
| `converter` | MediaCodec + **LAME** (MP3), AAC/M4A, WAV |
| `player` | Media3 / ExoPlayer + MediaSession (notification, lockscreen) |
| `storage` | `NMusic/` folder tree + custom location |
| `library` | Media library (stub → expand with MediaStore scan) |

## Download + Convert flow (core requirement)

1. Open video in Explore (or share YouTube link into the app).
2. Tap **Download** FAB.
3. Bottom sheet appears with:
   - Download Original
   - Download as Audio
   - Download as Video
   - Download + Convert
   - Convert Local File
4. Choose format (MP3 / M4A / AAC / WAV), bitrate, mono/stereo, folder.
5. Start → task enters Download Manager queue (background worker).

## Build

### GitHub Actions (recommended)
1. Push this folder to a new GitHub repo.
2. Actions → **Build APK** → download artifact `NMusicUltimate-apk`.

### Local
```bash
bash setup_lame.sh          # downloads LAME 3.100 source (LGPL)
# open in Android Studio or:
./gradlew assembleDebug
```

Requires: JDK 17, Android SDK 35, CMake, NDK.

## Preserved / Integrated from provided assets

- **NexorConverter**: full LAME JNI + MediaCodec convert pipeline (adapted to new package).
- **YouTube Pro (yt pro cau)**: WebView + intent-filter pattern for YouTube links + foreground media concept.
- **Nimiyo / Nexora**: UI/UX reference only (mini-player, dark theme, lightweight web ideas). Music player implemented natively with Media3 instead of full Capacitor merge.

## Status of features

| Feature | Status |
|---------|--------|
| WebView YouTube / YT Music browser | ✅ |
| Ad-light CSS injection | ✅ (best-effort) |
| Integrated Download Bottom Sheet | ✅ |
| Format / bitrate / mono options | ✅ |
| Local file convert (MP3/M4A/AAC/WAV) | ✅ |
| Download Manager UI + queue | ✅ (in-memory; upgrade to Room) |
| Folder structure NMusic/… | ✅ |
| Mini player shell | ✅ |
| Media3 player service | ✅ |
| Remote YouTube stream extraction | ⚠️ Placeholder — plug NewPipe Extractor or equivalent |
| Full library scan / playlists | ⚠️ Stub |
| FLAC / OPUS / video re-encode | ⚠️ Not yet (keep APK small) |
| GitHub Actions workflow | ✅ |

## APK size target

With ABI filter (`arm64-v8a` + `armeabi-v7a`), R8, resource shrink, and only LAME native: expect **~8–15 MB** debug / smaller release depending on Media3 transitive size.

## License notes

- LAME is **LGPL** — kept as separate `.so`.
- Do not use this app to bypass DRM or download content you are not allowed to access.
- Follow YouTube Terms of Service for any public distribution.

## Next steps recommended

1. Add NewPipe Extractor (or similar Java extractor) for real YouTube stream URLs.
2. Persist DownloadRepository with Room.
3. MediaStore scan for Library + Music tabs.
4. SAF folder picker for fully custom download location.
5. Batch convert + trim (start/end ms already in `ConvertOptions`).
