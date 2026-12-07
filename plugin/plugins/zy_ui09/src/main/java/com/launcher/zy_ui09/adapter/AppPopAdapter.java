package com.launcher.zy_ui09.adapter;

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
import com.launcher.zy_ui09.R;
import com.launcher.zy_ui09.utils.IconManager;

import java.util.List;

/**
 * 全量应用弹窗的网格适配器，点击条目会把应用加入桌面列表。
 */
public class AppPopAdapter extends RecyclerView.Adapter<AppPopAdapter.ViewHolder> {

    private final Context context;
    private final List<AppInfo> contentList;
    private final AddSelectAppCallback addSelectAppCallback;

    public AppPopAdapter(Context context, List<AppInfo> contentList,
                         AddSelectAppCallback addSelectAppCallback) {
        this.context = context;
        this.contentList = contentList;
        this.addSelectAppCallback = addSelectAppCallback;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.layout_pop_app_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AppInfo appInfo = contentList.get(position);

        holder.appIcon.setImageDrawable(
                IconManager.INSTANCE.getAppIcon(context, appInfo.package_name));
        holder.appName.setText(appInfo.getLabel());

        holder.item.setOnClickListener(view -> addSelectAppCallback.addAppInfo(appInfo));
    }

    @Override
    public int getItemCount() {
        return contentList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {

        private final RelativeLayout item;
        private final ImageView appIcon;
        private final TextView appName;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            item = itemView.findViewById(R.id.ll_item2);
            appIcon = itemView.findViewById(R.id.iv_app_icon2);
            appName = itemView.findViewById(R.id.tv_app_name2);
        }
    }
}
