package com.launcher.zy_ui16.utils;

import android.view.View;

/**
 * 翻页过渡效果:
 * - 旧页面跟随手指向左/右滑出屏幕
 * - 新页面固定在屏幕中间,从小到大(0.4 -> 1.0)、由透明到不透明浮现
 *
 * 滑动方向由触摸事件提前设置(见 {@link #setDirection(int)}),避免用滚动进度反推方向导致的闪烁。
 * 原实现 ViewPager2.PageTransformer,现由 ScaleAlphaPager 直接调用 transformPage。
 */
public class PageScaleAlphaTransformer {

    private static final float MIN_SCALE = 0.4f;

    /** +1: 向下一页滑动; -1: 向上一页滑动; 0: 未知(默认按下一页处理) */
    private int scrollDirection = 0;

    public void setDirection(int direction) {
        this.scrollDirection = direction;
    }

    public void transformPage(View page, float position) {
        // 静止时只显示居中页,相邻页隐藏
        if (position == 0f) {
            apply(page, 0f, 1f, 1f, 0f);
            return;
        }
        if (Math.abs(position) >= 1f) {
            apply(page, 0f, 1f, 0f, 0f);
            return;
        }

        float fraction = Math.max(0f, 1f - Math.abs(position));
        float scale = MIN_SCALE + (1f - MIN_SCALE) * fraction;

        // 判断是否为即将进入居中的新页面
        boolean incoming = scrollDirection >= 0 ? position > 0f : position < 0f;
        if (incoming) {
            // 抵消水平滑动位移,固定在屏幕中间;缩放/透明度随滑动进度连续变化
            apply(page, -position * page.getWidth(), scale, fraction, 0f);
        } else {
            // 旧页面保持正常滑动位移,跟随手指向左/右滑出
            // 保持不透明,避免旧页在快滑出屏幕时以低 alpha 叠在新页上层造成半透明残影/闪现
            apply(page, 0f, scale, fraction, 1f);
        }
    }

    private void apply(View page, float translationX, float scale, float alpha, float translationZ) {
        page.setTranslationX(translationX);
        page.setScaleX(scale);
        page.setScaleY(scale);
        page.setAlpha(alpha);
        page.setTranslationZ(translationZ);
    }
}
