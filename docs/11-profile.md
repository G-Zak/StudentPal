# 11 - Profil Utilisateur

## 👤 Vue d'ensemble

Le profil affiche les statistiques, progression, badges et permet la personnalisation.

## 📊 Composants

### 1. Header
- Avatar (voir [07-avatar-system.md](./07-avatar-system.md))
- Nom complet
- Université et ville
- Domaine d'études

### 2. Statistiques
```java
- Cours inscrits
- Étapes complétées
- Quiz réussis
- Streak (jours consécutifs)
```

### 3. Spider Chart
Radar des compétences par domaine d'intérêt (voir [13-spider-chart.md](./13-spider-chart.md))

### 4. Cours en Progression
RecyclerView horizontal avec mini-cards

### 5. Badges
GridLayout 3 colonnes avec badges de réussite

### 6. Paramètres
- Rappels d'étude (heure personnalisable)
- Édition des intérêts
- Déconnexion

## 🔄 Chargement des Données

```java
private void loadAggregatesForUid(String uid) {
    // 1. Récupérer cours inscrits
    db.collection("users").document(uid)
      .collection("enrolledCourses").get();
    
    // 2. Récupérer progression
    db.collection("users").document(uid)
      .collection("progress").get();
    
    // 3. Récupérer quiz
    db.collection("users").document(uid)
      .collection("quizAttempts").get();
    
    // 4. Calculer streak
    computeStreak(progressLog);
    
    // 5. Afficher tout
    renderAggregates();
}
```

---

**Prochaine section** : [Alarmes](./12-alarms-reminders.md)
