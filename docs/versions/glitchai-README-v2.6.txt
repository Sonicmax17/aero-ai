GlitchAI Agent v2.6.0 — AI DRIVE + vision fix (Oppo A58, FlexicX landscape)
File: glitchai-agent-v2.6-FINAL.apk · 24,114,041 bytes · version 2.6.0/260
Package com.glitchx.glitchai, same cert as v2.5: updates in place, data + downloaded models kept.

CALEB SAID: car drove by itself but only turned right; wants actual AI to drive
with vision, avoid, repair itself, reverse if stuck. AI only, nothing else.
Little G menu must show STOP in landscape. Screenshot layout + car-icon/wrench repair.

RIGHT-TURN BUG (diagnosed): v2.5 vision sampled x8-92%, y52-86% = steering
wheel + pedals HUD. Left zone read as permanent obstacle -> barrier logic
forced steer RIGHT. Inactive steering also tapped wheel centre every segment.
FIX: vision samples road ahead only (x20-80%, y36-74%), deadband+smoothing,
no inactive steering stroke, barrier side-force only when truly blocked,
centre trim + invert, LEFT/STRAIGHT/RIGHT tests.

SCREENSHOT PRESET (tap FlexicX preset to apply): big wheel bottom-left
centre 13%/76% (wheel arc swipe, wheel mode ON), brake pedal 85%/82%,
tall gas pedal 94%/76%, P parking 88%/60%, car icon 76%/24% (calibrate),
wrench repair 82%/24%, green wrench top-left 19%/10%.
G bubble defaults TOP-CENTRE (was right edge blocking speedometer/pedals).
Drag G anywhere; drag to bottom X removes; reopen app adds back.

AI DRIVE (AI only, no timed pattern): offline model (SmolLM2/Qwen3) plans
every ~25s from vision numbers; local vision reflexes see road/barriers
every segment and steer/brake/avoid. Text model cannot see pixels — vision
is local on-phone. If model not downloaded, AI DRIVE says AI unavailable
and does NOT fake it with a timer pattern.
Cruise also uses vision by default: allow screen share (consent), frames
stay on phone, then switch to FlexicX, driving starts itself.
Status pill top: AI DRIVING, road left/straight/right, barrier L/C/R,
motion, steer direction, AI plan.

CRASH/STUCK AUTO-RECOVERY: frame-motion near 0 + barrier centre = stuck.
Brake -> reverse + steer away -> tap little CAR icon (menu) -> wait ->
tap WRENCH (fixes car) -> wait -> resume driving. Max 3 tries, then stops
and asks Caleb. Calibrate CAR icon + WRENCH if markers miss.

BIG STOP: G menu first button is big red STOP, panel scrolls and fits
landscape. Long-press G = STOP too.

FIRST TEST: install over v2.5 -> confirm name/size/version -> FlexicX preset
-> Show markers in FlexicX (WHEEL/GAS/BRAKE/CAR/WRENCH on right spots?)
-> TEST steer LEFT, STRAIGHT, RIGHT (each + gas 2.5s)
-> if STRAIGHT pulls right tap Trim left once, retest
-> G > AI DRIVE > allow screen share > switch FlexicX snow map
-> watch status pill + barrier avoidance + stuck recovery. Screenshot errors.

Honest limits: local vision is simple road/barrier estimate, snow/bright
scenes can fool it; model planning is slow/small; repair taps depend on
calibrated car-icon/wrench spots. Supervise, STOP anytime, single-player.
