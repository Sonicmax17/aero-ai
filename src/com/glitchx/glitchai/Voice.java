package com.glitchx.glitchai;
import android.content.Context;
import android.content.SharedPreferences;
import android.speech.tts.TextToSpeech;
import android.widget.Toast;
import java.util.Locale;
// v11.3 retro old-AI voices. Caleb: "Make the ai voice sound like those
// old voices or old ai voices or like the original type of ai voice"
// Android TTS has no real formant synth, so retro = low/flat pitch +
// slow rate + chunked clauses with silent-utterance pauses between them
// + optional old spelling style (A. I. / O. K. / spelled acronyms).
// Default is now "Male Old Computer" — Caleb: "And make the ai voice
// sound male and old comouter" (migrated once on v11.6 first use).
// Male = pick a male TTS engine voice by name/feature metadata when the
// phone has one (e.g. Google en-us-x-...#male_1-local); if none exists,
// fall back to extra-low pitch so it still sounds male-ish/old.
public class Voice {
    private static TextToSpeech tts; private static boolean ready=false; private static String pending=null;
    public static final String[] RETRO = {"Male Old Computer","Old Computer","Original AI","Retro Robot","2000s TTS","Arcade","Deep Machine"};

    private static SharedPreferences sp(Context c){ return c.getSharedPreferences("glitchai",Context.MODE_PRIVATE); }

