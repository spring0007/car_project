package com.launcher.zy_ui10.adapter;


import static com.awell.utils.FreeformUtils.SETTINGS_FREEFORM_APP_PACKAGE_NAME;

import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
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
import com.awell.library.util.SystemUIClient;
import com.launcher.zy_ui10.R;
import com.launcher.zy_ui10.utils.IconManager;

import java.util.ArrayList;
import java.util.List;

public class AppInofAdapter extends RecyclerView.Adapter<AppInofAdapter.ViewHolder> {

    private static final String PLACEHOLDER_PACKAGE = "placeholder_mismatch";

    private final Context mContext;
    private final List<AppInfo> contentList = new ArrayList<>();
    private final ShowPopupI showPopupI;
    private final AddSelectAppCallback addSelectAppCallback;
    private SystemUIClient systemUIClient;

    public AppInofAdapter(Context context, List<AppInfo> contentList, ShowPopupI showPopupI,
                          AddSelectAppCallback addSelectAppCallback) {
        this.contentList.addAll(contentList);
        this.mContext = context;
        this.showPopupI = showPopupI;
        this.addSelectAppCallback = addSelectAppCallback;
    }

    public void setSystemUIClient(SystemUIClient systemUIClient) {
        this.systemUIClient = systemUIClient;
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

        if (PLACEHOLDER_PACKAGE.equals(appInfo.package_name)) {
            holder.iv_app_icon.setImageResource(R.drawable.sf_app_add_icon);
        } else {
            holder.iv_app_icon.setImageDrawable(IconManager.INSTANCE.getAppIcon(mContext, appInfo.package_name));
        }

        holder.iv_app_layout.setOnLongClickListener(view -> {
            contentList.remove(position);
            notifyDataSetChanged();
            addSelectAppCallback.removeAppInfo(appInfo.package_name);
            return true;
        });

        holder.iv_app_layout.setOnClickListener(v -> {
            Intent intent = mContext.getPackageManager().getLaunchIntentForPackage(appInfo.package_name);
            String pkg = Settings.System.getString(mContext.getContentResolver(), SETTINGS_FREEFORM_APP_PACKAGE_NAME);

            if (pkg != null && !pkg.isEmpty() && appInfo.package_name.contains(pkg) && systemUIClient != null) {
                systemUIClient.fullScreenFreeform();
            } else if (intent != null) {
                mContext.startActivity(intent);
            }
        });

        // 列表最后一项是「添加应用」占位符：点击打开应用选择弹窗，不响应长按删除
        if (position == contentList.size() - 1) {
            holder.iv_app_layout.setOnClickListener(v -> showPopupI.showPopup());
            holder.iv_app_layout.setOnLongClickListener(view -> false);
        }
    }

    @Override
    public int getItemCount() {
        return contentList.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {

        private final RelativeLayout iv_app_layout;
        private final ImageView iv_app_icon;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            iv_app_icon = itemView.findViewById(R.id.iv_app_icon);
            iv_app_layout = itemView.findViewById(R.id.app_layout);
        }
    }
}
