package com.launcher.zy_ui14.view;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.media.AudioManager;
import android.net.Uri;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.Space;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;

import com.awell.control.AwellMediaControl;
import com.awell.launcher2.EarqueeTextView;
import com.awell.launcher2.IconCache;
import com.awell.library.AwellTool;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.launcher.zy_ui14.R;


public class MusicWidget extends ConstraintLayout implements OnClickListener {
    private static final String TAG = "MusicWidgetLog";

    private Context mContext;
    private EarqueeTextView mMusicNameTextView ,mArtistNameTextView;
    private ImageView ivLoadnim;
    private ImageView mPlayStateImageView, musicPreIv, musicNextIv;
    private boolean musicState = false;
    public final static int MUSIC = 0;
    public final static int BT = 1;
    public final static int OTHER_MUSIC = 4;

    public final static String OTHER_MUSIC_PLAY_IMAGE = "other_music_playImage";
    private int currentMedia = MUSIC;//0 music   1 bt   2 kw music  3 carplay
    private String currentPlayingPackage = null;
    private AwellMediaControl mediaControl;
    private ObjectAnimator mObjectAnimator = null;

    private final RequestListener<Drawable> listener = new RequestListener<Drawable>() {
        @Override
        public boolean onLoadFailed(@Nullable GlideException e, @Nullable Object model, @NonNull Target<Drawable> target, boolean isFirstResource) {
            if (e != null) {
                Log.e(TAG, "Glide load uri failed!! " + e.getMessage());
                return true;
            }
            return false;
        }

        @Override
        public boolean onResourceReady(@NonNull Drawable resource, @NonNull Object model, Target<Drawable> target, @NonNull DataSource dataSource, boolean isFirstResource) {
            return false;
        }
    };

    public MusicWidget(Context context, AttributeSet attrs) {
        super(context, attrs);
        this.mContext = context;
    }

    public void setActivity(Context context) {
        findViews(context);
    }

    public void setMediaLibrary(AwellMediaControl mediaControl) {
        this.mediaControl = mediaControl;
    }

    private void findViews(Context context) {
        this.mContext = context;

        mMusicNameTextView = findViewById(R.id.music_widget_music_name);
        mArtistNameTextView = findViewById(R.id.music_artist);

        mPlayStateImageView = findViewById(R.id.music_widget_play);
        mPlayStateImageView.setOnClickListener(this);
        musicPreIv = findViewById(R.id.music_widget_pre);
        musicPreIv.setOnClickListener(this);
        musicNextIv = findViewById(R.id.music_widget_next);
        musicNextIv.setOnClickListener(this);

        mMusicNameTextView.setOnClickListener(this);
        setOnClickListener(this);

        ivLoadnim = findViewById(R.id.img_song_art_bg);
        ivLoadnim.setOnClickListener(this);

        mObjectAnimator = ObjectAnimator.ofFloat(ivLoadnim, "rotation", 0f, 360f);
        mObjectAnimator.setInterpolator(new LinearInterpolator());
        stopLoadAnim();

        initLines();

        setCurMusicState(mediaControl.sendStrToHost(AwellTool.MUSIC.GET_STATE).equals("true"), MUSIC);
    }

    /**
     * 在 ll_line 中动态生成白色竖线条：
     * 左右各 12 条、高度取 dimens 中的 music_line_height_outer，
     * 中间 7 条高度依次为 20/20/30/40/30/20/20dp（对应 dimens 中的 music_line_height_*），
     * 条与条之间用等权重的 Space 均分，保证间隔相同。
     */
    private void initLines() {
        LinearLayout llLine = findViewById(R.id.ll_line);
        if (llLine == null) return;

        llLine.removeAllViews();
        llLine.setGravity(Gravity.CENTER_VERTICAL);

        final int outerCount = 12;
        final int outerHeightPx = getResources().getDimensionPixelSize(R.dimen.music_line_height_outer);
        final int height20 = getResources().getDimensionPixelSize(R.dimen.music_line_height_20);
        final int height30 = getResources().getDimensionPixelSize(R.dimen.music_line_height_30);
        final int height40 = getResources().getDimensionPixelSize(R.dimen.music_line_height_40);
        final int[] middleHeightsPx = {
                 height20, height30, height40, height30, height20
        };
        final int total = outerCount * 2 + middleHeightsPx.length;

        final int barWidthPx = getResources().getDimensionPixelSize(R.dimen.music_line_width);
        for (int i = 0; i < total; i++) {
            int heightPx;
            if (i < outerCount || i >= outerCount + middleHeightsPx.length) {
                heightPx = outerHeightPx;
            } else {
                heightPx = middleHeightsPx[i - outerCount];
            }

            View bar = new View(mContext);
            bar.setBackgroundColor(Color.WHITE);
            llLine.addView(bar, new LinearLayout.LayoutParams(barWidthPx, heightPx));

            // 最后一条后面不加间隔
            if (i < total - 1) {
                Space space = new Space(mContext);
                LinearLayout.LayoutParams spaceLp = new LinearLayout.LayoutParams(0, 1);
                spaceLp.weight = 1f;
                llLine.addView(space, spaceLp);
            }
        }
    }

