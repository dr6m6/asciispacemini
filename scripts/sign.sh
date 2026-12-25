#!/usr/bin/env bash
source "$(dirname "$0")/env.sh"
input=$1
output=$2
name=$3
key=build/$name.p12
pass=build/$name.pass
if [[ ! -s "$key" ]]; then
    [[ -s "$pass" ]] || python3 -c 'import secrets; print(secrets.token_hex(24))' > "$pass"
    keytool -genkeypair -storetype PKCS12 -keystore "$key" -storepass:file "$pass" \
        -alias "$name" -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=$name"
fi
zipalign -f -P 16 4 "$input" "$output.aligned"
bash "$ANDROID_BUILD_TOOLS/apksigner" sign --ks "$key" --ks-pass "file:$pass" --out "$output" "$output.aligned"
bash "$ANDROID_BUILD_TOOLS/apksigner" verify --verbose "$output"
zipalign -c -P 16 4 "$output"
aapt2 dump badging "$output" | grep -E '^package:|^launchable-activity:'
