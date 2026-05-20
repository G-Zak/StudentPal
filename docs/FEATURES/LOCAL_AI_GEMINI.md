# Local AI and Gemini Integration

StudentPal mixes online Gemini calls with offline local AI capabilities.

## Gemini integration

Gemini is used across several data flows:

- Study chat (`GeminiStudyChatHelper`)
- Course generation (`GeminiService`)
- Subject suggestions in interest selection (`GeminiApiClient`)
- Note summarization (`GeminiNotesHelper`)

### Common Gemini request pattern

- Uses `BuildConfig.GEMINI_API_KEY` injected from `local.properties`.
- Calls the Google Generative Language endpoint with a model name like `gemini-2.0-flash` or `gemini-1.5-flash`.
- Sends structured JSON: `contents` with `parts` and `text`.
- Parses `candidates[0].content.parts[0].text` from the Gemini response.

### Error handling

- `GeminiStudyChatHelper` attempts model fallback through a cascade: `gemini-2.0-flash`, `gemini-1.5-flash`, `gemini-1.5-flash-001`, `gemini-pro`.
- If a model returns 404 or 400, it retries the next model.
- Network and API failures are surfaced via callbacks with user-friendly messages.

## Local offline AI

StudentPal also supports offline AI using device-hosted models.

### Model download

- `ModelDownloadWorker` downloads:
  - a local embedder (`universal_sentence_encoder.tflite`)
  - a Qwen model file (`Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv1280.task`)
- It stores model paths in `SharedPreferences` under `local_ai_models`.
- It uses WorkManager for reliable background downloads and resumes large file transfers.
- The app prompts the user in `MainActivity` to start the local AI download when needed.

### Local AI chat

- `LocalAiChatFragment` provides a chat UI with online/offline mode toggles.
- Online mode uses Gemini chat.
- Offline mode uses local model readiness from `LocalLLM.getInstance().isReady()`.
- When offline, the fragment queries `RAGService` for retrieval-augmented responses from notes.

### Benefits

- Online Gemini offers the latest cloud model responses.
- Offline local AI gives a fallback when network or API access is unavailable.
- User can choose the mode through the chat interface.

## Notes on key configuration

- The Gemini API key is required in `local.properties` via `GEMINI_API_KEY`.
- `build.gradle.kts` reads the key and injects it into `BuildConfig`.
- Missing or empty keys cause early failure paths in the Gemini helpers.

## Practical implications

- `GeminiService` also caches generated course responses in `SharedPreferences` for 24 hours.
- `GeminiApiClient` and `GeminiNotesHelper` include fallback behavior when the API key is missing.
- `GeminiStudyChatHelper` ensures the app can still fail gracefully instead of crashing.
