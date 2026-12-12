package com.calendar.app;

import android.app.AlertDialog;
import android.content.Intent;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

class SettingsPage extends Page {

    interface Toggle {
        void set(boolean on);
    }

    SettingsPage(MainActivity a) {
        super(a);
    }

    @Override
    View create() {
        ScrollView sc = new ScrollView(a);
        sc.setVerticalScrollBarEnabled(false);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, 0, 0, Ui.dp(32));
        sc.addView(box);

        TextView head = Ui.text(a, "Settings", 24, Theme.text, true);
        head.setPadding(Ui.dp(16), Ui.dp(12), Ui.dp(16), Ui.dp(4));
        box.addView(head);

        box.addView(section("Appearance"));
        box.addView(switchRow("Dark theme", null, Theme.dark, on -> {
            Store.setBool("dark", on);
            a.recreate();
        }));
        View accentDot = new View(a);
        accentDot.setBackground(Ui.oval(Theme.accent, 0));
        LinearLayout accentRow = row("Accent color", Theme.accentNames[Theme.accentIndex()], accentDot);
        accentRow.setOnClickListener(v -> new AlertDialog.Builder(a)
                .setTitle("Accent color")
                .setSingleChoiceItems(Theme.accentNames, Theme.accentIndex(), (d, which) -> {
                    Store.setInt("accent", which);
                    d.dismiss();
                    a.recreate();
                })
                .show());
        box.addView(accentRow);

        box.addView(section("Calendar"));
        box.addView(switchRow("Start week on Monday", null, Store.mondayFirst(), on -> Store.setBool("monday", on)));
        box.addView(switchRow("24-hour time", null, Store.use24(), on -> Store.setBool("h24", on)));
        box.addView(switchRow("Show holidays", "US holidays on your calendar", Store.holidays(), on -> Store.setBool("holidays", on)));

        LinearLayout remRow = row("Default reminder", Store.remindName(Store.defaultRemind()), null);
        remRow.setOnClickListener(v -> {
            int sel = 0;
            for (int i = 0; i < Store.remindMins.length; i++) {
                if (Store.remindMins[i] == Store.defaultRemind()) sel = i;
            }
            new AlertDialog.Builder(a)
                    .setTitle("Default reminder")
                    .setSingleChoiceItems(Store.remindNames, sel, (d, which) -> {
                        Store.setInt("defRemind", Store.remindMins[which]);
                        subOf(remRow).setText(Store.remindNames[which]);
                        d.dismiss();
                    })
                    .show();
        });
        box.addView(remRow);

        View colorDot = new View(a);
        colorDot.setBackground(Ui.oval(Store.color(Store.defaultColor()), 0));
        LinearLayout colorRow = row("Default event color", Store.colorName(Store.defaultColor()), colorDot);
        colorRow.setOnClickListener(v -> EventEditor.pickColor(a, Store.defaultColor(), i -> {
            Store.setInt("defColor", i);
            subOf(colorRow).setText(Store.colorName(i));
            colorDot.setBackground(Ui.oval(Store.color(i), 0));
        }));
        box.addView(colorRow);

        box.addView(section("Data"));
        LinearLayout backup = row("Back up", "Share your events and idea boards as text", null);
        backup.setOnClickListener(v -> {
            try {
                Intent send = new Intent(Intent.ACTION_SEND);
                send.setType("text/plain");
                send.putExtra(Intent.EXTRA_SUBJECT, "Calendar backup");
                send.putExtra(Intent.EXTRA_TEXT, Store.backup());
                a.startActivity(Intent.createChooser(send, "Save backup to"));
            } catch (Exception e) {
                Toast.makeText(a, "Couldn't make a backup", Toast.LENGTH_SHORT).show();
            }
        });
        box.addView(backup);

        LinearLayout restore = row("Restore", "Paste a backup to bring everything back", null);
        restore.setOnClickListener(v -> restore());
        box.addView(restore);

        LinearLayout wipe = row("Delete all events", "Idea boards are kept", null);
        ((TextView) ((LinearLayout) wipe.getChildAt(0)).getChildAt(0)).setTextColor(0xFFE53935);
        wipe.setOnClickListener(v -> new AlertDialog.Builder(a)
                .setTitle("Delete all events?")
                .setMessage("Every event and reminder will be removed. This can't be undone.")
                .setPositiveButton("Delete all", (d, w) -> {
                    Reminders.cancelAll(a);
                    Store.prefs().edit().remove("events").apply();
                    Toast.makeText(a, "All events deleted", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show());
        box.addView(wipe);

        box.addView(section("About"));
        box.addView(row("Calendar", "Version 2.0", null));
        return sc;
    }

    private void restore() {
        EditText e = new EditText(a);
        e.setHint("Paste backup here");
        e.setTextColor(Theme.text);
        e.setHintTextColor(Theme.sub);
        e.setTextSize(13);
        e.setMinLines(3);
        e.setMaxLines(8);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        FrameLayout wrap = new FrameLayout(a);
        wrap.setPadding(Ui.dp(20), Ui.dp(8), Ui.dp(20), 0);
        wrap.addView(e);
        new AlertDialog.Builder(a)
                .setTitle("Restore backup")
                .setMessage("This replaces what's in the app now.")
                .setView(wrap)
                .setPositiveButton("Restore", (d, w) -> {
                    try {
                        Reminders.cancelAll(a);
                        Store.restore(e.getText().toString());
                        Reminders.rescheduleAll(a);
                        Toast.makeText(a, "Backup restored", Toast.LENGTH_SHORT).show();
                        a.recreate();
                    } catch (Exception ex) {
                        Reminders.rescheduleAll(a);
                        Toast.makeText(a, "That doesn't look like a backup", Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private TextView section(String name) {
        TextView t = Ui.text(a, name, 13, Theme.accent, true);
        t.setPadding(Ui.dp(16), Ui.dp(22), Ui.dp(16), Ui.dp(6));
        return t;
    }

    private TextView subOf(LinearLayout row) {
        return (TextView) ((LinearLayout) row.getChildAt(0)).getChildAt(1);
    }

    private LinearLayout row(String title, String sub, View right) {
        LinearLayout r = new LinearLayout(a);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(Ui.dp(16), Ui.dp(12), Ui.dp(16), Ui.dp(12));
        r.setMinimumHeight(Ui.dp(56));
        r.setBackground(Ui.press(0, 0));
        LinearLayout texts = new LinearLayout(a);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.addView(Ui.text(a, title, 16, Theme.text, false));
        TextView s = Ui.text(a, sub == null ? "" : sub, 13, Theme.sub, false);
        s.setPadding(0, Ui.dp(2), 0, 0);
        if (sub == null) s.setVisibility(View.GONE);
        texts.addView(s);
        r.addView(texts, new LinearLayout.LayoutParams(0, -2, 1));
        if (right != null) {
            LinearLayout.LayoutParams lp = right instanceof Switch
                    ? new LinearLayout.LayoutParams(-2, -2)
                    : new LinearLayout.LayoutParams(Ui.dp(20), Ui.dp(20));
            r.addView(right, lp);
        }
        return r;
    }

    private LinearLayout switchRow(String title, String sub, boolean on, Toggle toggle) {
        Switch s = new Switch(a);
        s.setChecked(on);
        Ui.tint(s);
        s.setOnCheckedChangeListener((b, v) -> toggle.set(v));
        LinearLayout r = row(title, sub, s);
        r.setOnClickListener(v -> s.toggle());
        return r;
    }
}
