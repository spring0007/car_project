package com.awell.splitwindow.appcontainer;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.app.ActivityOptions;
//import android.app.IInputForwarder;
import android.content.Context;
import android.content.Intent;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.hardware.input.InputManager;
import android.os.RemoteException;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.Surface;
import com.android.systemui.shared.system.ActivityManagerWrapper;
import com.awell.splitwindow.AMapManager;
import com.awell.splitwindow.SplitManager;
import com.awell.splitwindow.appcontainer.SplitPresentation;
import com.awell.splitwindow.presentationapp.IPresentationApp;
import com.awell.splitwindow.splitwindow.SplitTextureView;
import com.awell.splitwindow.utils.SplitUtils;

public class BaseAppContainer implements IAppContainer {
    private static final String SPLIT_NAME = "launcher-split";
    private static final String TAG = "awellsplitwindow_BaseAppContainer";
    public static final String CURRENT_VIRTUAL_DISPLAY_ID = "current_virtual_display_id";
    Context mContext;
    private int mDensity;
    VirtualDisplay mDisplay;
    private int mDisplayId;
    private int mHeight;
//    private IInputForwarder mInputForwarder;
    private boolean mIsDisable = false;
    SplitPresentation.OnSplitKeyListener mOnSplitKeyListener;
    String mPackageName;
    private IPresentationApp mPresentationApp;
    private SplitPresentation mSplitPresentation;
    private Surface mSurface;
    private int mWidth;
    private VdTouchHelper mVdTouchHelper , mFullWindowVdTouchHelper;
    private SplitTextureView mSplitTextureView;
    private SplitTextureView mSplitFullWindow;

    public BaseAppContainer(Context context) {
        this.mContext = context;
        init();
    }

    private void init() {
        initDisplay(this.mContext);
    }

    @TargetApi(21)
    private void initDisplay(Context context) {
        if (this.mDisplay == null) {
            this.mDensity = context.getResources().getConfiguration().densityDpi;
            this.mDisplay = ((DisplayManager) context.getSystemService("display")).createVirtualDisplay(SPLIT_NAME, 1280, 720, this.mDensity, null, 2, null, null);
            this.mDisplayId = this.mDisplay.getDisplay().getDisplayId();

            mVdTouchHelper = new VdTouchHelper(mDisplay , 1280 , 720);
            mFullWindowVdTouchHelper = new VdTouchHelper(mDisplay , 1280 , 720);

            if (mDisplayId > 0) {
                Log.d(TAG , "BaseAppContainer-->initDisplay()-->mDisplayId = "+mDisplayId);
                Settings.System.putInt(context.getContentResolver() , CURRENT_VIRTUAL_DISPLAY_ID , mDisplayId);
                SplitManager.getInstance().setCurrentDisplayId(mDisplayId);
            }
        }
    }

    @Override
    public int getDisplayId() {
        return this.mDisplayId;
    }

    @Override
    public int getWidth() {
        return this.mWidth;
    }

    @Override
    public int getHeight() {
        return this.mHeight;
    }

    @Override
    public void refresh(boolean checkTop) {
        Log.i(TAG, "refresh: ");
        if (!TextUtils.isEmpty(this.mPackageName) && this.mPackageName.contains(".") && this.mSurface != null && !this.mIsDisable) {
            if (checkIsPresentationApp()) {
                Log.i(TAG, "refresh: mPresentationApp show");
                this.mPresentationApp.checkStatusAndShow();
                return;
            }
            startSplit(this.mContext, checkTop);
        }
    }

    @Override
    @SuppressLint({"NewApi"})
    public void setPackage(String pkg) {
        Log.i(TAG, "setPackage: " + pkg);
        if (!TextUtils.isEmpty(this.mPackageName) && !pkg.equals(this.mPackageName)) {
            if (checkIsPresentationApp()) {
                Log.i(TAG, "setPackage: dimiss");
                this.mPresentationApp.dismissAndReset();
            } else {
                int taskId = SplitUtils.getRecentTaskIdByPkg(this.mContext, this.mPackageName);
                Log.i(TAG, "setPackage: taskId =" + taskId);
                if (taskId > 0) {
                    Log.i(TAG, "setPackage: removeTask");
                    ActivityManagerWrapper.getInstance().removeTask(taskId);
                }
            }
        }
        this.mPackageName = pkg;
    }

