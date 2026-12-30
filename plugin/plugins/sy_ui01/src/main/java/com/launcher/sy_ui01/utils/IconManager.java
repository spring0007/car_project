package com.launcher.sy_ui01.utils;

import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;

import androidx.core.content.res.ResourcesCompat;

import com.launcher.sy_ui01.R;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * 图标管理器：维护包名 → 主题图标（资源名 / 资源 ID）的映射，并提供统一的图标加载入口。
 */
public final class IconManager {

    /** 供宿主按资源名查找插件内图标 */
    private static final Map<String, String> PACKAGE_ICON_MAP;
    /** 供插件自身直接加载图标资源 */
    private static final Map<String, Integer> PACKAGE_ICON_RES_MAP;

    static {
        Map<String, String> iconNames = new HashMap<>();
        Map<String, Integer> iconResIds = new HashMap<>();

        register(iconNames, iconResIds, "com.awell.localvideo", "ic_video", R.drawable.ic_video);
        register(iconNames, iconResIds, "com.awell.localmusic", "ic_music", R.drawable.ic_music);
        register(iconNames, iconResIds, "com.awell.radio", "ic_radio", R.drawable.ic_radio);
        register(iconNames, iconResIds, "com.awell.bluetooth", "ic_btphone", R.drawable.ic_btphone);
        register(iconNames, iconResIds, "com.awell.navigation", "ic_navi", R.drawable.ic_navi);
        register(iconNames, iconResIds, "com.android.browser", "ic_liulanqi", R.drawable.ic_liulanqi);
        register(iconNames, iconResIds, "com.mediatek.filemanager", "ic_wjgl", R.drawable.ic_wjgl);
        register(iconNames, iconResIds, "com.android.documentsui", "ic_wjgl", R.drawable.ic_wjgl);
        register(iconNames, iconResIds, "com.awell.carsetting", "ic_shezhi", R.drawable.ic_shezhi);
        register(iconNames, iconResIds, "com.awell.backcar", "ic_wjsr", R.drawable.ic_wjsr);
        register(iconNames, iconResIds, "cn.kuwo.kwmusiccar", "ic_kuwo", R.drawable.ic_kuwo);
        register(iconNames, iconResIds, "com.awell.eqselect", "ic_jhq", R.drawable.ic_jhq);
        register(iconNames, iconResIds, "com.awell.canbus", "ic_yuanche", R.drawable.ic_yuanche);
        register(iconNames, iconResIds, "com.awell.canbus2", "ic_yuanche", R.drawable.ic_yuanche);
        register(iconNames, iconResIds, "net.easyconn", "ic_net_easyconn", R.drawable.ic_net_easyconn);
        register(iconNames, iconResIds, "com.zjinnova.zlink", "ic_net_easyconn", R.drawable.ic_net_easyconn);
        register(iconNames, iconResIds, "com.awell.awellmanual", "ic_manual", R.drawable.ic_manual);
        register(iconNames, iconResIds, "com.android.chrome", "ic_liulanqi", R.drawable.ic_liulanqi);
        register(iconNames, iconResIds, "com.android.gallery3d", "ic_gallery", R.drawable.ic_gallery);
        register(iconNames, iconResIds, "org.chromium.chrome", "ic_liulanqi", R.drawable.ic_liulanqi);
        register(iconNames, iconResIds, "com.awell.frontvideo", "ic_front_video", R.drawable.ic_front_video);
        register(iconNames, iconResIds, "com.awell.keystudy", "ic_training", R.drawable.ic_training);
        register(iconNames, iconResIds, "com.awell.themesetting", "ic_theme", R.drawable.ic_theme);
        register(iconNames, iconResIds, "com.ms.ms2160", "ic_usb_video_output", R.drawable.ic_usb_video_output);
        register(iconNames, iconResIds, "com.awell.weather", "ic_weather", R.drawable.ic_weather);
        register(iconNames, iconResIds, "com.awell.electricfan", "ic_fan_app", R.drawable.ic_fan_app);
        register(iconNames, iconResIds, "com.awell.carupdate", "ic_carupdate", R.drawable.ic_carupdate);
        register(iconNames, iconResIds, "com.google.android.googlequicksearchbox", "ic_gg", R.drawable.ic_gg);
        register(iconNames, iconResIds, "com.google.android.apps.maps", "ic_googlemap", R.drawable.ic_googlemap);
        register(iconNames, iconResIds, "com.google.android.youtube", "ic_youtube", R.drawable.ic_youtube);
        register(iconNames, iconResIds, "com.android.vending", "ic_playstore", R.drawable.ic_playstore);
        register(iconNames, iconResIds, ".AwellCanbusAirView", "ic_air", R.drawable.ic_air);
        //map.put("com.autonavi.amapauto", R.drawable.ic_navi);
        // map.put("com.tima.carnet.vt", R.drawable.ic_zlink);

        // map.put("com.awell.keylight", R.drawable.ic_color_light);

        PACKAGE_ICON_MAP = Collections.unmodifiableMap(iconNames);
        PACKAGE_ICON_RES_MAP = Collections.unmodifiableMap(iconResIds);
    }

    private IconManager() {
    }

    public static Map<String, String> getPackageIconMap() {
        return PACKAGE_ICON_MAP;
    }

    public static Map<String, Integer> getPackageIconResMap() {
        return PACKAGE_ICON_RES_MAP;
    }

    /**
     * 优先使用主题内置图标，取不到时回退到系统应用图标；
     * 始终返回非 null，避免 RecyclerView 复用后残留上一个条目的图标。
     */
    public static Drawable loadAppIcon(Context context, String packageName) {
        Integer resId = PACKAGE_ICON_RES_MAP.get(packageName);
        if (resId != null) {
            Drawable drawable = ResourcesCompat.getDrawable(
                    context.getResources(), resId, context.getTheme());
            if (drawable != null) {
                return drawable;
            }
        }
        try {
            return context.getPackageManager().getApplicationIcon(packageName);
        } catch (PackageManager.NameNotFoundException e) {
            return context.getPackageManager().getDefaultActivityIcon();
        }
    }

    private static void register(Map<String, String> iconNames, Map<String, Integer> iconResIds,
                                 String packageName, String iconName, int resId) {
        iconNames.put(packageName, iconName);
        iconResIds.put(packageName, resId);
    }
}
