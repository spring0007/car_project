package com.awell.splitwindow.splitwindow;

import android.annotation.TargetApi;
import android.content.Context;
import android.graphics.Rect;
import android.graphics.SurfaceTexture;
import android.os.Build;
import android.provider.Settings;
import android.util.AttributeSet;
import android.util.Log;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewParent;

import static com.awell.splitwindow.appcontainer.BaseAppContainer.CURRENT_VIRTUAL_DISPLAY_ID;

public class SplitTextureView extends TextureView implements ISplitWindow {
    private static final String TAG = "awellsplitwindow_SplitTextureView";
    private Rect mBounds;
    private Context mContext;
    private int mCurVisibility;
    private boolean mIsFullWindow;
    private int mRadius = 20;
    private ISplitCallBack mSplitCallBack;
    private Surface mSurface;
    private ViewParent mViewParent;

    public SplitTextureView(Context context) {
        super(context);
        init();
    }

    public SplitTextureView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public SplitTextureView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    @TargetApi(21)
    private void init() {
        this.mContext = getContext();
        setOutlineProvider(new TextureVideoViewOutlineProvider((float) this.mRadius));
        setClipToOutline(true);
        this.mBounds = new Rect();
        setSurfaceTextureListener(new SurfaceTextureListener() {
            public void onSurfaceTextureAvailable(SurfaceTexture surfaceTexture, int width, int height) {
                Log.i(SplitTextureView.TAG, "onSurfaceTextureAvailable: width:" + width + "height:" + height);
                SplitTextureView.this.mSurface = new Surface(surfaceTexture);
                if (SplitTextureView.this.mSplitCallBack != null) {
                    SplitTextureView.this.mSplitCallBack.surfaceCreate(SplitTextureView.this.mSurface, width, height);
                }
            }

            public void onSurfaceTextureSizeChanged(SurfaceTexture surface, int width, int height) {
                Log.i(SplitTextureView.TAG, "onSurfaceTextureSizeChanged: width:" + width + ",height:" + height);
            }

            public boolean onSurfaceTextureDestroyed(SurfaceTexture surface) {
                Log.i(SplitTextureView.TAG, "onSurfaceTextureDestroyed: " + surface);
                Settings.System.putInt(mContext.getContentResolver() , CURRENT_VIRTUAL_DISPLAY_ID , 0);
                return false;
            }

            public void onSurfaceTextureUpdated(SurfaceTexture surface) {
            }
        });
    }

    public void setRadius(int radius) {
        if (Build.VERSION.SDK_INT >= 21) {
            setOutlineProvider(new TextureVideoViewOutlineProvider((float) radius));
        }
    }

    /* access modifiers changed from: protected */
    public void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        Log.i(TAG, "onMeasure: width:" + getMeasuredWidth() + ",height:" + getMeasuredHeight());
    }

    /* access modifiers changed from: protected */
    public void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        this.mCurVisibility = visibility;
    }

    public boolean onTouchEvent(MotionEvent event) {
        Log.i(TAG, "onTouchEvent: ");
        if (this.mViewParent != null) {
            this.mViewParent.requestDisallowInterceptTouchEvent(true);
        }
        if (this.mSplitCallBack != null) {
            this.mSplitCallBack.inputReceive(event);
        }
        return true;
    }

    public void setVisibility(int visibility) {
        super.setVisibility(visibility);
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
    public boolean isFullWindow() {
        return this.mIsFullWindow;
    }

    @Override
    public boolean isShowing() {
        return this.mCurVisibility == 0;
    }

    @Override
    public void setFullWindow(boolean isFullWindow) {
        this.mIsFullWindow = isFullWindow;
    }

    @Override
    public void checkUpdateSurface() {
        if (this.mSurface != null && this.mSplitCallBack != null) {
            this.mSplitCallBack.surfaceCreate(this.mSurface, getWidth(), getHeight());
        }
    }

    @Override
    public void setDisAllowDispatchParent(ViewParent parent) {
        this.mViewParent = parent;
    }

    @Override
    public void hide() {
        setVisibility(View.GONE);
    }

    @Override
    public void show() {
        setVisibility(View.VISIBLE);
    }
}
