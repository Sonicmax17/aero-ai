GlitchAI Agent v11.9.0 (1190) — Cuphead navigate the WHOLE game
Caleb: "the ai is just pressing z in Cuphead I want it to actually
navigate the whole game"

WHY IT JUST PRESSED Z (diagnosis)
- Old Cuphead mode had ONE behaviour for every screen: hold shoot +
  move, jump/dash on a timer-ish threat check, every 470ms. It never
  looked at whether it was on the title, menu, map, dialogue or boss.
- So on menus/map it just mashed the action/jump (Z) button forever
  and never actually went anywhere.

WHAT'S NEW — state machine, not button spam
- Screen classifier: title / menu / file select / map / dialogue /
  shop / level intro / boss / death / pause / victory / unknown.
  Accessibility text first (Continue, Retry, Resume, Porkrind...),
  vision threat/motion second for canvas ports with no readable text.
- Title: press-any once. Menu/file: taps Continue / 1 Player / Start
  (never Options/Erase/Quit); cursor moves if confirm does nothing.
- Map: walks the overworld holding directions (right/up/down/left
  rotate), releases, tries enter-level, keeps exploring nodes.
- Dialogue: confirm advances, spaced out. Shop: leaves WITHOUT
  buying (Exit/Back/cancel/walk out — never Buy/Equip-spend).
- Level intro (Ready... WALLOP): waits, no mashing. Boss: hold
  shoot, aim, move away, jump/dash ONLY on threat, parry pink.
- Death: waits, taps Retry. Pause: Resume. Victory/contract:
  confirm to continue.
- ANTI Z-SPAM hard rules: confirm at most once per 2.6s, max 3
  confirms in the same state, then it must move/try something else.
  Unknown canvas screens cycle observe -> confirm -> walk right ->
  confirm -> walk up -> confirm -> walk left/down. Every input is
  different and spaced; status pill shows CUPHEAD state.
- Voice (Male Old Computer) announces state changes only: menu,
  map, boss, knocked out/retry, knockout, shop exit. No text spam.
- G menu: "Cuphead — navigate WHOLE game", "Cuphead boss fight
  only" (already in level), "Cuphead control markers 8s".
  Voice: "play cuphead" = whole game, "cuphead boss" = boss only.
- Calibration expanded: directions UP/DOWN, CONFIRM/Z, CANCEL,
  PAUSE added to move/shoot/jump/dash/aim/parry. Markers overlay
  shows all 12 spots for a screenshot.

KEPT FROM BEFORE
Piano Tiles centre-press + left-column fix + ad close, Male Old
Computer voice, no talking text overlay, FlexicX AI DRIVE + vision
avoid + repair/reverse, Explore Phone curious no-repeats (safe
short taps, never delete), offline SmolLM2/Qwen3, premium menu,
big STOP in landscape G panel, drag G to bottom X to remove.

INSTALL / FIRST TEST
Install over v11.8 (same package com.glitchx.glitchai, same signing
cert, updates in place, data + downloaded models kept).
Confirm: glitchai-agent-v11.9-FINAL.apk / 24,163,193 bytes / version 11.9.0
1) Open Cuphead beta, G > Cuphead control markers 8s — screenshot.
   CONFIRM/SHOOT/JUMP/DASH/directions must sit on the real buttons.
   Calibrate any that miss (Play page > Cuphead calibrate).
2) Back at title/menu, G > Cuphead — navigate WHOLE game. Watch:
   menu chosen? map walking? dialogue advancing? level entered?
   boss shooting/avoiding? retry after death? Status pill = state.
Report where it gets stuck + screenshot that screen.

HONEST LIMITS
Beta-port button positions and menu words are guesses until Caleb's
screenshot: a canvas port may expose no accessibility text, so
navigation falls back to spaced exploration inputs + vision, which
can take the wrong map path or miss a level node. Boss vision is
colour/threat-mass detection, not human eyes — hard bosses will
still kill it; retry loop keeps trying. Untested on Oppo A58 /
Caleb's Cuphead beta port.
