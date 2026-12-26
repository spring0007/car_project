package com.awell.control

import AnimationHandler
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import com.awell.launcher.library.R
import com.awell.launcher2.ApplicationInfo
import com.awell.launcher2.AppsCustomizePagedView
import com.awell.launcher2.AppsCustomizeTabHost
import com.awell.launcher2.IconCache
import com.awell.launcher2.LauncherApplication
import com.awell.launcher2.LauncherModel
import com.awell.launcher2.PluginIconManager
import com.awell.ui.AppsCustomizeIndicatorPanel
import com.awell.utils.LogUtil
import java.lang.ref.WeakReference
import java.util.IdentityHashMap

@SuppressLint("StaticFieldLeak")
object AppsCustomizeControl {

    private val TAG = AppsCustomizeControl::class.simpleName

    private var DEBUG = false

    private var currentViewGroup: WeakReference<ViewGroup>? = null


    private val hiddenViewGroups = IdentityHashMap<ViewGroup, IdentityHashMap<View, Int>>()

    private val animationHandle = AnimationHandler()

    private var mIsInitialized = false

    /**
     * 二级菜单全部app根布局
     */
    @SuppressLint("StaticFieldLeak")
    var mAppsCustomizeTabHost: AppsCustomizeTabHost? = null

    /**
     * 二级菜单图标显示内容
     */
    private var mAppsCustomizeContent: AppsCustomizePagedView? = null

    /**
     * 抽屉是否在顶部让出状态栏高度（由插件主题配置，默认 true）
     */
    private var mStatusBarPadding = true

    private lateinit var mAppContext: Context
    private lateinit var mModel: LauncherModel
    private lateinit var mIconCache: IconCache
    //private var mAppsCustomizeConfig: AppsCustomizeConfig? = null


    var mAllIsShowing = false


    fun initialize(context: Context, model: LauncherModel, iconCache: IconCache) {
        if (mIsInitialized)
            return
        //Log.i(TAG, "initialize: huang initialize==>${this}")
        mAppContext = context.applicationContext
        initView(context)
        mModel = model
        mIsInitialized = true
        mIconCache = iconCache

    }


    fun setPluginThemeMode(config: AppsCustomizeConfig) {
        // 主题切换/插件重建时，先清理上一个插件遗留的抽屉挂载与隐藏状态：
        // 旧插件 Activity 可能仍留在任务栈中（singleTask 复用、不走 onCreate），
        // 若已对其 contentView 执行过 showApps 隐藏而没恢复，切回该主题时会白屏。
        cleanupBeforeThemeChange()

        //PluginIconManager.reset()
        // 设置 Plugin 配置
        PluginIconManager.setPluginConfig(config.iconMap,config.pluginPackageName,config.pluginOtherBgName )
        mIconCache.setPluginThemeMode(config.themeMode ,config.iconSizeSame, config.iconCropWidth ,config.iconCropHeight )

        // 状态栏内边距由插件主题决定，切换主题时同步；其他插件默认 false，会把 padding 清零
        mStatusBarPadding = config.statusBarPadding
        mAppsCustomizeTabHost?.setStatusBarPadding(mStatusBarPadding)

        // 直接传递给 AppsCustomizePagedView 进行数据处理
        mAppsCustomizeContent?.processAppsCustomizeConfig(config)
        mAllIsShowing = false

        LogUtil.d("setPluginThemeMode: mAllIsShowing=${mAllIsShowing} config=${config.toString()}, attributes reset immediately")
    }

    /**
     * 主题切换前强制摘掉共享的抽屉 View 并恢复所有被隐藏的插件内容 View，
     * 保证旧插件即使不经过 hideApps（抽屉打开时直接切主题）也不会白屏。
     */
    private fun cleanupBeforeThemeChange() {
        val tabHostAttached = mAppsCustomizeTabHost?.parent != null
        if (tabHostAttached || hiddenViewGroups.isNotEmpty()) {
            LogUtil.d("cleanupBeforeThemeChange: tabHostAttached=$tabHostAttached, hiddenGroups=${hiddenViewGroups.size}")
            removeFromParent()
            restoreAllHiddenViews()
            currentViewGroup = null
        }
        mAllIsShowing = false
    }

