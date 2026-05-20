const mongoose = require('mongoose');

const noteSchema = new mongoose.Schema(
  {
    uid: { type: String, required: true, index: true },
    title: { type: String, default: 'Untitled' },
    bodyText: { type: String, default: '' },
    audioPath: { type: String, default: null },
    imagePath: { type: String, default: null },
    linkedCourseId: { type: String, default: null },
    aiSummary: { type: String, default: null },
    tags: { type: [String], default: [] },
    createdAt: { type: Date, default: Date.now },
    updatedAt: { type: Date, default: Date.now },
  },
  { versionKey: false }
);

noteSchema.pre('save', function (next) {
  this.updatedAt = new Date();
  next();
});

module.exports = mongoose.model('Note', noteSchema);
