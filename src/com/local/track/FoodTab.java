package com.local.track;

import android.view.KeyEvent;
import android.app.AlertDialog;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class FoodTab {

    public static void render(LinearLayout c) {
        final String today = Days.today();
        c.addView(Ui.heading("food"));
        c.addView(Ui.sub("estimates, not exact · " + Days.pretty(today)));
        Targets t = Food.targets();
        c.addView(targetCard(t));

        double[] tot = Food.totals(today);
        if (t != null) {
            macro(c, "calories", tot[0], t.kcal, "kcal");
            macro(c, "protein", tot[1], t.protein, "g");
            macro(c, "carbs", tot[2], t.carbs, "g");
            macro(c, "fat", tot[3], t.fat, "g");
            macro(c, "fibre", tot[4], t.fibre, "g");
        } else {
            c.addView(Ui.text("today: ~" + Math.round(tot[0]) + " kcal · ~" + Math.round(tot[1]) + " g protein", 15, Ui.SOFT));
        }

        // add
        LinearLayout addRow = new LinearLayout(Ui.act);
        addRow.setPadding(0, Ui.dp(16), 0, Ui.dp(4));
        addRow.addView(Ui.button("+ add food · " + Food.mealNow(), new View.OnClickListener() { @Override public void onClick(View v) { openPicker(); } }), Ui.grow());
        c.addView(addRow);
        c.addView(quickChips());

        // meals
        JSONArray log = Food.day(today);
        for (String meal : Food.MEALS) {
            List<JSONObject> items = new ArrayList<>();
            double kc = 0;
            for (int i = 0; i < log.length(); i++)
                if (meal.equals(log.optJSONObject(i).optString("meal"))) { items.add(log.optJSONObject(i)); kc += log.optJSONObject(i).optJSONObject("n").optDouble("kcal"); }
            if (items.isEmpty()) continue;
            final String m = meal;
            TextView lbl = Ui.label(meal + "  ·  ~" + Math.round(kc) + " kcal");
            lbl.setOnLongClickListener(new View.OnLongClickListener() { @Override public boolean onLongClick(View v) { saveComboDialog(m); return true; } });
            c.addView(lbl);
            for (final JSONObject e : items) {
                Food.Dish d = Food.db().get(e.optString("key"));
                JSONObject n = e.optJSONObject("n");
                LinearLayout r = Ui.row();
                r.setPadding(0, Ui.dp(9), 0, Ui.dp(9));
                LinearLayout col = Ui.col();
                col.addView(Ui.text(e.optString("name"), 17, Ui.SOFT));
                col.addView(Ui.text(Food.qtyText(d, e.optDouble("qty", 1)), 12, Ui.DIM));
                r.addView(col, Ui.grow());
                boolean supp = d != null && d.supplement;
                r.addView(Ui.text(supp ? "micros" : "~" + Math.round(n.optDouble("kcal")) + " kcal · " + Ui.fmt(Math.round(n.optDouble("protein") * 2) / 2.0) + " g P", 13, Ui.GREY));
                r.setOnLongClickListener(new View.OnLongClickListener() { @Override public boolean onLongClick(View v) { entryOptions(e); return true; } });
                if (supp) r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { mbBonus(); } });
                c.addView(r);
                c.addView(Ui.divider());
            }
        }
        if (log.length() == 0) c.addView(Ui.hint("nothing logged today yet"));
        else c.addView(Ui.hint("hold a food to change or delete  ·  hold a meal name to save it as a combo"));

        // micros
        if (t != null) micros(c, t, tot);
    }

    // ---------- target card ----------
    static View targetCard(final Targets t) {
        LinearLayout card = Ui.col();
        card.setPadding(Ui.dp(14), Ui.dp(12), Ui.dp(14), Ui.dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(Ui.dp(14));
        bg.setStroke(Ui.dp(1), Ui.LINE);
        card.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, Ui.dp(12));
        card.setLayoutParams(lp);
        if (t == null) {
            card.addView(Ui.text("set up your targets", 16, Ui.WHITE));
            card.addView(Ui.text("add your weight, height, age, sex and goal in gym → body. targets are then calculated from you and your training.", 13, Ui.GREY));
            card.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { GymTab.sub = 2; Ui.goTab.go(1); } });
            return card;
        }
        card.addView(Ui.text("your targets: " + Math.round(t.kcal) + " kcal · " + Math.round(t.protein) + " g protein", 16, Ui.WHITE));
        card.addView(Ui.text("from your body + last 2 weeks of gym · updates as you train · tap to see how", 12, Ui.GREY));
        card.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            TextView tv = Ui.text(t.explain, 14, Ui.SOFT);
            tv.setPadding(Ui.dp(24), Ui.dp(12), Ui.dp(24), Ui.dp(8));
            new AlertDialog.Builder(Ui.act).setTitle("how your targets are worked out").setView(tv).setPositiveButton("close", null).show();
        } });
        return card;
    }

    static void macro(LinearLayout c, String name, double got, double target, String unit) {
        LinearLayout r = new LinearLayout(Ui.act);
        r.setPadding(0, Ui.dp(8), 0, 0);
        r.addView(Ui.text(name, 14, Ui.GREY), Ui.grow());
        r.addView(Ui.text("~" + Math.round(got) + " / " + Math.round(target) + " " + unit, 14, Ui.WHITE));
        c.addView(r);
        double f = target <= 0 ? 0 : got / target;
        c.addView(Ui.bar(f, f > 1.1 && name.equals("calories") ? Ui.ORANGE : Ui.WHITE));
    }

    // ---------- micros ----------
    static void micros(LinearLayout c, Targets t, double[] today) {
        double[] wk = Food.weekAvg();
        int days = Food.daysLoggedThisWeek();
        c.addView(Ui.label("micros · today  ·  " + (days <= 1 ? "week avg after a few days" : days + "-day avg")));
        String fl = Cycle.flow(Days.today());
        if ("medium".equals(fl) || "heavy".equals(fl))
            c.addView(Ui.text("period today: iron matters more. good picks: rajma, chana, palak, soya chunks, poha, eggs", 13, Ui.ORANGE));
        String[] keys = {"iron", "calcium", "vitc", "vitd", "b12", "magnesium", "potassium", "omega3", "zinc"};
        for (String k : keys) {
            int i = Food.idx(k);
            double tg = Food.target(t, k), up = Targets.upper(k);
            double pctWeek = tg <= 0 ? 0 : wk[i] / tg;
            String status; int col;
            if (up > 0 && today[i] > up) { status = "over safe limit"; col = Ui.RED; }
            else if (days <= 1) { status = Math.round(today[i] / tg * 100) + "%"; col = Ui.GREY; }
            else if (pctWeek < 0.7) { status = "low · " + Math.round(pctWeek * 100) + "%"; col = Ui.ORANGE; }
            else if (pctWeek < 1) { status = "ok · " + Math.round(pctWeek * 100) + "%"; col = Ui.WHITE; }
            else { status = "great · " + Math.round(pctWeek * 100) + "%"; col = Ui.GREEN; }
            LinearLayout r = new LinearLayout(Ui.act);
            r.setPadding(0, Ui.dp(7), 0, 0);
            r.addView(Ui.text(Food.N_LABEL[i], 14, Ui.SOFT), Ui.grow());
            r.addView(Ui.text(Ui.fmt(Math.round(today[i] * 10) / 10.0) + " / " + Ui.fmt(tg) + " " + Food.N_UNIT[i] + "   ", 12, Ui.DIM));
            r.addView(Ui.text(status, 13, col));
            c.addView(r);
            c.addView(Ui.bar(days <= 1 ? today[i] / tg : pctWeek, col));
        }
        c.addView(Ui.hint("targets are optimal levels where research supports it (vit C, D, magnesium, potassium, omega-3); iron, calcium, B12 and zinc follow ICMR-NIN. red = above the safe upper limit."));
    }

    // ---------- quick add chips ----------
    static View quickChips() {
        List<View> chips = new ArrayList<>();
        chips.add(Ui.pill("+ MB multivitamin", false, new View.OnClickListener() { @Override public void onClick(View v) { Food.log(Days.today(), Food.MB, 1, Food.mealNow()); Ui.refresh.run(); } }));
        JSONArray cb = Food.combos();
        for (int i = 0; i < cb.length(); i++) {
            final JSONObject combo = cb.optJSONObject(i);
            TextView p = Ui.pill("+ " + combo.optString("name"), false, new View.OnClickListener() { @Override public void onClick(View v) {
                JSONArray items = combo.optJSONArray("items");
                for (int k = 0; k < items.length(); k++)
                    Food.log(Days.today(), items.optJSONObject(k).optString("key"), items.optJSONObject(k).optDouble("qty", 1), Food.mealNow());
                Ui.refresh.run();
            } });
            p.setOnLongClickListener(new View.OnLongClickListener() { @Override public boolean onLongClick(View v) {
                Ui.confirm("Delete the combo \"" + combo.optString("name") + "\"?", "delete", new Runnable() { @Override public void run() {
                    JSONArray all = Food.combos();
                    for (int k = all.length() - 1; k >= 0; k--) if (all.optJSONObject(k) == combo) all.remove(k);
                    Food.save();
                    Ui.refresh.run();
                } });
                return true;
            } });
            chips.add(p);
        }
        int n = 0;
        for (final String key : Food.recent()) {
            if (key.equals(Food.MB) || n++ >= 6) continue;
            final Food.Dish d = Food.db().get(key);
            chips.add(Ui.pill(d.name, false, new View.OnClickListener() { @Override public void onClick(View v) { portion(d); } }));
        }
        return Ui.pillRow(chips.toArray(new View[0]));
    }

    // ---------- picker ----------
    static AlertDialog picker;

    public static void openPicker() {
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(20), Ui.dp(8), Ui.dp(20), 0);
        final EditText search = Ui.field("search: dal, beans, egg…", InputType.TYPE_CLASS_TEXT);
        box.addView(search);
        final LinearLayout results = Ui.col();
        ScrollView sv = new ScrollView(Ui.act);
        sv.addView(results);
        box.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(420)));
        fill(results, "");
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { fill(results, s.toString()); }
            @Override public void afterTextChanged(Editable e) { }
        });
        picker = new AlertDialog.Builder(Ui.act).setTitle("add · " + Food.mealNow()).setView(box)
                .setNegativeButton("close", null)
                .setNeutralButton("dish not here?", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) { notHere(search.getText().toString().trim()); } })
                .show();
    }

    static void fill(LinearLayout results, String q) {
        results.removeAllViews();
        String query = q.trim().toLowerCase();
        if (query.isEmpty()) {
            List<String> rec = Food.recent();
            if (!rec.isEmpty()) {
                results.addView(Ui.label("recent"));
                for (String k : rec) results.addView(dishRow(Food.db().get(k)));
            }
            for (Map.Entry<String, List<Food.Dish>> en : Food.byCategory().entrySet()) {
                results.addView(Ui.label(en.getKey()));
                for (Food.Dish d : en.getValue()) results.addView(dishRow(d));
            }
            return;
        }
        String[] words = query.split("\\s+");
        int n = 0;
        for (Food.Dish d : Food.db().values()) {
            String name = d.name.toLowerCase();
            boolean ok = true;
            for (String w : words) if (!name.contains(w)) { ok = false; break; }
            if (ok) { results.addView(dishRow(d)); n++; }
        }
        if (n == 0) results.addView(Ui.text("not found. tap \"dish not here?\" below to add it.", 14, Ui.GREY));
    }

    static View dishRow(final Food.Dish d) {
        LinearLayout r = Ui.col();
        r.setPadding(0, Ui.dp(8), 0, Ui.dp(8));
        r.addView(Ui.text(d.name, 16, Ui.WHITE));
        r.addView(Ui.text(perUnitText(d), 12, Ui.GREY));
        r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            if (picker != null) picker.dismiss();
            if (d.supplement) { Food.log(Days.today(), d.key, 1, Food.mealNow()); Ui.refresh.run(); }
            else portion(d);
        } });
        return r;
    }

    static String perUnitText(Food.Dish d) {
        double[] u = d.perUnit;
        if (d.supplement) return "1 " + d.unit + " · vitamins & minerals";
        StringBuilder s = new StringBuilder();
        s.append("1 ").append(d.unit).append(d.countable || d.grams <= 0 ? "" : " (" + Math.round(d.grams) + " g)")
                .append(" · ~").append(Math.round(u[0])).append(" kcal · ").append(Ui.fmt(Math.round(u[1] * 2) / 2.0)).append(" g P");
        List<String> hi = new ArrayList<>();
        if (u[1] >= 8) hi.add("protein ↑");
        if (u[4] >= 3) hi.add("fibre ↑");
        if (u[Food.idx("iron")] >= 2) hi.add("iron ↑");
        if (u[Food.idx("calcium")] >= 150) hi.add("calcium ↑");
        if (u[Food.idx("vitc")] >= 20) hi.add("vit C ↑");
        if (u[Food.idx("omega3")] >= 0.5) hi.add("omega-3 ↑");
        if (u[Food.idx("vitd")] >= 1) hi.add("vit D ↑");
        if (!hi.isEmpty()) s.append(" · ").append(android.text.TextUtils.join(" · ", hi));
        return s.toString();
    }

    // ---------- portions ----------
    static void portion(final Food.Dish d) {
        final List<String> labels = new ArrayList<>();
        final List<Double> qty = new ArrayList<>();
        if (d.countable) {
            for (int i = 1; i <= 6; i++) { labels.add(Food.qtyText(d, i) + "  · ~" + Math.round(d.perUnit[0] * i) + " kcal"); qty.add((double) i); }
            labels.add(0, "half · " + d.unit + "  · ~" + Math.round(d.perUnit[0] * 0.5) + " kcal");
            qty.add(0, 0.5);
        } else {
            double[] m = {0.5, 0.7, 1, 1.4, 2};
            String[] nm = {"half", "small", "normal", "big", "2 ×"};
            for (int i = 0; i < m.length; i++) {
                labels.add(nm[i] + " " + d.unit + "  (" + Math.round(d.grams * m[i]) + " g · ~" + Math.round(d.perUnit[0] * m[i]) + " kcal)");
                qty.add(m[i]);
            }
        }
        labels.add("other amount…");
        Ui.choose(d.name + " · how much?", labels.toArray(new String[0]), new Ui.Choice() { @Override public void pick(int which) {
            if (which == labels.size() - 1) {
                GymTab.numberDialog("how many " + d.unit + "s? (e.g. 1.5)", new GymTab.Num() { @Override public void got(double n) { Food.log(Days.today(), d.key, n, Food.mealNow()); Ui.refresh.run(); } });
                return;
            }
            Food.log(Days.today(), d.key, qty.get(which), Food.mealNow());
            Ui.refresh.run();
        } });
    }

    static void entryOptions(final JSONObject e) {
        Ui.choose(e.optString("name"), new String[]{"change amount", "move to another meal", "delete"}, new Ui.Choice() { @Override public void pick(int which) {
            if (which == 0) {
                Food.Dish d = Food.db().get(e.optString("key"));
                GymTab.numberDialog("amount in " + (d == null ? "units" : d.unit + "s"), new GymTab.Num() { @Override public void got(double n) {
                    double old = e.optDouble("qty", 1);
                    try {
                        JSONObject nu = e.optJSONObject("n");
                        for (String k : Food.N) nu.put(k, Math.round(nu.optDouble(k) / old * n * 100) / 100.0);
                        e.put("qty", n);
                    } catch (Exception ignored) { }
                    Food.save();
                    Ui.refresh.run();
                } });
            } else if (which == 1) {
                Ui.choose("move to", Food.MEALS, which2(e));
            } else {
                JSONArray a = Food.day(Days.today());
                for (int i = a.length() - 1; i >= 0; i--) if (a.optJSONObject(i).optLong("id") == e.optLong("id")) a.remove(i);
                Food.save();
                Ui.refresh.run();
            }
        } });
    }

    static Ui.Choice which2(final JSONObject e) {
        return new Ui.Choice() { @Override public void pick(int which) {
            try { e.put("meal", Food.MEALS[which]); } catch (Exception ignored) { }
            Food.save();
            Ui.refresh.run();
        } };
    }

    static void saveComboDialog(final String meal) {
        final JSONArray today = Food.day(Days.today());
        final JSONArray items = new JSONArray();
        for (int i = 0; i < today.length(); i++) if (meal.equals(today.optJSONObject(i).optString("meal"))) items.put(today.optJSONObject(i));
        final EditText f = Ui.field("name, e.g. mess lunch (wed)", InputType.TYPE_CLASS_TEXT);
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(24), Ui.dp(8), Ui.dp(24), 0);
        box.addView(Ui.text("save today's " + meal + " (" + items.length() + " items) as a one-tap combo", 13, Ui.GREY));
        box.addView(f);
        new AlertDialog.Builder(Ui.act).setTitle("save combo").setView(box)
                .setPositiveButton("save", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                    String n = f.getText().toString().trim();
                    if (n.isEmpty()) n = meal;
                    Food.saveCombo(n.toLowerCase(), items);
                    Ui.refresh.run();
                } }).setNegativeButton("cancel", null).show();
    }

    static void notHere(final String typed) {
        Ui.choose("add a dish" + (typed.isEmpty() ? "" : ": " + typed), new String[]{"it's like a dish in the list", "I know its calories & protein"}, new Ui.Choice() { @Override public void pick(int which) {
            if (which == 0) likeFlow(typed);
            else customFlow(typed);
        } });
    }

    static void likeFlow(final String typed) {
        final EditText name = Ui.field("dish name", InputType.TYPE_CLASS_TEXT);
        name.setText(typed);
        final EditText like = Ui.field("closest dish, e.g. mixed veg", InputType.TYPE_CLASS_TEXT);
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(24), Ui.dp(8), Ui.dp(24), 0);
        box.addView(name);
        box.addView(like);
        new AlertDialog.Builder(Ui.act).setTitle("something like…").setView(box)
                .setPositiveButton("next", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                    final String nm = name.getText().toString().trim();
                    String q = like.getText().toString().trim().toLowerCase();
                    final List<Food.Dish> matches = new ArrayList<>();
                    for (Food.Dish x : Food.db().values()) if (!x.supplement && x.name.toLowerCase().contains(q)) matches.add(x);
                    if (nm.isEmpty() || matches.isEmpty()) {
                        android.widget.Toast.makeText(Ui.act, "no matching dish, try another word", android.widget.Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String[] names = new String[matches.size()];
                    for (int i = 0; i < names.length; i++) names[i] = matches.get(i).name;
                    Ui.choose("closest to " + nm + "?", names, likePick(nm, matches));
                } }).setNegativeButton("cancel", null).show();
    }

    static Ui.Choice likePick(final String nm, final List<Food.Dish> matches) {
        return new Ui.Choice() { @Override public void pick(int which) { Food.addLike(nm, matches.get(which).key); Ui.refresh.run(); } };
    }

    static void customFlow(String typed) {
        final EditText name = Ui.field("dish name", InputType.TYPE_CLASS_TEXT);
        name.setText(typed);
        final EditText unit = Ui.field("portion, e.g. bowl, piece, pack", InputType.TYPE_CLASS_TEXT);
        final EditText kcal = Ui.field("kcal per portion", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        final EditText p = Ui.field("protein g", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        final EditText cb = Ui.field("carbs g (optional)", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        final EditText f = Ui.field("fat g (optional)", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(24), Ui.dp(8), Ui.dp(24), 0);
        for (EditText e : new EditText[]{name, unit, kcal, p, cb, f}) box.addView(e);
        ScrollView sv = new ScrollView(Ui.act);
        sv.addView(box);
        new AlertDialog.Builder(Ui.act).setTitle("new dish").setView(sv)
                .setPositiveButton("save", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                    String nm = name.getText().toString().trim();
                    if (nm.isEmpty()) return;
                    String u = unit.getText().toString().trim();
                    Food.addCustom(nm, u.isEmpty() ? "portion" : u, Ui.num(kcal), Ui.num(p), Ui.num(cb), Ui.num(f), true);
                    Ui.refresh.run();
                } }).setNegativeButton("cancel", null).show();
    }

    static void mbBonus() {
        TextView tv = Ui.text("counted towards your targets: iron 19 mg, calcium 100 mg, vitamin C 65 mg, B12 2.2 mcg, vitamin D 15 mcg, magnesium 25.2 mg, potassium 50 mg, zinc 13.2 mg.\n\nBONUS (on the label, not counted):\n" + Food.MB_BONUS, 14, Ui.SOFT);
        tv.setPadding(Ui.dp(24), Ui.dp(12), Ui.dp(24), Ui.dp(8));
        ScrollView sv = new ScrollView(Ui.act);
        sv.addView(tv);
        new AlertDialog.Builder(Ui.act).setTitle("MB multivitamin").setView(sv).setPositiveButton("close", null).show();
    }
}
