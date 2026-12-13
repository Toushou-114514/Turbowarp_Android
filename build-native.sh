#!/usr/bin/env bash
# Native (Android/bionic) hand build for Turbowarp Android with Material Components.
# aapt2 (Termux arm64) -> javac -> d8 -> zipalign -> apksigner
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
ENV="$ROOT/.env.sh"
[ -f "$ENV" ] && . "$ENV"

AAPT2="${AAPT2:-$HOME/tools/aapt2w}"
BT="${BT:-$PREFIX/extensions/android-buildtools/bin}"
D8JAR="${D8JAR:-$HOME/code/accelbox/build/android-14/lib/d8.jar}"
ANDROID_JAR="${ANDROID_JAR:-$HOME/android.jar}"
APKSIGNER_JAR="${APKSIGNER_JAR:-$PREFIX/extensions/android-buildtools/share/java/apksigner.jar}"
VENDOR="${VENDOR:-$ROOT/.deps}"
OUT="$ROOT/build"
KS="$ROOT/tw-release.jks"

command -v javac >/dev/null || { echo "javac not found" >&2; exit 1; }
[ -f "$AAPT2" ] || { echo "aapt2 not found: $AAPT2" >&2; exit 1; }
[ -f "$VENDOR/vendor_packages.txt" ] || { echo "deps not fetched; run tools/fetch_deps.py" >&2; exit 1; }

rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/classes" "$OUT/dex"

echo "== [1/6] aapt2 compile (app res)"
"$AAPT2" compile --dir "$ROOT/res" -o "$OUT/app-res.zip"

# Refuse to package an APK with missing critical editor resources.
for required in \
  assets/www/index.html \
  assets/www/tw-android.js \
  assets/fonts/sans.ttf \
  assets/fonts/serif.ttf \
  assets/fonts/round.ttf \
  assets/www/ext/lab/text.js \
  assets/www/ext/lab/video-sprites.js \
  assets/www/ext/turboloader/audiostream.js \
  assets/www/ext/meow.mp3 \
  assets/www/ext/generated-metadata/extensions-v0.json; do
  [ -s "$ROOT/$required" ] || { echo "missing or empty asset: $required" >&2; exit 1; }
done

echo "== [2/6] aapt2 link (app + Material AAR resources)"
RES_ARGS=()
while IFS= read -r zip; do RES_ARGS+=(-R "$zip"); done < <(find "$VENDOR/libres" -name '*.zip' | sort)
PKGS="$(cat "$VENDOR/vendor_packages.txt")"
"$AAPT2" link \
  -o "$OUT/base.apk" \
  -I "$ANDROID_JAR" \
  --manifest "$ROOT/AndroidManifest.xml" \
  --java "$OUT/gen" \
  --min-sdk-version 24 \
  --target-sdk-version 34 \
  --version-code 3 \
  --version-name 1.1.1 \
  --auto-add-overlay \
  --extra-packages "$PKGS" \
  "${RES_ARGS[@]}" \
  "$OUT/app-res.zip" \
  -A "$ROOT/assets"

echo "== [3/6] javac"
# javac @argfile cannot handle paths containing spaces; use paths relative to ROOT.
( cd "$ROOT" && { find src build/gen -name '*.java'; } > build/sources.txt )
JARS="$(paste -sd: "$VENDOR/vendor_jars.txt")"
rm -rf "$OUT/classes"
mkdir -p "$OUT/classes"
if ! ( cd "$ROOT" && javac -nowarn -Xlint:-options -encoding UTF-8 -source 8 -target 8 \
  -classpath "$ANDROID_JAR:$JARS" \
  -d build/classes @build/sources.txt ); then
  echo "javac failed" >&2
  exit 1
fi
[ -f "$OUT/classes/app/turbowarp/android/MainActivity.class" ] || { echo "javac produced no classes" >&2; exit 1; }

echo "== [4/6] d8"
# d8 @argfile cannot handle spaces either; use relative paths from ROOT.
( cd "$ROOT" && find build/classes -name '*.class' > build/classes.txt )
( cd "$ROOT" && sed "s#^$ROOT/##" "$VENDOR/vendor_jars.txt" > build/jars.txt )
( cd "$ROOT" && java -cp "$D8JAR" com.android.tools.r8.D8 \
  --min-api 24 --lib "$ANDROID_JAR" --output build/dex --release \
  @build/classes.txt @build/jars.txt )

echo "== [5/6] package dex"
cd "$OUT/dex"
python3 - "$OUT/base.apk" "$OUT/dex" <<'PY'
import os, sys, zipfile
apk, dexdir = sys.argv[1], sys.argv[2]
with zipfile.ZipFile(apk, 'a', zipfile.ZIP_DEFLATED) as z:
    for name in sorted(os.listdir(dexdir)):
        if name.endswith('.dex'):
            z.write(os.path.join(dexdir, name), name)
PY
cd "$ROOT"
"$BT/zipalign" -f 4 "$OUT/base.apk" "$OUT/aligned.apk"

echo "== [6/6] sign"
if [ ! -f "$KS" ]; then
  keytool -genkeypair -keystore "$KS" -alias tw -storepass turbowarp \
    -keypass turbowarp -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Turbowarp Android, O=TW, C=CN" >/dev/null 2>&1
fi
java -jar "$APKSIGNER_JAR" sign --ks "$KS" --ks-pass pass:turbowarp --key-pass pass:turbowarp \
  --out "$OUT/turbowarp_android.apk" "$OUT/aligned.apk"
java -jar "$APKSIGNER_JAR" verify --print-certs "$OUT/turbowarp_android.apk" | head -4
ls -lh "$OUT/turbowarp_android.apk"
echo "BUILD OK"
