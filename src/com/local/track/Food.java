package com.local.track;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * food.json = { log:{date:[{id,key,name,mult,qty,meal,n:{nutrients}}]}, combos:[{name,items:[{key,mult}]}],
 *               custom:[{key,name,unit,grams,count,n per unit}], recent:[keys] }
 */
public final class Food {
    public static final String[] N = {"kcal", "protein", "carbs", "fat", "fibre", "iron", "calcium", "vitc", "b12", "vitd",
            "magnesium", "potassium", "omega3", "zinc"};
    public static final String[] N_LABEL = {"calories", "protein", "carbs", "fat", "fibre", "iron", "calcium", "vitamin C", "vitamin B12",
            "vitamin D", "magnesium", "potassium", "omega-3", "zinc"};
    public static final String[] N_UNIT = {"kcal", "g", "g", "g", "g", "mg", "mg", "mg", "mcg", "mcg", "mg", "mg", "g", "mg"};
    public static final String[] MEALS = {"breakfast", "lunch", "snacks", "dinner"};

    public static final String MB = "mb_multivitamin";

    /** A dish: nutrients are PER UNIT (already scaled from per-100 g). */
    public static final class Dish {
        public String key, name, cat, unit;
        public double grams;
        public boolean countable, supplement, custom;
        public double[] perUnit = new double[N.length];
    }

    private static Map<String, Dish> db;

    public static Map<String, Dish> db() {
        if (db != null) return db;
        db = new LinkedHashMap<>();
        for (String row : FoodData.ROWS) {
            String[] p = row.split("\\|");
            Dish d = new Dish();
            d.key = p[0]; d.name = p[1]; d.cat = p[2]; d.unit = p[3];
            d.grams = Double.parseDouble(p[4]);
            d.countable = p[5].equals("1");
            String[] v = p[6].split(",");
            for (int i = 0; i < N.length; i++) d.perUnit[i] = Double.parseDouble(v[i]) * d.grams / 100.0;
            db.put(d.key, d);
        }
        // MB multivitamin (values per tablet, from the label)
        Dish mb = new Dish();
        mb.key = MB; mb.name = "MB multivitamin"; mb.cat = "supplements"; mb.unit = "tablet"; mb.grams = 1.35;
        mb.countable = true; mb.supplement = true;
        double[] m = new double[N.length];
        m[idx("iron")] = 19; m[idx("calcium")] = 100; m[idx("vitc")] = 65; m[idx("b12")] = 2.2; m[idx("vitd")] = 15;
        m[idx("magnesium")] = 25.2; m[idx("potassium")] = 50; m[idx("zinc")] = 13.2;
        mb.perUnit = m;
        db.put(MB, mb);
        // your recipes: one serving each
        org.json.JSONArray rs = Recipes.list();
        for (int i = 0; i < rs.length(); i++) {
            org.json.JSONObject r = rs.optJSONObject(i);
            Dish d = new Dish();
            d.key = "recipe_" + r.optLong("id"); d.name = r.optString("name"); d.cat = "my recipes"; d.unit = "serving";
            d.grams = 0; d.countable = true; d.custom = true;
            d.perUnit = Recipes.perServing(r);
            db.put(d.key, d);
        }
        // custom dishes
        JSONArray c = Db.arr(root(), "custom");
        for (int i = 0; i < c.length(); i++) {
            JSONObject o = c.optJSONObject(i);
            Dish d = new Dish();
            d.key = o.optString("key"); d.name = o.optString("name"); d.cat = "my dishes"; d.unit = o.optString("unit", "portion");
            d.grams = o.optDouble("grams", 100); d.countable = o.optBoolean("count"); d.custom = true;
            JSONObject n = o.optJSONObject("n");
            for (int k = 0; k < N.length; k++) d.perUnit[k] = n == null ? 0 : n.optDouble(N[k], 0);
            db.put(d.key, d);
        }
        return db;
    }

    public static void resetDb() { db = null; }

    public static int idx(String n) { for (int i = 0; i < N.length; i++) if (N[i].equals(n)) return i; return -1; }

