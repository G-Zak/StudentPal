# StudentPal — Application Overview

## What is StudentPal?

StudentPal is an **AI-powered study companion** Android app for university students. It combines personalised learning paths, smart note-taking, a talking cartoon avatar, and campus event discovery into a single, cohesive mobile experience.

---

## Core Value Proposition

| Problem | StudentPal Solution |
|---------|-------------------|
| Students don't know what to study next | AI generates personalised course roadmaps based on declared interests |
| Notes are scattered across apps | Unified note system: type, scan, or speak — all searchable, all AI-summarisable |
| Studying alone is demotivating | Animated avatar reacts to your emotions, speaks encouraging words, and celebrates quiz wins |
| Forgetting to study breaks streaks | Daily streak reminders via push notification (cron job on backend) |
| Campus events are hard to discover | Map tab shows nearby libraries, cafés, co-working spaces + local events |

---

## Five Main Tabs

```
┌──────────────────────────────────────────────────────────┐
│  📝 Notes   📅 Events   📚 Courses   💬 Chat   👤 Profile │
└──────────────────────────────────────────────────────────┘
```

1. **Notes** — Create notes by typing, scanning, or speaking. AI summarisation on long-press.
2. **Events** — Map + event feed. Nearby study spots, local events from Firestore.
3. **Courses (My Courses)** — Enroll in courses, track progress per step, take quizzes.
4. **Chat** — Dual-mode AI chat: Gemini (cloud) or local offline LLM.
5. **Profile** — Stats, skill radar chart, enrolled courses mini-list, avatar card, reminders.

---

## Technology Stack

### Android App
| Layer | Technology |
|-------|-----------|
| Language | Java 8 |
| Min SDK | 30