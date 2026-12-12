package com.calendar.app;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import org.json.JSONObject;

public class ReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context c, Intent intent) {
        int id = intent.getIntExtra("id", -1);
        JSONObject ev = Store.get(id);
        if (ev == null) return;

        Intent open = new Intent(c, MainActivity.class);
        open.putExtra("date", ev.optString("date"));
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, id, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String text = Store.whenText(ev);
        String note = ev.optString("note", "");
        if (!note.isEmpty()) text = text + " · " + note;

        Notification n = new Notification.Builder(c, App.channel)
                .setSmallIcon(R.drawable.ic_note)
                .setColor(Store.color(ev.optInt("color", 0)))
                .setContentTitle(ev.optString("title"))
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_REMINDER)
                .build();

        c.getSystemService(NotificationManager.class).notify(id, n);
    }
}
