package com.awell.splitwindow.presentationapp;

import com.awell.splitwindow.appcontainer.IAppContainer;

public interface IPresentationApp {
    void checkStatusAndShow();

    void dismiss();

    void dismissAndReset();

    void dismissForFullShow();

    boolean isAppExist();

    boolean isShowing();

    boolean isThis(String str);

    void setAppContainer(IAppContainer iAppContainer);

    void setPresentationView(IPrensentationView iPrensentationView);

    void show();
}
