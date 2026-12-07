package com.launcher.zy_ui09.adapter;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.RelativeLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.awell.addapp.AddSelectAppCallback;
import com.awell.addapp.AppInfo;
import com.awell.addapp.ShowPopupI;
import com.launcher.zy_ui09.R;
import com.launcher.zy_ui09.utils.IconManager;

import java.util.ArrayList;
import java.util.List;

/**
 * 桌面底部的应用图标列表。
 * 列表末尾固定为「添加应用」占位项，点击打开全量应用弹窗，长按可从列表移除。
 */
public class AppInofAdapter extends RecyclerView.Adapter<AppInofAdapter.ViewHolder> {

    /** 「添加应用」占位项的包名标识，需与 UIActivity 创建的占位 AppInfo 保持一致 */
    public static final String PLACEHOLDER_PACKAGE_NAME = "placeholder_mismatch";

    private final Context context;
    private final List<AppInfo> contentList = new ArrayList<>();
    private final ShowPopupI showPopupI;
    private final AddSelectAppCallback addSelectAppCallback;

    public AppInofAdapter(Context context, List<AppInfo> contentList,
                          ShowPopupI showPopupI, AddSelectAppCallback addSelectAppCallback) {
        this.context = context;
        this.contentList.addAll(contentList);
        this.showPopupI = showPopupI;
        this.addSelectAppCallback = addSelectAppCallback;
    }

    public void setContentList(List<AppInfo> newContentList) {
        contentList.clear();
        contentList.addAll(newContentList);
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
        if (appInfo == null) return;

        boolean isAddItem = position == contentList.size() - 1;

        if (PLACEHOLDER_PACKAGE_NAME.equals(appInfo.package_name)) {
            holder.appIcon.setImageResource(R.drawable.sf_app_add_icon);
        } else {
            holder.appIcon.setImageDrawable(
                    IconManager.INSTANCE.getAppIcon(context, appInfo.package_name));
        }

        holder.appLayout.setOnLongClickListener(view -> {
            if (isAddItem) return false;
            contentList.remove(position);
            notifyDataSetChanged();
            addSelectAppCallback.removeAppInfo(appInfo.package_name);
            return true;
        });

        holder.appLayout.setOnClickListener(view -> {
            if (isAddItem) {
                showPopupI.showPopup();
            } else {
                launchApp(appInfo.package_name);
            }
        });
    }

    @Override
    public int getItemCount() {
        return contentList.size();
    }

    private void launchApp(String packageName) {
        Intent intent = context.getPackageManager().getLaunchIntentForPackage(packageName);
        if (intent != null) {
            context.startActivity(intent);
        }
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {

        private final RelativeLayout appLayout;
        private final ImageView appIcon;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            appLayout = itemView.findViewById(R.id.app_layout);
            appIcon = itemView.findViewById(R.id.iv_app_icon);
        }
    }
}
