#!/data/data/com.termux/files/usr/bin/bash
set -e

ANDROID_JAR="/data/data/com.termux/files/home/RavenRock/android.jar"
rm -rf build/*
mkdir -p build/res build/obj build/dex

aapt2 compile --dir res -o build/res.zip
aapt2 link -o build/unsigned.apk \
    -I "$ANDROID_JAR" \
    --manifest AndroidManifest.xml \
    --java build/obj \
    build/res.zip

javac -source 1.8 -target 1.8 \
    -classpath "$ANDROID_JAR" \
    -d build/obj \
    $(find build/obj -name "R.java") \
    src/com/ravenrock/keyboard/*.java

d8 --min-api 23 --lib "$ANDROID_JAR" --output build/dex $(find build/obj -name "*.class")

cd build/dex
zip -uj ../unsigned.apk classes.dex
cd ../..

zipalign -f 4 build/unsigned.apk build/aligned.apk

if [ ! -f debug.keystore ]; then
    keytool -genkey -v -keystore debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=RavenRock,O=RavenRock,C=US"
fi

apksigner sign --ks debug.keystore --ks-pass pass:android --out RavenRock.apk build/aligned.apk
echo "Готово! APK собран: ~/RavenRock/RavenRock.apk"
