package com.google.android.youtube.pro.converter;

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
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

final class Converter {
    interface Progress { void on(int pct); }
    interface Sink { void write(byte[] pcm) throws Exception; void close(boolean ok) throws Exception; }

    static volatile boolean cancel;
    static final String[] EXT = {"mp3", "m4a", "aac", "wav"};
    static final String[] MIME = {"audio/mpeg", "audio/mp4", "audio/aac", "audio/wav"};
    static final String DIR = "Download/NMusic/Musik";

    static String name(Context c, Uri u) {
        try (Cursor q = c.getContentResolver().query(u, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (q != null && q.moveToFirst()) { String s = q.getString(0); if (s != null) return s; }
        } catch (Exception ignored) {}
        return "audio";
    }

    static void convert(Context c, Uri in, int fmt, int kbps, boolean mono, Progress p) throws Exception {
        String n = name(c, in);
        int d = n.lastIndexOf('.');
        if (d > 0) n = n.substring(0, d);
        ContentResolver r = c.getContentResolver();
        ContentValues v = new ContentValues();
        v.put(MediaStore.Downloads.DISPLAY_NAME, n + "." + EXT[fmt]);
        v.put(MediaStore.Downloads.MIME_TYPE, MIME[fmt]);
        String outputDir = c.getSharedPreferences("NMusicConverter", Context.MODE_PRIVATE).getString("output_folder", DIR);
        v.put(MediaStore.Downloads.RELATIVE_PATH, outputDir);
        v.put(MediaStore.Downloads.IS_PENDING, 1);
        Uri out = r.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
        if (out == null) throw new IOException("Gagal membuat file output");
        boolean ok = false;
        try (ParcelFileDescriptor pfd = r.openFileDescriptor(out, "rw")) {
            run(c, in, pfd, fmt, kbps, mono, p);
            ok = true;
        } finally {
            if (ok) {
                ContentValues u = new ContentValues();
                u.put(MediaStore.Downloads.IS_PENDING, 0);
                r.update(out, u, null, null);
            } else {
                r.delete(out, null, null);
            }
        }
    }

    static void run(Context c, Uri in, ParcelFileDescriptor pfd, int fmt, int kbps, boolean mono, Progress p) throws Exception {
        MediaExtractor ex = new MediaExtractor();
        MediaCodec dec = null;
        Sink sink = null;
        try {
            ex.setDataSource(c, in, null);
            int tr = -1; MediaFormat f = null; String mime = null;
            for (int i = 0; i < ex.getTrackCount(); i++) {
                MediaFormat t = ex.getTrackFormat(i);
                String m = t.getString(MediaFormat.KEY_MIME);
                if (m != null && m.startsWith("audio/")) { tr = i; f = t; mime = m; break; }
            }
            if (tr < 0) throw new IOException("Tidak ada track audio");
            ex.selectTrack(tr);
            long dur = f.containsKey(MediaFormat.KEY_DURATION) ? f.getLong(MediaFormat.KEY_DURATION) : 0;

            // Jalur cepat: AAC -> M4A tanpa re-encode (kualitas asli, sangat cepat)
            if (fmt == 1 && mime.equals("audio/mp4a-latm")) {
                MediaMuxer mx = new MediaMuxer(pfd.getFileDescriptor(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
                int t = mx.addTrack(f);
                mx.start();
                ByteBuffer b = ByteBuffer.allocate(1 << 18);
                MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();
                while (true) {
                    if (cancel) throw new InterruptedException();
                    b.clear();
                    int n = ex.readSampleData(b, 0);
                    if (n < 0) break;
                    long ts = ex.getSampleTime();
                    bi.set(0, n, ts, (ex.getSampleFlags() & MediaExtractor.SAMPLE_FLAG_SYNC) != 0 ? MediaCodec.BUFFER_FLAG_SYNC_FRAME : 0);
                    mx.writeSampleData(t, b, bi);
                    if (dur > 0 && ts >= 0) p.on((int) (ts * 100 / dur));
                    ex.advance();
                }
                mx.stop(); mx.release();
                p.on(100);
                return;
            }

            dec = MediaCodec.createDecoderByType(mime);
            dec.configure(f, null, null, 0);
            dec.start();
            int rate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE);
            int inCh = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
            int outCh = 0;
            boolean inDone = false, outDone = false;
            MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();
            while (!outDone) {
                if (cancel) throw new InterruptedException();
                if (!inDone) {
                    int i = dec.dequeueInputBuffer(5000);
                    if (i >= 0) {
                        ByteBuffer b = dec.getInputBuffer(i);
                        int n = ex.readSampleData(b, 0);
                        if (n < 0) {
                            dec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                            inDone = true;
                        } else {
                            long t = ex.getSampleTime();
                            dec.queueInputBuffer(i, 0, n, t, 0);
                            if (dur > 0 && t >= 0) p.on((int) (t * 100 / dur));
                            ex.advance();
                        }
                    }
                }
                int o = dec.dequeueOutputBuffer(bi, 5000);
                if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    MediaFormat of = dec.getOutputFormat();
                    rate = of.getInteger(MediaFormat.KEY_SAMPLE_RATE);
                    inCh = of.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
                } else if (o >= 0) {
                    if (bi.size > 0) {
                        if (sink == null) {
                            outCh = mono ? 1 : Math.min(inCh, 2);
                            sink = makeSink(fmt, pfd, rate, outCh, kbps);
                        }
                        ByteBuffer ob = dec.getOutputBuffer(o);
                        ob.position(bi.offset);
                        ob.limit(bi.offset + bi.size);
                        byte[] d = new byte[bi.size];
                        ob.get(d);
                        sink.write(mix(d, inCh, outCh));
                    }
                    dec.releaseOutputBuffer(o, false);
                    if ((bi.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outDone = true;
                }
            }
            if (sink == null) throw new IOException("Audio kosong");
            Sink s = sink; sink = null;
            s.close(true);
            p.on(100);
        } finally {
            if (sink != null) try { sink.close(false); } catch (Exception ignored) {}
            if (dec != null) try { dec.release(); } catch (Exception ignored) {}
            ex.release();
        }
    }

    static Sink makeSink(int fmt, ParcelFileDescriptor p, int rate, int ch, int kbps) throws Exception {
        switch (fmt) {
            case 0: return new Mp3(p, rate, ch, kbps);
            case 1: return new Aac(p, false, rate, ch, kbps);
            case 2: return new Aac(p, true, rate, ch, kbps);
            default: return new Wav(p, rate, ch);
        }
    }

    // PCM 16-bit LE interleaved: ubah jumlah channel (downmix)
    static byte[] mix(byte[] d, int ic, int oc) {
        if (ic == oc) return d;
        int frames = d.length / (2 * ic);
        byte[] r = new byte[frames * 2 * oc];
        for (int i = 0; i < frames; i++) {
            if (oc == 1) {
                int sum = 0;
                for (int k = 0; k < ic; k++) sum += s16(d, (i * ic + k) * 2);
                put16(r, i * 2, sum / ic);
            } else {
                put16(r, i * 4, s16(d, i * ic * 2));
                put16(r, i * 4 + 2, s16(d, (i * ic + 1) * 2));
            }
        }
        return r;
    }
    static int s16(byte[] b, int o) { return (short) ((b[o + 1] << 8) | (b[o] & 0xff)); }
    static void put16(byte[] b, int o, int v) { b[o] = (byte) v; b[o + 1] = (byte) (v >> 8); }

    // ---------- MP3 (LAME) ----------
    static final class Mp3 implements Sink {
        final FileOutputStream os; final int ch;
        Mp3(ParcelFileDescriptor p, int rate, int ch, int kbps) {
            os = new FileOutputStream(p.getFileDescriptor());
            this.ch = ch;
            Lame.init(rate, ch, kbps);
        }
        public void write(byte[] pcm) throws Exception {
            int n = pcm.length / 2;
            short[] s = new short[n];
            ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(s);
            int frames = n / ch;
            byte[] o = new byte[frames * 5 / 4 + 7200];
            int k = Lame.encode(s, frames, o);
            if (k < 0) throw new IOException("LAME error " + k);
            os.write(o, 0, k);
        }
        public void close(boolean ok) throws Exception {
            try {
                if (ok) {
                    byte[] o = new byte[7200];
                    int k = Lame.flush(o);
                    if (k > 0) os.write(o, 0, k);
                }
            } finally { Lame.close(); }
        }
    }

    // ---------- WAV ----------
    static final class Wav implements Sink {
        final FileOutputStream os; final int rate, ch; long n;
        Wav(ParcelFileDescriptor p, int rate, int ch) throws IOException {
            os = new FileOutputStream(p.getFileDescriptor());
            this.rate = rate; this.ch = ch;
            os.write(new byte[44]);
        }
        public void write(byte[] pcm) throws Exception { os.write(pcm); n += pcm.length; }
        public void close(boolean ok) throws Exception {
            if (!ok) return;
            os.getChannel().position(0);
            ByteBuffer b = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN);
            b.put("RIFF".getBytes()); b.putInt((int) (36 + n));
            b.put("WAVEfmt ".getBytes()); b.putInt(16);
            b.putShort((short) 1); b.putShort((short) ch);
            b.putInt(rate); b.putInt(rate * ch * 2);
            b.putShort((short) (ch * 2)); b.putShort((short) 16);
            b.put("data".getBytes()); b.putInt((int) n);
            os.write(b.array());
        }
    }

    // ---------- AAC (M4A atau ADTS .aac) ----------
    static final class Aac implements Sink {
        static final int[] RATES = {96000, 88200, 64000, 48000, 44100, 32000, 24000, 22050, 16000, 12000, 11025, 8000, 7350};
        final MediaCodec enc; MediaMuxer mux; FileOutputStream os;
        final int rate, ch; int rateIdx = -1, track = -1; boolean started, done; long frames;
        final MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();

        Aac(ParcelFileDescriptor p, boolean adts, int rate, int ch, int kbps) throws Exception {
            this.rate = rate; this.ch = ch;
            if (adts) {
                for (int i = 0; i < RATES.length; i++) if (RATES[i] == rate) rateIdx = i;
                if (rateIdx < 0) throw new IOException("Sample rate " + rate + " tidak didukung AAC");
                os = new FileOutputStream(p.getFileDescriptor());
            } else {
                mux = new MediaMuxer(p.getFileDescriptor(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            }
            MediaFormat fm = MediaFormat.createAudioFormat("audio/mp4a-latm", rate, ch);
            fm.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC);
            fm.setInteger(MediaFormat.KEY_BIT_RATE, kbps * 1000);
            fm.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 1 << 16);
            enc = MediaCodec.createEncoderByType("audio/mp4a-latm");
            enc.configure(fm, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
            enc.start();
        }

        public void write(byte[] pcm) throws Exception {
            int off = 0, fs = 2 * ch;
            while (off < pcm.length) {
                int i = enc.dequeueInputBuffer(5000);
                if (i >= 0) {
                    ByteBuffer b = enc.getInputBuffer(i);
                    b.clear();
                    int n = Math.min(b.remaining(), pcm.length - off);
                    n -= n % fs;
                    b.put(pcm, off, n);
                    enc.queueInputBuffer(i, 0, n, frames * 1000000L / rate, 0);
                    frames += n / fs; off += n;
                }
                drain(0);
            }
        }

        void drain(long timeoutUs) throws Exception {
            while (true) {
                int o = enc.dequeueOutputBuffer(bi, timeoutUs);
                if (o == MediaCodec.INFO_TRY_AGAIN_LATER) break;
                if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (mux != null) { track = mux.addTrack(enc.getOutputFormat()); mux.start(); started = true; }
                } else if (o >= 0) {
                    ByteBuffer b = enc.getOutputBuffer(o);
                    if ((bi.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) bi.size = 0;
                    if (bi.size > 0) {
                        b.position(bi.offset);
                        b.limit(bi.offset + bi.size);
                        if (mux != null) {
                            mux.writeSampleData(track, b, bi);
                        } else {
                            byte[] a = new byte[bi.size];
                            b.get(a);
                            os.write(adts(a.length));
                            os.write(a);
                        }
                    }
                    enc.releaseOutputBuffer(o, false);
                    if ((bi.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) { done = true; break; }
                }
            }
        }

        byte[] adts(int len) {
            int v = len + 7;
            byte[] h = new byte[7];
            h[0] = (byte) 0xFF; h[1] = (byte) 0xF9;
            h[2] = (byte) ((1 << 6) | (rateIdx << 2) | (ch >> 2));
            h[3] = (byte) (((ch & 3) << 6) | (v >> 11));
            h[4] = (byte) ((v & 0x7FF) >> 3);
            h[5] = (byte) (((v & 7) << 5) | 0x1F);
            h[6] = (byte) 0xFC;
            return h;
        }

        public void close(boolean ok) throws Exception {
            try {
                if (ok) {
                    int i;
                    while ((i = enc.dequeueInputBuffer(5000)) < 0) drain(0);
                    enc.queueInputBuffer(i, 0, 0, frames * 1000000L / rate, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                    while (!done) drain(10000);
                    if (mux != null && started) mux.stop();
                }
            } finally {
                try { enc.stop(); } catch (Exception ignored) {}
                enc.release();
                if (mux != null) try { mux.release(); } catch (Exception ignored) {}
            }
        }
    }
}
