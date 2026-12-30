package com.awell.splitwindow.presentationapp;

import android.content.Context;
import android.graphics.Rect;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import com.awell.splitwindow.SplitManager;
import com.awell.splitwindow.appcontainer.IAppContainer;
import com.awell.splitwindow.splitwindow.ISplitWindow;
import com.awell.splitwindow.utils.BaonyUtils;

public class BaonyManager implements IPresentationApp {
    private static final String TAG = "awellsplitwindow_BaonyManager";
    private IAppContainer mAppContainer;
    private Context mContext;
    private OnStatusChangeListener mOnStatusChangeListener;
    private IPrensentationView mPrensentationView;
    private Status mStatus = Status.None;

    public interface OnStatusChangeListener {
        void onChange(Status status);
    }

    public enum Status {
        None,
        Show,
        Hide,
        Dimiss,
        FullShow
    }

    public BaonyManager(Context context) {
        this.mContext = context;
    }

    public void setOnStatusChangeListener(OnStatusChangeListener statusChangeListener) {
        this.mOnStatusChangeListener = statusChangeListener;
    }

    @Override
    public boolean isThis(String pkg) {
        return BaonyUtils.checkIsBaonyApp(pkg);
    }

    @Override
    public void setAppContainer(IAppContainer appContainer) {
        this.mAppContainer = appContainer;
    }

    @Override
    public void show() {
        if (this.mAppContainer != null && BaonyUtils.checkIsBaonyApp(this.mAppContainer.getPackage()) && BaonyUtils.checkIsBaonyAppRecent(this.mContext)) {
            BaonyUtils.show(this.mContext, this.mAppContainer.getWidth(), this.mAppContainer.getHeight(), this.mAppContainer.getDisplayId());
            Log.i(TAG, "show: " + this.mAppContainer.getDisplayId());
            this.mStatus = Status.Show;
            if (this.mOnStatusChangeListener != null) {
                this.mOnStatusChangeListener.onChange(this.mStatus);
            }
        }
    }

    private void showView() {
        ISplitWindow splitWindow;
        if (this.mPrensentationView != null && (splitWindow = SplitManager.getInstance().getSplitWindowByPackage(BaonyUtils.BaonyPkg_1)) != null) {
            Rect bounds = splitWindow.getBounds();
            Log.i(TAG, "showView: " + bounds);
            if (!this.mPrensentationView.isAdd()) {
                this.mPrensentationView.add((ViewGroup) ((View) splitWindow).getParent(), bounds);
            }
            this.mPrensentationView.show();
        }
    }

    private void hideView() {
        if (this.mPrensentationView != null) {
            this.mPrensentationView.hide();
        }
    }

    private void removeView() {
        Log.i(TAG, "removeView: ");
        if (this.mPrensentationView != null && this.mPrensentationView.isAdd()) {
            this.mPrensentationView.remove();
        }
    }

    @Override
    public void checkStatusAndShow() {
        Log.i(TAG, "checkStatusAndShow: " + this.mStatus);
        if (this.mStatus == Status.FullShow || this.mStatus == Status.Hide || this.mStatus == Status.None) {
            show();
        }
        showView();
    }

    public void hide() {
        BaonyUtils.hide(this.mContext);
        this.mStatus = Status.Hide;
        if (this.mOnStatusChangeListener != null) {
            this.mOnStatusChangeListener.onChange(this.mStatus);
        }
    }

    @Override
    public void dismiss() {
        Log.i(TAG, "dismiss: ");
        BaonyUtils.dismiss(this.mContext);
        removeView();
        this.mStatus = Status.Dimiss;
        if (this.mOnStatusChangeListener != null) {
            this.mOnStatusChangeListener.onChange(this.mStatus);
        }
    }

    @Override
    public void dismissAndReset() {
        dismiss();
        this.mStatus = Status.None;
    }

    @Override
    public void dismissForFullShow() {
        dismiss();
        this.mStatus = Status.FullShow;
    }

    public void switchCamera() {
        BaonyUtils.switchCamera(this.mContext);
    }

    public void takePhoto() {
        BaonyUtils.takePhoto(this.mContext);
    }

    @Override
    public boolean isShowing() {
        return this.mStatus == Status.Show || this.mStatus == Status.FullShow || this.mStatus == Status.Hide;
    }

    @Override
    public boolean isAppExist() {
        return BaonyUtils.checkIsBaonyAppRecent(this.mContext);
    }

    @Override
    public void setPresentationView(IPrensentationView presentationView) {
        this.mPrensentationView = presentationView;
    }
}
