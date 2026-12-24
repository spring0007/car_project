package com.launcher.zy_ui16;

import static com.awell.utils.Utils.startWallpaper;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemProperties;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.widget.TextView;

import androidx.viewpager2.widget.ViewPager2;

import com.awell.control.AppsCustomizeConfig;
import com.awell.control.AppsCustomizeControl;
import com.awell.control.AwellMediaControl;
import com.awell.launcher2.IconCache;
import com.awell.library.AwellTool;
import com.awell.library.util.ClickUtils;
import com.awell.library.util.PageData;
import com.awell.utils.LogUtil;
import com.launcher.zy_ui16.view.MusicWidget;
import com.launcher.zy_ui16.databinding.ActivityMainBinding;
import com.launcher.zy_ui16.utils.IconManager;
import com.launcher.zy_ui16.utils.PageScaleAlphaTransformer;
import com.launcher.zy_ui16.utils.ViewPagerAdapter;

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
    private float pagerDownX;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());

        setContentView(binding.getRoot());

        initLongTouch();

        setUpViewPager();

        mediaControl = new AwellMediaControl();
        mediaControl.bindDataService(this);
        mediaControl.setUpdateMusicView(mediaImpl);

        AppsCustomizeControl.INSTANCE.setActivity(this);
		
		AppsCustomizeControl.INSTANCE.setPluginThemeMode(
                new AppsCustomizeConfig.Builder()
                .setIconSize(getResources().getDimensionPixelSize(R.dimen.app_icon_size))
                .setIconTextPadding(getResources().getDimensionPixelSize(R.dimen.text_padding))
                .setThemeMode(0xff)
                .setRefresh(false)
		        //.setCellHeightDp(getResources().getDimensionPixelSize(R.dimen.cell_height))
                        .setColumnCount(5)
                .setIconMap(IconManager.getPackageIconMap())
                .setPluginPackageName("com.launcher.zy_ui16")
                .setAutoHeightGap(true)
                .setAutoWidthGap(true)
                .setStatusBarPadding(false)
                .setIconSizeSame(true)
                        .setIndicatorPanel(4)
                //.setPluginOtherBgName("ic_other_app3")
                .build()
        );
    }

    public void setMusicWidget(MusicWidget musicWidget) {
        Log.d(TAG, "setMusicWidget: musicWidget = " + musicWidget);
        this.musicWidget = musicWidget;

        if (this.musicWidget != null && mediaControl != null) {
            this.musicWidget.setMediaLibrary(mediaControl);
            this.musicWidget.setActivity(this, this.musicWidget);
            mediaControl.refreshCurrentMediaState();
        }
    }

    public void setPageOneView(View view) {
        this.pageOneView = view;
    }

    public void clearPageOneView(View view) {
        if (this.pageOneView == view) {
            this.pageOneView = null;
        }
    }

    private void setUpViewPager() {
        pageDataList = new ArrayList<>();
        pageDataList.add(new PageData(R.layout.viewpager_1));
        pageDataList.add(new PageData(R.layout.viewpager_2));
        pageDataList.add(new PageData(R.layout.viewpager_3));
        ViewPagerAdapter adapter = new ViewPagerAdapter(pageDataList, this,this);
        binding.viewpager.setAdapter(adapter);
        binding.viewpager.setOffscreenPageLimit(2);
        PageScaleAlphaTransformer pageTransformer = new PageScaleAlphaTransformer();
        final int touchSlop = ViewConfiguration.get(this).getScaledTouchSlop();
        binding.viewpager.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    pagerDownX = event.getX();
                    pageTransformer.setDirection(0);
                    break;
                case MotionEvent.ACTION_MOVE:
                    float dx = event.getX() - pagerDownX;
                    if (dx < -touchSlop) {
                        pageTransformer.setDirection(1);
                    } else if (dx > touchSlop) {
                        pageTransformer.setDirection(-1);
                    }
                    break;
                default:
                    break;
            }
            return false;
        });
        binding.viewpager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageScrollStateChanged(int state) {
                if (state == ViewPager2.SCROLL_STATE_IDLE) {
                    pageTransformer.setDirection(0);
                }
            }
        });
        binding.viewpager.setPageTransformer(pageTransformer);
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
        AppsCustomizeControl.INSTANCE.setActivity(null);
        AppsCustomizeControl.INSTANCE.hideApps();
        if (mediaControl != null) {
            mediaControl.setUpdateMusicView(null);
            mediaControl.unBindDataService(this);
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