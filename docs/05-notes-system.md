# 05 - Système de Notes

## 📝 Vue d'ensemble

Le système de notes de StudentPal permet aux étudiants de créer des notes de trois façons différentes :
1. **Notes textuelles** - Saisie manuelle avec éditeur
2. **Scan de documents** - OCR avec ML Kit
3. **Notes vocales** - Enregistrement et transcription audio

## 🏗️ Architecture

```
NotesFragment (Liste)
       ↓
┌──────────────────────────────────┐
│  Floating Action Button          │
│  (3 options)                     │
└──────────────────────────────────┘
       ↓
┌──────────┬──────────────┬─────────────┐
│   Text   │    Scan      │    Voice    │
│  Note    │   Document   │    Note     │
└──────────┴──────────────┴─────────────┘
       ↓          ↓              ↓
TypeNoteActivity  ScanNoteActivity  VoiceNoteActivity
       ↓          ↓              ↓
       └──────────┴──────────────┘
                  ↓
       FirestoreNotesRepository
                  ↓
            Firebase Firestore
```

## 📊 Modèle de Données

### Note.java

```java
public class Note {
    private String id;
    private String title;
    private String content;
    private String type; // "text", "scan", "voice"
    private long timestamp;
    private String userId;
    private List<String> tags;
    private String color;
    
    public Note() {
        // Required empty constructor for Firestore
    }
    
    public Note(String title, String content, String type) {
        this.id = UUID.randomUUID().toString();
        this.title = title;
        this.content = content;
        this.type = type;
        this.timestamp = System.currentTimeMillis();
        this.tags = new ArrayList<>();
        this.color = "#FFFFFF";
    }
    
    // Getters and Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    
    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    
    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = tags; }
    
    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }
    
    // Helper methods
    public String getFormattedDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }
    
    public String getPreview() {
        if (content == null || content.isEmpty()) return "";
        return content.length() > 100 
            ? content.substring(0, 100) + "..." 
            : content;
    }
}
```

## 🗂️ Repository Pattern

### FirestoreNotesRepository.java

