package com.local.track;

import android.view.View;
import android.view.KeyEvent;
import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    static final String[] TABS = {"today", "gym", "food", "recipes", "habits", "goals", "wish", "money", "cycle"};
    static final String[] STAGE = {"", "", "", "", "", "", "", "", ""};

    private LinearLayout content;
    private ScrollView scroll;
    private final List<TextView> tabViews = new ArrayList<>();
    private int tab = 0;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Db.init(this);
        Ui.act = this;
        Ui.refresh = new Runnable() { @Override public void run() { render(false); } };
        Ui.goTab = new Ui.TabSwitch() { @Override public void go(int t) { tab = t; render(true); } };
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);
        if (b != null) tab = b.getInt("tab", 0);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.BLACK);

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(Ui.dp(24), Ui.dp(26), Ui.dp(24), Ui.dp(40));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        root.addView(Ui.divider());
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setFillViewport(true);
        LinearLayout tabs = new LinearLayout(this);
        tabs.setPadding(Ui.dp(4), Ui.dp(2), Ui.dp(4), Ui.dp(8));
        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            TextView t = Ui.text(TABS[i], 14, Ui.DIM);
            t.setGravity(Gravity.CENTER);
            t.setPadding(Ui.dp(11), Ui.dp(14), Ui.dp(11), Ui.dp(14));
            t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { tab = idx; render(true); } });
            tabViews.add(t);
            tabs.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        hs.addView(tabs, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(hs);
        setContentView(root);
    }

    @Override protected void onSaveInstanceState(Bundle out) { super.onSaveInstanceState(out); out.putInt("tab", tab); }

    @Override protected void onResume() {
        super.onResume();
        render(false);
        Backup.autoWeekly(this);
    }

    @Override protected void onPause() {
        super.onPause();
        Strip.send(this);
        CycleTab.unlocked = false;          // PIN is asked again next time
    }

    @Override protected void onActivityResult(int req, int res, android.content.Intent data) {
        super.onActivityResult(req, res, data);
        if (req == Photos.CAMERA || req == Photos.PICK) {
            int n = Photos.onResult(this, req, res, data);
            if (n > 0) android.widget.Toast.makeText(this, n + " photo" + (n == 1 ? "" : "s") + " added", android.widget.Toast.LENGTH_SHORT).show();
            render(false);
            return;
        }
        if (req != Backup.RESTORE_REQ || res != RESULT_OK || data == null) return;
        final org.json.JSONObject b = Backup.read(this, data.getData());
        if (b == null) { android.widget.Toast.makeText(this, "that isn't a track backup", android.widget.Toast.LENGTH_LONG).show(); return; }
        Ui.confirm("Restore the backup from " + b.optString("created") + "? This replaces everything in the app now.", "restore",
                new Runnable() { @Override public void run() { Backup.restore(b); render(true); } });
    }

    private void render(boolean toTop) {
        for (int i = 0; i < tabViews.size(); i++) tabViews.get(i).setTextColor(i == tab ? Ui.WHITE : Ui.DIM);
        final int y = scroll.getScrollY();
        content.removeAllViews();
        try {
            switch (TABS[tab]) {
                case "today": TodayTab.render(content); break;
                case "habits": HabitsTab.render(content); break;
                case "goals": GoalsTab.render(content); break;
                case "gym": GymTab.render(content); break;
                case "food": FoodTab.render(content); break;
                case "wish": WishTab.render(content); break;
                case "money": MoneyTab.render(content); break;
                case "cycle": CycleTab.render(content); break;
                case "recipes": RecipesTab.render(content); break;
                default:
                    content.addView(Ui.heading(TABS[tab]));
                    content.addView(Ui.sub("coming in update " + STAGE[tab] + ". this tab is planned and on its way."));
            }
        } catch (Exception e) {
            content.addView(Ui.text("something went wrong here: " + e, 13, Ui.RED));
        }
        if (toTop) scroll.scrollTo(0, 0);
        else scroll.post(new Runnable() { @Override public void run() { scroll.scrollTo(0, y); } });
    }
}
