# 12 - Système d'Alarmes et Rappels

## ⏰ Vue d'ensemble

Système de rappels quotidiens pour encourager l'étude régulière.

## 🏗️ Architecture

```
Profile_Fragment
       ↓
Switch Reminders ON/OFF
       ↓
Time Picker Dialog
       ↓
Save to SharedPreferences
       ↓
Schedule WorkManager
       ↓
Daily Notification
```

## 📱 Implémentation

### SharedPreferences

```java
private static final String PREF_REMINDER_ON = "profile_reminder_on";
private static final String PREF_REMINDER_HOUR = "profile_reminder_hour";
private static final String PREF_REMINDER_MIN = "profile_reminder_min";

private void setupReminderUi() {
    switchReminders.setOnCheckedChangeListener((buttonView, isChecked) -> {
        sharedPreferences.edit()
            .putBoolean(PREF_REMINDER_ON, isChecked)
            .apply();
        
        if (isChecked) {
            scheduleReminder();
        } else {
            cancelReminder();
        }
    });
    
    rowReminder.setOnClickListener(v -> {
        int h = sharedPreferences.getInt(PREF_REMINDER_HOUR, 9);
        int m = sharedPreferences.getInt(PREF_REMINDER_MIN, 0);
        
        TimePickerDialog dlg = new TimePickerDialog(
            requireContext(), 
            (picker, hour, minute) -> {
                sharedPreferences.edit()
                    .putInt(PREF_REMINDER_HOUR, hour)
                    .putInt(PREF_REMINDER_MIN, minute)
                    .apply();
                updateReminderTimeLabel();
                scheduleReminder();
            }, 
            h, m, false
        );
        dlg.show();
    });
}
```

### WorkManager (Optionnel)

```java
public class ReminderWorker extends Worker {
    public ReminderWorker(@NonNull Context context, 
                          @NonNull WorkerParameters params) {
        super(context, params);
    }
    
    @NonNull
    @Override
    public Result doWork() {
        sendNotification();
        return Result.success();
    }
    
    private void sendNotification() {
        NotificationCompat.Builder builder = 
            new NotificationCompat.Builder(getApplicationContext(), "study_reminders")
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("Time to study!")
                .setContentText("Don't forget your daily learning goal")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true);
        
        NotificationManagerCompat.from(getApplicationContext())
            .notify(1, builder.build());
    }
}

// Planification
private void scheduleReminder() {
    int hour = sharedPreferences.getInt(PREF_REMINDER_HOUR, 9);
    int minute = sharedPreferences.getInt(PREF_REMINDER_MIN, 0);
    
    Calendar calendar = Calendar.getInstance();
    calendar.set(Calendar.HOUR_OF_DAY, hour);
    calendar.set(Calendar.MINUTE, minute);
    calendar.set(Calendar.SECOND, 0);
    
    long delay = calendar.getTimeInMillis() - System.currentTimeMillis();
    if (delay < 0) {
        delay += 24 * 60 * 60 * 1000; // Ajouter 24h
    }
    
    PeriodicWorkRequest workRequest = 
        new PeriodicWorkRequest.Builder(
            ReminderWorker.class, 
            24, TimeUnit.HOURS
        )
        .setInitialDelay(delay, TimeUnit.MILLISECONDS)
        .build();
    
    WorkManager.getInstance(requireContext())
        .enqueueUniquePeriodicWork(
            "study_reminder",
            ExistingPeriodicWorkPolicy.REPLACE,
            workRequest
        );
}
```

---

**Prochaine section** : [Spider Chart](./13-spider-chart.md)