    fun setActivity(context: Context?) {
        if (context == null) {
            // 旧插件实例 onDestroy 可能晚于新插件 onCreate 执行，
            // 不能把新插件刚设置的 Activity 引用清掉
            val current = mAppsCustomizeContent?.getUiActivity()
            if (current != null) {
                val destroyed = current is Activity && (current.isFinishing || current.isDestroyed)
                if (!destroyed) {
                    LogUtil.d("setActivity(null): ignore, current activity is still alive")
                    return
                }
            }
            mAppsCustomizeContent?.setActivity(null)
            return
        }
        mAppsCustomizeContent?.setActivity(context)
    }

    /**
     * 初始化布局View
     */
    @SuppressLint("InflateParams")
    private fun initView(context: Context) {
        mAppsCustomizeTabHost = LayoutInflater.from(mAppContext)
            .inflate(R.layout.apps_customize_pane, null) as AppsCustomizeTabHost?
        mAppsCustomizeContent =
            mAppsCustomizeTabHost?.findViewById<View>(R.id.apps_customize_pane_content) as AppsCustomizePagedView

        // 补一次状态栏内边距：防止配置先于 TabHost 创建时丢失
        mAppsCustomizeTabHost?.setStatusBarPadding(mStatusBarPadding)

        mAppsCustomizeTabHost?.findViewById<LinearLayout>(R.id.apps_customize_content)?.visibility =
            View.VISIBLE

        //二级菜单全部app页码指示
        val mAppsCustomizeIndicatorPanel = AppsCustomizeIndicatorPanel(context)
        mAppsCustomizeContent?.pageIndication = mAppsCustomizeIndicatorPanel

        //二级菜单全部app页码指示父布局
        val mAppsCustomizeIndicatorDots =
            mAppsCustomizeTabHost?.findViewById<View>(R.id.mIndicatorDots) as ViewGroup
        mAppsCustomizeIndicatorDots.addView(mAppsCustomizeIndicatorPanel)

        mAppsCustomizeContent?.onPackagesUpdated()
    }

