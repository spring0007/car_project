package com.awell.splitwindow.utils;

import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class BaonyUtils {
    public static final String BaonyPkg_1 = "com.baony.avm360";
    public static final String BaonyPkg_2 = "com.pve.awell360view";
    private static final String TAG = "awellsplitwindow_BaonyUtils";

    public static boolean checkIsBaonyApp(String pkg) {
        if (BaonyPkg_1.equals(pkg) || BaonyPkg_2.equals(pkg)) {
            return true;
        }
        return false;
    }

    public static boolean checkIsBaonyAppRecent(Context context) {
        if (SplitUtils.getRecentTaskIdByPkg(context, BaonyPkg_1) <= 0 && SplitUtils.getRecentTaskIdByPkg(context, BaonyPkg_2) <= 0) {
            return false;
        }
        return true;
    }

    public static void show(Context context, int width, int height, int displayId) {
        Log.i(TAG, "show: splitId:" + displayId + ",width:" + width + ",height:" + height);
        sendCmd(context, 1, new int[]{displayId, 0, 0, width, height});
    }

    public static void hide(Context context) {
        sendCmd(context, 2, null);
    }

    public static void dismiss(Context context) {
        Log.i(TAG, "dismiss: ");
        sendCmd(context, 3, null);
    }

    public static void takePhoto(Context context) {
        sendCmd(context, 4, null);
    }

    public static void switchCamera(Context context) {
        sendCmd(context, 5, null);
    }

    public static void sendCmd(Context context, int type, int[] param) {
        Intent intent = new Intent("awell_launcher_window_action");
        intent.putExtra("action_type", type);
        intent.putExtra("action_param", param);
        context.sendBroadcast(intent);
    }
}
