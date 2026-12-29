package com.local.track;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Ingredient list: built-in + your own (stored in recipes.json "customIng"). Values per 100 g. */
public final class Ing {
    public static final class Item {
        public String key, name, cat, alias;
        public double[] per100 = new double[Food.N.length];
        public double cup, tbsp, tsp, piece;
        public String pieceName;
        public boolean liquid, custom;

        /** grams for an amount in a unit ("g", "ml", "cup", "tbsp", "tsp", "piece") */
        public double grams(double qty, String unit) {
            switch (unit) {
                case "cup": return qty * (cup > 0 ? cup : 120);
                case "tbsp": return qty * (tbsp > 0 ? tbsp : 15);
                case "tsp": return qty * (tsp > 0 ? tsp : 5);
                case "piece": return qty * (piece > 0 ? piece : 50);
                case "kg": return qty * 1000;
                default: return qty;                     // g or ml (≈ g)
            }
        }

        public List<String> units() {
            List<String> u = new ArrayList<>();
            if (piece > 0) u.add("piece");
            if (cup > 0) u.add("cup");
            if (tbsp > 0) u.add("tbsp");
            if (tsp > 0) u.add("tsp");
            u.add(liquid ? "ml" : "g");
            return u;
        }
    }

    private static Map<String, Item> all;

    public static Map<String, Item> all() {
        if (all != null) return all;
        all = new LinkedHashMap<>();
        for (String row : IngData.ROWS) {
            String[] p = row.split("\\|", -1);
            Item it = new Item();
            it.key = p[0]; it.name = p[1]; it.cat = p[2]; it.alias = p[3];
            String[] v = p[4].split(",");
            for (int i = 0; i < Food.N.length; i++) it.per100[i] = Double.parseDouble(v[i]);
            it.cup = Double.parseDouble(p[5]); it.tbsp = Double.parseDouble(p[6]); it.tsp = Double.parseDouble(p[7]);
            it.piece = Double.parseDouble(p[8]); it.pieceName = p[9]; it.liquid = p[10].equals("1");
            all.put(it.key, it);
        }
        JSONArray c = Db.arr(Recipes.root(), "customIng");
        for (int i = 0; i < c.length(); i++) {
            JSONObject o = c.optJSONObject(i);
            Item it = new Item();
            it.key = o.optString("key"); it.name = o.optString("name"); it.cat = "my ingredients"; it.alias = ""; it.custom = true;
            JSONObject n = o.optJSONObject("n");
            for (int k = 0; k < Food.N.length; k++) it.per100[k] = n == null ? 0 : n.optDouble(Food.N[k], 0);
            it.cup = o.optDouble("cup", 0); it.tbsp = o.optDouble("tbsp", 0); it.tsp = o.optDouble("tsp", 0);
            it.piece = o.optDouble("piece", 0); it.pieceName = o.optString("pieceName", "piece"); it.liquid = o.optBoolean("liquid");
            all.put(it.key, it);
        }
        return all;
    }

    public static void reset() { all = null; }

    public static List<Item> search(String q) {
        List<Item> out = new ArrayList<>();
        String[] words = q.trim().toLowerCase().split("\\s+");
        for (Item it : all().values()) {
            String hay = (it.name + " " + it.alias).toLowerCase();
            boolean ok = true;
            for (String w : words) if (!w.isEmpty() && !hay.contains(w)) { ok = false; break; }
            if (ok) out.add(it);
        }
        return out;
    }

    /** Your own ingredient: values per 100 g (from the pack label). */
    public static String addCustom(String name, double[] per100, double cup, double piece, boolean liquid) {
        try {
            JSONObject o = new JSONObject();
            String key = "ing_" + Db.newId();
            o.put("key", key);
            o.put("name", name.toLowerCase());
            JSONObject n = new JSONObject();
            for (int i = 0; i < Food.N.length; i++) n.put(Food.N[i], per100[i]);
            o.put("n", n);
            o.put("cup", cup);
            o.put("tbsp", cup > 0 ? cup / 16 : 15);
            o.put("tsp", cup > 0 ? cup / 48 : 5);
            o.put("piece", piece);
            o.put("pieceName", "piece");
            o.put("liquid", liquid);
            Db.arr(Recipes.root(), "customIng").put(o);
            Recipes.save();
            reset();
            return key;
        } catch (Exception e) { return null; }
    }

    public static String fraction(double q) {
        double[] v = {0.25, 1 / 3.0, 0.5, 2 / 3.0, 0.75};
        String[] s = {"¼", "⅓", "½", "⅔", "¾"};
        int whole = (int) Math.floor(q + 1e-9);
        double rest = q - whole;
        for (int i = 0; i < v.length; i++)
            if (Math.abs(rest - v[i]) < 0.02) return (whole > 0 ? whole + " " : "") + s[i];
        return Ui.fmt(Math.round(q * 100) / 100.0);
    }
}
