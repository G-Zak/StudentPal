const express = require('express');
const UserAnalytics = require('../models/UserAnalytics');

const router = express.Router();

function toDateKey(date) {
  return date.toISOString().slice(0, 10);
}

function startOfDay(date) {
  return new Date(date.getFullYear(), date.getMonth(), date.getDate());
}

function addDays(date, days) {
  const nextDate = new Date(date);
  nextDate.setDate(nextDate.getDate() + days);
  return nextDate;
}

function buildLastSevenDaysActivity(weeklyActivity) {
  const activityMap = new Map(
    (weeklyActivity || []).map((entry) => [toDateKey(new Date(entry.date)), entry.stepsCompleted || 0])
  );

  const days = [];
  const today = startOfDay(new Date());

  for (let offset = 6; offset >= 0; offset -= 1) {
    const day = addDays(today, -offset);
    const dateKey = toDateKey(day);

    days.push({
      date: dateKey,
      stepsCompleted: activityMap.get(dateKey) || 0,
    });
  }

  return days;
}

function updateWeeklyActivity(weeklyActivity, todayKey) {
  const trimmed = (weeklyActivity || []).filter((entry) => toDateKey(new Date(entry.date)) !== todayKey);
  const todayEntry = (weeklyActivity || []).find((entry) => toDateKey(new Date(entry.date)) === todayKey);

  const updatedTodayEntry = todayEntry
    ? {
        date: new Date(todayKey),
        stepsCompleted: (todayEntry.stepsCompleted || 0) + 1,
      }
    : {
        date: new Date(todayKey),
        stepsCompleted: 1,
      };

  const combined = [...trimmed, updatedTodayEntry].sort(
    (left, right) => new Date(left.date) - new Date(right.date)
  );

  return combined.slice(-7);
}

function computeStreak(streakLastDate, todayKey) {
  if (!streakLastDate) {
    return 1;
  }

  const today = startOfDay(new Date(todayKey));
  const lastDate = startOfDay(new Date(streakLastDate));
  const yesterday = addDays(today, -1);

  if (toDateKey(lastDate) === toDateKey(today)) {
    return null;
  }

  if (toDateKey(lastDate) === toDateKey(yesterday)) {
    return 'increment';
  }

  return 1;
}

router.get('/analytics', async (req, res) => {
  const analytics = await UserAnalytics.findOne({ uid: req.uid });

  if (!analytics) {
    return res.status(404).json({ error: 'Analytics not found' });
  }

  res.json(analytics);
});

router.put('/analytics', async (req, res) => {
  const analytics = await UserAnalytics.findOneAndUpdate(
    { uid: req.uid },
    { ...req.body, uid: req.uid, lastActiveAt: new Date() },
    { new: true, upsert: true, runValidators: true }
  );

  res.json(analytics);
});

router.post('/analytics/step-completed', async (req, res) => {
  try {
    const { courseId, stepIndex, courseTitle } = req.body;
    const today = startOfDay(new Date());
    const todayKey = toDateKey(today);

    let analytics = await UserAnalytics.findOne({ uid: req.uid });

    if (!analytics) {
      analytics = await UserAnalytics.create({
        uid: req.uid,
        totalStepsCompleted: 0,
        totalQuizzesPassed: 0,
        totalQuizzesFailed: 0,
        streakCount: 0,
        streakLastDate: null,
        lastActiveAt: new Date(),
        weeklyActivity: [],
        quizAttempts: [],
        fcmToken: '',
      });
    }

    const updatedWeeklyActivity = updateWeeklyActivity(analytics.weeklyActivity, todayKey);
    const streakUpdate = computeStreak(analytics.streakLastDate, todayKey);

    const updatePayload = {
      $inc: { totalStepsCompleted: 1 },
      $set: {
        lastActiveAt: new Date(),
        weeklyActivity: updatedWeeklyActivity,
        streakLastDate: today,
      },
    };

    if (streakUpdate === 'increment') {
      updatePayload.$inc.streakCount = 1;
    } else if (streakUpdate === 1) {
      updatePayload.$set.streakCount = 1;
    }

    analytics = await UserAnalytics.findOneAndUpdate(
      { uid: req.uid },
      updatePayload,
      { new: true, upsert: true, runValidators: true }
    );

    return res.json({
      streakCount: analytics.streakCount,
      totalStepsCompleted: analytics.totalStepsCompleted,
    });
  } catch (error) {
    return res.status(500).json({
      error: 'Failed to record step completion',
      details: error.message,
    });
  }
});

router.get('/analytics/summary', async (req, res) => {
  try {
    const analytics = await UserAnalytics.findOneAndUpdate(
      { uid: req.uid },
      {
        $setOnInsert: {
          uid: req.uid,
          totalStepsCompleted: 0,
          totalQuizzesPassed: 0,
          totalQuizzesFailed: 0,
          streakCount: 0,
          streakLastDate: null,
          lastActiveAt: new Date(),
          weeklyActivity: [],
          quizAttempts: [],
          fcmToken: '',
        },
      },
      { new: true, upsert: true, runValidators: true }
    );

    return res.json({
      ...analytics.toObject(),
      weeklyActivityLast7Days: buildLastSevenDaysActivity(analytics.weeklyActivity),
    });
  } catch (error) {
    return res.status(500).json({
      error: 'Failed to fetch analytics summary',
      details: error.message,
    });
  }
});

module.exports = router;
