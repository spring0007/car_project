package com.launcher.ui18.adapter;

import android.content.Context;
import android.graphics.drawable.Drawable;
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
import com.launcher.ui18.R;
import com.launcher.ui18.view.IconManager;

import java.util.List;

public class AppPopAdapter extends RecyclerView.Adapter<AppPopAdapter.ViewHolder> {

    private Context mContext;
    private List<AppInfo> contentList;

    public void setContentList(List<AppInfo> contentList) {
        this.contentList.clear();
        this.contentList.addAll(contentList);
    }

    private AddSelectAppCallback addSelectAppCallback;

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
        Drawable icon = IconManager.INSTANCE.getIconByPkgName(mContext, appInfo.getPackage_name());
        holder.iv_app_icon.setImageDrawable(icon);
        holder.tv_app_name.setText(appInfo.getLabel());
        holder.ll_item.setOnClickListener(vie -> addSelectAppCallback.addAppInfo(appInfo));


    }

    @Override
    public int getItemCount() {
        return contentList.size();
    }

    public class ViewHolder extends RecyclerView.ViewHolder {

        private RelativeLayout ll_item;
        private ImageView iv_app_icon;
        private TextView tv_app_name;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            ll_item = itemView.findViewById(R.id.ll_item2);
            iv_app_icon = itemView.findViewById(R.id.iv_app_icon2);
            tv_app_name = itemView.findViewById(R.id.tv_app_name2);
        }
    }
}
