# 13 - Spider Chart (Radar des Compétences)

## 📊 Vue d'ensemble

Le Spider Chart (Radar Chart) visualise la progression de l'utilisateur dans différents domaines d'intérêt.

## 📦 Dépendance

```gradle
dependencies {
    implementation 'com.github.PhilJay:MPAndroidChart:v3.1.0'
}
```

## 🏗️ Architecture

```
Profile_Fragment
       ↓
Load User Interests (max 8)
       ↓
Calculate Progress per Interest
       ↓
┌─────────────────────────────────┐
│  For each interest:             │
│  - Find matching courses        │
│  - Count total steps            │
│  - Count completed steps        │
│  - Calculate percentage         │
└─────────────────────────────────┘
       ↓
Update Radar Chart
```

## 📱 Implémentation

### Configuration du Chart

```java
private void setupRadarChartShell() {
    skillsRadarChart.getDescription().setEnabled(false);
    skillsRadarChart.setWebLineWidth(1f);
    
    int webColor = ContextCompat.getColor(requireContext(), R.color.auth_divider);
    skillsRadarChart.setWebColor(webColor);
    skillsRadarChart.setWebLineWidthInner(1f);
    skillsRadarChart.setWebColorInner(webColor);
    
    skillsRadarChart.setRotationEnabled(false);
    skillsRadarChart.getLegend().setEnabled(false);
    skillsRadarChart.setTouchEnabled(false);
    
    // Axe X (labels)
    XAxis xAxis = skillsRadarChart.getXAxis();
    xAxis.setTextSize(10f);
    xAxis.setYOffset(4f);
    xAxis.setXOffset(4f);
    xAxis.setTextColor(ContextCompat.getColor(requireContext(), R.color.home_text_secondary));
    
    // Axe Y (valeurs)
    YAxis yAxis = skillsRadarChart.getYAxis();
    yAxis.setAxisMinimum(0f);
    yAxis.setAxisMaximum(100f);
    yAxis.setLabelCount(5, false);
    yAxis.setDrawLabels(true);
    yAxis.setTextColor(ContextCompat.getColor(requireContext(), R.color.home_text_secondary));
}
```

### Calcul des Pourcentages

```java
private float[] computeRadarPercents(List<String> interests,
                                     List<String> courseIds,
                                     Map<String, Integer> completedByCourse,
                                     Map<String, DocumentSnapshot> courseMap) {
    float[] vals = new float[interests.size()];
    
    for (int ix = 0; ix < interests.size(); ix++) {
        String interest = interests.get(ix);
        long total = 0;
        long done = 0;
        
        // Parcourir tous les cours
        for (String cid : courseIds) {
            DocumentSnapshot cdoc = courseMap.get(cid);
            String category = categoryOf(cdoc);
            
            // Vérifier si le cours correspond à l'intérêt
            if (!interestMatchesCourse(interest, category)) {
                continue;
            }
            
            int t = totalStepsForCourse(cdoc);
            int d = completedByCourse.containsKey(cid) 
                ? completedByCourse.get(cid) 
                : 0;
            
            total += t;
            done += Math.min(d, t);
        }
        
        // Calculer le pourcentage
        float pct = total == 0 ? 0f : (100f * done) / total;
        vals[ix] = Math.min(100f, pct);
    }
    
    return vals;
}

private static boolean interestMatchesCourse(String interest, String category) {
    if (interest == null || category == null) return false;
    
    String i = interest.trim().toLowerCase(Locale.US);
    String c = category.trim().toLowerCase(Locale.US);
    
    if (i.isEmpty() || c.isEmpty()) return false;
    
    return i.equals(c) || i.contains(c) || c.contains(i);
}
```

### Mise à Jour du Chart

```java
private void updateRadarChart(List<String> interests, float[] values) {
    if (!isAdded()) return;
    
    if (interests.isEmpty()) {
        skillsRadarChart.clear();
        skillsRadarChart.invalidate();
        return;
    }
    
    // Créer les entrées
    List<RadarEntry> entries = new ArrayList<>();
    for (float v : values) {
        entries.add(new RadarEntry(v));
    }
    
    // Configurer le dataset
    int primaryColor = ContextCompat.getColor(requireContext(), R.color.colorPrimaryNew);
    RadarDataSet dataSet = new RadarDataSet(entries, "");
    dataSet.setColor(primaryColor);
    dataSet.setFillColor(primaryColor);
    dataSet.setDrawFilled(true);
    dataSet.setFillAlpha(90);
    dataSet.setLineWidth(2f);
    dataSet.setDrawHighlightCircleEnabled(false);
    dataSet.setDrawValues(true);
    dataSet.setValueTextSize(9f);
    dataSet.setValueTextColor(
        ContextCompat.getColor(requireContext(), R.color.home_text_primary)
    );
    
    // Créer les données
    RadarData data = new RadarData(dataSet);
    skillsRadarChart.setData(data);
    
    // Configurer les labels
    String[] labels = new String[interests.size()];
    for (int i = 0; i < interests.size(); i++) {
        String s = interests.get(i);
        if (s.length() > 12) {
            s = s.substring(0, 11) + "…";
        }
        labels[i] = s;
    }
    skillsRadarChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
    
    // Rafraîchir
    skillsRadarChart.invalidate();
}
```

## 🎨 Exemple Visuel

```
        Web Dev (85%)
              /\
             /  \
            /    \
  Python   /      \   Data Science
  (70%)   /        \  (60%)
         /          \
        /            \
       /      👤      \
      /                \
     /                  \
    /____________________\
Mobile Dev (45%)    ML (30%)
```

## 📊 Limites

- Maximum 8 axes pour lisibilité
- Valeurs de 0 à 100%
- Mise à jour en temps réel lors du chargement du profil

---

**Prochaine section** : [Design et Layout](./14-design-layout.md)
