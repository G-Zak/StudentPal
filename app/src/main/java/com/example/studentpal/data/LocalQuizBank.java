package com.example.studentpal.data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Local quiz bank with unique questions per step.
 *
 * Lookup priority:
 *  1. Exact key: "courseId:stepIndex" → guaranteed unique per step
 *  2. Topic keyword match on stepTitle → shared bank (legacy)
 *
 * QuizActivity stores seen-question hashes in Firestore so even Gemini
 * questions are never repeated for the same user+course.
 */
public class LocalQuizBank {

    public static class Question {
        public String type;           // "true_false" | "multiple_choice"
        public String question;
        public List<String> options;  // null for true_false
        public int correctIndex;
        public String explanation;

        /** Stable hash for deduplication across attempts. */
        public String hash() {
            return String.valueOf((question + type).hashCode());
        }
    }

    /**
     * Get questions for a specific course step.
     * @param courseId   normalised course id
     * @param stepIndex  0-based step index
     * @param stepTitle  human-readable step title (fallback keyword match)
     * @param seenHashes set of question hashes the user already answered (can be null)
     * @return 6 unique questions, or null → caller should use Gemini
     */
    public static List<Question> getFor(String courseId, int stepIndex,
                                         String stepTitle, Set<String> seenHashes) {
        // 1. Try exact step key
        String key = (courseId != null ? courseId : "") + ":" + stepIndex;
        List<Question> pool = STEP_BANK.get(key.toLowerCase(Locale.US));

        // 2. Fallback: keyword match on stepTitle
        if (pool == null && stepTitle != null) {
            pool = matchByKeyword(stepTitle);
        }
        if (pool == null) return null;

        // 3. Filter out already-seen questions
        if (seenHashes != null && !seenHashes.isEmpty()) {
            List<Question> fresh = new ArrayList<>();
            for (Question q : pool) {
                if (!seenHashes.contains(q.hash())) fresh.add(q);
            }
            if (fresh.size() >= 6) return fresh.subList(0, 6);
            // Not enough fresh → return null so Gemini generates new ones
            return null;
        }

        return pool.size() >= 6 ? pool.subList(0, 6) : (pool.size() >= 4 ? pool : null);
    }

    /** Legacy: match by stepTitle keyword only. */
    public static List<Question> getFor(String stepTitle) {
        return matchByKeyword(stepTitle);
    }

