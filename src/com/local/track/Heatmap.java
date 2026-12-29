package com.local.track;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** GitHub-style year grid: 53 weeks × 7 days. Colour per day comes from a Painter. */
public class Heatmap extends View {
    public interface Painter { int color(String day); }

    private final int year;
    private final Painter painter;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;

    public Heatmap(Context c, int year, Painter painter) {
        super(c);
        this.year = year;
        this.painter = painter;
        d = c.getResources().getDisplayMetrics().density;
        txt.setColor(0xFF666666);
        txt.setTextSize(8.5f * d);
    }

    @Override protected void onMeasure(int w, int h) {
        int width = MeasureSpec.getSize(w);
        float cell = width / 53f;
        setMeasuredDimension(width, (int) (cell * 7 + 13 * d));
    }

    @Override protected void onDraw(Canvas c) {
        float cell = getWidth() / 53f, gap = Math.max(1f, cell * 0.18f);
        String jan1 = year + "-01-01";
        String start = Days.weekStart(jan1);
        String today = Days.today();
        String[] months = {"J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D"};
        int lastMonth = -1;
        RectF r = new RectF();
        for (int w = 0; w < 53; w++) {
            for (int dow = 0; dow < 7; dow++) {
                String day = Days.shift(start, w * 7 + dow);
                if (Days.year(day) != year) continue;
                if (dow == 0 || day.equals(jan1)) {
                    int m = Integer.parseInt(day.substring(5, 7)) - 1;
                    if (m != lastMonth && Integer.parseInt(day.substring(8, 10)) <= 7) {
                        c.drawText(months[m], w * cell, 9 * d, txt);
                        lastMonth = m;
                    }
                }
                boolean future = day.compareTo(today) > 0;
                p.setColor(future ? 0xFF0E0E0E : painter.color(day));
                float top = 13 * d + dow * cell;
                r.set(w * cell, top, w * cell + cell - gap, top + cell - gap);
                c.drawRoundRect(r, cell * 0.2f, cell * 0.2f, p);
                if (day.equals(today)) {
                    Paint o = new Paint(Paint.ANTI_ALIAS_FLAG);
                    o.setStyle(Paint.Style.STROKE);
                    o.setStrokeWidth(d);
                    o.setColor(0xFFFFFFFF);
                    c.drawRoundRect(r, cell * 0.2f, cell * 0.2f, o);
                }
            }
        }
    }

    /** Orange with strength 0..1; 0 = empty cell. */
    public static int orange(double f) {
        if (f <= 0) return 0xFF1C1C1C;
        int a = (int) (70 + 185 * Math.min(1, f));
        return (a << 24) | 0xFF9F43;
    }
}
