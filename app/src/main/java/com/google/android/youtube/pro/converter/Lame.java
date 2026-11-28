package com.google.android.youtube.pro.converter;

final class Lame {
    static { System.loadLibrary("nexorlame"); }
    static native void init(int rate, int channels, int kbps);
    static native int encode(short[] pcm, int frames, byte[] out);
    static native int flush(byte[] out);
    static native void close();
}
