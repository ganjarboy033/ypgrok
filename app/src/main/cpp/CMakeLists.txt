cmake_minimum_required(VERSION 3.22.1)
project(nmusiclame C)

set(L ${CMAKE_SOURCE_DIR}/lame)
file(GLOB SRC ${L}/libmp3lame/*.c)
list(FILTER SRC EXCLUDE REGEX "mpglib_interface")

add_library(nmusiclame SHARED lame_jni.c ${SRC})
target_include_directories(nmusiclame PRIVATE ${L}/include ${L}/libmp3lame)
target_compile_definitions(nmusiclame PRIVATE STDC_HEADERS HAVE_STDINT_H HAVE_LIMITS_H HAVE_STRING_H)
target_compile_options(nmusiclame PRIVATE -Os -ffunction-sections -fdata-sections -w)
target_link_options(nmusiclame PRIVATE -Wl,--gc-sections -Wl,-z,max-page-size=16384)
