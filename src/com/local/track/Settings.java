package com.local.track;

/** Small settings menu (from the bottom of the today screen). */
public final class Settings {
    public static void open() {
        String last = Backup.lastBackup();
        String[] items = {
            "back up now" + (last.isEmpty() ? "" : "  (last: " + Days.prettyShort(last) + ")"),
            "restore from a backup file",
            "monthly reviews",
            "units (kg / lb, cm / inches)",
            Cycle.pinSet() ? "change cycle-tab PIN" : "lock the cycle tab with a PIN"
        };
        Ui.choose("settings", items, new Ui.Choice() { @Override public void pick(int which) {
            if (which == 0) {
                new Thread(new Runnable() {
                    @Override public void run() {
                        final String where = Backup.run(Ui.act);
                        Ui.act.runOnUiThread(new Runnable() {
                            @Override public void run() {
                                android.widget.Toast.makeText(Ui.act, where == null ? "backup failed" : "saved to " + where, android.widget.Toast.LENGTH_LONG).show();
                            }
                        });
                    }
                }).start();
            } else if (which == 1) Backup.pickFile(Ui.act);
            else if (which == 2) Review.chooseMonth();
            else if (which == 3) { GymTab.sub = 2; Ui.goTab.go(1); }
            else CycleTab.pinDialog();
        } });
    }
}
