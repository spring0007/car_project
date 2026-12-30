package com.awell.splitwindow.utils;

import android.annotation.TargetApi;
import android.app.ActivityManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;
import android.os.SystemProperties;
import com.android.systemui.shared.system.ActivityManagerWrapper;

import java.lang.reflect.Method;
import java.util.List;

public class SplitUtils {
    public static final String PKG_NAVI_GAODE = "com.autonavi.amapauto";
    public static final String PKG_NAVI_GOOGLE = "com.google.android.apps.maps";
    public static final String PKG_NAVI_SYSTEM = "com.pve.naviguide";
    public static final String PROP_SPLIT_BACKKEY_DISABLE = "sys.awell.backkey.disable";
    public static final String PROP_SPLIT_ID = "sys.awell.sp.id";
    public static final String PROP_SPLIT_PKG = "persist.sys.awell.ff.package";
    public static final String FREEFORM_PKG_PROP = "persist.sys.lz.default_freeform_pkg";
    public static final String FREEFORM_DEFAULT_PKG = "com.awell.localmusic";
    public static final String PROP_SPLIT_TAG = "sys.awell.sp.tag";
    private static final String TAG = "awellsplitwindow_SplitUtils";

//    @TargetApi(26)
//    public static boolean checkSplit(Context context, String pkgName) {
//        String freeform_package = getSplitWindowInfo(context , PROP_SPLIT_PKG);
//        if (TextUtils.isEmpty(freeform_package)) {
//            return false;
//        }
//        if ((pkgName.equals(freeform_package) || (freeform_package.equals(PKG_NAVI_GOOGLE) && pkgName.equals(PKG_NAVI_SYSTEM))) && getRecentTaskIdByPkg(context, freeform_package) >= 0) {
//            return true;
//        }
//        return false;
//    }
//
//    public static boolean isCurSplitPackage(String curPackage, String targetPackage) {
//        if (TextUtils.isEmpty(targetPackage)) {
//            return false;
//        }
//        if (targetPackage.equals(curPackage)) {
//            return true;
//        }
//        if (PKG_NAVI_SYSTEM.equals(targetPackage)) {
//            return PKG_NAVI_GOOGLE.equals(curPackage) || "com.autonavi.amapauto".equals(curPackage);
//        }
//        return false;
//    }

    public static void startActivity(Context context, String pkg) {
        Intent intent = context.getPackageManager().getLaunchIntentForPackage(pkg);
        if (intent != null) {
            context.startActivity(intent);
        }
    }

//    public static boolean getTopApp(String pkgName, Context mContext) {
//        String topPkgName = "";
//        List<ActivityManager.RunningTaskInfo> runningTasks = ((ActivityManager) mContext.getSystemService(Context.ACTIVITY_SERVICE)).getRunningTasks(1);
//        if (runningTasks != null && !runningTasks.isEmpty()) {
//            topPkgName = runningTasks.get(0).topActivity.getPackageName();
//            Log.i(TAG, "getTopApp: " + topPkgName);
//        }
//        return pkgName.equals(topPkgName);
//    }

//    public static void checkGoogleAndReset(Context context, String pkg) {
//        if ("com.google.android.youtube".equals(pkg) || PKG_NAVI_GOOGLE.equals(pkg)) {
//            forceStopAppByPackageName(context, "com.google.android.gms");
//        }
//    }

    public static String getRealPkgName(List<String> pkgList, String pkg) {
        if (!PKG_NAVI_SYSTEM.equals(pkg)) {
            return pkg;
        }
        if (pkgList.contains("com.autonavi.amapauto")) {
            return "com.autonavi.amapauto";
        }
        if (pkgList.contains(PKG_NAVI_GOOGLE)) {
            return PKG_NAVI_GOOGLE;
        }
        return pkg;
    }

//    public static String getSplitPkg(Context context) {
//        return getSplitWindowInfo(context , PROP_SPLIT_PKG);
//    }

    public static void setSplitPkg(Context context , String pkg) {
        putSplitWindowInfo(context , PROP_SPLIT_PKG, pkg);
    }

//    public static void setSplitFocus(Context context) {
//        putSplitWindowInfo(context , "sys.awell.sp.focused", "1");
//    }

    public static void setSplitId(Context context , String id) {
        putSplitWindowInfo(context , PROP_SPLIT_ID, id);
        putSplitWindowInfo(context , PROP_SPLIT_TAG, "launcher");
    }

//    public static String getSplitId(Context context) {
//        return getSplitWindowInfo(context , PROP_SPLIT_ID);
//    }

