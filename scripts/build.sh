#!/usr/bin/env bash
source "$(dirname "$0")/env.sh"
bash scripts/setup.sh
work=$(mktemp -d "$PWD/build/apk.XXXXXXXX")
mkdir -p "$work"/{classes,assets}
bash scripts/native.sh "$work"
cp LICENSE NOTICE generator/plugin/astronomy-license.txt "$work/assets/"
aapt2 compile --dir res -o "$work/res.zip"
aapt2 link -I "$ANDROID_JAR" --manifest AndroidManifest.xml -A "$work/assets" \
    --java "$work" -o "$work/unsigned.apk" "$work/res.zip"
javac --release 8 -Xlint:-options -encoding UTF-8 -cp "$ANDROID_JAR" -d "$work/classes" src/*.java "$work"/dev/dr6m6/asciispacemini/R.java
jar cf "$work/app.jar" -C "$work/classes" .
bash "$ANDROID_BUILD_TOOLS/d8" --lib "$ANDROID_JAR" --min-api 28 --output "$work" "$work/app.jar"
python3 - "$work" <<'PY'
import sys, zipfile, pathlib
with zipfile.ZipFile(sys.argv[1]+'/unsigned.apk','a') as z:
    z.write(sys.argv[1]+'/classes.dex','classes.dex')
    for lib in pathlib.Path(sys.argv[1]).glob("lib/*/*.so"):
        z.write(lib,lib.relative_to(sys.argv[1]))
PY
bash scripts/sign.sh "$work/unsigned.apk" build/asciispacemini.apk asciispacemini
