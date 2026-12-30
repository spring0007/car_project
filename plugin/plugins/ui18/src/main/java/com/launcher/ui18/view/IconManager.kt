package com.launcher.ui18.view

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import com.launcher.ui18.R

/**
 * 图标管理器
 * 支持根据主题模式加载不同的应用图标背景
 */
object IconManager {

    private const val TAG = "IconManager"

    /**
     * 图标配置
     * @param name 图标资源名称（供应用列表 iconMap 使用）
     * @param resId 图标资源 ID（如 R.drawable.sf_music_circle，可直接用于绘制）
     */
    data class IconRes(val name: String, @DrawableRes val resId: Int)

    // 包名 -> 图标配置（资源名称 + 资源 ID）
    private val ICON_RES_TABLE: Map<String, IconRes> = mapOf(
        //"com.awell.localvideo" to IconRes("sf_video_circle", R.drawable.sf_video_circle),
        "com.awell.localmusic" to IconRes("sf_music_circle", R.drawable.sf_music_circle),
        "com.awell.radio" to IconRes("sf_radio_circle", R.drawable.sf_radio_circle),
        "com.awell.bluetooth" to IconRes("sf_bt_circle", R.drawable.sf_bt_circle),
        "com.awell.navigation" to IconRes("sf_navigation_circle", R.drawable.sf_navigation_circle),
//        "com.android.browser" to IconRes("sf_liulanqi_circle",R.drawable.sf_liulanqi_circle),
//        "com.mediatek.filemanager" to IconRes("sf_wjgl_circle",R.drawable.sf_wjgl_circle),
//        "com.android.documentsui" to IconRes("sf_wjgl_circle",R.drawable.sf_wjgl_circle),
//        "com.awell.carsetting" to IconRes("sf_yuanche_circle",R.drawable.sf_yuanche_circle),
//        "com.awell.backcar" to IconRes("sf_wjsr_circle",R.drawable.sf_wjsr_circle),
//        "cn.kuwo.kwmusiccar" to IconRes("sf_kuwo_circle",R.drawable.sf_kuwo_circle),
//        "com.awell.eqselect" to IconRes("sf_dsp_circle",R.drawable.sf_dsp_circle),
//        "com.awell.canbus" to IconRes("sf_shezhi_circle",R.drawable.sf_shezhi_circle),
//        "com.awell.canbus2" to IconRes("sf_shezhi_circle",R.drawable.sf_shezhi_circle),
//        "com.autonavi.amapauto" to IconRes("sf_gaode_circle",R.drawable.sf_gaode_circle),
//        "net.easyconn" to IconRes("sf_zlink_circle",R.drawable.sf_zlink_circle),
//        "com.zjinnova.zlink" to IconRes("sf_zlink_circle",R.drawable.sf_zlink_circle),
//        "com.awell.awellmanual" to IconRes("sf_manual_circle",R.drawable.sf_manual_circle),
//        "com.google.android.youtube" to IconRes("sf_youtube_circle",R.drawable.sf_youtube_circle),
//        "com.android.vending" to IconRes("sf_playstore_circle",R.drawable.sf_playstore_circle),
//        "com.android.chrome" to IconRes("sf_liulanqi_circle",R.drawable.sf_liulanqi_circle),
//        "com.google.android.googlequicksearchbox" to IconRes("sf_gg_circle",R.drawable.sf_gg_circle),
//        "com.android.gallery3d" to IconRes("sf_gallery_circle",R.drawable.sf_gallery_circle),
//        "org.chromium.chrome" to IconRes("sf_liulanqi_circle",R.drawable.sf_liulanqi_circle),
//        "com.awell.electricfan" to IconRes("sf_fan_circle",R.drawable.sf_fan_circle),
//        "com.awell.frontvideo" to IconRes("sf_front_video_circle",R.drawable.sf_front_video_circle),
//        "com.awell.keylight" to IconRes("sf_color_light_circle",R.drawable.sf_color_light_circle),
//        "com.awell.keystudy" to IconRes("sf_training_circle",R.drawable.sf_training_circle),
//        "com.awell.themesetting" to IconRes("sf_theme_circle",R.drawable.sf_theme_circle),
//        "com.ms.ms2160" to IconRes("sf_wjsr_black"R.drawable.sf_wjsr_black)
    )

    // 圆形主题图标映射表（包名 -> 资源名称），保留给应用列表 iconMap 使用
    val PACKAGE_ICON_MAP_BLACK: Map<String, String> = ICON_RES_TABLE.mapValues { it.value.name }

    // 圆形主题图标资源映射表（包名 -> R.drawable 资源 ID），便于直接取图标
    val PACKAGE_ICON_RES_MAP: Map<String, Int> = ICON_RES_TABLE.mapValues { it.value.resId }

    /**
     * 获取图标映射表（供外部访问）
     * @return 图标映射表（包名 -> 资源名称）
     */
    fun getPackageIconMap(): Map<String, String> {
        return PACKAGE_ICON_MAP_BLACK
    }

    /**
     * 根据包名获取应用图标：
     * 1. 优先使用 [PACKAGE_ICON_RES_MAP] 中配置的主题图标；
     * 2. 未配置或资源加载失败时，回退到应用自身的图标。
     *
     * @param context 上下文
     * @param pkgName 应用包名
     * @return 图标 Drawable；获取失败时返回 null
     */
    fun getIconByPkgName(context: Context, pkgName: String): Drawable? {
        if (pkgName.isEmpty()) return null

        // 1. 主题映射图标（直接使用 R.drawable 资源 ID，避免 RePlugin 下 getIdentifier 包名不一致的问题）
        val resId = PACKAGE_ICON_RES_MAP[pkgName]
        if (resId != null && resId != 0) {
            ContextCompat.getDrawable(context, resId)?.let { return it }
        }

        // 2. 回退到应用自身图标
        return try {
            context.packageManager.getApplicationIcon(pkgName)
        } catch (e: PackageManager.NameNotFoundException) {
            null
        }
    }
}