```java
public class FirestoreNotesRepository {
    private static final String TAG = "FirestoreNotes";
    private static final String COLLECTION_USERS = "users";
    private static final String COLLECTION_NOTES = "notes";
    
    private final FirebaseFirestore db;
    private final FirebaseAuth auth;
    
    public FirestoreNotesRepository(FirebaseFirestore db, FirebaseAuth auth) {
        this.db = db;
        this.auth = auth;
    }
    
    // Sauvegarder une note
    public void saveNote(String title, String content, String type, SaveCallback callback) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            callback.onFailure(new Exception("User not authenticated"));
            return;
        }
        
        // Validation
        if (title == null || title.trim().isEmpty()) {
            callback.onFailure(new Exception("Title is required"));
            return;
        }
        
        // Préparer les données
        Map<String, Object> noteData = new HashMap<>();
        noteData.put("title", title.trim());
        noteData.put("content", content != null ? content.trim() : "");
        noteData.put("type", type);
        noteData.put("timestamp", FieldValue.serverTimestamp());
        noteData.put("userId", user.getUid());
        noteData.put("tags", new ArrayList<String>());
        noteData.put("color", "#FFFFFF");
        
        Log.d(TAG, "Saving note: " + title);
        
        // Sauvegarder dans Firestore
        db.collection(COLLECTION_USERS)
          .document(user.getUid())
          .collection(COLLECTION_NOTES)
          .add(noteData)
          .addOnSuccessListener(documentReference -> {
              Log.d(TAG, "Note saved with ID: " + documentReference.getId());
              callback.onSuccess(documentReference.getId());
          })
          .addOnFailureListener(e -> {
              Log.e(TAG, "Error saving note", e);
              callback.onFailure(e);
          });
    }
    
    // Récupérer toutes les notes
    public void getNotes(NotesCallback callback) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            callback.onFailure(new Exception("User not authenticated"));
            return;
        }
        
        Log.d(TAG, "Fetching notes for user: " + user.getUid());
        
        db.collection(COLLECTION_USERS)
          .document(user.getUid())
          .collection(COLLECTION_NOTES)
          .orderBy("timestamp", Query.Direction.DESCENDING)
          .get()
          .addOnSuccessListener(querySnapshot -> {
              List<Note> notes = new ArrayList<>();
              for (QueryDocumentSnapshot document : querySnapshot) {
                  Note note = document.toObject(Note.class);
                  note.setId(document.getId());
                  notes.add(note);
              }
              Log.d(TAG, "Fetched " + notes.size() + " notes");
              callback.onSuccess(notes);
          })
          .addOnFailureListener(e -> {
              Log.e(TAG, "Error fetching notes", e);
              callback.onFailure(e);
          });
    }
    
    // Mettre à jour une note
    public void updateNote(String noteId, String title, String content, UpdateCallback callback) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            callback.onFailure(new Exception("User not authenticated"));
            return;
        }
        
        Map<String, Object> updates = new HashMap<>();
        updates.put("title", title.trim());
        updates.put("content", content.trim());
        updates.put("timestamp", FieldValue.serverTimestamp());
        
        db.collection(COLLECTION_USERS)
          .document(user.getUid())
          .collection(COLLECTION_NOTES)
          .document(noteId)
          .update(updates)
          .addOnSuccessListener(aVoid -> {
              Log.d(TAG, "Note updated: " + noteId);
              callback.onSuccess();
          })
          .addOnFailureListener(e -> {
              Log.e(TAG, "Error updating note", e);
              callback.onFailure(e);
          });
    }
    
    // Supprimer une note
    public void deleteNote(String noteId, DeleteCallback callback) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            callback.onFailure(new Exception("User not authenticated"));
            return;
        }
        
        db.collection(COLLECTION_USERS)
          .document(user.getUid())
          .collection(COLLECTION_NOTES)
          .document(noteId)
          .delete()
          .addOnSuccessListener(aVoid -> {
              Log.d(TAG, "Note deleted: " + noteId);
              callback.onSuccess();
          })
          .addOnFailureListener(e -> {
              Log.e(TAG, "Error deleting note", e);
              callback.onFailure(e);
          });
    }
    
    // Rechercher des notes
    public void searchNotes(String query, NotesCallback callback) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            callback.onFailure(new Exception("User not authenticated"));
            return;
        }
        
        db.collection(COLLECTION_USERS)
          .document(user.getUid())
          .collection(COLLECTION_NOTES)
          .orderBy("timestamp", Query.Direction.DESCENDING)
          .get()
          .addOnSuccessListener(querySnapshot -> {
              List<Note> notes = new ArrayList<>();
              String lowerQuery = query.toLowerCase();
              
              for (QueryDocumentSnapshot document : querySnapshot) {
                  Note note = document.toObject(Note.class);
                  note.setId(document.getId());
                  
                  // Recherche dans titre et contenu
                  if (note.getTitle().toLowerCase().contains(lowerQuery) ||
                      note.getContent().toLowerCase().contains(lowerQuery)) {
                      notes.add(note);
                  }
              }
              
              callback.onSuccess(notes);
          })
          .addOnFailureListener(e -> callback.onFailure(e));
    }
    
    // Callbacks
    public interface SaveCallback {
        void onSuccess(String noteId);
        void onFailure(Exception e);
    }
    
    public interface NotesCallback {
        void onSuccess(List<Note> notes);
        void onFailure(Exception e);
    }
    
    public interface UpdateCallback {
        void onSuccess();
        void onFailure(Exception e);
    }
    
    public interface DeleteCallback {
        void onSuccess();
        void onFailure(Exception e);
    }
}
```

## 📱 Interface Utilisateur

### NotesFragment.java

