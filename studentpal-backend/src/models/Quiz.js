const mongoose = require('mongoose');

const questionSchema = new mongoose.Schema(
  {
    question: { type: String, required: true },
    type: { type: String, required: true },
    options: { type: [String], default: [] },
    correctIndex: { type: Number, required: true },
    explanation: { type: String, default: '' },
  },
  { _id: false }
);

const quizSchema = new mongoose.Schema(
  {
    quizId: { type: String, required: true, unique: true },
    courseId: { type: String, required: true },
    stepIndex: { type: Number, required: true },
    questions: { type: [questionSchema], default: [] },
    difficulty: { type: String, required: true },
    createdAt: { type: Date, default: Date.now },
    timesServed: { type: Number, default: 0 },
  },
  { versionKey: false }
);

module.exports = mongoose.model('Quiz', quizSchema);
