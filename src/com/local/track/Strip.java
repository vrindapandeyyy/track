package com.local.track;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;

import org.json.JSONArray;

/** Sends one quiet summary line to the OSLock home screen. Nothing sensitive (no cycle/meds). */
public final class Strip {
    public static String text() {
        String today = Days.today();
        StringBuilder b = new StringBuilder();
        int best = 0;
        JSONArray h = Habits.list();
        for (int i = 0; i < h.length(); i++) best = Math.max(best, Habits.streak(h.optJSONObject(i)));
        if (best > 0) b.append("🔥 ").append(best);
        Targets t = Food.targets();
        double[] tot = Food.totals(today);
        if (t != null) add(b, "protein " + Math.round(tot[1]) + "/" + Math.round(t.protein));
        add(b, "water " + DayLog.water(today) + "/" + DayLog.waterTarget());
        if (MoneyTab.planned(Days.month(today)) > 0) {
            double left = MoneyTab.leftThisMonth();
            add(b, left >= 0 ? WishTab.rs(left) + " left" : WishTab.rs(-left) + " over");
        }
        return b.toString();
    }

    static void add(StringBuilder b, String s) { if (b.length() > 0) b.append(" · "); b.append(s); }

    public static void send(Context c) {
        try {
            Intent i = new Intent("com.local.oslock.STRIP");
            i.setComponent(new ComponentName("com.local.oslock", "com.local.oslock.StripReceiver"));
            i.putExtra("text", text());
            i.putExtra("date", Days.today());
            c.sendBroadcast(i, null);
        } catch (Exception ignored) { }
    }
}
