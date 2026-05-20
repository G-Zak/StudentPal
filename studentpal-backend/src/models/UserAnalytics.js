const mongoose = require('mongoose');

const weeklyActivitySchema = new mongoose.Schema(
  {
    date: { type: Date, required: true },
    stepsCompleted: { type: Number, default: 0 },
  },
  { _id: false }
);

const quizAttemptSchema = new mongoose.Schema(
  {
    quizId: { type: String, required: true },
    courseId: { type: String, required: true },
    stepIndex: { type: Number, required: true },
    score: { type: Number, required: true },
    passed: { type: Boolean, required: true },
    timeTakenSeconds: { type: Number, required: true },
    attemptedAt: { type: Date, default: Date.now },
  },
  { _id: false }
);

const userAnalyticsSchema = new mongoose.Schema(
  {
    uid: { type: String, required: true, unique: true },
    fcmToken: { type: String, default: '' },
    totalStepsCompleted: { type: Number, default: 0 },
    totalQuizzesPassed: { type: Number, default: 0 },
    totalQuizzesFailed: { type: Number, default: 0 },
    streakCount: { type: Number, default: 0 },
    streakLastDate: { type: Date, default: null },
    lastActiveAt: { type: Date, default: Date.now },
    weeklyActivity: { type: [weeklyActivitySchema], default: [] },
    quizAttempts: { type: [quizAttemptSchema], default: [] },
  },
  { versionKey: false }
);

module.exports = mongoose.model('UserAnalytics', userAnalyticsSchema);
