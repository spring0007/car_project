package com.awell.splitwindow;

import android.content.Context;
import android.util.Log;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

import com.awell.splitwindow.appcontainer.SplitPresentation;
import com.awell.splitwindow.presentationapp.BaonyManager;
import com.awell.splitwindow.presentationapp.IPresentationApp;
import com.awell.splitwindow.provider.AppContainerProviderFactory;
import com.awell.splitwindow.provider.IAppContainerProvider;
import com.awell.splitwindow.provider.ProviderType;
import com.awell.splitwindow.receiver.SystemBrocastReceiver;
import com.awell.splitwindow.splitswitcher.ISwitcherListener;
import com.awell.splitwindow.splitswitcher.SplitSwitcher;
import com.awell.splitwindow.splitwindow.ISplitWindow;
import com.awell.splitwindow.splitwindow.SplitTextureView;
import com.awell.splitwindow.utils.SplitUtils;
import java.util.List;

public class SplitManager {
    private static final String TAG = "awellsplitwindow_SplitManager";
    private IAppContainerProvider mAppContainerProvider;
    private AppContainerProviderFactory mAppContainerProviderFactory = new AppContainerProviderFactory();
    private SplitPresentation.OnSplitKeyListener mOnSplitKeyListener;
    private SplitPresentation.OnSplitKeyListener mOnSplitKeyListenerWrapper = new SplitPresentation.OnSplitKeyListener() {
        @Override
        public void onKey(int keycode, KeyEvent event) {
            if (keycode == 4 && event.getAction() == 0 && SplitManager.this.mSplitSwitcher.isFullMode()) {
                SplitManager.this.mSplitSwitcher.quitFullMode();
            } else if (SplitManager.this.mOnSplitKeyListener != null) {
                SplitManager.this.mOnSplitKeyListener.onKey(keycode, event);
            }
        }
    };
    public SplitSwitcher mSplitSwitcher;
    private SystemBrocastReceiver mSystemBrocastReceiver;
    private Context mContext;
    private int mCurrentDisplayId = -1;
    public boolean mIsSpltWindowShowing = true; //当前小窗口是否在显示，默认

    /* access modifiers changed from: private */
    public static class HolderClass {
        private static final SplitManager instance = new SplitManager();

        private HolderClass() {
        }
    }

    public static SplitManager getInstance() {
        return HolderClass.instance;
    }

    public void init(Context context, int splitWindowSize, boolean useOldConfig) {
        ProviderType providerType;
        mContext = context;
        if (useOldConfig) {
            providerType = ProviderType.Single;
        } else {
            providerType = ProviderType.MulitAppContainer;
        }
        init(context, providerType, splitWindowSize);
    }

    public void init(Context context, ProviderType providerType, int splitWindowSize) {
        mContext = context;
        if (this.mAppContainerProvider == null) {
            this.mAppContainerProvider = this.mAppContainerProviderFactory.getAppContainerProvider(providerType, context);
            this.mAppContainerProvider.init(splitWindowSize);
            this.mAppContainerProvider.setOnSplitKeyListener(this.mOnSplitKeyListenerWrapper);
            this.mSplitSwitcher = new SplitSwitcher(this.mAppContainerProvider);
        }
        registerSystemBrocastReceiver(context);
    }

    public void init(Context context, ProviderType providerType, int splitWindowSize, List<String> packageList) {
        mContext = context;
        if (this.mAppContainerProvider == null) {
            this.mAppContainerProvider = this.mAppContainerProviderFactory.getAppContainerProvider(providerType, context);
            this.mAppContainerProvider.setDefaultPackge(packageList);
            this.mAppContainerProvider.init(splitWindowSize);
            this.mAppContainerProvider.setOnSplitKeyListener(this.mOnSplitKeyListenerWrapper);
            this.mSplitSwitcher = new SplitSwitcher(this.mAppContainerProvider);
        }
        registerSystemBrocastReceiver(context);
    }

    public void setCurrentDisplayId(int currentDisplayId) {
        mCurrentDisplayId = currentDisplayId;
    }

    public int getCurrentDisplayId() {
        return mCurrentDisplayId;
    }

    public void setSplitWindow(SplitTextureView splitTextureView , ISplitWindow splitWindow) {
        //this.mAppContainerProvider.setSplitWindows(splitTextureView , splitWindow); 因为这个设置不生效，因为最终实际起作用的接口是mSplitSwitcher里面的setSplitWindows
        this.mSplitSwitcher.enterAndShowSmallWindow(splitTextureView , splitWindow);
    }

    public void setSplitFullWindow(SplitTextureView splitFullWindow , ISplitWindow splitWindow) {
        this.mSplitSwitcher.setFullWindow(splitFullWindow , splitWindow);
    }

    public void setSplitPkgName(String pkgName) {
        this.mAppContainerProvider.changePackge(pkgName);
        SplitUtils.savePackageAndClassOfWindowRootApp(mContext , pkgName);
    }

    public void setSplitSwitcherListener(ISwitcherListener switcherListener) {
        this.mSplitSwitcher.setListener(switcherListener);
    }

    public void quitFullMode() {
        this.mSplitSwitcher.quitFullMode();
    }

    public boolean isFullMode() {
        return this.mSplitSwitcher.isFullMode();
    }

