# App Architecture

## Modules

- `app/` — Android application.
- `studentpal-backend/` — Node.js backend serving APIs.
- `docs/` — documentation and implementation notes.

## Android layers

- `data/` — API clients (`GeminiService`, `ApiClient`), local AI, repositories (`FirestoreNotesRepository`).
- `domain/` — models and adapters for UI lists.
- `presenter/` — Activities and Fragments implementing UI logic.
- `workers/` — background tasks (model downloads, sync jobs).
- `view/` — custom views like `PulsingMicView`, `WaveformView`.

## Data flow

- User actions → UI (Fragments) → Repositories / API clients → Firestore / Backend / Gemini / LocalAI
- Firestore is the source of truth for user content (notes, progress, profiles).
- Backend provides additional features like course catalog, analytics, and server-side Gemini orchestration.

## Build-time configuration

- `app/build.gradle.kts` reads API keys from `local.properties` and injects them into `BuildConfig`.
- Keys include `GEMINI_API_KEY`, `MAPS_API_KEY`, `BACKEND_URL`.

## Error handling and fallbacks

- Many AI calls implement graceful fallbacks: cached data, local model, or simpler default content.
- Network operations use `OkHttp` with timeouts and WorkManager for reliable background execution.

## Notes on extending the app

- Add endpoints to the backend under `studentpal-backend/src/routes/` and corresponding data models in `studentpal-backend/src/models/`.
- On the Android side, add new API clients in `data/api` and map model classes into `domain`.
