package com.glitchx.glitchai;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.StatFs;
import android.app.*;
import android.content.Intent;
import com.google.ai.edge.litertlm.*;
import java.util.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;

/** Offline on-phone AI: LiteRT-LM runtime bundled, model downloaded opt-in.
 *  v2.4 fix: old MediaPipe tasks-genai runtime only understood SentencePiece
 *  tokenizers (Gemma family). Qwen3/SmolLM2 use BPE tokenizers, so Test failed
 *  with "SentencePiece tokenizer is not found in the model" even though the
 *  download was fine. LiteRT-LM (Google's successor runtime) reads the BPE
 *  tokenizer inside .litertlm bundles, so BOTH models below are options and
 *  an already-downloaded Qwen3 does not need re-downloading or deleting. */
public class OfflineAi {
    public static class Model {
        public final String id, name, file, url, info; public final long bytes;
        Model(String id,String name,String file,String url,long bytes,String info){
            this.id=id;this.name=name;this.file=file;this.url=url;this.bytes=bytes;this.info=info;}
    }
    public static final Model[] MODELS = {
        new Model("smollm2-360m","\u2b50 SmolLM2 360M — RECOMMENDED, smallest/fastest",
            "SmolLM2_360M_instruct.litertlm",
            "https://huggingface.co/litert-community/SmolLM2-360M-Instruct/resolve/main/SmolLM2_360M_instruct.litertlm",
            373719040L,"374 MB download \u00b7 Apache-2.0 \u00b7 ungated official LiteRT build \u00b7 ~0.6-1 GB RAM \u00b7 fastest on A58, simpler answers \u00b7 text only"),
        new Model("qwen3-0.6b","🧠 Qwen3 0.6B — SMARTER, v12.3 FIXED",
            "Qwen3-0.6B_dynamic_wi4b32_afp32.litertlm",
            "https://huggingface.co/litert-community/Qwen3-0.6B/resolve/main/Qwen3-0.6B_dynamic_wi4b32_afp32.litertlm",
            343490560L,"343 MB download \u00b7 Apache-2.0 \u00b7 ungated \u00b7 needs LiteRT-LM 0.18+ CPU / 0.19+ GPU — v12.3 bundles 0.19.0 \u00b7 thinking OFF for fast direct plans \u00b7 heavier RAM than SmolLM2 \u00b7 text only, cannot see screen"),
    };
    public interface Progress { void on(String text); }
    private static volatile boolean cancel = false;
    public static volatile boolean downloading=false;
    public static volatile long dlDone=0, dlTotal=0, dlSpeedBps=0, dlEtaSec=-1;
    public static volatile String dlStatus="";
    public static volatile String dlModelId="", dlModelName="";
    public static String speedText(long bps){ if(bps<=0) return "— MB/s"; return String.format("%.1f MB/s", bps/1048576.0); }
    public static String etaText(long sec){ if(sec<0) return "—"; if(sec<60) return sec+"s"; if(sec<3600) return (sec/60)+"m "+(sec%60)+"s"; return (sec/3600)+"h "+((sec%3600)/60)+"m"; }
    private static void notifyDl(Context c,String title,String text,int pct,boolean ongoing){
        try{
            NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
            if(android.os.Build.VERSION.SDK_INT>=26)
                nm.createNotificationChannel(new NotificationChannel("glitchai_download","Offline AI download",NotificationManager.IMPORTANCE_LOW));
            Intent open=new Intent(c,MainActivity.class); open.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
            PendingIntent pi=PendingIntent.getActivity(c,7,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
            Notification.Builder b=android.os.Build.VERSION.SDK_INT>=26
                ? new Notification.Builder(c,"glitchai_download") : new Notification.Builder(c);
            b.setSmallIcon(android.R.drawable.stat_sys_download).setContentTitle(title).setContentText(text)
             .setContentIntent(pi).setOngoing(ongoing).setOnlyAlertOnce(true);
            if(pct>=0) b.setProgress(100,pct,false);
            nm.notify(42,b.build());
        }catch(Exception ignored){}
    }
    private static Engine engine = null;
    private static Conversation conversation = null;
    private static String engineModelId = null;

    public static Model byId(String id){ for(Model m:MODELS) if(m.id.equals(id)) return m; return MODELS[0]; }
    public static Model selected(Context c){
        return byId(c.getSharedPreferences("glitchai",Context.MODE_PRIVATE).getString("offline_model","smollm2-360m")); }
    public static File dir(Context c){ File d=new File(c.getFilesDir(),"offline-models"); if(!d.exists()) d.mkdirs(); return d; }
    public static File file(Context c,Model m){ return new File(dir(c),m.file); }
    public static File partFile(Context c,Model m){ return new File(dir(c),m.file+".part"); }
    public static boolean installed(Context c,Model m){ File f=file(c,m); return f.exists() && f.length()>m.bytes*0.95; }
    public static long freeBytes(Context c){ try{ StatFs s=new StatFs(c.getFilesDir().getAbsolutePath()); return s.getAvailableBytes(); }catch(Exception e){ return 0; } }
    public static String mb(long b){ return String.format("%.0f MB", b/1048576.0); }
    public static String status(Context c){
        Model m=selected(c); File f=file(c,m), p=partFile(c,m);
        if(installed(c,m)) return "Offline AI: "+m.name+"\nINSTALLED ("+mb(f.length())+") · runs on-phone, no internet/key. Tap Test offline AI.";
        if(p.exists()&&p.length()>0) return "Offline AI: "+m.name+"\nPARTIAL download "+mb(p.length())+" / "+mb(m.bytes)+" — tap Download to resume.";
        return "Offline AI: "+m.name+"\nNot downloaded yet. One-tap download "+mb(m.bytes)+" on Wi-Fi, then it works offline. Free storage: "+mb(freeBytes(c))+".";
    }
    public static void cancelDownload(){ cancel=true; }
    public static void delete(Context c,Model m){
        closeEngine(); file(c,m).delete(); partFile(c,m).delete();
    }
    /** Opt-in download with Range resume. Runs on caller thread. */
    public static String download(Context c,Model m,Progress prog){
        cancel=false; downloading=true; dlModelId=m.id; dlModelName=m.name; dlTotal=m.bytes; dlDone=0; dlSpeedBps=0; dlEtaSec=-1; dlStatus="Starting";
        try{ return downloadInner(c,m,prog); } finally { downloading=false; dlSpeedBps=0; dlModelId=""; dlModelName=""; }
    }
    private static String downloadInner(Context c,Model m,Progress prog){
        long need=m.bytes+200L*1048576L;
        if(freeBytes(c)<need) return "Not enough free storage: need about "+mb(need)+", free "+mb(freeBytes(c))+". Free space first.";
        File part=partFile(c,m); long have=part.exists()?part.length():0;
        if(have>=m.bytes) have=0;
        try{
            HttpURLConnection con=(HttpURLConnection)new URL(m.url).openConnection();
            con.setConnectTimeout(30000); con.setReadTimeout(60000);
            con.setRequestProperty("User-Agent","Aero AI-Agent/2.5 (Android; offline model download)");
            if(have>0) con.setRequestProperty("Range","bytes="+have+"-");
            int code=con.getResponseCode();
            if(code==401||code==403) return "Download blocked ("+code+"). Check Wi-Fi and try again — both Aero AI models are ungated, no account needed.";
            if(code!=200&&code!=206) return "Download failed: HTTP "+code+". Check Wi-Fi and try again (resume keeps progress).";
            boolean append=(code==206&&have>0);
            if(!append) have=0;
            long total=m.bytes;
            try(InputStream in=con.getInputStream(); FileOutputStream out=new FileOutputStream(part,append)){
                byte[] buf=new byte[131072]; long done=have; long last=0; int n;
                long t0=System.currentTimeMillis(); long done0=have; long lastNotify=0;
                dlDone=done; notifyDl(c,"Downloading offline AI",mb(done)+" / "+mb(total), (int)(done*100/total), true);
                while((n=in.read(buf))>0){
                    if(cancel){ out.flush(); dlDone=done; dlStatus="Paused";
                        notifyDl(c,"Offline AI download paused",mb(done)+" / "+mb(total)+" — open Aero AI to resume",(int)(done*100/total),false);
                        return "Paused at "+mb(done)+" / "+mb(total)+" ("+(done*100/total)+"%). Tap Resume to continue."; }
                    out.write(buf,0,n); done+=n; dlDone=done;
                    long now=System.currentTimeMillis();
                    if(done-last>1048576L || now-lastNotify>1000){
                        last=done; lastNotify=now;
                        long elapsed=Math.max(1,now-t0);
                        dlSpeedBps=(done-done0)*1000/elapsed;
                        dlEtaSec=dlSpeedBps>0?(total-done)/dlSpeedBps:-1;
                        int pct=(int)(done*100/total); dlStatus="Downloading "+pct+"%";
                        notifyDl(c,"Downloading offline AI "+pct+"%",
                            mb(done)+" / "+mb(total)+" · "+speedText(dlSpeedBps)+" · "+etaText(dlEtaSec)+" left",pct,true);
                        if(prog!=null) prog.on(dlStatus);
                    }
                }
                out.flush();
            }
            if(part.length()<m.bytes*0.95) return "Download incomplete ("+mb(part.length())+"). Tap Download to resume.";
            File dest=file(c,m); if(dest.exists()) dest.delete();
            if(!part.renameTo(dest)) return "Downloaded but could not install file. Free storage and retry.";
            c.getSharedPreferences("glitchai",Context.MODE_PRIVATE).edit()
                .putString("offline_model",m.id).putBoolean("offline_ai_ready",true).apply();
            dlDone=dest.length(); dlEtaSec=0; notifyDl(c,"Offline AI downloaded ✅",m.name+" ready — tap Test in Aero AI",100,false);
            return "✅ Offline AI downloaded: "+m.name+" ("+mb(dest.length())+"). Now tap Test offline AI — no internet needed after this.";
        }catch(Exception e){
            return "Download error: "+e.getMessage()+"\nProgress kept — tap Download to resume on Wi-Fi.";
        }
    }
    public static synchronized void closeEngine(){
        try{ if(conversation!=null) conversation.close(); }catch(Exception ignored){}
        try{ if(engine!=null) engine.close(); }catch(Exception ignored){}
        conversation=null; engine=null; engineModelId=null;
    }
    /** Plain-language error category, no raw stack trace in main UI. */
    public static String friendlyError(Throwable t){
        String m=String.valueOf(t==null?"":t.getMessage());
        String low=m.toLowerCase();
        String detail="\n(Reason: "+(t==null?"unknown":t.getClass().getSimpleName())
            +(m.isEmpty()||"null".equals(m)?"":": "+(m.length()>160?m.substring(0,160)+"…":m))+")";
        if(m.contains("SentencePiece")||m.contains("tokenizer"))
            return "Category: tokenizer/engine mismatch. This model file does not match the engine. Try the other model card (SmolLM2 / Qwen3), no need to delete first."+detail;
        if(low.contains("memory")||m.contains("OOM")||low.contains("alloc")||low.contains("out of"))
            return "Category: not enough free RAM. Close FlexicX and other apps, wait 10 seconds, tap Test again. SmolLM2 uses less RAM than Qwen3. v2.5 already loads lighter (512 context, 2 threads, retry 256/1)."+detail;
        if(m.contains("UnsatisfiedLink")||m.contains("dlopen")||low.contains("native"))
            return "Category: engine library could not load on this phone. Local planner + barrier vision still work; screenshot this for Atlas."+detail;
        if(low.contains("no such file")||low.contains("not found")||low.contains("corrupt")||low.contains("invalid"))
            return "Category: model file problem (missing/corrupt/invalid). Delete that model on its card, download again on Wi-Fi, then Test."+detail;
        return "Category: model could not start (unknown). Close other apps to free RAM, tap Test again, or try SmolLM2 card — it is lighter. Local planner + barrier vision still work."+detail;
    }
    public static long availRamMb(Context c){
        try{ ActivityManager am=(ActivityManager)c.getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi=new ActivityManager.MemoryInfo(); am.getMemoryInfo(mi);
            return mi.availMem/1048576L; }catch(Exception e){ return -1; }
    }
    public static boolean lowRam(Context c){
        try{ ActivityManager am=(ActivityManager)c.getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi=new ActivityManager.MemoryInfo(); am.getMemoryInfo(mi);
            return mi.lowMemory; }catch(Exception e){ return false; }
    }
    /** Real on-phone inference via LiteRT-LM. Caller thread (slow).
     *  v2.5 RAM-light load: 512 context, 2 CPU threads; one automatic retry
     *  at 256 context / 1 thread if first load fails. */
    public static synchronized String generate(Context c,String prompt){
        Model m=selected(c);
        if(!installed(c,m)) return "Offline model not downloaded yet. Offline AI page: tap Download on the "+m.name+" card (Wi-Fi). SmolLM2 and Qwen3 cards are both on that page.";
        File f=file(c,m);
        if(f.length()<m.bytes*0.95) return "Category: model file incomplete ("+mb(f.length())+" / "+mb(m.bytes)+"). Delete it and download again on Wi-Fi.";
        long avail=availRamMb(c);
        long needMb=m.id.startsWith("smollm")?450:550; // v12.3: try-load gate; old 850 hard-blocked Qwen3 on A58
        if(lowRam(c)||(avail>=0&&avail<needMb))
            return "Category: not enough free RAM right now ("+(avail>=0?avail+" MB free":"low-memory flag")
                +", need about "+needMb+" MB for "+m.name+"). Close FlexicX and other apps, wait 10 seconds, tap Test again."
                +(m.id.startsWith("qwen")?" SmolLM2 card uses less RAM.":"");
        try{ return attemptGenerate(c,m,prompt,512,2); }
        catch(Throwable first){
            closeEngine();
            try{ Thread.sleep(800); }catch(Exception ignored){}
            System.gc();
            try{ return attemptGenerate(c,m,prompt,384,1); }
            catch(Throwable second){
                closeEngine();
                // v12.3: Qwen3 fail -> automatic SmolLM2 fallback if downloaded.
                if(m.id.startsWith("qwen") && installed(c,MODELS[0])){
                    try{ return "[Qwen3 failed, SmolLM2 fallback] "+attemptGenerate(c,MODELS[0],prompt,384,1); }
                    catch(Throwable third){ closeEngine(); }
                }
                return friendlyError(second)+"\nFree RAM before load: "+(avail>=0?avail+" MB":"unknown")
                    +". Tried 512/2 threads, retry 384/1, LiteRT-LM 0.19.0."
                    +(m.id.startsWith("qwen")?" Delete Qwen3 card + re-download only if file corrupt; SmolLM2 card is lighter fallback.":"");
            }
        }
    }
    private static String attemptGenerate(Context c,Model m,String prompt,int contextTokens,int threads) throws Throwable {
        if(engine==null||!m.id.equals(engineModelId)){
            closeEngine();
            EngineConfig cfg=new EngineConfig(file(c,m).getAbsolutePath(),
                new Backend.CPU(threads,null), null, null, contextTokens, null,
                c.getCacheDir().getAbsolutePath());
            engine=new Engine(cfg);
            engine.initialize();
            engineModelId=m.id;
        }
        // v12.3: FRESH conversation every call. Reusing one conversation
        // filled the 512-token context with planner history until Qwen3
        // failed/slowed. Thinking OFF (Qwen3 hybrid reasoning) = fast,
        // direct one-word driving plans, no <think> chain to strip.
        boolean qwen=m.id.startsWith("qwen");
        ConversationConfig cc=new ConversationConfig(
            Contents.Companion.of("You are Aero AI, Caleb's offline phone helper. Be short and clear. "
                +"For driving/game commands reply with ONE action word only from: cruise, careful, curve, explore, fast, brake, reverse, repair, left, right, straight, stop. "
                +"Pick the safest action from the vision numbers. Never ask for passwords or codes."),
            Collections.emptyList(), Collections.emptyList(),
            qwen?new SamplerConfig(20,0.95,0.6,0):new SamplerConfig(40,0.95,0.7,0),
            false, Collections.emptyList(), Collections.emptyMap(), null,
            true, 128, new ThinkingConfig(false,0), false, null, null, null);
        Conversation conv=engine.createConversation(cc);
        try{
            Message reply=conv.sendMessage(prompt, Collections.emptyMap());
            StringBuilder out=new StringBuilder();
            if(reply!=null && reply.getContents()!=null)
                for(Content part: reply.getContents().getContents())
                    if(part instanceof Content.Text) out.append(((Content.Text)part).getText());
            String text=out.toString().trim();
            text=text.replaceAll("(?s)<think>.*?</think>","").trim();
            if(text.isEmpty()) return "(offline model gave empty reply — try a shorter prompt)";
            return text;
        } finally { try{ conv.close(); }catch(Exception ignored){} }
    }
    public static String catalogText(){
        StringBuilder s=new StringBuilder();
        s.append("OFFLINE AI — BOTH MODELS ARE OPTIONS (Oppo A58)\n\n");
        for(Model m:MODELS) s.append("\u2022 ").append(m.name).append("\n  ").append(m.info).append("\n  Source: ").append(m.url).append("\n\n");
        s.append("Keeping both downloaded uses about 717 MB total. Switch anytime on the model cards / Choose model; delete one only if you want storage back.\n\n")
         .append("Why v2.3 Test failed: the old MediaPipe engine only understood SentencePiece tokenizers (Gemma). Qwen3 and SmolLM2 use BPE tokenizers, so it said 'SentencePiece tokenizer is not found' — the download was fine. v2.4+ uses LiteRT-LM, Google's newer runtime, which reads both models' tokenizers. Already-downloaded Qwen3 stays, no re-download.\n\n")
         .append("Gemma 3 1B/270M would fit the old engine (SentencePiece) but downloads are license-gated on Hugging Face (401 without accepting the Gemma license), so it is not the default.\n\n")
         .append("v12.3 root cause: current Qwen3 dynamic INT4 file needs LiteRT-LM 0.18+ on CPU / 0.19+ on GPU (model card), Aero bundled 0.13.1, so Qwen3 could not load while SmolLM2 could. v12.3 bundles LiteRT-LM 0.19.0, thinking OFF, fresh conversation per plan, SmolLM2 auto-fallback.\n\nVision: these small text models cannot see FlexicX. Barrier vision stays on-phone local vision; screen-seeing needs cloud vision model or Ollama vision on HP.\n")
         .append("Stronger offline: Ollama on HP laptop over Wi-Fi, phone sends text only, no cloud.");
        return s.toString();
    }
}
