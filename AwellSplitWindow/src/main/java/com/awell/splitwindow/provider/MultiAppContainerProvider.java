package com.awell.splitwindow.provider;

import android.content.Context;
import android.util.Log;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.Surface;
import com.awell.splitwindow.appcontainer.BaseAppContainer;
import com.awell.splitwindow.appcontainer.IAppContainer;
import com.awell.splitwindow.appcontainer.SplitPresentation;
import com.awell.splitwindow.presentationapp.IPresentationApp;
import com.awell.splitwindow.splitwindow.ISplitCallBack;
import com.awell.splitwindow.splitwindow.ISplitWindow;
import com.awell.splitwindow.splitwindow.SplitTextureView;
import com.awell.splitwindow.utils.SplitUtils;
import java.util.ArrayList;
import java.util.List;

public class MultiAppContainerProvider implements IAppContainerProvider {
    private static final String TAG = "awellsplitwindow_AppContainerProvider";
    AppContainerCache mAppContainerCache;
    private List<IAppContainer> mContainersList = new ArrayList();
    private Context mContext;
    private int mCurIndex;
    private IAppContainer mFullModeAppContainer;
    private ISplitWindow mSplitWindow;

    public MultiAppContainerProvider(Context context) {
        this.mContext = context;
        this.mAppContainerCache = new AppContainerCache(context);
    }

    @Override
    public void init(int size) {
        loadFromCache(size);
    }

    @Override
    public void setDefaultPackge(List<String> packgeList) {
        this.mAppContainerCache.setDefaultPackageList(packgeList);
    }

    @Override
    public void setSplitWindow(final ISplitWindow splitWindow, String pkgName, boolean isFull) {
        final IAppContainer appContainer = getAppContainer(pkgName);
        if (appContainer != null) {
            if (splitWindow != null || !isFull) {
                if (isFull) {
                    this.mFullModeAppContainer = appContainer;
                }
                if (splitWindow != null) {
                    splitWindow.setSplitCallback(null);
                }
                splitWindow.setSplitCallback(new ISplitCallBack() {
                    @Override
                    public void surfaceCreate(Surface surface, int width, int height) {
                        Log.i(MultiAppContainerProvider.TAG, "surfaceCreate: ");
                        appContainer.setSurface(surface, width, height, splitWindow.isFullWindow());
                    }

                    @Override
                    public void inputReceive(MotionEvent event) {
                        Log.i(MultiAppContainerProvider.TAG, "inputReceive: " + event);
                        appContainer.onTouchevent(event , isFull);
                    }
                });
                splitWindow.checkUpdateSurface();
            } else if (this.mFullModeAppContainer != getCurAppContainer()) {
                this.mFullModeAppContainer.resetSurface(false);
            }
        }
    }

    @Override
    public void setSplitWindows(SplitTextureView splitTextureView , ISplitWindow... splitWindowArray) {
        ISplitWindow splitWindow = null;
        if (splitWindowArray != null && splitWindowArray.length > 0) {
            splitWindow = splitWindowArray[0];
        }
        if (splitWindow != null) {
            if (this.mSplitWindow != null) {
                this.mSplitWindow.setSplitCallback(null);
            }
            this.mSplitWindow = splitWindow;
            this.mSplitWindow.setSplitCallback(new ISplitCallBack() {
                @Override
                public void surfaceCreate(Surface surface, int width, int height) {
                    Log.i(MultiAppContainerProvider.TAG, "surfaceCreate: ");
                    MultiAppContainerProvider.this.getCurAppContainer().setSurface(surface, width, height, MultiAppContainerProvider.this.mSplitWindow.isFullWindow());
                    if (MultiAppContainerProvider.this.mSplitWindow.isFullWindow()) {
                        MultiAppContainerProvider.this.getCurAppContainer().setTextureViewFullWindow(splitTextureView);
                    } else {
                        MultiAppContainerProvider.this.getCurAppContainer().setTextureViewWindow(splitTextureView);
                    }
                }

                @Override
                public void inputReceive(MotionEvent event) {
                    Log.i(MultiAppContainerProvider.TAG, "inputReceive: " + event);
                    MultiAppContainerProvider.this.getCurAppContainer().onTouchevent(event , MultiAppContainerProvider.this.mSplitWindow.isFullWindow());
                }
            });
            this.mSplitWindow.checkUpdateSurface();
        }
    }

    private void loadFromCache(int size) {
        this.mCurIndex = 0;
        for (int i = 0; i < size; i++) {
            IAppContainer appContainer = new BaseAppContainer(this.mContext);
            appContainer.setPackage(this.mAppContainerCache.getAppByIndex(i));
            this.mContainersList.add(appContainer);
        }
        SplitUtils.setSplitId(mContext , getCurAppContainer().getDisplayId() + "");
    }

    private IAppContainer getAppContainer(String packageName) {
        for (IAppContainer appContainer : this.mContainersList) {
            if (appContainer.getPackage().equals(packageName)) {
                return appContainer;
            }
        }
        return getCurAppContainer();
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
        return this.mFullModeAppContainer;
    }

    @Override
    public void onKeyDown(KeyEvent keyEvent) {
    }

    @Override
    public int getCurIndex() {
        return this.mCurIndex;
    }

    @Override
    public IPresentationApp getCurPresentationApp() {
        return null;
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
    }

    @Override
    public void turnToNext() {
        getCurAppContainer().resetSurface(false);
        this.mCurIndex = (this.mCurIndex + 1) % this.mContainersList.size();
        SplitUtils.setSplitId(mContext , getCurAppContainer().getDisplayId() + "");
        this.mSplitWindow.checkUpdateSurface();
    }

    @Override
    public void turnToIndex(int index) {
        if (index < this.mContainersList.size()) {
            getCurAppContainer().resetSurface(false);
            this.mCurIndex = index;
            SplitUtils.setSplitId(mContext , getCurAppContainer().getDisplayId() + "");
            this.mSplitWindow.checkUpdateSurface();
        }
    }

    @Override
    public void changePackge(String packageName) {
        getCurAppContainer().setPackage(packageName);
        getCurAppContainer().refresh(false);
        this.mAppContainerCache.saveList(getPackageList());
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
    }

    @Override
    public void refreshPackage() {
    }

    @Override
    public boolean isInBounds(int x, int y) {
        if (this.mSplitWindow == null || !this.mSplitWindow.isShowing() || this.mSplitWindow.getBounds() == null) {
            return false;
        }
        return this.mSplitWindow.getBounds().contains(x, y);
    }
}
