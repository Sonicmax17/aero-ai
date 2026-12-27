GlitchAI Agent v11.1.0 — Piano adaptive/ad close + Cuphead beta + AI voice
File: glitchai-agent-v11.1-FINAL.apk
Bytes: 24134521
Package: com.glitchx.glitchai · versionCode 1110 · arm64 · minSdk 29
Updates in place over v11.0/v10, data + downloaded offline models kept. Same signing cert.

PIANO TILES
- Vision tracks black-tile velocity; faster song = earlier hit trigger, shorter hold, faster polling.
- Hit line calibration in Play page if early/late.
- Ad guard: detects ad text, waits ~1.5s for countdown, taps only exact Skip/Close/No thanks, resumes.
- NEVER taps Install/Buy/Open/Play ad buttons. If no readable Skip/Close label, it waits — Caleb closes manually.

CUPHEAD BETA / BETA PORT
- Holds shoot, aims toward threat, moves away, jump/dash on heavy threat.
- Pink-object centroid detection: jump + parry tap when pink is near centre.
- Calibrate beta controls in Play > Cuphead beta calibrate: left/right/shoot/jump/dash/aim/parry. Defaults are guesses; screenshot layout if misses.

AI VOICE (talk back)
- Settings > AI voice: ON/mute, Test, Friendly/Robot/Deep/Fast/Spanish/English, pitch up/down, speed up/down.
- G menu mute/unmute button. Voice commands: mute, unmute/talk back, Spanish voice.
- Speaks drive start, Piano/ad closed, Cuphead start, repair, STOP, offline model replies.
- Android TTS; Spanish needs Spanish TTS data on phone, otherwise falls back to English.

Safety: single-player supervised helpers, no multiplayer cheating/anti-cheat bypass. Big STOP in G, long-press G = STOP.
Untested on Oppo A58: Piano velocity/ad labels, Cuphead beta layout/parry timing, TTS voice data.
