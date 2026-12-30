package com.awell.splitwindow.provider;

import android.view.KeyEvent;
import com.awell.splitwindow.appcontainer.IAppContainer;
import com.awell.splitwindow.appcontainer.SplitPresentation;
import com.awell.splitwindow.presentationapp.IPresentationApp;
import com.awell.splitwindow.splitwindow.ISplitWindow;
import com.awell.splitwindow.splitwindow.SplitTextureView;

import java.util.List;

public interface IAppContainerProvider {
    void changePackge(String str);

    IAppContainer getAppContainer(int i);

    IAppContainer getCurAppContainer();

    int getCurIndex();

    IPresentationApp getCurPresentationApp();

    IAppContainer getFullModeAppContainer();

    List<String> getPackageList();

    ISplitWindow getSplitWindow(String str);

    void init(int i);

    boolean isInBounds(int i, int i2);

    void onKeyDown(KeyEvent keyEvent);

    void refresh();

    void refreshPackage();

    void refreshWindow();

    void setDefaultPackge(List<String> list);

    void setOnSplitKeyListener(SplitPresentation.OnSplitKeyListener onSplitKeyListener);

    void setSplitWindow(ISplitWindow iSplitWindow, String str, boolean z);

    void setSplitWindows(SplitTextureView splitTextureView , ISplitWindow... iSplitWindowArr);

    void turnToIndex(int i);

    void turnToNext();
}
