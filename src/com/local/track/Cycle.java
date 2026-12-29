package com.local.track;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** cycle.json = { days:{date:{flow,sym:{name:level}}}, meds:[...], symptoms:[custom names], pin:"" } */
public final class Cycle {
    public static final String[] FLOWS = {"none", "spotting", "light", "medium", "heavy"};
    public static final String[] SYMPTOMS = {"cramps", "bloating", "headache", "acne", "back pain", "tender breasts", "fatigue",
            "cravings", "mood low", "irritable", "anxious", "nausea", "can't sleep", "discharge"};
    public static final String[] MED_TYPES = {"pill (combined)", "pill (progestin-only)", "hormonal IUD", "copper IUD", "implant",
            "patch", "ring", "injection", "other medicine / supplement"};
    public static final String[] PURPOSES = {"contraception", "PCOS", "acne", "heavy periods", "period pain", "other"};

    public static JSONObject root() { return Db.get("cycle"); }
    public static void save() { Db.save("cycle"); }
    public static JSONObject day(String d) { return Db.obj(Db.obj(root(), "days"), d); }

    public static String flow(String d) {
        JSONObject days = root().optJSONObject("days");
        JSONObject o = days == null ? null : days.optJSONObject(d);
        return o == null ? "" : o.optString("flow", "");
    }

    public static void setFlow(String d, String f) { try { day(d).put("flow", f); } catch (Exception ignored) { } save(); }

    public static int symptom(String d, String name) {
        JSONObject days = root().optJSONObject("days");
        JSONObject o = days == null ? null : days.optJSONObject(d);
        JSONObject s = o == null ? null : o.optJSONObject("sym");
        return s == null ? 0 : s.optInt(name, 0);
    }

    public static void setSymptom(String d, String name, int level) {
        try {
            JSONObject s = Db.obj(day(d), "sym");
            if (level <= 0) s.remove(name); else s.put(name, level);
        } catch (Exception ignored) { }
        save();
    }

    public static Map<String, String> flows() {
        Map<String, String> m = new HashMap<>();
        JSONObject days = root().optJSONObject("days");
        if (days == null) return m;
        Iterator<String> it = days.keys();
        while (it.hasNext()) { String k = it.next(); String f = days.optJSONObject(k).optString("flow", ""); if (!f.isEmpty()) m.put(k, f); }
        return m;
    }

    public static List<String> starts() { return CycleLogic.starts(flows()); }
    public static int[] stats() { return CycleLogic.stats(CycleLogic.lengths(starts())); }
    public static int cycleDay() { return CycleLogic.cycleDay(starts(), Days.today()); }

    // ---- meds ----
    public static JSONArray meds() { return Db.arr(root(), "meds"); }

    public static boolean hormonal(String type) { return !type.startsWith("copper") && !type.startsWith("other"); }

    public static boolean onHormonal() {
        JSONArray m = meds();
        for (int i = 0; i < m.length(); i++) {
            JSONObject o = m.optJSONObject(i);
            if (o.optString("stopped").isEmpty() && hormonal(o.optString("type"))) return true;
        }
        return false;
    }

    public static boolean isDaily(JSONObject m) { return m.optBoolean("daily"); }
    public static boolean takenOn(JSONObject m, String d) { return Db.has(m.optJSONArray("taken"), d); }

    public static int dueToday() {
        int n = 0; String t = Days.today();
        JSONArray m = meds();
        for (int i = 0; i < m.length(); i++) {
            JSONObject o = m.optJSONObject(i);
            if (o.optString("stopped").isEmpty() && isDaily(o) && !takenOn(o, t) && !breakDay(o, t)) n++;
        }
        return n;
    }

    /** Position in a pill pack (1..packLen), or 0 if not a pack. */
    public static int packDay(JSONObject m, String d) {
        int len = m.optInt("packLen", 0);
        String start = m.optString("packStart");
        if (len <= 0 || start.isEmpty() || d.compareTo(start) < 0) return 0;
        return Days.between(start, d) % len + 1;
    }

    /** Placebo / break days of a combined pack (e.g. days 22–28 of 21+7). */
    public static boolean breakDay(JSONObject m, String d) {
        int p = packDay(m, d), active = m.optInt("activeDays", 0);
        return p > 0 && active > 0 && p > active;
    }

    public static boolean pinSet() { return !root().optString("pin").isEmpty(); }
}
