package com.awell.splitwindow.provider;

import android.content.Context;
import android.provider.Settings;
import android.util.Log;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.View;
import com.awell.splitwindow.appcontainer.BaseAppContainer;
import com.awell.splitwindow.appcontainer.IAppContainer;
import com.awell.splitwindow.appcontainer.SplitPresentation;
import com.awell.splitwindow.presentationapp.BaonyManager;
import com.awell.splitwindow.presentationapp.IPresentationApp;
import com.awell.splitwindow.splitwindow.ISplitCallBack;
import com.awell.splitwindow.splitwindow.ISplitWindow;
import com.awell.splitwindow.splitwindow.SplitTextureView;
import com.awell.splitwindow.utils.SplitUtils;
import java.util.ArrayList;
import java.util.List;

public class SingleAppContainerProvider implements IAppContainerProvider {
    private static final String TAG = "awellsplitwindow_SingleAppContainerProvi";
    private List<IAppContainer> mContainersList = new ArrayList();
    private Context mContext;
    private int mCurIndex;
    private IPresentationApp mPresentationApp;
    private ISplitWindow mSplitFullWindow;
    private ISplitWindow mSplitWindow;
    private boolean mIsCurrentFullMode = false;
    private SplitTextureView mSplitSmallTexture;
    private SplitTextureView mSplitFullWindowTexture;

    public SingleAppContainerProvider(Context context) {
        this.mContext = context;
        this.mPresentationApp = new BaonyManager(context);
    }

    @Override
    public void init(int size) {
        loadFromCache(size);
    }

    @Override
    public void setDefaultPackge(List<String> list) {
    }

    @Override
    public void setSplitWindow(ISplitWindow splitWindow, String pkgName, boolean isFull) {
        mIsCurrentFullMode = isFull;
        updateSplitWindow(splitWindow, isFull);
    }

    @Override
    public void setSplitWindows(SplitTextureView splitTextureView , ISplitWindow... splitWindowArray) {
        ISplitWindow splitWindow = null;
        if (splitWindowArray != null && splitWindowArray.length > 0) {
            splitWindow = splitWindowArray[0];
        }
        if (splitWindow.isFullWindow()) { //如果是全屏大窗口，那么就不要一开始就默认显示出来，只是赋值初始化窗口即可
            mSplitFullWindowTexture = splitTextureView;
        } else {
            mSplitSmallTexture = splitTextureView;
            updateSplitWindow(splitWindow, false);
        }
    }

    private void updateSplitWindow(ISplitWindow splitWindow, boolean isFull) {
        if (splitWindow != null) {
            if (this.mSplitWindow != null) {
                this.mSplitWindow.setSplitCallback(null);
            }
            if (this.mSplitFullWindow != null) {
                this.mSplitFullWindow.setSplitCallback(null);
            }
            if (!isFull) {
                this.mSplitWindow = splitWindow;
            } else {
                this.mSplitFullWindow = splitWindow;
            }
            splitWindow.setSplitCallback(new ISplitCallBack() {
                @Override
                public void surfaceCreate(Surface surface, int width, int height) {
                    Log.i(SingleAppContainerProvider.TAG, "surfaceCreate: width = "+width+"  height = "+height+"  isFullWindow = "+isFull);
                    SingleAppContainerProvider.this.getCurAppContainer().setSurface(surface, width, height, isFull);
                    if (mSplitSmallTexture != null && !isFull) {
                        SingleAppContainerProvider.this.getCurAppContainer().setTextureViewWindow(mSplitSmallTexture);
                    } else if (mSplitFullWindowTexture != null && isFull) {
                        SingleAppContainerProvider.this.getCurAppContainer().setTextureViewFullWindow(mSplitFullWindowTexture);
                    }
                }

                @Override
                public void inputReceive(MotionEvent event) {
                    SingleAppContainerProvider.this.getCurAppContainer().onTouchevent(event , isFull);
                }
            });
            splitWindow.checkUpdateSurface();
        }
    }

    private void loadFromCache(int size) {
        this.mCurIndex = 0;
        String pkgName = SplitUtils.getDefaultPkgFromCache(this.mContext);
        IAppContainer appContainer = new BaseAppContainer(this.mContext);
        appContainer.setPackage(pkgName);
        appContainer.setAppPresnetationApp(this.mPresentationApp);
        this.mPresentationApp.setAppContainer(appContainer);
        SplitUtils.setSplitId(mContext , appContainer.getDisplayId() + "");
        appContainer.refresh(false);
        this.mContainersList.add(appContainer);
    }

    @Override
    public IAppContainer getAppContainer(int index) {
        if (index < 0 || this.mContainersList.size() <= index) {
            return null;
        }
        return this.mContainersList.get(index);
    }

    @Override
    public IAppContainer getCurAppContainer() {
        return this.mContainersList.get(this.mCurIndex);
    }

    @Override
    public IAppContainer getFullModeAppContainer() {
        return getCurAppContainer();
    }

    @Override
    public void onKeyDown(KeyEvent keyEvent) {
        getCurAppContainer().onKeyEvent(keyEvent , mIsCurrentFullMode);
    }

    @Override
    public void turnToNext() {
    }

    @Override
    public void turnToIndex(int index) {
    }

    @Override
    public void changePackge(String packageName) {
        SplitUtils.setSplitPkg(mContext , packageName);
        getCurAppContainer().setPackage(packageName);
        getCurAppContainer().refresh(false);
        Settings.System.putString(mContext.getContentResolver() , "curentSmallWindowPackageName" , packageName);
    }

    @Override
    public List<String> getPackageList() {
        List<String> resultList = new ArrayList<>();
        for (IAppContainer appContainer : this.mContainersList) {
            resultList.add(appContainer.getPackage());
        }
        return resultList;
    }

    @Override
    public void setOnSplitKeyListener(SplitPresentation.OnSplitKeyListener onSplitKeyListener) {
        for (IAppContainer appContainer : this.mContainersList) {
            appContainer.setOnSplitKeyListener(onSplitKeyListener);
        }
    }

    @Override
    public void refresh() {
        if (SplitUtils.isNullPackage(SplitUtils.getDefaultPkgFromCache(this.mContext))) {
            Log.i(TAG, "refresh: hide");
            if (this.mSplitWindow != null) {
                this.mSplitWindow.hide();
                return;
            }
            return;
        }
        if (this.mSplitWindow != null) {
            this.mSplitWindow.show();
        }
        getCurAppContainer().refresh(true);
    }

    @Override
    public void refreshPackage() {
        getCurAppContainer().setPackage(SplitUtils.getDefaultPkgFromCache(this.mContext));
    }

    @Override
    public boolean isInBounds(int x, int y) {
        if (this.mSplitWindow == null || !this.mSplitWindow.isShowing() || this.mSplitWindow.getBounds() == null) {
            return false;
        }
        return this.mSplitWindow.getBounds().contains(x, y);
    }

    @Override
    public int getCurIndex() {
        return 0;
    }

    @Override
    public IPresentationApp getCurPresentationApp() {
        return this.mPresentationApp;
    }

    @Override
    public ISplitWindow getSplitWindow(String pkgName) {
        if (getCurAppContainer().getPackage().equals(pkgName)) {
            return this.mSplitWindow;
        }
        return null;
    }

    @Override
    public void refreshWindow() {
        if (this.mSplitWindow != null) {
            Log.i(TAG, "refreshWindow: " + ((View) this.mSplitWindow).getVisibility());
            ((View) this.mSplitWindow).postInvalidate();
        }
    }
}
