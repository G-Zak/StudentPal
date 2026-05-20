# 09 - API Événements (Eventbrite)

## 🎉 Vue d'ensemble

Intégration de l'API Eventbrite pour afficher des événements étudiants avec fallback vers données mock.

## 🔧 Configuration

```java
public class EventsRepository {
    private static final String EVENTBRITE_API_URL = 
        "https://www.eventbriteapi.com/v3/events/search/";
    private static final String API_TOKEN = "YOUR_EVENTBRITE_TOKEN";
    
    public void getEvents(String category, EventsCallback callback) {
        // Try Eventbrite API
        // Fallback to mock data if fails
    }
}
```

## 📱 EventsFragment

```java
public class EventsFragment extends Fragment {
    private TabLayout tabLayout;
    private ViewPager2 viewPager;
    
    // Two tabs: Events + Maps
    private void setupTabs() {
        tabLayout.addTab(tabLayout.newTab().setText("Events"));
        tabLayout.addTab(tabLayout.newTab().setText("Maps"));
    }
}
```

## 🎨 Event Model

```java
public class EventModel {
    private String id;
    private String name;
    private String description;
    private String imageUrl;
    private String startDate;
    private String location;
    private String category;
    private boolean isFree;
}
```

---

**Prochaine section** : [Chat IA](./10-chat-ai.md)
