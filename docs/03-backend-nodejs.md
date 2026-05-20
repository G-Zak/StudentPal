# 03 - Backend Node.js

## 🚀 Architecture Backend

Le backend StudentPal est construit avec **Node.js + Express** et utilise **MongoDB** pour stocker les cours, quiz, et données d'apprentissage.

## 📁 Structure du Projet

```
studentpal-backend/
├── src/
│   ├── models/
│   │   ├── Course.js              # Modèle MongoDB pour cours
│   │   ├── Quiz.js                # Modèle MongoDB pour quiz
│   │   └── User.js                # Modèle utilisateur (optionnel)
│   │
│   ├── routes/
│   │   ├── courses.js             # Routes CRUD cours
│   │   ├── quiz.js                # Routes quiz
│   │   ├── seed.js                # Route pour seed data
│   │   └── seed-courses.js        # Données de seed
│   │
│   ├── middleware/
│   │   ├── auth.js                # Middleware authentification
│   │   └── errorHandler.js        # Gestion erreurs globale
│   │
│   └── config/
│       └── database.js            # Configuration MongoDB
│
├── server.js                      # Point d'entrée
├── package.json                   # Dépendances
└── .env                           # Variables d'environnement
```

## 🔧 Configuration

### package.json

```json
{
  "name": "studentpal-backend",
  "version": "1.0.0",
  "description": "Backend API for StudentPal",
  "main": "server.js",
  "scripts": {
    "start": "node server.js",
    "dev": "nodemon server.js",
    "seed": "node src/routes/seed.js"
  },
  "dependencies": {
    "express": "^4.18.2",
    "mongoose": "^7.5.0",
    "cors": "^2.8.5",
    "dotenv": "^16.3.1",
    "body-parser": "^1.20.2"
  },
  "devDependencies": {
    "nodemon": "^3.0.1"
  }
}
```

### .env

```env
PORT=3000
MONGODB_URI=mongodb://localhost:27017/studentpal
NODE_ENV=development
```

## 🌐 Server.js - Point d'Entrée

```javascript
const express = require('express');
const cors = require('cors');
const mongoose = require('mongoose');
require('dotenv').config();

const app = express();
const PORT = process.env.PORT || 3000;

// Middleware
app.use(cors());
app.use(express.json());
app.use(express.urlencoded({ extended: true }));

// MongoDB Connection
mongoose.connect(process.env.MONGODB_URI, {
  useNewUrlParser: true,
  useUnifiedTopology: true
})
.then(() => console.log('✅ MongoDB connected'))
.catch(err => console.error('❌ MongoDB connection error:', err));

// Routes
app.use('/api/courses', require('./src/routes/courses'));
app.use('/api/quiz', require('./src/routes/quiz'));
app.use('/api/seed', require('./src/routes/seed'));

// Health check
app.get('/health', (req, res) => {
  res.json({ 
    status: 'OK', 
    timestamp: new Date().toISOString(),
    mongodb: mongoose.connection.readyState === 1 ? 'connected' : 'disconnected'
  });
});

// Error handling middleware
app.use((err, req, res, next) => {
  console.error(err.stack);
  res.status(500).json({ 
    error: 'Something went wrong!',
    message: err.message 
  });
});

// Start server
app.listen(PORT, () => {
  console.log(`🚀 Server running on http://localhost:${PORT}`);
});

module.exports = app;
```

## 📊 Modèles MongoDB

### Course.js

```javascript
const mongoose = require('mongoose');

const learningStepSchema = new mongoose.Schema({
  stepNumber: { type: Number, required: true },
  title: { type: String, required: true },
  description: { type: String, required: true },
  content: { type: String, required: true },
  difficulty: { 
    type: String, 
    enum: ['Beginner', 'Intermediate', 'Advanced'],
    default: 'Beginner'
  },
  estimatedTime: { type: String, default: '30 min' },
  resources: [{ type: String }]
});

const courseSchema = new mongoose.Schema({
  title: { 
    type: String, 
    required: true,
    unique: true 
  },
  description: { 
    type: String, 
    required: true 
  },
  category: { 
    type: String, 
    required: true 
  },
  emoji: { 
    type: String, 
    default: '📚' 
  },
  difficulty: { 
    type: String, 
    enum: ['Beginner', 'Intermediate', 'Advanced'],
    default: 'Beginner'
  },
  duration: { 
    type: String, 
    default: '4 weeks' 
  },
  learningPath: [learningStepSchema],
  prerequisites: [{ type: String }],
  tags: [{ type: String }],
  createdAt: { 
    type: Date, 
    default: Date.now 
  },
  updatedAt: { 
    type: Date, 
    default: Date.now 
  }
});

// Index pour recherche rapide
courseSchema.index({ title: 'text', description: 'text', category: 'text' });

module.exports = mongoose.model('Course', courseSchema);
```

### Quiz.js

```javascript
const mongoose = require('mongoose');

