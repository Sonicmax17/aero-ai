GlitchAI Agent v2.4.0 — OFFLINE MODEL TOKENIZER FIX, BOTH MODELS
File: glitchai-agent-v2.4-FINAL.apk (24,101,753 bytes, md5 d49c80237600c769caba5a819a61fbe5)
Package com.glitchx.glitchai, versionCode 240, minSdk 29/target 34, arm64 (Oppo A58).
Same signing cert as v2.3/v2.2 (SHA-256 19e3f6ca...f274) — install OVER old version, data kept.
Downloaded models stay in app storage; Qwen3 does NOT need re-downloading or deleting.

WHAT CALEB SAW
Qwen3 0.6B downloaded 100% (328 MB shown), then Test offline AI failed:
"Failed to initialize engine: INVALID_ARGUMENT: SentencePiece tokenizer is not found in the model."
Caleb then asked: "Then what if we try to have both as a option"

ROOT CAUSE (verified)
- Old runtime: MediaPipe tasks-genai 0.10.35 LLM Inference. It expects a
  SentencePiece tokenizer in the bundle (Gemma family format).
- Qwen3 and SmolLM2 use BPE tokenizers (tokenizer.json style), not SentencePiece.
  Their .litertlm bundles are fine; the old engine could not read them.
  SmolLM2 would have failed the same way in v2.3 — it was not a safe fallback there.
- Gemma 3 1B / 270M DO use SentencePiece, but litert-community downloads are
  license-gated (verified HTTP 401 without accepting the Gemma license), so
  Gemma is not the default.
- Fix: v2.4 replaces MediaPipe with LiteRT-LM 0.13.1 (Google's successor
  runtime, Apache-2.0), which reads BPE tokenizers in .litertlm bundles.
  Native libs: liblitertlm_jni.so + libLiteRt.so + libLiteRtClGlAccelerator.so.
  CPU backend, 4 threads, 1024 max tokens, sampler topK 40 / topP 0.95 / temp 0.7.

BOTH MODELS AS OPTIONS (picker: Offline AI > Choose model)
1) ⭐ SmolLM2 360M — RECOMMENDED default for new installs, smallest/fastest.
   373,719,040 bytes (374 MB), Apache-2.0, ungated.
   https://huggingface.co/litert-community/SmolLM2-360M-Instruct/resolve/main/SmolLM2_360M_instruct.litertlm
   (URL verified live: HTTP 206 Range, exact size.)
2) Qwen3 0.6B — smarter, Spanish/English. 343,490,560 bytes (343 MB),
   Apache-2.0, ungated.
   https://huggingface.co/litert-community/Qwen3-0.6B/resolve/main/Qwen3-0.6B_dynamic_wi4b32_afp32.litertlm
   Already downloaded on Caleb's phone: kept, active model stays Qwen3 after
   update (preference preserved), tap Test — no re-download, do not delete.
- Tap a model in Choose model to make it active; Download/Pause/Resume/Test/
  Delete work per active model. Keeping both downloaded = about 717 MB total.
- Errors are plain language now (no raw stack trace): tokenizer mismatch,
  low RAM (close FlexicX, SmolLM2 uses less), engine load failure.

FIRST TEST (Caleb)
1. Install v2.4 over v2.3. Confirm glitchai-agent-v2.4-FINAL.apk /
   24,101,753 bytes / version 2.4.0.
2. Offline AI page: Qwen3 should still show Downloaded. Tap Test offline AI.
   First load can take a while on A58; close FlexicX first to free RAM.
3. Report: does it reply, how fast, any plain-language error?
4. Optional: Choose model > SmolLM2 > Download (374 MB Wi-Fi) > Test, compare.

TESTED / UNTESTED
Tested: javac (JDK 21) compile vs LiteRT-LM 0.13.1 API, D8 (R8 9.6.3) dex,
zipalign, apksigner v3 verify, cert continuity vs v2.3 (SHA-256 identical),
aapt badging 240/2.4.0, APK contents (classes.dex + 3 arm64 .so, stored),
dex strings (SmolLM2/Qwen3/Both are options/RECOMMENDED), model URLs live
Range/size, Gemma gated 401 verified.
Untested: Oppo A58 install, Qwen3/SmolLM2 load+generate speed/RAM on Helio G85,
conversation quality. Caleb's Test tap decides.
