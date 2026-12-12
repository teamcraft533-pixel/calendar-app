package com.calendar.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

class Ui {

    static float dens = 1f;

    static int dp(float v) {
        return Math.round(v * dens);
    }

    static TextView text(Context c, String s, float size, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    static GradientDrawable round(int color, float r) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(r));
        return g;
    }

    static GradientDrawable oval(int fill, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(fill);
        if (stroke != 0) g.setStroke(dp(1.5f), stroke);
        return g;
    }

    static int alpha(int color, float a) {
        return ((int) (a * 255) << 24) | (color & 0x00FFFFFF);
    }

    static Drawable press(int color, float r) {
        ColorStateList ripple = ColorStateList.valueOf(alpha(Theme.text, 0.12f));
        if (color == 0) return new RippleDrawable(ripple, null, round(0xFFFFFFFF, r));
        return new RippleDrawable(ripple, round(color, r), null);
    }

    static Drawable pressOval() {
        return new RippleDrawable(ColorStateList.valueOf(alpha(Theme.text, 0.12f)), null, null);
    }

    static ImageView icon(Context c, int res, int tint) {
        ImageView i = new ImageView(c);
        i.setImageResource(res);
        i.setImageTintList(ColorStateList.valueOf(tint));
        return i;
    }

    static ImageView iconButton(Context c, int res, int tint) {
        ImageView i = icon(c, res, tint);
        i.setPadding(dp(9), dp(9), dp(9), dp(9));
        i.setBackground(pressOval());
        i.setLayoutParams(new LinearLayout.LayoutParams(dp(42), dp(42)));
        return i;
    }

    static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(Theme.line);
        v.setLayoutParams(new LinearLayout.LayoutParams(-1, Math.max(1, dp(0.7f))));
        return v;
    }

    static void tint(Switch s) {
        int[][] states = {{android.R.attr.state_checked}, {}};
        s.setThumbTintList(new ColorStateList(states, new int[]{Theme.accent, Theme.dark ? 0xFFBDBDBD : 0xFFFAFAFA}));
        s.setTrackTintList(new ColorStateList(states, new int[]{alpha(Theme.accent, 0.5f), Theme.dark ? 0xFF4A4A4A : 0xFFBDBDBD}));
    }
}
