package com.example.studentpal.data.localai;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studentpal.R;
import com.google.android.material.card.MaterialCardView;

public final class LocalAiMessageAdapter extends ListAdapter<LocalChatMessage, LocalAiMessageAdapter.MessageViewHolder> {

    public LocalAiMessageAdapter() {
        super(DIFF_CALLBACK);
    }

    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_local_ai_message, parent, false);
        return new MessageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    public void appendTokenToLastMessage(@NonNull java.util.List<LocalChatMessage> messages, @NonNull String token) {
        if (messages.isEmpty()) return;
        int lastIndex = messages.size() - 1;
        LocalChatMessage last = messages.get(lastIndex);
        LocalChatMessage updated = last.withText(last.getText() + token);
        messages.set(lastIndex, updated);
        submitList(new java.util.ArrayList<>(messages));
    }

    public void replaceLastMessage(@NonNull java.util.List<LocalChatMessage> messages, @NonNull String text) {
        if (messages.isEmpty()) return;
        int lastIndex = messages.size() - 1;
        LocalChatMessage last = messages.get(lastIndex);
        LocalChatMessage updated = last.withText(text);
        messages.set(lastIndex, updated);
        submitList(new java.util.ArrayList<>(messages));
    }

    static final class MessageViewHolder extends RecyclerView.ViewHolder {

        private final MaterialCardView cardView;
        private final TextView roleView;
        private final TextView messageView;

        MessageViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.messageCard);
            roleView = itemView.findViewById(R.id.messageRole);
            messageView = itemView.findViewById(R.id.messageText);
        }

        void bind(@NonNull LocalChatMessage message) {
            roleView.setText(message.isUser() ? "You" : message.isAssistant() ? "Local AI" : "StudentPal");
            messageView.setText(message.getText());

            ViewGroup.LayoutParams params = cardView.getLayoutParams();
            if (params instanceof FrameLayout.LayoutParams) {
                FrameLayout.LayoutParams marginLayoutParams = (FrameLayout.LayoutParams) params;
                marginLayoutParams.gravity = message.isUser() ? android.view.Gravity.END : android.view.Gravity.START;
                if (message.isUser()) {
                    marginLayoutParams.leftMargin = 72;
                    marginLayoutParams.rightMargin = 0;
                    cardView.setCardBackgroundColor(ContextCompat.getColor(cardView.getContext(), R.color.local_ai_user));
                    roleView.setTextColor(ContextCompat.getColor(cardView.getContext(), android.R.color.white));
                    messageView.setTextColor(ContextCompat.getColor(cardView.getContext(), android.R.color.white));
                    cardView.setStrokeWidth(0);
                } else if (message.isSystem()) {
                    marginLayoutParams.leftMargin = 24;
                    marginLayoutParams.rightMargin = 24;
                    cardView.setCardBackgroundColor(ContextCompat.getColor(cardView.getContext(), R.color.local_ai_surface_alt));
                    roleView.setTextColor(ContextCompat.getColor(cardView.getContext(), R.color.local_ai_text_secondary));
                    messageView.setTextColor(ContextCompat.getColor(cardView.getContext(), R.color.local_ai_text_secondary));
                    cardView.setStrokeWidth(1);
                    cardView.setStrokeColor(ContextCompat.getColor(cardView.getContext(), R.color.local_ai_border));
                } else {
                    marginLayoutParams.leftMargin = 0;
                    marginLayoutParams.rightMargin = 72;
                    cardView.setCardBackgroundColor(ContextCompat.getColor(cardView.getContext(), R.color.local_ai_assistant));
                    roleView.setTextColor(ContextCompat.getColor(cardView.getContext(), R.color.local_ai_accent));
                    messageView.setTextColor(ContextCompat.getColor(cardView.getContext(), R.color.local_ai_text_primary));
                    cardView.setStrokeWidth(1);
                    cardView.setStrokeColor(ContextCompat.getColor(cardView.getContext(), R.color.local_ai_border));
                }
                cardView.setLayoutParams(marginLayoutParams);
            }
        }
    }

    private static final DiffUtil.ItemCallback<LocalChatMessage> DIFF_CALLBACK = new DiffUtil.ItemCallback<LocalChatMessage>() {
        @Override
        public boolean areItemsTheSame(@NonNull LocalChatMessage oldItem, @NonNull LocalChatMessage newItem) {
            return oldItem.getId() == newItem.getId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull LocalChatMessage oldItem, @NonNull LocalChatMessage newItem) {
            return oldItem.getId() == newItem.getId()
                    && oldItem.getRole() == newItem.getRole()
                    && oldItem.getText().equals(newItem.getText());
        }
    };
}
