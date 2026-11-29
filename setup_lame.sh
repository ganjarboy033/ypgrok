#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
CPP_DIR="$ROOT/app/src/main/cpp"
cd "$CPP_DIR"

if [[ ! -f lame/include/lame.h || ! -f lame/libmp3lame/util.h ]]; then
  rm -rf lame lame-3.100 lame.tgz
  curl --fail --location --retry 4 --retry-delay 2 \
    --connect-timeout 20 --max-time 180 \
    -o lame.tgz \
    "https://downloads.sourceforge.net/project/lame/lame/3.100/lame-3.100.tar.gz"
  tar -xzf lame.tgz
  mkdir -p lame
  cp -R lame-3.100/libmp3lame lame/
  cp -R lame-3.100/include lame/
  rm -rf lame-3.100 lame.tgz
fi

if [[ ! -f lame/include/lame.h || ! -f lame/libmp3lame/util.h ]]; then
  echo "ERROR: LAME 3.100 extraction is incomplete" >&2
  exit 1
fi

# Patch util.h if typedef is missing (NDK/clang without autotools config.h)
UTIL="lame/libmp3lame/util.h"
if ! grep -q "typedef float ieee754_float32_t" "$UTIL" 2>/dev/null; then
  # Prepend a safe typedef guard after the first include guard line if present
  tmp="$(mktemp)"
  {
    echo "/* Android NDK compatibility */"
    echo "#ifndef ieee754_float32_t"
    echo "typedef float ieee754_float32_t;"
    echo "#endif"
    cat "$UTIL"
  } > "$tmp"
  mv "$tmp" "$UTIL"
  echo "Patched util.h with ieee754_float32_t"
fi

echo "LAME 3.100 source ready for Android CMake build"
