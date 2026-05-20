# Chat, Profile, and Radar Chart

This document describes chat integrations, profile management and the radar (spider) skill chart.

## Study chat

- `LocalAiChatFragment` offers both online (Gemini) and offline (local model) chat modes.
- Online uses `GeminiStudyChatHelper.reply()` which cascades models on failures.
- Offline uses `LocalLLM`, `RAGService`, and local embeddings for retrieval-augmented generation.
- Messages are rendered with `LocalAiMessageAdapter` and stored transiently in-memory.

## Voice assistant integration

- The chat fragment ties into the global voice flow via `MainActivity.startVoiceFlow()`.
- Pending voice messages are stored in `SharedPreferences` under `VoiceAssistantKeys.PENDING_STUDY_CHAT`.

## Profile and avatar

- `Profile_Fragment` shows profile details, stats, and the radar chart.
- `ProfileCameraActivity` provides CameraX-based selfie capture with an activity result.
- Avatar selection supports gallery pick, camera capture, and removal.

## Radar/Spider chart

- `Profile_Fragment` uses `MPAndroidChart` `RadarChart` to show skill distribution.
- Computes up to `MAX_RADAR_AXES = 8` labels based on the user's selected interests.
- `computeRadarPercents()` maps course completion statistics into percent values for chart axes.
- Chart is non-interactive and refreshed whenever stats change.

## Notes

This module blends visual profile feedback with chat/voice features to create an engaging study assistant presence in the app.
