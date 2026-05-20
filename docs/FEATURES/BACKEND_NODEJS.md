# StudentPal Backend (Node.js)

## Overview

The `studentpal-backend` service is a Node.js + Express API supporting course generation, quizzes, notes sync, progress, maps, analytics, notifications, and model management.

It is started from `studentpal-backend/src/index.js` and exposes versioned routes under `/api/v1/`.

## Key dependencies

- `express` for routing.
- `cors` and `helmet` for security and cross-origin support.
- `express-rate-limit` for API throttling.
- `firebase-admin` for FCM and Firebase integration.
- `mongoose` for MongoDB models and persistence.
- `node-cron` for scheduled background jobs.
- `dotenv` for environment configuration.

## Routes and responsibilities

- `/api/v1/notes` — note persistence, retrieval, and synchronization.
- `/api/v1/courses` — course catalog, course generation, search, and admin course management.
- `/api/v1/quizzes` — quiz-related APIs.
- `/api/v1/progress` — course progress tracking.
- `/api/v1/maps` — location-based or map-related endpoints.
- `/api/v1/analytics` — usage and analytics telemetry.
- `/api/v1/notifications` — notifications management.
- `/api/v1/models` — local/remote model metadata and status.
- `/api/v1/seed` — seed data and bootstrapping helpers.

## Authentication

Most routes are protected by `authMiddleware` imported from `studentpal-backend/src/middleware/auth.js`.
The middleware validates incoming requests and ensures only authorized users can access protected endpoints.

## Course generation and Gemini integration

The backend has an AI-assisted course generation workflow in `src/routes/courses.js`.

### Course generation API

- `POST /api/v1/courses/generate`
- Accepts `interests`, `university`, and `fieldOfStudy`.
- First checks cache for recent generated courses using MongoDB.
- If cache is insufficient, it calls Gemini via `callGemini()`.
- Saves generated results to MongoDB, increments usage counters, and returns course objects.

### Gemini prompt strategy

The backend builds structured prompts that request:

- exactly 8 course suggestions
- JSON-only output
- fields: `title`, `description`, `emoji`, `category`, `difficultyLevel`, `totalWeeks`, `fieldTag`, and `learningPath`
- a learning path with 7 structured steps

### Search fallback

- `POST /api/v1/courses/search` tries a MongoDB full-text search first.
- If fewer than 3 results are found, it generates additional suggestions using Gemini.
- Results are de-duplicated and returned to the client.

## Monitoring and cron jobs

`src/index.js` schedules a daily job to send streak reminder notifications using Firebase Cloud Messaging.

- The cron expression is `0 20 * * *`.
- It queries `UserAnalytics` documents and sends a notification to active users with FCM tokens.

## Environment variables

Important variables used by the backend include:

- `PORT` — listening port.
- `GEMINI_API_KEY` — Google Generative AI key.
- `COURSE_ADMIN_KEY` / `ADMIN_API_KEY` — admin header key used for protected course creation.
- Firebase and Mongo configuration variables in `.env`.

## Notes

The backend supports both admin-controlled course upserts and AI-generated course enrichment.
It centralizes persistence, caching, and model-driven content while keeping the Android app lightweight.
