package com.launcher.sy_ui01;

import static com.awell.utils.Utils.startWallpaper;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.PopupWindow;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.awell.addapp.AddSelectAppCallback;
import com.awell.addapp.AppInfo;
import com.awell.addapp.AppListStorage;
import com.awell.addapp.ShowPopupI;
import com.awell.control.AppsCustomizeConfig;
import com.awell.control.AppsCustomizeControl;
import com.awell.control.AwellMediaControl;
import com.awell.library.AwellTool;
import com.awell.library.util.LogUtil;
import com.awell.library.util.WeatherHelper;
import com.awell.splitwindow.SplitManager;
import com.awell.splitwindow.splitswitcher.TransparentListener;
import com.awell.splitwindow.splitwindow.SplitTextureView;
import com.awell.utils.CommonData;
import com.awell.utils.SpeedSimulator;
import com.awell.utils.Utils;
import com.launcher.sy_ui01.utils.IconManager;
import com.launcher.sy_ui01.adapter.AppInofAdapter;
import com.launcher.sy_ui01.adapter.AppPopAdapter;
import com.launcher.sy_ui01.databinding.ActivityMainBinding;
import com.launcher.sy_ui01.databinding.MusicWidgetBinding;
import com.launcher.sy_ui01.utils.WeatherIconLoader;
import com.launcher.sy_ui01.view.MusicWidget;

import org.jetbrains.annotations.NotNull;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;


public class MainActivity extends Activity implements View.OnClickListener {

    private static final int MSG_UPDATE_SPEED = 1;
    private static final int MSG_CLEAR_SPEED = 2;
    private static final int MSG_START_SPEED = 3;

    private static final int REQUEST_LOCATION_PERMISSION = 0x10;
	private static final int PERMISSION_REQUEST_CODE = 100;

    /** 车机元数据中“速度单位”的偏移量 */
    private static final int META_SPEED_UNIT = 0x84;
    private static final int SPEED_UNIT_MPH = 1;

    /** GPS 上报间隔可能达到 2~5 秒，超过 3 秒没有新数据才清零 */
    private static final long SPEED_CLEAR_DELAY_MS = 3000L;
    private static final long SPEED_START_DELAY_MS = 1000L;
    private static final long ACC_RESUME_DELAY_MS = 8000L;
    private static final int LONG_PRESS = 0x03;
    private static final int POWER = 0x01;
    private ActivityMainBinding binding;
    private MusicWidget musicWidget;
    private AwellMediaControl mediaControl;
    private View contentView;
    private Boolean isWeatherTimerRunning = false;
    private LocationManager mLocationManager;
    private LocationListener mLocationListener;

    /** ACC 关闭标志：为 true 时忽略 GPS 上报的速度 */
    private boolean accOff;

    private AppInofAdapter appInfoAdapter;
    private volatile List<AppInfo> allAppInfoList = new ArrayList<>();
    private List<AppInfo> showAppInfoList = new ArrayList<>();
    private AppInfo placeholderInfo;
    /** 防止 onResume / 安装卸载广播触发重入刷新 */
    private final AtomicBoolean appListRefreshing = new AtomicBoolean(false);

    private PopupWindow popupWindow;
    private boolean receiversRegistered;

