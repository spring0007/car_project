package com.launcher.ui27;

import static com.awell.utils.Utils.startWallpaper;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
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

import com.awell.control.AwellMediaControl;
import com.awell.control.AppsCustomizeConfig;
import com.awell.control.AppsCustomizeControl;
import com.awell.launcher2.IconCache;
import com.awell.library.AwellTool;
import com.awell.library.util.LogUtil;
import com.awell.utils.CommonData;
import com.awell.utils.Utils;
import com.launcher.ui27.databinding.ActivityMainUi27Binding;

import org.jetbrains.annotations.NotNull;

public class MainActivityUI27 extends Activity implements View.OnClickListener {
    private final String TAG = MainActivityUI27.class.getSimpleName();
    private ActivityMainUi27Binding binding;
    private MusicWidget musicWidget;
    private AwellMediaControl mediaControl;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainUi27Binding.inflate(getLayoutInflater());

        Utils.setThemes(this, 0, 0);

        mediaControl = new AwellMediaControl();
        mediaControl.bindDataService(this);
        mediaControl.setUpdateMusicView(mediaImpl);

        musicWidget = binding.layoutMusicWidget.layoutMusicWidget;
        musicWidget.setMediaLibrary(mediaControl);
        musicWidget.setActivity(this, musicWidget);
        mediaControl.refreshCurrentMediaState();
        setContentView(binding.getRoot());

        initReceiver();
        initLongTouch();

        AppsCustomizeControl.INSTANCE.setActivity(this);
        AppsCustomizeControl.INSTANCE.setPluginThemeMode(new AppsCustomizeConfig.Builder().setThemeMode(4).build());
    }

    private void initLongTouch() {
        handler = new Handler(Looper.getMainLooper());
        viewConfiguration = ViewConfiguration.get(this);
    }

    private void initReceiver() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(CommonData.ACTION_ZLINK);
        filter.addAction(CommonData.ACTION_SHOW_ALL_APP);
        registerReceiver(mainReceiver, filter, RECEIVER_EXPORTED);
    }

    private final BroadcastReceiver mainReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            Log.i(TAG, "mainReceiver:" + action);
            if (action == null) {
                return;
            }
            switch (action) {
                case CommonData.ACTION_ZLINK:
                    String zlinStatus = intent.getStringExtra("status");
                    String phoneMode = intent.getStringExtra("phoneMode");
                    Log.d(TAG, "zlinStatus:" + zlinStatus);
                    if (zlinStatus == null) {
                        return;
                    }
                    musicWidget.getCarPlayData(zlinStatus, phoneMode);
                    break;
                case CommonData.ACTION_SHOW_ALL_APP:
                    Log.d(TAG, "mainReceiver:" + action);
                    AppsCustomizeControl.INSTANCE.showApps(findViewById(android.R.id.content));
                    break;
                default:
                    break;
            }
        }
    };

    @Override
    public void onBackPressed() {
        AppsCustomizeControl.INSTANCE.hideApps();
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
        unregisterReceiver(mainReceiver);
        AppsCustomizeControl.INSTANCE.hideApps();
        if (mediaControl != null) {
            mediaControl.setUpdateMusicView(null);
        }
        binding = null;
        try {
            mediaControl.unBindDataService(this);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == binding.hotsetAllapp.getId()) {
            AppsCustomizeControl.INSTANCE.showApps(findViewById(android.R.id.content));
        } else if (id == binding.hotsetBtapp.getId()) {
            startActivity("com.awell.bluetooth");
        } else if (id == binding.hotsetNavApp.getId()) {
            String navPkg = SystemProperties.get("persist.sys.navi.packagename", "");
            if (TextUtils.isEmpty(navPkg) || !getNaviApps(navPkg)) {
                startActivity("com.awell.navigation");
            } else {
                Intent intent = getPackageManager().getLaunchIntentForPackage(navPkg);
                if (intent != null) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(intent);
                } else {
                    startActivity("com.awell.navigation");
                }
            }
        } else if (id == binding.hotsetSetting.getId()) {
            startActivity("com.awell.carsetting");
        } else if (id == binding.hotsetVideoApp.getId()) {
            startActivity("com.awell.localvideo");
        } else if (id == binding.layoutTimeWidget.getId()) {
            Intent intent = new Intent(Settings.ACTION_DATE_SETTINGS);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } else if (id == binding.layoutRadioWidget.getId()) {
            startActivity("com.awell.radio");
        }
    }

    /**
     * 跳转Activity
     *
     * @param packName 包名
     */
    private void startActivity(String packName) {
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
                binding.tvRadioFreq.setText(freq);
                binding.tvRadioAmFm.setText(fmOrAm);
                binding.tvRadioFreqUnit.setText(unit);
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
    private Runnable longPressRunnable = null;

    /**
     * 重写只为长按弹出壁纸选择
     */
    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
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

        if (ev.getActionMasked() == MotionEvent.ACTION_DOWN) {
            isEventConsumedByChild = consumed;
        }

        return consumed;
    }

    private void startLongPressDetection() {
        cancelLongPressDetection();

        longPressRunnable = () -> {
            if (!isEventConsumedByChild && isLongPressPossible) {
                handleLongPressAction();
            }
        };

        if (handler != null) {
            handler.postDelayed(longPressRunnable, ViewConfiguration.getLongPressTimeout());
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

    private void handleLongPressAction() {
        startWallpaper();
    }

    public boolean getNaviApps(String appName) {
        try {
            getPackageManager().getApplicationInfo(appName, PackageManager.GET_META_DATA);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            Log.i(TAG, "Exception = " + e);
        }
        return false;
    }
}