```java
public class NotesFragment extends Fragment {
    private RecyclerView notesRecyclerView;
    private NotesAdapter notesAdapter;
    private List<Note> notesList;
    private FirestoreNotesRepository notesRepository;
    private FloatingActionButton fabAddNote;
    private ProgressBar loadingProgress;
    private TextView emptyStateText;
    private SearchView searchView;
    
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        notesRepository = new FirestoreNotesRepository(
            FirebaseFirestore.getInstance(),
            FirebaseAuth.getInstance()
        );
        notesList = new ArrayList<>();
    }
    
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_notes, container, false);
    }
    
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        initViews(view);
        setupRecyclerView();
        setupFab();
        setupSearch();
        loadNotes();
    }
    
    private void initViews(View view) {
        notesRecyclerView = view.findViewById(R.id.notesRecyclerView);
        fabAddNote = view.findViewById(R.id.fabAddNote);
        loadingProgress = view.findViewById(R.id.loadingProgress);
        emptyStateText = view.findViewById(R.id.emptyStateText);
        searchView = view.findViewById(R.id.searchView);
    }
    
    private void setupRecyclerView() {
        notesAdapter = new NotesAdapter(notesList, new NotesAdapter.NoteClickListener() {
            @Override
            public void onNoteClick(Note note) {
                openNoteDetail(note);
            }
            
            @Override
            public void onNoteLongClick(Note note) {
                showNoteOptions(note);
            }
        });
        
        notesRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        notesRecyclerView.setAdapter(notesAdapter);
    }
    
    private void setupFab() {
        fabAddNote.setOnClickListener(v -> showAddNoteOptions());
    }
    
    private void showAddNoteOptions() {
        BottomSheetDialog bottomSheet = new BottomSheetDialog(requireContext());
        View sheetView = LayoutInflater.from(requireContext())
            .inflate(R.layout.bottom_sheet_add_note, null);
        
        sheetView.findViewById(R.id.optionTextNote).setOnClickListener(v -> {
            bottomSheet.dismiss();
            startActivity(new Intent(requireContext(), TypeNoteActivity.class));
        });
        
        sheetView.findViewById(R.id.optionScanNote).setOnClickListener(v -> {
            bottomSheet.dismiss();
            startActivity(new Intent(requireContext(), ScanNoteActivity.class));
        });
        
        sheetView.findViewById(R.id.optionVoiceNote).setOnClickListener(v -> {
            bottomSheet.dismiss();
            startActivity(new Intent(requireContext(), VoiceNoteActivity.class));
        });
        
        bottomSheet.setContentView(sheetView);
        bottomSheet.show();
    }
    
    private void setupSearch() {
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                searchNotes(query);
                return true;
            }
            
            @Override
            public boolean onQueryTextChange(String newText) {
                if (newText.isEmpty()) {
                    loadNotes();
                } else {
                    searchNotes(newText);
                }
                return true;
            }
        });
    }
    
    private void loadNotes() {
        showLoading(true);
        
        notesRepository.getNotes(new FirestoreNotesRepository.NotesCallback() {
            @Override
            public void onSuccess(List<Note> notes) {
                if (!isAdded()) return;
                
                notesList.clear();
                notesList.addAll(notes);
                notesAdapter.notifyDataSetChanged();
                
                showLoading(false);
                updateEmptyState();
            }
            
            @Override
            public void onFailure(Exception e) {
                if (!isAdded()) return;
                
                showLoading(false);
                Toast.makeText(requireContext(), 
                    "Failed to load notes: " + e.getMessage(), 
                    Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private void searchNotes(String query) {
        showLoading(true);
        
        notesRepository.searchNotes(query, new FirestoreNotesRepository.NotesCallback() {
            @Override
            public void onSuccess(List<Note> notes) {
                if (!isAdded()) return;
                
                notesList.clear();
                notesList.addAll(notes);
                notesAdapter.notifyDataSetChanged();
                
                showLoading(false);
                updateEmptyState();
            }
            
            @Override
            public void onFailure(Exception e) {
                if (!isAdded()) return;
                showLoading(false);
            }
        });
    }
    
    private void showNoteOptions(Note note) {
        new AlertDialog.Builder(requireContext())
            .setTitle(note.getTitle())
            .setItems(new String[]{"Edit", "Delete", "Share"}, (dialog, which) -> {
                switch (which) {
                    case 0: // Edit
                        editNote(note);
                        break;
                    case 1: // Delete
                        deleteNote(note);
                        break;
                    case 2: // Share
                        shareNote(note);
                        break;
                }
            })
            .show();
    }
    
    private void deleteNote(Note note) {
        new AlertDialog.Builder(requireContext())
            .setTitle("Delete Note")
            .setMessage("Are you sure you want to delete this note?")
            .setPositiveButton("Delete", (dialog, which) -> {
                notesRepository.deleteNote(note.getId(), 
                    new FirestoreNotesRepository.DeleteCallback() {
                        @Override
                        public void onSuccess() {
                            if (!isAdded()) return;
                            Toast.makeText(requireContext(), 
                                "Note deleted", 
                                Toast.LENGTH_SHORT).show();
                            loadNotes();
                        }
                        
                        @Override
                        public void onFailure(Exception e) {
                            if (!isAdded()) return;
                            Toast.makeText(requireContext(), 
                                "Failed to delete note", 
                                Toast.LENGTH_SHORT).show();
                        }
                    });
            })
            .setNegativeButton("Cancel", null)
            .show();
    }
    
    private void shareNote(Note note) {
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, note.getTitle());
        shareIntent.putExtra(Intent.EXTRA_TEXT, note.getContent());
        startActivity(Intent.createChooser(shareIntent, "Share note via"));
    }
    
    private void showLoading(boolean show) {
        loadingProgress.setVisibility(show ? View.VISIBLE : View.GONE);
        notesRecyclerView.setVisibility(show ? View.GONE : View.VISIBLE);
    }
    
    private void updateEmptyState() {
        if (notesList.isEmpty()) {
            emptyStateText.setVisibility(View.VISIBLE);
            notesRecyclerView.setVisibility(View.GONE);
        } else {
            emptyStateText.setVisibility(View.GONE);
            notesRecyclerView.setVisibility(View.VISIBLE);
        }
    }
    
    @Override
    public void onResume() {
        super.onResume();
        loadNotes(); // Recharger les notes au retour
    }
}
```

