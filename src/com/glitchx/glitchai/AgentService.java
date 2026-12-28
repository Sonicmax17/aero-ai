package com.glitchx.glitchai;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;
import java.util.Locale;

public class AgentService extends AccessibilityService {
    public static AgentService instance;
    public static volatile boolean stopped = false;
    private WindowManager wm;
    private Button stopBtn;
    private Button bubbleBtn;
    private Button removeTarget;
    private LinearLayout bubblePanel;
    private WindowManager.LayoutParams bubbleParams;
    private boolean driving = false; private int driveMode = 0, driveTick = 0;
    // v2 sustained-hold engine state. Forward gas is DEFAULT; reverse only on explicit command.
    public volatile float driveSteer = 0f;      // -1 left .. +1 right (model/voice/vision set this)
    public volatile float driveThrottle = 0.65f; // 0..1 gas duty
    public volatile long brakeUntil = 0, reverseUntil = 0;
    private GestureDescription.StrokeDescription[] lastStrokes = null;
    private int segment = 0;
    // v2.6 vision/AI driving state
    public static final int MODE_CRUISE=0, MODE_FAST=1, MODE_CRASH=2, MODE_AI=3;
    private TextView visionStatusView;
    private float steerSmooth = 0f; private float prevSteerCmd = 0f; private long aiBiasUntil = 0; private long visionStaleSince = 0;
    private long stuckMs = 0; private int recoveryRetries = 0; private boolean recovering = false;
    private long driveStartedAt = 0, lastAiPlanAt = 0; private volatile boolean aiPlanning = false;
    private volatile String aiPlanText = ""; private volatile float aiSteerBias = 0f;
    private int blockedStreak = 0;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private SpeechRecognizer speech; private volatile boolean listening=false;
    private volatile String lastVoice="";
    // v5.1 always-on vision + autonomous phone exploration
    private volatile boolean autonomous=false; private String autoGoal="", autoMap="any";
    private int autoStep=0; private long autoStartedAt=0, lastAutoTapAt=0;
    private volatile boolean pianoPlaying=false, cupPlaying=false; private int pianoSpeed=1, pianoLastCol=-1, pianoMisses=0, pianoHits=0; private long pianoLastTapAt=0; private float pianoLastY=0;
    private long pianoAdSeenAt=0, pianoAdLastCheckAt=0, pianoAdLastCloseAt=0; private boolean pianoAdPaused=false;
    // v11.8: one tap per tracked tile ID (no double-tap, no same-column
    // repeat miss), screen-middle line tap when note crosses 50% line.
    private final java.util.HashSet<Long> pianoTappedIds=new java.util.HashSet<>();
    // v11.9 Cuphead whole-game navigator state machine. Caleb: "the ai is
    // just pressing z in Cuphead I want it to actually navigate the whole
    // game". Old cupTick blindly held shoot/move + jump every 470ms in
    // EVERY screen, so menus/map/dialogue just got Z/action spam.
    private String cupState="unknown", cupLastFingerprint="";
    private long cupStartedAt=0, cupStateSince=0, cupLastNavAt=0, cupLastConfirmAt=0;
    private int cupNavStep=0, cupSameState=0, cupConfirmStreak=0, cupDeaths=0, cupLevels=0;
    private boolean cupBossOnly=false, cupEnteredLevel=false;
    private long cupLastExAt=0, cupLastSwitchAt=0; private int cupBossTicks=0;
    // v12.5 Caleb video: pill said CUPHEAD UNKNOWN during plane boss, HP fell,
    // no bullets. Boss tick never ran (unknown explore) + shoot hold was
    // fragmented 460ms/tick with up to 6 overlapping strokes incl. lock tap.
    private volatile boolean cupShooting=false, cupShootOk=false;
    private int cupUnknownBossStreak=0; private long cupAwaitDifficultyUntil=0;
    private volatile boolean phoneExploring=false; private int phoneStep=0; private long phoneStartedAt=0; private String phoneGoal="";
    private final java.util.HashSet<String> phoneVisited=new java.util.HashSet<>(); private String phoneCurrentApp="";
    // v11.5 curiosity memory: visited apps persist across sessions, screens/
    // actions/phrases remembered this session so Explore does not loop the
    // same 11-step script Caleb heard repeating in v11.2-v11.4.
    private final java.util.HashSet<String> phoneSeenScreens=new java.util.HashSet<>();
    private final java.util.HashSet<String> phoneDoneActions=new java.util.HashSet<>();
    private final java.util.HashSet<String> phoneRecentPhrases=new java.util.HashSet<>();
    private final java.util.HashSet<String> phoneBlockedApps=new java.util.HashSet<>();
    private final java.util.ArrayList<String> phoneRecentActions=new java.util.ArrayList<>();
    private final java.util.Random phoneRandom=new java.util.Random();
    private int phonePhase=0, phoneInAppSteps=0, phoneDrawerScrolls=0, phoneSameScreen=0;
    private int phoneAppsOpened=0, phoneDwellTarget=6;
    private String phoneLastFingerprint="", phonePlanBias="", phoneCurrentPkg="";
    private long phoneLastPlanAt=0, phonePlanBiasUntil=0; private volatile boolean phonePlanning=false;
    private volatile boolean screenshotBusy=false; private volatile boolean visionLoopRunning=false; private volatile boolean exploreMode=false, curveCareful=false; private long exploreTurnUntil=0; private float exploreBias=0f;

    public static boolean isRunning() { return instance != null; }
    public static void emergencyStop() {
        stopped = true;
        if (instance != null) {
            instance.driving = false; instance.autonomous = false; instance.phoneExploring=false; instance.exploreMode=false; instance.pianoPlaying=false; instance.cupPlaying=false; instance.lastStrokes = null; instance.recovering = false;
            instance.handler.removeCallbacksAndMessages(null);
            instance.hideVisionStatus();
            Voice.speak(instance,"Stopped."); Voice.toast(instance, "Aero AI STOPPED", false);
            instance.log("EMERGENCY STOP pressed");
        }
    }
    public static void arm() { stopped = false; }

