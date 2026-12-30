package com.awell.splitwindow.splitwindow;

import android.content.Context;
import android.graphics.Rect;
import android.view.ViewParent;

public interface ISplitWindow {
    void checkUpdateSurface();

    Rect getBounds();

    Context getSplitContext();

    void hide();

    boolean isFullWindow();

    boolean isShowing();

    void setDisAllowDispatchParent(ViewParent viewParent);

    void setFullWindow(boolean z);

    void setSplitCallback(ISplitCallBack iSplitCallBack);

    void show();
}
