const express = require('express');
const { admin } = require('../config/firebase');
const UserAnalytics = require('../models/UserAnalytics');

const router = express.Router();

router.post('/notifications/register-token', async (req, res) => {
  try {
    const { fcmToken } = req.body;

    if (!fcmToken) {
      return res.status(400).json({ error: 'fcmToken is required' });
    }

    await UserAnalytics.findOneAndUpdate(
      { uid: req.uid },
      {
        $set: {
          fcmToken,
          lastActiveAt: new Date(),
        },
      },
      { upsert: true, new: true, runValidators: true }
    );

    return res.json({ recorded: true });
  } catch (error) {
    return res.status(500).json({
      error: 'Failed to register FCM token',
      details: error.message,
    });
  }
});

router.post('/notifications/send-to-self', async (req, res) => {
  try {
    const { title, body, data = {} } = req.body;

    if (!title || !body) {
      return res.status(400).json({ error: 'title and body are required' });
    }

    const analytics = await UserAnalytics.findOne({ uid: req.uid });

    if (!analytics || !analytics.fcmToken) {
      return res.status(404).json({ error: 'FCM token not found' });
    }

    const message = {
      token: analytics.fcmToken,
      notification: {
        title,
        body,
      },
      data: Object.fromEntries(
        Object.entries(data).map(([key, value]) => [key, String(value)])
      ),
    };

    const messageId = await admin.messaging().send(message);

    return res.json({ recorded: true, messageId });
  } catch (error) {
    return res.status(500).json({
      error: 'Failed to send notification',
      details: error.message,
    });
  }
});

module.exports = router;
