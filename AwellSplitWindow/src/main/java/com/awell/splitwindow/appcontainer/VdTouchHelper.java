package com.awell.splitwindow.appcontainer;

import android.content.Context;
import android.hardware.display.VirtualDisplay;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.View.OnTouchListener;

import com.awell.splitwindow.splitwindow.SplitTextureView;

public class VdTouchHelper{
    private final VirtualDisplay mVirtualDisplay;

    // 小窗在Launcher中的位置（拖拽偏移）
    public float mWindowX = 0f;
    public float mWindowY = 0f;
    // Launcher Workspace横向滚动偏移
    public float mLauncherScrollX = 0f;

    private VirtualDisplayInputInjector mInjector;
    // 成员提前初始化一次，不要每次onTouch都get
    private int mVirtualDisplayId = -1;
    private SplitTextureView mSplitTextureView;

    public VdTouchHelper(VirtualDisplay virtualDisplay, int virtualDisplayWidth, int virtualDisplayHeight) {
        mVirtualDisplay = virtualDisplay;

        mVirtualDisplayId = mVirtualDisplay.getDisplay().getDisplayId();
        mInjector = new VirtualDisplayInputInjector(mVirtualDisplayId);

        // 初始化时设置分辨率
        mInjector.mVirtualDisplayW = virtualDisplayWidth; //创建的虚拟窗口全屏显示的宽度，比如1280
        mInjector.mVirtualDisplayH = virtualDisplayHeight; //创建的虚拟窗口全屏显示的高度，比如720

//        mTextureView.setOnTouchListener(VdTouchHelper.this);
    }

    public void setSplitTextureView(SplitTextureView splitTextureView) {
        mSplitTextureView = splitTextureView;
        mInjector.mTextureViewWidth = mSplitTextureView.getWidth(); //要显示的自由小窗口的宽度，比如600
        mInjector.mTextureViewHeight = mSplitTextureView.getHeight(); //要显示的自由小窗口的高度，比如480
    }

    private MotionEvent.PointerProperties createPointerProp(int id) {
        MotionEvent.PointerProperties prop = new MotionEvent.PointerProperties();
        prop.id = id;
        prop.toolType = MotionEvent.TOOL_TYPE_FINGER;
        return prop;
    }

    private MotionEvent.PointerCoords createPointerCoord(float x, float y) {
        MotionEvent.PointerCoords coords = new MotionEvent.PointerCoords();
        coords.x = x;
        coords.y = y;
        coords.pressure = 1.0f;
        coords.size = 1.0f;
        return coords;
    }

    // 外部更新：拖拽小窗的时候调用
    public void updateWindowPos(float x, float y) {
        mWindowX = x;
        mWindowY = y;
    }

    // 外部更新：Launcher Workspace滚动回调里调用
    public void updateLauncherScroll(float scrollX) {
        mLauncherScrollX = scrollX;
    }

    public boolean onTouch(View view, MotionEvent event) {
        // 更新：窗口拖拽的时候，你实时更新 mWindowOffsetX/mWindowOffsetY
        // Launcher翻页滚动回调里更新 mLauncherScrollX
        mInjector.mWindowOffsetX = view.getX();
        mInjector.mWindowOffsetY = view.getY();

        // 注入到VirtualDisplay内的第三方App
//        return mInjector.shellInputEvent(event);
        return mInjector.sendMotionEventToVd(event);
    }

    public boolean onKeyEvent(View view, KeyEvent keyEvent) {
        // 更新：窗口拖拽的时候，你实时更新 mWindowOffsetX/mWindowOffsetY
        // Launcher翻页滚动回调里更新 mLauncherScrollX
        mInjector.mWindowOffsetX = view.getX();
        mInjector.mWindowOffsetY = view.getY();

        // 注入到VirtualDisplay内的第三方App
//        return mInjector.injectKeyEvent(keyEvent , true);
        return mInjector.sendKeyEventToVd(keyEvent);
    }
}