const questionSchema = new mongoose.Schema({
  question: { type: String, required: true },
  options: [{ type: String, required: true }],
  correctAnswer: { type: Number, required: true },
  explanation: { type: String }
});

const quizSchema = new mongoose.Schema({
  courseId: { 
    type: String, 
    required: true 
  },
  stepNumber: { 
    type: Number, 
    required: true 
  },
  title: { 
    type: String, 
    required: true 
  },
  questions: [questionSchema],
  passingScore: { 
    type: Number, 
    default: 70 
  },
  timeLimit: { 
    type: Number, 
    default: 600 
  }, // en secondes
  createdAt: { 
    type: Date, 
    default: Date.now 
  }
});

// Index composé pour recherche rapide
quizSchema.index({ courseId: 1, stepNumber: 1 });

module.exports = mongoose.model('Quiz', quizSchema);
```

## 🛣️ Routes API

### courses.js

```javascript
const express = require('express');
const router = express.Router();
const Course = require('../models/Course');

// GET /api/courses - Récupérer tous les cours
router.get('/', async (req, res) => {
  try {
    const { category, difficulty, search } = req.query;
    
    let query = {};
    
    if (category) {
      query.category = category;
    }
    
    if (difficulty) {
      query.difficulty = difficulty;
    }
    
    if (search) {
      query.$text = { $search: search };
    }
    
    const courses = await Course.find(query)
      .select('-learningPath') // Exclure learningPath pour liste
      .sort({ createdAt: -1 });
    
    res.json({
      success: true,
      count: courses.length,
      data: courses
    });
  } catch (error) {
    res.status(500).json({
      success: false,
      error: error.message
    });
  }
});

// GET /api/courses/:id - Récupérer un cours par ID
router.get('/:id', async (req, res) => {
  try {
    const course = await Course.findById(req.params.id);
    
    if (!course) {
      return res.status(404).json({
        success: false,
        error: 'Course not found'
      });
    }
    
    res.json({
      success: true,
      data: course
    });
  } catch (error) {
    res.status(500).json({
      success: false,
      error: error.message
    });
  }
});

// POST /api/courses - Créer un nouveau cours
router.post('/', async (req, res) => {
  try {
    const course = await Course.create(req.body);
    
    res.status(201).json({
      success: true,
      data: course
    });
  } catch (error) {
    res.status(400).json({
      success: false,
      error: error.message
    });
  }
});

// PUT /api/courses/:id - Mettre à jour un cours
router.put('/:id', async (req, res) => {
  try {
    const course = await Course.findByIdAndUpdate(
      req.params.id,
      { ...req.body, updatedAt: Date.now() },
      { new: true, runValidators: true }
    );
    
    if (!course) {
      return res.status(404).json({
        success: false,
        error: 'Course not found'
      });
    }
    
    res.json({
      success: true,
      data: course
    });
  } catch (error) {
    res.status(400).json({
      success: false,
      error: error.message
    });
  }
});

// DELETE /api/courses/:id - Supprimer un cours
router.delete('/:id', async (req, res) => {
  try {
    const course = await Course.findByIdAndDelete(req.params.id);
    
    if (!course) {
      return res.status(404).json({
        success: false,
        error: 'Course not found'
      });
    }
    
    res.json({
      success: true,
      data: {}
    });
  } catch (error) {
    res.status(500).json({
      success: false,
      error: error.message
    });
  }
});

// GET /api/courses/:id/steps/:stepNumber - Récupérer une étape
router.get('/:id/steps/:stepNumber', async (req, res) => {
  try {
    const course = await Course.findById(req.params.id);
    
    if (!course) {
      return res.status(404).json({
        success: false,
        error: 'Course not found'
      });
    }
    
    const step = course.learningPath.find(
      s => s.stepNumber === parseInt(req.params.stepNumber)
    );
    
    if (!step) {
      return res.status(404).json({
        success: false,
        error: 'Step not found'
      });
    }
    
    res.json({
      success: true,
      data: step
    });
  } catch (error) {
    res.status(500).json({
      success: false,
      error: error.message
    });
  }
});

module.exports = router;
```

### quiz.js

```javascript
const express = require('express');
const router = express.Router();
const Quiz = require('../models/Quiz');

// GET /api/quiz/:courseId/:stepNumber - Récupérer quiz pour une étape
router.get('/:courseId/:stepNumber', async (req, res) => {
  try {
    const quiz = await Quiz.findOne({
      courseId: req.params.courseId,
      stepNumber: parseInt(req.params.stepNumber)
    });
    
    if (!quiz) {
      return res.status(404).json({
        success: false,
        error: 'Quiz not found'
      });
    }
    
    res.json({
      success: true,
      data: quiz
    });
  } catch (error) {
    res.status(500).json({
      success: false,
      error: error.message
    });
  }
});

