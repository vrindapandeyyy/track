package com.local.track;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Shared look: black, thin white text, no icons. */
public final class Ui {
    public static final int WHITE = Color.WHITE, SOFT = 0xFFDDDDDD, GREY = 0xFF8A8A8A, DIM = 0xFF4A4A4A,
            LINE = 0xFF1C1C1C, ORANGE = 0xFFFF9F43, GREEN = 0xFF6BCB77, BLUE = 0xFF7CC4FF, RED = 0xFFE5534B;

    public static Activity act;
    public static Runnable refresh;          // re-render current tab
    public interface TabSwitch { void go(int tab); }
    public static TabSwitch goTab;

    public static int dp(float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, act.getResources().getDisplayMetrics());
    }

    public static TextView text(String s, float sp, int color) {
        TextView t = new TextView(act);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        return t;
    }

    public static TextView heading(String s) {
        TextView t = text(s, 34, WHITE);
        t.setTypeface(Typeface.create("sans-serif-thin", Typeface.NORMAL));
        t.setPadding(0, dp(6), 0, dp(2));
        return t;
    }

    public static TextView sub(String s) {
        TextView t = text(s, 14, GREY);
        t.setPadding(0, 0, 0, dp(10));
        return t;
    }

    public static TextView label(String s) {
        TextView t = text(s.toUpperCase(), 10.5f, GREY);
        t.setLetterSpacing(0.15f);
        t.setPadding(0, dp(22), 0, dp(6));
        return t;
    }

    public static TextView hint(String s) {
        TextView t = text(s, 12, DIM);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(18), 0, dp(4));
        return t;
    }

    public static View divider() {
        View v = new View(act);
        v.setBackgroundColor(LINE);
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        return v;
    }

    public static LinearLayout row() {
        LinearLayout r = new LinearLayout(act);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(12), 0, dp(12));
        return r;
    }

    public static LinearLayout col() {
        LinearLayout r = new LinearLayout(act);
        r.setOrientation(LinearLayout.VERTICAL);
        return r;
    }

    public static LinearLayout.LayoutParams grow() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    }

    public static TextView check(boolean on) {
        TextView c = text(on ? "●" : "○", 20, on ? WHITE : GREY);
        c.setPadding(0, 0, dp(16), 0);
        return c;
    }

    public static void strike(TextView t) {
        t.setPaintFlags(t.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        t.setTextColor(DIM);
    }

    public static TextView pill(String label, boolean on, View.OnClickListener l) {
        TextView t = text(label, 14, on ? Color.BLACK : GREY);
        t.setPadding(dp(14), dp(7), dp(14), dp(7));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(20));
        if (on) bg.setColor(WHITE); else bg.setStroke(dp(1), DIM);
        t.setBackground(bg);
        t.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, dp(8), dp(8));
        t.setLayoutParams(lp);
        return t;
    }

    public static HorizontalScrollView pillRow(View... pills) {
        HorizontalScrollView hs = new HorizontalScrollView(act);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout l = new LinearLayout(act);
        for (View p : pills) l.addView(p);
        hs.addView(l);
        return hs;
    }

    public static TextView button(String label, View.OnClickListener l) {
        TextView t = text(label, 15, WHITE);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(12), dp(10), dp(12), dp(10));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(dp(22));
        bg.setStroke(dp(1), WHITE);
        t.setBackground(bg);
        t.setOnClickListener(l);
        return t;
    }

    /** Thin progress bar. fraction 0..1 */
    public static View bar(double fraction, int color) {
        LinearLayout b = new LinearLayout(act);
        b.setBackgroundColor(LINE);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(5));
        lp.setMargins(0, dp(5), 0, dp(2));
        b.setLayoutParams(lp);
        float f = (float) Math.max(0, Math.min(1, fraction));
        View fill = new View(act);
        fill.setBackgroundColor(color);
        b.addView(fill, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, f));
        b.addView(new View(act), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1 - f));
        return b;
    }

    public interface AddListener { void add(String s); }

    public static EditText field(String hint, int inputType) {
        EditText e = new EditText(act);
        e.setHint(hint);
        e.setHintTextColor(DIM);
        e.setTextColor(WHITE);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        e.setSingleLine(true);
        e.setInputType(inputType);
        return e;
    }

    /** "+ add …" line; Enter adds. */
    public static EditText addField(String hint, final AddListener onAdd) {
        final EditText e = new EditText(act);
        e.setHint("+  " + hint);
        e.setHintTextColor(DIM);
        e.setTextColor(WHITE);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        e.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        e.setBackgroundColor(Color.TRANSPARENT);
        e.setPadding(0, dp(14), 0, dp(14));
        e.setSingleLine(true);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        e.setImeOptions(EditorInfo.IME_ACTION_DONE);
        e.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override public boolean onEditorAction(TextView v, int id, KeyEvent ev) {
                String s = e.getText().toString().trim();
                if (!s.isEmpty()) { hideKeyboard(e); onAdd.add(s); }
                return true;
            }
        });
        return e;
    }

    public static void hideKeyboard(View v) {
        InputMethodManager imm = (InputMethodManager) act.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
    }

    public static void confirm(String msg, String yes, final Runnable onYes) {
        new AlertDialog.Builder(act).setMessage(msg)
                .setPositiveButton(yes, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) { onYes.run(); }
                })
                .setNegativeButton("cancel", null).show();
    }

    public interface Choice { void pick(int which); }

    public static void choose(String title, String[] items, final Choice c) {
        new AlertDialog.Builder(act).setTitle(title)
                .setItems(items, new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) { c.pick(w); }
                }).show();
    }

    public static double num(EditText e) {
        try { return Double.parseDouble(e.getText().toString().trim().replace(',', '.')); }
        catch (Exception x) { return 0; }
    }

    public static String fmt(double v) {
        return v == Math.floor(v) ? String.valueOf((long) v) : String.valueOf(Math.round(v * 10) / 10.0);
    }

    // ---------- units (data is always stored in kg and cm) ----------
    public static final double LB = 2.20462, IN = 2.54;
    public static JSONSettings settings() { return new JSONSettings(); }
    public static String wUnit() { return Db.get("settings").optString("w", "kg"); }
    public static String lUnit() { return Db.get("settings").optString("l", "cm"); }
    public static void setUnits(String w, String l) {
        try { Db.get("settings").put("w", w); Db.get("settings").put("l", l); } catch (Exception ignored) { }
        Db.save("settings");
    }
    /** kg -> number in the chosen unit */
    public static double w(double kg) { return "lb".equals(wUnit()) ? kg * LB : kg; }
    public static double wToKg(double v, String unit) { return "lb".equals(unit) ? v / LB : v; }
    public static String wTxt(double kg) { return fmt(Math.round(w(kg) * 10) / 10.0) + " " + wUnit(); }
    /** "61.4 kg · 135.4 lb" */
    public static String wBoth(double kg) { return fmt(Math.round(kg * 10) / 10.0) + " kg · " + fmt(Math.round(kg * LB * 10) / 10.0) + " lb"; }
    public static String lBoth(double cm) { return fmt(Math.round(cm * 10) / 10.0) + " cm · " + fmt(Math.round(cm / IN * 10) / 10.0) + " in"; }
    public static double l(double cm) { return "in".equals(lUnit()) ? cm / IN : cm; }
    public static String feet(double cm) { int inch = (int) Math.round(cm / IN); return (inch / 12) + "′" + (inch % 12) + "″"; }

    /** tiny holder so other classes can read settings without touching Db directly */
    public static final class JSONSettings { }
}
