package com.launcher.zy_ui16.view;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;

import com.awell.library.util.PageData;
import com.launcher.zy_ui16.utils.PageScaleAlphaTransformer;

import java.util.List;

/**
 * 轻量横向翻页容器,替代 ViewPager2/RecyclerView:
 * - 第 1 页在首帧测量时创建,其余页面首次滑动/首帧后空闲时按需 inflate;
 * - 翻页过渡效果完全复用 {@link PageScaleAlphaTransformer}(与原来 ViewPager2 上的视觉一致);
 * - 拖动跟手、松手吸附/惯性翻页、首尾边界钳制由本类自己处理。
 */
public class ScaleAlphaPager extends ViewGroup {

    public interface OnPageCreatedListener {
        void onPageCreated(int position, View page);
    }

    private List<PageData> pageDataList;
    private OnPageCreatedListener pageCreatedListener;
    private View[] pageViews;
    private int pageCount;

    private int currentPage = 0;
    /** 当前滚动位置(单位:页,0..pageCount-1),整数时为静止页 */
    private float scrollPosition = 0f;

    private final PageScaleAlphaTransformer transformer = new PageScaleAlphaTransformer();

    private final int touchSlop;
    private final int minFlingVelocity;
    private final int maxFlingVelocity;

    private float downX;
    private float downY;
    private boolean dragging = false;

    private VelocityTracker velocityTracker;
    private ValueAnimator settleAnimator;
    private boolean settling = false;
    private int targetPage = 0;
    private boolean prefetchScheduled = false;

    public ScaleAlphaPager(Context context) {
        this(context, null);
    }

    public ScaleAlphaPager(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public ScaleAlphaPager(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        ViewConfiguration vc = ViewConfiguration.get(context);
        touchSlop = vc.getScaledTouchSlop();
        minFlingVelocity = vc.getScaledMinimumFlingVelocity();
        maxFlingVelocity = vc.getScaledMaximumFlingVelocity();
        setWillNotDraw(true);
    }

    public void setPages(List<PageData> pages, OnPageCreatedListener listener) {
        cancelSettle();
        removeCallbacks(prefetchRunnable);
        prefetchScheduled = false;
        pageDataList = pages;
        pageCreatedListener = listener;
        pageCount = pages == null ? 0 : pages.size();
        pageViews = new View[pageCount];
        currentPage = 0;
        targetPage = 0;
        scrollPosition = 0f;
        transformer.setDirection(0);
        removeAllViews();
        // 第一页在 onCreate 阶段就创建,首帧只做 measure/layout;其余页按需/首帧后预创建
        ensurePage(0);
        requestLayout();
    }

    /** 创建(若尚未创建)指定页并立即按容器尺寸测量/布局,使其在本次触摸/本帧即可参与翻页 */
    private void ensurePage(int index) {
        if (pageDataList == null || index < 0 || index >= pageCount) {
            return;
        }
        if (pageViews[index] != null) {
            return;
        }
        View page = LayoutInflater.from(getContext())
                .inflate(pageDataList.get(index).getLayoutResId(), this, false);
        pageViews[index] = page;
        addView(page, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        if (pageCreatedListener != null) {
            pageCreatedListener.onPageCreated(index, page);
        }
        int width = getWidth();
        int height = getHeight();
        if (width > 0 && height > 0) {
            page.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
            page.layout(0, 0, width, height);
            updatePositions();
        }
    }

    private void ensureNeighborPages() {
        if (pageDataList == null) {
            return;
        }
        ensurePage(currentPage - 1);
        ensurePage(currentPage + 1);
    }

    private final Runnable prefetchRunnable = () -> {
        if (pageDataList == null) {
            return;
        }
        // 预创建当前页和下一页,避免首次滑动时现场 inflate 造成卡顿
        ensurePage(currentPage);
        ensurePage(currentPage + 1);
        ensurePage(currentPage - 1);
    };

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = MeasureSpec.getSize(heightMeasureSpec);
        ensurePage(currentPage);
        ensurePage(Math.round(scrollPosition));
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            child.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
        }
        setMeasuredDimension(resolveSize(width, widthMeasureSpec),
                resolveSize(height, heightMeasureSpec));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int width = r - l;
        int height = b - t;
        for (int i = 0; i < getChildCount(); i++) {
            getChildAt(i).layout(0, 0, width, height);
        }
        updatePositions();
        if (!prefetchScheduled && pageCount > 0) {
            prefetchScheduled = true;
            // 首帧绘制完成后再预创建相邻页,避免堆在首帧里
            post(prefetchRunnable);
        }
    }

    /**
     * 应用翻页过渡:位置偏移由 (i - scrollPosition) * width 决定,
     * 其中位移抵消/缩放/透明度/translationZ 全部交给 PageScaleAlphaTransformer,
     * 与原 ViewPager2 + PageTransformer 的组合结果一致。
     */
    private void updatePositions() {
        if (pageViews == null) {
            return;
        }
        int width = getWidth();
        for (int i = 0; i < pageCount; i++) {
            View page = pageViews[i];
            if (page == null) {
                continue;
            }
            float position = i - scrollPosition;
            transformer.transformPage(page, position);
            page.setTranslationX(page.getTranslationX() + position * width);
        }
    }

