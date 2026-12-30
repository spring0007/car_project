package com.awell.splitwindow.presentationapp;

import android.graphics.Rect;
import android.view.ViewGroup;

public interface IPrensentationView {
    void add(ViewGroup viewGroup, Rect rect);

    void hide();

    boolean isAdd();

    void remove();

    void show();
}
