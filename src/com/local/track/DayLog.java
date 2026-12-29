package com.local.track;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** day.json = { water:{date:n}, waterTarget:8, sleeps:[{bed,wake}], sleepingSince:"", diary:{date:text} } */
public final class DayLog {
    public static JSONObject root() { return Db.get("day"); }
    public static void save() { Db.save("day"); }

    // ---- water ----
    public static int water(String day) { return Db.obj(root(), "water").optInt(day, 0); }
    public static int waterTarget() { return root().optInt("waterTarget", 8); }
    public static void setWater(String day, int n) {
        try { Db.obj(root(), "water").put(day, Math.max(0, n)); save(); } catch (Exception ignored) { }
    }
    public static void setWaterTarget(int n) { try { root().put("waterTarget", Math.max(1, Math.min(20, n))); save(); } catch (Exception ignored) { } }

    // ---- sleep ----  times stored as "yyyy-MM-dd HH:mm"
    static final SimpleDateFormat F = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);

    public static String now() { return F.format(new Date()); }
    public static String sleepingSince() { return root().optString("sleepingSince", ""); }

    public static void goToBed() { try { root().put("sleepingSince", now()); save(); } catch (Exception ignored) { } }

    public static void wokeUp() { addSleep(sleepingSince(), now()); try { root().put("sleepingSince", ""); save(); } catch (Exception ignored) { } }

    public static void cancelBed() { try { root().put("sleepingSince", ""); save(); } catch (Exception ignored) { } }

    public static void addSleep(String bed, String wake) {
        if (bed.isEmpty() || minutes(bed, wake) <= 0 || minutes(bed, wake) > 20 * 60) return;
        try {
            JSONObject s = new JSONObject();
            s.put("bed", bed);
            s.put("wake", wake);
            Db.arr(root(), "sleeps").put(s);
            save();
        } catch (Exception ignored) { }
    }

    public static JSONArray sleeps() { return Db.arr(root(), "sleeps"); }

    public static int minutes(String a, String b) {
        try { return (int) ((F.parse(b).getTime() - F.parse(a).getTime()) / 60000); } catch (Exception e) { return 0; }
    }

    public static JSONObject lastSleep() {
        JSONArray a = sleeps();
        return a.length() == 0 ? null : a.optJSONObject(a.length() - 1);
    }

    /** Average minutes over sleeps whose wake-up falls in the last n days. */
    public static int avgSleep(int nDays) {
        String from = Days.shift(Days.today(), -nDays + 1);
        JSONArray a = sleeps();
        int total = 0, n = 0;
        for (int i = 0; i < a.length(); i++) {
            JSONObject s = a.optJSONObject(i);
            if (s.optString("wake").substring(0, 10).compareTo(from) < 0) continue;
            total += minutes(s.optString("bed"), s.optString("wake"));
            n++;
        }
        return n == 0 ? 0 : total / n;
    }

    public static String hm(int minutes) { return (minutes / 60) + "h " + (minutes % 60) + "m"; }

    /** Hours slept on the night ending on 'day' (for the heatmap). */
    public static int sleptOn(String day) {
        JSONArray a = sleeps();
        for (int i = a.length() - 1; i >= 0; i--) {
            JSONObject s = a.optJSONObject(i);
            if (s.optString("wake").startsWith(day)) return minutes(s.optString("bed"), s.optString("wake"));
        }
        return 0;
    }

    // ---- diary ----
    public static String diary(String day) { return Db.obj(root(), "diary").optString(day, ""); }
    public static void setDiary(String day, String text) {
        try {
            if (text.trim().isEmpty()) Db.obj(root(), "diary").remove(day);
            else Db.obj(root(), "diary").put(day, text.trim());
            save();
        } catch (Exception ignored) { }
    }
}
