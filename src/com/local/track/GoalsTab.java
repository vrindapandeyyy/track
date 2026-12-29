package com.local.track;

import android.view.View;
import android.view.KeyEvent;
import android.app.AlertDialog;
import android.text.InputType;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

public final class GoalsTab {
    static int year = Calendar.getInstance().get(Calendar.YEAR);

    public static void render(LinearLayout c) {
        c.addView(Ui.heading("goals"));
        LinearLayout yr = Ui.row();
        yr.setPadding(0, 0, 0, Ui.dp(6));
        TextView prev = Ui.text("‹   ", 26, Ui.GREY);
        prev.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { year--; Ui.refresh.run(); } });
        TextView next = Ui.text("   ›", 26, Ui.GREY);
        next.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { year++; Ui.refresh.run(); } });
        yr.addView(prev);
        yr.addView(Ui.text(String.valueOf(year), 24, Ui.WHITE));
        yr.addView(next);
        c.addView(yr);

        final JSONArray goals = Goals.year(year);
        int[] sc = Goals.score(year);
        if (goals.length() > 0) {
            c.addView(Ui.text(sc[0] + " of " + sc[1] + " achieved", 15, Ui.GREY));
            c.addView(Ui.bar(sc[0] / (double) sc[1], Ui.WHITE));
        } else c.addView(Ui.text("what do you want to get done in " + year + "?", 15, Ui.GREY));

        for (int i = 0; i < goals.length(); i++) {
            final JSONObject g = goals.optJSONObject(i);
            final boolean number = g.optBoolean("number");
            boolean ok = Goals.achieved(g, year);
            LinearLayout r = Ui.row();
            r.addView(Ui.check(ok));
            LinearLayout col = Ui.col();
            TextView t = Ui.text(g.optString("text"), 18, Ui.SOFT);
            if (ok) Ui.strike(t);
            col.addView(t);
            if (number) {
                double cur = Goals.current(g, year), tgt = g.optDouble("target", 1);
                long link = g.optLong("link", 0);
                JSONObject h = link == 0 ? null : Habits.byId(link);
                String sub = Ui.fmt(cur) + " / " + Ui.fmt(tgt)
                        + (h != null ? "  ·  🔗 " + h.optString("name") : link != 0 ? "  ·  🔗 (habit deleted)" : "  ·  tap to update");
                col.addView(Ui.text(sub, 12, link != 0 ? Ui.ORANGE : Ui.DIM));
                col.addView(Ui.bar(cur / tgt, ok ? Ui.GREEN : Ui.WHITE));
            }
            r.addView(col, Ui.grow());
            r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                if (!number) {
                    try { g.put("done", !g.optBoolean("done")); } catch (Exception ignored) { }
                    Goals.save();
                    Ui.refresh.run();
                } else if (g.optLong("link", 0) == 0) updateNumber(g);
            } });
            r.setOnLongClickListener(new View.OnLongClickListener() { @Override public boolean onLongClick(View v) {
                Ui.choose(g.optString("text"), new String[]{"edit", "delete"}, new Ui.Choice() { @Override public void pick(int which) {
                    if (which == 0) edit(g);
                    else Ui.confirm("Delete this goal?", "delete", new Runnable() { @Override public void run() {
                        JSONArray a = Goals.year(year);
                        int k = Db.indexOfId(a, g.optLong("id"));
                        if (k >= 0) a.remove(k);
                        Goals.save();
                        Ui.refresh.run();
                    } });
                } });
                return true;
            } });
            c.addView(r);
            c.addView(Ui.divider());
        }

        c.addView(Ui.addField("add goal for " + year, new Ui.AddListener() { @Override public void add(String s) { chooseType(s); } }));

        // over the years
        List<Integer> years = new ArrayList<>();
        Iterator<String> it = Goals.root().keys();
        while (it.hasNext()) {
            String k = it.next();
            try { if (Goals.root().optJSONArray(k).length() > 0) years.add(Integer.parseInt(k)); } catch (Exception ignored) { }
        }
        Collections.sort(years);
        if (!years.isEmpty()) {
            c.addView(Ui.label("over the years"));
            for (int y : years) {
                int[] s = Goals.score(y);
                LinearLayout row = new LinearLayout(Ui.act);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(0, Ui.dp(5), 0, Ui.dp(5));
                row.addView(Ui.text(String.valueOf(y), 14, y == year ? Ui.WHITE : Ui.GREY), new LinearLayout.LayoutParams(Ui.dp(52), ViewGroup.LayoutParams.WRAP_CONTENT));
                LinearLayout bar = new LinearLayout(Ui.act);
                bar.setBackgroundColor(Ui.LINE);
                float f = s[1] == 0 ? 0 : s[0] / (float) s[1];
                android.view.View fill = new android.view.View(Ui.act);
                fill.setBackgroundColor(Ui.WHITE);
                bar.addView(fill, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, f));
                bar.addView(new android.view.View(Ui.act), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1 - f));
                row.addView(bar, new LinearLayout.LayoutParams(0, Ui.dp(14), 1f));
                TextView n = Ui.text(s[0] + "/" + s[1], 14, Ui.GREY);
                n.setGravity(Gravity.END);
                row.addView(n, new LinearLayout.LayoutParams(Ui.dp(52), ViewGroup.LayoutParams.WRAP_CONTENT));
                c.addView(row);
            }
        }
        c.addView(Ui.hint("tap to tick or update  ·  hold to edit or delete"));
    }

    static void chooseType(final String text) {
        Ui.choose(text, new String[]{"tick it when done", "a number (e.g. 20 books)", "count a habit (fills automatically)"}, new Ui.Choice() { @Override public void pick(int which) {
            if (which == 0) { Goals.add(year, text, false, 1, 0); Ui.refresh.run(); }
            else if (which == 1) askTarget(text, 0);
            else pickHabit(text);
        } });
    }

    static void pickHabit(final String text) {
        final JSONArray hl = Habits.list();
        if (hl.length() == 0) {
            android.widget.Toast.makeText(Ui.act, "add a habit first in the habits tab", android.widget.Toast.LENGTH_LONG).show();
            return;
        }
        String[] names = new String[hl.length()];
        for (int i = 0; i < names.length; i++) names[i] = hl.optJSONObject(i).optString("name");
        Ui.choose("which habit counts towards it?", names, new Ui.Choice() { @Override public void pick(int which) { askTarget(text, hl.optJSONObject(which).optLong("id")); } });
    }

    static void askTarget(final String text, final long link) {
        final EditText e = Ui.field(link != 0 ? "how many times this year?" : "target number", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(24), Ui.dp(8), Ui.dp(24), 0);
        box.addView(e);
        new AlertDialog.Builder(Ui.act).setTitle(text).setView(box)
                .setPositiveButton("add", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                    double t = Ui.num(e);
                    if (t <= 0) t = 1;
                    Goals.add(year, text, true, t, link);
                    Ui.refresh.run();
                } }).setNegativeButton("cancel", null).show();
    }

    static void updateNumber(final JSONObject g) {
        final EditText e = Ui.field("progress so far", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        e.setText(Ui.fmt(g.optDouble("current", 0)));
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(24), Ui.dp(8), Ui.dp(24), 0);
        box.addView(Ui.text("target " + Ui.fmt(g.optDouble("target")), 13, Ui.GREY));
        box.addView(e);
        new AlertDialog.Builder(Ui.act).setTitle(g.optString("text")).setView(box)
                .setPositiveButton("save", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                    try { g.put("current", Ui.num(e)); } catch (Exception ignored) { }
                    Goals.save();
                    Ui.refresh.run();
                } })
                .setNeutralButton("+1", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                    try { g.put("current", g.optDouble("current", 0) + 1); } catch (Exception ignored) { }
                    Goals.save();
                    Ui.refresh.run();
                } })
                .setNegativeButton("cancel", null).show();
    }

    static void edit(final JSONObject g) {
        final EditText name = Ui.field("goal", InputType.TYPE_CLASS_TEXT);
        name.setText(g.optString("text"));
        final EditText target = Ui.field("target number", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        target.setText(Ui.fmt(g.optDouble("target", 1)));
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(24), Ui.dp(8), Ui.dp(24), 0);
        box.addView(name);
        if (g.optBoolean("number")) box.addView(target);
        new AlertDialog.Builder(Ui.act).setTitle("edit goal").setView(box)
                .setPositiveButton("save", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                    try {
                        if (!name.getText().toString().trim().isEmpty()) g.put("text", name.getText().toString().trim());
                        if (g.optBoolean("number") && Ui.num(target) > 0) g.put("target", Ui.num(target));
                    } catch (Exception ignored) { }
                    Goals.save();
                    Ui.refresh.run();
                } }).setNegativeButton("cancel", null).show();
    }
}
