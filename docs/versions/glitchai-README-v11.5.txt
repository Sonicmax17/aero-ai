GlitchAI Agent v11.5.0 (1150) — Explore Phone non-repeating long exploration
Caleb: "the ai is just repeating stuff when I do explore phone I actually
want the ai to explore for as long as it wants or etc"

WHY IT REPEATED (diagnosis, Caleb was right)
- v11.2-v11.4 Explore was a fixed 11-step script: drawer, scroll, open
  preferred app, tap first feature, scroll, back, home, repeat, stop.
- Visited apps were cleared every session, phrases were the same lines,
  and it timed out after 120 seconds whether Caleb wanted more or not.

FIXES — CURIOSITY EXPLORER
- Memory: visited apps persist across sessions (prefs) with last-seen
  times; screens (package+labels fingerprint), done features, recent
  actions and spoken phrases are remembered this session.
- App choice is novelty-scored: unvisited apps first, curiosity category
  order rotated/shuffled, least-recently-visited only after the whole
  drawer is exhausted. Say "forget explore memory" to start fresh.
- Inside an app: no fixed script. Each look picks from fresh features
  (Search/Home/Library/Videos/Discover/... not yet opened in that app),
  scroll down/up at varied positions, read-and-dwell, search, or leave
  after a varied 5-10 looks. Same action is not repeated back-to-back.
- Same screen 3 looks in a row = loop detected, backs out elsewhere.
- Offline model planner: every ~50s the downloaded SmolLM2/Qwen3 picks
  one direction (newapp/feature/scroll/search/read/back/drawer) from the
  memory summary. No model downloaded = local curiosity planner, pill
  says which one is running. Honest: text model does not see pixels.
- Duration: runs until Caleb taps G STOP / says "stop exploring".
  Only a 3-hour battery safety cap pauses it, with a spoken summary
  (minutes, apps opened, screens seen).
- Voice/status varied: phrase pools with no-repeat picking, speaks on
  app opens/reads/every 4th look instead of every step. Status pill:
  minutes, apps, screens, planner, current action.
- Settings is look-only: backs out and keeps exploring elsewhere
  instead of ending the session. Never changes settings.

SAFETY KEPT
- Short taps (90ms) and capped scrolls (<=320ms) only. No long-press,
  no FlexicX hold strokes in Explore, never delete/uninstall; a delete
  dialog is cancelled. Private/blocked labels skipped (WhatsApp, Gmail,
  Messages, Phone, Contacts, banking, sign-in, subscribe, install...).
- v11.4 steering avoidance, Piano Tiles, Cuphead beta, retro Old
  Computer voice, offline SmolLM2/Qwen3, premium menu, big STOP kept.

TEST (Caleb, Oppo A58)
1. Install over v11.4, confirm glitchai-agent-v11.5-FINAL.apk /
   24,150,905 bytes / version 11.5.0. Models/data kept.
2. G > Explore phone (or speak "explore my phone"). Let it run 5+ min.
3. Report: does it open different apps than last time, vary what it
   does inside apps, phrases not repeating, pill counting apps/screens?
   Stop with G STOP and check the spoken summary.
4. Run Explore again: it should prefer apps it has not opened yet.
   Screenshot any error or repeat loop.

Honest: untested on Oppo A58 / ColorOS drawer until Caleb tests.
App labels vary by phone; blocked/private apps are skipped on purpose.