    /** Everything else on the MB label that isn't counted towards targets. */
    public static final String MB_BONUS =
            "vitamins: A 840 mcg · B1 1.4 mg · B2 1.9 mg · B3 11 mg · B5 5 mg · B6 1.9 mg · biotin 40 mcg · folic acid 129.4 mcg · E 10 mg · K1 55 mcg\n"
            + "minerals: phosphorus 69 mg · manganese 4 mg · copper 1.7 mg · chromium 50 mcg · iodine 140 mcg · molybdenum 45 mcg · selenium 40 mcg\n"
            + "amino acids: leucine 50 · isoleucine 25 · valine 25 · glutamine 25 · lysine 25 mg\n"
            + "antioxidants: lycopene 250 mcg · ginseng 27 mg · beet root 10 mg · grape seed 10 mg · citrus bioflavonoids 10 mg\n"
            + "probiotics: 1 billion CFU (10 strains) · FOS 2.5 mg\n"
            + "enzymes: papain 5 · lipase 5 · amylase 5 mg\n"
            + "metabolism: black pepper 5 mg · ginger 5 mg";

    // ---------- storage ----------
    public static JSONObject root() { return Db.get("food"); }
    public static void save() { Db.save("food"); }
    public static JSONArray day(String date) { return Db.arr(Db.obj(root(), "log"), date); }

    public static String mealNow() {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        return h < 11 ? "breakfast" : h < 16 ? "lunch" : h < 19 ? "snacks" : "dinner";
    }

    /** qty = how many units (e.g. 2 chapati, 1.4 katori). */
    public static void log(String date, String key, double qty, String meal) {
        Dish d = db().get(key);
        if (d == null) return;
        try {
            JSONObject e = new JSONObject();
            e.put("id", Db.newId());
            e.put("key", key);
            e.put("name", d.name);
            e.put("qty", qty);
            e.put("meal", meal);
            JSONObject n = new JSONObject();
            for (int i = 0; i < N.length; i++) n.put(N[i], Math.round(d.perUnit[i] * qty * 100) / 100.0);
            e.put("n", n);
            day(date).put(e);
            JSONArray rec = Db.arr(root(), "recent");
            Db.toggle(rec, key, false);
            rec.put(key);
            while (rec.length() > 12) rec.remove(0);
            save();
        } catch (Exception ignored) { }
    }

    public static String qtyText(Dish d, double qty) {
        if (d == null) return Ui.fmt(qty);
        if (d.countable) {
            if (d.unit.startsWith("portion") || d.unit.startsWith("handful") || d.unit.startsWith("tbsp") || d.unit.startsWith("scoop")
                    || d.unit.startsWith("pack") || d.unit.startsWith("bar") || d.unit.contains("("))
                return Ui.fmt(qty) + " × " + d.unit;
            return Ui.fmt(qty) + " " + d.unit + (qty == 1 || d.unit.endsWith("s") ? "" : "s");
        }
        String size = qty <= 0.55 ? "half " : qty <= 0.8 ? "small " : qty <= 1.1 ? "" : qty <= 1.5 ? "big " : Ui.fmt(qty) + " × ";
        return size + d.unit;
    }

    public static double[] totals(String date) {
        double[] t = new double[N.length];
        JSONArray a = day(date);
        for (int i = 0; i < a.length(); i++) {
            JSONObject n = a.optJSONObject(i).optJSONObject("n");
            for (int k = 0; n != null && k < N.length; k++) t[k] += n.optDouble(N[k], 0);
        }
        return t;
    }

    /** Average per day over the last 7 days that have any food logged. */
    public static double[] weekAvg() {
        double[] s = new double[N.length];
        int days = 0;
        String d = Days.today();
        for (int i = 0; i < 7; i++, d = Days.shift(d, -1)) {
            if (day(d).length() == 0) continue;
            double[] t = totals(d);
            for (int k = 0; k < N.length; k++) s[k] += t[k];
            days++;
        }
        for (int k = 0; k < N.length; k++) s[k] = days == 0 ? 0 : s[k] / days;
        return s;
    }

    public static int daysLoggedThisWeek() {
        int n = 0; String d = Days.today();
        for (int i = 0; i < 7; i++, d = Days.shift(d, -1)) if (day(d).length() > 0) n++;
        return n;
    }

    public static List<String> recent() {
        List<String> out = new ArrayList<>();
        JSONArray r = Db.arr(root(), "recent");
        for (int i = r.length() - 1; i >= 0; i--) if (db().containsKey(r.optString(i))) out.add(r.optString(i));
        return out;
    }

