package com.local.track;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** A ring of the whole cycle: one segment per day, coloured; a white dot marks today. */
public class CycleRing extends View {
    private final int[] colors;     // per day (index 0 = cycle day 1)
    private final int today;        // 1-based, 0 = unknown
    private final String big, small1, small2;
    private final int small2Color;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG), t = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;

    public CycleRing(Context c, int[] colors, int today, String big, String small1, String small2, int small2Color) {
        super(c);
        this.colors = colors; this.today = today; this.big = big; this.small1 = small1; this.small2 = small2; this.small2Color = small2Color;
        d = c.getResources().getDisplayMetrics().density;
        t.setTextAlign(Paint.Align.CENTER);
    }

    @Override protected void onMeasure(int w, int h) {
        int width = MeasureSpec.getSize(w);
        int size = (int) Math.min(width, 250 * d);
        setMeasuredDimension(width, size);
    }

    @Override protected void onDraw(Canvas c) {
        float size = getHeight(), cx = getWidth() / 2f, cy = size / 2f;
        float R = size / 2f - 10 * d, r = R - 16 * d;
        int n = colors.length;
        float gapDeg = n > 40 ? 0.6f : 1.6f;
        RectF outer = new RectF(cx - R, cy - R, cx + R, cy + R), inner = new RectF(cx - r, cy - r, cx + r, cy + r);
        for (int i = 0; i < n; i++) {
            float a0 = -90 + 360f * i / n + gapDeg / 2, sweep = 360f / n - gapDeg;
            Path path = new Path();
            path.arcTo(outer, a0, sweep);
            path.arcTo(inner, a0 + sweep, -sweep);
            path.close();
            p.setColor(colors[i]);
            c.drawPath(path, p);
        }
        if (today > 0) {
            double a = Math.toRadians(-90 + 360.0 * (Math.min(today, n) - 0.5) / n);
            p.setColor(0xFFFFFFFF);
            c.drawCircle(cx + (float) ((R + 6 * d) * Math.cos(a)), cy + (float) ((R + 6 * d) * Math.sin(a)), 4 * d, p);
        }
        t.setColor(0xFFFFFFFF);
        t.setTextSize(34 * d);
        t.setTypeface(android.graphics.Typeface.create("sans-serif-thin", android.graphics.Typeface.NORMAL));
        c.drawText(big, cx, cy + 4 * d, t);
        t.setTypeface(android.graphics.Typeface.DEFAULT);
        t.setTextSize(12 * d);
        t.setColor(0xFF9A9A9A);
        c.drawText(small1, cx, cy + 24 * d, t);
        t.setColor(small2Color);
        c.drawText(small2, cx, cy + 41 * d, t);
    }
}
