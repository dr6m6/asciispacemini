#!/usr/bin/env bash
source "$(dirname "$0")/env.sh"
dest=$1
mkdir -p "$dest/engine"
cp generator/engine/*.h "$dest/engine/"
node generator/engine/assets.mjs > "$dest/engine/assets.h"
# Android supplies a private brightness map through JNI, never a desktop file.
# Preserve the original sampling code below the desktop loader.
{
    echo 'static struct { int w,h; unsigned char gray[1440*1440]; } picture;'
    echo 'static int load_picture(void) { return 1; }'
    sed -n '/^\/\/ Shared by imported pictures/,$p' generator/engine/picture.h
} > "$dest/engine/picture.h"
# Accelerated playback can go beyond 2038 even on 32-bit phones.
sed -i 's/\btime_t\b/int64_t/g' "$dest/engine/render.h"
flags=(-std=gnu11 -O3 -fPIC -shared -fvisibility=hidden -I"$dest/engine" src/renderer.c -lm)
if [[ ${2:-} == host ]]; then
    cc -I"$JAVA_HOME/include" -I"$JAVA_HOME/include/linux" "${flags[@]}" -o "$dest/libasciispace.so"
else
    clang="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/bin/clang"
    for pair in arm64-v8a:aarch64 armeabi-v7a:armv7a x86:i686 x86_64:x86_64; do
        abi=${pair%:*}
        mkdir -p "$dest/lib/$abi"
        target="${pair#*:}-linux-android"
        if [[ $abi == armeabi-v7a ]]; then target+=eabi; fi
        "$clang" --target="${target}28" "${flags[@]}" -Wl,--no-undefined,-s \
            -o "$dest/lib/$abi/libasciispace.so"
    done
fi
