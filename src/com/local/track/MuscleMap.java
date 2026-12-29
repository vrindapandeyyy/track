package com.local.track;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

import java.util.Map;

/** Female body map, front and back. Muscles shaded orange by how often they were trained. */
public class MuscleMap extends View {
    private final Map<String, Double> level;   // muscle -> 0..1
    private final Paint sil = new Paint(Paint.ANTI_ALIAS_FLAG), edge = new Paint(Paint.ANTI_ALIAS_FLAG),
            fill = new Paint(Paint.ANTI_ALIAS_FLAG), gap = new Paint(Paint.ANTI_ALIAS_FLAG), txt = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();

    public MuscleMap(Context ctx, Map<String, Double> level) {
        super(ctx);
        this.level = level;
        sil.setColor(0xFF111111);
        edge.setColor(0xFF2A2A2A); edge.setStyle(Paint.Style.STROKE); edge.setStrokeWidth(1f);
        gap.setColor(0xFF000000); gap.setStyle(Paint.Style.STROKE); gap.setStrokeWidth(0.8f);
        txt.setColor(0xFF666666); txt.setTextSize(8f); txt.setTextAlign(Paint.Align.CENTER);
    }

    int color(String m) {
        Double v = level.get(m);
        if (v == null || v <= 0) return 0xFF1D1D1D;
        int a = (int) (64 + 191 * Math.min(1, v));
        return (a << 24) | 0xFF9F43;
    }

    @Override protected void onMeasure(int w, int h) {
        int width = MeasureSpec.getSize(w);
        setMeasuredDimension(width, (int) (width * 242f / 250f));
    }

