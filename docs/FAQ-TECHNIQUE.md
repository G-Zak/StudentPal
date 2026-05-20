# FAQ Technique - StudentPal

## 📦 Dépendances et Technologies

### Material Design 3

**Qu'est-ce que c'est ?**
Material Design 3 (Material You) est le système de design de Google pour créer des interfaces utilisateur modernes, cohérentes et accessibles. C'est la troisième génération de Material Design, introduite avec Android 12.

**Pourquoi l'utiliser ?**
- Composants UI prêts à l'emploi (Buttons, Cards, TextFields, Chips)
- Animations et transitions fluides intégrées
- Thématisation dynamique (couleurs adaptatives)
- Accessibilité native (contraste, tailles de texte)
- Design moderne et professionnel

**Dans StudentPal :**
```gradle
implementation 'com.google.android.material:material:1.11.0'
```

Utilisé pour : MaterialButton, MaterialCardView, TextInputLayout, Chips, BottomSheetDialog, FloatingActionButton, TabLayout, etc.

---

### Express.js

**Qu'est-ce que c'est ?**
Express est un framework web minimaliste pour Node.js qui facilite la création d'APIs REST et de serveurs web.

**Pourquoi l'utiliser ?**
- Léger et rapide
- Routing simple et intuitif
- Middleware pour gérer les requêtes
- Grande communauté et écosystème riche

**Dans StudentPal :**
```javascript
const express = require('express');
const app = express();

app.get('/api/courses', (req, res) => {
  // Retourner les cours
});

app.listen(3000);
```

Utilisé pour : Créer l'API backend qui sert les cours, quiz, et gère les requêtes de l'application Android.

---

### ML Kit (OCR)

**Qu'est-ce que c'est ?**
ML Kit est une bibliothèque de machine learning mobile de Google qui offre des APIs prêtes à l'emploi pour la reconnaissance de texte (OCR), la détection de visages, la traduction, etc.

**Pourquoi l'utiliser ?**
- Reconnaissance de texte précise et rapide
- Fonctionne hors ligne (modèle on-device)
- Optimisé pour mobile
- Gratuit et facile à intégrer

**Dans StudentPal :**
```gradle
implementation 'com.google.mlkit:text-recognition:16.0.0'
```

Utilisé pour : Scanner des documents (notes de cours, livres) et extraire automatiquement le texte pour créer des notes numériques.

**Workflow :**
1. Utilisateur prend une photo ou sélectionne une image
2. ML Kit analyse l'image
3. Extrait le texte détecté
4. Affiche le texte dans un EditText modifiable
5. Utilisateur peut sauvegarder comme note

---

### Speech Recognition

**Qu'est-ce que c'est ?**
API Android native pour convertir la parole en texte en temps réel.

**Pourquoi l'utiliser ?**
- Intégré dans Android (pas de dépendance externe)
- Reconnaissance vocale précise
- Support multilingue
- Résultats en temps réel

**Dans StudentPal :**
```java
SpeechRecognizer speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context);
Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
speechRecognizer.startListening(intent);
```

Utilisé pour : Créer des notes vocales - l'utilisateur parle et le texte est transcrit automatiquement.

---

### Adapters (RecyclerView)

**Qu'est-ce que c'est ?**
Un Adapter est un pont entre les données (List, Array) et l'interface utilisateur (RecyclerView). Il crée les vues pour chaque élément de la liste.

**Pourquoi l'utiliser ?**
- Affichage efficace de listes longues
- Recyclage des vues (performance)
- Séparation données/UI
- Gestion des clics

**Dans StudentPal :**
```java
public class NotesAdapter extends RecyclerView.Adapter<NotesAdapter.ViewHolder> {
    private List<Note> notes;
    
    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        // Créer la vue
    }
    
    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        // Lier les données à la vue
        Note note = notes.get(position);
        holder.titleText.setText(note.getTitle());
    }
}
```

Utilisé pour : Afficher les listes de notes, cours, événements, badges, etc.

---

### ViewHolder

**Qu'est-ce que c'est ?**
Un ViewHolder est un pattern qui stocke les références aux vues d'un item de liste pour éviter les appels répétés à `findViewById()`.

**Pourquoi l'utiliser ?**
- Performance optimale (pas de recherche répétée de vues)
- Obligatoire avec RecyclerView
- Réduit la consommation mémoire

