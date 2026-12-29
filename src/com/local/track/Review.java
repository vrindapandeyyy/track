package com.local.track;

import android.app.AlertDialog;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Monthly review: averages for the month + a few things it noticed. */
public final class Review {

    static String prevMonth() { return MoneyTab.shiftMonth(Days.month(Days.today()), -1); }

    /** Days of 'month' up to today. */
    static List<String> daysOf(String month) {
        List<String> out = new ArrayList<>();
        String d = month + "-01", today = Days.today();
        while (d.startsWith(month) && d.compareTo(today) <= 0) { out.add(d); d = Days.shift(d, 1); }
        return out;
    }

    public static void show(final String month) {
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(22), Ui.dp(10), Ui.dp(22), Ui.dp(10));
        List<String> days = daysOf(month);
        if (days.isEmpty()) { box.addView(Ui.text("nothing to review yet", 15, Ui.GREY)); }
        else fill(box, month, days);
        ScrollView sv = new ScrollView(Ui.act);
        sv.addView(box);
        new AlertDialog.Builder(Ui.act).setTitle(MoneyTab.monthName(month) + " review").setView(sv).setPositiveButton("close", null).show();
    }

    static void line(LinearLayout b, String k, String v, int col) {
        LinearLayout r = new LinearLayout(Ui.act);
        r.setPadding(0, Ui.dp(6), 0, Ui.dp(2));
        r.addView(Ui.text(k, 14, Ui.GREY), Ui.grow());
        r.addView(Ui.text(v, 14, col));
        b.addView(r);
    }

    static void fill(LinearLayout b, String month, List<String> days) {
        List<String> noticed = new ArrayList<>();
        double weeks = days.size() / 7.0;

        // ---- gym ----
        JSONArray s = Gym.sessions();
        int sessions = 0, rated = 0; double inten = 0;
        List<String> gymDays = new ArrayList<>();
        double hiSleepInt = 0, loSleepInt = 0; int hiN = 0, loN = 0;
        for (int i = 0; i < s.length(); i++) {
            JSONObject o = s.optJSONObject(i);
            if (!o.optString("date").startsWith(month) || !Gym.hasWork(o)) continue;
            sessions++;
            gymDays.add(o.optString("date"));
            int in = o.optInt("intensity");
            if (in > 0) {
                inten += in; rated++;
                int slept = DayLog.sleptOn(o.optString("date"));
                if (slept >= 420) { hiSleepInt += in; hiN++; } else if (slept > 0) { loSleepInt += in; loN++; }
            }
        }
        b.addView(Ui.label("gym"));
        line(b, "workouts", sessions + (weeks >= 1 ? " · " + Ui.fmt(Math.round(sessions / weeks * 10) / 10.0) + " a week" : ""), Ui.WHITE);
        if (rated > 0) line(b, "average intensity", Ui.fmt(Math.round(inten / rated * 10) / 10.0) + " / 10", Ui.WHITE);
        if (hiN >= 2 && loN >= 2) {
            double d = hiSleepInt / hiN - loSleepInt / loN;
            if (Math.abs(d) >= 0.7) noticed.add("you trained " + (d > 0 ? "harder" : "lighter") + " after 7+ hours of sleep (" + Ui.fmt(Math.round(hiSleepInt / hiN * 10) / 10.0) + " vs " + Ui.fmt(Math.round(loSleepInt / loN * 10) / 10.0) + ")");
        }
        List<JSONObject> w = Gym.sorted(Gym.body("weights")), wa = Gym.sorted(Gym.body("waists"));
        String wc = change(w, month, "kg", true), wac = change(wa, month, "cm", false);
        if (!wc.isEmpty()) line(b, "weight", wc, Ui.WHITE);
        if (!wac.isEmpty()) line(b, "waist", wac, Ui.WHITE);

        // ---- food ----
        Targets t = Food.targets();
        double[] sum = new double[Food.N.length];
        int foodDays = 0, lowProteinGym = 0, gymFoodDays = 0;
        for (String d : days) {
            if (Food.day(d).length() == 0) continue;
            double[] tot = Food.totals(d);
            for (int k = 0; k < sum.length; k++) sum[k] += tot[k];
            foodDays++;
            if (gymDays.contains(d)) { gymFoodDays++; if (t != null && tot[1] < t.protein * 0.85) lowProteinGym++; }
        }
        if (foodDays > 0) {
            b.addView(Ui.label("food · " + foodDays + " days logged"));
            double p = sum[1] / foodDays, kc = sum[0] / foodDays;
            line(b, "average protein", Math.round(p) + " g" + (t != null ? " · " + Math.round(p / t.protein * 100) + "% of target" : ""), Ui.WHITE);
            line(b, "average calories", Math.round(kc) + (t != null ? " · " + Math.round(kc / t.kcal * 100) + "%" : ""), Ui.WHITE);
            if (gymFoodDays >= 2 && lowProteinGym > 0) noticed.add("protein was under target on " + lowProteinGym + " of " + gymFoodDays + " gym days");
            if (t != null) {
                List<String> low = new ArrayList<>();
                String[] keys = {"iron", "calcium", "vitc", "vitd", "b12", "magnesium", "potassium", "omega3", "zinc", "fibre"};
                for (String k : keys) if (sum[Food.idx(k)] / foodDays < Food.target(t, k) * 0.7) low.add(Food.N_LABEL[Food.idx(k)]);
                if (!low.isEmpty()) noticed.add("often low: " + android.text.TextUtils.join(", ", low));
            }
        }

        // ---- water & sleep ----
        int wDays = 0, wSum = 0;
        for (String d : days) { int n = DayLog.water(d); if (n > 0) { wDays++; wSum += n; } }
        int sl = 0, slN = 0;
        JSONArray sleeps = DayLog.sleeps();
        for (int i = 0; i < sleeps.length(); i++) {
            JSONObject o = sleeps.optJSONObject(i);
            if (!o.optString("wake").startsWith(month)) continue;
            sl += DayLog.minutes(o.optString("bed"), o.optString("wake")); slN++;
        }
        if (wDays > 0 || slN > 0) {
            b.addView(Ui.label("water & sleep"));
            if (wDays > 0) line(b, "average water", Ui.fmt(Math.round(wSum * 10.0 / wDays) / 10.0) + " glasses", Ui.WHITE);
            if (slN > 0) line(b, "average sleep", DayLog.hm(sl / slN), sl / slN >= 420 ? Ui.GREEN : Ui.ORANGE);
        }

        // ---- habits ----
        JSONArray hl = Habits.list();
        if (hl.length() > 0) {
            int done = 0, possible = 0;
            String best = null, worst = null; double bestP = -1, worstP = 2;
            for (int i = 0; i < hl.length(); i++) {
                JSONObject h = hl.optJSONObject(i);
                if (h.optBoolean("weekly")) continue;
                int hd = 0, hp = 0;
                for (String d : days) {
                    if (h.optString("created", "0000").compareTo(d) > 0 || Habits.isFrozen(h, d)) continue;
                    hp++;
                    if (Habits.isDone(h, d)) hd++;
                }
                done += hd; possible += hp;
                if (hp > 0) {
                    double pc = hd / (double) hp;
                    if (pc > bestP) { bestP = pc; best = h.optString("name"); }
                    if (pc < worstP) { worstP = pc; worst = h.optString("name"); }
                }
            }
            b.addView(Ui.label("habits"));
            if (possible > 0) line(b, "daily habits done", Math.round(done * 100.0 / possible) + "%", Ui.WHITE);
            if (best != null && worst != null && !best.equals(worst)) {
                noticed.add("strongest habit: " + best + " (" + Math.round(bestP * 100) + "%)");
                noticed.add("most missed: " + worst + " (" + Math.round(worstP * 100) + "%)");
            }
            int diary = 0;
            for (String d : days) if (!DayLog.diary(d).isEmpty()) diary++;
            if (diary > 0) line(b, "diary lines", diary + " of " + days.size() + " days", Ui.WHITE);
        }

        // ---- money ----
        double planned = MoneyTab.planned(month), spent = 0, savings = 0;
        java.util.Map<String, Double> byCat = new java.util.HashMap<>();
        for (JSONObject o : MoneyTab.spentIn(month)) {
            spent += o.optDouble("amount");
            if (o.optString("cat").startsWith("savings")) savings += o.optDouble("amount");
            String k = o.optString("cat");
            byCat.put(k, (byCat.containsKey(k) ? byCat.get(k) : 0) + o.optDouble("amount"));
        }
        if (spent > 0 || planned > 0) {
            b.addView(Ui.label("money"));
            line(b, "spent", WishTab.rs(spent) + (planned > 0 ? " of " + WishTab.rs(planned) : ""), planned > 0 && spent > planned ? Ui.RED : Ui.WHITE);
            if (savings > 0) line(b, "saved", WishTab.rs(savings), Ui.GREEN);
            JSONArray p = MoneyTab.plan(month);
            for (int i = 0; i < p.length(); i++) {
                String k = p.optJSONObject(i).optString("name");
                double pl = p.optJSONObject(i).optDouble("amount");
                if (!k.startsWith("savings") && byCat.containsKey(k) && pl > 0 && byCat.get(k) > pl)
                    noticed.add(k + " went over by " + WishTab.rs(byCat.get(k) - pl));
            }
        }

        // ---- cycle ----
        List<String> starts = Cycle.starts();
        int periods = 0;
        for (String st : starts) if (st.startsWith(month)) periods++;
        if (periods > 0) {
            int[] cs = Cycle.stats();
            b.addView(Ui.label("cycle"));
            line(b, "period started", periods == 1 ? "once" : periods + " times", Ui.WHITE);
            line(b, "average cycle", cs[0] + " days", Ui.WHITE);
        }

        if (!noticed.isEmpty()) {
            b.addView(Ui.label("noticed"));
            for (String n : noticed) {
                TextView tv = Ui.text("· " + n, 14, Ui.SOFT);
                tv.setPadding(0, Ui.dp(3), 0, Ui.dp(3));
                b.addView(tv);
            }
        }
    }

    static String change(List<JSONObject> l, String month, String key, boolean weight) {
        JSONObject first = null, last = null;
        for (JSONObject o : l) if (o.optString("date").startsWith(month)) { if (first == null) first = o; last = o; }
        if (first == null) return "";
        double d = last.optDouble(key) - first.optDouble(key);
        double shown = weight ? Ui.w(Math.abs(d)) : Ui.l(Math.abs(d));
        String unit = weight ? Ui.wUnit() : Ui.lUnit();
        if (first == last) return Ui.fmt(Math.round((weight ? Ui.w(last.optDouble(key)) : Ui.l(last.optDouble(key))) * 10) / 10.0) + " " + unit;
        return (d <= 0 ? "▼ " : "▲ ") + Ui.fmt(Math.round(shown * 10) / 10.0) + " " + unit;
    }

    public static void chooseMonth() {
        final List<String> months = new ArrayList<>();
        String m = Days.month(Days.today());
        for (int i = 0; i < 12; i++) { months.add(m); m = MoneyTab.shiftMonth(m, -1); }
        String[] names = new String[months.size()];
        for (int i = 0; i < names.length; i++) names[i] = MoneyTab.monthName(months.get(i)) + (i == 0 ? " (so far)" : "");
        Ui.choose("monthly review", names, new Ui.Choice() { @Override public void pick(int which) { show(months.get(which)); } });
    }
}
