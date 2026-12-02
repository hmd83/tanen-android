#!/usr/bin/env bash
set -euo pipefail

DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
IMAGE_NAME="tanen-universal-sdk:api36"

if ! docker image inspect "$IMAGE_NAME" >/dev/null 2>&1; then
    echo "[1/4] Building cached Android API 36 + Conscrypt 2.10 + Bundletool SDK image..."
    docker build -f "$DIR/Dockerfile.sdk" -t "$IMAGE_NAME" "$DIR"
fi

echo "[2/4] Generating adaptive/legacy launcher icons, Play Store 512px icon, and 2026 CA bundle..."
python3 "$DIR/generate_assets.py"

echo "[3/4] Compiling resources, Java (API 21..36), 4-ABI Universal APK, and Play Store AAB..."
docker run --rm -u "$(id -u):$(id -g)" -e HOME=/tmp -v "$DIR:/work" -w /work "$IMAGE_NAME" bash -c '
set -euo pipefail
rm -rf build
mkdir -p build/gen build/classes build/dex build/apk_stage/lib build/aab_stage dist keystore

BT=/opt/sdk/build-tools
AJ=/opt/sdk/android-36/android.jar
CON_JAR=/opt/sdk/conscrypt/classes.jar
BT_JAR=/opt/sdk/bundletool.jar

# 0. Ensure 4096-bit upload keystore exists outside git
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
        -dname "CN=Tanen Upload Key,O=Tanen,C=DE"
    chmod 600 "$KS"
else
    PW=$(python3 -c "
for line in open(\"$KP\"):
    if line.startswith(\"storePassword=\"):
        print(line.split(\"=\",1)[1].strip()); break
")
fi

# 1. Compile Android resources once with aapt2
$BT/aapt2 compile --dir res -o build/compiled_res.zip

# 2. Link binary APK base + proto AAB base
$BT/aapt2 link -o build/base_unsigned.apk -I "$AJ" \
    --manifest AndroidManifest.xml \
    -R build/compiled_res.zip \
    --auto-add-overlay \
    --java build/gen

$BT/aapt2 link --proto-format -o build/linked_proto.apk -I "$AJ" \
    --manifest AndroidManifest.xml \
    -R build/compiled_res.zip \
    --auto-add-overlay

# 3. Compile Java 8 bytecode -> DEX (minApi=21)
find build/gen src -name "*.java" > build/sources.list
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$AJ" -cp "$CON_JAR" -d build/classes @build/sources.list
jar cf build/app.jar -C build/classes .
$BT/d8 --release --min-api 21 --lib "$AJ" --output build/dex build/app.jar "$CON_JAR"

# 4. Assemble & sign Universal 4-ABI APK with 16 KB page alignment
cp build/dex/*.dex build/apk_stage/
for abi in arm64-v8a armeabi-v7a x86 x86_64; do
    mkdir -p "build/apk_stage/lib/$abi"
    cp "/opt/sdk/conscrypt/lib/$abi/libconscrypt_jni.so" "build/apk_stage/lib/$abi/libconscrypt_jni.so"
done

(cd build/apk_stage && zip -q -0 -r ../base_unsigned.apk classes*.dex lib)
$BT/zipalign -P 16 -f 4 build/base_unsigned.apk build/universal_aligned.apk

java -jar $BT/lib/apksigner.jar sign \
    --ks "$KS" --ks-pass "pass:$PW" --ks-key-alias tanen-upload --key-pass "pass:$PW" \
    --min-sdk-version 21 \
    --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
    --out /work/dist/TanenUniversal-v1.0.0.apk build/universal_aligned.apk

# 5. Assemble & sign Play Store App Bundle (.aab)
unzip -qo build/linked_proto.apk -d build/aab_stage
mkdir -p build/aab_stage/manifest build/aab_stage/dex build/aab_stage/lib
mv build/aab_stage/AndroidManifest.xml build/aab_stage/manifest/AndroidManifest.xml
cp build/dex/*.dex build/aab_stage/dex/
cp -r /opt/sdk/conscrypt/lib/* build/aab_stage/lib/

(cd build/aab_stage && zip -q -r ../base_module.zip .)
rm -f /work/dist/TanenPlayStore-v1.0.0.aab
java -jar "$BT_JAR" build-bundle \
    --modules=build/base_module.zip \
    --output=/work/dist/TanenPlayStore-v1.0.0.aab

jarsigner -keystore "$KS" -storepass "$PW" -keypass "$PW" \
    -sigalg SHA256withRSA -digestalg SHA-256 \
    /work/dist/TanenPlayStore-v1.0.0.aab tanen-upload >/dev/null

echo "[4/4] Verifying Universal APK, AAB, signatures, and 16 KB page alignment..."
echo "--- Badging ---"
$BT/aapt2 dump badging /work/dist/TanenUniversal-v1.0.0.apk | grep -E "package:|sdkVersion:|targetSdkVersion:|native-code:"
echo "--- APK 16KB Zipalign Check ---"
$BT/zipalign -c -P 16 4 /work/dist/TanenUniversal-v1.0.0.apk
echo "--- APK Signature Verify ---"
java -jar $BT/lib/apksigner.jar verify --verbose --print-certs /work/dist/TanenUniversal-v1.0.0.apk | grep -E "Verifies|Verified using|Signer #1"
echo "--- Bundletool AAB Validation ---"
java -jar "$BT_JAR" validate --bundle=/work/dist/TanenPlayStore-v1.0.0.aab
echo "--- AAB Jarsigner Verify ---"
jarsigner -verify /work/dist/TanenPlayStore-v1.0.0.aab
echo "--- Bundletool Universal Derived APK 16KB Check ---"
java -jar "$BT_JAR" build-apks --bundle=/work/dist/TanenPlayStore-v1.0.0.aab --output=build/test_play.apks --mode=universal \
    --ks="$KS" --ks-pass="pass:$PW" --ks-key-alias=tanen-upload --key-pass="pass:$PW"
unzip -qo build/test_play.apks universal.apk -d build
$BT/zipalign -c -P 16 4 build/universal.apk
echo "--- Play Store Distribution Artifacts ---"
ls -lh /work/dist/

rm -rf build
'
