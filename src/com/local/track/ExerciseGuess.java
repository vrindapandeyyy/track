package com.local.track;

import java.util.Locale;

/**
 * Works out which muscles an exercise trains (and usually its equipment) from its name.
 * Pure Java (unit-tested). Order matters: specific names are checked before general ones.
 */
public final class ExerciseGuess {

    public static final class Result {
        public String primary;          // null = unknown, "cardio" for cardio
        public String[] secondary = new String[0];
        public String equip;            // null = couldn't tell
    }

    /** {keywords (| separated), primary, secondary (, separated)} */
    static final String[][] RULES = {
        {"bulgarian|split squat|lunge|step up|step-up|stepup", "quads", "glutes,hamstrings"},
        // ---- cardio ----
        {"treadmill| walk| hike| hill| run | running| jog| sprint| cycle| cycling| bike| spin | spinning| elliptical|cross trainer|stair|stepper|rowing machine| rower| erg |swim|skipping|skip rope|jump rope|hiit|zumba|aerobic|cardio|burpee|jumping jack", "cardio", ""},
        // ---- hamstrings / glutes / lower back ----
        {"romanian|rdl|stiff leg|stiff-leg|good morning|single leg deadlift", "hamstrings", "glutes,lower back"},
        {"deadlift|trap bar", "glutes", "hamstrings,lower back,back,quads,forearms"},
        {"hip thrust|glute bridge|bridge|glute kickback|donkey kick|frog pump", "glutes", "hamstrings"},
        {"abduct|clamshell|fire hydrant|band walk|lateral walk|monster walk", "glutes", ""},
        {"kettlebell swing|kb swing|swing", "glutes", "hamstrings,lower back"},
        {"leg curl|hamstring curl|lying curl|seated curl|nordic|glute ham", "hamstrings", "calves"},
        {"back extension|hyperextension|hyper extension|superman|reverse hyper", "lower back", "glutes,hamstrings"},
        // ---- quads ----
        {"bulgarian|split squat|lunge|step up|step-up|stepup", "quads", "glutes,hamstrings"},
        {"leg extension|sissy", "quads", ""},
        {"adduct|copenhagen", "quads", "glutes"},
        {"hack squat|leg press|pendulum", "quads", "glutes"},
        {"squat|goblet|wall sit|thruster", "quads", "glutes,hamstrings,lower back"},
        // ---- calves ----
        {"calf|calves|toe raise", "calves", ""},
        // ---- abs ----
        {"plank|crunch|sit up|situp|sit-up|leg raise|knee raise|hollow|russian twist|dead bug|deadbug|bicycle|mountain climber|woodchop|wood chop|pallof|ab wheel|rollout|roll out|toe touch|v up|v-up|side bend|flutter|scissor|l-sit|l sit|abs|core", "abs", ""},
        // ---- triceps (before chest/curl so "close grip bench", "kickback" land here) ----
        {"tricep|triceps|pushdown|push down|push-down|skull|overhead extension|french press|close grip|close-grip|jm press|diamond push|bench dip|kickback", "triceps", "chest,shoulders"},
        // ---- shoulders ----
        {"upright row", "shoulders", "upper back,biceps"},
        {"face pull|rear delt|reverse fly|reverse flye|reverse pec|rear fly", "shoulders", "upper back"},
        {"lateral raise|side raise|lat raise|side lateral|front raise|y raise|cable y|lu raise", "shoulders", ""},
        {"overhead press|shoulder press|military press|ohp|arnold|push press|landmine press|pike push", "shoulders", "triceps,upper back"},
        {"shrug", "upper back", "forearms"},
        // ---- back ----
        {"straight arm|straight-arm|pullover|pull over", "back", "triceps,chest"},
        {"chin up|chinup|chin-up", "back", "biceps,forearms"},
        {"pulldown|pull down|pull-down|pull up|pullup|pull-up|lat ", "back", "biceps,forearms,upper back"},
        {"row|rowing", "back", "upper back,biceps,forearms,shoulders"},
        // ---- forearms ----
        {"wrist|reverse curl|forearm|farmer|grip|dead hang| hang |wrist roller|plate pinch", "forearms", "upper back"},
        // ---- biceps ----
        {"hammer", "biceps", "forearms"},
        {"curl|bicep|biceps", "biceps", "forearms"},
        // ---- chest ----
        {"dip", "chest", "triceps,shoulders"},
        {"fly|flye|pec deck|peck deck|crossover|cross over|squeeze press", "chest", "shoulders"},
        {"bench|chest press|push up|pushup|push-up|floor press|svend|incline press|decline press|dumbbell press|db press|incline dumbbell|incline barbell|chest", "chest", "triceps,shoulders"},
        // ---- full body ----
        {"clean|snatch|turkish", "glutes", "quads,hamstrings,shoulders,upper back,lower back"},
    };

    static final String[][] EQUIP = {
        {"cardio", "treadmill| walk| hike| hill| run | running| jog| sprint| cycle| cycling| bike| spin | spinning| elliptical|cross trainer|stair|stepper|rowing machine| rower| erg |swim|skipping|skip rope|jump rope|hiit|zumba|aerobic|cardio|burpee|jumping jack"},
        {"cable", "cable|pushdown|push down|face pull|crossover|cross over|straight arm|pallof|woodchop|rope "},
        {"machine", "machine|smith|pec deck|peck deck|leg press|hack squat|leg extension|leg curl|lying curl|seated curl|pendulum|assisted|chest press|shoulder press machine|abduct|adduct|calf press|hyperextension|back extension"},
        {"bodyweight", "push up|pushup|push-up|pull up|pullup|pull-up|chin up|chinup|chin-up|dip|plank|crunch|sit up|situp|leg raise|knee raise|hollow|dead bug|mountain climber|superman|nordic|bodyweight|bw |glute bridge|wall sit|lunge|l-sit|bicycle|flutter|v up|clamshell|fire hydrant|donkey kick|frog pump|dead hang|pike"},
        {"free", "dumbbell|db |barbell|bb |ez|kettlebell|kb |plate|goblet|landmine|trap bar|deadlift|rdl|romanian|bench press|squat|hip thrust|shrug|farmer|preacher|hammer|skull|arnold|ohp|military|t-bar|tbar|bent over|good morning|clean|snatch|thruster|swing"},
    };

    static boolean has(String name, String keys) {
        for (String k : keys.split("\\|")) if (!k.isEmpty() && name.contains(k)) return true;
        return false;
    }

    public static Result guess(String raw) {
        String name = " " + raw.toLowerCase(Locale.US).replaceAll("[^a-z0-9\\- ]", " ").replaceAll("\\s+", " ").trim() + " ";
        Result r = new Result();
        for (String[] rule : RULES) {
            if (has(name, rule[0])) {
                r.primary = rule[1];
                r.secondary = rule[2].isEmpty() ? new String[0] : rule[2].split(",");
                break;
            }
        }
        // "leg curl" must not be biceps, "chin up" is back etc. — handled by order above.
        for (String[] e : EQUIP) if (has(name, e[1])) { r.equip = e[0]; break; }
        if ("cardio".equals(r.primary)) r.equip = "cardio";
        return r;
    }
}