**Dans StudentPal :**
```java
static class ViewHolder extends RecyclerView.ViewHolder {
    TextView titleText;
    TextView dateText;
    ImageView iconView;
    
    ViewHolder(View itemView) {
        super(itemView);
        titleText = itemView.findViewById(R.id.titleText);
        dateText = itemView.findViewById(R.id.dateText);
        iconView = itemView.findViewById(R.id.iconView);
    }
}
```

---

### Utilitaires (util/)

**Qu'est-ce que c'est ?**
Classes helper réutilisables qui fournissent des fonctions communes à travers l'application.

**Contenu dans StudentPal :**

1. **IoUtils.java** - Opérations fichiers
   ```java
   public static void copyUriToFile(Context context, Uri uri, File dest) {
       // Copier un fichier depuis URI vers File
   }
   ```

2. **NetworkUtils.java** - Vérification réseau
   ```java
   public static boolean isNetworkAvailable(Context context) {
       // Vérifier si internet est disponible
   }
   ```

3. **DateUtils.java** - Formatage dates
   ```java
   public static String formatDate(long timestamp) {
       // Formater timestamp en date lisible
   }
   ```

4. **InitialAvatarDrawable.java** - Avatar avec initiales
   ```java
   public class InitialAvatarDrawable extends Drawable {
       // Dessiner un cercle avec l'initiale de l'utilisateur
   }
   ```

---

### Middlewares (Backend)

**Qu'est-ce que c'est ?**
Fonctions qui s'exécutent entre la réception d'une requête et l'envoi de la réponse. Elles peuvent modifier la requête, la réponse, ou terminer le cycle.

**Pourquoi l'utiliser ?**
- Authentification
- Logging
- Gestion d'erreurs
- Validation de données
- CORS

**Dans StudentPal :**
```javascript
// CORS Middleware
app.use(cors());

// JSON Parser Middleware
app.use(express.json());

// Custom Error Handler Middleware
app.use((err, req, res, next) => {
  console.error(err.stack);
  res.status(500).json({ error: err.message });
});
```

---

### Ollama

**Qu'est-ce que c'est ?**
Ollama est un outil qui permet d'exécuter des modèles de langage (LLM) localement sur votre machine, sans connexion internet.

