package com.local.track;

import org.json.JSONArray;
import org.json.JSONObject;

/** goals.json = { "2026":[{id,text,number,target,current,done,link}], ... } */
public final class Goals {
    public static JSONObject root() { return Db.get("goals"); }
    public static JSONArray year(int y) { return Db.arr(root(), String.valueOf(y)); }
    public static void save() { Db.save("goals"); }

    public static void add(int y, String text, boolean number, double target, long link) {
        try {
            JSONObject g = new JSONObject();
            g.put("id", Db.newId());
            g.put("text", text);
            g.put("number", number);
            g.put("target", target);
            g.put("current", 0);
            g.put("done", false);
            g.put("link", link);
            year(y).put(g);
            save();
        } catch (Exception ignored) { }
    }

    /** Progress value: linked habit count, or manual number. */
    public static double current(JSONObject g, int y) {
        long link = g.optLong("link", 0);
        if (link != 0) return Habits.countInYear(link, y);
        return g.optDouble("current", 0);
    }

    public static boolean achieved(JSONObject g, int y) {
        if (g.optBoolean("number")) return current(g, y) >= g.optDouble("target", 1);
        return g.optBoolean("done");
    }

    public static int[] score(int y) {
        JSONArray a = year(y);
        int done = 0;
        for (int i = 0; i < a.length(); i++) if (achieved(a.optJSONObject(i), y)) done++;
        return new int[]{done, a.length()};
    }
}
