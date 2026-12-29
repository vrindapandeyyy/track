package com.local.track;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * gym.json = {
 *   days:[{id,name,exercises:[{id,name,equip,primary,secondary:[..],cardio}]}],
 *   sessions:[{date,dayId,intensity,sets:{exId:[{w,r}|{min,level}]}}],
 *   weights:[{date,kg}], waists:[{date,cm}],
 *   profile:{height,age,sex,goal}
 * }
 */
public final class Gym {
    public static final String[] MUSCLES = {"chest", "back", "upper back", "shoulders", "biceps", "triceps", "forearms",
            "abs", "lower back", "glutes", "quads", "hamstrings", "calves"};
    public static final String[] EQUIP = {"free", "cable", "machine", "bodyweight", "cardio"};

    public static JSONObject root() { return Db.get("gym"); }
    public static void save() { Db.save("gym"); }
    public static JSONArray days() { return Db.arr(root(), "days"); }
    public static JSONArray sessions() { return Db.arr(root(), "sessions"); }
    public static JSONObject profile() { return Db.obj(root(), "profile"); }

    public static JSONObject day(long id) { int i = Db.indexOfId(days(), id); return i < 0 ? null : days().optJSONObject(i); }

    public static void addDay(String name) {
        try {
            JSONObject d = new JSONObject();
            d.put("id", Db.newId());
            d.put("name", name.toLowerCase());
            d.put("exercises", new JSONArray());
            days().put(d);
            save();
        } catch (Exception ignored) { }
    }

    public static void addExercise(JSONObject day, String name, String equip, String primary, List<String> secondary) {
        try {
            JSONObject e = new JSONObject();
            e.put("id", Db.newId());
            e.put("name", name.toLowerCase());
            e.put("equip", equip);
            e.put("cardio", "cardio".equals(equip));
            e.put("primary", primary);
            JSONArray sec = new JSONArray();
            for (String s : secondary) if (!s.equals(primary)) sec.put(s);
            e.put("secondary", sec);
            Db.arr(day, "exercises").put(e);
            save();
        } catch (Exception ignored) { }
    }

    /** Session for date + day (created if asked). */
    public static JSONObject session(String date, long dayId, boolean create) {
        JSONArray s = sessions();
        for (int i = 0; i < s.length(); i++) {
            JSONObject o = s.optJSONObject(i);
            if (date.equals(o.optString("date")) && o.optLong("dayId") == dayId) return o;
        }
        if (!create) return null;
        try {
            JSONObject o = new JSONObject();
            o.put("date", date);
            o.put("dayId", dayId);
            o.put("intensity", 0);
            o.put("sets", new JSONObject());
            s.put(o);
            return o;
        } catch (Exception e) { return null; }
    }

    public static JSONArray sets(JSONObject session, long exId) {
        if (session == null) return new JSONArray();
        JSONArray a = Db.obj(session, "sets").optJSONArray(String.valueOf(exId));
        return a == null ? new JSONArray() : a;
    }

    public static void addSet(String date, long dayId, long exId, JSONObject set) {
        try {
            JSONObject s = session(date, dayId, true);
            JSONObject sets = Db.obj(s, "sets");
            JSONArray a = sets.optJSONArray(String.valueOf(exId));
            if (a == null) { a = new JSONArray(); sets.put(String.valueOf(exId), a); }
            a.put(set);
            save();
        } catch (Exception ignored) { }
    }

    public static boolean hasWork(JSONObject s) {
        JSONObject sets = s.optJSONObject("sets");
        if (sets == null) return false;
        java.util.Iterator<String> it = sets.keys();
        while (it.hasNext()) { JSONArray a = sets.optJSONArray(it.next()); if (a != null && a.length() > 0) return true; }
        return false;
    }

    /** Sessions (with work) that include this exercise, oldest first. */
    public static List<JSONObject> history(long exId) {
        List<JSONObject> out = new ArrayList<>();
        JSONArray s = sessions();
        for (int i = 0; i < s.length(); i++) if (sets(s.optJSONObject(i), exId).length() > 0) out.add(s.optJSONObject(i));
        Collections.sort(out, new Comparator<JSONObject>() {
            @Override public int compare(JSONObject a, JSONObject b) { return a.optString("date").compareTo(b.optString("date")); }
        });
        return out;
    }

    /** Last time's sets (before 'date'). */
    public static JSONArray lastSets(long exId, String date) {
        List<JSONObject> h = history(exId);
        for (int i = h.size() - 1; i >= 0; i--) if (h.get(i).optString("date").compareTo(date) < 0) return sets(h.get(i), exId);
        return null;
    }

    /** Heaviest set (by estimated 1-rep max) of a set list -> {w, r}. */
    public static double[] topSet(JSONArray a) {
        double bw = 0; int br = 0; double best = -1;
        for (int i = 0; a != null && i < a.length(); i++) {
            JSONObject s = a.optJSONObject(i);
            double w = s.optDouble("w", 0); int r = s.optInt("r", 0);
            double e = w > 0 ? Overload.e1rm(w, r) : r;
            if (e > best) { best = e; bw = w; br = r; }
        }
        return new double[]{bw, br};
    }

