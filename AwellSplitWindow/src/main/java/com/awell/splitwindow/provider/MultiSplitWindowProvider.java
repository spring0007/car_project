package com.awell.splitwindow.provider;

import android.annotation.SuppressLint;
import android.content.Context;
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

public class MultiSplitWindowProvider implements IAppContainerProvider {
    private static final String TAG = "awellsplitwindow_MultiSplitWindowProvider";
    AppContainerCache mAppContainerCache;
    private List<IAppContainer> mContainersList = new ArrayList();
    private Context mContext;
    private int mCurIndex;
    private IAppContainer mFullModeAppContainer;
    private IPresentationApp mPresentationApp;
    private List<ISplitWindow> mSplitWindowList = new ArrayList();
    private int j = 0;

    public MultiSplitWindowProvider(Context context) {
        this.mContext = context;
        this.mAppContainerCache = new AppContainerCache(context);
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
    public void setSplitWindow(final ISplitWindow splitWindow, String pkgName, boolean isFull) {
        final IAppContainer appContainer = getAppContainer(pkgName);
        if (appContainer != null) {
            if (splitWindow != null || !isFull) {
                if (isFull) {
                    this.mFullModeAppContainer = appContainer;
                }
                if (!this.mPresentationApp.isThis(pkgName) && splitWindow != null) {
                    SplitUtils.setSplitId(mContext , appContainer.getDisplayId() + "");
                }
                if (splitWindow != null) {
                    splitWindow.setSplitCallback(null);
                }
                splitWindow.setSplitCallback(new ISplitCallBack() {
                    @Override
                    @SuppressLint({"LongLogTag"})
                    public void surfaceCreate(Surface surface, int width, int height) {
                        Log.i(MultiSplitWindowProvider.TAG, "surfaceCreate: ");
                        appContainer.setSurface(surface, width, height, splitWindow.isFullWindow());
                    }

                    @Override
                    @SuppressLint({"LongLogTag"})
                    public void inputReceive(MotionEvent event) {
                        Log.i(MultiSplitWindowProvider.TAG, "inputReceive: " + event);
                        appContainer.onTouchevent(event , splitWindow.isFullWindow());
                    }
                });
                splitWindow.checkUpdateSurface();
            } else if (this.mFullModeAppContainer != getCurAppContainer()) {
                this.mFullModeAppContainer.resetSurface(true);
                this.mFullModeAppContainer = null;
            }
        }
    }

    @Override
    public void setSplitWindows(SplitTextureView splitTextureView , ISplitWindow... splitWindowArray) {
        this.mSplitWindowList.clear();
        if (!(splitWindowArray == null || splitWindowArray.length == 0 || splitWindowArray.length < this.mContainersList.size())) {
            boolean isSingle = isSingle(splitWindowArray);
            for (int i = 0; i < splitWindowArray.length; i++) {
                j = i;
                final ISplitWindow splitWindow = splitWindowArray[i];
                this.mSplitWindowList.add(splitWindow);
                if (splitWindow != null) {
                    splitWindow.setSplitCallback(new ISplitCallBack() {
                        @Override
                        @SuppressLint({"LongLogTag"})
                        public void surfaceCreate(Surface surface, int width, int height) {
                            Log.i(MultiSplitWindowProvider.TAG, "surfaceCreate: " + MultiSplitWindowProvider.this.getAppContainer(j).getPackage());
                            MultiSplitWindowProvider.this.getAppContainer(j).setSurface(surface, width, height, splitWindow.isFullWindow());
                            if (splitWindow.isFullWindow()) {
                                MultiSplitWindowProvider.this.getAppContainer(j).setTextureViewFullWindow(splitTextureView);
                            } else {
                                MultiSplitWindowProvider.this.getAppContainer(j).setTextureViewWindow(splitTextureView);
                            }
                        }

                        @Override
                        @SuppressLint({"LongLogTag"})
                        public void inputReceive(MotionEvent event) {
                            Log.i(MultiSplitWindowProvider.TAG, "inputReceive: " + event);
                            MultiSplitWindowProvider.this.getAppContainer(j).onTouchevent(event , splitWindow.isFullWindow());
                        }
                    });
                    splitWindow.checkUpdateSurface();
                    String packageName = getAppContainer(i).getPackage();
                    if (isSingle && this.mPresentationApp.isThis(packageName)) {
                        SplitUtils.setSplitId(mContext , getAppContainer(i).getDisplayId() + "");
                        this.mCurIndex = i;
                    } else if (!this.mPresentationApp.isThis(packageName)) {
                        SplitUtils.setSplitId(mContext , getAppContainer(i).getDisplayId() + "");
                        this.mCurIndex = i;
                    }
                } else {
                    getAppContainer(i).resetSurface(true);
                }
            }
        }
    }

    private boolean isSingle(ISplitWindow[] splitWindowArray) {
        int notNullSize = 0;
        for (ISplitWindow splitWindow : splitWindowArray) {
            if (splitWindow != null) {
                notNullSize++;
            }
        }
        if (notNullSize == 1) {
            return true;
        }
        return false;
    }

    private void loadFromCache(int size) {
        this.mCurIndex = 0;
        for (int i = 0; i < size; i++) {
            IAppContainer appContainer = new BaseAppContainer(this.mContext);
            appContainer.setPackage(this.mAppContainerCache.getAppByIndex(i));
            this.mContainersList.add(appContainer);
            appContainer.setAppPresnetationApp(this.mPresentationApp);
            if (this.mPresentationApp.isThis(appContainer.getPackage())) {
                if (!this.mPresentationApp.isAppExist()) {
                    String nextPackage = this.mAppContainerCache.getNextPackage();
                    Log.i(TAG, "loadFromCache: nextpackage:" + nextPackage);
                    appContainer.setPackage(nextPackage);
                } else {
                    this.mPresentationApp.setAppContainer(appContainer);
                }
            }
        }
        this.mAppContainerCache.saveList(getPackageList());
        SplitUtils.setSplitId(mContext , getCurAppContainer().getDisplayId() + "");
    }

    @SuppressLint({"LongLogTag"})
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
        return this.mPresentationApp;
    }

