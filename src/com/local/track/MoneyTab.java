package com.local.track;

import android.app.AlertDialog;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** money.json = { plans:{ "2026-12":[{name,amount}] }, spent:[{id,date,amount,cat,note}] } */
public final class MoneyTab {
    static int sub = 1;                      // 0 plan, 1 spent
    static String month = Days.month(Days.today());
    static final String[] STARTER = {"mess", "rent / hostel", "recharge", "gym", "transport", "food outside", "fun", "shopping", "savings"};

    static JSONObject root() { return Db.get("money"); }
    static void save() { Db.save("money"); }
    static JSONArray spent() { return Db.arr(root(), "spent"); }

    /** This month's plan; copied from the most recent earlier month if it doesn't exist yet. */
    static JSONArray plan(String m) {
        JSONObject plans = Db.obj(root(), "plans");
        JSONArray p = plans.optJSONArray(m);
        if (p != null) return p;
        String best = null;
        Iterator<String> it = plans.keys();
        while (it.hasNext()) { String k = it.next(); if (k.compareTo(m) < 0 && (best == null || k.compareTo(best) > 0)) best = k; }
        JSONArray copy = new JSONArray();
        if (best != null) try { copy = new JSONArray(plans.optJSONArray(best).toString()); } catch (Exception ignored) { }
        if (m.compareTo(Days.month(Days.today())) <= 0 || best != null) {
            try { plans.put(m, copy); } catch (Exception ignored) { }
        }
        return copy;
    }

    static double planned(String m) { double t = 0; JSONArray p = plan(m); for (int i = 0; i < p.length(); i++) t += p.optJSONObject(i).optDouble("amount"); return t; }

    static List<JSONObject> spentIn(String m) {
        List<JSONObject> l = new ArrayList<>();
        JSONArray s = spent();
        for (int i = 0; i < s.length(); i++) if (s.optJSONObject(i).optString("date").startsWith(m)) l.add(s.optJSONObject(i));
        return l;
    }

    public static double leftThisMonth() {
        String m = Days.month(Days.today());
        double sp = 0;
        for (JSONObject o : spentIn(m)) sp += o.optDouble("amount");
        return planned(m) - sp;
    }

    static String monthName(String m) {
        try { return new SimpleDateFormat("MMMM yyyy", Locale.US).format(new SimpleDateFormat("yyyy-MM", Locale.US).parse(m)).toLowerCase(); }
        catch (Exception e) { return m; }
    }

    static String shiftMonth(String m, int d) {
        int y = Integer.parseInt(m.substring(0, 4)), mo = Integer.parseInt(m.substring(5, 7)) - 1 + d;
        while (mo < 0) { mo += 12; y--; } while (mo > 11) { mo -= 12; y++; }
        return String.format(Locale.US, "%04d-%02d", y, mo + 1);
    }

