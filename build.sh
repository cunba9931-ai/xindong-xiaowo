#!/bin/bash
# 需要 JDK 17 和 Android SDK（build-tools 34.0.0、platforms/android-34）
# 用法: ANDROID_HOME=/path/to/sdk ./build.sh
set -e
cd "$(dirname "$0")"
: "${ANDROID_HOME:?请先设置 ANDROID_HOME 指向 Android SDK 目录}"
BT="$ANDROID_HOME/build-tools/34.0.0"
AJ="$ANDROID_HOME/platforms/android-34/android.jar"
rm -rf build; mkdir -p build/classes build/dex
javac -encoding UTF-8 -source 8 -target 8 -cp "$AJ" -d build/classes $(find app/src -name '*.java')
"$BT/d8" --lib "$AJ" --output build/dex $(find build/classes -name '*.class')
"$BT/aapt2" compile --dir app/res -o build/res.zip
"$BT/aapt2" link -o build/unsigned.apk -I "$AJ" --manifest app/AndroidManifest.xml build/res.zip --min-sdk-version 26 --target-sdk-version 34
cd build && zip -q unsigned.apk -j dex/classes.dex && cd ..
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk
# 首次构建生成你自己的签名（密码请自行修改，不要提交 keystore）
if [ ! -f keystore.jks ]; then
  keytool -genkeypair -keystore keystore.jks -alias xindongxiaowo -keyalg RSA -keysize 2048 -validity 3650 -storepass change-me -keypass change-me -dname "CN=Xindong Xiaowo"
fi
"$BT/apksigner" sign --ks keystore.jks --ks-pass pass:change-me --key-pass pass:change-me --out xindong-xiaowo.apk build/aligned.apk
echo "已生成 xindong-xiaowo.apk"
