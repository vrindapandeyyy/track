package com.local.track;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class RecipesTab {
    static long openId = 0;
    static String filterTag = "";        // "" all, "★" favourites, or a tag
    static double scale = 1;

    public static void render(LinearLayout c) {
        JSONObject r = openId == 0 ? null : Recipes.byId(openId);
        if (r == null) { openId = 0; list(c); } else detail(c, r);
    }

    // ================= LIST =================
    static void list(LinearLayout c) {
        final JSONArray all = Recipes.list();
        c.addView(Ui.heading("recipes"));
        c.addView(Ui.sub(all.length() == 0 ? "your recipes, with nutrition worked out for you" : all.length() + " recipes"));

        c.addView(Ui.addField("new recipe (type a name)", new Ui.AddListener() { @Override public void add(String s) {
            JSONObject r = Recipes.create(s.toLowerCase());
            if (r != null) { openId = r.optLong("id"); scale = 1; Ui.refresh.run(); }
        } }));
        if (all.length() == 0) {
            c.addView(Ui.hint("then add ingredients by searching. measuring cups, tbsp, tsp, grams and pieces all work."));
            return;
        }

        final EditText search = Ui.field("search recipes or an ingredient (e.g. paneer)", InputType.TYPE_CLASS_TEXT);
        c.addView(search);

        Set<String> tags = new LinkedHashSet<>();
        for (int i = 0; i < all.length(); i++) {
            JSONArray t = all.optJSONObject(i).optJSONArray("tags");
            for (int k = 0; t != null && k < t.length(); k++) tags.add(t.optString(k));
        }
        List<View> pills = new ArrayList<>();
        pills.add(Ui.pill("all", filterTag.isEmpty(), new View.OnClickListener() { @Override public void onClick(View v) { filterTag = ""; Ui.refresh.run(); } }));
        pills.add(Ui.pill("★ favourites", filterTag.equals("★"), new View.OnClickListener() { @Override public void onClick(View v) { filterTag = "★"; Ui.refresh.run(); } }));
        for (final String t : tags) pills.add(Ui.pill(t, filterTag.equals(t), new View.OnClickListener() { @Override public void onClick(View v) { filterTag = t; Ui.refresh.run(); } }));
        c.addView(Ui.pillRow(pills.toArray(new View[0])));

        TextView surprise = Ui.text("what should I cook? ›", 14, Ui.ORANGE);
        surprise.setPadding(0, Ui.dp(4), 0, Ui.dp(6));
        surprise.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { surprise(); } });
        c.addView(surprise);

        final LinearLayout results = Ui.col();
        c.addView(results);
        fillList(results, "");
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int d) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int d) { fillList(results, s.toString()); }
            @Override public void afterTextChanged(Editable e) { }
        });
    }

    static void fillList(LinearLayout results, String q) {
        results.removeAllViews();
        String query = q.trim().toLowerCase();
        List<JSONObject> rs = new ArrayList<>();
        JSONArray all = Recipes.list();
        for (int i = 0; i < all.length(); i++) {
            JSONObject r = all.optJSONObject(i);
            if (filterTag.equals("★") && !r.optBoolean("fav")) continue;
            if (!filterTag.isEmpty() && !filterTag.equals("★") && !Db.has(r.optJSONArray("tags"), filterTag)) continue;
            if (!query.isEmpty()) {
                StringBuilder hay = new StringBuilder(r.optString("name"));
                JSONArray ing = r.optJSONArray("ingredients");
                for (int k = 0; ing != null && k < ing.length(); k++) hay.append(" ").append(ing.optJSONObject(k).optString("name"));
                boolean ok = true;
                for (String w : query.split("\\s+")) if (!hay.toString().toLowerCase().contains(w)) { ok = false; break; }
                if (!ok) continue;
            }
            rs.add(r);
        }
        Collections.sort(rs, new Comparator<JSONObject>() {
            @Override public int compare(JSONObject a, JSONObject b) {
                if (a.optBoolean("fav") != b.optBoolean("fav")) return a.optBoolean("fav") ? -1 : 1;
                String la = Recipes.lastCooked(a), lb = Recipes.lastCooked(b);
                if (!la.equals(lb)) return lb.compareTo(la);
                return a.optString("name").compareTo(b.optString("name"));
            }
        });
        for (JSONObject r : rs) { results.addView(row(r)); results.addView(Ui.divider()); }
        if (rs.isEmpty()) results.addView(Ui.hint("no recipes match"));
    }

    static View row(final JSONObject r) {
        LinearLayout row = Ui.row();
        row.setPadding(0, Ui.dp(10), 0, Ui.dp(10));
        JSONArray ph = r.optJSONArray("photos");
        if (ph != null && ph.length() > 0) {
            ImageView iv = new ImageView(Ui.act);
            Bitmap b = Photos.thumb(ph.optString(0), Ui.dp(56));
            if (b != null) iv.setImageBitmap(b);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(56), Ui.dp(56));
            lp.setMargins(0, 0, Ui.dp(14), 0);
            row.addView(iv, lp);
        }
        LinearLayout col = Ui.col();
        col.addView(Ui.text((r.optBoolean("fav") ? "★ " : "") + r.optString("name"), 18, Ui.SOFT));
        double[] ps = Recipes.perServing(r);
        col.addView(Ui.text("per serving ~" + Math.round(ps[0]) + " kcal · " + Math.round(ps[1]) + " g protein", 12, Ui.GREY));
        int n = Recipes.timesCooked(r);
        String last = Recipes.lastCooked(r);
        col.addView(Ui.text(n == 0 ? "not cooked yet" : "cooked " + n + "× · last " + Days.prettyShort(last), 12, Ui.DIM));
        row.addView(col, Ui.grow());
        row.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { openId = r.optLong("id"); scale = 1; Ui.refresh.run(); } });
        row.setOnLongClickListener(new View.OnLongClickListener() { @Override public boolean onLongClick(View v) { recipeOptions(r); return true; } });
        return row;
    }

    static void surprise() {
        JSONArray all = Recipes.list();
        List<JSONObject> pool = new ArrayList<>();
        for (int i = 0; i < all.length(); i++) {
            JSONObject r = all.optJSONObject(i);
            String last = Recipes.lastCooked(r);
            if (last.isEmpty() || Days.between(last, Days.today()) >= 10) pool.add(r);
        }
        if (pool.isEmpty()) for (int i = 0; i < all.length(); i++) pool.add(all.optJSONObject(i));
        if (pool.isEmpty()) return;
        // favourites twice as likely
        List<JSONObject> weighted = new ArrayList<>(pool);
        for (JSONObject r : pool) if (r.optBoolean("fav")) weighted.add(r);
        final JSONObject pick = weighted.get((int) (Math.random() * weighted.size()));
        String last = Recipes.lastCooked(pick);
        Ui.confirm("how about " + pick.optString("name") + "?" + (last.isEmpty() ? "" : "\n(last made " + Days.pretty(last) + ")"), "open it",
                new Runnable() { @Override public void run() { openId = pick.optLong("id"); scale = 1; Ui.refresh.run(); } });
    }

    static void recipeOptions(final JSONObject r) {
        Ui.choose(r.optString("name"), new String[]{r.optBoolean("fav") ? "remove from favourites" : "★ favourite", "make a variation (copy)", "delete recipe"}, new Ui.Choice() { @Override public void pick(int which) {
            if (which == 0) { set(r, "fav", !r.optBoolean("fav")); }
            else if (which == 1) { JSONObject c = Recipes.duplicate(r); if (c != null) { openId = c.optLong("id"); scale = 1; } }
            else Ui.confirm("Delete \"" + r.optString("name") + "\" and its photos?", "delete", new Runnable() { @Override public void run() {
                JSONArray ph = r.optJSONArray("photos");
                for (int i = 0; ph != null && i < ph.length(); i++) Photos.file(ph.optString(i)).delete();
                JSONArray l = Recipes.list();
                int k = Db.indexOfId(l, r.optLong("id"));
                if (k >= 0) l.remove(k);
                Recipes.save();
                openId = 0;
                Ui.refresh.run();
            } });
            Ui.refresh.run();
        } });
    }

    static void set(JSONObject r, String k, Object v) { try { r.put(k, v); } catch (Exception ignored) { } Recipes.save(); }

    // ================= DETAIL =================
    static void detail(LinearLayout c, final JSONObject r) {
        TextView back = Ui.text("‹ all recipes", 14, Ui.GREY);
        back.setPadding(0, 0, 0, Ui.dp(6));
        back.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { openId = 0; Ui.refresh.run(); } });
        c.addView(back);

        LinearLayout head = new LinearLayout(Ui.act);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = Ui.heading(r.optString("name"));
        name.setTextSize(28);
        name.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { textEdit("recipe name", r, "name", false); } });
        head.addView(name, Ui.grow());
        TextView fav = Ui.text(r.optBoolean("fav") ? "★" : "☆", 26, r.optBoolean("fav") ? Ui.ORANGE : Ui.DIM);
        fav.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { set(r, "fav", !r.optBoolean("fav")); Ui.refresh.run(); } });
        head.addView(fav);
        c.addView(head);
        int n = Recipes.timesCooked(r);
        String mins = r.optInt("minutes") > 0 ? "~" + r.optInt("minutes") + " min · " : "";
        TextView meta = Ui.text(mins + (n == 0 ? "not cooked yet" : "cooked " + n + "× · last " + Days.prettyShort(Recipes.lastCooked(r))) + "  ·  time ✎", 13, Ui.GREY);
        meta.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { GymTab.numberDialog("how many minutes does it take?", new GymTab.Num() { @Override public void got(double n) { set(r, "minutes", (int) Math.round(n)); Ui.refresh.run(); } }); } });
        c.addView(meta);

        // ---- photos ----
        photos(c, r);

        // ---- servings & scale ----
        LinearLayout sv = Ui.row();
        sv.addView(Ui.text("makes", 16, Ui.GREY));
        TextView minus = Ui.text("   −   ", 22, Ui.GREY);
        TextView plus = Ui.text("   +   ", 22, Ui.GREY);
        minus.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { set(r, "servings", Math.max(1, r.optInt("servings", 1) - 1)); Ui.refresh.run(); } });
        plus.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { set(r, "servings", r.optInt("servings", 1) + 1); Ui.refresh.run(); } });
        sv.addView(minus);
        sv.addView(Ui.text(r.optInt("servings", 1) + " serving" + (r.optInt("servings", 1) == 1 ? "" : "s"), 18, Ui.WHITE));
        sv.addView(plus);
        c.addView(sv);

        // ---- ingredients ----
        final JSONArray ing = Db.arr(r, "ingredients");
        LinearLayout il = new LinearLayout(Ui.act);
        il.setGravity(Gravity.CENTER_VERTICAL);
        il.setPadding(0, Ui.dp(14), 0, Ui.dp(4));
        il.addView(Ui.text("INGREDIENTS", 10.5f, Ui.GREY), Ui.grow());
        for (final double s : new double[]{0.5, 1, 2, 3}) {
            TextView t = Ui.text((s == 0.5 ? "½" : Ui.fmt(s)) + "×   ", 13, s == scale ? Ui.WHITE : Ui.DIM);
            t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { scale = s; Ui.refresh.run(); } });
            il.addView(t);
        }
        c.addView(il);
        for (int i = 0; i < ing.length(); i++) {
            final int idx = i;
            final JSONObject x = ing.optJSONObject(i);
            LinearLayout row = Ui.row();
            row.setPadding(0, Ui.dp(9), 0, Ui.dp(9));
            TextView amt = Ui.text(Recipes.amountText(x, scale), 15, Ui.ORANGE);
            row.addView(amt, new LinearLayout.LayoutParams(Ui.dp(96), ViewGroup.LayoutParams.WRAP_CONTENT));
            row.addView(Ui.text(x.optString("name"), 16, Ui.SOFT), Ui.grow());
            row.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                Ing.Item it = Ing.all().get(x.optString("key"));
                if (it != null) amountDialog(r, it, idx);
            } });
            c.addView(row);
            c.addView(Ui.divider());
        }
        TextView addI = Ui.button("+ add ingredient", new View.OnClickListener() { @Override public void onClick(View v) { ingredientPicker(r); } });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, Ui.dp(10), 0, 0);
        c.addView(addI, lp);
        if (scale != 1) c.addView(Ui.text("amounts shown ×" + Ui.fmt(scale) + ". nutrition below is per serving of the original recipe.", 12, Ui.DIM));

        // ---- nutrition ----
        nutrition(c, r);

        // ---- steps, notes, tags ----
        c.addView(Ui.label("steps"));
        String steps = r.optString("steps");
        TextView st = Ui.text(steps.isEmpty() ? "tap to write the method (optional)" : steps, 15, steps.isEmpty() ? Ui.DIM : Ui.SOFT);
        st.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { textEdit("steps", r, "steps", true); } });
        c.addView(st);
        c.addView(Ui.label("notes"));
        String notes = r.optString("notes");
        TextView nt = Ui.text(notes.isEmpty() ? "tap to add notes (e.g. less salt next time)" : notes, 15, notes.isEmpty() ? Ui.DIM : Ui.SOFT);
        nt.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { textEdit("notes", r, "notes", true); } });
        c.addView(nt);
        c.addView(Ui.label("tags"));
        List<View> tp = new ArrayList<>();
        final JSONArray tags = Db.arr(r, "tags");
        for (int i = 0; i < tags.length(); i++) {
            final String t = tags.optString(i);
            tp.add(Ui.pill(t + "  ×", true, new View.OnClickListener() { @Override public void onClick(View v) { Db.toggle(tags, t, false); Recipes.save(); Ui.refresh.run(); } }));
        }
        tp.add(Ui.pill("+ tag", false, new View.OnClickListener() { @Override public void onClick(View v) { tagDialog(r); } }));
        c.addView(Ui.pillRow(tp.toArray(new View[0])));

        // ---- actions ----
        c.addView(Ui.label("done cooking?"));
        LinearLayout acts = new LinearLayout(Ui.act);
        acts.addView(Ui.button("✓ cooked it today", new View.OnClickListener() { @Override public void onClick(View v) {
            Db.toggle(Db.arr(r, "cooked"), Days.today(), true);
            Recipes.save();
            android.widget.Toast.makeText(Ui.act, "logged · cooked " + Recipes.timesCooked(r) + "×", android.widget.Toast.LENGTH_SHORT).show();
            Ui.refresh.run();
        } }), Ui.grow());
        View gap = new View(Ui.act);
        acts.addView(gap, new LinearLayout.LayoutParams(Ui.dp(10), 1));
        acts.addView(Ui.button("+ log a serving to food", new View.OnClickListener() { @Override public void onClick(View v) { logServing(r); } }), Ui.grow());
        c.addView(acts);
        LinearLayout more = new LinearLayout(Ui.act);
        more.setPadding(0, Ui.dp(14), 0, 0);
        TextView share = Ui.text("share", 14, Ui.GREY);
        share.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { share(r); } });
        TextView var = Ui.text("make a variation", 14, Ui.GREY);
        var.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { JSONObject cp = Recipes.duplicate(r); if (cp != null) { openId = cp.optLong("id"); Ui.refresh.run(); } } });
        TextView del = Ui.text("delete", 14, Ui.RED);
        del.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { recipeOptions(r); } });
        more.addView(share, Ui.grow());
        more.addView(var, Ui.grow());
        more.addView(del);
        c.addView(more);
    }

    // ---------- photos ----------
    static void photos(LinearLayout c, final JSONObject r) {
        HorizontalScrollView hs = new HorizontalScrollView(Ui.act);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setPadding(0, Ui.dp(12), 0, Ui.dp(4));
        LinearLayout strip = new LinearLayout(Ui.act);
        final JSONArray ph = Db.arr(r, "photos");
        int size = Ui.dp(ph.length() == 0 ? 0 : 120);
        for (int i = 0; i < ph.length(); i++) {
            final String nm = ph.optString(i);
            ImageView iv = new ImageView(Ui.act);
            Bitmap b = Photos.thumb(nm, Ui.dp(120));
            if (b != null) iv.setImageBitmap(b);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMargins(0, 0, Ui.dp(8), 0);
            iv.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { viewPhoto(nm); } });
            iv.setOnLongClickListener(new View.OnLongClickListener() { @Override public boolean onLongClick(View v) {
                Ui.choose("photo", new String[]{"make it the cover", "delete photo"}, new Ui.Choice() { @Override public void pick(int which) {
                    if (which == 0) Photos.makeCover(r, nm); else Photos.delete(r, nm);
                    Ui.refresh.run();
                } });
                return true;
            } });
            strip.addView(iv, lp);
        }
        TextView add = Ui.text("+\nphoto", 15, Ui.GREY);
        add.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(Ui.dp(10));
        bg.setStroke(Ui.dp(1), Ui.DIM);
        add.setBackground(bg);
        add.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { Ui.choose("add photos", new String[]{"take a photo", "choose from gallery (pick as many as you like)"}, new Ui.Choice() { @Override public void pick(int which) {
            if (which == 0) Photos.takePhoto(Ui.act, r.optLong("id")); else Photos.pick(Ui.act, r.optLong("id"));
        } }); } });
        strip.addView(add, new LinearLayout.LayoutParams(Ui.dp(ph.length() == 0 ? 90 : 80), Ui.dp(ph.length() == 0 ? 64 : 120)));
        hs.addView(strip);
        c.addView(hs);
    }

    static void viewPhoto(String nm) {
        ImageView iv = new ImageView(Ui.act);
        Bitmap b = Photos.thumb(nm, 1200);
        if (b != null) iv.setImageBitmap(b);
        iv.setAdjustViewBounds(true);
        iv.setBackgroundColor(0xFF000000);
        new AlertDialog.Builder(Ui.act).setView(iv).setPositiveButton("close", null).show();
    }

    // ---------- nutrition ----------
    static void nutrition(LinearLayout c, JSONObject r) {
        double[] ps = Recipes.perServing(r), tot = Recipes.totals(r);
        Targets t = Food.targets();
        c.addView(Ui.label("per serving"));
        LinearLayout big = new LinearLayout(Ui.act);
        String[] k = {"kcal", "protein", "carbs", "fat", "fibre"};
        String[] lb = {"kcal", "protein", "carbs", "fat", "fibre"};
        for (int i = 0; i < k.length; i++) {
            LinearLayout col = Ui.col();
            TextView v = Ui.text(String.valueOf(Math.round(ps[Food.idx(k[i])])) + (i == 0 ? "" : "g"), 20, Ui.WHITE);
            col.addView(v);
            col.addView(Ui.text(lb[i], 11, Ui.GREY));
            big.addView(col, Ui.grow());
        }
        c.addView(big);
        c.addView(Ui.text("whole recipe: ~" + Math.round(tot[0]) + " kcal · " + Math.round(tot[1]) + " g protein", 12, Ui.DIM));
        String[] mk = {"iron", "calcium", "vitc", "vitd", "b12", "magnesium", "potassium", "omega3", "zinc"};
        for (String m : mk) {
            int i = Food.idx(m);
            LinearLayout row = new LinearLayout(Ui.act);
            row.setPadding(0, Ui.dp(6), 0, 0);
            row.addView(Ui.text(Food.N_LABEL[i], 14, Ui.SOFT), Ui.grow());
            double val = ps[i];
            String pct = "";
            int col = Ui.WHITE;
            if (t != null) {
                double p = val / Food.target(t, m);
                pct = "   " + Math.round(p * 100) + "% of your day";
                col = p >= 0.3 ? Ui.GREEN : p >= 0.1 ? Ui.WHITE : Ui.GREY;
            }
            row.addView(Ui.text(Ui.fmt(Math.round(val * 10) / 10.0) + " " + Food.N_UNIT[i] + pct, 13, col));
            c.addView(row);
        }
        c.addView(Ui.text("green = a serving covers 30%+ of your daily target", 11, Ui.DIM));
    }

    // ---------- ingredient picker ----------
    static AlertDialog picker;

    static void ingredientPicker(final JSONObject r) {
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(20), Ui.dp(8), Ui.dp(20), 0);
        final EditText search = Ui.field("search: ragi, palak, sardines, ghee…", InputType.TYPE_CLASS_TEXT);
        box.addView(search);
        final LinearLayout results = Ui.col();
        ScrollView sv = new ScrollView(Ui.act);
        sv.addView(results);
        box.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(420)));
        fillIng(results, "", r);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int d) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int d) { fillIng(results, s.toString(), r); }
            @Override public void afterTextChanged(Editable e) { }
        });
        picker = new AlertDialog.Builder(Ui.act).setTitle("add ingredient").setView(box)
                .setNegativeButton("close", null)
                .setNeutralButton("not in the list?", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) { customIngredient(r, search.getText().toString().trim()); } })
                .show();
    }

    static void fillIng(LinearLayout results, String q, JSONObject r) {
        results.removeAllViews();
        if (q.trim().isEmpty()) {
            List<String> recent = recentIngredients();
            if (!recent.isEmpty()) {
                results.addView(Ui.label("you use often"));
                for (String k : recent) { Ing.Item it = Ing.all().get(k); if (it != null) results.addView(ingRow(it, r)); }
            }
            String cat = "";
            for (Ing.Item it : Ing.all().values()) {
                if (!it.cat.equals(cat)) { cat = it.cat; results.addView(Ui.label(cat)); }
                results.addView(ingRow(it, r));
            }
            return;
        }
        List<Ing.Item> found = Ing.search(q);
        for (Ing.Item it : found) results.addView(ingRow(it, r));
        if (found.isEmpty()) results.addView(Ui.text("not found. tap \"not in the list?\" to add it.", 14, Ui.GREY));
    }

    static List<String> recentIngredients() {
        java.util.Map<String, Integer> count = new java.util.HashMap<>();
        JSONArray all = Recipes.list();
        for (int i = 0; i < all.length(); i++) {
            JSONArray ing = all.optJSONObject(i).optJSONArray("ingredients");
            for (int k = 0; ing != null && k < ing.length(); k++) {
                String key = ing.optJSONObject(k).optString("key");
                count.put(key, (count.containsKey(key) ? count.get(key) : 0) + 1);
            }
        }
        final java.util.Map<String, Integer> fc = count;
        List<String> keys = new ArrayList<>(count.keySet());
        Collections.sort(keys, new Comparator<String>() {
            @Override public int compare(String a, String b) { return fc.get(b) - fc.get(a); }
        });
        return keys.subList(0, Math.min(10, keys.size()));
    }

    static View ingRow(final Ing.Item it, final JSONObject r) {
        LinearLayout row = Ui.col();
        row.setPadding(0, Ui.dp(8), 0, Ui.dp(8));
        row.addView(Ui.text(it.name, 16, Ui.WHITE));
        String sub = "per 100 g: " + Math.round(it.per100[0]) + " kcal · " + Ui.fmt(Math.round(it.per100[1] * 10) / 10.0) + " g P";
        if (!it.alias.isEmpty()) sub += " · " + it.alias;
        TextView st = Ui.text(sub, 11, Ui.GREY);
        st.setSingleLine(true);
        st.setEllipsize(android.text.TextUtils.TruncateAt.END);
        row.addView(st);
        row.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { if (picker != null) picker.dismiss(); amountDialog(r, it, -1); } });
        return row;
    }

    // ---------- amount ----------
    /** idx = -1 adds a new ingredient; otherwise edits that one. */
    static void amountDialog(final JSONObject r, final Ing.Item it, final int idx) {
        final JSONObject existing = idx >= 0 ? r.optJSONArray("ingredients").optJSONObject(idx) : null;
        final List<String> units = it.units();
        final String[] unit = {existing != null ? existing.optString("unit") : units.get(0)};
        if (!units.contains(unit[0])) units.add(unit[0]);
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(22), Ui.dp(8), Ui.dp(22), 0);
        final EditText q = Ui.field("amount", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        q.setText(existing != null ? Ui.fmt(existing.optDouble("qty")) : "1");
        q.setTextSize(24);
        final TextView preview = Ui.text("", 13, Ui.GREY);
        final List<TextView> unitViews = new ArrayList<>();
        final Runnable update = new Runnable() { @Override public void run() {
            double g = it.grams(Ui.num(q), unit[0]);
            preview.setText("= " + Math.round(g) + " g  ·  ~" + Math.round(it.per100[0] * g / 100) + " kcal · " + Ui.fmt(Math.round(it.per100[1] * g / 10) / 10.0) + " g protein");
            for (TextView tv : unitViews) tv.setTextColor(tv.getTag().equals(unit[0]) ? Ui.WHITE : Ui.DIM);
        } };
        LinearLayout ur = new LinearLayout(Ui.act);
        for (final String u : units) {
            String label = u.equals("piece") && it.pieceName != null && !it.pieceName.isEmpty() ? it.pieceName : u;
            TextView tv = Ui.text(label + "    ", 16, Ui.DIM);
            tv.setTag(u);
            tv.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { unit[0] = u; update.run(); } });
            unitViews.add(tv);
            ur.addView(tv);
        }
        HorizontalScrollView uh = new HorizontalScrollView(Ui.act);
        uh.addView(ur);
        box.addView(uh);
        box.addView(q);
        LinearLayout fr = new LinearLayout(Ui.act);
        double[] fv = {0.25, 1 / 3.0, 0.5, 0.75, 1, 1.5, 2, 3};
        for (final double f : fv) {
            TextView t = Ui.text(Ing.fraction(f) + "   ", 16, Ui.GREY);
            t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { q.setText(Ui.fmt(Math.round(f * 1000) / 1000.0)); update.run(); } });
            fr.addView(t);
        }
        HorizontalScrollView fh = new HorizontalScrollView(Ui.act);
        fh.addView(fr);
        box.addView(fh);
        box.addView(preview);
        q.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int d) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int d) { update.run(); }
            @Override public void afterTextChanged(Editable e) { }
        });
        update.run();
        AlertDialog.Builder bld = new AlertDialog.Builder(Ui.act).setTitle(it.name).setView(box)
                .setPositiveButton(idx >= 0 ? "save" : "add", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                    double qty = Ui.num(q);
                    if (qty <= 0) return;
                    if (idx >= 0) {
                        try {
                            existing.put("qty", qty);
                            existing.put("unit", unit[0]);
                            existing.put("grams", Math.round(it.grams(qty, unit[0]) * 10) / 10.0);
                        } catch (Exception ignored) { }
                        Recipes.save();
                    } else Recipes.addIngredient(r, it, qty, unit[0]);
                    Ui.refresh.run();
                } })
                .setNegativeButton("cancel", null);
        if (idx >= 0) bld.setNeutralButton("remove", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
            r.optJSONArray("ingredients").remove(idx);
            Recipes.save();
            Ui.refresh.run();
        } });
        bld.show();
    }

    // ---------- your own ingredient ----------
    static void customIngredient(final JSONObject r, String typed) {
        Ui.choose("add an ingredient" + (typed.isEmpty() ? "" : ": " + typed),
                new String[]{"it's like one in the list (copy its values)", "I have the label (values per 100 g)"}, new Ui.Choice() { @Override public void pick(int which) {
                    if (which == 0) likeIngredient(r, typed); else labelIngredient(r, typed);
                } });
    }

    static void likeIngredient(final JSONObject r, String typed) {
        final EditText name = Ui.field("name", InputType.TYPE_CLASS_TEXT);
        name.setText(typed);
        final EditText like = Ui.field("closest ingredient, e.g. foxtail millet", InputType.TYPE_CLASS_TEXT);
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(24), Ui.dp(8), Ui.dp(24), 0);
        box.addView(name);
        box.addView(like);
        new AlertDialog.Builder(Ui.act).setTitle("something like…").setView(box)
                .setPositiveButton("next", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                    final String nm = name.getText().toString().trim();
                    final List<Ing.Item> found = Ing.search(like.getText().toString());
                    if (nm.isEmpty() || found.isEmpty()) {
                        android.widget.Toast.makeText(Ui.act, "nothing matched, try another word", android.widget.Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String[] names = new String[found.size()];
                    for (int i = 0; i < names.length; i++) names[i] = found.get(i).name;
                    Ui.choose("closest to " + nm + "?", names, likePick(r, nm, found));
                } }).setNegativeButton("cancel", null).show();
    }

    static Ui.Choice likePick(final JSONObject r, final String nm, final List<Ing.Item> found) {
        return new Ui.Choice() { @Override public void pick(int which) {
            Ing.Item src = found.get(which);
            String key = Ing.addCustom(nm, src.per100, src.cup, src.piece, src.liquid);
            Ing.Item it = key == null ? null : Ing.all().get(key);
            if (it != null) amountDialog(r, it, -1);
        } };
    }

    static void labelIngredient(final JSONObject r, String typed) {
        final EditText name = Ui.field("name", InputType.TYPE_CLASS_TEXT);
        name.setText(typed);
        String[] hints = {"kcal", "protein g", "carbs g", "fat g", "fibre g (optional)", "iron mg (optional)", "calcium mg (optional)"};
        final EditText[] f = new EditText[hints.length];
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(24), Ui.dp(8), Ui.dp(24), 0);
        box.addView(Ui.text("values per 100 g, from the pack", 12, Ui.GREY));
        box.addView(name);
        for (int i = 0; i < hints.length; i++) {
            f[i] = Ui.field(hints[i], InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
            box.addView(f[i]);
        }
        final EditText cup = Ui.field("grams in 1 cup (optional)", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        box.addView(cup);
        ScrollView sv = new ScrollView(Ui.act);
        sv.addView(box);
        new AlertDialog.Builder(Ui.act).setTitle("new ingredient").setView(sv)
                .setPositiveButton("save", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                    String nm = name.getText().toString().trim();
                    if (nm.isEmpty()) return;
                    double[] per = new double[Food.N.length];
                    String[] keys = {"kcal", "protein", "carbs", "fat", "fibre", "iron", "calcium"};
                    for (int i = 0; i < keys.length; i++) per[Food.idx(keys[i])] = Ui.num(f[i]);
                    String key = Ing.addCustom(nm, per, Ui.num(cup), 0, false);
                    Ing.Item it = key == null ? null : Ing.all().get(key);
                    if (it != null) amountDialog(r, it, -1);
                } }).setNegativeButton("cancel", null).show();
    }

    // ---------- small dialogs ----------
    static void textEdit(String title, final JSONObject r, final String key, boolean multi) {
        final EditText f = new EditText(Ui.act);
        f.setText(r.optString(key));
        f.setTextColor(Ui.WHITE);
        f.setTextSize(16);
        if (multi) {
            f.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            f.setMinLines(5);
            f.setGravity(Gravity.TOP);
        } else f.setSingleLine(true);
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(22), Ui.dp(8), Ui.dp(22), 0);
        box.addView(f);
        new AlertDialog.Builder(Ui.act).setTitle(title).setView(box)
                .setPositiveButton("save", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                    String v = f.getText().toString().trim();
                    if (!multi && v.isEmpty()) return;
                    set(r, key, multi ? v : v.toLowerCase());
                    Ui.refresh.run();
                } }).setNegativeButton("cancel", null).show();
    }

    static void tagDialog(final JSONObject r) {
        final String[] common = {"breakfast", "lunch", "dinner", "snack", "high protein", "millet", "quick", "meal prep", "sweet", "+ your own…"};
        Ui.choose("tag", common, new Ui.Choice() { @Override public void pick(int which) {
            if (which == common.length - 1) {
                CycleTab.textDialog("new tag", new Ui.AddListener() { @Override public void add(String s) { Db.arr(r, "tags").put(s.toLowerCase()); Recipes.save(); Ui.refresh.run(); } });
            } else {
                JSONArray t = Db.arr(r, "tags");
                if (!Db.has(t, common[which])) t.put(common[which]);
                Recipes.save();
                Ui.refresh.run();
            }
        } });
    }

    static void logServing(final JSONObject r) {
        final double[] q = {0.5, 1, 1.5, 2};
        Ui.choose("how much did you eat?", new String[]{"half a serving", "1 serving", "1½ servings", "2 servings"}, new Ui.Choice() { @Override public void pick(int which) {
            Food.log(Days.today(), "recipe_" + r.optLong("id"), q[which], Food.mealNow());
            android.widget.Toast.makeText(Ui.act, "added to food · " + Food.mealNow(), android.widget.Toast.LENGTH_SHORT).show();
        } });
    }

    static void share(JSONObject r) {
        StringBuilder b = new StringBuilder();
        b.append(r.optString("name")).append("\n");
        b.append("makes ").append(r.optInt("servings", 1)).append(" servings\n\n");
        JSONArray ing = r.optJSONArray("ingredients");
        for (int i = 0; ing != null && i < ing.length(); i++)
            b.append("• ").append(Recipes.amountText(ing.optJSONObject(i), 1)).append(" ").append(ing.optJSONObject(i).optString("name")).append("\n");
        if (!r.optString("steps").isEmpty()) b.append("\n").append(r.optString("steps")).append("\n");
        double[] ps = Recipes.perServing(r);
        b.append("\nper serving: ~").append(Math.round(ps[0])).append(" kcal · ").append(Math.round(ps[1])).append(" g protein · ")
                .append(Math.round(ps[2])).append(" g carbs · ").append(Math.round(ps[3])).append(" g fat");
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, b.toString());
        Ui.act.startActivity(Intent.createChooser(i, "share recipe"));
    }
}
