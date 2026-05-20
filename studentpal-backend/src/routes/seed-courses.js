const COMPREHENSIVE_COURSES = [
  {
    courseId: 'web-development-fundamentals',
    title: 'Web Development Fundamentals',
    description: 'Master HTML, CSS, and JavaScript to build modern websites',
    emoji: '🌐',
    category: 'Web Development',
    difficultyLevel: 'BEGINNER',
    totalWeeks: 8,
    fieldTag: 'Web Development',
    roadmap: [
      { stepIndex: 0, title: 'HTML Basics', description: 'Learn HTML structure, tags, and semantic markup', difficulty: 'BEGINNER', estimatedMinutes: 45 },
      { stepIndex: 1, title: 'CSS Fundamentals', description: 'Style your pages with CSS selectors, properties, and layouts', difficulty: 'BEGINNER', estimatedMinutes: 60 },
      { stepIndex: 2, title: 'Responsive Design', description: 'Create mobile-friendly layouts with flexbox and grid', difficulty: 'INTERMEDIATE', estimatedMinutes: 75 },
      { stepIndex: 3, title: 'JavaScript Basics', description: 'Variables, functions, and control flow in JavaScript', difficulty: 'BEGINNER', estimatedMinutes: 90 },
      { stepIndex: 4, title: 'DOM Manipulation', description: 'Interact with HTML elements using JavaScript', difficulty: 'INTERMEDIATE', estimatedMinutes: 60 },
      { stepIndex: 5, title: 'Events & Forms', description: 'Handle user interactions and form validation', difficulty: 'INTERMEDIATE', estimatedMinutes: 50 },
      { stepIndex: 6, title: 'Fetch API & AJAX', description: 'Make HTTP requests and work with APIs', difficulty: 'ADVANCED', estimatedMinutes: 70 }
    ]
  },
  {
    courseId: 'python-programming',
    title: 'Python Programming',
    description: 'Learn Python from basics to advanced concepts',
    emoji: '🐍',
    category: 'Programming',
    difficultyLevel: 'BEGINNER',
    totalWeeks: 10,
    fieldTag: 'Programming',
    roadmap: [
      { stepIndex: 0, title: 'Python Syntax', description: 'Variables, data types, and basic operations', difficulty: 'BEGINNER', estimatedMinutes: 40 },
      { stepIndex: 1, title: 'Control Flow', description: 'If statements, loops, and logical operators', difficulty: 'BEGINNER', estimatedMinutes: 50 },
      { stepIndex: 2, title: 'Functions', description: 'Define and use functions, parameters, and return values', difficulty: 'BEGINNER', estimatedMinutes: 55 },
      { stepIndex: 3, title: 'Data Structures', description: 'Lists, tuples, dictionaries, and sets', difficulty: 'INTERMEDIATE', estimatedMinutes: 70 },
      { stepIndex: 4, title: 'File Handling', description: 'Read and write files, work with CSV and JSON', difficulty: 'INTERMEDIATE', estimatedMinutes: 45 },
      { stepIndex: 5, title: 'OOP Concepts', description: 'Classes, objects, inheritance, and polymorphism', difficulty: 'ADVANCED', estimatedMinutes: 90 },
      { stepIndex: 6, title: 'Error Handling', description: 'Try-except blocks and debugging techniques', difficulty: 'INTERMEDIATE', estimatedMinutes: 40 }
    ]
  },
  {
    courseId: 'data-science-intro',
    title: 'Introduction to Data Science',
    description: 'Explore data analysis, visualization, and machine learning basics',
    emoji: '📊',
    category: 'Data Science',
    difficultyLevel: 'INTERMEDIATE',
    totalWeeks: 12,
    fieldTag: 'Data Science',
    roadmap: [
      { stepIndex: 0, title: 'NumPy Basics', description: 'Arrays, operations, and numerical computing', difficulty: 'INTERMEDIATE', estimatedMinutes: 60 },
      { stepIndex: 1, title: 'Pandas DataFrames', description: 'Data manipulation and analysis with Pandas', difficulty: 'INTERMEDIATE', estimatedMinutes: 75 },
      { stepIndex: 2, title: 'Data Visualization', description: 'Create charts with Matplotlib and Seaborn', difficulty: 'INTERMEDIATE', estimatedMinutes: 65 },
      { stepIndex: 3, title: 'Statistical Analysis', description: 'Descriptive statistics and hypothesis testing', difficulty: 'ADVANCED', estimatedMinutes: 80 },
      { stepIndex: 4, title: 'Data Cleaning', description: 'Handle missing data and outliers', difficulty: 'INTERMEDIATE', estimatedMinutes: 55 },
      { stepIndex: 5, title: 'ML Fundamentals', description: 'Introduction to supervised and unsupervised learning', difficulty: 'ADVANCED', estimatedMinutes: 90 },
      { stepIndex: 6, title: 'Model Evaluation', description: 'Metrics, cross-validation, and model selection', difficulty: 'ADVANCED', estimatedMinutes: 70 }
    ]
  },
  {
    courseId: 'mobile-app-development',
    title: 'Mobile App Development',
    description: 'Build native Android apps with Kotlin',
    emoji: '📱',
    category: 'Mobile Development',
    difficultyLevel: 'INTERMEDIATE',
    totalWeeks: 10,
    fieldTag: 'Mobile Development',
    roadmap: [
      { stepIndex: 0, title: 'Kotlin Basics', description: 'Syntax, variables, and functions in Kotlin', difficulty: 'BEGINNER', estimatedMinutes: 50 },
      { stepIndex: 1, title: 'Android Studio Setup', description: 'IDE configuration and project structure', difficulty: 'BEGINNER', estimatedMinutes: 30 },
      { stepIndex: 2, title: 'UI Components', description: 'Views, layouts, and Material Design', difficulty: 'INTERMEDIATE', estimatedMinutes: 70 },
      { stepIndex: 3, title: 'Activities & Intents', description: 'Navigation and data passing between screens', difficulty: 'INTERMEDIATE', estimatedMinutes: 60 },
      { stepIndex: 4, title: 'RecyclerView', description: 'Display lists and grids efficiently', difficulty: 'INTERMEDIATE', estimatedMinutes: 65 },
      { stepIndex: 5, title: 'Data Persistence', description: 'SharedPreferences, Room database, and files', difficulty: 'ADVANCED', estimatedMinutes: 80 },
      { stepIndex: 6, title: 'Networking', description: 'REST APIs with Retrofit and Coroutines', difficulty: 'ADVANCED', estimatedMinutes: 75 }
    ]
  },
  {
    courseId: 'machine-learning',
    title: 'Machine Learning Essentials',
    description: 'Master ML algorithms and build predictive models',
    emoji: '🤖',
    category: 'Artificial Intelligence',
    difficultyLevel: 'ADVANCED',
    totalWeeks: 12,
    fieldTag: 'Artificial Intelligence',
    roadmap: [
      { stepIndex: 0, title: 'Linear Regression', description: 'Simple and multiple linear regression models', difficulty: 'INTERMEDIATE', estimatedMinutes: 70 },
      { stepIndex: 1, title: 'Logistic Regression', description: 'Binary and multiclass classification', difficulty: 'INTERMEDIATE', estimatedMinutes: 65 },
      { stepIndex: 2, title: 'Decision Trees', description: 'Tree-based models and feature importance', difficulty: 'ADVANCED', estimatedMinutes: 75 },
      { stepIndex: 3, title: 'Random Forests', description: 'Ensemble methods and bagging', difficulty: 'ADVANCED', estimatedMinutes: 80 },
      { stepIndex: 4, title: 'SVM & KNN', description: 'Support Vector Machines and K-Nearest Neighbors', difficulty: 'ADVANCED', estimatedMinutes: 85 },
      { stepIndex: 5, title: 'Neural Networks', description: 'Deep learning basics with TensorFlow', difficulty: 'EXPERT', estimatedMinutes: 100 },
      { stepIndex: 6, title: 'Model Deployment', description: 'Deploy ML models to production', difficulty: 'EXPERT', estimatedMinutes: 90 }
    ]
  },
  {
    courseId: 'cloud-computing-aws',
    title: 'Cloud Computing with AWS',
    description: 'Learn AWS services and cloud architecture',
    emoji: '☁️',
    category: 'Cloud Computing',
    difficultyLevel: 'INTERMEDIATE',
    totalWeeks: 10,
    fieldTag: 'Cloud Computing',
    roadmap: [
      { stepIndex: 0, title: 'AWS Fundamentals', description: 'IAM, regions, and availability zones', difficulty: 'BEGINNER', estimatedMinutes: 45 },
      { stepIndex: 1, title: 'EC2 Instances', description: 'Launch and manage virtual servers', difficulty: 'INTERMEDIATE', estimatedMinutes: 60 },
      { stepIndex: 2, title: 'S3 Storage', description: 'Object storage and bucket policies', difficulty: 'INTERMEDIATE', estimatedMinutes: 50 },
      { stepIndex: 3, title: 'RDS Databases', description: 'Managed relational databases', difficulty: 'INTERMEDIATE', estimatedMinutes: 65 },
      { stepIndex: 4, title: 'Lambda Functions', description: 'Serverless computing and event-driven architecture', difficulty: 'ADVANCED', estimatedMinutes: 70 },
      { stepIndex: 5, title: 'VPC Networking', description: 'Virtual private clouds and security groups', difficulty: 'ADVANCED', estimatedMinutes: 75 },
      { stepIndex: 6, title: 'CloudFormation', description: 'Infrastructure as code and automation', difficulty: 'ADVANCED', estimatedMinutes: 80 }
    ]
  },
  {
    courseId: 'cybersecurity-basics',
    title: 'Cybersecurity Fundamentals',
    description: 'Protect systems and data from cyber threats',
    emoji: '🔒',
    category: 'Security',
    difficultyLevel: 'INTERMEDIATE',
    totalWeeks: 8,
    fieldTag: 'Security',
    roadmap: [
      { stepIndex: 0, title: 'Security Principles', description: 'CIA triad and security frameworks', difficulty: 'BEGINNER', estimatedMinutes: 40 },
      { stepIndex: 1, title: 'Network Security', description: 'Firewalls, VPNs, and intrusion detection', difficulty: 'INTERMEDIATE', estimatedMinutes: 70 },
      { stepIndex: 2, title: 'Cryptography', description: 'Encryption, hashing, and digital signatures', difficulty: 'INTERMEDIATE', estimatedMinutes: 65 },
      { stepIndex: 3, title: 'Web Security', description: 'OWASP Top 10 and secure coding practices', difficulty: 'INTERMEDIATE', estimatedMinutes: 75 },
      { stepIndex: 4, title: 'Authentication', description: 'OAuth, JWT, and multi-factor authentication', difficulty: 'ADVANCED', estimatedMinutes: 60 },
      { stepIndex: 5, title: 'Penetration Testing', description: 'Ethical hacking and vulnerability assessment', difficulty: 'ADVANCED', estimatedMinutes: 90 },
      { stepIndex: 6, title: 'Incident Response', description: 'Handle security breaches and forensics', difficulty: 'ADVANCED', estimatedMinutes: 70 }
    ]
  },
  {
    courseId: 'ui-ux-design',
    title: 'UI/UX Design Principles',
    description: 'Create beautiful and user-friendly interfaces',
    emoji: '🎨',
    category: 'Design',
    difficultyLevel: 'BEGINNER',
    totalWeeks: 6,
    fieldTag: 'Design',
    roadmap: [
      { stepIndex: 0, title: 'Design Thinking', description: 'User-centered design process and empathy', difficulty: 'BEGINNER', estimatedMinutes: 45 },
      { stepIndex: 1, title: 'Color Theory', description: 'Color psychology and palette selection', difficulty: 'BEGINNER', estimatedMinutes: 40 },
      { stepIndex: 2, title: 'Typography', description: 'Font selection and text hierarchy', difficulty: 'BEGINNER', estimatedMinutes: 35 },
      { stepIndex: 3, title: 'Wireframing', description: 'Create low-fidelity mockups and prototypes', difficulty: 'INTERMEDIATE', estimatedMinutes: 60 },
      { stepIndex: 4, title: 'Figma Basics', description: 'Design tools and component libraries', difficulty: 'INTERMEDIATE', estimatedMinutes: 70 },
      { stepIndex: 5, title: 'Usability Testing', description: 'Test designs with real users', difficulty: 'INTERMEDIATE', estimatedMinutes: 55 },
      { stepIndex: 6, title: 'Accessibility', description: 'Design for all users including disabilities', difficulty: 'INTERMEDIATE', estimatedMinutes: 50 }
    ]
  },
  {
    courseId: 'blockchain-development',
    title: 'Blockchain Development',
    description: 'Build decentralized applications with Ethereum',
    emoji: '⛓️',
    category: 'Blockchain',
    difficultyLevel: 'ADVANCED',
    totalWeeks: 10,
    fieldTag: 'Blockchain',
    roadmap: [
      { stepIndex: 0, title: 'Blockchain Basics', description: 'Distributed ledgers and consensus mechanisms', difficulty: 'INTERMEDIATE', estimatedMinutes: 60 },
      { stepIndex: 1, title: 'Ethereum Overview', description: 'Smart contracts and EVM architecture', difficulty: 'INTERMEDIATE', estimatedMinutes: 55 },
      { stepIndex: 2, title: 'Solidity Programming', description: 'Write smart contracts in Solidity', difficulty: 'ADVANCED', estimatedMinutes: 80 },
      { stepIndex: 3, title: 'Web3.js', description: 'Interact with blockchain from JavaScript', difficulty: 'ADVANCED', estimatedMinutes: 70 },
      { stepIndex: 4, title: 'DApp Development', description: 'Build decentralized applications', difficulty: 'ADVANCED', estimatedMinutes: 90 },
      { stepIndex: 5, title: 'Smart Contract Security', description: 'Common vulnerabilities and best practices', difficulty: 'EXPERT', estimatedMinutes: 85 },
      { stepIndex: 6, title: 'NFTs & Tokens', description: 'Create ERC-20 and ERC-721 tokens', difficulty: 'ADVANCED', estimatedMinutes: 75 }
    ]
  },
  {
    courseId: 'devops-engineering',
    title: 'DevOps Engineering',
    description: 'Automate deployment and infrastructure management',
    emoji: '⚙️',
    category: 'DevOps',
    difficultyLevel: 'ADVANCED',
    totalWeeks: 10,
    fieldTag: 'DevOps',
    roadmap: [
      { stepIndex: 0, title: 'Linux Fundamentals', description: 'Command line, shell scripting, and system admin', difficulty: 'INTERMEDIATE', estimatedMinutes: 65 },
      { stepIndex: 1, title: 'Git & Version Control', description: 'Branching, merging, and collaboration workflows', difficulty: 'INTERMEDIATE', estimatedMinutes: 50 },
      { stepIndex: 2, title: 'Docker Containers', description: 'Containerization and Docker Compose', difficulty: 'ADVANCED', estimatedMinutes: 75 },
      { stepIndex: 3, title: 'Kubernetes', description: 'Container orchestration and deployments', difficulty: 'ADVANCED', estimatedMinutes: 90 },
      { stepIndex: 4, title: 'CI/CD Pipelines', description: 'Jenkins, GitHub Actions, and automation', difficulty: 'ADVANCED', estimatedMinutes: 80 },
      { stepIndex: 5, title: 'Infrastructure as Code', description: 'Terraform and Ansible for provisioning', difficulty: 'EXPERT', estimatedMinutes: 85 },
      { stepIndex: 6, title: 'Monitoring & Logging', description: 'Prometheus, Grafana, and ELK stack', difficulty: 'ADVANCED', estimatedMinutes: 70 }
    ]
  },
  {
    courseId: 'react-development',
    title: 'React Development',
    description: 'Build modern web apps with React and hooks',
    emoji: '⚛️',
    category: 'Web Development',
    difficultyLevel: 'INTERMEDIATE',
    totalWeeks: 8,
    fieldTag: 'Web Development',
    roadmap: [
      { stepIndex: 0, title: 'React Basics', description: 'Components, JSX, and props', difficulty: 'BEGINNER', estimatedMinutes: 55 },
      { stepIndex: 1, title: 'State Management', description: 'useState and component lifecycle', difficulty: 'INTERMEDIATE', estimatedMinutes: 60 },
      { stepIndex: 2, title: 'React Hooks', description: 'useEffect, useContext, and custom hooks', difficulty: 'INTERMEDIATE', estimatedMinutes: 70 },
      { stepIndex: 3, title: 'React Router', description: 'Client-side routing and navigation', difficulty: 'INTERMEDIATE', estimatedMinutes: 50 },
      { stepIndex: 4, title: 'Forms & Validation', description: 'Controlled components and form libraries', difficulty: 'INTERMEDIATE', estimatedMinutes: 55 },
      { stepIndex: 5, title: 'API Integration', description: 'Fetch data and handle async operations', difficulty: 'ADVANCED', estimatedMinutes: 65 },
      { stepIndex: 6, title: 'Redux Toolkit', description: 'Global state management with Redux', difficulty: 'ADVANCED', estimatedMinutes: 80 }
    ]
  },
  {
    courseId: 'sql-databases',
    title: 'SQL & Database Design',
    description: 'Master relational databases and SQL queries',
    emoji: '🗄️',
    category: 'Databases',
    difficultyLevel: 'BEGINNER',
    totalWeeks: 6,
    fieldTag: 'Databases',
    roadmap: [
      { stepIndex: 0, title: 'SQL Basics', description: 'SELECT, WHERE, and basic queries', difficulty: 'BEGINNER', estimatedMinutes: 40 },
      { stepIndex: 1, title: 'Joins & Relations', description: 'INNER, LEFT, RIGHT joins and foreign keys', difficulty: 'INTERMEDIATE', estimatedMinutes: 60 },
      { stepIndex: 2, title: 'Aggregations', description: 'GROUP BY, HAVING, and aggregate functions', difficulty: 'INTERMEDIATE', estimatedMinutes: 50 },
      { stepIndex: 3, title: 'Subqueries', description: 'Nested queries and CTEs', difficulty: 'INTERMEDIATE', estimatedMinutes: 55 },
      { stepIndex: 4, title: 'Database Design', description: 'Normalization and ER diagrams', difficulty: 'INTERMEDIATE', estimatedMinutes: 65 },
      { stepIndex: 5, title: 'Indexes & Performance', description: 'Query optimization and indexing strategies', difficulty: 'ADVANCED', estimatedMinutes: 70 },
      { stepIndex: 6, title: 'Transactions', description: 'ACID properties and concurrency control', difficulty: 'ADVANCED', estimatedMinutes: 60 }
    ]
  }
];

module.exports = { COMPREHENSIVE_COURSES };
