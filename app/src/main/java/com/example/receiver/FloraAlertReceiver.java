package com.example.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.example.util.FloraNotificationHelper;

/**
 * Assignment 4 (Optional) - Internal BroadcastReceiver posting FloraLog care alerts
 * to the Android notification tray.
 */
public class FloraAlertReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !FloraNotificationHelper.ACTION_FLORA_ALERT.equals(intent.getAction())) {
            return;
        }
        String title = intent.getStringExtra(FloraNotificationHelper.EXTRA_ALERT_TITLE);
        String message = intent.getStringExtra(FloraNotificationHelper.EXTRA_ALERT_MESSAGE);
        if (title == null || title.isEmpty()) {
            title = "FloraLog Care Reminder";
        }
        if (message == null || message.isEmpty()) {
            message = "Check your conservatory plants for watering today.";
        }
        FloraNotificationHelper.sendInstantAlert(context, title, message);
    }
}
