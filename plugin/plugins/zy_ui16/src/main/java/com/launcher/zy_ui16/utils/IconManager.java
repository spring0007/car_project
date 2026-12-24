package com.launcher.zy_ui16.utils;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * 图标管理器
 * 支持根据主题模式加载不同的应用图标背景
 */
public final class IconManager {

    private static final String TAG = "IconManager";
    private static final Map<String, String> PACKAGE_ICON_MAP;

    static {
        Map<String, String> map = new HashMap<>();

        map.put("com.awell.localvideo", "ic_video_app");
        map.put("com.awell.localmusic", "ic_music_app");
        map.put("com.awell.radio", "ic_radio_app");
        map.put("com.awell.bluetooth", "ic_bluetooth_app");
        map.put("com.awell.navigation", "ic_navi_app");
        map.put("com.android.browser", "ic_browser_app");
        map.put("com.mediatek.filemanager", "ic_file_manager_app");
        map.put("com.android.documentsui", "ic_file_manager_app");
        map.put("com.awell.carsetting", "ic_car_setting");
        map.put("com.awell.backcar", "ic_usb_app");
        // map.put("cn.kuwo.kwmusiccar", "ic_kw_app");
        map.put("com.awell.eqselect", "ic_jhq_app");
        // map.put( "com.awell.canbus", "ic_car_app");
        // map.put("com.awell.canbus2", "ic_car_app");
        // map.put("com.autonavi.amapauto", "ic_gaode_app");
        //map.put("com.tima.carnet.vt", "sf_zlink_circle");
        //map.put("net.easyconn", "sf_zlink_circle");
        map.put("com.zjinnova.zlink", "ic_zlink_app");
        map.put("com.awell.awellmanual", "ic_manual_app");
        map.put("com.google.android.apps.maps", "ic_googlemap_app");
        map.put("com.google.android.apps.maps", "ic_googlemap_app");
        map.put("com.android.vending", "ic_app_store");
        map.put("com.android.chrome", "ic_browser_app");
//         map.put("com.google.android.googlequicksearchbox", "sf_gg_circle,
        map.put("com.android.gallery3d", "ic_gallery_app");
        map.put("org.chromium.chrome", "ic_browser_app");
        map.put("com.awell.electricfan", "ic_fan_app");
        //  map.put("com.awell.frontvideo", "ic_forwardview_app");
        //  map.put("com.awell.keylight", "ic_color_light_app");
        map.put("com.awell.keystudy", "ic_training_app");
        map.put("com.awell.themesetting", "ic_theme_app");
        map.put("com.ms.ms2160", "ic_usb_app");
        map.put("com.google.android.youtube", "ic_youtube_app");
        map.put("com.spotify.music", "ic_spotify_app");
        map.put("com.netflix.mediaclient", "ic_netflix_app");
        //   map.put("com.awell.weather", "ic_weather_app");
        //   map.put(".AwellCanbusAirView", "ic_air_app");




        // 包装为不可变Map，与Kotlin的mapOf行为一致
        PACKAGE_ICON_MAP = Collections.unmodifiableMap(map);
    }

    private IconManager() {
        // 私有构造函数，防止外部实例化
    }

    /**
     * 获取图标管理器实例（如果需要单例对象本身）
     * @return IconManager单例
     */
    public static IconManager getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 获取图标映射表（供外部访问）
     * @return 不可变的图标映射表
     */
    public static Map<String, String> getPackageIconMap() {
        return PACKAGE_ICON_MAP;
    }

    // 静态内部类持有单例
    private static final class Holder {
        private static final IconManager INSTANCE = new IconManager();
    }
}