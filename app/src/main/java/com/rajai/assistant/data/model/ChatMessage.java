package com.rajai.assistant.data.model;

public class ChatMessage {
    private final String text;
    private final boolean fromUser;
    private final EmotionState emotion;

    public ChatMessage(String text, boolean fromUser, EmotionState emotion) {
        this.text = text;
        this.fromUser = fromUser;
        this.emotion = emotion;
    }

    public String getText() { return text; }
    public boolean isFromUser() { return fromUser; }
    public EmotionState getEmotion() { return emotion; }
}