package com.awell.splitwindow.splitswitcher;

import android.graphics.Rect;
import android.util.Log;
import android.view.View;
import android.view.animation.Animation;
import com.awell.splitwindow.provider.IAppContainerProvider;
import com.awell.splitwindow.splitwindow.ISplitWindow;
import com.awell.splitwindow.splitwindow.SplitTextureView;
import com.awell.splitwindow.utils.AnimationUtils;

public class SplitSwitcher {
    private static final String TAG = "awellsplitwindow_SplitSwitcher";
    private IAppContainerProvider mAppContainerProvider;
    private Animation mCurAnimation;
    private String mPkgName;
    private ISplitWindow mSplitFullWindow;
    private ISplitWindow mSplitSmallWindow;
    private ISwitcherListener mSwitcherListener;

    public SplitSwitcher(IAppContainerProvider appContainerProvider) {
        this.mAppContainerProvider = appContainerProvider;
    }

    public void setListener(ISwitcherListener switcherListener) {
        this.mSwitcherListener = switcherListener;
    }

    public void enterAndShowSmallWindow(SplitTextureView splitSmallWindow , ISplitWindow smallWindow) {
        if (smallWindow != null && (smallWindow instanceof View)) {
            this.mSplitSmallWindow = smallWindow;
        }
        if (mAppContainerProvider != null && splitSmallWindow != null) {
            mAppContainerProvider.setSplitWindows(splitSmallWindow , smallWindow);
        }
    }

    public void setSmallWindow(ISplitWindow smallWindow, String pkgName) {
        if (smallWindow != null && (smallWindow instanceof View)) {
            this.mSplitSmallWindow = smallWindow;
        }
        this.mPkgName = pkgName;
    }

    public void setFullWindow(SplitTextureView splitFullWindow , ISplitWindow fullWindow) {
        if (fullWindow != null && (fullWindow instanceof View)) {
            this.mSplitFullWindow = fullWindow;
            this.mSplitFullWindow.setFullWindow(true);
            fullWindow.setFullWindow(true);
        }
        if (mAppContainerProvider != null && splitFullWindow != null) {
            mAppContainerProvider.setSplitWindows(splitFullWindow , fullWindow);
        }
    }

    public void enterFullMode(boolean anim) {
        if (this.mSplitFullWindow != null && ((View) this.mSplitFullWindow).getVisibility() != 0) {
            if (this.mSwitcherListener != null) {
                this.mSwitcherListener.onChange(true);
            }
            if (anim && (this.mSplitSmallWindow == null || !this.mSplitSmallWindow.isShowing())) {
                anim = false;
            }
            if (anim) {
                startSwitch(this.mSplitSmallWindow, this.mSplitFullWindow);
            } else {
                startSwitchNoAnim(this.mSplitSmallWindow, this.mSplitFullWindow);
            }
        }
    }

    public void quitFullMode() {
        if (this.mSplitFullWindow != null && ((View) this.mSplitFullWindow).getVisibility() == 0) {
            if (this.mSwitcherListener != null) {
                this.mSwitcherListener.onChange(false);
            }
            this.mSplitSmallWindow = this.mAppContainerProvider.getSplitWindow(this.mPkgName);
            boolean anim = true;
            if (this.mSplitSmallWindow == null) {
                anim = false;
            }
            if (anim) {
                startSwitch(this.mSplitFullWindow, this.mSplitSmallWindow);
            } else {
                Log.i(TAG, "quitFullMode: " + this.mSplitSmallWindow);
                startSwitchNoAnim(this.mSplitFullWindow, this.mSplitSmallWindow);
            }
            if (this.mAppContainerProvider != null && !anim) {
                this.mAppContainerProvider.setSplitWindow(null, this.mPkgName, true);
            }
            this.mSplitFullWindow.setSplitCallback(null);
        }
    }

    public boolean isFullMode() {
        if (this.mSplitFullWindow == null || ((View) this.mSplitFullWindow).getVisibility() != 0) {
            return false;
        }
        return true;
    }

    public void startSwitch(final ISplitWindow fromWindow, final ISplitWindow toWindow) {
        Log.i(TAG, "startSwitch: ");
        if ((this.mCurAnimation == null || this.mCurAnimation.hasEnded()) && (fromWindow instanceof View) && (toWindow instanceof View)) {
            Rect toRect = toWindow.getBounds();
            Rect fromRect = fromWindow.getBounds();
            Log.i(TAG, "startSwitch: " + toRect);
            if (toRect != null && fromRect != null) {
                this.mCurAnimation = AnimationUtils.scaleAnim(true, fromRect, toRect);
                this.mCurAnimation.setDuration(500);
                this.mCurAnimation.setAnimationListener(new Animation.AnimationListener() {
                    public void onAnimationStart(Animation animation) {
                        ((View) toWindow).setVisibility(View.VISIBLE);
                        ((View) toWindow).setAlpha(0.0f);
                        if (SplitSwitcher.this.mAppContainerProvider == null) {
                            return;
                        }
                        if (toWindow.isFullWindow()) {
                            SplitSwitcher.this.mAppContainerProvider.setSplitWindow(toWindow, SplitSwitcher.this.mPkgName, true);
                        } else {
                            SplitSwitcher.this.mAppContainerProvider.setSplitWindow(toWindow, SplitSwitcher.this.mPkgName, false);
                        }
                    }

                    public void onAnimationEnd(Animation animation) {
                        ((View) toWindow).setAlpha(1.0f);
                        ((View) fromWindow).setVisibility(View.GONE);
                    }

                    public void onAnimationRepeat(Animation animation) {
                    }
                });
                ((View) fromWindow).startAnimation(this.mCurAnimation);
            }
        }
    }

    public void startSwitchNoAnim(ISplitWindow fromWindow, ISplitWindow toWindow) {
        if (toWindow != null) {
            ((View) toWindow).setVisibility(0);
            ((View) toWindow).setAlpha(0.0f);
            if (this.mAppContainerProvider != null) {
                if (toWindow.isFullWindow()) {
                    this.mAppContainerProvider.setSplitWindow(toWindow, this.mPkgName, true);
                } else {
                    this.mAppContainerProvider.setSplitWindow(toWindow, this.mPkgName, false);
                }
            }
            ((View) toWindow).setAlpha(1.0f);
        }
        if (fromWindow != null) {
            ((View) fromWindow).setVisibility(4);
        }
    }
}