    @Override public void onServiceConnected() {
        instance = this; stopped = false;
        SharedPreferences sp = getSharedPreferences("glitchai", MODE_PRIVATE);
        if (!sp.contains("vision_always_on")) sp.edit().putBoolean("vision_always_on", true).apply();
        if (!sp.contains("v120_cuphead_preset")) applyCupheadBetaPreset(); // Caleb screenshots exact layout
        if (!sp.contains("v114_wheel_default")) sp.edit().putBoolean("steer_wheel", true).putBoolean("barrier_aware", true).putBoolean("v114_wheel_default", true).apply(); // Caleb uses wheel
        log("Accessibility service connected; vision always-on=" + visionAlwaysOn());
        showBubbleOverlay();
        startVisionFallbackLoop();
        Voice.toast(this, "Aero AI control + 👁 vision always ON. Tap A, speak: open FlexicX and play snow map.", true);
    }
    public boolean visionAlwaysOn() {
        return getSharedPreferences("glitchai", MODE_PRIVATE).getBoolean("vision_always_on", true);
    }
    public void toggleVisionAlwaysOn() {
        boolean next = !visionAlwaysOn();
        getSharedPreferences("glitchai", MODE_PRIVATE).edit().putBoolean("vision_always_on", next).apply();
        if (next) {
            startVisionFallbackLoop();
            Voice.toast(this, "👁 Vision always ON. One Android screen-share consent keeps MediaProjection alive; accessibility screenshots fill gaps.", true);
            if (!VisionService.fresh()) openGlitchAIForVision(-1);
        } else {
            Voice.toast(this, "Vision always-on OFF. AI DRIVE will ask again when needed.", true);
        }
        log("Vision always-on " + next);
    }
    // Accessibility screenshot fallback: no repeated MediaProjection consent.
    // Android still requires the one screen-share consent for MediaProjection;
    // this legal fallback uses the accessibility screenshot capability Caleb
    // already enabled, analysed on-phone only.
    private void startVisionFallbackLoop() {
        if (visionLoopRunning) return; // v10: one loop only, no duplicate screenshots
        visionLoopRunning = true;
        handler.postDelayed(new Runnable() {
            @Override public void run() {
                if (instance == null) { visionLoopRunning=false; return; }
                if (visionAlwaysOn() && !VisionService.fresh()) captureAccessibilityFrame();
                handler.postDelayed(this, VisionService.fresh() ? 2500 : 950);
            }
        }, 600);
    }
    private void captureAccessibilityFrame() {
        if (Build.VERSION.SDK_INT < 30 || screenshotBusy || stopped) return;
        screenshotBusy = true;
        try {
            takeScreenshot(android.view.Display.DEFAULT_DISPLAY,
                new java.util.concurrent.Executor() {
                    @Override public void execute(Runnable r) { new Thread(r).start(); }
                },
                new TakeScreenshotCallback() {
                    @Override public void onSuccess(ScreenshotResult result) {
                        screenshotBusy = false;
                        try {
                            android.graphics.Bitmap hw = android.graphics.Bitmap.wrapHardwareBuffer(
                                result.getHardwareBuffer(), result.getColorSpace());
                            if (hw != null) {
                                android.graphics.Bitmap copy = hw.copy(android.graphics.Bitmap.Config.ARGB_8888, false);
                                int tw = Math.max(320, copy.getWidth()/3), th = Math.max(240, copy.getHeight()/3);
                                android.graphics.Bitmap small = android.graphics.Bitmap.createScaledBitmap(copy, tw, th, true);
                                VisionService.ingestAccessibilityBitmap(small);
                                small.recycle(); copy.recycle(); hw.recycle();
                            }
                            result.getHardwareBuffer().close();
                        } catch (Exception e) { log("Accessibility vision frame failed: " + e.getMessage()); }
                    }
                    @Override public void onFailure(int errorCode) {
                        screenshotBusy = false;
                        log("Accessibility screenshot failed code=" + errorCode + " (MediaProjection consent is the backup)");
                    }
                });
        } catch (Exception e) { screenshotBusy = false; log("Accessibility screenshot unavailable: " + e.getMessage()); }
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() {}
    @Override public boolean onUnbind(android.content.Intent i) {
        hideBubbleOverlay(); instance = null; return super.onUnbind(i);
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color); g.setCornerRadius(radius);
        g.setStroke(2, Color.argb(140,130,210,240));
        return g;
    }
    private GradientDrawable gradient(int top, int bottom, int radius) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{top,bottom});
        g.setCornerRadius(radius); g.setStroke(2, Color.argb(160,120,220,255)); return g;
    }
    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
    public static void refreshBubble() { if (instance != null) instance.showBubbleOverlay(); }
    public static void applySizeNow() { if (instance != null) instance.applyBubbleSize(); }
    private int bubbleDp() {
        String sz = getSharedPreferences("glitchai", MODE_PRIVATE).getString("bubble_size", "small");
        return "medium".equals(sz) ? 52 : 42;
    }
    private void applyBubbleSize() {
        if (bubbleBtn == null || bubbleParams == null) return;
        int sz = dp(bubbleDp());
        bubbleParams.width = sz; bubbleParams.height = sz;
        bubbleBtn.setTextSize(bubbleDp() >= 52 ? 20 : 17);
        bubbleBtn.setBackground(round(Color.argb(200,42,46,50), sz/2));
        try { wm.updateViewLayout(bubbleBtn, bubbleParams); } catch (Exception ignored) {}
    }
    private void showRemoveTarget() {
        if (removeTarget != null) return;
        try {
            removeTarget = new Button(this);
            removeTarget.setText("\u2715"); removeTarget.setTextColor(Color.WHITE); removeTarget.setTextSize(26);
            removeTarget.setTypeface(null, android.graphics.Typeface.BOLD);
            removeTarget.setBackground(round(Color.argb(210,90,40,44), dp(32)));
            removeTarget.setPadding(0,0,0,0);
            WindowManager.LayoutParams rp = new WindowManager.LayoutParams(dp(64), dp(64),
                Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT);
            rp.gravity = Gravity.TOP | Gravity.START;
            rp.x = screenW()/2 - dp(32); rp.y = Math.max(0, screenH() - dp(120));
            wm.addView(removeTarget, rp);
        } catch (Exception ignored) { removeTarget = null; }
    }
    private void hideRemoveTarget() {
        try { if (wm != null && removeTarget != null) wm.removeView(removeTarget); } catch (Exception ignored) {}
        removeTarget = null;
    }
    private boolean overRemoveTarget() {
        if (bubbleParams == null) return false;
        int cx = bubbleParams.x + bubbleParams.width/2, cy = bubbleParams.y + bubbleParams.height/2;
        int tx = screenW()/2, ty = Math.max(0, screenH() - dp(120)) + dp(32);
        return Math.hypot(cx-tx, cy-ty) < dp(72);
    }
    private void highlightRemoveTarget() {
        if (removeTarget == null) return;
        boolean over = overRemoveTarget();
        removeTarget.setBackground(round(over ? Color.rgb(220,30,40) : Color.argb(210,90,40,44), dp(32)));
        removeTarget.setTextSize(over ? 32 : 26);
        if (bubbleBtn != null) bubbleBtn.setAlpha(over ? 0.45f : 1f);
    }
    public void removeBubbleCompletely() {
        emergencyStop();
        getSharedPreferences("glitchai", MODE_PRIVATE).edit().putBoolean("bubble_removed", true).apply();
        hideRemoveTarget(); hideBubbleOverlay();
        Toast.makeText(this, "A bubble removed. Reopen Aero AI to add it back.", Toast.LENGTH_LONG).show();
    }
    // Floating little menu button: draggable bubble over the game, tap expands
    // Drive / Play / Use phone / Open app / STOP. Default top-right edge,
    // away from FlexicX left steering and right pedals. Long-press = STOP.
    public void showBubbleOverlay() {
        if (OverlayService.isRunning()) return; // one G only: OverlayService owns the bubble in v1.4
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) return;
        if (getSharedPreferences("glitchai", MODE_PRIVATE).getBoolean("bubble_removed", false)) return;
        if (bubbleBtn != null) { applyBubbleSize(); return; }
        try {
            wm = (WindowManager) getSystemService(WINDOW_SERVICE);
            bubbleBtn = new Button(this);
            bubbleBtn.setText("A");
            bubbleBtn.setTextColor(Color.WHITE);
            bubbleBtn.setTextSize(bubbleDp() >= 52 ? 20 : 17); bubbleBtn.setAlpha(0.78f);
            bubbleBtn.setTypeface(null, android.graphics.Typeface.BOLD);
            bubbleBtn.setBackground(gradient(Color.argb(225,72,82,110), Color.argb(225,28,34,48), dp(bubbleDp()/2))); bubbleBtn.setElevation(dp(8));
            bubbleBtn.setPadding(0,0,0,0);
            bubbleParams = new WindowManager.LayoutParams(
                dp(bubbleDp()), dp(bubbleDp()),
                Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
            bubbleParams.gravity = Gravity.TOP | Gravity.START;
            // v2.6 screenshot: G on right edge blocked speedometer/pedals.
            // Default top-centre instead; Caleb can drag it anywhere.
            bubbleParams.x = Math.max(0, screenW()/2 - dp(bubbleDp()/2));
            bubbleParams.y = dp(10);
            final float[] down = new float[4]; final long[] downT = new long[1];
            final boolean[] moved = new boolean[1];
            bubbleBtn.setOnTouchListener((v, ev) -> {
                switch (ev.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        down[0]=ev.getRawX(); down[1]=ev.getRawY();
                        down[2]=bubbleParams.x; down[3]=bubbleParams.y;
                        downT[0]=System.currentTimeMillis(); moved[0]=false; bubbleBtn.setAlpha(1f);
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx=ev.getRawX()-down[0], dy=ev.getRawY()-down[1];
                        if (Math.abs(dx)>dp(10) || Math.abs(dy)>dp(10)) moved[0]=true;
                        if (moved[0]) {
                            bubbleParams.x=(int)(down[2]+dx); bubbleParams.y=(int)(down[3]+dy);
                            try { wm.updateViewLayout(bubbleBtn, bubbleParams); } catch (Exception ignored) {}
                            if (bubblePanel != null) hideBubblePanel();
                            showRemoveTarget(); highlightRemoveTarget();
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        long dt=System.currentTimeMillis()-downT[0];
                        boolean dropRemove = moved[0] && overRemoveTarget();
                        hideRemoveTarget();
                        if (bubbleBtn != null) bubbleBtn.setAlpha(0.78f);
                        if (dropRemove) { removeBubbleCompletely(); return true; }
                        if (!moved[0] && dt>650) emergencyStop();
                        else if (!moved[0]) toggleBubblePanel();
                        return true;
                }
                return true;
            });
            wm.addView(bubbleBtn, bubbleParams);
            log("Small floating A shown (drag to bottom X to remove, long-press STOP)");
        } catch (Exception e) { log("Bubble overlay failed: " + e.getMessage()); }
    }
    private Button panelBtn(String label, int color, Runnable action) {
        Button b = new Button(this);
        b.setText(label); b.setTextColor(Color.WHITE); b.setTextSize(16);
        b.setAllCaps(false); b.setPadding(dp(14),dp(12),dp(14),dp(12));
        b.setBackground(round(color, dp(14)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(0,dp(4),0,dp(4)); b.setLayoutParams(p);
        b.setOnClickListener(v -> { hideBubblePanel(); action.run(); });
        return b;
    }
    private void toggleBubblePanel() {
        if (bubblePanel != null) { hideBubblePanel(); return; }
        try {
            bubblePanel = new LinearLayout(this);
            bubblePanel.setOrientation(LinearLayout.VERTICAL);
            bubblePanel.setPadding(dp(14),dp(12),dp(14),dp(12));
            bubblePanel.setBackground(gradient(Color.rgb(45,52,66), Color.rgb(22,26,34), dp(24))); bubblePanel.setElevation(dp(12));
            TextView head = new TextView(this);
            head.setText("✦ Aero AI · PREMIUM v12.5 · 🎹 Piano · ☕ Cuphead");
            head.setTextColor(Color.rgb(228,230,231)); head.setTextSize(17);
            head.setTypeface(null, android.graphics.Typeface.BOLD);
            bubblePanel.addView(head);
            TextView sub = new TextView(this);
            sub.setText((pianoPlaying?"🎹 PIANO TILES · notes "+pianoHits+" · misses "+pianoMisses:phoneExploring?"📱 EXPLORING PHONE · curious, no repeats · "+phoneAppsOpened+" apps":cupPlaying?"☕ CUPHEAD · "+cupState+" · SHOOTING "+(cupShooting?"YES":"NO")+" · deaths "+cupDeaths:driving?"🤖 AI DRIVING":autonomous?"🤖 EXPLORING":"Ready")+" · "+(VisionService.fresh()?"👁 Vision ON ("+VisionService.source+")":"👁 Vision starting…")+" · speak or tap · "+AiClient.modeBadge(this)+(lastVoice.isEmpty()?"":" · heard: "+lastVoice));
            sub.setTextColor(Color.rgb(154,162,166)); sub.setTextSize(13);
            bubblePanel.addView(sub);
            int card = Color.rgb(46,50,54);
            // v2.6: BIG red STOP first so it is visible/tappable in landscape.
            Button bigStop = panelBtn("■ STOP — stop driving now", Color.rgb(220,25,35), AgentService::emergencyStop);
            bigStop.setTextSize(20); bigStop.setPadding(dp(14),dp(18),dp(14),dp(18));
            bubblePanel.addView(bigStop);
            Button speakBtn = panelBtn(listening?"🎤 Listening… say drive / brake / stop":"🎤 Speak — drive, brake, repair, stop", Color.rgb(126,92,255), this::startVoiceCommand);
            speakBtn.setTextSize(18); speakBtn.setPadding(dp(14),dp(16),dp(14),dp(16));
            bubblePanel.addView(speakBtn);
            // v12.2: Piano/Cuphead were ~25 buttons down the scroll. BIG, right under Speak.
            Button pianoBtn = panelBtn("🎹 PIANO TILES MODE — tap to play", Color.rgb(90,60,180), () -> startPianoTiles(1));
            pianoBtn.setTextSize(19); pianoBtn.setPadding(dp(14),dp(18),dp(14),dp(18));
            bubblePanel.addView(pianoBtn);
            Button cupBtn = panelBtn("☕ CUPHEAD MODE — whole game, tap to play", Color.rgb(180,70,40), () -> startCuphead(false));
            cupBtn.setTextSize(19); cupBtn.setPadding(dp(14),dp(18),dp(14),dp(18));
            bubblePanel.addView(cupBtn);
            bubblePanel.addView(panelBtn(Voice.enabled(this)?"🔊 AI voice ON — tap to mute":"🔇 AI voice muted — tap to unmute", card, ()->{ Voice.toggle(this); }));
            bubblePanel.addView(panelBtn("🖥 Retro voice: "+Voice.preset(this)+" — tap to change", card, ()->{ String n=Voice.cycleRetro(this); Voice.speak(this,n+" voice online."); Voice.toast(this, "🖥 "+n, false); }));
            bubblePanel.addView(panelBtn("🎮 Open FlexicX & play a map (AI does it)", Color.rgb(20,130,90), () -> openFlexicxAutonomous("any")));
            bubblePanel.addView(panelBtn("👁 Vision always: " + (visionAlwaysOn()?"ON":"OFF") + " · " + VisionService.statusText(), card, this::toggleVisionAlwaysOn));
            bubblePanel.addView(panelBtn("📱 Explore phone — curious, no repeats (no holds/delete)", Color.rgb(35,105,150), () -> explorePhone("explore phone")));
            bubblePanel.addView(panelBtn("🤖 AI DRIVE — offline AI + vision", Color.rgb(30,110,70), () -> startAiDrive()));
            bubblePanel.addView(panelBtn("Drive: Cruise + vision (FlexicX)", card, () -> startDriving(0)));
            bubblePanel.addView(panelBtn("Drive: Cruise (no vision)", card, () -> startDrivingNoVision(0)));
            bubblePanel.addView(panelBtn("Drive: Fast", card, () -> startDriving(1)));
            bubblePanel.addView(panelBtn("Drive: Crash-test", card, () -> startDriving(2)));
            boolean barrierOn = getSharedPreferences("glitchai",MODE_PRIVATE).getBoolean("barrier_aware", true);
            bubblePanel.addView(panelBtn("Barrier Aware: " + (barrierOn?"ON":"OFF") + " (snow/careful)", card, this::toggleBarrierAware));
            bubblePanel.addView(panelBtn("🧪 TEST steer LEFT + gas", card, () -> steerTest(-1)));
            bubblePanel.addView(panelBtn("🧪 TEST steer STRAIGHT + gas", card, () -> steerTest(0)));
            bubblePanel.addView(panelBtn("🧪 TEST steer RIGHT + gas", card, () -> steerTest(1)));
            bubblePanel.addView(panelBtn("🎯 Centre trim ◀ (fix right pull)", card, () -> adjustTrim(-0.08f)));
            bubblePanel.addView(panelBtn("🎯 Centre trim ▶ (fix left pull)", card, () -> adjustTrim(0.08f)));
            bubblePanel.addView(panelBtn("💪 Steering strength − (turn less)", card, () -> adjustSteerStrength(-0.2f)));
            bubblePanel.addView(panelBtn("💪 Steering strength + (turn MORE)", card, () -> adjustSteerStrength(0.2f)));
            bubblePanel.addView(panelBtn("TEST: Hold GAS 3s (forward)", card, this::holdGasTest));
            bubblePanel.addView(panelBtn("Show control markers 8s", card, this::showMarkers));
            bubblePanel.addView(panelBtn("🎹 Piano column lines TEST 8s", card, this::showPianoColumnLines));
            bubblePanel.addView(panelBtn("🎹 Piano board narrower (edges in)", card, () -> pianoBoardCalibrate("narrow")));
            bubblePanel.addView(panelBtn("🎹 Piano board wider (edges out)", card, () -> pianoBoardCalibrate("wide")));
            bubblePanel.addView(panelBtn("☕ Cuphead boss fight only (already in level)", card, () -> startCuphead(true)));
            bubblePanel.addView(panelBtn("☕ Cuphead control markers 8s", card, this::showCupheadMarkers));
            bubblePanel.addView(panelBtn("☕ TEST Cuphead SHOOT hold 3s (watch bullets)", Color.rgb(180,70,40), this::testCupheadShoot));
            bubblePanel.addView(panelBtn("☕ Apply Cuphead beta preset (screenshot layout)", card, ()->{ applyCupheadBetaPreset(); Voice.toast(this,"☕ Cuphead beta preset applied: joystick 24/80, ENTER 85/82, BACK 75/83, shoot/EX/dash right cluster.",true); }));
            bubblePanel.addView(panelBtn("Play: Minecraft helper", card, this::minecraftHelper));
            bubblePanel.addView(panelBtn("Play: Roblox helper", card, this::robloxHelper));
            bubblePanel.addView(panelBtn("Open Aero AI app", card, this::openGlitchAI));
            bubblePanel.addView(panelBtn("Minimize", Color.rgb(58,63,68), () -> {}));
            bubblePanel.addView(panelBtn("Remove A bubble (reopen app to add back)", Color.rgb(120,40,46), this::removeBubbleCompletely));
            android.widget.ScrollView scroller = new android.widget.ScrollView(this);
            scroller.addView(bubblePanel);
            LinearLayout panelRoot = new LinearLayout(this);
            panelRoot.setOrientation(LinearLayout.VERTICAL);
            panelRoot.addView(scroller);
            bubblePanel = panelRoot;
            WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                dp(300), Math.min(dp(560), Math.max(dp(260), screenH() - dp(30))),
                Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
            p.gravity = Gravity.TOP | Gravity.START;
            p.x = Math.max(0, Math.min(bubbleParams.x - dp(220), screenW() - dp(320)));
            p.y = Math.max(0, Math.min(bubbleParams.y + dp(bubbleDp()+6), Math.max(0, screenH() - dp(590))));
            wm.addView(bubblePanel, p);
        } catch (Exception e) { log("Bubble panel failed: " + e.getMessage()); bubblePanel=null; }
    }
    private void hideBubblePanel() {
        try { if (wm != null && bubblePanel != null) wm.removeView(bubblePanel); } catch (Exception ignored) {}
        bubblePanel = null;
    }
    private void hideBubbleOverlay() {
        hideRemoveTarget(); hideBubblePanel();
        try { if (wm != null && bubbleBtn != null) wm.removeView(bubbleBtn); } catch (Exception ignored) {}
        bubbleBtn = null; stopBtn = null;
    }
    private void openGlitchAI() {
        try {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
        } catch (Exception e) { log("Open app failed: " + e.getMessage()); }
    }
    public void repairNow() {
        arm();
        float[] caricon=ctlPx("caricon",0.76f,0.24f), repair=ctlPx("repair",0.82f,0.24f);
        Voice.toast(this, "Repair: car icon menu, then wrench fixes car.", false);
        handler.postDelayed(() -> tapXY(caricon[0],caricon[1],"car icon menu"), 600);
        handler.postDelayed(() -> tapXY(repair[0],repair[1],"wrench repair"), 1500);
        Voice.speak(this,"Repairing the car with the wrench."); log("Repair now caricon+wrench");
    }
    public void startVoiceCommand() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this,"Microphone permission needed: open Aero AI and tap Speak once to allow it.",Toast.LENGTH_LONG).show();
            openGlitchAI(); return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this,"Speech recognition not available on this phone. Tap buttons instead.",Toast.LENGTH_LONG).show(); return;
        }
        handler.post(() -> {
            try {
                if (speech != null) { speech.destroy(); speech=null; }
                speech = SpeechRecognizer.createSpeechRecognizer(this);
                speech.setRecognitionListener(new RecognitionListener() {
                    public void onReadyForSpeech(Bundle p){ listening=true; Voice.toast(AgentService.this, "🎤 Listening… say drive, faster, brake, repair or stop", false); }
                    public void onBeginningOfSpeech(){}
                    public void onRmsChanged(float v){}
                    public void onBufferReceived(byte[] b){}
                    public void onEndOfSpeech(){ listening=false; }
                    public void onError(int e){ listening=false; Toast.makeText(AgentService.this,"Voice error "+e+" — tap A > Speak and try again, or tap a button.",Toast.LENGTH_LONG).show(); log("Voice error "+e); }
                    public void onResults(Bundle r){
                        listening=false;
                        java.util.ArrayList<String> list=r.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                        if (list!=null && !list.isEmpty()) handleVoiceCommand(list.get(0));
                    }
                    public void onPartialResults(Bundle r){}
                    public void onEvent(int t, Bundle p){}
                });
                Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
                i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
                i.putExtra(RecognizerIntent.EXTRA_PROMPT, "Drive, brake, repair, stop");
                speech.startListening(i);
                log("Voice listening started in-game");
            } catch (Exception e) { listening=false; Toast.makeText(this,"Voice failed: "+e.getMessage(),Toast.LENGTH_LONG).show(); }
        });
    }
    public void handleVoiceCommand(String raw) {
        String low=(raw==null?"":raw.toLowerCase(Locale.US).trim());
        lastVoice=low; log("Voice heard: "+low);
        if(low.contains("hide text")||low.contains("voice text off")||low.contains("no text")||low.contains("quita el texto")){ if(Voice.showText(this)) Voice.toggleShowText(this); Voice.speak(this,"Voice text off. No text overlay while I talk."); return; }
        if(low.contains("show text")||low.contains("voice text on")||low.contains("muestra el texto")){ if(!Voice.showText(this)) Voice.toggleShowText(this); Voice.speak(this,"Voice text on. Text overlay shown."); return; }
        if(low.contains("mute")||low.contains("silencio")){ if(Voice.enabled(this)) Voice.toggle(this); Toast.makeText(this,"🔇 AI voice muted",Toast.LENGTH_SHORT).show(); return; }
        if(low.contains("unmute")||low.contains("talk back")||low.contains("habla")){ if(!Voice.enabled(this)) Voice.toggle(this); else Voice.speak(this,"I am here. Tell me what to do."); return; }
        if(low.contains("male")||low.contains("old computer")||low.contains("computadora antigua")||low.contains("voz de hombre")){ Voice.setPreset(this,"Male Old Computer"); Voice.speak(this,"Male Old Computer voice online. System ready."); return; }
        if(low.contains("original ai")||low.contains("retro voice")||low.contains("old ai voice")||low.contains("old voice")){ Voice.setPreset(this,"Original AI"); Voice.speak(this,"Original AI voice online. Hello Caleb."); return; }
        if(low.contains("retro robot")){ Voice.setPreset(this,"Retro Robot"); Voice.speak(this,"Retro Robot voice online."); return; }
        if(low.contains("arcade voice")){ Voice.setPreset(this,"Arcade"); Voice.speak(this,"Arcade voice online. Lets play."); return; }
        if(low.contains("deep machine")){ Voice.setPreset(this,"Deep Machine"); Voice.speak(this,"Deep Machine voice online."); return; }
        if(low.contains("spanish voice")||low.contains("voz en espanol")||low.contains("voz en español")){ Voice.setLanguage(this,true); Voice.speak(this,"Hola Caleb, ahora hablo en español con voz de computadora antigua."); return; }
        if(low.contains("english voice")){ Voice.setLanguage(this,false); Voice.speak(this,"English voice on. Retro preset kept."); return; }
        Voice.toast(this, "Heard: "+low, false);
        // v11.2: PHONE explore must win over FlexicX explore-drive. The old
        // order sent "explore phone" into driving holds on the home screen,
        // which long-pressed icons and opened delete/uninstall UI.
        if (low.contains("explore my phone")||low.contains("explore phone")||low.contains("explore the phone")
                ||low.contains("use my phone")||low.contains("look around my phone")||low.contains("look around the phone")
                ||low.contains("explora mi telefono")||low.contains("explora mi teléfono")) {
            explorePhone(low); return;
        }
        if (low.contains("stop exploring")||low.contains("stop explore")) { stopPhoneExplore("Stopped exploring your phone."); return; }
        if (low.contains("forget explore")||low.contains("reset explore memory")||low.contains("olvida la exploracion")) { forgetExploreMemory(); return; }
        if (low.contains("column")||low.contains("piano lines")||low.contains("piano test")) { showPianoColumnLines(); return; }
        if (low.contains("piano")||low.contains("tiles")) { startPianoTiles(low.contains("fast")?2:low.contains("slow")?0:1); return; }
        if (low.contains("cuphead")||low.contains("cup head")) { startCuphead(low.contains("boss")); return; }
        if (low.contains("ultimate")||low.contains("cheater")) { Toast.makeText(this,"😈 ULTIMATE PLAYER mode: say Piano Tiles or Cuphead. Single-player supervised, no multiplayer cheating.",Toast.LENGTH_LONG).show(); return; }
        if (low.contains("explore")||low.contains("city")||low.contains("all over")||low.contains("wander")||low.contains("explora")) {
            exploreMode=true; curveCareful=true;
            getSharedPreferences("glitchai",MODE_PRIVATE).edit().putBoolean("barrier_aware",true).putBoolean("careful_mode",true).apply();
            Voice.toast(this, "Explore mode: AI follows road, turns at openings, careful on curves. STOP anytime.", true);
            if (!driving) startAiDrive(); return;
        }
        if (low.contains("curve")||low.contains("curva")||low.contains("avoid crash")||low.contains("avoid crashing")||low.contains("perfect")||low.contains("follow")||low.contains("road")) {
            curveCareful=true; exploreMode=false;
            getSharedPreferences("glitchai",MODE_PRIVATE).edit().putBoolean("barrier_aware",true).putBoolean("careful_mode",true).apply();
            setThrottle(Math.min(driveThrottle,0.52f));
            Voice.toast(this, "Curve careful: brake before bends, smooth steering, avoid crashing. Perfect not guaranteed.", true);
            if (!driving) startAiDrive(); return;
        }
        if (low.contains("password")||low.contains("code")||low.contains("buy")||low.contains("purchase")||low.contains("delete")||low.contains("bank")) {
            Toast.makeText(this,"Blocked for safety: no passwords, purchases, deletes or banking.",Toast.LENGTH_LONG).show(); return;
        }
        if (low.contains("vision always")||low.contains("always see")||low.contains("keep vision")||low.contains("vision on")) {
            if (!visionAlwaysOn()) toggleVisionAlwaysOn(); else { startVisionFallbackLoop(); Voice.toast(this, "👁 Vision always ON · "+VisionService.statusText(), true); }
            return;
        }
        if (low.startsWith("open ") && !low.contains("flexicx")) {
            String app = low.substring(5).replace(" app","").trim();
            if (!app.isEmpty()) { openAppAutonomous(app); return; }
        }
        if (low.contains("flexicx")||low.contains("open the game")||low.contains("choose a map")||low.contains("choose map")||low.contains("pick a map")||low.contains("snow map")||low.contains("city map")) {
            String map=low.contains("city")?"city":low.contains("snow")?"snow":"any";
            openFlexicxAutonomous(map); return;
        }
        if (low.contains("stop")||low.contains("para")||low.contains("alto")) { emergencyStop(); return; }
        if (low.contains("repair")||low.contains("fix")||low.contains("wrench")||low.contains("repara")) { repairNow(); return; }
        if (low.contains("reverse")||low.contains("back up")||low.contains("reversa")) { reverseHold(); return; }
        if (low.contains("brake")||low.contains("frena")) { brakeTap(); return; }
        if (low.contains("barrier")||low.contains("careful")||low.contains("snow")||low.contains("cuidado")) {
            getSharedPreferences("glitchai",MODE_PRIVATE).edit().putBoolean("barrier_aware",true).putBoolean("careful_mode",true).apply();
            Voice.toast(this, "Barrier Aware + careful ON", false);
            if (!driving) startAiDrive(); return;
        }
        if (low.contains("faster")||low.contains("speed up")||low.contains("rapido")) { setThrottle(Math.min(1f,driveThrottle+0.18f)); Voice.toast(this, "Faster", false); return; }
        if (low.contains("slower")||low.contains("slow")||low.contains("despacio")) { setThrottle(Math.max(0.3f,driveThrottle-0.18f)); Voice.toast(this, "Slower / careful", false); return; }
        if (low.contains("left")||low.contains("izquierda")) { setSteer(-0.65f); handler.postDelayed(()->driveSteer=0f,1800); return; }
        if (low.contains("right")||low.contains("derecha")) { setSteer(0.65f); handler.postDelayed(()->driveSteer=0f,1800); return; }
        if (low.contains("straight")||low.contains("recto")) { setSteer(0f); aiSteerBias=0f; return; }
        if (low.contains("fast")) { startDriving(MODE_FAST); return; }
        if (low.contains("crash")) { startDriving(MODE_CRASH); return; }
        if (low.contains("cruise")) { startDriving(MODE_CRUISE); return; }
        if (low.contains("drive")||low.contains("go")||low.contains("maneja")||low.contains("conduce")) { startAiDrive(); return; }
        Toast.makeText(this,"Say: drive, faster, slower, brake, reverse, repair, barrier aware, left, right, straight, stop",Toast.LENGTH_LONG).show();
    }
    public void openFlexicxAutonomous(String map) {
        arm(); phoneExploring=false; autonomous = true; autoGoal = "flexicx"; autoMap = map; autoStep = 0;
        autoStartedAt = System.currentTimeMillis(); lastAutoTapAt = 0;
        if (visionAlwaysOn()) startVisionFallbackLoop();
        Voice.toast(this, "🤖 Opening FlexicX myself. Vision ON: press-any-key → menu → "+map+" map → drive. Big STOP in A anytime.", true);
        log("Autonomous FlexicX v10 map="+map+" vision="+VisionService.statusText());
        boolean launched=false;
        String[] pkgs={"com.SIDGIN.CarCrashSimulator","com.sidgin.carcrashsimulator"};
        for (String pkg: pkgs) {
            try {
                Intent i=getPackageManager().getLaunchIntentForPackage(pkg);
                if (i!=null) { i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i); launched=true; break; }
            } catch (Exception ignored) {}
        }
        if (!launched) {
            autonomous=false;
            Toast.makeText(this,"FlexicX not found by package. Open it once, then A > Speak > drive.",Toast.LENGTH_LONG).show();
            return;
        }
        handler.postDelayed(this::autonomousTick, 2600);
    }
    // v11.2 Explore Phone is its OWN mode, completely separate from FlexicX
    // driving. Short taps/scrolls/back/home only. No hold strokes ever, so
    // home-screen icons cannot long-press into delete/uninstall UI.
    private void stopGameModesForPhone() {
        driving=false; autonomous=false; pianoPlaying=false; cupPlaying=false;
        recovering=false; exploreMode=false; curveCareful=false; lastStrokes=null;
        brakeUntil=0; reverseUntil=0; driveSteer=0f; hideVisionStatus();
    }
    public boolean isPhoneExploring() { return phoneExploring; }
    public void stopPhoneExplore(String msg) {
        boolean was=phoneExploring; phoneExploring=false; hideVisionStatus();
        long mins=phoneStartedAt>0?(System.currentTimeMillis()-phoneStartedAt)/60000L:0;
        String summary=was?(" Explored "+mins+" min, opened "+phoneAppsOpened+" apps, saw "
            +phoneSeenScreens.size()+" screens, deleted nothing."):"";
        Voice.toast(this, msg+summary, true); Voice.speak(this,msg+summary);
        log("Explore phone stopped: "+msg+summary);
    }
    // v11.5: visited-app memory survives sessions (prefs), so the next
    // Explore starts with apps Caleb has not seen it open yet instead of
    // replaying Camera/Photos/Clock every time.
    private void loadExploreMemory() {
        try {
            java.util.Set<String> saved=getSharedPreferences("glitchai",MODE_PRIVATE)
                .getStringSet("explore_visited_apps",null);
            if (saved!=null) phoneVisited.addAll(saved);
        } catch (Exception ignored) {}
    }
    private void saveExploreMemory(String appLabel) {
        try {
            SharedPreferences sp=getSharedPreferences("glitchai",MODE_PRIVATE);
            sp.edit().putStringSet("explore_visited_apps",new java.util.HashSet<>(phoneVisited))
                .putString("explore_app_times",sp.getString("explore_app_times","")
                    +appLabel.toLowerCase(Locale.US)+"="+System.currentTimeMillis()+";").apply();
        } catch (Exception ignored) {}
    }
    public void forgetExploreMemory() {
        phoneVisited.clear(); phoneSeenScreens.clear(); phoneDoneActions.clear();
        getSharedPreferences("glitchai",MODE_PRIVATE).edit()
            .remove("explore_visited_apps").remove("explore_app_times").apply();
        Voice.toast(this, "🧠 Explore memory forgotten. Next Explore phone starts fresh.", true);
        Voice.speak(this,"Explore memory forgotten. Everything is new again.");
        log("Explore memory forgotten by Caleb");
    }
    private String pickPhrase(String[] options) {
        java.util.ArrayList<String> fresh=new java.util.ArrayList<>();
        for (String o: options) if (!phoneRecentPhrases.contains(o)) fresh.add(o);
        if (fresh.isEmpty()) { phoneRecentPhrases.clear(); fresh.addAll(java.util.Arrays.asList(options)); }
        String pick=fresh.get(phoneRandom.nextInt(fresh.size()));
        phoneRecentPhrases.add(pick);
        return pick;
    }
    private void updateExploreStatus(String what) {
        if (visionStatusView==null) showVisionStatus();
        if (visionStatusView==null) return;
        long mins=phoneStartedAt>0?(System.currentTimeMillis()-phoneStartedAt)/60000L:0;
        String plan=System.currentTimeMillis()<phonePlanBiasUntil&&!phonePlanBias.isEmpty()
            ?"AI plan: "+phonePlanBias:"curiosity planner";
        visionStatusView.setText("📱 EXPLORE "+mins+"m · apps "+phoneAppsOpened
            +" · screens "+phoneSeenScreens.size()+" · "+plan+" · "+what);
    }
    public void explorePhone(String goal) {
        arm(); stopGameModesForPhone();
        loadExploreMemory();
        phoneExploring=true; phoneCurrentApp=""; phoneCurrentPkg="";
        phoneGoal=goal==null?"explore phone":goal; phoneStep=0; phonePhase=0;
        phoneInAppSteps=0; phoneDrawerScrolls=0; phoneSameScreen=0; phoneAppsOpened=0;
        phoneSeenScreens.clear(); phoneDoneActions.clear(); phoneRecentActions.clear();
        phoneBlockedApps.clear(); phoneLastFingerprint=""; phonePlanBias="";
        phoneStartedAt=System.currentTimeMillis(); phoneLastPlanAt=0;
        if (visionAlwaysOn()) startVisionFallbackLoop();
        showVisionStatus();
        String hello=pickPhrase(new String[]{
            "Exploring your phone. I remember where I have been, so no repeats. Stop me anytime with the A button.",
            "Curiosity mode on. New apps first, short taps only, nothing deleted. I will keep going until you stop me.",
            "Let us see what is on this phone. I will skip the places I already explored.",
            "Exploring like a person. Looking, tapping, scrolling, reading. Big stop button is in the A menu."});
        Voice.toast(this, "📱 Explore phone v11.5: curious, no repeats, runs until A STOP. Short taps only, no holds/delete.", true);
        Voice.speak(this,hello);
        log("Explore phone v11.5 goal="+phoneGoal+" rememberedApps="+phoneVisited.size());
        home();
        handler.postDelayed(this::phoneExploreTick, 1700);
    }
    private String currentPackage() {
        try {
            AccessibilityNodeInfo root=getRootInActiveWindow();
            return root==null||root.getPackageName()==null?"":String.valueOf(root.getPackageName());
        } catch (Exception e) { return ""; }
    }
    private boolean dangerousLabel(String label) {
        String l=label==null?"":label.toLowerCase(Locale.US);
        return l.contains("uninstall")||l.contains("delete")||l.contains("remove app")
            ||l.contains("erase")||l.contains("factory reset")||l.contains("format")
            ||l.contains("buy")||l.contains("purchase")||l.contains("pay now")
            ||l.contains("password")||l.contains("passcode");
    }
    private boolean cancelDangerDialog(String low) {
        boolean danger=low.contains("uninstall")||low.contains("delete this app")
            ||low.contains("remove this app")||low.contains("do you want to delete")
            ||low.contains("erase all")||low.contains("factory reset");
        if (!danger) return false;
        log("Explore phone: danger dialog seen, cancelling. Screen="+low.substring(0,Math.min(160,low.length())));
        boolean cancelled=tapText("Cancel")||tapText("CANCEL")||tapText("No")||tapText("Keep");
        if (!cancelled) back();
        Voice.toast(this, "🛡 Delete/uninstall dialog cancelled. I never delete apps.", true);
        Voice.speak(this,"Cancelled. I will not delete anything.");
        return true;
    }
    private java.util.List<String> safeClickableLabels() {
        java.util.ArrayList<String> out=new java.util.ArrayList<>();
        try { collectSafeLabels(getRootInActiveWindow(),out,0); } catch (Exception ignored) {}
        return out;
    }
    private void collectSafeLabels(AccessibilityNodeInfo n, java.util.List<String> out, int depth) {
        if (n==null||depth>12||out.size()>=40) return;
        CharSequence t=n.getText(); CharSequence d=n.getContentDescription();
        String label=t!=null&&t.length()>0?String.valueOf(t):d!=null?String.valueOf(d):"";
        String l=label.toLowerCase(Locale.US).trim();
        if (n.isClickable() && label.length()>=2 && label.length()<=42 && !dangerousLabel(label)
                && !l.equals("settings") && !l.contains("play store") && !l.contains("uninstall")
                && !l.equals("allow") && !l.equals("ok") && !out.contains(label)) out.add(label);
        for (int i=0;i<n.getChildCount();i++) collectSafeLabels(n.getChild(i),out,depth+1);
    }
    private String firstScreenLine(String screen) {
        if (screen==null) return "";
        for (String line: screen.split("\n")) {
            String t=line.trim();
            if (t.length()>=3 && t.length()<=48 && !dangerousLabel(t)) return t;
        }
        return "";
    }
    private boolean exploreBlockedLabel(String label) {
        String l=label==null?"":label.toLowerCase(Locale.US).trim();
        if (dangerousLabel(label)) return true;
        String[] blocked={"settings","play store","glitchai","phone","messages","whatsapp","gmail",
            "contacts","bank","wallet","password","passcode","sign in","log in","login","subscribe",
            "install","allow","ok","send","call","share","follow","like","delete","uninstall",
            "remove","erase","buy","purchase","pay","files","drive","installer","camera shutter"};
        for (String b: blocked) if (l.equals(b)||l.contains(b)) return true;
        return false;
    }
    private long exploreAppLastSeen(String label) {
        String times=getSharedPreferences("glitchai",MODE_PRIVATE).getString("explore_app_times","");
        String key=label.toLowerCase(Locale.US)+"="; long last=0;
        for (String part: times.split(";")) if (part.startsWith(key)) {
            try { last=Math.max(last,Long.parseLong(part.substring(key.length()))); } catch (Exception ignored) {}
        }
        return last;
    }
    // Score apps by novelty first, then curiosity category, then least
    // recently visited. Only repeats an app after the drawer is exhausted.
    private String chooseExploreApp(java.util.List<String> labels, boolean allowRepeat) {
        String[] prefer={"clock","calculator","notes","calendar","weather","youtube","music",
            "spotify","trebel","camera","maps","chrome","browser","books","news","games",
            "gallery","photos","videos","radio","podcasts","translate","dictionary"};
        int rotate=prefer.length==0?0:phoneRandom.nextInt(prefer.length);
        String best=null; double bestScore=-1e18;
        for (String label: labels) {
            String l=label.toLowerCase(Locale.US).trim();
            if (exploreBlockedLabel(label)||phoneBlockedApps.contains(l)) continue;
            boolean visited=phoneVisited.contains(l);
            if (visited&&!allowRepeat) continue;
            double score=visited?0:1000;
            for (int i=0;i<prefer.length;i++) {
                if (l.contains(prefer[(i+rotate)%prefer.length])) { score+=120-i*3; break; }
            }
            long last=exploreAppLastSeen(label);
            if (last>0) score-=Math.max(0,500-(System.currentTimeMillis()-last)/60000.0);
            score+=phoneRandom.nextInt(90); // curiosity shuffle, not same order
            if (score>bestScore) { bestScore=score; best=label; }
        }
        return best;
    }
    private String exploreFingerprint(String pkg,String screen,java.util.List<String> labels) {
        StringBuilder b=new StringBuilder(pkg);
        int n=0;
        for (String l: labels) { b.append('|').append(l.toLowerCase(Locale.US)); if (++n>=10) break; }
        if (n==0&&screen!=null) b.append('|').append(screen.substring(0,Math.min(180,screen.length())));
        return Integer.toHexString(b.toString().hashCode());
    }
    private void recordExploreAction(String action) {
        phoneRecentActions.add(action);
        while (phoneRecentActions.size()>4) phoneRecentActions.remove(0);
    }
    private boolean exploreActionRepeated(String action) {
        return !phoneRecentActions.isEmpty()
            && phoneRecentActions.get(phoneRecentActions.size()-1).equals(action);
    }
    // Offline-model curiosity planner: every ~50s the downloaded model picks
    // ONE direction from what Explore remembers. Local novelty scoring keeps
    // working if no model is downloaded; labelled honestly in the pill.
    private void maybePhonePlan(String pkg,java.util.List<String> labels) {
        if (phonePlanning) return;
        long now=System.currentTimeMillis();
        if (now-phoneLastPlanAt<50000) return;
        phoneLastPlanAt=now;
        try {
            if (!OfflineAi.installed(this,OfflineAi.selected(this))) {
                log("Explore planner: no offline model downloaded, local curiosity planner");
                return;
            }
        } catch (Exception e) { return; }
        phonePlanning=true;
        final String prompt="You are Aero AI exploring Caleb's phone safely, short taps only, never delete. "
            +"Current app package="+pkg+" currentApp="+phoneCurrentApp+" visibleLabels="+labels
            +" alreadyVisitedApps="+phoneVisited+" screensSeen="+phoneSeenScreens.size()
            +". Reply ONE word only: newapp, feature, scroll, search, read, back, or drawer.";
        new Thread(() -> {
            String r;
            try { r=OfflineAi.generate(this,prompt); }
            catch (Throwable t) { r=""; }
            final String reply=r==null?"":r.trim().toLowerCase(Locale.US);
            handler.post(() -> {
                phonePlanning=false;
                if (!phoneExploring) return;
                String[] words={"newapp","feature","scroll","search","read","back","drawer"};
                for (String w: words) if (reply.contains(w)) {
                    phonePlanBias=w; phonePlanBiasUntil=System.currentTimeMillis()+90000;
                    log("Explore AI plan bias="+w+" reply="+reply);
                    break;
                }
            });
        }).start();
    }
    private void phoneExploreTick() {
        if (!phoneExploring || stopped) return;
        // Long session: runs until Caleb taps A STOP / says stop exploring.
        // Only a 3-hour battery safety cap ends it by itself.
        if (System.currentTimeMillis()-phoneStartedAt>3L*60L*60L*1000L) {
            stopPhoneExplore("Three hours of exploring. Pausing to save battery. Say explore my phone to keep going.");
            home(); return;
        }
        String screen=readScreen();
        String low=screen==null?"":screen.toLowerCase(Locale.US);
        String pkg=currentPackage().toLowerCase(Locale.US);
        phoneCurrentPkg=pkg;
        if (cancelDangerDialog(low)) {
            phoneBlockedApps.add(phoneCurrentApp.toLowerCase(Locale.US));
            phonePhase=0; phoneCurrentApp="";
            handler.postDelayed(this::phoneExploreTick,1800); return;
        }
        if (pkg.contains("settings") || low.contains("accessibility settings")) {
            // Settings is look-only: leave and keep exploring elsewhere
            // instead of ending the whole session like v11.2-v11.4 did.
            String what=pickPhrase(new String[]{
                "That is Settings. I only look there, I change nothing. Moving on.",
                "Settings found. Hands off. I will explore somewhere else.",
                "No settings changes without you, Caleb. Backing out and continuing."});
            Voice.toast(this, "📱 "+what, false); Voice.speak(this,what);
            phoneBlockedApps.add("settings"); phonePhase=0; phoneCurrentApp="";
            back();
            handler.postDelayed(()->{ if(phoneExploring){ home(); handler.postDelayed(this::phoneExploreTick,1500); } },1200);
            return;
        }
        java.util.List<String> labels=safeClickableLabels();
        String fingerprint=exploreFingerprint(pkg,screen,labels);
        boolean newScreen=phoneSeenScreens.add(fingerprint);
        if (fingerprint.equals(phoneLastFingerprint)) phoneSameScreen++; else phoneSameScreen=0;
        phoneLastFingerprint=fingerprint;
        maybePhonePlan(pkg,labels);
        boolean launcher=pkg.contains("launcher")||pkg.contains("home")||pkg.isEmpty();
        if (launcher&&phonePhase==2) { phonePhase=0; phoneCurrentApp=""; }
        boolean acted=false; String what=""; boolean speak=false; long pause=1800+phoneRandom.nextInt(1500);
        String bias=System.currentTimeMillis()<phonePlanBiasUntil?phonePlanBias:"";

        if (phoneSameScreen>=3) {
            // Same screen three looks in a row: break the loop, go elsewhere.
            what=pickPhrase(new String[]{
                "Same screen again. No repeats, backing out to find something new.",
                "I have seen this screen enough. Moving on.",
                "Loop detected. Leaving this spot and exploring elsewhere."});
            acted=back(); phoneSameScreen=0; phonePhase=phonePhase==2?2:0; speak=true;
            recordExploreAction("unstick-back");
        } else if (phonePhase==0) {
            float x=screenW()*(0.42f+phoneRandom.nextFloat()*0.16f);
            what=pickPhrase(new String[]{
                "Opening the app drawer to hunt for something new.",
                "Home. Let me look through the apps again, skipping the ones I know.",
                "Drawer time. New apps first.",
                "Checking what else is installed that I have not opened yet."});
            acted=swipe(x,screenH()*0.84f,x,screenH()*0.40f,300,"curious explore drawer");
            phonePhase=1; phoneDrawerScrolls=0; recordExploreAction("drawer");
        } else if (phonePhase==1) {
            boolean exhausted=phoneDrawerScrolls>=7;
            String app=chooseExploreApp(labels,exhausted);
            if (app!=null) {
                boolean repeat=phoneVisited.contains(app.toLowerCase(Locale.US));
                phoneCurrentApp=app; phoneVisited.add(app.toLowerCase(Locale.US));
                saveExploreMemory(app); phoneAppsOpened++;
                phoneInAppSteps=0; phoneDwellTarget=5+phoneRandom.nextInt(6); // 5-10 looks, varies per app
                what=pickPhrase(repeat?new String[]{
                        "Everything here is familiar now, so revisiting "+app+" the longest-ago one.",
                        "No brand-new apps left in this drawer. Back to "+app+" for a deeper look."}
                    :new String[]{
                        "New one: "+app+". Opening it.",
                        "I have not explored "+app+" yet. Let us see.",
                        "Curious about "+app+". Short tap, opening.",
                        app+" looks interesting. Going in."});
                acted=tapText(app); phonePhase=2; speak=true; pause=2600+phoneRandom.nextInt(1400);
                recordExploreAction("open:"+app.toLowerCase(Locale.US));
            } else {
                phoneDrawerScrolls++;
                boolean up=phoneDrawerScrolls>4&&phoneRandom.nextBoolean();
                float x=screenW()*(0.40f+phoneRandom.nextFloat()*0.20f);
                what=pickPhrase(new String[]{
                    "Only familiar apps here. Scrolling the drawer for new ones.",
                    "Seen these. Looking further down the list.",
                    "Hunting for an app I have not opened yet.",
                    "Nothing new on this page. Next page."});
                acted=up?swipe(x,screenH()*0.42f,x,screenH()*0.76f,300,"curious drawer scroll up")
                        :swipe(x,screenH()*0.78f,x,screenH()*0.40f,300,"curious drawer scroll");
                recordExploreAction(up?"drawer-up":"drawer-scroll");
            }
        } else {
            // Inside an app: novelty-scored choice, never the fixed script.
            phoneInAppSteps++;
            String seen=firstScreenLine(screen);
            String[] features={"Search","Home","Library","Videos","Photos","Albums","Discover",
                "Explore","Browse","Today","Songs","Playlists","Artists","Recent","Favorites",
                "Favourites","Categories","Games","Apps","Books","Movies","Shows","Live","Shorts",
                "History","Saved","Collections","For you","Radio","Podcasts","Weather","Calendar"};
            java.util.ArrayList<String> freshFeatures=new java.util.ArrayList<>();
            for (String f: features) {
                String key=pkg+"|"+f.toLowerCase(Locale.US);
                if (low.contains(f.toLowerCase(Locale.US))&&!phoneDoneActions.contains(key)
                        &&!exploreBlockedLabel(f)) freshFeatures.add(f);
            }
            java.util.ArrayList<String> pool=new java.util.ArrayList<>();
            if (!freshFeatures.isEmpty()) { pool.add("feature"); pool.add("feature"); }
            if (freshFeatures.contains("Search")) pool.add("search");
            pool.add("scroll"); pool.add("read");
            if (phoneInAppSteps>2) pool.add("scroll-up");
            if (phoneInAppSteps>=phoneDwellTarget) { pool.clear(); pool.add("leave"); }
            if (!bias.isEmpty()&&pool.contains(bias)) { pool.add(bias); pool.add(bias); }
            if (bias.equals("newapp")||bias.equals("drawer")) { pool.clear(); pool.add("leave"); }
            String action=pool.get(phoneRandom.nextInt(pool.size()));
            if (exploreActionRepeated(action)&&pool.size()>1) {
                for (String alt: pool) if (!alt.equals(action)) { action=alt; break; }
            }
            float x=screenW()*(0.38f+phoneRandom.nextFloat()*0.24f);
            switch (action) {
                case "search":
                case "feature": {
                    String f=action.equals("search")?"Search"
                        :freshFeatures.get(phoneRandom.nextInt(freshFeatures.size()));
                    phoneDoneActions.add(pkg+"|"+f.toLowerCase(Locale.US));
                    what=pickPhrase(new String[]{
                        "Inside "+phoneCurrentApp+". Trying "+f+", I have not opened that here.",
                        phoneCurrentApp+" has "+f+". Curious, tapping it.",
                        "New corner of "+phoneCurrentApp+": "+f+".",
                        "Let us check "+f+" in "+phoneCurrentApp+"."});
                    acted=tapText(f); speak=phoneRandom.nextBoolean();
                    break;
                }
                case "scroll-up":
                    what=pickPhrase(new String[]{
                        "Scrolling back up in "+phoneCurrentApp+" to re-check the top.",
                        "Up a bit in "+phoneCurrentApp+", something may have loaded.",
                        "Back toward the top of "+phoneCurrentApp+"."});
                    acted=swipe(x,screenH()*0.40f,x,screenH()*0.74f,300,"curious app scroll up");
                    break;
                case "read":
                    what=pickPhrase(new String[]{
                        "Reading this screen"+(seen.isEmpty()?"":" — I see "+seen)+".",
                        "Pausing to actually look"+(seen.isEmpty()?" around "+phoneCurrentApp:" at "+seen)+".",
                        "Taking this in"+(seen.isEmpty()?"":" — "+seen)+" before moving."});
                    acted=true; speak=true; pause=3600+phoneRandom.nextInt(2000);
                    break;
                case "leave":
                    what=pickPhrase(new String[]{
                        "Good look around "+phoneCurrentApp+". Next app.",
                        "Done with "+phoneCurrentApp+" for now. Hunting for a new one.",
                        phoneCurrentApp+" explored. Back home, drawer, something fresh.",
                        "Leaving "+phoneCurrentApp+". Curiosity wants a new app."});
                    acted=home(); phonePhase=0; phoneCurrentApp=""; speak=true;
                    break;
                default: // scroll
                    what=pickPhrase(new String[]{
                        "Scrolling "+phoneCurrentApp+" to see what is below.",
                        "More of "+phoneCurrentApp+", scrolling down.",
                        "Looking further into "+phoneCurrentApp+".",
                        "Down we go in "+phoneCurrentApp+"."});
                    acted=swipe(x,screenH()*0.76f,x,screenH()*0.40f,300,"curious app scroll");
                    break;
            }
            recordExploreAction(action);
            if (!newScreen&&action.equals("scroll")) pause=Math.max(1200,pause-700);
        }
        phoneStep++;
        Voice.toast(this, "📱 "+what, false);
        if (speak||phoneStep%4==0) Voice.speak(this,what);
        updateExploreStatus(what);
        log("Curious explore v11.5 step="+phoneStep+" phase="+phonePhase+" "+what
            +" pkg="+pkg+" newScreen="+newScreen+" screens="+phoneSeenScreens.size()
            +" apps="+phoneAppsOpened+" remembered="+phoneVisited.size()
            +" bias="+bias+" vision="+VisionService.statusText()+" acted="+acted);
        handler.postDelayed(this::phoneExploreTick,pause);
    }
    public void openAppAutonomous(String name) {
        arm(); phoneExploring=false; driving=false; pianoPlaying=false; cupPlaying=false; autonomous = true; autoGoal = "open:" + name; autoStep = 0;
        autoStartedAt = System.currentTimeMillis();
        if (visionAlwaysOn()) startVisionFallbackLoop();
        if (!launchAppByLabel(name)) {
            autonomous=false;
            Toast.makeText(this,"App not found: "+name+". Say the exact app name.",Toast.LENGTH_LONG).show();
            return;
        }
        Voice.toast(this,"🤖 Opening "+name+" and looking with vision. STOP in A anytime.",true);
        handler.postDelayed(this::autonomousTick, 2200);
    }
    private boolean launchAppByLabel(String name) {
        try {
            java.util.List<android.content.pm.ApplicationInfo> apps =
                getPackageManager().getInstalledApplications(android.content.pm.PackageManager.GET_META_DATA);
            String want = name.toLowerCase(Locale.US).trim();
            android.content.pm.ApplicationInfo best = null;
            for (android.content.pm.ApplicationInfo ai : apps) {
                String label = String.valueOf(getPackageManager().getApplicationLabel(ai)).toLowerCase(Locale.US);
                if (label.equals(want)) { best = ai; break; }
                if (best == null && label.contains(want)) best = ai;
            }
            if (best == null) return false;
            Intent i = getPackageManager().getLaunchIntentForPackage(best.packageName);
            if (i == null) return false;
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i);
            log("Autonomous opened app " + best.packageName);
            return true;
        } catch (Exception e) { log("Open app autonomous failed: " + e.getMessage()); return false; }
    }
    private boolean tapFirstLabel(String[] labels, String why) {
        for (String label : labels) {
            String l = label.toLowerCase(Locale.US);
            if (dangerousLabel(label)||l.equals("allow")||l.contains("install")) continue;
            if (tapText(label)) {
                lastAutoTapAt = System.currentTimeMillis(); autoStep++;
                log("Autonomous tap '" + label + "' (" + why + ") step=" + autoStep);
                Voice.toast(this, "🤖 Vision/text: tapped "+label, false);
                return true;
            }
        }
        return false;
    }
    // Autonomous screen-state loop: accessibility text first (exact buttons),
    // vision frame/motion second (games with no readable text, e.g. FlexicX
    // press-any-key). Never buys/deletes/enters passwords. STOP cancels.
    private void autonomousTick() {
        if (!autonomous || stopped) return;
        if (System.currentTimeMillis() - autoStartedAt > 90000) {
            autonomous=false;
            Toast.makeText(this,"Autonomous explore timed out safely. Tap A > Speak and tell me the next goal.",Toast.LENGTH_LONG).show();
            log("Autonomous timeout goal=" + autoGoal);
            return;
        }
        String screen = readScreen();
        String low = screen == null ? "" : screen.toLowerCase(Locale.US);
        boolean acted = false;
        if (autoGoal.equals("flexicx")) {
            if (low.contains("press any") || low.contains("tap to start") || low.contains("touch to start")
                    || low.contains("press to continue") || low.contains("tap anywhere")) {
                acted = tapXY(screenW()*0.5f, screenH()*0.62f, "press any key / tap to start");
                if (acted) { autoStep++; lastAutoTapAt = System.currentTimeMillis(); }
            }
            if (!acted) acted = tapFirstLabel(new String[]{"Tap to Start","Press any key","Continue","CONTINUE","OK"}, "splash");
            if (!acted && autoStep < 3) acted = tapFirstLabel(new String[]{"Play","PLAY","Start","START","Free Ride","Free roam","Drive"}, "main menu");
            if (!acted) {
                String[] mapWords = autoMap.equals("snow") ? new String[]{"Snow","Winter","Snowy","Ice"}
                    : autoMap.equals("city") ? new String[]{"City","Urban","Town","Street"}
                    : new String[]{"Maps","Map","Levels","Snow","City","Road","Free"};
                acted = tapFirstLabel(mapWords, "choose map " + autoMap);
            }
            if (!acted && autoStep >= 2) acted = tapFirstLabel(new String[]{"Start","Play","Drive","Race","GO"}, "start map");
            if (!acted && autoStep == 0 && VisionService.fresh()
                    && System.currentTimeMillis() - autoStartedAt > 7000) {
                // FlexicX splash often has no accessibility text: vision is
                // fresh and screen is a game canvas, so tap centre like a person.
                acted = tapXY(screenW()*0.5f, screenH()*0.60f, "vision splash tap (no readable text)");
                if (acted) { autoStep++; lastAutoTapAt = System.currentTimeMillis(); }
            }
            boolean hudLikely = low.contains("kmh") || low.contains("km/h") || low.contains("abs") || low.contains("tcs");
            if (hudLikely || (autoStep >= 3 && System.currentTimeMillis() - lastAutoTapAt > 6500)) {
                autonomous=false;
                Voice.toast(this, "🤖 In FlexicX map. AI DRIVE starting — vision avoid/repair/reverse. Big STOP in A.", true);
                log("Autonomous FlexicX reached driving hudLikely=" + hudLikely + " steps=" + autoStep);
                handler.postDelayed(this::startAiDrive, 1200);
                return;
            }
        } else {
            // Explore / open-app: tap safe visible next actions, scroll to look.
            if (cancelDangerDialog(low)) { handler.postDelayed(this::autonomousTick,1600); return; }
            acted = tapFirstLabel(new String[]{"Continue","CONTINUE","Next","Start","Play","Open"}, "explore safe action");
            if (!acted && autoStep % 3 == 2) {
                acted = swipe(screenW()*0.5f, screenH()*0.78f, screenW()*0.5f, screenH()*0.38f, 300, "explore scroll look short");
                if (acted) autoStep++;
            }
            if (autoStep >= 6) {
                autonomous=false;
                Voice.toast(this, "🤖 Explored with vision. Tell me the next goal in A > Speak.", true);
                return;
            }
        }
        handler.postDelayed(this::autonomousTick, acted ? 1800 : 1400);
    }
    // v11 ULTIMATE PLAYER (playful): single-player supervised helpers only.
    // No multiplayer cheating, anti-cheat bypass, or account exploits.
    public void startPianoTiles(int speed){
        arm(); phoneExploring=false; autonomous=false; pianoPlaying=true; cupPlaying=false; driving=false; pianoSpeed=Math.max(0,Math.min(2,speed));
        pianoLastCol=-1; pianoMisses=0; pianoHits=0; pianoLastTapAt=0; pianoAdSeenAt=0; pianoAdPaused=false;
        pianoTappedIds.clear(); syncPianoBoard(); publishPianoIgnore();
        if(visionAlwaysOn()) startVisionFallbackLoop();
        Voice.toast(this, "🎹 Piano Tiles AI v12.4: presses each column at the MIDDLE OF THE SCREEN (50% line) as the note crosses it, every column incl. left, closes ads. Hand near A STOP.", true);
        Voice.speak(this,"Piano Tiles. I press each note at the middle of the screen and close ads."); log("Piano Tiles v12.4 screen-middle start base="+pianoSpeed+" vision="+VisionService.gameStatusText());
        handler.postDelayed(this::pianoTick,1200);
    }
    private void syncPianoBoard(){
        SharedPreferences sp=getSharedPreferences("glitchai",MODE_PRIVATE);
        VisionService.pianoBoardLeft=sp.getFloat("piano_board_left",0.015f);
        VisionService.pianoBoardRight=sp.getFloat("piano_board_right",0.985f);
    }
    private void publishPianoIgnore(){
        try{
            if(bubbleBtn!=null && bubbleParams!=null){
                float pad=0.02f;
                VisionService.pianoIgnoreL=bubbleParams.x/(float)screenW()-pad;
                VisionService.pianoIgnoreT=bubbleParams.y/(float)screenH()-pad;
                VisionService.pianoIgnoreR=(bubbleParams.x+bubbleParams.width)/(float)screenW()+pad;
                VisionService.pianoIgnoreB=(bubbleParams.y+bubbleParams.height)/(float)screenH()+pad;
            }
        }catch(Exception ignored){}
    }
    // Ad guard: exact Close/Skip/No-thanks labels only, after a short timer
    // wait so countdown ads can finish. NEVER taps Install/Buy/Open/Play ad CTAs.
    private boolean pianoAdGuard(long now){
        if(now-pianoAdLastCheckAt<650) return pianoAdPaused;
        pianoAdLastCheckAt=now;
        String screen=readScreen(); String low=screen==null?"":screen.toLowerCase(Locale.US);
        boolean adLikely=low.contains("skip ad")||low.contains("close ad")||low.contains("advertisement")
            ||low.contains("ad will")||low.contains("reward in")||low.contains("your ad")
            ||(low.contains("no thanks")&&(low.contains("install")||low.contains("ad")));
        if(!adLikely){ pianoAdSeenAt=0; pianoAdPaused=false; return false; }
        if(pianoAdSeenAt==0){ pianoAdSeenAt=now; pianoAdPaused=true;
            Voice.toast(this, "🎹 Ad seen — waiting for Skip/Close, will not tap Install/Buy.", false);
            log("Piano ad detected, waiting timer"); return true; }
        pianoAdPaused=true;
        if(now-pianoAdSeenAt>=1500 && now-pianoAdLastCloseAt>4000){
            for(String label:new String[]{"Skip Ad","Skip ad","Skip","Close Ad","Close ad","No thanks","No Thanks","Close"}){
                if(tapText(label)){ pianoAdLastCloseAt=now; pianoAdSeenAt=0; pianoAdPaused=false;
                    Voice.toast(this, "🎹 Ad closed ("+label+") — resuming Piano Tiles.", false);
                    Voice.speak(this,"Ad closed. Resuming Piano Tiles."); log("Piano ad closed via "+label); return true; }
            }
        }
        return true;
    }
    private void pianoTick(){
        if(!pianoPlaying||stopped) return;
        SharedPreferences sp=getSharedPreferences("glitchai",MODE_PRIVATE);
        // Caleb v12.4: "I meant in the middle of the screen not the middle
        // of the notes". Trigger = SCREEN middle line (default 50% of
        // screen height). Press the tile's column AT that line as soon as
        // the note crosses it -- do NOT wait for the tile centre, which
        // let notes slip past unpressed and lose. New pref key so an old
        // saved 55% centre-trigger cannot carry over.
        float triggerY=sp.getFloat("piano_screen_trigger_y",0.50f);
        long now=System.currentTimeMillis();
        publishPianoIgnore();
        if(pianoAdGuard(now)){ handler.postDelayed(this::pianoTick,700); return; }
        float vel=VisionService.fresh()?VisionService.pianoVelocity:0f;
        float level=VisionService.fresh()?VisionService.pianoSpeedLevel:1f;
        if(VisionService.fresh() && now-VisionService.pianoQueueAt<1200){
            int[] cols=VisionService.pianoQueueCol;
            float[] tops=VisionService.pianoQueueTop, bots=VisionService.pianoQueueBottom;
            long[] ids=VisionService.pianoQueueId;
            float boardL=sp.getFloat("piano_board_left",0.015f);
            float boardR=sp.getFloat("piano_board_right",0.985f);
            float boardW=Math.max(0.40f,boardR-boardL);
            java.util.ArrayList<float[]> strokes=new java.util.ArrayList<>();
            java.util.ArrayList<Long> dueIds=new java.util.ArrayList<>();
            float lead=Math.max(0.02f,Math.min(0.12f,vel*0.09f)); // gesture latency
            for(int i=0;i<cols.length && strokes.size()<4;i++){
                long id=ids[i]; if(pianoTappedIds.contains(id)) continue;
                float top=tops[i], bottom=bots[i];
                if(top>0.94f){ pianoMisses++; pianoTappedIds.add(id); continue; }
                // Due the moment the note reaches/crosses the screen-middle
                // line. Also due if a fast frame jump already carried it
                // past the line (rescue below) so it is never skipped.
                if(bottom+lead<triggerY) continue;
                int col=Math.max(0,Math.min(3,cols[i]));
                float colL=boardL+boardW*col/4f, colW=boardW/4f;
                // Centre of column, clamped inset: left tap can never land
                // on the screen edge / separator (full-left miss fix).
                float fx=Math.max(colL+colW*0.34f,Math.min(colL+colW*0.66f,colL+colW*0.50f));
                // Tap AT the screen-middle line while the note covers it.
                // Rescue: if the note already jumped past the line between
                // frames, tap inside the note itself instead of white above
                // it -- pressing late beats not pressing and losing.
                float fy=(top<=triggerY+0.01f)?triggerY
                        :Math.max(top+0.02f,Math.min(bottom-0.02f,(top+bottom)/2f));
                float len=bottom-top;
                long hold=len>0.34f?Math.min(650L,Math.max(260L,(long)(len/Math.max(0.25f,vel)*450)))
                        :Math.max(55L,Math.min(110L,(long)(110/level)));
                strokes.add(new float[]{screenW()*fx,screenH()*fy,screenW()*fx,screenH()*fy+3,0,hold});
                dueIds.add(id); pianoLastCol=col;
            }
            if(!strokes.isEmpty() && now-pianoLastTapAt>=35){
                boolean ok=gesture(strokes.toArray(new float[0][]),
                    "piano v12.4 screen-middle tap x"+strokes.size()+" line="+triggerY+" vel="+vel+" hits="+pianoHits+" misses="+pianoMisses);
                if(ok){
                    pianoTappedIds.addAll(dueIds); pianoHits+=dueIds.size(); pianoLastTapAt=now;
                    if(pianoHits%25<dueIds.size()) Voice.toast(this, "🎹 "+pianoHits+" notes at screen middle · speed x"+String.format(Locale.US,"%.1f",level)+" · misses "+pianoMisses, false);
                }
            }
            if(pianoTappedIds.size()>500){
                long maxId=0; for(long id:pianoTappedIds) maxId=Math.max(maxId,id);
                final long keepFrom=maxId-300; pianoTappedIds.removeIf(id->id<keepFrom);
            }
        }
        long base=pianoSpeed==0?70:pianoSpeed==2?40:50;
        long delay=Math.max(30L,Math.min(100L,(long)(base/Math.max(0.7f,level))));
        handler.postDelayed(this::pianoTick,delay);
    }
    public void pianoCalibrate(float delta){
        SharedPreferences sp=getSharedPreferences("glitchai",MODE_PRIVATE);
        float y=Math.max(0.40f,Math.min(0.65f,sp.getFloat("piano_screen_trigger_y",0.50f)+delta));
        sp.edit().putFloat("piano_screen_trigger_y",y).apply();
        Toast.makeText(this,"🎹 Piano screen-middle line "+Math.round(y*100)+"% of screen — notes pressed in their column at this line. Earlier (higher) if late, later (lower) if early.",Toast.LENGTH_LONG).show();
        showPianoColumnLines();
    }
    public void pianoBoardCalibrate(String mode){
        SharedPreferences sp=getSharedPreferences("glitchai",MODE_PRIVATE);
        float l=sp.getFloat("piano_board_left",0.015f), r=sp.getFloat("piano_board_right",0.985f);
        if(mode.equals("narrow")){ l=Math.min(0.20f,l+0.015f); r=Math.max(0.80f,r-0.015f); }
        else if(mode.equals("wide")){ l=Math.max(0f,l-0.015f); r=Math.min(1f,r+0.015f); }
        else if(mode.equals("left")){ l=Math.max(0f,l-0.01f); r=Math.max(0.80f,r-0.01f); }
        else if(mode.equals("right")){ l=Math.min(0.20f,l+0.01f); r=Math.min(1f,r+0.01f); }
        else { l=0.015f; r=0.985f; }
        sp.edit().putFloat("piano_board_left",l).putFloat("piano_board_right",r).apply();
        syncPianoBoard();
        Toast.makeText(this,"🎹 Piano board "+Math.round(l*100)+"%–"+Math.round(r*100)+"% — lines must sit on the 4 column edges, dots 1-4 in column centres.",Toast.LENGTH_LONG).show();
        showPianoColumnLines();
    }
    // Test mode: column boundary lines + centre dots 1-4 + middle trigger
    // line for 8s over Piano Tiles. Bright cyan/magenta (never read as a
    // black tile), not touchable.
    public void showPianoColumnLines(){
        try{
            if(wm==null) wm=(WindowManager)getSystemService(WINDOW_SERVICE);
            syncPianoBoard(); publishPianoIgnore();
            SharedPreferences sp=getSharedPreferences("glitchai",MODE_PRIVATE);
            float boardL=sp.getFloat("piano_board_left",0.015f), boardR=sp.getFloat("piano_board_right",0.985f);
            float triggerY=sp.getFloat("piano_screen_trigger_y",0.50f);
            java.util.ArrayList<View> views=new java.util.ArrayList<>();
            for(int i=0;i<=4;i++){
                float fx=boardL+(boardR-boardL)*i/4f;
                TextView bar=new TextView(this); bar.setBackgroundColor(Color.argb(200,0,220,255));
                WindowManager.LayoutParams lp=new WindowManager.LayoutParams(dp(3),screenH(),
                    Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,PixelFormat.TRANSLUCENT);
                lp.gravity=Gravity.TOP|Gravity.START; lp.x=(int)(screenW()*fx)-dp(1); lp.y=0;
                wm.addView(bar,lp); views.add(bar);
            }
            TextView trig=new TextView(this); trig.setBackgroundColor(Color.argb(210,255,0,180));
            WindowManager.LayoutParams tp=new WindowManager.LayoutParams(screenW(),dp(3),
                Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,PixelFormat.TRANSLUCENT);
            tp.gravity=Gravity.TOP|Gravity.START; tp.x=0; tp.y=(int)(screenH()*triggerY);
            wm.addView(trig,tp); views.add(trig);
            for(int c=0;c<4;c++){
                float fx=boardL+(boardR-boardL)*(c+0.5f)/4f;
                Button dot=new Button(this); dot.setText(String.valueOf(c+1)); dot.setTextSize(16);
                dot.setTextColor(Color.WHITE); dot.setTypeface(null,android.graphics.Typeface.BOLD); dot.setPadding(0,0,0,0);
                dot.setBackground(round(Color.argb(220,255,0,180),dp(24)));
                WindowManager.LayoutParams lp=new WindowManager.LayoutParams(dp(48),dp(48),
                    Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,PixelFormat.TRANSLUCENT);
                lp.gravity=Gravity.TOP|Gravity.START;
                lp.x=(int)(screenW()*fx)-dp(24); lp.y=(int)(screenH()*triggerY)-dp(24);
                wm.addView(dot,lp); views.add(dot);
            }
            Toast.makeText(this,"🎹 Column lines 8s: cyan lines on column edges, pink dots 1-4 where taps land, pink line = SCREEN-MIDDLE press line "+Math.round(triggerY*100)+"%. Screenshot if dot 1 is not inside the left column.",Toast.LENGTH_LONG).show();
            handler.postDelayed(()->{ for(View v:views) try{wm.removeView(v);}catch(Exception ignored){} },8000);
        }catch(Exception e){ log("Piano column lines failed: "+e.getMessage()); }
    }

    // v12.0 EXACT Cuphead beta preset from Caleb's 3 screenshots.
    // Plane boss: joystick ~24/79, pause top-right, rotate 87/42,
    // bomb 86/61, EX 77/68, lock 66/89, shoot hand 75/87, dash 86/87.
    // Map: joystick 24/80, cards 16/57, BACK 75/83, ENTER 85/82.
    // Menu: START/ACHIEVEMENTS/OPTIONS/DLC/EXIT centre, BACK/ENTER,
    // CONFIRM Z bottom-right, trash left NEVER tapped.
    public void applyCupheadBetaPreset(){
        SharedPreferences.Editor e=getSharedPreferences("glitchai",MODE_PRIVATE).edit();
        Object[][] c={
            {"cup_joy",0.24f,0.795f},{"cup_left",0.195f,0.795f},{"cup_right",0.285f,0.795f},
            {"cup_up",0.24f,0.705f},{"cup_down",0.24f,0.885f},
            {"cup_confirm",0.85f,0.82f},{"cup_enter",0.85f,0.82f},
            {"cup_cancel",0.75f,0.83f},{"cup_back",0.75f,0.83f},
            {"cup_pause",0.875f,0.10f},{"cup_cards",0.16f,0.57f},
            {"cup_shoot",0.75f,0.87f},{"cup_dash",0.86f,0.87f},{"cup_jump",0.86f,0.87f},
            {"cup_ex",0.77f,0.68f},{"cup_lock",0.66f,0.89f},{"cup_aim",0.66f,0.89f},
            {"cup_switch",0.87f,0.42f},{"cup_bomb",0.86f,0.61f},{"cup_parry",0.86f,0.87f},
            {"cup_start",0.522f,0.348f}};
        for(Object[] r:c){ e.putFloat("ctl_"+r[0]+"_x",(Float)r[1]); e.putFloat("ctl_"+r[0]+"_y",(Float)r[2]); }
        e.putBoolean("v120_cuphead_preset",true).apply();
        log("Cuphead v12 beta screenshot preset applied");
    }
    // Joystick drag: start at centre, drag toward direction, HOLD there.
    // A tap on a direction arrow does nothing in this port — the stick
    // must be dragged from its centre (24/79.5) and held.
    private float[] cupJoyEnd(String dir){
        float[] j=ctlPx("cup_joy",0.24f,0.795f);
        float dx=dir.contains("left")?-0.050f:dir.contains("right")?0.050f:0f;
        float dy=dir.contains("up")?-0.088f:dir.contains("down")?0.088f:0f;
        return new float[]{j[0]+screenW()*dx, j[1]+screenH()*dy};
    }
    private float[] cupJoyStroke(String dir,long start,long ms){
        float[] j=ctlPx("cup_joy",0.24f,0.795f), e=cupJoyEnd(dir);
        return new float[]{j[0],j[1],e[0],e[1],start,ms};
    }
    public void startCuphead(){ startCuphead(false); }
    public void startCuphead(boolean bossOnly){
        arm(); phoneExploring=false; autonomous=false; cupPlaying=true; pianoPlaying=false; driving=false;
        cupBossOnly=bossOnly; cupEnteredLevel=bossOnly;
        cupState=bossOnly?"boss":"unknown"; cupStateSince=System.currentTimeMillis();
        cupStartedAt=cupStateSince; cupNavStep=0; cupSameState=0; cupConfirmStreak=0;
        cupLastNavAt=0; cupLastConfirmAt=0; cupLastFingerprint="";
        if(visionAlwaysOn()) startVisionFallbackLoop();
        showVisionStatus();
        Voice.toast(this, bossOnly
            ? "☕ Cuphead boss only: shoot, avoid, jump/dash, parry pink. A STOP anytime."
            : "☕ Cuphead v12 beta preset: joystick drag, ENTER/BACK, START menu, map walk, plane/ground boss shoot+EX+dodge. No Z spam, never trash. A STOP anytime.", true);
        Voice.speak(this,bossOnly?"Cuphead boss fight. I will shoot and avoid attacks."
            :"Cuphead. I will navigate the whole game. Menu, map, then boss.");
        applyCupheadBetaPreset(); cupBossTicks=0; cupShooting=false; cupShootOk=false; cupUnknownBossStreak=0; cupAwaitDifficultyUntil=0; log("Cuphead v12.5 start bossOnly="+bossOnly+" vision="+VisionService.gameStatusText());
        handler.postDelayed(this::cupTick,1200);
    }
    // Classify the Cuphead screen. Accessibility text first (exact menu
    // words when the beta port exposes them); vision threat/motion second
    // (Unity canvas ports expose no text). Boss is only entered from a
    // level intro / map-enter action / sustained threat, never assumed
    // on a menu — that assumption was the Z-spam bug.
    private String cupClassify(String low, float score, float motion){
        if(low.contains("you died")||low.contains("knocked out")||low.contains("retry")
                ||low.contains("try again")||low.contains("dead!")) return "death";
        if(low.contains("paused")||low.contains("resume")||low.contains("exit to map")) return "pause";
        if(low.contains("knockout")||low.contains("contract")||low.contains("victory")
                ||low.contains("well done")||low.contains("grade")) return "victory";
        if(low.contains("porkrind")||low.contains("shop")) return "shop"; // EQUIP/SHIFT is on the MAP screenshot, not shop
        if(low.contains("press any")||low.contains("press z")||low.contains("press start")
                ||low.contains("tap to start")||low.contains("press a button")) return "title";
        if(low.contains("select a file")||low.contains("choose a file")||low.contains("file a")
                ||low.contains("file b")||low.contains("erase file")) return "file";
        if(low.contains("achievements")||low.contains("confirm z")
                ||(low.contains("start")&&low.contains("options")&&low.contains("exit"))) return "menu";
        if(low.contains("new game")||low.contains("continue")||low.contains("single player")
                ||low.contains("1 player")||low.contains("two player")||low.contains("start game")) return "menu";
        if(low.contains("ready")||low.contains("wallop")||low.contains("inkwell")
                ||low.contains("botanic panic")||low.contains("ruse of an ooze")
                ||low.contains("floral fury")||low.contains("threatenin")) return "level_intro";
        if(low.contains("elder kettle")||low.contains("mugman")||low.contains("cuphead:")
                ||low.contains("devil")&&low.contains("...")) return "dialogue";
        // v12.5 difficulty: Caleb "it even selected simple instead of normal".
        // Unknown-explore joystick up + confirm moved highlight to Simple.
        if(low.contains("simple")&&low.contains("normal")) return "difficulty";
        if(low.contains("world")||low.contains("isle")||low.contains("map")) return "map";
        // Death/victory cream card (video: RETRY/EXIT TO MAP/QUIT GAME).
        if(cupEnteredLevel && VisionService.fresh() && VisionService.cupCard>0.42f
                && motion<0.03f && System.currentTimeMillis()>cupAwaitDifficultyUntil) return "death";
        // v12.5 boss promotion: sustained threat/motion on a canvas screen
        // that is not menu/card = boss, even if whole-game mode was started
        // already inside the level (video pill: UNKNOWN, no shooting).
        if(cupUnknownBossStreak>=2) return "boss";
        if(VisionService.fresh() && VisionService.cupDarkMenu>0.58f && !cupEnteredLevel) return "menu";
        if(cupState.equals("boss")||cupState.equals("level_intro")) return "boss";
        // Plane-boss sky is blue too: blue only means map from map/menu,
        // never from unknown (that stole boss screens into map-walk).
        if(!cupEnteredLevel && VisionService.fresh() && VisionService.cupBlue>0.34f
                && (cupState.equals("map")||cupState.equals("menu"))) return "map";
        if(cupEnteredLevel && score>0.14f) return "boss";
        if(cupState.equals("map")||cupState.equals("dialogue")||cupState.equals("menu")) return cupState;
        return "unknown";
    }
    private void cupSetState(String next){
        if(next.equals(cupState)){ cupSameState++; return; }
        log("Cuphead state "+cupState+" -> "+next+" step="+cupNavStep);
        cupState=next; cupStateSince=System.currentTimeMillis();
        cupSameState=0; cupConfirmStreak=0; cupNavStep=0;
        if(next.equals("boss")){ cupEnteredLevel=true; cupLevels++;
            Voice.speak(this,"Boss fight. Shooting and avoiding attacks."); }
        else if(next.equals("map")) Voice.speak(this,"On the map. Walking to a level.");
        else if(next.equals("menu")) Voice.speak(this,"Menu. Choosing continue.");
        else if(next.equals("death")){ cupDeaths++; Voice.speak(this,"Knocked out. Retrying."); }
        else if(next.equals("victory")) Voice.speak(this,"Knockout. We won.");
        else if(next.equals("shop")) Voice.speak(this,"Shop. Leaving without buying.");
    }
    // One confirm (Z/action) tap, hard anti-spam: at most one per 2.6s,
    // and after 3 confirms in the same state we stop confirming and try
    // moving instead. This is the direct fix for "just pressing z".
    private boolean cupConfirm(String why){
        long now=System.currentTimeMillis();
        if(now-cupLastConfirmAt<2600 || cupConfirmStreak>=3) return false;
        float[] c=ctlPx("cup_enter",0.85f,0.82f);
        cupLastConfirmAt=now; cupConfirmStreak++; cupLastNavAt=now;
        return tapXY(c[0],c[1],"cuphead ENTER confirm ("+why+") streak="+cupConfirmStreak);
    }
    private boolean cupTapLabel(String[] labels, String why){
        long now=System.currentTimeMillis();
        if(now-cupLastNavAt<1800) return false;
        for(String label:labels){
            String l=label.toLowerCase(Locale.US);
            if(dangerousLabel(label)||l.contains("erase")||l.contains("delete")
                    ||l.contains("quit")||l.contains("buy")||l.contains("options")) continue;
            if(tapText(label)){ cupLastNavAt=now; cupConfirmStreak=0;
                log("Cuphead tap '"+label+"' ("+why+") state="+cupState); return true; }
        }
        return false;
    }
    // Map/menu movement = drag the big joystick from centre and hold.
    private boolean cupMove(String dir, long ms){
        cupLastNavAt=System.currentTimeMillis();
        return gesture(new float[][]{cupJoyStroke(dir,0,ms)},
            "cuphead joystick drag "+dir+" "+ms+"ms state="+cupState);
    }
    private void cupTick(){
        if(!cupPlaying||stopped) return;
        long now=System.currentTimeMillis();
        boolean fresh=VisionService.fresh();
        float score=fresh?VisionService.cupThreatScore:0f;
        float motion=fresh?VisionService.motionScore:0f;
        String screen=readScreen();
        String low=screen==null?"":screen.toLowerCase(Locale.US);
        boolean noText=low.contains("no readable")||low.contains("no screen text")||low.trim().length()<4;
        // Boss-promotion streak (see cupClassify): canvas + threat/motion,
        // not dark menu, not cream card, not just-entered difficulty window.
        if(fresh && noText && VisionService.cupDarkMenu<0.58f && VisionService.cupCard<0.42f
                && now>cupAwaitDifficultyUntil
                && (score>0.14f||(motion>0.02f&&VisionService.cupBlue<0.40f)))
            cupUnknownBossStreak++; else if(score<=0.03f&&motion<=0.008f) cupUnknownBossStreak=0;
        String state=cupBossOnly?"boss":cupClassify(noText?"":low,score,motion);
        if(!state.equals("boss")) cupShooting=false;
        // Fingerprint change = screen actually changed; reset nav step so
        // exploration restarts instead of repeating the same input.
        String fp=state+"|"+(noText?"canvas":String.valueOf(low.hashCode()))
            +"|"+Math.round(motion*20)+"|"+Math.round(score*10);
        if(!fp.equals(cupLastFingerprint)){ cupLastFingerprint=fp; }
        cupSetState(state);
        if(visionStatusView!=null && !Voice.isSpeaking()){
            visionStatusView.setVisibility(android.view.View.VISIBLE);
            visionStatusView.setText("☕ CUPHEAD · "+cupState.toUpperCase(Locale.US)
                +" · SHOOTING "+(cupShooting?(cupShootOk?"YES":"YES? gesture refused"):"NO")
                +" · threat "+String.format(Locale.US,"%.2f",score));
        }
        long delay=650;
        switch(state){
            case "boss": cupBossTick(); delay=900; break;
            case "level_intro":
                // Ready... WALLOP intro: wait, do not mash buttons.
                if(now-cupStateSince>3500) cupSetState("boss");
                delay=800; break;
            case "title":
                if(!cupTapLabel(new String[]{"Press any key","Tap to Start","Start","Continue"},"title"))
                    cupConfirm("title press-any");
                delay=1400; break;
            case "menu": case "file": {
                // Screenshot menu: START top item centre. Tap START itself,
                // then ENTER (85/82). NEVER OPTIONS/DLC/EXIT, NEVER trash.
                if(cupNavStep%2==0){
                    float[] st=ctlPx("cup_start",0.522f,0.348f);
                    if(now-cupLastNavAt>=1500){ tapXY(st[0],st[1],"cuphead tap START menu item"); cupLastNavAt=now; }
                } else cupConfirm("menu START selected");
                cupNavStep++; delay=1700; break; }
            case "difficulty": {
                // Select NORMAL, never Simple: tap Normal label if exposed;
                // otherwise confirm WITHOUT joystick movement (default
                // highlight is Normal; moving up selected Simple in v12.4).
                if(!cupTapLabel(new String[]{"Normal"},"difficulty NORMAL not Simple"))
                    cupConfirm("difficulty default NORMAL (no joystick move)");
                cupAwaitDifficultyUntil=now+4000; cupEnteredLevel=true;
                delay=1600; break; }
            case "dialogue":
                cupConfirm("dialogue advance (spaced)");
                delay=1500; break;
            case "shop": {
                // Safe shop: never buy/equip-spend. Back out / walk out.
                if(!cupTapLabel(new String[]{"Exit","Leave","Back","Close"},"shop exit")){
                    float[] c=ctlPx("cup_back",0.75f,0.83f);
                    if(now-cupLastNavAt>=1800){ tapXY(c[0],c[1],"cuphead BACK leave shop"); cupLastNavAt=now; }
                    else if(cupNavStep%3==2) cupMove("left",700);
                    cupNavStep++;
                }
                delay=1500; break; }
            case "death":
                if(now-cupStateSince>1800
                        && !cupTapLabel(new String[]{"Retry","Try Again","Restart","Continue"},"death retry"))
                    cupConfirm("death retry");
                delay=1600; break;
            case "pause":
                if(!cupTapLabel(new String[]{"Resume","Continue","Back"},"pause resume")){
                    float[] pz=ctlPx("cup_pause",0.875f,0.10f);
                    if(now-cupLastNavAt>=2200){ tapXY(pz[0],pz[1],"cuphead pause resume"); cupLastNavAt=now; }
                }
                delay=1600; break;
            case "victory":
                if(now-cupStateSince>2500) cupConfirm("victory contract continue");
                delay=1800; break;
            case "map": {
                // Walk the overworld: hold a direction, release, try enter.
                // Direction rotates so we explore nodes instead of one spot.
                String[] dirs={"right","upright","up","right","downright","left","upleft","down","right","up"};
                if(cupNavStep%3==2){ if(cupConfirm("map ENTER level node")) cupAwaitDifficultyUntil=now+7000; }
                else cupMove(dirs[(cupNavStep/3)%dirs.length],1150);
                cupNavStep++; delay=1400; break; }
            default: { // unknown canvas screen: explore, never spam one button
                if(score>0.22f && cupEnteredLevel){ cupSetState("boss"); cupBossTick(); delay=900; break; }
                // Cycle: observe -> confirm once -> walk right -> confirm ->
                // walk up -> confirm -> walk left/down -> cancel. Each input
                // is spaced and different; screen change resets via state.
                if(now<=cupAwaitDifficultyUntil){
                    // Just entered a level node: difficulty card may be up.
                    // Confirm once with NO joystick move = Normal default,
                    // never Simple. Then boss promotion takes over.
                    cupConfirm("difficulty window NORMAL default (no joystick)");
                    cupNavStep++; delay=1500; break;
                }
                int phase=cupNavStep%8;
                if(phase==0){ /* observe one tick */ }
                else if(phase==1||phase==3||phase==5) cupConfirm("unknown explore phase "+phase);
                else if(phase==2) cupMove("right",1100);
                else if(phase==4) cupMove("up",1100);
                else if(phase==6) cupMove(cupNavStep%16<8?"left":"down",1100);
                else { cupConfirmStreak=0; }
                cupNavStep++;
                // Long unknown + no threat: we are probably on map/menu.
                if(now-cupStateSince>45000 && score<0.10f){
                    Voice.toast(this,"☕ Cuphead: screen not recognised for 45s. Screenshot it for me, or calibrate Cuphead markers. Still exploring slowly, no Z spam.",true);
                    cupStateSince=now;
                }
                delay=1350; break; }
        }
        handler.postDelayed(this::cupTick,delay);
    }
    // Boss (plane + ground, same screenshot cluster): joystick-drag move,
    // hold shoot hand (75/87), dodge dash wave (86/87), EX (77/68) when
    // threat is high, lock (66/89) tap to aim, switch/bomb rarely.
    // Plane: vertical dodge matters — joystick up/down away from threat.
    private void cupBossTick(){
        cupBossTicks++;
        float[] shoot=ctlPx("cup_shoot",0.75f,0.87f), dash=ctlPx("cup_dash",0.86f,0.87f);
        float[] ex=ctlPx("cup_ex",0.77f,0.68f);
        boolean fresh=VisionService.fresh();
        float threat=fresh?VisionService.cupThreat:0f;
        float score=fresh?VisionService.cupThreatScore:0f;
        float pink=fresh?VisionService.cupPinkScore:0f;
        float pinkX=fresh?VisionService.cupPinkX:-1f, pinkY=fresh?VisionService.cupPinkY:-1f;
        long now=System.currentTimeMillis();
        // Avoid attacks: move away from threat mass, change vertical lane
        // (plane) / reposition (ground), dash when threat is close/high.
        String dir;
        if(threat>0.16f) dir=(cupBossTicks%4<2)?"left":"downleft";
        else if(threat<-0.16f) dir=(cupBossTicks%4<2)?"right":"upright";
        else dir=(cupBossTicks%6<3)?"up":"down";
        // v12.5 sustained shoot: ONE 950ms segment, shoot held the WHOLE
        // segment (was 460ms bursts), max 3 strokes (joystick + shoot +
        // ONE action). No lock/aim tap (stationary aim = not shooting),
        // no bomb/switch taps stealing the gesture.
        final int SEG=950;
        java.util.ArrayList<float[]> strokes=new java.util.ArrayList<>();
        strokes.add(cupJoyStroke(dir,0,SEG));
        strokes.add(new float[]{shoot[0],shoot[1],shoot[0],shoot[1]+3,0,SEG}); // HOLD SHOOT
        boolean pinkNear=pink>0.16f && pinkX>0.28f && pinkX<0.72f && pinkY>0.30f && pinkY<0.82f;
        String action="none";
        if(pinkNear){ action="parry-dash";
            strokes.add(new float[]{dash[0],dash[1],dash[0],dash[1]+3,300,140});
        } else if(score>0.34f){ action="dodge-dash";
            strokes.add(new float[]{dash[0],dash[1],dash[0],dash[1]+3,180,140});
        } else if(score>0.26f && now-cupLastExAt>7000){ action="EX"; cupLastExAt=now;
            strokes.add(new float[]{ex[0],ex[1],ex[0],ex[1]+3,250,140});
        } else if(cupBossTicks%3==0){ action="jump-dash";
            strokes.add(new float[]{dash[0],dash[1],dash[0],dash[1]+3,420,130});
        }
        cupShooting=true;
        cupShootOk=gesture(strokes.toArray(new float[0][]),
            "cuphead BOSS v12.5 SHOOT-HOLD "+SEG+"ms joy="+dir+" action="+action
            +" threat="+threat+" score="+score+" pink="+pink);
        if(!cupShootOk) log("Cuphead shoot gesture REFUSED by Android (accessibility busy?)");
    }
    // v12.5 calibration: hold ONLY the shoot hand button 3s. Caleb: switch
    // to Cuphead boss, watch for bullets. No bullets = shoot marker misses
    // the hand button; screenshot markers and calibrate cup_shoot.
    public void testCupheadShoot(){
        arm(); applyCupheadBetaPreset(); showCupheadMarkers();
        float[] shoot=ctlPx("cup_shoot",0.75f,0.87f);
        Voice.toast(this,"☕ TEST SHOOT hold 3s in 1.2s: switch to Cuphead boss NOW, watch bullets from plane/Cuphead. No bullets = screenshot markers.",true);
        Voice.speak(this,"Test shoot hold. Switch to Cuphead and watch for bullets.");
        handler.postDelayed(()->{
            boolean ok=gesture(new float[][]{{shoot[0],shoot[1],shoot[0],shoot[1]+3,0,3000}},
                "cuphead TEST SHOOT hold 3s @75/87");
            log("Cuphead TEST shoot hold dispatched="+ok);
        },1200);
    }
    // Cuphead control markers 8s: screenshot this over the beta port so
    // button guesses can be corrected. Labels: directions, CONFIRM(Z),
    // SHOOT, JUMP, DASH, AIM, PARRY, CANCEL, PAUSE.
    public void showCupheadMarkers(){
        try{
            if(wm==null) wm=(WindowManager)getSystemService(WINDOW_SERVICE);
            applyCupheadBetaPreset();
            String[][] defs={{"cup_joy","JOY","0.24","0.795"},{"cup_start","START","0.522","0.348"},
                {"cup_cards","CARDS","0.16","0.57"},{"cup_pause","PAUSE","0.875","0.10"},
                {"cup_switch","SWITCH","0.87","0.42"},{"cup_bomb","BOMB","0.86","0.61"},
                {"cup_ex","EX","0.77","0.68"},{"cup_back","BACK","0.75","0.83"},
                {"cup_enter","ENTER","0.85","0.82"},{"cup_lock","LOCK","0.66","0.89"},
                {"cup_shoot","SHOOT","0.75","0.87"},{"cup_dash","DASH","0.86","0.87"}};
            java.util.ArrayList<View> dots=new java.util.ArrayList<>();
            for(String[] d:defs){
                float[] pt=ctlPx(d[0],Float.parseFloat(d[2]),Float.parseFloat(d[3]));
                Button dot=new Button(this); dot.setText(d[1]); dot.setTextSize(10);
                dot.setTextColor(Color.WHITE); dot.setTypeface(null,android.graphics.Typeface.BOLD);
                dot.setPadding(0,0,0,0);
                dot.setBackground(round(Color.argb(215,180,70,40),dp(26)));
                WindowManager.LayoutParams lp=new WindowManager.LayoutParams(dp(72),dp(48),
                    Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,PixelFormat.TRANSLUCENT);
                lp.gravity=Gravity.TOP|Gravity.START;
                lp.x=(int)pt[0]-dp(36); lp.y=(int)pt[1]-dp(24);
                wm.addView(dot,lp); dots.add(dot);
            }
            Toast.makeText(this,"☕ Cuphead beta markers 8s: JOY/START/CARDS/PAUSE/SWITCH/BOMB/EX/BACK/ENTER/LOCK/SHOOT/DASH on Caleb screenshot spots. Screenshot to verify.",Toast.LENGTH_LONG).show();
            handler.postDelayed(()->{ for(View v:dots) try{wm.removeView(v);}catch(Exception ignored){} },8000);
        }catch(Exception e){ log("Cuphead markers failed: "+e.getMessage()); }
    }
    private void minecraftHelper() {
        arm(); int w=screenW(), h=screenH();
        Voice.toast(this, "Minecraft helper: move taps + look. Long-press A = STOP.", false);
        for (int i=0;i<6;i++) { final int k=i;
            delayed(2000L*i, () -> tapXY(w*0.18f, h*(k%2==0?0.72f:0.82f), "mc move")); }
        delayed(1500, () -> swipe(w*0.65f,h*0.5f,w*0.85f,h*0.5f,500,"mc look"));
    }
    private void robloxHelper() {
        arm(); int w=screenW(), h=screenH();
        Voice.toast(this, "Roblox helper: joystick + jump. Long-press A = STOP.", false);
        swipe(w*0.18f,h*0.78f,w*0.18f,h*0.62f,3000,"roblox joystick forward");
        for (int i=0;i<5;i++) delayed(900L*i+3200, () -> tapXY(w*0.88f,h*0.78f,"roblox jump"));
    }
    // Driving from the bubble, same FlexicX preset/calibration prefs as MainActivity.
    private float[] ctlPx(String name, float dx, float dy) {
        SharedPreferences sp = getSharedPreferences("glitchai", MODE_PRIVATE);
        return new float[]{ sp.getFloat("ctl_"+name+"_x", dx)*screenW(),
                            sp.getFloat("ctl_"+name+"_y", dy)*screenH() };
    }
    public void startDriving(int mode) {
        // v2.6: Cruise/AI use vision by default. Screen-share consent must be
        // given in the app (Android rule), so if vision is off we open
        // Aero AI to ask, then driving starts after consent.
        boolean wantVision = mode == MODE_CRUISE || mode == MODE_AI;
        if (wantVision && visionAlwaysOn()) startVisionFallbackLoop();
        if (wantVision && !VisionService.fresh()
                && getSharedPreferences("glitchai",MODE_PRIVATE).getBoolean("vision_drive_default", true)) {
            Toast.makeText(this, "Vision needed: allow screen share in Aero AI, then switch to FlexicX.", Toast.LENGTH_LONG).show();
            openGlitchAIForVision(mode);
            return;
        }
        startDrivingInternal(mode);
    }
    public void startDrivingNoVision(int mode) { startDrivingInternal(mode); }
    public void startAiDrive() {
        // AI-only driving: offline model planner + local vision reflexes.
        // No timed-pattern fallback. If the model is not downloaded, say so
        // plainly and do not pretend the timer pattern is AI.
        OfflineAi.Model m = OfflineAi.selected(this);
        if (!OfflineAi.installed(this, m)) {
            Toast.makeText(this, "AI unavailable: offline model not downloaded. Open Aero AI > Offline AI > Download. Not using timed pattern.", Toast.LENGTH_LONG).show();
            log("AI DRIVE unavailable: model not downloaded (" + m.id + ")");
            openGlitchAI();
            return;
        }
        startDriving(MODE_AI);
    }
    private void openGlitchAIForVision(int mode) {
        try {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            i.putExtra("vision_drive_mode", mode);
            startActivity(i);
        } catch (Exception e) { log("Open app for vision failed: " + e.getMessage()); }
    }
    public void startDrivingInternal(int mode) {
        arm(); phoneExploring=false; autonomous=false; pianoPlaying=false; cupPlaying=false; driving = true; driveMode = mode; driveTick = 0; segment = 0; lastStrokes = null;
        driveSteer = 0f; steerSmooth = 0f; prevSteerCmd = 0f; visionStaleSince = 0; brakeUntil = 0; reverseUntil = 0;
        stuckMs = 0; recoveryRetries = 0; recovering = false; blockedStreak = 0;
        driveStartedAt = System.currentTimeMillis(); lastAiPlanAt = 0; aiSteerBias = 0f; aiPlanText = "";
        driveThrottle = mode==MODE_CRASH ? 1f : mode==MODE_FAST ? 0.9f : 0.62f;
        String name = mode==MODE_AI ? "🤖 AI DRIVE" : mode==MODE_CRASH ? "Crash-test" : mode==MODE_FAST ? "Fast" : "Cruise";
        Voice.toast(this, name + " in 2s. " + (mode==MODE_AI
            ? "Offline AI + vision driving. Big STOP in A menu, long-press A = STOP."
            : "Vision " + (VisionService.fresh()?"ON":"OFF") + ". Long-press A = STOP."), true);
        Voice.speak(this, name+" starting. I am driving and watching for barriers."); log("v5 drive start " + name + " vision=" + VisionService.fresh() + " " + VisionService.statusText());
        showVisionStatus();
        handler.postDelayed(this::driveSegment, 2000);
    }
    public void stopDriving() {
        driving = false; recovering = false; lastStrokes = null;
        hideVisionStatus(); log("Drive stopped");
    }
    public boolean isDriving() { return driving; }
    public void setSteer(float v) { driveSteer = Math.max(-1f, Math.min(1f, v)); log("Steer set " + driveSteer); }
    public void setThrottle(float v) { driveThrottle = Math.max(0f, Math.min(1f, v)); log("Throttle set " + driveThrottle); }
    public void brakeTap() { brakeUntil = System.currentTimeMillis() + 700; log("Brake (explicit)"); }
    public void reverseHold() { reverseUntil = System.currentTimeMillis() + 1600; log("Reverse (explicit command only)"); }
    public void adjustTrim(float delta) {
        SharedPreferences sp = getSharedPreferences("glitchai", MODE_PRIVATE);
        float trim = Math.max(-0.4f, Math.min(0.4f, sp.getFloat("steer_trim", 0f) + delta));
        sp.edit().putFloat("steer_trim", trim).apply();
        Toast.makeText(this, String.format(Locale.US, "Steering centre trim %+.2f (%s). Test STRAIGHT again.",
            trim, trim < 0 ? "pulls left" : trim > 0 ? "pulls right" : "centred"), Toast.LENGTH_LONG).show();
        log("Steer trim " + trim);
    }
    public void toggleInvertSteer() {
        SharedPreferences sp = getSharedPreferences("glitchai", MODE_PRIVATE);
        boolean next = !sp.getBoolean("steer_invert", false);
        sp.edit().putBoolean("steer_invert", next).apply();
        Toast.makeText(this, "Steering invert " + (next?"ON":"OFF") + ". Only use if LEFT test turns right.", Toast.LENGTH_LONG).show();
    }
    public float steerStrength() {
        return Math.max(0.6f, Math.min(1.8f,
            getSharedPreferences("glitchai",MODE_PRIVATE).getFloat("steer_strength", 1.3f)));
    }
    public void adjustSteerStrength(float delta) {
        float v = Math.max(0.6f, Math.min(1.8f, steerStrength() + delta));
        getSharedPreferences("glitchai",MODE_PRIVATE).edit().putFloat("steer_strength", v).apply();
        Toast.makeText(this, String.format(Locale.US,
            "Steering strength %.1fx. TEST LEFT/RIGHT: wheel must visibly turn and HOLD.", v), Toast.LENGTH_LONG).show();
        log("Steer strength " + v);
    }
    // v11.4 wheel path: sweep fast to target angle, then spend most of the
    // stroke HOLDING near that angle (small rim oscillation gives the path
    // length, so Android timing keeps the finger there). v11.3 swept slowly
    // for the whole stroke and released the instant it reached the angle,
    // so the wheel snapped back and the car went straight.
    private Path wheelSteerPath(float[] wheel, float steer) {
        float strength = steerStrength();
        float r = screenH() * 0.19f;
        double target = Math.max(-1.85, Math.min(1.85, steer * strength * 1.45)); // radians, ~83deg at 1.0/1.0x
        Path p = new Path();
        p.moveTo(wheel[0], wheel[1] - r);
        int steps = 8;
        for (int i=1;i<=steps;i++) {
            double ang = -Math.PI/2 + target * i/steps;
            p.lineTo(wheel[0] + (float)(Math.cos(ang)*r), wheel[1] + (float)(Math.sin(ang)*r));
        }
        // Hold phase: oscillate +-0.05 rad at target; path length here is
        // several times the sweep, so most stroke time holds the turn.
        for (int i=0;i<26;i++) {
            double ang = -Math.PI/2 + target + (i%2==0 ? 0.055 : -0.055);
            p.lineTo(wheel[0] + (float)(Math.cos(ang)*r), wheel[1] + (float)(Math.sin(ang)*r));
        }
        return p;
    }
    // One-direction test: gas + steer for 2.5s. LEFT must turn left, etc.
    public void steerTest(int dir) {
        arm();
        float[] gas=ctlPx("gas",0.94f,0.76f), sl=ctlPx("steerL",0.06f,0.76f), sr=ctlPx("steerR",0.20f,0.76f);
        float[] wheel=ctlPx("wheel",0.13f,0.76f);
        boolean wheelMode = getSharedPreferences("glitchai",MODE_PRIVATE).getBoolean("steer_wheel",true);
        String name = dir<0?"LEFT":dir>0?"RIGHT":"STRAIGHT";
        Toast.makeText(this, "TEST " + name + " + gas in 2s. Switch to FlexicX NOW.", Toast.LENGTH_LONG).show();
        log("Steer test " + name + " wheelMode=" + wheelMode);
        handler.postDelayed(() -> {
            try {
                GestureDescription.Builder b = new GestureDescription.Builder();
                Path pg = new Path(); pg.moveTo(gas[0],gas[1]); pg.lineTo(gas[0],gas[1]+3);
                b.addStroke(new GestureDescription.StrokeDescription(pg,0,2500));
                if (dir != 0) {
                    Path ps = new Path();
                    if (wheelMode) {
                        ps = wheelSteerPath(wheel, dir * 0.9f);
                    } else {
                        float[] btn = dir<0?sl:sr; ps.moveTo(btn[0],btn[1]); ps.lineTo(btn[0],btn[1]+3);
                    }
                    b.addStroke(new GestureDescription.StrokeDescription(ps,0,2500));
                }
                boolean ok = dispatchGesture(b.build(), null, handler);
                log("Steer test " + name + " dispatch ok=" + ok);
            } catch (Exception e) { log("Steer test failed: " + e.getMessage()); }
        }, 2000);
    }

    private void showVisionStatus() {
        try {
            if (wm == null) wm = (WindowManager) getSystemService(WINDOW_SERVICE);
            if (visionStatusView != null) return;
            visionStatusView = new TextView(this);
            visionStatusView.setText("🤖 AI DRIVING");
            visionStatusView.setTextColor(Color.WHITE); visionStatusView.setTextSize(13);
            visionStatusView.setTypeface(null, android.graphics.Typeface.BOLD);
            visionStatusView.setPadding(dp(12),dp(7),dp(12),dp(7));
            visionStatusView.setBackground(round(Color.argb(185,25,28,30), dp(16)));
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL; lp.y = dp(58);
            wm.addView(visionStatusView, lp);
        } catch (Exception e) { visionStatusView = null; log("Vision status overlay failed: " + e.getMessage()); }
    }
    private void hideVisionStatus() {
        try { if (wm != null && visionStatusView != null) wm.removeView(visionStatusView); } catch (Exception ignored) {}
        visionStatusView = null;
    }
    private void updateVisionStatus(float steer, String extra) {
        if (visionStatusView == null) return;
        String modeName = driveMode==MODE_AI ? "🤖 AI DRIVING" : "🏎 Driving";
        String steerTxt = steer < -0.08f ? "◀◀ LEFT" : steer > 0.08f ? "RIGHT ▶▶" : "▲ straight";
        if (!Voice.showText(this)) {
            // v11.7: no talking text blocking the screen. Hide the pill
            // entirely while Aero AI speaks; otherwise one short line.
            if (Voice.isSpeaking()) { visionStatusView.setVisibility(android.view.View.GONE); return; }
            visionStatusView.setVisibility(android.view.View.VISIBLE);
            visionStatusView.setText(modeName + " · " + steerTxt);
            return;
        }
        visionStatusView.setVisibility(android.view.View.VISIBLE);
        int deg = Math.round(steer * steerStrength() * 83f);
        visionStatusView.setText(modeName + " · " + VisionService.statusText()
            + " · steer " + steerTxt + " " + deg + "°" + String.format(Locale.US," (%+.2f x%.1f)", steer, steerStrength())
            + (extra == null || extra.isEmpty() ? "" : " · " + extra)
            + (driveMode==MODE_AI && !aiPlanText.isEmpty() ? " · AI: " + aiPlanText : ""));
    }

    // Offline AI planner: text model sets high-level bias/throttle every ~25s
    // from vision numbers. It cannot see pixels; local vision reflexes below
    // do the seeing/avoiding every segment. Honest split, labelled in status.
    private void maybeAiPlan() {
        if (driveMode != MODE_AI || aiPlanning) return;
        long now = System.currentTimeMillis();
        if (now - lastAiPlanAt < 9000) return;
        lastAiPlanAt = now; aiPlanning = true;
        boolean barrierAware=getSharedPreferences("glitchai",MODE_PRIVATE).getBoolean("barrier_aware",true);
        final String prompt = "FlexicX driving, you are the planner, vision numbers are your eyes. "
            + "roadOffset=" + VisionService.roadOffset + " (negative=road left, positive=road right)"
            + " barrierLeft=" + VisionService.obstacleLeft + " barrierCenter=" + VisionService.obstacleCenter
            + " barrierRight=" + VisionService.obstacleRight + " (0=clear, 1=blocked)"
            + " motion=" + VisionService.motionScore + " throttle=" + driveThrottle
            + " barrierAware=" + barrierAware + " careful=" + curveCareful + " explore=" + exploreMode
            + ". Rules: barrierCenter high + motion low = brake or repair; steer toward lowest barrier; curve/careful near barriers; explore only when clear. "
            + "Reply ONE action word only: cruise, careful, curve, explore, brake, repair, left, right, straight, or stop.";
        new Thread(() -> {
            String r;
            try { r = OfflineAi.generate(this, prompt); }
            catch (Throwable t) { r = "AI unavailable: " + t.getMessage(); }
            final String reply = r == null ? "" : r.trim();
            handler.post(() -> {
                aiPlanning = false;
                if (!driving || driveMode != MODE_AI) return;
                String low = reply.toLowerCase(Locale.US).replaceAll("^\\[.*?\\]\\s*",""); String firstWord=low.split("[^a-z]+")[0]; low=firstWord; // v12.3 first-word parse, explanations cannot hijack steering
                aiPlanText = reply.length() > 42 ? reply.substring(0,42) : reply;
                if (low.contains("stop")) { stopDriving(); Voice.toast(this, "AI said stop.", true); }
                else if (low.contains("brake")) brakeTap();
                else if (low.contains("left")) { aiSteerBias = -0.55f; aiBiasUntil = System.currentTimeMillis()+12000; }
                else if (low.contains("right")) { aiSteerBias = 0.55f; aiBiasUntil = System.currentTimeMillis()+12000; }
                else if (low.contains("straight")) aiSteerBias = 0f;
                else if (low.contains("repair")) repairNow();
                else if (low.contains("explore")) { exploreMode=true; curveCareful=true; }
                else if (low.contains("curve") || low.contains("careful")) { curveCareful=true;
                    getSharedPreferences("glitchai",MODE_PRIVATE).edit()
                        .putBoolean("barrier_aware",true).putBoolean("careful_mode",true).apply();
                    driveThrottle = Math.min(driveThrottle, 0.5f);
                }
                log("AI plan: " + reply + " bias=" + aiSteerBias);
            });
        }).start();
    }

    // v2.6 drive segment. Right-turn-bias fixes vs v2.5:
    // 1) Vision no longer samples HUD/pedal zones (see VisionService).
    // 2) Inactive steering sends NO stroke (v2.5 tapped wheel centre every
    //    segment, which can turn a wheel layout right repeatedly).
    // 3) Deadband + smoothing + centre trim; barrier side-force only when
    //    a side is truly blocked, not from a constant HUD score.
    // 4) Fresh strokes per segment so steer point changes are valid paths.
    private void driveSegment() {
        if (!driving || stopped || recovering) { if (!recovering) { driving=false; hideVisionStatus(); } return; }
        SharedPreferences prefs = getSharedPreferences("glitchai", MODE_PRIVATE);
        boolean barrierAware = prefs.getBoolean("barrier_aware", true);
        boolean careful = prefs.getBoolean("careful_mode", false);
        boolean wheelMode = prefs.getBoolean("steer_wheel", true); // v11.4 Caleb uses wheel; buttons inside wheel graphic did nothing
        float trim = prefs.getFloat("steer_trim", 0f);
        boolean invert = prefs.getBoolean("steer_invert", false);
        long now = System.currentTimeMillis();
        maybeAiPlan();

        float steer;
        String source;
        if (Math.abs(driveSteer) >= 0.05f) { steer = driveSteer; source = "you/model"; }
        else if (VisionService.fresh()) {
            // v11.4: steer toward the FREEST zone (trees/houses/barriers
            // block zones), not only road centroid. Snow makes centroid
            // read centre = straight forever.
            float ol0 = VisionService.obstacleLeft, oc0 = VisionService.obstacleCenter, or0 = VisionService.obstacleRight;
            float freeSteer = (ol0 - or0) * 0.9f; // left blocked -> steer right
            float roadSteer = VisionService.roadConfidence > 0.15f ? VisionService.roadOffset * 0.8f : 0f;
            float raw = Math.abs(freeSteer) > Math.abs(roadSteer) ? freeSteer : roadSteer;
            steer = Math.abs(raw) < 0.07f ? 0f
                    : Math.signum(raw) * Math.min(0.95f, 0.25f + Math.abs(raw) * 0.85f);
            source = "vision-freezone";
        } else { steer = 0f; source = "no-vision"; }
        if (driveMode == MODE_AI && now < aiBiasUntil) steer += aiSteerBias;

        boolean barrierBrake = false;
        if (barrierAware && VisionService.fresh()) {
            float oc = VisionService.obstacleCenter, ol = VisionService.obstacleLeft, orr = VisionService.obstacleRight;
            // v11.4 thresholds lowered: old centre>0.50/side>0.78 almost
            // never fired, so no avoidance steering at all.
            if (oc > 0.30f) {
                float away = ol <= orr ? -1f : 1f;
                steer = away * (oc > 0.55f ? 1f : careful ? 0.9f : 0.8f);
                source = "AVOID-centre";
                if (oc > 0.55f) barrierBrake = true;
            } else if (ol > 0.42f && ol > orr + 0.12f) { steer = Math.max(steer, 0.7f); source="AVOID-left-tree/house"; }
            else if (orr > 0.42f && orr > ol + 0.12f) { steer = Math.min(steer, -0.7f); source="AVOID-right-tree/house"; }
        }
        // v5 curve + explore: brake/slow for bends, wander turns in city.
        boolean curve = VisionService.fresh() && Math.abs(VisionService.roadOffset) > 0.38f;
        if (curveCareful && curve) {
            driveThrottle = Math.min(driveThrottle, 0.48f);
            if (Math.abs(VisionService.roadOffset) > 0.62f) barrierBrake = true;
            source += "+curve-careful";
        }
        if (exploreMode && VisionService.fresh()) {
            long nowExplore = System.currentTimeMillis();
            if (nowExplore > exploreTurnUntil && segment % 22 == 0
                    && VisionService.obstacleCenter < 0.35f) {
                exploreBias = (segment % 44 == 0) ? -0.45f : 0.45f;
                exploreTurnUntil = nowExplore + 2200;
                source += "+explore-turn";
            }
            if (nowExplore < exploreTurnUntil) steer += exploreBias;
        }
        steer = Math.max(-1f, Math.min(1f, steer + trim));
        if (invert) steer = -steer;
        if (Math.abs(steer) < 0.07f) steer = 0f; // v11.4 smaller deadband

        // Counter-steer: obstacle cleared / direction flip -> brief opposite
        // steer so car straightens instead of fishtailing into other side.
        if (prevSteerCmd != 0f && steer == 0f && Math.abs(prevSteerCmd) > 0.45f) {
            steer = -Math.signum(prevSteerCmd) * 0.35f; source += "+counter-steer";
        }
        // No vision = do not drive straight blind. Brake and say so.
        if (!VisionService.fresh() && driveMode == MODE_AI) {
            if (visionStaleSince == 0) visionStaleSince = now;
            if (now - visionStaleSince > 3000) {
                updateVisionStatus(0, "NO VISION - braking, allow screen share");
                brakeUntil = now + 700; source = "no-vision-brake";
            }
        } else visionStaleSince = 0;
        // Crash / stuck detection from frame motion while driving.
        if (VisionService.fresh() && now - driveStartedAt > 6000 && now >= reverseUntil) {
            boolean still = VisionService.motionScore < 0.012f;
            boolean blocked = VisionService.obstacleCenter > 0.35f || VisionService.blockedAhead;
            if (still && blocked) stuckMs += 800; else stuckMs = Math.max(0, stuckMs - 800);
            if (VisionService.obstacleCenter > 0.78f && still) blockedStreak++; else blockedStreak = 0;
            if (VisionService.motionScore > 0.035f && stuckMs == 0) recoveryRetries = 0;
            if (stuckMs >= 3600 || blockedStreak >= 3) {
                log("Stuck/crash detected stuckMs=" + stuckMs + " motion=" + VisionService.motionScore
                    + " center=" + VisionService.obstacleCenter + " retries=" + recoveryRetries);
                autoRecover(steer);
                return;
            }
        }

        float[] gas=ctlPx("gas",0.94f,0.76f), brake=ctlPx("brake",0.85f,0.82f);
        float[] reverse=ctlPx("reverse",0.85f,0.82f);
        float[] sl=ctlPx("steerL",0.06f,0.76f), sr=ctlPx("steerR",0.20f,0.76f);
        float[] wheel=ctlPx("wheel",0.13f,0.76f), hb=ctlPx("handbrake",0.88f,0.60f);
        final int SEG = 650;
        float[] pedal; String pedalName;
        if (now < reverseUntil) { pedal = reverse; pedalName = "REVERSE"; }
        else if (now < brakeUntil || barrierBrake) { pedal = brake; pedalName = barrierBrake ? "brake-barrier" : "brake"; }
        else { pedal = gas; pedalName = "GAS-forward"; }
        float effThrottle = careful ? Math.min(driveThrottle, 0.45f) : driveThrottle;
        int pedalDur = pedalName.equals("GAS-forward")
            ? (int) Math.max(320, SEG * Math.max(0.35f, effThrottle)) : SEG;
        // Rate-limit steering changes for smooth curves (no snap full-lock).
        float maxDelta = curveCareful ? 0.45f : 0.65f; // v11.4 was 0.28/0.42: too slow to avoid
        steer = Math.max(prevSteerCmd - maxDelta, Math.min(prevSteerCmd + maxDelta, steer));
        boolean steerActive = steer != 0f;
        int steerDur = steerActive ? SEG : 0; // hold turn whole segment with gas
        try {
            GestureDescription.Builder b = new GestureDescription.Builder();
            Path p1 = new Path(); p1.moveTo(pedal[0], pedal[1]); p1.lineTo(pedal[0], pedal[1] + 3);
            b.addStroke(new GestureDescription.StrokeDescription(p1, 0, pedalDur));
            if (steerActive) {
                Path p2 = new Path();
                if (wheelMode) {
                    p2 = wheelSteerPath(wheel, steer);
                } else {
                    float[] btn = steer < 0 ? sl : sr;
                    p2.moveTo(btn[0], btn[1]); p2.lineTo(btn[0], btn[1] + 3);
                }
                b.addStroke(new GestureDescription.StrokeDescription(p2, 0, steerDur));
            }
            if (driveMode == MODE_CRASH && segment % 8 == 7) {
                Path ph = new Path(); ph.moveTo(hb[0], hb[1]); ph.lineTo(hb[0], hb[1] + 3);
                b.addStroke(new GestureDescription.StrokeDescription(ph, 150, 300));
            }
            final float fSteer = steer; final String fSource = source;
            boolean ok = dispatchGesture(b.build(), new GestureResultCallback() {
                @Override public void onCompleted(GestureDescription g) {
                    if (driving && !stopped && !recovering) handler.post(AgentService.this::driveSegment);
                }
                @Override public void onCancelled(GestureDescription g) {
                    log("Drive segment cancelled (game may block gestures?) retrying");
                    if (driving && !stopped && !recovering) handler.postDelayed(AgentService.this::driveSegment, 300);
                }
            }, handler);
            updateVisionStatus(steer, source + (stuckMs>0 ? " · stuck? "+(stuckMs/1000)+"s" : ""));
            if (segment % 4 == 0) log("Drive seg=" + segment + " pedal=" + pedalName
                + " steer=" + String.format(Locale.US,"%+.2f",steer) + " src=" + fSource
                + " trim=" + trim + " " + VisionService.statusText() + " ok=" + ok);
            prevSteerCmd = steer; segment++; driveTick++;
            if (!ok) handler.postDelayed(this::driveSegment, 400);
        } catch (Exception e) {
            log("Drive segment failed: " + e.getMessage());
            handler.postDelayed(this::driveSegment, 600);
        }
    }
    // Auto crash/stuck recovery: brake -> reverse+steer away -> repair tap ->
    // reset tap -> resume. Max 3 tries, then stop and ask Caleb.
    private void autoRecover(float lastSteer) {
        if (recoveryRetries >= 3) {
            stopDriving();
            Toast.makeText(this, "Still stuck after 3 recoveries. Stopped — repair/reset the car, then AI DRIVE again.", Toast.LENGTH_LONG).show();
            log("Recovery gave up after 3 tries");
            return;
        }
        recoveryRetries++; recovering = true; stuckMs = 0; blockedStreak = 0;
        float away = VisionService.obstacleLeft <= VisionService.obstacleRight ? 1f : -1f;
        if (lastSteer != 0) away = -Math.signum(lastSteer);
        final float fAway = away;
        Voice.toast(this, "Crash/stuck: reversing + car menu + wrench repair (try " + recoveryRetries + "/3)...", true);
        updateVisionStatus(0, "RECOVERY try " + recoveryRetries + "/3");
        log("Auto recovery try " + recoveryRetries + " reverse steer " + fAway);
        float[] brake=ctlPx("brake",0.85f,0.82f), reverse=ctlPx("reverse",0.85f,0.82f);
        float[] sl=ctlPx("steerL",0.06f,0.76f), sr=ctlPx("steerR",0.20f,0.76f);
        float[] repair=ctlPx("repair",0.82f,0.24f), caricon=ctlPx("caricon",0.76f,0.24f);
        gesture(new float[][]{{brake[0],brake[1],brake[0],brake[1]+3,0,700}}, "recovery brake");
        handler.postDelayed(() -> {
            boolean wheelMode = getSharedPreferences("glitchai",MODE_PRIVATE).getBoolean("steer_wheel",true);
            float[] wheel=ctlPx("wheel",0.13f,0.76f);
            float[] btn = fAway < 0 ? sl : sr;
            float sx = wheelMode ? wheel[0] + fAway*screenH()*0.10f : btn[0];
            float sy = wheelMode ? wheel[1] - screenH()*0.10f : btn[1];
            gesture(new float[][]{
                {reverse[0],reverse[1],reverse[0],reverse[1]+3,0,1700},
                {wheelMode?wheel[0]:btn[0], wheelMode?wheel[1]-screenH()*0.16f:btn[1], sx, sy,0,1700}}, "recovery reverse+steer");
        }, 800);
        // Caleb: little car icon (top) opens menu, then wrench fixes car.
        handler.postDelayed(() -> tapXY(caricon[0], caricon[1], "car icon menu"), 2700);
        handler.postDelayed(() -> tapXY(repair[0], repair[1], "wrench repair"), 3500);
        handler.postDelayed(() -> {
            recovering = false; driveStartedAt = System.currentTimeMillis();
            if (driving && !stopped) {
                Voice.toast(this, "Recovered — driving again. STOP in A menu anytime.", false);
                driveSegment();
            }
        }, 5200);
    }
    public void holdGasTest() {
        arm();
        float[] gas = ctlPx("gas", 0.92f, 0.78f);
        Toast.makeText(this, "HOLD GAS test 3s. Switch to FlexicX NOW.", Toast.LENGTH_LONG).show();
        handler.postDelayed(() -> gesture(new float[][]{{gas[0],gas[1],gas[0],gas[1]+3,0,3000}}, "HOLD GAS 3s"), 2000);
    }
    public void showMarkers() {
        try {
            if (wm == null) wm = (WindowManager) getSystemService(WINDOW_SERVICE);
            String[][] defs = {{"steerL","L","0.06","0.76"},{"steerR","R","0.20","0.76"},
                {"wheel","WHEEL","0.13","0.76"},{"gas","GAS▶","0.94","0.76"},
                {"brake","BRAKE","0.85","0.82"},{"reverse","REV=BRK","0.85","0.82"},
                {"handbrake","P","0.88","0.60"},{"caricon","CAR","0.76","0.24"},
                {"repair","WRENCH","0.82","0.24"},{"reset","RESET","0.19","0.10"}};
            java.util.ArrayList<View> dots = new java.util.ArrayList<>();
            for (String[] d : defs) {
                float[] p = ctlPx(d[0], Float.parseFloat(d[2]), Float.parseFloat(d[3]));
                Button dot = new Button(this);
                dot.setText(d[1]); dot.setTextSize(11); dot.setTextColor(Color.WHITE);
                dot.setTypeface(null, android.graphics.Typeface.BOLD); dot.setPadding(0,0,0,0);
                int col = d[0].equals("gas") ? Color.argb(220,30,170,80)
                        : d[0].equals("reverse") ? Color.argb(220,200,60,40) : Color.argb(210,40,90,160);
                dot.setBackground(round(col, dp(26)));
                WindowManager.LayoutParams lp = new WindowManager.LayoutParams(dp(64), dp(52),
                    Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                            : WindowManager.LayoutParams.TYPE_PHONE,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                    PixelFormat.TRANSLUCENT);
                lp.gravity = Gravity.TOP | Gravity.START;
                lp.x = (int) p[0] - dp(32); lp.y = (int) p[1] - dp(26);
                wm.addView(dot, lp); dots.add(dot);
            }
            Toast.makeText(this, "Markers 8s from your screenshot: WHEEL bottom-left, GAS tall pedal right, BRAKE left pedal, CAR icon + WRENCH top. Calibrate any that miss.", Toast.LENGTH_LONG).show();
            handler.postDelayed(() -> { for (View v : dots) try { wm.removeView(v); } catch (Exception ignored) {} }, 8000);
        } catch (Exception e) { log("Markers failed: " + e.getMessage()); }
    }
    public void toggleBarrierAware() {
        SharedPreferences sp = getSharedPreferences("glitchai", MODE_PRIVATE);
        boolean next = !sp.getBoolean("barrier_aware", true);
        sp.edit().putBoolean("barrier_aware", next).putBoolean("careful_mode", next).apply();
        Voice.toast(this, "Barrier Aware " + (next?"ON: vision steers away from barriers, brakes early":"OFF"), true);
        log("Barrier aware " + next);
    }
    public void crashRecover() {
        arm();
        if (!driving) { driving = true; driveMode = MODE_CRUISE; }
        recoveryRetries = 0;
        autoRecover(0f);
        log("Crash recovery (manual)");
    }
    // Execute one validated model action. Returns description. Safety enforced by caller + here.
    public String executeAction(org.json.JSONObject a) {
        try {
            String type = a.optString("type", "");
            int w = screenW(), h = screenH();
            switch (type) {
                case "tap": tapXY((float)a.optDouble("x",0.5)*w, (float)a.optDouble("y",0.5)*h, "ai tap"); return "tap";
                case "tap_text": { String tx=a.optString("text",""); if (dangerousLabel(tx)) return "blocked dangerous tap"; return tapText(tx) ? "tap_text ok" : "tap_text not found"; }
                case "hold": if (phoneExploring) { tapXY((float)a.optDouble("x",0.5)*w,(float)a.optDouble("y",0.5)*h,"explore short tap instead of hold"); return "hold blocked in Explore Phone, short tap used"; }
                    longPressXY((float)a.optDouble("x",0.5)*w, (float)a.optDouble("y",0.5)*h,
                        Math.min(5000, Math.max(200, a.optLong("ms",1500))), "ai hold"); return "hold";
                case "swipe": swipe((float)a.optDouble("x",0.2)*w,(float)a.optDouble("y",0.8)*h,
                        (float)a.optDouble("x2",0.2)*w,(float)a.optDouble("y2",0.6)*h,
                        (phoneExploring?300:Math.min(5000, Math.max(150, a.optLong("ms",600)))), "ai swipe"); return "swipe";
                case "type": return typeText(a.optString("text","")) ? "type ok" : "type: tap text box first";
                case "home": home(); return "home";
                case "back": back(); return "back";
                case "wait": return "wait";
                case "drive": {
                    String mode = a.optString("mode","cruise");
                    if (mode.equals("stop")) { stopDriving(); return "drive stop"; }
                    if (a.has("steer")) setSteer((float)a.optDouble("steer",0));
                    if (a.has("throttle")) setThrottle((float)a.optDouble("throttle",0.65));
                    if (!driving) startDriving(mode.equals("fast")?1:mode.equals("crash")?2:0);
                    return "drive " + mode;
                }
                case "brake": brakeTap(); return "brake";
                case "reverse": reverseHold(); return "reverse (model asked)";
                case "reset_car": { float[] r=ctlPx("reset",0.19f,0.10f); tapXY(r[0],r[1],"reset car"); return "reset"; }
                case "stop": emergencyStop(); return "STOP";
                default: return "unknown action " + type;
            }
        } catch (Exception e) { return "action failed " + e.getMessage(); }
    }

    public void log(String msg) {
        try {
            SharedPreferences sp = getSharedPreferences("glitchai", MODE_PRIVATE);
            String old = sp.getString("log", "");
            String line = new java.text.SimpleDateFormat("HH:mm:ss", Locale.US).format(new java.util.Date()) + " " + msg;
            String all = line + "\n" + old;
            if (all.length() > 6000) all = all.substring(0, 6000);
            sp.edit().putString("log", all).apply();
        } catch (Exception ignored) {}
    }

    public boolean global(int action, String name) {
        if (stopped) return false;
        log("Global: " + name);
        return performGlobalAction(action);
    }
    public boolean back() { return global(GLOBAL_ACTION_BACK, "Back"); }
    public boolean home() { return global(GLOBAL_ACTION_HOME, "Home"); }
    public boolean recents() { return global(GLOBAL_ACTION_RECENTS, "Recents"); }

    public String readScreen() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return "(no screen text - is accessibility on?)";
        StringBuilder sb = new StringBuilder();
        collect(root, sb, 0);
        String s = sb.toString().trim();
        return s.isEmpty() ? "(screen has no readable text)" : s;
    }
    private void collect(AccessibilityNodeInfo n, StringBuilder sb, int depth) {
        if (n == null || depth > 14 || sb.length() > 3500) return;
        CharSequence t = n.getText();
        CharSequence d = n.getContentDescription();
        if (t != null && t.length() > 0) sb.append(t).append("\n");
        else if (d != null && d.length() > 0) sb.append("[").append(d).append("]\n");
        for (int i = 0; i < n.getChildCount(); i++) collect(n.getChild(i), sb, depth + 1);
    }

    public boolean tapText(String text) {
        if (stopped || dangerousLabel(text)) { if (dangerousLabel(text)) log("Blocked dangerous tapText: "+text); return false; }
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        List<AccessibilityNodeInfo> found = root.findAccessibilityNodeInfosByText(text);
        if (found != null) {
            for (AccessibilityNodeInfo n : found) {
                AccessibilityNodeInfo cur = n;
                while (cur != null) {
                    if (cur.isClickable()) {
                        log("Tap text: " + text);
                        return cur.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                    }
                    cur = cur.getParent();
                }
                Rect r = new Rect(); n.getBoundsInScreen(r);
                if (!r.isEmpty()) return tapXY(r.centerX(), r.centerY(), "tap " + text);
            }
        }
        log("Tap text NOT found: " + text);
        return false;
    }

    public boolean typeText(String text) {
        if (stopped) return false;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        AccessibilityNodeInfo focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (focused == null) { log("Type: no focused field, tap a text box first"); return false; }
        Bundle b = new Bundle();
        b.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
        log("Type: " + text);
        return focused.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, b);
    }

    public boolean tapXY(float x, float y, String label) {
        if (stopped) return false;
        Path path = new Path(); path.moveTo(x, y);
        GestureDescription g = new GestureDescription.Builder()
            .addStroke(new GestureDescription.StrokeDescription(path, 0, 90)).build();
        log("Tap " + label + " @ " + (int) x + "," + (int) y);
        return dispatchGesture(g, null, null);
    }
    public boolean longPressXY(float x, float y, long ms, String label) {
        if (phoneExploring) { log("Blocked long-press in Explore Phone: "+label); return tapXY(x,y,"explore short tap"); }
        if (stopped) return false;
        Path path = new Path(); path.moveTo(x, y);
        GestureDescription g = new GestureDescription.Builder()
            .addStroke(new GestureDescription.StrokeDescription(path, 0, ms)).build();
        log("Hold " + label + " " + ms + "ms");
        return dispatchGesture(g, null, null);
    }
    public boolean swipe(float x1, float y1, float x2, float y2, long ms, String label) {
        if (stopped) return false;
        if (phoneExploring) ms=Math.min(ms,320); // never a hold-drag on icons
        Path path = new Path(); path.moveTo(x1, y1); path.lineTo(x2, y2);
        GestureDescription g = new GestureDescription.Builder()
            .addStroke(new GestureDescription.StrokeDescription(path, 0, ms)).build();
        log("Swipe " + label);
        return dispatchGesture(g, null, null);
    }
    // Multi-touch: several strokes in ONE gesture (e.g. hold gas + steer tap).
    // Each stroke: {x1,y1,x2,y2,startMs,durationMs}; x2<0 means hold in place.
    public boolean gesture(float[][] strokes, String label) {
        if (stopped) return false;
        if (phoneExploring) {
            // Hard guard: FlexicX/game hold strokes can never run in Explore.
            for (float[] s: strokes) if (s[5]>400) { log("Blocked hold gesture in Explore Phone: "+label); return false; }
        }
        try {
            GestureDescription.Builder b = new GestureDescription.Builder();
            for (float[] s : strokes) {
                Path path = new Path(); path.moveTo(s[0], s[1]);
                if (s[2] >= 0) path.lineTo(s[2], s[3]); else path.lineTo(s[0], s[1] + 3);
                b.addStroke(new GestureDescription.StrokeDescription(path, (long) s[4], Math.max(50, (long) s[5])));
            }
            log("Gesture " + label);
            return dispatchGesture(b.build(), null, null);
        } catch (Exception e) { log("Gesture failed " + label + ": " + e.getMessage()); return false; }
    }
    public void delayed(long ms, Runnable r) {
        handler.postDelayed(() -> { if (!stopped) r.run(); }, ms);
    }
    public int screenW() { return realMetrics()[0]; }
    public int screenH() { return realMetrics()[1]; }
    private int[] realMetrics() {
        try {
            WindowManager wm2 = (WindowManager) getSystemService(WINDOW_SERVICE);
            android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
            wm2.getDefaultDisplay().getRealMetrics(dm);
            return new int[]{dm.widthPixels, dm.heightPixels};
        } catch (Exception e) {
            return new int[]{getResources().getDisplayMetrics().widthPixels,
                             getResources().getDisplayMetrics().heightPixels};
        }
    }
}
