package com.rajai.assistant.prefs;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

public class RajPreferences {
    public static final String KEY_LANGUAGE = "pref_language";
    public static final String KEY_VOICE_GENDER = "pref_voice_gender";
    public static final String KEY_VOICE_PITCH = "pref_voice_pitch";
    public static final String KEY_VOICE_RATE = "pref_voice_rate";
    public static final String KEY_OFFLINE_ONLY = "pref_offline_only";
    public static final String KEY_API_URL = "pref_api_url";
    public static final String KEY_API_KEY = "pref_api_key";
    public static final String KEY_FACE_CONSENT = "pref_face_consent";
    private static final String KEY_FACE_SIGNATURE = "pref_face_signature";
    private static final String KEY_FACE_OWNER = "pref_face_owner";

    private final SharedPreferences prefs;

    public RajPreferences(Context context) {
        this.prefs = PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext());
    }

    public String getLanguageCode() {
        return prefs.getString(KEY_LANGUAGE, "hi");
    }

    public String getVoiceGender() {
        return prefs.getString(KEY_VOICE_GENDER, "female");
    }

    public float getVoicePitch() {
        int val = prefs.getInt(KEY_VOICE_PITCH, 105);
        return Math.max(0.65f, Math.min(1.5f, val / 100f));
    }

    public float getVoiceRate() {
        int val = prefs.getInt(KEY_VOICE_RATE, 100);
        return Math.max(0.65f, Math.min(1.5f, val / 100f));
    }

    public boolean isOfflineOnly() {
        return prefs.getBoolean(KEY_OFFLINE_ONLY, false);
    }

    public String getApiUrl() {
        return prefs.getString(KEY_API_URL, "");
    }

    public String getApiKey() {
        return prefs.getString(KEY_API_KEY, "");
    }

    public boolean hasFaceConsent() {
        return prefs.getBoolean(KEY_FACE_CONSENT, false);
    }

    public void setFaceConsent(boolean consent) {
        prefs.edit().putBoolean(KEY_FACE_CONSENT, consent).apply();
    }

    public void saveFaceProfile(String ownerName, String signature) {
        prefs.edit()
                .putString(KEY_FACE_OWNER, ownerName)
                .putString(KEY_FACE_SIGNATURE, signature)
                .apply();
    }

    public String getFaceSignature() {
        return prefs.getString(KEY_FACE_SIGNATURE, "");
    }

    public String getFaceOwner() {
        return prefs.getString(KEY_FACE_OWNER, "User");
    }

    public void clearFaceProfile() {
        prefs.edit()
                .remove(KEY_FACE_SIGNATURE)
                .remove(KEY_FACE_OWNER)
                .putBoolean(KEY_FACE_CONSENT, false)
                .apply();
    }
}