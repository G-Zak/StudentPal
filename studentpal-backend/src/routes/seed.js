const express = require('express');
const Course = require('../models/Course');
const { COMPREHENSIVE_COURSES } = require('./seed-courses');

const router = express.Router();

function hasAdminKey(req) {
  const provided = req.headers['x-admin-key'];
  const expected = process.env.COURSE_ADMIN_KEY || process.env.ADMIN_API_KEY || '';
  return expected && provided && provided === expected;
}

function step(stepIndex, title, description, difficulty, estimatedMinutes) {
  return {
    stepIndex,
    title,
    description,
    difficulty,
    estimatedMinutes,
    resources: [],
  };
}

function course(courseId, title, emoji, category, difficultyLevel, totalWeeks, fieldTag, description, roadmap) {
  return {
    courseId,
    title,
    description,
    emoji,
    category,
    fieldTag,
    difficultyLevel,
    totalWeeks,
    roadmap,
    learningPath: roadmap,
    isActive: true,
  };
}

const seedCourses = [
  course(
    'python-for-beginners',
    'Python for Beginners',
    '🐍',
    'Programming',
    'BEGINNER',
    6,
    'Programming',
    'Start from the basics and build confidence writing Python programs.',
    [
      step(0, 'Getting Started', 'Install Python and learn how to run your first script.', 'BEGINNER', 30),
      step(1, 'Variables and Types', 'Understand numbers, strings, and variables.', 'BEGINNER', 40),
      step(2, 'Conditions and Loops', 'Control program flow with if statements and loops.', 'BEGINNER', 45),
      step(3, 'Functions', 'Write reusable functions and pass arguments safely.', 'BEGINNER', 45),
      step(4, 'Lists and Dictionaries', 'Store and organize data with core collections.', 'BEGINNER', 50),
      step(5, 'Files and Modules', 'Read files and split code into modules.', 'BEGINNER', 45),
      step(6, 'Mini Project', 'Build a simple command-line project to practice everything.', 'BEGINNER', 60),
    ]
  ),
  course(
    'web-development-with-node-js',
    'Web Development with Node.js',
    '🌐',
    'Programming',
    'INTERMEDIATE',
    8,
    'Programming',
    'Build backend web skills with Express, APIs, and persistence.',
    [
      step(0, 'Node.js Basics', 'Set up Node.js and understand the runtime.', 'INTERMEDIATE', 40),
      step(1, 'Express Routing', 'Create routes and middleware for real APIs.', 'INTERMEDIATE', 50),
      step(2, 'Request Validation', 'Validate input and handle errors cleanly.', 'INTERMEDIATE', 45),
      step(3, 'MongoDB Data', 'Model and store application data in MongoDB.', 'INTERMEDIATE', 60),
      step(4, 'Authentication', 'Add JWT or token-based auth patterns.', 'INTERMEDIATE', 55),
      step(5, 'Testing APIs', 'Write and run API tests.', 'INTERMEDIATE', 45),
      step(6, 'Deployment', 'Prepare the app for hosting and monitoring.', 'INTERMEDIATE', 50),
    ]
  ),
  course(
    'mobile-development-android',
    'Mobile Development Android',
    '📱',
    'Programming',
    'INTERMEDIATE',
    10,
    'Programming',
    'Learn Android app architecture, UI, storage, and networking.',
    [
      step(0, 'Android Studio Setup', 'Install tools and build your first app.', 'INTERMEDIATE', 40),
      step(1, 'Layouts and Views', 'Build screens with XML and responsive layouts.', 'INTERMEDIATE', 50),
      step(2, 'Activities and Fragments', 'Navigate between screens cleanly.', 'INTERMEDIATE', 50),
      step(3, 'Networking', 'Fetch remote data with Retrofit.', 'INTERMEDIATE', 55),
      step(4, 'Persistence', 'Store user data locally and sync it.', 'INTERMEDIATE', 55),
      step(5, 'Permissions and Media', 'Work with camera, mic, and storage access.', 'INTERMEDIATE', 50),
      step(6, 'Release Readiness', 'Prepare an Android app for production.', 'INTERMEDIATE', 60),
    ]
  ),
  course(
    'data-science-fundamentals',
    'Data Science Fundamentals',
    '📊',
    'Sciences',
    'ADVANCED',
    8,
    'Sciences',
    'Learn the core workflow for exploring, cleaning, and analyzing data.',
    [
      step(0, 'Data Thinking', 'Understand the data science workflow and goals.', 'ADVANCED', 40),
      step(1, 'Python for Data', 'Use Python tools for analysis and automation.', 'ADVANCED', 50),
      step(2, 'Cleaning Data', 'Handle missing values and inconsistent data.', 'ADVANCED', 55),
      step(3, 'Visualization', 'Communicate insights with charts.', 'ADVANCED', 45),
      step(4, 'Statistics Basics', 'Apply descriptive statistics and distributions.', 'ADVANCED', 60),
      step(5, 'Modeling Intro', 'Fit simple predictive models.', 'ADVANCED', 60),
      step(6, 'Capstone', 'Summarize a real dataset into actionable insights.', 'ADVANCED', 60),
    ]
  ),
  course(
    'ui-ux-design-principles',
    'UI/UX Design Principles',
    '🎨',
    'Design',
    'BEGINNER',
    4,
    'Design',
    'Build user-friendly interfaces with practical design foundations.',
    [
      step(0, 'Design Basics', 'Learn the difference between UI and UX.', 'BEGINNER', 30),
      step(1, 'Layout and Hierarchy', 'Create clear visual structure.', 'BEGINNER', 40),
      step(2, 'Color and Typography', 'Choose type and color deliberately.', 'BEGINNER', 40),
      step(3, 'Components', 'Design buttons, cards, and forms.', 'BEGINNER', 45),
      step(4, 'Wireframes', 'Turn ideas into low-fidelity sketches.', 'BEGINNER', 45),
      step(5, 'Prototyping', 'Test interaction patterns quickly.', 'BEGINNER', 45),
      step(6, 'Review and Iterate', 'Refine the design using feedback.', 'BEGINNER', 40),
    ]
  ),
];

router.post('/', async (req, res) => {
  try {
    if (!hasAdminKey(req)) {
      return res.status(403).json({ error: 'Forbidden' });
    }

    const allCourses = [...seedCourses, ...COMPREHENSIVE_COURSES];
    const saved = [];
    
    for (const item of allCourses) {
      const course = await Course.findOneAndUpdate(
        { courseId: item.courseId },
        { $set: item },
        { upsert: true, new: true, runValidators: true, setDefaultsOnInsert: true }
      );
      saved.push(course);
    }

    return res.status(201).json({ 
      seeded: saved.length, 
      courses: saved.map((course) => course.courseId),
      message: `Successfully seeded ${saved.length} courses with roadmaps and quizzes`
    });
  } catch (error) {
    return res.status(500).json({ error: 'Failed to seed courses', details: error.message });
  }
});

module.exports = router;
