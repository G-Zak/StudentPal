const express = require('express');
const axios = require('axios');
const Course = require('../models/Course');

const router = express.Router();

function hasAdminKey(req) {
  const provided = req.headers['x-admin-key'];
  const expected = process.env.COURSE_ADMIN_KEY || process.env.ADMIN_API_KEY || '';
  return expected && provided && provided === expected;
}

function normalizeRoadmap(course) {
  const roadmap = Array.isArray(course.roadmap) && course.roadmap.length > 0
    ? course.roadmap
    : Array.isArray(course.learningPath) ? course.learningPath : [];

  return roadmap.map((step, index) => ({
    stepIndex: typeof step.stepIndex === 'number' ? step.stepIndex : index,
    title: step.title || `Step ${index + 1}`,
    description: step.description || '',
    difficulty: step.difficulty || course.difficultyLevel || 'BEGINNER',
    estimatedMinutes: typeof step.estimatedMinutes === 'number' ? step.estimatedMinutes : 30,
    resources: Array.isArray(step.resources) ? step.resources : [],
  }));
}

function serializeCourse(course, includeRoadmap = false) {
  if (!course) return null;
  const plain = typeof course.toObject === 'function' ? course.toObject() : course;
  const roadmap = normalizeRoadmap(plain);
  const payload = {
    courseId: plain.courseId,
    title: plain.title,
    description: plain.description,
    emoji: plain.emoji,
    category: plain.category,
    fieldTag: plain.fieldTag || plain.category,
    difficultyLevel: plain.difficultyLevel,
    totalWeeks: plain.totalWeeks,
    isActive: plain.isActive !== false,
    createdAt: plain.createdAt,
    useCount: plain.useCount || 0,
    totalSteps: roadmap.length,
  };

  if (includeRoadmap) {
    payload.roadmap = roadmap;
    payload.learningPath = roadmap;
  }

  return payload;
}

router.get('/', async (req, res) => {
  try {
    const courses = await Course.find({ isActive: true })
      .sort({ useCount: -1, createdAt: -1 })
      .lean();

    return res.json(courses.map((course) => serializeCourse(course, false)));
  } catch (error) {
    return res.status(500).json({ error: 'Failed to fetch courses', details: error.message });
  }
});

router.get('/:courseId', async (req, res) => {
  try {
    const course = await Course.findOne({ courseId: req.params.courseId });
    if (!course) return res.status(404).json({ error: 'Course not found' });
    return res.json(serializeCourse(course, true));
  } catch (error) {
    return res.status(500).json({ error: 'Failed to fetch course', details: error.message });
  }
});

router.post('/', async (req, res) => {
  try {
    if (!hasAdminKey(req)) {
      return res.status(403).json({ error: 'Forbidden' });
    }

    const payload = req.body || {};
    const courseId = payload.courseId || slugify(payload.title || '');
    if (!courseId || !payload.title || !payload.description || !payload.emoji || !payload.category || !payload.difficultyLevel || !payload.totalWeeks || !payload.fieldTag) {
      return res.status(400).json({ error: 'Missing required course fields' });
    }

    const roadmap = normalizeRoadmap(payload);
    const course = await Course.findOneAndUpdate(
      { courseId },
      {
        courseId,
        title: payload.title,
        description: payload.description,
        emoji: payload.emoji,
        category: payload.category,
        difficultyLevel: payload.difficultyLevel,
        totalWeeks: payload.totalWeeks,
        fieldTag: payload.fieldTag,
        learningPath: roadmap,
        roadmap,
        isActive: payload.isActive !== false,
      },
      { new: true, upsert: true, runValidators: true, setDefaultsOnInsert: true }
    );

    return res.status(201).json(serializeCourse(course, true));
  } catch (error) {
    return res.status(500).json({ error: 'Failed to create course', details: error.message });
  }
});

function slugify(value) {
  return String(value)
    .toLowerCase()
    .trim()
    .replace(/[^a-z0-9\s-]/g, '')
    .replace(/\s+/g, '-')
    .replace(/-+/g, '-');
}

