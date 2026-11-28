#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
CPP_DIR="$ROOT/app/src/main/cpp"
cd "$CPP_DIR"

if [[ -f lame/include/lame.h && -f lame/libmp3lame/util.h ]]; then
  echo "LAME source already present"
  exit 0
fi

rm -rf lame lame-3.100 lame.tgz
curl --fail --location --retry 4 --retry-delay 2 \
  --connect-timeout 20 --max-time 180 \
  -o lame.tgz \
  https://downloads.sourceforge.net/project/lame/lame/3.100/lame-3.100.tar.gz

tar -xzf lame.tgz
mkdir -p lame
cp -R lame-3.100/libmp3lame lame/
cp -R lame-3.100/include lame/
rm -rf lame-3.100 lame.tgz

if [[ ! -f lame/include/lame.h || ! -f lame/libmp3lame/util.h ]]; then
  echo "ERROR: LAME 3.100 extraction is incomplete" >&2
  exit 1
fi

echo "LAME 3.100 source ready for Android CMake build"
