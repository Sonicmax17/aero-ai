package com.glitchx.glitchai;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

// Actual AI model connector (v2.1 local-first). OpenAI-compatible chat-completions so one
// code path covers Llama (Groq / OpenRouter / Together), OpenAI, Gemini's
// OpenAI-compatible endpoint, and Ollama on Caleb's HP laptop over Wi-Fi
// (Ollama serves /v1/chat/completions). API key lives ONLY in this phone's
// SharedPreferences, entered in-app, never in chat, never logged.
// No key / Local preset = offline rule brain, nothing leaves the phone.
// Screen frames are sent ONLY when vision-to-model consent toggle is ON.
public class AiClient {
    public interface Callback { void onResult(String text, String error); }

    // Presets: name, endpoint, default model, needsKey, note
    public static final String[][] PRESETS = {
        {"LOCAL offline brain (default)", "", "", "nokey",
         "LOCAL: no model download, no cost, nothing leaves phone. Offline planner + on-phone road/barrier vision. This is the default."},
        {"Llama API (Groq)", "https://api.groq.com/openai/v1/chat/completions",
         "meta-llama/llama-4-scout-17b-16e-instruct", "key",
         "Fast Llama API. Vision Llama model where available on your account; if model name errors, edit it to one your provider lists."},
        {"Llama API (OpenRouter)", "https://openrouter.ai/api/v1/chat/completions",
         "meta-llama/llama-3.3-70b-instruct", "key",
         "Many Llama models; pick a vision Llama (e.g. llama-3.2-90b-vision) for screen seeing if your account has it."},
        {"Llama API (Together)", "https://api.together.xyz/v1/chat/completions",
         "meta-llama/Llama-3.3-70B-Instruct-Turbo", "key",
         "Llama models via Together; vision models listed separately on your account."},
        {"LOCAL Ollama on my HP (Wi-Fi)", "http://192.168.1.10:11434/v1/chat/completions",
         "llama3.2", "nokey",
         "Free local Llama on your HP laptop: install Ollama, run: ollama pull llama3.2, set OLLAMA_HOST=0.0.0.0, same Wi-Fi, edit IP to your HP address. Vision: ollama pull llama3.2-vision (needs a decent GPU/RAM, slow on laptop)."},
        {"OpenAI", "https://api.openai.com/v1/chat/completions",
         "gpt-4o-mini", "key", "Vision-capable mini model, pay-per-use."},
        {"CLOUD Gemini API (optional)", "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions",
         "gemini-2.0-flash", "key", "Gemini OpenAI-compatible endpoint, vision capable."},
    };

