package com.awell.splitwindow.splitwindow;

import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.util.Log;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.ViewParent;

public class SplitSurfaceView extends SurfaceView implements SurfaceHolder.Callback, ISplitWindow {
    private static final String TAG = "awellsplitwindow_SplitSurfaceView";
    private Rect mBounds;
    private Context mContext;
    private ISplitCallBack mSplitCallBack;
    private SurfaceHolder mSurfaceHolder;

    public SplitSurfaceView(Context context) {
        super(context);
        this.mContext = context;
        init();
    }

    public SplitSurfaceView(Context context, AttributeSet attrs) {
        super(context, attrs);
        this.mContext = context;
        init();
    }

    public SplitSurfaceView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        this.mContext = context;
        init();
    }

    public boolean onTouchEvent(MotionEvent event) {
        Log.i(TAG, "onTouchEvent: ");
        if (this.mSplitCallBack == null) {
            return true;
        }
        this.mSplitCallBack.inputReceive(event);
        return true;
    }

    @TargetApi(21)
    private void init() {
        this.mSurfaceHolder = getHolder();
        this.mSurfaceHolder.addCallback(this);
        this.mBounds = new Rect();
    }

    public void surfaceCreated(SurfaceHolder holder) {
        this.mSurfaceHolder = holder;
        Log.i(TAG, "surfaceCreated: " + holder);
        if (this.mSplitCallBack != null) {
            this.mSplitCallBack.surfaceCreate(holder.getSurface(), getWidth(), getHeight());
        }
    }

    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        Log.i(TAG, "surfaceChanged: ");
    }

    public void surfaceDestroyed(SurfaceHolder holder) {
        Log.i(TAG, "surfaceDestroyed: ");
    }

    @Override
    public Context getSplitContext() {
        return getContext();
    }

    @Override
    public void setSplitCallback(ISplitCallBack splitCallback) {
        this.mSplitCallBack = splitCallback;
    }

    @Override
    public Rect getBounds() {
        getGlobalVisibleRect(this.mBounds);
        return this.mBounds;
    }

    @Override
    public void setFullWindow(boolean isFullWindow) {
    }

    @Override
    public boolean isFullWindow() {
        return false;
    }

    @Override
    public boolean isShowing() {
        return getVisibility() == 0;
    }

    @Override
    public void checkUpdateSurface() {
    }

    @Override
    public void setDisAllowDispatchParent(ViewParent parent) {
    }

    @Override
    public void hide() {
        setVisibility(8);
    }

    @Override
    public void show() {
        setVisibility(0);
    }
}
