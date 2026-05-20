package com.example.studentpal.data;

import com.example.studentpal.domain.CourseModel;
import com.example.studentpal.domain.model.LearningStep;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MockCourses {

    public static List<CourseModel> getAll() {
        List<CourseModel> courses = new ArrayList<>();

        // Programming
        courses.add(build("python_basics", "🐍", "Python Fundamentals",
                "Learn Python from scratch with hands-on projects and exercises.",
                "Programming", "BEGINNER", 4,
                Arrays.asList("Variables & Data Types", "Control Flow", "Functions", "Lists & Dicts",
                        "File I/O", "OOP Basics", "Modules & Packages", "Final Project")));

        courses.add(build("web_dev_101", "🌐", "Web Development Basics",
                "Build your first websites using HTML, CSS, and JavaScript.",
                "Programming", "BEGINNER", 6,
                Arrays.asList("HTML Structure", "CSS Styling", "Flexbox & Grid", "JavaScript Basics",
                        "DOM Manipulation", "Forms & Events", "Fetch API", "Responsive Design", "Final Project")));

        courses.add(build("data_structures", "🧩", "Data Structures & Algorithms",
                "Master essential computer science concepts with practical problem solving.",
                "Programming", "INTERMEDIATE", 8,
                Arrays.asList("Arrays & Strings", "Linked Lists", "Stacks & Queues", "Hash Maps",
                        "Trees", "Graphs", "Sorting Algorithms", "Dynamic Programming", "Big-O Analysis")));

        // Design
        courses.add(build("ui_ux_design", "🎨", "UI/UX Design Essentials",
                "Learn user-centered design principles, wireframing, and prototyping.",
                "Design", "BEGINNER", 5,
                Arrays.asList("Design Thinking", "User Research", "Wireframing", "Color Theory",
                        "Typography", "Prototyping with Figma", "Usability Testing", "Portfolio Project")));

        courses.add(build("graphic_design", "✏️", "Graphic Design Fundamentals",
                "Create stunning visuals using composition, color, and typography.",
                "Design", "BEGINNER", 4,
                Arrays.asList("Design Principles", "Color Wheel", "Typography Basics", "Layout & Composition",
                        "Logo Design", "Brand Identity", "Print vs Digital", "Capstone Project")));

        // Sciences
        courses.add(build("intro_physics", "⚛️", "Introduction to Physics",
                "Understand fundamental physics: mechanics, waves, and thermodynamics.",
                "Sciences", "BEGINNER", 6,
                Arrays.asList("Kinematics", "Newton's Laws", "Energy & Work", "Momentum",
                        "Waves & Sound", "Thermodynamics", "Electricity Basics", "Magnetism")));

        courses.add(build("organic_chemistry", "🧪", "Organic Chemistry",
                "Explore organic molecules, reactions, and synthesis pathways.",
                "Sciences", "INTERMEDIATE", 7,
                Arrays.asList("Functional Groups", "Nomenclature", "Stereochemistry", "Substitution Reactions",
                        "Elimination Reactions", "Addition Reactions", "Aromatic Compounds", "Spectroscopy")));

        // Math
        courses.add(build("calculus_101", "📐", "Calculus I",
                "Master limits, derivatives, and integrals with worked examples.",
                "Math", "INTERMEDIATE", 6,
                Arrays.asList("Limits & Continuity", "Derivatives", "Chain Rule", "Implicit Differentiation",
                        "Related Rates", "Definite Integrals", "Fundamental Theorem", "Applications")));

        courses.add(build("linear_algebra", "📊", "Linear Algebra",
                "Vectors, matrices, transformations and their applications in computing.",
                "Math", "INTERMEDIATE", 5,
                Arrays.asList("Vectors", "Matrix Operations", "Systems of Equations", "Determinants",
                        "Eigenvalues", "Linear Transformations", "Applications in ML")));

        // Languages
        courses.add(build("english_writing", "✍️", "Academic English Writing",
                "Improve your academic writing, argumentation, and essay structure.",
                "Languages", "BEGINNER", 4,
                Arrays.asList("Essay Structure", "Thesis Statements", "Paragraph Development",
                        "Citations & References", "Vocabulary Building", "Editing & Proofreading", "Final Essay")));

        courses.add(build("french_beginners", "🇫🇷", "French for Beginners",
                "Start speaking French with confidence through practical conversation practice.",
                "Languages", "BEGINNER", 6,
                Arrays.asList("Alphabet & Pronunciation", "Greetings", "Numbers & Time", "Family & People",
                        "Food & Restaurants", "Travel Phrases", "Present Tense Verbs", "Final Conversation")));

        // Business
        courses.add(build("entrepreneurship_101", "💡", "Entrepreneurship 101",
                "From idea to launch: the fundamentals of building a startup.",
                "Business", "BEGINNER", 5,
                Arrays.asList("Idea Validation", "Market Research", "Business Model Canvas",
                        "MVP Development", "Pitching", "Finance Basics", "Growth Strategies", "Launch Plan")));

        // ── IT / Computer Science ──────────────────────────────────────────────

        courses.add(build("software_engineering", "⚙️", "Software Engineering",
                "Master the principles of building reliable, maintainable software systems.",
                "IT", "INTERMEDIATE", 8,
                Arrays.asList("Requirements Engineering", "Design Patterns", "Version Control & Git",
                        "Software Testing", "CI/CD Pipelines", "Code Review Best Practices",
                        "Technical Documentation", "Agile & Scrum")));

        courses.add(build("cybersecurity_it", "🔐", "Cybersecurity Fundamentals",
                "Understand how to protect systems, networks, and data from digital attacks.",
                "IT", "BEGINNER", 7,
                Arrays.asList("CIA Triad & Security Basics", "Cryptography Essentials",
                        "Network Security", "Authentication & Access Control",
                        "OWASP Top 10 Vulnerabilities", "Incident Response", "Ethical Hacking Intro")));

        courses.add(build("cloud_computing", "☁️", "Cloud Computing Essentials",
                "Learn cloud concepts, major providers, and deployment models.",
                "IT", "BEGINNER", 7,
                Arrays.asList("Cloud Concepts & Benefits", "IaaS, PaaS & SaaS Models",
                        "AWS Core Services", "Azure Fundamentals", "Containers & Docker",
                        "Serverless Architecture", "DevOps & Cloud Pipelines")));

        courses.add(build("android_dev", "📱", "Android Development",
                "Build real Android apps with Java, XML layouts, and Jetpack components.",
                "IT", "INTERMEDIATE", 8,
                Arrays.asList("Android Architecture & Setup", "Activities & Intents",
                        "XML Layouts & Views", "RecyclerView & Adapters",
                        "Networking with Retrofit", "Room Database", "Jetpack Components", "Publishing to Play Store")));

        courses.add(build("sql_databases", "🗄️", "Databases & SQL",
                "Design relational databases and write powerful SQL queries.",
                "IT", "BEGINNER", 6,
                Arrays.asList("Relational Database Concepts", "SQL Basics: SELECT, INSERT, UPDATE",
                        "Joins & Subqueries", "Indexes & Performance", "Transactions & ACID",
                        "NoSQL vs Relational")));

        courses.add(build("networking_it", "🌐", "Computer Networking",
                "Understand how the internet and local networks work from packets to protocols.",
                "IT", "BEGINNER", 6,
                Arrays.asList("OSI Model & Layers", "TCP/IP & UDP",
                        "DNS, DHCP & IP Addressing", "HTTP, HTTPS & REST",
                        "Routing & Switching", "Network Security & Firewalls")));

        return courses;
    }

    private static CourseModel build(String id, String emoji, String title, String description,
                                     String category, String difficulty, int weeks,
                                     List<String> stepTitles) {
        CourseModel c = new CourseModel();
        c.setId(id);
        c.setEmoji(emoji);
        c.setTitle(title);
        c.setDescription(description);
        c.setCategory(category);
        c.setFieldTag(category);
        c.setDifficultyLevel(difficulty);
        c.setTotalWeeks(weeks);

        List<LearningStep> steps = new ArrayList<>();
        for (int i = 0; i < stepTitles.size(); i++) {
            steps.add(new LearningStep(i, stepTitles.get(i), "", difficulty, 20));
        }
        c.setLearningSteps(steps);
        c.setTotalSteps(steps.size());
        return c;
    }
}
