package com.awell.splitwindow.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.KeyEvent;
import com.awell.splitwindow.AMapManager;
import com.awell.splitwindow.SplitManager;
import com.awell.splitwindow.presentationapp.BaonyManager;
import com.awell.splitwindow.presentationapp.IPresentationApp;
import com.awell.splitwindow.utils.SplitUtils;

public class SystemBrocastReceiver extends BroadcastReceiver {
    public static final String ACTION_KEY_BACK = "awell.split.window.key.back";
    private static final String TAG = "awellsplitwindow_SystemBrocastReceiver";
    private OnKeyCallBack mOnKeyCallBack;

    public interface OnKeyCallBack {
        void onBackcar(boolean z);

        void onKeyEvent(boolean z, KeyEvent keyEvent);
    }

    public static IntentFilter generaIntentFilter() {
        IntentFilter inFilter = new IntentFilter();
        inFilter.addAction(ACTION_KEY_BACK);
        return inFilter;
    }

    public void setOnKeyCallBack(OnKeyCallBack onKeyCallBack) {
        this.mOnKeyCallBack = onKeyCallBack;
    }

    /* JADX INFO: Can't fix incorrect switch cases order, some code will duplicate */
    public void onReceive(final Context context, Intent intent) {
        String action = intent.getAction();
        Log.i(TAG, "onReceive: action=" + action);
        if (ACTION_KEY_BACK.equals(action)) {
            if (mOnKeyCallBack != null) {
                mOnKeyCallBack.onKeyEvent(true , new KeyEvent(0, 4));
            }
        }
    }
}
