package com.calendar.app;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import org.json.JSONObject;

import java.time.LocalDate;

public class ReminderReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context c, Intent intent) {
        int id = intent.getIntExtra("id", -1);
        JSONObject ev = Store.get(id);
        if (ev == null) return;

        LocalDate day = Store.start(ev);
        String d = intent.getStringExtra("date");
        if (d != null) {
            try {
                day = LocalDate.parse(d);
            } catch (Exception ignored) {
            }
        }

        Intent open = new Intent(c, MainActivity.class);
        if (day != null) open.putExtra("date", day.toString());
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, id, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String text = Store.whenText(ev, day);
        String place = ev.optString("place", "");
        if (!place.isEmpty()) text = text + " · " + place;

        Notification n = new Notification.Builder(c, App.channel)
                .setSmallIcon(R.drawable.ic_today)
                .setColor(Store.color(ev.optInt("color", 0)))
                .setContentTitle(ev.optString("title"))
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_REMINDER)
                .build();

        c.getSystemService(NotificationManager.class).notify(id, n);
        Reminders.schedule(c, ev);
    }
}
