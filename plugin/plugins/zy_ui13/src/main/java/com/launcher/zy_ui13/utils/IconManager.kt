package com.launcher.zy_ui13.utils

import android.content.Context
import android.content.res.Resources
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import androidx.collection.LruCache
import androidx.core.content.ContextCompat
import com.awell.library.util.LogUtil
import com.launcher.zy_ui13.R

/**
 * 图标管理器
 *
 * 有两条使用路径，用途不同，别混用：
 *
 * 1. 插件内部（adapter 绘制列表）：调用 [getAppIcon]，直接用编译期的 `R.drawable` id 取图，带 LruCache。
 *
 * 2. 宿主进程（IconCache / Utilities 经 `PluginIconManager` 取图标和默认背景）：
 *    调用 [getPackageIconMap]，返回「包名 -> **资源名称**」映射。
 *    宿主和插件不共享 R 表，宿主只能通过
 *    `Resources.getIdentifier(name, "drawable", 插件包名)` 查资源，所以这里必须给资源**名称**；
 *    不能把 `R.drawable.xxx` 的数值 id `toString()` 传过去——数值 id 是编译产物，
 *    跨进程/跨版本都不可靠，`getIdentifier` 也不认，只会返回 0，导致宿主回退到系统图标。
 */
object IconManager {

    private const val TAG = "IconManager"

    /** LruCache 按「条目数」计量，Android 桌面应用量级下 100 足够 */
    private const val CACHE_SIZE = 100

    /**
     * 包名 -> 插件内 drawable 资源 id（编译期常量，资源改名/删除会直接编译失败）。
     * 仅供插件内部使用；给宿主的名称映射由它推导，见 [getPackageIconMap]。
     */
    val PACKAGE_ICON_MAP_CIRCLE: Map<String, Int> = mapOf(
        "com.awell.localvideo" to R.drawable.ic_video_app,
        "com.awell.localmusic" to R.drawable.ic_music_app,
        "com.awell.radio" to R.drawable.ic_radio_app,
        "com.awell.bluetooth" to R.drawable.ic_bluetooth_app,
        "com.awell.navigation" to R.drawable.ic_navi_app,
        "com.android.browser" to R.drawable.ic_browser_app,
        "com.mediatek.filemanager" to R.drawable.ic_file_manager_app,
        "com.android.documentsui" to R.drawable.ic_file_manager_app,
        "com.awell.carsetting" to R.drawable.ic_car_setting,
        "com.awell.backcar" to R.drawable.ic_usb_app,
        "cn.kuwo.kwmusiccar" to R.drawable.ic_kw_app,
        "com.awell.eqselect" to R.drawable.ic_jhq_app,
        "com.awell.canbus" to R.drawable.ic_car_app,
        "com.awell.canbus2" to R.drawable.ic_car_app,
        "com.autonavi.amapauto" to R.drawable.ic_gaode_app,
//        "com.tima.carnet.vt" to R.drawable.sf_zlink_circle,
//        "net.easyconn" to R.drawable.sf_zlink_circle,
        "com.zjinnova.zlink" to R.drawable.ic_zlink_app,
        "com.awell.awellmanual" to R.drawable.ic_manual_app,
        "com.google.android.apps.maps" to R.drawable.ic_googlemap_app,
        "com.google.android.youtube" to R.drawable.ic_youtube_app,
        "com.android.vending" to R.drawable.ic_app_store,
        "com.android.chrome" to R.drawable.ic_browser_app,
//        "com.google.android.googlequicksearchbox" to R.drawable.sf_gg_circle,
        "com.android.gallery3d" to R.drawable.ic_gallery_app,
        "org.chromium.chrome" to R.drawable.ic_browser_app,
        "com.awell.electricfan" to R.drawable.ic_fan_app,
        "com.awell.frontvideo" to R.drawable.ic_forwardview_app,
        "com.awell.keylight" to R.drawable.ic_color_light_app,
        "com.awell.keystudy" to R.drawable.ic_training_app,
        "com.awell.themesetting" to R.drawable.ic_theme_app,
        "com.ms.ms2160" to R.drawable.ic_video_output_app,
        "com.awell.weather" to R.drawable.ic_weather_app,
        "com.ss.android.ugc.aweme" to R.drawable.ic_douyin_app,
        "com.luna.music.car" to R.drawable.ic_luna_music_app,
         ".AwellCanbusAirView" to R.drawable.ic_air_app

    )

    /** 只持有 Application Context，避免静态引用 Activity 造成泄漏 */
    @Volatile
    private var appContext: Context? = null

    /** 包名 -> 资源名称，首次访问时由 [PACKAGE_ICON_MAP_CIRCLE] 推导并缓存 */
    @Volatile
    private var packageIconNameMap: Map<String, String>? = null

