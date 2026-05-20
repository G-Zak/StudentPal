# Voice, Camera, and Notes Workflow

StudentPal supports voice capture, audio transcription, camera-based note scanning, and note persistence.

## Voice notes

The voice note feature is implemented in `VoiceNoteActivity`.

### Quick voice transcription

- Uses Android `SpeechRecognizer` for instant dictation.
- `toggleQuick()` starts and stops recognition.
- Partial and final results appear in `tvQuickTranscript`.
- `PulsingMicView` visualizes voice level using `onRmsChanged()`.
- The user can save the transcript directly as a note.

### Long audio recording

- Uses `MediaRecorder` with `AudioSource.MIC` and `MPEG_4` output.
- Recording controls include start, pause, stop, and save.
- Audio is stored in a temporary `m4a` file in the cache directory.
- `WaveformView` displays amplitude data while recording.
- `stopRecordingAndTranscribe()` sends the audio to Gemini for transcription.
- The transcription request encodes audio in Base64 and asks Gemini to return only the text.

### Permissions

- `RECORD_AUDIO` permission is requested at runtime.
- If permission is denied, the voice features are unavailable.

## Camera and note scanning

Camera capture is used in several flows:

- `ProfileCameraActivity` — capture a profile photo with CameraX.
- `NotesScanActivity` — capture note pages for OCR and text recognition.
- `AvatarActivity` — optional camera preview and face mesh support.

### Profile camera

- Uses front-facing camera for selfie/profile photos.
- Captured image is saved via `FileProvider` and returned in an activity result.
- The profile fragment receives the output URI and starts cropping.

### Notes scanning

- Uses CameraX `ImageCapture` and ML Kit text recognition.
- Captured photos are saved to a local notes photo folder.
- Recognized text is passed to `ReviewActivity` as the extracted note content.

## Notes storage

Firestore is the main notes persistence layer.

- `FirestoreNotesRepository` saves note documents in `users/{uid}/notes/{noteId}`.
- Note documents include `text`, `imageUrl`, `createdAt`, `sourceCourse`, and `tags`.
- Notes are loaded sorted by `createdAt` descending.

### In-app note behavior

- The note list UI shows icons for audio and scanned image notes.
- Notes can be synced to Firestore and optionally sent to backend endpoints for analytics or backup.

## Summary

The app combines on-device audio capture, online AI transcription, and camera-based note extraction with Firebase note storage to support study note creation from multiple modalities.
