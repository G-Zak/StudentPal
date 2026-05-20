# 04 - Intelligence Artificielle (Local AI & Gemini)

## 🤖 Architecture IA Hybride

StudentPal utilise une approche **hybride** combinant :
- **IA Locale (Ollama)** : Réponses rapides, privées, sans connexion
- **Gemini API (Google)** : Analyses complexes, génération avancée

## 🏗️ Architecture du Chat IA

```
User Question
     ↓
LocalAiChatFragment
     ↓
┌────────────────────┐
│  Try Local AI      │ ← Ollama (http://10.0.2.2:11434)
│  (Ollama)          │
└────────────────────┘
     ↓ (si échec)
┌────────────────────┐
│  Fallback to       │ ← Gemini API
│  Gemini API        │
└────────────────────┘
     ↓
Display Response
```

## 🔧 Configuration

### LocalAiChatFragment.java - Variables

```java
public class LocalAiChatFragment extends Fragment {
    // URLs
    private static final String OLLAMA_BASE_URL = "http://10.0.2.2:11434";
    private static final String GEMINI_API_URL = 
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-pro:generateContent";
    
    // API Keys
    private static final String GEMINI_API_KEY = "YOUR_GEMINI_API_KEY";
    
    // Models
    private static final String OLLAMA_MODEL = "llama2"; // ou "mistral", "codellama"
    
    // Timeouts
    private static final int TIMEOUT_SECONDS = 30;
    
    // UI Components
    private RecyclerView chatRecyclerView;
    private EditText messageInput;
    private ImageButton sendButton;
    private ProgressBar loadingIndicator;
    
    // Data
    private ChatAdapter chatAdapter;
    private List<ChatMessage> messages = new ArrayList<>();
    private OkHttpClient httpClient;
}
```

## 🦙 Ollama - IA Locale

### Installation Ollama

```bash
# macOS
brew install ollama

# Linux
curl -fsSL https://ollama.com/install.sh | sh

# Windows
# Télécharger depuis https://ollama.com/download
```

### Démarrer Ollama

```bash
# Démarrer le serveur
ollama serve

# Télécharger un modèle
ollama pull llama2
ollama pull mistral
ollama pull codellama

# Tester
curl http://localhost:11434/api/generate -d '{
  "model": "llama2",
  "prompt": "Why is the sky blue?"
}'
```

### Intégration Android

```java
private void sendMessageToOllama(String userMessage) {
    // Afficher le message utilisateur
    addMessage(userMessage, true);
    showLoading(true);
    
    // Préparer la requête
    JSONObject requestBody = new JSONObject();
    try {
        requestBody.put("model", OLLAMA_MODEL);
        requestBody.put("prompt", buildPrompt(userMessage));
        requestBody.put("stream", false);
        requestBody.put("options", new JSONObject()
            .put("temperature", 0.7)
            .put("top_p", 0.9)
            .put("max_tokens", 500)
        );
    } catch (JSONException e) {
        handleError("Failed to build request", e);
        return;
    }
    
    // Créer la requête HTTP
    Request request = new Request.Builder()
        .url(OLLAMA_BASE_URL + "/api/generate")
        .post(RequestBody.create(
            requestBody.toString(),
            MediaType.parse("application/json")
        ))
        .build();
    
    // Envoyer la requête
    httpClient.newCall(request).enqueue(new Callback() {
        @Override
        public void onResponse(Call call, Response response) throws IOException {
            if (!response.isSuccessful()) {
                // Fallback vers Gemini
                requireActivity().runOnUiThread(() -> {
                    Log.w(TAG, "Ollama failed, trying Gemini...");
                    sendMessageToGemini(userMessage);
                });
                return;
            }
            
            try {
                String responseBody = response.body().string();
                JSONObject json = new JSONObject(responseBody);
                String aiResponse = json.getString("response");
                
                requireActivity().runOnUiThread(() -> {
                    addMessage(aiResponse, false);
                    showLoading(false);
                });
            } catch (Exception e) {
                requireActivity().runOnUiThread(() -> {
                    sendMessageToGemini(userMessage);
                });
            }
        }
        
        @Override
        public void onFailure(Call call, IOException e) {
            requireActivity().runOnUiThread(() -> {
                Log.w(TAG, "Ollama connection failed, using Gemini");
                sendMessageToGemini(userMessage);
            });
        }
    });
}

private String buildPrompt(String userMessage) {
    StringBuilder prompt = new StringBuilder();
    prompt.append("You are a helpful AI assistant for students. ");
    prompt.append("Answer questions clearly and concisely.\n\n");
    
    // Ajouter le contexte des messages précédents
    int contextSize = Math.min(5, messages.size());
    for (int i = messages.size() - contextSize; i < messages.size(); i++) {
        ChatMessage msg = messages.get(i);
        prompt.append(msg.isUser() ? "User: " : "Assistant: ");
        prompt.append(msg.getMessage()).append("\n");
    }
    
    prompt.append("User: ").append(userMessage).append("\n");
    prompt.append("Assistant: ");
    
    return prompt.toString();
}
```

