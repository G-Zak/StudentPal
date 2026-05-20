package com.example.studentpal.presenter.fragments;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studentpal.R;
import com.example.studentpal.data.api.GeminiStudyChatHelper;
import com.example.studentpal.data.localai.LocalAiMessageAdapter;
import com.example.studentpal.data.localai.LocalChatMessage;
import com.example.studentpal.data.localai.LocalLLM;
import com.example.studentpal.data.local.NoteChunk;
import com.example.studentpal.data.localai.RAGService;
import com.example.studentpal.presenter.activity.MainActivity;
import com.example.studentpal.util.VoiceAssistantKeys;
import com.example.studentpal.workers.ModelDownloadWorker;
import android.content.res.ColorStateList;
import android.graphics.Color;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textview.MaterialTextView;

import java.util.ArrayList;
import java.util.List;

public class LocalAiChatFragment extends Fragment {

    private final ArrayList<LocalChatMessage> messages = new ArrayList<>();
    private final Runnable consumeVoicePendingRunnable = this::consumeVoicePending;

    private SharedPreferences voicePrefs;
    private LocalAiMessageAdapter adapter;
    private RecyclerView recyclerView;
    private EditText input;
    private ImageButton sendButton;
    private ImageButton clearButton;
    private ImageButton voiceButton;
    private MaterialTextView statusText;
    private MaterialCardView statusCard;
    private ChipGroup modeChips;
    private Chip onlineChip;
    private Chip offlineChip;
    private TextView bannerText;
    private View loadingIndicator;
    private MaterialButton btnModeGemini;
    private MaterialButton btnModeOffline;
    private boolean modelReady;
    private boolean isGenerating;
    private boolean modeOnline = true;
    private String currentCourseId = "";

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_local_ai_chat, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        voicePrefs = requireContext().getSharedPreferences(VoiceAssistantKeys.PREFS_NAME, Context.MODE_PRIVATE);

        recyclerView = view.findViewById(R.id.localAiChatRecycler);
        input = view.findViewById(R.id.localAiChatInput);
        sendButton = view.findViewById(R.id.localAiChatSend);
        clearButton = view.findViewById(R.id.localAiChatClear);
        voiceButton = view.findViewById(R.id.localAiChatVoice);
        modeChips = view.findViewById(R.id.localAiModeChips);
        onlineChip = view.findViewById(R.id.chipOnline);
        offlineChip = view.findViewById(R.id.chipOffline);
        btnModeGemini = view.findViewById(R.id.btnModeGemini);
        btnModeOffline = view.findViewById(R.id.btnModeOffline);

        if (btnModeGemini != null) {
            btnModeGemini.setOnClickListener(v -> {
                if (!modeOnline) { modeOnline = true; refreshModelState(); }
            });
        }
        if (btnModeOffline != null) {
            btnModeOffline.setOnClickListener(v -> {
                if (modeOnline) { modeOnline = false; refreshModelState(); }
            });
        }
        bannerText = view.findViewById(R.id.localAiBanner);
        statusText = view.findViewById(R.id.localAiStatusText);
        statusCard = view.findViewById(R.id.localAiStatusCard);
        loadingIndicator = view.findViewById(R.id.localAiThinkingIndicator);

