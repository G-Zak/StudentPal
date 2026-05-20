# 02 - Architecture de l'Application

## 🏛️ Architecture Globale

StudentPal utilise une architecture **MVVM-like** (Model-View-ViewModel) adaptée pour Android avec une séparation claire des responsabilités.

## 📐 Pattern Architectural

```
┌─────────────────────────────────────────────────────────┐
│                    PRESENTATION LAYER                    │
│  (Activities, Fragments, Adapters, ViewHolders)         │
└─────────────────────────────────────────────────────────┘
                          ↓ ↑
┌─────────────────────────────────────────────────────────┐
│                      DATA LAYER                          │
│         (Repositories, Data Sources)                     │
└─────────────────────────────────────────────────────────┘
                          ↓ ↑
┌─────────────────────────────────────────────────────────┐
│                   EXTERNAL SERVICES                      │
│  (Firebase, Backend API, Local Storage, ML Kit)         │
└─────────────────────────────────────────────────────────┘
```

## 📦 Structure des Packages

### 1. **presenter/** - Couche Présentation

Contient toutes les classes UI (Activities et Fragments).

```
presenter/
├── activity/
│   ├── MainActivity.java              # Navigation principale
│   ├── CourseDetailActivity.java      # Détails d'un cours
│   ├── QuizActivity.java              # Interface de quiz
│   ├── TypeNoteActivity.java          # Saisie de note texte
│   ├── ScanNoteActivity.java          # Scan de document
│   ├── VoiceNoteActivity.java         # Note vocale
│   ├── ProfileCameraActivity.java     # Capture photo profil
│   └── InterestSelectionActivity.java # Sélection d'intérêts
│
└── fragments/
    ├── NotesFragment.java             # Liste des notes
    ├── EventsFragment.java            # Événements + Maps
    ├── AddFragment.java               # Catalogue de cours
    ├── LocalAiChatFragment.java       # Chat IA
    ├── Profile_Fragment.java          # Profil utilisateur
    └── ExploreFragment.java           # Carte Google Maps
```

### 2. **data/** - Couche Données

Gère l'accès aux données et la logique métier.

```
data/
├── FirestoreNotesRepository.java      # CRUD notes Firestore
├── CourseRepository.java              # Gestion des cours
├── QuizRepository.java                # Gestion des quiz
├── ProgressRepository.java            # Suivi progression
├── EventsRepository.java              # Événements Eventbrite
└── MockCourses.java                   # Données mock pour démo
```

**Responsabilités** :
- Abstraction de la source de données
- Gestion du cache local
- Transformation des données
- Gestion des erreurs réseau

### 3. **domain/** - Modèles et Adapters

Contient les modèles de données et les adapters RecyclerView.

```
domain/
├── model/
│   ├── Note.java                      # Modèle de note
│   ├── CourseModel.java               # Modèle de cours
│   ├── QuizModel.java                 # Modèle de quiz
│   └── EventModel.java                # Modèle d'événement
│
└── adapter/
    ├── NotesAdapter.java              # Adapter liste notes
    ├── CoursesAdapter.java            # Adapter catalogue cours
    ├── EventsAdapter.java             # Adapter événements
    ├── ProfileMiniCourseAdapter.java  # Adapter cours profil
    └── ProfileBadgeAdapter.java       # Adapter badges
```

### 4. **util/** - Utilitaires

Classes helper et utilitaires réutilisables.

```
util/
├── IoUtils.java                       # Opérations fichiers
├── NetworkUtils.java                  # Vérification réseau
├── DateUtils.java                     # Formatage dates
└── InitialAvatarDrawable.java         # Avatar avec initiales
```

## 🔄 Flux de Données Détaillé

### Exemple : Sauvegarde d'une Note

```java
// 1. USER ACTION (UI Layer)
TypeNoteActivity.saveNote() {
    String title = titleEditText.getText().toString();
    String content = contentEditText.getText().toString();
    
    // 2. CALL REPOSITORY (Data Layer)
    notesRepository.saveNote(title, content, new Callback() {
        @Override
        public void onSuccess() {
            // 3. UPDATE UI
            Toast.makeText(this, "Note saved", LENGTH_SHORT).show();
            finish();
        }
        
        @Override
        public void onFailure(Exception e) {
            // Handle error
        }
    });
}

// 4. REPOSITORY (Data Layer)
FirestoreNotesRepository.saveNote(title, content, callback) {
    // Validation
    if (title.trim().isEmpty()) {
        callback.onFailure(new Exception("Title required"));
        return;
    }
    
    // 5. FIRESTORE CALL (External Service)
    Map<String, Object> note = new HashMap<>();
    note.put("title", title.trim());
    note.put("content", content.trim());
    note.put("timestamp", FieldValue.serverTimestamp());
    
    db.collection("users")
      .document(userId)
      .collection("notes")
      .add(note)
      .addOnSuccessListener(doc -> callback.onSuccess())
      .addOnFailureListener(e -> callback.onFailure(e));
}
```

## 🎯 Principes de Conception

### 1. **Separation of Concerns**

