package com.awell.splitwindow.splitwindow;

import android.view.MotionEvent;
import android.view.Surface;

public interface ISplitCallBack {
    void inputReceive(MotionEvent motionEvent);

    void surfaceCreate(Surface surface, int i, int i2);
}
