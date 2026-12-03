---
name: tanen-build-and-test
description: >-
  Use this skill to build any of the three Tanen Android variants (universal, amazon-fire-hd8, motorola-et1),
  verify Google Play compliance (APK/AAB signatures, 16 KB alignment), visually test live Android screens over ADB,
  or regenerate Google Play Console store graphics.
---

# Tanen Android Build, Verification & Play Store Workflow

## 1. Build All Editions (Reproducible Docker SDK)

Run from the repository root (`Tanen_APP` or `tanen-android`):

1. **Universal (Android 5.0–17+, API 21–36, APK + Play Store AAB):**
   ```bash
   cd universal && ./build_universal.sh
   ```
   Produces `universal/dist/TanenUniversal-v1.0.0.apk`, `universal/dist/TanenPlayStore-v1.0.0.aab`, and `universal/dist/play-store-icon-512.png`, and verifies `zipalign -c -P 16 4`, `apksigner` (RSA-4096 v1/v2/v3), `bundletool validate`, and `jarsigner`.

2. **Amazon Fire HD 8 (API 22–28):**
   ```bash
   cd amazon-fire-hd8 && ./build_apk.sh
   ```

3. **Motorola / Zebra ET1 (Android 4.1.1 / API 16, Dalvik 035 DEX):**
   ```bash
   cd motorola-et1 && ./build_apk.sh
   ```

> Keystores (`keystore/`) are auto-generated locally and gitignored. Never commit `*.jks` or `keystore.properties`.

## 2. Live Device Verification Checklist

Locate ADB (`tools/platform-tools/adb` if present, otherwise system `adb`):

```bash
ADB=./tools/platform-tools/adb
$ADB devices -l
$ADB install -r universal/dist/TanenUniversal-v1.0.0.apk
$ADB shell "logcat -c; am force-stop eu.tanen.app; am start -n eu.tanen.app/.MainActivity"
sleep 4
$ADB shell "logcat -d -s TanenTLS:* TanenVault:* AndroidRuntime:E"
```

- Confirm `TanenTLS` reports Conscrypt readiness with zero `AndroidRuntime:E` crashes.
- Capture real rendered screens (`$ADB exec-out screencap -p > /tmp/screen.png`) and visually inspect them across **AR (RTL)**, **EN**, and **DE** in both Portrait and Landscape (`user_rotation 1`, then restore `0`).
- Verify `WeightPanel` shows `ScrollView scrollable="false"` (fits in one screen), crisp RTL/BiDi unit order (`كجم 32.19` / `32.19 kg`), no `C°` reversal, and zero `...` ellipses on any button.
- Do **not** create or delete real inspection records on production accounts.

## 3. Regenerate Google Play Store Assets

```bash
TANEN_BRAIN_DIR=.conversation-archive/e4d9b5ac-3ea5-4fe4-95b0-f84dbc190880 \
TANEN_ICON_SRC=universal/dist/play-store-icon-512.png \
python3 play-store-assets/generate_play_store_assets.py
```

Validates `1024×500` 24-bit `RGB` Feature Graphics (EN/AR/DE, zero alpha, zero font tofu boxes) and `<= 2.0` aspect-ratio `RGB` phone/tablet screenshots.
