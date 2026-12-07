package com.launcher.zy_ui10

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.SystemProperties
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.WindowManager
import android.view.WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
import android.widget.PopupWindow
import androidx.annotation.RequiresPermission
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.awell.addapp.AddSelectAppCallback
import com.awell.addapp.AppInfo
import com.awell.addapp.AppListStorage
import com.awell.addapp.ShowPopupI
import com.awell.control.AppsCustomizeConfig
import com.awell.control.AppsCustomizeControl
import com.awell.control.AwellMediaControl
import com.awell.launcher2.IconCache
import com.awell.library.AwellTool
import com.awell.library.util.ClickUtils
import com.awell.library.util.LogUtil
import com.awell.utils.CommonData
import com.awell.utils.Utils
import com.awell.utils.Utils.startWallpaper
import com.launcher.zy_ui10.adapter.AppInofAdapter
import com.launcher.zy_ui10.adapter.AppPopAdapter
import com.launcher.zy_ui10.databinding.UiActivityBinding
import com.launcher.zy_ui10.utils.IconManager
import com.launcher.zy_ui10.view.MusicWidget
import java.io.File
import kotlin.math.abs

class UIActivity : Activity(), View.OnClickListener {

    private lateinit var mViewBinding: UiActivityBinding

    private lateinit var mediaControl: AwellMediaControl
    private lateinit var musicWidget: MusicWidget

    private lateinit var appInfoAdapter: AppInofAdapter
    private lateinit var allAppInfoList: List<AppInfo>
    private lateinit var showAppInfoList: ArrayList<AppInfo>
    private lateinit var popupWindow: PopupWindow
    private lateinit var placeholderInfo: AppInfo

    private var handler: Handler? = null
    private var startX = 0f
    private var startY = 0f
    private var viewConfiguration: ViewConfiguration? = null

    // 跟踪事件消费状态
    private var isEventConsumedByChild = false
    private var isLongPressPossible = false


    @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        mViewBinding = UiActivityBinding.inflate(layoutInflater)
        setContentView(mViewBinding.root)
        LogUtil.setIsDebuggable()

        initView()
        initMediaMusic()

        initTouchDetection()
        initBroadcastReceiver()
        AppsCustomizeControl.setActivity(this)

        // 初始化 IconManager（提供 Resources，供 getPackageIconMap 推导资源名），必须在设置图标映射之前
        IconManager.initialize(this)

