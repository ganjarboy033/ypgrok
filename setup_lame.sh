#!/bin/bash
# Download source LAME 3.100 (LGPL) ke app/src/main/cpp/lame
set -e
cd "$(dirname "$0")/app/src/main/cpp"
curl -L -o lame.tgz https://downloads.sourceforge.net/project/lame/lame/3.100/lame-3.100.tar.gz
tar xzf lame.tgz
rm -rf lame && mkdir lame
cp -r lame-3.100/libmp3lame lame/libmp3lame
cp -r lame-3.100/include lame/include
rm -rf lame-3.100 lame.tgz
echo "LAME siap."