    @Override
    public String getPackage() {
        return this.mPackageName;
    }

    @Override
    @SuppressLint({"NewApi"})
    public void setSurface(Surface surface, int width, int height, boolean isFullWindow) {
        if (this.mDisplay != null) {
            if (checkIsPresentationApp() && this.mPresentationApp.isShowing()) {
                Log.i(TAG, "setSurface: mPresentationApp.dismissAndReset()");
                this.mPresentationApp.dismissAndReset();
            }
            this.mSurface = surface;
            Log.i(TAG, "setSurface: " + surface+"  width = "+width+"  height = "+height+"  isFullWindow = "+isFullWindow);
            this.mDisplay.resize(width, height, this.mDensity);
            this.mDisplay.setSurface(null);
            this.mDisplay.setSurface(surface);
            this.mWidth = width;
            this.mHeight = height;
            if (checkIsPresentationApp()) {
                Log.i(TAG, "setSurface: mPresentationApp.checkStatusAndShow()");
                this.mPresentationApp.checkStatusAndShow();
            } else {
                startSplit(this.mContext, false);
            }
            checkPresenter(this.mContext, isFullWindow);
        }
    }

    @Override
    public void setTextureViewWindow(SplitTextureView splitTextureView) {
        mSplitTextureView = splitTextureView;
        if (mVdTouchHelper != null) {
            mVdTouchHelper.setSplitTextureView(mSplitTextureView);
        }
    }

    @Override
    public void setTextureViewFullWindow(SplitTextureView splitTextureView) {
        mSplitFullWindow = splitTextureView;
        if (mFullWindowVdTouchHelper != null) {
            mFullWindowVdTouchHelper.setSplitTextureView(mSplitFullWindow);
        }
    }

    @Override
    @SuppressLint({"NewApi"})
    public void resetSurface(boolean needMoveBack) {
        if (this.mDisplay != null) {
            Log.i(TAG, "resetSurface: " + getPackage());
            this.mSurface = null;
            this.mDisplay.setSurface(null);
            if (checkIsPresentationApp()) {
                if (this.mPresentationApp.isShowing()) {
                    Log.i(TAG, "resetSurface: mPresentationApp.checkStatusAndShow()");
                    this.mPresentationApp.dismissAndReset();
                }
            } else if (needMoveBack) {
                Log.i(TAG, "resetSurface: backmoveTaskToStack");
                SplitUtils.backmoveTaskToStack(this.mContext, getPackage());
            }
        }
    }

    private void checkPresenter(Context context, boolean isFull) {
        if ("com.zjinnova.zlink".equals(getPackage())) {
            starPresentation(context);
        } else {
            hidePresentation();
        }
    }

    @Override
    public void setOnSplitKeyListener(SplitPresentation.OnSplitKeyListener onSplitKeyListener) {
        this.mOnSplitKeyListener = onSplitKeyListener;
    }

    @Override
    public void onTouchevent(MotionEvent event , boolean isCurrentAppFull) {
        Log.d(TAG, "BaseAppContainer-->onTouchevent-->action=" + MotionEvent.actionToString(event.getActionMasked())
                        + " pointerCount=" + event.getPointerCount()
                        + " getX=" + event.getX() + " rawX=" + event.getRawX()
                        + " getY=" + event.getY() + " rawY=" + event.getRawY()
                        +"  isCurrentAppFull = "+isCurrentAppFull);
        if (!checkIsPresentationApp()) {
            try {
                if (isCurrentAppFull && mSplitFullWindow != null && mFullWindowVdTouchHelper != null) {
                    Log.d(TAG , "BaseAppContainer-->onTouchevent-->mFullWindowVdTouchHelper.onTouch");
                    mFullWindowVdTouchHelper.onTouch(mSplitFullWindow , event);
                } else if (!isCurrentAppFull && mSplitTextureView != null && mVdTouchHelper != null) {
                    Log.d(TAG , "BaseAppContainer-->onTouchevent-->mVdTouchHelper.onTouch");
                    mVdTouchHelper.onTouch(mSplitTextureView , event);
                }
            } catch (Exception exception) {
                exception.printStackTrace();
            }
        }
    }

