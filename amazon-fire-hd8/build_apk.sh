#!/usr/bin/env bash
set -euo pipefail

DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
IMAGE_NAME="tanen-firehd8-sdk:api28"

if ! docker image inspect "$IMAGE_NAME" >/dev/null 2>&1; then
    echo "[1/3] Building cached Android API 28 + Multi-ABI Conscrypt SDK image ($IMAGE_NAME)..."
    docker build -f "$DIR/Dockerfile.sdk" -t "$IMAGE_NAME" "$DIR"
fi

echo "[2/3] Generating Fire HD 8 launcher icons (incl. tvdpi 64px) & CA bundle..."
python3 "$DIR/generate_assets.py"

echo "[3/3] Compiling & packaging TanenFireHD8.apk (minSdk=22, targetSdk=28, armeabi-v7a + arm64-v8a)..."
docker run --rm -u "$(id -u):$(id -g)" -e HOME=/tmp -v "$DIR:/work" -w /work "$IMAGE_NAME" bash -c '
set -euo pipefail
rm -rf build
mkdir -p build/gen build/classes build/apk_stage/lib/armeabi-v7a build/apk_stage/lib/arm64-v8a keystore

BT=/opt/sdk/build-tools
AJ=/opt/sdk/android-28/android.jar
CON_JAR=/opt/sdk/conscrypt/classes.jar
CON_SO_32=/opt/sdk/conscrypt/lib/armeabi-v7a/libconscrypt_jni.so
CON_SO_64=/opt/sdk/conscrypt/lib/arm64-v8a/libconscrypt_jni.so

$BT/aapt package -f -m -J build/gen -S res -M AndroidManifest.xml -I "$AJ"

find build/gen src -name "*.java" > build/sources.list
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$AJ" -cp "$CON_JAR" -d build/classes @build/sources.list

jar cf build/app.jar -C build/classes .
$BT/dx --dex --min-sdk-version=22 --output=build/apk_stage/classes.dex build/app.jar "$CON_JAR"

cp "$CON_SO_32" build/apk_stage/lib/armeabi-v7a/libconscrypt_jni.so
cp "$CON_SO_64" build/apk_stage/lib/arm64-v8a/libconscrypt_jni.so
$BT/aapt package -f -M AndroidManifest.xml -S res -I "$AJ" -F build/unsigned.apk

(cd build/apk_stage && zip -q -0 -r ../unsigned.apk classes.dex lib)
$BT/zipalign -f -p 4 build/unsigned.apk build/aligned.apk

KS=/work/keystore/upload-keystore.jks
KP=/work/keystore/keystore.properties
if [ ! -f "$KS" ] || [ ! -f "$KP" ]; then
    rm -f "$KS" "$KP"
    PW=$(python3 -c "import secrets,string; a=string.ascii_letters+string.digits; print(\"\".join(secrets.choice(a) for _ in range(32)))")
    cat > "$KP" <<EOF
storeFile=keystore/upload-keystore.jks
keyAlias=tanen-upload
storePassword=$PW
keyPassword=$PW
EOF
    chmod 600 "$KP"
    keytool -genkeypair -noprompt -keystore "$KS" \
        -storetype JKS -storepass "$PW" -alias tanen-upload -keypass "$PW" \
        -keyalg RSA -keysize 4096 -sigalg SHA256withRSA -validity 10000 \
        -dname "CN=Tanen FireHD8,O=Tanen,C=DE"
    chmod 600 "$KS"
else
    PW=$(python3 -c "
for line in open(\"$KP\"):
    if line.startswith(\"storePassword=\"):
        print(line.split(\"=\",1)[1].strip()); break
")
fi

java -jar $BT/lib/apksigner.jar sign \
    --ks "$KS" --ks-pass "pass:$PW" --ks-key-alias tanen-upload --key-pass "pass:$PW" \
    --min-sdk-version 22 --v1-signing-enabled true --v2-signing-enabled true \
    --out /work/TanenFireHD8.apk build/aligned.apk

rm -rf build
ls -lh /work/TanenFireHD8.apk
'