    /** 默认图标的 ConstantState，避免每次都去解析系统资源 */
    @Volatile
    private var defaultIconState: Drawable.ConstantState? = null

    /**
     * 缓存 ConstantState 而不是 Drawable 实例：
     * 命中时用 `newDrawable()` 生成独立实例，避免多个 ImageView 共享同一个可变 Drawable
     * （共享实例在 setBounds/setAlpha/colorFilter 时会互相串状态）。
     */
    private val iconCache = LruCache<String, Drawable.ConstantState>(CACHE_SIZE)

    /**
     * 初始化管理器。建议在 `onCreate` 中最早调用，
     * 因为 [getPackageIconMap] 依赖它保存的 Resources。
     */
    fun initialize(context: Context) {
        appContext = context.applicationContext ?: context
    }

    /** 清空图标缓存（主题/资源变化后调用） */
    fun evictAll() {
        iconCache.evictAll()
    }

    /**
     * 获取应用图标，优先使用插件自定义图标，失败或未命中时回退系统图标。
     *
     * @param packageName 包名，允许为 null/空（Java 侧数据脏了不至于崩），直接返回默认图标
     */
    fun getAppIcon(context: Context, packageName: String?): Drawable {
        if (packageName.isNullOrBlank()) {
            return getDefaultIcon(context)
        }

        // 命中的 ConstantState 生成独立实例；不按主题加 key，主题变化由 evictAll() 统一清理
        iconCache.get(packageName)?.let { state ->
            return state.newDrawable(context.resources)
        }

        val drawable = loadIcon(context, packageName) ?: return getDefaultIcon(context)
        // 只缓存成功加载的图标：失败不缓存，应用后装好下次绑定即可恢复
        drawable.constantState?.let { iconCache.put(packageName, it) }
        return drawable
    }

    /**
     * 加载自定义图标 -> 系统图标，都失败返回 null。
     */
    private fun loadIcon(context: Context, packageName: String): Drawable? {
        PACKAGE_ICON_MAP_CIRCLE[packageName]?.let { resId ->
            try {
                ContextCompat.getDrawable(context, resId)?.let { return it }
            } catch (e: Exception) {
                // NotFoundException / InflateException 等，都回退系统图标
                LogUtil.e("$TAG loadIcon: 自定义图标资源加载失败 pkg=$packageName resId=$resId", e)
            }
        }

        return try {
            context.packageManager.getApplicationIcon(packageName)
        } catch (e: Exception) {
            // NameNotFoundException（未安装）/ SecurityException 等
            LogUtil.e("$TAG loadIcon: 获取应用图标失败 pkg=$packageName", e)
            null
        }
    }

    /** 默认图标（系统占位图），失败再用透明色块兜底 */
    private fun getDefaultIcon(context: Context): Drawable {
        defaultIconState?.let { return it.newDrawable(context.resources) }

        val drawable = try {
            ContextCompat.getDrawable(context, android.R.drawable.sym_def_app_icon)
                ?: ColorDrawable(Color.TRANSPARENT)
        } catch (e: Exception) {
            LogUtil.e("$TAG getDefaultIcon 失败", e)
            ColorDrawable(Color.TRANSPARENT)
        }
        // ColorDrawable 的 constantState 为 null，此时不缓存，每次新建即可
        defaultIconState = drawable.constantState
        return drawable
    }

    /**
     * 获取「包名 -> drawable 资源名称」映射，供宿主 `PluginIconManager` 使用。
     *
     * 资源名称由 [PACKAGE_ICON_MAP_CIRCLE] 的 id 推导（`Resources.getResourceEntryName`），
     * 这样映射表仍然享受编译期检查，不需要手写一遍字符串（手写容易和实际资源名不一致）。
     * 结果只构建一次。
     *
     * @return 未调用 [initialize] 时返回空 Map，宿主会回退到系统图标
     */
    @Synchronized
    fun getPackageIconMap(): Map<String, String> {
        packageIconNameMap?.let { return it }

        val resources = appContext?.resources
        if (resources == null) {
            LogUtil.w("$TAG getPackageIconMap: 未调用 initialize()，返回空映射")
            return emptyMap()
        }

        val map = HashMap<String, String>(PACKAGE_ICON_MAP_CIRCLE.size)
        PACKAGE_ICON_MAP_CIRCLE.forEach { (pkg, resId) ->
            val name = try {
                resources.getResourceEntryName(resId)
            } catch (e: Resources.NotFoundException) {
                LogUtil.e("$TAG getPackageIconMap: 资源名解析失败 pkg=$pkg resId=$resId", e)
                null
            }
            if (!name.isNullOrEmpty()) {
                map[pkg] = name
            }
        }

        packageIconNameMap = map
        return map
    }
}