        adapter = new LocalAiMessageAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);
        recyclerView.setItemAnimator(null);

        sendButton.setOnClickListener(v -> sendFromInput());
        clearButton.setOnClickListener(v -> clearConversation());
        voiceButton.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).startVoiceFlow();
            }
        });

        // Chip-based toggle kept for compat (hidden in layout)

        LocalLLM.getInstance().initialize(requireContext());
        seedWelcomeMessages();
        refreshModelState();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (input != null) {
            input.removeCallbacks(consumeVoicePendingRunnable);
            input.postDelayed(consumeVoicePendingRunnable, 300);
        }
        refreshModelState();
    }

    @Override
    public void onPause() {
        if (input != null) {
            input.removeCallbacks(consumeVoicePendingRunnable);
        }
        super.onPause();
    }

    private void seedWelcomeMessages() {
        if (!messages.isEmpty()) return;
        messages.add(new LocalChatMessage(LocalChatMessage.Role.ASSISTANT,
                "Hi! I'm StudentPal AI. I run entirely on your device. Ask me anything about your studies!"));
        adapter.submitList(new ArrayList<>(messages));
    }

    private void refreshModelState() {
        if (!isAdded()) return;

        // Update the two toggle buttons
        if (btnModeGemini != null && btnModeOffline != null) {
            int primary = requireContext().getColor(R.color.colorPrimaryNew);
            int secondary = requireContext().getColor(R.color.home_text_secondary);
            if (modeOnline) {
                btnModeGemini.setBackgroundTintList(ColorStateList.valueOf(primary));
                btnModeGemini.setTextColor(Color.WHITE);
                btnModeOffline.setBackgroundTintList(ColorStateList.valueOf(Color.TRANSPARENT));
                btnModeOffline.setTextColor(secondary);
            } else {
                btnModeOffline.setBackgroundTintList(ColorStateList.valueOf(primary));
                btnModeOffline.setTextColor(Color.WHITE);
                btnModeGemini.setBackgroundTintList(ColorStateList.valueOf(Color.TRANSPARENT));
                btnModeGemini.setTextColor(secondary);
            }
        }
        // Keep legacy chips in sync (hidden in layout)
        if (onlineChip != null) onlineChip.setChecked(modeOnline);
        if (offlineChip != null) offlineChip.setChecked(!modeOnline);

        if (modeOnline) {
            modelReady = true;
            if (statusText != null) statusText.setText("Gemini AI · Ready");
        } else {
            modelReady = LocalLLM.getInstance().isReady();
            if (statusText != null) statusText.setText(modelReady ? "Offline AI · Ready" : "Offline model loading…");
        }
        if (sendButton != null) sendButton.setEnabled(modelReady && !isGenerating);
        if (voiceButton != null) voiceButton.setEnabled((modeOnline || modelReady) && !isGenerating);
    }

    private void consumeVoicePending() {
        if (!isAdded() || input == null) return;
        String pending = voicePrefs.getString(VoiceAssistantKeys.PENDING_STUDY_CHAT, null);
        if (pending == null || pending.isEmpty()) return;
        voicePrefs.edit().remove(VoiceAssistantKeys.PENDING_STUDY_CHAT).apply();
        input.setText(pending);
        sendFromInput();
    }

    private void sendFromInput() {
        if (!isAdded() || input == null) return;
        String message = input.getText().toString().trim();
        if (message.isEmpty()) return;
        if (!modelReady) {
            Toast.makeText(requireContext(), "AI model not ready", Toast.LENGTH_SHORT).show();
            return;
        }

        addMessage(new LocalChatMessage(LocalChatMessage.Role.USER, message));
        input.setText("");
        isGenerating = true;
        showThinking(true);
        refreshModelState();

        if (modeOnline) {
            GeminiStudyChatHelper.reply(message, new GeminiStudyChatHelper.Callback() {
                @Override
                public void onSuccess(String reply) {
                    if (!isAdded()) return;
                    isGenerating = false;
                    showThinking(false);
                    addMessage(new LocalChatMessage(LocalChatMessage.Role.ASSISTANT, reply));
                    refreshModelState();
                }

                @Override
                public void onError(String errorMessage) {
                    if (!isAdded()) return;
                    isGenerating = false;
                    showThinking(false);
                    addMessage(new LocalChatMessage(LocalChatMessage.Role.SYSTEM, "Gemini error: " + errorMessage));
                    refreshModelState();
                }
            });
        } else {
            LocalChatMessage assistantMessage = new LocalChatMessage(LocalChatMessage.Role.ASSISTANT, "");
            addMessage(assistantMessage);

            RAGService.getInstance().query(requireContext(), message, currentCourseId, new RAGService.RAGCallback() {
                @Override
                public void onToken(@NonNull String token) {
                    if (!isAdded()) return;
                    adapter.appendTokenToLastMessage(messages, token);
                }

                @Override
                public void onComplete(List<NoteChunk> chunks) {
                    if (!isAdded()) return;
                    isGenerating = false;
                    showThinking(false);
                    refreshModelState();
                }

                @Override
                public void onNoContext() {
                    if (!isAdded()) return;
                    isGenerating = false;
                    showThinking(false);
                    addMessage(new LocalChatMessage(LocalChatMessage.Role.SYSTEM, "No relevant notes found for this question."));
                    refreshModelState();
                }

                @Override
                public void onModelNotReady() {
                    if (!isAdded()) return;
                    isGenerating = false;
                    showThinking(false);
                    addMessage(new LocalChatMessage(LocalChatMessage.Role.SYSTEM, "Offline model is not ready yet."));
                    refreshModelState();
                }
            });
        }
    }

    private void clearConversation() {
        messages.clear();
        seedWelcomeMessages();
        refreshModelState();
    }

    private void addMessage(@NonNull LocalChatMessage message) {
        messages.add(message);
        adapter.submitList(new ArrayList<>(messages));
        scrollToBottom();
    }

    private void showThinking(boolean visible) {
        if (loadingIndicator != null) loadingIndicator.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (statusText != null && visible) statusText.setText("Thinking...");
    }

    private void scrollToBottom() {
        if (recyclerView != null) {
            recyclerView.post(() -> recyclerView.smoothScrollToPosition(adapter.getItemCount()));
        }
    }

    @NonNull
    private String buildPrompt(@NonNull String latestUserMessage) {
        StringBuilder prompt = new StringBuilder("You are StudentPal, a helpful study assistant.\n");
        for (LocalChatMessage m : messages) {
            if (m.isUser()) prompt.append("User: ").append(m.getText()).append("\n");
            else if (m.isAssistant()) prompt.append("Assistant: ").append(m.getText()).append("\n");
        }
        prompt.append("User: ").append(latestUserMessage).append("\nAssistant:");
        return prompt.toString();
    }
}
