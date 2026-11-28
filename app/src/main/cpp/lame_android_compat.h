#ifndef NEXORA_LAME_ANDROID_COMPAT_H
#define NEXORA_LAME_ANDROID_COMPAT_H

/*
 * LAME 3.100 declares fast_log2() with ieee754_float32_t in util.h.
 * Its generated config.h normally provides this typedef, but this Android
 * CMake build does not run LAME's autotools configure step. Provide the
 * missing configure-time type for Android/NDK builds.
 */
#ifndef HAVE_IEEE754_FLOAT32_T
typedef float ieee754_float32_t;
#define HAVE_IEEE754_FLOAT32_T 1
#endif

#endif /* NEXORA_LAME_ANDROID_COMPAT_H */
