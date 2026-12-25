set -euo pipefail
umask 077
cd "$(dirname "${BASH_SOURCE[0]}")/.."
export ANDROID_JAR="${ANDROID_JAR:-$PWD/build/sdk/android-33-ext5/android.jar}"
export ANDROID_BUILD_TOOLS="${ANDROID_BUILD_TOOLS:-$PWD/build/sdk/android-15}"
export PATH="$ANDROID_BUILD_TOOLS:$PATH"
mkdir -p build
export ANDROID_NDK_HOME="${ANDROID_NDK_HOME:-$PWD/build/sdk/android-ndk-r29}"
