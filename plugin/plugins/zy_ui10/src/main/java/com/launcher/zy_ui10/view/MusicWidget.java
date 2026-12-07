package com.launcher.zy_ui10.view;

import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.media.AudioManager;
import android.net.Uri;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.view.View.OnClickListener;
import android.widget.ImageView;
import android.widget.SeekBar;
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
import com.launcher.zy_ui10.R;


public class MusicWidget extends ConstraintLayout implements OnClickListener {
    private static final String TAG = "MusicWidgetLog";

    private Context mContext;
    private EarqueeTextView mMusicNameTextView, mArtistNameTextView;
    private ImageView ivLoadnim;
    private ImageView mPlayStateImageView;
    private SeekBar mBar;

    public final static int MUSIC = 0;
    public final static int BT = 1;
    public final static int KUMUSIC = 2;
    public final static int CARPLAY = 3;
    public final static int OTHER_MUSIC = 4;

    public final static String OTHER_MUSIC_PLAY_IMAGE = "other_music_playImage";

    private int currentMedia = MUSIC; // 0 music  1 bt  2 kw music  3 carplay
    private String currentPlayingPackage = null;
    private AwellMediaControl mediaControl;
    private boolean musicState = false;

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

    public void setActivity(Context context, View view) {
        findViews(context, view);
    }

    public void setMediaLibrary(AwellMediaControl mediaControl) {
        this.mediaControl = mediaControl;
    }

    private void findViews(Context context, View view) {
        this.mContext = context;

        mMusicNameTextView = view.findViewById(R.id.music_widget_music_name);
        mArtistNameTextView = view.findViewById(R.id.music_artist);

        mBar = view.findViewById(R.id.music_widget_seekbars);
        mBar.setOnClickListener(this);
        mBar.setMax(100);
        mBar.setProgress(0);
        mBar.setOnTouchListener((v, event) -> true);//禁止进度条拖动


        mPlayStateImageView = view.findViewById(R.id.music_widget_play);
        mPlayStateImageView.setOnClickListener(this);
        view.findViewById(R.id.music_widget_pre).setOnClickListener(this);
        view.findViewById(R.id.music_widget_next).setOnClickListener(this);

        setOnClickListener(this);

        ivLoadnim = view.findViewById(R.id.img_song_art_bg);
        //ivLoadnim.setOnClickListener(this);

        setCurMusicState(mediaControl.sendStrToHost(AwellTool.MUSIC.GET_STATE).equals("true"), MUSIC);
    }

    public void setCarPlayData(String zlinStatus) {
        if ("DISCONNECT".equals(zlinStatus) || "MAIN_AUDIO_STOP".equals(zlinStatus)) {
            setCurMusicState(false, OTHER_MUSIC);
        } else if ("MAIN_AUDIO_START".equals(zlinStatus)) {
            setCurMusicState(true, OTHER_MUSIC);
        }
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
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
                if (mediaControl.sendStrToHost(AwellTool.BT.GET_STATE).equals("true")) {
                    mediaControl.sendStrToHost(AwellTool.BT.PAUSE);
                } else {
                    mediaControl.sendStrToHost(AwellTool.BT.PLAY);
                }
            } else {
                mediaControl.sendTogglePlayPause();
            }*/
        } else if (id == R.id.layout_music_widget) {
           // if (currentMedia == MUSIC) {
                startActivity("com.awell.localmusic");
           /* } else if (currentMedia == BT) {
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
            if (isboot) {
                android.provider.Settings.System.putString(mContext.getContentResolver(),
                        pkg.contains("com.autonavi") ? "boot_apk1" : "boot_apk2", pkg);
            }
            mContext.startActivity(intent);
        }
    }

    public void setMusicNameTextView(String musicname, int flag) {
        if (mMusicNameTextView != null && currentMedia == flag) {
            if (!TextUtils.isEmpty(musicname)) {
                mMusicNameTextView.setText(musicname);
            } else {
                mMusicNameTextView.setText(getResources().getString(R.string.click_play_music));
            }
        }
    }

    public void setArtistNameTextView(String artistName, int flag) {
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

    public void setMusicSeekBar(int curProgress, int totalProgress, int flag) {
        if (currentMedia == flag && mBar != null) {
            mBar.setMax(totalProgress);
            mBar.setProgress(curProgress);
        }
    }

    public void setCurMusicState(boolean musicState, int flag) {
        if (currentMedia == flag) {
            setCurMusicState(musicState);
        }
    }

    /**
     * 根据当前播放状态，切换UI
     */
    private void setCurMusicState(boolean musicState) {
        setTextEarquee(musicState);
        if (mPlayStateImageView == null) return;
        this.musicState = musicState;
        mPlayStateImageView.setImageResource(
                musicState ? R.drawable.sf_music_zanting : R.drawable.sf_music_bofang);
    }

    /**
     * 切换当前音频播放器的播放控制器
     */
    public void switchMediaController(String packName, String status, int mediaType) {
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
        try {
            pm.getPackageInfo(packageName, 0);
        } catch (PackageManager.NameNotFoundException e) {
            Toast.makeText(context, R.string.apps_no_install, Toast.LENGTH_SHORT).show();
            return false;
        }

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
