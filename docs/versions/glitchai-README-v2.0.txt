GlitchAI Agent v2.0.0 — sustained-hold driving + actual AI model (yes, Llama)
Package com.glitchx.glitchai, updates in place over v1.5, data kept.

WHY v1.x DROVE BAD (Caleb's report: repeated reverse + steering, no forward)
- Gas pulsed 430ms every 950ms, steering taps 110-320ms: tapping, not holding.
- Vision "blocked ahead" false-positives auto-triggered brake+REVERSE recovery
  again and again. Forward gas never got a chance.
- Preset pedal spots are guesses; if GAS point sits on reverse/brake, wrong pedal.

v2 FIX
- Sustained multi-touch hold engine: chained continueStroke segments hold
  GAS FORWARD + steering continuously (900ms segments, updated live).
- Forward-first: reverse NEVER auto. Reverse/brake only on explicit
  button/voice/model command. Crash recovery is explicit only.
- TEST: Hold GAS 3s (forward) — first test. Car must accelerate.
- Show control markers 8s over FlexicX: green GAS dot must sit ON gas pedal,
  red REV on reverse, L/R/WHEEL left. If markers miss, screenshot your latest
  FlexicX layout for Atlas + Calibrate the wrong control. Preset positions are
  best-guess latest layout (steer L 8%/R 22%/wheel 15% left; gas 92%,
  brake 80%, reverse 68% right), NOT verified exact on your phone.
- Real display metrics for landscape; tiny hold-jitter so games register holds.

BARRIER AWARE / CAREFUL (snow map)
- Floating G menu: "Barrier Aware: ON/OFF (snow careful)" toggle.
- Also in app grid + voice: "barrier aware on/off", "careful driving", "snow".
- With driving vision ON: obstacle scores left/center/right; steers away from
  barriers toward clearer side, wider avoidance, throttle capped slower,
  brakes early when barrier dead ahead. Experimental: snow/bright scenes can
  fool it; supervise, STOP anytime.

ACTUAL AI MODEL — YES, LLAMA
AI settings presets:
1) Llama API (Groq) — fast, vision Llama where your account has it.
2) Llama API (OpenRouter) — many Llama, pick vision Llama for screen seeing.
3) Llama API (Together).
4) Ollama on my HP (Wi-Fi) — FREE local Llama: install Ollama on HP,
   ollama pull llama3.2, set OLLAMA_HOST=0.0.0.0, same Wi-Fi, edit preset IP
   to HP address (e.g. 192.168.1.x). Vision: ollama pull llama3.2-vision
   (slow/heavy on laptop). No API key.
5) OpenAI (gpt-4o-mini vision), 6) Gemini (flash vision),
7) Local no-key offline brain (nothing leaves phone).
- API key typed in-app, stored ONLY on this phone. NEVER send keys in chat.
- API models can cost money/use quota; ask mom before paid keys. Test
  connection button included. Edit model name if provider lists a different one.
- On-phone Llama honest limit: small quantized text model might run on Oppo
  A58 but slow, RAM/storage heavy, vision hard — not bundled in v2. API/Ollama
  is the smart route.
- Commands: "ai drive cruise and watch the road", "ask llama open Roblox",
  or any unknown command goes to model if set up. Model returns JSON action
  plan (tap/hold/swipe/type/open/drive/brake/reverse/stop), safety-scanned,
  max 8 actions, blocked: passwords/codes/banking/purchases/deletes.

SCREEN SEEING (screen-mirroring type)
- Enable driving vision (MediaProjection screen share) + AI settings consent
  "Screen -> AI model ON": small JPEG frame sent to YOUR chosen model so it
  sees what you see. API = leaves phone; Ollama HP = home Wi-Fi only.
  Consent OFF = text only + local on-phone road vision. Never enable on
  password/private-chat screens.

VOICE DRIVE
drive cruise/fast/crash-test, faster, slower, left, right, straight, brake,
reverse, stop, barrier aware on/off, careful driving, hold gas test, markers.

FIRST TEST ORDER
1) Install over v1.5, confirm filename/size/version 2.0.0.
2) Accessibility ON (restricted-settings guide if denied) + floating G.
3) FlexicX preset > open FlexicX landscape > G > Show markers: GAS on pedal?
4) G > TEST Hold GAS 3s: car accelerates forward?
5) G > Drive Cruise + Barrier Aware ON + driving vision ON (snow map).
6) AI settings > Llama/Ollama > Save + test.
Report each step; screenshot FlexicX layout/markers if positions miss.

Honest: untested on Oppo A58/FlexicX/model accounts in VM. Accessibility taps
only, no cheats/anti-cheat bypass, single-player/supervised, account rules yours.
