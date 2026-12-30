package com.awell.splitwindow.appcontainer;

import android.app.Presentation;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.util.Log;
import android.view.Display;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;

public class SplitPresentation extends Presentation {
    private static final String TAG = "awellsplitwindow_SplitPresentation";
    private OnSplitKeyListener mOnSplitKeyListener;

    public interface OnSplitKeyListener {
        void onKey(int i, KeyEvent keyEvent);
    }

    public SplitPresentation(Context outerContext, Display display) {
        super(outerContext, display);
        init(outerContext);
    }

    public SplitPresentation(Context outerContext, Display display, int theme) {
        super(outerContext, display, theme);
        init(outerContext);
    }

    private void init(Context context) {
        Log.i(TAG, "init: ");
        FrameLayout frameLayout = new FrameLayout(context);
        setContentView(frameLayout, new FrameLayout.LayoutParams(-1, -1));
        frameLayout.setBackgroundColor(Color.TRANSPARENT);

        Window window = getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
//        window.setLayout(1, 1);
        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        window.setGravity(48);
        window.setType(2038);
        window.setFlags(32, 32);
        setOnKeyListener(new OnKeyListener() {

            public boolean onKey(DialogInterface dialog, int keyCode, KeyEvent event) {
                Log.i(SplitPresentation.TAG, "onKey: " + keyCode);
                if (SplitPresentation.this.mOnSplitKeyListener == null) {
                    return true;
                }
                SplitPresentation.this.mOnSplitKeyListener.onKey(keyCode, event);
                return true;
            }
        });
    }

    public void cancel() {
        Log.i(TAG, "cancel: ");
    }

    public void onDisplayRemoved() {
        Log.i(TAG, "onDisplayRemoved: ");
        dismiss();
    }

    public void setOnSplitKeyListener(OnSplitKeyListener onSplitKeyListener) {
        this.mOnSplitKeyListener = onSplitKeyListener;
    }

    public boolean onTouchEvent(MotionEvent event) {
        Log.i(TAG, "SplitPresentation: onTouchEvent()");
        return super.onTouchEvent(event);
    }
}
