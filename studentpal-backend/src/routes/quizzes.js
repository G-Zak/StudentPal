const express = require('express');
const axios = require('axios');
const Quiz = require('../models/Quiz');
const UserAnalytics = require('../models/UserAnalytics');

const router = express.Router();

function stripCodeFences(text) {
  return String(text)
    .replace(/^```json\s*/i, '')
    .replace(/^```\s*/i, '')
    .replace(/```\s*$/i, '')
    .trim();
}

function buildQuizPrompt({ stepTitle, courseTitle, stepDifficulty }) {
  return `Generate a quiz for topic: '${stepTitle}' in course '${courseTitle}'. Difficulty: ${stepDifficulty}.\nReturn ONLY a valid JSON array of 6 objects. Rules:\nItems 0-2: type 'true_false' — fields: question, type, correctIndex(0=True,1=False), explanation(1-2 sentences)\nItems 3-5: type 'multiple_choice' — fields: question, type, options(array 4 strings, no A/B/C/D prefix), correctIndex(0-3), explanation(1-2 sentences)\nDifficulty mapping: BEGINNER=factual recall, INTERMEDIATE=comprehension, ADVANCED=application, EXPERT=analysis\nEnsure all 6 questions test DIFFERENT concepts. No markdown, JSON array only.`;
}

async function callGemini(prompt) {
  if (!process.env.GEMINI_API_KEY) {
    throw new Error('GEMINI_API_KEY is not defined');
  }

  const response = await axios.post(
    `https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=${process.env.GEMINI_API_KEY}`,
    {
      contents: [
        {
          role: 'user',
          parts: [{ text: prompt }],
        },
      ],
    },
    {
      headers: {
        'Content-Type': 'application/json',
      },
    }
  );

  const text = response.data?.candidates?.[0]?.content?.parts?.[0]?.text;

  if (!text) {
    throw new Error('Empty Gemini response');
  }

  const parsed = JSON.parse(stripCodeFences(text));

  if (!Array.isArray(parsed)) {
    throw new Error('Gemini response is not a JSON array');
  }

  return parsed;
}

router.get('/', async (req, res) => {
  const quizzes = await Quiz.find().sort({ createdAt: -1 });
  res.json(quizzes);
});

router.post('/get-or-generate', async (req, res) => {
  try {
    const {
      courseId,
      stepIndex,
      stepTitle,
      stepDifficulty,
      courseTitle,
      forceNew = false,
    } = req.body;

    if (
      !courseId ||
      stepIndex === undefined ||
      !stepTitle ||
      !stepDifficulty ||
      !courseTitle
    ) {
      return res.status(400).json({
        error: 'courseId, stepIndex, stepTitle, stepDifficulty and courseTitle are required',
      });
    }

    const numericStepIndex = Number(stepIndex);

    if (!forceNew) {
      const existingQuiz = await Quiz.findOne({ courseId, stepIndex: numericStepIndex });

      if (existingQuiz) {
        await Quiz.updateOne(
          { quizId: existingQuiz.quizId },
          { $inc: { timesServed: 1 } }
        );

        return res.json({
          quizId: existingQuiz.quizId,
          questions: existingQuiz.questions,
        });
      }
    } else {
      await Quiz.deleteMany({ courseId, stepIndex: numericStepIndex });
    }

    const questions = await callGemini(
      buildQuizPrompt({ stepTitle, courseTitle, stepDifficulty })
    );

    const quizId = `${courseId}_${numericStepIndex}_${Date.now()}`;

    const quiz = await Quiz.create({
      quizId,
      courseId,
      stepIndex: numericStepIndex,
      questions,
      difficulty: stepDifficulty,
      createdAt: new Date(),
      timesServed: 1,
    });

    return res.status(201).json({
      quizId: quiz.quizId,
      questions: quiz.questions,
    });
  } catch (error) {
    return res.status(500).json({
      error: 'Failed to get or generate quiz',
      details: error.message,
    });
  }
});

router.post('/submit-result', async (req, res) => {
  try {
    const { quizId, courseId, stepIndex, score, passed, timeTakenSeconds } = req.body;

    if (
      !quizId ||
      !courseId ||
      stepIndex === undefined ||
      score === undefined ||
      passed === undefined ||
      timeTakenSeconds === undefined
    ) {
      return res.status(400).json({
        error: 'quizId, courseId, stepIndex, score, passed and timeTakenSeconds are required',
      });
    }

    const analyticsUpdate = passed
      ? {
          $inc: { totalQuizzesPassed: 1 },
        }
      : {
          $inc: { totalQuizzesFailed: 1 },
        };

    await UserAnalytics.findOneAndUpdate(
      { uid: req.uid },
      {
        ...analyticsUpdate,
        $set: { lastActiveAt: new Date() },
        $push: {
          quizAttempts: {
            quizId,
            courseId,
            stepIndex: Number(stepIndex),
            score,
            passed,
            timeTakenSeconds,
            attemptedAt: new Date(),
          },
        },
      },
      { upsert: true, new: true, runValidators: true }
    );

    return res.json({ recorded: true });
  } catch (error) {
    return res.status(500).json({
      error: 'Failed to submit quiz result',
      details: error.message,
    });
  }
});

router.get('/:quizId', async (req, res) => {
  const quiz = await Quiz.findOne({ quizId: req.params.quizId });

  if (!quiz) {
    return res.status(404).json({ error: 'Quiz not found' });
  }

  res.json(quiz);
});

router.post('/', async (req, res) => {
  const quiz = await Quiz.create(req.body);
  res.status(201).json(quiz);
});

router.put('/:quizId', async (req, res) => {
  const quiz = await Quiz.findOneAndUpdate({ quizId: req.params.quizId }, req.body, {
    new: true,
    runValidators: true,
  });

  if (!quiz) {
    return res.status(404).json({ error: 'Quiz not found' });
  }

  res.json(quiz);
});

router.delete('/:quizId', async (req, res) => {
  const quiz = await Quiz.findOneAndDelete({ quizId: req.params.quizId });

  if (!quiz) {
    return res.status(404).json({ error: 'Quiz not found' });
  }

  res.json({ message: 'Quiz deleted' });
});

module.exports = router;
