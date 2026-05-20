# 14 - Design et Material Design 3

## 🎨 Système de Design

StudentPal utilise **Material Design 3** (Material You) avec une palette personnalisée.

## 🎨 Palette de Couleurs

### colors.xml

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <!-- Primary Colors -->
    <color name="colorPrimaryNew">#6200EE</color>
    <color name="colorPrimaryVariant">#3700B3</color>
    <color name="colorSecondary">#03DAC6</color>
    <color name="colorSecondaryVariant">#018786</color>
    
    <!-- Home Theme -->
    <color name="home_bg">#F5F5F5</color>
    <color name="home_card_bg">#FFFFFF</color>
    <color name="home_text_primary">#212121</color>
    <color name="home_text_secondary">#757575</color>
    
    <!-- Auth Theme -->
    <color name="auth_bg">#FFFFFF</color>
    <color name="auth_divider">#E0E0E0</color>
    
    <!-- Status -->
    <color name="success">#4CAF50</color>
    <color name="error">#F44336</color>
    <color name="warning">#FF9800</color>
    <color name="info">#2196F3</color>
    
    <!-- Common -->
    <color name="white">#FFFFFF</color>
    <color name="black">#000000</color>
    <color name="transparent">#00000000</color>
</resources>
```

## 📐 Dimensions et Spacing

### dimens.xml

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <!-- Spacing -->
    <dimen name="spacing_xs">4dp</dimen>
    <dimen name="spacing_sm">8dp</dimen>
    <dimen name="spacing_md">16dp</dimen>
    <dimen name="spacing_lg">24dp</dimen>
    <dimen name="spacing_xl">32dp</dimen>
    
    <!-- Text Sizes -->
    <dimen name="text_xs">12sp</dimen>
    <dimen name="text_sm">14sp</dimen>
    <dimen name="text_md">16sp</dimen>
    <dimen name="text_lg">18sp</dimen>
    <dimen name="text_xl">24sp</dimen>
    <dimen name="text_xxl">32sp</dimen>
    
    <!-- Component Sizes -->
    <dimen name="button_height">56dp</dimen>
    <dimen name="card_corner_radius">16dp</dimen>
    <dimen name="card_elevation">4dp</dimen>
    <dimen name="fab_size">56dp</dimen>
    
    <!-- Avatar -->
    <dimen name="avatar_size">120dp</dimen>
    <dimen name="avatar_mini">40dp</dimen>
</resources>
```

## 🎭 Thèmes

### themes.xml

```xml
<resources>
    <style name="Theme.StudentPal" parent="Theme.Material3.Light.NoActionBar">
        <item name="colorPrimary">@color/colorPrimaryNew</item>
        <item name="colorPrimaryVariant">@color/colorPrimaryVariant</item>
        <item name="colorSecondary">@color/colorSecondary</item>
        <item name="colorSecondaryVariant">@color/colorSecondaryVariant</item>
        
        <item name="android:statusBarColor">@color/colorPrimaryNew</item>
        <item name="android:navigationBarColor">@color/white</item>
        <item name="android:windowLightStatusBar">false</item>
        <item name="android:windowLightNavigationBar">true</item>
        
        <item name="materialButtonStyle">@style/Widget.StudentPal.Button</item>
        <item name="materialCardViewStyle">@style/Widget.StudentPal.Card</item>
        <item name="textInputStyle">@style/Widget.StudentPal.TextInputLayout</item>
    </style>
</resources>
```

## 🔘 Composants Material

### Buttons

```xml
<style name="Widget.StudentPal.Button" parent="Widget.Material3.Button">
    <item name="android:minHeight">@dimen/button_height</item>
    <item name="cornerRadius">28dp</item>
    <item name="android:textSize">@dimen/text_md</item>
    <item name="android:textAllCaps">false</item>
    <item name="android:fontFamily">@font/poppins_medium</item>
</style>

<!-- Usage -->
<com.google.android.material.button.MaterialButton
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:text="Save Note"
    app:icon="@drawable/ic_save" />
```

### Cards

```xml
<style name="Widget.StudentPal.Card" parent="Widget.Material3.CardView.Elevated">
    <item name="cardCornerRadius">@dimen/card_corner_radius</item>
    <item name="cardElevation">@dimen/card_elevation</item>
    <item name="cardBackgroundColor">@color/home_card_bg</item>
</style>

<!-- Usage -->
<com.google.android.material.card.MaterialCardView
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:layout_margin="@dimen/spacing_md">
    
    <!-- Content -->
    
</com.google.android.material.card.MaterialCardView>
```

### Text Fields

```xml
<style name="Widget.StudentPal.TextInputLayout" parent="Widget.Material3.TextInputLayout.OutlinedBox">
    <item name="boxCornerRadiusTopStart">12dp</item>
    <item name="boxCornerRadiusTopEnd">12dp</item>
    <item name="boxCornerRadiusBottomStart">12dp</item>
    <item name="boxCornerRadiusBottomEnd">12dp</item>
    <item name="boxStrokeColor">@color/colorPrimaryNew</item>
</style>

<!-- Usage -->
<com.google.android.material.textfield.TextInputLayout
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:hint="Title"
    app:startIconDrawable="@drawable/ic_title">
    
    <com.google.android.material.textfield.TextInputEditText
        android:layout_width="match_parent"
        android:layout_height="wrap_content" />
        
</com.google.android.material.textfield.TextInputLayout>
```

