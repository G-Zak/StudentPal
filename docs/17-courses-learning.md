# 17 - Cours et Apprentissage

## 📚 Système de Cours

StudentPal propose un système complet d'apprentissage avec cours structurés, roadmaps, quiz et suivi de progression.

## 🏗️ Architecture

```
AddFragment (Catalogue)
       ↓
CourseDetailActivity
       ↓
Learning Steps (1-7)
       ↓
Quiz per Step
       ↓
Progress Tracking
       ↓
Badges & Completion
```

## 📊 Structure d'un Cours

### Composants

1. **Métadonnées**
   - Titre, description, emoji
   - Catégorie, difficulté, durée
   - Prérequis, tags

2. **Learning Path** (7 étapes)
   - Titre et description
   - Contenu détaillé (Markdown)
   - Difficulté, temps estimé
   - Ressources externes

3. **Quiz** (par étape)
   - 5 questions minimum
   - Options multiples
   - Score de passage (70%)
   - Explications

## 📱 AddFragment - Catalogue

```java
public class AddFragment extends Fragment {
    private RecyclerView coursesRecyclerView;
    private CoursesAdapter coursesAdapter;
    private List<CourseModel> coursesList;
    
    private void loadCourses() {
        // Try backend API
        ApiClient.getCourses(new CoursesCallback() {
            @Override
            public void onSuccess(List<CourseModel> courses) {
                displayCourses(courses);
            }
            
            @Override
            public void onFailure(Exception e) {
                // Fallback to mock data
                displayCourses(MockCourses.getAll());
            }
        });
    }
    
    private void displayCourses(List<CourseModel> courses) {
        coursesList.clear();
        coursesList.addAll(courses);
        coursesAdapter.notifyDataSetChanged();
    }
}
```

## 🎓 CourseDetailActivity

```java
public class CourseDetailActivity extends AppCompatActivity {
    private String courseId;
    private CourseModel course;
    private boolean isEnrolled = false;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_course_detail);
        
        courseId = getIntent().getStringExtra("COURSE_ID");
        loadCourseDetails();
        checkEnrollmentStatus();
    }
    
    private void loadCourseDetails() {
        ApiClient.getCourseById(courseId, new CourseCallback() {
            @Override
            public void onSuccess(CourseModel course) {
                CourseDetailActivity.this.course = course;
                displayCourseInfo();
                displayLearningPath();
            }
            
            @Override
            public void onFailure(Exception e) {
                Toast.makeText(CourseDetailActivity.this,
                    "Failed to load course",
                    Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private void checkEnrollmentStatus() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(user.getUid())
            .collection("enrolledCourses")
            .document(courseId)
            .get()
            .addOnSuccessListener(doc -> {
                isEnrolled = doc.exists();
                updateEnrollButton();
            });
    }
    
    private void enrollInCourse() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            return;
        }
        
        Map<String, Object> enrollment = new HashMap<>();
        enrollment.put("enrolledAt", FieldValue.serverTimestamp());
        enrollment.put("courseTitle", course.getTitle());
        
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(user.getUid())
            .collection("enrolledCourses")
            .document(courseId)
            .set(enrollment)
            .addOnSuccessListener(aVoid -> {
                isEnrolled = true;
                updateEnrollButton();
                Toast.makeText(this, "Enrolled successfully!", Toast.LENGTH_SHORT).show();
                
                // Initialize progress
                initializeProgress();
            })
            .addOnFailureListener(e -> {
                Toast.makeText(this, "Enrollment failed", Toast.LENGTH_SHORT).show();
            });
    }
    
    private void initializeProgress() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        
        Map<String, Object> progress = new HashMap<>();
        progress.put("completedSteps", new ArrayList<Integer>());
        progress.put("lastAccessedAt", FieldValue.serverTimestamp());
        
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(user.getUid())
            .collection("progress")
            .document(courseId)
            .set(progress);
    }
    
    private void openStep(int stepNumber) {
        if (!isEnrolled) {
            Toast.makeText(this, "Please enroll first", Toast.LENGTH_SHORT).show();
            return;
        }
        
        Intent intent = new Intent(this, LearningStepActivity.class);
        intent.putExtra("COURSE_ID", courseId);
        intent.putExtra("STEP_NUMBER", stepNumber);
        startActivity(intent);
    }
}
```