    public static void render(LinearLayout c) {
        c.addView(Ui.heading("money"));
        LinearLayout mr = Ui.row();
        mr.setPadding(0, 0, 0, Ui.dp(6));
        TextView prev = Ui.text("‹   ", 22, Ui.GREY);
        prev.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { month = shiftMonth(month, -1); Ui.refresh.run(); } });
        TextView next = Ui.text("   ›", 22, Ui.GREY);
        next.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { month = shiftMonth(month, 1); Ui.refresh.run(); } });
        mr.addView(prev);
        mr.addView(Ui.text(monthName(month), 18, Ui.WHITE));
        mr.addView(next);
        c.addView(mr);
        c.addView(Ui.pillRow(
                Ui.pill("plan", sub == 0, new View.OnClickListener() { @Override public void onClick(View v) { sub = 0; Ui.refresh.run(); } }),
                Ui.pill("spent", sub == 1, new View.OnClickListener() { @Override public void onClick(View v) { sub = 1; Ui.refresh.run(); } })));
        if (sub == 0) planView(c); else spentView(c);
    }

    // ---------- plan ----------
    static void planView(LinearLayout c) {
        final JSONArray p = plan(month);
        c.addView(Ui.sub("what you expect to spend each month. copied to the next month automatically."));
        c.addView(Ui.text("planned: " + WishTab.rs(planned(month)), 20, Ui.WHITE));
        for (int i = 0; i < p.length(); i++) {
            final JSONObject cat = p.optJSONObject(i);
            LinearLayout r = Ui.row();
            r.addView(Ui.text(cat.optString("name"), 17, Ui.SOFT), Ui.grow());
            r.addView(Ui.text(WishTab.rs(cat.optDouble("amount")), 16, Ui.WHITE));
            r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { GymTab.numberDialog(cat.optString("name") + " · monthly ₹", new GymTab.Num() { @Override public void got(double n) {
                try { cat.put("amount", n); } catch (Exception ignored) { }
                save(); Ui.refresh.run();
            } }); } });
            r.setOnLongClickListener(new View.OnLongClickListener() { @Override public boolean onLongClick(View v) {
                Ui.confirm("Remove \"" + cat.optString("name") + "\" from the plan?", "remove", new Runnable() { @Override public void run() {
                    for (int k = p.length() - 1; k >= 0; k--) if (p.optJSONObject(k) == cat) p.remove(k);
                    save(); Ui.refresh.run();
                } });
                return true;
            } });
            c.addView(r);
            c.addView(Ui.divider());
        }
        c.addView(Ui.addField("add category", new Ui.AddListener() { @Override public void add(String s) { GymTab.numberDialog(s + " · monthly ₹", new GymTab.Num() { @Override public void got(double n) { addCat(p, s, n); Ui.refresh.run(); } }); } }));
        List<View> chips = new ArrayList<>();
        for (final String s : STARTER) {
            boolean has = false;
            for (int i = 0; i < p.length(); i++) if (s.equals(p.optJSONObject(i).optString("name"))) has = true;
            if (!has) chips.add(Ui.pill("+ " + s, false, new View.OnClickListener() { @Override public void onClick(View v) { GymTab.numberDialog(s + " · monthly ₹", new GymTab.Num() { @Override public void got(double n) { addCat(p, s, n); Ui.refresh.run(); } }); } }));
        }
        if (!chips.isEmpty()) { c.addView(Ui.label("quick add")); c.addView(Ui.pillRow(chips.toArray(new View[0]))); }
        c.addView(Ui.hint("tap to change an amount · hold to remove"));
    }

    static void addCat(JSONArray p, String name, double amount) {
        try { JSONObject o = new JSONObject(); o.put("name", name.toLowerCase()); o.put("amount", amount); p.put(o); } catch (Exception ignored) { }
        save();
    }

    // ---------- spent ----------
    static void spentView(LinearLayout c) {
        List<JSONObject> list = spentIn(month);
        final JSONArray p = plan(month);
        double total = 0;
        Map<String, Double> byCat = new LinkedHashMap<>();
        for (int i = 0; i < p.length(); i++) byCat.put(p.optJSONObject(i).optString("name"), 0.0);
        for (JSONObject o : list) {
            total += o.optDouble("amount");
            String k = o.optString("cat", "other");
            byCat.put(k, (byCat.containsKey(k) ? byCat.get(k) : 0) + o.optDouble("amount"));
        }
        double planned = planned(month);
        LinearLayout top = new LinearLayout(Ui.act);
        top.setGravity(Gravity.BOTTOM);
        LinearLayout l = Ui.col();
        TextView big = Ui.text(planned > 0 ? WishTab.rs(planned - total) : WishTab.rs(total), 40, planned > 0 && total > planned ? Ui.RED : Ui.WHITE);
        big.setTypeface(android.graphics.Typeface.create("sans-serif-thin", android.graphics.Typeface.NORMAL));
        l.addView(big);
        l.addView(Ui.text(planned > 0 ? (total > planned ? "over the plan" : "left of " + WishTab.rs(planned) + " planned") : "spent · set a plan to see what's left", 13, Ui.GREY));
        top.addView(l, Ui.grow());
        if (planned > 0) {
            TextView sp = Ui.text("spent\n" + WishTab.rs(total), 14, Ui.GREY);
            sp.setGravity(Gravity.END);
            top.addView(sp);
        }
        c.addView(top);
        if (planned > 0) c.addView(Ui.bar(total / planned, total > planned ? Ui.RED : Ui.WHITE));

        TextView add = Ui.button("+ spent", new View.OnClickListener() { @Override public void onClick(View v) { spendDialog(p); } });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, Ui.dp(14), 0, 0);
        c.addView(add, lp);

        if (!byCat.isEmpty()) {
            c.addView(Ui.label("planned vs spent"));
            for (Map.Entry<String, Double> en : byCat.entrySet()) {
                double plan = 0;
                for (int i = 0; i < p.length(); i++) if (en.getKey().equals(p.optJSONObject(i).optString("name"))) plan = p.optJSONObject(i).optDouble("amount");
                boolean over = plan > 0 && en.getValue() > plan;
                boolean sav = en.getKey().startsWith("savings");
                LinearLayout r = new LinearLayout(Ui.act);
                r.setPadding(0, Ui.dp(8), 0, 0);
                r.addView(Ui.text(en.getKey(), 14, Ui.SOFT), Ui.grow());
                r.addView(Ui.text(WishTab.rs(en.getValue()) + (plan > 0 ? " / " + WishTab.rs(plan) : ""), 14, over && !sav ? Ui.RED : sav && plan > 0 && en.getValue() >= plan ? Ui.GREEN : Ui.WHITE));
                c.addView(r);
                c.addView(Ui.bar(plan > 0 ? en.getValue() / plan : 0, over && !sav ? Ui.RED : sav ? Ui.GREEN : Ui.WHITE));
            }
        }

        if (!list.isEmpty()) {
            c.addView(Ui.label("this month · hold to delete"));
            for (int i = list.size() - 1; i >= 0; i--) {
                final JSONObject o = list.get(i);
                LinearLayout r = Ui.row();
                r.setPadding(0, Ui.dp(9), 0, Ui.dp(9));
                LinearLayout col = Ui.col();
                String note = o.optString("note");
                col.addView(Ui.text(note.isEmpty() ? o.optString("cat") : note, 16, Ui.SOFT));
                col.addView(Ui.text(Days.prettyShort(o.optString("date")) + (note.isEmpty() ? "" : " · " + o.optString("cat")), 12, Ui.DIM));
                r.addView(col, Ui.grow());
                r.addView(Ui.text(WishTab.rs(o.optDouble("amount")), 16, Ui.WHITE));
                r.setOnLongClickListener(new View.OnLongClickListener() { @Override public boolean onLongClick(View v) {
                    Ui.confirm("Delete " + WishTab.rs(o.optDouble("amount")) + " (" + o.optString("cat") + ")?", "delete", new Runnable() { @Override public void run() {
                        JSONArray s = spent();
                        for (int k = s.length() - 1; k >= 0; k--) if (s.optJSONObject(k).optLong("id") == o.optLong("id")) s.remove(k);
                        save(); Ui.refresh.run();
                    } });
                    return true;
                } });
                c.addView(r);
                c.addView(Ui.divider());
            }
        }
    }

    static void spendDialog(final JSONArray p) {
        final EditText amt = Ui.field("₹ amount", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        final EditText note = Ui.field("what? (optional, e.g. zomato)", InputType.TYPE_CLASS_TEXT);
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(24), Ui.dp(8), Ui.dp(24), 0);
        box.addView(amt);
        box.addView(note);
        new AlertDialog.Builder(Ui.act).setTitle("spent").setView(box)
                .setPositiveButton("next: category", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                    final double a = Ui.num(amt);
                    if (a <= 0) return;
                    final String nt = note.getText().toString().trim();
                    final List<String> cats = new ArrayList<>();
                    for (int i = 0; i < p.length(); i++) cats.add(p.optJSONObject(i).optString("name"));
                    if (!cats.contains("other")) cats.add("other");
                    Ui.choose(WishTab.rs(a) + " · which category?", cats.toArray(new String[0]), catPick(a, nt, cats));
                } }).setNegativeButton("cancel", null).show();
    }

    static Ui.Choice catPick(final double a, final String nt, final List<String> cats) {
        return new Ui.Choice() { @Override public void pick(int which) {
            final String cat = cats.get(which);
            addSpent(a, cat, nt);
            if (cat.startsWith("savings")) {
                final List<JSONObject> buys = WishTab.openBuys();
                if (!buys.isEmpty()) {
                    String[] names = new String[buys.size() + 1];
                    for (int i = 0; i < buys.size(); i++) names[i] = buys.get(i).optString("text");
                    names[buys.size()] = "just general savings";
                    Ui.choose("put it towards a wishlist item?", names, toWish(a, buys));
                }
            }
            Ui.refresh.run();
        } };
    }

    static Ui.Choice toWish(final double a, final List<JSONObject> buys) {
        return new Ui.Choice() { @Override public void pick(int which) {
            if (which < buys.size()) {
                WishTab.set(buys.get(which), "saved", buys.get(which).optDouble("saved", 0) + a);
                android.widget.Toast.makeText(Ui.act, WishTab.rs(a) + " added to " + buys.get(which).optString("text"), android.widget.Toast.LENGTH_SHORT).show();
            }
            Ui.refresh.run();
        } };
    }

    static void addSpent(double a, String cat, String note) {
        try {
            JSONObject o = new JSONObject();
            o.put("id", Db.newId());
            String d = month.equals(Days.month(Days.today())) ? Days.today() : month + "-01";
            o.put("date", d);
            o.put("amount", a);
            o.put("cat", cat);
            o.put("note", note);
            spent().put(o);
            save();
        } catch (Exception ignored) { }
    }
}
