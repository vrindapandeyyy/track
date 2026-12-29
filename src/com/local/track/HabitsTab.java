package com.local.track;

import android.view.View;
import android.view.KeyEvent;
import android.app.AlertDialog;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;
import java.util.Set;

public final class HabitsTab {
    static int heatYear = Calendar.getInstance().get(Calendar.YEAR);

    public static void render(LinearLayout c) {
        final String today = Days.today();
        final JSONArray hl = Habits.list();
        int done = 0;
        for (int i = 0; i < hl.length(); i++) if (Habits.isDone(hl.optJSONObject(i), today)) done++;

        c.addView(Ui.heading("habits"));
        c.addView(Ui.sub(hl.length() == 0 ? "build streaks. freeze them when life happens."
                : done + " of " + hl.length() + " done today  ·  " + Habits.FREEZES_PER_MONTH + " freezes per habit a month"));

        // sick day
        boolean sick = Habits.isSick(today);
        TextView sickBtn = Ui.button(sick ? "❄ sick day is on · tap to undo" : "❄ sick / emergency: freeze all today",
                new View.OnClickListener() { @Override public void onClick(View v) { Habits.toggleSick(today); Ui.refresh.run(); } });
        sickBtn.setTextColor(sick ? Ui.BLUE : Ui.GREY);
        c.addView(sickBtn);

        // year heatmap (all habits)
        if (hl.length() > 0) {
            LinearLayout yr = Ui.row();
            yr.setPadding(0, Ui.dp(18), 0, Ui.dp(4));
            TextView prev = Ui.text("‹ ", 18, Ui.GREY);
            prev.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { heatYear--; Ui.refresh.run(); } });
            TextView next = Ui.text(" ›", 18, Ui.GREY);
            next.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { heatYear++; Ui.refresh.run(); } });
            yr.addView(Ui.text("YOUR YEAR  ", 10.5f, Ui.GREY));
            yr.addView(prev);
            yr.addView(Ui.text(String.valueOf(heatYear), 14, Ui.WHITE));
            yr.addView(next);
            c.addView(yr);
            c.addView(new Heatmap(Ui.act, heatYear, new Heatmap.Painter() { @Override public int color(String day) { return Habits.isSick(day) ? 0xFF2E5470 : Heatmap.orange(Habits.dayScore(day)); } }));
            c.addView(Ui.text("darker = more habits done that day  ·  blue = sick day", 11, Ui.DIM));
        }

        // habit list
        if (hl.length() > 0) c.addView(Ui.label("tap to tick today  ·  hold for options"));
        for (int i = 0; i < hl.length(); i++) {
            final JSONObject h = hl.optJSONObject(i);
            boolean isDone = Habits.isDone(h, today), frozen = Habits.isFrozen(h, today);
            boolean weekly = h.optBoolean("weekly");
            LinearLayout block = Ui.col();
            block.setPadding(0, Ui.dp(12), 0, Ui.dp(12));
            LinearLayout r = new LinearLayout(Ui.act);
            r.setGravity(android.view.Gravity.CENTER_VERTICAL);
            r.addView(Ui.check(isDone));
            r.addView(Ui.text(h.optString("name"), 19, isDone ? Ui.WHITE : Ui.SOFT), Ui.grow());
            int st = Habits.streak(h);
            r.addView(Ui.text(Streaks.fire(st, weekly), 16, st > 0 ? Ui.ORANGE : Ui.DIM));
            block.addView(r);

            // last 7 days
            Set<String> d = Habits.done(h), fz = Habits.frozen(h);
            StringBuilder dots = new StringBuilder();
            for (int k = 6; k >= 0; k--) {
                String day = Days.shift(today, -k);
                dots.append(d.contains(day) ? "● " : fz.contains(day) ? "❄ " : "○ ");
            }
            String info;
            if (weekly) {
                String mon = Days.weekStart(today);
                info = Streaks.countInWeek(d, mon) + " / " + Streaks.weeklyNeed(h.optInt("perWeek", 3), fz, mon) + " this week";
            } else info = "best " + Habits.best(h);
            info += "  ·  ❄ " + Habits.freezesLeft(h) + " left" + (frozen ? "  ·  frozen today" : "");
            TextView meta = Ui.text(dots.toString().trim() + "     " + info, 11.5f, frozen ? Ui.BLUE : Ui.DIM);
            meta.setPadding(Ui.dp(36), Ui.dp(4), 0, 0);
            block.addView(meta);

            block.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { Habits.toggle(h, today); Ui.refresh.run(); } });
            block.setOnLongClickListener(new View.OnLongClickListener() { @Override public boolean onLongClick(View v) { options(h); return true; } });
            c.addView(block);
            c.addView(Ui.divider());
        }

        c.addView(Ui.addField("new habit", new Ui.AddListener() { @Override public void add(String s) { chooseFrequency(s); } }));
        if (hl.length() == 0) c.addView(Ui.hint("e.g. read 10 pages · no sugar · sleep by 12 · gym 5× a week"));
    }

    static void chooseFrequency(final String name) {
        Ui.choose("how often? · " + name, new String[]{"every day", "some days a week"}, new Ui.Choice() { @Override public void pick(int which) {
            if (which == 0) { Habits.add(name, false, 7); Ui.refresh.run(); return; }
            Ui.choose("how many days a week?", new String[]{"1", "2", "3", "4", "5", "6"},
                    which2(name));
        } });
    }

    static Ui.Choice which2(final String name) {
        return new Ui.Choice() { @Override public void pick(int which) { Habits.add(name, true, which + 1); Ui.refresh.run(); } };
    }

    static void options(final JSONObject h) {
        final String today = Days.today();
        boolean frozenToday = Db.has(h.optJSONArray("frozen"), today);
        String[] items = {
            frozenToday ? "unfreeze today" : "❄ freeze today (" + Habits.freezesLeft(h) + " left this month)",
            "tick / untick yesterday",
            "see its year",
            "rename",
            "delete"
        };
        Ui.choose(h.optString("name"), items, new Ui.Choice() { @Override public void pick(int which) {
            if (which == 0) {
                if (!Habits.freeze(h, today))
                    android.widget.Toast.makeText(Ui.act, "no freezes left this month (sick-day button still works)", android.widget.Toast.LENGTH_LONG).show();
            } else if (which == 1) {
                Habits.toggle(h, Days.shift(today, -1));
            } else if (which == 2) {
                yearDialog(h);
            } else if (which == 3) {
                rename(h);
            } else {
                Ui.confirm("Delete \"" + h.optString("name") + "\" and its history?", "delete", new Runnable() { @Override public void run() {
                    JSONArray l = Habits.list();
                    int i = Db.indexOfId(l, h.optLong("id"));
                    if (i >= 0) l.remove(i);
                    Habits.save();
                    Ui.refresh.run();
                } });
            }
            Ui.refresh.run();
        } });
    }

    static void yearDialog(final JSONObject h) {
        final Set<String> d = Habits.done(h), fz = Habits.frozen(h);
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(16), Ui.dp(8), Ui.dp(16), Ui.dp(8));
        int y = Calendar.getInstance().get(Calendar.YEAR);
        int count = 0;
        for (String s : d) if (Days.year(s) == y) count++;
        box.addView(Ui.text(count + " days this year  ·  best streak " + Math.max(0, Habits.best(h)), 13, Ui.GREY));
        box.addView(new Heatmap(Ui.act, y, new Heatmap.Painter() { @Override public int color(String day) { return d.contains(day) ? 0xFFFF9F43 : fz.contains(day) ? 0xFF2E5470 : 0xFF1C1C1C; } }));
        new AlertDialog.Builder(Ui.act).setTitle(h.optString("name")).setView(box).setPositiveButton("close", null).show();
    }

    static void rename(final JSONObject h) {
        final EditText e = Ui.field("name", InputType.TYPE_CLASS_TEXT);
        e.setText(h.optString("name"));
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(24), Ui.dp(8), Ui.dp(24), 0);
        box.addView(e);
        new AlertDialog.Builder(Ui.act).setTitle("rename").setView(box)
                .setPositiveButton("save", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                    try { if (!e.getText().toString().trim().isEmpty()) h.put("name", e.getText().toString().trim()); } catch (Exception ignored) { }
                    Habits.save();
                    Ui.refresh.run();
                } }).setNegativeButton("cancel", null).show();
    }
}
