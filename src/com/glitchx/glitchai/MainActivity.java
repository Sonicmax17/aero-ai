package com.glitchx.glitchai;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.AlarmClock;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.media.projection.MediaProjectionManager;
import android.view.MotionEvent;
import android.view.View;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    private EditText cmd;
    private TextView status, output;
    private TextView pillAccess, pillVision, pillStop, pillMode;
    private boolean torchOn = false;
    private TextView driveStatus;
    private final android.os.Handler driveHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private boolean driving = false; private int driveMode = 0, driveTick = 0, stuckTicks = 0; private float lastSteer = 0;
    private String calibrating = null;
    private int pendingDriveMode = -1;
    private LinearLayout root; private String page = "home"; private String lastSay = "";
    private ProgressBar dlBar; private TextView dlTitle, dlDetail;
    private Button dlBtn, dlPauseBtn, dlTestBtn;
    private TextView[] modelTitle, modelDetail; private Button[] modelPrimary, modelTest, modelUse;
    private final android.os.Handler uiHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable dlPoll = new Runnable(){ public void run(){ updateDownloadUi(); uiHandler.postDelayed(this,600); } };
    // v5 PREMIUM: Chestnut grey + glass cards + cyan/violet game accents.
    private static final int BG = Color.rgb(17,19,23), CARD = Color.rgb(43,47,54),
        CARD2 = Color.rgb(31,34,40), TXT = Color.rgb(242,245,247), MUT = Color.rgb(166,174,182),
        ACC = Color.rgb(94,225,255), RED = Color.rgb(224,32,48), GRN = Color.rgb(35,190,112),
        VIOLET = Color.rgb(126,92,255);


    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        AiClient.ensureLocalDefault(this);
        SharedPreferences sp0 = getSharedPreferences("glitchai", MODE_PRIVATE);
        if (!sp0.contains("vision_always_on")) sp0.edit().putBoolean("vision_always_on", true).apply();
        ScrollView scroll = new ScrollView(this); scroll.setBackgroundColor(BG);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL); root.setPadding(28,24,28,56);
        scroll.addView(root); setContentView(scroll);
        showPage("home");
        handleVisionDriveIntent(getIntent());
        say("Hi Caleb! v12.5: Cuphead actually shoots now — boss detection fixed, sustained shoot hold, Normal difficulty not Simple, avoid attacks. Piano screen-middle + Qwen3 stay.");
        uiHandler.post(dlPoll);
    }
    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i); setIntent(i); handleVisionDriveIntent(i);
    }
    private void handleVisionDriveIntent(Intent i) {
        if (i != null && i.hasExtra("vision_drive_mode")) {
            pendingDriveMode = i.getIntExtra("vision_drive_mode", 0);
            showPage("drive");
            say("Allow screen share so AI vision can see FlexicX. Frames stay on this phone. After Allow, switch to FlexicX — driving starts by itself.");
            requestVision();
        }
    }
    @Override protected void onDestroy(){ uiHandler.removeCallbacks(dlPoll); super.onDestroy(); }
    private void header(String title, String sub, boolean back){
        LinearLayout head = card();
        head.setBackground(gradient(Color.rgb(48,54,66), Color.rgb(25,29,38), 28));
        if(back){ Button bk=bigBtn("‹  Back", CARD); bk.setOnClickListener(v->showPage(page.startsWith("set_")?"settings":"home")); head.addView(bk); }
        head.addView(tv(title, 30, TXT, true));
        head.addView(tv(sub, 15, MUT, false));
        status = tv("", 15, ACC, true); head.addView(status);
        LinearLayout pills = new LinearLayout(this); pills.setOrientation(LinearLayout.HORIZONTAL);
        pillAccess = pill("Accessibility: OFF"); pillVision = pill("Vision: OFF"); pillStop = pill("STOP: ready");
        pills.addView(pillAccess); pills.addView(pillVision); pills.addView(pillStop);
        head.addView(pills);
        pillMode = pill("Mode: LOCAL"); head.addView(pillMode);
        root.addView(head);
    }
    private Button stopBtn(){ Button stop=bigBtn("■  STOP", RED);
        stop.setOnClickListener(v->{ driving=false; driveHandler.removeCallbacksAndMessages(null);
            AgentService.emergencyStop(); say("STOPPED. Run a new command to arm again."); refresh(); });
        return stop; }
    private void outputCard(){
        root.addView(section("Aero AI says"));
        output = tv(lastSay, 15, TXT, false); output.setBackground(round(CARD2,18)); output.setPadding(24,24,24,24);
        root.addView(output);
    }
    private void showPage(String p){
        page=p; root.removeAllViews(); dlBar=null; dlTitle=null; dlDetail=null; dlBtn=null; dlPauseBtn=null; dlTestBtn=null; modelTitle=null; modelDetail=null; modelPrimary=null; modelTest=null; modelUse=null; driveStatus=null;
        switch(p){
        case "drive":
            header("🏎 Drive","FlexicX · steering left, pedals right · you supervise",true);
            root.addView(stopBtn());
            root.addView(grid(new String[][]{
                {"🤖 AI DRIVE","ai_drive"},{"🐢 Cruise + vision","drive_cruise"},
                {"🚗 Fast","drive_fast"},{"💥 Crash-test","drive_crash"},
                {"🛑 Stop driving","drive_stop"},{"🚧 Barrier Aware ON/OFF","barrier_toggle"},
                {"❄ Careful (snow)","careful"},{"👁 Enable vision","drive_vision"},
                {"🧪 TEST steer LEFT","steer_left"},{"🧪 TEST STRAIGHT","steer_straight"},
                {"🧪 TEST steer RIGHT","steer_right"},{"🎯 Trim ◀ fix right pull","trim_left"},
                {"🎯 Trim ▶ fix left pull","trim_right"},{"🔀 Invert steering","steer_invert"},
                {"💪 Steering strength −","steer_weaker"},{"💪 Steering strength + MORE TURN","steer_stronger"},
                {"🧪 TEST: Hold GAS 3s","hold_gas"},{"🎯 Show markers 8s","markers"},
                {"🎤 Speak in-game help","speak_help"},{"🩹 Repair now (car+wrench)","repair_now"},
            }));
            driveStatus=tv("AI DRIVE = offline AI model plans + local vision sees/avoids + auto repair/reverse if stuck. No timed pattern. A menu has big red STOP in landscape.",14,ACC,false);
            root.addView(driveStatus); break;
        case "play":
            header("🎮 Play","😈 ULTIMATE PLAYER · Piano Tiles · Cuphead · Minecraft · Roblox",true);
            root.addView(stopBtn());
            root.addView(tv("😈 ULTIMATE PLAYER (single-player supervised): vision helpers, no multiplayer cheating/anti-cheat bypass. Some games block accessibility/overlay.",14,MUT,false));
            root.addView(grid(new String[][]{
                {"⛏ Minecraft anti-AFK","mc_afk"},{"⛏ Minecraft look","mc_look"},
                {"⛏ Minecraft chat…","mc_chat"},{"🎮 Roblox joystick","rb_joy"},
                {"🎮 Roblox jump","rb_jump"},{"🎮 Roblox chat…","rb_chat"},
                {"🕹 Generic player","generic_player"},
                {"🎹 Piano centre + ad close","piano_ai"},{"🎹 Piano FAST","piano_fast"},
                {"🎹 Screen-middle line earlier","piano_early"},{"🎹 Screen-middle line later","piano_late"},
                {"🎹 Column lines TEST 8s","piano_lines"},{"🎹 Board narrower","piano_narrow"},
                {"🎹 Board wider","piano_wide"},{"🎹 Board reset","piano_board_reset"},
                {"☕ Cuphead navigate WHOLE game","cuphead_ai"},{"☕ Cuphead boss only","cuphead_boss"},
                {"☕ Cuphead markers 8s","cup_markers"},{"☕ TEST SHOOT hold 3s","cup_test_shoot"},{"☕ Cuphead beta preset","cup_preset"},{"☕ Cuphead calibrate","cup_cal"},
            })); break;
        case "daily":
            header("📱 Daily","Use the phone for me",true);
            commandCard();
            root.addView(grid(new String[][]{
                {"📱 Explore phone — curious, no repeats","explore_phone"},{"📱 Open app…","openapp"},{"🔎 Search YouTube…","yt"},
                {"⏰ Alarm 7:00","alarm"},{"⏱ Timer 5 min","timer"},
                {"🔦 Flashlight","torch"},{"🔊 Volume up","volup"},
                {"🏠 Home","home"},{"◀ Back","back"},
                {"📖 Read screen","read"},{"🌅 Morning routine","routine_morning"},
                {"🎮 Game routine","routine_game"},{"▶ Saved routine","routine_play"},
            })); break;
        case "offline": buildOfflinePage(); break;
        case "settings":
            header("⚙ Settings","Everything advanced lives here",true);
            LinearLayout c=card();
            c.addView(rowBtn("Accessibility","Denied guide, turn control ON, coach mode",()->showPage("set_access")));
            c.addView(rowBtn("Floating A bubble","Show, size, remove (drag to X)",()->showPage("set_bubble")));
            c.addView(rowBtn("FlexicX controls","Preset, calibrate, wheel/buttons, sensitivity",()->showPage("set_flexicx")));
            c.addView(rowBtn("AI brain","LOCAL default · Ollama/Llama/Gemini cloud optional",()->showPage("set_brain")));
            c.addView(rowBtn("Offline model","Choose, delete, catalog + licenses",()->showPage("set_model")));
            c.addView(rowBtn("Vision","Driving vision + screen-to-AI consent",()->showPage("set_vision")));
            c.addView(rowBtn("AI voice — Male Old Computer","Male retro old-AI voice · test · pitch/speed · mute",()->showPage("set_voice")));
            c.addView(rowBtn("Safety & log","What it does/doesn't do, action log",()->showPage("set_safety")));
            root.addView(c); break;
        case "set_access":
            header("Accessibility","Control taps inside apps/games",true);
            LinearLayout a=card();
            a.addView(rowBtn("Accessibility was DENIED? Read this first","Restricted settings guide — ask mom if unsure",()->quick("guide_restricted")));
            a.addView(rowBtn("Turn Accessibility ON","Settings › Accessibility › Aero AI control",()->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));
            a.addView(rowBtn("App info (Allow restricted settings)","Settings › Apps › Aero AI › ⋮",()->quick("app_info")));
            a.addView(rowBtn("No-accessibility coach mode","Daily + A coach cues. Cannot tap in games",()->quick("noaccess")));
            root.addView(a); break;
        case "set_bubble":
            header("Floating A","Small menu over your game",true);
            root.addView(tv("Tap A: Drive / Play / Use phone / STOP. Drag A to bottom-middle ✕ to remove it. Reopen Aero AI to add it back. Long-press A = STOP.",14,MUT,false));
            LinearLayout bb=card();
            bb.addView(rowBtn("Show floating A bubble","Allow display over other apps first",this::showBubble));
            bb.addView(rowBtn("G size: Small / Medium","Small 42dp default · Medium 52dp",this::toggleBubbleSize));
            bb.addView(rowBtn("Remove A bubble","Reopen Aero AI to add it back",this::removeBubble));
            root.addView(bb); break;
        case "set_flexicx":
            header("FlexicX controls","Left steering · right pedals",true);
            root.addView(grid(new String[][]{
                {"🏎 FlexicX preset","drive_preset"},{"🎯 Calibrate controls","drive_cal"},
                {"⭕ Buttons / wheel swipe","drive_wheel"},{"🎛 Sensitivity guide","drive_sens"},
                {"🔄 Crash recovery","drive_recover"},{"🩹 Repair / reset help","drive_repair"},
                {"🧪 TEST: Hold GAS 3s","hold_gas"},{"🎯 Show markers 8s","markers"},
                {"🧪 TEST steer LEFT","steer_left"},{"🧪 TEST STRAIGHT","steer_straight"},
                {"🧪 TEST steer RIGHT","steer_right"},{"🎯 Trim ◀ fix right pull","trim_left"},
            })); break;
        case "set_brain":
            header("AI brain","LOCAL first — nothing leaves your phone",true);
            root.addView(tv("Gemini Nano needs a supported flagship with AICore (A58 expected unsupported). Gemini/Llama API = cloud, optional, key in-app only.",14,MUT,false));
            root.addView(grid(new String[][]{
                {"🟢 LOCAL mode","local_mode"},{"✨ Gemini Nano check","gemini_nano"},
                {"🤖 AI settings","ai_settings"},{"🔌 Test connection","ai_test"},
                {"🎤 Voice command","voice"},
            })); break;
        case "set_model":
            header("Offline model","Qwen3 smarter (v12.4 engine fix) · SmolLM2 lighter fallback",true);
            root.addView(grid(new String[][]{
                {"🤖 Choose model…","offline_choose"},{"📋 Catalog + licenses","offline_catalog"},
                {"🗑 Delete model","offline_delete"},{"⬇ Download / resume","page_offline"},
            })); break;
        case "set_vision":
            header("Vision","On-phone road/barrier estimate",true);
            root.addView(grid(new String[][]{
                {"👁 Vision always ON/OFF","vision_always"},{"👁 One-time screen consent","drive_vision"},
                {"🚧 Barrier Aware ON/OFF","barrier_toggle"},{"🤖 AI DRIVE","ai_drive"},
                {"🎮 Open FlexicX & play map","flexicx_auto"},{"👁 Vision status","vision_status"},
                {"👁 Screen → AI consent","ai_vision_toggle"},
            })); break;
        case "set_voice":
            header("AI voice — retro","Male Old Computer AI voice 🔊",true);
            root.addView(tv(Voice.describe(this)+"\nMale Old Computer picks a male TTS voice on your phone if one exists, else extra-low pitch fallback. Retro: low flat pitch, slow chunked words with pauses, optional old spelling (A. I.). Spanish needs Spanish TTS data; falls back to English if missing. Language buttons keep your retro preset.",14,MUT,false));
            root.addView(grid(new String[][]{
                {"🖥 Male Old Computer (default)","voice_male_old_computer"},{"💻 Old Computer AI","voice_old_computer"},
                {"🤖 Original AI","voice_original_ai"},{"🦾 Retro Robot","voice_retro_robot"},
                {"💾 2000s TTS","voice_2000s"},{"🕹 Arcade","voice_arcade"},
                {"🏭 Deep Machine","voice_deep_machine"},{"🗣 Test voice","voice_test"},
                {"🔊 Voice ON / mute","voice_toggle"},{"🚫 Voice text overlay OFF/ON","voice_text_toggle"},{"🔤 Old spelling ON/OFF","voice_spelling"},
                {"😊 Friendly voice","voice_friendly"},{"🖥 Male voice again","voice_male_old_computer"},
                {"🇲🇽 Spanish (keep retro)","voice_spanish"},{"🇺🇸 English (keep retro)","voice_english"},
                {"🎵 Pitch up","voice_pitch_up"},{"🎵 Pitch down","voice_pitch_down"},
                {"⏩ Speed up","voice_rate_up"},{"⏪ Speed down","voice_rate_down"},
            })); break;
        case "set_safety":
            header("Safety & log","You supervise — STOP always",true);
            root.addView(tv("Never passwords/codes, banking, purchases or deletes. Call/message = draft + your confirmation.",14,MUT,false));
            root.addView(grid(new String[][]{
                {"🛡 What it does / doesn't","guide_permissions"},{"📜 Action log","log"},
                {"💾 Save routine","routine_save"},{"⚙ Phone Settings","settings"},
            })); break;
        default: // home
            header("✦ Aero AI","ULTIMATE PLAYER · v12.5.0 · 🎹 Piano · ☕ Cuphead · speak in-game with A",false);
            Button hero=bigBtn("🤖  AI DRIVE  —  offline AI + vision", GRN);
            hero.setTextSize(20); hero.setPadding(24,34,24,34);
            hero.setBackground(gradient(Color.rgb(24,150,92), Color.rgb(18,92,120), 24));
            hero.setOnClickListener(v->quick("ai_drive")); root.addView(hero);
            Button autoHero=bigBtn("🎮  Open FlexicX & play a map — AI does it", Color.rgb(20,130,90));
            autoHero.setTextSize(18); autoHero.setPadding(24,28,24,28);
            autoHero.setBackground(gradient(Color.rgb(20,140,100), Color.rgb(24,92,150), 24));
            autoHero.setOnClickListener(v->quick("flexicx_auto")); root.addView(autoHero);
            Button speakHero=bigBtn("🎤  Speak to Aero AI", VIOLET);
            speakHero.setBackground(gradient(VIOLET, Color.rgb(52,92,220), 24));
            speakHero.setOnClickListener(v->voiceInput()); root.addView(speakHero);
            // v12.2 Caleb: Piano/Cuphead were buried in Play page. BIG direct home buttons.
            Button pianoHero=bigBtn("🎹  PIANO TILES MODE  —  tap to play", Color.rgb(90,60,180));
            pianoHero.setTextSize(20); pianoHero.setPadding(24,34,24,34);
            pianoHero.setBackground(gradient(Color.rgb(110,70,210), Color.rgb(60,40,150), 24));
            pianoHero.setOnClickListener(v->quick("piano_ai")); root.addView(pianoHero);
            Button cupHero=bigBtn("☕  CUPHEAD MODE  —  tap to play", Color.rgb(180,70,40));
            cupHero.setTextSize(20); cupHero.setPadding(24,34,24,34);
            cupHero.setBackground(gradient(Color.rgb(210,90,45), Color.rgb(150,45,35), 24));
            cupHero.setOnClickListener(v->quick("cuphead_ai")); root.addView(cupHero);
            root.addView(tv("🎹 Piano: switch to Piano Tiles after tapping.  ☕ Cuphead: switch to Cuphead (menu/map/boss).  ■ STOP is in the A menu.",14,ACC,false));
            root.addView(setupChecklistCard());
            root.addView(tileRow(
                new String[]{"🏎 Drive","FlexicX Cruise / Fast\nBarrier Aware","page_drive"},
                new String[]{"🎮 Play","Piano · Cuphead\nUltimate Player","page_play"}));
            root.addView(tileRow(
                new String[]{"📱 Daily","Open apps · alarms\nUse the phone","page_daily"},
                new String[]{"🤖 Offline AI","SmolLM2 / Qwen3\nDownload status","page_offline"}));
            LinearLayout homeRows=card();
            homeRows.addView(rowBtn("⚙ Settings","Accessibility, A bubble, calibration, AI brain, vision, safety",()->showPage("settings")));
            homeRows.addView(rowBtn("● Floating A bubble","Show the small A over your game",this::showBubble));
            root.addView(homeRows);
            root.addView(stopBtn());
            commandCard();
            break;
        }
        outputCard(); refresh(); updateDownloadUi();
    }

    // v10 public-try onboarding: one clear checklist, plain language.
    private LinearLayout setupChecklistCard(){
        LinearLayout c=card();
        c.addView(tv("✅ Setup checklist — do these once",18,TXT,true));
        boolean access=AgentService.isRunning();
        boolean overlay=Settings.canDrawOverlays(this);
        boolean mic=checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED;
        boolean vision=VisionService.fresh();
        boolean model=false; try { model=OfflineAi.installed(this, OfflineAi.selected(this)); } catch(Exception ignored) {}
        c.addView(tv((access?"✅":"⬜")+" 1 Accessibility control "+(access?"ON":"— Settings › Accessibility › Aero AI"),15,access?GRN:MUT,false));
        c.addView(tv((overlay?"✅":"⬜")+" 2 Floating A over apps "+(overlay?"allowed":"— allow display over other apps"),15,overlay?GRN:MUT,false));
        c.addView(tv((mic?"✅":"⬜")+" 3 Microphone for Speak "+(mic?"allowed":"— tap Speak once and allow"),15,mic?GRN:MUT,false));
        c.addView(tv((vision?"✅":"⬜")+" 4 👁 Vision always ON "+(vision?"— "+VisionService.statusText():"— one Android screen-share Allow, then it stays on"),15,vision?GRN:MUT,false));
        c.addView(tv((model?"✅":"⬜")+" 5 Offline AI model "+(model?"downloaded":"— Offline AI › Download SmolLM2 (Wi-Fi)"),15,model?GRN:MUT,false));
        c.addView(tv("Then: tap 🎮 Open FlexicX & play a map. AI taps press-any-key → menu → map → drives. Big red STOP in A menu. You supervise.",14,ACC,false));
        LinearLayout row=new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
        Button b1=bigBtn("⚙ Accessibility",CARD); b1.setOnClickListener(v->showPage("set_access"));
        Button b2=bigBtn("👁 Vision consent",CARD); b2.setOnClickListener(v->quick("drive_vision"));
        Button b3=bigBtn("🤖 Offline AI",CARD); b3.setOnClickListener(v->showPage("offline"));
        row.addView(b1,new LinearLayout.LayoutParams(0,-2,1));
        row.addView(b2,new LinearLayout.LayoutParams(0,-2,1));
        row.addView(b3,new LinearLayout.LayoutParams(0,-2,1));
        c.addView(row);
        return c;
    }
    private void commandCard(){
        root.addView(section("Tell Aero AI"));
        LinearLayout cmdCard=card();
        cmd=new EditText(this);
        cmd.setHint("Say/type: hey drive and avoid crashing · explore the city · curves careful");
        cmd.setTextColor(TXT); cmd.setHintTextColor(MUT); cmd.setTextSize(17);
        cmd.setBackground(round(CARD,18)); cmd.setPadding(24,24,24,24); cmd.setMinLines(2);
        cmdCard.addView(cmd);
        LinearLayout row=new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
        Button run=bigBtn("▶ RUN",GRN); run.setOnClickListener(v->runCommand(cmd.getText().toString()));
        Button voice=bigBtn("🎤 Voice",CARD); voice.setOnClickListener(v->voiceInput());
        row.addView(run,new LinearLayout.LayoutParams(0,-2,1));
        row.addView(voice,new LinearLayout.LayoutParams(0,-2,1));
        cmdCard.addView(row); root.addView(cmdCard);
    }
    private void showBubble(){
        if(Settings.canDrawOverlays(this)){ getSharedPreferences("glitchai",MODE_PRIVATE).edit().putBoolean("bubble_removed",false).apply();
            startService(new Intent(this,OverlayService.class)); AgentService.refreshBubble();
            say("Small A bubble shown. Drag it to the bottom-middle X to remove it; reopen Aero AI to add it back."); }
        else try{ startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()))); }
        catch(Exception e){ startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)); }
    }
    private void toggleBubbleSize(){
        SharedPreferences sp=getSharedPreferences("glitchai",MODE_PRIVATE);
        String next="small".equals(sp.getString("bubble_size","small"))?"medium":"small";
        sp.edit().putString("bubble_size",next).apply();
        OverlayService.applySizeNow(); AgentService.applySizeNow();
        say("A bubble size: "+next+(next.equals("small")?" (42dp)":" (52dp)")+".");
    }
    private void removeBubble(){
        OverlayService.removeBubbleNow();
        if(AgentService.instance!=null) AgentService.instance.removeBubbleCompletely();
        getSharedPreferences("glitchai",MODE_PRIVATE).edit().putBoolean("bubble_removed",true).apply();
        say("A bubble removed. Reopen Aero AI to add it back.");
    }
    private void buildOfflinePage(){
        header("🤖 Offline AI","Pick a model card below · no key · offline after download",true);
        root.addView(tv("v12.4 Qwen3 fix: tap Test on Qwen3 card — already-downloaded file stays, no re-download. If Qwen3 fails, Aero auto-falls back to SmolLM2. ACTIVE = model Aero AI uses.",15,ACC,false));
        int n=OfflineAi.MODELS.length;
        modelTitle=new TextView[n]; modelDetail=new TextView[n];
        modelPrimary=new Button[n]; modelTest=new Button[n]; modelUse=new Button[n];
        for(int i=0;i<n;i++){
            final OfflineAi.Model m=OfflineAi.MODELS[i]; final int idx=i;
            LinearLayout c=card();
            modelTitle[i]=tv("",20,TXT,true); c.addView(modelTitle[i]);
            modelDetail[i]=tv("",15,MUT,false); c.addView(modelDetail[i]);
            modelPrimary[i]=bigBtn("⬇ Download",GRN);
            modelPrimary[i].setOnClickListener(v->downloadModel(m)); c.addView(modelPrimary[i]);
            LinearLayout row=new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
            modelTest[i]=bigBtn("🧪 Test",CARD);
            modelTest[i].setOnClickListener(v->testModel(m));
            modelUse[i]=bigBtn("Use this",CARD);
            modelUse[i].setOnClickListener(v->useModel(m));
            row.addView(modelTest[i],new LinearLayout.LayoutParams(0,-2,1));
            row.addView(modelUse[i],new LinearLayout.LayoutParams(0,-2,1));
            c.addView(row); root.addView(c);
        }
        LinearLayout c=card();
        dlTitle=tv("",18,TXT,true); c.addView(dlTitle);
        dlBar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        dlBar.setMax(1000); dlBar.setProgress(0);
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-1,44); bp.setMargins(0,16,0,8); dlBar.setLayoutParams(bp);
        c.addView(dlBar);
        dlDetail=tv("",16,ACC,true); c.addView(dlDetail);
        c.addView(tv("Downloading? Bar moves, % and MB go up, speed + time left here, notification outside app. Keep Wi-Fi on.",14,MUT,false));
        dlBtn=bigBtn("⬇ Download active model",GRN); dlBtn.setOnClickListener(v->quick("offline_download")); c.addView(dlBtn);
        LinearLayout row=new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
        dlPauseBtn=bigBtn("⏸ Pause",CARD); dlPauseBtn.setOnClickListener(v->quick("offline_pause"));
        dlTestBtn=bigBtn("🧪 Test active",CARD); dlTestBtn.setOnClickListener(v->quick("offline_test"));
        row.addView(dlPauseBtn,new LinearLayout.LayoutParams(0,-2,1));
        row.addView(dlTestBtn,new LinearLayout.LayoutParams(0,-2,1));
        c.addView(row); root.addView(c);
        root.addView(grid(new String[][]{
            {"🎤 Ask offline AI…","offline_ask"},{"🏎 Offline drive plan","offline_drive"},
            {"🤖 Choose model…","offline_choose"},{"🗑 Delete active model","offline_delete"},
        }));
    }
    private void useModel(OfflineAi.Model m){
        getSharedPreferences("glitchai",MODE_PRIVATE).edit().putString("offline_model",m.id).apply();
        OfflineAi.closeEngine(); say("Active offline model: "+m.name+"\n"+OfflineAi.status(this)); updateDownloadUi();
    }
    private void testModel(OfflineAi.Model m){
        useModel(m);
        if(!OfflineAi.installed(this,m)){ say(m.name+" is not downloaded yet. Tap Download on its card above (Wi-Fi)."); return; }
        offlineAsk("Reply exactly: "+(m.id.startsWith("qwen")?"QWEN3 OK":"SMOLLM2 OK")+" — I run offline on Caleb Oppo A58.");
    }
    private void downloadModel(OfflineAi.Model m){
        useModel(m);
        if(OfflineAi.installed(this,m)){ say("✅ Already downloaded: "+m.name+". Tap Test on its card."); updateDownloadUi(); return; }
        if(OfflineAi.downloading){ say("Already downloading "+OfflineAi.dlModelName+" — watch the bar below."); return; }
        offlineDownload();
    }
    private void updateDownloadUi(){
        if(dlBar==null) return;
        OfflineAi.Model m=OfflineAi.selected(this);
        boolean installed=OfflineAi.installed(this,m);
        java.io.File part=OfflineAi.partFile(this,m);
        long done=OfflineAi.downloading?OfflineAi.dlDone:(installed?m.bytes:(part.exists()?part.length():0));
        long total=m.bytes; int pct=total>0?(int)Math.min(100,done*100/total):0;
        dlBar.setProgress(total>0?(int)Math.min(1000,done*1000/total):0);
        if(installed && !OfflineAi.downloading){
            dlTitle.setText("✅ Downloaded — "+m.name);
            dlDetail.setText("100% · "+OfflineAi.mb(done)+" / "+OfflineAi.mb(total)+" · ready offline. Tap Test.");
            dlBtn.setText("✅ Downloaded"); dlBtn.setEnabled(false);
            dlPauseBtn.setEnabled(false); dlTestBtn.setEnabled(true);
        } else if(OfflineAi.downloading){
            dlTitle.setText("⬇ Downloading… "+m.name);
            dlDetail.setText(pct+"% · "+OfflineAi.mb(done)+" / "+OfflineAi.mb(total)
                +" · "+OfflineAi.speedText(OfflineAi.dlSpeedBps)+" · "+OfflineAi.etaText(OfflineAi.dlEtaSec)+" left");
            dlBtn.setText("⬇ Downloading… "+pct+"%"); dlBtn.setEnabled(false);
            dlPauseBtn.setEnabled(true); dlTestBtn.setEnabled(false);
        } else if(done>0){
            dlTitle.setText("⏸ Paused — "+m.name);
            dlDetail.setText(pct+"% · "+OfflineAi.mb(done)+" / "+OfflineAi.mb(total)+" · tap Resume, progress kept.");
            dlBtn.setText("▶ Resume download"); dlBtn.setEnabled(true);
            dlPauseBtn.setEnabled(false); dlTestBtn.setEnabled(false);
        } else {
            dlTitle.setText("Not downloaded — "+m.name);
            dlDetail.setText("0% · 0 MB / "+OfflineAi.mb(total)+" · Wi-Fi + charger, then tap Download.");
            dlBtn.setText("⬇ Download ("+OfflineAi.mb(total)+")"); dlBtn.setEnabled(true);
            dlPauseBtn.setEnabled(false); dlTestBtn.setEnabled(false);
        }
        if(modelTitle!=null){
            OfflineAi.Model active=OfflineAi.selected(this);
            for(int i=0;i<OfflineAi.MODELS.length;i++){
                OfflineAi.Model mm=OfflineAi.MODELS[i];
                boolean inst=OfflineAi.installed(this,mm);
                java.io.File pp=OfflineAi.partFile(this,mm);
                long dd=(OfflineAi.downloading&&mm.id.equals(OfflineAi.dlModelId))?OfflineAi.dlDone:(inst?mm.bytes:(pp.exists()?pp.length():0));
                int pc=mm.bytes>0?(int)Math.min(100,dd*100/mm.bytes):0;
                modelTitle[i].setText((mm.id.equals(active.id)?"● ACTIVE · ":"○ ")+mm.name);
                modelDetail[i].setText(mm.info+"\n"+(inst?"✅ Downloaded · "+OfflineAi.mb(dd)+" · tap Test"
                    :(OfflineAi.downloading&&mm.id.equals(OfflineAi.dlModelId)?"⬇ Downloading "+pc+"% · "+OfflineAi.mb(dd)+" / "+OfflineAi.mb(mm.bytes)+" · "+OfflineAi.speedText(OfflineAi.dlSpeedBps)+" · "+OfflineAi.etaText(OfflineAi.dlEtaSec)+" left"
                    :(dd>0?"⏸ Paused "+pc+"% · "+OfflineAi.mb(dd)+" / "+OfflineAi.mb(mm.bytes)+" · tap Resume"
                    :"Not downloaded · "+OfflineAi.mb(mm.bytes)+" · Wi-Fi, tap Download"))));
                modelPrimary[i].setText(inst?"✅ Downloaded":(OfflineAi.downloading&&mm.id.equals(OfflineAi.dlModelId)?"⬇ Downloading "+pc+"%":(dd>0?"▶ Resume download":"⬇ Download "+OfflineAi.mb(mm.bytes))));
                modelPrimary[i].setEnabled(!inst&&!OfflineAi.downloading);
                modelTest[i].setEnabled(inst&&!OfflineAi.downloading);
                modelUse[i].setText(mm.id.equals(active.id)?"● Active":"Use this");
                modelUse[i].setEnabled(!mm.id.equals(active.id));
            }
        }

    }

    @Override protected void onResume() { super.onResume(); refresh();
        // Reopening Aero AI adds the A bubble back after drag-to-X removal.
        getSharedPreferences("glitchai", MODE_PRIVATE).edit().putBoolean("bubble_removed", false).apply();
        AgentService.refreshBubble();
        if (Settings.canDrawOverlays(this)) try{startService(new Intent(this, OverlayService.class));}catch(Exception ignored){} }
    private void refresh() {
        boolean on = AgentService.isRunning();
        status.setText(on ? "● Control ON — tap floating A in game" : "○ Control OFF — coach mode works now; accessibility guide in Setup");
        status.setTextColor(on ? GRN : Color.rgb(240,180,60));
        if (pillAccess != null) {
            pillAccess.setText(on ? "Accessibility: ON" : "Accessibility: OFF");
            pillAccess.setTextColor(on ? GRN : Color.rgb(240,180,60));
            boolean vis = VisionService.fresh();
            pillVision.setText(vis ? "Vision: ON" : "Vision: OFF");
            pillVision.setTextColor(vis ? GRN : MUT);
            pillStop.setText(AgentService.stopped ? "STOP: stopped" : "STOP: ready");
            pillStop.setTextColor(AgentService.stopped ? RED : TXT);
            if (pillMode != null) { String badge = AiClient.modeBadge(this); pillMode.setText("Mode: " + badge); pillMode.setTextColor(badge.startsWith("LOCAL") ? GRN : Color.rgb(240,180,60)); }
        }
    }
    private GradientDrawable round(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color); g.setCornerRadius(radius);
        g.setStroke(2, Color.argb(120,150,180,200));
        return g;
    }
    private GradientDrawable gradient(int top, int bottom, int radius) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{top, bottom});
        g.setCornerRadius(radius);
        g.setStroke(2, Color.argb(150,120,220,255));
        return g;
    }
    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(gradient(Color.rgb(42,47,56), CARD2, 26)); c.setPadding(28,20,28,24); c.setElevation(8);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(0,10,0,10); c.setLayoutParams(p);
        return c;
    }
    private TextView section(String s) {
        TextView t = tv(s, 19, TXT, true); t.setPadding(4,26,0,6); return t;
    }
    private TextView pill(String s) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(13);
        t.setTextColor(TXT); t.setGravity(android.view.Gravity.CENTER);
        t.setBackground(round(CARD, 999)); t.setPadding(10,14,10,14);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0,-2,1);
        p.setMargins(5,10,5,4); t.setLayoutParams(p);
        return t;
    }
    private LinearLayout tileRow(String[] a, String[] b) {
        LinearLayout r = new LinearLayout(this); r.setOrientation(LinearLayout.HORIZONTAL);
        r.addView(tile(a), new LinearLayout.LayoutParams(0,-2,1));
        r.addView(tile(b), new LinearLayout.LayoutParams(0,-2,1));
        return r;
    }
    private LinearLayout tile(String[] t) {
        LinearLayout tile = new LinearLayout(this); tile.setOrientation(LinearLayout.VERTICAL);
        tile.setBackground(gradient(Color.rgb(54,60,72), Color.rgb(34,38,46), 26)); tile.setPadding(26,24,26,24); tile.setElevation(8);
        tile.setMinimumHeight(210); tile.setClickable(true); tile.setFocusable(true);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0,-2,1);
        p.setMargins(6,8,6,8); tile.setLayoutParams(p);
        TextView name = tv(t[0], 21, TXT, true); tile.addView(name);
        TextView sub = tv(t[1].replace("\\n","\n"), 14, MUT, false); tile.addView(sub);
        final String action = t[2];
        tile.setOnClickListener(v -> { if(action.startsWith("page_")) showPage(action.substring(5)); else quick(action); });
        return tile;
    }
    private LinearLayout rowBtn(String title, String sub, Runnable action) {
        LinearLayout r = new LinearLayout(this); r.setOrientation(LinearLayout.VERTICAL);
        r.setBackground(gradient(Color.rgb(50,56,66), Color.rgb(36,40,48), 22)); r.setPadding(24,18,24,18); r.setElevation(5);
        r.setClickable(true); r.setFocusable(true);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(0,6,0,6); r.setLayoutParams(p);
        r.addView(tv(title + "  ›", 17, TXT, true));
        r.addView(tv(sub, 14, MUT, false));
        r.setOnClickListener(v -> action.run());
        return r;
    }
    private TextView tv(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(sp); t.setTextColor(color);
        t.setPadding(0,14,0,8); if (bold) t.setTypeface(null, android.graphics.Typeface.BOLD);
        return t;
    }
    private Button bigBtn(String s, int bg) {
        Button btn = new Button(this); btn.setText(s); btn.setTextSize(17);
        btn.setTextColor(Color.WHITE); btn.setBackground(bg==CARD?gradient(Color.rgb(54,60,72),Color.rgb(36,40,48),20):round(bg,20)); btn.setElevation(6);
        btn.setPadding(20,26,20,26); btn.setAllCaps(false);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(6,8,6,8); btn.setLayoutParams(p);
        return btn;
    }
    private LinearLayout grid(String[][] items) {
        LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < items.length; i += 2) {
            LinearLayout r = new LinearLayout(this); r.setOrientation(LinearLayout.HORIZONTAL);
            for (int j = i; j < Math.min(i+2, items.length); j++) {
                final String action = items[j][1];
                Button btn = bigBtn(items[j][0], CARD);
                btn.setOnClickListener(v -> { if(action.startsWith("page_")) showPage(action.substring(5)); else quick(action); });
                r.addView(btn, new LinearLayout.LayoutParams(0,-2,1));
            }
            col.addView(r);
        }
        return col;
    }
    private void say(String s) { lastSay=s; if(output!=null) output.setText(s); log(s); }
    private void log(String s) {
        SharedPreferences sp = getSharedPreferences("glitchai", MODE_PRIVATE);
        String old = sp.getString("log","");
        String line = new java.text.SimpleDateFormat("HH:mm:ss", Locale.US).format(new java.util.Date()) + " " + s;
        String all = line + "\n" + old; if (all.length()>6000) all = all.substring(0,6000);
        sp.edit().putString("log", all).apply();
    }
    private void voiceInput() {
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, 8);
            say("Allow microphone once, then tap Speak again. In FlexicX: A > Speak, say hey drive and avoid crashing.");
            return;
        }
        try {
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_PROMPT, "Tell Aero AI what to do");
            startActivityForResult(i, 7);
        } catch (Exception e) { say("Voice input not available on this phone. Type the command instead."); }
    }
    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req,res,data);
        if (req==21) {
            if (res==RESULT_OK && data!=null) {
                Intent svc = new Intent(this, VisionService.class);
                svc.putExtra("code", res); svc.putExtra("data", data);
                try { startForegroundService(svc);
                    if (pendingDriveMode >= 0) {
                        final int mode = pendingDriveMode; pendingDriveMode = -1;
                        say("Vision ON. Switch to FlexicX NOW — " + (mode==3?"AI DRIVE":"Cruise") + " starts in 3s. Big STOP is in the A menu.");
                        delay(3000, () -> { if (AgentService.isRunning()) AgentService.instance.startDrivingInternal(mode); });
                    } else say("👁 Vision always ON (one consent done). It stays on after driving. Tap 🎮 Open FlexicX & play a map, or A › Speak.");
                } catch (Exception e) { say("Vision failed to start: " + e.getMessage()); }
            } else { pendingDriveMode = -1;
                say("Vision permission denied, so AI/vision driving did not start. No timed-pattern fake. Tap Cruise (no vision) in A menu only if you really want that."); }
            return;
        }
        if (req==7 && res==RESULT_OK && data!=null) {
            ArrayList<String> r = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (r!=null && !r.isEmpty()) { cmd.setText(r.get(0)); runCommand(r.get(0)); }
        }
    }
    private void prompt(String title, String hint, java.util.function.Consumer<String> cb) {
        EditText e = new EditText(this); e.setHint(hint);
        new AlertDialog.Builder(this).setTitle(title).setView(e)
            .setPositiveButton("Go", (d,w)->cb.accept(e.getText().toString().trim()))
            .setNegativeButton("Cancel", null).show();
    }
    private void confirm(String title, String msg, Runnable cb) {
        new AlertDialog.Builder(this).setTitle(title).setMessage(msg)
            .setPositiveButton("Yes, do it", (d,w)->cb.run())
            .setNegativeButton("Cancel", null).show();
    }
    private void quick(String a) {
        AgentService.arm();
        switch (a) {
            case "openapp": prompt("Open which app?","YouTube, Roblox, Zalith…", n->openApp(n)); break;
            case "yt": prompt("Search YouTube","minecraft diamonds", q->searchYouTube(q)); break;
            case "alarm": setAlarm(7,0); break;
            case "timer": setTimer(5); break;
            case "torch": toggleTorch(); break;
            case "volup": volume(true); break;
            case "home": needService(); if (AgentService.isRunning()) AgentService.instance.home(); say("Home"); break;
            case "back": needService(); if (AgentService.isRunning()) AgentService.instance.back(); say("Back"); break;
            case "read": needService(); if (AgentService.isRunning()) say(AgentService.instance.readScreen()); break;
            case "settings": startActivity(new Intent(Settings.ACTION_SETTINGS)); say("Opened Settings"); break;
            case "mc_afk": minecraftAfk(); break;
            case "mc_chat": prompt("Minecraft chat command","follow me guys", t->gameChat(t)); break;
            case "mc_look": minecraftLook(); break;
            case "rb_jump": robloxJump(); break;
            case "rb_joy": robloxJoystick(); break;
            case "rb_chat": prompt("Roblox chat","hello", t->gameChat(t)); break;
            case "routine_morning": say("Morning routine: flashlight off check, volume up, open YouTube in 2s…");
                volume(true); delay(2000, ()->openApp("YouTube")); break;
            case "routine_game": say("Game routine: volume up, then open Zalith (Minecraft)…");
                volume(true); delay(1500, ()->openApp("Zalith")); break;
            case "routine_save":
                getSharedPreferences("glitchai",MODE_PRIVATE).edit()
                    .putString("routine", cmd.getText().toString()).apply();
                say("Saved routine: " + cmd.getText()); break;
            case "routine_play":
                String r = getSharedPreferences("glitchai",MODE_PRIVATE).getString("routine","");
                if (r.isEmpty()) say("No saved routine yet. Type a command, tap Save."); else runCommand(r);
                break;
            case "drive_preset": applyFlexicxPreset(); break;
            case "drive_sens": sensitivityGuide(); break;
            case "drive_wheel": toggleSteerMode(); break;
            case "drive_repair": repairGuidance(); break;
            case "drive_cal": calibrateDialog(); break;
            case "drive_vision": requestVision(); break;
            case "vision_always": {
                boolean next = !getSharedPreferences("glitchai",MODE_PRIVATE).getBoolean("vision_always_on",true);
                getSharedPreferences("glitchai",MODE_PRIVATE).edit().putBoolean("vision_always_on",next).apply();
                if (AgentService.isRunning() && AgentService.instance.visionAlwaysOn() != next) AgentService.instance.toggleVisionAlwaysOn();
                say(next ? "👁 Vision always ON. Android needs one screen-share consent; after Allow it stays on this session and accessibility screenshots fill gaps. No silent bypass."
                         : "Vision always-on OFF.");
                if (next && !VisionService.fresh()) requestVision();
                refresh(); break; }
            case "flexicx_auto": if (needService()) { AgentService.instance.openFlexicxAutonomous("any");
                say("🤖 Opening FlexicX myself: vision press-any-key → menu → map → AI DRIVE. Big STOP in A."); } break;
            case "explore_phone": if (needService()) { AgentService.instance.explorePhone("explore phone");
                say("📱 Exploring phone curiously: remembers visited apps/screens, no repeats, runs until A STOP. Short taps only, no long-press, no delete/uninstall."); } break;
            case "ai_drive": startAiDrive(); break;
            case "steer_left": if (needService()) AgentService.instance.steerTest(-1); say("TEST LEFT + gas in 2s — switch to FlexicX. Car must turn LEFT."); break;
            case "steer_straight": if (needService()) AgentService.instance.steerTest(0); say("TEST STRAIGHT + gas in 2s — switch to FlexicX. Car must go straight. If it pulls right, tap Trim ◀."); break;
            case "steer_right": if (needService()) AgentService.instance.steerTest(1); say("TEST RIGHT + gas in 2s — switch to FlexicX. Car must turn RIGHT."); break;
            case "trim_left": if (needService()) AgentService.instance.adjustTrim(-0.08f); say("Centre trim moved left. Test STRAIGHT again."); break;
            case "trim_right": if (needService()) AgentService.instance.adjustTrim(0.08f); say("Centre trim moved right. Test STRAIGHT again."); break;
            case "steer_weaker": if (needService()) AgentService.instance.adjustSteerStrength(-0.2f); say("Steering strength weaker. TEST LEFT/RIGHT again."); break;
            case "steer_stronger": if (needService()) AgentService.instance.adjustSteerStrength(0.2f); say("Steering strength stronger, more turn. TEST LEFT/RIGHT: wheel must visibly turn and hold."); break;
            case "steer_invert": if (needService()) AgentService.instance.toggleInvertSteer(); say("Steering invert toggled. Only use if LEFT test turns right."); break;
            case "vision_status": say(VisionService.statusText() + "\nRoad offset negative = road left, positive = road right. Barrier scores 0-1. Motion near 0 while gas held = stuck."); break;
            case "drive_cruise": startDriving(0); break;
            case "drive_fast": startDriving(1); break;
            case "drive_crash": startDriving(2); break;
            case "drive_stop": stopDriving("Stopped by you."); break;
            case "drive_recover": crashRecover(); break;
            case "speak_help": say("In FlexicX tap A > 🎤 Speak, then say: drive, faster, slower, brake, reverse, repair, barrier aware, left, right, straight, or stop. A panel opens while the game keeps running."); break;
            case "repair_now": if (needService()) AgentService.instance.repairNow(); say("Repair: car icon menu, then wrench. Switch to FlexicX."); break;
            case "generic_player": genericPlayer(); break;
            case "voice_toggle": Voice.toggle(this); say(Voice.describe(this)); break;
            case "voice_text_toggle": { boolean vt=Voice.toggleShowText(this); say("Voice text overlay "+(vt?"ON — text shows while Aero AI talks":"OFF — no text while Aero AI talks, screen stays clear")+"\n"+Voice.describe(this)); Voice.speak(this, vt?"Voice text on.":"Voice text off. No text overlay."); } break;
            case "voice_test": Voice.speak(this,"Hello Caleb. I am Aero AI. Male old computer voice. System ready. I can drive, play Piano Tiles, avoid Cuphead attacks, and talk back."); say(Voice.describe(this)); break;
            case "voice_male_old_computer": Voice.setPreset(this,"Male Old Computer"); Voice.speak(this,"Male Old Computer voice online. System ready, Caleb."); say(Voice.describe(this)); break;
            case "voice_old_computer": Voice.setPreset(this,"Old Computer"); Voice.speak(this,"Old Computer AI voice online. System ready, Caleb."); say(Voice.describe(this)); break;
            case "voice_original_ai": Voice.setPreset(this,"Original AI"); Voice.speak(this,"Original AI voice online. Hello Caleb."); say(Voice.describe(this)); break;
            case "voice_retro_robot": Voice.setPreset(this,"Retro Robot"); Voice.speak(this,"Retro Robot voice online. Ultimate player ready."); say(Voice.describe(this)); break;
            case "voice_2000s": Voice.setPreset(this,"2000s TTS"); Voice.speak(this,"Two thousands text to speech voice online."); say(Voice.describe(this)); break;
            case "voice_arcade": Voice.setPreset(this,"Arcade"); Voice.speak(this,"Arcade voice online. Insert coin. Lets play."); say(Voice.describe(this)); break;
            case "voice_deep_machine": Voice.setPreset(this,"Deep Machine"); Voice.speak(this,"Deep Machine voice online. I am watching the road."); say(Voice.describe(this)); break;
            case "voice_spelling": say("Old spelling style "+(Voice.toggleSpellingStyle(this)?"ON — A. I. letter by letter":"OFF")+"\n"+Voice.describe(this)); Voice.speak(this,"Old spelling style changed."); break;
            case "voice_friendly": Voice.setPreset(this,"Friendly"); Voice.speak(this,"Friendly voice on."); say(Voice.describe(this)); break;
            case "voice_robot": Voice.setPreset(this,"Robot"); Voice.speak(this,"Robot voice on. Ultimate player ready."); say(Voice.describe(this)); break;
            case "voice_deep": Voice.setPreset(this,"Deep"); Voice.speak(this,"Deep voice on."); say(Voice.describe(this)); break;
            case "voice_fast": Voice.setPreset(this,"Fast"); Voice.speak(this,"Fast voice on, lets go."); say(Voice.describe(this)); break;
            case "voice_spanish": Voice.setLanguage(this,true); Voice.speak(this,"Hola Caleb, ahora hablo en español con voz de computadora antigua."); say(Voice.describe(this)); break;
            case "voice_english": Voice.setLanguage(this,false); Voice.speak(this,"English voice on. Retro preset kept."); say(Voice.describe(this)); break;
            case "voice_pitch_up": Voice.adjust(this,0.15f,0); Voice.speak(this,"Pitch up."); say(Voice.describe(this)); break;
            case "voice_pitch_down": Voice.adjust(this,-0.15f,0); Voice.speak(this,"Pitch down."); say(Voice.describe(this)); break;
            case "voice_rate_up": Voice.adjust(this,0,0.15f); Voice.speak(this,"Speed up."); say(Voice.describe(this)); break;
            case "voice_rate_down": Voice.adjust(this,0,-0.15f); Voice.speak(this,"Speed down."); say(Voice.describe(this)); break;
            case "piano_ai": if(needService()){AgentService.instance.startPianoTiles(1); say("🎹 Piano Tiles AI v11.8 starting in 1.2s. Switch to Piano Tiles, song playing, hand near A STOP. Presses tile centre when note reaches the middle, left column inset, closes ads safely.");} break;
            case "piano_lines": if(needService()){AgentService.instance.showPianoColumnLines(); say("🎹 Column lines 8s over Piano Tiles: cyan edges, pink dots 1-4 tap centres, pink screen-middle press line. Screenshot if dot 1 misses the left column.");} break;
            case "piano_narrow": if(needService()){AgentService.instance.pianoBoardCalibrate("narrow"); say("Piano board narrower. Check column lines over the game.");} break;
            case "piano_wide": if(needService()){AgentService.instance.pianoBoardCalibrate("wide"); say("Piano board wider. Check column lines over the game.");} break;
            case "piano_board_reset": if(needService()){AgentService.instance.pianoBoardCalibrate("reset"); say("Piano board reset to full width.");} break;
            case "piano_fast": if(needService()){AgentService.instance.startPianoTiles(2); say("🎹 Piano Tiles FAST. Switch to game now. STOP in A.");} break;
            case "piano_early": if(needService()){AgentService.instance.pianoCalibrate(-0.04f); say("Piano screen-middle line earlier (higher). Use if taps were late.");} break;
            case "piano_late": if(needService()){AgentService.instance.pianoCalibrate(0.04f); say("Piano screen-middle line later (lower). Use if taps were early.");} break;
            case "cuphead_ai": if(needService()){AgentService.instance.startCuphead(false); say("☕ Cuphead v12 beta preset in 1.2s. Switch to Cuphead: START menu, joystick map walk, ENTER levels, plane/ground boss shoot+EX+dodge. A STOP anytime.");} break;
            case "cuphead_boss": if(needService()){AgentService.instance.startCuphead(true); say("☕ Cuphead boss only in 1.2s. Already in a level: shoot, avoid, jump/dash, parry pink.");} break;
            case "cup_markers": if(needService()){AgentService.instance.showCupheadMarkers(); say("☕ Cuphead beta markers 8s. Screenshot over game: JOY, START, CARDS, PAUSE, SWITCH, BOMB, EX, BACK, ENTER, LOCK, SHOOT, DASH on your screenshot buttons.");} break;
            case "cup_preset": if(needService()){AgentService.instance.applyCupheadBetaPreset(); say("☕ Cuphead beta screenshot preset applied: joystick 24/80 drag, ENTER 85/82, BACK 75/83, START 52/35, shoot 75/87, EX 77/68, dash 86/87, lock 66/89, pause top-right.");} break;
            case "cup_test_shoot": if(needService()){AgentService.instance.testCupheadShoot(); say("☕ TEST SHOOT hold 3s in 1.2s. Switch to Cuphead boss, watch bullets. No bullets = screenshot markers, calibrate SHOOT.");} break;
            case "cup_cal": cupheadCalibrate(); break;
            case "guide_restricted": restrictedGuide(); break;
            case "guide_permissions": permissionsGuide(); break;
            case "app_info": openAppInfo(); break;
            case "noaccess": noAccessMode(); break;
            case "coach": startCoachOverlay(); break;
            case "log": say(getSharedPreferences("glitchai",MODE_PRIVATE).getString("log","(empty)")); break;
            case "apikey": case "ai_settings": aiSettingsDialog(); break;
            case "ai_test": testAi(); break;
            case "ai_vision_toggle": toggleAiVision(); break;
            case "local_mode": setLocalMode(); break;
            case "offline_download": offlineDownload(); break;
            case "offline_pause": OfflineAi.cancelDownload(); say("Pausing download — progress kept, tap Resume to continue."); break;
            case "offline_test": offlineAsk("Reply exactly: "+(OfflineAi.selected(this).id.startsWith("qwen")?"QWEN3 OK":"SMOLLM2 OK")+" — I run offline on Caleb Oppo A58."); break;
            case "offline_ask": prompt("Ask offline AI","How do I drive careful in snow?", q->offlineAsk(q)); break;
            case "offline_drive": offlineDrivePlan(); break;
            case "offline_choose": offlineChoose(); break;
            case "offline_delete": { OfflineAi.Model m=OfflineAi.selected(this); OfflineAi.delete(this,m); say("Deleted offline model: "+m.name+". Storage freed. Local planner still works."); updateDownloadUi(); } break;
            case "offline_catalog": new AlertDialog.Builder(this).setTitle("Offline AI choices").setMessage(OfflineAi.catalogText()).setPositiveButton("OK",null).show(); break;
            case "gemini_nano": geminiNanoCheck(); break;
            case "gemma_info": gemmaInfo(); break;
            case "voice": voiceInput(); break;
            case "hold_gas": if (needService()) AgentService.instance.holdGasTest(); say("Hold GAS test in 2s for 3s. Switch to FlexicX now — car should accelerate forward. If not, gas marker is wrong: Show markers, then Calibrate gas."); break;
            case "barrier_toggle": { SharedPreferences sp2=getSharedPreferences("glitchai",MODE_PRIVATE);
                boolean nx=!sp2.getBoolean("barrier_aware",true);
                sp2.edit().putBoolean("barrier_aware",nx).putBoolean("careful_mode",nx).apply();
                say("Barrier Aware " + (nx?"ON: careful snow driving, vision watches barriers left/center/right, steers away, brakes early, slower gas. Enable driving vision for it to see.":"OFF")); break; }
            case "careful": getSharedPreferences("glitchai",MODE_PRIVATE).edit().putBoolean("barrier_aware",true).putBoolean("careful_mode",true).apply();
                say("Careful driving ON (snow map): slower gas, earlier brake, wider avoidance. Say drive cruise, or barrier aware off to disable."); break;
            case "markers": if (needService()) AgentService.instance.showMarkers(); say("Markers 8s over game: green GAS must sit ON the gas pedal, REV red on reverse. Screenshot if they miss."); break;
        }
        refresh();
    }

    private void restrictedGuide() {
        new AlertDialog.Builder(this).setTitle("Accessibility denied? Safe guide")
            .setMessage("Why it was denied:\nAndroid 13+ has Restricted Settings. Apps installed from an APK file (not Play Store) are blocked from Accessibility at first, because accessibility can read the screen and tap for you. The warning does not mean your phone is damaged.\n\nSafe steps (only if you + mom are OK with it):\n1) Settings > Accessibility > Installed apps > Aero AI control. Try the switch once and dismiss the restricted warning.\n2) Settings > Apps > Aero AI. Tap ⋮ (top right) > Allow restricted settings. Confirm with PIN/fingerprint.\n3) Back to Settings > Accessibility > Installed apps > Aero AI control > ON > Allow.\n4) Come back here: status should say Control ON.\n\nNo ⋮ option? Do step 1 first, then check App info again. Menu names vary on Oppo/ColorOS (App management).\n\nPlay Protect warning: sideloaded/debug-signed apps can trigger it because Google has not reviewed this APK. Only install builds from Atlas links you asked for. If Play Protect says harmful/blocked, stop and screenshot it — do not force it.\n\nTurn off anytime: Settings > Accessibility > Aero AI control > OFF. Uninstall: long-press Aero AI > Uninstall. Ask mom if unsure — coach mode works without accessibility.")
            .setPositiveButton("Open App info", (d,w)->openAppInfo())
            .setNeutralButton("Open Accessibility", (d,w)->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)))
            .setNegativeButton("Use coach mode", (d,w)->noAccessMode()).show();
        log("Read restricted-settings guide");
    }
    private void permissionsGuide() {
        new AlertDialog.Builder(this).setTitle("What Aero AI does / does NOT do")
            .setMessage("Accessibility (only if YOU turn it on) lets Aero AI:\n• Read visible screen text when you tap Read screen / tap-by-text\n• Tap, hold, swipe, type in a focused box, Back/Home/Recents\n• Show floating A over games (also needs overlay permission)\n\nIt does NOT:\n• Send anything to a server (planner is offline; vision frames stay on-phone, not saved/uploaded)\n• Enter passwords/codes, bank, buy, or delete (blocked in code)\n• Send messages/calls by itself (draft + your confirmation only)\n• Hide itself or bypass Android security\n\nOther permissions: overlay = floating A; microphone = voice commands only when you tap Voice; flashlight, alarm, volume = daily intents; screen share = driving vision only when you allow it.\n\nRisk is real: any accessibility app COULD misuse screen access, which is why Android warns. Only enable apps you trust, supervise it, STOP anytime, turn accessibility OFF when done, uninstall if you do not want it. Ask mom if unsure.")
            .setPositiveButton("Got it", null)
            .setNegativeButton("Turn-off steps", (d,w)->say("Turn off: Settings > Accessibility > Installed apps > Aero AI control > OFF. Remove overlay: Settings > Apps > Aero AI > Display over other apps > OFF. Uninstall: long-press Aero AI icon > Uninstall.")).show();
    }
    private void openAppInfo() {
        try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:" + getPackageName())));
            say("App info opened. Tap ⋮ top right > Allow restricted settings, confirm, then Accessibility > Aero AI control ON.");
        } catch (Exception e) { startActivity(new Intent(Settings.ACTION_APPLICATION_SETTINGS)); }
    }
    private void noAccessMode() {
        getSharedPreferences("glitchai",MODE_PRIVATE).edit().putBoolean("noaccess_mode",true).apply();
        startCoachOverlay();
        say("No-accessibility mode ON. Works now: open apps, YouTube/web search, alarm/timer, flashlight, volume, routines, voice commands, driving vision screen-share, floating A coach cues/timers, calibration preview. Honest limit: without accessibility/root/Shizuku I cannot tap inside other apps or games — coach shows moves, you tap. Daily Use tiles still work.");
        log("No-accessibility coach mode");
    }
    private void startCoachOverlay() {
        if (Settings.canDrawOverlays(this)) {
            try { startService(new Intent(this, OverlayService.class));
                getSharedPreferences("glitchai", MODE_PRIVATE).edit().putBoolean("bubble_removed", false).apply(); say("Small A coach shown. Tap A for cues, drag A to bottom-middle X to remove it.");
            } catch (Exception e) { say("Coach overlay failed: " + e.getMessage()); }
        } else {
            say("Coach needs display-over-other-apps permission for floating A. Allow it, come back, tap Floating A again.");
            try { startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))); }
            catch (Exception e) { startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)); }
        }
    }
    private void aiSettingsDialog() {
        String[] labels = new String[AiClient.PRESETS.length];
        for (int i=0;i<labels.length;i++) labels[i] = AiClient.PRESETS[i][0];
        new AlertDialog.Builder(this).setTitle("AI brain — LOCAL first, Gemini optional")
            .setMessage("Current: " + AiClient.describe(this)
                + " | Screen-to-model consent: " + (getSharedPreferences("glitchai",MODE_PRIVATE).getBoolean("ai_vision_consent",false)?"ON":"OFF")
                + " | Pick a preset. API key typed in-app, stored ONLY on this phone, never in chat. API can cost money/quota; Ollama on HP is free. LOCAL = offline, nothing leaves phone. Gemini Nano needs AICore supported phone (check button); Gemini API = cloud.")
            .setItems(labels, (d,w)->aiPresetForm(w))
            .setNegativeButton("Cancel", null).show();
    }
    private void aiPresetForm(int idx) {
        String[] p = AiClient.PRESETS[idx];
        SharedPreferences sp = getSharedPreferences("glitchai", MODE_PRIVATE);
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(36,12,36,12);
        box.addView(tv(p[4], 14, MUT, false));
        EditText ep = new EditText(this); ep.setHint("Endpoint URL"); ep.setText(p[1]); box.addView(ep);
        EditText model = new EditText(this); model.setHint("Model name"); model.setText(p[2]); box.addView(model);
        EditText key = new EditText(this); key.setHint("key".equals(p[3]) ? "API key (stored only on this phone)" : "No key needed (leave blank)");
        key.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        if ("key".equals(p[3])) key.setText(sp.getString("api_key",""));
        box.addView(key);
        new AlertDialog.Builder(this).setTitle(p[0]).setView(box)
            .setPositiveButton("Save + test", (d,w)->{
                sp.edit().putString("ai_preset",p[0]).putString("ai_endpoint",ep.getText().toString().trim())
                    .putString("ai_model",model.getText().toString().trim())
                    .putBoolean("ai_needs_key","key".equals(p[3]))
                    .putString("api_key",key.getText().toString().trim())
                    .putBoolean("ai_mode_chosen", true)
                    .putBoolean("ai_vision_consent", p[0].startsWith("LOCAL") ? false : sp.getBoolean("ai_vision_consent", false)).apply();
                say("Saved " + p[0] + ". Testing connection…"); testAi();
            }).setNegativeButton("Cancel", null).show();
    }
    private void testAi() {
        if (!AiClient.hasModel(this)) { say("No AI model ready. AI settings: pick Llama API (needs key) or Ollama on HP (edit IP, no key). Local no-key uses offline brain."); return; }
        say("Testing " + AiClient.describe(this) + " …");
        AiClient.testConnection(this, (text, err) -> runOnUiThread(() ->
            say(err != null ? err : "AI connected ✓ Model replied: " + text)));
    }
    private void toggleAiVision() {
        SharedPreferences sp = getSharedPreferences("glitchai", MODE_PRIVATE);
        boolean next = !sp.getBoolean("ai_vision_consent", false);
        if (next) confirm("Send screen to AI model?",
            "When ON and driving vision is running, a small screenshot frame is sent to YOUR chosen model (Llama API/OpenAI/Gemini = leaves phone, may cost; Ollama HP = stays on home Wi-Fi) so it can see what you see and drive. Turn OFF anytime. Never enable on screens with passwords/private chats.",
            ()->{ sp.edit().putBoolean("ai_vision_consent", true).apply();
                  say("Screen→AI consent ON. Enable driving vision, then say: ai drive cruise and watch the road."); });
        else { sp.edit().putBoolean("ai_vision_consent", false).apply();
               say("Screen→AI consent OFF. Model gets text only; local road vision still works on-phone."); }
    }

    private void offlineChoose() {
        // v2.5 picker bug fix: NO long setMessage (it pushed list items off-screen,
        // leaving only CANCEL). Title + single-choice list + buttons only.
        String[] labels=new String[OfflineAi.MODELS.length];
        int checked=0; OfflineAi.Model active=OfflineAi.selected(this);
        for(int i=0;i<labels.length;i++){ OfflineAi.Model m=OfflineAi.MODELS[i];
            if(m.id.equals(active.id)) checked=i;
            labels[i]=(i==0?"⭐ ":"")+m.name+"\n"+OfflineAi.mb(m.bytes)
                +(OfflineAi.installed(this,m)?" · ✅ Downloaded":" · not downloaded")
                +(m.id.equals(active.id)?" · ● ACTIVE":""); }
        final int[] pick={checked};
        new AlertDialog.Builder(this).setTitle("Choose offline AI model")
            .setSingleChoiceItems(labels,checked,(d,idx)->pick[0]=idx)
            .setPositiveButton("Use selected",(d,w)->useModel(OfflineAi.MODELS[pick[0]]))
            .setNeutralButton("Download selected",(d,w)->downloadModel(OfflineAi.MODELS[pick[0]]))
            .setNegativeButton("Cancel",null).show();
    }
    private void offlineDownload() {
        OfflineAi.Model m=OfflineAi.selected(this);
        if (OfflineAi.installed(this,m)) { say(OfflineAi.status(this)); updateDownloadUi(); return; }
        if (OfflineAi.downloading) { say("Already downloading — watch the bar on the Offline AI page."); return; }
        if (android.os.Build.VERSION.SDK_INT>=33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 44);
        say("Downloading "+m.name+" ("+OfflineAi.mb(m.bytes)+")… Watch the progress bar here: %, MB, speed, time left. A notification shows it too. Pause keeps progress.");
        new Thread(()->{ String r=OfflineAi.download(this,m,t->runOnUiThread(this::updateDownloadUi));
            runOnUiThread(()->{ say(r); updateDownloadUi(); }); }).start();
        updateDownloadUi();
    }
    private void offlineAsk(String q) {
        if (q==null||q.trim().isEmpty()) q="Hello";
        say("Offline AI thinking on-phone (can take a while on A58)…");
        final String prompt=q;
        new Thread(()->{ String r=OfflineAi.generate(this,prompt);
            runOnUiThread(()->{ say("🤖 Offline AI: "+r); Voice.speak(this,r); }); }).start();
    }
    private void offlineDrivePlan() {
        // AI-only: model plans, local vision reflexes see/avoid. No timed pattern.
        say("Offline AI making a drive plan… (text model plans; local vision does the seeing)");
        new Thread(()->{ String r=OfflineAi.generate(this,"FlexicX snow map with barriers. Vision: roadOffset="+VisionService.roadOffset
                +" barrierCenter="+VisionService.obstacleCenter+" motion="+VisionService.motionScore
                +". Reply with ONE action word only: cruise, careful, brake, left, right, straight, or stop.");
            runOnUiThread(()->{
                String low=r==null?"":r.toLowerCase(Locale.US);
                if (low.contains("not downloaded") || low.contains("category:")) {
                    say("🤖 AI unavailable: "+r+"\nNot starting timed pattern. Download the model or use Cruise + vision."); return;
                }
                Voice.speak(this,"Drive plan ready. Starting AI drive."); say("🤖 Offline AI drive plan: "+r+"\nStarting AI DRIVE — model plans, vision avoids, auto repair/reverse if stuck. Big STOP in A menu.");
                quick("careful");
                if (AgentService.isRunning()) {
                    if (low.contains("left")) AgentService.instance.setSteer(-0.5f);
                    else if (low.contains("right")) AgentService.instance.setSteer(0.5f);
                    else if (low.contains("brake")) AgentService.instance.brakeTap();
                }
                startAiDrive();
            }); }).start();
    }
    private void startAiDrive() {
        if (!needService()) return;
        OfflineAi.Model m = OfflineAi.selected(this);
        if (!OfflineAi.installed(this, m)) {
            say("AI unavailable: offline model not downloaded ("+m.name+"). Offline AI page > Download. I will not fake it with a timed pattern.");
            showPage("offline"); return;
        }
        driving = true;
        say("🤖 AI DRIVE: offline AI ("+m.name+") plans + local vision sees/avoids + auto repair/reverse if stuck. Allow screen share if asked, then switch to FlexicX. Big red STOP in A menu (landscape) or long-press A.");
        AgentService.instance.startAiDrive();
        if (driveStatus!=null) driveStatus.setText("🤖 AI DRIVING · offline model + vision · STOP in A menu");
    }
    private void askAi(String promptText) {
        if (AiClient.isLocal(this) && !AiClient.hasModel(this)) { say("LOCAL mode: that command is not in my offline brain yet. Try: drive careful cruise, barrier aware on, open <app>, tap <text>, faster/slower/left/right/brake. Or AI settings to choose Ollama local / Gemini cloud."); return; }
        if (!AiClient.hasModel(this)) { say("No AI model set up yet. AI settings: Llama API / Ollama on HP / OpenAI / Gemini. Offline commands still work."); aiSettingsDialog(); return; }
        boolean sendFrame = getSharedPreferences("glitchai",MODE_PRIVATE).getBoolean("ai_vision_consent",false)
            && VisionService.fresh() && VisionService.latestJpegBase64 != null;
        say("Asking " + AiClient.describe(this) + (sendFrame ? " with screen frame (consent ON)…" : " (text only)…"));
        log("AI ask: " + promptText + " frame=" + sendFrame);
        AiClient.ask(this, promptText, sendFrame, (text, err) -> runOnUiThread(() -> {
            if (err != null) { say(err); return; }
            executeAiPlan(text);
        }));
    }
    private void executeAiPlan(String raw) {
        try {
            String t = raw.trim();
            int a = t.indexOf('{'), b = t.lastIndexOf('}');
            if (a >= 0 && b > a) t = t.substring(a, b+1);
            org.json.JSONObject plan = new org.json.JSONObject(t);
            String sayText = plan.optString("say", "AI plan ready.");
            org.json.JSONArray actions = plan.optJSONArray("actions");
            if (actions == null || actions.length() == 0) { say(sayText); return; }
            // Safety scan before anything runs.
            String all = actions.toString().toLowerCase(Locale.US);
            String[] bad = {"password","otp","bank","purchase","delete","factory"};
            for (String x : bad) if (all.contains(x)) { say("AI plan blocked for safety (" + x + "). Nothing ran."); return; }
            say(sayText + " Running " + actions.length() + " action(s)… STOP anytime.");
            log("AI plan: " + sayText + " actions=" + actions.length());
            for (int i=0;i<Math.min(8,actions.length());i++) {
                final org.json.JSONObject act = actions.optJSONObject(i);
                if (act == null) continue;
                final long at = i * 900L;
                delay(at, () -> {
                    if (AgentService.stopped) return;
                    if ("open".equals(act.optString("type"))) { openApp(act.optString("app","")); return; }
                    if (!AgentService.isRunning()) { say("AI action needs accessibility ON to tap/drive. Plan was: " + act); return; }
                    String r = AgentService.instance.executeAction(act);
                    log("AI action " + act.optString("type") + " -> " + r);
                });
            }
        } catch (Exception e) { say("AI replied (not a plan): " + raw); }
    }

    private void setLocalMode() {
        getSharedPreferences("glitchai", MODE_PRIVATE).edit()
            .putString("ai_preset", "LOCAL offline brain (default)")
            .putString("ai_endpoint", "").putString("ai_model", "")
            .putBoolean("ai_needs_key", false).putBoolean("ai_vision_consent", false)
            .putBoolean("ai_mode_chosen", true).putBoolean("local_first", true).apply();
        say("LOCAL mode ON 🟢 Offline planner + on-phone road/barrier vision. Nothing leaves your phone, no key, no cost, Screen-to-cloud OFF. Commands: drive careful cruise, barrier aware on, open <app>, tap <text>, faster/slower/left/right/brake/stop.");
        log("Local mode selected"); refresh();
    }
    private void geminiNanoCheck() {
        boolean aicore = false; String aicoreVer = "";
        try { android.content.pm.PackageInfo pi = getPackageManager().getPackageInfo("com.google.android.aicore", 0);
              aicore = true; aicoreVer = pi.versionName == null ? "" : pi.versionName; } catch (Exception ignored) {}
        android.app.ActivityManager am = (android.app.ActivityManager) getSystemService(ACTIVITY_SERVICE);
        android.app.ActivityManager.MemoryInfo mi = new android.app.ActivityManager.MemoryInfo();
        if (am != null) am.getMemoryInfo(mi);
        long ramGb = Math.round(mi.totalMem / 1073741824.0);
        String device = android.os.Build.MANUFACTURER + " " + android.os.Build.MODEL;
        String verdict = aicore
            ? "AICore package found (" + aicoreVer + "). That does NOT guarantee Gemini Nano Prompt API access for this app — ML Kit GenAI checkStatus on a supported device is the real test, and this build does not bundle ML Kit. Local brain remains default."
            : "No AICore package found. Gemini Nano is NOT available on this phone. That matches expectation: Nano needs a Google-listed supported flagship/upper phone (Pixel/Samsung/OnePlus/Xiaomi/Oppo Reno Pro class) with AICore; Oppo A58 Helio G85 is budget class and not listed.";
        new AlertDialog.Builder(this).setTitle("Gemini Nano check — " + device)
            .setMessage(verdict + "\n\nDevice: " + device + " · Android " + android.os.Build.VERSION.RELEASE
                + " · RAM about " + ramGb + " GB · AICore: " + (aicore ? "present" : "not found")
                + "\n\nYour local options:\n1) LOCAL offline brain (default, in this app now): planner + barrier vision, nothing leaves phone.\n2) Ollama on HP over Wi-Fi: local-network Llama/Gemma, free.\n3) Future Gemma on-phone download (~0.5-0.7 GB, see Gemma info) — only if you choose it.\n4) Gemini API = CLOUD, optional, key in-app, Screen-to-cloud OFF by default.")
            .setPositiveButton("Stay LOCAL", (d,w)->setLocalMode())
            .setNeutralButton("Gemma on-phone info", (d,w)->gemmaInfo())
            .setNegativeButton("Close", null).show();
        log("Gemini Nano check aicore=" + aicore + " device=" + device);
    }
    private void gemmaInfo() {
        new AlertDialog.Builder(this).setTitle("Gemma on-phone (future choice)")
            .setMessage("A real on-phone model option is Gemma 3 1B INT4 via MediaPipe/LiteRT LLM Inference: about 529-660 MB download, roughly 1 GB RAM while running, Google recommends 4 GB+ device RAM. On Oppo A58 it would likely be slow text-only, drain battery, and compete with FlexicX for RAM — vision driving with it is not realistic.\n\nAero AI v2.1 does NOT bundle or download it. If you want it later, say 'add Gemma download' and we build an opt-in downloader with Wi-Fi + storage check. Until then LOCAL offline brain + barrier vision is the fast local mode.")
            .setPositiveButton("Got it — stay LOCAL", (d,w)->setLocalMode())
            .setNegativeButton("Close", null).show();
    }
    private boolean needService() {
        if (!AgentService.isRunning()) { say("Control is OFF, so I cannot tap inside other apps/games. Coach mode still works: floating A gives drive/play cues and timers, daily intents work. For real taps, read the denied-accessibility guide in Setup and ask mom if unsure."); return false; }
        return true;
    }
    private void delay(long ms, Runnable r) { new android.os.Handler(getMainLooper()).postDelayed(r, ms); }

    private void runCommand(String raw) {
        String c = raw == null ? "" : raw.trim();
        if (c.isEmpty()) { say("Type a command first."); return; }
        String low = c.toLowerCase(Locale.US);
        String[] blocked = {"password","passcode","verification code","otp","bank","pay ","purchase","buy ","delete","factory reset","credit card"};
        for (String b : blocked) if (low.contains(b)) { say("Blocked for safety: I never do passwords, codes, banking, purchases, or deletes."); return; }
        AgentService.arm();
        log("Command: " + c);
        try {
            if ((low.contains("explore") && low.contains("phone")) || low.contains("look around my phone")) quick("explore_phone");
            else if (low.startsWith("open ")) openApp(c.substring(5).trim());
            else if (low.contains("youtube") && low.contains("search")) searchYouTube(c.replaceAll("(?i)search youtube( for)?","").trim());
            else if (low.startsWith("search ")) webSearch(c.substring(7).trim());
            else if (low.equals("home") || low.contains("go home")) quick("home");
            else if (low.equals("back") || low.contains("go back")) quick("back");
            else if (low.contains("recents")) { if (needService()) AgentService.instance.recents(); say("Recents"); }
            else if (low.startsWith("tap ")) { if (needService()) say(AgentService.instance.tapText(c.substring(4).trim()) ? "Tapped "+c.substring(4) : "Could not find that text on screen."); }
            else if (low.startsWith("type ")) { if (needService()) say(AgentService.instance.typeText(c.substring(5)) ? "Typed." : "Tap a text box first, then type."); }
            else if (low.contains("scroll down") || low.contains("swipe up")) swipeScreen(true);
            else if (low.contains("scroll up") || low.contains("swipe down")) swipeScreen(false);
            else if (low.contains("read screen") || low.contains("what's on screen") || low.contains("whats on screen")) quick("read");
            else if (low.contains("flashlight") || low.contains("torch")) toggleTorch();
            else if (low.contains("volume up")) volume(true);
            else if (low.contains("volume down")) volume(false);
            else if (low.contains("brightness")) { startActivity(new Intent(Settings.ACTION_DISPLAY_SETTINGS)); say("Opened Display settings for brightness."); }
            else if (low.contains("alarm")) setAlarm(7,0);
            else if (low.contains("timer")) setTimer(5);
            else if (low.equals("faster") || low.contains("speed up")) { if (needService()) { AgentService.instance.setThrottle(Math.min(1f, AgentService.instance.driveThrottle+0.2f)); say("Faster: throttle " + AgentService.instance.driveThrottle); } }
            else if (low.equals("slower") || low.contains("slow down")) { if (needService()) { AgentService.instance.setThrottle(Math.max(0.2f, AgentService.instance.driveThrottle-0.2f)); say("Slower: throttle " + AgentService.instance.driveThrottle); } }
            else if (low.equals("left") || low.contains("steer left") || low.contains("turn left")) { if (needService()) { AgentService.instance.setSteer(-0.7f); say("Steering left (held). Say straight to center."); } }
            else if (low.equals("right") || low.contains("steer right") || low.contains("turn right")) { if (needService()) { AgentService.instance.setSteer(0.7f); say("Steering right (held). Say straight to center."); } }
            else if (low.equals("straight") || low.contains("go straight")) { if (needService()) { AgentService.instance.setSteer(0f); say("Straight, gas held forward."); } }
            else if (low.equals("brake") || low.contains("hit the brake")) { if (needService()) { AgentService.instance.brakeTap(); say("Braking."); } }
            else if (low.equals("reverse") || low.contains("go reverse") || low.contains("back up")) { if (needService()) { AgentService.instance.reverseHold(); say("Reverse hold (you asked)."); } }
            else if (low.contains("hold gas") || low.contains("test gas") || low.contains("forward test")) quick("hold_gas");
            else if (low.contains("barrier") && (low.contains("off")||low.contains("disable"))) { getSharedPreferences("glitchai",MODE_PRIVATE).edit().putBoolean("barrier_aware",false).putBoolean("careful_mode",false).apply(); say("Barrier Aware OFF."); }
            else if (low.contains("barrier") || low.contains("careful") || low.contains("snow")) quick("careful");
            else if (low.contains("marker")) quick("markers");
            else if (low.contains("local mode") || low.equals("local") || low.contains("go local") || low.contains("cloud off")) setLocalMode();
            else if (low.contains("gemini nano") || low.contains("nano check")) geminiNanoCheck();
            else if (low.contains("gemma")) gemmaInfo();
            else if (low.contains("avoid barrier") || low.contains("avoid hitting") || low.contains("dont hit") || low.contains("don't hit")) quick("careful");
            else if (low.contains("offline") && (low.contains("download") || low.contains("install") || low.contains("get"))) offlineDownload();
            else if (low.startsWith("offline ") || low.startsWith("ask offline")) offlineAsk(c.replaceAll("(?i)^(offline|ask offline)[:, ]*",""));
            else if (low.contains("llama") || low.contains("ollama") || low.contains("ai settings") || low.contains("ai model")) aiSettingsDialog();
            else if (low.startsWith("ai ") || low.startsWith("ask ai") || low.startsWith("ask llama") || low.startsWith("llama ")) askAi(c.replaceAll("(?i)^(ai|ask ai|ask llama|llama)[:, ]*",""));
            else if (low.contains("flexicx") && low.contains("preset")) applyFlexicxPreset();
            else if (low.contains("ai drive") || low.contains("ai driving") || low.contains("drive with ai")) startAiDrive();
            else if (low.contains("trim left") || low.contains("fix right pull")) quick("trim_left");
            else if (low.contains("trim right") || low.contains("fix left pull")) quick("trim_right");
            else if (low.contains("test left")) quick("steer_left");
            else if (low.contains("test straight")) quick("steer_straight");
            else if (low.contains("test right")) quick("steer_right");
            else if (low.contains("drive") && (low.contains("careful") || low.contains("snow") || low.contains("barrier"))) { quick("careful"); startDriving(0); }
            else if (low.contains("drive") && low.contains("crash")) startDriving(2);
            else if (low.contains("drive") && low.contains("fast")) startDriving(1);
            else if (low.contains("drive")) startDriving(0);
            else if (low.contains("calibrate")) calibrateDialog();
            else if (low.contains("restricted") || low.contains("denied") || low.contains("accessibility")) restrictedGuide();
            else if (low.contains("coach") || low.contains("no accessibility")) noAccessMode();
            else if (low.contains("vision always")||low.contains("always see")) quick("vision_always");
            else if (low.contains("explore") && low.contains("phone")) quick("explore_phone");
            else if (low.contains("flexicx")||low.contains("choose a map")||low.contains("play a map")) {
                if (needService()) AgentService.instance.openFlexicxAutonomous(low.contains("city")?"city":low.contains("snow")?"snow":"any");
            }
            else if (low.contains("vision")) requestVision();
            else if (low.contains("piano")||low.contains("tiles")) quick(low.contains("fast")?"piano_fast":"piano_ai");
            else if (low.contains("cuphead")||low.contains("cup head")) quick("cuphead_ai");
            else if (low.contains("ultimate")||low.contains("cheater")) say("😈 ULTIMATE PLAYER: Piano Tiles AI + Cuphead AI + FlexicX AI DRIVE. Single-player supervised, no multiplayer cheating. Say play piano tiles or play cuphead.");
            else if (low.contains("minecraft") && low.contains("afk")) minecraftAfk();
            else if (low.contains("minecraft") && low.contains("look")) minecraftLook();
            else if (low.contains("roblox") && low.contains("jump")) robloxJump();
            else if (low.contains("roblox") && low.contains("joystick")) robloxJoystick();
            else if (low.startsWith("call ")) {
                String who = c.substring(5).trim();
                confirm("Call?", "Open dialer for " + who + "? You press call yourself.",
                    ()->startActivity(new Intent(Intent.ACTION_DIAL)));
                say("Call needs your confirmation tap.");
            } else if (low.startsWith("message ") || low.startsWith("text ")) {
                confirm("Message draft?", "Open messages app as a draft only? Nothing sends automatically.",
                    ()->startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING)));
                say("Message draft needs your confirmation tap.");
            } else if (low.contains("stop")) { AgentService.emergencyStop(); say("STOPPED."); }
            else if (!AiClient.isLocal(this) && AiClient.hasModel(this)) askAi(c);
            else say("I can do: open <app>, search <words>, search youtube <words>, tap <text>, type <words>, scroll down, read screen, go home/back, flashlight, volume up/down, alarm, timer, minecraft afk/look, roblox jump/joystick, drive flexicx cruise/fast/crash-test, calibrate driving, enable vision.");
        } catch (Exception e) { say("That failed: " + e.getMessage()); }
        refresh();
    }
    private void swipeScreen(boolean up) {
        if (!needService()) return;
        AgentService s = AgentService.instance; int w=s.screenW(), h=s.screenH();
        s.swipe(w/2f, up?h*0.75f:h*0.3f, w/2f, up?h*0.3f:h*0.75f, 350, up?"scroll down":"scroll up");
        say(up?"Scrolled down":"Scrolled up");
    }
    private void openApp(String name) {
        PackageManager pm = getPackageManager();
        String target = name.toLowerCase(Locale.US);
        String bestPkg = null, bestLabel = null;
        for (ApplicationInfo ai : pm.getInstalledApplications(0)) {
            String label = pm.getApplicationLabel(ai).toString();
            if (label.toLowerCase(Locale.US).equals(target)) { bestPkg = ai.packageName; bestLabel = label; break; }
            if (bestPkg==null && label.toLowerCase(Locale.US).contains(target)) { bestPkg = ai.packageName; bestLabel = label; }
        }
        if (bestPkg == null) { say("App not found: " + name + ". Check the exact app name."); return; }
        Intent i = pm.getLaunchIntentForPackage(bestPkg);
        if (i == null) { say("Found " + bestLabel + " but it has no launch screen."); return; }
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i); say("Opening " + bestLabel + "…");
    }
    private void searchYouTube(String q) {
        try { startActivity(new Intent(Intent.ACTION_VIEW,
            Uri.parse("https://www.youtube.com/results?search_query=" + Uri.encode(q))));
            say("YouTube search: " + q);
        } catch (Exception e) { say("Could not open YouTube search."); }
    }
    private void webSearch(String q) {
        startActivity(new Intent(Intent.ACTION_VIEW,
            Uri.parse("https://duckduckgo.com/?q=" + Uri.encode(q))));
        say("Web search: " + q);
    }
    private void setAlarm(int h, int m) {
        Intent i = new Intent(AlarmClock.ACTION_SET_ALARM)
            .putExtra(AlarmClock.EXTRA_HOUR,h).putExtra(AlarmClock.EXTRA_MINUTES,m)
            .putExtra(AlarmClock.EXTRA_MESSAGE,"Aero AI alarm");
        try { startActivity(i); say("Alarm set for " + h + ":00 (check Clock app)."); }
        catch (Exception e) { say("No clock app accepted the alarm."); }
    }
    private void setTimer(int minutes) {
        Intent i = new Intent(AlarmClock.ACTION_SET_TIMER)
            .putExtra(AlarmClock.EXTRA_LENGTH, minutes*60)
            .putExtra(AlarmClock.EXTRA_MESSAGE,"Aero AI timer");
        try { startActivity(i); say(minutes + " minute timer started."); }
        catch (Exception e) { say("No clock app accepted the timer."); }
    }
    private void toggleTorch() {
        try {
            CameraManager cm = (CameraManager) getSystemService(CAMERA_SERVICE);
            String id = cm.getCameraIdList()[0];
            torchOn = !torchOn; cm.setTorchMode(id, torchOn);
            say("Flashlight " + (torchOn?"ON":"OFF"));
        } catch (Exception e) { say("Flashlight failed: " + e.getMessage()); }
    }
    private void volume(boolean up) {
        AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC,
            up?AudioManager.ADJUST_RAISE:AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI);
        say("Volume " + (up?"up":"down"));
    }
    // Game helpers: fixed touch patterns, user supervises, STOP overlay cancels.
    private void cupheadCalibrate(){
        final String[][] c={{"cup_joy","Joystick centre (drag from here)","0.24","0.795"},
            {"cup_start","START menu item","0.522","0.348"},{"cup_cards","Cards (map)","0.16","0.57"},
            {"cup_enter","ENTER / CONFIRM Z","0.85","0.82"},{"cup_back","BACK","0.75","0.83"},
            {"cup_pause","PAUSE (top-right)","0.875","0.10"},{"cup_switch","Switch/rotate","0.87","0.42"},
            {"cup_bomb","Bomb/cloud","0.86","0.61"},{"cup_ex","EX special","0.77","0.68"},
            {"cup_lock","Lock/aim","0.66","0.89"},{"cup_shoot","SHOOT hand (hold)","0.75","0.87"},
            {"cup_dash","DASH/JUMP wave","0.86","0.87"}};
        String[] labels=new String[c.length];
        for(int i=0;i<c.length;i++) labels[i]=c[i][1]+"  ("+Math.round(ctl(c[i][0],Float.parseFloat(c[i][2]),Float.parseFloat(c[i][3]))[0]*100)+"%,"
            +Math.round(ctl(c[i][0],Float.parseFloat(c[i][2]),Float.parseFloat(c[i][3]))[1]*100)+"%)";
        new AlertDialog.Builder(this).setTitle("☕ Cuphead whole-game controls")
            .setMessage("v12 defaults are Caleb screenshot exact. Only calibrate if a marker misses. Never calibrate onto trash/OPTIONS/EXIT. Use Cuphead markers 8s + screenshot.")
            .setItems(labels,(d,w)->calibrateOne(c[w][0],c[w][1],Float.parseFloat(c[w][2]),Float.parseFloat(c[w][3])))
            .setNegativeButton("Cancel",null).show();
    }
    private void minecraftAfk() {
        if (!needService()) return;
        AgentService s = AgentService.instance; int w=s.screenW(), h=s.screenH();
        say("Minecraft anti-AFK: small move taps every 2s x6. Press STOP to cancel. Stay in game screen.");
        for (int i=0;i<6;i++) {
            final int k=i;
            s.delayed(2000L*i, () -> s.tapXY(w*0.18f, h*(k%2==0?0.72f:0.82f), "mc move"));
        }
    }
    private void minecraftLook() {
        if (!needService()) return;
        AgentService s = AgentService.instance; int w=s.screenW(), h=s.screenH();
        say("Minecraft look around: swipe right side of screen. Press STOP to cancel.");
        s.swipe(w*0.65f,h*0.5f,w*0.85f,h*0.5f,500,"mc look right");
        s.delayed(700, ()->s.swipe(w*0.85f,h*0.5f,w*0.65f,h*0.5f,500,"mc look left"));
    }
    private void gameChat(String text) {
        if (!needService()) return;
        AgentService s = AgentService.instance;
        say("Typing chat: " + text + " (tap the game chat box first if typing fails; you press send)");
        s.typeText(text);
    }
    private void robloxJump() {
        if (!needService()) return;
        AgentService s = AgentService.instance; int w=s.screenW(), h=s.screenH();
        say("Roblox jump taps x5. Press STOP to cancel. Stay in game screen.");
        for (int i=0;i<5;i++) s.delayed(900L*i, ()->s.tapXY(w*0.88f,h*0.78f,"roblox jump"));
    }
    private void robloxJoystick() {
        if (!needService()) return;
        AgentService s = AgentService.instance; int w=s.screenW(), h=s.screenH();
        say("Roblox joystick hold forward 3s. Press STOP to cancel.");
        s.swipe(w*0.18f,h*0.78f,w*0.18f,h*0.62f,3000,"roblox joystick forward");
    }

    // ---------- Driving player (FlexicX / any driving game) ----------
    // Calibrated control positions as screen fractions, saved in prefs.
    private float[] ctl(String name, float dx, float dy) {
        SharedPreferences sp = getSharedPreferences("glitchai", MODE_PRIVATE);
        return new float[]{ sp.getFloat("ctl_"+name+"_x", dx), sp.getFloat("ctl_"+name+"_y", dy) };
    }
    private void saveCtl(String name, float x, float y) {
        getSharedPreferences("glitchai", MODE_PRIVATE).edit()
            .putFloat("ctl_"+name+"_x", x).putFloat("ctl_"+name+"_y", y).apply();
    }
    private void applyFlexicxPreset() {
        // Learned from Caleb: steering left side, gas pedal right side accelerates.
        // Caleb snow-map screenshot layout (landscape).
        saveCtl("steerL",0.06f,0.76f); saveCtl("steerR",0.20f,0.76f);
        saveCtl("wheel",0.13f,0.76f);
        saveCtl("gas",0.94f,0.76f); saveCtl("brake",0.85f,0.82f);
        saveCtl("reverse",0.85f,0.82f); saveCtl("handbrake",0.88f,0.60f);
        saveCtl("camera",0.92f,0.18f); saveCtl("reset",0.19f,0.10f);
        saveCtl("caricon",0.76f,0.24f); saveCtl("repair",0.82f,0.24f);
        getSharedPreferences("glitchai",MODE_PRIVATE).edit()
            .putBoolean("flexicx_preset",true).putBoolean("steer_wheel",true).apply();
        say("FlexicX preset saved from your snow screenshot: big wheel bottom-left (13%,76%) wheel-swipe ON, brake pedal 85%/82%, tall gas pedal 94%/76%, P parking 88%/60%, car icon + wrench repair top. A bubble defaults top-centre so it does not block speedometer/pedals. Show markers to verify.");
        log("FlexicX preset applied");
        if (driveStatus!=null) driveStatus.setText("FlexicX preset ON · left steering, right pedals · binary gas pulsing in Cruise");
    }
    private void sensitivityGuide() {
        new AlertDialog.Builder(this).setTitle("FlexicX steering sensitivity")
            .setMessage("FlexicX throttle is binary (full gas or off) and default steering sensitivity is high/abrupt.\n\n1) In FlexicX Settings, lower steering sensitivity to low/medium.\n2) Aero AI Cruise pulses gas on/off for speed control and uses gentle steer pulses + counter-steer.\n3) If car spins: lower sensitivity more, use Cruise not Fast.\n4) If car barely turns: raise sensitivity one step or calibrate steering buttons exactly.")
            .setPositiveButton("Got it",null).show();
    }
    private void toggleSteerMode() {
        SharedPreferences sp=getSharedPreferences("glitchai",MODE_PRIVATE);
        boolean wheel=!sp.getBoolean("steer_wheel",true);
        sp.edit().putBoolean("steer_wheel",wheel).apply();
        say(wheel?"Steering mode: WHEEL SWIPE on left side. Calibrate wheel centre if needed."
                 :"Steering mode: LEFT/RIGHT BUTTONS on left side (FlexicX preset default).");
    }
    private void repairGuidance() {
        say("Repair (your way): tap little car icon top to open menu, then wrench fixes the car. AI DRIVE does this automatically when stuck/crashed: brake, reverse+steer, car icon, wait, wrench, wait, resume. Calibrate CAR icon + WRENCH if markers miss.");
    }
    private void calibrateDialog() {
        final String[][] controls = {
            {"steerL","Wheel LEFT rim / steering LEFT","0.06","0.76"},
            {"steerR","Wheel RIGHT rim / steering RIGHT","0.20","0.76"},
            {"wheel","Steering WHEEL centre (screenshot)","0.13","0.76"},
            {"gas","GAS tall pedal (right)","0.94","0.76"},
            {"brake","BRAKE pedal (left pedal)","0.85","0.82"},
            {"reverse","REVERSE (brake pedal in FlexicX)","0.85","0.82"},
            {"handbrake","P parking button","0.88","0.60"},
            {"camera","CAMERA button","0.92","0.18"},
            {"caricon","Little CAR icon (opens menu)","0.76","0.24"},
            {"repair","WRENCH repair (fixes car)","0.82","0.24"},
            {"reset","Green wrench / reset top-left","0.19","0.10"},
        };
        String[] labels = new String[controls.length];
        for (int i=0;i<controls.length;i++) {
            float[] c = ctl(controls[i][0], Float.parseFloat(controls[i][2]), Float.parseFloat(controls[i][3]));
            labels[i] = controls[i][1] + "  (" + Math.round(c[0]*100) + "%, " + Math.round(c[1]*100) + "%)";
        }
        new AlertDialog.Builder(this).setTitle("Calibrate driving controls")
            .setMessage("Pick a control, then tap where it sits in FlexicX (landscape). Defaults are guesses — calibration makes driving work on your layout.")
            .setItems(labels, (d,w)->calibrateOne(controls[w][0], controls[w][1],
                Float.parseFloat(controls[w][2]), Float.parseFloat(controls[w][3])))
            .setNegativeButton("Done", null).show();
    }
    private void calibrateOne(final String name, String label, float dx, float dy) {
        calibrating = name;
        final View pad = new View(this);
        pad.setBackgroundColor(Color.rgb(24,42,52));
        pad.setMinimumHeight(520);
        final TextView hint = tv("Tap the spot for: " + label + "\n(left = 0%, right = 100% across the game screen)", 15, TXT, false);
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.addView(hint); box.addView(pad, new LinearLayout.LayoutParams(-1, 520));
        final AlertDialog dlg = new AlertDialog.Builder(this).setTitle("Tap position").setView(box)
            .setNegativeButton("Cancel", null).create();
        pad.setOnTouchListener((v, ev) -> {
            if (ev.getAction() == MotionEvent.ACTION_DOWN && v.getWidth() > 0 && v.getHeight() > 0) {
                float fx = Math.max(0.02f, Math.min(0.98f, ev.getX() / v.getWidth()));
                float fy = Math.max(0.02f, Math.min(0.98f, ev.getY() / v.getHeight()));
                saveCtl(name, fx, fy); calibrating = null; dlg.dismiss();
                say("Saved " + label + " at " + Math.round(fx*100) + "%, " + Math.round(fy*100) + "%. Calibrate the next control or tap a Drive mode.");
                log("Calibrated " + name + " " + fx + "," + fy);
                calibrateDialog();
                return true;
            }
            return true;
        });
        dlg.show();
    }
    private void requestVision() {
        try {
            MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
            startActivityForResult(mpm.createScreenCaptureIntent(), 21);
            say("Android will ask to share/record the screen for driving vision. Tap Start now / Allow. Frames are analysed on this phone only, nothing is uploaded or saved.");
        } catch (Exception e) { say("Vision not available: " + e.getMessage()); }
    }
    private void startDriving(int mode) {
        if (!needService()) return;
        if (mode==0 && !VisionService.fresh()
                && getSharedPreferences("glitchai",MODE_PRIVATE).getBoolean("vision_drive_default",true)) {
            pendingDriveMode = 0;
            say("Cruise uses vision by default. Allow screen share, then switch to FlexicX — driving starts by itself. Frames stay on-phone.");
            requestVision(); return;
        }
        AgentService.arm(); driving = true; driveMode = mode;
        String name = mode==2 ? "Crash-test" : mode==1 ? "Fast" : "Cruise + vision";
        say("Driving " + name + ": vision steers/avoids, auto repair/reverse if stuck. Switch to FlexicX — starts in 2s. Big STOP in A menu, long-press A = STOP.");
        log("Drive start v2.6 " + name + " " + VisionService.statusText());
        AgentService.instance.startDrivingInternal(mode);
        if (driveStatus!=null) driveStatus.setText("Driving " + name + " · " + VisionService.statusText());
    }
    private void stopDriving(String why) {
        driving = false; driveHandler.removeCallbacksAndMessages(null);
        if (AgentService.isRunning()) AgentService.instance.stopDriving();
        if (driveStatus != null) driveStatus.setText("Driving: stopped. " + why);
        say("Driving stopped. " + why); log("Drive stop: " + why);
    }
    private float[] px(String name, float dx, float dy, int w, int h) {
        float[] c = ctl(name, dx, dy); return new float[]{ c[0]*w, c[1]*h };
    }
    private void crashRecover() {
        if (!needService()) return;
        say("Crash recovery: brake, reverse+steer, repair/reset tap, resume.  v2.6 auto-reverses only when stuck/crashed, then repair/reset and resume.");
        AgentService.instance.crashRecover();
    }
    private void genericPlayer() {
        if (!needService()) return;
        AgentService s = AgentService.instance; int w=s.screenW(), h=s.screenH();
        say("Generic player: joystick-forward hold, jump tap, swipe look. Works in many tap/swipe/joystick games. STOP cancels.");
        s.swipe(w*0.18f,h*0.78f,w*0.18f,h*0.60f,2200,"generic joystick");
        s.delayed(2400, ()->s.tapXY(w*0.88f,h*0.78f,"generic jump/action"));
        s.delayed(3200, ()->s.swipe(w*0.60f,h*0.5f,w*0.82f,h*0.5f,450,"generic look"));
    }
}