    // ---------- targets ----------
    /** Null if the profile isn't filled in yet. */
    public static Targets targets() {
        JSONObject p = Gym.profile();
        double kg = Gym.latestWeight();
        if (kg <= 0 || !p.has("height") || !p.has("age") || !p.has("sex")) return null;
        // last 14 days of training
        String from = Days.shift(Days.today(), -13);
        int sessions = 0; double inten = 0; int rated = 0; double cardio = 0, sets = 0;
        JSONArray s = Gym.sessions();
        for (int i = 0; i < s.length(); i++) {
            JSONObject o = s.optJSONObject(i);
            if (o.optString("date").compareTo(from) < 0 || !Gym.hasWork(o)) continue;
            sessions++;
            if (o.optInt("intensity") > 0) { inten += o.optInt("intensity"); rated++; }
            JSONObject st = o.optJSONObject("sets");
            java.util.Iterator<String> it = st.keys();
            while (it.hasNext()) {
                String id = it.next();
                JSONArray a = st.optJSONArray(id);
                JSONObject ex = null;
                try { ex = Gym.exercise(Long.parseLong(id)); } catch (Exception ignored) { }
                boolean isCardio = ex != null && ex.optBoolean("cardio");
                for (int k = 0; k < a.length(); k++) {
                    if (isCardio || a.optJSONObject(k).has("min")) cardio += a.optJSONObject(k).optDouble("min", 0);
                    else sets++;
                }
            }
        }
        return Targets.compute(kg, p.optDouble("height"), p.optInt("age"), "female".equals(p.optString("sex")),
                p.optString("goal", "maintain"), sessions / 2.0, rated == 0 ? 0 : inten / rated, cardio / 2.0, sets / 2.0);
    }

    public static double target(Targets t, String n) {
        switch (n) {
            case "kcal": return t.kcal; case "protein": return t.protein; case "carbs": return t.carbs; case "fat": return t.fat;
            case "fibre": return t.fibre; case "iron": return t.iron; case "calcium": return t.calcium; case "vitc": return t.vitc;
            case "b12": return t.b12; case "vitd": return t.vitd; case "magnesium": return t.magnesium; case "potassium": return t.potassium;
            case "omega3": return t.omega3; case "zinc": return t.zinc;
        }
        return 0;
    }

    // ---------- combos & custom ----------
    public static JSONArray combos() { return Db.arr(root(), "combos"); }

    public static void saveCombo(String name, JSONArray entries) {
        try {
            JSONObject c = new JSONObject();
            c.put("name", name);
            JSONArray items = new JSONArray();
            for (int i = 0; i < entries.length(); i++) {
                JSONObject it = new JSONObject();
                it.put("key", entries.optJSONObject(i).optString("key"));
                it.put("qty", entries.optJSONObject(i).optDouble("qty", 1));
                items.put(it);
            }
            c.put("items", items);
            combos().put(c);
            save();
        } catch (Exception ignored) { }
    }

    public static void addCustom(String name, String unit, double kcal, double protein, double carbs, double fat, boolean countable) {
        try {
            JSONObject o = new JSONObject();
            o.put("key", "custom_" + Db.newId());
            o.put("name", name.toLowerCase());
            o.put("unit", unit);
            o.put("count", countable);
            JSONObject n = new JSONObject();
            n.put("kcal", kcal); n.put("protein", protein); n.put("carbs", carbs); n.put("fat", fat);
            o.put("n", n);
            Db.arr(root(), "custom").put(o);
            save();
            resetDb();
        } catch (Exception ignored) { }
    }

    /** Copy of a built-in dish under a new name ("something like…"). */
    public static void addLike(String name, String likeKey) {
        Dish d = db().get(likeKey);
        if (d == null) return;
        try {
            JSONObject o = new JSONObject();
            o.put("key", "custom_" + Db.newId());
            o.put("name", name.toLowerCase());
            o.put("unit", d.unit);
            o.put("grams", d.grams);
            o.put("count", d.countable);
            JSONObject n = new JSONObject();
            for (int i = 0; i < N.length; i++) n.put(N[i], d.perUnit[i]);
            o.put("n", n);
            Db.arr(root(), "custom").put(o);
            save();
            resetDb();
        } catch (Exception ignored) { }
    }

    public static Map<String, List<Dish>> byCategory() {
        Map<String, List<Dish>> m = new LinkedHashMap<>();
        for (Dish d : db().values()) {
            if (!m.containsKey(d.cat)) m.put(d.cat, new ArrayList<Dish>());
            m.get(d.cat).add(d);
        }
        return m;
    }

    public static Map<String, Double> unusedMap() { return new HashMap<>(); }
}
