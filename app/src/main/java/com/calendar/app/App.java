package com.calendar.app;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;

public class App extends Application {

    static App app;
    static final String channel = "reminders";

    @Override
    public void onCreate() {
        super.onCreate();
        app = this;
        NotificationChannel ch = new NotificationChannel(channel, "Reminders", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("Event reminders");
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
    }
}