    @Override
    public void onKeyEvent(KeyEvent keyEvent , boolean isCurrentAppFull) {
        Log.d(TAG , "BaseAppContainer-->onKeyEvent-->isCurrentAppFull = "+isCurrentAppFull);
        if (!checkIsPresentationApp()) {
            try {
                if (isCurrentAppFull && mSplitFullWindow != null && mFullWindowVdTouchHelper != null) {
                    Log.d(TAG , "BaseAppContainer-->onKeyEvent-->mFullWindowVdTouchHelper.onKeyEvent");
                    mFullWindowVdTouchHelper.onKeyEvent(mSplitFullWindow , keyEvent);
                } else if (!isCurrentAppFull && mSplitTextureView != null && mVdTouchHelper != null) {
                    Log.d(TAG , "BaseAppContainer-->onKeyEvent-->mVdTouchHelper.onKeyEvent");
                    mVdTouchHelper.onKeyEvent(mSplitTextureView , keyEvent);
                }
            } catch (Exception exception) {
                exception.printStackTrace();
            }
        }
    }

    /* access modifiers changed from: protected */
    public boolean checkIsPresentationApp() {
        if (this.mPresentationApp != null) {
            return this.mPresentationApp.isThis(getPackage());
        }
        return false;
    }

    @Override
    public void setAppPresnetationApp(IPresentationApp presentationApp) {
        this.mPresentationApp = presentationApp;
    }

    @Override
    public void disable() {
        this.mIsDisable = true;
        if (checkIsPresentationApp() && this.mPresentationApp.isShowing()) {
            Log.i(TAG, "disable: mPresentationApp.dismissAndReset()");
            this.mPresentationApp.dismissAndReset();
        }
    }

    @Override
    public void enable() {
        this.mIsDisable = false;
    }

    private void starPresentation(Context context) {
        Log.i(TAG, "starPresentation: ");
        if (this.mSplitPresentation != null && !this.mSplitPresentation.isShowing()) {
            this.mSplitPresentation.dismiss();
        }
        Log.i(TAG, "starPresentation: " + this.mDisplay.getDisplay().getDisplayId());
        this.mSplitPresentation = new SplitPresentation(context, this.mDisplay.getDisplay());
        this.mSplitPresentation.setOnSplitKeyListener(this.mOnSplitKeyListener);
        this.mSplitPresentation.show();
    }

    private void hidePresentation() {
        Log.i(TAG, "hidePresentation: ");
        if (this.mSplitPresentation != null && this.mSplitPresentation.isShowing()) {
            this.mSplitPresentation.dismiss();
        }
    }

    @TargetApi(26)
    public void startSplit(Context context, boolean checkTop) {
        boolean bhastaskid;
        Log.i(TAG, "startSplit: " + this.mPackageName);
        AMapManager.getInstance().start(this.mPackageName);
        AMapManager.getInstance().setContext(mContext);
        if (!checkTop || !SplitUtils.isTopActivity(context, this.mPackageName)) {
            int taskId = SplitUtils.getRecentTaskIdByPkg(this.mContext, this.mPackageName);
            if (taskId > 0) {
                bhastaskid = true;
            } else {
                bhastaskid = false;
            }
            ActivityOptions options = null;
            if (this.mDisplay != null) {
                options = ActivityOptions.makeBasic();
                options.setLaunchDisplayId(this.mDisplay.getDisplay().getDisplayId());
            }
            if (options == null) {
                return;
            }
            if (!bhastaskid) {
                Log.i(TAG, "startSplit:  startActivity ");
                Intent intent = context.getPackageManager().getLaunchIntentForPackage(this.mPackageName);
                if (intent != null) {
                    intent.addFlags(402722816);
                    context.startActivity(intent, options.toBundle());
                    return;
                }
                return;
            }
            Log.i(TAG, "startSplit:  startActivityFromRecents :" + taskId);
            ActivityManagerWrapper.getInstance().startActivityFromRecents(taskId, options);
            return;
        }
        Log.i(TAG, "startSplit: isTop return");
    }
}
