package com.launcher.zy_ui16;

import static com.awell.utils.Utils.startWallpaper;

import android.Manifest;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.os.Message;
import android.os.SystemProperties;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewTreeObserver;
import android.view.WindowManager;
import android.widget.TextView;
import androidx.core.content.ContextCompat;

import com.awell.control.AppsCustomizeConfig;
import com.awell.control.AppsCustomizeControl;
import com.awell.control.AwellMediaControl;
import com.awell.launcher2.IconCache;
import com.awell.library.AwellTool;
import com.awell.library.util.ClickUtils;
import com.awell.library.util.PageData;
import com.awell.utils.CommonData;
import com.awell.utils.LogUtil;
import com.launcher.zy_ui16.view.MusicWidget;
import com.launcher.zy_ui16.databinding.ActivityMainBinding;
import com.launcher.zy_ui16.utils.IconManager;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;


public class MainActivity extends Activity implements View.OnClickListener {
    private final String TAG = MainActivity.class.getSimpleName();
    private ActivityMainBinding binding;
    private List<PageData> pageDataList;
    private MusicWidget musicWidget;
    private AwellMediaControl mediaControl;
    private View pageOneView;
	private final int MSG_UPDATE_SPEED = 1;
    private final int MSG_CLEAR_SPEED = 2;
    private boolean accRecor;
    private final int SPEEDHOME = 20;
    private static final String BTSTATUS = "awell_bt_status";

    /**
     * 首帧 inflate 之前,在后台线程预热页面用到的字体与 drawable:
     * Typeface / Resources 的缓存是线程安全的,预热结果进缓存后,
     * 主线程首帧 inflate 时直接命中,避免首次从插件 APK 加载/解码卡住 onLayout。
     */
    private void preloadResourcesAsync() {
        final Resources res = getResources();
        final Resources.Theme theme = getTheme();
        new Thread(() -> {
            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
            int[] fontIds = {
                    R.font.harmonyos_sans_sc_regular,
                    R.font.harmonyos_sans_sc_bold,
                    R.font.harmonyos_sans_sc_medium,
                    R.font.harmonyos_sans_sc_light
            };
            for (int id : fontIds) {
                try {
                    res.getFont(id);
                } catch (Throwable e) {
                    Log.w(TAG, "preload font failed id=" + id, e);
                }
            }
            int[] drawableIds = {
                    R.drawable.logo_, R.drawable.bottom_bg, R.drawable.host_app,
                    R.drawable.host_app_d, R.drawable.host_app_red,
                    R.drawable.title_bg, R.drawable.title_bg_d, R.drawable.title_bg_red,
                    R.drawable.body_bg, R.drawable.body_bg_d, R.drawable.body_bg_red,
                    R.drawable.navigation_bg, R.drawable.video_bg, R.drawable.gallery_bg,
                    R.drawable.chrome_bg, R.drawable.play_store_bg, R.drawable.screen_saver_bg,
                    R.drawable.setting_bg, R.drawable.eq_bg, R.drawable.manual_bg,
                    R.drawable.ablum_bg, R.drawable.sf_music_pre, R.drawable.sf_music_next,
                    R.drawable.sf_music_bofang, R.drawable.sf_music_zanting
            };
            for (int id : drawableIds) {
                try {
                    res.getDrawable(id, theme);
                } catch (Throwable e) {
                    Log.w(TAG, "preload drawable failed id=" + id, e);
                }
            }
        }, "zy_ui16-preload").start();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        //preloadResourcesAsync();
        binding = ActivityMainBinding.inflate(getLayoutInflater());

        setContentView(binding.getRoot());
        initLongTouch();

        // 必须在 setUpViewPager 之前创建:Page 1 在 setPages 时就会同步创建并回调 setMusicWidget,
        // 否则 mediaControl 还是 null,MusicWidget 的 findViews(绑定按键/歌名)不会执行
        mediaControl = new AwellMediaControl();
        mediaControl.bindDataService(this);
        mediaControl.setUpdateMusicView(mediaImpl);

		initReceiver();
        setUpViewPager();
 		if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            handler.removeMessages(SPEEDHOME);
            handler.sendEmptyMessageDelayed(SPEEDHOME, 1000);
        }
        AppsCustomizeControl.INSTANCE.setActivity(this);
		AppsCustomizeControl.INSTANCE.setPluginThemeMode(
                new AppsCustomizeConfig.Builder()
                .setThemeMode(0xff)
                .setRefresh(false)
		        //.setCellHeightDp(getResources().getDimensionPixelSize(R.dimen.cell_height))
                        .setColumnCount(5)
                        .setIconSize(getResources().getDimensionPixelSize(R.dimen.app_icon_size))
                .setIconTextPadding(getResources().getDimensionPixelSize(R.dimen.text_padding))
                .setIconMap(IconManager.getPackageIconMap())
                .setPluginPackageName("com.launcher.zy_ui16")
                .setAutoHeightGap(true)
                .setAutoWidthGap(true)
                .setStatusBarPadding(false)
                .setIconSizeSame(true)
                        .setIndicatorPanel(4)
                //.setPluginOtherBgName("ic_other_app3")
                .build());
    }

    public void setMusicWidget(MusicWidget musicWidget) {
        Log.d(TAG, "setMusicWidget: musicWidget = " + musicWidget);
        this.musicWidget = musicWidget;

        if (this.musicWidget != null && mediaControl != null) {
            this.musicWidget.setMediaLibrary(mediaControl);
            this.musicWidget.setActivity(this, this.musicWidget);
            // 首帧布局完成后再请求媒体状态:避免在首帧布局前/布局中内联执行状态分发 + Glide 加载
            final ViewTreeObserver vto = binding.viewpager.getViewTreeObserver();
            vto.addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
                @Override
                public void onGlobalLayout() {
                    ViewTreeObserver observer = binding.viewpager.getViewTreeObserver();
                    if (observer.isAlive()) {
                        observer.removeOnGlobalLayoutListener(this);
                    }
                    if (isDestroyed() || isFinishing() || musicWidget == null || mediaControl == null) {
                        return;
                    }
                    mediaControl.refreshCurrentMediaState();
                }
            });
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
        filter.addAction(Intent.ACTION_TIME_CHANGED);
        filter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        filter.addAction(Intent.ACTION_TIME_TICK);
        filter.addAction(Intent.ACTION_DATE_CHANGED);
        registerReceiver(mainReceiver, filter, RECEIVER_EXPORTED);
