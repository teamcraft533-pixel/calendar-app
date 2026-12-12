package com.calendar.app;

public class Theme {

    static final int[] accents = {0xFFE0533D, 0xFF1A73E8, 0xFF188038, 0xFFE8710A, 0xFF9334E6, 0xFF00897B};
    static final String[] accentNames = {"Red", "Blue", "Green", "Orange", "Purple", "Teal"};

    static boolean dark;
    static int bg, surface, surface2, line, text, sub, faint, accent;

    static void load() {
        dark = Store.prefs().getBoolean("dark", true);
        if (dark) {
            bg = 0xFF161616;
            surface = 0xFF222222;
            surface2 = 0xFF303030;
            line = 0xFF2E2E2E;
            text = 0xFFE8E8E8;
            sub = 0xFF9A9A9A;
            faint = 0xFF525252;
        } else {
            bg = 0xFFFFFFFF;
            surface = 0xFFF2F2F2;
            surface2 = 0xFFE6E6E6;
            line = 0xFFE4E4E4;
            text = 0xFF1C1C1C;
            sub = 0xFF6E6E6E;
            faint = 0xFFC2C2C2;
        }
        accent = accents[accentIndex()];
    }

    static int accentIndex() {
        int i = Store.prefs().getInt("accent", 0);
        if (i < 0 || i >= accents.length) i = 0;
        return i;
    }
}
