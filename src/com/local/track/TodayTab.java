package com.local.track;

import android.app.AlertDialog;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

public final class TodayTab {

    public static void render(LinearLayout c) {
        final String today = Days.today();
        String[] dn = {"monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday"};
        c.addView(Ui.heading("today"));
        c.addView(Ui.sub(dn[Days.weekday(today)] + ", " + Days.pretty(today)
                + (Habits.isSick(today) ? "  ·  ❄ sick day" : "")));

        // ---- monthly review / cycle ----
        if (Integer.parseInt(today.substring(8, 10)) <= 7) {
            final String pm = Review.prevMonth();
            TextView rv = Ui.text(MoneyTab.monthName(pm).split(" ")[0] + " review is ready ›", 15, Ui.ORANGE);
            rv.setPadding(0, Ui.dp(2), 0, Ui.dp(6));
            rv.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { Review.show(pm); } });
            c.addView(rv);
        }
        int cd = Cycle.cycleDay();
        int due = Cycle.dueToday();
        if (cd > 0 || due > 0) {
            String cl = (cd > 0 ? "cycle day " + cd : "") + (cd > 0 && due > 0 ? "  ·  " : "") + (due > 0 ? due + " med" + (due == 1 ? "" : "s") + " due" : "");
            TextView ct = Ui.text(cl + "  ›", 14, due > 0 ? Ui.ORANGE : Ui.GREY);
            ct.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { Ui.goTab.go(8); } });
            c.addView(ct);
        }

        // ---- habits ----
        JSONArray hl = Habits.list();
        c.addView(Ui.label(hl.length() == 0 ? "habits · add some in the habits tab" : "habits · tap to tick"));
        for (int i = 0; i < hl.length(); i++) {
            final JSONObject h = hl.optJSONObject(i);
            boolean done = Habits.isDone(h, today), frozen = Habits.isFrozen(h, today);
            LinearLayout r = Ui.row();
            r.setPadding(0, Ui.dp(9), 0, Ui.dp(9));
            r.addView(Ui.check(done));
            r.addView(Ui.text(h.optString("name"), 17, done ? Ui.WHITE : Ui.SOFT), Ui.grow());
            int st = Habits.streak(h);
            r.addView(frozen && !done ? Ui.text("❄ frozen", 13, Ui.BLUE)
                    : Ui.text(Streaks.fire(st, h.optBoolean("weekly")), 13, st > 0 ? Ui.ORANGE : Ui.DIM));
            r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { Habits.toggle(h, today); Ui.refresh.run(); } });
            c.addView(r);
            c.addView(Ui.divider());
        }

        // ---- food ----
        Targets ft = Food.targets();
        double[] tot = Food.totals(today);
        c.addView(Ui.label("food · roughly"));
        if (ft != null) {
            FoodTab.macro(c, "protein", tot[1], ft.protein, "g");
            FoodTab.macro(c, "calories", tot[0], ft.kcal, "kcal");
        } else {
            c.addView(Ui.text("~" + Math.round(tot[0]) + " kcal · ~" + Math.round(tot[1]) + " g protein  ·  set up targets in gym → body", 14, Ui.GREY));
        }
        android.widget.HorizontalScrollView chips = (android.widget.HorizontalScrollView) FoodTab.quickChips();
        LinearLayout inner = (LinearLayout) chips.getChildAt(0);
        inner.addView(Ui.pill("+ add food", false, new View.OnClickListener() { @Override public void onClick(View v) { FoodTab.openPicker(); } }), 0);
        chips.setPadding(0, Ui.dp(10), 0, 0);
        c.addView(chips);

        // ---- water ----
        final int target = DayLog.waterTarget(), got = DayLog.water(today);
        c.addView(Ui.label("water · " + got + " / " + target + " glasses"));
        LinearLayout glasses = new LinearLayout(Ui.act);
        glasses.setGravity(Gravity.CENTER_VERTICAL);
        for (int i = 0; i < target; i++) {
            final int n = i + 1;
            TextView g = Ui.text(i < got ? "●" : "○", 26, i < got ? Ui.BLUE : Ui.DIM);
            g.setPadding(0, 0, Ui.dp(10), 0);
            g.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { DayLog.setWater(today, got == n ? n - 1 : n); Ui.refresh.run(); } });
            g.setOnLongClickListener(new View.OnLongClickListener() { @Override public boolean onLongClick(View v) { waterTargetDialog(); return true; } });
            glasses.addView(g);
        }
        c.addView(glasses);

        // ---- sleep ----
        c.addView(Ui.label("sleep"));
        String since = DayLog.sleepingSince();
        if (!since.isEmpty()) {
            c.addView(Ui.text("in bed since " + since.substring(11) + "  ·  " + DayLog.hm(Math.max(0, DayLog.minutes(since, DayLog.now()))), 16, Ui.SOFT));
            LinearLayout b = new LinearLayout(Ui.act);
            b.setPadding(0, Ui.dp(10), 0, 0);
            b.addView(Ui.button("woke up ☀", new View.OnClickListener() { @Override public void onClick(View v) { DayLog.wokeUp(); Ui.refresh.run(); } }), Ui.grow());
            TextView cancel = Ui.text("   cancel", 14, Ui.DIM);
            cancel.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { DayLog.cancelBed(); Ui.refresh.run(); } });
            b.addView(cancel);
            c.addView(b);
        } else {
            JSONObject last = DayLog.lastSleep();
            String lastTxt = last == null ? "no sleep logged yet"
                    : "last: " + DayLog.hm(DayLog.minutes(last.optString("bed"), last.optString("wake")))
                    + "  (" + last.optString("bed").substring(11) + " → " + last.optString("wake").substring(11) + ")";
            TextView lt = Ui.text(lastTxt, 16, Ui.SOFT);
            c.addView(lt);
            int avg = DayLog.avgSleep(7);
            if (avg > 0) c.addView(Ui.text("7-day average " + DayLog.hm(avg), 13, avg >= 420 ? Ui.GREEN : Ui.ORANGE));
            LinearLayout b = new LinearLayout(Ui.act);
            b.setPadding(0, Ui.dp(10), 0, 0);
            b.addView(Ui.button("going to bed ☾", new View.OnClickListener() { @Override public void onClick(View v) { DayLog.goToBed(); Ui.refresh.run(); } }), Ui.grow());
            TextView fix = Ui.text("   add / fix a night", 14, Ui.DIM);
            fix.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { sleepDialog(); } });
            b.addView(fix);
            c.addView(b);
        }

        // ---- one-line diary ----
        c.addView(Ui.label("one line about today"));
        final EditText diary = new EditText(Ui.act);
        diary.setText(DayLog.diary(today));
        diary.setHint("how was today?");
        diary.setHintTextColor(Ui.DIM);
        diary.setTextColor(Ui.WHITE);
        diary.setTextSize(17);
        diary.setBackgroundColor(0);
        diary.setPadding(0, Ui.dp(6), 0, Ui.dp(6));
        diary.setSingleLine(true);
        diary.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        diary.setImeOptions(EditorInfo.IME_ACTION_DONE);
        diary.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(160)});
        diary.setOnEditorActionListener(new TextView.OnEditorActionListener() { @Override public boolean onEditorAction(TextView v, int id, KeyEvent ev) {
            DayLog.setDiary(today, diary.getText().toString());
            Ui.hideKeyboard(diary);
            diary.clearFocus();
            android.widget.Toast.makeText(Ui.act, "saved", android.widget.Toast.LENGTH_SHORT).show();
            return true;
        } });
        diary.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override public void onFocusChange(View v, boolean has) {
                if (!has) DayLog.setDiary(today, diary.getText().toString());
            }
        });
        c.addView(diary);
        TextView past = Ui.text("past entries ›", 13, Ui.GREY);
        past.setPadding(0, Ui.dp(4), 0, 0);
        past.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { pastDiary(); } });
        c.addView(past);

        if (MoneyTab.planned(Days.month(today)) > 0) {
            double left = MoneyTab.leftThisMonth();
            c.addView(Ui.label("money"));
            c.addView(Ui.text(WishTab.rs(left) + (left >= 0 ? " left this month" : " over this month"), 16, left >= 0 ? Ui.SOFT : Ui.RED));
        }
        TextView set = Ui.text("settings, backup & reviews ›", 13, Ui.GREY);
        set.setPadding(0, Ui.dp(28), 0, Ui.dp(8));
        set.setGravity(android.view.Gravity.CENTER);
        set.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { Settings.open(); } });
        c.addView(set);
    }

    static void waterTargetDialog() {
        final EditText e = Ui.field("glasses per day", InputType.TYPE_CLASS_NUMBER);
        e.setText(String.valueOf(DayLog.waterTarget()));
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(24), Ui.dp(8), Ui.dp(24), 0);
        box.addView(e);
        new AlertDialog.Builder(Ui.act).setTitle("daily water goal").setView(box)
                .setPositiveButton("save", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) { DayLog.setWaterTarget((int) Ui.num(e)); Ui.refresh.run(); } })
                .setNegativeButton("cancel", null).show();
    }

    /** Add or fix last night with typed times like 23:40 and 7:10. */
    static void sleepDialog() {
        final EditText bed = Ui.field("went to bed, e.g. 23:40", InputType.TYPE_CLASS_DATETIME | InputType.TYPE_DATETIME_VARIATION_TIME);
        final EditText wake = Ui.field("woke up, e.g. 07:10", InputType.TYPE_CLASS_DATETIME | InputType.TYPE_DATETIME_VARIATION_TIME);
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(24), Ui.dp(8), Ui.dp(24), 0);
        box.addView(Ui.text("last night (woke up today)", 13, Ui.GREY));
        box.addView(bed);
        box.addView(wake);
        new AlertDialog.Builder(Ui.act).setTitle("add / fix a night").setView(box)
                .setPositiveButton("save", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                    String today = Days.today();
                    String b = clock(bed.getText().toString()), k = clock(wake.getText().toString());
                    if (b == null || k == null) {
                        android.widget.Toast.makeText(Ui.act, "use times like 23:40", android.widget.Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String bedDay = b.compareTo(k) > 0 ? Days.shift(today, -1) : today;   // bed after wake time = night before
                    // replace any night already ending today
                    JSONArray s = DayLog.sleeps();
                    for (int i = s.length() - 1; i >= 0; i--) if (s.optJSONObject(i).optString("wake").startsWith(today)) s.remove(i);
                    DayLog.addSleep(bedDay + " " + b, today + " " + k);
                    DayLog.save();
                    Ui.refresh.run();
                } })
                .setNegativeButton("cancel", null).show();
    }

    /** "7.10", "7:10", "710", "23" to "07:10" / "23:00"; null if invalid. */
    static String clock(String in) {
        String t = in.trim().replace('.', ':').replace(' ', ':');
        try {
            int h, m;
            if (t.contains(":")) { String[] p = t.split(":"); h = Integer.parseInt(p[0]); m = p.length > 1 && !p[1].isEmpty() ? Integer.parseInt(p[1]) : 0; }
            else if (t.length() >= 3) { h = Integer.parseInt(t.substring(0, t.length() - 2)); m = Integer.parseInt(t.substring(t.length() - 2)); }
            else { h = Integer.parseInt(t); m = 0; }
            if (h < 0 || h > 23 || m < 0 || m > 59) return null;
            return String.format(java.util.Locale.US, "%02d:%02d", h, m);
        } catch (Exception e) { return null; }
    }

    static void pastDiary() {
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(24), Ui.dp(8), Ui.dp(24), Ui.dp(8));
        String d = Days.today();
        int shown = 0;
        for (int i = 0; i < 400 && shown < 120; i++, d = Days.shift(d, -1)) {
            String t = DayLog.diary(d);
            if (t.isEmpty()) continue;
            box.addView(Ui.text(Days.pretty(d), 12, Ui.GREY));
            TextView line = Ui.text(t, 16, Ui.WHITE);
            line.setPadding(0, Ui.dp(2), 0, Ui.dp(12));
            box.addView(line);
            shown++;
        }
        if (shown == 0) box.addView(Ui.text("nothing yet. write one line today.", 15, Ui.GREY));
        android.widget.ScrollView sv = new android.widget.ScrollView(Ui.act);
        sv.addView(box);
        new AlertDialog.Builder(Ui.act).setTitle("diary").setView(sv).setPositiveButton("close", null).show();
    }
}
