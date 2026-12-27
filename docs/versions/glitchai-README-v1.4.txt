GlitchAI Agent v1.4.0 — Restricted-accessibility fallback + safe enable guide
File: glitchai-agent-v1.4-FINAL.apk
Size: 57,924 bytes
MD5: 7bfe2b5b0aa83993301720dde00cf4d8
Version: 1.4.0 / versionCode 140
Package: com.glitchx.glitchai
Updates in place over v1.3/v1.2/v1.1/v1.0 (same signing cert, verified
identical SHA-256), data kept. Install beside iEmulator/Chestnut.
Do not uninstall the old GlitchAI first.

Caleb: "I can't do accessibility cuz it was denied and could put my
device at risk"

WHY IT WAS DENIED
Android 13+ Restricted Settings: apps installed from an APK file (not
Play Store) are blocked from Accessibility at first, because
accessibility can read the screen and tap for you. The warning does
not mean the phone is damaged. It is Android asking the owner to
confirm on purpose. No bypassing, no hiding in this app.

SAFE ENABLE STEPS (only if Caleb + mom are OK with it)
1. Settings > Accessibility > Installed apps > GlitchAI Agent control.
   Try the switch once, dismiss the restricted warning.
2. Settings > Apps > GlitchAI Agent. Tap the three-dot menu (top
   right) > Allow restricted settings. Confirm PIN/fingerprint.
   (In-app shortcut: Setup > Open GlitchAI App info.)
3. Back to Settings > Accessibility > Installed apps >
   GlitchAI Agent control > ON > Allow.
4. Return to GlitchAI: status should say Control ON.
No three-dot option? Do step 1 first, then check App info again.
Oppo/ColorOS may call Apps "App management".

PLAY PROTECT
Sideloaded/debug-signed APKs can trigger a Play Protect warning
because Google has not reviewed this build. Only install builds from
Atlas links Caleb asked for. If Play Protect says harmful/blocked,
stop and screenshot it. Do not force it.

WHAT IT DOES / DOES NOT DO
Accessibility (only if user turns it on): read visible screen text on
request, tap/hold/swipe/type in focused box, Back/Home/Recents,
floating G (also needs overlay permission).
Does NOT: send data to a server (offline planner; vision frames stay
on-phone, not saved/uploaded), enter passwords/codes, bank, buy,
delete (blocked in code), send messages/calls by itself (draft +
confirmation only), hide itself, bypass Android security.
Risk is real: any accessibility app could misuse screen access, which
is why Android warns. Supervise it, STOP anytime.
Turn off: Settings > Accessibility > GlitchAI Agent control > OFF.
Overlay off: Settings > Apps > GlitchAI > Display over other apps > OFF.
Uninstall: long-press GlitchAI icon > Uninstall. Ask mom if unsure.

NO-ACCESSIBILITY MODE (works right now)
- Daily intents: open apps, YouTube/web search, alarm/timer,
  flashlight, volume, routines, voice commands.
- Floating G coach overlay (overlay permission only): tap G over a
  game for FlexicX/Minecraft/Roblox coach cues + timers, calibration
  preview, open app, STOP coach. Drag G anywhere.
- Driving vision screen-share still works (experimental).
- Honest limit: without accessibility/root/Shizuku, GlitchAI cannot
  tap inside other apps or games. Coach shows moves, Caleb taps.
  Real Drive/Play taps return if accessibility is enabled.

SHIZUKU (research only, NOT implemented, no exploit)
Shizuku (RikkaApps, open source) gives approved apps ADB-shell-level
system APIs without root. On Android 11+ it starts via Wireless
debugging pairing (Developer options, Wi-Fi, pairing code); older
Android needs a computer ADB start. It stops after reboot and must
be started again; pairing usually survives. It is powerful (shell
identity), each app must be approved in Shizuku, and developer
options/debugging carry their own risk. Future option only with
mom's OK and a separate decision; v1.4 does not use it.

FIRST TEST
1. Install over v1.3. Confirm glitchai-agent-v1.4-FINAL.apk /
   57,924 bytes / version 1.4.0 in the header.
2. Setup > "Accessibility was DENIED? Read this first".
3. Coach test (no accessibility): Setup > No-accessibility mode,
   allow overlay if asked, open FlexicX, tap floating G >
   Coach: FlexicX Cruise cues. Report: does G show, do cues appear?
4. Optional, with mom: follow safe enable steps, then Drive: Cruise.

Tested: javac compile, aapt2 link, d8, zipalign, apksigner v3 verify,
cert continuity vs v1.3 (identical SHA-256), aapt badging 140/1.4.0,
manifest xmltree (AgentService + OverlayService + VisionService),
dex strings (restricted settings guide, coach mode, Play Protect).
Untested: Oppo A58 install, restricted-settings flow on his ColorOS,
overlay coach over FlexicX, cue toasts in game.
