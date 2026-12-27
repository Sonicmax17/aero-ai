GlitchAI Agent v11.6.0 (1160) — Male Old Computer voice
Caleb: "And make the ai voice sound male and old comouter"

WHAT'S NEW
- Default voice is now "Male Old Computer" (one-time migration on first
  v11.6 use; after that Caleb's own preset choice sticks).
- Male selection: the app looks through the phone's TTS engine voices
  and picks a male one by name/feature metadata (e.g. Google voices like
  en-us-x-...#male_1-local). Female voices are excluded first ("female"
  contains "male"). Language match, country match, offline voices and
  quality are scored; best male voice wins.
- If the phone has NO male TTS voice, it keeps the default voice and
  uses extra-low pitch 0.42 + slow rate 0.80 + 300ms chunk pauses +
  3-word chunks, so it still sounds male-ish and old-computer.
- Settings > AI voice shows which happened: "male TTS voice: <name>"
  or "no male TTS voice on this phone, low-pitch fallback".
- Presets kept: Male Old Computer (default), Old Computer, Original AI,
  Retro Robot, 2000s TTS, Arcade, Deep Machine, Friendly. Switching to
  another preset returns to the engine default voice.
- Test voice button speaks the male old computer line. G menu retro
  voice button cycles presets in-game (Male Old Computer first).
- Voice commands: "male voice" / "old computer" / "voz de hombre"
  select Male Old Computer. Spanish/English keep the preset; male
  selection re-runs for the chosen language.

KEPT FROM BEFORE
FlexicX AI DRIVE + vision avoid + repair/reverse, Explore Phone curious
no-repeats long exploration (safe short taps, never delete), Piano Tiles
adaptive speed + ad close, Cuphead beta avoid/shoot/parry, offline
SmolLM2/Qwen3 models, premium menu, big STOP in landscape G panel,
drag G to bottom X to remove, reopen app to add back.

INSTALL / FIRST TEST
Install over v11.5 (same package com.glitchx.glitchai, same signing cert,
updates in place, data + downloaded models kept).
Confirm: glitchai-agent-v11.6-FINAL.apk / 24,150,905 bytes / version 11.6.0
Then Settings > AI voice > Test voice. Report: does it sound male + old
computer? What does the "male TTS voice:" line say? Too low/slow?

HONEST LIMITS
Android TTS has no true formant synth; retro = low flat pitch + slow
chunked delivery. Whether a real male voice exists depends on the
phone's TTS engine/language data (Google TTS usually has male voices;
some ColorOS engines may not). Untested on Oppo A58.
