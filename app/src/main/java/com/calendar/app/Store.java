package com.calendar.app;

import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class Store {

    static final int[] colors = {0xFFD50000, 0xFFF4511E, 0xFFF6BF26, 0xFF0B8043, 0xFF039BE5, 0xFF3F51B5, 0xFF7986CB, 0xFF8E24AA, 0xFF616161};
    static final String[] colorNames = {"Tomato", "Tangerine", "Banana", "Basil", "Peacock", "Blueberry", "Lavender", "Grape", "Graphite"};

    static final int[] remindMins = {-1, 0, 5, 10, 15, 30, 60, 120, 1440, 10080};
    static final String[] remindNames = {
            "No reminder",
            "At time of event",
            "5 minutes before",
            "10 minutes before",
            "15 minutes before",
            "30 minutes before",
            "1 hour before",
            "2 hours before",
            "1 day before",
            "1 week before"
    };

    static final String[] repeatShort = {"", "Daily", "Weekly", "Monthly", "Yearly"};

    static SharedPreferences prefs() {
        return App.app.getSharedPreferences("calendar", 0);
    }

    static boolean mondayFirst() {
        return prefs().getBoolean("monday", false);
    }

    static boolean use24() {
        return prefs().getBoolean("h24", false);
    }

    static boolean holidays() {
        return prefs().getBoolean("holidays", true);
    }

    static int defaultRemind() {
        return prefs().getInt("defRemind", 10);
    }

    static int defaultColor() {
        int i = prefs().getInt("defColor", 4);
        return i < 0 || i >= colors.length ? 4 : i;
    }

    static void setBool(String key, boolean v) {
        prefs().edit().putBoolean(key, v).apply();
    }

    static void setInt(String key, int v) {
        prefs().edit().putInt(key, v).apply();
    }

    static List<JSONObject> all() {
        List<JSONObject> list = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(prefs().getString("events", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o != null) list.add(o);
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    static void saveAll(List<JSONObject> list) {
        JSONArray a = new JSONArray();
        for (JSONObject o : list) a.put(o);
        prefs().edit().putString("events", a.toString()).apply();
    }

    static int nextId() {
        int id = prefs().getInt("next", 1);
        prefs().edit().putInt("next", id + 1).apply();
        return id;
    }

    static JSONObject get(int id) {
        for (JSONObject o : all()) {
            if (o.optInt("id") == id) return o;
        }
        return null;
    }

    static void put(JSONObject ev) {
        List<JSONObject> list = all();
        int id = ev.optInt("id");
        boolean found = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).optInt("id") == id) {
                list.set(i, ev);
                found = true;
                break;
            }
        }
        if (!found) list.add(ev);
        saveAll(list);
    }

    static void remove(int id) {
        List<JSONObject> list = all();
        list.removeIf(o -> o.optInt("id") == id);
        saveAll(list);
    }

    static LocalDate start(JSONObject e) {
        try {
            return LocalDate.parse(e.optString("date"));
        } catch (Exception ex) {
            return null;
        }
    }

    static int repeat(JSONObject e) {
        return e.optInt("repeat", 0);
    }

    static boolean occursOn(JSONObject e, LocalDate d) {
        LocalDate s = start(e);
        if (s == null || d.isBefore(s)) return false;
        switch (repeat(e)) {
            case 1:
                return true;
            case 2:
                return d.getDayOfWeek() == s.getDayOfWeek();
            case 3:
                return d.getDayOfMonth() == s.getDayOfMonth();
            case 4:
                return d.getDayOfMonth() == s.getDayOfMonth() && d.getMonthValue() == s.getMonthValue();
            default:
                return d.equals(s);
        }
    }

    static LocalDate nextOn(JSONObject e, LocalDate from) {
        LocalDate s = start(e);
        if (s == null) return null;
        if (repeat(e) == 0) return s;
        LocalDate d = s.isAfter(from) ? s : from;
        for (int i = 0; i < 400; i++) {
            if (occursOn(e, d)) return d;
            d = d.plusDays(1);
        }
        return s;
    }

    static int sortKey(JSONObject e) {
        int h = e.optInt("hour", -1);
        return h < 0 ? -1 : h * 60 + e.optInt("min", 0);
    }

    static List<JSONObject> forDay(List<JSONObject> all, LocalDate d) {
        List<JSONObject> out = new ArrayList<>();
        for (JSONObject o : all) {
            if (occursOn(o, d)) out.add(o);
        }
        out.sort(Comparator.comparingInt(Store::sortKey));
        return out;
    }

    static int color(int i) {
        if (i < 0 || i >= colors.length) i = 0;
        return colors[i];
    }

    static String colorName(int i) {
        if (i < 0 || i >= colorNames.length) i = 0;
        return colorNames[i];
    }

    static String remindName(int mins) {
        for (int i = 0; i < remindMins.length; i++) {
            if (remindMins[i] == mins) return remindNames[i];
        }
        return mins + " minutes before";
    }

    static String repeatName(int r, LocalDate d) {
        switch (r) {
            case 1:
                return "Every day";
            case 2:
                return "Every week on " + d.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.getDefault());
            case 3:
                return "Every month on day " + d.getDayOfMonth();
            case 4:
                return "Every year on " + d.format(DateTimeFormatter.ofPattern("MMMM d", Locale.getDefault()));
            default:
                return "Does not repeat";
        }
    }

    static String time(int h, int m) {
        String p = use24() ? "HH:mm" : "h:mm a";
        return LocalTime.of(Math.max(0, Math.min(23, h)), Math.max(0, Math.min(59, m))).format(DateTimeFormatter.ofPattern(p, Locale.getDefault()));
    }

    static boolean allDay(JSONObject e) {
        return e.optInt("hour", -1) < 0;
    }

    static String startText(JSONObject e) {
        if (allDay(e)) return "All day";
        return time(e.optInt("hour"), e.optInt("min", 0));
    }

    static String endText(JSONObject e) {
        int eh = e.optInt("eh", -1);
        if (eh < 0) return time(Math.min(23, e.optInt("hour") + 1), e.optInt("min", 0));
        return time(eh, e.optInt("em", 0));
    }

    static String timeRange(JSONObject e) {
        if (allDay(e)) return "All day";
        return startText(e) + " – " + endText(e);
    }

    static String whenText(JSONObject e, LocalDate d) {
        String day;
        LocalDate now = LocalDate.now();
        if (d == null) day = "";
        else if (d.equals(now)) day = "Today";
        else if (d.equals(now.plusDays(1))) day = "Tomorrow";
        else day = d.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()));
        if (allDay(e)) return day + ", all day";
        return day + ", " + timeRange(e);
    }

    static String backup() throws Exception {
        JSONObject o = new JSONObject();
        o.put("app", "calendar");
        o.put("events", new JSONArray(prefs().getString("events", "[]")));
        o.put("next", prefs().getInt("next", 1));
        o.put("boards", new JSONArray(prefs().getString("boards", "[]")));
        o.put("nextBoard", prefs().getInt("nextBoard", 1));
        return o.toString();
    }

    static void restore(String s) throws Exception {
        JSONObject o = new JSONObject(s.trim());
        JSONArray events = o.getJSONArray("events");
        SharedPreferences.Editor ed = prefs().edit();
        ed.putString("events", events.toString());
        ed.putInt("next", o.optInt("next", 1000));
        if (o.has("boards")) {
            ed.putString("boards", o.getJSONArray("boards").toString());
            ed.putInt("nextBoard", o.optInt("nextBoard", 1000));
            ed.remove("board");
        }
        ed.apply();
    }
}
