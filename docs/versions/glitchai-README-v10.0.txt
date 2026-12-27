GlitchAI Agent v10.0.0 — PREMIUM public-try build
File: glitchai-agent-v10.0-FINAL.apk
Package: com.glitchx.glitchai · versionCode 1000 · minSdk 29 / target 34 · arm64
Install over v5.1/v5.0/v2.x — same signing cert, data + downloaded models kept.

WHAT IT DOES
- Premium simple home: AI DRIVE, Open FlexicX & play a map, Speak, Drive/Play/Daily/Offline AI, Settings, big STOP.
- Setup checklist on home: Accessibility, floating G, microphone, vision consent, offline model.
- 👁 Vision always ON (default): Android requires ONE screen-share consent for MediaProjection — no silent bypass is possible or attempted. After Allow, foreground vision stays on after driving (START_STICKY). Accessibility screenshots (canTakeScreenshot) fill gaps so vision stays fresh without re-enabling.
- Autonomous phone agent: voice/text in G menu — "open FlexicX and play snow map", "explore my phone", "open <app>". It opens FlexicX, taps press-any-key/tap-to-start, menu, map choice, start, then AI DRIVE. Screen-state loop uses accessibility text first, vision frame second for game canvases with no readable text.
- AI DRIVE: offline SmolLM2/Qwen3 planner + local on-phone vision reflexes (road/barrier left-center-right, curve careful, explore city). Text model cannot see pixels; vision does the seeing, labelled honestly. No timed-pattern fake: if model missing, AI DRIVE says unavailable.
- FlexicX mapping from Caleb screenshot: wheel bottom-left arc, brake/gas pedals bottom-right, P parking, car icon menu + wrench repair. Calibration, markers, LEFT/STRAIGHT/RIGHT tests, centre trim, invert.
- Crash/stuck: brake → reverse+steer → car icon → wrench repair → resume, max 3 tries then stop.
- Floating G: small draggable bubble, drag to bottom-middle X to remove, reopen app to add back, long-press = STOP, big red STOP first in landscape panel, Speak voice commands in-game.
- Offline AI both models: SmolLM2 360M recommended + Qwen3 0.6B smarter, download progress bar/%/MB/speed/ETA + notification, pause/resume/delete/test.
- Daily: open apps, search, alarms, flashlight, routines, Minecraft/Roblox helpers.

SAFETY
You supervise. Big STOP always. No passwords/codes, banking, purchases, deletes. Call/message = draft + confirmation. Frames analysed on-phone; screen sent to a cloud model only with explicit Screen→AI consent ON. API keys typed in-app only, never in chat. Some games may block accessibility/overlay/screen-share. Perfect driving is the goal, not guaranteed — snow/realistic physics will still test it.

FIRST TEST
1 Install v10 over old. Confirm filename / size / version 10.0.0.
2 Home setup checklist: Accessibility ON, floating G allowed, mic allowed, vision consent Allow once, offline model downloaded.
3 Tap 🎮 Open FlexicX & play a map. Watch: press-any-key tap → menu → map → AI DRIVE. Hand near G STOP.
4 Report: checklist ticks, Vision ON source in G menu, autonomous taps, driving/avoid/repair. Screenshot any plain error.

TESTED HERE
Compile JDK21, D8, zipalign, apksigner v3 verify, same cert as v5.1/v2.x, aapt badging 1000/10.0.0, APK contents, dex strings.
UNTESTED
Oppo A58 install, accessibility screenshot rate, MediaProjection persistence on ColorOS, FlexicX menu labels per version, vision/barrier snow, model+game RAM.
