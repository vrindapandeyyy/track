package com.local.track;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.Set;

/** Date helpers + streak maths. Days are "yyyy-MM-dd" strings. Pure Java (unit-testable). */
public final class Days {
    private static SimpleDateFormat fmt() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US);
    }

    public static String today() { return fmt().format(new Date()); }

    public static String shift(String day, int delta) {
        try {
            Calendar c = Calendar.getInstance();
            c.setTime(fmt().parse(day));
            c.add(Calendar.DAY_OF_YEAR, delta);
            return fmt().format(c.getTime());
        } catch (Exception e) { return day; }
    }

    /** Whole days from a to b (b - a). */
    public static int between(String a, String b) {
        try {
            long ms = fmt().parse(b).getTime() - fmt().parse(a).getTime();
            return (int) Math.round(ms / 86400000.0);
        } catch (Exception e) { return 0; }
    }

    /**
     * Current streak: consecutive done days ending today.
     * If today isn't ticked yet, the streak from yesterday still counts (it's not broken until tomorrow).
     */
    public static int currentStreak(Set<String> done, String today) {
        String d = done.contains(today) ? today : shift(today, -1);
        int n = 0;
        while (done.contains(d)) { n++; d = shift(d, -1); }
        return n;
    }

    public static int bestStreak(Set<String> done) {
        int best = 0;
        for (String d : done) {
            if (done.contains(shift(d, -1))) continue;   // not the start of a run
            int n = 0;
            String x = d;
            while (done.contains(x)) { n++; x = shift(x, 1); }
            if (n > best) best = n;
        }
        return best;
    }

    public static String fire(int streak) {
        if (streak <= 0) return "·  0";
        String f = streak >= 100 ? "🔥🔥🔥🔥" : streak >= 30 ? "🔥🔥🔥" : streak >= 7 ? "🔥🔥" : "🔥";
        return f + " " + streak;
    }

    public static String pretty(String day) {
        try {
            return new SimpleDateFormat("d MMM yyyy", Locale.US).format(fmt().parse(day));
        } catch (Exception e) { return day; }
    }

    /** Monday of the week containing day. */
    public static String weekStart(String day) {
        try {
            Calendar c = Calendar.getInstance();
            c.setTime(new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(day));
            int dow = c.get(Calendar.DAY_OF_WEEK);           // Sun=1..Sat=7
            int back = (dow + 5) % 7;                          // Mon=0
            c.add(Calendar.DAY_OF_YEAR, -back);
            return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(c.getTime());
        } catch (Exception e) { return day; }
    }

    public static int year(String day) { try { return Integer.parseInt(day.substring(0, 4)); } catch (Exception e) { return 0; } }
    public static String month(String day) { return day.length() >= 7 ? day.substring(0, 7) : day; }

    /** 0 = Monday .. 6 = Sunday */
    public static int weekday(String day) { return Days.between(weekStart(day), day); }

    public static String prettyShort(String day) {
        try { return new SimpleDateFormat("d MMM", Locale.US).format(new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(day)); }
        catch (Exception e) { return day; }
    }
}
