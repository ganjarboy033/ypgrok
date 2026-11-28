#include <jni.h>
#include "lame.h"

static lame_global_flags *g = 0;
static int chans = 2;

JNIEXPORT void JNICALL Java_com_google_android_youtube_pro_converter_Lame_init(JNIEnv *e, jclass c, jint rate, jint ch, jint kbps) {
    if (g) lame_close(g);
    chans = ch;
    g = lame_init();
    lame_set_in_samplerate(g, rate);
    lame_set_num_channels(g, ch);
    lame_set_mode(g, ch == 1 ? MONO : JOINT_STEREO);
    lame_set_brate(g, kbps);
    lame_set_quality(g, 5);
    lame_init_params(g);
}

JNIEXPORT jint JNICALL Java_com_google_android_youtube_pro_converter_Lame_encode(JNIEnv *e, jclass c, jshortArray pcm, jint frames, jbyteArray out) {
    jshort *p = (*e)->GetShortArrayElements(e, pcm, 0);
    jbyte *o = (*e)->GetByteArrayElements(e, out, 0);
    int size = (*e)->GetArrayLength(e, out);
    int n = (chans == 1)
        ? lame_encode_buffer(g, p, p, frames, (unsigned char *)o, size)
        : lame_encode_buffer_interleaved(g, p, frames, (unsigned char *)o, size);
    (*e)->ReleaseShortArrayElements(e, pcm, p, JNI_ABORT);
    (*e)->ReleaseByteArrayElements(e, out, o, 0);
    return n;
}

JNIEXPORT jint JNICALL Java_com_google_android_youtube_pro_converter_Lame_flush(JNIEnv *e, jclass c, jbyteArray out) {
    jbyte *o = (*e)->GetByteArrayElements(e, out, 0);
    int n = lame_encode_flush(g, (unsigned char *)o, (*e)->GetArrayLength(e, out));
    (*e)->ReleaseByteArrayElements(e, out, o, 0);
    return n;
}

JNIEXPORT void JNICALL Java_com_google_android_youtube_pro_converter_Lame_close(JNIEnv *e, jclass c) {
    if (g) { lame_close(g); g = 0; }
}
