package com.local.track;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/** One JSON file with everything, saved to Download/track-backup. Weekly, plus "back up now". */
public final class Backup {
    static final String DIR = "Download/track-backup/";
    static final Uri DOWNLOADS = Uri.parse("content://media/external/downloads");
    public static final int RESTORE_REQ = 4711;

    public static String lastBackup() { return Db.get("settings").optString("lastBackup", ""); }

    /** Run if the last backup is 7+ days old. Safe to call on every app start. */
    public static void autoWeekly(final Context c) {
        String last = lastBackup();
        if (!last.isEmpty() && Days.between(last, Days.today()) < 7) return;
        new Thread(new Runnable() { @Override public void run() { Backup.run(c); } }).start();
    }

    /** Returns where it was saved, or null. */
    public static synchronized String run(Context c) {
        try {
            JSONObject all = new JSONObject();
            all.put("app", "track");
            all.put("version", 1);
            all.put("created", DayLog.now());
            JSONObject data = new JSONObject();
            for (String n : Db.ALL) data.put(n, new JSONObject(Db.get(n).toString()));
            all.put("data", data);
            byte[] bytes = all.toString().getBytes("UTF-8");
            String name = "track-backup-" + Days.today() + ".json";
            String where;
            if (Build.VERSION.SDK_INT >= 29) {
                ContentResolver cr = c.getContentResolver();
                // replace today's file if it exists
                cr.delete(DOWNLOADS, "_display_name=? AND relative_path=?", new String[]{name, DIR});
                ContentValues v = new ContentValues();
                v.put("_display_name", name);
                v.put("mime_type", "application/json");
                v.put("relative_path", DIR);
                Uri u = cr.insert(DOWNLOADS, v);
                OutputStream out = cr.openOutputStream(u);
                out.write(bytes);
                out.close();
                prune(cr);
                where = "Download/track-backup/" + name;
            } else {
                File dir = new File(c.getExternalFilesDir(null), "track-backup");
                dir.mkdirs();
                File f = new File(dir, name);
                FileOutputStream out = new FileOutputStream(f);
                out.write(bytes);
                out.close();
                where = f.getAbsolutePath();
            }
            try { Db.get("settings").put("lastBackup", Days.today()); } catch (Exception ignored) { }
            Db.save("settings");
            return where;
        } catch (Exception e) {
            return null;
        }
    }

    /** Keep the newest 8 backups. */
    static void prune(ContentResolver cr) {
        Cursor q = cr.query(DOWNLOADS, new String[]{"_id", "_display_name"}, "relative_path=? AND _display_name LIKE 'track-backup-%'",
                new String[]{DIR}, "_display_name DESC");
        if (q == null) return;
        List<Long> old = new ArrayList<>();
        int i = 0;
        while (q.moveToNext()) { if (i++ >= 8) old.add(q.getLong(0)); }
        q.close();
        for (long id : old) cr.delete(Uri.withAppendedPath(DOWNLOADS, String.valueOf(id)), null, null);
    }

    public static void pickFile(Activity a) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        a.startActivityForResult(i, RESTORE_REQ);
    }

    /** Reads a backup; returns null if it isn't one. */
    public static JSONObject read(Context c, Uri u) {
        try {
            InputStream in = c.getContentResolver().openInputStream(u);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) > 0) bo.write(buf, 0, r);
            in.close();
            JSONObject o = new JSONObject(new String(bo.toByteArray(), "UTF-8"));
            if (!"track".equals(o.optString("app")) || o.optJSONObject("data") == null) return null;
            return o;
        } catch (Exception e) { return null; }
    }

    public static void restore(JSONObject backup) {
        JSONObject data = backup.optJSONObject("data");
        for (String n : Db.ALL) {
            JSONObject o = data.optJSONObject(n);
            if (o != null) Db.replace(n, o);
        }
        Food.resetDb();
    }
}