## 📖 LearningStepActivity

```java
public class LearningStepActivity extends AppCompatActivity {
    private String courseId;
    private int stepNumber;
    private LearningStep step;
    
    private TextView stepTitle;
    private TextView stepContent;
    private MaterialButton btnCompleteStep;
    private MaterialButton btnTakeQuiz;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_learning_step);
        
        courseId = getIntent().getStringExtra("COURSE_ID");
        stepNumber = getIntent().getIntExtra("STEP_NUMBER", 1);
        
        loadStepContent();
        checkStepCompletion();
    }
    
    private void loadStepContent() {
        ApiClient.getCourseStep(courseId, stepNumber, new StepCallback() {
            @Override
            public void onSuccess(LearningStep step) {
                LearningStepActivity.this.step = step;
                displayStep();
            }
            
            @Override
            public void onFailure(Exception e) {
                Toast.makeText(LearningStepActivity.this,
                    "Failed to load step",
                    Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private void displayStep() {
        stepTitle.setText(step.getTitle());
        
        // Render Markdown content
        Markwon markwon = Markwon.create(this);
        markwon.setMarkdown(stepContent, step.getContent());
    }
    
    private void completeStep() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(user.getUid())
            .collection("progress")
            .document(courseId)
            .update("completedSteps", FieldValue.arrayUnion(stepNumber))
            .addOnSuccessListener(aVoid -> {
                Toast.makeText(this, "Step completed!", Toast.LENGTH_SHORT).show();
                btnTakeQuiz.setEnabled(true);
                
                // Log progress
                logProgress();
            });
    }
    
    private void logProgress() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US)
            .format(new Date());
        
        Map<String, Object> log = new HashMap<>();
        log.put("at", FieldValue.serverTimestamp());
        log.put("courseId", courseId);
        log.put("stepNumber", stepNumber);
        
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(user.getUid())
            .collection("progressLog")
            .document(today)
            .set(log, SetOptions.merge());
    }
    
    private void openQuiz() {
        Intent intent = new Intent(this, QuizActivity.class);
        intent.putExtra("COURSE_ID", courseId);
        intent.putExtra("STEP_NUMBER", stepNumber);
        startActivity(intent);
    }
}
```

## 📝 QuizActivity

