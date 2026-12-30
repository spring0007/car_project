package com.awell.splitwindow.provider;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;
import com.alibaba.fastjson.JSON;
import java.util.ArrayList;
import java.util.List;

public class AppContainerCache {
    public static final String KEY_CUSTOM_APP_LIST = "key_custom_app_list";
    private static final String sSharedPreferencesKey = "com.awell.splitwindow.prefs";
    private List<String> mDefaultPackgeList = new ArrayList();
    SharedPreferences mSp;

    public AppContainerCache(Context context) {
        this.mSp = context.getSharedPreferences(sSharedPreferencesKey, 0);
    }

    public void saveList(List<String> appList) {
        SharedPreferences.Editor editor = this.mSp.edit();
        editor.putString(KEY_CUSTOM_APP_LIST, JSON.toJSONString(appList));
        editor.commit();
    }

    public List<String> getAppList() {
        List<String> result = new ArrayList<>();
        String applistStr = this.mSp.getString(KEY_CUSTOM_APP_LIST, "");
        if (!TextUtils.isEmpty(applistStr)) {
            result = (ArrayList) JSON.parseArray(applistStr, String.class);
        }
        if (result == null || result.isEmpty()) {
            return getDefaultList();
        }
        return result;
    }

    public String getAppByIndex(int index) {
        List<String> result = getAppList();
        if (result.size() <= index) {
            return getDefaultList().get(0);
        }
        return result.get(index);
    }

    public void setDefaultPackageList(List<String> packageList) {
        if (packageList != null && !packageList.isEmpty()) {
            this.mDefaultPackgeList.clear();
            this.mDefaultPackgeList.addAll(packageList);
        }
    }

    private List<String> getDefaultList() {
        if (!this.mDefaultPackgeList.isEmpty()) {
            return this.mDefaultPackgeList;
        }
        List<String> result = new ArrayList<>();
        result.add("com.autonavi.amapauto");
        result.add("com.android.gallery3d");
        return result;
    }

    public String getNextPackage() {
        List<String> defaultList = getDefaultList();
        for (String packageName : this.mDefaultPackgeList) {
            defaultList.remove(packageName);
        }
        if (defaultList.size() > 0) {
            return defaultList.get(0);
        }
        return "";
    }
}
