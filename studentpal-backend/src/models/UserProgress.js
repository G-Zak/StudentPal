const mongoose = require('mongoose');

const completedStepSchema = new mongoose.Schema(
  {
    stepIndex: { type: Number, required: true },
    completedAt: { type: Date, default: Date.now },
    quizScore: { type: Number, default: null },
    manualChecks: { type: [Boolean], default: [] },
  },
  { _id: false }
);

const userProgressSchema = new mongoose.Schema(
  {
    uid: { type: String, required: true, index: true },
    courseId: { type: String, required: true },
    enrolledAt: { type: Date, default: Date.now },
    completedSteps: { type: [completedStepSchema], default: [] },
    totalProgressPercent: { type: Number, default: 0 },
    lastAccessedAt: { type: Date, default: Date.now },
  },
  { versionKey: false }
);

module.exports = mongoose.model('UserProgress', userProgressSchema);
