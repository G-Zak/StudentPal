# 15 - Firebase Integration

## 🔥 Services Firebase Utilisés

1. **Firebase Authentication** - Authentification utilisateurs
2. **Cloud Firestore** - Base de données NoSQL
3. **Firebase Storage** - Stockage de fichiers (avatars)
4. **Firebase Cloud Messaging** - Notifications (optionnel)

## 📦 Configuration

### build.gradle (project)

```gradle
buildscript {
    dependencies {
        classpath 'com.google.gms:google-services:4.4.0'
    }
}
```

### build.gradle (app)

```gradle
plugins {
    id 'com.google.gms.google-services'
}

dependencies {
    // Firebase BoM
    implementation platform('com.google.firebase:firebase-bom:32.7.0')
    
    // Firebase services
    implementation 'com.google.firebase:firebase-auth'
    implementation 'com.google.firebase:firebase-firestore'
    implementation 'com.google.firebase:firebase-storage'
    implementation 'com.google.firebase:firebase-analytics'
}
```

### google-services.json

Télécharger depuis Firebase Console et placer dans `app/`

## 🔐 Firebase Authentication

### Configuration

```java
public class FirebaseManager {
    private static FirebaseAuth auth;
    
    public static FirebaseAuth getAuth() {
        if (auth == null) {
            auth = FirebaseAuth.getInstance();
        }
        return auth;
    }
}
```

### Email/Password

```java
// Sign Up
FirebaseAuth.getInstance()
    .createUserWithEmailAndPassword(email, password)
    .addOnSuccessListener(authResult -> {
        FirebaseUser user = authResult.getUser();
        // Success
    })
    .addOnFailureListener(e -> {
        // Error
    });

// Sign In
FirebaseAuth.getInstance()
    .signInWithEmailAndPassword(email, password)
    .addOnSuccessListener(authResult -> {
        // Success
    })
    .addOnFailureListener(e -> {
        // Error
    });

// Sign Out
FirebaseAuth.getInstance().signOut();

// Get Current User
FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
if (user != null) {
    String uid = user.getUid();
    String email = user.getEmail();
}
```

### GitHub OAuth

```java
OAuthProvider.Builder provider = OAuthProvider.newBuilder("github.com");
provider.setScopes(Arrays.asList("user:email"));

FirebaseAuth.getInstance()
    .startActivityForSignInWithProvider(activity, provider.build())
    .addOnSuccessListener(authResult -> {
        // Success
    })
    .addOnFailureListener(e -> {
        // Error
    });
```

## 📊 Cloud Firestore

### Structure de Données

```
users/
  {userId}/
    - fullName: string
    - email: string
    - university: string
    - city: string
    - fieldOfStudy: string
    - interests: array
    - createdAt: timestamp
    
    notes/
      {noteId}/
        - title: string
        - content: string
        - type: string
        - timestamp: timestamp
        - tags: array
        - color: string
    
    enrolledCourses/
      {courseId}/
        - enrolledAt: timestamp
    
    progress/
      {courseId}/
        - completedSteps: array
        - lastAccessedAt: timestamp
    
    quizAttempts/
      {attemptId}/
        - courseId: string
        - stepNumber: number
        - score: number
        - passed: boolean
        - answers: array
        - attemptedAt: timestamp
    
    progressLog/
      {date}/
        - at: timestamp
        - activities: array
    
    chatHistory/
      {conversationId}/
        - messages: array
        - timestamp: timestamp
        - title: string
```

### CRUD Operations

```java
FirebaseFirestore db = FirebaseFirestore.getInstance();

// CREATE
Map<String, Object> data = new HashMap<>();
data.put("title", "My Note");
data.put("content", "Note content");
data.put("timestamp", FieldValue.serverTimestamp());

db.collection("users")
  .document(userId)
  .collection("notes")
  .add(data)
  .addOnSuccessListener(docRef -> {
      String noteId = docRef.getId();
  });

// READ
db.collection("users")
  .document(userId)
  .collection("notes")
  .orderBy("timestamp", Query.Direction.DESCENDING)
  .get()
  .addOnSuccessListener(querySnapshot -> {
      for (QueryDocumentSnapshot doc : querySnapshot) {
          Note note = doc.toObject(Note.class);
          note.setId(doc.getId());
      }
  });

// UPDATE
db.collection("users")
  .document(userId)
  .collection("notes")
  .document(noteId)
  .update("title", "Updated Title")
  .addOnSuccessListener(aVoid -> {
      // Success
  });

// DELETE
db.collection("users")
  .document(userId)
  .collection("notes")
  .document(noteId)
  .delete()
  .addOnSuccessListener(aVoid -> {
      // Success
  });
```

### Queries Avancées

