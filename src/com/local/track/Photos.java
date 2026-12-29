package com.local.track;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/** Recipe photos: camera or gallery, as many as you like. Stored (resized) in the app; camera shots also stay in Pictures/track-recipes. */
public final class Photos {
    public static final int CAMERA = 4801, PICK = 4802;
    static long pendingRecipe = 0;
    static Uri cameraUri;
    static final Map<String, Bitmap> thumbs = new HashMap<>();

    static File dir() { File d = new File(Ui.act.getFilesDir(), "photos"); d.mkdirs(); return d; }
    public static File file(String name) { return new File(dir(), name); }

    public static void takePhoto(Activity a, long recipeId) {
        pendingRecipe = recipeId;
        try {
            Intent i = new Intent("android.media.action.IMAGE_CAPTURE");
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues v = new ContentValues();
                v.put("_display_name", "recipe-" + System.currentTimeMillis() + ".jpg");
                v.put("mime_type", "image/jpeg");
                v.put("relative_path", "Pictures/track-recipes/");
                cameraUri = a.getContentResolver().insert(Uri.parse("content://media/external/images/media"), v);
                i.putExtra("output", cameraUri);
                i.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } else cameraUri = null;
            a.startActivityForResult(i, CAMERA);
        } catch (Exception e) {
            android.widget.Toast.makeText(a, "no camera app found, choose from gallery instead", android.widget.Toast.LENGTH_LONG).show();
        }
    }

    public static void pick(Activity a, long recipeId) {
        pendingRecipe = recipeId;
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("image/*");
        i.putExtra("android.intent.extra.ALLOW_MULTIPLE", true);
        a.startActivityForResult(i, PICK);
    }

    /** Called from MainActivity.onActivityResult. Returns number of photos added. */
    public static int onResult(Activity a, int req, int res, Intent data) {
        JSONObject r = Recipes.byId(pendingRecipe);
        if (r == null || res != Activity.RESULT_OK) {
            if (req == CAMERA && cameraUri != null) try { a.getContentResolver().delete(cameraUri, null, null); } catch (Exception ignored) { }
            return 0;
        }
        int n = 0;
        if (req == CAMERA) {
            if (cameraUri != null && importUri(a, cameraUri, r)) n++;
            else if (data != null && data.getExtras() != null && data.getExtras().get("data") instanceof Bitmap) {
                if (saveBitmap((Bitmap) data.getExtras().get("data"), r)) n++;     // old phones: small preview only
            }
        } else if (data != null) {
            if (data.getClipData() != null) {
                for (int i = 0; i < data.getClipData().getItemCount(); i++)
                    if (importUri(a, data.getClipData().getItemAt(i).getUri(), r)) n++;
            } else if (data.getData() != null && importUri(a, data.getData(), r)) n++;
        }
        Recipes.save();
        return n;
    }

    /** Copy, fix rotation, shrink to ≤1600 px, save as JPEG in the app. */
    static boolean importUri(Activity a, Uri u, JSONObject r) {
        try {
            File tmp = new File(a.getCacheDir(), "in.jpg");
            InputStream in = a.getContentResolver().openInputStream(u);
            FileOutputStream out = new FileOutputStream(tmp);
            byte[] buf = new byte[16384];
            int k;
            while ((k = in.read(buf)) > 0) out.write(buf, 0, k);
            in.close();
            out.close();
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(tmp.getAbsolutePath(), o);
            int sample = 1;
            while (Math.max(o.outWidth, o.outHeight) / sample > 3200) sample *= 2;
            o = new BitmapFactory.Options();
            o.inSampleSize = sample;
            Bitmap b = BitmapFactory.decodeFile(tmp.getAbsolutePath(), o);
            if (b == null) return false;
            int rot = 0;
            try {
                int or = new ExifInterface(tmp.getAbsolutePath()).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
                rot = or == ExifInterface.ORIENTATION_ROTATE_90 ? 90 : or == ExifInterface.ORIENTATION_ROTATE_180 ? 180 : or == ExifInterface.ORIENTATION_ROTATE_270 ? 270 : 0;
            } catch (Exception ignored) { }
            float scale = Math.min(1f, 1600f / Math.max(b.getWidth(), b.getHeight()));
            Matrix m = new Matrix();
            m.postScale(scale, scale);
            m.postRotate(rot);
            Bitmap fin = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
            tmp.delete();
            return saveBitmap(fin, r);
        } catch (Exception e) { return false; }
    }

    static boolean saveBitmap(Bitmap b, JSONObject r) {
        try {
            String name = r.optLong("id") + "-" + System.currentTimeMillis() + ".jpg";
            FileOutputStream out = new FileOutputStream(file(name));
            b.compress(Bitmap.CompressFormat.JPEG, 85, out);
            out.close();
            Db.arr(r, "photos").put(name);
            return true;
        } catch (Exception e) { return false; }
    }

    public static Bitmap thumb(String name, int px) {
        String k = name + "@" + px;
        if (thumbs.containsKey(k)) return thumbs.get(k);
        File f = file(name);
        if (!f.exists()) return null;
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getAbsolutePath(), o);
        int sample = 1;
        while (Math.min(o.outWidth, o.outHeight) / (sample * 2) >= px) sample *= 2;
        o = new BitmapFactory.Options();
        o.inSampleSize = sample;
        Bitmap b = BitmapFactory.decodeFile(f.getAbsolutePath(), o);
        if (b != null && px <= 400) thumbs.put(k, b);
        return b;
    }

    public static void delete(JSONObject r, String name) {
        JSONArray p = Db.arr(r, "photos");
        for (int i = p.length() - 1; i >= 0; i--) if (name.equals(p.optString(i))) p.remove(i);
        file(name).delete();
        Recipes.save();
    }

    public static void makeCover(JSONObject r, String name) {
        JSONArray p = Db.arr(r, "photos");
        JSONArray n = new JSONArray();
        n.put(name);
        for (int i = 0; i < p.length(); i++) if (!name.equals(p.optString(i))) n.put(p.optString(i));
        try { r.put("photos", n); } catch (Exception ignored) { }
        Recipes.save();
    }
}