## 🎨 Adapter RecyclerView

### NotesAdapter.java

```java
public class NotesAdapter extends RecyclerView.Adapter<NotesAdapter.NoteViewHolder> {
    private List<Note> notes;
    private NoteClickListener listener;
    
    public interface NoteClickListener {
        void onNoteClick(Note note);
        void onNoteLongClick(Note note);
    }
    
    public NotesAdapter(List<Note> notes, NoteClickListener listener) {
        this.notes = notes;
        this.listener = listener;
    }
    
    @NonNull
    @Override
    public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_note, parent, false);
        return new NoteViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
        Note note = notes.get(position);
        
        holder.titleText.setText(note.getTitle());
        holder.contentPreview.setText(note.getPreview());
        holder.dateText.setText(note.getFormattedDate());
        
        // Icône selon le type
        int iconRes = getIconForType(note.getType());
        holder.typeIcon.setImageResource(iconRes);
        
        // Couleur de fond
        try {
            int color = Color.parseColor(note.getColor());
            holder.cardView.setCardBackgroundColor(color);
        } catch (Exception e) {
            // Couleur par défaut
        }
        
        // Click listeners
        holder.itemView.setOnClickListener(v -> listener.onNoteClick(note));
        holder.itemView.setOnLongClickListener(v -> {
            listener.onNoteLongClick(note);
            return true;
        });
    }
    
    @Override
    public int getItemCount() {
        return notes.size();
    }
    
    private int getIconForType(String type) {
        switch (type) {
            case "text":
                return R.drawable.ic_text_note;
            case "scan":
                return R.drawable.ic_scan;
            case "voice":
                return R.drawable.ic_mic;
            default:
                return R.drawable.ic_note;
        }
    }
    
    static class NoteViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardView;
        TextView titleText;
        TextView contentPreview;
        TextView dateText;
        ImageView typeIcon;
        
        NoteViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = (MaterialCardView) itemView;
            titleText = itemView.findViewById(R.id.noteTitle);
            contentPreview = itemView.findViewById(R.id.notePreview);
            dateText = itemView.findViewById(R.id.noteDate);
            typeIcon = itemView.findViewById(R.id.noteTypeIcon);
        }
    }
}
```

---

**Prochaine section** : [Caméra et Reconnaissance Vocale](./06-camera-voice.md)