    private static List<Question> matchByKeyword(String stepTitle) {
        if (stepTitle == null) return null;
        String key = stepTitle.toLowerCase(Locale.US);
        for (Map.Entry<String, List<Question>> e : TOPIC_BANK.entrySet()) {
            if (key.contains(e.getKey())) return e.getValue();
        }
        return null;
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private static Question tf(String q, int correct, String exp) {
        Question qq = new Question();
        qq.type = "true_false"; qq.question = q;
        qq.correctIndex = correct; qq.explanation = exp;
        return qq;
    }

    private static Question mc(String q, String a, String b, String c, String d,
                                int correct, String exp) {
        Question qq = new Question();
        qq.type = "multiple_choice"; qq.question = q;
        qq.options = new ArrayList<>();
        qq.options.add(a); qq.options.add(b); qq.options.add(c); qq.options.add(d);
        qq.correctIndex = correct; qq.explanation = exp;
        return qq;
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  TOPIC BANK — keyword-matched (legacy, shared across steps)
    // ═══════════════════════════════════════════════════════════════════════

    private static final Map<String, List<Question>> TOPIC_BANK = new HashMap<>();

    // ═══════════════════════════════════════════════════════════════════════
    //  STEP BANK — keyed by "courseId:stepIndex" for unique per-step Qs
    // ═══════════════════════════════════════════════════════════════════════

    private static final Map<String, List<Question>> STEP_BANK = new HashMap<>();

    static {
        // ── Topic: Machine Learning ───────────────────────────────────
        List<Question> ml = new ArrayList<>();
        ml.add(tf("A neural network with more than two hidden layers is called 'deep'.",
                0, "Any network with multiple hidden layers qualifies as a deep neural network."));
        ml.add(tf("Supervised learning requires labelled training data.",
                0, "Supervised learning pairs each input with a known correct output label."));
        ml.add(tf("Overfitting means the model performs well on unseen data.",
                1, "Overfitting means the model memorised training data and performs poorly on new examples."));
        ml.add(mc("Which algorithm is a classic classification method?",
                "Linear regression", "K-Means", "Logistic regression", "PCA",
                2, "Logistic regression outputs probabilities and is a standard classification algorithm."));
        ml.add(mc("What does the learning rate control in gradient descent?",
                "Number of epochs", "Size of each weight update", "Number of hidden layers", "Batch size",
                1, "The learning rate scales how large each update step is during training."));
        ml.add(mc("Which technique reduces overfitting by randomly disabling neurons?",
                "Batch normalisation", "Data augmentation", "Dropout", "Weight decay",
                2, "Dropout forces the network to learn redundant representations, improving generalisation."));
        TOPIC_BANK.put("machine learning", ml);
        TOPIC_BANK.put("deep learning", ml);
        TOPIC_BANK.put("neural", ml);

        // ── Topic: Data Science ───────────────────────────────────────
        List<Question> ds = new ArrayList<>();
        ds.add(tf("The median is less affected by outliers than the mean.", 0, "The median splits sorted data in half and is robust to extreme values."));
        ds.add(tf("A correlation of -1 means there is no relationship.", 1, "Correlation of -1 is a perfect negative linear relationship."));
        ds.add(tf("Normalisation scales data to the range [0, 1].", 0, "Min-max normalisation maps all values into [0, 1]."));
        ds.add(mc("Which chart best shows distribution of a continuous variable?", "Pie chart", "Histogram", "Bar chart", "Scatter plot", 1, "Histograms group continuous data into bins to show its distribution shape."));
        ds.add(mc("What is the main purpose of a train/test split?", "Speed up training", "Reduce features", "Evaluate model on unseen data", "Balance classes", 2, "A held-out test set gives an unbiased estimate of model performance."));
        ds.add(mc("Which library is most used for tabular data manipulation in Python?", "NumPy", "Matplotlib", "Pandas", "Scikit-learn", 2, "Pandas DataFrames are the standard tool for tabular data wrangling."));
        TOPIC_BANK.put("data science", ds);
        TOPIC_BANK.put("data analysis", ds);

        // ── Topic: Web Dev ────────────────────────────────────────────
        List<Question> web = new ArrayList<>();
        web.add(tf("HTML is a programming language.", 1, "HTML is a markup language — it describes structure, not logic."));
        web.add(tf("CSS Flexbox is a one-dimensional layout model.", 0, "Flexbox arranges items along one axis (row or column) at a time."));
        web.add(tf("HTTP is stateful by default.", 1, "HTTP is stateless — each request is independent."));
        web.add(mc("The CSS box model consists of:", "Color, font, margin, padding", "Content, padding, border, margin", "Width, height, display, position", "Selector, property, value, unit", 1, "Content → padding → border → margin."));
        web.add(mc("Which HTTP method should update an existing resource?", "GET", "POST", "PUT", "DELETE", 2, "PUT replaces an existing resource."));
        web.add(mc("'Responsive design' means:", "Loads fast", "Adapts to different screen sizes", "Uses dark theme", "Loads data async", 1, "Responsive design uses fluid grids and media queries."));
        TOPIC_BANK.put("web development", web); TOPIC_BANK.put("html", web);
        TOPIC_BANK.put("css", web); TOPIC_BANK.put("javascript", web); TOPIC_BANK.put("react", web);

        // ── Topic: Python ─────────────────────────────────────────────
        List<Question> py = new ArrayList<>();
        py.add(tf("Python is an interpreted language.", 0, "Python code is executed line-by-line by the interpreter."));
        py.add(tf("Python lists are immutable.", 1, "Lists are mutable. Tuples are immutable."));
        py.add(tf("Indentation is optional in Python.", 1, "Indentation defines code blocks — it is mandatory."));
        py.add(mc("What is the output of type([])?", "<class 'tuple'>", "<class 'dict'>", "<class 'list'>", "<class 'set'>", 2, "[] creates an empty list."));
        py.add(mc("Which keyword turns a function into a generator?", "return", "yield", "async", "lambda", 1, "yield produces values lazily."));
        py.add(mc("What does 'self' represent in a class method?", "A class variable", "The parent class", "The current instance", "A static method", 2, "'self' refers to the specific object instance."));
        TOPIC_BANK.put("python", py); TOPIC_BANK.put("django", py);

        // ── Topic: Algorithms ─────────────────────────────────────────
        List<Question> algo = new ArrayList<>();
        algo.add(tf("Binary search requires the array to be sorted.", 0, "Binary search halves the search space, which only works on sorted data."));
        algo.add(tf("A stack follows FIFO order.", 1, "Stacks are LIFO. Queues are FIFO."));
        algo.add(tf("Merge sort has O(n log n) time complexity on average.", 0, "Merge sort divides and merges in O(n log n)."));
        algo.add(mc("Which sorting algorithm has worst average-case?", "Merge sort", "Quick sort", "Bubble sort", "Heap sort", 2, "Bubble sort runs in O(n²)."));
        algo.add(mc("Which data structure offers O(1) average lookup?", "Binary tree", "Linked list", "Hash map", "Stack", 2, "Hash maps use a hash function for near-constant lookups."));
        algo.add(mc("BFS stands for:", "Best-First Search", "Breadth-First Search", "Binary File Search", "Back-First Search", 1, "Breadth-First Search explores all neighbours at the current depth."));
        TOPIC_BANK.put("algorithm", algo); TOPIC_BANK.put("data structure", algo);
        TOPIC_BANK.put("sorting", algo); TOPIC_BANK.put("graph", algo);

        // ── Topic: Mathematics ────────────────────────────────────────
        List<Question> math = new ArrayList<>();
        math.add(tf("The derivative of a constant is zero.", 0, "A constant has no rate of change."));
        math.add(tf("The probability of an impossible event is 1.", 1, "Impossible = 0; certain = 1."));
        math.add(tf("Transposing a matrix swaps its rows and columns.", 0, "Transposition reflects over the main diagonal."));
        math.add(mc("What is the integral of 2x?", "x", "x² + C", "2x² + C", "2 + C", 1, "∫2x dx = x² + C."));
        math.add(mc("What is log₂(8)?", "2", "3", "4", "8", 1, "2³ = 8, so log₂(8) = 3."));
        math.add(mc("In a normal distribution, ~68% of data lies within:", "±0.5σ", "±1σ", "±2σ", "±3σ", 1, "68-95-99.7 rule."));
        TOPIC_BANK.put("mathematics", math); TOPIC_BANK.put("calculus", math);
        TOPIC_BANK.put("statistics", math); TOPIC_BANK.put("probability", math);

        // ── Topic: Business ───────────────────────────────────────────
        List<Question> biz = new ArrayList<>();
        biz.add(tf("SWOT stands for Strengths, Weaknesses, Opportunities, Threats.", 0, "A strategic analysis framework."));
        biz.add(tf("ROI stands for Return On Investment.", 0, "ROI = (Net Profit / Cost) × 100."));
        biz.add(tf("A sole trader has limited liability.", 1, "Sole traders have unlimited liability."));
        biz.add(mc("Which pricing strategy sets a high price then reduces it?", "Penetration pricing", "Cost-plus pricing", "Price skimming", "Bundle pricing", 2, "Skimming targets early adopters then broadens."));
        biz.add(mc("KPI stands for:", "Key Performance Indicator", "Key Process Integration", "Key Product Index", "Known Profit Input", 0, "KPIs track progress toward goals."));
        biz.add(mc("The Pareto (80/20) principle states:", "80% of output comes from 20% of causes", "80% of costs are fixed", "20% of customers spend more", "80% of features go unused", 0, "~80% of results from ~20% of inputs."));
        TOPIC_BANK.put("business", biz); TOPIC_BANK.put("management", biz);
        TOPIC_BANK.put("marketing", biz); TOPIC_BANK.put("economics", biz); TOPIC_BANK.put("finance", biz);

        // ── Topic: Study Skills ───────────────────────────────────────
        List<Question> study = new ArrayList<>();
        study.add(tf("Active recall is more effective than re-reading.", 0, "Testing yourself strengthens memory."));
        study.add(tf("The Pomodoro Technique uses 30-minute focus blocks.", 1, "Standard Pomodoro = 25 min focus + 5 min break."));
        study.add(tf("Spaced repetition leverages the 'spacing effect'.", 0, "Reviewing at increasing intervals improves long-term memory."));
        study.add(mc("Which note-taking method uses a two-column cue/notes format?", "Mind mapping", "Cornell method", "Outline method", "Charting", 1, "Cornell divides pages into cue and notes columns."));
        study.add(mc("The Feynman Technique means:", "Read cover to cover", "Explain in simple terms as if teaching", "Watch at 2× speed", "Highlight every paragraph", 1, "Explain simply → find gaps → revisit → simplify."));
        study.add(mc("Which bias makes people overestimate their competence?", "Dunning-Kruger effect", "Confirmation bias", "Availability heuristic", "Sunk cost fallacy", 0, "Dunning-Kruger: low-skill individuals overestimate."));
        TOPIC_BANK.put("study", study); TOPIC_BANK.put("productivity", study);
        TOPIC_BANK.put("learning", study); TOPIC_BANK.put("note", study);

        // ── Topic: Programming ────────────────────────────────────────
        List<Question> prog = new ArrayList<>();
        prog.add(tf("A compiler translates source code to machine code before execution.", 0, "Compilers translate the entire program upfront."));
        prog.add(tf("Variables always require explicit type declarations.", 1, "Dynamic languages infer types at runtime."));
        prog.add(tf("A function can return multiple values in Python.", 0, "Python returns a tuple."));
        prog.add(mc("Time complexity of array index access?", "O(n)", "O(log n)", "O(1)", "O(n²)", 2, "Direct memory address calculation."));
        prog.add(mc("What does OOP stand for?", "Ordered Object Processing", "Object-Oriented Programming", "Open Output Protocol", "Optimised Operation Procedure", 1, "OOP organises code around objects."));
        prog.add(mc("Which is NOT a pillar of OOP?", "Encapsulation", "Inheritance", "Polymorphism", "Compilation", 3, "The four pillars: Encapsulation, Inheritance, Polymorphism, Abstraction."));
        TOPIC_BANK.put("programming", prog); TOPIC_BANK.put("coding", prog);
        TOPIC_BANK.put("java", prog); TOPIC_BANK.put("kotlin", prog);

        // ── Topic: Communication ──────────────────────────────────────
        List<Question> comm = new ArrayList<>();
        comm.add(tf("Active listening means only hearing the words spoken.", 1, "Active listening includes understanding body language and asking clarifying questions."));
        comm.add(tf("Non-verbal communication accounts for over 50% of message interpretation.", 0, "Research by Mehrabian suggests non-verbal cues dominate face-to-face communication."));
        comm.add(tf("Feedback should always be given publicly.", 1, "Constructive feedback is often more effective when given privately."));
        comm.add(mc("Which is the most effective way to handle conflict?", "Avoid the person entirely", "Use 'I' statements to express feelings", "Raise your voice to be heard", "Send a long email", 1, "'I' statements reduce defensiveness and keep dialogue constructive."));
        comm.add(mc("What does 'empathy' mean in communication?", "Agreeing with everything", "Understanding another's perspective and feelings", "Speaking louder", "Repeating what someone said", 1, "Empathy is the ability to understand and share someone else's feelings."));
        comm.add(mc("Which presentation technique keeps an audience engaged?", "Reading slides word for word", "Using storytelling and examples", "Speaking in a monotone voice", "Avoiding eye contact", 1, "Stories and examples create emotional connections with the audience."));
        TOPIC_BANK.put("communication", comm); TOPIC_BANK.put("speaking", comm);
        TOPIC_BANK.put("presentation", comm); TOPIC_BANK.put("writing", comm);

        // ── Topic: Design ─────────────────────────────────────────────
        List<Question> design = new ArrayList<>();
        design.add(tf("UX stands for User Experience.", 0, "UX focuses on the overall experience a user has with a product."));
        design.add(tf("Serif fonts are harder to read on screens.", 0, "Sans-serif fonts are generally preferred for screen readability."));
        design.add(tf("White space in design is wasted space.", 1, "White space improves readability and visual hierarchy."));
        design.add(mc("Which colour model is used for digital screens?", "CMYK", "RGB", "Pantone", "HSL only", 1, "Screens use Red, Green, Blue light mixing."));
        design.add(mc("What does 'responsive design' primarily address?", "Loading speed", "Adapting to different screen sizes", "Security", "SEO", 1, "Responsive design ensures layouts work across devices."));
        design.add(mc("The rule of thirds is used in:", "Typography", "Colour theory", "Visual composition", "Coding standards", 2, "The rule of thirds divides a frame into a 3×3 grid for balanced composition."));
        TOPIC_BANK.put("design", design); TOPIC_BANK.put("ui", design); TOPIC_BANK.put("ux", design);

        // ── Topic: Networking / IT ────────────────────────────────────
        List<Question> net = new ArrayList<>();
        net.add(tf("TCP is a connectionless protocol.", 1, "TCP is connection-oriented. UDP is connectionless."));
        net.add(tf("An IP address uniquely identifies a device on a network.", 0, "IP addresses are used for routing packets to the correct device."));
        net.add(tf("HTTPS encrypts data in transit.", 0, "HTTPS uses TLS/SSL to encrypt communication between client and server."));
        net.add(mc("Which layer of the OSI model handles routing?", "Data Link", "Transport", "Network", "Application", 2, "The Network layer (Layer 3) handles IP routing."));
        net.add(mc("DNS translates:", "IP addresses to MAC addresses", "Domain names to IP addresses", "Ports to protocols", "URLs to file paths", 1, "DNS resolves human-readable domain names to numerical IP addresses."));
        net.add(mc("Which port does HTTPS use by default?", "80", "443", "8080", "22", 1, "HTTPS uses port 443; HTTP uses port 80."));
        TOPIC_BANK.put("networking", net); TOPIC_BANK.put("network", net);
        TOPIC_BANK.put("cybersecurity", net); TOPIC_BANK.put("security", net);

        // ── STEP BANK: software_engineering ──────────────────────────────
        // Step 0: Requirements Engineering
        List<Question> se0 = new ArrayList<>();
        se0.add(tf("Functional requirements describe WHAT a system must do.", 0, "Functional requirements specify system behaviour and functions."));
        se0.add(tf("Non-functional requirements include performance and security.", 0, "NFRs cover quality attributes: speed, security, reliability, etc."));
        se0.add(tf("A use case describes how an actor interacts with a system.", 0, "Use cases capture functional interactions between users and the system."));
        se0.add(mc("Which technique is used to elicit requirements from stakeholders?", "Code review", "Interviews & workshops", "Unit testing", "Deployment scripts", 1, "Interviews and workshops gather stakeholder needs directly."));
        se0.add(mc("A requirement that says 'the system shall respond within 2s' is:", "Functional", "Non-functional", "User story", "Test case", 1, "Response time is a performance (non-functional) requirement."));
        se0.add(mc("MoSCoW prioritisation stands for:", "Must, Should, Could, Won't", "Major, Small, Critical, Weak", "Most, Some, Core, Wishlist", "Main, Sub, Core, Workaround", 0, "MoSCoW = Must have, Should have, Could have, Won't have."));
        STEP_BANK.put("software_engineering:0", se0);

        // Step 1: Design Patterns
        List<Question> se1 = new ArrayList<>();
        se1.add(tf("The Singleton pattern ensures only one instance of a class exists.", 0, "Singleton restricts instantiation to a single object."));
        se1.add(tf("Observer pattern tightly couples subjects and observers.", 1, "Observer promotes loose coupling — observers register and deregister dynamically."));
        se1.add(tf("The Factory pattern creates objects without specifying their exact class.", 0, "Factory method hides object creation logic behind an interface."));
        se1.add(mc("Which pattern separates data, UI, and logic?", "Singleton", "Observer", "MVC", "Decorator", 2, "MVC = Model-View-Controller."));
        se1.add(mc("The Adapter pattern is used to:", "Add responsibilities to objects", "Make incompatible interfaces work together", "Ensure one instance", "Notify observers", 1, "Adapter wraps an incompatible interface to make it compatible."));
        se1.add(mc("Which SOLID principle says a class should have one reason to change?", "Open/Closed", "Dependency Inversion", "Single Responsibility", "Interface Segregation", 2, "SRP: one class, one responsibility."));
        STEP_BANK.put("software_engineering:1", se1);

        // Step 2: Version Control & Git
        List<Question> se2 = new ArrayList<>();
        se2.add(tf("'git commit' sends changes to a remote repository.", 1, "git commit saves changes locally. git push sends them to remote."));
        se2.add(tf("A branch in Git is a pointer to a specific commit.", 0, "Branches are lightweight pointers that move forward with new commits."));
        se2.add(tf("Merge conflicts occur when two branches change the same lines.", 0, "Git cannot automatically resolve conflicting edits to the same lines."));
        se2.add(mc("Which command creates and switches to a new branch?", "git branch new", "git checkout -b new", "git push new", "git init new", 1, "git checkout -b creates and switches to the branch in one step."));
        se2.add(mc("What does 'git rebase' do?", "Deletes commits", "Moves commits to a new base", "Merges without history", "Resets the repo", 1, "Rebase replays commits on top of another branch for a linear history."));
        se2.add(mc("A Pull Request is used to:", "Pull the latest code", "Propose merging changes into another branch", "Create a new branch", "Delete old branches", 1, "PRs facilitate code review before merging changes."));
        STEP_BANK.put("software_engineering:2", se2);

        // Step 3: Software Testing
        List<Question> se3 = new ArrayList<>();
        se3.add(tf("Unit tests test the entire application end-to-end.", 1, "Unit tests test individual functions or methods in isolation."));
        se3.add(tf("TDD means writing tests before writing production code.", 0, "Test-Driven Development: write a failing test, make it pass, then refactor."));
        se3.add(tf("Integration tests verify that multiple components work together.", 0, "Integration testing checks interactions between combined units."));
        se3.add(mc("Which testing type simulates real user interactions with the UI?", "Unit testing", "Integration testing", "End-to-end testing", "Static analysis", 2, "E2E tests drive the actual UI as a user would."));
        se3.add(mc("Code coverage measures:", "Lines of code written", "What percentage of code is executed by tests", "Number of bugs found", "Test run time", 1, "Coverage = (lines executed by tests / total lines) x 100."));
        se3.add(mc("A mock object is used to:", "Speed up the database", "Simulate dependencies in tests", "Deploy to production", "Write documentation", 1, "Mocks replace real dependencies with controlled test doubles."));
        STEP_BANK.put("software_engineering:3", se3);

        // Step 4: CI/CD Pipelines
        List<Question> se4 = new ArrayList<>();
        se4.add(tf("CI stands for Continuous Improvement.", 1, "CI = Continuous Integration — automatically building and testing code on each commit."));
        se4.add(tf("CD can stand for Continuous Delivery or Continuous Deployment.", 0, "Both 'Delivery' (manual release trigger) and 'Deployment' (auto release) use CD."));
        se4.add(tf("A pipeline runs independently of version control.", 1, "CI/CD pipelines are triggered by version control events like pushes and merges."));
        se4.add(mc("Which tool is most commonly used for CI/CD pipelines?", "Figma", "Jenkins / GitHub Actions", "Postman", "Android Studio", 1, "Jenkins and GitHub Actions are the most widely used CI/CD platforms."));
        se4.add(mc("The main benefit of CI is:", "Faster UI design", "Catching integration issues early", "Automatic deployment to production", "Reducing code size", 1, "CI ensures code integrates cleanly by running builds and tests frequently."));
        se4.add(mc("An artifact in CI/CD is:", "A bug in the code", "A built binary or package produced by the pipeline", "A design file", "A user story", 1, "Artifacts are the outputs (APKs, JARs, Docker images) of a build."));
        STEP_BANK.put("software_engineering:4", se4);

        // Steps 5-7 for software_engineering — shared topic bank is sufficient

        // ── STEP BANK: cybersecurity_it ───────────────────────────────────
        // Step 0: CIA Triad
        List<Question> cy0 = new ArrayList<>();
        cy0.add(tf("CIA stands for Confidentiality, Integrity, Availability.", 0, "The CIA triad is the foundation of information security."));
        cy0.add(tf("A DDoS attack targets Availability.", 0, "Distributed Denial of Service floods systems to make them unavailable."));
        cy0.add(tf("Integrity means only authorised users can read data.", 1, "Integrity = data accuracy and trustworthiness. Confidentiality = authorised access only."));
        cy0.add(mc("Which principle ensures data is not modified unauthorised?", "Confidentiality", "Integrity", "Availability", "Authentication", 1, "Integrity guarantees data is accurate and unaltered."));
        cy0.add(mc("A VPN primarily protects:", "Data at rest", "Physical hardware", "Data in transit", "Application code", 2, "VPNs encrypt traffic between client and server."));
        cy0.add(mc("Two-factor authentication improves:", "Availability", "Performance", "Confidentiality and integrity", "None of the above", 2, "2FA adds a second verification step, protecting both confidentiality and access integrity."));
        STEP_BANK.put("cybersecurity_it:0", cy0);

        // Step 1: Cryptography Essentials
        List<Question> cy1 = new ArrayList<>();
        cy1.add(tf("Symmetric encryption uses the same key for encryption and decryption.", 0, "Symmetric algorithms (AES, DES) use one shared key."));
        cy1.add(tf("RSA is a symmetric encryption algorithm.", 1, "RSA is asymmetric — it uses a public/private key pair."));
        cy1.add(tf("A hash function is reversible.", 1, "Hash functions are one-way — you cannot recover the original data from the hash."));
        cy1.add(mc("What does TLS protect?", "File storage", "Data in transit between client and server", "Database records", "CPU performance", 1, "TLS encrypts communication over the network."));
        cy1.add(mc("Which is the strongest hashing algorithm listed?", "MD5", "SHA-1", "SHA-256", "Base64", 2, "SHA-256 is cryptographically secure; MD5 and SHA-1 are deprecated for security use."));
        cy1.add(mc("A digital signature provides:", "Encryption only", "Authentication and non-repudiation", "Compression", "Faster transmission", 1, "Digital signatures verify identity and prevent denial of sending."));
        STEP_BANK.put("cybersecurity_it:1", cy1);

        // Step 2: Network Security
        List<Question> cy2 = new ArrayList<>();
        cy2.add(tf("A firewall can filter traffic based on IP addresses and ports.", 0, "Firewalls use rules to allow or block packets by source, destination, and port."));
        cy2.add(tf("SQL injection is a network-level attack.", 1, "SQL injection is an application-level attack targeting databases."));
        cy2.add(tf("A DMZ in networking is a demilitarised zone for public-facing servers.", 0, "The DMZ isolates external-facing services from the internal network."));
        cy2.add(mc("Which attack intercepts communication between two parties?", "Phishing", "Man-in-the-middle", "Brute force", "Ransomware", 1, "MITM attacks secretly relay and alter communication."));
        cy2.add(mc("What is the purpose of an IDS?", "Block all incoming traffic", "Detect suspicious network activity", "Encrypt data", "Manage passwords", 1, "An Intrusion Detection System monitors for signs of attack."));
        cy2.add(mc("Port 22 is typically used by:", "HTTP", "HTTPS", "SSH", "FTP", 2, "SSH (Secure Shell) uses port 22 for encrypted remote access."));
        STEP_BANK.put("cybersecurity_it:2", cy2);

        // Step 3: Authentication & Access Control
        List<Question> cy3 = new ArrayList<>();
        cy3.add(tf("OAuth is an authorisation protocol.", 0, "OAuth allows third-party apps to access resources without sharing passwords."));
        cy3.add(tf("RBAC stands for Role-Based Access Control.", 0, "RBAC grants permissions based on user roles."));
        cy3.add(tf("A strong password must be at least 6 characters.", 1, "Security guidelines recommend at least 12-16 characters with mixed types."));
        cy3.add(mc("Which authentication factor is a fingerprint?", "Knowledge", "Possession", "Inherence", "Location", 2, "Inherence = something you are (biometrics)."));
        cy3.add(mc("The principle of least privilege means:", "Grant all permissions by default", "Grant only necessary permissions", "Allow admin access freely", "Disable passwords", 1, "Users should only have the minimum access needed for their role."));
        cy3.add(mc("JWT stands for:", "Java Web Token", "JSON Web Token", "Joint Web Transfer", "JavaScript Worker Thread", 1, "JWT is a compact, self-contained token for securely transmitting claims."));
        STEP_BANK.put("cybersecurity_it:3", cy3);

        // ── STEP BANK: cloud_computing ────────────────────────────────────
        // Step 0: Cloud Concepts & Benefits
        List<Question> cl0 = new ArrayList<>();
        cl0.add(tf("Cloud computing allows on-demand resource provisioning.", 0, "Pay-as-you-go and on-demand are key cloud characteristics."));
        cl0.add(tf("A private cloud is shared with the general public.", 1, "Private cloud is dedicated to a single organisation."));
        cl0.add(tf("Scalability is a core benefit of cloud computing.", 0, "Clouds scale resources up or down dynamically based on demand."));
        cl0.add(mc("Which cloud model is shared publicly by a provider?", "Private", "Hybrid", "Public", "On-premise", 2, "Public clouds (AWS, Azure, GCP) offer resources over the internet."));
        cl0.add(mc("CapEx vs OpEx: cloud shifts IT spend to:", "CapEx (capital expenditure)", "OpEx (operational expenditure)", "Both equally", "Neither", 1, "Pay-as-you-go removes upfront hardware investment (CapEx to OpEx)."));
        cl0.add(mc("Which cloud characteristic describes paying only for what you use?", "Elasticity", "Measured service", "Broad network access", "Resource pooling", 1, "Measured service = metered billing for actual usage."));
        STEP_BANK.put("cloud_computing:0", cl0);

        // Step 1: IaaS, PaaS & SaaS
        List<Question> cl1 = new ArrayList<>();
        cl1.add(tf("In IaaS, the cloud provider manages the OS.", 1, "In IaaS, you manage OS and above; the provider manages hardware and virtualisation."));
        cl1.add(tf("SaaS delivers ready-to-use software over the internet.", 0, "SaaS = Gmail, Office 365 — no installation needed."));
        cl1.add(tf("PaaS is ideal for developers who want to focus on code, not infrastructure.", 0, "PaaS handles runtime, middleware, and OS so developers focus on apps."));
        cl1.add(mc("Which service model is AWS EC2?", "SaaS", "PaaS", "IaaS", "FaaS", 2, "EC2 provides virtual machines — Infrastructure as a Service."));
        cl1.add(mc("Google App Engine is an example of:", "IaaS", "PaaS", "SaaS", "On-premise", 1, "App Engine is a managed platform for running apps — PaaS."));
        cl1.add(mc("What does 'serverless' mean?", "No servers exist", "Developers do not manage servers", "Free hosting", "Offline computing", 1, "Serverless abstracts server management; functions run on demand."));
        STEP_BANK.put("cloud_computing:1", cl1);

        // Step 4: Containers & Docker
        List<Question> cl4 = new ArrayList<>();
        cl4.add(tf("Docker containers share the host OS kernel.", 0, "Containers are lighter than VMs because they share the kernel."));
        cl4.add(tf("A Docker image is a running instance of a container.", 1, "An image is the template; a container is the running instance."));
        cl4.add(tf("Kubernetes orchestrates containers at scale.", 0, "Kubernetes automates deployment, scaling, and management of containers."));
        cl4.add(mc("Which file defines a Docker image?", "docker-compose.yml", "Dockerfile", "Makefile", "package.json", 1, "Dockerfile contains instructions to build a Docker image."));
        cl4.add(mc("What is the purpose of docker-compose?", "Run a single container", "Define and run multi-container apps", "Build Docker images", "Deploy to Kubernetes", 1, "Compose defines multi-service environments in one YAML file."));
        cl4.add(mc("Container orchestration helps with:", "Writing code faster", "Managing many containers across hosts", "Designing APIs", "Encrypting data", 1, "Orchestration handles scheduling, scaling, and health of containers."));
        STEP_BANK.put("cloud_computing:4", cl4);

        // ── STEP BANK: android_dev ────────────────────────────────────
        // Step 0: Android Architecture & Setup
        List<Question> ad0 = new ArrayList<>();
        ad0.add(tf("Android apps run on the Java Virtual Machine (JVM).", 0, "Android uses the JVM (and ART) to run Java/Kotlin bytecode."));
        ad0.add(tf("AndroidManifest.xml lists all app components and permissions.", 0, "The manifest declares activities, services, receivers, and required permissions."));
        ad0.add(tf("Gradle is Android's build system.", 0, "Gradle compiles, packages, and deploys Android apps."));
        ad0.add(mc("Which file configures app dependencies in Android?", "AndroidManifest.xml", "strings.xml", "build.gradle", "activity_main.xml", 2, "build.gradle (or build.gradle.kts) declares dependencies and build config."));
        ad0.add(mc("What is an APK?", "Android Programming Kit", "Android Package file", "Application Protocol Key", "App Production Kit", 1, "APK (Android Package) is the file format for Android apps."));
        ad0.add(mc("The minimum SDK version controls:", "Max screen size", "Oldest Android version the app supports", "Debuggability", "Play Store rating", 1, "minSdk determines the lowest Android version compatible with the app."));
        STEP_BANK.put("android_dev:0", ad0);

        // Step 1: Activities & Intents
        List<Question> ad1 = new ArrayList<>();
        ad1.add(tf("An Activity represents one screen in an Android app.", 0, "Each Activity is a single, focused UI screen."));
        ad1.add(tf("An implicit Intent specifies the exact component to start.", 1, "Implicit intents declare an action; the system finds a suitable app. Explicit intents name the component."));
        ad1.add(tf("onCreate() is called every time an activity becomes visible.", 1, "onCreate() is called once when the activity is first created. onResume() is called each time it becomes visible."));
        ad1.add(mc("Which lifecycle method is called when an activity is no longer visible?", "onStop()", "onPause()", "onDestroy()", "onCreate()", 0, "onStop() is called when the activity is no longer visible to the user."));
        ad1.add(mc("To pass data between activities, you use:", "SharedPreferences", "Bundles / Intent extras", "Sockets", "ContentProvider only", 1, "putExtra() attaches key-value data to an Intent."));
        ad1.add(mc("An implicit Intent is used to:", "Start a specific activity", "Request a system action like share or open camera", "Create a service", "Bind to a broadcast", 1, "Implicit intents declare actions that the system resolves to the right app."));
        STEP_BANK.put("android_dev:1", ad1);

        // Step 2: XML Layouts & Views
        List<Question> ad2 = new ArrayList<>();
        ad2.add(tf("ConstraintLayout allows positioning views relative to each other.", 0, "ConstraintLayout uses constraints to define flexible, flat hierarchies."));
        ad2.add(tf("Every View in Android must have an ID.", 1, "IDs are optional but needed for referencing views in code or for constraints."));
        ad2.add(tf("wrap_content makes a view as large as its content.", 0, "wrap_content sizes the view to fit its content."));
        ad2.add(mc("Which layout stacks views vertically or horizontally?", "ConstraintLayout", "FrameLayout", "LinearLayout", "RelativeLayout", 2, "LinearLayout arranges children in a single direction."));
        ad2.add(mc("Which attribute sets text on a TextView in XML?", "android:text", "android:hint", "android:label", "android:value", 0, "android:text sets the displayed text of a TextView."));
        ad2.add(mc("dp (density-independent pixels) is used to:", "Define font sizes", "Define layout dimensions independent of screen density", "Set colours", "Handle clicks", 1, "dp scales with screen density to maintain visual consistency."));
        STEP_BANK.put("android_dev:2", ad2);

        // Step 3: RecyclerView & Adapters
        List<Question> ad3 = new ArrayList<>();
        ad3.add(tf("RecyclerView reuses (recycles) item views to save memory.", 0, "RecyclerView reuses off-screen ViewHolders, reducing memory usage."));
        ad3.add(tf("A LayoutManager is optional for RecyclerView.", 1, "RecyclerView requires a LayoutManager to function."));
        ad3.add(tf("DiffUtil improves RecyclerView performance by calculating minimal changes.", 0, "DiffUtil computes the difference between old and new lists efficiently."));
        ad3.add(mc("Which method in an Adapter binds data to a ViewHolder?", "onCreateViewHolder()", "onBindViewHolder()", "getItemCount()", "notifyDataSetChanged()", 1, "onBindViewHolder() sets the data for each item at a given position."));
        ad3.add(mc("LinearLayoutManager displays items:", "In a grid", "In a single row or column", "Staggered", "Randomly", 1, "LinearLayoutManager creates a vertical or horizontal list."));
        ad3.add(mc("To update RecyclerView with a new list efficiently, use:", "notifyDataSetChanged()", "ListAdapter + DiffUtil", "RecreateAll()", "clearAll()", 1, "ListAdapter with DiffUtil only redraws changed items."));
        STEP_BANK.put("android_dev:3", ad3);

        // ── STEP BANK: sql_databases ────────────────────────────────────
        // Step 0: Relational Database Concepts
        List<Question> sq0 = new ArrayList<>();
        sq0.add(tf("A primary key uniquely identifies each row in a table.", 0, "Primary keys enforce uniqueness and are required for relational integrity."));
        sq0.add(tf("A foreign key links two tables together.", 0, "Foreign keys reference primary keys in another table, creating relationships."));
        sq0.add(tf("NULL in SQL means zero or empty string.", 1, "NULL means the absence of a value — it is not zero or empty string."));
        sq0.add(mc("In a relational database, data is organised as:", "JSON documents", "Key-value pairs", "Tables with rows and columns", "Graph nodes", 2, "Relational DBs use tables (relations) with structured rows and columns."));
        sq0.add(mc("ACID properties ensure:", "Fast queries", "Reliable transactions", "Schema flexibility", "Faster joins", 1, "ACID = Atomicity, Consistency, Isolation, Durability."));
        sq0.add(mc("A schema in a database is:", "A query result", "A definition of database structure", "An index", "A stored procedure", 1, "A schema defines tables, columns, data types, and relationships."));
        STEP_BANK.put("sql_databases:0", sq0);

        // Step 1: SQL Basics
        List<Question> sq1 = new ArrayList<>();
        sq1.add(tf("SELECT * retrieves all columns from a table.", 0, "SELECT * returns every column of the specified table."));
        sq1.add(tf("WHERE clause filters rows after aggregation.", 1, "WHERE filters rows before grouping. HAVING filters after GROUP BY."));
        sq1.add(tf("INSERT INTO adds new rows to a table.", 0, "INSERT INTO inserts one or more new records."));
        sq1.add(mc("Which clause sorts query results?", "GROUP BY", "WHERE", "ORDER BY", "HAVING", 2, "ORDER BY sorts results ascending (ASC) or descending (DESC)."));
        sq1.add(mc("To count rows in a table:", "COUNT()", "SUM()", "MAX()", "AVG()", 0, "COUNT(*) returns the number of rows matching the query."));
        sq1.add(mc("UPDATE modifies existing rows. To remove rows permanently use:", "DROP", "TRUNCATE", "DELETE", "ALTER", 2, "DELETE removes specific rows based on a WHERE condition."));
        STEP_BANK.put("sql_databases:1", sq1);

        // Step 2: Joins & Subqueries
        List<Question> sq2 = new ArrayList<>();
        sq2.add(tf("INNER JOIN returns all rows from both tables.", 1, "INNER JOIN returns only rows with matching values in both tables."));
        sq2.add(tf("LEFT JOIN returns all rows from the left table, even unmatched ones.", 0, "LEFT JOIN preserves all left-table rows; unmatched right values are NULL."));
        sq2.add(tf("A subquery runs inside another query.", 0, "Subqueries (nested queries) can appear in SELECT, WHERE, or FROM clauses."));
        sq2.add(mc("Which join returns all rows from both tables, matched or not?", "INNER JOIN", "LEFT JOIN", "RIGHT JOIN", "FULL OUTER JOIN", 3, "FULL OUTER JOIN returns all rows, substituting NULL where no match exists."));
        sq2.add(mc("A correlated subquery:", "Runs once for the entire query", "References columns from the outer query", "Cannot use WHERE", "Is always faster", 1, "Correlated subqueries depend on each outer row's values."));
        sq2.add(mc("Aliases in SQL are created with:", "RENAME", "AS", "ALIAS", "LABEL", 1, "AS assigns a temporary name to a column or table in a query."));
        STEP_BANK.put("sql_databases:2", sq2);

        // ── STEP BANK: networking_it ────────────────────────────────────
        // Step 0: OSI Model
        List<Question> ni0 = new ArrayList<>();
        ni0.add(tf("The OSI model has 7 layers.", 0, "OSI layers: Physical, Data Link, Network, Transport, Session, Presentation, Application."));
        ni0.add(tf("The Transport layer handles routing between networks.", 1, "Routing is done at the Network layer (Layer 3). Transport (Layer 4) handles end-to-end communication."));
        ni0.add(tf("The Application layer is the closest to the end user.", 0, "Layer 7 (Application) is where user-facing protocols like HTTP and DNS operate."));
        ni0.add(mc("IP addressing operates at which OSI layer?", "Layer 2", "Layer 3", "Layer 4", "Layer 7", 1, "IP is a Layer 3 (Network layer) protocol."));
        ni0.add(mc("Which OSI layer converts data to bits for transmission?", "Application", "Transport", "Data Link", "Physical", 3, "The Physical layer deals with raw binary transmission over the medium."));
        ni0.add(mc("A switch operates at which OSI layer?", "Layer 1", "Layer 2", "Layer 3", "Layer 4", 1, "Switches operate at Layer 2 (Data Link) using MAC addresses."));
        STEP_BANK.put("networking_it:0", ni0);

        // Step 1: TCP/IP & UDP
        List<Question> ni1 = new ArrayList<>();
        ni1.add(tf("TCP guarantees delivery and order of packets.", 0, "TCP uses acknowledgements and sequencing for reliable delivery."));
        ni1.add(tf("UDP is faster than TCP because it has no handshake.", 0, "UDP skips connection setup, making it faster but unreliable."));
        ni1.add(tf("The three-way handshake uses SYN, SYN-ACK, ACK.", 0, "This establishes a TCP connection between client and server."));
        ni1.add(mc("Which protocol is better for live video streaming?", "TCP", "UDP", "HTTP", "FTP", 1, "UDP's low latency is better for real-time media; occasional packet loss is acceptable."));
        ni1.add(mc("An IP address consists of how many bits in IPv4?", "16", "32", "64", "128", 1, "IPv4 addresses are 32 bits, written as four 8-bit octets."));
        ni1.add(mc("Which port does DNS use by default?", "80", "443", "53", "25", 2, "DNS uses port 53 for both UDP and TCP queries."));
        STEP_BANK.put("networking_it:1", ni1);

        // Step 3: HTTP, HTTPS & REST
        List<Question> ni3 = new ArrayList<>();
        ni3.add(tf("HTTP is stateless.", 0, "Each HTTP request is independent with no session memory."));
        ni3.add(tf("HTTPS encrypts data using TLS.", 0, "HTTPS adds TLS encryption on top of HTTP."));
        ni3.add(tf("REST requires using XML for data exchange.", 1, "REST commonly uses JSON, but any format is permitted."));
        ni3.add(mc("Which HTTP method retrieves data without side effects?", "POST", "PUT", "GET", "DELETE", 2, "GET requests data and should not modify server state."));
        ni3.add(mc("HTTP status code 404 means:", "Server error", "Unauthorised", "Resource not found", "Redirect", 2, "404 Not Found indicates the requested resource does not exist."));
        ni3.add(mc("REST stands for:", "Reliable Enterprise Service Transfer", "Representational State Transfer", "Remote Execution Standard Tool", "Request-Event-Socket-Transfer", 1, "REST is an architectural style for distributed hypermedia systems."));
        STEP_BANK.put("networking_it:3", ni3);
    }
}
