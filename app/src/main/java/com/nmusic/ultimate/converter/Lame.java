package com.nmusic.ultimate.converter;

/**
 * Native LAME MP3 encoder (LGPL). Loaded as shared library nmusiclame.
 */
final class Lame {
    static {
        System.loadLibrary("nmusiclame");
    }

    static native void init(int rate, int channels, int kbps);
    static native int encode(short[] pcm, int frames, byte[] out);
    static native int flush(byte[] out);
    static native void close();
}
