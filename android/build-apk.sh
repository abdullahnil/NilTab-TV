#!/bin/bash
# NilTab TV APK'sını Gradle olmadan derler: aapt2 → javac (Java'nın içindeki derleyici) → d8 → zipalign → apksigner
#   ./android/build-apk.sh            → android/build/NilTab-TV.apk
# Gerekenler: Android SDK (ANDROID_HOME, varsayılan ~/Android/Sdk; platform android-36.1, build-tools), Java 17+.
# İmza anahtarı depoda değil: $NILTAB_ANAHTAR (varsayılan ~/.local/share/niltab-tv/imza.jks); yoksa oluşturulur.
# Aynı anahtarla imzalanan yeni sürümler TV'de eskisinin üzerine kurulur.
set -euo pipefail
cd "$(dirname "$(readlink -f "$0")")"
SDK="${ANDROID_HOME:-$HOME/Android/Sdk}"
PLATFORM="$(ls -d "$SDK"/platforms/android-* | sort -V | tail -1)"
BT="$(ls -d "$SDK"/build-tools/* | sort -V | tail -1)"
ANDROID_JAR="$PLATFORM/android.jar"
ANAHTAR="${NILTAB_ANAHTAR:-$HOME/.local/share/niltab-tv/imza.jks}"
IS=build
rm -rf "$IS"; mkdir -p "$IS"/{derlenmis,siniflar,assets,dex}

# Sayfa: bir üst klasördeki web dosyaları APK'ya gömülür
cp ../index.html ../tv.css ../tv.js ../niltablogo.png "$IS/assets/"

"$BT/aapt2" compile --dir res -o "$IS/derlenmis/"
"$BT/aapt2" link -o "$IS/ham.apk" -I "$ANDROID_JAR" --manifest AndroidManifest.xml \
  -A "$IS/assets" --java "$IS/gen" "$IS"/derlenmis/*.flat --auto-add-overlay

java --module jdk.compiler/com.sun.tools.javac.Main -nowarn -encoding UTF-8 -source 11 -target 11 \
  -classpath "$ANDROID_JAR" -d "$IS/siniflar" $(find src "$IS/gen" -name '*.java') 2>&1 | grep -v "warning:" || true
[ -n "$(find "$IS/siniflar" -name '*.class')" ] || { echo "Java derlemesi başarısız"; exit 1; }
"$BT/d8" --lib "$ANDROID_JAR" --min-api 23 --release --output "$IS/dex" $(find "$IS/siniflar" -name '*.class')

cp "$IS/ham.apk" "$IS/imzasiz.apk"
(cd "$IS/dex" && zip -q -j ../imzasiz.apk classes.dex)
"$BT/zipalign" -f -p 4 "$IS/imzasiz.apk" "$IS/hizali.apk"

if [ ! -f "$ANAHTAR" ]; then
  mkdir -p "$(dirname "$ANAHTAR")"
  PAROLA="$(head -c 24 /dev/urandom | base64 | tr -dc 'A-Za-z0-9' | head -c 20)"
  keytool -genkeypair -keystore "$ANAHTAR" -alias niltab -keyalg RSA -keysize 3072 -validity 10000 \
    -storepass "$PAROLA" -keypass "$PAROLA" -dname "CN=NilTab TV" >/dev/null 2>&1
  printf '%s' "$PAROLA" > "$ANAHTAR.parola"; chmod 600 "$ANAHTAR" "$ANAHTAR.parola"
  echo "Yeni imza anahtarı: $ANAHTAR (parolası yanında, .parola dosyasında). Yedekle; kaybolursa güncellemeler eskisinin üzerine kurulamaz."
fi
"$BT/apksigner" sign --ks "$ANAHTAR" --ks-key-alias niltab --ks-pass "file:$ANAHTAR.parola" \
  --out "$IS/NilTab-TV.apk" "$IS/hizali.apk"
"$BT/apksigner" verify "$IS/NilTab-TV.apk"
ls -la "$IS/NilTab-TV.apk"
