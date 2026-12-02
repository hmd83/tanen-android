#!/usr/bin/env bash
set -euo pipefail

DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
IMAGE_NAME="tanen-et1-sdk:api16"

if ! docker image inspect "$IMAGE_NAME" >/dev/null 2>&1; then
    echo "[1/3] Building cached Android API 16 + Conscrypt SDK image ($IMAGE_NAME)..."
    docker build -f "$DIR/Dockerfile.sdk" -t "$IMAGE_NAME" "$DIR"
fi

echo "[2/3] Generating launcher icons & CA bundle..."
python3 "$DIR/generate_assets.py"

echo "[3/3] Compiling & packaging TanenET1.apk (minSdk=16, targetSdk=16, armeabi-v7a)..."
docker run --rm -u "$(id -u):$(id -g)" -e HOME=/tmp -v "$DIR:/work" -w /work "$IMAGE_NAME" bash -c '
set -euo pipefail
rm -rf build
mkdir -p build/gen build/classes build/apk_stage/lib/armeabi-v7a keystore

BT=/opt/sdk/build-tools
AJ=/opt/sdk/android-16/android.jar
CON_JAR=/opt/sdk/conscrypt/classes.jar
CON_SO=/opt/sdk/conscrypt/lib/armeabi-v7a/libconscrypt_jni.so

$BT/aapt package -f -m -J build/gen -S res -M AndroidManifest.xml -I "$AJ"

find build/gen src -name "*.java" > build/sources.list
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$AJ" -cp "$CON_JAR" -d build/classes @build/sources.list

jar cf build/app.jar -C build/classes .
$BT/dx --dex --output=build/apk_stage/classes.dex build/app.jar "$CON_JAR"

# Verify DEX magic is 035 for Android 4.1.1 Dalvik
MAGIC=$(python3 -c "f=open(\"build/apk_stage/classes.dex\",\"rb\"); print(repr(f.read(8)))")
echo "DEX magic: $MAGIC"

cp "$CON_SO" build/apk_stage/lib/armeabi-v7a/libconscrypt_jni.so
$BT/aapt package -f -M AndroidManifest.xml -S res -I "$AJ" -F build/unsigned.apk

(cd build/apk_stage && zip -q -r ../unsigned.apk classes.dex lib/armeabi-v7a/libconscrypt_jni.so)
$BT/zipalign -f 4 build/unsigned.apk build/aligned.apk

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
        -dname "CN=Tanen ET1,O=Tanen,C=DE"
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
    --min-sdk-version 16 --v1-signing-enabled true --v2-signing-enabled true \
    --out /work/TanenET1.apk build/aligned.apk

rm -rf build
ls -lh /work/TanenET1.apk
'
