package com.calendar.app;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.Dialog;
import android.app.TimePickerDialog;
import android.content.res.ColorStateList;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

class EventEditor {

    static void show(MainActivity a, JSONObject ev, LocalDate day, Runnable done) {
        boolean editing = ev != null;
        LocalDate startDate = day == null ? LocalDate.now() : day;
        if (editing) {
            LocalDate s = Store.start(ev);
            if (s != null) startDate = s;
        }
        int h0;
        if (editing) h0 = ev.optInt("hour", -1);
        else if (startDate.equals(LocalDate.now())) h0 = Math.min(22, LocalTime.now().getHour() + 1);
        else h0 = 9;

        LocalDate[] date = {startDate};
        int[] t = {Math.max(0, h0), editing ? ev.optInt("min", 0) : 0, editing ? ev.optInt("eh", -1) : -1, editing ? ev.optInt("em", 0) : 0};
        if (t[2] < 0) {
            t[2] = Math.min(23, t[0] + 1);
            t[3] = t[1];
        }
        int[] color = {editing ? ev.optInt("color", Store.defaultColor()) : Store.defaultColor()};
        int[] remind = {editing ? ev.optInt("remind", -1) : Store.defaultRemind()};
        int[] repeat = {editing ? ev.optInt("repeat", 0) : 0};
        DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.getDefault());