    public String getCurSplitPkg() {
        return this.mAppContainerProvider.getCurAppContainer().getPackage();
    }

    public void setOnSplitKeyListener(SplitPresentation.OnSplitKeyListener onSplitKeyListener) {
        this.mOnSplitKeyListener = onSplitKeyListener;
    }

    public void onTouchEvent(MotionEvent event) {
        this.mAppContainerProvider.getCurAppContainer().onTouchevent(event , isFullMode());
    }

    public void onKeyDown(KeyEvent keyEvent) {
        this.mAppContainerProvider.onKeyDown(keyEvent);
    }

    public void refresh() {
        this.mAppContainerProvider.refresh();
    }

    public void refreshPackage() {
        this.mAppContainerProvider.refreshPackage();
    }

    private void registerSystemBrocastReceiver(Context context) {
        if (this.mSystemBrocastReceiver == null) {
            this.mSystemBrocastReceiver = new SystemBrocastReceiver();
            this.mSystemBrocastReceiver.setOnKeyCallBack(new SystemBrocastReceiver.OnKeyCallBack() {
                @Override
                public void onKeyEvent(boolean isSplit, KeyEvent keyEvent) {
                    SplitManager.this.mOnSplitKeyListenerWrapper.onKey(keyEvent.getKeyCode(), keyEvent);
                }

                @Override
                public void onBackcar(boolean isIn) {
                    if (SplitManager.this.getPresentationApp() != null && (SplitManager.this.getPresentationApp() instanceof BaonyManager) && isIn) {
                        SplitManager.this.getPresentationApp().dismissAndReset();
                    }
                }
            });
            context.registerReceiver(this.mSystemBrocastReceiver, SystemBrocastReceiver.generaIntentFilter());
        }
    }

    private void unRegisterBrocastReceiver(Context context) {
        if (this.mSystemBrocastReceiver != null) {
            context.unregisterReceiver(this.mSystemBrocastReceiver);
            this.mSystemBrocastReceiver = null;
        }
    }

    public void onResume(boolean refresh) {
        refreshPackage();
        if (isFullMode()) {
            quitFullMode();
        } else if (refresh) {
            getInstance().refresh();
        }
    }

    public void onDestroy(Context context) {
        unRegisterBrocastReceiver(context);
    }

    public boolean checkSplitAndStart(String packageName, boolean anim) {
        IPresentationApp presentationApp = this.mAppContainerProvider.getCurPresentationApp();
        Log.i(TAG, "checkSplitAndStart: " + packageName);
        if (presentationApp == null || !presentationApp.isThis(packageName)) {
            List<String> pkgList = this.mAppContainerProvider.getPackageList();
            String realPkg = SplitUtils.getRealPkgName(pkgList, packageName);
            if (!pkgList.contains(realPkg)) {
                return false;
            }
            Log.i(TAG, "setSmallWindow: " + realPkg);
            this.mSplitSwitcher.setSmallWindow(this.mAppContainerProvider.getSplitWindow(realPkg), realPkg);
            this.mSplitSwitcher.enterFullMode(anim);
            return true;
        } else if (!presentationApp.isShowing()) {
            return false;
        } else {
            presentationApp.dismissForFullShow();
            return false;
        }
    }

    public ISplitWindow getSplitWindowByPackage(String packageName) {
        return this.mAppContainerProvider.getSplitWindow(packageName);
    }

    public void enterFullMode(Context context, boolean anim) {
        if (!this.mSplitSwitcher.isFullMode() && !checkSplitAndStart(getCurSplitPkg(), anim)) {
            SplitUtils.startActivity(context, getCurSplitPkg());
        }
    }

    public IPresentationApp getPresentationApp() {
        return this.mAppContainerProvider.getCurPresentationApp();
    }

    public void disable() {
        this.mAppContainerProvider.getCurAppContainer().disable();
    }

    public void enable() {
        this.mAppContainerProvider.getCurAppContainer().enable();
    }

    public void refreshWindow() {
        this.mAppContainerProvider.refreshWindow();
    }

    public boolean isInBounds(int x, int y) {
        return this.mAppContainerProvider.isInBounds(x, y);
    }

    public void turnToNext() {
        this.mAppContainerProvider.turnToNext();
    }

    public void turnToIndex(int index) {
        this.mAppContainerProvider.turnToIndex(index);
    }

    public int getCurSplitIndex() {
        return this.mAppContainerProvider.getCurIndex();
    }

    public List<String> getAllSplitPkg() {
        return this.mAppContainerProvider.getPackageList();
    }

    public boolean onBackPressed() {
        this.mOnSplitKeyListenerWrapper.onKey(4, new KeyEvent(0, 4));
        return true;
    }

    public void hideTargetSplitWindow(ISplitWindow targetSplitWindow) {
        ((View) targetSplitWindow).setVisibility(View.GONE);
        ((View) targetSplitWindow).setAlpha(0.0f);
        mIsSpltWindowShowing = false;
    }

    public void showTargetSplitWindow(ISplitWindow targetSplitWindow) {
        ((View) targetSplitWindow).setVisibility(View.VISIBLE);
        ((View) targetSplitWindow).setAlpha(1.0f);
        mIsSpltWindowShowing = true;
    }
}
