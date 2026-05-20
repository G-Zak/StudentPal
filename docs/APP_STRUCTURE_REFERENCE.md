# StudentPal - App Structure Reference Guide

**Purpose:** Complete reference for app structure and architecture layout  
**Use Case:** Reverse engineering guide, team onboarding, code organization standard  
**Date:** April 22, 2026

---

## Table of Contents

1. [Project-Level Structure](#project-level-structure)
2. [App Module Structure](#app-module-structure)
3. [Source Code Organization](#source-code-organization)
4. [Clean Architecture Layers](#clean-architecture-layers)
5. [Package Organization](#package-organization)
6. [File Naming Conventions](#file-naming-conventions)
7. [Dependency Flow](#dependency-flow)
8. [Resource Organization](#resource-organization)
9. [Configuration Files](#configuration-files)

---

## Project-Level Structure

```
StudentPal/                                    # Root project
├── gradle/                                    # Gradle configuration
│   └── wrapper/
│       └── gradle-wrapper.properties
│
├── app/                                       # Main application module
│   ├── src/                                   # Source code (see detailed breakdown)
│   ├── build.gradle.kts                       # App-level build configuration
│   ├── proguard-rules.pro                     # Code obfuscation rules
│   └── build/                                 # Build artifacts (generated)
│
├── docs/                                      # 📁 Documentation (NEW)
│   ├── README.md                              # Doc navigation guide
│   ├── PROJECT_ANALYSIS_REPORT.md             # Strategic analysis
│   ├── AI_MOTIVATION_IMPLEMENTATION_GUIDE.md  # Technical implementation
│   ├── IMPLEMENTATION_CHECKLIST.md            # Development tracker
│   ├── PROJECT_STATUS.md                      # Quick status
│   └── APP_STRUCTURE_REFERENCE.md             # This file
│
├── gradle.properties                          # Gradle properties
├── build.gradle.kts                           # Root build configuration
├── settings.gradle.kts                        # Gradle settings
├── local.properties                           # Local SDK/NDK paths
└── PROJECT_STATUS.md                          # Project status snapshot
```

---

## App Module Structure

```
app/
├── src/
│   ├── main/                                  # Main source set
│   │   ├── AndroidManifest.xml                # App manifest
│   │   ├── java/com/example/studentpal/       # 📁 Main source code (see below)
│   │   ├── res/                               # 📁 Resources (see below)
│   │   └── assets/                            # Static assets
│   │
│   ├── test/                                  # Unit tests
│   │   └── java/com/example/studentpal/       # Unit test source
│   │
│   └── androidTest/                           # Android instrumented tests
│       └── java/com/example/studentpal/       # Android test source
│
├── build.gradle.kts                           # App-level build config
├── proguard-rules.pro                         # ProGuard obfuscation rules
└── build/                                     # Generated build artifacts
    ├── generated/                             # Generated files
    ├── intermediates/                         # Intermediate build files
    └── outputs/                               # Final build outputs
```

---

## Source Code Organization

### Main Package Structure

```
java/com/example/studentpal/
│
├── app/                                        # Application initialization
│   ├── StudentPalApplication.java              # Custom Application class
│   └── AppInitializer.java                     # App initialization logic
│
├── di/                                         # 🔧 Dependency Injection (Hilt)
│   ├── modules/
│   │   ├── RepositoryModule.kt                 # Repository bindings
│   │   ├── DatabaseModule.kt                   # Room database injection
│   │   ├── NetworkModule.kt                    # Retrofit/OkHttp injection
│   │   ├── AIModule.kt                         # AI service injection
│   │   └── ViewModelModule.kt                  # ViewModel bindings
│   └── qualifiers/
│       ├── ApiQualifier.kt                     # Custom qualifiers
│       └── CacheQualifier.kt                   # Cache qualifiers
│
├── data/                                       # 📊 Data Layer
│   ├── local/
│   │   ├── database/
│   │   │   ├── StudentPalDatabase.kt           # Room database
│   │   │   ├── dao/                            # Data Access Objects
│   │   │   │   ├── UserDAO.kt
│   │   │   │   ├── CourseDAO.kt
│   │   │   │   ├── ProgressMetricsDAO.kt
│   │   │   │   ├── LearnerProfileDAO.kt
│   │   │   │   ├── CurriculumNodeDAO.kt
│   │   │   │   ├── PersonalizedLearningPathDAO.kt
│   │   │   │   ├── AchievementDAO.kt
│   │   │   │   └── StreakDAO.kt
│   │   │   ├── entity/                        # Room entities
│   │   │   │   ├── UserEntity.kt
│   │   │   │   ├── CourseEntity.kt
│   │   │   │   ├── ProgressMetricsEntity.kt
│   │   │   │   ├── LearnerProfileEntity.kt
│   │   │   │   ├── CurriculumNodeEntity.kt
│   │   │   │   ├── PersonalizedLearningPathEntity.kt
│   │   │   │   ├── AchievementEntity.kt
│   │   │   │   └── StreakEntity.kt
│   │   │   └── converter/                     # Type converters
│   │   │       ├── DateConverter.kt
│   │   │       ├── StringListConverter.kt
│   │   │       └── JSONConverter.kt
│   │   ├── preferences/                       # SharedPreferences
│   │   │   ├── PreferencesManager.kt
│   │   │   └── SettingsPreferences.kt
│   │   └── datasource/                        # Local data sources
│   │       ├── UserLocalDataSource.kt
│   │       ├── CourseLocalDataSource.kt
│   │       ├── ProgressLocalDataSource.kt
│   │       └── LearnerProfileLocalDataSource.kt
│   │
│   ├── remote/
│   │   ├── api/
│   │   │   ├── StudentPalApiService.kt        # Retrofit service interface
│   │   │   ├── endpoints/
│   │   │   │   ├── AuthEndpoints.kt
│   │   │   │   ├── CourseEndpoints.kt
│   │   │   │   ├── ProgressEndpoints.kt
│   │   │   │   └── LearningPathEndpoints.kt
│   │   │   └── interceptor/
│   │   │       ├── AuthInterceptor.kt
│   │   │       ├── ErrorInterceptor.kt
│   │   │       └── LoggingInterceptor.kt
│   │   ├── model/                             # API request/response models
│   │   │   ├── request/
│   │   │   │   ├── LoginRequest.kt
│   │   │   │   ├── SignupRequest.kt
│   │   │   │   └── UpdateProgressRequest.kt
│   │   │   └── response/
│   │   │       ├── AuthResponse.kt
│   │   │       ├── CourseResponse.kt
│   │   │       ├── ProgressResponse.kt
│   │   │       └── ErrorResponse.kt
│   │   └── datasource/                        # Remote data sources
│   │       ├── UserRemoteDataSource.kt
│   │       ├── CourseRemoteDataSource.kt
│   │       ├── ProgressRemoteDataSource.kt
│   │       └── LearningPathRemoteDataSource.kt
│   │
│   ├── ai/                                    # 🤖 AI Service Integration
│   │   ├── AIService.kt                       # AI service interface
│   │   ├── AIServiceImpl.kt                    # Google Generative AI impl
│   │   ├── model/
│   │   │   ├── AIResponse.kt
│   │   │   ├── ChatMessage.kt
│   │   │   └── AIPromptTemplate.kt
│   │   └── prompter/
│   │       ├── OnboardingPrompt.kt
│   │       ├── RecommendationPrompt.kt
│   │       └── ProgressAnalysisPrompt.kt
│   │
│   └── repository/                            # Repositories (implement interfaces from domain)
│       ├── UserRepository.kt                  # Interface
│       ├── UserRepositoryImpl.kt               # Implementation
│       ├── CourseRepository.kt
│       ├── CourseRepositoryImpl.kt
│       ├── ProgressRepository.kt
│       ├── ProgressRepositoryImpl.kt
│       ├── LearnerProfileRepository.kt
│       ├── LearnerProfileRepositoryImpl.kt
│       ├── LearningPathRepository.kt
│       ├── LearningPathRepositoryImpl.kt
│       ├── AchievementRepository.kt
│       ├── AchievementRepositoryImpl.kt
│       └── CurriculumRepository.kt
│
├── domain/                                    # 🧠 Domain Layer (Business Logic)
│   ├── model/                                 # Domain entities (independent of data layer)
│   │   ├── User.kt
│   │   ├── Course.kt
│   │   ├── ProgressMetrics.kt
│   │   ├── LearnerProfile.kt
│   │   ├── CurriculumNode.kt
│   │   ├── PersonalizedLearningPath.kt
│   │   ├── Achievement.kt
│   │   └── Streak.kt
│   │
│   ├── repository/                            # Repository interfaces
│   │   ├── UserRepository.kt
│   │   ├── CourseRepository.kt
│   │   ├── ProgressRepository.kt
│   │   ├── LearnerProfileRepository.kt
│   │   ├── LearningPathRepository.kt
│   │   ├── AchievementRepository.kt
│   │   └── CurriculumRepository.kt
│   │
│   ├── usecase/                               # Use cases / Interactors
│   │   ├── auth/
│   │   │   ├── LoginUseCase.kt
│   │   │   ├── SignupUseCase.kt
│   │   │   ├── LogoutUseCase.kt
│   │   │   └── ValidateCredentialsUseCase.kt
│   │   ├── course/
│   │   │   ├── GetCoursesUseCase.kt
│   │   │   ├── GetCourseDetailsUseCase.kt
│   │   │   └── EnrollCourseUseCase.kt
│   │   ├── progress/
│   │   │   ├── UpdateProgressUseCase.kt
│   │   │   ├── GetProgressReportUseCase.kt
│   │   │   └── GetProgressMetricsUseCase.kt
│   │   ├── learnerprofile/
│   │   │   ├── CreateLearnerProfileUseCase.kt
│   │   │   ├── UpdateLearnerProfileUseCase.kt
│   │   │   └── GetLearnerProfileUseCase.kt
│   │   ├── learningpath/
│   │   │   ├── GenerateLearningPathUseCase.kt
│   │   │   ├── GetLearningPathUseCase.kt
│   │   │   ├── UpdateLearningPathUseCase.kt
│   │   │   └── AdaptLearningPathUseCase.kt
│   │   ├── recommendation/
│   │   │   ├── GetRecommendationsUseCase.kt
│   │   │   └── GenerateRecommendationsUseCase.kt
│   │   └── achievement/
│   │       ├── UnlockAchievementUseCase.kt
│   │       ├── GetAchievementsUseCase.kt
│   │       └── UpdateStreakUseCase.kt
│   │
│   └── analyzer/                              # Domain analyzers/calculators
│       ├── LearnerProfileAnalyzer.kt
│       ├── ProgressEvaluator.kt
│       ├── LearningPathGenerator.kt
│       ├── RecommendationEngine.kt
│       └── MotivationManager.kt
│
├── presentation/                              # 🎨 Presentation Layer (UI)
│   ├── ui/
│   │   ├── activity/
│   │   │   ├── MainActivity.kt                # Main container activity
│   │   │   ├── SplashScreenActivity.kt
│   │   │   ├── AuthActivity.kt
│   │   │   └── BaseActivity.kt                # Base activity with common logic
│   │   │
│   │   ├── fragment/
│   │   │   ├── auth/
│   │   │   │   ├── LoginFragment.kt
│   │   │   │   ├── SignupFragment.kt
│   │   │   │   ├── ForgotPasswordFragment.kt
│   │   │   │   └── BaseAuthFragment.kt
│   │   │   ├── onboarding/
│   │   │   │   └── OnboardingChatFragment.kt  # 🆕 AI onboarding
│   │   │   ├── main/
│   │   │   │   ├── HomeFragment.kt
│   │   │   │   ├── ExploreFragment.kt
│   │   │   │   ├── CalendarFragment.kt
│   │   │   │   ├── ChatFragment.kt
│   │   │   │   └── ProfileFragment.kt
│   │   │   ├── learning/
│   │   │   │   ├── CurriculumVisualizationFragment.kt  # 🆕 Curriculum tree
│   │   │   │   ├── LearningPathDetailFragment.kt
│   │   │   │   ├── TopicDetailFragment.kt
│   │   │   │   └── CourseDetailFragment.kt
│   │   │   ├── progress/
│   │   │   │   ├── ProgressDashboardFragment.kt        # 🆕 Analytics
│   │   │   │   ├── ProgressDetailFragment.kt
│   │   │   │   └── StatisticsFragment.kt
│   │   │   ├── achievement/
│   │   │   │   ├── AchievementFragment.kt              # 🆕 Gamification
│   │   │   │   ├── BadgeShowcaseFragment.kt
│   │   │   │   └── StreakFragment.kt
│   │   │   └── recommendation/
│   │   │       ├── RecommendationFragment.kt           # 🆕 AI suggestions
│   │   │       └── AdaptiveContentFragment.kt
│   │   │
│   │   ├── adapter/
│   │   │   ├── CourseAdapter.kt
│   │   │   ├── OngoingAdapter.kt
│   │   │   ├── CurriculumTreeAdapter.kt                # 🆕
│   │   │   ├── AchievementAdapter.kt                   # 🆕
│   │   │   ├── ChatMessageAdapter.kt                   # 🆕
│   │   │   ├── RecommendationAdapter.kt                # 🆕
│   │   │   ├── AdapterViewPager.kt
│   │   │   └── ViewPagerAdapter.kt
│   │   │
│   │   ├── viewholder/
│   │   │   ├── CourseViewHolder.kt
│   │   │   ├── CurriculumNodeViewHolder.kt             # 🆕
│   │   │   ├── AchievementViewHolder.kt                # 🆕
│   │   │   └── ChatMessageViewHolder.kt                # 🆕
│   │   │
│   │   └── widget/                             # Custom UI components
│   │       ├── ProgressBar.kt
│   │       ├── ChartView.kt                    # 🆕
│   │       ├── BadgeView.kt                    # 🆕
│   │       ├── StreakView.kt                   # 🆕
│   │       └── CurriculumTreeView.kt           # 🆕
│   │
│   ├── viewmodel/
│   │   ├── shared/
│   │   │   ├── SharedViewModel.kt              # Shared data between fragments
│   │   │   └── AuthViewModel.kt
│   │   ├── onboarding/
│   │   │   └── OnboardingChatViewModel.kt      # 🆕 AI chat
│   │   ├── main/
│   │   │   ├── MainActivity_ViewModel.kt
│   │   │   ├── FragmentHomeViewModel.kt
│   │   │   ├── ExploreViewModel.kt
│   │   │   ├── CalendarViewModel.kt
│   │   │   ├── ChatViewModel.kt
│   │   │   └── ProfileViewModel.kt
│   │   ├── learning/
│   │   │   ├── LearningPathViewModel.kt        # 🆕
│   │   │   ├── CurriculumViewModel.kt          # 🆕
│   │   │   └── CourseDetailViewModel.kt
│   │   ├── progress/
│   │   │   ├── ProgressAnalyticsViewModel.kt   # 🆕
│   │   │   └── ProgressDetailViewModel.kt
│   │   ├── achievement/
│   │   │   ├── AchievementViewModel.kt         # 🆕
│   │   │   └── StreakViewModel.kt              # 🆕
│   │   └── recommendation/
│   │       └── RecommendationViewModel.kt      # 🆕
│   │
│   └── state/                                  # UI state management
│       ├── UiState.kt                          # Base sealed class for UI states
│       ├── LoadingState.kt
│       ├── ErrorState.kt
│       ├── SuccessState.kt
│       └── EmptyState.kt
│
├── utils/                                      # 🔧 Utility Classes
│   ├── extension/                              # Kotlin extensions
│   │   ├── ContextExtensions.kt
│   │   ├── ViewExtensions.kt
│   │   ├── StringExtensions.kt
│   │   ├── DateExtensions.kt
│   │   └── LiveDataExtensions.kt
│   ├── helper/
│   │   ├── DateHelper.kt
│   │   ├── ValidationHelper.kt
│   │   ├── EncryptionHelper.kt
│   │   ├── NetworkHelper.kt
│   │   └── FileHelper.kt
│   ├── constant/
│   │   ├── AppConstants.kt
│   │   ├── ApiConstants.kt
│   │   ├── PreferenceKeys.kt
│   │   └── ErrorMessages.kt
│   ├── observer/
│   │   └── ConnectivityObserver.kt             # Network connectivity
│   ├── mapper/                                 # Data mappers
│   │   ├── UserMapper.kt
│   │   ├── CourseMapper.kt
│   │   ├── ProgressMapper.kt
│   │   ├── LearnerProfileMapper.kt
│   │   └── LearningPathMapper.kt
│   └── result/
│       ├── Result.kt                           # Result sealed class
│       ├── Success.kt
│       ├── Failure.kt
│       └── Loading.kt
│
└── common/                                     # 📦 Common / Shared
    ├── model/
    │   ├── ChatMessage.kt                      # 🆕
    │   ├── ProgressReport.kt
    │   ├── Recommendation.kt                   # 🆕
    │   └── AnalyticsEvent.kt
    ├── exception/
    │   ├── AppException.kt
    │   ├── NetworkException.kt
    │   ├── DatabaseException.kt
    │   ├── AuthException.kt
    │   └── AIException.kt
    └── sealed/
        ├── Event.kt
        ├── ViewEvent.kt
        └── AnalyticsEvent.kt
```

---

## Clean Architecture Layers

### Layer Separation Diagram

```
┌─────────────────────────────────────────────────┐
│     PRESENTATION LAYER (UI)         View        │
│  ├── Activities & Fragments                     │
│  ├── ViewModels                                 │
│  ├── Adapters & ViewHolders                     │
│  ├── Custom Widgets                             │
│  └── UI State Management                        │
│  Package: presentation/                         │
└─────────────┬───────────────────────────────────┘
              │ (depends on)
              ↓
┌─────────────────────────────────────────────────┐
│     DOMAIN LAYER (Business Logic)    model      │
│  ├── Domain Models (Entities)                   │
│  ├── Repository Interfaces                      │
│  ├── Use Cases / Interactors                    │
│  └── Domain Analyzers/Calculators               │
│  Packages: domain/                              │
└─────────────┬───────────────────────────────────┘
              │ (depends on)
              ↓
┌─────────────────────────────────────────────────┐
│     DATA LAYER (Implementation)       model     │
│  ├── Repository Implementations                 │
│  ├── Local DataSources (Room)                   │
│  ├── Remote DataSources (API)                   │
│  ├── AI Service Implementation                  │
│  └── Database Configuration                     │
│  Packages: data/                                │
└─────────────┬───────────────────────────────────┘
              │ (depends on)
              ↓
┌─────────────────────────────────────────────────┐
│     EXTERNAL SERVICES                           │
│  ├── SQLite/Room Database                       │
│  ├── REST API Server                            │
│  ├── Google Generative AI API                   │
│  ├── Firebase Services                          │
│  └── Device APIs (Calendar, Notifications)      │
└─────────────────────────────────────────────────┘
```

### Dependency Rules
- ✅ Presentation → Domain ← Data (outer layers depend on inner)
- ✅ Domain is independent (no external dependencies)
- ✅ Data implements Domain interfaces
- ❌ No backwards dependencies
- ❌ Domain never imports from Data
- ❌ Presentation never imports directly from Data

---

## Package Organization

### By Feature Structure (Alternative)

```
java/com/example/studentpal/
├── feature/
│   ├── auth/
│   │   ├── data/
│   │   ├── domain/
│   │   ├── presentation/
│   │   └── di/
│   ├── course/
│   │   ├── data/
│   │   ├── domain/
│   │   ├── presentation/
│   │   └── di/
│   ├── progress/
│   │   ├── data/
│   │   ├── domain/
│   │   ├── presentation/
│   │   └── di/
│   ├── learningpath/
│   │   ├── data/
│   │   ├── domain/
│   │   ├── presentation/
│   │   └── di/
│   ├── achievement/
│   │   ├── data/
│   │   ├── domain/
│   │   ├── presentation/
│   │   └── di/
│   └── onboarding/
│       ├── data/
│       ├── domain/
│       ├── presentation/
│       └── di/
└── common/
    ├── di/
    ├── utils/
    └── constants/
```

**Current Structure Used:** Layer-based (Layer → Category)  
**Alternative Option:** Feature-based (Feature → Layer) for modular development

---

## File Naming Conventions

### Activities
```
[Feature]Activity.kt
Examples:
- MainActivity.kt
- SplashScreenActivity.kt
- AuthActivity.kt
- LoginActivity.kt
```

### Fragments
```
[Name]Fragment.kt
Examples:
- HomeFragment.kt
- OnboardingChatFragment.kt
- CurriculumVisualizationFragment.kt
- ProgressDashboardFragment.kt
```

### ViewModels
```
[Name]ViewModel.kt
Examples:
- FragmentHomeViewModel.kt
- OnboardingChatViewModel.kt
- LearningPathViewModel.kt
- ProgressAnalyticsViewModel.kt
```

### Adapters
```
[Name]Adapter.kt
Examples:
- CourseAdapter.kt
- OngoingAdapter.kt
- CurriculumTreeAdapter.kt
```

### DAO (Data Access Objects)
```
[Entity]DAO.kt
Examples:
- UserDAO.kt
- CourseDAO.kt
- ProgressMetricsDAO.kt
- LearnerProfileDAO.kt
```

### Entities (Room)
```
[Name]Entity.kt
Examples:
- UserEntity.kt
- CourseEntity.kt
- ProgressMetricsEntity.kt
```

### Use Cases
```
[Action][Entity]UseCase.kt
Examples:
- LoginUseCase.kt
- GetCoursesUseCase.kt
- UpdateProgressUseCase.kt
- GenerateLearningPathUseCase.kt
```

### Repositories (Interface & Implementation)
```
[Entity]Repository.kt          (interface)
[Entity]RepositoryImpl.kt       (implementation)
Examples:
- UserRepository.kt / UserRepositoryImpl.kt
- CourseRepository.kt / CourseRepositoryImpl.kt
```

### Services
```
[Name]Service.kt or [Name]ServiceImpl.kt
Examples:
- AIService.kt / AIServiceImpl.kt
- AnalyticsService.kt
```

### API
```
StudentPalApiService.kt (main interface)
Or by endpoint:
- [Feature]Endpoints.kt
Examples:
- AuthEndpoints.kt
- CourseEndpoints.kt
```

---

## Dependency Flow

### Typical Data Flow Example: Fetch Courses

```
User Action in Fragment
        ↓
Fragment calls ViewModel method
        ↓
ViewModel calls UseCase
        ↓
UseCase calls Repository (interface from domain)
        ↓
RepositoryImpl chooses data source (local or remote)
        ↓
Local DataSource (Room) or Remote DataSource (API)
        ↓
Data returned through Single/LiveData
        ↓
ViewModel transforms data and exposes as LiveData
        ↓
Fragment observes LiveData and updates UI
```

### Hilt Dependency Injection Flow

```
@Provides in Hilt Module
        ↓
Creates instance (Database, API Service, etc.)
        ↓
@Inject in RepositoryImpl
        ↓
@Inject in UseCase
        ↓
@Inject in ViewModel
        ↓
ViewModel injected into Fragment
```

---

## Resource Organization

### Layout Files
```
res/layout/
├── activity_main.xml
├── activity_splash_screen.xml
├── activity_auth.xml
├── fragment_home.xml
├── fragment_onboarding_chat.xml               # 🆕
├── fragment_curriculum_visualization.xml      # 🆕
├── fragment_progress_dashboard.xml            # 🆕
├── fragment_achievement.xml                   # 🆕
├── fragment_recommendation.xml                # 🆕
├── item_course.xml
├── item_curriculum_node.xml                   # 🆕
├── item_achievement.xml                       # 🆕
├── item_chat_message.xml                      # 🆕
└── item_recommendation.xml                    # 🆕
```

### Drawable Resources
```
res/drawable/
├── ic_home.xml
├── ic_explore.xml
├── ic_calendar.xml
├── ic_chat.xml
├── ic_profile.xml
├── ic_achievement_badge.xml                   # 🆕
├── ic_streak_fire.xml                         # 🆕
├── bg_course_card.xml
├── bg_progress_bar.xml
└── [50+ icons]
```

### Color Resources
```
res/values/colors.xml
├── primary_color
├── secondary_color
├── accent_color
├── background_color
├── text_primary
├── text_secondary
├── error_color
├── success_color
├── warning_color
└── info_color
```

### String Resources
```
res/values/strings.xml
├── app_name
├── home_title
├── explore_title
├── progress_title
├── achievement_title                          # 🆕
├── [Common UI strings]
└── [Feature-specific strings]

res/values-{language}/strings.xml              # Localization
├── strings.xml (French)
├── strings.xml (Spanish)
└── etc.
```

### Dimension Resources
```
res/values/dimens.xml
├── spacing_small (8dp)
├── spacing_medium (16dp)
├── spacing_large (24dp)
├── icon_size_small (24dp)
├── icon_size_medium (32dp)
├── corner_radius (8dp)
└── [Other dimensions]
```

### Style & Theme Resources
```
res/values/themes.xml
├── Theme.StudentPal
├── Theme.StudentPal.NoActionBar
├── TextAppearance.StudentPal.*
└── Widget.StudentPal.*
```

---

## Configuration Files

### Android Manifest
```xml
AndroidManifest.xml
├── Activities declaration
├── Fragment declaration (if needed)
├── Services declaration (background tasks)
├── Permissions
│   ├── INTERNET
│   ├── READ_EXTERNAL_STORAGE
│   ├── WRITE_EXTERNAL_STORAGE
│   └── ACCESS_NETWORK_STATE
├── Intent filters
└── Application class
```

### Build Configuration
```kotlin
build.gradle.kts (Root)
├── Gradle plugins
├── Dependency versions (in libs.versions.toml)
└── Common configurations

gradle/libs.versions.toml
├── [libraries]
│   ├── androidx-*
│   ├── androidx-room-*
│   ├── hilt-*
│   ├── retrofit-*
│   ├── okhttp-*
│   ├── firebase-*
│   └── google-generativeai-*
└── [versions]
    ├── kotlin-version
    ├── android-gradle-plugin-version
    └── etc.

app/build.gradle.kts
├── Android configuration
├── Build types (debug, release)
├── Build variants (flavors)
├── Dependencies
├── Plugins (Hilt, Room, KSP)
└── Signing configuration
```

### Gradle Properties
```properties
gradle.properties
├── org.gradle.jvmargs
├── android.useAndroidX
├── android.enableJetifier
└── [Other gradle settings]

local.properties
├── sdk.dir (Android SDK path)
└── ndk.dir (NDK path if needed)
```

---

## Database Schema

### Room Database File Structure
```
data/local/database/
├── StudentPalDatabase.kt        # Main database class
├── dao/                         # Data Access Objects
│   ├── UserDAO.kt
│   ├── CourseDAO.kt
│   ├── ProgressMetricsDAO.kt
│   ├── LearnerProfileDAO.kt
│   ├── CurriculumNodeDAO.kt
│   ├── PersonalizedLearningPathDAO.kt
│   ├── AchievementDAO.kt
│   └── StreakDAO.kt
├── entity/                      # Room entities
│   ├── UserEntity.kt
│   ├── CourseEntity.kt
│   ├── ProgressMetricsEntity.kt
│   ├── LearnerProfileEntity.kt
│   ├── CurriculumNodeEntity.kt
│   ├── PersonalizedLearningPathEntity.kt
│   ├── AchievementEntity.kt
│   └── StreakEntity.kt
└── converter/                   # Type converters
    ├── DateConverter.kt
    ├── StringListConverter.kt
    └── JSONConverter.kt
```

### API Response Models
```
data/remote/model/
├── request/
│   ├── LoginRequest.kt
│   ├── SignupRequest.kt
│   └── UpdateProgressRequest.kt
└── response/
    ├── AuthResponse.kt
    ├── CourseResponse.kt
    ├── ProgressResponse.kt
    └── ErrorResponse.kt
```

---

## Testing Structure

```
app/
├── src/
│   ├── test/                           # Unit tests
│   │   └── java/com/example/studentpal/
│   │       ├── viewmodel/
│   │       │   ├── MainViewModelTest.kt
│   │       │   ├── LearningPathViewModelTest.kt
│   │       │   └── ProgressAnalyticsViewModelTest.kt
│   │       ├── repository/
│   │       │   ├── UserRepositoryTest.kt
│   │       │   └── CourseRepositoryTest.kt
│   │       ├── domain/
│   │       │   ├── usecase/
│   │       │   │   └── GetCoursesUseCaseTest.kt
│   │       │   └── analyzer/
│   │       │       └── LearningPathGeneratorTest.kt
│   │       └── utils/
│   │           └── ValidationHelperTest.kt
│   │
│   └── androidTest/                    # Instrumented tests
│       └── java/com/example/studentpal/
│           ├── ui/
│           │   ├── LoginFragmentTest.kt
│           │   ├── HomeFragmentTest.kt
│           │   └── ProgressDashboardFragmentTest.kt
│           ├── database/
│           │   ├── UserDAOTest.kt
│           │   └── CourseDAOTest.kt
│           └── integration/
│               └── EndToEndTest.kt
```

---

## Module Dependencies

### Core Dependencies Graph

```
presentation/
    ├→ domain/
    ├→ utils/
    ├→ common/
    └→ di/

domain/
    ├→ common/
    └→ [No external dependencies]

data/
    ├→ domain/
    ├→ utils/
    ├→ common/
    └→ di/

di/
    ├→ data/
    ├→ domain/
    └→ presentation/
```

---

## Configuration & Environment Files

### API Configuration
```kotlin
BuildConfig values set in build.gradle.kts:
├── API_BASE_URL
├── GOOGLE_AI_API_KEY
├── FIREBASE_PROJECT_ID
└── BUILD_VARIANT (debug/release)
```

### Local Configuration
```
local.properties (Git ignored)
├── sdk.dir=/path/to/android/sdk
└── ndk.dir=/path/to/ndk

gradle.properties (Git tracked)
├── Build tool versions
└── Gradle configuration
```

---

## File Size & Organization Guidelines

### Package Size Guidelines
- **Single Package:** < 20 files
- **Layer:** 100-300 files total
- **Entire App:** 1500-3000 files at completion

### File Organization
- **Activity/Fragment:** 300-500 lines max
- **ViewModel:** 200-400 lines max
- **Repository:** 200-300 lines max
- **UseCase:** 50-100 lines max
- **Helper/Util:** 100-200 lines max

---

## Quick Reference Checklist

### When Adding a New Feature:

1. **Domain Layer**
   - [ ] Create domain Model class
   - [ ] Create Repository interface
   - [ ] Create UseCase class(es)

2. **Data Layer**
   - [ ] Create Entity (if using DB)
   - [ ] Create DAO (if using DB)
   - [ ] Create RepositoryImpl
   - [ ] Create DataSource(s)
   - [ ] Create API models (if needed)

3. **Presentation Layer**
   - [ ] Create ViewModel
   - [ ] Create Fragment/Activity
   - [ ] Create Adapter (if needed)
   - [ ] Create layout file(s)
   - [ ] Create drawable resources

4. **DI Setup**
   - [ ] Add repository bindings in HiltModule
   - [ ] Add ViewModel to ViewModelModule

5. **Testing**
   - [ ] Write ViewModel unit tests
   - [ ] Write Repository tests
   - [ ] Write Fragment UI tests

---

## Summary Table

| Layer | Package | Contains | Example |
|-------|---------|----------|---------|
| **Data** | `data/` | DAOs, Entities, API clients, Repositories | `UserDAO.kt`, `UserRepositoryImpl.kt` |
| **Domain** | `domain/` | Models, Interfaces, UseCases, Analyzers | `User.kt`, `GetCoursesUseCase.kt` |
| **Presentation** | `presentation/` | Activities, Fragments, ViewModels, Adapters | `HomeFragment.kt`, `MainActivity_ViewModel.kt` |
| **DI** | `di/` | Hilt modules, injection setup | `RepositoryModule.kt` |
| **Utils** | `utils/` | Helpers, Extensions, Constants | `DateHelper.kt`, `ViewExtensions.kt` |
| **Common** | `common/` | Shared models, exceptions, sealed classes | `Result.kt`, `AppException.kt` |

---

*Document Version: 1.0*  
*Last Updated: April 22, 2026*  
*Status: Complete Reference*

For reverse engineering or onboarding: Follow this structure as your blueprint for understanding the codebase organization.
