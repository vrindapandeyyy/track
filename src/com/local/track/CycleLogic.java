package com.local.track;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Period maths. Pure Java (unit-tested). flows: date -> none|spotting|light|medium|heavy */
public final class CycleLogic {

    public static boolean bleeding(String f) { return "light".equals(f) || "medium".equals(f) || "heavy".equals(f); }

    /** First day of each period: a bleeding day with no bleeding on the 2 days before. */
    public static List<String> starts(Map<String, String> flows) {
        List<String> days = new ArrayList<>();
        for (Map.Entry<String, String> e : flows.entrySet()) if (bleeding(e.getValue())) days.add(e.getKey());
        Collections.sort(days);
        List<String> out = new ArrayList<>();
        for (String d : days) {
            if (bleeding(flows.get(Days.shift(d, -1))) || bleeding(flows.get(Days.shift(d, -2)))) continue;
            out.add(d);
        }
        return out;
    }

    /** Cycle lengths between consecutive starts (only plausible ones, 15–90 days). */
    public static List<Integer> lengths(List<String> starts) {
        List<Integer> out = new ArrayList<>();
        for (int i = 1; i < starts.size(); i++) {
            int n = Days.between(starts.get(i - 1), starts.get(i));
            if (n >= 15 && n <= 90) out.add(n);
        }
        return out;
    }

    public static int periodLength(Map<String, String> flows, String start) {
        int n = 0;
        String d = start;
        while (n < 15 && (bleeding(flows.get(d)) || "spotting".equals(flows.get(d)) && bleeding(flows.get(Days.shift(d, 1))))) { n++; d = Days.shift(d, 1); }
        return Math.max(1, n);
    }

    /** {avg, min, max} over the last 6 cycles; defaults to 28 with no history. */
    public static int[] stats(List<Integer> lengths) {
        if (lengths.isEmpty()) return new int[]{28, 28, 28};
        List<Integer> last = lengths.subList(Math.max(0, lengths.size() - 6), lengths.size());
        int sum = 0, mn = 999, mx = 0;
        for (int v : last) { sum += v; mn = Math.min(mn, v); mx = Math.max(mx, v); }
        return new int[]{Math.round(sum / (float) last.size()), mn, mx};
    }

    public static boolean irregular(int[] st) { return st[2] - st[1] > 7; }

    /** Day of cycle for 'today' (1 = first period day), or 0 if unknown. */
    public static int cycleDay(List<String> starts, String today) {
        if (starts.isEmpty()) return 0;
        String last = null;
        for (String s : starts) if (s.compareTo(today) <= 0) last = s;
        return last == null ? 0 : Days.between(last, today) + 1;
    }

    /** Ovulation day of cycle, assuming a ~14-day luteal phase. */
    public static int ovulationDay(int avgLen) { return Math.max(8, avgLen - 14); }
}