## 🌟 Gemini API - IA Cloud

### Configuration Gemini

```java
private void sendMessageToGemini(String userMessage) {
    showLoading(true);
    
    // Construire le corps de la requête
    JSONObject requestBody = new JSONObject();
    try {
        JSONArray contents = new JSONArray();
        JSONObject content = new JSONObject();
        JSONArray parts = new JSONArray();
        JSONObject part = new JSONObject();
        
        part.put("text", buildGeminiPrompt(userMessage));
        parts.put(part);
        content.put("parts", parts);
        contents.put(content);
        
        requestBody.put("contents", contents);
        requestBody.put("generationConfig", new JSONObject()
            .put("temperature", 0.7)
            .put("topK", 40)
            .put("topP", 0.95)
            .put("maxOutputTokens", 1024)
        );
        
    } catch (JSONException e) {
        handleError("Failed to build Gemini request", e);
        return;
    }
    
    // Créer la requête
    Request request = new Request.Builder()
        .url(GEMINI_API_URL + "?key=" + GEMINI_API_KEY)
        .post(RequestBody.create(
            requestBody.toString(),
            MediaType.parse("application/json")
        ))
        .build();
    
    // Envoyer
    httpClient.newCall(request).enqueue(new Callback() {
        @Override
        public void onResponse(Call call, Response response) throws IOException {
            if (!response.isSuccessful()) {
                requireActivity().runOnUiThread(() -> {
                    handleError("Gemini API error: " + response.code(), null);
                });
                return;
            }
            
            try {
                String responseBody = response.body().string();
                JSONObject json = new JSONObject(responseBody);
                
                String aiResponse = json
                    .getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text");
                
                requireActivity().runOnUiThread(() -> {
                    addMessage(aiResponse, false);
                    showLoading(false);
                });
                
            } catch (Exception e) {
                requireActivity().runOnUiThread(() -> {
                    handleError("Failed to parse Gemini response", e);
                });
            }
        }
        
        @Override
        public void onFailure(Call call, IOException e) {
            requireActivity().runOnUiThread(() -> {
                handleError("Network error", e);
            });
        }
    });
}

private String buildGeminiPrompt(String userMessage) {
    StringBuilder prompt = new StringBuilder();
    prompt.append("You are StudentPal AI, a helpful assistant for students.\n\n");
    
    // Contexte de conversation
    int contextSize = Math.min(5, messages.size());
    for (int i = messages.size() - contextSize; i < messages.size(); i++) {
        ChatMessage msg = messages.get(i);
        prompt.append(msg.isUser() ? "Student: " : "StudentPal: ");
        prompt.append(msg.getMessage()).append("\n");
    }
    
    prompt.append("Student: ").append(userMessage).append("\n");
    prompt.append("StudentPal: ");
    
    return prompt.toString();
}
```

## 💬 Modèle de Message

### ChatMessage.java

```java
public class ChatMessage {
    private String message;
    private boolean isUser;
    private long timestamp;
    private String id;
    
    public ChatMessage(String message, boolean isUser) {
        this.message = message;
        this.isUser = isUser;
        this.timestamp = System.currentTimeMillis();
        this.id = UUID.randomUUID().toString();
    }
    
    // Getters
    public String getMessage() { return message; }
    public boolean isUser() { return isUser; }
    public long getTimestamp() { return timestamp; }
    public String getId() { return id; }
    
    // Format timestamp
    public String getFormattedTime() {
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }
}
```

## 🎨 Adapter Chat

### ChatAdapter.java

```java
public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.MessageViewHolder> {
    private List<ChatMessage> messages;
    private static final int VIEW_TYPE_USER = 1;
    private static final int VIEW_TYPE_AI = 2;
    
    public ChatAdapter(List<ChatMessage> messages) {
        this.messages = messages;
    }
    
    @Override
    public int getItemViewType(int position) {
        return messages.get(position).isUser() ? VIEW_TYPE_USER : VIEW_TYPE_AI;
    }
    
    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layoutId = viewType == VIEW_TYPE_USER 
            ? R.layout.item_chat_user 
            : R.layout.item_chat_ai;
        
        View view = LayoutInflater.from(parent.getContext())
            .inflate(layoutId, parent, false);
        
        return new MessageViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        ChatMessage message = messages.get(position);
        holder.messageText.setText(message.getMessage());
        holder.timeText.setText(message.getFormattedTime());
    }
    
    @Override
    public int getItemCount() {
        return messages.size();
    }
    
    public void addMessage(ChatMessage message) {
        messages.add(message);
        notifyItemInserted(messages.size() - 1);
    }
    
    static class MessageViewHolder extends RecyclerView.ViewHolder {
        TextView messageText;
        TextView timeText;
        
        MessageViewHolder(@NonNull View itemView) {
            super(itemView);
            messageText = itemView.findViewById(R.id.messageText);
            timeText = itemView.findViewById(R.id.timeText);
        }
    }
}
```