    public static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("glitchai", Context.MODE_PRIVATE);
    }

    // v2.1 local-first: first launch (or upgrade with no explicit mode choice)
    // defaults to LOCAL and Screen->cloud OFF. Choosing a cloud preset in
    // settings is the only way cloud turns on; consent stays separate.
    public static void ensureLocalDefault(Context c) {
        SharedPreferences sp = prefs(c);
        if (!sp.getBoolean("ai_mode_chosen", false)) {
            sp.edit().putString("ai_preset", "LOCAL offline brain (default)")
                .putString("ai_endpoint", "").putString("ai_model", "")
                .putBoolean("ai_needs_key", false)
                .putBoolean("ai_vision_consent", false)
                .putBoolean("local_first", true).apply();
        }
    }
    public static boolean isLocal(Context c) {
        SharedPreferences sp = prefs(c);
        String preset = sp.getString("ai_preset", "LOCAL offline brain (default)");
        String ep = sp.getString("ai_endpoint", "");
        return preset.startsWith("LOCAL") || ep == null || ep.trim().isEmpty()
            || ep.contains("192.168.") || ep.contains("10.0.") || ep.contains("localhost");
    }
    public static String modeBadge(Context c) {
        if (isLocal(c)) return "LOCAL";
        return prefs(c).getBoolean("ai_vision_consent", false) ? "CLOUD + SCREEN" : "CLOUD (text)";
    }
    public static boolean hasModel(Context c) {
        SharedPreferences sp = prefs(c);
        String ep = sp.getString("ai_endpoint", "");
        if (ep == null || ep.trim().isEmpty()) return false;
        boolean needsKey = sp.getBoolean("ai_needs_key", true);
        String key = sp.getString("api_key", "");
        return !needsKey || (key != null && !key.trim().isEmpty());
    }
    public static String describe(Context c) {
        SharedPreferences sp = prefs(c);
        String name = sp.getString("ai_preset", "LOCAL offline brain (default)");
        String model = sp.getString("ai_model", "");
        return name + (model == null || model.isEmpty() ? "" : " · " + model)
            + (hasModel(c) ? " · ready" : " · not set up");
    }

    private static final String SYSTEM =
        "You are Aero AI, a phone agent for Caleb (13). Reply with ONLY a JSON object, no markdown: "
        + "{\"say\":\"short friendly reply\",\"actions\":[ ... ]}. "
        + "Allowed actions: {\"type\":\"tap\",\"x\":0.5,\"y\":0.5} fractions of screen, "
        + "{\"type\":\"tap_text\",\"text\":\"Play\"}, {\"type\":\"hold\",\"x\":0.92,\"y\":0.78,\"ms\":2000}, "
        + "{\"type\":\"swipe\",\"x\":0.2,\"y\":0.8,\"x2\":0.2,\"y2\":0.6,\"ms\":600}, "
        + "{\"type\":\"type\",\"text\":\"hello\"}, {\"type\":\"open\",\"app\":\"Roblox\"}, "
        + "{\"type\":\"wait\",\"ms\":1000}, {\"type\":\"home\"}, {\"type\":\"back\"}, "
        + "{\"type\":\"drive\",\"mode\":\"cruise|fast|crash|stop\",\"steer\":-1..1,\"throttle\":0..1}, "
        + "{\"type\":\"brake\"}, {\"type\":\"reverse\"}, {\"type\":\"reset_car\"}, {\"type\":\"stop\"}. "
        + "FlexicX layout: steering LEFT side, gas/brake/reverse pedals RIGHT side; forward = hold gas. "
        + "NEVER passwords, codes, banking, purchases, deletes, sending messages. Max 8 actions. "
        + "If a screenshot is attached, use what you SEE on screen to choose actions.";

    public static void ask(Context ctx, String userText, boolean includeFrame, Callback cb) {
        final Context app = ctx.getApplicationContext();
        new Thread(() -> {
            try {
                SharedPreferences sp = prefs(app);
                String endpoint = sp.getString("ai_endpoint", "").trim();
                String model = sp.getString("ai_model", "").trim();
                String key = sp.getString("api_key", "").trim();
                if (endpoint.isEmpty() || model.isEmpty()) { cb.onResult(null, "No AI model set up. AI settings > pick Llama API / Ollama / OpenAI / Gemini."); return; }

                JSONObject body = new JSONObject();
                body.put("model", model);
                body.put("temperature", 0.2);
                body.put("max_tokens", 600);
                JSONArray msgs = new JSONArray();
                msgs.put(new JSONObject().put("role", "system").put("content", SYSTEM));
                JSONObject user = new JSONObject().put("role", "user");
                String frame = includeFrame ? VisionService.latestJpegBase64 : null;
                if (frame != null && !frame.isEmpty()) {
                    JSONArray parts = new JSONArray();
                    parts.put(new JSONObject().put("type", "text").put("text", userText));
                    parts.put(new JSONObject().put("type", "image_url")
                        .put("image_url", new JSONObject().put("url", "data:image/jpeg;base64," + frame)));
                    user.put("content", parts);
                } else user.put("content", userText);
                msgs.put(user);
                body.put("messages", msgs);

                HttpURLConnection con = (HttpURLConnection) new URL(endpoint).openConnection();
                con.setRequestMethod("POST");
                con.setConnectTimeout(15000); con.setReadTimeout(60000);
                con.setRequestProperty("Content-Type", "application/json");
                if (!key.isEmpty()) con.setRequestProperty("Authorization", "Bearer " + key);
                con.setDoOutput(true);
                try (OutputStream os = con.getOutputStream()) {
                    os.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }
                int code = con.getResponseCode();
                BufferedReader br = new BufferedReader(new InputStreamReader(
                    code >= 200 && code < 300 ? con.getInputStream() : con.getErrorStream(), StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder(); String line;
                while ((line = br.readLine()) != null) sb.append(line);
                if (code < 200 || code >= 300) {
                    String msg = sb.toString();
                    if (msg.length() > 300) msg = msg.substring(0, 300);
                    cb.onResult(null, "Model HTTP " + code + ": " + msg + " (check key/model name/endpoint; Ollama: is HP on same Wi-Fi and OLLAMA_HOST=0.0.0.0?)");
                    return;
                }
                JSONObject resp = new JSONObject(sb.toString());
                String content = resp.getJSONArray("choices").getJSONObject(0)
                    .getJSONObject("message").getString("content");
                cb.onResult(content, null);
            } catch (Exception e) {
                cb.onResult(null, "AI connection failed: " + e.getMessage()
                    + " (internet/Wi-Fi? Ollama IP correct and running on HP?)");
            }
        }).start();
    }

    public static void testConnection(Context ctx, Callback cb) {
        ask(ctx, "Reply with JSON {\"say\":\"connected\",\"actions\":[]}", false, cb);
    }
}
