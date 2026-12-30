package com.awell.splitwindow.appcontainer;

import android.os.IBinder;
import android.os.RemoteException;
import android.util.Log;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import com.android.internal.os.IAppInputInjector;

public class VirtualDisplayInputInjector {
    private static final String TAG = "awellsplitwindow_VirtualDisplayInputInjector";
    private Object mInputManagerObj;
    private Method mInjectMethod;
    private int mModeWaitFinish = 2; // INJECT_INPUT_EVENT_MODE_WAIT_FOR_FINISH 固定值
    private int mModeAsync = 0;
    private int mModeWaitResult = 1;

    // ========== 业务参数：你维护的状态 ==========
    public float mWindowOffsetX = 0;    // 小窗口在Launcher里的左上角X
    public float mWindowOffsetY = 0;    // 小窗口在Launcher里的左上角Y
    public float mLauncherScrollX = 0; // Launcher横向滑动偏移（左右翻页）
    public int mVirtualDisplayW , mVirtualDisplayH;
    public int mTextureViewWidth , mTextureViewHeight;
    private int mTargetDisplayId;

    // 标记是否已经按下（用来区分 down / move / up）
    private boolean mIsDown = false;
    // down 点在 VD 坐标系
    private int mDownVdX;
    private int mDownVdY;

    private IAppInputInjector mAppInjector;

    public VirtualDisplayInputInjector(int targetDisplayId) {
        Log.d(TAG , "VirtualDisplayInputInjector");
        try {
            Class<?> imCls = Class.forName("android.hardware.input.InputManager");
            Method getInstance = imCls.getDeclaredMethod("getInstance");
            getInstance.setAccessible(true);
            mInputManagerObj = getInstance.invoke(null);

            // 拿到 injectInputEvent(InputEvent, int) 隐藏方法
            mInjectMethod = imCls.getDeclaredMethod("injectInputEvent", android.view.InputEvent.class, int.class);
            mInjectMethod.setAccessible(true);
            mTargetDisplayId = targetDisplayId;
            Log.d(TAG , "VirtualDisplayInputInjector-->mInputManagerObj = "+mInputManagerObj+"  mInjectMethod = "+mInjectMethod
                +"  mTargetDisplayId = "+mTargetDisplayId);

            bindInjectService();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public boolean shellInputEvent(MotionEvent event) {
        // 1. 拿到相对于 TextureView 内部的触摸点
        float rawTx = event.getX();
        float rawTy = event.getY();

        int action = event.getActionMasked();
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                Log.d(TAG, "DOWN rawTx=" + rawTx + " rawTy=" + rawTy);
                mIsDown = true;
                mDownVdX = (int)rawTx;
                mDownVdY = (int)rawTx;
                // down 先用 tap 模拟按下起点
                runShellTap(mTargetDisplayId, (int)rawTx, (int)rawTy);
                break;

            case MotionEvent.ACTION_MOVE:
                if (!mIsDown) return true;
                Log.d(TAG, "MOVE rawTx=" + rawTx + " rawTy=" + rawTy);
                // swipe：从上一个点滑到当前点，短时长模拟拖动
                runShellSwipe(mTargetDisplayId, mDownVdX, mDownVdY, (int)rawTx, (int)rawTy, 30);
                // 更新起点为当前点，下一次 move 接着滑
                mDownVdX = (int)rawTx;
                mDownVdY = (int)rawTy;
                break;

            case MotionEvent.ACTION_UP:
                Log.d(TAG, "ACTION_UP rawTx=" + rawTx + " rawTy=" + rawTy);
                if (mIsDown) {
                    mIsDown = false;
                    // up 这里：最后一次滑到终点
                    runShellSwipe(mTargetDisplayId, mDownVdX, mDownVdY, (int)rawTx, (int)rawTx, 20);
                }
                break;
            case MotionEvent.ACTION_CANCEL:
                if (mIsDown) {
                    mIsDown = false;
                }
                break;
        }
        return true;
    }

    private void runShellTap(int displayId, int x, int y) {
        try {
            String cmd = "input -d " + displayId + " tap " + x + " " + y;
            Runtime.getRuntime().exec(cmd).waitFor();
        } catch (Exception e) {
            Log.e(TAG, "tap shell error", e);
        }
    }

    private void runShellSwipe(int displayId, int x1, int y1, int x2, int y2, int duration) {
        try {
            String cmd = "input -d " + displayId + " swipe "
                    + x1 + " " + y1 + " "
                    + x2 + " " + y2 + " " + duration;
            Runtime.getRuntime().exec(cmd).waitFor();
        } catch (Exception e) {
            Log.e(TAG, "swipe shell error", e);
        }
    }

    private void bindInjectService() {
        Log.d(TAG , "VirtualDisplayInputInjector-->bindInjectService()");
        try {
            Class<?> smCls = Class.forName("android.os.ServiceManager");
            Method getService = smCls.getDeclaredMethod("getService", String.class);
            IBinder binder = (IBinder) getService.invoke(null, "app_input_injector");
            if (binder != null) {
                Log.d(TAG , "VirtualDisplayInputInjector-->bindInjectService()-->IAppInputInjector.Stub.asInterface(binder)");
                mAppInjector = IAppInputInjector.Stub.asInterface(binder);
            }
        } catch (Exception e) {
            Log.d(TAG , "VirtualDisplayInputInjector-->bindInjectService()-->Exception = "+e.getMessage());
            e.printStackTrace();
        }
    }

    // 坐标已经映射到 VD 分辨率、事件已经构造好
    public boolean sendMotionEventToVd(MotionEvent ev) {
        Log.d(TAG , "VirtualDisplayInputInjector-->sendMotionEventToVd()");
        if (mAppInjector == null) return false;
        try {
            // 模式：InputManager.INPUT_EVENT_INJECTION_SYNC / ASYNC
            int mode = 0;
            Log.d(TAG , "VirtualDisplayInputInjector-->sendMotionEventToVd()-->mAppInjector.injectMotionEventToDisplay");
            mAppInjector.injectMotionEventToDisplay(ev, mTargetDisplayId, mode);
            return true;
        } catch (RemoteException | SecurityException e) {
            Log.d(TAG , "VirtualDisplayInputInjector-->sendMotionEventToVd()-->Exception = "+e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    public boolean sendKeyEventToVd(KeyEvent ev) {
        Log.d(TAG , "VirtualDisplayInputInjector-->sendKeyEventToVd()");
        if (mAppInjector == null) return false;
        try {
            // 模式：InputManager.INPUT_EVENT_INJECTION_SYNC / ASYNC
            int mode = 0;
            Log.d(TAG , "VirtualDisplayInputInjector-->sendKeyEventToVd()-->mAppInjector.injectKeyEventToDisplay");
            mAppInjector.injectKeyEventToDisplay(ev, mTargetDisplayId, mode);
            return true;
        } catch (RemoteException | SecurityException e) {
            Log.d(TAG , "VirtualDisplayInputInjector-->sendKeyEventToVd()-->Exception = "+e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
}