    @Override protected void onDraw(Canvas c) {
        float s = getWidth() / 250f;
        Path p;
        c.save(); c.scale(s, s);
        c.drawCircle(60f,17f,11f,sil); c.drawCircle(60f,17f,11f,edge);
        r.set(55f,27f,65f,36f); c.drawRoundRect(r,3f,3f,sil); r.set(55f,27f,65f,36f); c.drawRoundRect(r,3f,3f,edge);
        p = new Path(); p.moveTo(38f,40f); p.quadTo(60f,34f,82f,40f); p.quadTo(88f,44f,86f,56f); p.quadTo(80f,78f,76f,96f); p.quadTo(84f,112f,86f,124f); p.quadTo(60f,132f,34f,124f); p.quadTo(36f,112f,44f,96f); p.quadTo(40f,78f,34f,56f); p.quadTo(32f,44f,38f,40f); p.close(); c.drawPath(p,sil); p = new Path(); p.moveTo(38f,40f); p.quadTo(60f,34f,82f,40f); p.quadTo(88f,44f,86f,56f); p.quadTo(80f,78f,76f,96f); p.quadTo(84f,112f,86f,124f); p.quadTo(60f,132f,34f,124f); p.quadTo(36f,112f,44f,96f); p.quadTo(40f,78f,34f,56f); p.quadTo(32f,44f,38f,40f); p.close(); c.drawPath(p,edge);
        p = new Path(); p.moveTo(37f,44f); p.quadTo(28f,50f,27f,70f); p.lineTo(24f,100f); p.quadTo(22f,116f,24f,128f); p.lineTo(30f,128f); p.quadTo(32f,114f,33f,100f); p.lineTo(37f,74f); p.close(); c.drawPath(p,sil); p = new Path(); p.moveTo(37f,44f); p.quadTo(28f,50f,27f,70f); p.lineTo(24f,100f); p.quadTo(22f,116f,24f,128f); p.lineTo(30f,128f); p.quadTo(32f,114f,33f,100f); p.lineTo(37f,74f); p.close(); c.drawPath(p,edge);
        p = new Path(); p.moveTo(83f,44f); p.quadTo(92f,50f,93f,70f); p.lineTo(96f,100f); p.quadTo(98f,116f,96f,128f); p.lineTo(90f,128f); p.quadTo(88f,114f,87f,100f); p.lineTo(83f,74f); p.close(); c.drawPath(p,sil); p = new Path(); p.moveTo(83f,44f); p.quadTo(92f,50f,93f,70f); p.lineTo(96f,100f); p.quadTo(98f,116f,96f,128f); p.lineTo(90f,128f); p.quadTo(88f,114f,87f,100f); p.lineTo(83f,74f); p.close(); c.drawPath(p,edge);
        p = new Path(); p.moveTo(36f,122f); p.quadTo(34f,160f,40f,190f); p.quadTo(42f,214f,44f,236f); p.lineTo(54f,236f); p.quadTo(56f,210f,57f,190f); p.quadTo(59f,160f,59f,128f); p.close(); c.drawPath(p,sil); p = new Path(); p.moveTo(36f,122f); p.quadTo(34f,160f,40f,190f); p.quadTo(42f,214f,44f,236f); p.lineTo(54f,236f); p.quadTo(56f,210f,57f,190f); p.quadTo(59f,160f,59f,128f); p.close(); c.drawPath(p,edge);
        p = new Path(); p.moveTo(84f,122f); p.quadTo(86f,160f,80f,190f); p.quadTo(78f,214f,76f,236f); p.lineTo(66f,236f); p.quadTo(64f,210f,63f,190f); p.quadTo(61f,160f,61f,128f); p.close(); c.drawPath(p,sil); p = new Path(); p.moveTo(84f,122f); p.quadTo(86f,160f,80f,190f); p.quadTo(78f,214f,76f,236f); p.lineTo(66f,236f); p.quadTo(64f,210f,63f,190f); p.quadTo(61f,160f,61f,128f); p.close(); c.drawPath(p,edge);
        fill.setColor(color("shoulders")); r.set(33f,42f,47f,54f); c.drawOval(r,fill); r.set(33f,42f,47f,54f); c.drawOval(r,gap);
        fill.setColor(color("shoulders")); r.set(73f,42f,87f,54f); c.drawOval(r,fill); r.set(73f,42f,87f,54f); c.drawOval(r,gap);
        fill.setColor(color("chest")); p = new Path(); p.moveTo(47f,46f); p.quadTo(59f,44f,59f,50f); p.lineTo(59f,62f); p.quadTo(52f,66f,46f,60f); p.close(); c.drawPath(p,fill); p = new Path(); p.moveTo(47f,46f); p.quadTo(59f,44f,59f,50f); p.lineTo(59f,62f); p.quadTo(52f,66f,46f,60f); p.close(); c.drawPath(p,gap);
        fill.setColor(color("chest")); p = new Path(); p.moveTo(73f,46f); p.quadTo(61f,44f,61f,50f); p.lineTo(61f,62f); p.quadTo(68f,66f,74f,60f); p.close(); c.drawPath(p,fill); p = new Path(); p.moveTo(73f,46f); p.quadTo(61f,44f,61f,50f); p.lineTo(61f,62f); p.quadTo(68f,66f,74f,60f); p.close(); c.drawPath(p,gap);
        fill.setColor(color("biceps")); r.set(27.5f,56f,36.5f,76f); c.drawOval(r,fill); r.set(27.5f,56f,36.5f,76f); c.drawOval(r,gap);
        fill.setColor(color("biceps")); r.set(83.5f,56f,92.5f,76f); c.drawOval(r,fill); r.set(83.5f,56f,92.5f,76f); c.drawOval(r,gap);
        fill.setColor(color("forearms")); r.set(23.2f,84f,30.8f,108f); c.drawOval(r,fill); r.set(23.2f,84f,30.8f,108f); c.drawOval(r,gap);
        fill.setColor(color("forearms")); r.set(89.2f,84f,96.8f,108f); c.drawOval(r,fill); r.set(89.2f,84f,96.8f,108f); c.drawOval(r,gap);
        fill.setColor(color("abs")); r.set(53f,68f,67f,102f); c.drawRoundRect(r,5f,5f,fill); r.set(53f,68f,67f,102f); c.drawRoundRect(r,5f,5f,gap);
        fill.setColor(color("abs")); r.set(43f,75f,51f,97f); c.drawOval(r,fill); r.set(43f,75f,51f,97f); c.drawOval(r,gap);
        fill.setColor(color("abs")); r.set(69f,75f,77f,97f); c.drawOval(r,fill); r.set(69f,75f,77f,97f); c.drawOval(r,gap);
        fill.setColor(color("quads")); p = new Path(); p.moveTo(40f,130f); p.quadTo(38f,156f,44f,182f); p.lineTo(55f,182f); p.quadTo(58f,156f,57f,132f); p.close(); c.drawPath(p,fill); p = new Path(); p.moveTo(40f,130f); p.quadTo(38f,156f,44f,182f); p.lineTo(55f,182f); p.quadTo(58f,156f,57f,132f); p.close(); c.drawPath(p,gap);
        fill.setColor(color("quads")); p = new Path(); p.moveTo(80f,130f); p.quadTo(82f,156f,76f,182f); p.lineTo(65f,182f); p.quadTo(62f,156f,63f,132f); p.close(); c.drawPath(p,fill); p = new Path(); p.moveTo(80f,130f); p.quadTo(82f,156f,76f,182f); p.lineTo(65f,182f); p.quadTo(62f,156f,63f,132f); p.close(); c.drawPath(p,gap);
        fill.setColor(color("calves")); r.set(43f,197f,51f,227f); c.drawOval(r,fill); r.set(43f,197f,51f,227f); c.drawOval(r,gap);
        fill.setColor(color("calves")); r.set(69f,197f,77f,227f); c.drawOval(r,fill); r.set(69f,197f,77f,227f); c.drawOval(r,gap);
        c.drawText("front", 60, 241, txt);
        c.translate(128, 0);
        c.drawCircle(60f,17f,11f,sil); c.drawCircle(60f,17f,11f,edge);
        r.set(55f,27f,65f,36f); c.drawRoundRect(r,3f,3f,sil); r.set(55f,27f,65f,36f); c.drawRoundRect(r,3f,3f,edge);
        p = new Path(); p.moveTo(38f,40f); p.quadTo(60f,34f,82f,40f); p.quadTo(88f,44f,86f,56f); p.quadTo(80f,78f,76f,96f); p.quadTo(84f,112f,86f,124f); p.quadTo(60f,132f,34f,124f); p.quadTo(36f,112f,44f,96f); p.quadTo(40f,78f,34f,56f); p.quadTo(32f,44f,38f,40f); p.close(); c.drawPath(p,sil); p = new Path(); p.moveTo(38f,40f); p.quadTo(60f,34f,82f,40f); p.quadTo(88f,44f,86f,56f); p.quadTo(80f,78f,76f,96f); p.quadTo(84f,112f,86f,124f); p.quadTo(60f,132f,34f,124f); p.quadTo(36f,112f,44f,96f); p.quadTo(40f,78f,34f,56f); p.quadTo(32f,44f,38f,40f); p.close(); c.drawPath(p,edge);
        p = new Path(); p.moveTo(37f,44f); p.quadTo(28f,50f,27f,70f); p.lineTo(24f,100f); p.quadTo(22f,116f,24f,128f); p.lineTo(30f,128f); p.quadTo(32f,114f,33f,100f); p.lineTo(37f,74f); p.close(); c.drawPath(p,sil); p = new Path(); p.moveTo(37f,44f); p.quadTo(28f,50f,27f,70f); p.lineTo(24f,100f); p.quadTo(22f,116f,24f,128f); p.lineTo(30f,128f); p.quadTo(32f,114f,33f,100f); p.lineTo(37f,74f); p.close(); c.drawPath(p,edge);
        p = new Path(); p.moveTo(83f,44f); p.quadTo(92f,50f,93f,70f); p.lineTo(96f,100f); p.quadTo(98f,116f,96f,128f); p.lineTo(90f,128f); p.quadTo(88f,114f,87f,100f); p.lineTo(83f,74f); p.close(); c.drawPath(p,sil); p = new Path(); p.moveTo(83f,44f); p.quadTo(92f,50f,93f,70f); p.lineTo(96f,100f); p.quadTo(98f,116f,96f,128f); p.lineTo(90f,128f); p.quadTo(88f,114f,87f,100f); p.lineTo(83f,74f); p.close(); c.drawPath(p,edge);
        p = new Path(); p.moveTo(36f,122f); p.quadTo(34f,160f,40f,190f); p.quadTo(42f,214f,44f,236f); p.lineTo(54f,236f); p.quadTo(56f,210f,57f,190f); p.quadTo(59f,160f,59f,128f); p.close(); c.drawPath(p,sil); p = new Path(); p.moveTo(36f,122f); p.quadTo(34f,160f,40f,190f); p.quadTo(42f,214f,44f,236f); p.lineTo(54f,236f); p.quadTo(56f,210f,57f,190f); p.quadTo(59f,160f,59f,128f); p.close(); c.drawPath(p,edge);
        p = new Path(); p.moveTo(84f,122f); p.quadTo(86f,160f,80f,190f); p.quadTo(78f,214f,76f,236f); p.lineTo(66f,236f); p.quadTo(64f,210f,63f,190f); p.quadTo(61f,160f,61f,128f); p.close(); c.drawPath(p,sil); p = new Path(); p.moveTo(84f,122f); p.quadTo(86f,160f,80f,190f); p.quadTo(78f,214f,76f,236f); p.lineTo(66f,236f); p.quadTo(64f,210f,63f,190f); p.quadTo(61f,160f,61f,128f); p.close(); c.drawPath(p,edge);
        fill.setColor(color("upper back")); p = new Path(); p.moveTo(48f,38f); p.quadTo(60f,34f,72f,38f); p.lineTo(66f,52f); p.lineTo(54f,52f); p.close(); c.drawPath(p,fill); p = new Path(); p.moveTo(48f,38f); p.quadTo(60f,34f,72f,38f); p.lineTo(66f,52f); p.lineTo(54f,52f); p.close(); c.drawPath(p,gap);
        fill.setColor(color("shoulders")); r.set(33f,42f,47f,54f); c.drawOval(r,fill); r.set(33f,42f,47f,54f); c.drawOval(r,gap);
        fill.setColor(color("shoulders")); r.set(73f,42f,87f,54f); c.drawOval(r,fill); r.set(73f,42f,87f,54f); c.drawOval(r,gap);
        fill.setColor(color("back")); p = new Path(); p.moveTo(44f,54f); p.quadTo(60f,50f,76f,54f); p.lineTo(72f,84f); p.quadTo(60f,90f,48f,84f); p.close(); c.drawPath(p,fill); p = new Path(); p.moveTo(44f,54f); p.quadTo(60f,50f,76f,54f); p.lineTo(72f,84f); p.quadTo(60f,90f,48f,84f); p.close(); c.drawPath(p,gap);
        fill.setColor(color("triceps")); r.set(27.5f,56f,36.5f,76f); c.drawOval(r,fill); r.set(27.5f,56f,36.5f,76f); c.drawOval(r,gap);
        fill.setColor(color("triceps")); r.set(83.5f,56f,92.5f,76f); c.drawOval(r,fill); r.set(83.5f,56f,92.5f,76f); c.drawOval(r,gap);
        fill.setColor(color("forearms")); r.set(23.2f,84f,30.8f,108f); c.drawOval(r,fill); r.set(23.2f,84f,30.8f,108f); c.drawOval(r,gap);
        fill.setColor(color("forearms")); r.set(89.2f,84f,96.8f,108f); c.drawOval(r,fill); r.set(89.2f,84f,96.8f,108f); c.drawOval(r,gap);
        fill.setColor(color("lower back")); r.set(52f,88f,68f,104f); c.drawRoundRect(r,4f,4f,fill); r.set(52f,88f,68f,104f); c.drawRoundRect(r,4f,4f,gap);
        fill.setColor(color("glutes")); p = new Path(); p.moveTo(38f,110f); p.quadTo(48f,104f,59f,110f); p.lineTo(59f,128f); p.quadTo(48f,134f,38f,126f); p.close(); c.drawPath(p,fill); p = new Path(); p.moveTo(38f,110f); p.quadTo(48f,104f,59f,110f); p.lineTo(59f,128f); p.quadTo(48f,134f,38f,126f); p.close(); c.drawPath(p,gap);
        fill.setColor(color("glutes")); p = new Path(); p.moveTo(82f,110f); p.quadTo(72f,104f,61f,110f); p.lineTo(61f,128f); p.quadTo(72f,134f,82f,126f); p.close(); c.drawPath(p,fill); p = new Path(); p.moveTo(82f,110f); p.quadTo(72f,104f,61f,110f); p.lineTo(61f,128f); p.quadTo(72f,134f,82f,126f); p.close(); c.drawPath(p,gap);
        fill.setColor(color("hamstrings")); p = new Path(); p.moveTo(40f,136f); p.quadTo(39f,160f,45f,184f); p.lineTo(55f,184f); p.quadTo(58f,160f,57f,136f); p.close(); c.drawPath(p,fill); p = new Path(); p.moveTo(40f,136f); p.quadTo(39f,160f,45f,184f); p.lineTo(55f,184f); p.quadTo(58f,160f,57f,136f); p.close(); c.drawPath(p,gap);
        fill.setColor(color("hamstrings")); p = new Path(); p.moveTo(80f,136f); p.quadTo(81f,160f,75f,184f); p.lineTo(65f,184f); p.quadTo(62f,160f,63f,136f); p.close(); c.drawPath(p,fill); p = new Path(); p.moveTo(80f,136f); p.quadTo(81f,160f,75f,184f); p.lineTo(65f,184f); p.quadTo(62f,160f,63f,136f); p.close(); c.drawPath(p,gap);
        fill.setColor(color("calves")); r.set(43f,192f,53f,222f); c.drawOval(r,fill); r.set(43f,192f,53f,222f); c.drawOval(r,gap);
        fill.setColor(color("calves")); r.set(67f,192f,77f,222f); c.drawOval(r,fill); r.set(67f,192f,77f,222f); c.drawOval(r,gap);
        c.drawText("back", 60, 241, txt);
        c.restore();
    }
}
