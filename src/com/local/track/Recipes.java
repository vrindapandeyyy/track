package com.local.track;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * recipes.json = { recipes:[{id,name,servings,ingredients:[{key,name,qty,unit,grams}],steps,notes,tags:[],photos:[file],
 *                  fav,cooked:[dates],created,minutes}], customIng:[...] }
 */
public final class Recipes {
    public static JSONObject root() { return Db.get("recipes"); }
    public static void save() { Db.save("recipes"); Food.resetDb(); }
    public static JSONArray list() { return Db.arr(root(), "recipes"); }

    public static JSONObject byId(long id) { int i = Db.indexOfId(list(), id); return i < 0 ? null : list().optJSONObject(i); }

    public static JSONObject create(String name) {
        try {
            JSONObject r = new JSONObject();
            r.put("id", Db.newId());
            r.put("name", name);
            r.put("servings", 2);
            r.put("ingredients", new JSONArray());
            r.put("steps", "");
            r.put("notes", "");
            r.put("tags", new JSONArray());
            r.put("photos", new JSONArray());
            r.put("fav", false);
            r.put("cooked", new JSONArray());
            r.put("created", Days.today());
            list().put(r);
            save();
            return r;
        } catch (Exception e) { return null; }
    }

    /** Whole-recipe nutrient totals. */
    public static double[] totals(JSONObject r) {
        double[] t = new double[Food.N.length];
        JSONArray ing = r.optJSONArray("ingredients");
        for (int i = 0; ing != null && i < ing.length(); i++) {
            JSONObject x = ing.optJSONObject(i);
            Ing.Item it = Ing.all().get(x.optString("key"));
            if (it == null) continue;
            double g = x.optDouble("grams", 0);
            for (int k = 0; k < t.length; k++) t[k] += it.per100[k] * g / 100.0;
        }
        return t;
    }

    public static double[] perServing(JSONObject r) {
        double[] t = totals(r);
        int s = Math.max(1, r.optInt("servings", 1));
        for (int k = 0; k < t.length; k++) t[k] /= s;
        return t;
    }

    public static void addIngredient(JSONObject r, Ing.Item it, double qty, String unit) {
        try {
            JSONObject x = new JSONObject();
            x.put("key", it.key);
            x.put("name", it.name);
            x.put("qty", qty);
            x.put("unit", unit);
            x.put("grams", Math.round(it.grams(qty, unit) * 10) / 10.0);
            Db.arr(r, "ingredients").put(x);
            save();
        } catch (Exception ignored) { }
    }

    public static String amountText(JSONObject x, double scale) {
        double q = x.optDouble("qty") * scale;
        String u = x.optString("unit");
        Ing.Item it = Ing.all().get(x.optString("key"));
        if (u.equals("piece")) {
            String pn = it != null && it.pieceName != null && !it.pieceName.isEmpty() ? it.pieceName : "piece";
            return Ing.fraction(q) + " " + pn;
        }
        if (u.equals("g") || u.equals("ml")) return Ui.fmt(Math.round(q)) + " " + u;
        return Ing.fraction(q) + " " + u;
    }

    public static String lastCooked(JSONObject r) {
        JSONArray c = r.optJSONArray("cooked");
        String last = "";
        for (int i = 0; c != null && i < c.length(); i++) if (c.optString(i).compareTo(last) > 0) last = c.optString(i);
        return last;
    }

    public static int timesCooked(JSONObject r) { JSONArray c = r.optJSONArray("cooked"); return c == null ? 0 : c.length(); }

    /** Copy for a variation ("make it with ragi instead"). Photos aren't copied. */
    public static JSONObject duplicate(JSONObject r) {
        try {
            JSONObject c = new JSONObject(r.toString());
            c.put("id", Db.newId());
            c.put("name", r.optString("name") + " (variation)");
            c.put("photos", new JSONArray());
            c.put("cooked", new JSONArray());
            c.put("created", Days.today());
            list().put(c);
            save();
            return c;
        } catch (Exception e) { return null; }
    }
}
