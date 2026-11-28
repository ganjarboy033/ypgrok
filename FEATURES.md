# NMusic Ultimate — Feature Report

## Fitur lama yang dipertahankan / diadaptasi

Dari **NexorConverter**:
- LAME native MP3 encoder (JNI + CMake)
- MediaCodec decode path
- AAC / M4A via MediaCodec encoder + MediaMuxer
- WAV writer
- Progress callback + cancel flag
- MediaStore Downloads output
- GitHub Actions build pattern
- ABI filtering & R8 readiness

Dari **YouTube Pro (yt pro cau)**:
- Intent filters untuk youtube.com / youtu.be / share text
- WebView sebagai browser utama
- Foreground service concept untuk media
- Notification action idea

Dari **Nimiyo / Nexora** (UI reference saja):
- Mini-player persistent
- Dark / modern aesthetic
- Media Session mindset
- Ringan (tidak membawa full Capacitor stack)

## Fitur baru

1. **Alur Download + Convert terintegrasi** (BottomSheet)
   - Original / Audio / Video / Convert / Local Convert
   - Format + bitrate + mono dalam satu sheet
2. **Download Manager** (queue, status, progress)
3. **FolderManager** struktur `NMusic/Downloads/...`
4. **Media3 MusicPlayerService** + mini player shell
5. **Bottom navigation**: Home · Explore · Downloads · Music · Library
6. **Ad-light WebView** (CSS injection best-effort)
7. **WorkManager** untuk background convert
8. **ConvertOptions** siap untuk trim / sample rate / remux flag
9. Dokumentasi & workflow GitHub Actions

## Yang belum lengkap (prioritas berikutnya)

- YouTube stream extraction (disarankan NewPipe Extractor)
- Persistensi download history (Room)
- Full MediaStore library scan + playlists
- Video download / re-encode
- FLAC / OPUS
- SAF custom folder picker UI
- Batch convert UI
- Equalizer UI

## Estimasi ukuran APK

Belum di-build di environment ini (tidak ada Android SDK penuh).  
Dengan konfigurasi saat ini (Media3 + LAME + Material): estimasi **10–18 MB** release setelah R8 + shrink, tergantung ABI.

## Cara uji

1. Build via GitHub Actions.
2. Install APK.
3. Buka Explore → buka YouTube Music.
4. Tekan FAB Download → pilih Audio → MP3 192 → Start.
5. (Untuk convert lokal) nanti tambahkan tombol “Convert Local” yang memanggil `DownloadBottomSheet` dengan `localUri`.
6. Cek folder `Download/NMusic/...` di file manager.
