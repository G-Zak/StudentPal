package com.example.studentpal.presenter.fragments;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.studentpal.R;
import com.example.studentpal.data.api.GeminiStudyChatHelper;
import com.example.studentpal.util.VoiceAssistantKeys;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class Chat_Fragment extends Fragment {

    private TextView studyChatLog;
    private TextInputEditText studyChatInput;
    private ScrollView studyChatScroll;
    private SharedPreferences prefs;
    private final StringBuilder conversation = new StringBuilder();
    private final Runnable consumeVoicePendingRunnable = this::consumeVoicePending;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_chat, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        prefs = requireContext().getSharedPreferences(VoiceAssistantKeys.PREFS_NAME, Context.MODE_PRIVATE);
        studyChatLog = view.findViewById(R.id.studyChatLog);
        studyChatInput = view.findViewById(R.id.studyChatInput);
        studyChatScroll = view.findViewById(R.id.studyChatScroll);
        MaterialButton send = view.findViewById(R.id.studyChatSend);
        send.setOnClickListener(v -> sendFromInput());
        flushLog();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (studyChatInput == null) return;
        studyChatInput.removeCallbacks(consumeVoicePendingRunnable);
        studyChatInput.postDelayed(consumeVoicePendingRunnable, 280);
    }

    @Override
    public void onPause() {
        if (studyChatInput != null) {
            studyChatInput.removeCallbacks(consumeVoicePendingRunnable);
        }
        super.onPause();
    }

    private void consumeVoicePending() {
        if (!isAdded() || studyChatInput == null) return;
        String pending = prefs.getString(VoiceAssistantKeys.PENDING_STUDY_CHAT, null);
        if (pending == null || pending.isEmpty()) return;
        prefs.edit().remove(VoiceAssistantKeys.PENDING_STUDY_CHAT).apply();
        studyChatInput.setText(pending);
        sendFromInput();
    }

    private void sendFromInput() {
        if (studyChatInput == null) return;
        CharSequence cs = studyChatInput.getText();
        String msg = cs != null ? cs.toString().trim() : "";
        if (msg.isEmpty()) {
            Toast.makeText(requireContext(), R.string.recognized_text_hint, Toast.LENGTH_SHORT).show();
            return;
        }
        appendBlock(getString(R.string.study_chat_you) + ": " + msg);
        studyChatInput.setText("");
        studyChatInput.clearFocus();

        final String thinkingLine = getString(R.string.study_chat_assistant) + ": "
                + getString(R.string.study_chat_thinking);
        appendBlock(thinkingLine);
        scrollToBottom();

        GeminiStudyChatHelper.reply(msg, new GeminiStudyChatHelper.Callback() {
            @Override
            public void onSuccess(String reply) {
                if (!isAdded()) return;
                stripSuffixLine(thinkingLine);
                appendBlock(getString(R.string.study_chat_assistant) + ": " + reply);
                flushLog();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                stripSuffixLine(thinkingLine);
                appendBlock(getString(R.string.study_chat_assistant) + ": "
                        + (message != null ? message : ""));
                flushLog();
            }
        });
    }

    private void appendBlock(String block) {
        if (conversation.length() > 0) conversation.append("\n\n");
        conversation.append(block);
        flushLog();
    }

    private void stripSuffixLine(String line) {
        String needle = "\n\n" + line;
        int i = conversation.lastIndexOf(needle);
        if (i >= 0) {
            conversation.delete(i, conversation.length());
        } else if (conversation.toString().endsWith(line)) {
            int j = conversation.length() - line.length();
            if (j >= 0) conversation.delete(j, conversation.length());
        }
    }

    private void flushLog() {
        if (studyChatLog != null) studyChatLog.setText(conversation.toString());
        scrollToBottom();
    }

    private void scrollToBottom() {
        if (studyChatScroll != null) {
            studyChatScroll.post(() -> studyChatScroll.fullScroll(View.FOCUS_DOWN));
        }
    }
}
