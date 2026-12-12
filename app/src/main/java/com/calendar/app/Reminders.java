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
import java.util.List;

public class Reminders {

    static long triggerAt(JSONObject ev, LocalDate d) {
        int mins = ev.optInt("remind", -1);
        int h = ev.optInt("hour", -1);
        LocalDateTime at = h < 0 ? d.atTime(9, 0) : d.atTime(h, ev.optInt("min", 0));
        return at.minusMinutes(mins).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    private static PendingIntent pending(Context c, int id, String date) {
        Intent i = new Intent(c, ReminderReceiver.class);
        i.putExtra("id", id);
        if (date != null) i.putExtra("date", date);
        return PendingIntent.getBroadcast(c, id, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void schedule(Context c, JSONObject ev) {
        int id = ev.optInt("id");
        cancel(c, id);
        if (ev.optInt("remind", -1) < 0) return;
        LocalDate s = Store.start(ev);
        if (s == null) return;
        long now = System.currentTimeMillis();

        LocalDate hit = null;
        long at = 0;
        if (Store.repeat(ev) == 0) {
            at = triggerAt(ev, s);
            if (at > now) hit = s;
        } else {
            LocalDate today = LocalDate.now();
            LocalDate d = s.isAfter(today) ? s : today;
            for (int i = 0; i < 800; i++) {
                if (Store.occursOn(ev, d)) {
                    long t = triggerAt(ev, d);
                    if (t > now) {
                        hit = d;
                        at = t;
                        break;
                    }
                }
                d = d.plusDays(1);
            }
        }
        if (hit == null) return;

        AlarmManager am = c.getSystemService(AlarmManager.class);
        PendingIntent pi = pending(c, id, hit.toString());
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
        c.getSystemService(AlarmManager.class).cancel(pending(c, id, null));
    }

    static void rescheduleAll(Context c) {
        for (JSONObject ev : Store.all()) schedule(c, ev);
    }

    static void cancelAll(Context c) {
        List<JSONObject> list = Store.all();
        for (JSONObject ev : list) cancel(c, ev.optInt("id"));
    }
}
