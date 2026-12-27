GlitchAI Agent v2.5.0 — model cards visible + picker bug fix + RAM-light load
File: glitchai-agent-v2.5-FINAL.apk · version 2.5.0 / 250 · package com.glitchx.glitchai
Install over v2.4, data + downloaded Qwen3 kept. Do not uninstall.

WHAT WAS WRONG (Caleb screenshot)
Choose model dialog had a long message that pushed the tappable SmolLM2/Qwen3
list off-screen, leaving only CANCEL. And Test failed to start the model,
likely RAM pressure on Oppo A58.

FIXED
- Offline AI page: two direct model cards, always visible.
  SmolLM2 360M card: Download / Test / Use this.
  Qwen3 0.6B card: Downloaded/Test/Use this, ACTIVE badge on active model.
- Choose model picker: title + single-choice tappable list, Use selected /
  Download selected / Cancel. No long message.
- RAM-light load: 512 context, 2 CPU threads; automatic retry 256 context,
  1 thread. Free-RAM check before load (about 650 MB SmolLM2, 850 MB Qwen3),
  plain error category (RAM / tokenizer / native library / model file /
  unknown) with short reason, no stack trace.
- Download bar/%/MB/speed/ETA/notification kept. Simple home kept.

FIRST TEST
1. Install over v2.4. Confirm version 2.5.0.
2. Offline AI page: you should SEE both cards.
3. SmolLM2 card > Download (374 MB, Wi-Fi) OR Qwen3 card > Test.
4. Close FlexicX/other apps before Test. First load slow.
5. Report: cards visible? download bar moves? Test reply or error category?

Honest: untested on Oppo A58 install/cards/download/model load. Text models
cannot see FlexicX; barrier vision stays local.
