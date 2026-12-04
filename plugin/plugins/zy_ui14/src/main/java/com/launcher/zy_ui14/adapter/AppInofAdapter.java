package com.launcher.zy_ui14.adapter;


import android.content.Context;
import android.content.Intent;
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
import com.launcher.zy_ui14.R;
import com.launcher.zy_ui14.utils.IconManager;

import java.util.ArrayList;
import java.util.List;

public class AppInofAdapter extends RecyclerView.Adapter<AppInofAdapter.ViewHolder> {

    private final Context mContext;
    private final List<AppInfo> contentList = new ArrayList<>();
    private final ShowPopupI showPopupI;
    private final AddSelectAppCallback addSelectAppCallback;

    public AppInofAdapter(Context context, List<AppInfo> contentList, ShowPopupI showPopupI,
                          AddSelectAppCallback addSelectAppCallback) {
        this.contentList.addAll(contentList);
        this.mContext = context;
        this.showPopupI = showPopupI;
        this.addSelectAppCallback = addSelectAppCallback;
    }

    public void setContentList(List<AppInfo> contentList) {
        this.contentList.clear();
        this.contentList.addAll(contentList);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.layout_app_rv_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AppInfo appInfo = contentList.get(position);
        if (appInfo == null) return;

        if ("placeholder_mismatch".equals(appInfo.package_name)) {
            holder.iv_app_icon.setImageResource(R.drawable.sf_app_add_icon);
        } else {
            // IconManager 内部已回退到系统图标，这里不需要再兜底
            holder.iv_app_icon.setImageDrawable(IconManager.INSTANCE.getAppIcon(mContext, appInfo.package_name));
        }
        holder.tv_app_name.setText(appInfo.getLabel());
        holder.iv_app_icon_bg.setBackground(appInfo.getIcon_bg());

        holder.iv_app_layout.setOnLongClickListener(view -> {
            contentList.remove(position);
            notifyDataSetChanged();
            addSelectAppCallback.removeAppInfo(appInfo.package_name);
            return true;
        });

        holder.iv_app_layout.setOnClickListener(view -> {
            if (appInfo.package_name == null) return;
            Intent intent = mContext.getPackageManager().getLaunchIntentForPackage(appInfo.package_name);
            if (intent != null) {
                mContext.startActivity(intent);
            }
        });

        // 最后一项是"添加应用"占位符，点击弹出应用列表，长按不响应
        if (position == contentList.size() - 1) {
            holder.iv_app_layout.setOnClickListener(view -> showPopupI.showPopup());
            holder.iv_app_layout.setOnLongClickListener(view -> false);
        }
    }

    @Override
    public int getItemCount() {
        return contentList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {

        private final RelativeLayout iv_app_layout;
        private final ImageView iv_app_icon, iv_app_icon_bg;
        private final TextView tv_app_name;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            iv_app_icon = itemView.findViewById(R.id.iv_app_icon);
            tv_app_name = itemView.findViewById(R.id.tv_app_name);
            iv_app_icon_bg = itemView.findViewById(R.id.iv_app_icon_bg);
            iv_app_layout = itemView.findViewById(R.id.app_layout);
        }
    }
}
