GlitchAI Agent v11.7.0 (1170) — no talking text overlay
Caleb: "Also remove the text that shows up when it talks cuz it blocks the screen a little"

WHAT'S NEW
- Show voice text is OFF by default. When GlitchAI talks, the text
  toasts that duplicated its speech no longer pop up over the game:
  Explore Phone narration, drive/Piano/Cuphead start messages, "Heard:"
  text, faster/slower, barrier, repair/recovered, ad closed, status
  chatter (40 call sites gated).
- Driving status pill: while GlitchAI is speaking the pill hides
  completely; otherwise it is one short line ("AI DRIVING · LEFT").
  Full detail (vision scores, steer degrees, AI plan) only shows if
  Show voice text is turned ON.
- Turn it back on anytime: Settings > AI voice > "Voice text overlay
  OFF/ON", or say "show text" / "hide text" in the G menu.
- Safety kept: critical text still shows even with voice text OFF —
  microphone/speech errors, vision needed, AI unavailable, FlexicX/app
  not found, calibration numbers (trim/strength/hit line), TEST switch
  instructions, still-stuck warning, safety block, G-removed how-to.
  Coach-mode cue toasts also stay (that mode is text instructions).
- If the AI voice is muted, text feedback shows again automatically,
  so muting never leaves Caleb with no feedback.

KEPT FROM BEFORE
Male Old Computer voice default, FlexicX AI DRIVE + vision avoid +
repair/reverse, Explore Phone curious no-repeats (safe short taps,
never delete), Piano Tiles adaptive + ad close, Cuphead beta
avoid/shoot/parry, offline SmolLM2/Qwen3, premium menu, big STOP in
landscape G panel, drag G to bottom X to remove, reopen app to add back.

INSTALL / FIRST TEST
Install over v11.6 (same package com.glitchx.glitchai, same signing
cert, updates in place, data + downloaded models kept).
Confirm: glitchai-agent-v11.7-FINAL.apk / 24,150,905 bytes / version 11.7.0
Then G > Explore phone or AI DRIVE and let it talk: no text toast
should cover the screen, and the driving pill should vanish while it
speaks. Report if any talking text still shows (screenshot it).

HONEST LIMITS
Speaking detection uses TTS state + a length estimate for chunked
retro delivery, so the pill may reappear a moment early/late.
Untested on Oppo A58.
