#!/usr/bin/env bash
# LinkVPN 构建（含 16KB 页对齐）：AGP 7.2.1 不做 16KB zipalign，需 post-step
# 用法: bash build-linkvpn.sh [flavorVariant]  默认 metaDebug
set -eu
cd "$(dirname "$0")"
VARIANT="${1:-metaDebug}"
export JAVA_HOME="$HOME/Android/jdk-11" ANDROID_HOME="$HOME/Android" ANDROID_SDK_ROOT="$HOME/Android"
export PATH="$JAVA_HOME/bin:$HOME/tools/go/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmake/3.22.1/bin:$PATH"
# libclash.so 16KB LOAD 对齐：kr328 golang plugin 1.0.4 硬编码 -ldflags "-s -w"（GOFLAGS 无效），
# 但未设 CGO_LDFLAGS → 经此外链 flag 注入；libbridge 的 flag 已在 core/src/main/cpp/CMakeLists.txt
export CGO_LDFLAGS='-Wl,-z,max-page-size=16384'
./gradlew "assemble${VARIANT^}" --console=plain
case "$VARIANT" in
  *Debug) bt=debug; fl="${VARIANT%Debug}" ;;
  *Release) bt=release; fl="${VARIANT%Release}" ;;
  *) echo "bad variant"; exit 1 ;;
esac
APK=$(find "app/build/outputs/apk/$fl/$bt" -name '*universal*.apk' | head -1)
OUT="${APK%.apk}-16k.apk"
"$ANDROID_HOME/build-tools/34.0.0/zipalign" -f -p 4 "$APK" "$OUT"
# zipalign 在签名后做会破坏 v2 签名 → 重签；release 必须用 release 密钥（signing.properties），
# 否则最终包落 debug 证书（曾发生：-16k release 包 CN=Android Debug）
if [[ "$VARIANT" == *Release ]]; then
  KS=$(grep '^keystore.path=' signing.properties | cut -d= -f2-)
  KP=$(grep '^keystore.password=' signing.properties | cut -d= -f2-)
  AL=$(grep '^key.alias=' signing.properties | cut -d= -f2-)
  KP2=$(grep '^key.password=' signing.properties | cut -d= -f2-)
  case "$KS" in /*) ;; *) KS="$PWD/$KS" ;; esac
  "$ANDROID_HOME/build-tools/34.0.0/apksigner" sign --ks "$KS" \
    --ks-pass pass:"$KP" --ks-key-alias "$AL" --key-pass pass:"$KP2" "$OUT"
else
  "$ANDROID_HOME/build-tools/34.0.0/apksigner" sign --ks "$HOME/.android/debug.keystore" \
    --ks-pass pass:android --key-pass pass:android --ks-key-alias androiddebugkey "$OUT"
fi
"$ANDROID_HOME/build-tools/34.0.0/zipalign" -c -p 4 "$OUT" && echo "16KB ALIGNED OK: $OUT"
