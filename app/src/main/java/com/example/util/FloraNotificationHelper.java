package com.example.util;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.DashboardActivity;
import com.example.R;
import com.example.receiver.FloraAlertReceiver;

/**
 * Assignment 4 (Optional) - Reusable one-function helper for in-app instant alerts
 * and broadcasting notifications to the Android device notification tray.
 */
public final class FloraNotificationHelper {

    public static final String CHANNEL_ID = "floralog_care_alerts";
    public static final String ACTION_FLORA_ALERT = "com.example.ACTION_FLORA_ALERT";
    public static final String EXTRA_ALERT_TITLE = "alert_title";
    public static final String EXTRA_ALERT_MESSAGE = "alert_message";

    private FloraNotificationHelper() {}

    public static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            channel.setDescription(context.getString(R.string.notification_channel_desc));
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    /**
     * Broadcasts an explicit internal alert intent handled by FloraAlertReceiver.
     */
    public static void broadcastAlert(Context context, String title, String message) {
        Intent intent = new Intent(context, FloraAlertReceiver.class);
        intent.setAction(ACTION_FLORA_ALERT);
        intent.putExtra(EXTRA_ALERT_TITLE, title);
        intent.putExtra(EXTRA_ALERT_MESSAGE, message);
        context.sendBroadcast(intent);
    }

    /**
     * Reusable single function that displays a notification in the Android notification tray.
     */
    public static boolean sendInstantAlert(Context context, String title, String message) {
        ensureChannel(context);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }

        Intent openAppIntent = new Intent(context, DashboardActivity.class);
        openAppIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                1001,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_leaf)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        NotificationManagerCompat.from(context)
                .notify((int) (System.currentTimeMillis() & 0xFFFFFF), builder.build());
        return true;
    }
}
