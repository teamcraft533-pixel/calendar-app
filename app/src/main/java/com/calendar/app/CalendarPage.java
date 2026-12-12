package com.calendar.app;

import android.app.DatePickerDialog;
import android.content.res.ColorStateList;
import android.graphics.Rect;
import android.graphics.drawable.RippleDrawable;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

class CalendarPage extends Page {

    YearMonth month;
    LocalDate picked;

    private TextView monthName, yearText, dayHead;
    private LinearLayout weekRow, grid, list;
    private GestureDetector swipe;
    private boolean flung;

    CalendarPage(MainActivity a) {
        super(a);
        picked = LocalDate.now();
        month = YearMonth.from(picked);
    }

    void goTo(LocalDate d) {
        picked = d;
        month = YearMonth.from(d);
        if (root != null) draw();
    }

    @Override
    View create() {
        FrameLayout frame = new FrameLayout(a);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Ui.dp(12), Ui.dp(8), Ui.dp(12), 0);
        frame.addView(col, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout top = new LinearLayout(a);
        top.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout title = new LinearLayout(a);
        title.setPadding(Ui.dp(6), Ui.dp(4), Ui.dp(8), Ui.dp(4));
        title.setBackground(Ui.press(0, 8));
        monthName = Ui.text(a, "", 24, Theme.text, true);
        yearText = Ui.text(a, "", 24, Theme.sub, false);
        yearText.setPadding(Ui.dp(7), 0, 0, 0);
        title.addView(monthName);
        title.addView(yearText);
        title.setOnClickListener(v -> jump());
        top.addView(title);
        top.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1));

        TextView today = Ui.text(a, "Today", 14, Theme.accent, true);
        today.setPadding(Ui.dp(12), Ui.dp(8), Ui.dp(12), Ui.dp(8));
        today.setBackground(Ui.press(0, 8));
        today.setOnClickListener(v -> goToday());
        top.addView(today);

        ImageView prev = Ui.iconButton(a, R.drawable.ic_left, Theme.text);
        prev.setOnClickListener(v -> shift(-1));
        top.addView(prev);
        ImageView next = Ui.iconButton(a, R.drawable.ic_right, Theme.text);
        next.setOnClickListener(v -> shift(1));
        top.addView(next);
        col.addView(top);

        weekRow = new LinearLayout(a);
        weekRow.setPadding(0, Ui.dp(12), 0, Ui.dp(4));
        col.addView(weekRow);

        grid = new LinearLayout(a);
        grid.setOrientation(LinearLayout.VERTICAL);
        col.addView(grid);

        View div = Ui.divider(a);
        ((LinearLayout.LayoutParams) div.getLayoutParams()).topMargin = Ui.dp(6);
        col.addView(div);

        dayHead = Ui.text(a, "", 12, Theme.sub, true);
        dayHead.setLetterSpacing(0.06f);
        dayHead.setPadding(Ui.dp(4), Ui.dp(14), 0, Ui.dp(2));
        col.addView(dayHead);

        ScrollView scroll = new ScrollView(a);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, 0, 0, Ui.dp(96));
        scroll.addView(list);
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        ImageView fab = Ui.icon(a, R.drawable.ic_add, 0xFFFFFFFF);
        fab.setPadding(Ui.dp(16), Ui.dp(16), Ui.dp(16), Ui.dp(16));
        fab.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33FFFFFF), Ui.round(Theme.accent, 16), null));
        fab.setElevation(Ui.dp(4));
        fab.setOnClickListener(v -> a.openEditor(null, picked));
        FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(Ui.dp(56), Ui.dp(56), Gravity.BOTTOM | Gravity.END);
        fl.setMargins(0, 0, Ui.dp(18), Ui.dp(18));
        frame.addView(fab, fl);

        swipe = new GestureDetector(a, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (e1 == null || e2 == null) return false;
                float dx = e2.getX() - e1.getX();
                float dy = e2.getY() - e1.getY();
                if (Math.abs(dx) < Ui.dp(60) || Math.abs(dx) < Math.abs(dy) * 1.5f) return false;
                Rect r = new Rect();
                if (!grid.getGlobalVisibleRect(r) || !r.contains((int) e1.getRawX(), (int) e1.getRawY())) return false;
                flung = true;
                shift(dx < 0 ? 1 : -1);
                return true;
            }
        });

        draw();
        return frame;
    }

    boolean handleTouch(MotionEvent ev) {
        if (swipe == null || root == null || root.getParent() == null) return false;
        if (ev.getActionMasked() == MotionEvent.ACTION_DOWN) flung = false;
        swipe.onTouchEvent(ev);
        return flung && ev.getActionMasked() == MotionEvent.ACTION_UP;
    }

    @Override
    void refresh() {
        if (root != null) draw();
    }

    private void shift(int n) {
        month = month.plusMonths(n);
        LocalDate now = LocalDate.now();
        picked = YearMonth.from(now).equals(month) ? now : month.atDay(1);
        slide(n);
    }

    private void slide(int dir) {
        grid.setTranslationX(dir * Ui.dp(40));
        grid.setAlpha(0f);
        draw();
        grid.animate().translationX(0).alpha(1f).setDuration(200).start();
    }

    private void goToday() {
        LocalDate now = LocalDate.now();
        YearMonth target = YearMonth.from(now);
        int dir = Integer.signum(target.compareTo(month));
        picked = now;
        month = target;
        if (dir != 0) slide(dir);
        else draw();
    }

    private void jump() {
        new DatePickerDialog(a, (v, y, m, d) -> goTo(LocalDate.of(y, m + 1, d)),
                picked.getYear(), picked.getMonthValue() - 1, picked.getDayOfMonth()).show();
    }

    private void draw() {
        monthName.setText(month.getMonth().getDisplayName(TextStyle.FULL, Locale.getDefault()));
        yearText.setText(String.valueOf(month.getYear()));

        weekRow.removeAllViews();
        DayOfWeek first = Store.mondayFirst() ? DayOfWeek.MONDAY : DayOfWeek.SUNDAY;
        for (int i = 0; i < 7; i++) {
            DayOfWeek dw = first.plus(i);
            TextView t = Ui.text(a, dw.getDisplayName(TextStyle.SHORT, Locale.getDefault()).toUpperCase(Locale.getDefault()), 11, Theme.sub, true);
            t.setGravity(Gravity.CENTER);
            weekRow.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        }

        List<JSONObject> all = Store.all();
        boolean hol = Store.holidays();
        LocalDate now = LocalDate.now();
        LocalDate start = month.atDay(1);
        int offset = Store.mondayFirst() ? start.getDayOfWeek().getValue() - 1 : start.getDayOfWeek().getValue() % 7;
        LocalDate day = start.minusDays(offset);

        grid.removeAllViews();
        for (int r = 0; r < 6; r++) {
            LinearLayout row = new LinearLayout(a);
            for (int c = 0; c < 7; c++) {
                List<Integer> dots = new ArrayList<>();
                for (JSONObject ev : Store.forDay(all, day)) dots.add(Store.color(ev.optInt("color", 0)));
                if (hol && Holidays.on(day) != null) dots.add(Theme.sub);
                row.addView(cell(day, now, dots), new LinearLayout.LayoutParams(0, Ui.dp(48), 1));
                day = day.plusDays(1);
            }
            grid.addView(row);
        }

        drawDay(all, now, hol);
    }

    private View cell(LocalDate d, LocalDate now, List<Integer> dots) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(0, Ui.dp(2), 0, 0);

        boolean inMonth = YearMonth.from(d).equals(month);
        boolean isPicked = d.equals(picked);
        boolean isToday = d.equals(now);

        TextView num = Ui.text(a, String.valueOf(d.getDayOfMonth()), 14, inMonth ? Theme.text : Theme.faint, isToday || isPicked);
        num.setGravity(Gravity.CENTER);
        if (isToday) {
            num.setBackground(Ui.oval(Theme.accent, 0));
            num.setTextColor(0xFFFFFFFF);
        } else if (isPicked) {
            num.setBackground(Ui.oval(Theme.surface2, 0));
        }
        box.addView(num, new LinearLayout.LayoutParams(Ui.dp(32), Ui.dp(32)));

        LinearLayout dotRow = new LinearLayout(a);
        dotRow.setGravity(Gravity.CENTER);
        dotRow.setPadding(0, Ui.dp(3), 0, 0);
        for (int i = 0; i < Math.min(3, dots.size()); i++) {
            View dot = new View(a);
            int c = dots.get(i);
            dot.setBackground(Ui.oval(inMonth ? c : Ui.alpha(c, 0.35f), 0));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(4), Ui.dp(4));
            lp.leftMargin = Ui.dp(1);
            lp.rightMargin = Ui.dp(1);
            dotRow.addView(dot, lp);
        }
        box.addView(dotRow);

        box.setOnClickListener(v -> {
            picked = d;
            if (!inMonth) month = YearMonth.from(d);
            draw();
        });
        box.setOnLongClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            picked = d;
            if (!inMonth) month = YearMonth.from(d);
            draw();
            a.openEditor(null, d);
            return true;
        });
        return box;
    }

    private void drawDay(List<JSONObject> all, LocalDate now, boolean hol) {
        String label = picked.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault())).toUpperCase(Locale.getDefault());
        if (picked.equals(now)) label = "TODAY · " + label;
        else if (picked.equals(now.plusDays(1))) label = "TOMORROW · " + label;
        dayHead.setText(label);

        list.removeAllViews();
        String holiday = hol ? Holidays.on(picked) : null;
        List<JSONObject> evs = Store.forDay(all, picked);

        if (holiday != null) {
            list.addView(row("All day", null, Theme.sub, holiday, "Holiday", false, null));
            list.addView(Ui.divider(a));
        }
        for (JSONObject ev : evs) {
            String start = Store.startText(ev);
            String end = Store.allDay(ev) ? null : Store.endText(ev);
            List<String> bits = new ArrayList<>();
            int rep = Store.repeat(ev);
            if (rep > 0 && rep < Store.repeatShort.length) bits.add(Store.repeatShort[rep]);
            String place = ev.optString("place", "");
            if (!place.isEmpty()) bits.add(place);
            if (bits.isEmpty()) {
                String note = ev.optString("note", "");
                if (!note.isEmpty()) bits.add(note);
            }
            View r = row(start, end, Store.color(ev.optInt("color", 0)), ev.optString("title"), String.join(" · ", bits), ev.optInt("remind", -1) >= 0, ev);
            list.addView(r);
            list.addView(Ui.divider(a));
        }

        if (evs.isEmpty() && holiday == null) {
            TextView empty = Ui.text(a, "No events", 15, Theme.sub, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Ui.dp(28), 0, Ui.dp(4));
            list.addView(empty, new LinearLayout.LayoutParams(-1, -2));
            TextView hint = Ui.text(a, "Tap + or hold a day to add one", 13, Theme.faint, false);
            hint.setGravity(Gravity.CENTER);
            list.addView(hint, new LinearLayout.LayoutParams(-1, -2));
        }
    }

    private View row(String start, String end, int color, String title, String sub, boolean bell, JSONObject ev) {
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(4), Ui.dp(12), Ui.dp(4), Ui.dp(12));

        LinearLayout tc = new LinearLayout(a);
        tc.setOrientation(LinearLayout.VERTICAL);
        tc.addView(Ui.text(a, start, 13, Theme.text, false));
        if (end != null) tc.addView(Ui.text(a, end, 12, Theme.sub, false));
        row.addView(tc, new LinearLayout.LayoutParams(Ui.dp(Store.use24() ? 56 : 74), -2));

        View bar = new View(a);
        bar.setBackground(Ui.round(color, 2));
        row.addView(bar, new LinearLayout.LayoutParams(Ui.dp(3), Ui.dp(36)));

        LinearLayout tx = new LinearLayout(a);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.setPadding(Ui.dp(12), 0, Ui.dp(8), 0);
        TextView t = Ui.text(a, title, 15, Theme.text, true);
        t.setMaxLines(2);
        tx.addView(t);
        if (sub != null && !sub.isEmpty()) {
            TextView s = Ui.text(a, sub, 13, Theme.sub, false);
            s.setMaxLines(1);
            s.setEllipsize(android.text.TextUtils.TruncateAt.END);
            s.setPadding(0, Ui.dp(2), 0, 0);
            tx.addView(s);
        }
        row.addView(tx, new LinearLayout.LayoutParams(0, -2, 1));

        if (bell) {
            ImageView b = Ui.icon(a, R.drawable.ic_bell, Theme.faint);
            row.addView(b, new LinearLayout.LayoutParams(Ui.dp(16), Ui.dp(16)));
        }

        if (ev != null) {
            row.setBackground(Ui.press(0, 6));
            row.setOnClickListener(v -> a.openEditor(ev, picked));
        }
        return row;
    }
}
