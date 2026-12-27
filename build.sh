set -e
export JAVA_HOME=$HOME/workspace/.tools/jdk-21.0.13.1+2
export PATH=$JAVA_HOME/bin:$PATH
BT=$HOME/workspace/glitch-ios-emulator/tools/android-sdk/build-tools/34.0.0
AJ=$HOME/workspace/glitch-ios-emulator/tools/android-sdk/platforms/android-34/android.jar
P=$HOME/workspace/glitchai-agent
OUT=${OUT:-$HOME/workspace/your_files/glitchai-agent-v12.0-FINAL.apk}
cd $P
rm -rf build && mkdir -p build/compiled build/classes build/dex build/gen
$BT/aapt2 compile --dir res -o build/compiled/res.zip
$BT/aapt2 link -o build/unsigned.apk -I $AJ --manifest AndroidManifest.xml build/compiled/res.zip
CP=$AJ:libs/litertlm-android-0.13.1.jar:libs/kotlin-stdlib-2.2.21.jar:libs/kotlinx-coroutines-android-1.9.0.jar:libs/kotlinx-coroutines-core-jvm-1.9.0.jar:libs/gson-2.13.2.jar:libs/annotations-13.0.jar
javac -encoding UTF-8 -source 17 -target 17 -cp $CP -d build/classes src/com/glitchx/glitchai/*.java
java -cp $HOME/workspace/.tools/r8-9.6.3.jar com.android.tools.r8.D8 --lib $AJ --min-api 29 --output build/dex build/classes/com/glitchx/glitchai/*.class libs/litertlm-android-0.13.1.jar libs/kotlin-stdlib-2.2.21.jar libs/kotlinx-coroutines-android-1.9.0.jar libs/kotlinx-coroutines-core-jvm-1.9.0.jar libs/gson-2.13.2.jar libs/annotations-13.0.jar
cd build
cp unsigned.apk final-unsigned.apk
zip -j -q final-unsigned.apk dex/classes.dex
mkdir -p lib/arm64-v8a
cp $P/jni/arm64-v8a/liblitertlm_jni.so $P/jni/arm64-v8a/libLiteRt.so $P/jni/arm64-v8a/libLiteRtClGlAccelerator.so lib/arm64-v8a/
zip -q -0 final-unsigned.apk lib/arm64-v8a/liblitertlm_jni.so lib/arm64-v8a/libLiteRt.so lib/arm64-v8a/libLiteRtClGlAccelerator.so
$BT/zipalign -f -p 4 final-unsigned.apk aligned.apk
$BT/apksigner sign --ks $P/debug.keystore --ks-pass pass:android --key-pass pass:android --out $OUT aligned.apk
$BT/apksigner verify --verbose --print-certs $OUT
$BT/aapt dump badging $OUT | head -20
ls -lh $OUT; md5sum $OUT; unzip -l $OUT