        // 设置主题模式，并同步到 IconManager
        AppsCustomizeControl.setPluginThemeMode(
            AppsCustomizeConfig.Builder()
                .setIconSize(resources.getDimensionPixelSize(R.dimen.app_icon_size))
                .setIconTextPadding(resources.getDimensionPixelSize(R.dimen.text_padding))
                .setThemeMode(0xff)
                .setRefresh(false)
                .setIconMap(IconManager.getPackageIconMap())
                .setPluginPackageName("com.launcher.zy_ui10")
                .setAutoHeightGap(true)
                .setAutoWidthGap(true)
                .setStatusBarPadding(false)
                .setPluginOtherBgName("ic_other_app3")
                .build()
        )
    }

    override fun onResume() {
        super.onResume()
        LogUtil.i("onResume")
        setBtstatus()
        verifyInstalledApps()
    }

    override fun onPause() {
        super.onPause()
        setBtstatus()
    }

    /**
     * 初始化长按切换壁纸所需的 Handler / 触摸阈值
     */
    private fun initTouchDetection() {
        handler = Handler(Looper.getMainLooper())
        viewConfiguration = ViewConfiguration.get(this)
    }

    private fun initView() {
        clickStartApp()
        initAddAppView()
    }


    private fun initAddAppView() {
        showAppInfoList = ArrayList<AppInfo>()
        allAppInfoList = ArrayList<AppInfo>()

        placeholderInfo = createMismatchPlaceholder()

        appInfoAdapter =
            AppInofAdapter(this, showAppInfoList, showPopupI, addSelectAppCallback)

        // 设置item垂直居中
        mViewBinding.rvAppsList.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        mViewBinding.rvAppsList.adapter = appInfoAdapter

        // item 水平方向间距，首尾与容器的间距一致
        val horizontalSpacing = resources.getDimensionPixelSize(R.dimen.space_item)
        mViewBinding.rvAppsList.addItemDecoration(object : RecyclerView.ItemDecoration() {
            override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
                val position = parent.getChildAdapterPosition(view)
                outRect.left = if (position == 0) horizontalSpacing else 0
                outRect.right = horizontalSpacing
            }
        })
    }

    val addSelectAppCallback: AddSelectAppCallback = object : AddSelectAppCallback {
        override fun addAppInfo(appInfo: AppInfo) {
            for (pack in showAppInfoList)
                if (pack.package_name == appInfo.package_name) {
                    showPopupI.hidePopup()
                    return
                }
            showAppInfoList.remove(placeholderInfo)

            showAppInfoList.add(appInfo)
            showAppInfoList.add(placeholderInfo)
            appInfoAdapter.setContentList(showAppInfoList)
            AppListStorage.addItem(this@UIActivity, appInfo.package_name)


            showPopupI.hidePopup()
        }

        override fun removeAppInfo(packageName: String?) {
            AppListStorage.removeItem(this@UIActivity, packageName)
            for (pack in showAppInfoList)
                if (pack.package_name == packageName) {
                    showAppInfoList.remove(pack)
                    break
                }

            appInfoAdapter.setContentList(showAppInfoList)
        }
    }

    private val showPopupI: ShowPopupI = object : ShowPopupI {
        override fun showPopup() {
            showPopupAllApp()
        }

        override fun hidePopup() {
            popupWindow.dismiss()
        }
    }

    private fun showPopupAllApp() {
        val view: View = LayoutInflater.from(this).inflate(R.layout.layout_allapp, null)

        popupWindow = PopupWindow(
            view,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            true
        )

        popupWindow.isOutsideTouchable = true
        popupWindow.windowLayoutType = TYPE_APPLICATION_OVERLAY
        view.setOnClickListener { popupWindow.dismiss() }

        allAppInfoList = Utils.getAllAppInfo(this, false)

        val rvPop = view.findViewById<RecyclerView>(R.id.rv_pop_allapp)
        val gridLayoutManager = GridLayoutManager(this, 2)
        gridLayoutManager.orientation = RecyclerView.HORIZONTAL

        // 行与行之间间隔 20dp
        val verticalSpacing = (20 * resources.displayMetrics.density).toInt()
        rvPop.addItemDecoration(object : RecyclerView.ItemDecoration() {
            override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
                outRect.top = verticalSpacing
                outRect.bottom = verticalSpacing
            }
        })

        val popAdapter = AppPopAdapter(this, allAppInfoList, addSelectAppCallback)
        rvPop.layoutManager = gridLayoutManager
        rvPop.adapter = popAdapter

        popupWindow.showAtLocation(findViewById(android.R.id.content), Gravity.CENTER, 0, 0)
    }


    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private fun initBroadcastReceiver() {
        // 注册不需要 dataScheme 的广播
        val filter = IntentFilter()
        filter.addAction(CommonData.ACTION_ZLINK)
        filter.addAction(CommonData.ACTION_SHOW_ALL_APP)
        filter.addAction("com.awell.360floatview.fullscreen")
        filter.addAction("awellauto.backcar.on")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(receiver, filter, RECEIVER_EXPORTED)
        } else {
            registerReceiver(receiver, filter)
        }
        
        // 单独注册需要 dataScheme 的广播
        val packageFilter = IntentFilter()
        packageFilter.addAction(Intent.ACTION_PACKAGE_REMOVED)
        packageFilter.addDataScheme("package")
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(receiver, packageFilter, RECEIVER_EXPORTED)
        } else {
            registerReceiver(receiver, packageFilter)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(receiver)
        AppsCustomizeControl.setActivity(null)
        cancelLongPressDetection()
        AppsCustomizeControl.hideApps()
        try {
            mediaControl.unBindDataService(this)
        } catch (e: Exception) {
            LogUtil.e("onDestroy: unBindDataService error=>${e.message}")
        }
    }

    /**
     * 初始化媒体信息
     * 以及绑定宿主服务
     *
     */
    private fun initMediaMusic() {
        mediaControl = AwellMediaControl()
        mediaControl.bindDataService(this)
        mediaControl.updateMusicView = mediaImpl

        musicWidget = mViewBinding.layoutMusicWidget.root
        musicWidget.setMediaLibrary(mediaControl)
        musicWidget.setActivity(this, musicWidget)
        mediaControl.refreshCurrentMediaState()
    }


    private var receiver: BroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action
            LogUtil.i("action=$action")
            when (action) {
                CommonData.ACTION_ZLINK -> {
                    val zlinkStatus = intent.getStringExtra("status")
                    LogUtil.d("zlinkStatus:$zlinkStatus")
                    if (zlinkStatus == null) {
                        return
                    }
                    if (mediaControl.getCurrentPkgName()?.equals(CommonData.ACTION_ZLINK) == true) {
                        if ("REFRESH_JEPG" == zlinkStatus) {
                            updateCarplayImageAlbum()
                        }
                        musicWidget.setCarPlayData(zlinkStatus)
                    }
                }

                CommonData.ACTION_SHOW_ALL_APP -> {
                    Settings.System.putString(contentResolver, "freeform_launcher_idle", "0")
                    LogUtil.w("freeform_launcher_idle,0")
                    AppsCustomizeControl.showApps(findViewById<ViewGroup>(android.R.id.content))
                }

                "com.awell.360floatview.fullscreen",
                "awellauto.backcar.on" -> {
                    val freePkg = Settings.System.getString(contentResolver, "freeform_app_package_name")
                    if ("cn.cardoor.zt360" == freePkg) {
                        if (::popupWindow.isInitialized && popupWindow.isShowing) {
                            popupWindow.dismiss()
                        }
                    }
                }
                Intent.ACTION_PACKAGE_REMOVED -> {
                    if (!intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)) {
                        var packageName = intent.getDataString()
                        if (packageName != null) {
                            // Remove the package scheme prefix
                            packageName = packageName.replace("package:", "")
                            // Update the app list to remove the uninstalled app
                            updateAppListAfterUninstall(packageName)
                        }
                    }
                }
            }
        }

        private fun updateCarplayImageAlbum() {
            val sdcardDir = Environment.getExternalStorageDirectory()
            val imageFile = File(sdcardDir, "cp.jpg")
            val bundle = Bundle()
            bundle.putString(
                AwellTool.STATUS_ACCEPT, MusicWidget.OTHER_MUSIC_PLAY_IMAGE
            )
            bundle.putString(AwellTool.VALUE_M4, imageFile.absoluteFile.toString())
            mediaControl.sendBundleToInternal(bundle)
        }
    }

    /**
     * 实现媒体回调接口
     * 更新媒体信息FM、音乐播放等
     * 歌手、播放时间、播放状态等
     */
    private val mediaImpl: AwellMediaControl.UpdateMediaDataToView by lazy {
        object : AwellMediaControl.UpdateMediaDataToView {
            override fun updateViewMusicPlay(
                bundle: Bundle, pkg: String, command: String, mediaType: Int, currentMedia: Int
            ) {
                runOnUiThread {
                    if ("com.awell.localmusic".equals(pkg) )
                        musicWidget.switchMediaController(pkg, command, mediaType)

                }
            }

            override fun updateViewPlayStatus( bundle: Bundle, status: Boolean, type: Int ) {
                runOnUiThread {
		    if (type == MusicWidget.MUSIC) 
                        musicWidget.setCurMusicState(status, type)
                }
            }

            @SuppressLint("UseKtx")
            override fun updateViewMusicPlayImage(bundle: Bundle) {
                runOnUiThread {
                    val uriStr = bundle.getString(AwellTool.VALUE_M1, null)
                    val uri = uriStr?.let {
                        Uri.parse(it).takeIf { uri -> uri.scheme != null }
                    }
                    musicWidget.loadAlbumArtByUri(uri)
                }
            }

            override fun updateViewPlayInfo(
                bundle: Bundle, songName: String, singerName: String, album: String, type: Int
            ) {
                runOnUiThread {
                    //musicWidget.setMusicNameTextView(songName, type)
                    //musicWidget.setArtistNameTextView(singerName, type)
                    if ("NO_MUSIC_LIST" == songName && "NO_MUSIC_LIST" == singerName && "NO_MUSIC_LIST" == album) {
                        musicWidget.setMusicNameTextView(
                            getResources().getString(R.string.click_play_music), MusicWidget.MUSIC
                        )
                        musicWidget.setArtistNameTextView(
                            getResources().getString(R.string.music_artist), MusicWidget.MUSIC
                        )
                    }else{
                        musicWidget.setMusicNameTextView(songName, type)
                        musicWidget.setArtistNameTextView(singerName, type)
                    }

                    /*if (MusicWidget.OTHER_MUSIC == type) {
                        if (!TextUtils.isEmpty(songName)) {
                            musicWidget.setMusicNameTextView(songName, MusicWidget.OTHER_MUSIC)
                        } else {
                            musicWidget.setMusicNameTextView(
                                getResources().getString(R.string.click_play_music),
                                MusicWidget.OTHER_MUSIC
                            )
                        }
                        if (!TextUtils.isEmpty(singerName)) {
                            musicWidget.setArtistNameTextView(
                                singerName, MusicWidget.OTHER_MUSIC
                            )
                        } else {
                            musicWidget.setArtistNameTextView(
                                getResources().getString(R.string.music_artist),
                                MusicWidget.OTHER_MUSIC
                            )
                        }
                    }*/
                }
            }

            override fun updateViewPlayTime(bundle: Bundle, currentTime: Long, totalTime: Long, type: Int) {
                runOnUiThread {
		    if(MusicWidget.MUSIC == type)
                        musicWidget.setMusicSeekBar(currentTime.toInt(), totalTime.toInt(), type)
                }
            }

            override fun updateViewRadioFreq(bundle: Bundle, fmOrAm: String, freq: String, unit: String ) {
                runOnUiThread {
                    mViewBinding.layoutRadioLayout.tvRadioFreq.text = freq
                    mViewBinding.layoutRadioLayout.tvRadioAmFm.text = fmOrAm
                    mViewBinding.layoutRadioLayout.tvRadioFreqUnit.setText(unit)
                }
            }

            override fun handleOriginBundle(bundle: Bundle) {
                //todo update music widget
            }
        }
    }

    private fun clickStartApp() {


        mViewBinding.layoutRadioLayout.layoutRadioLayout.setOnClickListener(this)
        mViewBinding.layoutRadioLayout.ivRadioNext.setOnClickListener(this)
        mViewBinding.layoutRadioLayout.ivRadioPre.setOnClickListener(this)
        mViewBinding.layoutRadioLayout.tvRadioAmFm.setOnClickListener(this)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        AppsCustomizeControl.hideApps()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        AppsCustomizeControl.hideApps()
    }

    private fun startActivity(packName: String) {
        val intent = packageManager.getLaunchIntentForPackage(packName) ?: return
        var isboot = true
        for (index in IconCache.WorkSpacePackageName.indices) {
            if (packName != IconCache.WorkSpacePackageName[index]) {
                isboot = false
                break
            }
        }
        if (isboot) {
            Settings.System.putString(
                getContentResolver(),
                if (packName.contains("com.autonavi")) "boot_apk1" else "boot_apk2",
                packName
            )
        }
        startActivity(intent)
    }


    /**
     * 重写只为长按弹出壁纸选择
     */
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        // 先让子 View 处理事件

        val consumed = super.dispatchTouchEvent(ev)

        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                // 重置状态
                isEventConsumedByChild = false
                isLongPressPossible = true

                // 记录触摸起始位置
                startX = ev.rawX
                startY = ev.rawY

                // 启动长按检测
                startLongPressDetection()
            }

            MotionEvent.ACTION_MOVE -> {
                // 检查是否移动超过阈值
                val dx: Float = abs(ev.rawX - startX)
                val dy: Float = abs(ev.rawY - startY)
                var touchSlop = 0f
                viewConfiguration?.let { touchSlop = it.scaledTouchSlop.toFloat() }

                if (dx > touchSlop || dy > touchSlop) {
                    cancelLongPressDetection()
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> cancelLongPressDetection()
        }
        // 记录事件是否被子 View 消费
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) {
            isEventConsumedByChild = consumed
        }

        return consumed
    }

    private var longPressRunnable: Runnable? = null

    private fun startLongPressDetection() {
        cancelLongPressDetection()

        val runnable = Runnable { // 只有事件没有被消费且长按可能时才触发
            if (!isEventConsumedByChild && isLongPressPossible) {
                handleLongPressAction()
            }
        }
        longPressRunnable = runnable
        handler?.postDelayed(runnable, ViewConfiguration.getLongPressTimeout().toLong())
    }

    private fun cancelLongPressDetection() {
        longPressRunnable?.let {
            handler?.removeCallbacks(it)
            longPressRunnable = null
        }
    }

    private fun handleLongPressAction() {
        startWallpaper()
    }

    override fun onClick(v: View?) {
        when (v?.id) {
            mViewBinding.layoutRadioLayout.ivRadioNext.id -> {
                if (!ClickUtils.isFastClick()) {
                    mediaControl.sendStrToHost(AwellTool.RADIO.NEXT)
                }
            }

            mViewBinding.layoutRadioLayout.ivRadioPre.id -> {
                if (!ClickUtils.isFastClick()) {
                    mediaControl.sendStrToHost(AwellTool.RADIO.PREVIOUS)
                }
            }

            mViewBinding.layoutRadioLayout.tvRadioAmFm.id -> {
                mediaControl.sendStrToHost(AwellTool.RADIO.SET_FMAM)
            }

            mViewBinding.layoutRadioLayout.layoutRadioLayout.id -> {
                startActivity("com.awell.radio")
            }

            mViewBinding.ivNavigationBg.id -> {
                val navPkg = SystemProperties.get("persist.sys.navi.packagename", "")
                if (TextUtils.isEmpty(navPkg) || !getNaviApps(navPkg)) {
                    startActivity("com.awell.navigation")
                } else {
                    val intent = packageManager.getLaunchIntentForPackage(navPkg)
                    if (intent != null) {
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        startActivity(intent)
                    } else {
                        startActivity("com.awell.navigation")
                    }
                }
            }

            mViewBinding.tvNavigationText.id,
            mViewBinding.ivNavigationIcon.id -> {
                startActivity("com.zjinnova.zlink")
            }

            mViewBinding.tvVideoText.id,
            mViewBinding.ivVideoIcon.id -> {
                startActivity("com.awell.localvideo")
            }
            mViewBinding.hostApps.id -> {
                AppsCustomizeControl.showApps(this.findViewById<ViewGroup>(android.R.id.content))
            }

            mViewBinding.ivBtBg.id -> {
                val btIntent = Intent("com.awell.bluetooth")
                btIntent.setClassName("com.awell.bluetooth", "com.awell.bluetooth.MainActivity")
                btIntent.putExtra("bt_preference_key", 0)
                startActivity(btIntent)
            }
            mViewBinding.layoutTime.id -> {
                val intent = Intent(Settings.ACTION_DATE_SETTINGS)
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
            }


        }
    }

    private fun updateAppListAfterUninstall(packageName: String) {
        showAppInfoList.removeAll { it.package_name == packageName }
        AppListStorage.removeItem(this, packageName)

        runOnUiThread {
            appInfoAdapter.setContentList(showAppInfoList)
        }
    }

    private fun refreshAppListAsync() {
        // 1. 后台：获取所有已安装应用
        val freshAllList: ArrayList<AppInfo> = Utils.getAllAppInfo(this, false)
        allAppInfoList = freshAllList

        // 2. 后台：从 SP 加载保存的应用
        val storageAppList = AppListStorage.load(this)

        // 3. 后台：构建新的显示列表
        val newShowList = ArrayList<AppInfo>()
        for (packageName in storageAppList) {
            val app = Utils.getAppInfoFromPackage(packageName, freshAllList)
            if (app != null) {
                newShowList.add(app)
            }
        }
        if (newShowList.isEmpty()) {
            // 后台：加载默认应用
            loadDefaultAppsInto(newShowList, freshAllList)
        }
        // 4. 后台：保存到 SP
        saveAppListToPref(newShowList)
        // 5. 后台：添加占位符
        addAppPlaceholderTo(newShowList)

        // 6. 统一替换 showAppInfoList
        showAppInfoList = newShowList
    }

    private fun loadDefaultAppsInto(target: MutableList<AppInfo>, allApps: MutableList<AppInfo>) {
        for (packName in Utils.getDefaultShowApp(this)) {
            val appInfo = Utils.getAppInfoFromPackage(packName, allApps)
            if (appInfo != null) target.add(appInfo)
        }
    }

    private fun saveAppListToPref(list: MutableList<AppInfo>) {
        AppListStorage.save(this, list.map { it.package_name })
    }

    private fun addAppPlaceholderTo(list: MutableList<AppInfo>) {
        list.add(placeholderInfo)
    }
    private fun verifyInstalledApps() {
        Thread {
            // 后台加载所有已安装应用并更新 showAppInfoList
            refreshAppListAsync()
            runOnUiThread {
                appInfoAdapter.setContentList(showAppInfoList)
                LogUtil.i("end ,verifyInstalledApps")
            }
        }.start()
    }

    private fun createMismatchPlaceholder(): AppInfo {
        val mismatchPlaceholder = AppInfo()
        mismatchPlaceholder.package_name = "placeholder_mismatch"
        return mismatchPlaceholder
    }

    fun getNaviApps(appName: String): Boolean {
        return try {
            packageManager.getApplicationInfo(appName, PackageManager.GET_META_DATA)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            LogUtil.i("Exception = $e")
            false
        }
    }

    private fun setBtstatus() {
        // flag 0 : BT close   1 : BT NoConnected    2 : BT Connected
        val mBTStatus = Settings.System.getInt(getContentResolver(), "awell_bt_status", 0)
        LogUtil.d(" mBTStatus = $mBTStatus")
        if (mBTStatus == 0 || mBTStatus == 1) {
            mViewBinding.ivBtState.setImageResource(R.drawable.bt_no_connect)
            mViewBinding.tvBtState.text = getString(R.string.not_connected)
        } else if (mBTStatus == 2) {
            mViewBinding.ivBtState.setImageResource(R.drawable.bt_connect)
            mViewBinding.tvBtState.text = getString(R.string.connected)
        }
    }
}