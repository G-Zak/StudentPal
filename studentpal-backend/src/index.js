const express = require('express');
const cors = require('cors');
const helmet = require('helmet');
const rateLimit = require('express-rate-limit');
const cron = require('node-cron');
require('dotenv').config();

const connectDB = require('./config/db');
const { admin } = require('./config/firebase');
const { authMiddleware } = require('./middleware/auth');
const UserAnalytics = require('./models/UserAnalytics');

const coursesRoutes = require('./routes/courses');
const quizzesRoutes = require('./routes/quizzes');
const notesRoutes = require('./routes/notes');
const analyticsRoutes = require('./routes/analytics');
const notificationsRoutes = require('./routes/notifications');
const modelsRoutes = require('./routes/models');
const seedRoutes = require('./routes/seed');

const app = express();

app.use(cors());
app.use(helmet());
app.use(express.json());

const limiter = rateLimit({
  windowMs: 15 * 60 * 1000,
  limit: 100,
  standardHeaders: true,
  legacyHeaders: false,
});

app.use(limiter);

app.get('/health', (req, res) => {
  res.status(200).json({ status: 'ok' });
});

// Mount API routes with explicit paths
app.use('/api/v1/notes', authMiddleware, notesRoutes);
app.use('/api/v1/courses', authMiddleware, coursesRoutes);
app.use('/api/v1/quizzes', authMiddleware, quizzesRoutes);
app.use('/api/v1/progress', authMiddleware, require('./routes/progress'));
app.use('/api/v1/maps', authMiddleware, require('./routes/maps'));
app.use('/api/v1/analytics', authMiddleware, analyticsRoutes);
app.use('/api/v1/notifications', authMiddleware, notificationsRoutes);
app.use('/api/v1/models', modelsRoutes);
app.use('/api/v1/seed', seedRoutes);

const PORT = process.env.PORT || 3000;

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

async function sendDailyStreakReminders() {
  const today = startOfDay(new Date());
  const yesterday = addDays(today, -1);

  const analyticsUsers = await UserAnalytics.find({
    streakLastDate: {
      $gte: yesterday,
      $lt: today,
    },
    fcmToken: { $exists: true, $ne: '' },
  });

  let sentCount = 0;

  for (const user of analyticsUsers) {
    try {
      await admin.messaging().send({
        token: user.fcmToken,
        notification: {
          title: "Don't break your streak! 🔥",
          body: 'You studied yesterday. Keep it going today!',
        },
        data: {
          uid: user.uid,
          streakLastDate: user.streakLastDate ? toDateKey(new Date(user.streakLastDate)) : '',
        },
      });

      sentCount += 1;
    } catch (error) {
      console.error(`Failed to send streak notification to ${user.uid}:`, error.message);
    }
  }

  console.log(`Daily streak reminders sent: ${sentCount}`);
}

cron.schedule('0 20 * * *', async () => {
  try {
    await sendDailyStreakReminders();
  } catch (error) {
    console.error('Failed to run daily streak reminder job:', error.message);
  }
});

async function startServer() {
  try {
    await connectDB();
    // Listening on '0.0.0.0' allows connections from physical devices on the same Wi-Fi network
    app.listen(PORT, '0.0.0.0', () => {
      console.log(`StudentPal backend listening on all interfaces at port ${PORT}`);
    });
  } catch (error) {
    console.error('Failed to start server:', error);
    process.exit(1);
  }
}

if (require.main === module) {
  startServer();
}

module.exports = {
  app,
  startServer,
};
