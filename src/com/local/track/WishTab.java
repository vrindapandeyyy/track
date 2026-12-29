package com.local.track;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** wish.json = { items:[{id,text,kind:"buy"|"do",price,saved,link,stars,next,done,doneDate,added}] } */
public final class WishTab {
    static int filter = 0;   // 0 all, 1 buy, 2 do, 3 done

    static JSONArray items() { return Db.arr(Db.get("wish"), "items"); }
    static void save() { Db.save("wish"); }

    public static void render(LinearLayout c) {
        c.addView(Ui.heading("wishlist"));
        c.addView(Ui.sub("things to buy or do, someday"));
        c.addView(Ui.pillRow(
                Ui.pill("all", filter == 0, new View.OnClickListener() { @Override public void onClick(View v) { filter = 0; Ui.refresh.run(); } }),
                Ui.pill("to buy", filter == 1, new View.OnClickListener() { @Override public void onClick(View v) { filter = 1; Ui.refresh.run(); } }),
                Ui.pill("to do", filter == 2, new View.OnClickListener() { @Override public void onClick(View v) { filter = 2; Ui.refresh.run(); } }),
                Ui.pill("done", filter == 3, new View.OnClickListener() { @Override public void onClick(View v) { filter = 3; Ui.refresh.run(); } })));

        List<JSONObject> buy = new ArrayList<>(), todo = new ArrayList<>(), done = new ArrayList<>();
        JSONArray a = items();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o.optBoolean("done")) done.add(o);
            else if ("buy".equals(o.optString("kind"))) buy.add(o);
            else todo.add(o);
        }
        Comparator<JSONObject> byStars = new Comparator<JSONObject>() {
            @Override public int compare(JSONObject x, JSONObject y) {
                int s = y.optInt("stars") - x.optInt("stars");
                return s != 0 ? s : x.optString("added").compareTo(y.optString("added"));
            }
        };
        Collections.sort(buy, byStars);
        Collections.sort(todo, byStars);

        if ((filter == 0 || filter == 1) && !buy.isEmpty()) {
            double saved = 0, price = 0;
            for (JSONObject o : buy) { saved += o.optDouble("saved", 0); price += o.optDouble("price", 0); }
            c.addView(Ui.label("to buy · " + rs(saved) + " saved of " + rs(price)));
            for (JSONObject o : buy) { c.addView(buyRow(o)); c.addView(Ui.divider()); }
        }
        if ((filter == 0 || filter == 2) && !todo.isEmpty()) {
            c.addView(Ui.label("to do"));
            for (JSONObject o : todo) { c.addView(doRow(o)); c.addView(Ui.divider()); }
        }
        if (filter == 3) {
            Collections.sort(done, new Comparator<JSONObject>() {
                @Override public int compare(JSONObject x, JSONObject y) { return y.optString("doneDate").compareTo(x.optString("doneDate")); }
            });
            if (done.isEmpty()) c.addView(Ui.hint("nothing ticked off yet"));
            for (final JSONObject o : done) {
                LinearLayout r = Ui.row();
                r.addView(Ui.check(true));
                TextView t = Ui.text(o.optString("text"), 17, Ui.DIM);
                Ui.strike(t);
                r.addView(t, Ui.grow());
                r.addView(Ui.text(Days.prettyShort(o.optString("doneDate")), 12, Ui.GREY));
                r.setOnLongClickListener(new View.OnLongClickListener() { @Override public boolean onLongClick(View v) {
                    Ui.choose(o.optString("text"), new String[]{"not done yet", "delete"}, new Ui.Choice() { @Override public void pick(int which) {
                        if (which == 0) set(o, "done", false); else remove(o);
                        Ui.refresh.run();
                    } });
                    return true;
                } });
                c.addView(r);
                c.addView(Ui.divider());
            }
        }
        if (filter != 3) {
            c.addView(Ui.addField("add something to buy or do", new Ui.AddListener() { @Override public void add(String s) { addFlow(s); } }));
            if (a.length() == 0) c.addView(Ui.hint("e.g. instant pot · resistance bands · start a tuition business"));
            else c.addView(Ui.hint("tap ○ when done · tap ★ for priority · hold for more"));
        }
    }

    static String rs(double v) { return "₹" + String.format(java.util.Locale.US, "%,d", Math.round(v)); }

    static View stars(final JSONObject o) {
        int s = o.optInt("stars");
        TextView t = Ui.text(s == 0 ? "☆" : new String(new char[s]).replace("\0", "★"), 15, s == 0 ? Ui.DIM : Ui.ORANGE);
        t.setPadding(Ui.dp(10), Ui.dp(4), 0, Ui.dp(4));
        t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { set(o, "stars", (o.optInt("stars") + 1) % 4); Ui.refresh.run(); } });
        return t;
    }

    static View buyRow(final JSONObject o) {
        LinearLayout r = Ui.row();
        TextView ck = Ui.check(false);
        ck.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { markDone(o); } });
        r.addView(ck);
        LinearLayout col = Ui.col();
        LinearLayout top = new LinearLayout(Ui.act);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(Ui.text(o.optString("text"), 18, Ui.SOFT));
        final String link = o.optString("link");
        if (!link.isEmpty()) {
            TextView l = Ui.text("  " + domain(link) + " ↗", 12, Ui.BLUE);
            l.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { open(link); } });
            top.addView(l);
        }
        col.addView(top);
        double price = o.optDouble("price", 0), saved = o.optDouble("saved", 0);
        if (price > 0) {
            double f = saved / price;
            String left = saved >= price ? "ready to buy ✓" : rs(price - saved) + " to go";
            col.addView(Ui.text(rs(saved) + " of " + rs(price) + "  ·  " + left + "  ·  " + Math.round(Math.min(1, f) * 100) + "%", 12, saved >= price ? Ui.GREEN : Ui.GREY));
            col.addView(Ui.bar(f, f >= 0.75 ? Ui.GREEN : Ui.WHITE));
        } else col.addView(Ui.text("no price yet · hold to add one", 12, Ui.DIM));
        r.addView(col, Ui.grow());
        LinearLayout right = Ui.col();
        right.setGravity(Gravity.END);
        right.addView(stars(o));
        TextView plus = Ui.text("+ ₹", 13, Ui.GREY);
        plus.setPadding(Ui.dp(10), Ui.dp(6), 0, 0);
        plus.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { addSavings(o); } });
        right.addView(plus);
        r.addView(right);
        r.setOnLongClickListener(new View.OnLongClickListener() { @Override public boolean onLongClick(View v) { options(o); return true; } });
        return r;
    }

    static View doRow(final JSONObject o) {
        LinearLayout r = Ui.row();
        TextView ck = Ui.check(false);
        ck.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { markDone(o); } });
        r.addView(ck);
        LinearLayout col = Ui.col();
        col.addView(Ui.text(o.optString("text"), 18, Ui.SOFT));
        String nx = o.optString("next");
        col.addView(Ui.text(nx.isEmpty() ? "someday · hold to add a next step" : "next step: " + nx, 12, nx.isEmpty() ? Ui.DIM : Ui.GREY));
        r.addView(col, Ui.grow());
        r.addView(stars(o));
        r.setOnLongClickListener(new View.OnLongClickListener() { @Override public boolean onLongClick(View v) { options(o); return true; } });
        return r;
    }

    static void markDone(JSONObject o) {
        set(o, "done", true);
        set(o, "doneDate", Days.today());
        android.widget.Toast.makeText(Ui.act, "done ✓ " + o.optString("text"), android.widget.Toast.LENGTH_SHORT).show();
        Ui.refresh.run();
    }

    static void set(JSONObject o, String k, Object v) { try { o.put(k, v); } catch (Exception ignored) { } save(); }

    static void remove(JSONObject o) {
        JSONArray a = items();
        int i = Db.indexOfId(a, o.optLong("id"));
        if (i >= 0) a.remove(i);
        save();
    }

    static String domain(String link) {
        String d = link.replaceFirst("^https?://", "").replaceFirst("^www\\.", "");
        int s = d.indexOf('/');
        return s > 0 ? d.substring(0, s) : d;
    }

    static void open(String link) {
        try {
            String u = link.startsWith("http") ? link : "https://" + link;
            Ui.act.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u)));
        } catch (Exception e) {
            android.widget.Toast.makeText(Ui.act, "couldn't open the link", android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    static void addFlow(final String text) {
        Ui.choose(text, new String[]{"to buy", "to do"}, new Ui.Choice() { @Override public void pick(int which) {
            try {
                final JSONObject o = new JSONObject();
                o.put("id", Db.newId());
                o.put("text", text);
                o.put("kind", which == 0 ? "buy" : "do");
                o.put("added", Days.today());
                o.put("stars", 0);
                o.put("saved", 0);
                items().put(o);
                save();
                if (which == 0) edit(o); else Ui.refresh.run();
            } catch (Exception ignored) { }
        } });
    }

    static void addSavings(final JSONObject o) {
        GymTab.numberDialog("add to savings for " + o.optString("text") + " (₹)", new GymTab.Num() { @Override public void got(double n) {
            set(o, "saved", o.optDouble("saved", 0) + n);
            Ui.refresh.run();
        } });
    }

    static void options(final JSONObject o) {
        final boolean buy = "buy".equals(o.optString("kind"));
        List<String> it = new ArrayList<>();
        it.add("edit");
        if (buy) { it.add("add savings"); it.add("take money out"); }
        else it.add("make it one of this year's goals");
        it.add("delete");
        final String[] arr = it.toArray(new String[0]);
        Ui.choose(o.optString("text"), arr, new Ui.Choice() { @Override public void pick(int which) {
            String p = arr[which];
            if (p.equals("edit")) edit(o);
            else if (p.equals("add savings")) addSavings(o);
            else if (p.equals("take money out")) GymTab.numberDialog("take out (₹)", new GymTab.Num() { @Override public void got(double n) { set(o, "saved", Math.max(0, o.optDouble("saved", 0) - n)); Ui.refresh.run(); } });
            else if (p.startsWith("make it")) {
                int y = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR);
                Goals.add(y, o.optString("text"), false, 1, 0);
                android.widget.Toast.makeText(Ui.act, "added to your " + y + " goals", android.widget.Toast.LENGTH_SHORT).show();
            } else Ui.confirm("Delete \"" + o.optString("text") + "\"?", "delete", new Runnable() { @Override public void run() { remove(o); Ui.refresh.run(); } });
        } });
    }

    static void edit(final JSONObject o) {
        final boolean buy = "buy".equals(o.optString("kind"));
        final EditText name = Ui.field("name", InputType.TYPE_CLASS_TEXT);
        name.setText(o.optString("text"));
        final EditText price = Ui.field("price ₹ (optional)", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        if (o.optDouble("price", 0) > 0) price.setText(Ui.fmt(o.optDouble("price")));
        final EditText link = Ui.field("paste link (optional)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        link.setText(o.optString("link"));
        final EditText next = Ui.field("next small step (optional)", InputType.TYPE_CLASS_TEXT);
        next.setText(o.optString("next"));
        LinearLayout box = Ui.col();
        box.setPadding(Ui.dp(24), Ui.dp(8), Ui.dp(24), 0);
        box.addView(name);
        if (buy) { box.addView(price); box.addView(link); } else box.addView(next);
        ScrollView sv = new ScrollView(Ui.act);
        sv.addView(box);
        new AlertDialog.Builder(Ui.act).setTitle(buy ? "thing to buy" : "thing to do").setView(sv)
                .setPositiveButton("save", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                    if (!name.getText().toString().trim().isEmpty()) set(o, "text", name.getText().toString().trim());
                    if (buy) {
                        set(o, "price", Ui.num(price));
                        String l = link.getText().toString().trim();
                        // keep just the URL if a share text was pasted ("Check this out! https://…")
                        int h = l.indexOf("http");
                        if (h > 0) l = l.substring(h);
                        int sp = l.indexOf(' ');
                        if (sp > 0) l = l.substring(0, sp);
                        set(o, "link", l);
                    } else set(o, "next", next.getText().toString().trim());
                    Ui.refresh.run();
                } }).setNegativeButton("cancel", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) { Ui.refresh.run(); } }).show();
    }

    /** For money → savings: list of open "to buy" items. */
    static List<JSONObject> openBuys() {
        List<JSONObject> out = new ArrayList<>();
        JSONArray a = items();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (!o.optBoolean("done") && "buy".equals(o.optString("kind"))) out.add(o);
        }
        return out;
    }
}