    public void setCarPlayData(String zlinStatus, String phoneMode) {
        Log.e(TAG, "setCarPlayData zlinStatus:" + zlinStatus + " phoneMode:" + phoneMode);
        if ("DISCONNECT".equals(zlinStatus)) {
            setCurMusicState(false, OTHER_MUSIC);
        } else if ("MAIN_AUDIO_STOP".equals(zlinStatus)) {
            setCurMusicState(false, OTHER_MUSIC);
        } else if ("MAIN_AUDIO_START".equals(zlinStatus)) {
            Log.d(TAG, "setCarPlayData-currentMedia: " + currentMedia);
            setCurMusicState(true, OTHER_MUSIC);
        }
    }


    @Override
    public void onClick(View v) {
        Log.i(TAG, "onClick v.getId() " + v.getId());
        int id = v.getId();
        Log.i(TAG, "onClick: huang currentMedia=>" + currentMedia);
        if (id == R.id.music_widget_next) {
           // if (currentMedia == MUSIC) {
                mediaControl.sendStrToHost(AwellTool.MUSIC.NEXT);
            /*} else if (currentMedia == BT) {
                mediaControl.sendStrToHost(AwellTool.BT.NEXT);
            } else {
                mediaControl.sendNextToHost();
            }*/
        } else if (id == R.id.music_widget_pre) {
            //if (currentMedia == MUSIC) {
                mediaControl.sendStrToHost(AwellTool.MUSIC.PREVIOUS);
           /* } else if (currentMedia == BT) {
                mediaControl.sendStrToHost(AwellTool.BT.PREVIOUS);
            } else {
                mediaControl.sendPreToHost();
            }*/
        } else if (id == R.id.music_widget_play) {
            //if (currentMedia == MUSIC) {
                mediaControl.sendStrToHost(musicState ? AwellTool.MUSIC.PAUSE : AwellTool.MUSIC.PLAY);
            /*} else if (currentMedia == BT) {
                mediaControl.sendStrToHost(mediaControl.sendStrToHost(AwellTool.BT.GET_STATE).equals("true")
                        ? AwellTool.BT.PAUSE : AwellTool.BT.PLAY);
            } else {
                mediaControl.sendTogglePlayPause();
            }*/
        } else if (id == R.id.layout_music_widget ) {
           // if (currentMedia == MUSIC) {
                startActivity("com.awell.localmusic");
            /*} else if (currentMedia == BT) {
                try {
                    Intent btIntent = new Intent("com.awell.bluetooth");
                    btIntent.setClassName("com.awell.bluetooth", "com.awell.bluetooth.MainActivity");
                    btIntent.putExtra("bt_preference_key", 3);
                    mContext.startActivity(btIntent);
                } catch (ActivityNotFoundException e) {
                    Log.e(TAG, "Activity not found: " + e.getMessage());
                }
            } else if (currentMedia == OTHER_MUSIC && !TextUtils.isEmpty(currentPlayingPackage)) {
                launchAppByPackageName(mContext, currentPlayingPackage);
            }*/
        }
    }

    public void stopLoadAnim() {
        Log.d(TAG, "stopLoadAnim--objectAnimator = " + mObjectAnimator);
        if (mObjectAnimator != null) {
            mObjectAnimator.cancel();
        }
    }

    public void pauseLoadAnim() {
        Log.d(TAG, "pauseLoadAnim--objectAnimator = " + mObjectAnimator);
        if (mObjectAnimator != null && mObjectAnimator.isRunning()) {
            mObjectAnimator.pause();
        }
    }

    public void resumeLoadAnim() {
        Log.d(TAG, "resumeLoadAnim--objectAnimator = " + mObjectAnimator);
        if (mObjectAnimator != null && mObjectAnimator.isPaused()) {
            mObjectAnimator.resume();
        }
    }

    private void startLoadAnim() {
        Log.d(TAG, "startLoadAnim--objectAnimator = " + mObjectAnimator);
        if (mObjectAnimator != null) {
            mObjectAnimator.setRepeatCount(ValueAnimator.INFINITE);
            mObjectAnimator.setRepeatMode(ObjectAnimator.RESTART);
            mObjectAnimator.setDuration(40000);
            mObjectAnimator.start();
        }
    }


    private void startActivity(String pkg) {
        Intent intent = mContext.getPackageManager().getLaunchIntentForPackage(pkg);
        boolean isboot = true;
        if (intent != null) {
            for (int index = 0; index < IconCache.WorkSpacePackageName.length; index++) {
                if (!pkg.equals(IconCache.WorkSpacePackageName[index])) {
                    isboot = false;
                    break;
                }
            }
            if (pkg.contains("com.autonavi")) {
                if (isboot)
                    android.provider.Settings.System.putString(mContext.getContentResolver(), "boot_apk1", pkg);
            } else {
                if (isboot)
                    android.provider.Settings.System.putString(mContext.getContentResolver(), "boot_apk2", pkg);
            }
            mContext.startActivity(intent);
        }
    }

