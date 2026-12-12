package com.calendar.app;

import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

class AgendaPage extends Page {

    private EditText search;
    private LinearLayout list;

    AgendaPage(MainActivity a) {
        super(a);
    }

    @Override
    View create() {
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Ui.dp(16), Ui.dp(12), Ui.dp(16), 0);

        col.addView(Ui.text(a, "Upcoming", 24, Theme.text, true));

        LinearLayout field = new LinearLayout(a);
        field.setGravity(Gravity.CENTER_VERTICAL);
        field.setPadding(Ui.dp(14), 0, Ui.dp(8), 0);
        field.setBackground(Ui.round(Theme.surface, 24));
        field.addView(Ui.icon(a, R.drawable.ic_search, Theme.sub), new LinearLayout.LayoutParams(Ui.dp(20), Ui.dp(20)));
        search = new EditText(a);
        search.setBackground(null);
        search.setHint("Search events");
        search.setHintTextColor(Theme.sub);
        search.setTextColor(Theme.text);
        search.setTextSize(15);
        search.setSingleLine(true);
        search.setInputType(InputType.TYPE_CLASS_TEXT);
        search.setPadding(Ui.dp(10), Ui.dp(10), Ui.dp(4), Ui.dp(10));
        field.addView(search, new LinearLayout.LayoutParams(0, -2, 1));
        ImageView clear = Ui.iconButton(a, R.drawable.ic_close, Theme.sub);
        clear.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(36), Ui.dp(36)));
        clear.setOnClickListener(v -> search.setText(""));
        field.addView(clear);
        LinearLayout.LayoutParams fl = new LinearLayout.LayoutParams(-1, Ui.dp(46));
        fl.topMargin = Ui.dp(12);
        col.addView(field, fl);

        ScrollView scroll = new ScrollView(a);
        scroll.setVerticalScrollBarEnabled(false);
        list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, Ui.dp(4), 0, Ui.dp(24));
        scroll.addView(list);
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int st, int c, int af) {
            }

            @Override
            public void onTextChanged(CharSequence s, int st, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                refresh();
            }
        });
        return col;
    }

    @Override
    void refresh() {
        if (list == null) return;
        list.removeAllViews();
        String q = search.getText().toString().trim().toLowerCase(Locale.getDefault());
        List<JSONObject> all = Store.all();
        LocalDate today = LocalDate.now();

        if (q.isEmpty()) {
            boolean hol = Store.holidays();
            int shown = 0;
            for (int i = 0; i < 90; i++) {
                LocalDate day = today.plusDays(i);
                List<JSONObject> evs = Store.forDay(all, day);
                String holiday = hol ? Holidays.on(day) : null;
                if (evs.isEmpty() && holiday == null) continue;
                List<View> chips = new ArrayList<>();
                if (holiday != null) chips.add(chip(holiday, "Holiday", Theme.surface2, Theme.text, null, day));
                for (JSONObject ev : evs) {
                    chips.add(chip(ev.optString("title"), Store.timeRange(ev), Store.color(ev.optInt("color", 0)), 0xFFFFFFFF, ev, day));
                }
                list.addView(dayBlock(day, today, chips));
                shown++;
            }
            if (shown == 0) empty("Nothing coming up", "Events you add will show here");
        } else {
            List<JSONObject> hits = new ArrayList<>();
            for (JSONObject ev : all) {
                String hay = (ev.optString("title") + " " + ev.optString("note", "") + " " + ev.optString("place", "")).toLowerCase(Locale.getDefault());
                if (hay.contains(q)) hits.add(ev);
            }
            hits.sort((x, y) -> {
                LocalDate dx = Store.nextOn(x, today), dy = Store.nextOn(y, today);
                if (dx == null || dy == null) return 0;
                return dx.compareTo(dy);
            });
            for (JSONObject ev : hits) {
                LocalDate d = Store.nextOn(ev, today);
                List<View> chips = new ArrayList<>();
                chips.add(chip(ev.optString("title"), Store.timeRange(ev), Store.color(ev.optInt("color", 0)), 0xFFFFFFFF, ev, d));
                list.addView(dayBlock(d, today, chips));
            }
            if (hits.isEmpty()) empty("No results", "Try a different word");
        }
    }

    private void empty(String title, String sub) {
        TextView t = Ui.text(a, title, 15, Theme.sub, false);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, Ui.dp(40), 0, Ui.dp(4));
        list.addView(t, new LinearLayout.LayoutParams(-1, -2));
        TextView s = Ui.text(a, sub, 13, Theme.faint, false);
        s.setGravity(Gravity.CENTER);
        list.addView(s, new LinearLayout.LayoutParams(-1, -2));
    }

    private View dayBlock(LocalDate day, LocalDate today, List<View> chips) {
        LinearLayout row = new LinearLayout(a);
        row.setPadding(0, Ui.dp(14), 0, 0);

        LinearLayout left = new LinearLayout(a);
        left.setOrientation(LinearLayout.VERTICAL);
        left.setGravity(Gravity.CENTER_HORIZONTAL);
        boolean isToday = day != null && day.equals(today);
        String wd = day == null ? "" : day.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.getDefault()).toUpperCase(Locale.getDefault());
        TextView w = Ui.text(a, wd, 11, isToday ? Theme.accent : Theme.sub, true);
        w.setGravity(Gravity.CENTER);
        left.addView(w);
        TextView n = Ui.text(a, day == null ? "" : String.valueOf(day.getDayOfMonth()), 20, isToday ? 0xFFFFFFFF : Theme.text, true);
        n.setGravity(Gravity.CENTER);
        if (isToday) n.setBackground(Ui.oval(Theme.accent, 0));
        left.addView(n, new LinearLayout.LayoutParams(Ui.dp(38), Ui.dp(38)));
        if (day != null && (day.getYear() != today.getYear() || day.isBefore(today) || day.isAfter(today.plusDays(60)))) {
            TextView m = Ui.text(a, day.format(DateTimeFormatter.ofPattern("MMM yy", Locale.getDefault())), 10, Theme.sub, false);
            m.setGravity(Gravity.CENTER);
            left.addView(m);
        }
        row.addView(left, new LinearLayout.LayoutParams(Ui.dp(56), -2));

        LinearLayout right = new LinearLayout(a);
        right.setOrientation(LinearLayout.VERTICAL);
        for (View c : chips) right.addView(c);
        row.addView(right, new LinearLayout.LayoutParams(0, -2, 1));
        return row;
    }

    private View chip(String title, String sub, int bg, int fg, JSONObject ev, LocalDate day) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(Ui.dp(12), Ui.dp(9), Ui.dp(12), Ui.dp(9));
        c.setBackground(Ui.press(bg, 8));
        TextView t = Ui.text(a, title, 14, fg, true);
        t.setMaxLines(1);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        c.addView(t);
        TextView s = Ui.text(a, sub, 12, Ui.alpha(fg, 0.85f), false);
        c.addView(s);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(6);
        lp.topMargin = Ui.dp(2);
        c.setLayoutParams(lp);
        if (ev != null) c.setOnClickListener(v -> a.openEditor(ev, day));
        return c;
    }
}