### Chips

```xml
<!-- Filter Chip -->
<com.google.android.material.chip.Chip
    style="@style/Widget.Material3.Chip.Filter"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:text="📚 All"
    app:chipIcon="@drawable/ic_filter" />

<!-- Action Chip -->
<com.google.android.material.chip.Chip
    style="@style/Widget.Material3.Chip.Assist"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:text="Add Tag"
    app:chipIcon="@drawable/ic_add" />
```

## 📱 Layouts Patterns

### CoordinatorLayout + AppBarLayout

```xml
<androidx.coordinatorlayout.widget.CoordinatorLayout
    android:layout_width="match_parent"
    android:layout_height="match_parent">
    
    <com.google.android.material.appbar.AppBarLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content">
        
        <com.google.android.material.appbar.MaterialToolbar
            android:id="@+id/toolbar"
            android:layout_width="match_parent"
            android:layout_height="?attr/actionBarSize"
            app:title="Notes"
            app:navigationIcon="@drawable/ic_back" />
            
    </com.google.android.material.appbar.AppBarLayout>
    
    <androidx.core.widget.NestedScrollView
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        app:layout_behavior="@string/appbar_scrolling_view_behavior">
        
        <!-- Content -->
        
    </androidx.core.widget.NestedScrollView>
    
    <com.google.android.material.floatingactionbutton.FloatingActionButton
        android:id="@+id/fab"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_gravity="bottom|end"
        android:layout_margin="@dimen/spacing_md"
        app:srcCompat="@drawable/ic_add" />
        
</androidx.coordinatorlayout.widget.CoordinatorLayout>
```

### ConstraintLayout

```xml
<androidx.constraintlayout.widget.ConstraintLayout
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:padding="@dimen/spacing_md">
    
    <com.google.android.material.imageview.ShapeableImageView
        android:id="@+id/avatar"
        android:layout_width="@dimen/avatar_size"
        android:layout_height="@dimen/avatar_size"
        app:shapeAppearanceOverlay="@style/CircleImageView"
        app:layout_constraintTop_toTopOf="parent"
        app:layout_constraintStart_toStartOf="parent" />
    
    <TextView
        android:id="@+id/name"
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:layout_marginStart="@dimen/spacing_md"
        android:textSize="@dimen/text_lg"
        android:textColor="@color/home_text_primary"
        app:layout_constraintTop_toTopOf="@id/avatar"
        app:layout_constraintStart_toEndOf="@id/avatar"
        app:layout_constraintEnd_toEndOf="parent" />
        
</androidx.constraintlayout.widget.ConstraintLayout>
```

## 🖼️ Shapes

### shapes.xml

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <!-- Circle -->
    <style name="CircleImageView">
        <item name="cornerFamily">rounded</item>
        <item name="cornerSize">50%</item>
    </style>
    
    <!-- Rounded Rectangle -->
    <style name="RoundedCard">
        <item name="cornerFamily">rounded</item>
        <item name="cornerSize">16dp</item>
    </style>
    
    <!-- Top Rounded -->
    <style name="TopRoundedSheet">
        <item name="cornerFamily">rounded</item>
        <item name="cornerSizeTopLeft">24dp</item>
        <item name="cornerSizeTopRight">24dp</item>
        <item name="cornerSizeBottomLeft">0dp</item>
        <item name="cornerSizeBottomRight">0dp</item>
    </style>
</resources>
```

## 🎭 Animations

### Fade In

```xml
<!-- res/anim/fade_in.xml -->
<alpha xmlns:android="http://schemas.android.com/apk/res/android"
    android:duration="300"
    android:fromAlpha="0.0"
    android:toAlpha="1.0" />
```

### Slide Up

```xml
<!-- res/anim/slide_up.xml -->
<translate xmlns:android="http://schemas.android.com/apk/res/android"
    android:duration="300"
    android:fromYDelta="100%"
    android:toYDelta="0%" />
```

### Usage

```java
view.startAnimation(AnimationUtils.loadAnimation(context, R.anim.fade_in));
```

## 📐 Concepts Android

### 1. **dp vs sp vs px**
- **dp** (density-independent pixels) : Tailles de vues
- **sp** (scale-independent pixels) : Tailles de texte
- **px** (pixels) : À éviter

### 2. **ViewGroups**
- **LinearLayout** : Disposition linéaire (vertical/horizontal)
- **RelativeLayout** : Positionnement relatif
- **ConstraintLayout** : Positionnement avec contraintes (recommandé)
- **FrameLayout** : Superposition de vues
- **CoordinatorLayout** : Comportements coordonnés

### 3. **Material Components**
- Suivent les guidelines Material Design
- Animations et transitions intégrées
- Thèmes personnalisables
- Accessibilité native

### 4. **Responsive Design**
- Utiliser `wrap_content`, `match_parent`, `0dp` (match_constraint)
- Créer des layouts alternatifs : `layout-land`, `layout-sw600dp`
- Utiliser `ConstraintLayout` pour adaptabilité

---

**Prochaine section** : [Firebase](./15-firebase.md)
