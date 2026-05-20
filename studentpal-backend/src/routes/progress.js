const express = require('express');
const Course = require('../models/Course');
const UserProgress = require('../models/UserProgress');

const router = express.Router();

function normalizeRoadmap(course) {
  const roadmap = Array.isArray(course?.roadmap) && course.roadmap.length > 0
    ? course.roadmap
    : Array.isArray(course?.learningPath) ? course.learningPath : [];

  return roadmap;
}

function progressPercent(completedSteps, roadmap) {
  const total = Math.max(roadmap.length, 1);
  return Math.round((completedSteps.length / total) * 100);
}

function mergeProgress(course, progress) {
  const roadmap = normalizeRoadmap(course);
  const completedSteps = Array.isArray(progress.completedSteps) ? progress.completedSteps : [];
  const totalProgressPercent = progressPercent(completedSteps, roadmap);

  return {
    courseId: course.courseId,
    title: course.title,
    emoji: course.emoji,
    description: course.description,
    category: course.category,
    fieldTag: course.fieldTag || course.category,
    difficultyLevel: course.difficultyLevel,
    totalWeeks: course.totalWeeks,
    roadmap,
    learningPath: roadmap,
    totalSteps: roadmap.length,
    enrolledAt: progress.enrolledAt,
    lastAccessedAt: progress.lastAccessedAt,
    completedSteps,
    totalProgressPercent,
  };
}

router.post('/enroll', async (req, res) => {
  try {
    const uid = req.uid;
    const courseId = String(req.body?.courseId || '').trim();

    if (!courseId) {
      return res.status(400).json({ error: 'courseId is required' });
    }

    const course = await Course.findOne({ courseId, isActive: true }).lean();
    if (!course) {
      return res.status(404).json({ error: 'Course not found' });
    }

    await UserProgress.findOneAndUpdate(
      { uid, courseId },
      {
        $set: {
          uid,
          courseId,
          lastAccessedAt: new Date(),
        },
        $setOnInsert: {
          enrolledAt: new Date(),
          completedSteps: [],
          totalProgressPercent: 0,
        },
      },
      { upsert: true, new: true, runValidators: true }
    );

    return res.status(201).json({ enrolled: true });
  } catch (err) {
    console.error(err);
    return res.status(500).json({ error: 'Failed to enroll' });
  }
});

router.get('/enrolled', async (req, res) => {
  try {
    const uid = req.uid;
    const progressItems = await UserProgress.find({ uid }).sort({ lastAccessedAt: -1 }).lean();

    const items = [];
    for (const progress of progressItems) {
      const course = await Course.findOne({ courseId: progress.courseId, isActive: true }).lean();
      if (!course) continue;
      items.push(mergeProgress(course, progress));
    }

    return res.json(items);
  } catch (err) {
    console.error(err);
    return res.status(500).json({ error: 'Failed to fetch enrolled courses' });
  }
});

function humanizeCourseId(courseId) {
  return String(courseId || '')
    .split(/[-_]/g)
    .filter(Boolean)
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(' ');
}

router.get('/', async (req, res) => {
  try {
    const uid = req.uid;
    const progressItems = await UserProgress.find({ uid }).sort({ lastAccessedAt: -1 }).lean();

    const items = await Promise.all(progressItems.map(async (entry) => {
      const course = await Course.findOne({ courseId: entry.courseId }).lean();
      return {
        courseId: entry.courseId,
        title: course?.title || humanizeCourseId(entry.courseId),
        emoji: course?.emoji || '📘',
        description: course?.description || '',
        enrolledAt: entry.enrolledAt,
        lastAccessedAt: entry.lastAccessedAt,
        totalProgressPercent: entry.totalProgressPercent || 0,
      };
    }));

    return res.json(items);
  } catch (err) {
    console.error(err);
    return res.status(500).json({ error: 'Failed to fetch enrolled courses' });
  }
});

// Get progress for a user and course
router.get('/:courseId', async (req, res) => {
  try {
    const uid = req.uid;
    const courseId = req.params.courseId;
    const progress = await UserProgress.findOne({ uid, courseId });
    if (!progress) return res.status(404).json({ error: 'No progress found' });
    res.json(progress);
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: 'Failed to fetch progress' });
  }
});

// Enroll / upsert basic progress
router.post('/:courseId/enroll', async (req, res) => {
  try {
    const uid = req.uid;
    const courseId = req.params.courseId;
    const course = await Course.findOne({ courseId, isActive: true }).lean();
    if (!course) {
      return res.status(404).json({ error: 'Course not found' });
    }

    const existing = await UserProgress.findOneAndUpdate(
      { uid, courseId },
      {
        $set: { uid, courseId, lastAccessedAt: new Date() },
        $setOnInsert: { enrolledAt: new Date(), completedSteps: [], totalProgressPercent: 0 },
      },
      { upsert: true, new: true, runValidators: true }
    );
    return res.status(201).json({ enrolled: true, progress: existing });
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: 'Failed to enroll' });
  }
});

// Update completed step
router.post('/:courseId/complete-step', async (req, res) => {
  try {
    const uid = req.uid;
    const { stepIndex, quizScore } = req.body;
    const courseId = req.params.courseId;

    if (typeof stepIndex !== 'number') {
      return res.status(400).json({ error: 'stepIndex is required' });
    }

    const progress = await UserProgress.findOne({ uid, courseId });
    if (!progress) {
      return res.status(404).json({ error: 'Progress not found' });
    }

    progress.completedSteps.push({ stepIndex, quizScore, completedAt: new Date() });
    // naive percent calc based on completed steps length
    progress.totalProgressPercent = Math.min(
      100,
      Math.round((progress.completedSteps.length / Math.max(1, progress.completedSteps.length + 4)) * 100)
    );
    progress.lastAccessedAt = new Date();
    await progress.save();

    res.json(progress);
  } catch (err) {
    console.error(err);
    res.status(500).json({ error: 'Failed to update progress' });
  }
});

module.exports = router;
