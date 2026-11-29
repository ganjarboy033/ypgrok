cmake_minimum_required(VERSION 3.22.1)
project(nexorlame C)

set(LAME_ROOT "${CMAKE_CURRENT_SOURCE_DIR}/lame")

if(NOT EXISTS "${LAME_ROOT}/include/lame.h")
    message(FATAL_ERROR "LAME headers are missing. Run setup_lame.sh before Gradle.")
endif()
if(NOT EXISTS "${LAME_ROOT}/libmp3lame/util.h")
    message(FATAL_ERROR "LAME libmp3lame sources are missing. Run setup_lame.sh before Gradle.")
endif()

file(GLOB LAME_SOURCES CONFIGURE_DEPENDS "${LAME_ROOT}/libmp3lame/*.c")
list(FILTER LAME_SOURCES EXCLUDE REGEX "mpglib_interface")

add_library(nexorlame SHARED
    lame_jni.c
    ${LAME_SOURCES}
)

target_include_directories(nexorlame PRIVATE
    "${LAME_ROOT}/include"
    "${LAME_ROOT}/libmp3lame"
)

# Double-guard for ieee754_float32_t on modern NDK/clang:
# 1) force-include compatibility header
# 2) compiler macro fallback
target_compile_options(nexorlame PRIVATE
    -include "${CMAKE_CURRENT_SOURCE_DIR}/lame_android_compat.h"
    -Dieee754_float32_t=float
    -Os
    -ffunction-sections
    -fdata-sections
    -w
)

target_compile_definitions(nexorlame PRIVATE
    STDC_HEADERS
    HAVE_STDINT_H
    HAVE_LIMITS_H
    HAVE_STRING_H
    HAVE_MEMCPY
)

target_link_options(nexorlame PRIVATE
    -Wl,--gc-sections
    -Wl,-z,max-page-size=16384
)
