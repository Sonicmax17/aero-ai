package com.glitchx.glitchai;

import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

// No-accessibility floating A + game coach overlay.
// This draws OUR OWN buttons over a game. It cannot tap inside other apps:
// Android only lets Accessibility / root / Shizuku-style shell do that.
public class OverlayService extends Service {
    public static OverlayService instance;
    private WindowManager wm;
    private Button bubble;
    private Button removeTarget;
    private LinearLayout panel;
    private WindowManager.LayoutParams bp;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean coaching = false;
    private int coachTick = 0;

    public static boolean isRunning() { return instance != null; }
    public static void removeBubbleNow() { if (instance != null) instance.removeBubbleCompletely(); }
    public static void applySizeNow() { if (instance != null) instance.applyBubbleSize(); }
    private int bubbleDp() {
        String sz = getSharedPreferences("glitchai", MODE_PRIVATE).getString("bubble_size", "small");
        return "medium".equals(sz) ? 52 : 42;
    }
    private void applyBubbleSize() {
        if (bubble == null || bp == null) return;
        int sz = dp(bubbleDp());
        bp.width = sz; bp.height = sz;
        bubble.setTextSize(bubbleDp() >= 52 ? 20 : 17);
        bubble.setBackground(round(Color.argb(200,42,46,50), sz/2));
        try { wm.updateViewLayout(bubble, bp); } catch (Exception ignored) {}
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
        if (bp == null) return false;
        int cx = bp.x + bp.width/2, cy = bp.y + bp.height/2;
        int tx = screenW()/2, ty = Math.max(0, screenH() - dp(120)) + dp(32);
        return Math.hypot(cx-tx, cy-ty) < dp(72);
    }
    private void highlightRemoveTarget() {
        if (removeTarget == null) return;
        boolean over = overRemoveTarget();
        removeTarget.setBackground(round(over ? Color.rgb(220,30,40) : Color.argb(210,90,40,44), dp(32)));
        removeTarget.setTextSize(over ? 32 : 26);
        if (bubble != null) bubble.setAlpha(over ? 0.45f : 1f);
    }
    public void removeBubbleCompletely() {
        stopCoachSilent();
        getSharedPreferences("glitchai", MODE_PRIVATE).edit().putBoolean("bubble_removed", true).apply();
        hideRemoveTarget(); hideAll();
        Toast.makeText(this, "A bubble removed. Reopen Aero AI to add it back.", Toast.LENGTH_LONG).show();
        stopSelf();
    }
    private void stopCoachSilent() { coaching = false; handler.removeCallbacksAndMessages(null); }
    @Override public IBinder onBind(Intent i) { return null; }
    @Override public void onCreate() { super.onCreate(); instance = this; showBubble(); }
    @Override public int onStartCommand(Intent i, int f, int id) { showBubble(); return START_STICKY; }
    @Override public void onDestroy() { hideAll(); instance = null; super.onDestroy(); }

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
    private int screenW() { return getResources().getDisplayMetrics().widthPixels; }
    private int screenH() { return getResources().getDisplayMetrics().heightPixels; }

