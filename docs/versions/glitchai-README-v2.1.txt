GlitchAI Agent v2.1.0 — LOCAL-FIRST, Gemini optional
====================================================
File: glitchai-agent-v2.1-FINAL.apk
Size: 74,308 bytes
Version: 2.1.0 (versionCode 210), package com.glitchx.glitchai
Install over v2.0/v1.x — same signing cert, updates in place, data kept.
Confirm filename + 74,308 bytes + version 2.1.0 before troubleshooting.

Caleb said: "I prefer use local mode or a local so with gemini"
So v2.1 defaults to LOCAL. Cloud is opt-in only.

WHAT LOCAL MEANS (default)
- First launch / upgrade with no explicit AI choice: LOCAL offline brain,
  Screen -> cloud OFF. Nothing leaves the phone, no key, no cost.
- Badge in app header and floating G menu: Mode: LOCAL (green).
  Cloud presets show CLOUD (text) or CLOUD + SCREEN (amber) instead.
- Offline planner commands: open <app>, tap <text>, type, scroll,
  read screen, home/back, flashlight, volume, alarm, timer,
  Minecraft/Roblox helpers, drive cruise/fast/crash, drive careful cruise,
  barrier aware on/off, avoid barriers, faster/slower/left/right/straight,
  brake, reverse (only when you ask), stop, local mode, gemini nano check.
- On-phone driving vision + Barrier Aware (snow careful): frames analysed
  on the phone only, not saved/uploaded in LOCAL mode.
- Unknown commands in LOCAL mode stay local and list what the offline
  brain can do. They are NOT silently sent to a cloud model.

GEMINI: NANO (on-device) vs API (cloud) — not the same thing
- Gemini Nano is Google's on-device model inside Android AICore, reached
  via ML Kit GenAI APIs. It only runs on Google-listed supported
  flagship/upper phones (Pixel, Samsung Galaxy S/Z, OnePlus, Xiaomi,
  Oppo Reno Pro class, etc.), locked bootloader, AICore present.
- Oppo A58 (Helio G85, budget class) is expected UNSUPPORTED.
- New button: AI brain -> "Check Gemini Nano on this phone". It checks
  for the com.google.android.aicore package, shows device/Android/RAM,
  and falls back to LOCAL. Note: AICore package present alone does not
  guarantee ML Kit Prompt API access; this build does not bundle ML Kit.
- Gemini API preset is labelled "CLOUD Gemini API (optional)": key typed
  in-app only, stored only on phone, never in chat. Screen frames go to
  it ONLY if Screen -> AI model consent is explicitly turned ON
  (OFF by default, and choosing LOCAL turns it back OFF).

OTHER LOCAL OPTIONS
- LOCAL Ollama on HP (Wi-Fi): free Llama/Gemma on your laptop, phone talks
  over home Wi-Fi. Edit the IP in AI settings. Badge stays LOCAL.
- Future Gemma on-phone: Gemma 3 1B INT4 via MediaPipe/LiteRT LLM
  Inference is about 529-660 MB download, roughly 1 GB RAM in use,
  Google recommends 4 GB+ device RAM. On A58: likely slow text-only,
  battery drain, RAM fight with FlexicX, vision driving unrealistic.
  v2.1 does NOT bundle/download it. Say "add Gemma download" later for
  an opt-in Wi-Fi downloader with storage check.
- Llama API / OpenAI presets remain optional cloud.

FIRST TEST
1) Install over v2.0. Open GlitchAI: header should say v2.1.0 LOCAL-FIRST
   and Mode: LOCAL.
2) AI brain -> Check Gemini Nano on this phone. Screenshot the verdict.
3) Type/voice: "local mode", then "drive careful cruise" in FlexicX
   (Accessibility ON + floating G + Barrier Aware + vision for snow).
4) Confirm Screen -> AI model consent is OFF unless you turned it on.

SAFETY (kept)
STOP always, long-press G = STOP, drag G to bottom-middle X to remove,
reopen app to add back. No passwords/codes/banking/purchases/deletes.
Call/message = draft + your confirmation. Single-player/supervised
game helper only, no cheats/anti-cheat bypass/deception.

TESTED / UNTESTED
Tested: compile, aapt2, d8, zipalign, apksigner v3 verify, cert identical
to v2.0 (SHA-256 19e3f6ca...f274), aapt badging 210/2.1.0, dex strings
(LOCAL-FIRST, Gemini Nano, CLOUD Gemini, Gemma info).
Untested on Oppo A58: install, Nano check verdict, LOCAL badge in G menu,
barrier vision on snow map. Caleb's test decides.

Sources checked 2026-12-26:
- Google ML Kit GenAI / Gemini Nano device support:
  https://developers.google.com/ml-kit/genai?hl=en
- Gemma 3 on mobile (529 MB, 4 GB+ RAM recommended):
  https://developers.googleblog.com/gemma-3-on-mobile-and-web-with-google-ai-edge/
