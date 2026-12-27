GlitchAI Agent v1.1.0 — driving / game-player mode (FlexicX + any game)
File: glitchai-agent-v1.1-FINAL.apk, 37,444 bytes, version 1.1.0 (110)
Package com.glitchx.glitchai, same signing cert as v1.0: installs OVER v1.0, data kept.
Installs beside iEmulator/Chestnut. Debug-signed test APK: allow unknown apps.

WHAT'S NEW
- Universal game player: Driving (FlexicX), Minecraft, Roblox, generic tap/swipe/joystick.
- Driving calibration: steering L/R, gas, brake, handbrake, camera, reset positions
  saved on phone. Defaults are guesses; calibrate for your FlexicX layout.
- Drive modes: Cruise (gentle), Fast (longer gas, quicker ticks), Crash-test
  (gas + periodic handbrake). Multi-touch gestures: hold gas + steer at once.
- Crash recovery: brake/reverse hold + steer + reset-car tap; auto-recovery if
  vision says blocked 3 ticks in a row.
- Experimental vision: optional screen-share permission, frames analysed ON PHONE
  only (nothing uploaded/saved). Simple grey-road centroid estimate steers toward
  road centre, brake if suddenly blocked ahead, FPS/confidence shown in app.
  Fallback timed steering pattern if vision is off/denied/unconfident.
- Emergency STOP: red floating overlay + in-app button, cancels driving instantly.

FLEXICX SETUP (do in order)
1. Install v1.1 over v1.0. Open GlitchAI, confirm version 1.1.0.
2. Accessibility ON (GlitchAI Agent control) + floating STOP allowed.
3. Tap "Calibrate driving controls". For each control, tap where it sits in
   FlexicX landscape screen (steering, gas, brake are the important three).
4. Optional: tap "Enable driving vision", allow screen share.
5. Open FlexicX, single-player/free drive, car on road, landscape.
6. Switch back to GlitchAI, tap Drive: Cruise. You have 3 seconds to switch
   back to FlexicX before first gas. Watch it, hand near STOP.
7. Too slow/fast or steering wrong? STOP, re-calibrate gas/steering, try Fast.
First test to report: does gas hold move the car, does steering turn it?

HONEST LIMITS
- Experimental helper, NOT human-level driving. Realistic physics (FlexicX) are
  hard: expect wall taps, spins, stuck moments. Crash recovery helps, perfection
  is not promised. Vision is a simple colour estimate, tunnels/night/rain/HUD
  will fool it; timed pattern is dumber but predictable.
- Single-player / Caleb-supervised only. NOT for deceiving other players,
  impersonating a human ("bot undercover"), cheating, or anti-cheat bypass.
  Respect game rules; account risk is yours. Some games block accessibility/
  overlay/screen-share — then driving taps may do nothing.
- Safety kept: blocked password/code/banking/purchase/delete commands, confirms
  before call/message draft, action log, STOP always.

TESTED HERE: compile, sign+verify v3, cert matches v1.0, aapt badging
110/1.1.0, manifest AgentService+VisionService(mediaProjection FGS), dex strings.
UNTESTED: Oppo A58 install, calibration taps, FlexicX gas/steer, vision frames.
Caleb's test decides; screenshot any error + say which control did nothing.
