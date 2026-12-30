package com.launcher.sy_ui01.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.awell.addapp.AddSelectAppCallback;
import com.awell.addapp.AppInfo;
import com.awell.addapp.ShowPopupI;
import com.launcher.sy_ui01.utils.IconManager;
import com.launcher.sy_ui01.R;

import java.util.ArrayList;
import java.util.List;

/**
 * 桌面收藏栏适配器：普通应用点击启动，长按移除；最后一个“添加”占位项点击弹出应用列表。
 */
public class AppInofAdapter extends RecyclerView.Adapter<AppInofAdapter.ViewHolder> {

    /** 与 MainActivity#createPlaceholder 约定的占位包名 */
    public static final String PLACEHOLDER_PACKAGE = "placeholder_mismatch";

    /** 普通应用点击回调，实际启动（含分屏判断）由宿主 Activity 实现 */
    public interface OnAppClickListener {
        void onAppClick(String packageName);
    }

    private final Context mContext;
    private final List<AppInfo> contentList = new ArrayList<>();
    private final ShowPopupI showPopupI;
    private final AddSelectAppCallback addSelectAppCallback;
    private final OnAppClickListener onAppClickListener;

    public AppInofAdapter(Context context, List<AppInfo> contentList,
                          ShowPopupI showPopupI, AddSelectAppCallback addSelectAppCallback,
                          OnAppClickListener onAppClickListener) {
        this.mContext = context;
        if (contentList != null) {
            this.contentList.addAll(contentList);
        }
        this.showPopupI = showPopupI;
        this.addSelectAppCallback = addSelectAppCallback;
        this.onAppClickListener = onAppClickListener;
    }

    public void setContentList(List<AppInfo> contentList) {
        this.contentList.clear();
        if (contentList != null) {
            this.contentList.addAll(contentList);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.layout_app_rv_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AppInfo appInfo = contentList.get(position);
        if (appInfo == null) {
            return;
        }

        if (isPlaceholder(appInfo)) {
            holder.ivAppIcon.setImageResource(R.drawable.collect_add);
        } else {
            holder.ivAppIcon.setImageDrawable(IconManager.loadAppIcon(mContext, appInfo.package_name));
        }
        holder.ivAppIconBg.setBackground(appInfo.getIcon_bg());

        holder.appLayout.setOnClickListener(v -> onItemClick(appInfo));
        holder.appLayout.setOnLongClickListener(v -> onItemLongClick(appInfo));
    }

    private void onItemClick(AppInfo appInfo) {
        if (isPlaceholder(appInfo)) {
            showPopupI.showPopup();
            return;
        }
        if (appInfo.package_name == null) {
            return;
        }
        if (onAppClickListener != null) {
            onAppClickListener.onAppClick(appInfo.package_name);
        }
    }

    private boolean onItemLongClick(AppInfo appInfo) {
        if (isPlaceholder(appInfo) || appInfo.package_name == null) {
            return false;
        }
        addSelectAppCallback.removeAppInfo(appInfo.package_name);
        return true;
    }

    private static boolean isPlaceholder(AppInfo appInfo) {
        return appInfo != null && PLACEHOLDER_PACKAGE.equals(appInfo.package_name);
    }

    @Override
    public int getItemCount() {
        return contentList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {

        private final RelativeLayout appLayout;
        private final ImageView ivAppIcon;
        private final ImageView ivAppIconBg;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            appLayout = itemView.findViewById(R.id.app_layout);
            ivAppIcon = itemView.findViewById(R.id.iv_app_icon);
            ivAppIconBg = itemView.findViewById(R.id.iv_app_icon_bg);
        }
    }
}
