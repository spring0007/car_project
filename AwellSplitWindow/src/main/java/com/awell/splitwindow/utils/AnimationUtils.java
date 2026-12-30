package com.awell.splitwindow.utils;

import android.graphics.Rect;
import android.view.animation.Animation;
import android.view.animation.ScaleAnimation;
import android.view.animation.TranslateAnimation;

public class AnimationUtils {
    public static Animation tanslateScaleAnim(boolean fromOrigin, Rect sourceRect, Rect targetRect) {
        if (((((float) targetRect.width()) * 1.0f) / ((float) sourceRect.width()) == 1.0f && (((float) targetRect.height()) * 1.0f) / ((float) sourceRect.height()) == 1.0f) ? false : true) {
            return scaleAnim(fromOrigin, sourceRect, targetRect);
        }
        if (fromOrigin) {
            return new TranslateAnimation((float) 0, (float) (targetRect.left - sourceRect.left), (float) 0, (float) (targetRect.top - sourceRect.top));
        }
        return new TranslateAnimation((float) (-(targetRect.left - sourceRect.left)), (float) 0, (float) (-(targetRect.top - sourceRect.top)), (float) 0);
    }

    public static Animation scaleAnim(boolean fromOrigin, Rect sourceRect, Rect targetRect) {
        float sx = (((float) targetRect.width()) * 1.0f) / ((float) sourceRect.width());
        float sy = (((float) targetRect.height()) * 1.0f) / ((float) sourceRect.height());
        if (fromOrigin) {
            return new ScaleAnimation(1.0f, sx, 1.0f, sy, (((float) (targetRect.right - sourceRect.left)) - (((float) sourceRect.width()) * sx)) / (1.0f - sx), (((float) (targetRect.bottom - sourceRect.top)) - (((float) sourceRect.height()) * sy)) / (1.0f - sy));
        }
        float fromX = 1.0f / sx;
        float fromY = 1.0f / sy;
        return new ScaleAnimation(fromX, 1.0f, fromY, 1.0f, ((float) (sourceRect.left - targetRect.left)) / (1.0f - fromX), ((float) (sourceRect.top - targetRect.top)) / (1.0f - fromY));
    }
}
