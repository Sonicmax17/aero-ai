# Release notes

> ⚠️ **Beta / Still Testing — Expect bugs.** Aero AI is still being tested and still needs fixes. Supervise it, expect crashes/mistakes, and use STOP if it misbehaves.


## v12.5.0 — Cuphead shooting fix
Boss detection promotion (was UNKNOWN in boss, no shooting), sustained shoot hold,
avoid attacks, Normal difficulty not Simple, death-card RETRY only, SHOOTING YES/NO
status, TEST SHOOT hold calibration. Beta / Still Testing — Expect bugs.

## v12.4.0 — Piano screen-middle press
Notes pressed at middle-of-screen line. Beta / Still Testing — Expect bugs.

## v12.3.0 — Qwen3 fix
LiteRT-LM 0.19 so Qwen3 loads, SmolLM2 fallback. Beta / Still Testing — Expect bugs.

## v12.2.0 — Piano/Cuphead menu fix
Big direct Piano Tiles + Cuphead buttons home/A menu. Beta / Still Testing — Expect bugs.

## v12.1.0 — Aero AI (rebrand)
- Renamed GlitchAI Agent → **Aero AI**: app label, premium UI branding, floating bubble
  **G → A**, A launcher icon, voice test/intro says Aero AI.
- Same package `com.glitchx.glitchai`, same signing cert: updates in place over v12.0,
  data + downloaded SmolLM2/Qwen3 models kept. No feature changes from v12.0.
- GitHub bundle prepared: all 28 APK versions inventoried in VERSIONS.md with sizes/MD5,
  per-version READMEs in docs/versions/, release upload checklist in releases/.

## v12.0.0 — Cuphead beta exact preset
Joystick drag-hold, START/ENTER/BACK exact screenshot spots, plane boss shoot/dash/EX/lock,
map walking, trash never tapped.

## v11.9.0 — Cuphead whole game
State machine title/menu/file/map/dialogue/shop/intro/boss/death/victory, anti-Z-spam.

## v11.8.0 — Piano Tiles centre press
Per-column queue, press when tile centre reaches the middle, left-column inset, chords/long hold.

## v11.7.0 — No talking text
Voice text overlay OFF by default; driving pill hides while speaking.

## v11.6.0 — Male Old Computer voice
Real male TTS voice selection with low-pitch fallback.

## v11.5.0 — Curious Explore Phone
Visited memory across sessions, novelty-first, no repeats, runs until STOP (3-hour cap).

## v11.4.0 — Actual AI steering
Sustained wheel-arc steer hold, tree/house/barrier avoidance, steering strength, no blind driving.

## v11.3.0 — Retro voices
Old Computer default, Original AI / Retro Robot / 2000s TTS / Arcade / Deep Machine.

## v11.2.0 — Explore Phone fix
Separate human-like explore (short taps only); FlexicX holds no longer leak into explore/delete UI.

## v11.1.0 — Piano adaptive + ad close, Cuphead beta, voice talk-back
## v11.0.0 — Ultimate Player: Piano Tiles + Cuphead modes
## v10.0.0 — Always-vision autonomous phone agent, setup checklist, public-try polish
## v5.1.0 / v5.0.0 — Premium menu, speak in-game, explore/curves, open FlexicX & choose map
## v2.6.0 — AI DRIVE only, right-turn fix, vision avoid, auto repair/reverse, big landscape STOP
## v2.5.0 — Direct SmolLM2/Qwen3 model cards, RAM fix
## v2.4.0 — Both offline models via LiteRT-LM
## v2.3.0 — Simpler UI + download progress
## v2.2.0 — Offline Qwen3 download in app
## v2.1.0 — Local-first, screen-to-cloud OFF
## v2.0.0 — Sustained holds, AI model options, Barrier Aware
## v1.5.0 — Smaller G bubble, drag-to-X remove
## v1.4.0 — Denied-accessibility fallback / coach mode
## v1.3.0 — Game-edition menu, floating G bubble
## v1.2.0 — FlexicX preset (steering left, pedals right)
## v1.1.0 — Driving modes + calibration
## v1.0.0 — First agent: chat/voice, accessibility control, daily intents, safety STOP

## Aero AI v12.2.0 — Beta / Still Testing — Expect bugs

Piano Tiles + Cuphead BIG direct buttons on home and floating A panel (were buried in Play page / missing from overlay A menu). APK aero-ai-v12.2-FINAL.apk 24163193 bytes MD5 45c66d4402db65f03e60bdc015f1e978. Updates over v12.1 in place.
## Aero AI v12.3.0 — Beta / Still Testing — Expect bugs

Qwen3 fix: current Qwen3 dynamic INT4 file needs LiteRT-LM 0.18+ CPU / 0.19+ GPU; Aero bundled 0.13.1 so Qwen3 could not load. v12.3 bundles LiteRT-LM 0.19.0, thinking OFF, fresh conversation per plan, SmolLM2 auto-fallback, richer driving prompt + first-word parse. APK aero-ai-v12.3-FINAL.apk 24158890 bytes MD5 699d16bc738a7664a3c2d33fdb690e1a. Updates over v12.2 in place, models kept. Untested on Oppo A58.

## Aero AI v12.4.0 — Beta / Still Testing — Expect bugs

Piano Tiles screen-middle press: notes pressed in their column AT the middle-of-screen line (50%) as they cross it, not when the tile centre reaches 55%. Every column incl. left, up to 4 at once, rescue tap if a frame jump skips the line, old saved trigger ignored. Qwen3 fix stays. APK aero-ai-v12.4-FINAL.apk 24158890 bytes MD5 18032bae1316187640e3cec2e5a4b5e9. Updates over v12.3 in place, models kept. Untested on Oppo A58.