//        updateTime();
    }
	
	 private BroadcastReceiver mainReceiver = new BroadcastReceiver() {
        String SYSTEM_REASON = "reason";
        String SYSTEM_HOME_KEY = "homekey";

        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            Log.i(TAG, "mainReceiver:" + action);
            switch (action) {
                case CommonData.BROADCAST_LAMP_SWITCH:
//                    if (intent.getIntExtra("lamplet_state", 0) == 1)
//                        ivLampSwitchBg.setImageResource(com.awell.launcher.library.R.drawable.open);
//                    else ivLampSwitchBg.setImageResource(com.awell.launcher.library.R.drawable.off);
                    break;
                case CommonData.ACTION_ACC_ON:
//                    if (ivLampSwitchBg != null)
//                        ivLampSwitchBg.postDelayed(() -> accRecor = false, 8 * 1000);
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
                    Log.d(TAG, "zlinStatus:" + zlinStatus);
                    if (zlinStatus == null) {
                        return;
                    }
                    //musicWidget.getCarPlayData(zlinStatus, phoneMode);
                    break;
                case CommonData.ACTION_SHOW_ALL_APP:
                    Log.d(TAG, "mainReceiver:" + intent.getAction());
                    AppsCustomizeControl.INSTANCE.showApps(findViewById(android.R.id.content));
                    break;
                case CommonData.ACTION_TOP_SESSION_CHANGE:
                    String sessionTopPkg = intent.getStringExtra(CommonData.EXTRA_TOP_PACKAGE);
                    //handleMediaPlaybackResult(sessionTopPkg, "start", 3, 4);
                    Log.d(TAG, "88888-top_session_package_change:" + sessionTopPkg);
                    break;
                case Intent.ACTION_TIME_CHANGED:
                    // 用户手动更改了时间
                case Intent.ACTION_TIMEZONE_CHANGED:
                    // 时区发生了变化
                case Intent.ACTION_DATE_CHANGED:
                    // 日期发生了变化
                case Intent.ACTION_TIME_TICK:
                    //系统时间变化
                    break;
            }
        }
    };
	
    public void setPageOneView(View view) {
        this.pageOneView = view;
    }

    private void setUpViewPager() {
        pageDataList = new ArrayList<>();
        pageDataList.add(new PageData(R.layout.viewpager_1));
        pageDataList.add(new PageData(R.layout.viewpager_2));
        pageDataList.add(new PageData(R.layout.viewpager_3));
        binding.viewpager.setPages(pageDataList, this::onPageCreated);
    }

    /** 页面按需 inflate 后只做一次控件绑定(原 ViewPagerAdapter.onBindViewHolder 逻辑) */
    private void onPageCreated(int position, View itemView) {
        if (position == 0) {
            setListener(itemView, R.id.navigation_iv);
            setListener(itemView, R.id.music_iv);
            setListener(itemView, R.id.radio_iv);
            setListener(itemView, R.id.date_time_iv);
            MusicWidget musicWidget = itemView.findViewById(R.id.music_widget_layout);
            setPageOneView(itemView);
            setMusicWidget(musicWidget);
        } else if (position == 1) {
            setListener(itemView, R.id.video_iv);
            setListener(itemView, R.id.gallery_iv);
            setListener(itemView, R.id.chrome_iv);
            setListener(itemView, R.id.play_store_iv);
        } else if (position == 2) {
            setListener(itemView, R.id.screen_saver_iv);
            setListener(itemView, R.id.settings_iv);
            setListener(itemView, R.id.eq_iv);
            setListener(itemView, R.id.manual_iv);
        }
    }

    private void setListener(View parent, int viewId) {
        View view = parent.findViewById(viewId);
        if (view != null) {
            view.setOnClickListener(this);
        }
    }

    private void initLongTouch() {
        handler = new Handler(Looper.getMainLooper());
        viewConfiguration = ViewConfiguration.get(this);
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
        unregisterReceiver(mainReceiver);
        AppsCustomizeControl.INSTANCE.hideApps();
        AppsCustomizeControl.INSTANCE.setActivity(null);
        if (mediaControl != null) {
            mediaControl.unBindDataService(this);
            mediaControl.setUpdateMusicView(null);

        }
        pageOneView = null;
        musicWidget = null;
    }

    @Override
    public void onClick(View v) {
       if (v.getId() == R.id.iv_radio_next){
            if (ClickUtils.isFastClick()) {
                return;
            }
            mediaControl.sendStrToHost(AwellTool.RADIO.NEXT);
        } else if (v.getId() == R.id.iv_radio_pre) {
            if (ClickUtils.isFastClick()) {
                return;
            }
            mediaControl.sendStrToHost(AwellTool.RADIO.PREVIOUS);
        } else if (v.getId() == R.id.tv_radio_am_fm) {
            mediaControl.sendStrToHost(AwellTool.RADIO.SET_FMAM);
        }else if (v.getId() == R.id.music_iv){
            startActivity("com.awell.localmusic", "com.awell.localmusic.MainActivity");
        } else if (v.getId() == R.id.navigation_iv) {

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

        }else if (v.getId() == R.id.host_app_iv) {
            AppsCustomizeControl.INSTANCE.showApps(findViewById(android.R.id.content));
        }else if (v.getId() == R.id.radio_iv) {
            startActivity("com.awell.radio", "com.awell.radio.MainActivity");
        }else if (v.getId() == R.id.bt_phone_tv) {
            startActivity("com.awell.bluetooth", "com.awell.bluetooth.MainActivity");
        }else if (v.getId() == R.id.settings_iv) {
            startActivity("com.awell.carsetting", "com.awell.carsetting.MainActivity");
        }else if (v.getId() == R.id.video_iv) {
            startActivity("com.awell.localvideo", "com.awell.localvideo.activity.VideoListActivity");
        }else if (v.getId() == R.id.manual_iv) {
            startActivity("com.awell.awellmanual", "com.awell.awellmanual.MainActivity");
        }else if (v.getId() == R.id.eq_iv || v.getId() == R.id.eq_tv) {
            startActivity("com.awell.eqselect", "com.awell.eqselect.MainActivity");
        }else if (v.getId() == R.id.screen_saver_iv) {
            sendKeyBroadcast(0x01, 0x03);
        }else if (v.getId() == R.id.play_store_iv) {
            startActivity("com.android.vending", "com.android.vending.AssetBrowserActivity");
        }else if (v.getId() == R.id.chrome_iv) {
            String url = SystemProperties.get("persist.sys.lz.HOME_PAGE", "http://m.baidu.com");
            Intent chromeIntent = new Intent(Intent.ACTION_VIEW);
            chromeIntent.addCategory(Intent.CATEGORY_BROWSABLE);
            chromeIntent.setData(Uri.parse(url));
            // 检查是否有应用可以处理此Intent
            if (chromeIntent.resolveActivity(getPackageManager()) != null) {
                startActivity(chromeIntent);
            }
        }else if (v.getId() == R.id.gallery_iv) {
            startActivity("com.android.gallery3d", "com.android.gallery3d.app.GalleryActivity");
        }else if (v.getId() == R.id.date_time_iv) {
            Intent intent = new Intent(Settings.ACTION_DATE_SETTINGS);
            startActivity(intent);
        }
    }
    private void sendKeyBroadcast(int keycode, int status) {
        Intent intent = new Intent("com.awellauto.key");
        intent.putExtra("keycode", keycode);
        intent.putExtra("status", status);
        sendBroadcast(intent);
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
                Log.d(TAG, "packagename11=" + packName);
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
            if (musicWidget == null) {
                return;
            }
            if ("com.awell.localmusic".equals(pkg) ) {
                musicWidget.switchMediaController(pkg, command, mediaType, currentMedia);
            }
        }

        @Override
        public void updateViewPlayStatus(@NotNull Bundle bundle, boolean status, int type) {
            if (musicWidget == null) {
                return;
            }
            if (type == MusicWidget.MUSIC) {
                musicWidget.setCurMusicState(status, type);
            }

        }

        @Override
        public void updateViewMusicPlayImage(@NotNull Bundle bundle) {
            runOnUiThread(() -> {
                if (isDestroyed() || musicWidget == null) {
                    return;
                }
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
            if (musicWidget == null) {
                return;
            }
            if(MusicWidget.MUSIC != type)
                return;

            if ("NO_MUSIC_LIST".equals(songName)
                    && "NO_MUSIC_LIST".equals(singerName)
                    && "NO_MUSIC_LIST".equals(album)) {
                musicWidget.setMusicNameTextView(getResources().getString(R.string.click_play_music), MusicWidget.MUSIC);
                //musicWidget.setArtistNameTextView(getResources().getString(R.string.music_artist), MusicWidget.MUSIC);
             }else {
                musicWidget.setMusicNameTextView(songName, type);
				// musicWidget.setArtistNameTextView(singerName, type);
			 }

            /*if (MusicWidget.OTHER_MUSIC == type) {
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
            }*/
        }

        @Override
        public void updateViewPlayTime(@NotNull Bundle bundle, long currentTime, long totalTime, int type) {
            //if(MusicWidget.MUSIC == type)
			//musicWidget.setMusicSeekBar((int) currentTime, (int) totalTime, type);
        }

        @Override
        public void updateViewRadioFreq(@NotNull Bundle bundle, @NotNull String fmOrAm, @NotNull String freq, @NotNull String unit) {
            runOnUiThread(() -> {
                if (isDestroyed() || pageOneView == null) {
                    LogUtil.i("updateViewRadioFreq: pageOneView null, freq=" + freq + ", fmOrAm=" + fmOrAm + ", unit=" + unit);
                    return;
                }
                TextView amFm = pageOneView.findViewById(R.id.tv_radio_am_fm);
                TextView freqTv = pageOneView.findViewById(R.id.tv_radio_freq);
                TextView unitTv = pageOneView.findViewById(R.id.tv_radio_freq_unit);
                if (amFm != null) {
                    amFm.setText(fmOrAm);
                }
                if (freqTv != null) {
                    freqTv.setText(freq);
                }
                if (unitTv != null) {
                    unitTv.setText(unit);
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
            Log.i(TAG,"Exception = " + e.toString());
        }
        return false;
    }
}