GlitchAI Agent v11.2.0 — Explore Phone fixed (human-like, safe)

Caleb said: "fix the explore phone feature so the ai can actually explore my phone instead of still using the flexicx type of controls so it only holds and starts that thing to like delete apps"
Then: "explore mode should have the ai explore my phone open apps and use them or act like a human for once"

Root cause found:
- Voice routing checked FlexicX "explore" driving BEFORE "explore phone",
  so saying explore phone started driving hold strokes on the home screen.
  Holds on icons open delete/uninstall UI. That was the bug.

Fix:
- Explore Phone is its own mode, separate from FlexicX/Piano/Cuphead.
  Starting it stops driving/game modes first.
- Human-like loop: home -> app drawer -> look at labels -> decide ->
  short-tap open a safe app -> use a safe feature (Search/Home/Library/
  Videos/Photos...) or scroll/read -> back -> home -> another app.
  Voice narrates each step, human-like pauses to look/read.
- Short taps only (90ms), scroll swipes capped 320ms.
- Hard guards: long-press blocked in Explore, hold gestures >400ms blocked,
  model "hold" becomes a short tap, dangerous labels never tapped
  (uninstall/delete/remove/erase/factory/buy/password).
- If a delete/uninstall dialog appears anyway: taps Cancel/No/Keep or Back,
  speaks "Cancelled. I will not delete anything."
- Settings: looks only, stops and asks Caleb before any change.
  Never Allow/install/buy/password/banking in Explore.
- G menu + Daily page: "Explore phone — safe short taps (no holds/delete)".
- Voice: "explore my phone" now routes to phone, "explore the city/map"
  still routes to FlexicX explore driving. "stop exploring" stops.

Kept: FlexicX AI DRIVE/vision/barrier/repair/reverse, Piano Tiles adaptive
+ ad close, Cuphead beta avoid/shoot/parry, AI voice talk-back, offline
SmolLM2/Qwen3, premium menu, big STOP landscape, drag G to X.

Install over v11.1 (same package/cert, data + models kept). Confirm
glitchai-agent-v11.2-FINAL.apk / version 11.2.0, then G > Explore phone.
First test: does it open drawer, open an app with short taps, narrate,
scroll, back, with NO delete UI? Screenshot any error.
Untested on Oppo A58: drawer gesture on ColorOS launcher, app labels,
TTS narration timing.
