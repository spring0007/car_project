package com.launcher.zy_ui09

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.provider.Settings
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
import com.awell.library.AwellTool
import com.awell.library.util.ClickUtils
import com.awell.library.util.LogUtil
import com.awell.utils.CommonData
import com.awell.utils.Utils
import com.awell.utils.Utils.startWallpaper
import com.launcher.zy_ui09.adapter.AppInofAdapter
import com.launcher.zy_ui09.adapter.AppPopAdapter
import com.launcher.zy_ui09.databinding.UiActivityBinding
import com.launcher.zy_ui09.utils.AppLauncher
import com.launcher.zy_ui09.utils.IconManager
import com.launcher.zy_ui09.utils.SpacingItemDecoration
import com.launcher.zy_ui09.view.MusicWidget
import java.io.File
import kotlin.math.abs

/**
 * zy_ui09 主题桌面。
 *
 * 职责划分：
 * - 启动 / 销毁：媒体服务绑定、应用列表、广播、定位
 * - 数据：可见应用列表（[AppListStorage] 持久化）+ 全量应用列表（弹窗选择）
 * - UI：图标列表、电台卡片、音乐控件、GPS 速度、长按换壁纸
 */
class UIActivity : Activity(), View.OnClickListener {

    companion object {
        private const val MSG_UPDATE_SPEED = 1
        private const val MSG_CLEAR_SPEED = 2

        /** 车机 MCU 上报的速度单位（0=KM/h，1=mph） */
        private const val BIN_DATA_SPEED_UNIT = 0x84
        private const val SPEED_UNIT_KMH = 0
        private const val SPEED_UNIT_MPH = 1
        private const val TEXT_KMH = "KM/h"
        private const val TEXT_MPH = "mph"

        /** GPS 上报间隔最坏可达 2~5 秒，3 秒超时是安全网，避免正常行驶时速度每 2 秒跳 0 */
        private const val SPEED_TIMEOUT_MS = 3_000L
        private const val ACC_ON_SPEED_RESET_DELAY_MS = 3_000L
        private const val KMH_TO_MPH = 1.6093

        private const val NO_MUSIC_LIST = "NO_MUSIC_LIST"

        private const val ACTION_BACKCAR_ON = "awellauto.backcar.on"
        private const val ACTION_360_FULLSCREEN = "com.awell.360floatview.fullscreen"
        private const val EXTRA_ZLINK_STATUS = "status"
        private const val EXTRA_ZLINK_PHONE_MODE = "phoneMode"
        private const val KEY_FREEFORM_APP_PACKAGE = "freeform_app_package_name"
        private const val KEY_LAUNCHER_IDLE = "freeform_launcher_idle"
        private const val PKG_360_FULLSCREEN = "cn.cardoor.zt360"

        private const val PKG_NAVIGATION = "com.awell.navigation"
        private const val PKG_LOCAL_MUSIC = "com.awell.localmusic"
        private const val PKG_CAR_SETTING = "com.awell.carsetting"
        private const val PKG_RADIO = "com.awell.radio"
        private const val PKG_BLUETOOTH = "com.awell.bluetooth"
        private const val ACTIVITY_BLUETOOTH = "com.awell.bluetooth.MainActivity"
        private const val EXTRA_BT_PREFERENCE_KEY = "bt_preference_key"
        private const val PLUGIN_PACKAGE_NAME = "com.launcher.zy_ui09"
    }

    private lateinit var binding: UiActivityBinding
    private lateinit var mediaControl: AwellMediaControl
    private lateinit var musicWidget: MusicWidget
    private lateinit var locationManager: LocationManager
    private lateinit var appInfoAdapter: AppInofAdapter
    private lateinit var placeholderInfo: AppInfo

    /** 当前展示在图标列表中的应用（末尾固定为「添加应用」占位项） */
    private var showAppInfoList: MutableList<AppInfo> = ArrayList()

    /** 全量应用弹窗；未展示时为 null */
    private var popupWindow: PopupWindow? = null

