#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
export JAVA_HOME="$PWD/toolchain/jdk-17.0.21.1+2"
BT="$PWD/toolchain/sdk/build-tools/34.0.0"
AJAR="$PWD/toolchain/sdk/platforms/android-34/android.jar"
export PATH="$JAVA_HOME/bin:$BT:$PATH"

rm -rf build && mkdir -p build/compiled build/classes build/dex
aapt2 compile --dir res -o build/compiled/res.zip
aapt2 link -o build/unsigned.apk -I "$AJAR" --manifest AndroidManifest.xml \
  --java build/gen build/compiled/res.zip
mkdir -p build/gen
javac -encoding UTF-8 -source 17 -target 17 -classpath "$AJAR" -d build/classes \
  src/com/exe/agentapp/*.java
# d8 needs classes jar
(cd build/classes && jar cf ../classes.jar .)
d8 --lib "$AJAR" --min-api 26 --output build/dex build/classes.jar
cp build/unsigned.apk build/with-dex.apk
(cd build/dex && zip -q ../with-dex.apk classes.dex)
zipalign -f -p 4 build/with-dex.apk build/aligned.apk
: "${KEYSTORE_PASS:?KEYSTORE_PASS 환경변수를 설정하세요}"
if [ ! -f debug.keystore ]; then
  keytool -genkeypair -keystore debug.keystore -storepass "$KEYSTORE_PASS" -keypass "$KEYSTORE_PASS" \
    -alias agentapp -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Saessak Agent, O=exe, C=KR"
fi
apksigner sign --ks debug.keystore --ks-pass "pass:$KEYSTORE_PASS" --key-pass "pass:$KEYSTORE_PASS" \
  --out saessak-agent.apk build/aligned.apk
apksigner verify --verbose saessak-agent.apk
aapt2 dump badging saessak-agent.apk | head -5
ls -lh saessak-agent.apk
