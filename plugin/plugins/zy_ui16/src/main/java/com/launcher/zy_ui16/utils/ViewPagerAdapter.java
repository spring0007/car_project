package com.launcher.zy_ui16.utils;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.awell.library.util.PageData;
import com.launcher.zy_ui16.MainActivity;
import com.launcher.zy_ui16.R;
import com.launcher.zy_ui16.view.MusicWidget;

import java.util.List;

public class ViewPagerAdapter extends RecyclerView.Adapter<ViewPagerAdapter.ViewPagerViewHolder> {

    private List<PageData> pageDataList;
    private View.OnClickListener listener;
    private MainActivity activity;



    public ViewPagerAdapter(List<PageData> pageDataList, View.OnClickListener listener,MainActivity activity) {
        this.pageDataList = pageDataList;
        this.listener = listener;
        this.activity = activity;
    }

    @NonNull
    @Override
    public ViewPagerViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(viewType, parent, false);
        return new ViewPagerViewHolder(view);

    }

    @Override
    public void onBindViewHolder(@NonNull ViewPagerViewHolder holder, int position) {
        // 根据位置设置不同页面的控件监听器
        if (position == 0) {
            // 第一页的控件
            setListener(holder.itemView, R.id.navigation_iv);
            setListener(holder.itemView, R.id.music_iv);
            setListener(holder.itemView, R.id.radio_iv);
            setListener(holder.itemView, R.id.date_time_iv);
            MusicWidget musicWidget = holder.itemView.findViewById(R.id.music_widget_layout);
            activity.setPageOneView(holder.itemView);
            activity.setMusicWidget(musicWidget);
        } else if (position == 1) {
            // 第二页的控件
            setListener(holder.itemView, R.id.video_iv);
            setListener(holder.itemView, R.id.gallery_iv);
            setListener(holder.itemView, R.id.chrome_iv);
            setListener(holder.itemView, R.id.play_store_iv);
        }else if (position == 2) {
            // 第三页的控件
            setListener(holder.itemView, R.id.screen_saver_iv);
            setListener(holder.itemView, R.id.settings_iv);
            setListener(holder.itemView, R.id.eq_iv);
            setListener(holder.itemView, R.id.manual_iv);
        }
    }

    private void setListener(View parent, int viewId) {
        View view = parent.findViewById(viewId);
        if (view != null && listener != null) {
            view.setOnClickListener(listener);
        }
    }

    @Override
    public void onViewRecycled(@NonNull ViewPagerViewHolder holder) {
        super.onViewRecycled(holder);
        holder.itemView.setScaleX(1f);
        holder.itemView.setScaleY(1f);
        holder.itemView.setAlpha(1f);
        holder.itemView.setTranslationX(0f);
        holder.itemView.setTranslationZ(0f);
        activity.clearPageOneView(holder.itemView);
    }

    @Override
    public int getItemViewType(int position) {
        return  pageDataList.get(position).getLayoutResId();
    }

    @Override
    public int getItemCount() {
        return pageDataList.size();
    }

    static class ViewPagerViewHolder extends RecyclerView.ViewHolder {
        public ViewPagerViewHolder(@NonNull View itemView) {
            super(itemView);
        }
    }

}