    @Override
    @SuppressLint({"LongLogTag"})
    public ISplitWindow getSplitWindow(String pkgName) {
        if (this.mPresentationApp != null && this.mPresentationApp.isThis(pkgName)) {
            return getPresentAppSplitWindow();
        }
        int index = this.mContainersList.indexOf(getAppContainer(pkgName));
        Log.i(TAG, "getSplitWindow: " + pkgName + ",index:" + index);
        if (index < 0 || index >= this.mSplitWindowList.size()) {
            return null;
        }
        ISplitWindow splitWindow = this.mSplitWindowList.get(index);
        if (splitWindow == null || ((View) splitWindow).getVisibility() == 8) {
            return null;
        }
        return splitWindow;
    }

    @Override
    public void refreshWindow() {
    }

    private ISplitWindow getPresentAppSplitWindow() {
        int index = -1;
        for (int i = 0; i < this.mContainersList.size(); i++) {
            if (this.mPresentationApp.isThis(this.mContainersList.get(i).getPackage())) {
                index = i;
            }
        }
        if (index < 0 || index >= this.mSplitWindowList.size()) {
            return null;
        }
        return this.mSplitWindowList.get(index);
    }

    @Override
    public void turnToNext() {
    }

    @Override
    public void turnToIndex(int index) {
    }

    @Override
    public void changePackge(String packageName) {
        if (this.mPresentationApp.isThis(getCurAppContainer().getPackage()) && packageName != getCurAppContainer().getPackage()) {
            this.mPresentationApp.setAppContainer(null);
        }
        if (this.mPresentationApp.isThis(packageName)) {
            this.mPresentationApp.setAppContainer(getCurAppContainer());
        }
        Log.i(TAG, "changePackge: ");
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
        for (int i = 0; i < this.mSplitWindowList.size(); i++) {
            if (this.mSplitWindowList.get(i) != null) {
                getAppContainer(i).refresh(true);
            }
        }
    }

    @Override
    public void refreshPackage() {
    }

    @Override
    public boolean isInBounds(int x, int y) {
        return false;
    }
}
