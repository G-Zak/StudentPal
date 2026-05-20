const mongoose = require('mongoose');

const courseSchema = new mongoose.Schema(
  {
    courseId: { type: String, required: true, unique: true },
    title: { type: String, required: true },
    description: { type: String, required: true },
    emoji: { type: String, required: true },
    category: { type: String, required: true },
    difficultyLevel: { type: String, required: true },
    totalWeeks: { type: Number, required: true },
    learningPath: { type: [mongoose.Schema.Types.Mixed], default: [] },
    roadmap: { type: [mongoose.Schema.Types.Mixed], default: [] },
    fieldTag: { type: String, required: true },
    isActive: { type: Boolean, default: true },
    createdAt: { type: Date, default: Date.now },
    useCount: { type: Number, default: 0 },
  },
  { versionKey: false }
);

courseSchema.index({ title: 'text', description: 'text' });

module.exports = mongoose.model('Course', courseSchema);
