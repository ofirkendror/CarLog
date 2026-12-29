package com.example.carlog.alarms;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;

public class CarLogNotificationHelper {

    public static final String CHANNEL_ID = "carlog_alarms";
    private static final String CHANNEL_NAME = "CarLog Alerts";
    private static final String CHANNEL_DESC = "התראות על טסט, ביטוח וטיפולים";

    public static void createChannel(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;

        NotificationManager nm =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        if (nm == null) return;

        NotificationChannel existing = nm.getNotificationChannel(CHANNEL_ID);
        if (existing != null) return;

        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
        );
        channel.setDescription(CHANNEL_DESC);

        nm.createNotificationChannel(channel);
    }

}
