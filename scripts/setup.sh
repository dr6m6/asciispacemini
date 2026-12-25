#!/usr/bin/env bash
source "$(dirname "$0")/env.sh"
get() {
    if [[ ! -f "build/$1" ]]; then
        curl --fail --location --retry 3 "$3" -o "build/$1.part"
        echo "$2  build/$1.part" | sha256sum -c -
        mv "build/$1.part" "build/$1"
    fi
    echo "$2  build/$1" | sha256sum -c -
}
if [[ ! -e "$ANDROID_JAR" ]]; then
    get platform.zip 3d6189a18d0cebd4e518b8728de0e6b940d95c96b57316769dd56ee2d1708d10 https://dl.google.com/android/repository/platform-33-ext5_r01.zip
    unzip -qo build/platform.zip -d build/sdk
fi
if [[ ! -e "$ANDROID_BUILD_TOOLS/aapt2" ]]; then
    get tools.zip bd3a4966912eb8b30ed0d00b0cda6b6543b949d5ffe00bea54c04c81e1561d88 https://dl.google.com/android/repository/build-tools_r35_linux.zip
    unzip -qo build/tools.zip -d build/sdk
fi
if [[ ! -x "$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/bin/clang" ]]; then
    get ndk.zip 4abbbcdc842f3d4879206e9695d52709603e52dd68d3c1fff04b3b5e7a308ecf https://dl.google.com/android/repository/android-ndk-r29-linux.zip
    unzip -qo build/ndk.zip -d build/sdk
fi
