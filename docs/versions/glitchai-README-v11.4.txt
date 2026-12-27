GlitchAI Agent v11.4.0 (1140) — actual AI driving steering avoidance fix
Caleb: "the ai is only going forward and not turning to avoid stuff like trees houses or barriers I want the actual ai driving"

WHY IT WENT STRAIGHT (diagnosis)
1. Wheel arc swept slowly for the whole stroke and released the instant it
   reached the angle -> wheel snapped back, almost no held turn.
2. Obstacle thresholds centre>0.50 / side>0.78 almost never fired.
3. Road-centroid vision on snow reads centre = straight; deadband 0.18 +
   rate-limit 0.28-0.42/segment further killed steering.
4. Wheel mode defaulted OFF if preset never tapped: button taps inside the
   wheel graphic do nothing. Caleb uses the wheel.

FIXES
- Wheel path: fast sweep to target angle (up to ~108deg at strength 1.3x),
  then HOLD near that angle for most of the stroke, sustained with gas
  (multi-touch), full 650ms segment. Counter-steer when obstacle clears.
- Steering strength calibration 0.6x-1.8x (default 1.3x): Drive page and
  G menu - / + buttons. TEST LEFT/RIGHT must visibly turn AND hold.
- Vision: obstacle = saturated/dark/green trees/brown houses/barriers,
  wider sample x16-84% y32-70%, faster smoothing, scale up.
- Avoidance: centre>0.30 steer away 0.8-1.0 + brake >0.55; side>0.42
  steer away 0.7. Steer toward freest zone every segment.
- Deadband 0.07, rate-limit 0.45-0.65, AI planner every 9s, bias 0.55.
- Wheel mode + Barrier Aware default ON (one-time migration).
- Status pill: obstacle L/C/R + steer direction + degrees + strength.
- No vision >3s in AI DRIVE: brakes, says allow screen share. No blind
  straight driving.

TEST (Caleb, Oppo A58, FlexicX)
1. Install over v11.3, confirm glitchai-agent-v11.4-FINAL.apk / 24,142,713
   bytes / version 11.4.0. Models/data kept.
2. FlexicX preset + Show markers. TEST LEFT then TEST RIGHT: wheel must
   visibly turn and hold ~2.5s with gas. If weak, Steering strength +.
3. G > AI DRIVE, snow/city map with trees/houses/barriers. Watch pill:
   obstacle C rising -> AVOID-centre, steer degrees left/right, brake.
4. Report: tests turn? avoidance steer? strength used? Screenshot pill.

Honest: offline text model plans, local vision reflexes see/avoid. Perfect
driving not guaranteed. Untested on Oppo/FlexicX until Caleb tests.