    private val longPressHandler = Handler(Looper.getMainLooper())
    private val viewConfiguration by lazy { ViewConfiguration.get(this) }
    private var longPressRunnable: Runnable? = null

    private var isResumed = false
    private var isAccOff = false

    private var startX = 0f
    private var startY = 0f
    private var isEventConsumedByChild = false
    private var isLongPressPossible = false

    @RequiresPermission(
        allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION]
    )
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = UiActivityBinding.inflate(layoutInflater)
        setContentView(binding.root)
        LogUtil.setIsDebuggable()

        // IconManager 需要在列表开始绑定图标之前初始化，否则会回退到系统图标
        IconManager.initialize(this)

        initMedia()
        initAppList()
        initClickListeners()
        updateSpeedUnitText()
        startSpeedTracking()
        registerBroadcasts()

        setupAppsCustomize()
    }

    override fun onResume() {
        super.onResume()
        LogUtil.i("onResume")
        isResumed = true
        refreshVisibleApps()
    }

    override fun onPause() {
        super.onPause()
        LogUtil.i("onPause")
        isResumed = false
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        AppsCustomizeControl.hideApps()
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        AppsCustomizeControl.hideApps()
    }

    override fun onDestroy() {
        super.onDestroy()

        stopSpeedTracking()
        try {
            unregisterReceiver(receiver)
        } catch (e: IllegalArgumentException) {
            LogUtil.e("onDestroy: unregisterReceiver error=>${e.message}")
        }
        AppsCustomizeControl.setActivity(null)
        cancelLongPressDetection()
        AppsCustomizeControl.hideApps()
        try {
            mediaControl.unBindDataService(this)
        } catch (e: Exception) {
            LogUtil.e("onDestroy: unBindDataService error=>${e.message}")
        }
    }

    // ---------------------------------------------------------------------
    // 初始化
    // ---------------------------------------------------------------------

    private fun setupAppsCustomize() {
        AppsCustomizeControl.setActivity(this)
        AppsCustomizeControl.setPluginThemeMode(
            AppsCustomizeConfig.Builder()
                .setIconSize(resources.getDimensionPixelSize(R.dimen.app_icon_size))
                .setIconTextPadding(resources.getDimensionPixelSize(R.dimen.text_padding))
                .setThemeMode(0xff)
                .setRefresh(false)
                .setIconMap(IconManager.getPackageIconMap())
                .setPluginPackageName(PLUGIN_PACKAGE_NAME)
                .setAutoHeightGap(true)
                .setAutoWidthGap(true)
                .setStatusBarPadding(false)
                .setPluginOtherBgName("ic_other_app3")
                .build()
        )
    }

    /**
     * 绑定媒体服务，并把音乐控件接到媒体回调上。
     */
    private fun initMedia() {
        mediaControl = AwellMediaControl()
        mediaControl.bindDataService(this)
        mediaControl.updateMusicView = mediaImpl

        musicWidget = binding.layoutMusicWidget.root
        musicWidget.setMediaLibrary(mediaControl)
        musicWidget.bindViews(this)
        musicWidget.refreshPlaybackState()

        mediaControl.refreshCurrentMediaState()
    }

    private fun initAppList() {
        placeholderInfo = createAddPlaceholder()
        appInfoAdapter = AppInofAdapter(this, showAppInfoList, showPopupI, addSelectAppCallback)

        binding.rvAppsList.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.rvAppsList.adapter = appInfoAdapter
        binding.rvAppsList.addItemDecoration(
            SpacingItemDecoration(
                horizontalSpacing = resources.getDimensionPixelSize(R.dimen.space_item)
            )
        )

        Thread {
            loadVisibleApps()
            runOnUiThread { appInfoAdapter.setContentList(showAppInfoList) }
        }.start()
    }

    private fun initClickListeners() {
        binding.homeAppNavigation.setOnClickListener { AppLauncher.launch(this, PKG_NAVIGATION) }
        binding.homeAppMusic.setOnClickListener { AppLauncher.launch(this, PKG_LOCAL_MUSIC) }
        binding.homeAppSetting.setOnClickListener { AppLauncher.launch(this, PKG_CAR_SETTING) }
        binding.homeAppPhone.setOnClickListener { openBluetooth() }
        binding.hostApps.setOnClickListener {
            AppsCustomizeControl.showApps(findViewById<ViewGroup>(android.R.id.content))
        }

        binding.layoutRadioLayout.layoutRadioLayout.setOnClickListener(this)
        binding.layoutRadioLayout.ivRadioNext.setOnClickListener(this)
        binding.layoutRadioLayout.ivRadioPre.setOnClickListener(this)
        binding.layoutRadioLayout.tvRadioAmFm.setOnClickListener(this)
    }

    private fun openBluetooth() {
        startActivity(
            Intent().apply {
                action = PKG_BLUETOOTH
                setClassName(PKG_BLUETOOTH, ACTIVITY_BLUETOOTH)
                putExtra(EXTRA_BT_PREFERENCE_KEY, 0)
            }
        )
    }

    // ---------------------------------------------------------------------
    // 点击事件
    // ---------------------------------------------------------------------

    override fun onClick(v: View) {
        when (v.id) {
            R.id.iv_radio_next -> sendRadioCommand(AwellTool.RADIO.NEXT)
            R.id.iv_radio_pre -> sendRadioCommand(AwellTool.RADIO.PREVIOUS)
            R.id.tv_radio_am_fm -> mediaControl.sendStrToHost(AwellTool.RADIO.SET_FMAM)
            R.id.layout_radio_layout -> AppLauncher.launch(this, PKG_RADIO)
        }
    }

    private fun sendRadioCommand(command: String) {
        if (ClickUtils.isFastClick()) return
        mediaControl.sendStrToHost(command)
    }

    // ---------------------------------------------------------------------
    // 应用列表
    // ---------------------------------------------------------------------

    /**
     * 应用列表数据源（后台线程调用）。
     *
     * 读取已保存的包名 -> 映射为 AppInfo -> 空列表时补默认应用 -> 回写存储 -> 末尾追加占位项。
     */
    private fun loadVisibleApps() {
        val installedApps = Utils.getAllAppInfo(this, false)
        val visibleApps = AppListStorage.load(this)
            .mapNotNull { packageName -> Utils.getAppInfoFromPackage(packageName, installedApps) }
            .toMutableList()

        if (visibleApps.isEmpty()) {
            addDefaultApps(visibleApps, installedApps)
        }

        AppListStorage.save(this, visibleApps.map { it.package_name })
        visibleApps.add(placeholderInfo)
        showAppInfoList = visibleApps
    }

    private fun addDefaultApps(target: MutableList<AppInfo>, installedApps: List<AppInfo>) {
        Utils.getDefaultShowApp(this).mapNotNullTo(target) { packageName ->
            Utils.getAppInfoFromPackage(packageName, installedApps)
        }
    }

    /**
     * onResume 时重新扫描已安装应用，卸载的应用不再占用列表位。
     */
    private fun refreshVisibleApps() {
        if (showAppInfoList.isEmpty()) return

        Thread {
            loadVisibleApps()
            runOnUiThread {
                appInfoAdapter.setContentList(showAppInfoList)
                LogUtil.i("refreshVisibleApps finished")
            }
        }.start()
    }

    private fun createAddPlaceholder(): AppInfo = AppInfo().apply {
        package_name = AppInofAdapter.PLACEHOLDER_PACKAGE_NAME
    }

    private fun removeAppFromList(packageName: String) {
        showAppInfoList.removeAll { it.package_name == packageName }
        AppListStorage.removeItem(this, packageName)
        appInfoAdapter.setContentList(showAppInfoList)
    }

    private val addSelectAppCallback: AddSelectAppCallback = object : AddSelectAppCallback {
        override fun addAppInfo(appInfo: AppInfo) {
            if (showAppInfoList.any { it.package_name == appInfo.package_name }) {
                hidePopup()
                return
            }

            showAppInfoList.remove(placeholderInfo)
            showAppInfoList.add(appInfo)
            showAppInfoList.add(placeholderInfo)
            appInfoAdapter.setContentList(showAppInfoList)
            AppListStorage.addItem(this@UIActivity, appInfo.package_name)
            hidePopup()
        }

        override fun removeAppInfo(packageName: String) {
            removeAppFromList(packageName)
        }
    }

    // ---------------------------------------------------------------------
    // 全量应用弹窗
    // ---------------------------------------------------------------------

    private val showPopupI: ShowPopupI = object : ShowPopupI {
        override fun showPopup() {
            showPopupAllApp()
        }

        override fun hidePopup() {
            this@UIActivity.hidePopup()
        }
    }

    private fun hidePopup() {
        popupWindow?.dismiss()
        popupWindow = null
    }

    private fun showPopupAllApp() {
        val view = LayoutInflater.from(this).inflate(R.layout.layout_allapp, null)
        val popup = PopupWindow(
            view,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            true
        ).apply {
            isOutsideTouchable = true
            windowLayoutType = TYPE_APPLICATION_OVERLAY
        }
        view.setOnClickListener { popup.dismiss() }

        val allApps = Utils.getAllAppInfo(this, false)
        val recyclerView = view.findViewById<RecyclerView>(R.id.rv_pop_allapp)
        recyclerView.layoutManager = GridLayoutManager(this, 2).apply {
            orientation = RecyclerView.HORIZONTAL
        }
        recyclerView.addItemDecoration(
            SpacingItemDecoration(verticalSpacing = (20 * resources.displayMetrics.density).toInt())
        )
        recyclerView.adapter = AppPopAdapter(this, allApps, addSelectAppCallback)

        popup.showAtLocation(binding.root, Gravity.CENTER, 0, 0)
        popupWindow = popup
    }

    // ---------------------------------------------------------------------
    // 广播
    // ---------------------------------------------------------------------

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private fun registerBroadcasts() {
        val filter = IntentFilter().apply {
            addAction(CommonData.ACTION_ACC_ON)
            addAction(CommonData.ACTION_ACC_OFF)
            addAction(CommonData.ACTION_ZLINK)
            addAction(CommonData.ACTION_SHOW_ALL_APP)
            addAction(CommonData.ACTION_SPEED_UNIT_CHANGE)
            addAction(ACTION_BACKCAR_ON)
            addAction(ACTION_360_FULLSCREEN)
        }
        registerSafely(filter)

        val packageFilter = IntentFilter(Intent.ACTION_PACKAGE_REMOVED).apply {
            addDataScheme("package")
        }
        registerSafely(packageFilter)
    }

    private fun registerSafely(filter: IntentFilter) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(receiver, filter, RECEIVER_EXPORTED)
        } else {
            registerReceiver(receiver, filter)
        }
    }

    private val receiver: BroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (!isResumed) {
                LogUtil.i("onReceive ignored: activity is not resumed")
                return
            }
            val action = intent?.action ?: return
            LogUtil.i("action=$action")

            when (action) {
                CommonData.ACTION_ACC_ON ->
                    binding.tvGpsSpeed.postDelayed({ isAccOff = false }, ACC_ON_SPEED_RESET_DELAY_MS)

                CommonData.ACTION_ACC_OFF -> isAccOff = true

                CommonData.ACTION_ZLINK -> handleZlinkIntent(intent)

                CommonData.ACTION_SHOW_ALL_APP -> {
                    Settings.System.putString(contentResolver, KEY_LAUNCHER_IDLE, "0")
                    AppsCustomizeControl.showApps(findViewById<ViewGroup>(android.R.id.content))
                }

                CommonData.ACTION_SPEED_UNIT_CHANGE -> updateSpeedUnitText()

                ACTION_360_FULLSCREEN, ACTION_BACKCAR_ON -> dismissPopupForFullscreenApp()

                Intent.ACTION_PACKAGE_REMOVED -> handlePackageRemoved(intent)
            }
        }

        private fun handleZlinkIntent(intent: Intent) {
            val zlinkStatus = intent.getStringExtra(EXTRA_ZLINK_STATUS) ?: return
            val phoneMode = intent.getStringExtra(EXTRA_ZLINK_PHONE_MODE)

            if (mediaControl.getCurrentPkgName() == CommonData.ACTION_ZLINK) {
                if (zlinkStatus == "REFRESH_JEPG") {
                    updateCarplayImageAlbum()
                }
                musicWidget.setCarPlayData(zlinkStatus, phoneMode)
            }
        }

        private fun updateCarplayImageAlbum() {
            val imageFile = File(Environment.getExternalStorageDirectory(), "cp.jpg")
            val bundle = Bundle().apply {
                putString(AwellTool.STATUS_ACCEPT, MusicWidget.OTHER_MUSIC_PLAY_IMAGE)
                putString(AwellTool.VALUE_M4, imageFile.absolutePath)
            }
            mediaControl.sendBundleToInternal(bundle)
        }

        private fun dismissPopupForFullscreenApp() {
            val freeformPackage =
                Settings.System.getString(contentResolver, KEY_FREEFORM_APP_PACKAGE)
            if (freeformPackage == PKG_360_FULLSCREEN) {
                hidePopup()
            }
        }

        private fun handlePackageRemoved(intent: Intent) {
            if (intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)) return
            val packageName = intent.dataString?.removePrefix("package:") ?: return
            removeAppFromList(packageName)
        }
    }

    // ---------------------------------------------------------------------
    // GPS 速度
    // ---------------------------------------------------------------------

    @RequiresPermission(
        allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION]
    )
    private fun startSpeedTracking() {
        locationManager = getSystemService(LOCATION_SERVICE) as LocationManager
        locationManager.requestLocationUpdates(
            LocationManager.GPS_PROVIDER,
            CommonData.MEMENTINE,
            CommonData.MAXINSTANCES,
            locationListener,
            Looper.getMainLooper()
        )
    }

    private fun stopSpeedTracking() {
        try {
            locationManager.removeUpdates(locationListener)
        } catch (e: Exception) {
            LogUtil.e("stopSpeedTracking error=>${e.message}")
        }
    }

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            if (!location.hasSpeed()) return

            val speedKm = location.speed * 3.6
            val speedMph = speedKm / KMH_TO_MPH
            speedHandler.sendMessage(
                speedHandler.obtainMessage(MSG_UPDATE_SPEED, speedKm.toInt(), speedMph.toInt())
            )
        }

        override fun onProviderDisabled(provider: String) = Unit
        override fun onProviderEnabled(provider: String) = Unit
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    }

    private val speedHandler: Handler by lazy {
        object : Handler(Looper.getMainLooper()) {
            override fun handleMessage(msg: Message) {
                when (msg.what) {
                    MSG_UPDATE_SPEED -> onSpeedReceived(msg.arg1, msg.arg2)
                    MSG_CLEAR_SPEED -> binding.tvGpsSpeed.text = "0"
                }
            }
        }
    }

    @SuppressLint("SetTextI18n")
    private fun onSpeedReceived(speedKm: Int, speedMph: Int) {
        if (isAccOff) return

        val unit = readSpeedUnit()
        if (unit != SPEED_UNIT_KMH && unit != SPEED_UNIT_MPH) return

        binding.tvGpsSpeed.text = (if (unit == SPEED_UNIT_KMH) speedKm else speedMph).toString()
        binding.tvGpsSpeedUnit.text = if (unit == SPEED_UNIT_KMH) TEXT_KMH else TEXT_MPH

        speedHandler.removeMessages(MSG_CLEAR_SPEED)
        speedHandler.sendEmptyMessageDelayed(MSG_CLEAR_SPEED, SPEED_TIMEOUT_MS)
    }

    @SuppressLint("SetTextI18n")
    private fun updateSpeedUnitText() {
        when (readSpeedUnit()) {
            SPEED_UNIT_KMH -> binding.tvGpsSpeedUnit.text = TEXT_KMH
            SPEED_UNIT_MPH -> binding.tvGpsSpeedUnit.text = TEXT_MPH
        }
    }

    private fun readSpeedUnit(): Int {
        val unit = ByteArray(1)
        CommonData.readDataToMeta(unit, BIN_DATA_SPEED_UNIT)
        return unit[0].toInt()
    }

    // ---------------------------------------------------------------------
    // 媒体回调
    // ---------------------------------------------------------------------

    private val mediaImpl: AwellMediaControl.UpdateMediaDataToView = object :
        AwellMediaControl.UpdateMediaDataToView {

        override fun updateViewMusicPlay(
            bundle: Bundle,
            pkg: String,
            command: String,
            mediaType: Int,
            currentMedia: Int
        ) {
            if (pkg != PKG_LOCAL_MUSIC) return
            runOnUiThread { musicWidget.switchMediaController(command) }
        }

        override fun updateViewPlayStatus(bundle: Bundle, status: Boolean, type: Int) {
            if (type != MusicWidget.MUSIC) return
            runOnUiThread { musicWidget.setCurMusicState(status, type) }
        }

        @SuppressLint("UseKtx")
        override fun updateViewMusicPlayImage(bundle: Bundle) {
            val uriStr = bundle.getString(AwellTool.VALUE_M1, null)
            val uri = uriStr?.let { Uri.parse(it).takeIf { uri -> uri.scheme != null } }
            runOnUiThread { musicWidget.loadAlbumArtByUri(uri) }
        }

        override fun updateViewPlayInfo(
            bundle: Bundle,
            songName: String,
            singerName: String,
            album: String,
            type: Int
        ) {
            runOnUiThread {
                if (isNoMusicList(songName, singerName, album)) {
                    musicWidget.setMusicNameTextView(
                        getString(R.string.click_play_music),
                        MusicWidget.MUSIC
                    )
                } else {
                    musicWidget.setMusicNameTextView(songName, type)
                }
            }
        }

        override fun updateViewPlayTime(
            bundle: Bundle,
            currentTime: Long,
            totalTime: Long,
            type: Int
        ) {
            // 当前主题不展示播放进度
        }

        override fun updateViewRadioFreq(
            bundle: Bundle,
            fmOrAm: String,
            freq: String,
            unit: String
        ) {
            runOnUiThread {
                binding.layoutRadioLayout.tvRadioFreq.text = freq
                binding.layoutRadioLayout.tvRadioAmFm.text = fmOrAm
                binding.layoutRadioLayout.tvRadioFreqUnit.text = unit
            }
        }

        override fun handleOriginBundle(bundle: Bundle) {
            // 当前主题只消费上面几个回调
        }
    }

    private fun isNoMusicList(songName: String, singerName: String, album: String): Boolean =
        songName == NO_MUSIC_LIST && singerName == NO_MUSIC_LIST && album == NO_MUSIC_LIST

    // ---------------------------------------------------------------------
    // 长按换壁纸
    // ---------------------------------------------------------------------

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        // 先让子 View 处理事件
        val consumed = super.dispatchTouchEvent(ev)

        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                isEventConsumedByChild = false
                isLongPressPossible = true
                startX = ev.rawX
                startY = ev.rawY
                startLongPressDetection()
            }

            MotionEvent.ACTION_MOVE -> {
                val movedX = abs(ev.rawX - startX)
                val movedY = abs(ev.rawY - startY)
                val touchSlop = viewConfiguration.scaledTouchSlop.toFloat()
                if (movedX > touchSlop || movedY > touchSlop) {
                    cancelLongPressDetection()
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> cancelLongPressDetection()
        }

        if (ev.actionMasked == MotionEvent.ACTION_DOWN) {
            isEventConsumedByChild = consumed
        }
        return consumed
    }

    private fun startLongPressDetection() {
        cancelLongPressDetection()
        val runnable = Runnable {
            // 只有事件没有被消费且未发生移动时，才认为是长按
            if (!isEventConsumedByChild && isLongPressPossible) {
                startWallpaper()
            }
        }
        longPressRunnable = runnable
        longPressHandler.postDelayed(runnable, ViewConfiguration.getLongPressTimeout().toLong())
    }

    private fun cancelLongPressDetection() {
        longPressRunnable?.let { longPressHandler.removeCallbacks(it) }
        longPressRunnable = null
    }
}
