package com.rajai.assistant.voice;

import java.util.Locale;

public class LanguageManager {

    public static Locale getTtsLocale(String langCode) {
        if ("en".equals(langCode)) {
            return new Locale("en", "IN");
        }
        return new Locale("hi", "IN");
    }

    public static String getSpeechRecognitionTag(String langCode) {
        if ("en".equals(langCode)) {
            return "en-IN";
        }
        return "hi-IN";
    }

    public static String localizeGreeting(String langCode, String userName) {
        String namePart = (userName == null || userName.isEmpty()) ? "" : " " + userName;
        switch (langCode) {
            case "raj":
                return "खम्मा घणी" + namePart + "! म्हारो नाम राज है। बताओ आज काई मदद करूँ?";
            case "en":
                return "Hello" + namePart + "! I am RAJ, your assistant. How can I help you today?";
            case "hi":
            default:
                return "नमस्ते" + namePart + "! मैं राज हूँ। बताइए, आज मैं आपकी क्या मदद कर सकता/सकती हूँ?";
        }
    }

    public static String normalizeRajasthani(String input) {
        if (input == null) return "";
        String text = input.toLowerCase(Locale.ROOT).trim();
        return text.replace("बत्ती", "flashlight")
                .replace("टॉर्च", "flashlight")
                .replace("चसका", "on")
                .replace("चालू", "on")
                .replace("बुझा", "off")
                .replace("बंद", "off")
                .replace("याद दिलाजे", "remind")
                .replace("याद दिलाओ", "remind")
                .replace("अलार्म लगा", "alarm")
                .replace("म्हारो नाम", "my name is")
                .replace("मेरा नाम", "my name is");
    }
}