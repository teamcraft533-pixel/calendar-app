package com.calendar.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.time.LocalDate;

public class MainActivity extends Activity {

    CalendarPage calendar;
    Page[] pages;
    int tab;

    private FrameLayout content;
    private final ImageView[] navIcons = new ImageView[4];
    private final TextView[] navLabels = new TextView[4];
    private final String[] tabNames = {"Calendar", "Upcoming", "Ideas", "Settings"};
    private final int[] tabIcons = {R.drawable.ic_today, R.drawable.ic_list, R.drawable.ic_board, R.drawable.ic_settings};

    @Override
    protected void onCreate(Bundle saved) {
        Theme.load();
        setTheme(Theme.dark ? android.R.style.Theme_Material_NoActionBar : android.R.style.Theme_Material_Light_NoActionBar);
        super.onCreate(saved);
        Ui.dens = getResources().getDisplayMetrics().density;

        Window w = getWindow();
        w.setStatusBarColor(Theme.bg);
        w.setNavigationBarColor(Theme.bg);
        if (!Theme.dark) {
            w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        }

        calendar = new CalendarPage(this);
        pages = new Page[]{calendar, new AgendaPage(this), new BoardPage(this), new SettingsPage(this)};

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Theme.bg);
        root.setFitsSystemWindows(true);

        content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(Ui.divider(this));

        LinearLayout nav = new LinearLayout(this);
        nav.setPadding(0, Ui.dp(6), 0, Ui.dp(6));
        for (int i = 0; i < 4; i++) {
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setPadding(0, Ui.dp(4), 0, Ui.dp(4));
            item.setBackground(Ui.pressOval());
            ImageView ic = Ui.icon(this, tabIcons[i], Theme.sub);
            item.addView(ic, new LinearLayout.LayoutParams(Ui.dp(24), Ui.dp(24)));
            TextView label = Ui.text(this, tabNames[i], 11, Theme.sub, true);
            label.setPadding(0, Ui.dp(3), 0, 0);
            item.addView(label);
            navIcons[i] = ic;
            navLabels[i] = label;
            int idx = i;
            item.setOnClickListener(v -> showTab(idx));
            nav.addView(item, new LinearLayout.LayoutParams(0, -2, 1));
        }
        root.addView(nav);
        setContentView(root);

        tab = saved != null ? saved.getInt("tab", 0) : 0;
        LocalDate d = dateFrom(getIntent());
        if (d != null) {
            calendar.goTo(d);
            tab = 0;
        }
        showTab(tab);

        askNotifications();
        Reminders.rescheduleAll(this);
    }

    void showTab(int t) {
        if (t != tab && pages[tab].root != null) pages[tab].leave();
        tab = t;
        content.removeAllViews();
        View v = pages[t].view();
        if (v.getParent() != null) ((ViewGroup) v.getParent()).removeView(v);
        content.addView(v, new FrameLayout.LayoutParams(-1, -1));
        pages[t].refresh();
        for (int i = 0; i < 4; i++) {
            navIcons[i].setImageTintList(ColorStateList.valueOf(i == t ? Theme.accent : Theme.sub));
            navLabels[i].setTextColor(i == t ? Theme.text : Theme.sub);
        }
    }

    void openEditor(JSONObject ev, LocalDate day) {
        EventEditor.show(this, ev, day, () -> pages[tab].refresh());
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("tab", tab);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        LocalDate d = dateFrom(intent);
        if (d != null) {
            calendar.goTo(d);
            showTab(0);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pages != null && pages[tab].root != null) pages[tab].refresh();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (pages != null && pages[tab].root != null) pages[tab].leave();
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (tab == 0 && calendar != null && calendar.handleTouch(ev)) {
            MotionEvent cancel = MotionEvent.obtain(ev);
            cancel.setAction(MotionEvent.ACTION_CANCEL);
            super.dispatchTouchEvent(cancel);
            cancel.recycle();
            return true;
        }
        return super.dispatchTouchEvent(ev);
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

    void askNotifications() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 5);
        }
    }

    boolean canNotify() {
        return Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }
}