        Dialog d = new Dialog(a, Theme.dark ? android.R.style.Theme_Material_NoActionBar : android.R.style.Theme_Material_Light_NoActionBar);

        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Theme.bg);
        root.setFitsSystemWindows(true);

        LinearLayout top = new LinearLayout(a);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(Ui.dp(6), Ui.dp(6), Ui.dp(12), Ui.dp(6));
        ImageView close = Ui.iconButton(a, R.drawable.ic_close, Theme.text);
        close.setOnClickListener(v -> d.dismiss());
        top.addView(close);
        TextView head = Ui.text(a, editing ? "Edit event" : "New event", 18, Theme.text, true);
        head.setPadding(Ui.dp(10), 0, 0, 0);
        top.addView(head, new LinearLayout.LayoutParams(0, -2, 1));
        TextView save = Ui.text(a, "Save", 15, 0xFFFFFFFF, true);
        save.setPadding(Ui.dp(20), Ui.dp(8), Ui.dp(20), Ui.dp(8));
        save.setBackground(Ui.press(Theme.accent, 18));
        top.addView(save);
        root.addView(top);

        ScrollView sc = new ScrollView(a);
        sc.setVerticalScrollBarEnabled(false);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, 0, 0, Ui.dp(40));
        sc.addView(box);

        EditText title = new EditText(a);
        title.setBackground(null);
        title.setTextSize(22);
        title.setTextColor(Theme.text);
        title.setHint("Add title");
        title.setHintTextColor(Theme.faint);
        title.setSingleLine(true);
        title.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        title.setPadding(Ui.dp(56), Ui.dp(10), Ui.dp(16), Ui.dp(18));
        if (editing) title.setText(ev.optString("title"));
        box.addView(title);
        box.addView(Ui.divider(a));

        Switch allDay = new Switch(a);
        allDay.setChecked(editing && h0 < 0);
        Ui.tint(allDay);
        LinearLayout allRow = row(a, icon(a, R.drawable.ic_time), Ui.text(a, "All day", 15, Theme.text, false), allDay);
        allRow.setOnClickListener(v -> allDay.toggle());
        box.addView(allRow);

        TextView dateVal = Ui.text(a, date[0].format(dateFmt), 15, Theme.text, false);
        TextView startVal = Ui.text(a, Store.time(t[0], t[1]), 15, Theme.text, false);
        startVal.setPadding(Ui.dp(12), Ui.dp(4), 0, Ui.dp(4));
        LinearLayout startRow = row(a, null, dateVal, startVal);
        box.addView(startRow);

        TextView endVal = Ui.text(a, Store.time(t[2], t[3]), 15, Theme.text, false);
        endVal.setPadding(Ui.dp(12), Ui.dp(4), 0, Ui.dp(4));
        LinearLayout endRow = row(a, null, Ui.text(a, "Ends", 15, Theme.sub, false), endVal);
        box.addView(endRow);

        startVal.setVisibility(allDay.isChecked() ? View.GONE : View.VISIBLE);
        endRow.setVisibility(allDay.isChecked() ? View.GONE : View.VISIBLE);
        allDay.setOnCheckedChangeListener((b, on) -> {
            startVal.setVisibility(on ? View.GONE : View.VISIBLE);
            endRow.setVisibility(on ? View.GONE : View.VISIBLE);
        });

        TextView repVal = Ui.text(a, Store.repeatName(repeat[0], date[0]), 15, Theme.text, false);

        startRow.setOnClickListener(v -> new DatePickerDialog(a, (p, y, m, dd) -> {
            date[0] = LocalDate.of(y, m + 1, dd);
            dateVal.setText(date[0].format(dateFmt));
            repVal.setText(Store.repeatName(repeat[0], date[0]));
        }, date[0].getYear(), date[0].getMonthValue() - 1, date[0].getDayOfMonth()).show());

        startVal.setOnClickListener(v -> new TimePickerDialog(a, (p, h, m) -> {
            int dur = (t[2] * 60 + t[3]) - (t[0] * 60 + t[1]);
            if (dur < 0) dur = 60;
            t[0] = h;
            t[1] = m;
            int end = Math.min(23 * 60 + 59, h * 60 + m + dur);
            t[2] = end / 60;
            t[3] = end % 60;
            startVal.setText(Store.time(t[0], t[1]));
            endVal.setText(Store.time(t[2], t[3]));
        }, t[0], t[1], Store.use24()).show());

        endRow.setOnClickListener(v -> new TimePickerDialog(a, (p, h, m) -> {
            if (h * 60 + m < t[0] * 60 + t[1]) {
                Toast.makeText(a, "End time can't be before the start", Toast.LENGTH_SHORT).show();
                return;
            }
            t[2] = h;
            t[3] = m;
            endVal.setText(Store.time(t[2], t[3]));
        }, t[2], t[3], Store.use24()).show());

        box.addView(Ui.divider(a));

        LinearLayout repRow = row(a, icon(a, R.drawable.ic_repeat), repVal, null);
        repRow.setOnClickListener(v -> {
            String[] names = new String[5];
            for (int i = 0; i < 5; i++) names[i] = Store.repeatName(i, date[0]);
            new AlertDialog.Builder(a)
                    .setSingleChoiceItems(names, repeat[0], (dd, which) -> {
                        repeat[0] = which;
                        repVal.setText(names[which]);
                        dd.dismiss();
                    })
                    .show();
        });
        box.addView(repRow);

        TextView remVal = Ui.text(a, Store.remindName(remind[0]), 15, Theme.text, false);
        LinearLayout remRow = row(a, icon(a, R.drawable.ic_bell), remVal, null);
        remRow.setOnClickListener(v -> {
            int sel = 0;
            for (int i = 0; i < Store.remindMins.length; i++) {
                if (Store.remindMins[i] == remind[0]) sel = i;
            }
            new AlertDialog.Builder(a)
                    .setSingleChoiceItems(Store.remindNames, sel, (dd, which) -> {
                        remind[0] = Store.remindMins[which];
                        remVal.setText(Store.remindNames[which]);
                        dd.dismiss();
                    })
                    .show();
        });
        box.addView(remRow);
        box.addView(Ui.divider(a));

        ImageView dot = icon(a, R.drawable.ic_dot);
        dot.setImageTintList(ColorStateList.valueOf(Store.color(color[0])));
        TextView colorVal = Ui.text(a, Store.colorName(color[0]), 15, Theme.text, false);
        LinearLayout colorRow = row(a, dot, colorVal, null);
        colorRow.setOnClickListener(v -> pickColor(a, color[0], i -> {
            color[0] = i;
            dot.setImageTintList(ColorStateList.valueOf(Store.color(i)));
            colorVal.setText(Store.colorName(i));
        }));
        box.addView(colorRow);
        box.addView(Ui.divider(a));

        EditText place = field(a, "Add location");
        place.setSingleLine(true);
        if (editing) place.setText(ev.optString("place", ""));
        box.addView(row(a, icon(a, R.drawable.ic_place), place, null));

        EditText note = field(a, "Add description");
        note.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        note.setMaxLines(8);
        if (editing) note.setText(ev.optString("note", ""));
        box.addView(row(a, icon(a, R.drawable.ic_notes), note, null));

        if (editing) {
            box.addView(Ui.divider(a));
            LinearLayout dup = row(a, icon(a, R.drawable.ic_copy), Ui.text(a, "Duplicate", 15, Theme.text, false), null);
            dup.setOnClickListener(v -> {
                try {
                    JSONObject copy = new JSONObject(ev.toString());
                    copy.put("id", Store.nextId());
                    Store.put(copy);
                    Reminders.schedule(a, copy);
                    Toast.makeText(a, "Event duplicated", Toast.LENGTH_SHORT).show();
                } catch (Exception ignored) {
                }
                d.dismiss();
                done.run();
            });
            box.addView(dup);

            ImageView delIcon = icon(a, R.drawable.ic_delete);
            delIcon.setImageTintList(ColorStateList.valueOf(0xFFE53935));
            LinearLayout del = row(a, delIcon, Ui.text(a, "Delete event", 15, 0xFFE53935, false), null);
            del.setOnClickListener(v -> new AlertDialog.Builder(a)
                    .setTitle("Delete event?")
                    .setMessage(Store.repeat(ev) > 0 ? "This removes every repeat of this event." : "This can't be undone.")
                    .setPositiveButton("Delete", (dd, w) -> {
                        int id = ev.optInt("id");
                        Store.remove(id);
                        Reminders.cancel(a, id);
                        d.dismiss();
                        done.run();
                    })
                    .setNegativeButton("Cancel", null)
                    .show());
            box.addView(del);
        }

        root.addView(sc, new LinearLayout.LayoutParams(-1, 0, 1));

        save.setOnClickListener(v -> {
            String tt = title.getText().toString().trim();
            if (tt.isEmpty()) tt = "(No title)";
            boolean all = allDay.isChecked();
            try {
                JSONObject out = new JSONObject();
                out.put("id", editing ? ev.optInt("id") : Store.nextId());
                out.put("title", tt);
                out.put("note", note.getText().toString().trim());
                out.put("place", place.getText().toString().trim());
                out.put("date", date[0].toString());
                out.put("hour", all ? -1 : t[0]);
                out.put("min", all ? 0 : t[1]);
                out.put("eh", all ? -1 : t[2]);
                out.put("em", all ? 0 : t[3]);
                out.put("color", color[0]);
                out.put("remind", remind[0]);
                out.put("repeat", repeat[0]);
                Store.put(out);
                Reminders.schedule(a, out);
            } catch (Exception e) {
                Toast.makeText(a, "Couldn't save that", Toast.LENGTH_SHORT).show();
                return;
            }
            if (remind[0] >= 0 && !a.canNotify()) {
                Toast.makeText(a, "Turn on notifications to get reminders", Toast.LENGTH_LONG).show();
                a.askNotifications();
            }
            a.calendar.goTo(date[0]);
            d.dismiss();
            done.run();
        });

        d.setContentView(root);
        Window win = d.getWindow();
        if (win != null) {
            win.setStatusBarColor(Theme.bg);
            win.setNavigationBarColor(Theme.bg);
            win.setLayout(-1, -1);
            int mode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
            if (!editing) mode |= WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE;
            win.setSoftInputMode(mode);
            if (!Theme.dark) win.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        }
        d.show();
        if (!editing) title.requestFocus();
    }

    interface Pick {
        void picked(int i);
    }

    static void pickColor(MainActivity a, int current, Pick pick) {
        LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, Ui.dp(8), 0, Ui.dp(8));
        AlertDialog dlg = new AlertDialog.Builder(a).setTitle("Color").setView(list).create();
        for (int i = 0; i < Store.colors.length; i++) {
            LinearLayout r = new LinearLayout(a);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(Ui.dp(24), Ui.dp(12), Ui.dp(24), Ui.dp(12));
            r.setBackground(Ui.press(0, 0));
            View c = new View(a);
            c.setBackground(Ui.oval(Store.colors[i], 0));
            r.addView(c, new LinearLayout.LayoutParams(Ui.dp(20), Ui.dp(20)));
            TextView n = Ui.text(a, Store.colorNames[i], 15, Theme.text, i == current);
            n.setPadding(Ui.dp(18), 0, 0, 0);
            r.addView(n);
            int idx = i;
            r.setOnClickListener(v -> {
                pick.picked(idx);
                dlg.dismiss();
            });
            list.addView(r);
        }
        dlg.show();
    }

    private static ImageView icon(MainActivity a, int res) {
        return Ui.icon(a, res, Theme.sub);
    }

    private static EditText field(MainActivity a, String hint) {
        EditText e = new EditText(a);
        e.setBackground(null);
        e.setHint(hint);
        e.setHintTextColor(Theme.sub);
        e.setTextColor(Theme.text);
        e.setTextSize(15);
        e.setPadding(0, Ui.dp(4), 0, Ui.dp(4));
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        return e;
    }

    private static LinearLayout row(MainActivity a, View icon, View main, View right) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setMinimumHeight(Ui.dp(54));
        r.setPadding(0, Ui.dp(6), Ui.dp(16), Ui.dp(6));
        r.setBackground(Ui.press(0, 0));
        FrameLayout ib = new FrameLayout(a);
        if (icon != null) ib.addView(icon, new FrameLayout.LayoutParams(Ui.dp(22), Ui.dp(22), Gravity.CENTER));
        r.addView(ib, new LinearLayout.LayoutParams(Ui.dp(56), Ui.dp(24)));
        r.addView(main, new LinearLayout.LayoutParams(0, -2, 1));
        if (right != null) r.addView(right);
        return r;
    }
}