// POST /api/quiz - Créer un nouveau quiz
router.post('/', async (req, res) => {
  try {
    const quiz = await Quiz.create(req.body);
    
    res.status(201).json({
      success: true,
      data: quiz
    });
  } catch (error) {
    res.status(400).json({
      success: false,
      error: error.message
    });
  }
});

// POST /api/quiz/:id/submit - Soumettre réponses et calculer score
router.post('/:id/submit', async (req, res) => {
  try {
    const quiz = await Quiz.findById(req.params.id);
    
    if (!quiz) {
      return res.status(404).json({
        success: false,
        error: 'Quiz not found'
      });
    }
    
    const { answers } = req.body; // Array d'index de réponses
    
    let correctCount = 0;
    const results = quiz.questions.map((q, index) => {
      const isCorrect = answers[index] === q.correctAnswer;
      if (isCorrect) correctCount++;
      
      return {
        questionIndex: index,
        userAnswer: answers[index],
        correctAnswer: q.correctAnswer,
        isCorrect,
        explanation: q.explanation
      };
    });
    
    const score = Math.round((correctCount / quiz.questions.length) * 100);
    const passed = score >= quiz.passingScore;
    
    res.json({
      success: true,
      data: {
        score,
        passed,
        correctCount,
        totalQuestions: quiz.questions.length,
        results
      }
    });
  } catch (error) {
    res.status(500).json({
      success: false,
      error: error.message
    });
  }
});

module.exports = router;
```

## 🌱 Seed Data

### seed.js

```javascript
const mongoose = require('mongoose');
const Course = require('../models/Course');
const Quiz = require('../models/Quiz');
const { COMPREHENSIVE_COURSES } = require('./seed-courses');
require('dotenv').config();

async function seedDatabase() {
  try {
    await mongoose.connect(process.env.MONGODB_URI);
    console.log('✅ Connected to MongoDB');
    
    // Clear existing data
    await Course.deleteMany({});
    await Quiz.deleteMany({});
    console.log('🗑️  Cleared existing data');
    
    // Insert courses
    const courses = await Course.insertMany(COMPREHENSIVE_COURSES);
    console.log(`✅ Inserted ${courses.length} courses`);
    
    // Generate quizzes for each course step
    let quizCount = 0;
    for (const course of courses) {
      for (const step of course.learningPath) {
        const quiz = await Quiz.create({
          courseId: course._id.toString(),
          stepNumber: step.stepNumber,
          title: `Quiz: ${step.title}`,
          questions: generateQuizQuestions(step),
          passingScore: 70,
          timeLimit: 600
        });
        quizCount++;
      }
    }
    console.log(`✅ Generated ${quizCount} quizzes`);
    
    console.log('🎉 Database seeded successfully!');
    process.exit(0);
  } catch (error) {
    console.error('❌ Seed error:', error);
    process.exit(1);
  }
}

function generateQuizQuestions(step) {
  // Génération automatique de 5 questions par étape
  return [
    {
      question: `What is the main topic of "${step.title}"?`,
      options: [
        step.title,
        'Something else',
        'Not related',
        'Unknown'
      ],
      correctAnswer: 0,
      explanation: `The main topic is ${step.title}`
    },
    // ... 4 autres questions générées
  ];
}

seedDatabase();
```

## 🔌 Intégration Android

### ApiClient.java

```java
public class ApiClient {
    private static final String BASE_URL = "http://10.0.2.2:3000/api/";
    private static final OkHttpClient client = new OkHttpClient();
    private static final Gson gson = new Gson();
    
    public static void getCourses(CoursesCallback callback) {
        Request request = new Request.Builder()
            .url(BASE_URL + "courses")
            .build();
        
        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onResponse(Call call, Response response) {
                try {
                    String json = response.body().string();
                    ApiResponse<List<CourseModel>> apiResponse = 
                        gson.fromJson(json, 
                            new TypeToken<ApiResponse<List<CourseModel>>>(){}.getType());
                    
                    callback.onSuccess(apiResponse.data);
                } catch (Exception e) {
                    callback.onFailure(e);
                }
            }
            
            @Override
            public void onFailure(Call call, IOException e) {
                callback.onFailure(e);
            }
        });
    }
}
```

## 📈 Performance et Optimisation

### Caching avec Redis (optionnel)

```javascript
const redis = require('redis');
const client = redis.createClient();

// Middleware de cache
const cacheMiddleware = (duration) => {
  return async (req, res, next) => {
    const key = `cache:${req.originalUrl}`;
    
    try {
      const cached = await client.get(key);
      if (cached) {
        return res.json(JSON.parse(cached));
      }
      
      res.originalJson = res.json;
      res.json = (data) => {
        client.setex(key, duration, JSON.stringify(data));
        res.originalJson(data);
      };
      
      next();
    } catch (error) {
      next();
    }
  };
};

// Utilisation
router.get('/', cacheMiddleware(300), async (req, res) => {
  // Route handler
});
```

---

**Prochaine section** : [Intelligence Artificielle](./04-ai-integration.md)