    private boolean isEventConsumedByChild = false;
    private boolean isLongPressPossible = false;
    private float startX = 0f;
    private float startY = 0f;
    private ViewConfiguration viewConfiguration;
    private Runnable longPressRunnable;
    private AudioManager mAudioManager;
    private ImageView[] iv_weeks;
    private TextView[] tv_weeks;
    public static final String FREEFORM_PKG_PROP = "persist.sys.lz.default_freeform_pkg";
    public static final String FREEFORM_DEFAULT_PKG = "com.awell.localmusic";
    @SuppressLint("HandlerLeak")
    private final Handler mHandler = new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(@NonNull Message msg) {
            switch (msg.what) {
                case MSG_START_SPEED:
                    startSpeedUpdates();
                    break;
                case MSG_UPDATE_SPEED:
                    updateSpeed(msg.arg1, msg.arg2, (Integer) msg.obj);
                    break;
                case MSG_CLEAR_SPEED:
                    clearSpeed();
                    break;
                default:
                    break;
            }
        }
    };

    private Runnable  weatherRefreshRunnable = new Runnable() {
        @Override
        public void run() {
            loadWeatherData();
            mHandler.postDelayed(this, (60 * 1000));
        }
    };


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        contentView = binding.getRoot();
        setContentView(contentView);
        Utils.setThemes(this,1,1);

        iv_weeks = new ImageView[]{ binding.ivWeatherIcon,binding.ivWeatherWeek1Icon, binding.ivWeatherWeek2Icon, binding.ivWeatherWeek3Icon, binding.ivWeatherWeek4Icon};
        tv_weeks = new TextView[]{ binding.weatherTodayWeek,binding.weatherWeek1, binding.weatherWeek2, binding.weatherWeek3, binding.weatherWeek4};

        mAudioManager = (AudioManager) getSystemService(AUDIO_SERVICE);
        mediaControl = new AwellMediaControl();
        mediaControl.bindDataService(this);
        mediaControl.setUpdateMusicView(mediaImpl);

        MusicWidgetBinding musicWidgetBinding = binding.layoutMusicWidget;
        musicWidget = musicWidgetBinding.layoutMusicWidget;
        musicWidget.setMediaLibrary(mediaControl);
        musicWidget.setActivity(this, musicWidget);
        mediaControl.refreshCurrentMediaState();

        viewConfiguration = ViewConfiguration.get(this);
        // 先初始化应用列表（占位符），再注册广播，避免广播先到导致空数据
        initAddAppView();
        initWindow();
        initReceiver();
        initLocationListener();

        if (hasLocationPermission() || SpeedSimulator.isSimEnabled()) {
            mHandler.removeMessages(MSG_START_SPEED);
            mHandler.sendEmptyMessageDelayed(MSG_START_SPEED, SPEED_START_DELAY_MS);
        }
        updateSpeedUnitText();
        configureAppDrawer();
        binding.getRoot().postDelayed(this::checkAndRequestPermission, 50);
    }

    private void initWindow() {
        //mSplitWindow = findViewById(R.id.split_window);
        SplitManager.getInstance().init(this,1,true);
        SplitManager.getInstance().setSplitSwitcherListener(new TransparentListener(this));
        SplitManager.getInstance().setSplitWindow(binding.splitWindow , binding.splitWindow);
        //mSplitFullWindow = findViewById(R.id.split_full);
        binding.splitFull.setRadius(0);
    }

    /**
     * 配置宿主提供的“全部应用”抽屉
     */
    private void configureAppDrawer() {
        int iconSize = getResources().getDimensionPixelSize(R.dimen.icon_size);
        int cellHeight = getResources().getDimensionPixelSize(R.dimen.cell_height);
        int textPadding = getResources().getDimensionPixelSize(R.dimen.text_padding);

        AppsCustomizeControl.INSTANCE.setActivity(this);
        AppsCustomizeConfig config = new AppsCustomizeConfig.Builder()
                .setThemeMode(0xff)
                .setIconMap(IconManager.getPackageIconMap())
                .setPluginPackageName("com.launcher.sy_ui01")
                .setRefresh(false)
                .setAutoWidthGap(true)
                .setAutoHeightGap(true)
                .setStatusBarPadding(false)
                .setIconTextPadding(textPadding)
                .setCellHeightDp(cellHeight)
                .setIndicatorPanel(1)
                .setPluginOtherBgName("ic_other_square")
                .setIconSize(iconSize).build();
        AppsCustomizeControl.INSTANCE.setPluginThemeMode(config);
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void initLocationListener() {
        mLocationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        mLocationListener = new LocationListener() {
            @Override
            public void onStatusChanged(String provider, int status, Bundle extras) {
            }

            @Override
            public void onProviderEnabled(String provider) {
            }

            @Override
            public void onProviderDisabled(String provider) {
            }

            @Override
            public void onLocationChanged(Location location) {
                if (location == null || !location.hasSpeed()) {
                    return;
                }
                int speedKmh = (int) (location.getSpeed() * 3.6f);
                int speedMph = (int) (speedKmh / 1.6093f);
                int bearing = 0;
                if (location.hasBearing() && location.hasSpeed() && location.getSpeed() > 1.0f) {
                    bearing = (int) location.getBearing();
                }
                mHandler.obtainMessage(MSG_UPDATE_SPEED, speedKmh, speedMph , bearing).sendToTarget();
            }
        };
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
	        if(grantResults.length > 0  && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
				if(requestCode == REQUEST_LOCATION_PERMISSION){
	            mHandler.removeMessages(MSG_START_SPEED);
	            mHandler.sendEmptyMessageDelayed(MSG_START_SPEED, SPEED_START_DELAY_MS);
	        }else if (requestCode == PERMISSION_REQUEST_CODE) {
	                loadWeatherData();
	        }
		}
    }

    /**
     * 开始接收 GPS 速度上报
     */
    @SuppressLint("MissingPermission")
    private void startSpeedUpdates() {
        // 调试模拟车速：仅 debug 构建且打开模拟开关时生效，原 GPS 逻辑保持不变
        if (SpeedSimulator.isSimEnabled()) {
            if (mLocationListener == null) {
                LogUtil.e("startSpeedUpdates: LocationListener is null");
                return;
            }
            SpeedSimulator.requestLocationUpdates(this, mHandler.getLooper(), mLocationListener);
            return;
        }
        if (mLocationManager == null || mLocationListener == null) {
            LogUtil.e("startSpeedUpdates: LocationManager is null");
            return;
        }
        if (!hasLocationPermission()) {
            LogUtil.e("startSpeedUpdates: location permission not granted");
            return;
        }
        mLocationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER,
                CommonData.MEMENTINE, CommonData.MAXINSTANCES,
                mLocationListener, mHandler.getLooper());
    }

    /**
     * 刷新车速显示（同时校正单位，避免单位切换广播丢失后显示错误）
     */
    private void updateSpeed(int speedKmh, int speedMph,int bearing) {
        if (binding == null || accOff) {
            return;
        }
        boolean mileUnit = isMileUnit();
        binding.carSpeedTv.setText(String.valueOf(mileUnit ? speedMph : speedKmh));
        binding.carSpeedUnitTv.setText(unitLabel(mileUnit));
        binding.ivCompassHand.setRotation(bearing);

        mHandler.removeMessages(MSG_CLEAR_SPEED);
        mHandler.sendEmptyMessageDelayed(MSG_CLEAR_SPEED, SPEED_CLEAR_DELAY_MS);
    }

    private void clearSpeed() {
        if (binding != null) {
            binding.carSpeedTv.setText("0");
            binding.ivCompassHand.setRotation(0);
        }
    }

    private boolean isMileUnit() {
        byte[] unit = new byte[1];
        CommonData.readDataToMeta(unit, META_SPEED_UNIT);
        return unit[0] == SPEED_UNIT_MPH;
    }

    private String unitLabel(boolean mileUnit) {
        return getString(mileUnit ? R.string.speed_unit_mph : R.string.speed_unit_kmh);
    }

    private void updateSpeedUnitText() {
        if (binding == null) {
            return;
        }
        binding.carSpeedUnitTv.setText(unitLabel(isMileUnit()));
    }

    private void initReceiver() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(CommonData.ACTION_ACC_ON);
        filter.addAction(CommonData.ACTION_ACC_OFF);
        filter.addAction(CommonData.ACTION_SHOW_ALL_APP);
        filter.addAction(CommonData.ACTION_SPEED_UNIT_CHANGE);
        filter.addAction(CommonData.ACTION_TOP_SESSION_CHANGE);
        registerReceiverCompat(mainReceiver, filter);

        // 包名相关广播必须单独使用带 data scheme 的 filter：
        // 同一 filter 中一旦声明了 scheme，无 data 的广播（ACC、切单位等）将无法匹配
        IntentFilter packageFilter = new IntentFilter();
        packageFilter.addAction(Intent.ACTION_PACKAGE_ADDED);
        packageFilter.addAction(Intent.ACTION_PACKAGE_REMOVED);
        packageFilter.addDataScheme("package");
        registerReceiverCompat(packageReceiver, packageFilter);

        receiversRegistered = true;
    }

    private void registerReceiverCompat(BroadcastReceiver receiver, IntentFilter filter) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(receiver, filter);
        }
    }

    private final BroadcastReceiver mainReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (action == null) {
                return;
            }
            LogUtil.i("mainReceiver:" + action);
            switch (action) {
                case CommonData.ACTION_ACC_ON:
                    mHandler.postDelayed(() -> accOff = false, ACC_RESUME_DELAY_MS);
                    break;
                case CommonData.ACTION_ACC_OFF:
                    accOff = true;
                    break;
                case CommonData.ACTION_SHOW_ALL_APP:
                    showAllApps();
                    break;
                case CommonData.ACTION_SPEED_UNIT_CHANGE:
                    updateSpeedUnitText();
                    break;
                case CommonData.ACTION_TOP_SESSION_CHANGE:
                    LogUtil.d("top_session_package_change:" + intent.getStringExtra(CommonData.EXTRA_TOP_PACKAGE));
                    break;
                default:
                    break;
            }
        }
    };

    private final BroadcastReceiver packageReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            Uri data = intent.getData();
            if (data == null) {
                return;
            }
            String packageName = data.getSchemeSpecificPart();
            if (TextUtils.isEmpty(packageName)) {
                return;
            }
            String action = intent.getAction();
            // 应用被升级时系统也会发 REMOVED，忽略以免界面闪烁
            boolean replacing = intent.getBooleanExtra(Intent.EXTRA_REPLACING, false);
            if (Intent.ACTION_PACKAGE_REMOVED.equals(action)) {
                if (!replacing) {
                    onPackageRemoved(packageName);
                }
            } else if (Intent.ACTION_PACKAGE_ADDED.equals(action)) {
                refreshAppListAsync();
            }
        }
    };
	    private void loadWeatherData() {
        new Thread(() -> {
            WeatherHelper.WeatherInfo weatherInfo = WeatherHelper.getCurrentWeather(MainActivity.this);
            List<WeatherHelper.ForecastInfo> forecastInfo = WeatherHelper.getForecast(MainActivity.this);
            LogUtil.i("loadWeatherData: info=>" + weatherInfo);
            mHandler.post(() -> {
                if (binding == null || iv_weeks == null || tv_weeks == null) {
                    return;
                }
                if (weatherInfo != null) {
                    binding.tvWeatherTemp.setMaxLines(1);
                    binding.tvWeatherTemp.setText(String.format("%s°", weatherInfo.temperature));
                    binding.tvWeatherTemp.setVisibility(View.VISIBLE);
                    binding.tvWeatherTemperature.setVisibility(View.VISIBLE);
                    binding.tvWeatherTemperature.setText(String.format("%s-%s°", weatherInfo.tempMin, weatherInfo.tempMax));
                    //WeatherIconLoader.getWeatherIcon(binding.ivWeatherIcon, weatherInfo.condCode);
                    binding.tvWeatherCity.setVisibility(View.VISIBLE);
                    binding.ivWeatherCity.setVisibility(View.VISIBLE);
                    binding.weatherTodayWeek.setVisibility(View.VISIBLE);
                    binding.ivWeatherIcon.setVisibility(View.VISIBLE);
                    binding.tvWeatherInfo.setVisibility(View.GONE);
                    binding.tvWeatherCity.setText(weatherInfo.location);

                    setWeekToTextViews(forecastInfo);
                }else {
                    binding.tvWeatherInfo.setVisibility(View.VISIBLE);
                    binding.tvWeatherTemp.setVisibility(View.GONE);
                    binding.ivWeatherIcon.setVisibility(View.GONE);
                    //WeatherIconLoader.getWeatherIcon(binding.ivWeatherIcon, "999");
                    binding.tvWeatherTemperature.setVisibility(View.GONE);
                    binding.ivWeatherCity.setVisibility(View.GONE);
                    binding.tvWeatherCity.setVisibility(View.GONE);
                    binding.weatherTodayWeek.setVisibility(View.GONE);
                    for (int i = 1; i < iv_weeks.length; i++) {
                        iv_weeks[i].setVisibility(View.GONE);
                        tv_weeks[i].setVisibility(View.GONE);
                    }
                }
            });
        }).start();
    }

    private void setWeekToTextViews(List<WeatherHelper.ForecastInfo> forecastInfo) {
        SimpleDateFormat sdfToday = new SimpleDateFormat("EEEE", Locale.getDefault());
        SimpleDateFormat sdf = new SimpleDateFormat("EEE", Locale.getDefault());
        for (int i = 0; i < iv_weeks.length; i++){
            WeatherHelper.ForecastInfo forecast = forecastInfo.get(i);
            iv_weeks[i].setVisibility(View.VISIBLE);
            tv_weeks[i].setVisibility(View.VISIBLE);
            try {
                tv_weeks[i].setText(i == 0 ? sdfToday.format(new SimpleDateFormat("yyyy-MM-dd").parse(forecast.date)) :
                        sdf.format(new SimpleDateFormat("yyyy-MM-dd").parse(forecast.date)));
                WeatherIconLoader.getWeatherIcon(iv_weeks[i], forecast.condCode);
            } catch (java.text.ParseException e) {
               LogUtil.e("setWeekToTextViews: parse date error=>" + e.getMessage());
            }
            //LogUtil.i("setWeekToTextViews: forecast=>" + forecast.condCode +","+forecast.date + " i=>" + i);
        }
    }

	 private void checkAndRequestPermission() {
        if (ContextCompat.checkSelfPermission(this, "com.awell.weather.permission.READ_WEATHER")
                != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{"com.awell.weather.permission.READ_WEATHER"},
                    PERMISSION_REQUEST_CODE
            );
        } else {
            // 权限已授予，开始查询
            loadWeatherData();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        LogUtil.setLogSwitch();
        SplitManager.getInstance().onResume(true);
        openVolume();
        refreshAppListAsync();
		if (!isWeatherTimerRunning) {
            mHandler.postDelayed(weatherRefreshRunnable, 0);
            isWeatherTimerRunning = true;
        }
    }
	@Override
    protected void onPause() {
        super.onPause();
        mHandler.removeCallbacks(weatherRefreshRunnable);
        isWeatherTimerRunning = false;
    }

    private void initAddAppView() {
        placeholderInfo = createPlaceholder();
        appInfoAdapter = new AppInofAdapter(this, showAppInfoList, showPopupI, addSelectAppCallback,
                this::launchApp);
        binding.rv.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));

        // item 水平方向间距，首尾与容器的间距一致
        int horizontalSpacing = getResources().getDimensionPixelSize(R.dimen.space_item_offset);
        binding.rv.addItemDecoration(new RecyclerView.ItemDecoration() {
            @Override
            public void getItemOffsets(@NonNull Rect outRect, @NonNull View view,
                                       @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
                outRect.left = horizontalSpacing;
                outRect.right = horizontalSpacing;
            }
        });
        binding.rv.setAdapter(appInfoAdapter);
        refreshAppListAsync();
    }

    /**
     * 后台刷新应用列表；构建完成后统一切回主线程替换，避免并发修改集合
     */
    private void refreshAppListAsync() {
        if (!appListRefreshing.compareAndSet(false, true)) {
            return;
        }
        new Thread(() -> {
            List<AppInfo> installedApps;
            List<AppInfo> visibleApps;
            try {
                installedApps = Utils.getAllAppInfo(this, false);
                visibleApps = buildVisibleApps(installedApps);
            } catch (Exception e) {
                LogUtil.e("refreshAppListAsync failed: " + e.getMessage());
                appListRefreshing.set(false);
                return;
            }
            runOnUiThread(() -> applyAppList(installedApps, visibleApps));
        }, "ui26-app-list").start();
    }

    private List<AppInfo> buildVisibleApps(List<AppInfo> installedApps) {
        List<AppInfo> visibleApps = new ArrayList<>();
        for (String packageName : AppListStorage.load(this)) {
            AppInfo appInfo = Utils.getAppInfoFromPackage(packageName, installedApps);
            if (appInfo != null) {
                visibleApps.add(appInfo);
            }
        }
        if (visibleApps.isEmpty()) {
            for (String packageName : Utils.getDefaultShowApp(this)) {
                AppInfo appInfo = Utils.getAppInfoFromPackage(packageName, installedApps);
                if (appInfo != null) {
                    visibleApps.add(appInfo);
                }
            }
        }
        visibleApps.add(placeholderInfo);
        return visibleApps;
    }

    private void applyAppList(List<AppInfo> installedApps, List<AppInfo> visibleApps) {
        allAppInfoList = installedApps != null ? installedApps : new ArrayList<>();
        showAppInfoList = visibleApps != null ? visibleApps : new ArrayList<>();
        if (appInfoAdapter != null) {
            appInfoAdapter.setContentList(showAppInfoList);
        }
        appListRefreshing.set(false);
    }

    private final ShowPopupI showPopupI = new ShowPopupI() {
        @Override
        public void showPopup() {
            showPopupAllApps();
        }

        @Override
        public void hidePopup() {
            dismissPopup();
        }
    };

    private final AddSelectAppCallback addSelectAppCallback = new AddSelectAppCallback() {
        @Override
        public void addAppInfo(AppInfo appInfo) {
            if (appInfo == null || appInfo.package_name == null) {
                return;
            }
            if (containsPackage(showAppInfoList, appInfo.package_name)) {
                showPopupI.hidePopup();
                return;
            }
            showAppInfoList.remove(placeholderInfo);
            showAppInfoList.add(appInfo);
            showAppInfoList.add(placeholderInfo);
            if (appInfoAdapter != null) {
                appInfoAdapter.setContentList(showAppInfoList);
            }
            AppListStorage.addItem(MainActivity.this, appInfo.package_name);
            showPopupI.hidePopup();
        }

        @Override
        public void removeAppInfo(String packageName) {
            AppListStorage.removeItem(MainActivity.this, packageName);
            if (removeByPackage(showAppInfoList, packageName) && appInfoAdapter != null) {
                appInfoAdapter.setContentList(showAppInfoList);
            }
        }
    };

    private static boolean containsPackage(List<AppInfo> apps, String packageName) {
        for (AppInfo appInfo : apps) {
            if (appInfo != null && packageName.equals(appInfo.package_name)) {
                return true;
            }
        }
        return false;
    }

    private static boolean removeByPackage(List<AppInfo> apps, String packageName) {
        return apps.removeIf(appInfo -> appInfo != null && packageName.equals(appInfo.package_name));
    }

    /** 点击车机箭头：弹出全部应用，选中的应用设为自由窗口默认应用 */
    private final AddSelectAppCallback freeformSelectCallback = new AddSelectAppCallback() {
        @Override
        public void addAppInfo(AppInfo appInfo) {
            if (appInfo == null || TextUtils.isEmpty(appInfo.package_name)) {
                return;
            }
            setFreeformPackage(appInfo.package_name);
            dismissPopup();
        }

        @Override
        public void removeAppInfo(String packageName) {
        }
    };

    private void setFreeformPackage(String pkgName) {
        String oldPkgName = SystemProperties.get(FREEFORM_PKG_PROP ,FREEFORM_DEFAULT_PKG);
        if(!TextUtils.isEmpty(pkgName) && !pkgName.equals(oldPkgName)) {
            LogUtil.i("setFreeformPackage: " + pkgName);
            SplitManager.getInstance().setSplitPkgName(pkgName);
            SystemProperties.set(FREEFORM_PKG_PROP, pkgName);
        }
    }

    /**
     * 弹出“全部应用”选择框。
     * 必须使用 TYPE_APPLICATION_OVERLAY：普通 PopupWindow 是 Activity 的子窗口，
     * 会被裁剪在 Activity 窗口内，无法遮住状态栏。
     */
    private void showPopupAllApps() {
        showPopupAllApps(addSelectAppCallback);
    }

    private void showPopupAllApps(AddSelectAppCallback callback) {
        if (popupWindow != null && popupWindow.isShowing()) {
            return;
        }
        if (allAppInfoList.isEmpty()) {
            List<AppInfo> installedApps = Utils.getAllAppInfo(this, false);
            allAppInfoList = installedApps != null ? installedApps : new ArrayList<>();
        }

        View popupView = LayoutInflater.from(this).inflate(R.layout.layout_allapp, null);
        PopupWindow window = new PopupWindow(popupView,
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT, true);
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.setOutsideTouchable(true);
        window.setClippingEnabled(false);

        RecyclerView recyclerView = popupView.findViewById(R.id.rv_pop_allapp);
        int verticalSpacing = (int) (20 * getResources().getDisplayMetrics().density);
        recyclerView.addItemDecoration(new RecyclerView.ItemDecoration() {
            @Override
            public void getItemOffsets(@NonNull Rect outRect, @NonNull View view,
                                       @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
                outRect.top = verticalSpacing;
                outRect.bottom = verticalSpacing;
            }
        });
        recyclerView.setLayoutManager(new GridLayoutManager(this, 2, RecyclerView.HORIZONTAL, false));
        recyclerView.setAdapter(new AppPopAdapter(this, allAppInfoList, callback));

        popupView.setOnClickListener(v -> window.dismiss());
        window.setOnDismissListener(() -> {
            if (popupWindow == window) {
                popupWindow = null;
            }
        });

        popupWindow = window;
        window.showAtLocation(contentView, Gravity.CENTER, 0, 0);
    }

    private void dismissPopup() {
        if (popupWindow != null) {
            popupWindow.dismiss();
            popupWindow = null;
        }
    }

    private void showAllApps() {
        if (SplitManager.getInstance().mIsSpltWindowShowing) {
            //表示隐藏小窗口应用显示你的车速布局控件
            SplitManager.getInstance().hideTargetSplitWindow(binding.splitWindow);
        }
        AppsCustomizeControl.INSTANCE.showApps(findViewById(android.R.id.content));
    }

    @Override
    public void onBackPressed() {
        LogUtil.d("onBackPressed");
        if (popupWindow != null && popupWindow.isShowing()) {
            dismissPopup();
            return;
        }
        AppsCustomizeControl.INSTANCE.hideApps();
        //if (mSplitWindow != null) {
            //表示显示小窗口应用，覆盖在你的车速布局控件来进行显示
            SplitManager.getInstance().showTargetSplitWindow(binding.splitWindow);
       // }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        dismissPopup();
        AppsCustomizeControl.INSTANCE.hideApps();
    }

    @Override
    protected void onDestroy() {
        dismissPopup();
        AppsCustomizeControl.INSTANCE.setActivity(null);
        AppsCustomizeControl.INSTANCE.hideApps();
        if (receiversRegistered) {
            unregisterReceiver(mainReceiver);
            unregisterReceiver(packageReceiver);
            receiversRegistered = false;
        }
        stopSpeedUpdates();
        cancelLongPressDetection();
        mHandler.removeCallbacksAndMessages(null);
        if (mediaControl != null) {
            try {
                mediaControl.unBindDataService(this);
            } catch (Exception e) {
                LogUtil.e("unBindDataService failed: " + e.getMessage());
            }
        }
        binding = null;
        super.onDestroy();
    }

    private void stopSpeedUpdates() {
        // 清理调试模拟（未开启模拟时无操作）
        if (mLocationListener != null) {
            SpeedSimulator.removeUpdates(mLocationListener);
        }
        if (mLocationManager != null && mLocationListener != null) {
            try {
                mLocationManager.removeUpdates(mLocationListener);
            } catch (SecurityException e) {
                LogUtil.e("removeUpdates failed: " + e.getMessage());
            }
        }
        mLocationManager = null;
        mLocationListener = null;
    }

    @SuppressLint("NonConstantResourceId")
    @Override
    public void onClick(View v) {
        LogUtil.i("onClick : " + v.getId());
        switch (v.getId()) {
            case R.id.hotset_allapp:
                showAllApps();
                break;
            case R.id.hotset_volume:
                sendKeyBroadcast(POWER, 0x05);
//                if(mAudioManager != null && mAudioManager.getRingerMode() == AudioManager.RINGER_MODE_NORMAL)
//                {
//                    mAudioManager.setRingerMode(AudioManager.RINGER_MODE_SILENT);
//                    binding.hotsetVolume.setImageResource(R.drawable.volume_mute);
//                }else {
//                    mAudioManager.setRingerMode(AudioManager.RINGER_MODE_NORMAL);
//                    binding.hotsetVolume.setImageResource(R.drawable.volume_normal);
//                }
                break;
            case R.id.ll_time:
                startActivity(new Intent(Settings.ACTION_DATE_SETTINGS));
                break;
            case R.id.hotset_power:
                sendKeyBroadcast(POWER, LONG_PRESS);
                break;
            case R.id.hotset_setting:
                launchApp("com.awell.carsetting");
                break;

             case R.id.iv_weather_bg:
                 launchApp("com.awell.weather");
                break;
            case R.id.car_arrow:
                showPopupAllApps(freeformSelectCallback);
                break;
            default:
                break;
        }
    }

    private void sendKeyBroadcast(int keycode, int status) {
        Intent intent = new Intent("com.awellauto.key");
        intent.putExtra("keycode", keycode);
        intent.putExtra("status", status);
        sendBroadcast(intent);
    }
    private void openVolume(){
        if(mAudioManager != null && mAudioManager.getRingerMode() ==AudioManager.RINGER_MODE_NORMAL)
        {
            binding.hotsetVolume.setImageResource(R.drawable.volume_normal);
        }else {
            binding.hotsetVolume.setImageResource(R.drawable.volume_mute);
        }
    }

    private void launchApp(String packageName) {

        if(SplitManager.getInstance().checkSplitAndStart(packageName,true)) {
            //startActivity(mStartTargetActivityIntent);
            SplitManager.getInstance().setSplitFullWindow(binding.splitFull , binding.splitFull);
        }else {

            Intent intent = getPackageManager().getLaunchIntentForPackage(packageName);
            if (intent == null) {
                LogUtil.e("launchApp: no launch intent for " + packageName);
                return;
            }
            startActivity(intent);
        }
    }

    private boolean isPackageInstalled(String packageName) {
        try {
            getPackageManager().getApplicationInfo(packageName, PackageManager.GET_META_DATA);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    private final AwellMediaControl.UpdateMediaDataToView mediaImpl = new AwellMediaControl.UpdateMediaDataToView() {
        @Override
        public void updateViewMusicPlay(@NotNull Bundle bundle, @NotNull String pkg, @NotNull String command, int mediaType, int currentMedia) {
            if (!"com.awell.radio".equals(pkg)) {
                musicWidget.switchMediaController(pkg, command, mediaType, currentMedia);
            }
        }

        @Override
        public void updateViewPlayStatus(@NotNull Bundle bundle, boolean status, int type) {
            musicWidget.setCurMusicState(status, type);
        }

        @Override
        public void updateViewMusicPlayImage(@NotNull Bundle bundle) {
            runOnUiThread(() -> {
                String uriStr = bundle.getString(AwellTool.VALUE_M1, null);
                Uri uri = null;
                if (uriStr != null) {
                    Uri parsedUri = Uri.parse(uriStr);
                    if (parsedUri.getScheme() != null) {
                        uri = parsedUri;
                    }
                }
                LogUtil.i("updateViewMusicPlayImage: uri=>" + uri);
                musicWidget.loadAlbumArtByUri(uri);
            });
        }

        @Override
        public void updateViewPlayInfo(@NotNull Bundle bundle, @NotNull String songName, @NotNull String singerName, @NotNull String album, int type) {
            musicWidget.setMusicNameTextView(songName, type);
            musicWidget.setArtistNameTextView(singerName, type);
            if ("NO_MUSIC_LIST".equals(songName)
                    && "NO_MUSIC_LIST".equals(singerName)
                    && "NO_MUSIC_LIST".equals(album)) {
                musicWidget.setMusicNameTextView(getResources().getString(R.string.click_play_music), MusicWidget.MUSIC);
                musicWidget.setArtistNameTextView(getResources().getString(R.string.music_artist), MusicWidget.MUSIC);
            }

            if (MusicWidget.OTHER_MUSIC == type) {
                if (!TextUtils.isEmpty(songName)) {
                    musicWidget.setMusicNameTextView(songName, MusicWidget.OTHER_MUSIC);
                } else {
                    musicWidget.setMusicNameTextView(getResources().getString(R.string.click_play_music), MusicWidget.OTHER_MUSIC);
                }
                if (!TextUtils.isEmpty(singerName)) {
                    musicWidget.setArtistNameTextView(singerName, MusicWidget.OTHER_MUSIC);
                } else {
                    musicWidget.setArtistNameTextView(getResources().getString(R.string.music_artist), MusicWidget.OTHER_MUSIC);
                }
            }
        }

        @Override
        public void updateViewPlayTime(@NotNull Bundle bundle, long currentTime, long totalTime, int type) {
            musicWidget.setMusicSeekBar((int) currentTime, (int) totalTime, type);
        }

        @Override
        public void updateViewRadioFreq(@NotNull Bundle bundle, @NotNull String fmOrAm, @NotNull String freq, @NotNull String unit) {
            // ui26 不展示收音机信息
        }

        @Override
        public void handleOriginBundle(@NotNull Bundle bundle) {
            // ui26 无需处理原始 bundle
        }
    };

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        //freeform
        return super.onTouchEvent(event);
    }

    /**
     * 重写只为长按弹出壁纸选择
     */
    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        // 先让子 View 处理事件
        //如果是大窗口全屏模式，那么焦点事件就全部给到系统自己分发处理，不然的大窗口里面SplitTextureView收不到完整的事件
        if (SplitManager.getInstance().isFullMode()) {
            return  super.dispatchTouchEvent(ev);
        }
        boolean consumed = super.dispatchTouchEvent(ev);

        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                isEventConsumedByChild = false;
                isLongPressPossible = true;
                startX = ev.getRawX();
                startY = ev.getRawY();
                startLongPressDetection();
                break;

            case MotionEvent.ACTION_MOVE:
                float dx = Math.abs(ev.getRawX() - startX);
                float dy = Math.abs(ev.getRawY() - startY);
                float touchSlop = viewConfiguration != null
                        ? viewConfiguration.getScaledTouchSlop() : 0f;
                if (dx > touchSlop || dy > touchSlop) {
                    cancelLongPressDetection();
                }
                break;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                cancelLongPressDetection();
                break;
        }

        if (ev.getActionMasked() == MotionEvent.ACTION_DOWN) {
            isEventConsumedByChild = consumed;
        }

        return consumed;
    }

    private void startLongPressDetection() {
        cancelLongPressDetection();

        longPressRunnable = () -> {
            // 只有事件没有被消费且长按可能时才触发
            if (!isEventConsumedByChild && isLongPressPossible) {
                startWallpaper();
            }
        };
        mHandler.postDelayed(longPressRunnable, ViewConfiguration.getLongPressTimeout());
    }

    private void cancelLongPressDetection() {
        if (longPressRunnable != null) {
            mHandler.removeCallbacks(longPressRunnable);
            longPressRunnable = null;
        }
    }

    private void onPackageRemoved(String packageName) {
        AppListStorage.removeItem(this, packageName);
        allAppInfoList.removeIf(appInfo -> appInfo != null && packageName.equals(appInfo.package_name));
        if (removeByPackage(showAppInfoList, packageName) && appInfoAdapter != null) {
            appInfoAdapter.setContentList(showAppInfoList);
        }
    }

    private AppInfo createPlaceholder() {
        AppInfo placeholder = new AppInfo();
        //placeholder.setLabel(getString(R.string.add_app));
        placeholder.package_name = AppInofAdapter.PLACEHOLDER_PACKAGE;
        return placeholder;
    }
}
