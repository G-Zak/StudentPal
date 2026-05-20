# StudentPal Backend

Node.js/Express backend for the StudentPal Android application.

## Stack

- Express
- MongoDB with Mongoose
- Firebase Admin for token verification
- Helmet, CORS, rate limiting
- Docker / Docker Compose

## Environment Variables

Copy `.env.example` to `.env` and fill in the values:

- `PORT`
- `MONGODB_URI`
- `FIREBASE_SERVICE_ACCOUNT`
- `GEMINI_API_KEY`
- `FCM_SERVER_KEY`

`FIREBASE_SERVICE_ACCOUNT` must contain the Firebase service account JSON as a single JSON string.

## Run Locally

```bash
npm install
npm start
```

## Run with Docker

```bash
docker compose up --build
```

## Health Check

```bash
GET /health
```

## API Base Path

All protected routes are mounted under:

```text
/api/v1
```

Authentication uses Firebase ID tokens in the `Authorization: Bearer <token>` header.
