package com.rajai.assistant.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.rajai.assistant.R;
import com.rajai.assistant.ai.ConversationEngine;
import com.rajai.assistant.avatar.AvatarView;
import com.rajai.assistant.camera.FaceRecognitionActivity;
import com.rajai.assistant.data.local.MemoryEntity;
import com.rajai.assistant.data.local.RajAiDatabase;
import com.rajai.assistant.data.model.ChatMessage;
import com.rajai.assistant.data.model.EmotionState;
import com.rajai.assistant.prefs.RajPreferences;
import com.rajai.assistant.voice.LanguageManager;
import com.rajai.assistant.voice.VoiceEngine;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity implements VoiceEngine.Callback {

    private AvatarView avatarView;
    private RecyclerView chatRecyclerView;
    private ChatAdapter chatAdapter;
    private EditText inputEditText;
    private RajPreferences prefs;
    private VoiceEngine voiceEngine;
    private ConversationEngine conversationEngine;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                Boolean audioGranted = result.get(Manifest.permission.RECORD_AUDIO);
                if (Boolean.TRUE.equals(audioGranted)) {
                    voiceEngine.startListening();
                } else {
                    Toast.makeText(this, "Microphone permission is needed for voice input.", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        avatarView = findViewById(R.id.avatarView);
        chatRecyclerView = findViewById(R.id.chatRecyclerView);
        inputEditText = findViewById(R.id.inputEditText);

        chatAdapter = new ChatAdapter();
        chatRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        chatRecyclerView.setAdapter(chatAdapter);

        Button btnMic = findViewById(R.id.btnMic);
        Button btnSend = findViewById(R.id.btnSend);
        ImageButton btnFace = findViewById(R.id.btnFace);
        ImageButton btnSettings = findViewById(R.id.btnSettings);

        prefs = new RajPreferences(this);
        voiceEngine = new VoiceEngine(this, prefs, this);
        conversationEngine = new ConversationEngine(this, prefs);

        btnMic.setOnClickListener(v -> ensureVoicePermissionsAndListen());
        btnSend.setOnClickListener(v -> {
            String msg = inputEditText.getText().toString().trim();
            if (!msg.isEmpty()) {
                inputEditText.setText("");
                handleUserMessage(msg);
            }
        });
        btnFace.setOnClickListener(v -> startActivity(new Intent(this, FaceRecognitionActivity.class)));
        btnSettings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));

        greetUser();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (voiceEngine != null) {
            voiceEngine.configureTtsVoice();
        }
    }

    private void greetUser() {
        executor.execute(() -> {
            MemoryEntity nameMem = RajAiDatabase.getInstance(this).dao().findLatestByKey("user_name");
            String name = nameMem != null ? nameMem.memoryValue : "";
            String greeting = LanguageManager.localizeGreeting(prefs.getLanguageCode(), name);
            runOnUiThread(() -> appendChat(false, greeting, EmotionState.HAPPY));
        });
    }

    private void ensureVoicePermissionsAndListen() {
        List<String> needed = new ArrayList<>();
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.RECORD_AUDIO);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS);
        }

        if (needed.isEmpty()) {
            voiceEngine.startListening();
        } else {
            permissionLauncher.launch(needed.toArray(new String[0]));
        }
    }

    private void handleUserMessage(String userText) {
        appendChat(true, userText, EmotionState.NEUTRAL);
        avatarView.setEmotion(EmotionState.THINKING);

        executor.execute(() -> {
            ConversationEngine.Response res = conversationEngine.processMessage(userText);
            runOnUiThread(() -> {
                appendChat(false, res.reply, res.emotion);
                voiceEngine.speak(res.reply);
            });
        });
    }

    private void appendChat(boolean fromUser, String text, EmotionState emotion) {
        avatarView.setEmotion(emotion);
        chatAdapter.addMessage(new ChatMessage(text, fromUser, emotion));
        chatRecyclerView.scrollToPosition(chatAdapter.getItemCount() - 1);
    }

    @Override
    public void onListeningStarted() {
        avatarView.setListening(true);
    }

    @Override
    public void onSpeechResult(String text) {
        avatarView.setListening(false);
        handleUserMessage(text);
    }

    @Override
    public void onSpeechError(String error) {
        avatarView.setListening(false);
        Toast.makeText(this, error, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onSpeakingStateChanged(boolean speaking, float mouthOpenLevel) {
        avatarView.setMouthOpen(mouthOpenLevel);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        voiceEngine.release();
        executor.shutdown();
    }
}