    @TargetApi(23)
    public static int getRecentTaskIdByPkg(Context context, String pkg) {
        int taskId = -1;
        List<ActivityManager.RecentTaskInfo> mRecentTaskInfoList = ActivityManagerWrapper.getInstance().getRecentTasks(50, 0);
        int i = 0;
        while (true) {
            if (i >= mRecentTaskInfoList.size()) {
                break;
            }
            if (!(mRecentTaskInfoList.get(i) == null || mRecentTaskInfoList.get(i).topActivity == null)) {
                Log.d(TAG, "pkg = " + pkg + ",taskId = " + mRecentTaskInfoList.get(i).affiliatedTaskId);
                if (mRecentTaskInfoList.get(i).topActivity.getPackageName().equals(pkg)) {
                    taskId = mRecentTaskInfoList.get(i).affiliatedTaskId;
                    break;
                }
            }
            i++;
        }
        if (taskId <= 0) {
            List<ActivityManager.RunningTaskInfo> runinglist = ((ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE)).getRunningTasks(50);
            for (int i2 = 0; i2 < runinglist.size(); i2++) {
                if (runinglist.get(i2).topActivity.getPackageName().equals(pkg)) {
                    taskId = runinglist.get(i2).id;
                }
            }
        }
        return taskId;
    }

    public static String  getDefaultPkgFromCache(Context context) {
        String freeform_package = getFreeFormPkg(context);//getSplitWindowInfo(context , PROP_SPLIT_PKG);
        if (TextUtils.isEmpty(freeform_package)) {
            freeform_package = getDefaultPkgFromApp(context);
        } else if (isNullPackage(freeform_package)) {
            return freeform_package;
        } else {
            if (context.getPackageManager().getLaunchIntentForPackage(freeform_package) == null) {
                freeform_package = getDefaultPkgFromApp(context);
            }
        }

        putSplitWindowInfo(context , PROP_SPLIT_PKG, freeform_package);
        savePackageAndClassOfWindowRootApp(context , freeform_package);

        return freeform_package;
    }

