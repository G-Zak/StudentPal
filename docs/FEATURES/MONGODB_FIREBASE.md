# MongoDB and Firebase

StudentPal uses a hybrid backend:

- MongoDB with Mongoose in the Node.js backend for course catalog, analytics, and seeded content.
- Firebase (Firestore, Auth, Storage) is used by the Android app for user content (notes, events, progress) and authentication.

## MongoDB (backend)

- Models live under `studentpal-backend/src/models` and represent courses, analytics, and other domain objects.
- `courses.js` uses `Course` Mongoose model and supports upsert and search.
- The backend increments `useCount` to rank frequently-used courses.

## Firebase (client)

- Firestore collections documented in `FirestoreManager`.
- Authentication uses Firebase Auth (email/password, OAuth providers).
- Cloud Storage used for storing profile photos and other media assets.
- FCM (via `firebase-admin`) sends notifications and daily reminders from the backend.

## Consistency

- Firestore is treated as the source of truth for per-user content.
- Backend is authoritative for global content like courses and analytics.
- Sync patterns: Android writes to Firestore; backend reads or ingests Firestore changes as needed via admin SDK.
