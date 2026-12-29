package com.local.track;

/**
 * Daily targets from body + training. Pure Java (unit-tested).
 *   BMR: Mifflin–St Jeor.  Activity: 1.3 (student baseline) + training from the gym log.
 *   Goal adjusts calories. Protein 1.2–2.2 g/kg by training and goal. Fat ~27% kcal. Carbs = rest.
 *   Micros: "optimal" targets where evidence supports going above the RDA, otherwise ICMR-NIN 2020.
 */
public final class Targets {
    public double bmr, factor, trainingKcal, tdee, goalPct, kcal, protein, proteinPerKg, fat, carbs, fibre;
    public double iron, calcium, vitc, b12, vitd, magnesium, potassium, omega3, zinc;
    public String explain = "";

    /**
     * @param sessionsPerWeek gym sessions with logged sets, averaged over 2 weeks
     * @param avgIntensity    1–10 (0 if never rated -> treated as 6)
     * @param cardioMinPerWeek minutes of logged cardio per week
     * @param setsPerWeek     strength sets per week
     */
    public static Targets compute(double kg, double cm, int age, boolean female, String goal,
                                  double sessionsPerWeek, double avgIntensity, double cardioMinPerWeek, double setsPerWeek) {
        Targets t = new Targets();
        if (avgIntensity <= 0) avgIntensity = 6;
        double iF = avgIntensity / 7.0;

        t.bmr = 10 * kg + 6.25 * cm - 5 * age + (female ? -161 : 5);
        // training: every weekly session adds ~0.045 to the activity factor, scaled by how hard it was
        t.factor = 1.3 + Math.min(0.45, 0.045 * sessionsPerWeek * iF + 0.0015 * setsPerWeek * iF);
        // cardio: ~6 kcal/min at moderate effort
        t.trainingKcal = cardioMinPerWeek * 6 * iF / 7.0;
        t.tdee = t.bmr * t.factor + t.trainingKcal;

        if ("lose fat".equals(goal)) t.goalPct = -0.18;
        else if ("lose fat slowly".equals(goal)) t.goalPct = -0.10;
        else if ("build muscle slowly".equals(goal)) t.goalPct = 0.05;
        else if ("build muscle".equals(goal)) t.goalPct = 0.10;
        else t.goalPct = 0;
        t.kcal = Math.round(t.tdee * (1 + t.goalPct) / 10.0) * 10;
        double floor = female ? 1300 : 1500;
        if (t.kcal < floor) t.kcal = floor;

        // protein g/kg
        double g;
        if (sessionsPerWeek < 1.5) g = 1.2;
        else if (sessionsPerWeek < 3) g = 1.6;
        else g = 1.8;
        if (setsPerWeek > 60) g += 0.1;
        if (t.goalPct < 0 && sessionsPerWeek >= 2) g += 0.2;        // keep muscle while losing fat
        if (t.goalPct > 0) g += 0.1;
        t.proteinPerKg = Math.min(2.2, g);
        t.protein = Math.round(kg * t.proteinPerKg);
        t.fat = Math.round(t.kcal * 0.27 / 9);
        t.carbs = Math.max(100, Math.round((t.kcal - t.protein * 4 - t.fat * 9) / 4));
        t.fibre = Math.max(30, Math.min(38, Math.round(t.kcal / 1000.0 * 14)));

        // micros (adult 19–50)
        t.iron = female ? 29 : 19;           // ICMR-NIN 2020
        t.calcium = 1000;                    // ICMR-NIN 2020
        t.b12 = 2.2;                         // ICMR-NIN 2020
        t.zinc = female ? 13.2 : 17;         // ICMR-NIN 2020
        t.vitc = 150;                        // optimal range 100–200
        t.vitd = 25;                         // optimal range 25–50 mcg (1000–2000 IU)
        t.magnesium = female ? 400 : 450;    // upper end for active adults
        t.potassium = female ? 4000 : 4700;  // upper end
        t.omega3 = female ? 1.5 : 2.0;       // ALA + EPA/DHA, g

        t.explain = "base (BMR): " + r(t.bmr) + " kcal from " + fmt(kg) + " kg, " + fmt(cm) + " cm, " + age + " y\n"
                + "activity: ×" + String.format(java.util.Locale.US, "%.2f", t.factor) + " from " + fmt(sessionsPerWeek) + " sessions/wk at "
                + fmt(avgIntensity) + "/10, " + r(setsPerWeek) + " sets/wk\n"
                + "cardio: +" + r(t.trainingKcal) + " kcal/day from " + r(cardioMinPerWeek) + " min/wk\n"
                + "maintenance: " + r(t.tdee) + " kcal\n"
                + "goal (" + (goal == null ? "maintain" : goal) + "): " + (t.goalPct >= 0 ? "+" : "") + r(t.goalPct * 100) + "% → " + r(t.kcal) + " kcal\n"
                + "protein: " + fmt(t.proteinPerKg) + " g/kg → " + r(t.protein) + " g\n"
                + "fat: 27% → " + r(t.fat) + " g   ·   carbs: the rest → " + r(t.carbs) + " g\n"
                + "fibre: " + r(t.fibre) + " g";
        return t;
    }

    static String r(double v) { return String.valueOf(Math.round(v)); }
    static String fmt(double v) { double x = Math.round(v * 10) / 10.0; return x == Math.floor(x) ? String.valueOf((long) x) : String.valueOf(x); }

    /** Safe upper limits (mostly matter with supplements). 0 = no limit tracked. */
    public static double upper(String nutrient) {
        switch (nutrient) {
            case "iron": return 45;
            case "calcium": return 2500;
            case "vitd": return 100;
            case "vitc": return 2000;
            case "zinc": return 40;
            default: return 0;
        }
    }
}