    fun showApps(viewGroup: ViewGroup) {
        if (!mIsInitialized) throw IllegalStateException("Apps control not initialized")

        // 兜底检查 canbus 显示开关(persist.sys.awell.canbus.display):
        LauncherApplication.checkCanBusDisplayChanged(mAppContext)

        // 仅当抽屉 View 确实还挂在同一个父容器上时才视为「已显示」并早退；
        // 若标志因插件切换而残留为 true、但 View 已分离或已属于别的插件，则继续重新挂载
        if (mAllIsShowing && mAppsCustomizeTabHost?.parent != null && currentViewGroup?.get() === viewGroup) {
                LogUtil.e( "showApps: huang already show all apps=>")
            return
        }

        // 先摘掉共享抽屉并恢复上一个 owner 的隐藏内容，避免旧插件内容永久 GONE
        removeFromParent()
        restoreAllHiddenViews()

        currentViewGroup = WeakReference(viewGroup)

        // 隐藏当前插件内容视图（按 ViewGroup 记录原始可见性）
        hideAllContentViews(viewGroup)

        mAppsCustomizeContent?.forceRefreshBeforeShow()

        viewGroup.addView(
            mAppsCustomizeTabHost,
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        LogUtil.i( "showApps: huang show all apps=>")

        mAppsCustomizeTabHost?.requestFocus()
        mAppsCustomizeTabHost?.let { animationHandle.animateShow(it) }

        mAllIsShowing = true
    }

    private fun hideAllContentViews(viewGroup: ViewGroup) {
        val saved = IdentityHashMap<View, Int>()
        for (i in 0 until viewGroup.childCount) {
            val child = viewGroup.getChildAt(i)
            if (child != mAppsCustomizeTabHost) {
                saved[child] = child.visibility
                child.visibility = View.GONE
            }
        }
        hiddenViewGroups[viewGroup] = saved
    }

    /**
     * 再添加全部app列表显示前确保先移除该View
     */
    private fun removeFromParent() {
                val parent = mAppsCustomizeTabHost?.parent as? ViewGroup
        if (parent != null && mAppsCustomizeTabHost != null) {
            try {
                parent.removeView(mAppsCustomizeTabHost)
                LogUtil.d("removeFromParent: successfully removed from parent")
            } catch (e: Exception) {
                LogUtil.e("removeFromParent: error removing view", e)
            }
        } else {
            LogUtil.d("removeFromParent: no parent or tabHost is null, nothing to remove")
        }
        mAllIsShowing = false

    }

    /**
     * 恢复所有被 showApps 隐藏过的 ViewGroup 的子 View 可见性。
     * 不再只依赖 currentViewGroup（切主题后它可能已被新插件覆盖）。
     */
    private fun restoreAllHiddenViews() {
        if (hiddenViewGroups.isEmpty()) return
        val iterator = hiddenViewGroups.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            val viewGroup = entry.key
            val saved = entry.value
            for ((child, visibility) in saved) {
                // 仅当 child 仍属于原 ViewGroup 时恢复，避免布局已重建时误改
                if (child.parent === viewGroup) {
                    child.visibility = visibility
                }
            }
            iterator.remove()
        }
    }

    fun hideApps() {
        LogUtil.d("hideApps: mAllIsShowing=$mAllIsShowing")

        // 无论 mAllIsShowing 是什么状态，都尝试清理
        // 这样可以确保在 plugin 切换时能够正确清理
        removeFromParent()
        restoreAllHiddenViews()
        currentViewGroup = null

        LogUtil.d("hideApps: apps hidden successfully")
    }


    fun bindPackagesUpdated() {
        LogUtil.i( "bindPackagesUpdated: huang ==>")
        mAppsCustomizeContent?.onPackagesUpdated()
    }

    fun bindAppsRemoved(packageNames: ArrayList<String>?, permanent: Boolean) {
        LogUtil.i( "bindAppsRemoved: huang ==>")
        mAppsCustomizeContent?.removeApps(packageNames)
    }

    fun bindAppsUpdated(apps: ArrayList<ApplicationInfo>?) {
        LogUtil.i( "bindAppsUpdated: huang bind apps update =>")
        mAppsCustomizeContent?.updateApps(apps)

    }

    fun bindAppsAdded(apps: ArrayList<ApplicationInfo>?) {
        LogUtil.i( "bindAppsAdded: huang apps ==>")
        mAppsCustomizeContent?.addApps(apps)
    }

    fun bindApps(apps: ArrayList<ApplicationInfo>?) {
        val setAllAppsRunnable = Runnable {
            LogUtil.i( "bindApps: huang bind apps=>")
            mAppsCustomizeContent?.setApps(apps)
        }


        // Remove the progress bar entirely; we could also make it GONE
        // but better to remove it since we know it's not going to be used
        /*val progressBar =
            mAppsCustomizeTabHost?.findViewById<View>(R.id.apps_customize_progress_bar)
        if (progressBar != null) {
            (progressBar.parent as ViewGroup).removeView(progressBar)

            // We just post the call to setApps so the user sees the progress
            // bar
            // disappear-- otherwise, it just looks like the progress bar froze
            // which doesn't look great
            mAppsCustomizeTabHost?.post(setAllAppsRunnable)
        } else {*/
            // If we did not initialize the spinner in onCreate, then we can
            // directly set the
            // list of applications without waiting for any progress bars views
            // to be hidden.
            setAllAppsRunnable.run()
       // }
    }
}