function extractJsonArray(payload) {
  const cleaned = String(payload)
    .replace(/^```json\s*/i, '')
    .replace(/^```\s*/i, '')
    .replace(/```\s*$/i, '')
    .trim();

  const startIndex = cleaned.indexOf('[');
  const endIndex = cleaned.lastIndexOf(']');

  if (startIndex === -1 || endIndex === -1) {
    throw new Error('Gemini response did not contain a JSON array');
  }

  return JSON.parse(cleaned.slice(startIndex, endIndex + 1));
}

function buildGeneratePrompt({ interests, university, fieldOfStudy }) {
  return `Generate 8 course suggestions for a ${fieldOfStudy} student at ${university} interested in ${interests.join(', ')}. Return ONLY a JSON array. Each object: title, description(max 25 words), emoji, category, difficultyLevel(BEGINNER/INTERMEDIATE/ADVANCED/EXPERT), totalWeeks(int 2-12), fieldTag(one of the interests), learningPath(array of 7 objects: {index,title,description,difficulty,estimatedMinutes}). No markdown.`;
}

function buildSearchPrompt(query) {
  return `Generate 2 course suggestions matching: ${query}. Return ONLY a JSON array. Each object: title, description(max 25 words), emoji, category, difficultyLevel(BEGINNER/INTERMEDIATE/ADVANCED/EXPERT), totalWeeks(int 2-12), fieldTag(one of the natural topic tags), learningPath(array of 7 objects: {index,title,description,difficulty,estimatedMinutes}). No markdown.`;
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

  return extractJsonArray(text);
}

async function upsertCourses(coursePayloads) {
  const savedCourses = [];

  for (const payload of coursePayloads) {
    const courseId = slugify(payload.title);

    const course = await Course.findOneAndUpdate(
      { courseId },
      {
        courseId,
        title: payload.title,
        description: payload.description,
        emoji: payload.emoji,
        category: payload.category,
        difficultyLevel: payload.difficultyLevel,
        totalWeeks: payload.totalWeeks,
        fieldTag: payload.fieldTag,
        learningPath: Array.isArray(payload.learningPath) ? payload.learningPath : [],
      },
      {
        new: true,
        upsert: true,
        runValidators: true,
        setDefaultsOnInsert: true,
      }
    );

    savedCourses.push(course);
  }

  return savedCourses;
}

async function incrementUseCounts(courseIds) {
  if (!courseIds.length) {
    return;
  }

  await Course.updateMany({ courseId: { $in: courseIds } }, { $inc: { useCount: 1 } });
}

router.post('/generate', async (req, res) => {
  try {
    const interests = Array.isArray(req.body.interests) ? req.body.interests : [];
    const { university, fieldOfStudy } = req.body;

    if (!interests.length || !university || !fieldOfStudy) {
      return res.status(400).json({
        error: 'interests, university and fieldOfStudy are required',
      });
    }

    const sevenDaysAgo = new Date(Date.now() - 7 * 24 * 60 * 60 * 1000);
    const cachedCourses = await Course.find({
      fieldTag: { $in: interests },
      createdAt: { $gt: sevenDaysAgo },
    })
      .sort({ useCount: -1, createdAt: -1 })
      .limit(8);

    if (cachedCourses.length >= 8) {
      await incrementUseCounts(cachedCourses.map((course) => course.courseId));
      return res.json(cachedCourses);
    }

    const geminiCourses = await callGemini(
      buildGeneratePrompt({ interests, university, fieldOfStudy })
    );

    const savedCourses = await upsertCourses(geminiCourses.slice(0, 8));
    await incrementUseCounts(savedCourses.map((course) => course.courseId));

    return res.json(savedCourses);
  } catch (error) {
    return res.status(500).json({
      error: 'Failed to generate courses',
      details: error.message,
    });
  }
});

router.get('/by-field/:fieldTag', async (req, res) => {
  try {
    const courses = await Course.find({ fieldTag: req.params.fieldTag })
      .sort({ useCount: -1, createdAt: -1 })
      .limit(12);

    await incrementUseCounts(courses.map((course) => course.courseId));

    return res.json(courses);
  } catch (error) {
    return res.status(500).json({
      error: 'Failed to fetch courses by field',
      details: error.message,
    });
  }
});

router.post('/search', async (req, res) => {
  try {
    const query = String(req.body.query || '').trim();

    if (!query) {
      return res.status(400).json({ error: 'query is required' });
    }

    let results = await Course.find(
      { $text: { $search: query } },
      { score: { $meta: 'textScore' } }
    )
      .sort({ score: { $meta: 'textScore' }, useCount: -1, createdAt: -1 })
      .limit(12);

    if (results.length < 3) {
      const generatedCourses = await callGemini(buildSearchPrompt(query));
      const savedCourses = await upsertCourses(generatedCourses.slice(0, 2));

      const existingCourseIds = new Set(results.map((course) => course.courseId));
      results = [
        ...results,
        ...savedCourses.filter((course) => !existingCourseIds.has(course.courseId)),
      ];
    }

    await incrementUseCounts(results.map((course) => course.courseId));

    return res.json(results);
  } catch (error) {
    return res.status(500).json({
      error: 'Failed to search courses',
      details: error.message,
    });
  }
});

router.put('/:courseId', async (req, res) => {
  const course = await Course.findOneAndUpdate({ courseId: req.params.courseId }, req.body, {
    new: true,
    runValidators: true,
  });

  if (!course) {
    return res.status(404).json({ error: 'Course not found' });
  }

  res.json(course);
});

router.delete('/:courseId', async (req, res) => {
  const course = await Course.findOneAndDelete({ courseId: req.params.courseId });

  if (!course) {
    return res.status(404).json({ error: 'Course not found' });
  }

  res.json({ message: 'Course deleted' });
});

module.exports = router;
