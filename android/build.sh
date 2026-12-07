#!/usr/bin/env bash
# 不依赖 Gradle，直接用 Android 构建工具生成 APK。
# Ubuntu/Debian 上先安装：sudo apt install aapt dalvik-exchange zipalign apksigner android-sdk-platform-23 default-jdk
set -euo pipefail
cd "$(dirname "$0")"

ANDROID_JAR=${ANDROID_JAR:-$(ls -d /usr/lib/android-sdk/platforms/android-*/android.jar | sort -V | tail -1)}
KEYSTORE=${KEYSTORE:-$HOME/.android/clockwallpaper.jks}
KS_PASS=${KS_PASS:-clockwallpaper}
DX=$(command -v dx || command -v dalvik-exchange)
OUT=build

rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes"

echo "==> 编译资源"
aapt package -f -m -J "$OUT/gen" -M AndroidManifest.xml -S res -I "$ANDROID_JAR" \
  --min-sdk-version 21 --target-sdk-version 34 -F "$OUT/app.unsigned.apk"

echo "==> 编译 Java"
javac -nowarn -Xlint:-options -source 8 -target 8 -encoding UTF-8 \
  -bootclasspath "$ANDROID_JAR" -d "$OUT/classes" $(find src "$OUT/gen" -name '*.java')

echo "==> 转换为 dex"
"$DX" --dex --min-sdk-version=21 --output="$OUT/classes.dex" "$OUT/classes"
(cd "$OUT" && aapt add app.unsigned.apk classes.dex >/dev/null)

echo "==> 对齐并签名"
zipalign -f -p 4 "$OUT/app.unsigned.apk" "$OUT/app.aligned.apk"
if [ ! -f "$KEYSTORE" ]; then
  mkdir -p "$(dirname "$KEYSTORE")"
  keytool -genkeypair -keystore "$KEYSTORE" -storepass "$KS_PASS" -keypass "$KS_PASS" \
    -alias clock -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Clock Wallpaper" >/dev/null 2>&1
  echo "   已生成签名密钥：$KEYSTORE（以后更新 App 要用同一个密钥，请保存好）"
fi
apksigner sign --ks "$KEYSTORE" --ks-pass "pass:$KS_PASS" --ks-key-alias clock \
  --min-sdk-version 21 --out "$OUT/ClockWallpaper.apk" "$OUT/app.aligned.apk"
apksigner verify --print-certs "$OUT/ClockWallpaper.apk" | head -1
echo "==> 完成：$OUT/ClockWallpaper.apk"
