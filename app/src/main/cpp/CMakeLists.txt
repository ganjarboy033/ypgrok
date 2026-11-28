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

# LAME's configure-generated config.h normally defines this type. This
# project builds the encoder directly with CMake, so force-include the small
# Android compatibility header instead of relying on autotools output.
target_compile_options(nexorlame PRIVATE
    -include "${CMAKE_CURRENT_SOURCE_DIR}/lame_android_compat.h"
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
)

target_link_options(nexorlame PRIVATE
    -Wl,--gc-sections
    -Wl,-z,max-page-size=16384
)
