#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
SDK="${ANDROID_SDK_ROOT:-/Users/bytedance/Library/Android/sdk}"
JDK="${PROBE_JAVA_HOME:-/Applications/Android Studio.app/Contents/jbr/Contents/Home}"
BT="$SDK/build-tools/35.0.0"
ANDROID_JAR="$SDK/platforms/android-28/android.jar"
export JAVA_HOME="$JDK"
export PATH="$JDK/bin:$PATH"
rm -rf build/classes build/gen build/dex build/tests
mkdir -p build/classes build/gen build/dex build/tests
"$BT/aapt" package -f -m -M AndroidManifest.xml -S res -I "$ANDROID_JAR" -J build/gen -F build/resources.apk
find src build/gen -name '*.java' > build/sources.txt
javac -encoding UTF-8 -source 8 -target 8 -classpath "$ANDROID_JAR" -d build/classes @build/sources.txt
javac -encoding UTF-8 -classpath build/classes -d build/tests tests/*.java
java -classpath build/classes:build/tests TimerEngineTest
java -classpath build/classes:build/tests GuardPolicyTest
java -classpath build/classes:build/tests PinCryptoTest
java -classpath build/classes:build/tests KidTimeModelTest
java -classpath build/classes:build/tests BadgePresentationTest
java -classpath build/classes:build/tests PauseRecoveryTest
java -classpath build/classes:build/tests LockScopeTest
jar cf build/classes.jar -C build/classes .
"$BT/d8" --min-api 26 --lib "$ANDROID_JAR" --output build/dex build/classes.jar
cp build/resources.apk build/unaligned.apk
(cd build/dex && zip -q -u ../unaligned.apk classes.dex)
"$BT/zipalign" -f 4 build/unaligned.apk build/aligned.apk
if [ ! -f build/test.keystore ]; then
    keytool -genkeypair -keystore build/test.keystore -storepass android -keypass android -alias test -keyalg RSA -keysize 2048 -validity 3650 -dname 'CN=TV Time Probe Test'
fi
"$BT/apksigner" sign --ks build/test.keystore --ks-key-alias test --ks-pass pass:android --key-pass pass:android --out build/tv-time-probe.apk build/aligned.apk
"$BT/apksigner" verify build/tv-time-probe.apk
echo "APK: $(pwd)/build/tv-time-probe.apk"
