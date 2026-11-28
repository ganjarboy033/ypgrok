package com.nmusic.ultimate.converter;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Lightweight audio converter using MediaCodec + LAME (MP3).
 * Supports: MP3 (LAME), M4A/AAC (MediaCodec), WAV (raw PCM).
 * Designed for low RAM usage and cancellable work.
 */
public final class ConverterEngine {

    public interface ProgressCallback {
        void onProgress(int percent);
    }

    public static volatile boolean cancel = false;

    private ConverterEngine() {}

    public static String displayName(Context c, Uri u) {
        try (Cursor q = c.getContentResolver().query(u,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (q != null && q.moveToFirst()) {
                String s = q.getString(0);
                if (s != null) return s;
            }
        } catch (Exception ignored) {}
        return "media";
    }

    /**
     * Convert local Uri to the requested format and write under the given relative path
     * (MediaStore Downloads or custom SAF folder).
     */
    public static Uri convert(
            Context context,
            Uri input,
            AudioFormat format,
            int bitrateKbps,
            boolean mono,
            int sampleRateHint,
            String relativePath,
            String preferredName,
            ProgressCallback progress
    ) throws Exception {
        cancel = false;
        String baseName = preferredName != null ? preferredName : displayName(context, input);
        int dot = baseName.lastIndexOf('.');
        if (dot > 0) baseName = baseName.substring(0, dot);
        String outName = baseName + "." + format.getExtension();

        ContentResolver resolver = context.getContentResolver();
        ContentValues values = new ContentValues();
        values.put(MediaStore.Downloads.DISPLAY_NAME, outName);
        values.put(MediaStore.Downloads.MIME_TYPE, format.getMime());
        values.put(MediaStore.Downloads.RELATIVE_PATH, relativePath);
        values.put(MediaStore.Downloads.IS_PENDING, 1);

        Uri outUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        if (outUri == null) throw new IOException("Cannot create output file");

        boolean ok = false;
        try (ParcelFileDescriptor pfd = resolver.openFileDescriptor(outUri, "rw")) {
            if (pfd == null) throw new IOException("Cannot open output");
            run(context, input, pfd, format, bitrateKbps, mono, sampleRateHint, progress);
            ok = true;
        } finally {
            ContentValues update = new ContentValues();
            update.put(MediaStore.Downloads.IS_PENDING, ok ? 0 : 1);
            if (ok) {
                resolver.update(outUri, update, null, null);
            } else {
                resolver.delete(outUri, null, null);
                outUri = null;
            }
        }
        return outUri;
    }

    private static void run(
            Context context,
            Uri input,
            ParcelFileDescriptor outPfd,
            AudioFormat format,
            int bitrateKbps,
            boolean mono,
            int sampleRateHint,
            ProgressCallback progress
    ) throws Exception {
        MediaExtractor extractor = new MediaExtractor();
        try {
            extractor.setDataSource(context, input, null);
            int track = selectAudioTrack(extractor);
            if (track < 0) throw new IOException("No audio track");
            extractor.selectTrack(track);
            MediaFormat inFormat = extractor.getTrackFormat(track);

            int srcRate = inFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)
                    ? inFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE) : 44100;
            int srcCh = inFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)
                    ? inFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT) : 2;
            long durationUs = inFormat.containsKey(MediaFormat.KEY_DURATION)
                    ? inFormat.getLong(MediaFormat.KEY_DURATION) : 0;

            int outCh = mono ? 1 : Math.min(srcCh, 2);
            int outRate = sampleRateHint > 0 ? sampleRateHint : srcRate;

            // Decode PCM
            MediaCodec decoder = MediaCodec.createDecoderByType(
                    inFormat.getString(MediaFormat.KEY_MIME));
            decoder.configure(inFormat, null, null, 0);
            decoder.start();

            Sink sink = createSink(format, outPfd, outRate, outCh, bitrateKbps);
            try {
                decodeAndEncode(extractor, decoder, sink, durationUs, outCh, progress);
            } finally {
                sink.close(true);
                decoder.stop();
                decoder.release();
            }
        } finally {
            extractor.release();
        }
    }

    private interface Sink {
        void write(byte[] pcm) throws Exception;
        void close(boolean ok) throws Exception;
    }

    private static Sink createSink(
            AudioFormat format,
            ParcelFileDescriptor pfd,
            int rate,
            int channels,
            int kbps
    ) throws Exception {
        switch (format) {
            case MP3:
                return new Mp3Sink(pfd, rate, channels, kbps);
            case M4A:
            case AAC:
                return new AacSink(pfd, rate, channels, kbps, format == AudioFormat.M4A);
            case WAV:
                return new WavSink(pfd, rate, channels);
            default:
                throw new IOException("Unsupported format: " + format);
        }
    }

    private static class Mp3Sink implements Sink {
        private final FileOutputStream fos;
        private final byte[] outBuf = new byte[16384];
        private final int channels;

        Mp3Sink(ParcelFileDescriptor pfd, int rate, int ch, int kbps) throws Exception {
            this.channels = ch;
            fos = new FileOutputStream(pfd.getFileDescriptor());
            Lame.init(rate, ch, kbps);
        }

        @Override
        public void write(byte[] pcm) throws Exception {
            short[] shorts = new short[pcm.length / 2];
            ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts);
            int frames = shorts.length / channels;
            int n = Lame.encode(shorts, frames, outBuf);
            if (n > 0) fos.write(outBuf, 0, n);
        }

        @Override
        public void close(boolean ok) throws Exception {
            int n = Lame.flush(outBuf);
            if (n > 0) fos.write(outBuf, 0, n);
            Lame.close();
            fos.close();
        }
    }

    private static class WavSink implements Sink {
        private final FileOutputStream fos;
        private long dataSize = 0;
        private final int rate;
        private final int channels;

        WavSink(ParcelFileDescriptor pfd, int rate, int channels) throws Exception {
            this.rate = rate;
            this.channels = channels;
            fos = new FileOutputStream(pfd.getFileDescriptor());
            // placeholder header, fixed later
            byte[] header = new byte[44];
            fos.write(header);
        }

        @Override
        public void write(byte[] pcm) throws Exception {
            fos.write(pcm);
            dataSize += pcm.length;
        }

        @Override
        public void close(boolean ok) throws Exception {
            // rewrite WAV header
            fos.getChannel().position(0);
            writeWavHeader(fos, rate, channels, (int) dataSize);
            fos.close();
        }

        private static void writeWavHeader(FileOutputStream out, int rate, int ch, int dataLen) throws IOException {
            int byteRate = rate * ch * 2;
            byte[] h = new byte[44];
            // RIFF
            h[0] = 'R'; h[1] = 'I'; h[2] = 'F'; h[3] = 'F';
            int fileLen = 36 + dataLen;
            h[4] = (byte) fileLen; h[5] = (byte) (fileLen >> 8);
            h[6] = (byte) (fileLen >> 16); h[7] = (byte) (fileLen >> 24);
            h[8] = 'W'; h[9] = 'A'; h[10] = 'V'; h[11] = 'E';
            h[12] = 'f'; h[13] = 'm'; h[14] = 't'; h[15] = ' ';
            h[16] = 16; // fmt chunk size
            h[20] = 1;  // PCM
            h[22] = (byte) ch;
            h[24] = (byte) rate; h[25] = (byte) (rate >> 8);
            h[26] = (byte) (rate >> 16); h[27] = (byte) (rate >> 24);
            h[28] = (byte) byteRate; h[29] = (byte) (byteRate >> 8);
            h[30] = (byte) (byteRate >> 16); h[31] = (byte) (byteRate >> 24);
            h[32] = (byte) (ch * 2); // block align
            h[34] = 16; // bits
            h[36] = 'd'; h[37] = 'a'; h[38] = 't'; h[39] = 'a';
            h[40] = (byte) dataLen; h[41] = (byte) (dataLen >> 8);
            h[42] = (byte) (dataLen >> 16); h[43] = (byte) (dataLen >> 24);
            out.write(h);
        }
    }

    private static class AacSink implements Sink {
        private final MediaMuxer muxer;
        private final MediaCodec encoder;
        private int trackIndex = -1;
        private boolean started = false;
        private final ByteBuffer[] inputBuffers;
        private final MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();

        AacSink(ParcelFileDescriptor pfd, int rate, int ch, int kbps, boolean m4a) throws Exception {
            muxer = new MediaMuxer(pfd.getFileDescriptor(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            MediaFormat fmt = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, rate, ch);
            fmt.setInteger(MediaFormat.KEY_BIT_RATE, kbps * 1000);
            fmt.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC);
            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC);
            encoder.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
            encoder.start();
            inputBuffers = encoder.getInputBuffers();
        }

        @Override
        public void write(byte[] pcm) throws Exception {
            int offset = 0;
            while (offset < pcm.length) {
                if (cancel) throw new InterruptedException();
                int ix = encoder.dequeueInputBuffer(10000);
                if (ix >= 0) {
                    ByteBuffer buf = encoder.getInputBuffer(ix);
                    buf.clear();
                    int toWrite = Math.min(buf.remaining(), pcm.length - offset);
                    buf.put(pcm, offset, toWrite);
                    encoder.queueInputBuffer(ix, 0, toWrite, 0, 0);
                    offset += toWrite;
                }
                drain();
            }
        }

        private void drain() throws Exception {
            while (true) {
                int ox = encoder.dequeueOutputBuffer(info, 0);
                if (ox == MediaCodec.INFO_TRY_AGAIN_LATER) break;
                if (ox == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (trackIndex < 0) {
                        trackIndex = muxer.addTrack(encoder.getOutputFormat());
                        muxer.start();
                        started = true;
                    }
                } else if (ox >= 0) {
                    ByteBuffer out = encoder.getOutputBuffer(ox);
                    if (started && info.size > 0) {
                        out.position(info.offset);
                        out.limit(info.offset + info.size);
                        muxer.writeSampleData(trackIndex, out, info);
                    }
                    encoder.releaseOutputBuffer(ox, false);
                    if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) return;
                }
            }
        }

        @Override
        public void close(boolean ok) throws Exception {
            // signal EOS
            int ix = encoder.dequeueInputBuffer(10000);
            if (ix >= 0) {
                encoder.queueInputBuffer(ix, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
            }
            drain();
            encoder.stop();
            encoder.release();
            if (started) muxer.stop();
            muxer.release();
        }
    }

    private static int selectAudioTrack(MediaExtractor ex) {
        for (int i = 0; i < ex.getTrackCount(); i++) {
            String mime = ex.getTrackFormat(i).getString(MediaFormat.KEY_MIME);
            if (mime != null && mime.startsWith("audio/")) return i;
        }
        return -1;
    }

    private static void decodeAndEncode(
            MediaExtractor extractor,
            MediaCodec decoder,
            Sink sink,
            long durationUs,
            int outChannels,
            ProgressCallback progress
    ) throws Exception {
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        boolean inputDone = false;
        boolean outputDone = false;
        long presented = 0;

        while (!outputDone) {
            if (cancel) throw new InterruptedException("Cancelled");

            if (!inputDone) {
                int ix = decoder.dequeueInputBuffer(10000);
                if (ix >= 0) {
                    ByteBuffer buf = decoder.getInputBuffer(ix);
                    int sampleSize = extractor.readSampleData(buf, 0);
                    if (sampleSize < 0) {
                        decoder.queueInputBuffer(ix, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                        inputDone = true;
                    } else {
                        decoder.queueInputBuffer(ix, 0, sampleSize, extractor.getSampleTime(), 0);
                        extractor.advance();
                    }
                }
            }

            int ox = decoder.dequeueOutputBuffer(info, 10000);
            if (ox >= 0) {
                if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                    outputDone = true;
                }
                if (info.size > 0) {
                    ByteBuffer out = decoder.getOutputBuffer(ox);
                    byte[] pcm = new byte[info.size];
                    out.position(info.offset);
                    out.get(pcm);
                    // simple channel downmix if needed could be added here
                    sink.write(pcm);
                    presented = info.presentationTimeUs;
                    if (durationUs > 0 && progress != null) {
                        int pct = (int) Math.min(99, (presented * 100) / durationUs);
                        progress.onProgress(pct);
                    }
                }
                decoder.releaseOutputBuffer(ox, false);
            }
        }
        if (progress != null) progress.onProgress(100);
    }
}