    public static String hint(JSONObject ex, String today) {
        if (ex.optBoolean("cardio")) return null;
        List<JSONObject> h = history(ex.optLong("id"));
        List<double[]> tops = new ArrayList<>();
        for (JSONObject s : h) if (s.optString("date").compareTo(today) < 0) tops.add(topSet(sets(s, ex.optLong("id"))));
        int n = Math.min(6, tops.size());
        double[] w = new double[n]; int[] r = new int[n];
        for (int i = 0; i < n; i++) { double[] t = tops.get(tops.size() - n + i); w[i] = Math.round(Ui.w(t[0]) * 2) / 2.0; r[i] = (int) t[1]; }
        return Overload.hint(w, r, ex.optString("equip"), Ui.wUnit());
    }

    public static double prWeight(long exId) {
        double pr = 0;
        for (JSONObject s : history(exId)) {
            JSONArray a = sets(s, exId);
            for (int i = 0; i < a.length(); i++) pr = Math.max(pr, a.optJSONObject(i).optDouble("w", 0));
        }
        return pr;
    }

    public static String setsText(JSONArray a, boolean cardio) {
        StringBuilder b = new StringBuilder();
        boolean weighted = false;
        for (int i = 0; a != null && i < a.length(); i++) {
            JSONObject s = a.optJSONObject(i);
            if (b.length() > 0) b.append("  ·  ");
            if (cardio) {
                b.append(Ui.fmt(s.optDouble("min", 0))).append(" min");
                String lvl = s.optString("level");
                if (!lvl.isEmpty()) b.append(" @ ").append(lvl);
            } else {
                double w = s.optDouble("w", 0);
                if (w > 0) weighted = true;
                b.append(w > 0 ? Ui.fmt(Math.round(Ui.w(w) * 2) / 2.0) : "bw").append("×").append(s.optInt("r"));
            }
        }
        if (weighted) b.append("  ").append(Ui.wUnit());
        return b.toString();
    }

    public static JSONObject exercise(long exId) {
        JSONArray d = days();
        for (int i = 0; i < d.length(); i++) {
            JSONArray ex = d.optJSONObject(i).optJSONArray("exercises");
            for (int k = 0; ex != null && k < ex.length(); k++) if (ex.optJSONObject(k).optLong("id") == exId) return ex.optJSONObject(k);
        }
        return null;
    }

    /** Sessions with work in the week containing 'day'. */
    public static int sessionsInWeek(String day) {
        String mon = Days.weekStart(day), sun = Days.shift(mon, 6);
        int n = 0;
        JSONArray s = sessions();
        for (int i = 0; i < s.length(); i++) {
            JSONObject o = s.optJSONObject(i);
            String d = o.optString("date");
            if (d.compareTo(mon) >= 0 && d.compareTo(sun) <= 0 && hasWork(o)) n++;
        }
        return n;
    }

    /** Weekly sets per muscle over the last 4 weeks (primary = 1 set, secondary = 0.5). */
    public static Map<String, Double> weeklySets() {
        Map<String, Double> m = new HashMap<>();
        for (String k : MUSCLES) m.put(k, 0.0);
        String from = Days.shift(Days.today(), -27);
        JSONArray s = sessions();
        for (int i = 0; i < s.length(); i++) {
            JSONObject o = s.optJSONObject(i);
            if (o.optString("date").compareTo(from) < 0) continue;
            JSONObject sets = o.optJSONObject("sets");
            if (sets == null) continue;
            java.util.Iterator<String> it = sets.keys();
            while (it.hasNext()) {
                String id = it.next();
                JSONObject ex;
                try { ex = exercise(Long.parseLong(id)); } catch (Exception e) { ex = null; }
                if (ex == null || ex.optBoolean("cardio")) continue;
                int n = sets.optJSONArray(id).length();
                String p = ex.optString("primary");
                if (m.containsKey(p)) m.put(p, m.get(p) + n);
                JSONArray sec = ex.optJSONArray("secondary");
                for (int k = 0; sec != null && k < sec.length(); k++)
                    if (m.containsKey(sec.optString(k))) m.put(sec.optString(k), m.get(sec.optString(k)) + n * 0.5);
            }
        }
        for (String k : MUSCLES) m.put(k, m.get(k) / 4.0);
        return m;
    }

    // ---- body ----
    public static JSONArray body(String kind) { return Db.arr(root(), kind); }   // "weights" / "waists"

    public static void logBody(String kind, String unitKey, double v) {
        try {
            JSONArray a = body(kind);
            String today = Days.today();
            for (int i = a.length() - 1; i >= 0; i--) if (today.equals(a.optJSONObject(i).optString("date"))) a.remove(i);
            JSONObject o = new JSONObject();
            o.put("date", today);
            o.put(unitKey, v);
            a.put(o);
            save();
        } catch (Exception ignored) { }
    }

    public static List<JSONObject> sorted(JSONArray a) {
        List<JSONObject> l = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) l.add(a.optJSONObject(i));
        Collections.sort(l, new Comparator<JSONObject>() {
            @Override public int compare(JSONObject x, JSONObject y) { return x.optString("date").compareTo(y.optString("date")); }
        });
        return l;
    }

    public static double latestWeight() {
        List<JSONObject> l = sorted(body("weights"));
        return l.isEmpty() ? 0 : l.get(l.size() - 1).optDouble("kg", 0);
    }
}
