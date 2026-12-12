package com.calendar.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.Dialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends Activity {

    private final int bg = 0xFF0B0F1A;
    private final int card = 0xFF151C2E;
    private final int card2 = 0xFF1C2540;
    private final int muted = 0xFF8A94A8;
    private final int dim = 0xFF3A4358;
    private final int white = 0xFFFFFFFF;
    private final int accent = 0xFF3B82F6;
    private final int red = 0xFFEF4444;

    private YearMonth month;
    private LocalDate picked;

    private TextView monthText, dayTitle, daySub;
    private LinearLayout grid, list;
    private GestureDetector swipe;
    private boolean flung;

    private final DateTimeFormatter monthFmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault());
    private final DateTimeFormatter dayFmt = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault());

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);

        picked = LocalDate.now();
        LocalDate fromIntent = dateFrom(getIntent());
        if (fromIntent != null) picked = fromIntent;
        month = YearMonth.from(picked);

        buildUi();
        drawAll();
        askNotifications();
        Reminders.rescheduleAll(this);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        LocalDate d = dateFrom(intent);
        if (d != null) {
            picked = d;
            month = YearMonth.from(d);
            drawAll();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (grid != null) drawAll();
    }

    private LocalDate dateFrom(Intent intent) {
        if (intent == null) return null;
        String d = intent.getStringExtra("date");
        if (d == null) return null;
        try {
            return LocalDate.parse(d);
        } catch (Exception e) {
            return null;
        }
    }

    private void askNotifications() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 5);
        }
    }

    private boolean canNotify() {
        return Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(bg);
        root.setFitsSystemWindows(true);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(18), dp(16), 0);
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);

        monthText = text("", 26, white, true);
        monthText.setOnClickListener(v -> jumpTo());
        head.addView(monthText, new LinearLayout.LayoutParams(0, -2, 1));

        TextView todayBtn = text("Today", 13, accent, true);
        todayBtn.setPadding(dp(12), dp(7), dp(12), dp(7));
        todayBtn.setBackground(round(withAlpha(accent, 0.15f), 20));
        todayBtn.setOnClickListener(v -> goToday());
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-2, -2);
        tl.rightMargin = dp(8);
        head.addView(todayBtn, tl);

        TextView prev = arrow("‹");
        prev.setOnClickListener(v -> shift(-1));
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(dp(36), dp(36));
        pl.rightMargin = dp(6);
        head.addView(prev, pl);

        TextView next = arrow("›");
        next.setOnClickListener(v -> shift(1));
        head.addView(next, new LinearLayout.LayoutParams(dp(36), dp(36)));

        col.addView(head);

        LinearLayout week = new LinearLayout(this);
        week.setPadding(0, dp(20), 0, dp(6));
        String[] names = {"S", "M", "T", "W", "T", "F", "S"};
        for (String n : names) {
            TextView t = text(n, 12, muted, true);
            t.setGravity(Gravity.CENTER);
            week.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        }
        col.addView(week);

        grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        col.addView(grid);

        LinearLayout dayHead = new LinearLayout(this);
        dayHead.setOrientation(LinearLayout.VERTICAL);
        dayHead.setPadding(dp(2), dp(18), 0, 0);
        dayTitle = text("", 19, white, true);
        daySub = text("", 13, muted, false);
        daySub.setPadding(0, dp(2), 0, 0);
        dayHead.addView(dayTitle);
        dayHead.addView(daySub);
        col.addView(dayHead);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, dp(12), 0, dp(110));
        scroll.addView(list);
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        TextView fab = text("+", 30, white, false);
        fab.setGravity(Gravity.CENTER);
        fab.setPadding(0, 0, 0, dp(3));
        GradientDrawable fabBg = new GradientDrawable();
        fabBg.setShape(GradientDrawable.OVAL);
        fabBg.setColor(accent);
        fab.setBackground(fabBg);
        fab.setElevation(dp(6));
        fab.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            openEditor(null);
        });
        FrameLayout.LayoutParams fl = new FrameLayout.LayoutParams(dp(60), dp(60), Gravity.BOTTOM | Gravity.END);
        fl.setMargins(0, 0, dp(20), dp(26));
        root.addView(fab, fl);

        setContentView(root);

        swipe = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onFling(MotionEvent a, MotionEvent b, float vx, float vy) {
                if (a == null || b == null) return false;
                float dx = b.getX() - a.getX();
                float dy = b.getY() - a.getY();
                if (Math.abs(dx) < dp(60) || Math.abs(dx) < Math.abs(dy) * 1.5f) return false;
                Rect r = new Rect();
                if (!grid.getGlobalVisibleRect(r) || !r.contains((int) a.getRawX(), (int) a.getRawY())) return false;
                flung = true;
                shift(dx < 0 ? 1 : -1);
                return true;
            }
        });
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (ev.getActionMasked() == MotionEvent.ACTION_DOWN) flung = false;
        if (swipe != null) swipe.onTouchEvent(ev);
        if (flung && ev.getActionMasked() == MotionEvent.ACTION_UP) {
            MotionEvent cancel = MotionEvent.obtain(ev);
            cancel.setAction(MotionEvent.ACTION_CANCEL);
            super.dispatchTouchEvent(cancel);
            cancel.recycle();
            return true;
        }
        return super.dispatchTouchEvent(ev);
    }

    private void shift(int n) {
        month = month.plusMonths(n);
        LocalDate now = LocalDate.now();
        if (YearMonth.from(now).equals(month)) picked = now;
        else picked = month.atDay(1);
        grid.setTranslationX(n * dp(50));
        grid.setAlpha(0f);
        drawAll();
        grid.animate().translationX(0).alpha(1f).setDuration(220).start();
    }

    private void goToday() {
        LocalDate now = LocalDate.now();
        YearMonth target = YearMonth.from(now);
        int dir = target.compareTo(month);
        picked = now;
        if (dir != 0) {
            month = target;
            grid.setTranslationX((dir > 0 ? 1 : -1) * dp(50));
            grid.setAlpha(0f);
            drawAll();
            grid.animate().translationX(0).alpha(1f).setDuration(220).start();
        } else {
            drawAll();
        }
    }

    private void jumpTo() {
        new DatePickerDialog(this, (v, y, m, d) -> {
            picked = LocalDate.of(y, m + 1, d);
            month = YearMonth.from(picked);
            drawAll();
        }, picked.getYear(), picked.getMonthValue() - 1, picked.getDayOfMonth()).show();
    }

    private void drawAll() {
        drawGrid();
        drawDay();
    }

    private void drawGrid() {
        grid.removeAllViews();
        monthText.setText(month.format(monthFmt));
        LocalDate now = LocalDate.now();
        LocalDate first = month.atDay(1);
        LocalDate day = first.minusDays(first.getDayOfWeek().getValue() % 7);
        Map<String, List<Integer>> dots = Store.colorsByDay();
        for (int r = 0; r < 6; r++) {
            LinearLayout row = new LinearLayout(this);
            for (int c = 0; c < 7; c++) {
                row.addView(cell(day, now, dots.get(day.toString())), new LinearLayout.LayoutParams(0, dp(50), 1));
                day = day.plusDays(1);
            }
            grid.addView(row);
        }
    }

    private View cell(LocalDate d, LocalDate now, List<Integer> dayColors) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(0, dp(3), 0, 0);

        boolean inMonth = YearMonth.from(d).equals(month);
        boolean isPicked = d.equals(picked);
        boolean isToday = d.equals(now);

        TextView num = text(String.valueOf(d.getDayOfMonth()), 15, inMonth ? white : dim, isPicked || isToday);
        num.setGravity(Gravity.CENTER);
        if (isPicked) {
            num.setBackground(oval(accent, 0));
            num.setTextColor(white);
        } else if (isToday) {
            num.setBackground(oval(0, accent));
            num.setTextColor(accent);
        }
        box.addView(num, new LinearLayout.LayoutParams(dp(34), dp(34)));

        LinearLayout dotRow = new LinearLayout(this);
        dotRow.setGravity(Gravity.CENTER);
        dotRow.setPadding(0, dp(3), 0, 0);
        if (dayColors != null) {
            for (int i = 0; i < Math.min(3, dayColors.size()); i++) {
                View dot = new View(this);
                int c = dayColors.get(i);
                dot.setBackground(oval(inMonth ? c : withAlpha(c, 0.4f), 0));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(5), dp(5));
                lp.leftMargin = dp(1);
                lp.rightMargin = dp(1);
                dotRow.addView(dot, lp);
            }
        }
        box.addView(dotRow);

        box.setOnClickListener(v -> {
            picked = d;
            if (!inMonth) month = YearMonth.from(d);
            drawAll();
        });
        box.setOnLongClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            picked = d;
            if (!inMonth) month = YearMonth.from(d);
            drawAll();
            openEditor(null);
            return true;
        });
        return box;
    }

    private void drawDay() {
        LocalDate now = LocalDate.now();
        String rel = null;
        if (picked.equals(now)) rel = "Today";
        else if (picked.equals(now.plusDays(1))) rel = "Tomorrow";
        else if (picked.equals(now.minusDays(1))) rel = "Yesterday";

        List<JSONObject> evs = Store.forDay(picked.toString());
        String count = evs.size() == 1 ? "1 event" : evs.size() + " events";

        if (rel != null) {
            dayTitle.setText(rel);
            daySub.setText(picked.format(dayFmt) + " · " + count);
        } else {
            dayTitle.setText(picked.format(dayFmt));
            daySub.setText(count);
        }

        list.removeAllViews();
        if (evs.isEmpty()) {
            TextView empty = text("Nothing planned.\nTap + to add an event.", 14, muted, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(30), 0, 0);
            empty.setLineSpacing(dp(3), 1f);
            list.addView(empty, new LinearLayout.LayoutParams(-1, -2));
            return;
        }
        for (JSONObject ev : evs) list.addView(eventRow(ev));
    }

    private View eventRow(JSONObject ev) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(14), dp(14), dp(14));
        row.setBackground(round(card, 14));

        int c = Store.color(ev.optInt("color", 0));
        View bar = new View(this);
        bar.setBackground(round(c, 3));
        row.addView(bar, new LinearLayout.LayoutParams(dp(4), dp(40)));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(12), 0, dp(8), 0);

        TextView title = text(ev.optString("title"), 16, white, true);
        texts.addView(title);

        TextView sub = text(Store.timeText(ev), 13, muted, false);
        sub.setPadding(0, dp(2), 0, 0);
        texts.addView(sub);

        String note = ev.optString("note", "");
        if (!note.isEmpty()) {
            TextView n = text(note, 13, muted, false);
            n.setMaxLines(2);
            n.setPadding(0, dp(4), 0, 0);
            texts.addView(n);
        }
        row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1));

        if (ev.optInt("remind", -1) >= 0) {
            TextView bell = text("🔔", 14, white, false);
            bell.setAlpha(0.7f);
            row.addView(bell);
        }

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = dp(10);
        row.setLayoutParams(lp);
        row.setOnClickListener(v -> openEditor(ev));
        return row;
    }

    private void openEditor(JSONObject ev) {
        boolean editing = ev != null;
        LocalDate startDate = picked;
        if (editing) {
            try {
                startDate = LocalDate.parse(ev.optString("date"));
            } catch (Exception ignored) {
            }
        }
        int startHour;
        if (editing) startHour = ev.optInt("hour", -1);
        else if (picked.equals(LocalDate.now())) startHour = Math.min(23, LocalTime.now().getHour() + 1);
        else startHour = 9;

        LocalDate[] date = {startDate};
        int[] time = {startHour, editing ? ev.optInt("min", 0) : 0};
        int[] lastHour = {startHour < 0 ? 9 : startHour};
        int[] color = {editing ? ev.optInt("color", 0) : 0};
        int[] remind = {editing ? ev.optInt("remind", -1) : 10};

        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(20), dp(20), dp(16));
        box.setBackground(round(card, 22));
        scroll.addView(box);

        box.addView(text(editing ? "Edit event" : "New event", 20, white, true));

        EditText title = field("Title");
        title.setSingleLine(true);
        title.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        if (editing) title.setText(ev.optString("title"));
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-1, -2);
        tl.topMargin = dp(16);
        box.addView(title, tl);

        EditText note = field("Notes (optional)");
        note.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        note.setMaxLines(4);
        if (editing) note.setText(ev.optString("note", ""));
        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(-1, -2);
        nl.topMargin = dp(10);
        box.addView(note, nl);

        TextView dateVal = valueText(date[0].format(dayFmt));
        View dateRow = optionRow("Date", dateVal);
        dateRow.setOnClickListener(v -> new DatePickerDialog(this, (p, y, m, d) -> {
            date[0] = LocalDate.of(y, m + 1, d);
            dateVal.setText(date[0].format(dayFmt));
        }, date[0].getYear(), date[0].getMonthValue() - 1, date[0].getDayOfMonth()).show());
        box.addView(dateRow);

        Switch allDay = new Switch(this);
        allDay.setChecked(time[0] < 0);
        int[][] states = {{android.R.attr.state_checked}, {}};
        allDay.setThumbTintList(new ColorStateList(states, new int[]{accent, 0xFFB0B8C8}));
        allDay.setTrackTintList(new ColorStateList(states, new int[]{withAlpha(accent, 0.5f), dim}));
        LinearLayout allRow = new LinearLayout(this);
        allRow.setGravity(Gravity.CENTER_VERTICAL);
        allRow.setPadding(dp(2), dp(14), 0, dp(4));
        allRow.addView(text("All day", 15, white, false), new LinearLayout.LayoutParams(0, -2, 1));
        allRow.addView(allDay);
        box.addView(allRow);

        TextView timeVal = valueText(time[0] < 0 ? "" : LocalTime.of(time[0], time[1]).format(Store.timeFmt));
        View timeRow = optionRow("Time", timeVal);
        timeRow.setVisibility(time[0] < 0 ? View.GONE : View.VISIBLE);
        timeRow.setOnClickListener(v -> new TimePickerDialog(this, (p, h, m) -> {
            time[0] = h;
            time[1] = m;
            lastHour[0] = h;
            timeVal.setText(LocalTime.of(h, m).format(Store.timeFmt));
        }, Math.max(0, time[0]), time[1], false).show());
        box.addView(timeRow);

        allDay.setOnCheckedChangeListener((b, on) -> {
            if (on) {
                if (time[0] >= 0) lastHour[0] = time[0];
                time[0] = -1;
                timeRow.setVisibility(View.GONE);
            } else {
                time[0] = lastHour[0];
                timeVal.setText(LocalTime.of(time[0], time[1]).format(Store.timeFmt));
                timeRow.setVisibility(View.VISIBLE);
            }
        });

        TextView colorLabel = text("Color", 15, white, false);
        colorLabel.setPadding(dp(2), dp(16), 0, dp(10));
        box.addView(colorLabel);

        LinearLayout chips = new LinearLayout(this);
        chips.setGravity(Gravity.CENTER_VERTICAL);
        View[] chipViews = new View[Store.colors.length];
        for (int i = 0; i < Store.colors.length; i++) {
            View chip = new View(this);
            int idx = i;
            chip.setOnClickListener(v -> {
                color[0] = idx;
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                paintChips(chipViews, color[0]);
            });
            chipViews[i] = chip;
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(dp(32), dp(32));
            cl.rightMargin = dp(10);
            chips.addView(chip, cl);
        }
        paintChips(chipViews, color[0]);
        box.addView(chips);

        TextView remindVal = valueText(Store.remindName(remind[0]));
        View remindRow = optionRow("Reminder", remindVal);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2);
        rl.topMargin = dp(10);
        remindRow.setLayoutParams(rl);
        remindRow.setOnClickListener(v -> {
            int sel = 0;
            for (int i = 0; i < Store.remindMins.length; i++) {
                if (Store.remindMins[i] == remind[0]) sel = i;
            }
            new AlertDialog.Builder(this)
                    .setTitle("Reminder")
                    .setSingleChoiceItems(Store.remindNames, sel, (dd, which) -> {
                        remind[0] = Store.remindMins[which];
                        remindVal.setText(Store.remindNames[which]);
                        dd.dismiss();
                    })
                    .show();
        });
        box.addView(remindRow);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        buttons.setPadding(0, dp(22), 0, 0);

        if (editing) {
            TextView del = text("Delete", 15, red, true);
            del.setPadding(dp(4), dp(10), dp(10), dp(10));
            del.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setTitle("Delete event?")
                    .setMessage("\"" + ev.optString("title") + "\" will be removed.")
                    .setPositiveButton("Delete", (dd, w) -> {
                        int id = ev.optInt("id");
                        Store.remove(id);
                        Reminders.cancel(this, id);
                        drawAll();
                        dialog.dismiss();
                    })
                    .setNegativeButton("Cancel", null)
                    .show());
            buttons.addView(del);
        }

        buttons.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));

        TextView cancel = text("Cancel", 15, muted, true);
        cancel.setPadding(dp(14), dp(10), dp(14), dp(10));
        cancel.setOnClickListener(v -> dialog.dismiss());
        buttons.addView(cancel);

        TextView save = text("Save", 15, white, true);
        save.setPadding(dp(22), dp(10), dp(22), dp(10));
        save.setBackground(round(accent, 20));
        save.setOnClickListener(v -> {
            String t = title.getText().toString().trim();
            if (t.isEmpty()) {
                title.setError("Give it a title");
                title.requestFocus();
                return;
            }
            try {
                JSONObject out = new JSONObject();
                out.put("id", editing ? ev.optInt("id") : Store.nextId());
                out.put("title", t);
                out.put("note", note.getText().toString().trim());
                out.put("date", date[0].toString());
                out.put("hour", time[0]);
                out.put("min", time[0] < 0 ? 0 : time[1]);
                out.put("color", color[0]);
                out.put("remind", remind[0]);
                Store.put(out);
                Reminders.schedule(this, out);
            } catch (Exception e) {
                Toast.makeText(this, "Couldn't save that", Toast.LENGTH_SHORT).show();
                return;
            }
            if (remind[0] >= 0 && !canNotify()) {
                Toast.makeText(this, "Turn on notifications to get reminders", Toast.LENGTH_LONG).show();
                askNotifications();
            }
            picked = date[0];
            month = YearMonth.from(picked);
            drawAll();
            dialog.dismiss();
        });
        buttons.addView(save);
        box.addView(buttons);

        dialog.setContentView(scroll);
        Window win = dialog.getWindow();
        if (win != null) {
            win.setBackgroundDrawable(new ColorDrawable(0));
            win.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        dialog.show();
        if (win != null) {
            int width = getResources().getDisplayMetrics().widthPixels - dp(32);
            win.setLayout(width, -2);
        }
        if (!editing) {
            title.requestFocus();
            if (win != null) win.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
    }

    private void paintChips(View[] chips, int sel) {
        for (int i = 0; i < chips.length; i++) {
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(Store.colors[i]);
            if (i == sel) g.setStroke(dp(3), white);
            chips[i].setBackground(g);
            chips[i].setScaleX(i == sel ? 1.1f : 1f);
            chips[i].setScaleY(i == sel ? 1.1f : 1f);
        }
    }

    private EditText field(String hint) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setHintTextColor(muted);
        e.setTextColor(white);
        e.setTextSize(15);
        e.setPadding(dp(14), dp(12), dp(14), dp(12));
        e.setBackground(round(card2, 12));
        return e;
    }

    private TextView valueText(String s) {
        TextView t = text(s, 15, accent, true);
        t.setGravity(Gravity.END);
        return t;
    }

    private View optionRow(String label, TextView value) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(13), dp(14), dp(13));
        row.setBackground(round(card2, 12));
        row.addView(text(label, 15, white, false), new LinearLayout.LayoutParams(-2, -2));
        row.addView(value, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(10);
        row.setLayoutParams(lp);
        return row;
    }

    private TextView arrow(String s) {
        TextView t = text(s, 22, white, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, 0, 0, dp(3));
        t.setBackground(round(card, 18));
        return t;
    }

    private TextView text(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radius));
        return g;
    }

    private GradientDrawable oval(int fill, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(fill);
        if (stroke != 0) g.setStroke(dp(2), stroke);
        return g;
    }

    private int withAlpha(int color, float a) {
        return ((int) (a * 255) << 24) | (color & 0x00FFFFFF);
    }

    private int dp(float v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
