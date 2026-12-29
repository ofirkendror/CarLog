package com.example.carlog.alarms;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.*;

import java.util.Calendar;

public class CarLogAlarmManager {

    private static final String TAG = "CarLogAlarmManager";

    private final Context appContext;
    private final DatabaseReference alarmsRef;
    private final DatabaseReference reminderTimeRef;

    public CarLogAlarmManager(@NonNull Context context) {
        this.appContext = context.getApplicationContext();

        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) throw new IllegalStateException("Must be logged in");

        DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("users").child(uid);
        alarmsRef = userRef.child("alarms");
        reminderTimeRef = userRef.child("reminderTime");
    }


    /**
     * ✅ יוצר/מעדכן (Upsert) התראה "יום לפני" לפי alarmId יציב.
     * אם התאריך כבר לא עתידי → מוחק את ההתראה (כדי שלא תישאר תזכורת ישנה).
     *
     * דוגמאות ל-alarmId יציב:
     * - טיפול:   "service_<carId>_<treatmentId>"
     * - ביטוח:   "insurance_<carId>"
     * - טסט:     "test_<carId>"
     */
    public void upsertDayBeforeAlarm(@NonNull String alarmId,
                                     @NonNull String title,
                                     long eventDateMillis,
                                     @NonNull String type,
                                     String carId) {

        getUserReminderTimeMinutes(minutes -> {
            long triggerMillis = computeDayBeforeTrigger(eventDateMillis, minutes);

            if (triggerMillis <= System.currentTimeMillis()) {
                // אם היה קיים בעבר, ננקה אותו כדי לא להשאיר זבל
                deleteAlarm(alarmId);
                Log.w(TAG, "Trigger in the past, deleted alarm if existed: " + alarmId);
                return;
            }

            CarLogAlarm alarm = new CarLogAlarm(
                    alarmId,
                    title,
                    eventDateMillis,
                    carId,
                    type,
                    triggerMillis,
                    System.currentTimeMillis()
            );

            alarmsRef.child(alarmId).setValue(alarm)
                    .addOnSuccessListener(unused -> {
                        scheduleLocal(alarm);
                        Log.d(TAG, "Alarm upserted: " + alarm.title + " (" + alarmId + ")");
                    })
                    .addOnFailureListener(e -> Log.e(TAG, "Failed to upsert alarm", e));
        });
    }

    /**
     * ✅ מחיקה מלאה של התראה לפי alarmId יציב:
     * מבטל Alarm מקומי + מוחק מה-Firebase.
     */
    public void deleteAlarm(@NonNull String alarmId) {
        cancelLocalById(alarmId);

        alarmsRef.child(alarmId).removeValue()
                .addOnSuccessListener(unused -> Log.d(TAG, "Alarm deleted: " + alarmId))
                .addOnFailureListener(e -> Log.e(TAG, "Failed to delete alarm", e));
    }


    // ---------- Local scheduling ----------

    private void scheduleLocal(@NonNull CarLogAlarm alarm) {
        if (alarm.triggerMillis <= System.currentTimeMillis()) return;

        AlarmManager am = appContext.getSystemService(AlarmManager.class);
        if (am == null) return;

        int requestCode = alarm.id.hashCode();

        Intent intent = new Intent(appContext, CarLogAlarmReceiver.class);
        intent.putExtra(CarLogAlarmReceiver.EXTRA_TITLE, alarm.title);
        intent.putExtra(CarLogAlarmReceiver.EXTRA_NOTIFICATION_ID, requestCode);

        // ✅ כדי שהלחיצה תדע לאן ללכת
        intent.putExtra(CarLogAlarmReceiver.EXTRA_TYPE, alarm.type);
        intent.putExtra(CarLogAlarmReceiver.EXTRA_CAR_ID, alarm.carId);
        intent.putExtra(CarLogAlarmReceiver.EXTRA_ALARM_ID, alarm.id);

        PendingIntent pi = PendingIntent.getBroadcast(
                appContext,
                requestCode,
                intent,
                pendingIntentFlags()
        );

        am.cancel(pi);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, alarm.triggerMillis, pi);
        } else {
            am.setExact(AlarmManager.RTC_WAKEUP, alarm.triggerMillis, pi);
        }
    }

    private void cancelLocalById(@NonNull String alarmId) {
        AlarmManager am = appContext.getSystemService(AlarmManager.class);
        if (am == null) return;

        int requestCode = alarmId.hashCode();

        // לא חייבים extras כדי לבטל, רק אותו receiver + אותו requestCode
        Intent intent = new Intent(appContext, CarLogAlarmReceiver.class);

        PendingIntent pi = PendingIntent.getBroadcast(
                appContext,
                requestCode,
                intent,
                pendingIntentFlags()
        );

        am.cancel(pi);
    }

    private int pendingIntentFlags() {
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags |= PendingIntent.FLAG_IMMUTABLE;
        return flags;
    }

    // ---------- Time helpers ----------

    private void getUserReminderTimeMinutes(@NonNull MinutesConsumer consumer) {
        reminderTimeRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override public void onDataChange(@NonNull DataSnapshot snapshot) {
                String pref = snapshot.getValue(String.class); // "morning"/"noon"/"evening"
                consumer.accept(mapPreferenceToMinutes(pref));
            }

            @Override public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Failed to read reminderTime, using default", error.toException());
                consumer.accept(mapPreferenceToMinutes(null));
            }
        });
    }

    private int mapPreferenceToMinutes(String pref) {
        if (pref == null) return 20 * 60; // default evening 20:00
        switch (pref) {
            case "morning": return 9 * 60;
            case "noon":    return 13 * 60;
            case "evening": return 20 * 60;
            default:        return 20 * 60;
        }
    }

    private long computeDayBeforeTrigger(long eventDateMillis, int preferredMinutes) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(eventDateMillis);

        int hour = preferredMinutes / 60;
        int minute = preferredMinutes % 60;

        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, minute);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);

        c.add(Calendar.DAY_OF_MONTH, -1);
        return c.getTimeInMillis();
    }

    private interface MinutesConsumer {
        void accept(int minutes);
    }
}
