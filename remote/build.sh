#!/bin/bash
set -eu
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/build-tools/35.0.0:$PATH"
jar="$ANDROID_HOME/platforms/android-35/android.jar"
mkdir -p out/classes
mkdir -p out/tests
javac --release 8 -d out/tests ../src/com/homestead/launcher/Wire.java src/Keys.java tests/Test.java
java -ea -cp out/tests com.homestead.launcher.Test
javac --release 8 -classpath "$jar" -d out/classes src/*.java ../src/com/homestead/launcher/{AdbCrypto,AdbConnection,Wire}.java
d8 --min-api 24 --lib "$jar" --output out $(find out/classes -name '*.class')
aapt package -f -M AndroidManifest.xml -I "$jar" -F out/base.apk
(cd out && zip -q base.apk classes.dex)
zipalign -f 4 out/base.apk out/aligned.apk
key="${KEYSTORE:-$HOME/.relay-debug.jks}"
test -f "$key" || keytool -genkeypair -alias relay -keyalg RSA -keystore "$key" -storepass android -keypass android -dname CN=Relay -validity 10000
apksigner sign --ks "$key" --ks-pass pass:android --out Relay.apk out/aligned.apk
apksigner verify Relay.apk
