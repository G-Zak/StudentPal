# 01 - Vue d'ensemble de StudentPal

## 🎓 Qu'est-ce que StudentPal ?

StudentPal est une application mobile Android tout-en-un pour les étudiants, combinant la gestion de notes, l'apprentissage assisté par IA, le suivi de progression, et la découverte d'événements étudiants.

## 🏗️ Structure de l'Application

### Navigation Principale (Bottom Navigation)

L'application utilise une navigation par onglets avec 5 sections principales :

1. **📝 Notes** - Gestion des notes (texte, scan, voix)
2. **🎉 Events** - Événements étudiants + Carte des lieux
3. **➕ Add (Courses)** - Catalogue de cours et apprentissage
4. **💬 Chat** - Assistant IA local et Gemini
5. **👤 Profile** - Profil utilisateur et statistiques

### Architecture Technique

```
StudentPal/
├── app/                          # Application Android
│   ├── src/main/java/
│   │   └── com/example/studentpal/
│   │       ├── data/             # Couche données (repositories)
│   │       ├── domain/           # Modèles et adapters
│   │       ├── presenter/        # Activities et Fragments
│   │       └── util/             # Utilitaires
│   └── src/main/res/             # Ressources (layouts, drawables)
│
└── studentpal-backend/           # Backend Node.js
    ├── src/
    │   ├── routes/               # Routes API
    │   ├── models/               # Modèles MongoDB
    │   └── middleware/           # Middlewares
    └── server.js                 # Point d'entrée
```

## 🔑 Fonctionnalités Principales

### 1. Système de Notes Multi-Format

- **Notes textuelles** : Éditeur riche avec formatage
- **Scan de documents** : OCR avec ML Kit pour extraire le texte
- **Notes vocales** : Enregistrement et transcription audio
- **Synchronisation** : Sauvegarde automatique sur Firestore

### 2. Intelligence Artificielle Hybride

- **IA Locale** : Ollama pour réponses rapides et privées
- **Gemini API** : IA cloud pour analyses complexes
- **Basculement automatique** : Fallback si IA locale indisponible

### 3. Système d'Apprentissage

- **12+ cours** avec roadmaps détaillées
- **Quiz interactifs** générés automatiquement
- **Suivi de progression** par étape
- **Badges et gamification**

### 4. Profil et Statistiques

- **Avatar personnalisé** avec crop circulaire
- **Spider chart** des compétences par domaine
- **Statistiques** : cours, étapes, quiz, streak
- **Badges de réussite**

### 5. Découverte et Événements

- **Carte interactive** Google Maps des lieux d'étude
- **Événements Eventbrite** filtrés par catégorie
- **Recherche de lieux** avec autocomplete

## 🎨 Design System

### Material Design 3

L'application utilise Material Design 3 avec :

- **Couleurs personnalisées** : `colorPrimaryNew`, `home_bg`, `home_card_bg`
- **Composants Material** : Cards, Buttons, TextFields, Chips
- **Animations fluides** : Transitions et ripple effects
- **Dark mode ready** : Thème adaptatif

### Palette de Couleurs

```xml
<color name="colorPrimaryNew">#6200EE</color>
<color name="home_bg">#F5F5F5</color>
<color name="home_card_bg">#FFFFFF</color>
<color name="home_text_primary">#212121</color>
<color name="home_text_secondary">#757575</color>
```

## 🔐 Authentification et Sécurité

### Firebase Authentication

- **Email/Password** : Authentification classique
- **GitHub OAuth** : Connexion via GitHub
- **Gestion de session** : Token persistant
- **Sécurité** : Rules Firestore pour accès contrôlé

### Stockage Sécurisé

- **SharedPreferences** : Données locales (préférences)
- **Firebase Storage** : Avatars et fichiers
- **Firestore** : Données utilisateur synchronisées
- **MongoDB** : Données backend (cours, quiz)

## 📊 Flux de Données

```
User Action
    ↓
Activity/Fragment
    ↓
Repository (data/)
    ↓
├─→ Firebase (notes, profil, progression)
├─→ Backend API (cours, quiz)
└─→ Local Storage (cache, préférences)
```

## 🚀 Démarrage Rapide

### Prérequis

1. Android Studio Arctic Fox ou supérieur
2. Node.js 16+ pour le backend
3. Compte Firebase configuré
4. MongoDB local ou Atlas
5. Clés API : Google Maps, Eventbrite, Gemini

### Configuration

1. Cloner le repository
2. Configurer `local.properties` avec les clés API
3. Lancer le backend : `cd studentpal-backend && npm start`
4. Ouvrir le projet Android dans Android Studio
5. Synchroniser Gradle et lancer l'app

## 📱 Compatibilité

- **Android minimum** : API 24 (Android 7.0)
- **Android cible** : API 34 (Android 14)
- **Résolutions** : Phone et Tablet
- **Orientations** : Portrait (principal), Landscape (supporté)

## 🔄 Cycle de Vie

### Splash Screen → Login → Setup → Main App

1. **SplashScreen** : Vérification de l'authentification
2. **Login/SignUp** : Si non connecté
3. **Setup** : Sélection université, intérêts (première fois)
4. **MainActivity** : Navigation principale avec ViewPager2

---

**Prochaine section** : [Architecture de l'application](./02-architecture.md)
