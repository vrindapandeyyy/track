package com.local.track;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.ScrollView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class GymTab {
    static int sub = 0;                 // 0 workouts, 1 muscles, 2 body
    static long dayId = 0;
    static boolean chartWaist = false;

    public static void render(LinearLayout c) {
        autoMuscles();
        c.addView(Ui.heading("gym"));
        c.addView(Ui.pillRow(
                Ui.pill("workouts", sub == 0, new View.OnClickListener() { @Override public void onClick(View v) { sub = 0; Ui.refresh.run(); } }),
                Ui.pill("muscles", sub == 1, new View.OnClickListener() { @Override public void onClick(View v) { sub = 1; Ui.refresh.run(); } }),
                Ui.pill("body", sub == 2, new View.OnClickListener() { @Override public void onClick(View v) { sub = 2; Ui.refresh.run(); } })));
        if (sub == 0) workouts(c); else if (sub == 1) muscles(c); else body(c);
    }

    // ================= WORKOUTS =================
    static void workouts(LinearLayout c) {
        final String today = Days.today();
        JSONArray days = Gym.days();
        int cday = Cycle.cycleDay();
        c.addView(Ui.sub(Gym.sessionsInWeek(today) + " sessions this week" + (cday > 0 ? "  ·  cycle day " + cday : "")));

        if (dayId == 0 || Gym.day(dayId) == null) dayId = days.length() > 0 ? days.optJSONObject(0).optLong("id") : 0;
        List<View> pills = new ArrayList<>();
        for (int i = 0; i < days.length(); i++) {
            final JSONObject d = days.optJSONObject(i);
            final long id = d.optLong("id");
            TextView p = Ui.pill(d.optString("name"), id == dayId, new View.OnClickListener() { @Override public void onClick(View v) { dayId = id; Ui.refresh.run(); } });
            p.setOnLongClickListener(new View.OnLongClickListener() { @Override public boolean onLongClick(View v) { dayOptions(d); return true; } });
            pills.add(p);
        }
        pills.add(Ui.pill("+ add day", false, new View.OnClickListener() { @Override public void onClick(View v) { addDayDialog(); } }));
        c.addView(Ui.pillRow(pills.toArray(new View[0])));

        final JSONObject day = Gym.day(dayId);
        if (day == null) {
            c.addView(Ui.hint("add your first workout day, e.g. push · pull · legs, or upper · lower"));
            return;
        }

        // intensity
        final JSONObject sess = Gym.session(today, dayId, false);
        int intensity = sess == null ? 0 : sess.optInt("intensity");
        c.addView(Ui.label("how hard today?" + (intensity > 0 ? "  ·  " + intensity + "/10" : "")));
        LinearLayout ir = new LinearLayout(Ui.act);
        for (int i = 1; i <= 10; i++) {
            final int val = i;
            TextView t = Ui.text(String.valueOf(i), 17, i <= intensity ? (i >= 8 ? Ui.RED : i >= 5 ? Ui.ORANGE : Ui.WHITE) : Ui.DIM);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Ui.dp(8), 0, Ui.dp(8));
            t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                try { Gym.session(today, dayId, true).put("intensity", val); } catch (Exception ignored) { }
                Gym.save();
                Ui.refresh.run();
            } });
            ir.addView(t, Ui.grow());
        }
        c.addView(ir);

        // exercises grouped by muscle
        JSONArray ex = Db.arr(day, "exercises");
        List<String> order = new ArrayList<>();
        for (String m : Gym.MUSCLES) order.add(m);
        order.add("cardio");
        for (String g : order) {
            boolean any = false;
            for (int i = 0; i < ex.length(); i++) {
                JSONObject e = ex.optJSONObject(i);
                String p = e.optBoolean("cardio") ? "cardio" : e.optString("primary");
                if (!g.equals(p)) continue;
                if (!any) { c.addView(Ui.label(g)); any = true; }
                c.addView(exerciseRow(e, day, today));
                c.addView(Ui.divider());
            }
        }
        c.addView(Ui.addField("add exercise to " + day.optString("name"), new Ui.AddListener() { @Override public void add(String s) { addExerciseFlow(day, s); } }));
        c.addView(Ui.hint("tap an exercise to log a set  ·  hold for graph & options"));
    }

    static View exerciseRow(final JSONObject e, final JSONObject day, final String today) {
        final long id = e.optLong("id");
        final boolean cardio = e.optBoolean("cardio");
        JSONArray todaySets = Gym.sets(Gym.session(today, day.optLong("id"), false), id);
        JSONArray last = Gym.lastSets(id, today);

        LinearLayout col = Ui.col();
        col.setPadding(0, Ui.dp(11), 0, Ui.dp(11));
        LinearLayout top = new LinearLayout(Ui.act);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(Ui.text(e.optString("name"), 18, todaySets.length() > 0 ? Ui.WHITE : Ui.SOFT));
        TextView tag = Ui.text("  " + e.optString("equip"), 11, Ui.GREY);
        top.addView(tag, Ui.grow());
        double pr = Gym.prWeight(id);
        if (!cardio && pr > 0) top.addView(Ui.text("PR " + Ui.wTxt(pr), 11, Ui.DIM));
        col.addView(top);
        if (!cardio) {
            JSONArray sec = e.optJSONArray("secondary");
            StringBuilder w = new StringBuilder("works " + e.optString("primary"));
            if (sec != null && sec.length() > 0) {
                w.append(" · also ");
                for (int i = 0; i < sec.length(); i++) w.append(i > 0 ? ", " : "").append(sec.optString(i));
            }
            col.addView(Ui.text(w.toString(), 11, Ui.DIM));
        }
        if (todaySets.length() > 0) {
            TextView ts = Ui.text(Gym.setsText(todaySets, cardio) + "   ✎", 14, Ui.ORANGE);
            ts.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { editSets(e, Gym.session(today, day.optLong("id"), false)); } });
            col.addView(ts);
        }
        col.addView(Ui.text(last == null ? "first time" : "last: " + Gym.setsText(last, cardio), 12, Ui.DIM));
        String h = Gym.hint(e, today);
        if (h != null) col.addView(Ui.text(h, 12, h.startsWith("plateau") ? Ui.ORANGE : Ui.GREEN));

        col.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { logDialog(e, day, today); } });
        col.setOnLongClickListener(new View.OnLongClickListener() { @Override public boolean onLongClick(View v) { exerciseOptions(e, day, today); return true; } });
        return col;
    }

    // ---------- log a set ----------
    static void logDialog(final JSONObject e, final JSONObject day, final String today) {
        final long id = e.optLong("id"), did = day.optLong("id");
        final boolean cardio = e.optBoolean("cardio");
        final JSONArray todaySets = Gym.sets(Gym.session(today, did, false), id);
        final JSONArray last = Gym.lastSets(id, today);
        JSONObject pre = todaySets.length() > 0 ? todaySets.optJSONObject(todaySets.length() - 1)
                : (last != null && last.length() > 0 ? last.optJSONObject(0) : null);

        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(20), Ui.dp(10), Ui.dp(20), 0);
        box.addView(Ui.text("set " + (todaySets.length() + 1) + (last != null ? "   ·   last: " + Gym.setsText(last, cardio) : ""), 13, Ui.GREY));
        final EditText a, b;
        final String[] unit = {Ui.wUnit()};
        if (cardio) {
            a = Ui.field("minutes", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
            b = Ui.field("level, e.g. incline 10 · speed 5", InputType.TYPE_CLASS_TEXT);
            if (pre != null) { a.setText(Ui.fmt(pre.optDouble("min", 0))); b.setText(pre.optString("level")); }
            box.addView(stepper(a, 5, "min"));
            box.addView(b);
        } else {
            a = Ui.field("weight", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
            b = Ui.field("reps", InputType.TYPE_CLASS_NUMBER);
            boolean bw = "bodyweight".equals(e.optString("equip"));
            a.setText(pre != null ? Ui.fmt(Math.round(Ui.w(pre.optDouble("w", 0)) * 2) / 2.0) : (bw ? "0" : ""));
            if (pre != null) b.setText(String.valueOf(pre.optInt("r")));
            if (!bw) {
                box.addView(unitToggle(a, unit));
                box.addView(stepperW(a, e.optString("equip"), unit));
            }
            box.addView(stepper(b, 1, "reps"));
        }

        AlertDialog.Builder bld = new AlertDialog.Builder(Ui.act).setTitle(e.optString("name")).setView(box)
                .setPositiveButton("log set", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                    JSONObject set = new JSONObject();
                    try {
                        if (cardio) { set.put("min", Ui.num(a)); set.put("level", b.getText().toString().trim()); }
                        else { set.put("w", Math.round(Ui.wToKg(Ui.num(a), unit[0]) * 100) / 100.0); set.put("r", (int) Ui.num(b)); }
                    } catch (Exception ignored) { }
                    Gym.addSet(today, did, id, set);
                    Ui.refresh.run();
                } })
                .setNegativeButton("cancel", null);
        if (last != null || todaySets.length() > 0) {
            bld.setNeutralButton("same as last time", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                if (todaySets.length() > 0) {
                    try { Gym.addSet(today, did, id, new JSONObject(todaySets.optJSONObject(todaySets.length() - 1).toString())); } catch (Exception ignored) { }
                } else {
                    for (int i = 0; i < last.length(); i++)
                        try { Gym.addSet(today, did, id, new JSONObject(last.optJSONObject(i).toString())); } catch (Exception ignored) { }
                }
                Ui.refresh.run();
            } });
        }
        bld.show();
    }

    /** kg | lb switch; converts the number in the field and remembers your choice. */
    static View unitToggle(final EditText f, final String[] unit) {
        LinearLayout r = new LinearLayout(Ui.act);
        r.setPadding(0, Ui.dp(8), 0, 0);
        final TextView kg = Ui.text("kg   ", 15, "kg".equals(unit[0]) ? Ui.WHITE : Ui.DIM);
        final TextView lb = Ui.text("lb", 15, "lb".equals(unit[0]) ? Ui.WHITE : Ui.DIM);
        kg.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { switchUnit(f, unit, "kg", kg, lb); } });
        lb.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { switchUnit(f, unit, "lb", kg, lb); } });
        r.addView(kg);
        r.addView(lb);
        return r;
    }

    static void switchUnit(EditText f, String[] unit, String to, TextView kg, TextView lb) {
        if (to.equals(unit[0])) return;
        double v = Ui.num(f);
        double kgv = Ui.wToKg(v, unit[0]);
        unit[0] = to;
        f.setText(Ui.fmt(Math.round(("lb".equals(to) ? kgv * Ui.LB : kgv) * 2) / 2.0));
        kg.setTextColor("kg".equals(to) ? Ui.WHITE : Ui.DIM);
        lb.setTextColor("lb".equals(to) ? Ui.WHITE : Ui.DIM);
        Ui.setUnits(to, Ui.lUnit());
    }

    /** weight stepper whose step follows the chosen unit */
    static View stepperW(final EditText f, final String equip, final String[] unit) {
        LinearLayout r = new LinearLayout(Ui.act);
        r.setGravity(Gravity.CENTER_VERTICAL);
        TextView minus = Ui.text("  −  ", 28, Ui.GREY);
        TextView plus = Ui.text("  +  ", 28, Ui.GREY);
        f.setGravity(Gravity.CENTER);
        f.setTextSize(24);
        minus.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { f.setText(Ui.fmt(Math.max(0, Ui.num(f) - Overload.stepFor(equip, Ui.num(f), unit[0])))); } });
        plus.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { f.setText(Ui.fmt(Ui.num(f) + Overload.stepFor(equip, Ui.num(f), unit[0]))); } });
        r.addView(minus);
        r.addView(f, Ui.grow());
        r.addView(plus);
        return r;
    }

    /** [ −  field  + ] */
    static View stepper(final EditText f, final double step, String unit) {
        LinearLayout r = new LinearLayout(Ui.act);
        r.setGravity(Gravity.CENTER_VERTICAL);
        TextView minus = Ui.text("  −  ", 28, Ui.GREY);
        TextView plus = Ui.text("  +  ", 28, Ui.GREY);
        f.setGravity(Gravity.CENTER);
        f.setTextSize(24);
        minus.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { f.setText(Ui.fmt(Math.max(0, Ui.num(f) - (step > 0 ? step : 1)))); } });
        plus.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { f.setText(Ui.fmt(Ui.num(f) + (step > 0 ? step : 1))); } });
        r.addView(minus);
        r.addView(f, Ui.grow());
        r.addView(Ui.text(unit, 13, Ui.GREY));
        r.addView(plus);
        return r;
    }

    // ---------- exercise options ----------
    static void exerciseOptions(final JSONObject e, final JSONObject day, final String today) {
        final long id = e.optLong("id"), did = day.optLong("id");
        final JSONArray todaySets = Gym.sets(Gym.session(today, did, false), id);
        List<String> items = new ArrayList<>();
        items.add("progress graph");
        if (todaySets.length() > 0) items.add("edit today's sets");
        items.add("edit a past session");
        items.add("rename");
        items.add("change equipment");
        items.add("fix muscles (only if the app got it wrong)");
        items.add("delete exercise");
        final String[] arr = items.toArray(new String[0]);
        Ui.choose(e.optString("name"), arr, new Ui.Choice() { @Override public void pick(int which) {
            String pick = arr[which];
            if (pick.equals("progress graph")) graph(e);
            else if (pick.equals("edit today's sets")) editSets(e, Gym.session(today, did, false));
            else if (pick.equals("edit a past session")) pastSessions(e);
            else if (pick.equals("change equipment")) {
                final String[] labels = {"free weights (dumbbell / barbell)", "cable", "machine", "bodyweight", "cardio"};
                Ui.choose("equipment", labels, equipPick(e));
            }
            else if (pick.equals("rename")) rename(e);
            else if (pick.startsWith("fix muscles")) {
                if (e.optBoolean("cardio")) return;
                pickPrimary(e.optString("name"), new GymTab.Picked() { @Override public void got(String primary) { pickSecondary(primary, new GymTab.PickedMany() { @Override public void got(java.util.List<String> secs) {
                    try {
                        e.put("primary", primary);
                        JSONArray sa = new JSONArray();
                        for (String s2 : secs) if (!s2.equals(primary)) sa.put(s2);
                        e.put("secondary", sa);
                    } catch (Exception ignored) { }
                    Gym.save();
                    Ui.refresh.run();
                } }); } });
            } else Ui.confirm("Delete \"" + e.optString("name") + "\"? Its logged sets stay in your history.", "delete", new Runnable() { @Override public void run() {
                JSONArray ex = Db.arr(day, "exercises");
                int k = Db.indexOfId(ex, id);
                if (k >= 0) ex.remove(k);
                Gym.save();
                Ui.refresh.run();
            } });
            Ui.refresh.run();
        } });
    }

    static Ui.Choice equipPick(final JSONObject e) {
        return new Ui.Choice() { @Override public void pick(int which) {
            String eq = Gym.EQUIP[which];
            try {
                e.put("equip", eq);
                e.put("cardio", "cardio".equals(eq));
                if ("cardio".equals(eq)) e.put("primary", "cardio");
                else if ("cardio".equals(e.optString("primary"))) e.put("primary", "abs");
            } catch (Exception ignored) { }
            Gym.save();
            Ui.refresh.run();
            if (!"cardio".equals(eq) && "abs".equals(e.optString("primary")))
                android.widget.Toast.makeText(Ui.act, "now hold it → change muscles to set the right muscle", android.widget.Toast.LENGTH_LONG).show();
        } };
    }

    // ---------- edit logged sets ----------
    static AlertDialog editor;

    /** List of the sets in one session: tap a set to change or delete it, add a missing one, fix the intensity. */
    static void editSets(final JSONObject e, final JSONObject session) {
        if (session == null) return;
        final long id = e.optLong("id");
        final boolean cardio = e.optBoolean("cardio");
        final JSONArray sets = Gym.sets(session, id);
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(24), Ui.dp(8), Ui.dp(24), Ui.dp(8));
        box.addView(Ui.text(Days.pretty(session.optString("date")) + "  ·  tap a set to change it", 13, Ui.GREY));
        for (int i = 0; i < sets.length(); i++) {
            final int idx = i;
            JSONObject st = sets.optJSONObject(i);
            String txt;
            if (cardio) txt = Ui.fmt(st.optDouble("min", 0)) + " min" + (st.optString("level").isEmpty() ? "" : " @ " + st.optString("level"));
            else txt = (st.optDouble("w", 0) > 0 ? Ui.wTxt(st.optDouble("w")) : "bodyweight") + "  ×  " + st.optInt("r") + " reps";
            LinearLayout r = Ui.row();
            r.addView(Ui.text("set " + (i + 1), 14, Ui.GREY), new LinearLayout.LayoutParams(Ui.dp(60), ViewGroup.LayoutParams.WRAP_CONTENT));
            r.addView(Ui.text(txt, 17, Ui.WHITE), Ui.grow());
            r.addView(Ui.text("✎", 16, Ui.GREY));
            r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { if (editor != null) editor.dismiss(); editOneSet(e, session, sets, idx); } });
            box.addView(r);
            box.addView(Ui.divider());
        }
        if (sets.length() == 0) box.addView(Ui.text("no sets in this session", 15, Ui.DIM));
        TextView add = Ui.text("+ add a set", 15, Ui.WHITE);
        add.setPadding(0, Ui.dp(12), 0, Ui.dp(4));
        add.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { if (editor != null) editor.dismiss(); editOneSet(e, session, sets, -1); } });
        box.addView(add);
        int in = session.optInt("intensity");
        TextView it = Ui.text("how hard: " + (in > 0 ? in + "/10" : "not rated") + "  ✎", 15, Ui.GREY);
        it.setPadding(0, Ui.dp(12), 0, 0);
        it.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            if (editor != null) editor.dismiss();
            String[] lv = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "10"};
            Ui.choose("how hard was it?", lv, intensityPick(e, session));
        } });
        box.addView(it);
        ScrollView sv = new ScrollView(Ui.act);
        sv.addView(box);
        editor = new AlertDialog.Builder(Ui.act).setTitle(e.optString("name")).setView(sv).setPositiveButton("done", null).show();
    }

    static Ui.Choice intensityPick(final JSONObject e, final JSONObject session) {
        return new Ui.Choice() { @Override public void pick(int which) {
            try { session.put("intensity", which + 1); } catch (Exception ignored) { }
            Gym.save();
            Ui.refresh.run();
            editSets(e, session);
        } };
    }

    /** Change one set (idx >= 0) or add a new one (idx = -1). */
    static void editOneSet(final JSONObject e, final JSONObject session, final JSONArray sets, final int idx) {
        final boolean cardio = e.optBoolean("cardio");
        final JSONObject cur = idx >= 0 ? sets.optJSONObject(idx) : (sets.length() > 0 ? sets.optJSONObject(sets.length() - 1) : null);
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(20), Ui.dp(10), Ui.dp(20), 0);
        final EditText a, b;
        final String[] unit = {Ui.wUnit()};
        if (cardio) {
            a = Ui.field("minutes", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
            b = Ui.field("level, e.g. incline 10 · speed 5", InputType.TYPE_CLASS_TEXT);
            if (cur != null) { a.setText(Ui.fmt(cur.optDouble("min", 0))); b.setText(cur.optString("level")); }
            box.addView(stepper(a, 5, "min"));
            box.addView(b);
        } else {
            a = Ui.field("weight", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
            b = Ui.field("reps", InputType.TYPE_CLASS_NUMBER);
            boolean bw = "bodyweight".equals(e.optString("equip"));
            a.setText(cur != null ? Ui.fmt(Math.round(Ui.w(cur.optDouble("w", 0)) * 2) / 2.0) : (bw ? "0" : ""));
            if (cur != null) b.setText(String.valueOf(cur.optInt("r")));
            box.addView(unitToggle(a, unit));
            box.addView(stepperW(a, e.optString("equip"), unit));
            box.addView(stepper(b, 1, "reps"));
        }
        AlertDialog.Builder bld = new AlertDialog.Builder(Ui.act)
                .setTitle(idx >= 0 ? "edit set " + (idx + 1) : "add a set")
                .setView(box)
                .setPositiveButton("save", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                    try {
                        JSONObject st = new JSONObject();
                        if (cardio) { st.put("min", Ui.num(a)); st.put("level", b.getText().toString().trim()); }
                        else { st.put("w", Math.round(Ui.wToKg(Ui.num(a), unit[0]) * 100) / 100.0); st.put("r", (int) Ui.num(b)); }
                        if (idx >= 0) sets.put(idx, st);
                        else {
                            JSONObject all = Db.obj(session, "sets");
                            JSONArray arr = all.optJSONArray(String.valueOf(e.optLong("id")));
                            if (arr == null) { arr = new JSONArray(); all.put(String.valueOf(e.optLong("id")), arr); }
                            arr.put(st);
                        }
                    } catch (Exception ignored) { }
                    Gym.save();
                    Ui.refresh.run();
                    editSets(e, session);
                } })
                .setNegativeButton("cancel", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) { editSets(e, session); } });
        if (idx >= 0) bld.setNeutralButton("delete set", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
            sets.remove(idx);
            Gym.save();
            Ui.refresh.run();
            editSets(e, session);
        } });
        bld.show();
    }

    /** Pick an earlier session of this exercise to fix. */
    static void pastSessions(final JSONObject e) {
        final List<JSONObject> h = Gym.history(e.optLong("id"));
        if (h.isEmpty()) {
            android.widget.Toast.makeText(Ui.act, "nothing logged for this exercise yet", android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        java.util.Collections.reverse(h);
        String[] names = new String[Math.min(30, h.size())];
        for (int i = 0; i < names.length; i++)
            names[i] = Days.pretty(h.get(i).optString("date")) + "  ·  " + Gym.setsText(Gym.sets(h.get(i), e.optLong("id")), e.optBoolean("cardio"));
        Ui.choose("which session?", names, sessionPick(e, h));
    }

    static Ui.Choice sessionPick(final JSONObject e, final List<JSONObject> h) {
        return new Ui.Choice() { @Override public void pick(int which) { editSets(e, h.get(which)); } };
    }

    static void graph(JSONObject e) {
        boolean cardio = e.optBoolean("cardio");
        List<JSONObject> h = Gym.history(e.optLong("id"));
        float[] v = new float[h.size()];
        String[] l = new String[h.size()];
        for (int i = 0; i < v.length; i++) {
            JSONArray s = Gym.sets(h.get(i), e.optLong("id"));
            if (cardio) { float m = 0; for (int k = 0; k < s.length(); k++) m += s.optJSONObject(k).optDouble("min", 0); v[i] = m; }
            else v[i] = (float) Ui.w(Gym.topSet(s)[0]);
            l[i] = Days.prettyShort(h.get(i).optString("date"));
        }
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(20), Ui.dp(8), Ui.dp(20), Ui.dp(8));
        box.addView(Ui.text((cardio ? "minutes per session" : "heaviest set (" + Ui.wUnit() + ")") + "  ·  " + v.length + " sessions", 13, Ui.GREY));
        Chart ch = new Chart(Ui.act);
        ch.set(v, l);
        box.addView(ch, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(200)));
        new AlertDialog.Builder(Ui.act).setTitle(e.optString("name")).setView(box).setPositiveButton("close", null).show();
    }

    static void rename(final JSONObject e) {
        final EditText f = Ui.field("name", InputType.TYPE_CLASS_TEXT);
        f.setText(e.optString("name"));
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(24), Ui.dp(8), Ui.dp(24), 0);
        box.addView(f);
        new AlertDialog.Builder(Ui.act).setTitle("rename").setView(box)
                .setPositiveButton("save", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                    try { if (!f.getText().toString().trim().isEmpty()) e.put("name", f.getText().toString().trim().toLowerCase()); } catch (Exception ignored) { }
                    reguess(e);
                    Gym.save();
                    Ui.refresh.run();
                } }).setNegativeButton("cancel", null).show();
    }

    // ---------- add flows ----------
    interface Picked { void got(String s); }
    interface PickedMany { void got(List<String> s); }

    /** The app works out the muscles (and usually the equipment) from the name. */
    static void addExerciseFlow(final JSONObject day, final String name) {
        final ExerciseGuess.Result g = ExerciseGuess.guess(name);
        if (g.equip != null) { addGuessed(day, name, g.equip, g); return; }
        final String[] equipLabels = {"free weights (dumbbell / barbell)", "cable", "machine", "bodyweight", "cardio"};
        Ui.choose(name + " · equipment?", equipLabels, new Ui.Choice() { @Override public void pick(int which) { addGuessed(day, name, Gym.EQUIP[which], g); } });
    }

    static void addGuessed(final JSONObject day, final String name, final String equip, final ExerciseGuess.Result g) {
        if (equip.equals("cardio")) {
            Gym.addExercise(day, name, equip, "cardio", new ArrayList<String>());
            Ui.refresh.run();
            return;
        }
        if (g.primary == null || g.primary.equals("cardio")) {
            // name not recognised: ask just once for the main muscle
            pickPrimary("couldn't tell what \"" + name + "\" works · main muscle?", new GymTab.Picked() { @Override public void got(String primary) {
                Gym.addExercise(day, name, equip, primary, new ArrayList<String>());
                Ui.refresh.run();
            } });
            return;
        }
        List<String> sec = new ArrayList<>();
        for (String x : g.secondary) sec.add(x);
        Gym.addExercise(day, name, equip, g.primary, sec);
        android.widget.Toast.makeText(Ui.act, "works " + g.primary + (sec.isEmpty() ? "" : " · also " + android.text.TextUtils.join(", ", sec)), android.widget.Toast.LENGTH_LONG).show();
        Ui.refresh.run();
    }

    /** One-time: let the app re-decide the muscles of exercises added before auto-detection. */
    static void autoMuscles() {
        org.json.JSONObject st = Db.get("settings");
        if (st.optBoolean("autoMuscles")) return;
        JSONArray days = Gym.days();
        for (int i = 0; i < days.length(); i++) {
            JSONArray ex = days.optJSONObject(i).optJSONArray("exercises");
            for (int k = 0; ex != null && k < ex.length(); k++) reguess(ex.optJSONObject(k));
        }
        Gym.save();
        try { st.put("autoMuscles", true); } catch (Exception ignored) { }
        Db.save("settings");
    }

    static void reguess(JSONObject e) {
        if (e.optBoolean("cardio")) return;
        ExerciseGuess.Result g = ExerciseGuess.guess(e.optString("name"));
        if (g.primary == null || g.primary.equals("cardio")) return;
        try {
            e.put("primary", g.primary);
            JSONArray sa = new JSONArray();
            for (String x : g.secondary) sa.put(x);
            e.put("secondary", sa);
        } catch (Exception ignored) { }
    }

    static void pickPrimary(String name, final Picked p) {
        Ui.choose(name + " · main muscle?", Gym.MUSCLES, new Ui.Choice() { @Override public void pick(int which) { p.got(Gym.MUSCLES[which]); } });
    }

    static void pickSecondary(final String primary, final PickedMany p) {
        final boolean[] checked = new boolean[Gym.MUSCLES.length];
        new AlertDialog.Builder(Ui.act).setTitle("also works… (optional)")
                .setMultiChoiceItems(Gym.MUSCLES, checked, new DialogInterface.OnMultiChoiceClickListener() {
                    @Override public void onClick(DialogInterface d, int i, boolean on) { checked[i] = on; }
                })
                .setPositiveButton("done", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                    List<String> out = new ArrayList<>();
                    for (int i = 0; i < checked.length; i++) if (checked[i]) out.add(Gym.MUSCLES[i]);
                    p.got(out);
                } })
                .setNegativeButton("skip", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) { p.got(new ArrayList<String>()); } })
                .show();
    }

    static void addDayDialog() {
        final EditText f = Ui.field("e.g. push, upper, legs", InputType.TYPE_CLASS_TEXT);
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(24), Ui.dp(8), Ui.dp(24), 0);
        box.addView(f);
        new AlertDialog.Builder(Ui.act).setTitle("new workout day").setView(box)
                .setPositiveButton("add", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                    String n = f.getText().toString().trim();
                    if (n.isEmpty()) return;
                    Gym.addDay(n);
                    JSONArray ds = Gym.days();
                    dayId = ds.optJSONObject(ds.length() - 1).optLong("id");
                    Ui.refresh.run();
                } }).setNegativeButton("cancel", null).show();
    }

    static void dayOptions(final JSONObject day) {
        Ui.choose(day.optString("name"), new String[]{"rename", "delete day"}, new Ui.Choice() { @Override public void pick(int which) {
            if (which == 0) {
                final EditText f = Ui.field("name", InputType.TYPE_CLASS_TEXT);
                f.setText(day.optString("name"));
                LinearLayout box = Ui.col();
                box.setPadding(Ui.dp(24), Ui.dp(8), Ui.dp(24), 0);
                box.addView(f);
                new AlertDialog.Builder(Ui.act).setTitle("rename day").setView(box)
                        .setPositiveButton("save", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                            try { if (!f.getText().toString().trim().isEmpty()) day.put("name", f.getText().toString().trim().toLowerCase()); } catch (Exception ignored) { }
                            Gym.save();
                            Ui.refresh.run();
                        } }).setNegativeButton("cancel", null).show();
            } else {
                Ui.confirm("Delete \"" + day.optString("name") + "\" and its exercises? Logged sets stay in your history.", "delete", new Runnable() { @Override public void run() {
                    JSONArray ds = Gym.days();
                    int k = Db.indexOfId(ds, day.optLong("id"));
                    if (k >= 0) ds.remove(k);
                    dayId = 0;
                    Gym.save();
                    Ui.refresh.run();
                } });
            }
        } });
    }

    // ================= MUSCLES =================
    static void muscles(LinearLayout c) {
        final Map<String, Double> ws = Gym.weeklySets();
        Map<String, Double> lvl = new HashMap<>();
        for (Map.Entry<String, Double> en : ws.entrySet()) lvl.put(en.getKey(), en.getValue() / 16.0);
        c.addView(Ui.sub("sets per week · last 4 weeks · darker = trained more"));
        c.addView(new MuscleMap(Ui.act, lvl));
        c.addView(Ui.label("sets per week · aim 10–20"));
        List<String> names = new ArrayList<>(ws.keySet());
        Collections.sort(names, new Comparator<String>() {
            @Override public int compare(String a, String b) { return Double.compare(ws.get(b), ws.get(a)); }
        });
        for (String m : names) {
            double v = ws.get(m);
            String status = v < 0.25 ? "not trained" : v < 10 ? "low" : v <= 20 ? "good" : "high";
            int col = v < 0.25 ? Ui.DIM : v < 10 ? Ui.ORANGE : v <= 20 ? Ui.GREEN : Ui.RED;
            LinearLayout r = new LinearLayout(Ui.act);
            r.setPadding(0, Ui.dp(7), 0, Ui.dp(7));
            r.addView(Ui.text(m, 16, Ui.SOFT), Ui.grow());
            r.addView(Ui.text(Ui.fmt(Math.round(v * 2) / 2.0) + "  ·  " + status, 14, col));
            c.addView(r);
        }
        c.addView(Ui.hint("main muscle = 1 set, \"also works\" muscles = ½ set"));
    }

    // ================= BODY =================
    static void body(LinearLayout c) {
        List<JSONObject> w = Gym.sorted(Gym.body("weights")), wa = Gym.sorted(Gym.body("waists"));
        LinearLayout nums = new LinearLayout(Ui.act);
        nums.setPadding(0, Ui.dp(6), 0, 0);
        nums.addView(bigStat("weight", w, "kg", true), Ui.grow());
        nums.addView(bigStat("waist", wa, "cm", false), Ui.grow());
        c.addView(nums);

        c.addView(Ui.pillRow(
                Ui.pill("weight graph", !chartWaist, new View.OnClickListener() { @Override public void onClick(View v) { chartWaist = false; Ui.refresh.run(); } }),
                Ui.pill("waist graph", chartWaist, new View.OnClickListener() { @Override public void onClick(View v) { chartWaist = true; Ui.refresh.run(); } })));
        List<JSONObject> l = chartWaist ? wa : w;
        String key = chartWaist ? "cm" : "kg";
        float[] v = new float[l.size()];
        String[] lab = new String[l.size()];
        for (int i = 0; i < v.length; i++) {
            double raw = l.get(i).optDouble(key);
            v[i] = (float) (chartWaist ? Ui.l(raw) : Ui.w(raw));
            lab[i] = Days.prettyShort(l.get(i).optString("date"));
        }
        c.addView(Ui.text(chartWaist ? "waist (" + Ui.lUnit() + ")" : "weight (" + Ui.wUnit() + ")", 11, Ui.DIM));
        Chart ch = new Chart(Ui.act);
        ch.set(v, lab);
        c.addView(ch, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(180)));

        LinearLayout btns = new LinearLayout(Ui.act);
        btns.setPadding(0, Ui.dp(10), 0, 0);
        btns.addView(Ui.button("+ weight", new View.OnClickListener() { @Override public void onClick(View x) { unitDialog("today's weight", "kg", "lb", Ui.wUnit(), new GymTab.Num() { @Override public void got(double n) { Gym.logBody("weights", "kg", n); Ui.refresh.run(); } }); } }), Ui.grow());
        View gap = new View(Ui.act);
        btns.addView(gap, new LinearLayout.LayoutParams(Ui.dp(10), 1));
        btns.addView(Ui.button("+ waist", new View.OnClickListener() { @Override public void onClick(View x) { unitDialog("today's waist", "cm", "in", Ui.lUnit(), new GymTab.Num() { @Override public void got(double n) { Gym.logBody("waists", "cm", n); Ui.refresh.run(); } }); } }), Ui.grow());
        c.addView(btns);

        // units
        c.addView(Ui.label("show in"));
        c.addView(Ui.pillRow(
                Ui.pill("kg", "kg".equals(Ui.wUnit()), new View.OnClickListener() { @Override public void onClick(View x) { Ui.setUnits("kg", Ui.lUnit()); Ui.refresh.run(); } }),
                Ui.pill("lb", "lb".equals(Ui.wUnit()), new View.OnClickListener() { @Override public void onClick(View x) { Ui.setUnits("lb", Ui.lUnit()); Ui.refresh.run(); } }),
                Ui.pill("cm", "cm".equals(Ui.lUnit()), new View.OnClickListener() { @Override public void onClick(View x) { Ui.setUnits(Ui.wUnit(), "cm"); Ui.refresh.run(); } }),
                Ui.pill("inches", "in".equals(Ui.lUnit()), new View.OnClickListener() { @Override public void onClick(View x) { Ui.setUnits(Ui.wUnit(), "in"); Ui.refresh.run(); } })));

        // profile
        final JSONObject p = Gym.profile();
        c.addView(Ui.label("about you · used for your food targets"));
        profileRow(c, "height", p.has("height") ? Ui.fmt(Math.round(p.optDouble("height"))) + " cm · " + Ui.feet(p.optDouble("height")) : "tap to set",
                new View.OnClickListener() { @Override public void onClick(View x) { heightDialog(); } });
        profileRow(c, "age", p.has("age") ? String.valueOf(p.optInt("age")) : "tap to set",
                new View.OnClickListener() { @Override public void onClick(View x) { numberDialog("age", new GymTab.Num() { @Override public void got(double n) { setP("age", Math.round(n)); } }); } });
        profileRow(c, "sex", p.optString("sex", "tap to set"),
                new View.OnClickListener() { @Override public void onClick(View x) { Ui.choose("sex (for calorie maths)", new String[]{"female", "male"}, new Ui.Choice() { @Override public void pick(int which) { setP("sex", which == 0 ? "female" : "male"); } }); } });
        final String[] goals = {"lose fat", "lose fat slowly", "maintain", "build muscle slowly", "build muscle"};
        profileRow(c, "goal", p.optString("goal", "tap to set"), new View.OnClickListener() { @Override public void onClick(View x) { Ui.choose("your goal", goals, new Ui.Choice() { @Override public void pick(int which) { setP("goal", goals[which]); } }); } });

        // history
        if (!w.isEmpty() || !wa.isEmpty()) {
            c.addView(Ui.label("history · hold to delete"));
            List<String> dates = new ArrayList<>();
            for (JSONObject o : w) if (!dates.contains(o.optString("date"))) dates.add(o.optString("date"));
            for (JSONObject o : wa) if (!dates.contains(o.optString("date"))) dates.add(o.optString("date"));
            Collections.sort(dates, Collections.<String>reverseOrder());
            for (int i = 0; i < dates.size() && i < 40; i++) {
                final String d = dates.get(i);
                String kg = find(w, d, "kg"), cm = find(wa, d, "cm");
                String wt = kg.isEmpty() ? "" : Ui.wTxt(Double.parseDouble(kg));
                String ws = cm.isEmpty() ? "" : Ui.fmt(Math.round(Ui.l(Double.parseDouble(cm)) * 10) / 10.0) + " " + Ui.lUnit();
                LinearLayout r = new LinearLayout(Ui.act);
                r.setPadding(0, Ui.dp(9), 0, Ui.dp(9));
                r.addView(Ui.text(Days.pretty(d), 15, Ui.GREY), Ui.grow());
                r.addView(Ui.text(wt + (wt.isEmpty() || ws.isEmpty() ? "" : "  ·  ") + ws, 15, Ui.WHITE));
                r.setOnLongClickListener(new View.OnLongClickListener() { @Override public boolean onLongClick(View x) {
                    Ui.confirm("Delete the entries on " + Days.pretty(d) + "?", "delete", new Runnable() { @Override public void run() {
                        removeDate(Gym.body("weights"), d);
                        removeDate(Gym.body("waists"), d);
                        Gym.save();
                        Ui.refresh.run();
                    } });
                    return true;
                } });
                c.addView(r);
                c.addView(Ui.divider());
            }
        }
    }

    /** Big number in your chosen unit, the other unit underneath. */
    static View bigStat(String label, List<JSONObject> l, String key, boolean weight) {
        LinearLayout col = Ui.col();
        col.addView(Ui.label(label));
        if (l.isEmpty()) { col.addView(Ui.text("—", 40, Ui.DIM)); return col; }
        double cur = l.get(l.size() - 1).optDouble(key);
        double shown = weight ? Ui.w(cur) : Ui.l(cur);
        String unit = weight ? Ui.wUnit() : Ui.lUnit();
        TextView big = Ui.text(Ui.fmt(Math.round(shown * 10) / 10.0) + " " + unit, 34, Ui.WHITE);
        big.setTypeface(android.graphics.Typeface.create("sans-serif-thin", android.graphics.Typeface.NORMAL));
        col.addView(big);
        String other = weight ? ("kg".equals(unit) ? Ui.fmt(Math.round(cur * Ui.LB * 10) / 10.0) + " lb" : Ui.fmt(Math.round(cur * 10) / 10.0) + " kg")
                              : ("cm".equals(unit) ? Ui.fmt(Math.round(cur / Ui.IN * 10) / 10.0) + " in" : Ui.fmt(Math.round(cur * 10) / 10.0) + " cm");
        col.addView(Ui.text(other, 13, Ui.GREY));
        String since = Days.shift(Days.today(), -42);
        JSONObject base = null;
        for (JSONObject o : l) if (o.optString("date").compareTo(since) >= 0) { base = o; break; }
        if (base != null && base != l.get(l.size() - 1)) {
            double d = cur - base.optDouble(key);
            double dShown = weight ? Ui.w(Math.abs(d)) : Ui.l(Math.abs(d));
            int weeks = Math.max(1, Days.between(base.optString("date"), Days.today()) / 7);
            col.addView(Ui.text((d <= 0 ? "▼ " : "▲ ") + Ui.fmt(Math.round(dShown * 10) / 10.0) + " " + unit + " in " + weeks + " wk" + (weeks == 1 ? "" : "s"), 13, d <= 0 ? Ui.GREEN : Ui.ORANGE));
        }
        return col;
    }

    /** Number dialog with a unit switch. Calls back with the value in the base unit (kg or cm). */
    static void unitDialog(final String title, final String base, final String alt, String current, final Num n) {
        final String[] unit = {current.equals(alt) ? alt : base};
        final EditText f = Ui.field(title, InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(24), Ui.dp(8), Ui.dp(24), 0);
        LinearLayout r = new LinearLayout(Ui.act);
        final TextView a = Ui.text(base + "   ", 16, unit[0].equals(base) ? Ui.WHITE : Ui.DIM);
        final TextView b = Ui.text(alt, 16, unit[0].equals(alt) ? Ui.WHITE : Ui.DIM);
        a.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { unit[0] = base; a.setTextColor(Ui.WHITE); b.setTextColor(Ui.DIM); } });
        b.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { unit[0] = alt; b.setTextColor(Ui.WHITE); a.setTextColor(Ui.DIM); } });
        r.addView(a);
        r.addView(b);
        box.addView(r);
        box.addView(f);
        new AlertDialog.Builder(Ui.act).setTitle(title).setView(box)
                .setPositiveButton("save", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                    double v = Ui.num(f);
                    if (v <= 0) return;
                    double baseV = unit[0].equals("lb") ? v / Ui.LB : unit[0].equals("in") ? v * Ui.IN : v;
                    if (!unit[0].equals(base)) Ui.setUnits(base.equals("kg") ? unit[0] : Ui.wUnit(), base.equals("cm") ? unit[0] : Ui.lUnit());
                    n.got(Math.round(baseV * 100) / 100.0);
                } })
                .setNegativeButton("cancel", null).show();
    }

    static void heightDialog() {
        final EditText cm = Ui.field("cm, e.g. 165", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        final EditText ft = Ui.field("or feet, e.g. 5", InputType.TYPE_CLASS_NUMBER);
        final EditText in = Ui.field("and inches, e.g. 5", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(24), Ui.dp(8), Ui.dp(24), 0);
        box.addView(cm);
        box.addView(Ui.text("— or —", 12, Ui.DIM));
        box.addView(ft);
        box.addView(in);
        new AlertDialog.Builder(Ui.act).setTitle("height").setView(box)
                .setPositiveButton("save", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                    double h = Ui.num(cm);
                    if (h <= 0 && (Ui.num(ft) > 0 || Ui.num(in) > 0)) h = (Ui.num(ft) * 12 + Ui.num(in)) * Ui.IN;
                    if (h > 0) setP("height", Math.round(h * 10) / 10.0);
                } }).setNegativeButton("cancel", null).show();
    }

    static String find(List<JSONObject> l, String d, String key) {
        for (JSONObject o : l) if (d.equals(o.optString("date"))) return Ui.fmt(o.optDouble(key));
        return "";
    }

    static void removeDate(JSONArray a, String d) {
        for (int i = a.length() - 1; i >= 0; i--) if (d.equals(a.optJSONObject(i).optString("date"))) a.remove(i);
    }

    static void profileRow(LinearLayout c, String k, String v, View.OnClickListener l) {
        LinearLayout r = Ui.row();
        r.addView(Ui.text(k, 17, Ui.SOFT), Ui.grow());
        r.addView(Ui.text(v, 15, v.equals("tap to set") ? Ui.DIM : Ui.WHITE));
        r.setOnClickListener(l);
        c.addView(r);
        c.addView(Ui.divider());
    }

    static void setP(String k, Object v) {
        try { Gym.profile().put(k, v); } catch (Exception ignored) { }
        Gym.save();
        Ui.refresh.run();
    }

    interface Num { void got(double n); }

    static void numberDialog(String title, final Num n) {
        final EditText f = Ui.field(title, InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(24), Ui.dp(8), Ui.dp(24), 0);
        box.addView(f);
        new AlertDialog.Builder(Ui.act).setTitle(title).setView(box)
                .setPositiveButton("save", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) { if (Ui.num(f) > 0) n.got(Ui.num(f)); } })
                .setNegativeButton("cancel", null).show();
    }
}
