package com.local.track;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** Minimal line chart: white line, grey dots, min/max labels. */
public class Chart extends View {
    private float[] values = new float[0];
    private String[] labels = new String[0];
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint grid = new Paint();
    private final float d;

    public Chart(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        line.setColor(Color.WHITE); line.setStrokeWidth(2 * d); line.setStyle(Paint.Style.STROKE);
        dot.setColor(0xFFFF9F43);
        text.setColor(0xFF777777); text.setTextSize(11 * d);
        grid.setColor(0xFF1E1E1E); grid.setStrokeWidth(d);
    }

    public void set(float[] v, String[] l) { values = v; labels = l; invalidate(); }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float left = 6 * d, right = w - 6 * d, top = 18 * d, bottom = h - 18 * d;
        c.drawLine(left, bottom, right, bottom, grid);
        c.drawLine(left, top, right, top, grid);
        if (values.length == 0) {
            c.drawText("log a few sessions to see progress", left, (top + bottom) / 2, text);
            return;
        }
        float min = values[0], max = values[0];
        for (float v : values) { min = Math.min(min, v); max = Math.max(max, v); }
        if (max - min < 1e-3) { max += 1; min -= 1; }
        float pad = (max - min) * 0.1f; max += pad; min -= pad;
        Path p = new Path();
        for (int i = 0; i < values.length; i++) {
            float x = values.length == 1 ? (left + right) / 2 : left + (right - left) * i / (values.length - 1);
            float y = bottom - (bottom - top) * (values[i] - min) / (max - min);
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        c.drawPath(p, line);
        for (int i = 0; i < values.length; i++) {
            float x = values.length == 1 ? (left + right) / 2 : left + (right - left) * i / (values.length - 1);
            float y = bottom - (bottom - top) * (values[i] - min) / (max - min);
            c.drawCircle(x, y, 3.5f * d, dot);
        }
        c.drawText(Ui.fmt(max - pad), left, top - 5 * d, text);
        c.drawText(Ui.fmt(min + pad), left, bottom + 14 * d, text);
        if (labels.length > 0) {
            String last = labels[labels.length - 1];
            c.drawText(last, right - text.measureText(last), bottom + 14 * d, text);
        }
    }
}
