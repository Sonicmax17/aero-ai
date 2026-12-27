GlitchAI Agent v1.3.0 — Game Edition menu + floating G button
File: glitchai-agent-v1.3-FINAL.apk
Size: 49,732 bytes
MD5: 0f7a27f203505e0ce4f58c21071912e2
Version: 1.3.0 / versionCode 130
Package: com.glitchx.glitchai
Updates in place over v1.2/v1.1/v1.0 (same signing cert, verified), data kept.
Install beside iEmulator/Chestnut. Do not uninstall the old GlitchAI first.

What changed (Caleb: "make the menu look better... more game type like
chestnut but game edition and make a little menu button to bring the app
and use the game and drive play or use it"):
- Chestnut-style grey game-edition menu: dark grey cards, clean list rows,
  rounded buttons, big touch targets.
- Header status pills: Accessibility ON/OFF, Vision ON/OFF, STOP ready/stopped.
- Game tiles: FlexicX Drive / Minecraft / Roblox / Daily Use.
- Setup rows: Accessibility control, Floating G menu button, Driving vision.
- Floating little G menu button over games (overlay permission):
  * Default position top-right edge, away from FlexicX left steering and
    right pedals. Drag G anywhere.
  * Tap G expands mini menu: Drive Cruise / Fast / Crash-test,
    Play Minecraft helper, Play Roblox helper, Use phone / commands,
    Open GlitchAI app, STOP, Minimize (back to bubble).
  * Long-press G = emergency STOP.
  * Drive/Play from the bubble work while staying in the game, using the
    same FlexicX preset/calibration saved in the app.
- All v1.2 kept: FlexicX preset (steering LEFT buttons or full wheel swipe,
  not cut wheel; gas/brake/reverse pedals RIGHT), binary gas pulsing,
  gentle steering + counter-steer, calibration, sensitivity guide, crash
  recovery, experimental vision, Minecraft/Roblox/daily commands, routines,
  voice, safety blocks/confirmations, action log.

First test:
1. Install over v1.2. Confirm glitchai-agent-v1.3-FINAL.apk / 49,732 bytes /
   version 1.3.0 in the header.
2. Setup: Accessibility ON. Setup: Floating G menu button -> allow display
   over other apps -> back to GlitchAI, tap that row again to show G.
3. Tap FlexicX Drive tile / FlexicX preset. Lower steering sensitivity in
   FlexicX settings.
4. Open FlexicX single-player, landscape, car on road. Tap floating G ->
   Drive: Cruise. Driving starts in 2 seconds.
5. Report: does G show over FlexicX, does tap expand the menu, does Drive
   Cruise move/steer the car? Screenshot if G blocks a pedal (drag it).

Honest limits: accessibility taps + experimental vision, not human-level
driving. Single-player/supervised only, no deceiving players, no anti-cheat
bypass. Some games may block overlays/accessibility.
Tested: javac compile, aapt2 link, d8, zipalign, apksigner v3 verify,
cert continuity vs v1.2 (identical SHA-256), aapt badging 130/1.3.0,
dex strings (GAME EDITION, Floating G, Drive: Cruise, Minimize).
Untested: Oppo A58 install, bubble drag/tap over FlexicX, panel buttons,
driving from bubble, vision.
