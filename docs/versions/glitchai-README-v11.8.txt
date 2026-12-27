GlitchAI Agent v11.8.0 (1180) — Piano Tiles left-column + middle press fix
Caleb: "when playing piano tiles it sometimes misses and presses the
full left ... isn't it supposed to press every note and not miss cuz
it always misses ok the full left"
Caleb added: "make it press them when the notes are in the middle"

WHY IT MISSED (diagnosis)
- Old vision tracked ONE lowest tile, sampling only each column's
  centre line, then tapped at a fixed 78% hit line. When the tile
  bottom had not reached 78% yet, that tap point was BELOW the black
  tile, on white = miss/game over. Left column suffered most.
- Same-column repeat notes could be skipped or double-tapped because
  "new tile" was guessed from column change / y jump.
- The G bubble overlay could be read as a dark tile.

WHAT'S NEW
- Per-column tile-segment queue: every black segment in all 4 columns
  is detected across the column width (inset samples, never on
  separators/edges) and tracked with a stable ID across frames.
- Press in the middle: a note is tapped when the tile CENTRE reaches
  the middle trigger line (default 55% of screen), and the tap point
  is the centre of the tile itself — never below it on white.
- Left tap inset: column 1 tap x is the column centre (~13.6%),
  clamped inside the column, never the screen edge.
- One tap per tile ID: no double-taps, same-column repeats each get
  their own tap. Two notes at once = two-finger chord tap.
- Long tiles get a longer hold. Adaptive speed from tile velocity
  and ad close (Skip/Close only, never Install/Buy) kept.
- G bubble rect is excluded from tile detection.
- Calibration: Play page + G menu — Column lines TEST 8s (cyan column
  edges, pink dots 1-4 = tap centres, pink middle trigger line),
  Board narrower/wider/reset, Middle trigger earlier/later.
  Voice: "piano column lines".

KEPT FROM BEFORE
Male Old Computer voice, no talking text overlay, FlexicX AI DRIVE +
vision avoid + repair/reverse, Explore Phone curious no-repeats
(safe short taps, never delete), Cuphead beta avoid/shoot/parry,
offline SmolLM2/Qwen3, premium menu, big STOP in landscape G panel,
drag G to bottom X to remove, reopen app to add back.

INSTALL / FIRST TEST
Install over v11.7 (same package com.glitchx.glitchai, same signing
cert, updates in place, data + downloaded models kept).
Confirm: glitchai-agent-v11.8-FINAL.apk / 24,155,001 bytes / version 11.8.0
1) Open Piano Tiles, G > Piano column lines TEST — dot 1 must sit
   inside the left column, pink line across the middle. Screenshot
   if dot 1 is off; use Board narrower/wider to line edges up.
2) Start a song, G > Piano Tiles AI. Notes should press as each
   tile centre crosses the middle, including full-left notes.
Report: left notes hit now? early/late (adjust Middle trigger)?
any white-tile press? Screenshot errors.

HONEST LIMITS
Vision is on-phone dark-segment detection, not human eyes: very fast
songs, coloured/long tiles, or a board layout far from full-width can
still miss. Accessibility-screenshot fallback (~1 fps) is too slow for
fast songs — MediaProjection vision consent gives the fast frames.
Untested on Oppo A58 / Caleb's Piano Tiles version.
