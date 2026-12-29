package com.local.track;

/**
 * Progressive-overload coach. Pure Java (unit-tested).
 * Input: each past session's top set for one exercise, oldest first.
 */
public final class Overload {

    public static double e1rm(double w, int r) { return w * (1 + r / 30.0); }

    /** Weight step by equipment: machines/cables usually 2.5–5, dumbbells 1–2, bodyweight adds reps. */
    public static double step(String equip, double w) {
        if ("bodyweight".equals(equip)) return 0;
        if ("free".equals(equip) && w < 12) return 1;      // small dumbbells
        return 2.5;
    }

    /**
     * Returns a short hint, or null.
     *  - same weight 2 sessions in a row and reps >= 8 on both  -> go heavier
     *  - bodyweight: reps >= 12 twice                            -> add reps / harder variation
     *  - no e1RM improvement across the last 4 sessions          -> plateau, suggest a lighter week
     */
    /** Step in the unit the weights are shown in. */
    public static double stepFor(String equip, double w, String unit) {
        if (!"lb".equals(unit)) return step(equip, w);
        if ("bodyweight".equals(equip)) return 0;
        if ("free".equals(equip) && w < 25) return 2.5;
        return 5;
    }

    public static String hint(double[] w, int[] r, String equip) { return hint(w, r, equip, "kg"); }

    public static String hint(double[] w, int[] r, String equip, String unit) {
        int n = w.length;
        if (n < 2) return null;
        double lw = w[n - 1], pw = w[n - 2];
        int lr = r[n - 1], pr = r[n - 2];

        if (n >= 4) {
            double before = 0, recent = 0;
            for (int i = 0; i < n - 3; i++) before = Math.max(before, e1rm(w[i], r[i]));
            for (int i = n - 3; i < n; i++) recent = Math.max(recent, e1rm(w[i], r[i]));
            if (before > 0 && recent <= before * 1.005)
                return "plateau: no progress in 3 sessions. try a lighter week (~" + Ui0.fmt(lw * 0.9) + "), then build back up";
        }
        if ("bodyweight".equals(equip) || lw == 0) {
            if (lr >= 12 && pr >= 12) return "↑ " + lr + " reps twice: add 2 reps or a harder variation";
            return null;
        }
        if (lw == pw && lr >= 8 && pr >= 8) {
            double nw = lw + stepFor(equip, lw, unit);
            int nr = Math.max(5, Math.min(lr, pr) - 2);
            return "↑ " + Ui0.fmt(lw) + "×" + lr + " twice: try " + Ui0.fmt(nw) + " × " + nr;
        }
        if (lw == pw && lr > pr) return "↗ more reps than last time. keep going at " + Ui0.fmt(lw);
        return null;
    }

    /** Formatting without Android (so this class can be tested on a plain JVM). */
    static final class Ui0 {
        static String fmt(double v) {
            double r = Math.round(v * 2) / 2.0;    // nearest 0.5
            return r == Math.floor(r) ? String.valueOf((long) r) : String.valueOf(r);
        }
    }
}