**Pourquoi l'utiliser ?**
- IA locale (pas besoin d'internet)
- Confidentialité totale (données ne quittent pas l'appareil)
- Gratuit et open-source
- Réponses rapides
- Pas de limite d'utilisation

**Modèles disponibles :**
- Llama 2 (Meta)
- Mistral (Mistral AI)
- CodeLlama (programmation)
- Phi-2 (Microsoft)

**Dans StudentPal :**
```bash
# Installation
brew install ollama

# Télécharger un modèle
ollama pull llama2

# Démarrer le serveur
ollama serve
```

```java
// Requête depuis Android
OkHttpClient client = new OkHttpClient();
Request request = new Request.Builder()
    .url("http://10.0.2.2:11434/api/generate")
    .post(RequestBody.create(json, MediaType.parse("application/json")))
    .build();
```

**Workflow :**
1. Ollama tourne sur l'ordinateur (localhost:11434)
2. Android se connecte via 10.0.2.2:11434 (émulateur)
3. Envoie la question de l'utilisateur
4. Ollama génère la réponse avec le modèle local
5. Retourne la réponse à l'application
6. Si échec → Fallback vers Gemini API (cloud)

---

### CORS (Cross-Origin Resource Sharing)

**Qu'est-ce que c'est ?**
Mécanisme de sécurité qui permet à un serveur d'autoriser des requêtes provenant d'origines différentes (domaines, ports).

**Pourquoi l'utiliser ?**
- Par défaut, les navigateurs bloquent les requêtes cross-origin
- Nécessaire pour que l'app Android communique avec le backend
- Sécurise les APIs

**Dans StudentPal :**
```javascript
const cors = require('cors');
app.use(cors()); // Autorise toutes les origines

// Ou configuration spécifique
app.use(cors({
  origin: 'http://localhost:3000',
  methods: ['GET', 'POST', 'PUT', 'DELETE']
}));
```

---

### MongoDB

**Qu'est-ce que c'est ?**
MongoDB est une base de données NoSQL orientée documents qui stocke les données au format JSON (BSON).

**Est-il orienté ?**
Oui, MongoDB est **orienté documents**. Contrairement aux bases SQL (orientées tables/lignes), MongoDB stocke les données sous forme de documents JSON flexibles.

**Différences SQL vs MongoDB :**

| SQL | MongoDB |
|-----|---------|
| Table | Collection |
| Ligne | Document |
| Colonne | Champ |
| JOIN | Embedding/Référence |
| Schéma fixe | Schéma flexible |

**Pourquoi l'utiliser ?**
- Schéma flexible (pas besoin de migrations)
- Scalabilité horizontale
- Performance pour données non-relationnelles
- Requêtes puissantes (aggregation)
- JSON natif (facile avec JavaScript)

**Dans StudentPal :**
```javascript
// Document MongoDB
{
  _id: ObjectId("..."),
  title: "Web Development",
  learningPath: [
    { stepNumber: 1, title: "HTML Basics" },
    { stepNumber: 2, title: "CSS Styling" }
  ],
  tags: ["web", "frontend"]
}
```

Utilisé pour : Stocker les cours, quiz, roadmaps d'apprentissage.

---

### OkHttpClient

**Qu'est-ce que c'est ?**
Bibliothèque HTTP moderne pour Android et Java qui facilite les requêtes réseau.

**Pourquoi l'utiliser ?**
- Plus performant que HttpURLConnection
- Support HTTP/2
- Connection pooling
- Interceptors pour logging
- Gestion automatique des timeouts

**Dans StudentPal :**
```java
OkHttpClient client = new OkHttpClient.Builder()
    .connectTimeout(30, TimeUnit.SECONDS)
    .readTimeout(30, TimeUnit.SECONDS)
    .build();

Request request = new Request.Builder()
    .url("http://10.0.2.2:3000/api/courses")
    .build();

client.newCall(request).enqueue(new Callback() {
    @Override
    public void onResponse(Call call, Response response) {
        // Traiter la réponse
    }
});
```

Utilisé pour : Communiquer avec le backend Node.js et l'API Ollama.

---

### ViewPager2

**Qu'est-ce que c'est ?**
Composant Android qui permet de naviguer entre plusieurs fragments en glissant horizontalement (swipe).

**Pourquoi l'utiliser ?**
- Navigation fluide entre écrans
- Support RTL (right-to-left)
- Meilleure performance que ViewPager
- Intégration avec RecyclerView

**Dans StudentPal :**
```java
ViewPager2 viewPager = findViewById(R.id.viewPager);
AdapterViewPager adapter = new AdapterViewPager(this);
viewPager.setAdapter(adapter);
viewPager.setUserInputEnabled(false); // Désactiver le swipe

// Synchroniser avec BottomNavigationView
bottomNav.setOnItemSelectedListener(item -> {
    viewPager.setCurrentItem(position, false);
});
```

Utilisé pour : Navigation principale entre les 5 onglets (Notes, Events, Add, Chat, Profile).

---

### AppCompatActivity

**Qu'est-ce que c'est ?**
Classe de base pour les activités Android qui assure la compatibilité avec les anciennes versions d'Android.

**Pourquoi l'utiliser ?**
- Support des fonctionnalités modernes sur anciennes versions
- ActionBar/Toolbar compatible
- Thèmes Material Design
- Recommandé par Google

**Dans StudentPal :**
```java
public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
    }
}
```

Toutes les activités héritent de AppCompatActivity pour la compatibilité.

---

### Fragment

**Qu'est-ce que c'est ?**
Un Fragment est une portion réutilisable d'interface utilisateur qui peut être combinée dans une Activity.

**Pourquoi l'utiliser ?**
- Modularité (réutilisable)
- Navigation flexible
- Adapté aux tablettes (multi-panes)
- Lifecycle indépendant

**Dans StudentPal :**
```java
public class NotesFragment extends Fragment {
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_notes, container, false);
    }
}
```

Utilisé pour : Les 5 écrans principaux (Notes, Events, Add, Chat, Profile).

---

### Lifecycle (Android)

**Qu'est-ce que c'est ?**
Le cycle de vie définit les états par lesquels passe une Activity ou un Fragment (création, pause, reprise, destruction).

**États principaux :**
1. **onCreate()** - Création initiale
2. **onStart()** - Visible mais pas interactif
3. **onResume()** - Visible et interactif
4. **onPause()** - Partiellement visible
5. **onStop()** - Plus visible
6. **onDestroy()** - Destruction

**Pourquoi important ?**
- Gérer les ressources (libérer mémoire)
- Sauvegarder/restaurer l'état
- Éviter les fuites mémoire
- Optimiser la batterie

**Dans StudentPal :**
```java
@Override
public void onResume() {
    super.onResume();
    loadNotes(); // Recharger les notes au retour
}

@Override
public void onPause() {
    super.onPause();
    saveState(); // Sauvegarder l'état
}

@Override
public void onDestroy() {
    super.onDestroy();
    if (speechRecognizer != null) {
        speechRecognizer.destroy(); // Libérer les ressources
    }
}
```

---

### Repository Pattern

**Qu'est-ce que c'est ?**
Pattern architectural qui abstrait la source de données (Firestore, API, SQLite) et fournit une interface unifiée pour accéder aux données.

**Pourquoi l'utiliser ?**
- Séparation des responsabilités
- Testabilité (mock facile)
- Changement de source de données transparent
- Cache local possible

**Dans StudentPal :**
```java
public class FirestoreNotesRepository {
    private FirebaseFirestore db;
    
    public void saveNote(String title, String content, Callback callback) {
        // Logique de sauvegarde
        db.collection("users")
          .document(userId)
          .collection("notes")
          .add(noteData)
          .addOnSuccessListener(doc -> callback.onSuccess(doc.getId()));
    }
    
    public void getNotes(NotesCallback callback) {
        // Logique de récupération
    }
}
```

**Structure Firestore :**
```
db.collection("users")           // Collection racine
  .document(userId)              // Document utilisateur
  .collection("notes")           // Sous-collection notes
  .add(note)                     // Ajouter un document
```

Chaque utilisateur a ses propres sous-collections (notes, enrolledCourses, progress, etc.).

---

### IA Locale Détaillée

**Architecture complète :**

```
┌─────────────────────────────────────────┐
│         Android App (StudentPal)        │
│                                         │
│  LocalAiChatFragment                    │
│  - EditText (question utilisateur)      │
│  - RecyclerView (historique chat)       │
│  - OkHttpClient (requêtes HTTP)         │
└─────────────────────────────────────────┘
                  ↓
         HTTP POST Request
         (JSON avec prompt)
                  ↓
┌─────────────────────────────────────────┐
│    Ollama Server (localhost:11434)      │
│                                         │
│  - Reçoit la requête                    │
│  - Charge le modèle (llama2)            │
│  - Génère la réponse                    │
│  - Retourne JSON                        │
└─────────────────────────────────────────┘
                  ↓
         HTTP Response
         (JSON avec réponse)
                  ↓
┌─────────────────────────────────────────┐
│         Android App (StudentPal)        │
│                                         │
│  - Parse JSON                           │
│  - Affiche réponse dans RecyclerView    │
│  - Ajoute à l'historique                │
└─────────────────────────────────────────┘
```

**Requête JSON envoyée à Ollama :**
```json
{
  "model": "llama2",
  "prompt": "You are a helpful AI assistant for students.\n\nUser: Explain quantum physics\nAssistant: ",
  "stream": false,
  "options": {
    "temperature": 0.7,
    "top_p": 0.9,
    "max_tokens": 500
  }
}
```

**Réponse JSON d'Ollama :**
```json
{
  "model": "llama2",
  "response": "Quantum physics is the study of matter and energy at the atomic and subatomic level...",
  "done": true
}
```

**Fallback vers Gemini :**
Si Ollama échoue (pas installé, serveur arrêté, timeout), l'app bascule automatiquement vers Gemini API (Google Cloud).

**Avantages IA Locale :**
- ✅ Gratuit (pas de coût API)
- ✅ Privé (données ne quittent pas l'appareil)
- ✅ Rapide (pas de latence réseau)
- ✅ Hors ligne (fonctionne sans internet)

**Inconvénients :**
- ❌ Nécessite Ollama installé
- ❌ Consomme ressources CPU/RAM
- ❌ Modèles moins puissants que GPT-4

---

## 🎯 Résumé des Technologies Clés

| Technologie | Rôle | Pourquoi |
|-------------|------|----------|
| Material Design 3 | UI/UX | Design moderne et cohérent |
| Express.js | Backend | API REST simple et rapide |
| ML Kit | OCR | Reconnaissance texte précise |
| Speech Recognition | Voix | Transcription vocale native |
| Ollama | IA Locale | Réponses privées et gratuites |
| MongoDB | Base de données | Flexibilité et scalabilité |
| Firebase | Auth + Storage | Authentification et fichiers |
| OkHttp | Réseau | Requêtes HTTP performantes |
| ViewPager2 | Navigation | Swipe entre fragments |
| RecyclerView | Listes | Affichage efficace de données |

---

**Fin du FAQ Technique** ✅