    private void showBubble() {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Allow display over other apps first, then show floating A.", Toast.LENGTH_LONG).show();
            stopSelf(); return;
        }
        if (getSharedPreferences("glitchai", MODE_PRIVATE).getBoolean("bubble_removed", false)) { stopSelf(); return; }
        if (bubble != null) { applyBubbleSize(); return; }
        try {
            wm = (WindowManager) getSystemService(WINDOW_SERVICE);
            bubble = new Button(this);
            bubble.setText("A"); bubble.setTextColor(Color.WHITE); bubble.setTextSize(bubbleDp() >= 52 ? 20 : 17); bubble.setAlpha(0.78f);
            bubble.setTypeface(null, android.graphics.Typeface.BOLD);
            bubble.setBackground(round(Color.argb(200,42,46,50), dp(bubbleDp()/2)));
            bubble.setPadding(0,0,0,0);
            bp = new WindowManager.LayoutParams(dp(bubbleDp()), dp(bubbleDp()),
                Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
            bp.gravity = Gravity.TOP | Gravity.START;
            bp.x = Math.max(0, screenW()/2 - dp(bubbleDp()/2)); bp.y = dp(10); // top-centre, clear of speedometer/pedals
            final float[] down = new float[4]; final boolean[] moved = new boolean[1]; final long[] downT = new long[1];
            bubble.setOnTouchListener((v, ev) -> {
                switch (ev.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        down[0]=ev.getRawX(); down[1]=ev.getRawY(); down[2]=bp.x; down[3]=bp.y; moved[0]=false; downT[0]=System.currentTimeMillis(); bubble.setAlpha(1f);
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx=ev.getRawX()-down[0], dy=ev.getRawY()-down[1];
                        if (Math.abs(dx)>dp(10) || Math.abs(dy)>dp(10)) moved[0]=true;
                        if (moved[0]) { bp.x=(int)(down[2]+dx); bp.y=(int)(down[3]+dy);
                            try { wm.updateViewLayout(bubble, bp); } catch (Exception ignored) {}
                            hidePanel(); showRemoveTarget(); highlightRemoveTarget(); }
                        return true;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        boolean dropRemove = moved[0] && overRemoveTarget();
                        hideRemoveTarget();
                        if (bubble != null) bubble.setAlpha(0.78f);
                        if (dropRemove) { removeBubbleCompletely(); return true; }
                        if (!moved[0] && System.currentTimeMillis()-downT[0] > 650) { stopCoach(); }
                        else if (!moved[0]) togglePanel();
                        return true;
                }
                return true;
            });
            wm.addView(bubble, bp);
            Voice.toast(this, "Small A shown. Tap A, drag to bottom X to remove, long-press STOP.", false);
        } catch (Exception e) {
            Toast.makeText(this, "Floating A failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
    private Button panelBtn(String label, int color, Runnable action) {
        Button b = new Button(this);
        b.setText(label); b.setTextColor(Color.WHITE); b.setTextSize(16);
        b.setAllCaps(false); b.setPadding(dp(14),dp(12),dp(14),dp(12));
        b.setBackground(round(color, dp(14)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(0,dp(4),0,dp(4)); b.setLayoutParams(p);
        b.setOnClickListener(v -> { hidePanel(); action.run(); });
        return b;
    }
    private void togglePanel() {
        if (panel != null) { hidePanel(); return; }
        try {
            panel = new LinearLayout(this);
            panel.setOrientation(LinearLayout.VERTICAL);
            panel.setPadding(dp(14),dp(12),dp(14),dp(12));
            panel.setBackground(gradient(Color.rgb(45,52,66), Color.rgb(22,26,34), dp(24))); panel.setElevation(dp(12));
            TextView head = new TextView(this);
            head.setText(AgentService.isRunning() ? "✦ Aero AI · PREMIUM v12.4 · 🎹 Piano · ☕ Cuphead" : "✦ Aero AI v12.4 · COACH (no accessibility)");
            head.setTextColor(Color.rgb(228,230,231)); head.setTextSize(17);
            head.setTypeface(null, android.graphics.Typeface.BOLD);
            panel.addView(head);
            TextView sub = new TextView(this);
            sub.setText(AgentService.isRunning()
                ? "🎹 Piano · ☕ Cuphead · drive · explore · " + AiClient.modeBadge(this)
                : "Coach only: I show moves/timers, you tap the game. I cannot tap inside other apps without accessibility.");
            sub.setTextColor(Color.rgb(154,162,166)); sub.setTextSize(13);
            panel.addView(sub);
            int card = Color.rgb(46,50,54);
            // v2.6: BIG red STOP first, visible/tappable in landscape.
            Button bigStop = panelBtn("■ STOP — stop driving now", Color.rgb(220,25,35),
                () -> { AgentService.emergencyStop(); stopCoachSilent(); });
            bigStop.setTextSize(20); bigStop.setPadding(dp(14),dp(18),dp(14),dp(18));
            panel.addView(bigStop);
            Button speakBtn = panelBtn("🎤 Speak — drive, brake, repair, stop", Color.rgb(126,92,255),
                () -> { if (AgentService.isRunning()) AgentService.instance.startVoiceCommand(); else openGlitchAI(); });
            speakBtn.setTextSize(18); speakBtn.setPadding(dp(14),dp(16),dp(14),dp(16));
            panel.addView(speakBtn);
            // v12.2 Caleb: Piano/Cuphead missing from A menu. BIG direct buttons, right under Speak.
            Button pianoBtn = panelBtn("🎹 PIANO TILES MODE — tap to play", Color.rgb(90,60,180),
                () -> { if (AgentService.isRunning()) AgentService.instance.startPianoTiles(1); else openGlitchAI(); });
            pianoBtn.setTextSize(19); pianoBtn.setPadding(dp(14),dp(18),dp(14),dp(18));
            panel.addView(pianoBtn);
            Button cupBtn = panelBtn("☕ CUPHEAD MODE — whole game, tap to play", Color.rgb(180,70,40),
                () -> { if (AgentService.isRunning()) AgentService.instance.startCuphead(false); else openGlitchAI(); });
            cupBtn.setTextSize(19); cupBtn.setPadding(dp(14),dp(18),dp(14),dp(18));
            panel.addView(cupBtn);
            if (!AgentService.isRunning()) panel.addView(panelBtn("⚠ Piano/Cuphead need Accessibility ON — tap to open Aero AI setup", card, this::openGlitchAI));
            if (AgentService.isRunning()) {
                panel.addView(panelBtn("🎮 Open FlexicX & play a map (AI does it)", Color.rgb(20,130,90), () -> AgentService.instance.openFlexicxAutonomous("any")));
                panel.addView(panelBtn("👁 Vision always: " + (AgentService.instance.visionAlwaysOn()?"ON":"OFF"), card, () -> AgentService.instance.toggleVisionAlwaysOn()));
                panel.addView(panelBtn("🤖 AI DRIVE — offline AI + vision", Color.rgb(30,110,70), () -> AgentService.instance.startAiDrive()));
                panel.addView(panelBtn("📱 Explore phone — curious, no repeats (no holds/delete)", Color.rgb(35,105,150), () -> AgentService.instance.explorePhone("explore phone")));
                panel.addView(panelBtn("Drive: Cruise + vision (FlexicX)", card, () -> AgentService.instance.startDriving(0)));
                panel.addView(panelBtn("Drive: Cruise (no vision)", card, () -> AgentService.instance.startDrivingNoVision(0)));
                panel.addView(panelBtn("Drive: Fast", card, () -> AgentService.instance.startDriving(1)));
                panel.addView(panelBtn("🧪 TEST steer LEFT / STRAIGHT / RIGHT", card, () -> AgentService.instance.steerTest(0)));
                panel.addView(panelBtn("🎯 Centre trim ◀ fix right pull", card, () -> AgentService.instance.adjustTrim(-0.08f)));
                boolean bOn = getSharedPreferences("glitchai",MODE_PRIVATE).getBoolean("barrier_aware",true);
                panel.addView(panelBtn("Barrier Aware: " + (bOn?"ON":"OFF") + " (snow careful)", card, () -> AgentService.instance.toggleBarrierAware()));
                panel.addView(panelBtn("TEST: Hold GAS 3s", card, () -> AgentService.instance.holdGasTest()));
                panel.addView(panelBtn("Show control markers 8s", card, () -> AgentService.instance.showMarkers()));
            } else {
                panel.addView(panelBtn("🏎 Coach: FlexicX Cruise cues", card, () -> startCoach("FlexicX Cruise")));
                panel.addView(panelBtn("⛏ Coach: Minecraft cues", card, () -> startCoach("Minecraft")));
                panel.addView(panelBtn("🎮 Coach: Roblox cues", card, () -> startCoach("Roblox")));
                panel.addView(panelBtn("🎯 Calibration preview", card, this::calibrationPreview));
            }
            panel.addView(panelBtn("Use phone / commands", card, this::openGlitchAI));
            panel.addView(panelBtn("Open Aero AI app", card, this::openGlitchAI));
            panel.addView(panelBtn("■ STOP", Color.rgb(200,30,40), this::stopCoach));
            panel.addView(panelBtn("Minimize", Color.rgb(58,63,68), () -> {}));
            panel.addView(panelBtn("Remove A bubble (reopen app to add back)", Color.rgb(120,40,46), this::removeBubbleCompletely));
            android.widget.ScrollView scroller = new android.widget.ScrollView(this);
            scroller.addView(panel);
            LinearLayout panelRoot = new LinearLayout(this);
            panelRoot.setOrientation(LinearLayout.VERTICAL);
            panelRoot.addView(scroller);
            panel = panelRoot;
            WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                dp(310), Math.min(dp(560), Math.max(dp(260), screenH() - dp(30))),
                Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                        : WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
            p.gravity = Gravity.TOP | Gravity.START;
            p.x = Math.max(0, Math.min(bp.x - dp(230), screenW() - dp(330)));
            p.y = Math.max(0, Math.min(bp.y + dp(bubbleDp()+6), Math.max(0, screenH() - dp(590))));
            wm.addView(panel, p);
        } catch (Exception e) { panel = null; }
    }
    private void hidePanel() {
        try { if (wm != null && panel != null) wm.removeView(panel); } catch (Exception ignored) {}
        panel = null;
    }
    private void hideAll() {
        hideRemoveTarget(); hidePanel();
        try { if (wm != null && bubble != null) wm.removeView(bubble); } catch (Exception ignored) {}
        bubble = null;
    }
    private void openGlitchAI() {
        try {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
        } catch (Exception ignored) {}
    }
    // Coach cues: timed on-screen instructions + vibration-free toasts.
    // The player presses the real game controls; nothing taps the game.
    private void startCoach(String game) {
        coaching = true; coachTick = 0;
        handler.removeCallbacksAndMessages(null);
        Toast.makeText(this, game + " coach ON. Follow cues, tap A → STOP coach to end.", Toast.LENGTH_LONG).show();
        coachLoop(game);
    }
    private void stopCoach() {
        coaching = false; handler.removeCallbacksAndMessages(null);
        AgentService.emergencyStop();
        Voice.toast(this, "Coach STOPPED.", false);
    }
    private void coachLoop(String game) {
        if (!coaching) return;
        String[] flex = {"GAS pulse… hold gas pedal (right)", "Release gas, steer gentle LEFT (left side)",
            "GAS pulse… straighten wheel/buttons", "Brake tap before turn, steer gentle RIGHT",
            "GAS pulse… counter-steer a little", "If crashed: brake, reverse, reset/repair in game"};
        String[] mc = {"Move forward a few steps", "Look around (swipe right side)",
            "Jump / move sideways (anti-AFK)", "Type chat command if you want bots to work",
            "Check food/health, eat if needed"};
        String[] rb = {"Joystick forward (left thumb)", "Jump tap (right side)",
            "Look around (swipe)", "Joystick forward + jump", "Chat if you want, you press send"};
        String[] cues = game.startsWith("Flex") ? flex : game.startsWith("Mine") ? mc : rb;
        Toast.makeText(this, "Coach: " + cues[coachTick % cues.length], Toast.LENGTH_SHORT).show();
        coachTick++;
        handler.postDelayed(() -> coachLoop(game), 2600);
    }
    private void calibrationPreview() {
        android.content.SharedPreferences sp = getSharedPreferences("glitchai", MODE_PRIVATE);
        String msg = "FlexicX layout preview (your saved spots):\n"
            + "Steer L " + pct(sp,"steerL",0.06f,0.76f) + " · Steer R " + pct(sp,"steerR",0.20f,0.76f)
            + "\nWheel " + pct(sp,"wheel",0.13f,0.76f)
            + "\nGas " + pct(sp,"gas",0.94f,0.76f) + " · Brake " + pct(sp,"brake",0.85f,0.82f)
            + "\nReverse " + pct(sp,"reverse",0.85f,0.82f)
            + "\nSteering LEFT, pedals RIGHT. Adjust in Aero AI → Calibrate.";
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }
    private String pct(android.content.SharedPreferences sp, String n, float dx, float dy) {
        return Math.round(sp.getFloat("ctl_"+n+"_x",dx)*100) + "%," + Math.round(sp.getFloat("ctl_"+n+"_y",dy)*100) + "%";
    }
}
