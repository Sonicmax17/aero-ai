package com.glitchx.glitchai;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import java.nio.ByteBuffer;

// Experimental road vision: MediaProjection frames -> simple road-centroid estimate.
// Grey/dark low-saturation pixels in the lower-middle of the screen are treated as
// "road-like"; their horizontal centroid vs screen center gives a steer suggestion.
// This is NOT human-level vision and realistic games will fool it often.
public class VisionService extends Service {
    public static volatile boolean running = false;
    public static volatile float roadOffset = 0f;   // -1 road is left .. +1 road is right
    public static volatile float roadConfidence = 0f;
    public static volatile boolean blockedAhead = false;
    // Barrier/obstacle scores 0..1 per zone (snow map barriers, walls, cars).
    public static volatile float obstacleLeft = 0f, obstacleCenter = 0f, obstacleRight = 0f;
    public static volatile float fps = 0f;
    // v2.6: frame-change motion proxy. Near 0 while gas held = stuck/crashed.
    public static volatile float motionScore = 0f;
    public static volatile float frameChange = 0f;
    public static volatile long lastFrameAt = 0;
    // Downscaled JPEG (base64) of latest screen frame. Sent to a model ONLY
    // when Caleb turns ON "send screen to AI model" consent in AI settings.
    public static volatile String latestJpegBase64 = null;
    public static volatile long latestJpegAt = 0;
    // v5.1 always-on vision: one Android consent, then persistent foreground
    // service for the session + accessibility-screenshot fallback in AgentService.
    public static volatile String source = "off"; // media-projection | accessibility
    public static volatile boolean consentThisSession = false;
    public static volatile String lastError = "";
    // v11 Piano Tiles + Cuphead vision (on-phone only)
    public static volatile int pianoColumn = -1; // 0..3 lowest black tile
    public static volatile float pianoY = 0f, pianoConfidence = 0f;
    public static volatile float cupThreat = 0f, cupThreatScore = 0f; // -1 threat left, +1 right
    // v11.2: tile velocity (screen-heights/sec) drives adaptive Piano speed;
    // pink parry-object centroid for Cuphead beta.
    public static volatile float pianoVelocity = 0f, pianoSpeedLevel = 1f;
    public static volatile float cupPinkX = -1f, cupPinkY = -1f, cupPinkScore = 0f;
    // v12 Cuphead beta screenshot hints: START menu is near-black centre;
    // map/plane are blue water/sky. On-phone colour fractions only.
    public static volatile float cupDarkMenu = 0f, cupBlue = 0f;
    // v12.5: cream death/victory/difficulty card centre fraction (Caleb video:
    // RETRY/EXIT TO MAP/QUIT GAME card was classified UNKNOWN in boss).
    public static volatile float cupCard = 0f;
    private static int prevPianoCol = -1; private static float prevPianoY = 0f; private static long prevPianoAt = 0;
    // v11.8 Piano left-column fix: per-column tile-segment queue with stable
    // track IDs. Caleb: notes on the full left were missed / white-tapped.
    // Old code tracked ONE lowest tile by sampling only each column centre
    // line, then tapped at a fixed 78% hit line even when that point was
    // below the tile (white tile = miss). Now every dark segment in every
    // column is tracked; AgentService taps the tile CENTRE when the centre
    // reaches the middle trigger line, once per track ID.
    public static volatile float pianoBoardLeft = 0.015f, pianoBoardRight = 0.985f;
    // G-bubble rect (fractions) excluded from tile detection so the overlay
    // can never read as a black tile, especially over the left column.
    public static volatile float pianoIgnoreL=-1f, pianoIgnoreT=-1f, pianoIgnoreR=-1f, pianoIgnoreB=-1f;
    public static volatile int[] pianoQueueCol = new int[0];
    public static volatile float[] pianoQueueTop = new float[0], pianoQueueBottom = new float[0];
    public static volatile long[] pianoQueueId = new long[0];
    public static volatile long pianoQueueAt = 0;
    private static class PianoTrack { int col; float top,bottom; long id,seen; }
    private static final java.util.ArrayList<PianoTrack> pianoTracks = new java.util.ArrayList<>();
    private static long nextPianoId = 1;
    private static float accSmooth = 0f; private static float[] accPrevGrid = null;

