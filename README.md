# Aero AI

> ⚠️ **Beta / Still Testing — Expect bugs.** Aero AI is still being tested and still needs fixes. Supervise it, expect crashes/mistakes, and use STOP if it misbehaves.


**Aero AI** (formerly GlitchAI Agent, v1.0–v12.0; renamed at v12.1) is an Android phone-agent
built for Caleb's Oppo A58. It talks back in a male old-computer voice, sees the screen
on-phone, and — only when you tell it to — drives FlexicX, plays Piano Tiles and Cuphead,
and explores the phone like a person.

- **Latest:** v12.5.0 — Cuphead actually shoots: boss detection fixed (was UNKNOWN in boss, no bullets), sustained shoot hold, avoid attacks, Normal difficulty not Simple, death-card RETRY only. Piano screen-middle + Qwen3 stay. Beta / Still Testing — Expect bugs.
  Same package `com.glitchx.glitchai` and same signing certificate as every earlier version,
  so it updates in place and downloaded offline models are kept.
- **All versions:** see [VERSIONS.md](VERSIONS.md). APKs are attached to GitHub Releases,
  one release per version — see [releases/UPLOAD-CHECKLIST.md](releases/UPLOAD-CHECKLIST.md).
- **Release notes:** [RELEASE_NOTES.md](RELEASE_NOTES.md)
- Per-version notes: `docs/versions/`

## What it does

- 🤖 **AI DRIVE (FlexicX):** offline AI model plans, local vision sees road/barriers/trees/
  houses and steers to avoid them, brakes, auto repair (car icon → wrench) and reverse if stuck.
- 🎹 **Piano Tiles:** presses each note's column at the middle-of-screen line as the note
  crosses it (every column incl. left, rescue tap if a frame jump skips the line), speed
  follows the song, closes ads with Skip/Close only (never Install/Buy).
- ☕ **Cuphead (beta port):** navigates the whole game — START menu, map walking, ENTER levels,
  plane/ground boss shoot + EX + dodge + parry. No Z spam, never taps trash/OPTIONS/DLC/EXIT.
- 📱 **Explore Phone:** human-like short taps/scroll/read, remembers visited apps, no repeats,
  runs until you STOP. Never long-presses, never deletes/uninstalls.
- 🗣 **Voice:** speak commands in the floating A menu while a game runs; Aero AI talks back
  (Male Old Computer default). Voice text overlay is OFF by default so it never blocks the screen.
- 🧠 **Offline AI:** SmolLM2 360M and Qwen3 0.6B (LiteRT-LM) download inside the app on Wi-Fi.
  Models are not in this repo and not inside the APK (that's why the APK is only ~24 MB).
- 👁 **Vision always ON** after one Android screen-share consent (Android requires that first
  tap; frames stay on the phone, never saved/uploaded by vision).

## Safety

Single-player, supervised use only. No multiplayer cheating, anti-cheat bypass, or account
exploits. Passwords/codes/banking/purchases/deletes are blocked in code. Big red STOP is
first in the A menu (landscape too); long-press A = STOP; drag A to the bottom ✕ to remove it,
reopen Aero AI to add it back. Accessibility is optional and only if you turn it on —
Android warns about sideloaded accessibility apps for a reason; ask a parent if unsure.

## Requirements

Android 10+ (minSdk 29), ARM64, targetSdk 34. Tested target: Oppo A58 (Helio G85).
Offline models need ~350–375 MB download each and free RAM; close other apps for Qwen3.

## Building

See [BUILDING.md](BUILDING.md). The signing keystore is **not** in this repo.

## History

Built version-by-version with Caleb directing and testing on his phone: v1 daily agent →
v2 offline models + AI driving → v5 premium/voice/explore → v10 always-vision autonomous
FlexicX → v11 Piano Tiles/Cuphead/retro voice/explore fixes → v12 Cuphead exact preset →
v12.1 Aero AI → v12.2 Piano/Cuphead menu fix → v12.3 Qwen3 fix → v12.4 Piano screen-middle press → v12.5 Cuphead shooting fix.
