package com.launcher.ui01;

import static com.awell.utils.Utils.startWallpaper;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemProperties;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.awell.control.AppsCustomizeConfig;
import com.awell.control.AppsCustomizeControl;
import com.awell.control.AwellMediaControl;
import com.awell.launcher2.IconCache;
import com.awell.library.AwellTool;
import com.awell.library.util.ClickUtils;
import com.awell.utils.CommonData;
import com.awell.utils.LogUtil;
import com.awell.utils.Utils;
import com.launcher.ui01.databinding.ActivityMainBinding;
import com.awell.library.util.WeatherHelper;
import com.launcher.ui01.utils.IconManager;
import com.launcher.ui01.utils.WeatherIconLoader;
import com.launcher.ui01.utils.WeatherTextMapper;

import org.jetbrains.annotations.NotNull;


public class MainActivity extends Activity implements View.OnClickListener {
    private final String TAG = MainActivity.class.getSimpleName();
    private ActivityMainBinding binding;
    private MusicWidget musicWidget;
    private AwellMediaControl mediaControl;
    private int PERMISSION_REQUEST_CODE = 100;
    private Boolean isWeatherTimerRunning = false;
    private final int MSG_UPDATE_SPEED = 1;
    private final int MSG_CLEAR_SPEED = 2;
    private Handler mHandlerSpeed = null;
    private boolean accRecor = false;
    private final int SPEEDHOME = 20;
	private LocationManager mLocationManager;
    private LocationListener mLocationListener;
    private Runnable  weatherRefreshRunnable = new Runnable() {
        @Override
        public void run() {
            loadWeatherData();
            handler.postDelayed(this, (60 * 1000));
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        Utils.setThemes(this,1,1);
        LogUtil.setIsDebuggable();

        mediaControl = new AwellMediaControl();
        mediaControl.bindDataService(this);
        mediaControl.setUpdateMusicView(mediaImpl);

        musicWidget = binding.layoutMusicWidget.layoutMusicWidget;
        musicWidget.setMediaLibrary(mediaControl);
        musicWidget.setActivity(this, musicWidget);
        mediaControl.refreshCurrentMediaState();

        setContentView(binding.getRoot());
        initAppsCustomize();
        initLongTouch();
        initReceiver();
		initLocationListener();
        
        binding.layoutRadioWidget.progressRadioFreqs.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                binding.ivRadioBg.performClick();
            }
            return true;
        });

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            handler.removeMessages(SPEEDHOME);
            handler.sendEmptyMessageDelayed(SPEEDHOME, 1000);
        }
		updateSpeedUnitText();
        AppsCustomizeControl.INSTANCE.setActivity(this);
        AppsCustomizeControl.INSTANCE.setPluginThemeMode(new AppsCustomizeConfig.Builder()
                .setThemeMode(0xff)
                .setRefresh(false)
                .setAutoWidthGap(true)
                .setColumnCount(5)
                .setIconSizeSame(true)
                .setIconOffsetY((int) getResources().getDimension(R.dimen.app_icon_offset_y))
                .setIconTextPadding((int) getResources().getDimension(R.dimen.app_icon_padding))
                .setIconMap(IconManager.INSTANCE.getPackageIconMap())
                .setBackgroundTheme(3)
                .setIndicatorPanel(3)
                .setStatusBarPadding(false)
                .setPluginPackageName("com.launcher.ui01")
                .setIconSize((int) getResources().getDimension(R.dimen.app_icon_size))
                .setFontColor(Color.BLACK)
                .setFontSizeSp((int) getResources().getDimension(R.dimen.font_size_sp)) // 20
                .setCellHeightDp((int) getResources().getDimension(R.dimen.app_cell_height))
                .setCellWidthDp((int) getResources().getDimension(R.dimen.app_cell_width))
                .build());

        binding.getRoot().postDelayed(this::checkAndRequestPermission, 50);
    }

    private void initAppsCustomize() {
        binding.ivAppsNav.setOnClickListener(v -> binding.itemAppsNav.performClick());
        binding.ivAppsMusic.setOnClickListener(v -> binding.itemAppsMusic.performClick());
        binding.ivAppsPhone.setOnClickListener(v -> binding.itemAppsPhone.performClick());
        binding.ivAppsCarinfo.setOnClickListener(v -> binding.itemAppsCarinfo.performClick());
        binding.ivAppsSetting.setOnClickListener(v -> binding.itemAppsSetting.performClick());
        binding.ivAppsApps.setOnClickListener(v -> binding.itemAppsApps.performClick());
    }


    private void initLocationListener() {
        mLocationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        mLocationListener = new LocationListener() {
            public void onStatusChanged(String provider, int status, Bundle extras) {
            }

            public void onProviderEnabled(String provider) {
            }

            public void onProviderDisabled(String provider) {
            }

            @Override
            public void onLocationChanged(Location location) {

                if (location != null && location.hasSpeed()) {

                    int speed = (int) (location.getSpeed() * 3.6);// m/s ---> km/h
                    int speedMile = (int) (speed / 1.6093);// km/h  ---> miles/h
                    LogUtil.i("onLocationChanged: float speed = " + speed);
                    LogUtil.i("onLocationChanged: float speedMile = " + speedMile);


                    Message msg = mHandlerSpeed.obtainMessage();
                    msg.what = MSG_UPDATE_SPEED;
                    msg.arg1 = speed;
                    msg.arg2 = speedMile;
                    mHandlerSpeed.sendMessage(msg);
                }
            }
        };
    }
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if( grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED){
            if (requestCode == 0x10 ) {
                handler.removeMessages(SPEEDHOME);
                handler.sendEmptyMessageDelayed(SPEEDHOME, 1000);
            }else if (requestCode == PERMISSION_REQUEST_CODE) {
                loadWeatherData();
            }
        }
    }

    private void initLongTouch() {
        handler = new Handler(Looper.getMainLooper()) {
            @Override
            public void handleMessage(@NonNull Message msg) {
                super.handleMessage(msg);
                LogUtil.i("handlerNew msg.what = " + msg.what);
                switch (msg.what) {
                    case 100:
                        break;
                    case SPEEDHOME:
                        speedhome();
                        break;
                    default:
                        break;
                }
            }
        };
        viewConfiguration = ViewConfiguration.get(this);
    }

    @SuppressLint("HandlerLeak")
    private void speedhome() {
        LogUtil.i("speed come in");
        mHandlerSpeed = new Handler() {
            @SuppressLint("SetTextI18n")
            @Override
            public void handleMessage(Message msg) {
                switch (msg.what) {
                    case MSG_UPDATE_SPEED:
                        int speed_km = msg.arg1;
                        int speed_mile = msg.arg2;
                        LogUtil.i("accRecor = " + accRecor);
                        if (!accRecor) {
                            byte[] unit = new byte[1];
                            CommonData.readDataToMeta(unit, 0x84);
                            int unitData = unit[0];
                            LogUtil.e("unit Data = " + unitData);
                            if (unitData == 0) {
                                binding.carSpeedTv.setText(speed_km + "");
                                binding.carSpeedUnitTv.setText("KM/h");
                            } else if (unitData == 1) {
                                binding.carSpeedTv.setText(speed_mile + "");
                                binding.carSpeedUnitTv.setText("mph");
                            }
//                            if (animationDrawableTwo != null) {
//                                if (speed_km > 0 || speed_mile > 0) {
//                                    animationDrawableTwo.start();
//                                } else {
//                                    animationDrawableTwo.stop();
//                                }
//                            }
                            mHandlerSpeed.removeMessages(MSG_CLEAR_SPEED);
                            mHandlerSpeed.sendEmptyMessageDelayed(MSG_CLEAR_SPEED, 3000);
                        }
                        break;
                    case MSG_CLEAR_SPEED:
                        binding.carSpeedTv.setText("0");
//                       if (animationDrawableTwo != null) {
//                            animationDrawableTwo.stop();
//                        }
                        break;
                }
            }
        };

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        if (mLocationManager != null) {
            mLocationManager.requestLocationUpdates("gps", CommonData.MEMENTINE, CommonData.MAXINSTANCES, mLocationListener, mHandlerSpeed.getLooper());
        } else {
            LogUtil.e("LocationManager is null, cannot request location updates");
        }
    }

    private void updateSpeedUnitText() {
        byte[] unit = new byte[1];
        CommonData.readDataToMeta(unit, 0x84);
        int unitData = unit[0];
        LogUtil.e("unit Data = " + unitData);
        if (binding.carSpeedUnitTv != null) {
            if (unitData == 0) {
                binding.carSpeedUnitTv.setText("KM/h");
            } else if (unitData == 1) {
                binding.carSpeedUnitTv.setText("mph");
            }
        }
    }


    private void initReceiver() {
        IntentFilter filter = new IntentFilter();

        filter.addAction(CommonData.BROADCAST_LAMP_SWITCH);
        filter.addAction(CommonData.ACTION_ACC_ON);
        filter.addAction(CommonData.ACTION_ACC_OFF);
        filter.addAction(CommonData.ACTION_ZLINK);
        filter.addAction(CommonData.ACTION_SHOW_ALL_APP);
        filter.addAction(CommonData.BROADCAST_MEDIA_EXIT);
        filter.addAction(CommonData.ACTION_SPEED_UNIT_CHANGE);
        filter.addAction(CommonData.ACTION_TOP_SESSION_CHANGE);
        registerReceiver(mainReceiver, filter, RECEIVER_EXPORTED);
//        updateTime();
    }

    private BroadcastReceiver mainReceiver = new BroadcastReceiver() {
        String SYSTEM_REASON = "reason";
        String SYSTEM_HOME_KEY = "homekey";

        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            LogUtil.i("mainReceiver:" + action);
            switch (action) {
                case CommonData.BROADCAST_LAMP_SWITCH:
//                    if (intent.getIntExtra("lamplet_state", 0) == 1)
//                        ivLampSwitchBg.setImageResource(com.awell.launcher.library.R.drawable.open);
//                    else ivLampSwitchBg.setImageResource(com.awell.launcher.library.R.drawable.off);
                    break;
                case CommonData.ACTION_ACC_ON:
                    if (binding.carSpeedTv != null)
                        binding.carSpeedTv.postDelayed(() -> accRecor = false, 8 * 1000);
                    break;
                case CommonData.ACTION_ACC_OFF:
                    accRecor = true;
                    break;
                case CommonData.BROADCAST_MEDIA_EXIT:
                    String packge = intent.getStringExtra("package");
                    if (packge != null && (packge.equals("cn.kuwo.kwmusiccar") || packge.equals("exitAll"))) {

                    }
                    break;
                case CommonData.ACTION_ZLINK:
                    String zlinStatus = intent.getStringExtra("status");
                    String phoneMode = intent.getStringExtra("phoneMode");
                    LogUtil.d("zlinStatus:" + zlinStatus);
                    if (zlinStatus == null) {
                        return;
                    }
                    musicWidget.getCarPlayData(zlinStatus, phoneMode);
                    break;
                case CommonData.ACTION_SHOW_ALL_APP:
                    AppsCustomizeControl.INSTANCE.showApps(findViewById(android.R.id.content));
                    break;
                case CommonData.ACTION_SPEED_UNIT_CHANGE:
                    updateSpeedUnitText();
                    break;
                case CommonData.ACTION_TOP_SESSION_CHANGE:
                    String sessionTopPkg = intent.getStringExtra(CommonData.EXTRA_TOP_PACKAGE);
                    handleMediaPlaybackResult(sessionTopPkg, "start", 3, 4);
                    LogUtil.d("88888-top_session_package_change:" + sessionTopPkg);
                    break;

            }

        }
    };

    public void handleMediaPlaybackResult(String value1, String value2, int value3, int value4) {
        String oldPlayingPackage = mediaControl.getCurrentPkgName();
        boolean isStartCommand = "start".equals(value2);
        boolean isStopCommand = "stop".equals(value2);
        boolean isValidPackage = !TextUtils.isEmpty(value1);
        LogUtil.i("handleMediaPlaybackResult-- MUSIC_MEDIA_PLAY:value1=" + value1 + " --oldPlayingPackage=" + oldPlayingPackage + "--value2=" + value2);
        LogUtil.i("handleMediaPlaybackResult-- MUSIC_MEDIA_PLAY:isValidPackage=" + isValidPackage + " --isStartCommand=" + isStartCommand + "-isStopCommand=" + isStopCommand);


        // 处理停止播放的情况
        //if (isValidPackage && isStopCommand) {
        //    mMediaListener.setCurrentPlayingPackage(null);
        //    return;
        //}

        // 处理开始播放的情况
        if (isValidPackage && isStartCommand) {
            // 当前没有播放或切换到新包时，更新并启动回调
            if (oldPlayingPackage != null && !oldPlayingPackage.equals(value1)) {
            }
            //LogUtil.i("0000----Switched to new package: " + value1);
        }
    }
    private void loadWeatherData() {
        LogUtil.i("loadWeatherData: huang info=>");
        new Thread(() -> {
            WeatherHelper.WeatherInfo weatherInfo = WeatherHelper.getCurrentWeather(MainActivity.this);
            LogUtil.i("loadWeatherData: huang info=>" + weatherInfo);
            handler.post(() -> {
                if (weatherInfo != null) {
                    binding.weaterTvTemp.setText(weatherInfo.temperature + "°");
                    String weather = (WeatherTextMapper.description(MainActivity.this, weatherInfo.condCode));
                    binding.weaterTvTemp.setVisibility(View.VISIBLE);
                    binding.weaterIvInfo.setVisibility(View.VISIBLE);
                    binding.weaterTvInfo.setMaxLines(1);
                    binding.weaterTvInfo.setText(weather);
                    binding.weaterTvTag.setVisibility(View.VISIBLE);
                    binding.weaterIvTag.setVisibility(View.VISIBLE);
                    binding.weaterTvTag.setText(weatherInfo.tempMin + "/" + weatherInfo.tempMax + "°");
                    WeatherIconLoader.getWeatherIcon(binding.weaterIvInfo, weatherInfo.condCode);
                }else {
                    binding.weaterTvInfo.setText(R.string.no_weather_information_available_at_the_moment);
                    binding.weaterTvInfo.setMaxLines(3);
                    WeatherIconLoader.getWeatherIcon(binding.weaterIvInfo, "999");
                    binding.weaterTvTemp.setVisibility(View.GONE);
                    //binding.weaterIvInfo.setVisibility(View.GONE);
                    binding.weaterTvTag.setVisibility(View.GONE);
                    binding.weaterIvTag.setVisibility(View.GONE);
                }
            });
        }).start();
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
        if (!isWeatherTimerRunning) {
            handler.postDelayed(weatherRefreshRunnable, 0);
            isWeatherTimerRunning = true;
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(weatherRefreshRunnable);
        isWeatherTimerRunning = false;
    }
    @Override
    public void onBackPressed() {
        AppsCustomizeControl.INSTANCE.hideApps();
        //super.onBackPressed();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        AppsCustomizeControl.INSTANCE.hideApps();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mediaControl != null) {
            mediaControl.setUpdateMusicView(null);
        }
        try {
            mediaControl.unBindDataService(this);
        } catch (Exception e) {
            e.printStackTrace();
        }
        cleanListener();                             // binding = null
        if (handler != null) {
            handler.removeCallbacksAndMessages(null);
            handler = null;
        }
        unregisterReceiver(mainReceiver);
        AppsCustomizeControl.INSTANCE.setActivity(null);
        AppsCustomizeControl.INSTANCE.hideApps();
    }

	private void cleanListener() {
        if (mHandlerSpeed != null) {
            mHandlerSpeed.removeCallbacksAndMessages(null);
            mHandlerSpeed = null;
        }

        if (mLocationManager != null && mLocationListener != null) {
            try {
                mLocationManager.removeUpdates(mLocationListener);
            } catch (SecurityException e) {
                e.printStackTrace();
            }
            mLocationManager = null;
            mLocationListener = null;
        }

        if (binding != null) {
            binding = null;
        }
    }

    @SuppressLint("NonConstantResourceId")
    @Override
    public void onClick(View v) {
        LogUtil.d("onClick: v.getId()=" + v.getId());
        switch (v.getId()) {
            case R.id.item_apps_nav:
            case R.id.iv_navi_bg: {
                String navPkg = SystemProperties.get("persist.sys.navi.packagename", "");
                //String navClazz = SystemProperties.get("persist.sys.navi.clazzname", "");
                if(TextUtils.isEmpty(navPkg) || !getNaviApps(navPkg))
                    startActivity("com.awell.navigation", "com.awell.navigation.MainActivity");
                else{
                    Intent intent = this.getPackageManager().getLaunchIntentForPackage(navPkg);
                    if (intent != null) {
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(intent);
                    } else {
                        startActivity("com.awell.navigation", "com.awell.navigation.MainActivity");
                    }
                }
                break;
            }
            case R.id.iv_weather_bg:
                startActivity("com.awell.weather", "com.awell.weather.MainActivity");
                break;
            case R.id.item_apps_apps:
                AppsCustomizeControl.INSTANCE.showApps(findViewById(android.R.id.content));
                break;
            case R.id.item_apps_carinfo:
                startActivity("com.awell.canbus","com.awell.canbus.showui.MainActivity");
                break;
            case R.id.item_apps_phone:
                startActivity("com.awell.bluetooth", "com.awell.bluetooth.MainActivity");
                break;
            case R.id.item_apps_setting:
                startActivity("com.awell.carsetting", "com.awell.carsetting.MainActivity");
                break;
            case R.id.item_apps_music:
                startActivity("com.awell.localmusic", "com.awell.localmusic.MainActivity");
                break;
            case R.id.weekday:
            case R.id.car_time_tv:
            case R.id.date:
                Intent intent = new Intent(Settings.ACTION_DATE_SETTINGS);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                break;
            case R.id.iv_radio_pre:
                if (ClickUtils.isFastClick()) {
                    return;
                }
                mediaControl.sendStrToHost(AwellTool.RADIO.PREVIOUS);
                break;
            case R.id.iv_radio_next:
                if (ClickUtils.isFastClick()) {
                    return;
                }
                mediaControl.sendStrToHost(AwellTool.RADIO.NEXT);
                break;
            case R.id.iv_radio_bg:
                startActivity("com.awell.radio", "com.awell.radio.MainActivity");
                break;
        }
    }

    /**
     * 跳转Activity
     *
     * @param packName
     * @param className
     */
    private void startActivity(String packName, String className) {
        Intent intent = getPackageManager().getLaunchIntentForPackage(packName);
        boolean isboot = true;
        if (intent != null) {
            for (int index = 0; index < IconCache.WorkSpacePackageName.length; index++) {
                LogUtil.d("packagename11=" + packName);
                if (!packName.equals(IconCache.WorkSpacePackageName[index])) {
                    isboot = false;
                    break;
                }
            }
            if (packName.contains("com.autonavi")) {
                if (isboot)
                    Settings.System.putString(getContentResolver(), "boot_apk1", packName);
            } else {
                if (isboot)
                    Settings.System.putString(getContentResolver(), "boot_apk2", packName);
            }
            startActivity(intent);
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
            runOnUiThread(() -> {
                if (isDestroyed() || binding == null) {
                    return;
                }
                binding.layoutRadioWidget.tvRadioFreq.setText(freq);
                binding.layoutRadioWidget.tvRadioFreqUnit.setText(unit);
                if("FM".equals(fmOrAm)){
                    binding.layoutRadioWidget.tvRadioFreqPre.setText("87.0");
                    binding.layoutRadioWidget.tvRadioFreqNext.setText("108.0");
                    binding.layoutRadioWidget.progressRadioFreqs.setProgress((int)(Float.parseFloat(freq)*10 -870));
                    binding.layoutRadioWidget.progressRadioFreqs.setMax(210);
                }else if("AM".equals(fmOrAm)){
                    binding.layoutRadioWidget.tvRadioFreqPre.setText("530");
                    binding.layoutRadioWidget.tvRadioFreqNext.setText("1700");
                    binding.layoutRadioWidget.progressRadioFreqs.setProgress(Integer.parseInt(freq) -530);
                    binding.layoutRadioWidget.progressRadioFreqs.setMax(1170);
                }

                LogUtil.i("updateViewRadioFreq: freq=" + freq + ", fmOrAm=" + fmOrAm + ", unit=" + unit);
            });
        }

        @Override
        public void handleOriginBundle(@NotNull Bundle bundle) {

        }
    };


    private boolean isEventConsumedByChild = false;
    private boolean isLongPressPossible = false;
    private float startX = 0f;
    private float startY = 0f;
    private ViewConfiguration viewConfiguration;
    private Handler handler;

    /**
     * 重写只为长按弹出壁纸选择
     */
    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        // 先让子 View 处理事件
        boolean consumed = super.dispatchTouchEvent(ev);

        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                // 重置状态
                isEventConsumedByChild = false;
                isLongPressPossible = true;

                // 记录触摸起始位置
                startX = ev.getRawX();
                startY = ev.getRawY();

                // 启动长按检测
                startLongPressDetection();
                break;

            case MotionEvent.ACTION_MOVE:
                // 检查是否移动超过阈值
                float dx = Math.abs(ev.getRawX() - startX);
                float dy = Math.abs(ev.getRawY() - startY);
                float touchSlop = 0f;
                if (viewConfiguration != null) {
                    touchSlop = viewConfiguration.getScaledTouchSlop();
                }

                if (dx > touchSlop || dy > touchSlop) {
                    cancelLongPressDetection();
                }
                break;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                cancelLongPressDetection();
                break;
        }

        // 记录事件是否被子 View 消费
        if (ev.getActionMasked() == MotionEvent.ACTION_DOWN) {
            isEventConsumedByChild = consumed;
        }

        return consumed;
    }

    private Runnable longPressRunnable = null;

    private void startLongPressDetection() {
        cancelLongPressDetection();

        longPressRunnable = () -> {
            // 只有事件没有被消费且长按可能时才触发
            if (!isEventConsumedByChild && isLongPressPossible) {
                handleLongPressAction();
            }
        };

        if (handler != null) {
            handler.postDelayed(
                    longPressRunnable,
                    ViewConfiguration.getLongPressTimeout()
            );
        }
    }

    private void cancelLongPressDetection() {
        if (longPressRunnable != null) {
            if (handler != null) {
                handler.removeCallbacks(longPressRunnable);
            }
            longPressRunnable = null;
        }
    }
    private void backgroundAlpha(float alpha) {
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.alpha = alpha; //0.0-1.0
        getWindow().setAttributes(lp);
    }

    private void handleLongPressAction() {
        startWallpaper();
    }

    public boolean getNaviApps(String appName) {
        try {
            ApplicationInfo appinfo = this.getPackageManager().getApplicationInfo(appName, PackageManager.GET_META_DATA);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            //e.printStackTrace();
            LogUtil.i("Exception = " + e.toString());
        }
        return false;
    }

}