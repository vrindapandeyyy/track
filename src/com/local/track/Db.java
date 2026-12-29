package com.local.track;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.HashSet;
import java.util.Set;

/** One JSON file per section (habits.json, goals.json, day.json …) in the app's private folder. */
public final class Db {
    private static Context app;
    private static final java.util.Map<String, JSONObject> cache = new java.util.HashMap<>();

    public static void init(Context c) { app = c.getApplicationContext(); }

    public static synchronized JSONObject get(String name) {
        JSONObject o = cache.get(name);
        if (o != null) return o;
        try {
            File f = new File(app.getFilesDir(), name + ".json");
            if (f.exists()) {
                byte[] b = new byte[(int) f.length()];
                FileInputStream in = new FileInputStream(f);
                int off = 0, r;
                while (off < b.length && (r = in.read(b, off, b.length - off)) > 0) off += r;
                in.close();
                o = new JSONObject(new String(b, "UTF-8"));
            }
        } catch (Exception ignored) { }
        if (o == null) o = new JSONObject();
        cache.put(name, o);
        return o;
    }

    /** Atomic save: write to .tmp then rename, so a crash can't corrupt data. */
    public static synchronized void save(String name) {
        try {
            JSONObject o = get(name);
            File dir = app.getFilesDir();
            File tmp = new File(dir, name + ".json.tmp");
            FileOutputStream out = new FileOutputStream(tmp);
            out.write(o.toString().getBytes("UTF-8"));
            out.getFD().sync();
            out.close();
            tmp.renameTo(new File(dir, name + ".json"));
        } catch (Exception ignored) { }
    }

    public static final String[] ALL = {"habits", "goals", "day", "gym", "food", "wish", "money", "cycle", "settings", "recipes"};

    /** Replace a whole section (used by restore). */
    public static synchronized void replace(String name, JSONObject o) {
        cache.put(name, o);
        save(name);
    }

    // ---- small JSON helpers ----
    public static JSONArray arr(JSONObject o, String key) {
        JSONArray a = o.optJSONArray(key);
        if (a == null) { a = new JSONArray(); try { o.put(key, a); } catch (Exception ignored) { } }
        return a;
    }

    public static JSONObject obj(JSONObject o, String key) {
        JSONObject a = o.optJSONObject(key);
        if (a == null) { a = new JSONObject(); try { o.put(key, a); } catch (Exception ignored) { } }
        return a;
    }

    public static Set<String> strSet(JSONArray a) {
        Set<String> s = new HashSet<>();
        for (int i = 0; a != null && i < a.length(); i++) s.add(a.optString(i));
        return s;
    }

    public static boolean has(JSONArray a, String v) {
        for (int i = 0; a != null && i < a.length(); i++) if (v.equals(a.optString(i))) return true;
        return false;
    }

    /** Add or remove a string value. */
    public static void toggle(JSONArray a, String v, boolean on) {
        for (int i = a.length() - 1; i >= 0; i--) if (v.equals(a.optString(i))) a.remove(i);
        if (on) a.put(v);
    }

    public static long newId() { return System.currentTimeMillis() + (long) (Math.random() * 1000); }

    public static int indexOfId(JSONArray a, long id) {
        for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i).optLong("id") == id) return i;
        return -1;
    }
}
