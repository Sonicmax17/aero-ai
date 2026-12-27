# Building Aero AI

Manual build (no Gradle): JDK 21, Android SDK build-tools 34.0.0, platform android-34,
R8/D8 jar, LiteRT-LM Android 0.13.1 + Kotlin/coroutines/gson jars in `libs/`,
arm64 native libs in `jni/arm64-v8a/` (liblitertlm_jni, libLiteRt, libLiteRtClGlAccelerator).

`build.sh` is Caleb's local build script: adjust JAVA_HOME / SDK paths / OUT for your machine.
It signs with `debug.keystore`, which is intentionally **not** in this repo — generate your own
debug keystore (note: a different cert cannot update over Caleb's installed builds).
Package stays `com.glitchx.glitchai` for update-in-place compatibility.
