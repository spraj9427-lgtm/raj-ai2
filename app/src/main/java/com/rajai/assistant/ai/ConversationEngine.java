package com.rajai.assistant.ai;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;

import com.rajai.assistant.data.local.MemoryEntity;
import com.rajai.assistant.data.local.RajAiDao;
import com.rajai.assistant.data.local.RajAiDatabase;
import com.rajai.assistant.data.model.EmotionState;
import com.rajai.assistant.device.DeviceControlManager;
import com.rajai.assistant.prefs.RajPreferences;
import com.rajai.assistant.scheduler.ReminderScheduler;
import com.rajai.assistant.voice.LanguageManager;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ConversationEngine {

    public static class Response {
        public final String reply;
        public final EmotionState emotion;

        public Response(String reply, EmotionState emotion) {
            this.reply = reply;
            this.emotion = emotion;
        }
    }

    private final Context context;
    private final RajPreferences prefs;
    private final DeviceControlManager deviceControl;
    private final RajAiDao dao;

    public ConversationEngine(Context context, RajPreferences prefs) {
        this.context = context.getApplicationContext();
        this.prefs = prefs;
        this.deviceControl = new DeviceControlManager(this.context);
        this.dao = RajAiDatabase.getInstance(this.context).dao();
    }

    public Response processMessage(String rawInput) {
        String lang = prefs.getLanguageCode();
        String normalized = LanguageManager.normalizeRajasthani(rawInput);

        String deviceReply = deviceControl.handleDeviceCommand(normalized);
        if (deviceReply != null) {
            return new Response(deviceReply, EmotionState.HAPPY);
        }

        if (normalized.contains("remind")) {
            long mins = extractMinutes(normalized);
            ReminderScheduler.scheduleReminder(context, rawInput, mins);
            return new Response(
                    buildReply(lang,
                            "ठीक है, मैंने " + mins + " मिनट बाद का रिमाइंडर सेट कर दिया है।",
                            "ठीक छै, म्हैं " + mins + " मिनट पछै रो रिमाइंडर लगा दियो है।",
                            "Got it! I scheduled your reminder for " + mins + " minute(s) from now."),
                    EmotionState.HAPPY);
        }

        if (normalized.contains("my name is")) {
            String name = rawInput.replaceAll("(?i).*?(my name is|मेरा नाम|म्हारो नाम)\\s*", "")
                    .replace("है", "").trim();
            if (!name.isEmpty()) {
                dao.insertMemory(new MemoryEntity("user_name", name, "HAPPY", System.currentTimeMillis()));
                return new Response(
                        buildReply(lang,
                                "बढ़िया " + name + "! अब मैं आपका नाम याद रखूँगा।",
                                "घणो चोखो " + name + "! अब म्हैं थारो नाम याद राखूँगा।",
                                "Nice to meet you, " + name + "! I will remember your name."),
                        EmotionState.HAPPY);
            }
        }

        EmotionState detectedEmotion = detectUserEmotion(normalized);
        if (detectedEmotion == EmotionState.EMPATHETIC) {
            dao.insertMemory(new MemoryEntity("mood", rawInput, "SAD", System.currentTimeMillis()));
            return new Response(
                    buildReply(lang,
                            "मैं समझ सकता हूँ। आप चाहें तो मुझसे बात कर सकते हैं, मैं आपके साथ हूँ।",
                            "थां उदास मत होवो, म्हैं थारे साथ हूँ। बताओ काई बात है?",
                            "I hear you, and I'm right here with you. Want to talk about what's bothering you?"),
                    EmotionState.EMPATHETIC);
        }

        if (!prefs.isOfflineOnly() && isNetworkAvailable() && !prefs.getApiUrl().trim().isEmpty()) {
            String onlineReply = callOnlineApi(rawInput, lang);
            if (onlineReply != null && !onlineReply.isEmpty()) {
                return new Response(onlineReply, EmotionState.HAPPY);
            }
        }

        MemoryEntity nameMem = dao.findLatestByKey("user_name");
        String userName = nameMem != null ? nameMem.memoryValue : "";
        if (normalized.contains("who am i") || normalized.contains("मेरा नाम क्या")) {
            if (!userName.isEmpty()) {
                return new Response(buildReply(lang,
                        "आपका नाम " + userName + " है।",
                        "थारो नाम " + userName + " है।",
                        "Your name is " + userName + "."), EmotionState.HAPPY);
            }
        }

        return new Response(
                buildReply(lang,
                        "मैं अभी ऑफलाइन मोड में हूँ, लेकिन रिमाइंडर, डिवाइस कंट्रोल और बातचीत के लिए तैयार हूँ।",
                        "म्हैं अभी ऑफलाइन हूँ, पण रिमाइंडर, टॉर्च अर बात करण खातिर तैयार हूँ।",
                        "I'm in offline mode right now, ready for reminders, device controls, and chat."),
                EmotionState.NEUTRAL);
    }

    private long extractMinutes(String text) {
        Matcher m = Pattern.compile("(\\d+)").matcher(text);
        if (m.find()) {
            try {
                return Long.parseLong(m.group(1));
            } catch (NumberFormatException ignored) {
            }
        }
        return 5L;
    }

    private EmotionState detectUserEmotion(String text) {
        if (text.contains("sad") || text.contains("tired") || text.contains("उदास")
                || text.contains("दुखी") || text.contains("परेशान")) {
            return EmotionState.EMPATHETIC;
        }
        if (text.contains("happy") || text.contains("thanks") || text.contains("खुश")
                || text.contains("धन्यवाद") || text.contains("बढ़िया")) {
            return EmotionState.HAPPY;
        }
        return EmotionState.NEUTRAL;
    }

    private String buildReply(String lang, String hi, String raj, String en) {
        if ("raj".equals(lang)) return raj;
        if ("en".equals(lang)) return en;
        return hi;
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        NetworkCapabilities caps = cm.getNetworkCapabilities(cm.getActiveNetwork());
        return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    private String callOnlineApi(String prompt, String lang) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(prefs.getApiUrl().trim());
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(12000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json");
            if (!prefs.getApiKey().trim().isEmpty()) {
                conn.setRequestProperty("Authorization", "Bearer " + prefs.getApiKey().trim());
            }

            JSONObject body = new JSONObject();
            body.put("model", "gpt-4o-mini");
            JSONArray messages = new JSONArray();
            messages.put(new JSONObject()
                    .put("role", "system")
                    .put("content", "You are RAJ, a helpful AI assistant speaking " + lang.toUpperCase(Locale.ROOT)));
            messages.put(new JSONObject().put("role", "user").put("content", prompt));
            body.put("messages", messages);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }

            if (conn.getResponseCode() >= 200 && conn.getResponseCode() < 300) {
                StringBuilder sb = new StringBuilder();
                try (BufferedReader br = new BufferedReader(
                        new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                }
                JSONObject res = new JSONObject(sb.toString());
                return res.getJSONArray("choices")
                        .getJSONObject(0)
                        .getJSONObject("message")
                        .getString("content")
                        .trim();
            }
        } catch (Exception ignored) {
        } finally {
            if (conn != null) conn.disconnect();
        }
        return null;
    }
}