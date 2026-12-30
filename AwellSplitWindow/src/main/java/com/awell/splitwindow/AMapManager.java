package com.awell.splitwindow;

import android.annotation.TargetApi;
import android.app.ActivityOptions;
import android.content.Context;
import android.content.Intent;
import com.android.systemui.shared.system.ActivityManagerWrapper;
import com.awell.splitwindow.utils.SplitUtils;
import java.util.ArrayList;
import java.util.List;

public class AMapManager {
    public static final String AMAP_PACKAGE = "com.autonavi.amapauto";
    private Status mCurStatus = Status.UnKnow;
    public List<ReceiverItem> mEnterMenuItemList = new ArrayList();
    public List<ReceiverItem> mQuitMenuItemList = new ArrayList();
    private Context mContext;

    enum Status {
        UnKnow,
        EnterMenu,
        QuitMenu
    }

    private static class HolderClass {
        private static final AMapManager instance = new AMapManager();

        private HolderClass() {
        }
    }

    public static AMapManager getInstance() {
        return HolderClass.instance;
    }

    public AMapManager() {
        this.mEnterMenuItemList.add(new ReceiverItem(10019, 47));
        this.mQuitMenuItemList.add(new ReceiverItem(10019, 46));
    }

    public void setContext(Context context) {
        mContext = context;
    }

    public void start(String packageName) {
        if (!"com.autonavi.amapauto".equals(packageName)) {
            this.mCurStatus = Status.UnKnow;
            SplitUtils.setBackKeyDisable(mContext , false);
        } else if (this.mCurStatus == Status.UnKnow) {
            SplitUtils.setBackKeyDisable(mContext , true);
        }
    }

    @TargetApi(26)
    public void enterFull(Context context) {
        boolean bhastaskid;
        if (!"com.autonavi.amapauto".equals(SplitManager.getInstance().getCurSplitPkg())) {
            return;
        }
        if (SplitUtils.isTopActivity(context, "com.autonavi.amapauto")) {
            SplitManager.getInstance().enterFullMode(context, false);
            return;
        }
        int taskId = SplitUtils.getRecentTaskIdByPkg(context, "com.autonavi.amapauto");
        if (taskId >= 0) {
            bhastaskid = true;
        } else {
            bhastaskid = false;
        }
        ActivityOptions options = ActivityOptions.makeBasic();
        options.setLaunchDisplayId(0);
        if (!bhastaskid) {
            Intent intent = context.getPackageManager().getLaunchIntentForPackage("com.autonavi.amapauto");
            if (intent != null) {
                intent.addFlags(268435456);
                context.startActivity(intent, options.toBundle());
                return;
            }
            return;
        }
        ActivityManagerWrapper.getInstance().startActivityFromRecents(taskId, options);
    }

    public boolean checkSplit() {
        if (!"com.autonavi.amapauto".equals(SplitManager.getInstance().getCurSplitPkg())) {
            return false;
        }
        SplitManager.getInstance().onResume(true);
        return true;
    }

    public void setReceiverCode(int key, int value) {
        if ("com.autonavi.amapauto".equals(SplitManager.getInstance().getCurSplitPkg())) {
            ReceiverItem receiverItem = new ReceiverItem(key, value);
            if (this.mEnterMenuItemList.contains(receiverItem)) {
                this.mCurStatus = Status.EnterMenu;
                SplitUtils.setBackKeyDisable(mContext , false);
            } else if (this.mQuitMenuItemList.contains(receiverItem)) {
                this.mCurStatus = Status.QuitMenu;
                SplitUtils.setBackKeyDisable(mContext , true);
            }
        }
    }

    private static class ReceiverItem {
        int key;
        int value;

        public ReceiverItem(int key2, int value2) {
            this.key = key2;
            this.value = value2;
        }

        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (o == null || getClass() != o.getClass()) {
                return false;
            }
            ReceiverItem that = (ReceiverItem) o;
            return this.key == that.key && this.value == that.value;
        }

        public int hashCode() {
            return 0;
        }
    }
}
