package com.local.track;

import java.util.Set;

/**
 * Streak maths. Pure Java (unit-tested).
 * frozen = days that neither break nor add to a streak (manual freezes + sick days).
 */
public final class Streaks {

    /** Daily habit: consecutive done days ending today (today not done yet doesn't break it). */
    public static int daily(Set<String> done, Set<String> frozen, String today) {
        String d = today;
        if (!done.contains(d)) d = Days.shift(d, -1);         // today still open
        int n = 0, guard = 0;
        while (guard++ < 5000) {
            if (done.contains(d)) { n++; d = Days.shift(d, -1); }
            else if (frozen.contains(d)) { d = Days.shift(d, -1); }
            else break;
        }
        return n;
    }

    public static int bestDaily(Set<String> done, Set<String> frozen) {
        int best = 0;
        for (String start : done) {
            // only count from the last day of a run
            String next = Days.shift(start, 1);
            while (frozen.contains(next)) next = Days.shift(next, 1);
            if (done.contains(next)) continue;
            int n = 0, guard = 0;
            String d = start;
            while (guard++ < 5000) {
                if (done.contains(d)) { n++; d = Days.shift(d, -1); }
                else if (frozen.contains(d)) d = Days.shift(d, -1);
                else break;
            }
            best = Math.max(best, n);
        }
        return best;
    }

    /** Times needed in the week starting monday, reduced for frozen days. */
    public static int weeklyNeed(int perWeek, Set<String> frozen, String monday) {
        int frozenDays = 0;
        for (int i = 0; i < 7; i++) if (frozen.contains(Days.shift(monday, i))) frozenDays++;
        return (int) Math.ceil(perWeek * (7 - frozenDays) / 7.0);
    }

    public static int countInWeek(Set<String> done, String monday) {
        int n = 0;
        for (int i = 0; i < 7; i++) if (done.contains(Days.shift(monday, i))) n++;
        return n;
    }

    /** "X times a week" habit: consecutive weeks that hit the target. This week counts once it's met. */
    public static int weekly(Set<String> done, Set<String> frozen, int perWeek, String today) {
        String monday = Days.weekStart(today);
        int n = 0;
        if (countInWeek(done, monday) >= weeklyNeed(perWeek, frozen, monday)) n++;
        String w = Days.shift(monday, -7);
        for (int guard = 0; guard < 600; guard++) {
            int need = weeklyNeed(perWeek, frozen, w);
            if (need == 0) { w = Days.shift(w, -7); continue; }        // fully frozen week
            if (countInWeek(done, w) >= need) { n++; w = Days.shift(w, -7); }
            else break;
        }
        return n;
    }

    public static String fire(int n, boolean weekly) {
        String unit = weekly ? (n == 1 ? " wk" : " wks") : "";
        if (n <= 0) return "·  0" + unit;
        String f = n >= (weekly ? 26 : 100) ? "🔥🔥🔥🔥" : n >= (weekly ? 12 : 30) ? "🔥🔥🔥" : n >= (weekly ? 4 : 7) ? "🔥🔥" : "🔥";
        return f + " " + n + unit;
    }
}
