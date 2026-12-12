package com.calendar.app;

import android.view.View;

abstract class Page {

    final MainActivity a;
    View root;

    Page(MainActivity a) {
        this.a = a;
    }

    View view() {
        if (root == null) root = create();
        return root;
    }

    abstract View create();

    void refresh() {
    }

    void leave() {
    }
}
