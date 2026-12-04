package com.launcher.zy_ui14.adapter;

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
import com.launcher.zy_ui14.R;
import com.launcher.zy_ui14.utils.IconManager;

import java.util.List;

public class AppPopAdapter extends RecyclerView.Adapter<AppPopAdapter.ViewHolder> {

    private final Context mContext;
    private final List<AppInfo> contentList;
    private final AddSelectAppCallback addSelectAppCallback;

    public AppPopAdapter(Context context, List<AppInfo> contentList, AddSelectAppCallback addSelectAppCallback) {
        this.contentList = contentList;
        this.mContext = context;
        this.addSelectAppCallback = addSelectAppCallback;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(mContext).inflate(R.layout.layout_pop_app_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AppInfo appInfo = contentList.get(position);

        // IconManager 内部已回退到系统图标，这里不需要再兜底
        holder.iv_app_icon.setImageDrawable(IconManager.INSTANCE.getAppIcon(mContext, appInfo.package_name));
        holder.tv_app_name.setText(appInfo.getLabel());

        holder.ll_item.setOnClickListener(view -> addSelectAppCallback.addAppInfo(appInfo));
    }

    @Override
    public int getItemCount() {
        return contentList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {

        private final RelativeLayout ll_item;
        private final ImageView iv_app_icon;
        private final TextView tv_app_name;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            ll_item = itemView.findViewById(R.id.ll_item2);
            iv_app_icon = itemView.findViewById(R.id.iv_app_icon2);
            tv_app_name = itemView.findViewById(R.id.tv_app_name2);
        }
    }
}
