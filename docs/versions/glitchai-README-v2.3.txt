GlitchAI Agent v2.3.0 — SIMPLER UI + CLEAR DOWNLOAD PROGRESS
File: glitchai-agent-v2.3-FINAL.apk (27,857,590 bytes, md5 7d70986d598334fcb8835db04a980f5e)
Package com.glitchx.glitchai, versionCode 230, minSdk 29/target 34, arm64 (Oppo A58).
Same signing cert as v2.2/v2.1/v2.0/v1.x (SHA-256 19e3f6ca...f274) — install OVER old version, data kept.

WHAT CALEB ASKED
"Make the whole app look better it looks a bit to much and needs to be simpler
have have settings for other stuff and how do I know it's downloading"

SIMPLE HOME (only 4 big tiles)
Drive (FlexicX) · Play (Minecraft/Roblox) · Daily (use the phone) · Offline AI (Qwen3 status)
Plus: Settings row, Floating G row, big STOP, Tell GlitchAI command/voice box.
Mode: LOCAL badge + Accessibility/Vision/STOP pills stay on top.

SETTINGS PAGES (advanced stuff moved here)
Settings > Accessibility (denied guide, turn ON, App info, coach mode)
Settings > Floating G bubble (show, size Small/Medium, remove; drag G to bottom-middle X)
Settings > FlexicX controls (preset, calibrate, buttons/wheel, sensitivity, recovery, markers, Hold GAS test)
Settings > AI brain (LOCAL default, Gemini Nano check, AI settings/Ollama/Llama/Gemini cloud, test, voice)
Settings > Offline model (choose, catalog+licenses, delete)
Settings > Vision (driving vision, Barrier Aware, Screen-to-AI consent)
Settings > Safety & log (permissions guide, action log, save routine)
All v2.2 functions kept: sustained gas+steering holds, reverse never auto, Barrier Aware
snow careful, FlexicX preset/calibration/markers, Minecraft/Roblox/daily, routines,
local-first brain, optional cloud, Qwen3 offline inference, safety blocks, G drag-to-X.

HOW DO I KNOW IT'S DOWNLOADING?
Offline AI page now has a big download card:
- Status title: Not downloaded / Downloading... / Paused / Downloaded
- Progress bar that moves
- "42% · 144 MB / 343 MB · 3.2 MB/s · 1m 2s left" (percent, MB done/total, speed, ETA)
- Download button shows % and disables while downloading; Pause enabled only while downloading;
  Resume after pause (progress kept); Test button enabled only after Downloaded
- Android notification while downloading (progress %, MB, speed, time left) so you can
  leave the app / open FlexicX and still see it. App asks notification permission once.
- Downloaded = green check, 100%, Test offline AI ready. No internet needed after.

FIRST TEST (Caleb)
1. Install v2.3 over v2.2. Confirm glitchai-agent-v2.3-FINAL.apk / 27,857,590 bytes / version 2.3.0.
2. Home should be simple: Drive / Play / Daily / Offline AI + Settings + STOP.
3. Tap Offline AI. If not downloaded: Wi-Fi + charger > Download. Watch bar/%/MB/speed/ETA move.
   Pull down notifications: GlitchAI download progress should show there too.
4. Pause, check it says Paused + Resume. Resume, let it finish, tap Test offline AI.
5. Report: does the bar move, speed/ETA look right, notification show? Screenshot if stuck at 0%.

TESTED / UNTESTED
Tested: javac compile, aapt2 link, d8, zipalign, apksigner verify, cert continuity vs v2.2
(SHA-256 identical), aapt badging 230/2.3.0, dex strings (simple menu, Downloading,
Resume, Not downloaded, Barrier Aware, Qwen3).
Untested: Oppo A58 install, new page navigation taps, download bar/notification on device,
343 MB download speed/ETA accuracy, Qwen3 load/generate. Caleb's test decides.
