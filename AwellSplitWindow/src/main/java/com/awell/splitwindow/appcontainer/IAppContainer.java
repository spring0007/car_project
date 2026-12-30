package com.awell.splitwindow.appcontainer;

import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.Surface;
import com.awell.splitwindow.appcontainer.SplitPresentation;
import com.awell.splitwindow.presentationapp.IPresentationApp;
import com.awell.splitwindow.splitwindow.SplitTextureView;

public interface IAppContainer {
    void disable();

    void enable();

    int getDisplayId();

    int getHeight();

    String getPackage();

    int getWidth();

    void onKeyEvent(KeyEvent keyEvent , boolean isCurrentAppFull);

    void onTouchevent(MotionEvent motionEvent , boolean isCurrentAppFull);

    void refresh(boolean z);

    void resetSurface(boolean z);

    void setAppPresnetationApp(IPresentationApp iPresentationApp);

    void setOnSplitKeyListener(SplitPresentation.OnSplitKeyListener onSplitKeyListener);

    void setPackage(String str);

    void setSurface(Surface surface, int i, int i2, boolean z);

    void setTextureViewWindow(SplitTextureView splitTextureView);
    void setTextureViewFullWindow(SplitTextureView splitTextureView);
}
