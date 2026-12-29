package com.local.track;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class CycleTab {
    static int sub = 0;            // 0 today, 1 history, 2 meds
    static boolean unlocked = false;

    static final int PERIOD = 0xFFE5534B, FERTILE = 0xFF3D6F8F, OVU = 0xFF7CC4FF, PREDICT = 0xFF3A2423, EMPTY = 0xFF1D1D1D;

    public static void render(LinearLayout c) {
        c.addView(Ui.heading("cycle"));
        if (Cycle.pinSet() && !unlocked) { pinGate(c); return; }
        c.addView(Ui.pillRow(
                Ui.pill("today", sub == 0, new View.OnClickListener() { @Override public void onClick(View v) { sub = 0; Ui.refresh.run(); } }),
                Ui.pill("history", sub == 1, new View.OnClickListener() { @Override public void onClick(View v) { sub = 1; Ui.refresh.run(); } }),
                Ui.pill("meds", sub == 2, new View.OnClickListener() { @Override public void onClick(View v) { sub = 2; Ui.refresh.run(); } })));
        if (sub == 0) today(c); else if (sub == 1) history(c); else meds(c);
    }

    // ---------- PIN ----------
    static void pinGate(LinearLayout c) {
        c.addView(Ui.sub("this tab is locked"));
        final EditText f = Ui.field("PIN", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        c.addView(f);
        c.addView(Ui.button("unlock", new View.OnClickListener() { @Override public void onClick(View v) {
            if (f.getText().toString().equals(Cycle.root().optString("pin"))) { unlocked = true; Ui.hideKeyboard(f); Ui.refresh.run(); }
            else android.widget.Toast.makeText(Ui.act, "wrong PIN", android.widget.Toast.LENGTH_SHORT).show();
        } }));
    }

    // ---------- TODAY ----------
    static void today(LinearLayout c) {
        final String today = Days.today();
        List<String> starts = Cycle.starts();
        int[] st = Cycle.stats();
        boolean irregular = CycleLogic.irregular(st);
        boolean hormonal = Cycle.onHormonal();
        int day = CycleLogic.cycleDay(starts, today);
        java.util.Map<String, String> flows = Cycle.flows();

        int len = Math.max(st[0], Math.max(day, 21));
        int[] colors = new int[len];
        int ov = CycleLogic.ovulationDay(st[0]);
        String lastStart = day > 0 ? Days.shift(today, -(day - 1)) : null;
        int periodLen = 5;
        if (lastStart != null) {
            int pl = 0, nStarts = 0;
            for (String s : starts) { pl += CycleLogic.periodLength(flows, s); nStarts++; }
            if (nStarts > 0) periodLen = Math.round(pl / (float) nStarts);
        }
        for (int i = 0; i < len; i++) {
            int cd = i + 1;
            colors[i] = EMPTY;
            if (lastStart != null) {
                String f = flows.get(Days.shift(lastStart, i));
                if (CycleLogic.bleeding(f)) colors[i] = flowColor(f);
                else if ("spotting".equals(f)) colors[i] = 0xFF6A3A37;
                else if (!hormonal && cd >= ov - 5 && cd <= ov + 1 && starts.size() > 0) colors[i] = cd == ov ? OVU : FERTILE;
            }
            if (cd > len - periodLen && cd > day) colors[i] = colors[i] == EMPTY ? PREDICT : colors[i];
        }
        String big, s1, s2 = "";
        int s2c = OVU;
        if (day == 0) { big = "—"; s1 = "log your period to start"; }
        else {
            big = "day " + day;
            boolean bleedingNow = CycleLogic.bleeding(flows.get(today));
            if (bleedingNow) s1 = "period day " + day;
            else if (irregular && starts.size() > 2) {
                int a = Math.max(0, st[1] - day + 1), b = Math.max(0, st[2] - day + 1);
                s1 = a == 0 && b == 0 ? "period due any day" : "period in ~" + a + "–" + b + " days";
            } else {
                int left = st[0] - day + 1;
                s1 = left > 0 ? "period in ~" + left + " day" + (left == 1 ? "" : "s") : "period due · " + (-left + 1) + " day" + (left == 0 ? "" : "s") + " late?";
            }
            if (hormonal) { s2 = "on hormonal contraception"; s2c = 0xFF9A9A9A; }
            else if (starts.size() > 0 && day >= ov - 5 && day <= ov + 1) s2 = day == ov ? "likely ovulation day" : "fertile window (estimate)";
        }
        c.addView(new CycleRing(Ui.act, colors, day, big, s1, s2, s2c));
        TextView legend = Ui.text(hormonal ? "■ period   ■ predicted" : "■ period   ■ fertile   ■ ovulation   ■ predicted", 11, Ui.GREY);
        legend.setGravity(Gravity.CENTER);
        c.addView(legend);

        // flow
        c.addView(Ui.label("flow today"));
        String cur = Cycle.flow(today);
        String[] names = {"none", "spotting", "💧 light", "💧💧 medium", "💧💧💧 heavy"};
        List<View> fp = new ArrayList<>();
        for (int i = 0; i < Cycle.FLOWS.length; i++) {
            final String f = Cycle.FLOWS[i];
            fp.add(Ui.pill(names[i], f.equals(cur) || (cur.isEmpty() && false), new View.OnClickListener() { @Override public void onClick(View v) { Cycle.setFlow(today, f.equals(Cycle.flow(today)) ? "" : f); Ui.refresh.run(); } }));
        }
        c.addView(Ui.pillRow(fp.toArray(new View[0])));
        TextView past = Ui.text("log a past period ›", 13, Ui.GREY);
        past.setPadding(0, Ui.dp(4), 0, 0);
        past.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { pastPeriod(); } });
        c.addView(past);

        // symptoms
        c.addView(Ui.label("symptoms · tap again = worse"));
        LinearLayout wrap = Ui.col();
        LinearLayout row = null;
        int inRow = 0;
        List<String> syms = new ArrayList<>();
        for (String s : Cycle.SYMPTOMS) syms.add(s);
        JSONArray custom = Db.arr(Cycle.root(), "symptoms");
        for (int i = 0; i < custom.length(); i++) syms.add(custom.optString(i));
        for (final String s : syms) {
            int lvl = Cycle.symptom(today, s);
            String dots = lvl == 0 ? "" : "  " + (lvl == 1 ? "●○○" : lvl == 2 ? "●●○" : "●●●");
            TextView p = Ui.pill(s + dots, lvl > 0, new View.OnClickListener() { @Override public void onClick(View v) { Cycle.setSymptom(today, s, (Cycle.symptom(today, s) + 1) % 4); Ui.refresh.run(); } });
            if (row == null || inRow >= 3) { row = new LinearLayout(Ui.act); wrap.addView(row); inRow = 0; }
            row.addView(p);
            inRow++;
        }
        c.addView(wrap);
        TextView add = Ui.text("+ add a symptom", 13, Ui.GREY);
        add.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { textDialog("new symptom", new Ui.AddListener() { @Override public void add(String s) { Db.arr(Cycle.root(), "symptoms").put(s.toLowerCase()); Cycle.save(); Ui.refresh.run(); } }); } });
        c.addView(add);

        // meds due
        JSONArray meds = Cycle.meds();
        boolean anyDaily = false;
        for (int i = 0; i < meds.length(); i++) {
            final JSONObject m = meds.optJSONObject(i);
            if (!m.optString("stopped").isEmpty() || !Cycle.isDaily(m)) continue;
            if (!anyDaily) { c.addView(Ui.label("meds today")); anyDaily = true; }
            boolean taken = Cycle.takenOn(m, today), brk = Cycle.breakDay(m, today);
            LinearLayout r = Ui.row();
            r.addView(Ui.check(taken));
            r.addView(Ui.text(m.optString("name"), 17, taken ? Ui.WHITE : Ui.SOFT), Ui.grow());
            r.addView(Ui.text(brk ? "break day" : taken ? "✓ taken" : "due", 13, brk ? Ui.GREY : taken ? Ui.GREEN : Ui.ORANGE));
            r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { Db.toggle(Db.arr(m, "taken"), today, !Cycle.takenOn(m, today)); Cycle.save(); Ui.refresh.run(); } });
            c.addView(r);
            int pd = Cycle.packDay(m, today);
            if (pd > 0) c.addView(packDots(m, pd));
            c.addView(Ui.divider());
        }
        c.addView(Ui.hint("estimates only — never use the fertile window as contraception"));
    }

    static int flowColor(String f) {
        return "heavy".equals(f) ? 0xFFE5534B : "medium".equals(f) ? 0xFFC9443D : 0xFF9A3E39;
    }

    static View packDots(JSONObject m, int pd) {
        LinearLayout r = new LinearLayout(Ui.act);
        r.setPadding(Ui.dp(36), 0, 0, Ui.dp(8));
        int len = m.optInt("packLen"), active = m.optInt("activeDays", len);
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= len; i++) {
            sb.append(i < pd ? "●" : i == pd ? "◉" : i > active ? "◌" : "○");
            if (i % 7 == 0) sb.append("  ");
        }
        TextView t = Ui.text(sb.toString() + "   day " + pd + "/" + len, 12, Ui.GREY);
        r.addView(t);
        return r;
    }

    // ---------- HISTORY ----------
    static void history(LinearLayout c) {
        java.util.Map<String, String> flows = Cycle.flows();
        List<String> starts = Cycle.starts();
        List<Integer> lens = CycleLogic.lengths(starts);
        int[] st = CycleLogic.stats(lens);
        if (starts.isEmpty()) {
            c.addView(Ui.hint("no periods logged yet. log today's flow, or add past periods on the today screen."));
            return;
        }
        if (!lens.isEmpty()) {
            c.addView(Ui.label("cycle length · last " + Math.min(8, lens.size())));
            LinearLayout bars = new LinearLayout(Ui.act);
            bars.setGravity(Gravity.BOTTOM);
            bars.setPadding(0, Ui.dp(6), 0, 0);
            List<Integer> show = lens.subList(Math.max(0, lens.size() - 8), lens.size());
            for (int L : show) {
                LinearLayout col = Ui.col();
                col.setGravity(Gravity.CENTER_HORIZONTAL);
                View b = new View(Ui.act);
                int dev = Math.abs(L - st[0]);
                b.setBackgroundColor(dev > 7 ? Ui.RED : dev > 4 ? Ui.ORANGE : Ui.WHITE);
                col.addView(b, new LinearLayout.LayoutParams(Ui.dp(16), Ui.dp(Math.max(8, (L - 18) * 3))));
                col.addView(Ui.text(String.valueOf(L), 11, Ui.GREY));
                bars.addView(col, Ui.grow());
            }
            c.addView(bars);
            c.addView(Ui.text("average " + st[0] + " days · range " + st[1] + "–" + st[2]
                    + (CycleLogic.irregular(st) ? " · irregular, so predictions show a range" : " · fairly regular"), 13, CycleLogic.irregular(st) ? Ui.ORANGE : Ui.GREY));
        }
        int pl = 0;
        for (String s : starts) pl += CycleLogic.periodLength(flows, s);
        c.addView(Ui.text("periods last about " + Math.round(pl / (float) starts.size()) + " days", 13, Ui.GREY));

        // patterns
        List<String> notes = patterns(flows, starts);
        if (!notes.isEmpty()) {
            c.addView(Ui.label("patterns"));
            for (String n : notes) c.addView(Ui.text("· " + n, 14, Ui.SOFT));
        }

        c.addView(Ui.label("periods · hold to delete"));
        for (int i = starts.size() - 1; i >= 0; i--) {
            final String s = starts.get(i);
            final int L = CycleLogic.periodLength(flows, s);
            LinearLayout r = new LinearLayout(Ui.act);
            r.setPadding(0, Ui.dp(9), 0, Ui.dp(9));
            r.addView(Ui.text(Days.pretty(s), 15, Ui.SOFT), Ui.grow());
            r.addView(Ui.text(L + " days", 14, Ui.GREY));
            r.setOnLongClickListener(new View.OnLongClickListener() { @Override public boolean onLongClick(View v) {
                Ui.confirm("Delete the period starting " + Days.pretty(s) + "?", "delete", new Runnable() { @Override public void run() {
                    for (int k = -1; k < L + 1; k++) { String d = Days.shift(s, k); if (!Cycle.flow(d).isEmpty()) Cycle.setFlow(d, ""); }
                    Ui.refresh.run();
                } });
                return true;
            } });
            c.addView(r);
            c.addView(Ui.divider());
        }
        TextView pin = Ui.text(Cycle.pinSet() ? "change or remove the PIN for this tab ›" : "lock this tab with a PIN ›", 13, Ui.GREY);
        pin.setPadding(0, Ui.dp(18), 0, 0);
        pin.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { pinDialog(); } });
        c.addView(pin);
    }

    /** Which cycle days each symptom usually shows up on; gym intensity on period days. */
    static List<String> patterns(java.util.Map<String, String> flows, List<String> starts) {
        List<String> out = new ArrayList<>();
        JSONObject days = Cycle.root().optJSONObject("days");
        if (days == null) return out;
        Map<String, List<Integer>> symDays = new HashMap<>();
        java.util.Iterator<String> it = days.keys();
        while (it.hasNext()) {
            String d = it.next();
            int cd = CycleLogic.cycleDay(starts, d);
            JSONObject sym = days.optJSONObject(d).optJSONObject("sym");
            if (cd <= 0 || sym == null) continue;
            java.util.Iterator<String> si = sym.keys();
            while (si.hasNext()) {
                String s = si.next();
                if (!symDays.containsKey(s)) symDays.put(s, new ArrayList<Integer>());
                symDays.get(s).add(cd);
            }
        }
        int[] st = CycleLogic.stats(CycleLogic.lengths(starts));
        for (Map.Entry<String, List<Integer>> e : symDays.entrySet()) {
            if (e.getValue().size() < 3) continue;
            java.util.Collections.sort(e.getValue());
            List<Integer> v = e.getValue();
            int lo = v.get(v.size() / 4), hi = v.get(v.size() * 3 / 4);
            int fromEnd = st[0] - hi + 1;
            if (lo >= st[0] - 10) out.add(e.getKey() + " usually comes ~" + Math.max(1, st[0] - lo + 1) + " days before your period");
            else out.add(e.getKey() + " usually on days " + lo + (hi != lo ? "–" + hi : ""));
        }
        // gym intensity: period days vs other days
        double pSum = 0, oSum = 0; int pN = 0, oN = 0;
        JSONArray s = Gym.sessions();
        for (int i = 0; i < s.length(); i++) {
            JSONObject o = s.optJSONObject(i);
            int in = o.optInt("intensity");
            if (in <= 0) continue;
            if (CycleLogic.bleeding(flows.get(o.optString("date")))) { pSum += in; pN++; } else { oSum += in; oN++; }
        }
        if (pN >= 2 && oN >= 2) {
            double diff = oSum / oN - pSum / pN;
            if (Math.abs(diff) >= 0.8) out.add("gym intensity is ~" + Ui.fmt(Math.round(Math.abs(diff) * 10) / 10.0) + (diff > 0 ? " lower" : " higher") + " on period days");
        }
        return out;
    }

    // ---------- MEDS ----------
    static void meds(LinearLayout c) {
        c.addView(Ui.sub("contraception, PCOS meds, supplements, anything"));
        JSONArray meds = Cycle.meds();
        for (int i = 0; i < meds.length(); i++) {
            final JSONObject m = meds.optJSONObject(i);
            boolean on = m.optString("stopped").isEmpty();
            LinearLayout r = Ui.row();
            LinearLayout col = Ui.col();
            LinearLayout top = new LinearLayout(Ui.act);
            top.addView(Ui.text(m.optString("name"), 17, on ? Ui.SOFT : Ui.DIM));
            top.addView(Ui.text("  " + m.optString("purpose"), 11, Ui.GREY));
            col.addView(top);
            String info = m.optString("type") + (Cycle.isDaily(m) ? " · daily" : "")
                    + (m.optString("replaceBy").isEmpty() ? "" : " · replace by " + Days.pretty(m.optString("replaceBy")))
                    + (on ? "" : " · stopped " + Days.prettyShort(m.optString("stopped")));
            col.addView(Ui.text(info, 12, Ui.DIM));
            if (on && !m.optString("replaceBy").isEmpty()) {
                int left = Days.between(Days.today(), m.optString("replaceBy"));
                if (left <= 30) col.addView(Ui.text(left < 0 ? "replacement overdue" : "replace in " + left + " days", 12, Ui.ORANGE));
            }
            r.addView(col, Ui.grow());
            r.addView(Ui.text(on ? "on" : "off", 13, on ? Ui.GREEN : Ui.DIM));
            r.setOnLongClickListener(new View.OnLongClickListener() { @Override public boolean onLongClick(View v) { medOptions(m); return true; } });
            c.addView(r);
            c.addView(Ui.divider());
        }
        c.addView(Ui.addField("add a medicine or contraceptive", new Ui.AddListener() { @Override public void add(String s) { addMedFlow(s); } }));
        c.addView(Ui.hint("hold one to stop it, set a new pack start, or delete"));
    }

    static void addMedFlow(final String name) {
        Ui.choose(name + " · what is it?", Cycle.MED_TYPES, new Ui.Choice() { @Override public void pick(int which) {
            final String type = Cycle.MED_TYPES[which];
            Ui.choose("what's it for?", Cycle.PURPOSES, purposePick(name, type));
        } });
    }

    static Ui.Choice purposePick(final String name, final String type) {
        return new Ui.Choice() { @Override public void pick(int which) {
            try {
                final JSONObject m = new JSONObject();
                m.put("id", Db.newId());
                m.put("name", name.toLowerCase());
                m.put("type", type);
                m.put("purpose", Cycle.PURPOSES[which]);
                m.put("start", Days.today());
                m.put("stopped", "");
                m.put("taken", new JSONArray());
                boolean pill = type.startsWith("pill");
                m.put("daily", pill);
                if (type.equals("pill (combined)")) { m.put("packLen", 28); m.put("activeDays", 21); m.put("packStart", Days.today()); }
                if (type.equals("pill (progestin-only)")) { m.put("packLen", 28); m.put("activeDays", 28); m.put("packStart", Days.today()); }
                Cycle.meds().put(m);
                Cycle.save();
                if (type.startsWith("other")) {
                    Ui.choose("take it every day?", new String[]{"yes, daily", "no"}, dailyPick(m));
                } else if (!pill && !type.equals("other medicine / supplement")) {
                    pickDate("replace / next dose by (optional)", new CycleTab.DatePicked() { @Override public void got(String date) { setM(m, "replaceBy", date); } });
                } else if (pill) {
                    android.widget.Toast.makeText(Ui.act, "pack starts today. hold it in meds to change the pack start.", android.widget.Toast.LENGTH_LONG).show();
                }
                Ui.refresh.run();
            } catch (Exception ignored) { }
        } };
    }

    static Ui.Choice dailyPick(final JSONObject m) {
        return new Ui.Choice() { @Override public void pick(int which) { setM(m, "daily", which == 0); Ui.refresh.run(); } };
    }

    static void setM(JSONObject m, String k, Object v) { try { m.put(k, v); } catch (Exception ignored) { } Cycle.save(); Ui.refresh.run(); }

    static void medOptions(final JSONObject m) {
        final boolean on = m.optString("stopped").isEmpty();
        List<String> it = new ArrayList<>();
        it.add(on ? "stop (keeps history)" : "start again");
        if (m.optInt("packLen") > 0) it.add("today is day 1 of a new pack");
        it.add("set replace / next dose date");
        it.add(Cycle.isDaily(m) ? "not daily" : "make it daily");
        it.add("delete");
        final String[] arr = it.toArray(new String[0]);
        Ui.choose(m.optString("name"), arr, new Ui.Choice() { @Override public void pick(int which) {
            String p = arr[which];
            if (p.startsWith("stop")) setM(m, "stopped", Days.today());
            else if (p.startsWith("start again")) setM(m, "stopped", "");
            else if (p.startsWith("today is day 1")) setM(m, "packStart", Days.today());
            else if (p.startsWith("set replace")) pickDate("replace / next dose by", new CycleTab.DatePicked() { @Override public void got(String date) { setM(m, "replaceBy", date); } });
            else if (p.equals("not daily")) setM(m, "daily", false);
            else if (p.equals("make it daily")) setM(m, "daily", true);
            else Ui.confirm("Delete " + m.optString("name") + "?", "delete", new Runnable() { @Override public void run() {
                JSONArray a = Cycle.meds();
                int k = Db.indexOfId(a, m.optLong("id"));
                if (k >= 0) a.remove(k);
                Cycle.save();
                Ui.refresh.run();
            } });
        } });
    }

    // ---------- dialogs ----------
    interface DatePicked { void got(String date); }

    static void pickDate(String title, final DatePicked cb) {
        Calendar c = Calendar.getInstance();
        DatePickerDialog dlg = new DatePickerDialog(Ui.act, new DatePickerDialog.OnDateSetListener() {
            @Override public void onDateSet(DatePicker v, int y, int mo, int d) { cb.got(String.format(Locale.US, "%04d-%02d-%02d", y, mo + 1, d)); }
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        dlg.setTitle(title);
        dlg.show();
    }

    static void pastPeriod() {
        pickDate("first day of that period", new CycleTab.DatePicked() { @Override public void got(String date) { GymTab.numberDialog("how many days did it last?", new GymTab.Num() { @Override public void got(double n) {
            int days = (int) Math.max(1, Math.min(12, Math.round(n)));
            for (int i = 0; i < days; i++) Cycle.setFlow(Days.shift(date, i), i < 2 ? "heavy" : i < 4 ? "medium" : "light");
            Ui.refresh.run();
        } }); } });
    }

    static void textDialog(String title, final Ui.AddListener cb) {
        final EditText f = Ui.field(title, InputType.TYPE_CLASS_TEXT);
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(24), Ui.dp(8), Ui.dp(24), 0);
        box.addView(f);
        new AlertDialog.Builder(Ui.act).setTitle(title).setView(box)
                .setPositiveButton("add", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) { if (!f.getText().toString().trim().isEmpty()) cb.add(f.getText().toString().trim()); } })
                .setNegativeButton("cancel", null).show();
    }

    static void pinDialog() {
        final EditText f = Ui.field("new 4-digit PIN (leave empty to remove)", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(24), Ui.dp(8), Ui.dp(24), 0);
        box.addView(Ui.text("asked once each time you open track. if you forget it, it can only be reset by reinstalling track (your backups keep your data).", 12, Ui.GREY));
        box.addView(f);
        new AlertDialog.Builder(Ui.act).setTitle("cycle tab PIN").setView(box)
                .setPositiveButton("save", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                    try { Cycle.root().put("pin", f.getText().toString().trim()); } catch (Exception ignored) { }
                    Cycle.save();
                    unlocked = true;
                    Ui.refresh.run();
                } }).setNegativeButton("cancel", null).show();
    }
}