    public void setMusicNameTextView(String musicname, int flag) {
        Log.d(TAG, "setMusicNameTextView: flag= " + flag + " musicname=" + musicname + " currentMedia=" + currentMedia);
        if (mMusicNameTextView != null && currentMedia == flag) {
            if (!TextUtils.isEmpty(musicname)) {
                mMusicNameTextView.setText(musicname);
            } else {
                mMusicNameTextView.setText(getResources().getString(R.string.click_play_music));
            }
        }
    }

    public void setArtistNameTextView(String artistName, int flag) {
       // Log.d(TAG, "setArtistNameTextView = " + flag + "--artistName=" + artistName + "--mArtistNameTextView=" + mArtistNameTextView);
        if (mArtistNameTextView != null && currentMedia == flag) {
            if (!TextUtils.isEmpty(artistName)) {
                mArtistNameTextView.setText(artistName);
            } else {
                mArtistNameTextView.setText(getResources().getString(R.string.music_artist));
            }
        }
    }

    public void loadAlbumArtByUri(Uri uri) {

        if (uri == null) {
            setDefaultImage();
            return;
        }

        Glide.with(this)
                .load(uri)
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .skipMemoryCache(true)
                .addListener(listener)
                .circleCrop()
                .placeholder(R.drawable.ablum_bg)
                .error(R.drawable.ablum_bg)
                .into(ivLoadnim);

    }


    @SuppressLint("UseCompatLoadingForDrawables")
    private void setDefaultImage() {
        ivLoadnim.setImageDrawable(mContext.getDrawable(R.drawable.ablum_bg));
    }

    public void setMusicSeekBar(int curProgress, int flag) {
        if (currentMedia == flag && curProgress > 0 && curProgress < 1000) {
            stopLoadAnim();
            startLoadAnim();
        }
    }

    public void setCurMusicState(boolean musicState, int flag) {
        Log.e(TAG, "flag = " + flag + "--currentMedia=" + currentMedia);
        if (currentMedia == flag) {
            setCurMusicState(musicState);
        }
    }

    /**
     * 根据当前播放状态，切换UI
     */
    private void setCurMusicState(boolean musicState) {
        Log.i(TAG, "setCurMusicState = " + musicState);
        setTextEarquee(musicState);
        if (mPlayStateImageView == null) return;
        this.musicState = musicState;
        if (musicState) {
            if (currentMedia <= BT && mObjectAnimator != null) {
                Log.i(TAG, "setCurMusicState objectAnimator.isRunning()= " + mObjectAnimator.isRunning());
                if (!mObjectAnimator.isRunning()) {
                    startLoadAnim();
                } else {
                    resumeLoadAnim();
                }
            }
        } else {
            pauseLoadAnim();
        }
    }

    /**
     * 切换当前音频播放器的播放控制器
     */
    public void switchMediaController(String packName, String status, int mediaType, int curMedia) {
        Log.i(TAG, "switchMediaController: packName = " + packName + ", status= " + status);
        Log.i(TAG, "switchMediaController: mediaType = " + mediaType + ", curMedia= " + curMedia);

        if ("start".equals(status)) {
            //currentPlayingPackage = packName;
            //if (packName.contains("localmusic")) {
                currentMedia = MUSIC;
            /*} else if ((packName.contains("com.awell.bluetooth") || packName.contains("/system/bin/gocsdk"))
                    && mediaType == AudioManager.STREAM_MUSIC) {
                currentMedia = BT;
            } else if (mediaType == AudioManager.STREAM_MUSIC) {
                currentMedia = OTHER_MUSIC;
            }*/
            setCurMusicState(true);
        }
    }


    public static boolean launchAppByPackageName(Context context, String packageName) {
        PackageManager pm = context.getPackageManager();
        // 检查应用是否安装
        try {
            pm.getPackageInfo(packageName, 0);
        } catch (PackageManager.NameNotFoundException e) {
            Toast.makeText(context, R.string.apps_no_install, Toast.LENGTH_SHORT).show();
            return false;
        }

        // 获取主 Activity Intent
        Intent launchIntent = pm.getLaunchIntentForPackage(packageName);
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(launchIntent);
            return true;
        } else {
            Toast.makeText(context, R.string.no_install_app, Toast.LENGTH_SHORT).show();
            return false;
        }
    }

    private void setTextEarquee(boolean earquee) {
        if (mMusicNameTextView != null) {
            mMusicNameTextView.setMarqueeEnabled(earquee);
        }
        if (mArtistNameTextView != null) {
            mArtistNameTextView.setMarqueeEnabled(earquee);
        }
    }

}


