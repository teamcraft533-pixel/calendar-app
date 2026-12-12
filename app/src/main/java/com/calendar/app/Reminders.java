package com.calendar.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import org.json.JSONObject;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

public class Reminders {

    static long triggerAt(JSONObject ev) {
        int mins = ev.optInt("remind", -1);
        if (mins < 0) return -1;
        LocalDate d;
        try {
            d = LocalDate.parse(ev.optString("date"));
        } catch (Exception e) {
            return -1;
        }
        int h = ev.optInt("hour", -1);
        LocalDateTime at = h < 0 ? d.atTime(9, 0) : d.atTime(h, ev.optInt("min", 0));
        return at.minusMinutes(mins).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    private static PendingIntent pending(Context c, int id) {
        Intent i = new Intent(c, ReminderReceiver.class);
        i.putExtra("id", id);
        return PendingIntent.getBroadcast(c, id, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void schedule(Context c, JSONObject ev) {
        int id = ev.optInt("id");
        cancel(c, id);
        long at = triggerAt(ev);
        if (at < System.currentTimeMillis()) return;
        AlarmManager am = c.getSystemService(AlarmManager.class);
        PendingIntent pi = pending(c, id);
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            }
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        }
    }

    static void cancel(Context c, int id) {
        c.getSystemService(AlarmManager.class).cancel(pending(c, id));
    }

    static void rescheduleAll(Context c) {
        for (JSONObject ev : Store.all()) schedule(c, ev);
    }
}
