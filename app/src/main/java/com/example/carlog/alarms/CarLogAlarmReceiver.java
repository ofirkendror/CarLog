package com.example.carlog.alarms;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.app.NotificationManager;

import androidx.core.app.NotificationCompat;

import com.example.carlog.CarActivity;
import com.example.carlog.R;

public class CarLogAlarmReceiver extends BroadcastReceiver {

    public static final String CHANNEL_ID = "carlog_alarms";

    public static final String EXTRA_TITLE = "title";
    public static final String EXTRA_NOTIFICATION_ID = "notification_id";
    public static final String EXTRA_TYPE = "type";     // "insurance" / "test" / "service"
    public static final String EXTRA_CAR_ID = "carId";
    public static final String EXTRA_ALARM_ID = "alarmId";

    @Override
    public void onReceive(Context context, Intent intent) {

        String title = intent.getStringExtra(EXTRA_TITLE);
        int notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0);

        String type = intent.getStringExtra(EXTRA_TYPE);
        String carId = intent.getStringExtra(EXTRA_CAR_ID);
        String alarmId = intent.getStringExtra(EXTRA_ALARM_ID);

        Intent openIntent = buildDestinationIntent(context, type, carId, alarmId);

        PendingIntent pi = PendingIntent.getActivity(
                context,
                notificationId,
                openIntent,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_info)
                .setContentTitle(title == null ? "CarLog" : title)
                .setContentText("תזכורת: מחר")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pi)
                .setAutoCancel(true);

        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(notificationId, builder.build());
    }

    private Intent buildDestinationIntent(Context context, String type, String carId, String alarmId) {
        Intent i = new Intent(context, com.example.carlog.CarActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);

        i.putExtra("carId", carId);
        i.putExtra("alarmId", alarmId);
        i.putExtra("openSection", type); // insurance/test/service/expenses/fuel

        return i;
    }

}
