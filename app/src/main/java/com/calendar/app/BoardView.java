package com.calendar.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewConfiguration;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class BoardView extends View {

    interface Listener {
        void selected(Box b);

        void changed();

        void edit(Box b);

        void create(float x, float y);
    }

    static final int[] colors = {0xFFFFFFFF, 0xFFFFF2A8, 0xFFD3F2DB, 0xFFD5E5FF, 0xFFFFDAE3, 0xFFFFE2C4, 0xFFE5DBFF};
    static final String[] colorNames = {"White", "Yellow", "Green", "Blue", "Pink", "Orange", "Purple"};

    static class Box {
        int id;
        float x, y;
        String text = "";
        int color = 1;
        StaticLayout layout;
        float layoutScale;
        float h = 44;
    }

    final List<Box> boxes = new ArrayList<>();
    final List<int[]> links = new ArrayList<>();
    float panX, panY, zoom = 1f;
    int nextId = 1;
    Box selected;
    Listener listener;
    int accent = 0xFFE0533D;

    private final float dens;
    private final float boxW = 180;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tempPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint emptyPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint hintPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();

    private final ScaleGestureDetector scaler;
    private final GestureDetector taps;
    private final float slop;

    private int mode;
    private float downX, downY, lastX, lastY, linkX, linkY;
    private boolean moved;
    private boolean needFit = true;
    private Box dragBox;

    public BoardView(Context c) {
        super(c);
        dens = getResources().getDisplayMetrics().density;
        slop = ViewConfiguration.get(c).getScaledTouchSlop();

        textPaint.setColor(0xFF202124);
        emptyPaint.setColor(0xFF9AA0A6);
        hintPaint.setColor(0xFF9AA0A6);
        hintPaint.setTextSize(15 * dens);
        hintPaint.setTextAlign(Paint.Align.CENTER);

        linkPaint.setStyle(Paint.Style.STROKE);
        linkPaint.setColor(0xFF8D949E);
        linkPaint.setStrokeCap(Paint.Cap.ROUND);

        tempPaint.setStyle(Paint.Style.STROKE);
        tempPaint.setStrokeWidth(2 * dens);
        tempPaint.setPathEffect(new DashPathEffect(new float[]{8 * dens, 6 * dens}, 0));

        dotPaint.setColor(0xFFD7DADD);
        stroke.setStyle(Paint.Style.STROKE);

        scaler = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector d) {
                float nz = Math.max(0.3f, Math.min(2.5f, zoom * d.getScaleFactor()));
                float f = nz / zoom;
                panX = d.getFocusX() - (d.getFocusX() - panX) * f;
                panY = d.getFocusY() - (d.getFocusY() - panY) * f;
                zoom = nz;
                invalidate();
                return true;
            }
        });

        taps = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                return true;
            }

            @Override
            public boolean onSingleTapConfirmed(MotionEvent e) {
                if (onHandle(e.getX(), e.getY())) return true;
                select(hit(e.getX(), e.getY()));
                return true;
            }

            @Override
            public boolean onDoubleTap(MotionEvent e) {
                Box b = hit(e.getX(), e.getY());
                if (b != null) {
                    select(b);
                    if (listener != null) listener.edit(b);
                } else if (listener != null) {
                    listener.create(worldX(e.getX()), worldY(e.getY()));
                }
                return true;
            }
        });
    }

    private float scale() {
        return dens * zoom;
    }

    float sx(float wx) {
        return wx * scale() + panX;
    }

    float sy(float wy) {
        return wy * scale() + panY;
    }

    float worldX(float x) {
        return (x - panX) / scale();
    }

    float worldY(float y) {
        return (y - panY) / scale();
    }

    private void measure(Box b) {
        float s = scale();
        if (b.layout != null && b.layoutScale == s) return;
        TextPaint p = b.text.isEmpty() ? emptyPaint : textPaint;
        p.setTextSize(14 * s);
        String t = b.text.isEmpty() ? "New idea" : b.text;
        int w = Math.max(1, (int) ((boxW - 24) * s));
        b.layout = StaticLayout.Builder.obtain(t, 0, t.length(), p, w).setLineSpacing(0, 1.1f).build();
        b.layoutScale = s;
        b.h = Math.max(44, b.layout.getHeight() / s + 24);
    }

    Box find(int id) {
        for (Box b : boxes) {
            if (b.id == id) return b;
        }
        return null;
    }

    Box hit(float x, float y) {
        float wx = worldX(x), wy = worldY(y);
        for (int i = boxes.size() - 1; i >= 0; i--) {
            Box b = boxes.get(i);
            measure(b);
            if (wx >= b.x && wx <= b.x + boxW && wy >= b.y && wy <= b.y + b.h) return b;
        }
        return null;
    }

    private boolean onHandle(float x, float y) {
        if (selected == null) return false;
        measure(selected);
        float hx = sx(selected.x + boxW);
        float hy = sy(selected.y + selected.h / 2);
        return Math.hypot(x - hx, y - hy) < 24 * dens;
    }

    void select(Box b) {
        selected = b;
        if (listener != null) listener.selected(b);
        invalidate();
    }

    Box addBox(float x, float y, String text, int color) {
        Box b = new Box();
        b.id = nextId++;
        b.x = x;
        b.y = y;
        b.text = text;
        b.color = color;
        boxes.add(b);
        invalidate();
        return b;
    }

    void setText(Box b, String text) {
        b.text = text;
        b.layout = null;
        invalidate();
    }

    void setColor(Box b, int color) {
        b.color = color;
        invalidate();
    }

    void removeBox(Box b) {
        boxes.remove(b);
        links.removeIf(l -> l[0] == b.id || l[1] == b.id);
        if (selected == b) select(null);
        invalidate();
    }

    boolean linked(int a, int b) {
        for (int[] l : links) {
            if ((l[0] == a && l[1] == b) || (l[0] == b && l[1] == a)) return true;
        }
        return false;
    }

    void toggleLink(int a, int b) {
        if (a == b) return;
        if (linked(a, b)) {
            links.removeIf(l -> (l[0] == a && l[1] == b) || (l[0] == b && l[1] == a));
        } else {
            links.add(new int[]{a, b});
        }
        invalidate();
    }

    void unlinkAll(Box b) {
        links.removeIf(l -> l[0] == b.id || l[1] == b.id);
        invalidate();
    }

    int linkCount(Box b) {
        int n = 0;
        for (int[] l : links) {
            if (l[0] == b.id || l[1] == b.id) n++;
        }
        return n;
    }

    void fit() {
        if (getWidth() == 0) {
            needFit = true;
            return;
        }
        needFit = false;
        if (boxes.isEmpty()) {
            zoom = 1f;
            panX = getWidth() / 2f;
            panY = getHeight() / 3f;
            invalidate();
            return;
        }
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (Box b : boxes) {
            measure(b);
            minX = Math.min(minX, b.x);
            minY = Math.min(minY, b.y);
            maxX = Math.max(maxX, b.x + boxW);
            maxY = Math.max(maxY, b.y + b.h);
        }
        float bw = (maxX - minX + 60) * dens;
        float bh = (maxY - minY + 60) * dens;
        zoom = Math.max(0.3f, Math.min(1.3f, Math.min(getWidth() / bw, getHeight() / bh)));
        float s = scale();
        panX = getWidth() / 2f - (minX + maxX) / 2f * s;
        panY = getHeight() / 2f - (minY + maxY) / 2f * s;
        invalidate();
    }

    void load(JSONObject o) {
        boxes.clear();
        links.clear();
        selected = null;
        int maxId = 0;
        JSONArray bx = o.optJSONArray("boxes");
        if (bx != null) {
            for (int i = 0; i < bx.length(); i++) {
                JSONObject j = bx.optJSONObject(i);
                if (j == null) continue;
                Box b = new Box();
                b.id = j.optInt("id");
                b.x = (float) j.optDouble("x", 0);
                b.y = (float) j.optDouble("y", 0);
                b.text = j.optString("text", "");
                b.color = j.optInt("color", 1);
                if (b.color < 0 || b.color >= colors.length) b.color = 1;
                boxes.add(b);
                maxId = Math.max(maxId, b.id);
            }
        }
        JSONArray ln = o.optJSONArray("links");
        if (ln != null) {
            for (int i = 0; i < ln.length(); i++) {
                JSONArray l = ln.optJSONArray(i);
                if (l != null && l.length() == 2) links.add(new int[]{l.optInt(0), l.optInt(1)});
            }
        }
        nextId = Math.max(o.optInt("next", 1), maxId + 1);
        if (o.has("panX")) {
            zoom = (float) o.optDouble("zoom", 1);
            panX = (float) o.optDouble("panX", 0);
            panY = (float) o.optDouble("panY", 0);
            needFit = false;
        } else {
            fit();
        }
        if (listener != null) listener.selected(null);
        invalidate();
    }

    void save(JSONObject o) throws Exception {
        JSONArray bx = new JSONArray();
        for (Box b : boxes) {
            JSONObject j = new JSONObject();
            j.put("id", b.id);
            j.put("x", b.x);
            j.put("y", b.y);
            j.put("text", b.text);
            j.put("color", b.color);
            bx.put(j);
        }
        JSONArray ln = new JSONArray();
        for (int[] l : links) {
            JSONArray p = new JSONArray();
            p.put(l[0]);
            p.put(l[1]);
            ln.put(p);
        }
        o.put("boxes", bx);
        o.put("links", ln);
        o.put("next", nextId);
        o.put("zoom", zoom);
        o.put("panX", panX);
        o.put("panY", panY);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        if (needFit) fit();
    }

    @Override
    protected void onDraw(Canvas c) {
        c.drawColor(0xFFFFFFFF);
        float s = scale();

        float step = 24 * s;
        while (step < 14 * dens) step *= 2;
        float r = Math.max(1f, 1.2f * dens * Math.min(1f, zoom));
        float startX = panX % step;
        if (startX < 0) startX += step;
        float startY = panY % step;
        if (startY < 0) startY += step;
        for (float x = startX; x < getWidth(); x += step) {
            for (float y = startY; y < getHeight(); y += step) {
                c.drawCircle(x, y, r, dotPaint);
            }
        }

        linkPaint.setStrokeWidth(Math.max(1.5f * dens, 2 * s));
        for (int[] l : links) {
            Box a = find(l[0]);
            Box b = find(l[1]);
            if (a == null || b == null) continue;
            measure(a);
            measure(b);
            drawLink(c, a, b, s);
        }

        for (Box b : boxes) {
            measure(b);
            float left = sx(b.x), top = sy(b.y);
            float right = left + boxW * s, bottom = top + b.h * s;
            if (right < 0 || left > getWidth() || bottom < 0 || top > getHeight()) continue;
            float rad = 8 * s;

            fill.setColor(0x16000000);
            rect.set(left, top + 2 * s, right, bottom + 2 * s);
            c.drawRoundRect(rect, rad, rad, fill);

            fill.setColor(colors[b.color]);
            rect.set(left, top, right, bottom);
            c.drawRoundRect(rect, rad, rad, fill);

            boolean sel = b == selected;
            stroke.setColor(sel ? accent : 0x22000000);
            stroke.setStrokeWidth(sel ? 2 * dens : dens);
            c.drawRoundRect(rect, rad, rad, stroke);

            c.save();
            c.translate(left + 12 * s, top + 12 * s);
            b.layout.draw(c);
            c.restore();
        }

        if (selected != null && boxes.contains(selected)) {
            float hx = sx(selected.x + boxW);
            float hy = sy(selected.y + selected.h / 2);
            fill.setColor(accent);
            c.drawCircle(hx, hy, 8 * dens, fill);
            stroke.setColor(0xFFFFFFFF);
            stroke.setStrokeWidth(2 * dens);
            c.drawCircle(hx, hy, 8 * dens, stroke);

            if (mode == 3 && moved) {
                tempPaint.setColor(accent);
                path.reset();
                path.moveTo(hx, hy);
                path.lineTo(linkX, linkY);
                c.drawPath(path, tempPaint);
                Box t = hit(linkX, linkY);
                if (t != null && t != selected) {
                    rect.set(sx(t.x), sy(t.y), sx(t.x + boxW), sy(t.y + t.h));
                    stroke.setColor(accent);
                    c.drawRoundRect(rect, 8 * s, 8 * s, stroke);
                }
            }
        }

        if (boxes.isEmpty()) {
            c.drawText("Double tap anywhere to add an idea", getWidth() / 2f, getHeight() / 2f, hintPaint);
        }
    }

    private void drawLink(Canvas c, Box a, Box b, float s) {
        float acx = a.x + boxW / 2, acy = a.y + a.h / 2;
        float bcx = b.x + boxW / 2, bcy = b.y + b.h / 2;
        float dx = bcx - acx, dy = bcy - acy;
        float x1, y1, x2, y2, c1x, c1y, c2x, c2y;
        if (Math.abs(dx) > Math.abs(dy) * 0.8f) {
            x1 = dx > 0 ? a.x + boxW : a.x;
            y1 = acy;
            x2 = dx > 0 ? b.x : b.x + boxW;
            y2 = bcy;
            float k = Math.max(30, Math.abs(x2 - x1) / 2);
            c1x = x1 + (dx > 0 ? k : -k);
            c1y = y1;
            c2x = x2 + (dx > 0 ? -k : k);
            c2y = y2;
        } else {
            x1 = acx;
            y1 = dy > 0 ? a.y + a.h : a.y;
            x2 = bcx;
            y2 = dy > 0 ? b.y : b.y + b.h;
            float k = Math.max(30, Math.abs(y2 - y1) / 2);
            c1x = x1;
            c1y = y1 + (dy > 0 ? k : -k);
            c2x = x2;
            c2y = y2 + (dy > 0 ? -k : k);
        }
        path.reset();
        path.moveTo(sx(x1), sy(y1));
        path.cubicTo(sx(c1x), sy(c1y), sx(c2x), sy(c2y), sx(x2), sy(y2));
        c.drawPath(path, linkPaint);
        fill.setColor(0xFF8D949E);
        float r = Math.max(2.5f * dens, 3.5f * s);
        c.drawCircle(sx(x1), sy(y1), r, fill);
        c.drawCircle(sx(x2), sy(y2), r, fill);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        scaler.onTouchEvent(e);
        taps.onTouchEvent(e);
        float x = e.getX(), y = e.getY();

        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                downX = lastX = x;
                downY = lastY = y;
                moved = false;
                if (onHandle(x, y)) {
                    mode = 3;
                    linkX = x;
                    linkY = y;
                } else {
                    Box b = hit(x, y);
                    if (b != null) {
                        mode = 2;
                        dragBox = b;
                    } else {
                        mode = 1;
                    }
                }
                break;

            case MotionEvent.ACTION_POINTER_DOWN:
                mode = 4;
                break;

            case MotionEvent.ACTION_MOVE:
                if (mode == 4 || scaler.isInProgress()) break;
                if (!moved && Math.hypot(x - downX, y - downY) < slop) break;
                if (!moved && mode == 2 && dragBox != null) {
                    boxes.remove(dragBox);
                    boxes.add(dragBox);
                    if (selected != dragBox) select(dragBox);
                }
                moved = true;
                float dx = x - lastX, dy = y - lastY;
                if (mode == 1) {
                    panX += dx;
                    panY += dy;
                } else if (mode == 2 && dragBox != null) {
                    dragBox.x += dx / scale();
                    dragBox.y += dy / scale();
                } else if (mode == 3) {
                    linkX = x;
                    linkY = y;
                }
                lastX = x;
                lastY = y;
                invalidate();
                break;

            case MotionEvent.ACTION_UP:
                if (mode == 3 && moved && selected != null) {
                    Box t = hit(x, y);
                    if (t != null && t != selected) toggleLink(selected.id, t.id);
                }
                if (moved || mode == 4) {
                    if (listener != null) listener.changed();
                }
                mode = 0;
                dragBox = null;
                invalidate();
                break;

            case MotionEvent.ACTION_CANCEL:
                mode = 0;
                dragBox = null;
                invalidate();
                break;
        }
        return true;
    }
}