```java
// Where clause
db.collection("users")
  .document(userId)
  .collection("notes")
  .whereEqualTo("type", "scan")
  .get();

// Multiple conditions
db.collection("users")
  .document(userId)
  .collection("quizAttempts")
  .whereEqualTo("passed", true)
  .whereGreaterThan("score", 70)
  .get();

// Limit
db.collection("users")
  .document(userId)
  .collection("notes")
  .orderBy("timestamp", Query.Direction.DESCENDING)
  .limit(10)
  .get();

// Real-time listener
db.collection("users")
  .document(userId)
  .collection("notes")
  .addSnapshotListener((snapshots, error) -> {
      if (error != null) return;
      
      for (DocumentChange dc : snapshots.getDocumentChanges()) {
          switch (dc.getType()) {
              case ADDED:
                  // New document
                  break;
              case MODIFIED:
                  // Modified document
                  break;
              case REMOVED:
                  // Removed document
                  break;
          }
      }
  });
```

### Batch Operations

```java
WriteBatch batch = db.batch();

// Add multiple operations
DocumentReference ref1 = db.collection("users").document(userId)
    .collection("notes").document();
batch.set(ref1, note1Data);

DocumentReference ref2 = db.collection("users").document(userId)
    .collection("notes").document();
batch.set(ref2, note2Data);

// Commit batch
batch.commit()
    .addOnSuccessListener(aVoid -> {
        // All operations succeeded
    })
    .addOnFailureListener(e -> {
        // At least one operation failed
    });
```

## 📁 Firebase Storage

### Upload File

```java
FirebaseStorage storage = FirebaseStorage.getInstance();
StorageReference storageRef = storage.getReference();

// Upload avatar
StorageReference avatarRef = storageRef
    .child("avatars")
    .child(userId + ".jpg");

Uri fileUri = Uri.fromFile(new File(localPath));

avatarRef.putFile(fileUri)
    .addOnSuccessListener(taskSnapshot -> {
        // Get download URL
        avatarRef.getDownloadUrl()
            .addOnSuccessListener(uri -> {
                String downloadUrl = uri.toString();
                // Save URL to Firestore or SharedPreferences
            });
    })
    .addOnFailureListener(e -> {
        // Error
    })
    .addOnProgressListener(snapshot -> {
        double progress = (100.0 * snapshot.getBytesTransferred()) 
            / snapshot.getTotalByteCount();
        // Update progress bar
    });
```

### Download File

```java
StorageReference avatarRef = storageRef
    .child("avatars")
    .child(userId + ".jpg");

// Get download URL
avatarRef.getDownloadUrl()
    .addOnSuccessListener(uri -> {
        // Load with Glide
        Glide.with(context)
            .load(uri)
            .into(imageView);
    })
    .addOnFailureListener(e -> {
        // File doesn't exist
    });

// Download to local file
File localFile = new File(context.getFilesDir(), "avatar.jpg");

avatarRef.getFile(localFile)
    .addOnSuccessListener(taskSnapshot -> {
        // File downloaded
    })
    .addOnFailureListener(e -> {
        // Error
    });
```

### Delete File

```java
StorageReference avatarRef = storageRef
    .child("avatars")
    .child(userId + ".jpg");

avatarRef.delete()
    .addOnSuccessListener(aVoid -> {
        // File deleted
    })
    .addOnFailureListener(e -> {
        // Error
    });
```

## 🔒 Security Rules

### Firestore Rules

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    // Users can only access their own data
    match /users/{userId} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
      
      // Subcollections inherit parent rules
      match /{document=**} {
        allow read, write: if request.auth != null && request.auth.uid == userId;
      }
    }
    
    // Public courses (read-only from backend)
    match /courses/{courseId} {
      allow read: if request.auth != null;
      allow write: if false; // Only backend can write
    }
  }
}
```

### Storage Rules

```javascript
rules_version = '2';
service firebase.storage {
  match /b/{bucket}/o {
    // Avatars
    match /avatars/{userId}.jpg {
      allow read: if request.auth != null;
      allow write: if request.auth != null && request.auth.uid == userId;
      allow delete: if request.auth != null && request.auth.uid == userId;
    }
  }
}
```

## 📊 Analytics (Optionnel)

```java
FirebaseAnalytics analytics = FirebaseAnalytics.getInstance(context);

// Log event
Bundle bundle = new Bundle();
bundle.putString("note_type", "scan");
bundle.putString("note_id", noteId);
analytics.logEvent("note_created", bundle);

// Set user property
analytics.setUserProperty("university", "MIT");

// Screen tracking
analytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, new Bundle() {{
    putString(FirebaseAnalytics.Param.SCREEN_NAME, "Notes");
    putString(FirebaseAnalytics.Param.SCREEN_CLASS, "NotesFragment");
}});
```

---

**Prochaine section** : [MongoDB](./16-mongodb.md)
