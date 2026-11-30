package com.rajai.assistant.ui;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.rajai.assistant.R;
import com.rajai.assistant.data.model.ChatMessage;

import java.util.ArrayList;
import java.util.List;

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.ViewHolder> {

    private final List<ChatMessage> messages = new ArrayList<>();

    public void addMessage(ChatMessage message) {
        messages.add(message);
        notifyItemInserted(messages.size() - 1);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_chat_message, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ChatMessage msg = messages.get(position);
        holder.senderText.setText(msg.isFromUser() ? "You" : "RAJ AI");
        holder.messageText.setText(msg.getText());

        holder.messageRow.setGravity(msg.isFromUser() ? Gravity.END : Gravity.START);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(24f);
        bg.setColor(Color.parseColor(msg.isFromUser() ? "#6A1B9A" : "#2A243D"));
        holder.messageContainer.setBackground(bg);
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final LinearLayout messageRow;
        final LinearLayout messageContainer;
        final TextView senderText;
        final TextView messageText;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            messageRow = itemView.findViewById(R.id.messageRow);
            messageContainer = itemView.findViewById(R.id.messageContainer);
            senderText = itemView.findViewById(R.id.senderText);
            messageText = itemView.findViewById(R.id.messageText);
        }
    }
}