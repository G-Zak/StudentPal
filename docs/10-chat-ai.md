# 10 - Chat IA Local

## 🤖 Architecture

Voir documentation détaillée dans [04-ai-integration.md](./04-ai-integration.md)

## 🔑 Points Clés

- **Ollama Local** : http://10.0.2.2:11434
- **Gemini Fallback** : API cloud si local échoue
- **Streaming** : Réponses en temps réel
- **Contexte** : Historique des 5 derniers messages
- **Sauvegarde** : Conversations dans Firestore

## 📱 LocalAiChatFragment

```java
public class LocalAiChatFragment extends Fragment {
    private RecyclerView chatRecyclerView;
    private EditText messageInput;
    private ChatAdapter chatAdapter;
    
    private void sendMessage() {
        // Try Ollama first
        sendMessageToOllama(message);
        // Fallback to Gemini if fails
    }
}
```

---

**Prochaine section** : [Profil](./11-profile.md)