## 🎯 Fonctionnalités Avancées

### 1. Streaming de Réponses (Ollama)

```java
private void sendMessageWithStreaming(String userMessage) {
    JSONObject requestBody = new JSONObject();
    try {
        requestBody.put("model", OLLAMA_MODEL);
        requestBody.put("prompt", buildPrompt(userMessage));
        requestBody.put("stream", true); // Enable streaming
    } catch (JSONException e) {
        return;
    }
    
    Request request = new Request.Builder()
        .url(OLLAMA_BASE_URL + "/api/generate")
        .post(RequestBody.create(
            requestBody.toString(),
            MediaType.parse("application/json")
        ))
        .build();
    
    httpClient.newCall(request).enqueue(new Callback() {
        @Override
        public void onResponse(Call call, Response response) throws IOException {
            BufferedReader reader = new BufferedReader(
                new InputStreamReader(response.body().byteStream())
            );
            
            StringBuilder fullResponse = new StringBuilder();
            String line;
            
            while ((line = reader.readLine()) != null) {
                try {
                    JSONObject json = new JSONObject(line);
                    String chunk = json.getString("response");
                    fullResponse.append(chunk);
                    
                    // Update UI avec le chunk
                    requireActivity().runOnUiThread(() -> {
                        updateStreamingMessage(fullResponse.toString());
                    });
                    
                    if (json.getBoolean("done")) {
                        break;
                    }
                } catch (JSONException e) {
                    // Ignore malformed chunks
                }
            }
        }
        
        @Override
        public void onFailure(Call call, IOException e) {
            // Handle error
        }
    });
}
```

### 2. Suggestions de Questions

```java
private List<String> getSuggestedQuestions() {
    return Arrays.asList(
        "Explain quantum physics simply",
        "Help me with calculus homework",
        "What are the best study techniques?",
        "Summarize the French Revolution",
        "How does photosynthesis work?"
    );
}

private void showSuggestions() {
    ChipGroup suggestionsChipGroup = view.findViewById(R.id.suggestionsChipGroup);
    
    for (String suggestion : getSuggestedQuestions()) {
        Chip chip = new Chip(requireContext());
        chip.setText(suggestion);
        chip.setChipIcon(ContextCompat.getDrawable(requireContext(), R.drawable.ic_lightbulb));
        chip.setOnClickListener(v -> {
            messageInput.setText(suggestion);
            sendMessage();
        });
        suggestionsChipGroup.addView(chip);
    }
}
```

### 3. Sauvegarde de Conversation

```java
private void saveConversation() {
    FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
    if (user == null) return;
    
    Map<String, Object> conversation = new HashMap<>();
    conversation.put("messages", messagesToMap(messages));
    conversation.put("timestamp", FieldValue.serverTimestamp());
    conversation.put("title", generateConversationTitle());
    
    FirebaseFirestore.getInstance()
        .collection("users")
        .document(user.getUid())
        .collection("chatHistory")
        .add(conversation)
        .addOnSuccessListener(doc -> {
            Toast.makeText(requireContext(), 
                "Conversation saved", 
                Toast.LENGTH_SHORT).show();
        });
}

private List<Map<String, Object>> messagesToMap(List<ChatMessage> messages) {
    List<Map<String, Object>> result = new ArrayList<>();
    for (ChatMessage msg : messages) {
        Map<String, Object> map = new HashMap<>();
        map.put("message", msg.getMessage());
        map.put("isUser", msg.isUser());
        map.put("timestamp", msg.getTimestamp());
        result.add(map);
    }
    return result;
}
```

## 🔒 Sécurité et Bonnes Pratiques

### 1. Masquer les Clés API

```java
// Dans local.properties
GEMINI_API_KEY=your_api_key_here

// Dans build.gradle
android {
    defaultConfig {
        buildConfigField "String", "GEMINI_API_KEY", 
            "\"${project.findProperty('GEMINI_API_KEY')}\""
    }
}

// Utilisation
private static final String GEMINI_API_KEY = BuildConfig.GEMINI_API_KEY;
```

### 2. Rate Limiting

```java
private long lastRequestTime = 0;
private static final long MIN_REQUEST_INTERVAL = 1000; // 1 seconde

private boolean canSendRequest() {
    long now = System.currentTimeMillis();
    if (now - lastRequestTime < MIN_REQUEST_INTERVAL) {
        Toast.makeText(requireContext(), 
            "Please wait before sending another message", 
            Toast.LENGTH_SHORT).show();
        return false;
    }
    lastRequestTime = now;
    return true;
}
```

### 3. Filtrage de Contenu

```java
private boolean isAppropriateContent(String message) {
    String[] inappropriateWords = {"spam", "abuse", "..."};
    String lowerMessage = message.toLowerCase();
    
    for (String word : inappropriateWords) {
        if (lowerMessage.contains(word)) {
            return false;
        }
    }
    return true;
}
```

---

**Prochaine section** : [Système de Notes](./05-notes-system.md)
