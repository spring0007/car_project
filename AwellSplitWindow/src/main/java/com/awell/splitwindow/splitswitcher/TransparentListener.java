package com.awell.splitwindow.splitswitcher;

import android.app.Activity;
import android.content.Context;

public class TransparentListener implements ISwitcherListener {
    private Context mContext;

    public TransparentListener(Context context) {
        this.mContext = context;
    }

    @Override
    public void onChange(boolean isFull) {
        if (isFull) {
            onEnterFull();
        } else {
            onQuitFull();
        }
    }

    private void onEnterFull() {
        ((Activity) this.mContext).getWindow().getDecorView().setSystemUiVisibility(256);
        ((Activity) this.mContext).getWindow().clearFlags(Integer.MIN_VALUE);
        ((Activity) this.mContext).getWindow().addFlags(1024);
        ((Activity) this.mContext).getWindow().addFlags(67108864);
    }

    private void onQuitFull() {
        ((Activity) this.mContext).getWindow().getDecorView().setSystemUiVisibility(1280);
        ((Activity) this.mContext).getWindow().addFlags(Integer.MIN_VALUE);
        ((Activity) this.mContext).getWindow().clearFlags(1024);
        ((Activity) this.mContext).getWindow().clearFlags(67108864);
    }
}
