#!/bin/bash
# Rakit build/SpeedBar.apk tanpa Gradle: ./build.sh
set -euo pipefail
cd "$(dirname "$0")"
SDK=${ANDROID_SDK:-/opt/homebrew/share/android-commandlinetools}
BT=$SDK/build-tools/35.0.0
JAR=$SDK/platforms/android-35/android.jar
export JAVA_HOME=${JAVA_HOME:-/opt/homebrew/opt/openjdk/libexec/openjdk.jdk/Contents/Home}
export PATH="$JAVA_HOME/bin:$PATH"
NDK=${ANDROID_NDK:-$PWD/ndk/android-ndk-r30}
CLANG=$(echo "$NDK"/toolchains/llvm/prebuilt/*/bin/aarch64-linux-android29-clang)

cargo test -q
# jangan tanam path folder rumah di APK
RUSTFLAGS="--remap-path-prefix=$HOME=~" \
CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER=$CLANG cargo build -q --release --target aarch64-linux-android

rm -rf build && mkdir -p build/classes build/apk/lib/arm64-v8a
cp target/aarch64-linux-android/release/libspeedbar.so build/apk/lib/arm64-v8a/
javac --release 17 -classpath "$JAR" -d build/classes android/java/id/speedbar/*.java
"$BT/d8" --lib "$JAR" --min-api 31 --output build/apk build/classes/id/speedbar/*.class
"$BT/aapt2" compile --dir android/res -o build/res.zip
"$BT/aapt2" link -I "$JAR" --manifest android/AndroidManifest.xml -o build/tanpa-kode.apk build/res.zip
cp build/tanpa-kode.apk build/belum-rata.apk
(cd build/apk && zip -qr ../belum-rata.apk classes.dex lib)
"$BT/zipalign" -f 4 build/belum-rata.apk build/rata.apk

# kunci tanda tangan lokal, hanya untuk pasang di HP sendiri (bukan Play Store)
[ -f debug.keystore ] || keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
  -alias debug -keyalg RSA -validity 10000 -dname "CN=SpeedBar debug" >/dev/null 2>&1
"$BT/apksigner" sign --ks debug.keystore --ks-pass pass:android --out build/SpeedBar.apk build/rata.apk
"$BT/apksigner" verify build/SpeedBar.apk
rm build/tanpa-kode.apk build/belum-rata.apk build/rata.apk
ls -lh build/SpeedBar.apk
