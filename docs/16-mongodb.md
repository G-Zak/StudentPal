# 16 - MongoDB Backend

## 🍃 Vue d'ensemble

MongoDB stocke les données de cours, quiz, et roadmaps d'apprentissage via le backend Node.js.

## 🔧 Configuration

### Installation

```bash
# Local MongoDB
brew install mongodb-community@7.0
brew services start mongodb-community@7.0

# Ou MongoDB Atlas (Cloud)
# Créer un cluster sur https://www.mongodb.com/cloud/atlas
```

### Connection String

```javascript
// .env
MONGODB_URI=mongodb://localhost:27017/studentpal
# Ou Atlas
MONGODB_URI=mongodb+srv://username:password@cluster.mongodb.net/studentpal
```

## 📊 Structure des Collections

### courses

```javascript
{
  _id: ObjectId("..."),
  title: "Web Development Fundamentals",
  description: "Learn HTML, CSS, and JavaScript basics",
  category: "Web Development",
  emoji: "🌐",
  difficulty: "Beginner",
  duration: "4 weeks",
  learningPath: [
    {
      stepNumber: 1,
      title: "Introduction to HTML",
      description: "Learn HTML basics and structure",
      content: "Detailed content here...",
      difficulty: "Beginner",
      estimatedTime: "2 hours",
      resources: ["https://..."]
    },
    // ... more steps
  ],
  prerequisites: ["Basic computer skills"],
  tags: ["web", "frontend", "html", "css", "javascript"],
  createdAt: ISODate("2025-01-01T00:00:00Z"),
  updatedAt: ISODate("2025-01-01T00:00:00Z")
}
```

### quizzes

```javascript
{
  _id: ObjectId("..."),
  courseId: "course_id_here",
  stepNumber: 1,
  title: "HTML Basics Quiz",
  questions: [
    {
      question: "What does HTML stand for?",
      options: [
        "Hyper Text Markup Language",
        "High Tech Modern Language",
        "Home Tool Markup Language",
        "Hyperlinks and Text Markup Language"
      ],
      correctAnswer: 0,
      explanation: "HTML stands for Hyper Text Markup Language"
    },
    // ... more questions
  ],
  passingScore: 70,
  timeLimit: 600, // seconds
  createdAt: ISODate("2025-01-01T00:00:00Z")
}
```

## 🔍 Requêtes MongoDB

### Find

```javascript
// Tous les cours
db.courses.find({})

// Cours par catégorie
db.courses.find({ category: "Web Development" })

// Cours débutant
db.courses.find({ difficulty: "Beginner" })

// Recherche texte
db.courses.find({ 
  $text: { $search: "javascript" } 
})

// Projection (sélectionner certains champs)
db.courses.find(
  { category: "Web Development" },
  { title: 1, emoji: 1, difficulty: 1 }
)
```

### Aggregation

```javascript
// Compter cours par catégorie
db.courses.aggregate([
  {
    $group: {
      _id: "$category",
      count: { $sum: 1 }
    }
  }
])

// Cours avec nombre d'étapes
db.courses.aggregate([
  {
    $project: {
      title: 1,
      category: 1,
      stepsCount: { $size: "$learningPath" }
    }
  }
])

// Statistiques par difficulté
db.courses.aggregate([
  {
    $group: {
      _id: "$difficulty",
      count: { $sum: 1 },
      avgSteps: { $avg: { $size: "$learningPath" } }
    }
  }
])
```

### Update

```javascript
// Mettre à jour un cours
db.courses.updateOne(
  { _id: ObjectId("...") },
  { 
    $set: { 
      title: "New Title",
      updatedAt: new Date()
    } 
  }
)

// Ajouter une étape
db.courses.updateOne(
  { _id: ObjectId("...") },
  {
    $push: {
      learningPath: {
        stepNumber: 8,
        title: "Advanced Topics",
        // ...
      }
    }
  }
)

// Ajouter un tag
db.courses.updateOne(
  { _id: ObjectId("...") },
  { $addToSet: { tags: "advanced" } }
)
```

### Delete

```javascript
// Supprimer un cours
db.courses.deleteOne({ _id: ObjectId("...") })

// Supprimer tous les cours d'une catégorie
db.courses.deleteMany({ category: "Old Category" })
```

## 📈 Indexes

```javascript
// Index sur title et description pour recherche texte
db.courses.createIndex({ 
  title: "text", 
  description: "text",
  category: "text"
})

// Index sur category pour filtrage rapide
db.courses.createIndex({ category: 1 })

// Index composé
db.courses.createIndex({ 
  category: 1, 
  difficulty: 1 
})

// Index sur courseId et stepNumber pour quiz
db.quizzes.createIndex({ 
  courseId: 1, 
  stepNumber: 1 
})
```

## 🔄 Mongoose Models

Voir [03-backend-nodejs.md](./03-backend-nodejs.md) pour les modèles Mongoose complets.

## 🌱 Seed Data

### Exemple de Cours Complet

```javascript
{
  title: "Python Programming Fundamentals",
  description: "Master Python from basics to advanced concepts",
  category: "Programming",
  emoji: "🐍",
  difficulty: "Beginner",
  duration: "6 weeks",
  learningPath: [
    {
      stepNumber: 1,
      title: "Python Basics & Syntax",
      description: "Learn Python syntax, variables, and data types",
      content: `
        # Python Basics
        
        ## Variables
        Python uses dynamic typing:
        \`\`\`python
        name = "Alice"
        age = 25
        height = 1.75
        \`\`\`
        
        ## Data Types
        - int: 42
        - float: 3.14
        - str: "Hello"
        - bool: True/False
        - list: [1, 2, 3]
        - dict: {"key": "value"}
      `,
      difficulty: "Beginner",
      estimatedTime: "3 hours",
      resources: [
        "https://docs.python.org/3/tutorial/",
        "https://www.learnpython.org/"
      ]
    },
    {
      stepNumber: 2,
      title: "Control Flow & Functions",
      description: "Master if/else, loops, and functions",
      content: "...",
      difficulty: "Beginner",
      estimatedTime: "4 hours",
      resources: []
    },
    // ... 5 more steps
  ],
  prerequisites: ["Basic computer literacy"],
  tags: ["python", "programming", "beginner", "coding"],
  createdAt: new Date(),
  updatedAt: new Date()
}
```

## 🔧 Maintenance

### Backup

```bash
# Backup database
mongodump --db studentpal --out /backup/

# Restore database
mongorestore --db studentpal /backup/studentpal/
```

### Monitoring

```javascript
// Check database stats
db.stats()

// Check collection stats
db.courses.stats()

// Current operations
db.currentOp()

// Server status
db.serverStatus()
```

## 🚀 Performance Tips

1. **Utiliser des indexes** pour les requêtes fréquentes
2. **Limiter les résultats** avec `.limit()`
3. **Projections** pour ne récupérer que les champs nécessaires
4. **Aggregation pipeline** pour calculs complexes
5. **Connection pooling** dans l'application

---

**Prochaine section** : [Cours et Apprentissage](./17-courses-learning.md)
