#!/bin/bash
# Download LAME 3.100 (LGPL) and patch for modern NDK
set -e
cd "$(dirname "$0")/app/src/main/cpp"
curl -L -o lame.tgz "https://downloads.sourceforge.net/project/lame/lame/3.100/lame-3.100.tar.gz"
tar xzf lame.tgz
rm -rf lame && mkdir -p lame
cp -r lame-3.100/libmp3lame lame/libmp3lame
cp -r lame-3.100/include lame/include

# Patch util.h: ieee754_float32_t is missing on recent NDK/clang
UTIL="lame/libmp3lame/util.h"
if [ -f "$UTIL" ]; then
  if ! grep -q "typedef float ieee754_float32_t" "$UTIL"; then
    # Insert typedef near the top after includes block
    sed -i '1a\
#ifndef ieee754_float32_t\
typedef float ieee754_float32_t;\
#endif
' "$UTIL" || true
  fi
fi

rm -rf lame-3.100 lame.tgz
echo "LAME siap (patched for modern NDK)."
