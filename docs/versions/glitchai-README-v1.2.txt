GlitchAI Agent v1.2.0 — FlexicX preset
File: glitchai-agent-v1.2-FINAL.apk
Size: 41,540 bytes
Version: 1.2.0 / versionCode 120
Package: com.glitchx.glitchai
Updates in place over v1.1/v1.0, data kept. Install beside iEmulator/Chestnut.

Learned from Caleb: pressing gas pedal/button accelerates, steering is on LEFT side.
FlexicX preset (one tap): steering left 8%, steering right 22% (both left side), wheel centre 15%,
gas 92%, brake 80%, reverse 68% (right-side pedals), handbrake 92%/60%, reset/repair left-top.
Defaults are labelled guesses — calibrate/adjust only controls that sit elsewhere on your layout.
Steering mode toggle: left/right buttons (default) or steering-wheel swipe on left side.

Driving tuning:
- FlexicX throttle is binary: Cruise pulses gas 430ms on / ~520ms off for speed control.
  Fast 600/700ms, Crash-test 720/850ms + periodic handbrake.
- Gentle steer pulses (max 320ms), counter-steer after big corrections, brake tap before sharp steering.
- Lower FlexicX steering sensitivity in game Settings (low/medium). High default = abrupt spins.
- Crash recovery: brake tap, reverse hold + steer, reset tap, repair tap if shown.
  Softbody damage can bend steering — repair/reset car in FlexicX, then Cruise.

First test:
1. Install over v1.1, confirm glitchai-agent-v1.2-FINAL.apk / 41,540 bytes / version 1.2.0.
2. Accessibility ON + floating STOP.
3. Tap FlexicX preset, read sensitivity guide, lower sensitivity in FlexicX.
4. FlexicX single-player, landscape, car on road. GlitchAI Drive: Cruise, switch to game in 3s.
5. Report: does gas pulse accelerate, does left steering turn, screenshot layout if preset misses pedals.

Honest limits: accessibility taps + experimental vision, not human-level driving.
Single-player/supervised only, no deceiving players, no anti-cheat bypass.
Safety blocks/confirmations/STOP from v1.1 kept.
Tested: compile, sign v3, cert continuity, aapt badging, dex strings.
Untested: Oppo A58 install, FlexicX preset positions, gas/steer holds, vision.
