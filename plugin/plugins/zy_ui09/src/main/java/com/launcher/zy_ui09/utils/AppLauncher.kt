package com.launcher.zy_ui09.utils

import android.content.Context
import android.provider.Settings
import com.awell.launcher2.IconCache

/**
 * 统一的应用启动入口。
 *
 * 原实现散落在 [com.launcher.zy_ui09.UIActivity] 和
 * [com.launcher.zy_ui09.view.MusicWidget] 中，逻辑完全重复。
 */
object AppLauncher {

    private const val KEY_BOOT_APP_PRIMARY = "boot_apk1"
    private const val KEY_BOOT_APP_SECONDARY = "boot_apk2"
    private const val PKG_AUTONAVI_PREFIX = "com.autonavi"

    /**
     * 启动指定包名的主入口。
     *
     * @return true 表示找到入口并已发起启动；false 表示包不存在或没有启动入口
     */
    @JvmStatic
    fun launch(context: Context, packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        recordBootApp(context, packageName)
        context.startActivity(intent)
        return true
    }

    /**
     * 记录开机自启应用：导航类写 boot_apk1，其余写 boot_apk2。
     *
     * 与宿主 Launcher 的既有实现保持一致，此处只处理工作区应用。
     */
    private fun recordBootApp(context: Context, packageName: String) {
        if (!isWorkspacePackage(packageName)) return

        val key = if (packageName.contains(PKG_AUTONAVI_PREFIX)) {
            KEY_BOOT_APP_PRIMARY
        } else {
            KEY_BOOT_APP_SECONDARY
        }
        Settings.System.putString(context.contentResolver, key, packageName)
    }

    /**
     * 沿用宿主 `Launcher` / `IconCache.WorkSpacePackageName` 的判断方式：
     * 逐项比较，任意一项不匹配即视为非工作区应用。
     * 注意不要擅自改成 `contains`，两边行为需保持一致。
     */
    private fun isWorkspacePackage(packageName: String): Boolean {
        for (workspacePackage in IconCache.WorkSpacePackageName) {
            if (workspacePackage != packageName) return false
        }
        return true
    }
}