    private void updateDirection(float dx) {
        // 与原来 MainActivity 中 OnTouchListener 的方向判定保持一致
        if (dx < -touchSlop) {
            transformer.setDirection(1);
        } else if (dx > touchSlop) {
            transformer.setDirection(-1);
        }
    }

    private void startVelocityTracker(MotionEvent ev) {
        if (velocityTracker == null) {
            velocityTracker = VelocityTracker.obtain();
        } else {
            velocityTracker.clear();
        }
        velocityTracker.addMovement(ev);
    }

    private void recycleVelocityTracker() {
        if (velocityTracker != null) {
            velocityTracker.recycle();
            velocityTracker = null;
        }
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        if (pageCount <= 0) {
            return false;
        }
        int action = ev.getActionMasked();
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                downX = ev.getX();
                downY = ev.getY();
                dragging = false;
                if (settling) {
                    // 与 ViewPager2 一致:滑动过程中按下立即停在目标页
                    cancelSettle();
                    scrollPosition = targetPage;
                    currentPage = targetPage;
                    transformer.setDirection(0);
                    updatePositions();
                }
                startVelocityTracker(ev);
                break;
            case MotionEvent.ACTION_MOVE: {
                float dx = ev.getX() - downX;
                float dy = ev.getY() - downY;
                updateDirection(dx);
                if (!dragging && Math.abs(dx) > touchSlop && Math.abs(dx) > Math.abs(dy)) {
                    dragging = true;
                    ensureNeighborPages();
                    return true;
                }
                break;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                recycleVelocityTracker();
                break;
            default:
                break;
        }
        return dragging;
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        if (pageCount <= 0) {
            return false;
        }
        if (velocityTracker == null) {
            velocityTracker = VelocityTracker.obtain();
        }
        velocityTracker.addMovement(ev);
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = ev.getX();
                downY = ev.getY();
                dragging = false;
                return true;
            case MotionEvent.ACTION_MOVE: {
                float dx = ev.getX() - downX;
                float dy = ev.getY() - downY;
                updateDirection(dx);
                if (!dragging && Math.abs(dx) > touchSlop && Math.abs(dx) > Math.abs(dy)) {
                    dragging = true;
                    ensureNeighborPages();
                }
                if (dragging) {
                    int width = getWidth();
                    if (width > 0) {
                        float pos = currentPage - dx / width;
                        pos = Math.max(0f, Math.min(pageCount - 1, pos));
                        scrollPosition = pos;
                        updatePositions();
                    }
                }
                return true;
            }
            case MotionEvent.ACTION_UP: {
                if (dragging) {
                    velocityTracker.computeCurrentVelocity(1000, maxFlingVelocity);
                    float vx = velocityTracker.getXVelocity();
                    int target;
                    if (Math.abs(vx) > minFlingVelocity) {
                        target = vx < 0 ? currentPage + 1 : currentPage - 1;
                    } else {
                        target = Math.round(scrollPosition);
                    }
                    target = Math.max(0, Math.min(pageCount - 1, target));
                    ensurePage(target);
                    snapToPage(target);
                }
                dragging = false;
                recycleVelocityTracker();
                return true;
            }
            case MotionEvent.ACTION_CANCEL: {
                if (dragging) {
                    snapToPage(currentPage);
                }
                dragging = false;
                recycleVelocityTracker();
                return true;
            }
            default:
                break;
        }
        return true;
    }

    private void snapToPage(final int target) {
        cancelSettle();
        targetPage = target;
        if (scrollPosition == target) {
            finishSettle();
            return;
        }
        int distance = Math.round(Math.abs(target - scrollPosition) * 1000f);
        // 约 250ms 起步,最多 600ms
        long duration = 250 + Math.min(350, distance * 350L / 1000L);
        settleAnimator = ValueAnimator.ofFloat(scrollPosition, target);
        settleAnimator.setDuration(duration);
        settleAnimator.setInterpolator(new DecelerateInterpolator());
        settleAnimator.addUpdateListener(animation -> {
            scrollPosition = (float) animation.getAnimatedValue();
            updatePositions();
        });
        settleAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (settling) {
                    finishSettle();
                }
            }
        });
        settling = true;
        settleAnimator.start();
    }

    private void cancelSettle() {
        settling = false;
        if (settleAnimator != null) {
            settleAnimator.cancel();
            settleAnimator = null;
        }
    }

    private void finishSettle() {
        settling = false;
        currentPage = targetPage;
        scrollPosition = currentPage;
        transformer.setDirection(0);
        updatePositions();
        removeCallbacks(prefetchRunnable);
        post(prefetchRunnable);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        cancelSettle();
        removeCallbacks(prefetchRunnable);
        recycleVelocityTracker();
    }
}
