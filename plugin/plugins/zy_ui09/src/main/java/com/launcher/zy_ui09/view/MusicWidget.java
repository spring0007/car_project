package com.launcher.zy_ui09.view;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.Log;
import android.view.View;
import android.view.View.OnClickListener;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;

import com.awell.control.AwellMediaControl;
import com.awell.launcher2.EarqueeTextView;
import com.awell.library.AwellTool;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.launcher.zy_ui09.R;
import com.launcher.zy_ui09.utils.AppLauncher;

/**
 * 音乐卡片控件：展示歌曲名 / 专辑封面，并转发上一首、下一首、播放暂停指令。
 */
public class MusicWidget extends ConstraintLayout implements OnClickListener {

    private static final String TAG = "MusicWidgetLog";
    private static final String LOCAL_MUSIC_PACKAGE = "com.awell.localmusic";

    public static final int MUSIC = 0;
    public static final int OTHER_MUSIC = 4;

    public static final String OTHER_MUSIC_PLAY_IMAGE = "other_music_playImage";

    private Context context;
    private AwellMediaControl mediaControl;

    private EarqueeTextView musicNameView;
    private ImageView albumArtView;
    private ImageView playStateView;
    private ImageView previousView;
    private ImageView nextView;

    /** 当前媒体源，与 {@link #setCurMusicState(boolean, int)} 的 mediaType 对应 */
    private int currentMedia = MUSIC;
    private boolean playing;

    private final RequestListener<Drawable> glideListener = new RequestListener<Drawable>() {
        @Override
        public boolean onLoadFailed(@Nullable GlideException e, @Nullable Object model,
                                    @NonNull Target<Drawable> target, boolean isFirstResource) {
            if (e != null) {
                Log.e(TAG, "Glide load uri failed: " + e.getMessage());
                return true;
            }
            return false;
        }

        @Override
        public boolean onResourceReady(@NonNull Drawable resource, @NonNull Object model,
                                       Target<Drawable> target, @NonNull DataSource dataSource,
                                       boolean isFirstResource) {
            return false;
        }
    };

    public MusicWidget(Context context, AttributeSet attrs) {
        super(context, attrs);
        this.context = context;
    }

    /**
     * 绑定子控件并注册点击事件，必须在 {@link #setMediaLibrary(AwellMediaControl)} 之后调用。
     */
    public void bindViews(Context context) {
        this.context = context;

        musicNameView = findViewById(R.id.music_widget_music_name);
        albumArtView = findViewById(R.id.img_song_art_bg);
        playStateView = findViewById(R.id.music_widget_play);
        previousView = findViewById(R.id.music_widget_pre);
        nextView = findViewById(R.id.music_widget_next);

        playStateView.setOnClickListener(this);
        previousView.setOnClickListener(this);
        nextView.setOnClickListener(this);
        setOnClickListener(this);
    }

    public void setMediaLibrary(AwellMediaControl mediaControl) {
        this.mediaControl = mediaControl;
    }

    /** 查询宿主当前播放状态，初始化播放/暂停图标。 */
    public void refreshPlaybackState() {
        boolean isPlaying = "true".equals(mediaControl.sendStrToHost(AwellTool.MUSIC.GET_STATE));
        setCurMusicState(isPlaying, MUSIC);
    }

    @Override
    public void onClick(View v) {
        int id = v.getId();
        if (id == R.id.music_widget_next) {
            mediaControl.sendStrToHost(AwellTool.MUSIC.NEXT);
        } else if (id == R.id.music_widget_pre) {
            mediaControl.sendStrToHost(AwellTool.MUSIC.PREVIOUS);
        } else if (id == R.id.music_widget_play) {
            mediaControl.sendStrToHost(playing ? AwellTool.MUSIC.PAUSE : AwellTool.MUSIC.PLAY);
        } else if (id == R.id.layout_music_widget) {
            AppLauncher.launch(context, LOCAL_MUSIC_PACKAGE);
        }
    }

    /**
     * 处理 CarPlay / Auto 的连接状态广播。
     * 连接、发现手机等事件不改变播放状态，只有音频停止 / 开始才刷新 UI。
     */
    public void setCarPlayData(String zlinkStatus, String phoneMode) {
        Log.d(TAG, "setCarPlayData status=" + zlinkStatus + ", phoneMode=" + phoneMode);
        if ("DISCONNECT".equals(zlinkStatus) || "MAIN_AUDIO_STOP".equals(zlinkStatus)) {
            setCurMusicState(false, OTHER_MUSIC);
        } else if ("MAIN_AUDIO_START".equals(zlinkStatus)) {
            setCurMusicState(true, OTHER_MUSIC);
        }
    }

    /**
     * 切换到新的播放源。当前主题只支持本地音乐，其他播放源按本地音乐处理。
     */
    public void switchMediaController(String status) {
        if (!"start".equals(status)) return;

        currentMedia = MUSIC;
        setCurMusicState(true);
    }

    public void setMusicNameTextView(String musicName, int mediaType) {
        if (musicNameView == null || currentMedia != mediaType) return;

        musicNameView.setText(TextUtils.isEmpty(musicName)
                ? getResources().getString(R.string.click_play_music)
                : musicName);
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
                .addListener(glideListener)
                .circleCrop()
                .placeholder(R.drawable.ablum_bg)
                .error(R.drawable.ablum_bg)
                .into(albumArtView);
    }

    @SuppressLint("UseCompatLoadingForDrawables")
    private void setDefaultImage() {
        albumArtView.setImageDrawable(context.getDrawable(R.drawable.ablum_bg));
    }

    public void setCurMusicState(boolean isPlaying, int mediaType) {
        if (currentMedia == mediaType) {
            setCurMusicState(isPlaying);
        }
    }

    /** 根据播放状态切换暂停 / 播放图标与歌名跑马灯 */
    private void setCurMusicState(boolean isPlaying) {
        setMarqueeEnabled(isPlaying);
        if (playStateView == null) return;

        playing = isPlaying;
        playStateView.setImageResource(
                isPlaying ? R.drawable.sf_music_zanting : R.drawable.sf_music_bofang);
    }

    private void setMarqueeEnabled(boolean enabled) {
        if (musicNameView != null) {
            musicNameView.setMarqueeEnabled(enabled);
        }
    }
}