    // One-time v11.6 migration: make Male Old Computer the voice Caleb
    // hears, unless he later picks another preset himself.
    private static void ensureDefault(Context c){
        SharedPreferences s=sp(c);
        if(!s.getBoolean("voice_male_migrated_v116",false)){
            s.edit().putBoolean("voice_male_migrated_v116",true).apply();
            setPreset(c,"Male Old Computer");
        }
    }
    public static boolean enabled(Context c){ return sp(c).getBoolean("voice_on",true); }
    // v11.7 Caleb: "remove the text that shows up when it talks cuz it
    // blocks the screen a little". Voice text overlay (toasts that
    // duplicate speech / narration / status chatter) is OFF by default.
    // Critical errors and instructions still show, and if the voice is
    // muted the text shows again so Caleb still gets feedback.
    public static boolean showText(Context c){ return sp(c).getBoolean("show_voice_text",false); }
    public static boolean toggleShowText(Context c){
        boolean next=!showText(c);
        sp(c).edit().putBoolean("show_voice_text",next).apply();
        return next;
    }
    // Toast that duplicates talking/status: suppressed while voice is on
    // and Show voice text is OFF (the default).
    public static void toast(Context c,String msg,boolean longDur){
        if(c==null||msg==null) return;
        if(!showText(c)&&enabled(c)) return;
        Toast.makeText(c,msg,longDur?Toast.LENGTH_LONG:Toast.LENGTH_SHORT).show();
    }
    private static volatile long speakingUntil=0;
    public static boolean isSpeaking(){
        try{ if(tts!=null&&ready&&tts.isSpeaking()) return true; }catch(Exception ignored){}
        return System.currentTimeMillis()<speakingUntil;
    }
    public static String preset(Context c){ ensureDefault(c); return sp(c).getString("voice_preset","Male Old Computer"); }
    public static boolean spellingStyle(Context c){ return sp(c).getBoolean("voice_spelling_style",true); }
    public static boolean isRetro(String name){
        for(String r:RETRO) if(r.equals(name)) return true;
        return false;
    }
    public static String describe(Context c){
        ensureDefault(c);
        SharedPreferences s=sp(c);
        return (enabled(c)?"🔊 Voice ON":"🔇 Voice muted")+" · "+preset(c)
            +(isRetro(preset(c))?" (retro)":"")
            +" · pitch "+s.getFloat("voice_pitch",0.55f)
            +" · speed "+s.getFloat("voice_rate",0.82f)
            +" · pause "+s.getInt("voice_pause_ms",280)+"ms"
            +" · old spelling "+(spellingStyle(c)?"ON":"OFF")
            +" · voice text "+(showText(c)?"ON (overlay shown)":"OFF (no text overlay)")
            +" · "+s.getString("voice_lang","en-US")
            +engineVoiceText(c);
    }
    // Which real TTS engine voice got picked (shown in Settings so Caleb
    // can see if a true male voice was found or pitch fallback is used).
    public static String engineVoiceText(Context c){
        SharedPreferences s=sp(c);
        if(!"Male Old Computer".equals(preset(c))) return "";
        String name=s.getString("voice_engine_voice","");
        if(name.isEmpty()) return " · male voice: checking on first speak/test";
        if(s.getBoolean("voice_male_found",false)) return " · male TTS voice: "+name;
        return " · no male TTS voice on this phone, low-pitch fallback ("+name+")";
    }
    public static void setPreset(Context c,String name){
        SharedPreferences s=sp(c);
        String lang=s.getString("voice_lang","en-US"); // keep ES/EN choice
        SharedPreferences.Editor e=s.edit();
        e.putString("voice_preset",name).putBoolean("voice_on",true)
         .putBoolean("voice_male_migrated_v116",true);
        // name, pitch, rate, pause-between-chunks ms, words-per-chunk
        if(name.equals("Male Old Computer"))e.putFloat("voice_pitch",0.42f).putFloat("voice_rate",0.80f).putInt("voice_pause_ms",300).putInt("voice_chunk_words",3).putString("voice_lang",lang);
        else if(name.equals("Original AI"))      e.putFloat("voice_pitch",0.72f).putFloat("voice_rate",0.88f).putInt("voice_pause_ms",180).putInt("voice_chunk_words",4).putString("voice_lang",lang);
        else if(name.equals("Old Computer"))e.putFloat("voice_pitch",0.55f).putFloat("voice_rate",0.82f).putInt("voice_pause_ms",280).putInt("voice_chunk_words",3).putString("voice_lang",lang);
        else if(name.equals("Retro Robot")) e.putFloat("voice_pitch",0.45f).putFloat("voice_rate",0.90f).putInt("voice_pause_ms",130).putInt("voice_chunk_words",3).putString("voice_lang",lang);
        else if(name.equals("2000s TTS"))   e.putFloat("voice_pitch",0.90f).putFloat("voice_rate",0.95f).putInt("voice_pause_ms",90).putInt("voice_chunk_words",6).putString("voice_lang",lang);
        else if(name.equals("Arcade"))      e.putFloat("voice_pitch",1.35f).putFloat("voice_rate",1.12f).putInt("voice_pause_ms",60).putInt("voice_chunk_words",5).putString("voice_lang",lang);
        else if(name.equals("Deep Machine"))e.putFloat("voice_pitch",0.38f).putFloat("voice_rate",0.78f).putInt("voice_pause_ms",320).putInt("voice_chunk_words",3).putString("voice_lang",lang);
        else if(name.equals("Robot")) e.putFloat("voice_pitch",0.65f).putFloat("voice_rate",0.92f).putInt("voice_pause_ms",60).putInt("voice_chunk_words",99).putString("voice_lang",lang);
        else if(name.equals("Deep"))  e.putFloat("voice_pitch",0.55f).putFloat("voice_rate",0.90f).putInt("voice_pause_ms",60).putInt("voice_chunk_words",99).putString("voice_lang",lang);
        else if(name.equals("Fast"))  e.putFloat("voice_pitch",1.15f).putFloat("voice_rate",1.28f).putInt("voice_pause_ms",0).putInt("voice_chunk_words",99).putString("voice_lang",lang);
        else if(name.equals("Spanish")) e.putFloat("voice_pitch",0.72f).putFloat("voice_rate",0.88f).putInt("voice_pause_ms",180).putInt("voice_chunk_words",4).putString("voice_lang","es-MX");
        else e.putFloat("voice_pitch",1f).putFloat("voice_rate",1f).putInt("voice_pause_ms",0).putInt("voice_chunk_words",99).putString("voice_lang",lang);
        e.apply(); apply(c);
    }
    public static String cycleRetro(Context c){
        String cur=preset(c); int i=0;
        for(int k=0;k<RETRO.length;k++) if(RETRO[k].equals(cur)) i=k+1;
        String next=RETRO[i%RETRO.length];
        setPreset(c,next);
        return next;
    }
    public static void setLanguage(Context c,boolean spanish){
        sp(c).edit().putString("voice_lang",spanish?"es-MX":"en-US").putBoolean("voice_on",true).apply();
        apply(c);
    }
    public static boolean toggleSpellingStyle(Context c){
        boolean next=!spellingStyle(c);
        sp(c).edit().putBoolean("voice_spelling_style",next).apply();
        return next;
    }
    public static void toggle(Context c){
        boolean next=!enabled(c);
        sp(c).edit().putBoolean("voice_on",next).apply();
        if(!next && tts!=null) tts.stop();
        if(next) speak(c,"Voice on. I can talk back now.");
    }
    public static void adjust(Context c,float pitchDelta,float rateDelta){
        SharedPreferences s=sp(c);
        float p=Math.max(0.3f,Math.min(1.8f,s.getFloat("voice_pitch",0.55f)+pitchDelta));
        float r=Math.max(0.5f,Math.min(1.8f,s.getFloat("voice_rate",0.82f)+rateDelta));
        s.edit().putFloat("voice_pitch",p).putFloat("voice_rate",r).putString("voice_preset","Custom").apply(); apply(c);
    }
    private static void apply(Context c){
        if(tts==null||!ready) return;
        SharedPreferences s=sp(c);
        String lang=s.getString("voice_lang","en-US");
        Locale loc=lang.startsWith("es")?new Locale("es","MX"):Locale.US;
        int res=tts.setLanguage(loc);
        if(res==TextToSpeech.LANG_MISSING_DATA||res==TextToSpeech.LANG_NOT_SUPPORTED){ tts.setLanguage(Locale.US); loc=Locale.US; }
        selectEngineVoice(c,loc);
        tts.setPitch(s.getFloat("voice_pitch",0.42f));
        tts.setSpeechRate(s.getFloat("voice_rate",0.80f));
    }
    // v11.6: for Male Old Computer, choose a male engine voice by
    // name/feature metadata. Careful: "female" contains "male", so
    // female voices are excluded first. Other presets go back to the
    // engine default voice so the male pick does not stick to them.
    private static String lastVoiceKey="";
    private static void selectEngineVoice(Context c,Locale loc){
        try{
            boolean wantMale="Male Old Computer".equals(preset(c));
            String key=(wantMale?"male:":"default:")+loc.toLanguageTag();
            if(key.equals(lastVoiceKey)) return;
            if(!wantMale){
                android.speech.tts.Voice def=tts.getDefaultVoice();
                if(def!=null) tts.setVoice(def);
                lastVoiceKey=key; return;
            }
            android.speech.tts.Voice best=null; int bestScore=-1;
            java.util.Set<android.speech.tts.Voice> voices=tts.getVoices();
            if(voices!=null) for(android.speech.tts.Voice v:voices){
                if(v==null||v.getName()==null) continue;
                String name=v.getName().toLowerCase(Locale.US);
                java.util.Set<String> feats=v.getFeatures();
                String feat=feats==null?"":feats.toString().toLowerCase(Locale.US);
                boolean female=name.contains("female")||feat.contains("female");
                boolean male=!female&&(name.contains("#male")||name.contains("_male")
                    ||name.contains("-male")||name.contains(" male")||name.startsWith("male")
                    ||feat.contains("male")||feat.contains("gender=male"));
                if(!male) continue;
                int score=20;
                Locale vl=v.getLocale();
                if(vl!=null&&loc.getLanguage().equals(vl.getLanguage())) score+=10;
                if(vl!=null&&loc.getCountry().equals(vl.getCountry())) score+=3;
                if(!v.isNetworkConnectionRequired()) score+=2; // offline voice first
                score+=Math.min(5,v.getQuality()/100);
                if(score>bestScore){ bestScore=score; best=v; }
            }
            SharedPreferences s=sp(c);
            if(best!=null&&tts.setVoice(best)==TextToSpeech.SUCCESS){
                s.edit().putString("voice_engine_voice",best.getName())
                        .putBoolean("voice_male_found",true).apply();
            } else {
                // No male voice on this phone: keep default voice, the
                // preset's extra-low pitch 0.42 does the male/old work.
                android.speech.tts.Voice def=tts.getDefaultVoice();
                if(def!=null) tts.setVoice(def);
                s.edit().putString("voice_engine_voice",def==null?"default":def.getName())
                        .putBoolean("voice_male_found",false).apply();
            }
            lastVoiceKey=key;
        }catch(Exception ignored){ /* TTS engines vary; pitch fallback still applies */ }
    }
    // Old spelling style: acronyms letter-by-letter, like early TTS.
    private static String oldSpelling(String text){
        return text.replaceAll("\\bAI\\b","A. I.")
                   .replaceAll("\\bOK\\b","O. K.")
                   .replaceAll("\\bTTS\\b","T. T. S.")
                   .replaceAll("\\bSTOP\\b","stop");
    }
    public static void speak(Context c,String text){
        if(c==null||text==null||!enabled(c)) return;
        ensureDefault(c);
        String clean=text.replaceAll("[^\\p{L}\\p{N} .,!?¡¿'’\\-:%/]"," ").replaceAll("\\s+"," ").trim();
        if(clean.length()>300) clean=clean.substring(0,300);
        if(clean.isEmpty()) return;
        if(spellingStyle(c)&&isRetro(preset(c))) clean=oldSpelling(clean);
        final Context app=c.getApplicationContext(); final String msg=clean;
        // Rough speaking window (chunked retro delivery is slow) so the
        // driving status pill can hide/minimise while Aero AI talks.
        speakingUntil=System.currentTimeMillis()+600L+clean.length()*95L;
        if(tts==null){
            pending=msg;
            tts=new TextToSpeech(app,status->{ ready=status==TextToSpeech.SUCCESS; apply(app);
                if(ready&&pending!=null){ speakNow(app,pending); pending=null; }});
        } else if(ready){ apply(app); speakNow(app,msg); }
        else pending=msg;
    }
    // Chunked delivery: short word groups separated by real silence,
    // which is what makes it sound like an old/original AI voice.
    private static void speakNow(Context app,String msg){
        SharedPreferences s=sp(app);
        int pause=s.getInt("voice_pause_ms",280);
        int chunkWords=s.getInt("voice_chunk_words",3);
        if(pause<=0||chunkWords>=99){ tts.speak(msg,TextToSpeech.QUEUE_FLUSH,null,"glitchai"); return; }
        String[] sentences=msg.split("(?<=[.!?])\\s+");
        boolean first=true; int n=0;
        for(String sentence:sentences){
            String[] words=sentence.trim().split("\\s+");
            StringBuilder chunk=new StringBuilder(); int count=0;
            for(String w:words){
                if(chunk.length()>0) chunk.append(' ');
                chunk.append(w); count++;
                if(count>=chunkWords){
                    queueChunk(chunk.toString(),first,pause,n++); first=false;
                    chunk.setLength(0); count=0;
                }
            }
            if(chunk.length()>0){ queueChunk(chunk.toString(),first,pause,n++); first=false; }
        }
    }
    private static void queueChunk(String chunk,boolean first,int pause,int n){
        tts.speak(chunk,first?TextToSpeech.QUEUE_FLUSH:TextToSpeech.QUEUE_ADD,null,"glitchai"+n);
        if(pause>0) tts.playSilentUtterance(pause,TextToSpeech.QUEUE_ADD,"pause"+n);
    }
}