```java
public class QuizActivity extends AppCompatActivity {
    private String courseId;
    private int stepNumber;
    private QuizModel quiz;
    private int currentQuestionIndex = 0;
    private List<Integer> userAnswers = new ArrayList<>();
    
    private TextView questionText;
    private RadioGroup optionsGroup;
    private MaterialButton btnNext;
    private ProgressBar quizProgress;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quiz);
        
        courseId = getIntent().getStringExtra("COURSE_ID");
        stepNumber = getIntent().getIntExtra("STEP_NUMBER", 1);
        
        loadQuiz();
    }
    
    private void loadQuiz() {
        ApiClient.getQuiz(courseId, stepNumber, new QuizCallback() {
            @Override
            public void onSuccess(QuizModel quiz) {
                QuizActivity.this.quiz = quiz;
                displayQuestion(0);
            }
            
            @Override
            public void onFailure(Exception e) {
                Toast.makeText(QuizActivity.this,
                    "Failed to load quiz",
                    Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private void displayQuestion(int index) {
        if (index >= quiz.getQuestions().size()) {
            submitQuiz();
            return;
        }
        
        QuizQuestion question = quiz.getQuestions().get(index);
        questionText.setText(question.getQuestion());
        
        optionsGroup.removeAllViews();
        for (int i = 0; i < question.getOptions().size(); i++) {
            RadioButton radioButton = new RadioButton(this);
            radioButton.setText(question.getOptions().get(i));
            radioButton.setId(i);
            optionsGroup.addView(radioButton);
        }
        
        quizProgress.setProgress((index + 1) * 100 / quiz.getQuestions().size());
    }
    
    private void nextQuestion() {
        int selectedId = optionsGroup.getCheckedRadioButtonId();
        if (selectedId == -1) {
            Toast.makeText(this, "Please select an answer", Toast.LENGTH_SHORT).show();
            return;
        }
        
        userAnswers.add(selectedId);
        currentQuestionIndex++;
        displayQuestion(currentQuestionIndex);
    }
    
    private void submitQuiz() {
        // Calculate score
        int correctCount = 0;
        for (int i = 0; i < quiz.getQuestions().size(); i++) {
            if (userAnswers.get(i) == quiz.getQuestions().get(i).getCorrectAnswer()) {
                correctCount++;
            }
        }
        
        int score = (correctCount * 100) / quiz.getQuestions().size();
        boolean passed = score >= quiz.getPassingScore();
        
        // Save attempt
        saveQuizAttempt(score, passed);
        
        // Show results
        showResults(score, passed, correctCount);
    }
    
    private void saveQuizAttempt(int score, boolean passed) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        
        Map<String, Object> attempt = new HashMap<>();
        attempt.put("courseId", courseId);
        attempt.put("stepNumber", stepNumber);
        attempt.put("score", score);
        attempt.put("passed", passed);
        attempt.put("answers", userAnswers);
        attempt.put("attemptedAt", FieldValue.serverTimestamp());
        
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(user.getUid())
            .collection("quizAttempts")
            .add(attempt);
    }
    
    private void showResults(int score, boolean passed, int correctCount) {
        Intent intent = new Intent(this, QuizResultActivity.class);
        intent.putExtra("SCORE", score);
        intent.putExtra("PASSED", passed);
        intent.putExtra("CORRECT_COUNT", correctCount);
        intent.putExtra("TOTAL_QUESTIONS", quiz.getQuestions().size());
        startActivity(intent);
        finish();
    }
}
```

## 🏆 Système de Badges

```java
public class BadgeManager {
    public static void checkAndAwardBadges(String userId) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        
        // Check completion badges
        db.collection("users")
          .document(userId)
          .collection("enrolledCourses")
          .get()
          .addOnSuccessListener(snapshot -> {
              int completedCourses = 0;
              
              for (DocumentSnapshot doc : snapshot.getDocuments()) {
                  // Check if course is completed
                  // Award badges accordingly
              }
              
              if (completedCourses >= 1) {
                  awardBadge(userId, "first_course");
              }
              if (completedCourses >= 5) {
                  awardBadge(userId, "five_courses");
              }
              if (completedCourses >= 10) {
                  awardBadge(userId, "ten_courses");
              }
          });
    }
    
    private static void awardBadge(String userId, String badgeId) {
        Map<String, Object> badge = new HashMap<>();
        badge.put("badgeId", badgeId);
        badge.put("awardedAt", FieldValue.serverTimestamp());
        
        FirebaseFirestore.getInstance()
            .collection("users")
            .document(userId)
            .collection("badges")
            .document(badgeId)
            .set(badge);
    }
}
```

## 📊 12 Cours Disponibles

1. **🌐 Web Development** - HTML, CSS, JavaScript
2. **🐍 Python Programming** - Basics to Advanced
3. **📊 Data Science** - Analytics & Visualization
4. **📱 Mobile Development** - Android & iOS
5. **🤖 Machine Learning** - AI Fundamentals
6. **☁️ Cloud Computing** - AWS, Azure, GCP
7. **🔒 Cybersecurity** - Security Basics
8. **🎨 UI/UX Design** - Design Principles
9. **⛓️ Blockchain** - Crypto & Smart Contracts
10. **🔧 DevOps** - CI/CD & Automation
11. **⚛️ React Development** - Modern Frontend
12. **🗄️ SQL Databases** - Database Management

Chaque cours contient 7 étapes détaillées avec quiz intégrés.

---

**Fin de la documentation** ✅

Pour toute question, consultez le [README principal](./README.md)
