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
import com.launcher.sy_ui01.utils.IconManager;
import com.launcher.sy_ui01.R;

import java.util.List;

/**
 * “全部应用”选择框适配器：点击某一行即回调添加到收藏栏。
 */
public class AppPopAdapter extends RecyclerView.Adapter<AppPopAdapter.ViewHolder> {

    private final Context mContext;
    private final List<AppInfo> contentList;
    private final AddSelectAppCallback addSelectAppCallback;

    public AppPopAdapter(Context context, List<AppInfo> contentList,
                         AddSelectAppCallback addSelectAppCallback) {
        this.mContext = context;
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
        if (appInfo == null) {
            return;
        }
        holder.ivAppIcon.setImageDrawable(IconManager.loadAppIcon(mContext, appInfo.package_name));
        holder.tvAppName.setText(appInfo.getLabel());
        holder.itemLayout.setOnClickListener(v -> addSelectAppCallback.addAppInfo(appInfo));
    }

    @Override
    public int getItemCount() {
        return contentList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {

        private final RelativeLayout itemLayout;
        private final ImageView ivAppIcon;
        private final TextView tvAppName;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            itemLayout = itemView.findViewById(R.id.ll_item2);
            ivAppIcon = itemView.findViewById(R.id.iv_app_icon2);
            tvAppName = itemView.findViewById(R.id.tv_app_name2);
        }
    }
}
