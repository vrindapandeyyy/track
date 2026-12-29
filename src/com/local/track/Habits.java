package com.local.track;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashSet;
import java.util.Set;

/** Habit data: habits.json = { habits:[{id,name,weekly,perWeek,done:[],frozen:[]}], sick:[] } */
public final class Habits {
    public static final int FREEZES_PER_MONTH = 2;

    public static JSONObject root() { return Db.get("habits"); }
    public static JSONArray list() { return Db.arr(root(), "habits"); }
    public static JSONArray sick() { return Db.arr(root(), "sick"); }
    public static void save() { Db.save("habits"); }

    public static JSONObject byId(long id) {
        int i = Db.indexOfId(list(), id);
        return i < 0 ? null : list().optJSONObject(i);
    }

    public static void add(String name, boolean weekly, int perWeek) {
        try {
            JSONObject h = new JSONObject();
            h.put("id", Db.newId());
            h.put("name", name);
            h.put("weekly", weekly);
            h.put("perWeek", perWeek);
            h.put("done", new JSONArray());
            h.put("frozen", new JSONArray());
            h.put("created", Days.today());
            list().put(h);
            save();
        } catch (Exception ignored) { }
    }

    public static Set<String> done(JSONObject h) { return Db.strSet(h.optJSONArray("done")); }

    /** Manual freezes for this habit + sick days. */
    public static Set<String> frozen(JSONObject h) {
        Set<String> s = Db.strSet(h.optJSONArray("frozen"));
        s.addAll(Db.strSet(sick()));
        return s;
    }

    public static boolean isDone(JSONObject h, String day) { return Db.has(h.optJSONArray("done"), day); }
    public static boolean isFrozen(JSONObject h, String day) { return frozen(h).contains(day); }

    public static void toggle(JSONObject h, String day) {
        Db.toggle(Db.arr(h, "done"), day, !isDone(h, day));
        save();
    }

    public static int freezesUsed(JSONObject h, String month) {
        int n = 0;
        JSONArray f = h.optJSONArray("frozen");
        for (int i = 0; f != null && i < f.length(); i++) if (f.optString(i).startsWith(month)) n++;
        return n;
    }

    public static int freezesLeft(JSONObject h) {
        return Math.max(0, FREEZES_PER_MONTH - freezesUsed(h, Days.month(Days.today())));
    }

    /** Returns false if no freezes left this month. */
    public static boolean freeze(JSONObject h, String day) {
        JSONArray f = Db.arr(h, "frozen");
        if (Db.has(f, day)) { Db.toggle(f, day, false); save(); return true; }   // un-freeze gives it back
        if (freezesUsed(h, Days.month(day)) >= FREEZES_PER_MONTH) return false;
        f.put(day);
        save();
        return true;
    }

    public static boolean isSick(String day) { return Db.has(sick(), day); }
    public static void toggleSick(String day) { Db.toggle(sick(), day, !isSick(day)); save(); }

    public static int streak(JSONObject h) {
        String t = Days.today();
        return h.optBoolean("weekly") ? Streaks.weekly(done(h), frozen(h), h.optInt("perWeek", 3), t)
                                      : Streaks.daily(done(h), frozen(h), t);
    }

    public static int best(JSONObject h) {
        return h.optBoolean("weekly") ? -1 : Streaks.bestDaily(done(h), frozen(h));
    }

    /** Times done this calendar year (used by linked goals). */
    public static int countInYear(long id, int year) {
        JSONObject h = byId(id);
        if (h == null) return 0;
        int n = 0;
        JSONArray d = h.optJSONArray("done");
        for (int i = 0; d != null && i < d.length(); i++) if (Days.year(d.optString(i)) == year) n++;
        return n;
    }

    /** Share of habits done on a day (frozen ones don't count against you). For the overview heatmap. */
    public static double dayScore(String day) {
        int total = 0, done = 0;
        JSONArray l = list();
        for (int i = 0; i < l.length(); i++) {
            JSONObject h = l.optJSONObject(i);
            if (h.optString("created", "0000").compareTo(day) > 0) continue;
            if (h.optBoolean("weekly")) { if (isDone(h, day)) { done++; total++; } continue; }
            if (isFrozen(h, day)) continue;
            total++;
            if (isDone(h, day)) done++;
        }
        return total == 0 ? 0 : done / (double) total;
    }

    public static Set<String> allDays() {
        Set<String> s = new HashSet<>();
        JSONArray l = list();
        for (int i = 0; i < l.length(); i++) s.addAll(done(l.optJSONObject(i)));
        return s;
    }
}
