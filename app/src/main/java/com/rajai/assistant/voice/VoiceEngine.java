package com.rajai.assistant.voice;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;

import com.rajai.assistant.prefs.RajPreferences;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public class VoiceEngine implements TextToSpeech.OnInitListener {

    public interface Callback {
        void onListeningStarted();
        void onSpeechResult(String text);
        void onSpeechError(String error);
        void onSpeakingStateChanged(boolean speaking, float mouthOpenLevel);
    }

    private final Context context;
    private final RajPreferences prefs;
    private final Callback callback;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private SpeechRecognizer speechRecognizer;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private boolean speaking = false;

    private final Runnable lipSyncTicker = new Runnable() {
        private boolean openPhase = false;
        @Override
        public void run() {
            if (!speaking) return;
            openPhase = !openPhase;
            callback.onSpeakingStateChanged(true, openPhase ? 0.85f : 0.25f);
            mainHandler.postDelayed(this, 130);
        }
    };

    public VoiceEngine(Context context, RajPreferences prefs, Callback callback) {
        this.context = context.getApplicationContext();
        this.prefs = prefs;
        this.callback = callback;
        this.tts = new TextToSpeech(this.context, this);
    }

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS) {
            ttsReady = true;
            configureTtsVoice();
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override
                public void onStart(String utteranceId) {
                    mainHandler.post(() -> {
                        speaking = true;
                        mainHandler.post(lipSyncTicker);
                    });
                }

                @Override
                public void onDone(String utteranceId) {
                    mainHandler.post(() -> stopLipSync());
                }

                @Override
                public void onError(String utteranceId) {
                    mainHandler.post(() -> stopLipSync());
                }
            });
        }
    }

    private void stopLipSync() {
        speaking = false;
        mainHandler.removeCallbacks(lipSyncTicker);
        callback.onSpeakingStateChanged(false, 0f);
    }

    public void configureTtsVoice() {
        if (!ttsReady) return;
        Locale locale = LanguageManager.getTtsLocale(prefs.getLanguageCode());
        tts.setLanguage(locale);
        tts.setSpeechRate(prefs.getVoiceRate());

        boolean wantMale = "male".equals(prefs.getVoiceGender());
        boolean matchedGenderVoice = false;

        try {
            Set<Voice> voices = tts.getVoices();
            if (voices != null) {
                for (Voice v : voices) {
                    if (v.getLocale() != null && v.getLocale().getLanguage().equals(locale.getLanguage())) {
                        String name = v.getName().toLowerCase(Locale.ROOT);
                        boolean isMaleTag = (name.contains("male") && !name.contains("female"))
                                || name.contains("-hib-") || name.contains("-hic-")
                                || name.contains("-end-") || name.contains("-ene-")
                                || name.contains("wavenet-b") || name.contains("wavenet-c");
                        boolean isFemaleTag = name.contains("female")
                                || name.contains("-hia-") || name.contains("-hid-")
                                || name.contains("-ena-") || name.contains("-enc-")
                                || name.contains("wavenet-a") || name.contains("wavenet-d");

                        if ((wantMale && isMaleTag) || (!wantMale && isFemaleTag)) {
                            tts.setVoice(v);
                            matchedGenderVoice = true;
                            break;
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }

        float basePitch = prefs.getVoicePitch();
        if (!matchedGenderVoice) {
            basePitch = wantMale ? Math.max(0.65f, basePitch * 0.80f) : Math.min(1.5f, basePitch * 1.05f);
        }
        tts.setPitch(basePitch);
    }

    public void speak(String text) {
        if (!ttsReady || text == null || text.trim().isEmpty()) return;
        configureTtsVoice();
        Bundle params = new Bundle();
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, UUID.randomUUID().toString());
    }

    public void startListening() {
        mainHandler.post(() -> {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                callback.onSpeechError("Speech recognition unavailable on this device.");
                return;
            }
            if (speechRecognizer != null) {
                speechRecognizer.destroy();
            }
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context);
            speechRecognizer.setRecognitionListener(new RecognitionListener() {
                @Override public void onReadyForSpeech(Bundle params) { callback.onListeningStarted(); }
                @Override public void onBeginningOfSpeech() {}
                @Override public void onRmsChanged(float rmsdB) {}
                @Override public void onBufferReceived(byte[] buffer) {}
                @Override public void onEndOfSpeech() {}
                @Override public void onPartialResults(Bundle partialResults) {}
                @Override public void onEvent(int eventType, Bundle params) {}

                @Override
                public void onError(int error) {
                    callback.onSpeechError("Voice error code: " + error);
                }

                @Override
                public void onResults(Bundle results) {
                    ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (matches != null && !matches.isEmpty()) {
                        callback.onSpeechResult(matches.get(0));
                    } else {
                        callback.onSpeechError("No speech recognized.");
                    }
                }
            });

            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, LanguageManager.getSpeechRecognitionTag(prefs.getLanguageCode()));
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false);
            speechRecognizer.startListening(intent);
        });
    }

    public void release() {
        mainHandler.removeCallbacksAndMessages(null);
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
            speechRecognizer = null;
        }
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
    }
}