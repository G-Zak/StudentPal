# StudentPal

An all-in-one Android app for students: take notes by typing, dictating or scanning them with the camera, follow courses with roadmaps and quizzes, find study spots and events nearby, and ask an AI assistant that runs **on the phone itself**, grounded in your own notes.

The project has two parts: the Android app (Java) and a Node.js + MongoDB backend.

> **Try it without an account:** on the sign-in screen, tap **Explore the demo**. It opens a temporary guest session (Firebase anonymous sign-in) with no registration and no stored personal data.

## Features

**Notes**
- Typed notes, voice notes with speech-to-text, and scanned notes with on-device text recognition (ML Kit OCR)
- Notes sync to Cloud Firestore, private to each user

**On-device AI assistant**
- Chat with a local LLM (Qwen2.5-1.5B) running offline through MediaPipe LLM Inference; the model is downloaded in the background with WorkManager
- Retrieval-augmented answers: relevant chunks of your notes are pulled from a local ObjectBox store and given to the model as context
- Cloud fallback and study helpers using the Google Gemini API

**Learning**
- Course catalog with step-by-step roadmaps, auto-generated quizzes and progress tracking
- Profile with a radar chart of progress per interest (MPAndroidChart), study streaks and statistics
- Custom avatar from the camera (CameraX, ML Kit face mesh, uCrop)

**Explore**
- Google Maps with nearby study spots (Places API) and student events (Eventbrite API)
- Create and share events; reminders and alarms for upcoming ones

## Architecture

```
┌─────────────────────────── Android app (Java) ───────────────────────────┐
│ presenter/   Activities, Fragments, bottom sheets (UI)                   │
│ domain/      Models, ViewModels, adapters                                │
│ data/        Repositories · Firestore · Retrofit API clients · local AI  │
│ workers/     Background model download (WorkManager)                     │
└───────┬──────────────────┬──────────────────────┬────────────────────────┘
        │                  │                      │
 Firebase Auth +     Node.js API (/api/v1)   On-device: MediaPipe LLM,
 Cloud Firestore     Express · MongoDB       ML Kit, ObjectBox
                     Firebase token auth
```

The backend verifies Firebase ID tokens on every request and serves courses, notes, analytics, maps and notifications. It is secured with Helmet, CORS and rate limiting, and ships with a Dockerfile, Docker Compose and a Railway deploy config.

## Tech stack

| Area | Technologies |
|---|---|
| Android | Java, Material Design 3, Fragments, LiveData / ViewModel, RecyclerView, Glide, Lottie |
| Data & sync | Firebase Authentication (email, Google, GitHub, anonymous), Cloud Firestore, Firebase Storage, ObjectBox, Retrofit + OkHttp + Gson |
| AI & ML | MediaPipe LLM Inference (Qwen2.5-1.5B), Google Gemini API, ML Kit text recognition and face mesh |
| Device | CameraX, Android SpeechRecognizer, Google Maps + Places + Location, WorkManager, AlarmManager |
| Backend | Node.js, Express, MongoDB + Mongoose, Firebase Admin, Helmet, express-rate-limit, node-cron, Docker |

## Getting started

### Android app

Requirements: Android Studio, JDK 17 or newer, Android SDK 34. Minimum device: Android 11 (API 30).

1. Clone the repository and open it in Android Studio.
2. Copy `local.properties.example` to `local.properties` and set your keys:
   ```properties
   GEMINI_API_KEY=your_gemini_key
   MAPS_API_KEY=your_maps_key
   BACKEND_URL=http://10.0.2.2:3000   # the emulator's address for your computer
   ```
   Keys are read at build time and never committed. `tools/set-backend-url.sh` can set `BACKEND_URL` for you.
3. In the Firebase console, enable the **Email/Password**, **Google**, **GitHub** and **Anonymous** sign-in providers, and publish the rules in [`firestore.rules`](firestore.rules).
4. Run the `app` configuration.

### Backend

```bash
cd studentpal-backend
cp .env.example .env    # set MONGODB_URI, FIREBASE_SERVICE_ACCOUNT, GEMINI_API_KEY
docker compose up --build
```

Health check: `GET /health`. More in [`studentpal-backend/README.md`](studentpal-backend/README.md).

## Security

- Firestore rules give each user access only to their own documents. Shared data (course catalog, events) can only be changed by registered accounts, and events only by their creator, so demo guests can look around without affecting anyone else.
- API keys live in `local.properties` (app) and `.env` (backend), both ignored by Git.

## Documentation

Detailed technical documentation (in French) is in [`docs/`](docs/README.md): architecture, AI integration, notes, camera and voice, maps, events, Firebase, MongoDB and more. The full project report is in [`docs/RAPPORT_STUDENTPAL.md`](docs/RAPPORT_STUDENTPAL.md).

## Author

Zakaria Guennani · [github.com/G-Zak](https://github.com/G-Zak)