Chaque couche a une responsabilité unique :
- **Presenter** : Affichage et interaction utilisateur
- **Data** : Logique métier et accès données
- **Domain** : Modèles et structures de données

### 2. **Dependency Injection (Manuel)**

```java
public class NotesFragment extends Fragment {
    private FirestoreNotesRepository notesRepository;
    
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Injection manuelle
        notesRepository = new FirestoreNotesRepository(
            FirebaseFirestore.getInstance(),
            FirebaseAuth.getInstance()
        );
    }
}
```

### 3. **Repository Pattern**

Abstraction de la source de données :

```java
public interface NotesRepository {
    void saveNote(String title, String content, Callback callback);
    void getNotes(NotesCallback callback);
    void deleteNote(String noteId, Callback callback);
}

// Implémentation Firestore
public class FirestoreNotesRepository implements NotesRepository {
    // Implementation avec Firestore
}

// Possible implémentation Room (SQLite)
public class RoomNotesRepository implements NotesRepository {
    // Implementation avec Room
}
```

### 4. **Callback Pattern**

Gestion asynchrone sans RxJava/Coroutines :

```java
public interface Callback {
    void onSuccess();
    void onFailure(Exception e);
}

public interface DataCallback<T> {
    void onSuccess(T data);
    void onFailure(Exception e);
}
```

## 🔌 Intégration des Services

### Firebase Services

```java
// Singleton pattern pour Firebase instances
public class FirebaseManager {
    private static FirebaseAuth auth;
    private static FirebaseFirestore firestore;
    private static FirebaseStorage storage;
    
    public static FirebaseAuth getAuth() {
        if (auth == null) {
            auth = FirebaseAuth.getInstance();
        }
        return auth;
    }
    
    // Similar for other services...
}
```

### Backend API

```java
public class ApiClient {
    private static final String BASE_URL = "http://10.0.2.2:3000/api/";
    
    public static void getCourses(CoursesCallback callback) {
        OkHttpClient client = new OkHttpClient();
        Request request = new Request.Builder()
            .url(BASE_URL + "courses")
            .build();
            
        client.newCall(request).enqueue(new okhttp3.Callback() {
            @Override
            public void onResponse(Call call, Response response) {
                // Parse JSON and callback
            }
            
            @Override
            public void onFailure(Call call, IOException e) {
                callback.onFailure(e);
            }
        });
    }
}
```

## 📱 Navigation Architecture

### ViewPager2 + BottomNavigationView

```java
public class MainActivity extends AppCompatActivity {
    private ViewPager2 viewPager;
    private BottomNavigationView bottomNav;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Setup ViewPager with 5 fragments
        AdapterViewPager adapter = new AdapterViewPager(this);
        viewPager.setAdapter(adapter);
        viewPager.setUserInputEnabled(false); // Disable swipe
        
        // Sync with bottom navigation
        bottomNav.setOnItemSelectedListener(item -> {
            switch (item.getItemId()) {
                case R.id.nav_notes:
                    viewPager.setCurrentItem(0, false);
                    return true;
                case R.id.nav_events:
                    viewPager.setCurrentItem(1, false);
                    return true;
                // ... autres onglets
            }
            return false;
        });
    }
}
```

### Fragment Adapter

```java
public class AdapterViewPager extends FragmentStateAdapter {
    public AdapterViewPager(@NonNull FragmentActivity activity) {
        super(activity);
    }
    
    @NonNull
    @Override
    public Fragment createFragment(int position) {
        switch (position) {
            case 0: return new NotesFragment();
            case 1: return new EventsFragment();
            case 2: return new AddFragment();
            case 3: return new LocalAiChatFragment();
            case 4: return new Profile_Fragment();
            default: return new NotesFragment();
        }
    }
    
    @Override
    public int getItemCount() {
        return 5;
    }
}
```

## 🔒 Gestion des Permissions

```java
public class PermissionManager {
    public static final int CAMERA_PERMISSION = 100;
    public static final int LOCATION_PERMISSION = 101;
    public static final int AUDIO_PERMISSION = 102;
    
    public static boolean hasPermission(Context context, String permission) {
        return ContextCompat.checkSelfPermission(context, permission)
            == PackageManager.PERMISSION_GRANTED;
    }
    
    public static void requestPermission(Activity activity, 
                                        String permission, 
                                        int requestCode) {
        ActivityCompat.requestPermissions(
            activity, 
            new String[]{permission}, 
            requestCode
        );
    }
}
```

## 🧪 Testabilité

L'architecture permet de tester chaque couche indépendamment :

```java
// Test du Repository (mock Firestore)
@Test
public void testSaveNote() {
    FirebaseFirestore mockDb = mock(FirebaseFirestore.class);
    FirestoreNotesRepository repo = new FirestoreNotesRepository(mockDb, mockAuth);
    
    repo.saveNote("Test", "Content", new Callback() {
        @Override
        public void onSuccess() {
            assertTrue(true);
        }
    });
}
```

---

**Prochaine section** : [Backend Node.js](./03-backend-nodejs.md)
