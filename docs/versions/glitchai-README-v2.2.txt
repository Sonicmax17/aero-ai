GlitchAI Agent v2.2.0 — OFFLINE AI added
File: glitchai-agent-v2.2-FINAL.apk (27,853,494 bytes, md5 b807763a76dcacc2337604e53c6946cd)
Package com.glitchx.glitchai, versionCode 220, minSdk 29/target 34, arm64 (Oppo A58).
Same signing cert as v2.1/v2.0/v1.x — install OVER old version, data kept.

WHAT CALEB ASKED
"Or can I use another ai that will work and be offline" + "Ok then can u get the ai I need and add it in the app"
Answer: YES. Chosen model added in-app: Qwen3 0.6B LiteRT int4.

CHOSEN MODEL (best for Oppo A58 Helio G85, 35-40 GB free, 6/8 GB RAM unknown)
Qwen3 0.6B LiteRT dynamic int4 — 343,490,560 bytes (343 MB) download
Source (official LiteRT community, ungated, Apache-2.0):
https://huggingface.co/litert-community/Qwen3-0.6B/resolve/main/Qwen3-0.6B_dynamic_wi4b32_afp32.litertlm
Verified live: HTTP 206 Range resume, X-Linked-Size 343490560.
RAM in use roughly 0.8-1.2 GB with short context (estimate, untested on A58). Text only — cannot see FlexicX.
Spanish/English. Slow-ish on Helio G85 is expected; close FlexicX/other apps for test prompt if RAM tight.

WHY MODEL IS NOT INSIDE APK
343 MB inside APK = huge download link, slow install, wasted space if Caleb changes model.
Instead: APK bundles the real MediaPipe LLM Inference runtime (tasks-genai 0.10.35, Apache-2.0,
arm64 libllm_inference_engine_jni.so — that is why APK grew to ~27 MB), and the model
downloads ONE TAP inside the app on Wi-Fi into app storage. After that: fully offline, no key, no account.

FIRST SETUP (Caleb)
1. Install v2.2 over v2.1. Confirm filename / 27,853,494 bytes / version 2.2.0.
2. Wi-Fi ON, charger in. Open GlitchAI > Offline AI section.
3. Tap "Download Qwen3 0.6B offline AI (343 MB)". Progress shows MB + %. Pause keeps progress; tap Download to resume.
4. When installed, tap "Test offline AI". First reply can take a while on A58.
5. Ask: "offline how do I drive careful in snow?" or tap Ask offline AI / Offline AI drive plan.
6. Delete anytime: Offline AI > Delete offline model (frees 343 MB).

OTHER MODELS IN PICKER
- SmolLM2 360M LiteRT 374 MB Apache-2.0 ungated — smallest/fastest, simpler answers.
  https://huggingface.co/litert-community/SmolLM2-360M-Instruct/resolve/main/SmolLM2_360M_instruct.litertlm
- Gemma 3 1B INT4 .task 555 MB Gemma license GATED — accept license/token may be required, download can 401.
  https://huggingface.co/litert-community/Gemma3-1B-IT/resolve/main/gemma3-1b-it-int4.task
  Benchmark (S24 Ultra): ~1.0-1.2 GB RAM, 529-657 MB variants. A58 will be much slower.
- Qwen2.5 1.5B LiteRT q8 1.57 GB Apache-2.0 — smarter, ~2 GB RAM, slow, fights FlexicX. 8 GB variant only.
GGUF (llama.cpp/Ollama only, do NOT load in MediaPipe): SmolLM2 360M Q4_K_M 271 MB Apache-2.0;
Qwen2.5 1.5B Q4_K_M 1.12 GB Apache-2.0; Llama 3.2 1B Q4_K_M 808 MB Llama 3.2 Community License
(gated upstream, Built with Llama); Llama 3.2 3B Q4_K_M 2.02 GB too heavy while gaming.

DRIVING BRIDGE
Offline AI drive plan: model replies one action word, app turns Barrier Aware ON + careful Cruise.
Barrier vision remains on-phone local vision (model is text-only, cannot see screen).
Screen-seeing still needs cloud vision (Gemini/Llama API, consent ON) or Ollama vision on HP.
Stronger offline: Ollama on HP over Wi-Fi (llama3.2/qwen2.5) — preset kept, badge LOCAL.

SAFETY
Download only from official Hugging Face URLs above, opt-in tap, storage check before download,
pause/resume/delete. No passwords/codes/banking. Supervise driving, STOP anytime.

TESTED / UNTESTED
Tested: compile with MediaPipe classes, d8 dex (3.1 MB), native arm64 .so bundled stored+page-aligned,
zipalign, apksigner v3 verify, cert continuity vs v2.1 (SHA-256 19e3f6ca...f274 identical),
aapt badging 220/2.2.0, dex strings, model URL live Range check.
Untested: Oppo A58 install, 343 MB in-app download, Qwen3 load/generate speed+RAM on Helio G85,
drive plan reply quality. Caleb's test decides. If model fails to load, app says so and suggests SmolLM2/Ollama — no fake replies.
