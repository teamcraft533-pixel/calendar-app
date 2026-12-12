package com.calendar.app;

import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class Store {

    static final int[] colors = {0xFF3B82F6, 0xFF2ECC71, 0xFF8B5CF6, 0xFFEC4899, 0xFFF59E0B, 0xFFEF4444, 0xFF14B8A6};

    static final int[] remindMins = {-1, 0, 5, 10, 30, 60, 1440};
    static final String[] remindNames = {
            "No reminder",
            "At time of event",
            "5 minutes before",
            "10 minutes before",
            "30 minutes before",
            "1 hour before",
            "1 day before"
    };

    static final DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault());
    static final DateTimeFormatter shortDay = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault());

    static SharedPreferences prefs() {
        return App.app.getSharedPreferences("calendar", 0);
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

    static int sortKey(JSONObject e) {
        int h = e.optInt("hour", -1);
        return h < 0 ? -1 : h * 60 + e.optInt("min", 0);
    }

    static List<JSONObject> forDay(String date) {
        List<JSONObject> out = new ArrayList<>();
        for (JSONObject o : all()) {
            if (date.equals(o.optString("date"))) out.add(o);
        }
        out.sort(Comparator.comparingInt(Store::sortKey));
        return out;
    }

    static Map<String, List<Integer>> colorsByDay() {
        List<JSONObject> list = all();
        list.sort(Comparator.comparingInt(Store::sortKey));
        Map<String, List<Integer>> map = new HashMap<>();
        for (JSONObject o : list) {
            String d = o.optString("date");
            List<Integer> c = map.get(d);
            if (c == null) {
                c = new ArrayList<>();
                map.put(d, c);
            }
            c.add(color(o.optInt("color", 0)));
        }
        return map;
    }

    static int color(int i) {
        if (i < 0 || i >= colors.length) i = 0;
        return colors[i];
    }

    static String remindName(int mins) {
        for (int i = 0; i < remindMins.length; i++) {
            if (remindMins[i] == mins) return remindNames[i];
        }
        return mins + " minutes before";
    }

    static String timeText(JSONObject ev) {
        int h = ev.optInt("hour", -1);
        if (h < 0) return "All day";
        return LocalTime.of(h, ev.optInt("min", 0)).format(timeFmt);
    }

    static String whenText(JSONObject ev) {
        String day;
        try {
            LocalDate d = LocalDate.parse(ev.optString("date"));
            LocalDate now = LocalDate.now();
            if (d.equals(now)) day = "Today";
            else if (d.equals(now.plusDays(1))) day = "Tomorrow";
            else day = d.format(shortDay);
        } catch (Exception e) {
            day = "";
        }
        if (ev.optInt("hour", -1) < 0) return day + ", all day";
        return day + " at " + timeText(ev);
    }
}
