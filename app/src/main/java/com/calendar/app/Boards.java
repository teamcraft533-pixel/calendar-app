package com.calendar.app;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

class Boards {

    static List<JSONObject> all() {
        List<JSONObject> list = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(Store.prefs().getString("boards", "[]"));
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
        Store.prefs().edit().putString("boards", a.toString()).apply();
    }

    static JSONObject get(int id) {
        for (JSONObject o : all()) {
            if (o.optInt("id") == id) return o;
        }
        return null;
    }

    static void put(JSONObject b) {
        List<JSONObject> list = all();
        int id = b.optInt("id");
        boolean found = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).optInt("id") == id) {
                list.set(i, b);
                found = true;
                break;
            }
        }
        if (!found) list.add(b);
        saveAll(list);
    }

    static JSONObject create(String name) {
        int id = Store.prefs().getInt("nextBoard", 1);
        Store.prefs().edit().putInt("nextBoard", id + 1).apply();
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("name", name);
            o.put("boxes", new JSONArray());
            o.put("links", new JSONArray());
        } catch (Exception ignored) {
        }
        put(o);
        setCurrent(id);
        return o;
    }

    static void remove(int id) {
        List<JSONObject> list = all();
        list.removeIf(o -> o.optInt("id") == id);
        saveAll(list);
    }

    static void setCurrent(int id) {
        Store.prefs().edit().putInt("board", id).apply();
    }

    static JSONObject current() {
        JSONObject b = get(Store.prefs().getInt("board", -1));
        if (b != null) return b;
        List<JSONObject> list = all();
        if (!list.isEmpty()) {
            setCurrent(list.get(0).optInt("id"));
            return list.get(0);
        }
        return create("My ideas");
    }
}