    public static void savePackageAndClassOfWindowRootApp(Context context , String targetAppPackageName) {
        String splitClassName = getClassNameByPackageName(context , targetAppPackageName);
        if (!splitClassName.isEmpty() && !targetAppPackageName.isEmpty()) {
            ActivityManager mActivityManager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            try {
                Log.d(TAG , "savePackageAndClassOfWindowRootApp-->targetAppPackageName = "+targetAppPackageName+"  splitClassName = "+splitClassName);
                Method method = ActivityManager.class.getDeclaredMethod("setSplitWindowRootApp", String.class , String.class);
                method.invoke(mActivityManager, targetAppPackageName , splitClassName);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public static String getClassNameByPackageName(Context context , String targetPackageName) {
        // 通过包名获取此APP详细信息，包括Activities、services、versioncode、name等等
        PackageInfo packageinfo = null;
        try {
            packageinfo = context.getPackageManager().getPackageInfo(targetPackageName, 0);
        } catch (PackageManager.NameNotFoundException e) {
            e.printStackTrace();
        }
        if (packageinfo == null) {
            return "";
        }

        // 创建一个类别为CATEGORY_LAUNCHER的该包名的Intent
        Intent resolveIntent = new Intent(Intent.ACTION_MAIN, null);
        resolveIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        resolveIntent.setPackage(packageinfo.packageName);

        // 通过getPackageManager()的queryIntentActivities方法遍历
        List<ResolveInfo> resolveinfoList = context.getPackageManager().queryIntentActivities(resolveIntent, 0);
        ResolveInfo resolveinfo = null ;
        if(resolveinfoList!=null && resolveinfoList.size()>0 && resolveinfoList.iterator()!=null && resolveinfoList.iterator().hasNext()){
            resolveinfo = resolveinfoList.iterator().next();
        }
        if (resolveinfo != null) {
            Log.d(TAG , "getClassNameByPackageName()-->targetPackageName = "+targetPackageName+"  className = "+resolveinfo.activityInfo.name);
            return resolveinfo.activityInfo.name;
        }
        return "";
    }

    public static String getDefaultPkgFromApp(Context context) {
//        List<ApplicationInfo> apps = context.getPackageManager().getInstalledApplications(0);
//        for (int i = 0; i < apps.size(); i++) {
//            if (apps.get(i).packageName.equals("com.autonavi.amapauto")) {
//                Settings.System.putString(context.getContentResolver() , "curentSmallWindowPackageName" , "com.autonavi.amapauto");
//                return apps.get(i).packageName;
//            }
//            if (apps.get(i).packageName.equals(PKG_NAVI_GOOGLE)) {
//                Settings.System.putString(context.getContentResolver() , "curentSmallWindowPackageName" , PKG_NAVI_GOOGLE);
//                return apps.get(i).packageName;
//            }
//            if (apps.get(i).packageName.equals("com.zjinnova.zlink")) {
//                Settings.System.putString(context.getContentResolver() , "curentSmallWindowPackageName" , "com.zjinnova.zlink");
//                return apps.get(i).packageName;
//            }
//        }
//        return "";
        return getFreeFormPkg(context);
    }

//    public static void forceStopAppByPackageName(Context context, String packageName) {
//        Log.i(TAG, "forceStopAppByPackageName: " + packageName);
//        try {
//            Class.forName("android.app.ActivityManager").getMethod("forceStopPackage",
//                    String.class).invoke((ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE), packageName);
//        } catch (Exception e) {
//            e.printStackTrace();
//        }
//    }

    public static boolean isTopActivity(Context context, String packageName) {
        ActivityManager mActivityManager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        List<ActivityManager.RunningTaskInfo> rTasks = mActivityManager.getRunningTasks(1);
        for (ActivityManager.RunningTaskInfo task : rTasks) {
            Log.d("SystemUtils", "isTopActivity:" + packageName
                    + "|" + task.topActivity.getClassName());
            if (task.topActivity.getPackageName().equals(packageName)) {
                return true;
            }
        }
        return false;
    }

    public static void backmoveTaskToStack(Context context, String packagename) {
        ActivityManager mActivityManager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        List<ActivityManager.RunningTaskInfo> rti = mActivityManager.getRunningTasks(20);
        try {
            for (int i = 0; i < rti.size(); i++) {
                if (rti.get(i).baseActivity.getPackageName().contains(packagename)) {
//                    mActivityManager.moveTaskToBack(rti.get(i).id);
                    Method method = ActivityManager.class.getDeclaredMethod("moveTaskToBack", int.class , boolean.class);
                    method.invoke(mActivityManager, rti.get(i).id , false);
                    return;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static boolean isNullPackage(String packageName) {
        return "NULL".equals(packageName);
    }

    public static void setBackKeyDisable(Context context, boolean disable) {
        if (disable) {
            putSplitWindowInfo(context , PROP_SPLIT_BACKKEY_DISABLE, "1");
        } else {
            putSplitWindowInfo(context , PROP_SPLIT_BACKKEY_DISABLE, "0");
        }
    }

    /*
     * 用来保存三分屏窗口的相关数据和参数等
     * */
    public static SharedPreferences mSharedPreferences;
    public static SharedPreferences.Editor mEditor;

    public static SharedPreferences.Editor getSharedPreferencesEditor(Context context) {
        if (context != null) {
            if (mSharedPreferences == null) {
                mSharedPreferences = context.getSharedPreferences("split_window_info", Context.MODE_PRIVATE);
            }
            if (mSharedPreferences != null) {
                return mSharedPreferences.edit();
            }
        }
        return null;
    }

    public static SharedPreferences getSharedPreferences(Context context) {
        if (context != null) {
            return context.getSharedPreferences("split_window_info", Context.MODE_PRIVATE);
        }
        return null;
    }

    public static void putSplitWindowInfo(Context context , String splitWindowInfokey , String splitWindowInfoValue) {
        if (mEditor == null) {
            mEditor = getSharedPreferencesEditor(context);
        }

        if (mEditor != null) {
            mEditor.putString(splitWindowInfokey, splitWindowInfoValue);
            mEditor.apply();

            if (PROP_SPLIT_PKG.equals(splitWindowInfokey)) { //如果是三分屏窗口包名应用字段，那么就把窗口应用的包名存入settings，以便于别的应用，也可以使用，并做处理
                Settings.System.putString(context.getContentResolver(), PROP_SPLIT_PKG , splitWindowInfoValue);
                setFreeFormPkg(splitWindowInfoValue);
            }
        }
    }

//    public static String getSplitWindowInfo(Context context , String splitWindowInfokey) {
//        if (mSharedPreferences == null) {
//            mSharedPreferences = getSharedPreferences(context);
//        }
//        if (mSharedPreferences != null) {
//            return mSharedPreferences.getString(splitWindowInfokey,"");
//        }
//        return "";
//    }

    private static void setFreeFormPkg(String pkg) {
        if (TextUtils.isEmpty(pkg)) {
            return;
        }
        Log.d(TAG, "setFreeFormPkg: " + pkg);
        SystemProperties.set(FREEFORM_PKG_PROP, pkg);
    }
    private static String getFreeFormPkg(Context context ) {
        return SystemProperties.get(FREEFORM_PKG_PROP, FREEFORM_DEFAULT_PKG);
    }

}