    private MediaProjection projection;
    private VirtualDisplay display;
    private ImageReader reader;
    private HandlerThread thread;
    private long frames = 0, fpsWindowStart = 0;
    private float prevCenterLuma = -1;
    private float[] prevGrid = null;
    private float smoothOffset = 0f;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || !intent.hasExtra("code")) { stopSelf(); return START_NOT_STICKY; }
        int code = intent.getIntExtra("code", 0);
        Intent data = intent.getParcelableExtra("data");
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            nm.createNotificationChannel(new NotificationChannel("vision", "Aero AI vision",
                    NotificationManager.IMPORTANCE_LOW));
            Notification n = new Notification.Builder(this, "vision")
                    .setContentTitle("👁 Aero AI vision always ON")
                    .setContentText("Seeing screen on-phone for AI driving/exploring. Big STOP in A menu stops actions.")
                    .setSmallIcon(android.R.drawable.ic_menu_camera).build();
            if (Build.VERSION.SDK_INT >= 29)
                startForeground(42, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
            else startForeground(42, n);

            MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
            projection = mpm.getMediaProjection(code, data);
            projection.registerCallback(new MediaProjection.Callback() {
                @Override public void onStop() { shutdown(); }
            }, null);

            WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
            DisplayMetrics dm = new DisplayMetrics();
            wm.getDefaultDisplay().getRealMetrics(dm);
            int w = Math.max(320, dm.widthPixels / 3), h = Math.max(240, dm.heightPixels / 3);
            reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2);
            thread = new HandlerThread("glitch-vision"); thread.start();
            Handler handler = new Handler(thread.getLooper());
            reader.setOnImageAvailableListener(r -> analyze(r), handler);
            display = projection.createVirtualDisplay("Aero AI-vision", w, h, dm.densityDpi,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader.getSurface(), null, handler);
            running = true; source = "media-projection"; consentThisSession = true; lastError = ""; frames = 0; fpsWindowStart = System.currentTimeMillis();
        } catch (Exception e) {
            running = false; source = "off"; lastError = String.valueOf(e.getMessage()); stopSelf();
        }
        return START_STICKY; // v5.1: keep vision alive after driving; token itself is session-scoped by Android
    }

    private void analyze(ImageReader r) {
        Image img = null;
        try {
            img = r.acquireLatestImage();
            if (img == null) return;
            int w = img.getWidth(), h = img.getHeight();
            Image.Plane plane = img.getPlanes()[0];
            ByteBuffer buf = plane.getBuffer();
            int rowStride = plane.getRowStride(), pixStride = plane.getPixelStride();
            double sumX = 0, weight = 0;
            double[] zoneObs = new double[3]; double[] zoneAll = new double[3];
            // v2.6 right-turn-bias fix: sample ONLY the road ahead
            // (x 20-80%, y 36-74%). v2.5 sampled x 8-92%, y 52-86%, which
            // includes the left steering wheel/buttons and right pedals.
            // The wheel zone read as a permanent left "obstacle", so barrier
            // logic forced steer RIGHT almost every segment.
            float[] grid = new float[24*14]; int gi = 0;
            for (int gy = 0; gy < 14; gy++) for (int gx = 0; gx < 24; gx++) {
                int x = (int)(w*(0.16+0.68*(gx+0.5)/24.0));
                int y = (int)(h*(0.32+0.38*(gy+0.5)/14.0));
                int idx = y * rowStride + x * pixStride;
                float luma = 0;
                if (idx + 2 < buf.capacity()) {
                    int red = buf.get(idx) & 0xff, grn = buf.get(idx + 1) & 0xff, blu = buf.get(idx + 2) & 0xff;
                    int mx = Math.max(red, Math.max(grn, blu)), mn = Math.min(red, Math.min(grn, blu));
                    luma = (red + grn + blu) / 3f;
                    // Drivable = low-saturation surface (asphalt grey or snow white).
                    boolean drivable = (mx - mn) < 48 && luma > 28;
                    // Obstacle = saturated colour (barrier/car/sign) or very dark mass.
                    boolean obstacle = (mx - mn) > 52 || luma < 42 || (grn > red + 18 && grn > blu + 12) || (red > 90 && grn > 45 && grn < red - 25 && blu < 80); // v11.4 trees green, houses brown, barriers saturated/dark
                    int zone = gx < 8 ? 0 : gx >= 16 ? 2 : 1;
                    zoneAll[zone]++; if (obstacle) zoneObs[zone]++;
                    if (drivable && !obstacle) {
                        double wt = gy >= 7 ? 1.15 : 0.72; // near road steers, far road previews curves
                        sumX += x * wt; weight += wt;
                    }
                }
                grid[gi++] = luma;
            }
            if (weight > 30) {
                double centroid = sumX / weight;
                float raw = (float) Math.max(-1, Math.min(1, (centroid - w / 2.0) / (w * 0.30)));
                // Deadband + smoothing: small offsets = straight, no jitter bias.
                if (Math.abs(raw) < 0.16f) raw = 0f;
                smoothOffset = smoothOffset * 0.55f + raw * 0.45f;
                roadOffset = Math.max(-0.85f, Math.min(0.85f, smoothOffset));
                roadConfidence = (float) Math.min(1, weight / 220.0);
            } else { roadConfidence = 0f; smoothOffset *= 0.8f; roadOffset = smoothOffset; }
            for (int z=0;z<3;z++) {
                float frac = zoneAll[z] > 0 ? (float)(zoneObs[z]/zoneAll[z]) : 0f;
                float obs = Math.max(0f, Math.min(1f, frac * 3.4f));
                if (z==0) obstacleLeft = obstacleLeft*0.35f + obs*0.65f;
                else if (z==1) obstacleCenter = obstacleCenter*0.35f + obs*0.65f;
                else obstacleRight = obstacleRight*0.35f + obs*0.65f;
            }
            blockedAhead = obstacleCenter > 0.38f;
            // Motion proxy: mean luma change over the road grid.
            if (prevGrid != null && prevGrid.length == grid.length) {
                double diff = 0; for (int i=0;i<grid.length;i++) diff += Math.abs(grid[i]-prevGrid[i]);
                frameChange = (float)(diff / grid.length / 255.0);
                motionScore = motionScore * 0.6f + frameChange * 0.4f;
            }
            prevGrid = grid;
            analyzeGames(w,h,(x,y)->{int idx=y*rowStride+x*pixStride; return idx+2<buf.capacity()?0xff000000|((buf.get(idx)&0xff)<<16)|((buf.get(idx+1)&0xff)<<8)|(buf.get(idx+2)&0xff):0xffffffff;});
            frames++; lastFrameAt = System.currentTimeMillis();
            if (lastFrameAt - latestJpegAt > 700) { latestJpegAt = lastFrameAt; captureJpeg(img, w, h); }
            long now = lastFrameAt;
            if (now - fpsWindowStart >= 1000) {
                fps = frames * 1000f / Math.max(1, now - fpsWindowStart);
                frames = 0; fpsWindowStart = now;
            }
        } catch (Exception ignored) {
        } finally { if (img != null) try { img.close(); } catch (Exception ignored) {} }
    }

    private void captureJpeg(Image img, int w, int h) {
        try {
            Image.Plane plane = img.getPlanes()[0];
            ByteBuffer buf = plane.getBuffer();
            int rowStride = plane.getRowStride(), pixStride = plane.getPixelStride();
            android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
            int[] px = new int[w*h];
            for (int y=0;y<h;y++) for (int x=0;x<w;x++) {
                int idx = y*rowStride + x*pixStride;
                if (idx+2 >= buf.capacity()) continue;
                int r=buf.get(idx)&0xff, g=buf.get(idx+1)&0xff, bl=buf.get(idx+2)&0xff;
                px[y*w+x] = 0xff000000 | (r<<16) | (g<<8) | bl;
            }
            bmp.setPixels(px,0,w,0,0,w,h);
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 55, out);
            latestJpegBase64 = android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP);
            bmp.recycle();
        } catch (Exception ignored) {}
    }

    // v5.1 accessibility screenshot fallback. AgentService.takeScreenshot()
    // (canTakeScreenshot=true) feeds frames here when MediaProjection is not
    // running, so vision can stay fresh full-time after accessibility is ON.
    // Frames are analysed on-phone only; JPEG kept in memory for consented
    // model use, never saved/uploaded by this method.
    public static void ingestAccessibilityBitmap(android.graphics.Bitmap bmp) {
        if (bmp == null) return;
        try {
            int w = bmp.getWidth(), h = bmp.getHeight();
            if (w < 80 || h < 80) return;
            double sumX = 0, weight = 0;
            double[] zoneObs = new double[3]; double[] zoneAll = new double[3];
            float[] grid = new float[24*14]; int gi = 0;
            for (int gy = 0; gy < 14; gy++) for (int gx = 0; gx < 24; gx++) {
                int x = Math.min(w-1, (int)(w*(0.16+0.68*(gx+0.5)/24.0)));
                int y = Math.min(h-1, (int)(h*(0.32+0.38*(gy+0.5)/14.0)));
                int px = bmp.getPixel(x, y);
                int red = android.graphics.Color.red(px), grn = android.graphics.Color.green(px), blu = android.graphics.Color.blue(px);
                int mx = Math.max(red, Math.max(grn, blu)), mn = Math.min(red, Math.min(grn, blu));
                float luma = (red + grn + blu) / 3f;
                boolean drivable = (mx - mn) < 48 && luma > 28;
                boolean obstacle = (mx - mn) > 52 || luma < 42 || (grn > red + 18 && grn > blu + 12) || (red > 90 && grn > 45 && grn < red - 25 && blu < 80);
                int zone = gx < 8 ? 0 : gx >= 16 ? 2 : 1;
                zoneAll[zone]++; if (obstacle) zoneObs[zone]++;
                if (drivable && !obstacle) {
                    double wt = gy >= 7 ? 1.15 : 0.72;
                    sumX += x * wt; weight += wt;
                }
                grid[gi++] = luma;
            }
            if (weight > 30) {
                double centroid = sumX / weight;
                float raw = (float) Math.max(-1, Math.min(1, (centroid - w / 2.0) / (w * 0.30)));
                if (Math.abs(raw) < 0.16f) raw = 0f;
                accSmooth = accSmooth * 0.55f + raw * 0.45f;
                roadOffset = Math.max(-0.85f, Math.min(0.85f, accSmooth));
                roadConfidence = (float) Math.min(1, weight / 220.0);
            } else { roadConfidence = 0f; accSmooth *= 0.8f; roadOffset = accSmooth; }
            for (int z=0;z<3;z++) {
                float frac = zoneAll[z] > 0 ? (float)(zoneObs[z]/zoneAll[z]) : 0f;
                float obs = Math.max(0f, Math.min(1f, frac * 3.4f));
                if (z==0) obstacleLeft = obstacleLeft*0.35f + obs*0.65f;
                else if (z==1) obstacleCenter = obstacleCenter*0.35f + obs*0.65f;
                else obstacleRight = obstacleRight*0.35f + obs*0.65f;
            }
            blockedAhead = obstacleCenter > 0.38f;
            if (accPrevGrid != null && accPrevGrid.length == grid.length) {
                double diff = 0; for (int i=0;i<grid.length;i++) diff += Math.abs(grid[i]-accPrevGrid[i]);
                frameChange = (float)(diff / grid.length / 255.0);
                motionScore = motionScore * 0.6f + frameChange * 0.4f;
            }
            accPrevGrid = grid;
            analyzeGames(w,h,(x,y)->bmp.getPixel(Math.min(w-1,x),Math.min(h-1,y)));
            long now = System.currentTimeMillis();
            if (now - latestJpegAt > 900) {
                latestJpegAt = now;
                java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
                bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 55, out);
                latestJpegBase64 = android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP);
            }
            lastFrameAt = now; source = "accessibility"; running = true; fps = 1.1f; lastError = "";
        } catch (Exception e) { lastError = String.valueOf(e.getMessage()); }
    }
    private interface Px { int get(int x,int y); }
    // Piano: 4 columns, lowest dark tile. Cuphead: saturated pink/red/orange
    // projectile/boss mass left vs right in playfield (HUD edges excluded).
    private static synchronized void analyzeGames(int w,int h,Px px){
        try{
            // --- Piano Tiles v11.8: segment queue per column ---
            float boardL=Math.max(0f,Math.min(0.30f,pianoBoardLeft));
            float boardR=Math.max(boardL+0.40f,Math.min(1f,pianoBoardRight));
            float boardW=boardR-boardL;
            final int ROWS=72; final float Y0=0.10f, Y1=0.985f;
            float[] sampleFrac={0.24f,0.38f,0.50f,0.62f,0.76f}; // inset: never on separators/edges
            java.util.ArrayList<float[]> segs=new java.util.ArrayList<>(); // col,top,bottom
            for(int c=0;c<4;c++){
                float colL=boardL+boardW*c/4f, colW=boardW/4f;
                boolean[] darkRow=new boolean[ROWS];
                for(int gy=0;gy<ROWS;gy++){
                    float fy=Y0+(Y1-Y0)*gy/(ROWS-1f); int y=(int)(h*fy);
                    int hits=0,valid=0;
                    for(float sf:sampleFrac){
                        float fx=colL+colW*sf;
                        if(pianoIgnoreL>=0 && fx>=pianoIgnoreL && fx<=pianoIgnoreR
                                && fy>=pianoIgnoreT && fy<=pianoIgnoreB) continue; // A bubble
                        valid++;
                        int col=px.get(Math.max(0,Math.min(w-1,(int)(w*fx))),Math.max(0,Math.min(h-1,y)));
                        int r=(col>>16)&255,g=(col>>8)&255,b=col&255;
                        int mx=Math.max(r,Math.max(g,b)),mn=Math.min(r,Math.min(g,b));
                        if((r+g+b)/3<80 && mx-mn<75) hits++;
                    }
                    darkRow[gy]=valid>=3 && hits>=Math.max(2,(valid*3+4)/5);
                }
                int runStart=-1,gap=0;
                for(int gy=0;gy<=ROWS;gy++){
                    boolean dark=gy<ROWS && darkRow[gy];
                    if(dark){ if(runStart<0) runStart=gy; gap=0; }
                    else if(runStart>=0){
                        gap++;
                        if(gap>1 || gy==ROWS){
                            int runEnd=gy-gap; // last dark row
                            if(runEnd-runStart+1>=4){
                                float top=Y0+(Y1-Y0)*runStart/(ROWS-1f);
                                float bottom=Y0+(Y1-Y0)*runEnd/(ROWS-1f)+(Y1-Y0)/(ROWS-1f);
                                // Exclude top HUD bar and bottom nav bar.
                                if(bottom>=0.17f && top<=0.90f) segs.add(new float[]{c,top,Math.min(1f,bottom)});
                            }
                            runStart=-1; gap=0;
                        }
                    }
                }
            }
            segs.sort((a,b)->Float.compare(b[2],a[2])); // lowest first
            long nowMs=System.currentTimeMillis();
            java.util.HashSet<Long> matched=new java.util.HashSet<>();
            java.util.ArrayList<PianoTrack> queue=new java.util.ArrayList<>();
            for(float[] seg:segs){
                int c=(int)seg[0]; PianoTrack best=null; float bestErr=9f;
                for(PianoTrack t:pianoTracks){
                    if(t.col!=c || matched.contains(t.id)) continue;
                    float dt=Math.max(0f,(nowMs-t.seen)/1000f);
                    float err=Math.abs(seg[2]-(t.bottom+pianoVelocity*dt))
                             +0.6f*Math.abs(seg[1]-(t.top+pianoVelocity*dt));
                    if(err<bestErr){bestErr=err;best=t;}
                }
                PianoTrack t;
                if(best!=null && bestErr<0.22f){
                    t=best;
                    float dt=(nowMs-t.seen)/1000f, delta=seg[2]-t.bottom;
                    if(dt>=0.02f && dt<=0.60f && delta>-0.02f && delta<0.30f){
                        float v=delta/dt;
                        if(v>0.02f && v<4f) pianoVelocity=pianoVelocity*0.65f+v*0.35f;
                    }
                    t.top=seg[1]; t.bottom=seg[2]; t.seen=nowMs;
                } else {
                    t=new PianoTrack(); t.col=c; t.top=seg[1]; t.bottom=seg[2];
                    t.id=nextPianoId++; t.seen=nowMs; pianoTracks.add(t);
                }
                matched.add(t.id); queue.add(t);
            }
            pianoTracks.removeIf(t->nowMs-t.seen>700);
            int n=Math.min(12,queue.size());
            int[] qc=new int[n]; float[] qt=new float[n],qb=new float[n]; long[] qi=new long[n];
            for(int i=0;i<n;i++){ PianoTrack t=queue.get(i); qc[i]=t.col; qt[i]=t.top; qb[i]=t.bottom; qi[i]=t.id; }
            pianoQueueCol=qc; pianoQueueTop=qt; pianoQueueBottom=qb; pianoQueueId=qi; pianoQueueAt=nowMs;
            pianoColumn=n>0?qc[0]:-1; pianoY=n>0?qb[0]:0f; pianoConfidence=n>0?0.9f:0f;
            prevPianoCol=pianoColumn; prevPianoY=pianoY; prevPianoAt=nowMs;
            pianoSpeedLevel=Math.max(0.6f,Math.min(3.2f,0.65f+pianoVelocity*1.15f));
            double left=0,right=0,all=0,pinkN=0,pinkX=0,pinkY=0;
            for(int gy=0;gy<24;gy++) for(int gx=0;gx<36;gx++){
                float fx=0.08f+0.84f*gx/35f, fy=0.18f+0.64f*gy/23f;
                int col=px.get((int)(w*fx),(int)(h*fy));
                int r=(col>>16)&255,g=(col>>8)&255,b=col&255;
                boolean pink=r>165&&b>105&&g<150&&r-g>45;
                boolean hot=r>175&&g>55&&g<165&&b<105&&r-b>85;
                all++; if(pink){pinkN++;pinkX+=fx;pinkY+=fy;}
                if(pink||hot){ if(fx<0.46)left++; else if(fx>0.56)right++; }
            }
            // v12: dark START-menu centre + blue map/sky fractions.
            double dark=0,darkAll=0,blue=0,blueAll=0;
            for(int gy=0;gy<20;gy++) for(int gx=0;gx<28;gx++){
                float fx=0.30f+0.42f*gx/27f, fy=0.12f+0.72f*gy/19f;
                int col=px.get((int)(w*fx),(int)(h*fy));
                int r=(col>>16)&255,g=(col>>8)&255,b=col&255;
                darkAll++; if((r+g+b)/3<48) dark++;
            }
            for(int gy=0;gy<16;gy++) for(int gx=0;gx<32;gx++){
                float fx=0.10f+0.72f*gx/31f, fy=0.06f+0.62f*gy/15f;
                int col=px.get((int)(w*fx),(int)(h*fy));
                int r=(col>>16)&255,g=(col>>8)&255,b=col&255;
                blueAll++; if(b>r+28&&b>g+10&&b>90) blue++;
            }
            cupDarkMenu=(float)(dark/Math.max(1,darkAll));
            cupBlue=(float)(blue/Math.max(1,blueAll));
            double card=0,cardAll=0;
            for(int gy=0;gy<20;gy++) for(int gx=0;gx<20;gx++){
                float fx=0.36f+0.28f*gx/19f, fy=0.14f+0.72f*gy/19f;
                int col=px.get((int)(w*fx),(int)(h*fy));
                int r=(col>>16)&255,g=(col>>8)&255,b=col&255;
                cardAll++; if(r>195&&g>175&&b>140&&r-b>18&&r-g<55) card++;
            }
            cupCard=(float)(card/Math.max(1,cardAll));
            double tot=left+right;
            cupThreatScore=(float)Math.min(1,tot/Math.max(1,all)*18);
            cupThreat=tot<3?0:(float)((right-left)/tot);
            cupPinkScore=(float)Math.min(1,pinkN/Math.max(1,all)*22);
            cupPinkX=pinkN>=2?(float)(pinkX/pinkN):-1f;
            cupPinkY=pinkN>=2?(float)(pinkY/pinkN):-1f;
        }catch(Exception ignored){}
    }
    public static String gameStatusText(){
        return String.format(java.util.Locale.US,"🎹 queue %d tile col %d y %.2f vel %.2f/s speed x%.1f board %.2f-%.2f · ☕ threat %+.2f score %.2f pink %.2f@%.2f,%.2f",
            pianoQueueCol.length,pianoColumn,pianoY,pianoVelocity,pianoSpeedLevel,pianoBoardLeft,pianoBoardRight,cupThreat,cupThreatScore,cupPinkScore,cupPinkX,cupPinkY);
    }
    private void shutdown() {
        running = false; source = "off"; roadConfidence = 0; blockedAhead = false; latestJpegBase64 = null;
        motionScore = 0; frameChange = 0; prevGrid = null; smoothOffset = 0;
        obstacleLeft = obstacleCenter = obstacleRight = 0;
        try { if (display != null) display.release(); } catch (Exception ignored) {}
        try { if (reader != null) reader.close(); } catch (Exception ignored) {}
        try { if (projection != null) projection.stop(); } catch (Exception ignored) {}
        try { if (thread != null) thread.quitSafely(); } catch (Exception ignored) {}
        stopForeground(true); stopSelf();
    }
    @Override public void onDestroy() { shutdown(); super.onDestroy(); }

    public static void stop(Context c) { c.stopService(new Intent(c, VisionService.class)); }
    public static boolean fresh() { return running && System.currentTimeMillis() - lastFrameAt < 2500; }
    public static String statusText() {
        if (!fresh()) return "vision OFF";
        String dir = roadOffset < -0.16f ? "road LEFT" : roadOffset > 0.16f ? "road RIGHT" : "road straight";
        return String.format(java.util.Locale.US,
            "👁 %s · %s %+.2f · obstacle L%.2f C%.2f R%.2f · motion %.3f",
            source, dir, roadOffset, obstacleLeft, obstacleCenter, obstacleRight, motionScore);
    }
}
