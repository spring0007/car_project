package com.awell.utils;

import static com.awell.launcher2.Launcher.INTENT_EXTRA_IGNORE_LAUNCH_ANIMATION;
import static com.awell.launcher2.LauncherApplication.getmAppContext;
import static com.awell.launcher2.LauncherApplication.mAppContext;

import android.app.ActivityOptions;
import android.app.WallpaperManager;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.AssetManager;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.os.Parcelable;
import android.os.SystemProperties;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.awell.addapp.AppInfo;
import com.awell.launcher.library.R;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class Utils {

    private static final String TAG = Utils.class.getSimpleName();
    /**
     * 不需要显示的应用
     */
    public static List<String> filterAppPackageName = Arrays.asList("com.mediatek.gba"
            , "com.mediatek.ims"
            , "com.mediatek.ppl"
            , "com.android.cts.priv.ctsshim"
            , "com.android.providers.telephony"
            , "com.android.providers.calendar"
            , "com.android.providers.media"
            , "com.mediatek.fwk.plugin"
            , "com.mediatek.location.lppe.main"
            , "com.android.wallpapercropper"
            , "com.android.launcher"
            , "cn.awell.factorytest"
            , "com.mediatek.photopicker"
            , "com.android.documentsui"
            , "android.auto_generated_rro__"
            , "com.android.externalstorage"
            , "com.mediatek.ygps"
            , "com.mediatek.simprocessor"
            , "com.android.htmlviewer"
            , "com.android.companiondevicemanager"
            , "com.android.mms.service"
            , "com.android.providers.downloads"
            , "com.awell.testmode"
            , "com.awell.interfacesettings"
            , "com.mediatek.engineermode"
            , "com.mediatek.omacp"
            , "com.android.providers.applications"
            , "com.mediatek.galleryfeature.stereo.segment.copypaste"
            , "com.android.soundrecorder"
            , "com.mediatek.wfo.impl"
            , "com.android.defcontainer"
            , "com.android.providers.downloads.ui"
            , "com.android.pacprocessor"
            , "com.android.certinstaller"
            , "com.android.carrierconfig"
            , "android"
            , "com.android.contacts"
            , "com.android.mms"
            , "com.android.mtp"
            , "com.android.backupconfirm"
            , "com.mediatek.security"
            , "com.mediatek.bluetooth.dtt"
            , "com.txznet.txzsetting"
            , "com.android.provision"
            , "com.android.statementservice"
            , "com.mediatek.mdmlsample"
            , "com.mediatek.providers.drm"
            , "com.txznet.txz"
            , "com.android.providers.settings"
            , "com.android.sharedstoragebackup"
            , "com.txznet.adapter"
            , "com.android.printspooler"
            , "com.android.dreams.basic"
            , "com.android.webview"
            , "com.android.inputdevices"
            , "com.mediatek"
            , "com.example"
            , "com.mediatek.galleryfeature.stereo.segment.background"
            , "com.awell.screensaver"
            , "android.ext.shared"
            , "com.android.onetimeinitializer"
            , "com.awell.keystudy"
            , "com.android.server.telecom"
            , "com.awell.eqselect"
            , "com.mediatek.fancycolor"
            , "com.android.keychain"
            , "com.android.printservice.recommendation"
            , "com.android.galleryd"
            , "android.ext.services"
            , "com.android.calllogbackup"
            , "com.android.packageinstaller"
            , "com.svox.pico"
            , "com.awell.brake"
            , "com.android.proxyhandler"
            , "com.android.inputmethod.latin"
            , "com.android.managedprovisioning"
            , "cn.awell.awellplatformservice"
            , "com.mediatek.refocus"
            , "com.mediatek.calendarimporter"
            , "com.mediatek.thermalmanager"
            , "com.mediatek.callrecorder"
            , "com.awell.service"
            , "com.mediatek.webview"
            , "com.android.providers.partnerbookmarks"
            , "com.android.smspush"
            , "com.mtk.telephony"
            , "com.awell.allappinfo"
            , "com.android.storagemanager"
            , "com.android.bookmarkprovider"
            , "com.mediatek.mdmconfig"
            , "com.mediatek.lbs.em.ui"
            , "com.android.cts.ctsshim"
            , "com.mediatek.wifitest"
            , "com.awell.logoselect"
            , "com.android.vpndialogs"
            , "com.android.phone"
            , "com.android.shell"
            , "com.android.wallpaperbackup"
            , "com.android.providers.blockednumber"
            , "com.android.providers.userdictionary"
            , "com.android.emergency"
            , "com.android.location.fused"
            , "com.awell.floatbar"
            , "com.android.systemui"
            , "com.android.bluetoothmidiservice"
            , "com.iflytek.inputmethod.pad"
            , "com.mediatek.mtklogger"
            , "com.awell.factory"
            , "com.android.bluetooth"
            , "com.android.providers.contacts"
            , "com.android.captiveportallogin"
            , "com.mediatek.mtklogger.proxy"
            , "com.mediatek.dataprotection"
            , "com.mediatek.dataprotection"
            , "com.awell.soundeffect"
            , "com.awell.dspeffect"
            , "com.mediatek.lbs.em2.ui"
            , "com.android.dreams.basic"
            , "com.awell.navigation"
            , "com.txznet.txzsetting"
            , "com.txznet.adapter"
            , "com.android.gallery3d"
            , "org.simalliance.openmobileapi.uicc1terminal"
            , "org.simalliance.openmobileapi.uicc2terminal"
            , "org.simalliance.openmobileapi.eseterminal"
            , "org.simalliance.openmobileapi.uiccterminal"
            , "org.simalliance.openmobileapi.service"
            , "org.simalliance.openmobileapi.uiccterminal"
    );
    /*com.android.dreams.basic*/


    // 不需要显示的应用
    public static List<String>  notDisplayedPackageName = new ArrayList<>(Arrays.asList(
            /*"com.google.android.googlequicksearchbox",*/"com.google.android.apps.googleassistant",
            "com.android.gallery3d","com.google.android.healthconnect.controller","com.awell.service",
            "com.android.traceur","com.awell.platformservice","com.debug.loggerui"

    ));

    /**
     * 需要显示的应用
     */
    public static List<String> needToShowPackageName = new ArrayList<>(Arrays.asList(
            "com.awell.carsetting", "com.android.browser",
//            "com.android.dialer", "com.android.calculator2","com.android.calendar",
            "com.android.deskclock", "com.mediatek.filemanager",
            "com.android.documentsui", "com.autonavi.amapauto",
            "com.awell.radio", "com.awell.localmusic", "com.awell.localvideo",
            "com.awell.backcar", "cn.kuwo.kwmusiccar", "com.awell.bluetooth",
//            "com.android.chrome","com.google.android.youtube","com.google.android.apps.maps","com.android.vending",
            "com.awell.canbus", "com.tima.carnet.vt", "com.android.mms", "com.zjinnova.zlink",
            "com.awell.eqselect", "com.awell.awellmanual"
    ));

    private static final boolean ADD_EXTRA_PACKAGE = true;

    public static boolean CanBusDisplay(){
        String logSwitch = SystemProperties.get("persist.sys.awell.canbus.display", "0");
        return "0".equals(logSwitch);
    }

    /**
     * 需要显示的应用
     */
    public static List<String> otherNeedToShowPackageName = Arrays.asList("com.android.chrome", "com.google.android.youtube",
            "com.google.android.apps.maps", "com.android.vending");

    /**
     * 通过包名查找 APP信息
     *
     * @param packageName
     * @param allAppInfoList
     * @return
     */
    public static AppInfo getAppInfoFromPackage(String packageName, List<AppInfo> allAppInfoList) {
        AppInfo getAppInfo = null;
        for (AppInfo appInfo : allAppInfoList)
            if (appInfo.package_name.equals(packageName))
                getAppInfo = appInfo;
        return getAppInfo;
    }

    /**
     * 根据系统语言获取默认显示的应用列表
     * 中文使用 defaultShowApp_ch，其他语言使用 defaultShowApp
     *
     * @param context 上下文
     * @return 默认应用数组
     */
    public static String[] getDefaultShowApp(Context context) {
        if (context == null) {
            return defaultShowApp;
        }
        
        Locale locale = context.getResources().getConfiguration().locale;
        String language = locale.getLanguage();
        
        // 如果是中文，使用中文默认列表
        if ("zh".equalsIgnoreCase(language)) {
            return defaultShowApp_ch;
        }
        
        // 其他语言使用默认列表
        return defaultShowApp;
    }

    /**
     * 默认显示的应用
     */
    public static String[] defaultShowApp = {
            "com.google.android.apps.maps",
            "com.google.android.youtube",
            "com.android.vending",
            "com.android.chrome",
            "com.awell.localmusic"};

    public static String[] defaultShowApp_ch = {
            "com.awell.localmusic",
            "com.awell.localvideo",
            "com.awell.radio",
            "com.awell.bluetooth",
            "com.awell.canbus"
    };

    /**
     * 默认显示的应用
     */
    public static String[] defaultShowApp2 = {"com.android.dialer"};
    /**
     * 需要更换应用icon的应用包名
     */
    public static final Map<String, Integer> mHomePackName = new HashMap<>();
    static {
        mHomePackName.put( "com.awell.localvideo",R.drawable.sf_video );
                mHomePackName.put("com.awell.localmusic",R.drawable.sf_music );
                mHomePackName.put("com.awell.radio",R.drawable.sf_radio );
                mHomePackName.put("com.awell.bluetooth",R.drawable.sf_bt );
                //mHomePackName.put("com.awell.navigation",R.drawable.sf_navi );
//            mHomePackName.put("com.android.dialer",R.drawable.sf_iphone );
//            mHomePackName.put("com.android.calculator2",R.drawable.sf_jisuanqi );
                mHomePackName.put( "com.android.browser",R.drawable.sf_liulanqi );
            //           mHomePackName.put( "com.android.calendar",R.drawable.sf_rili );
            //           mHomePackName.put( "com.android.soundrecorder",R.drawable.sf_luyinji );
            //           mHomePackName.put( "com.android.deskclock",R.drawable.sf_shizhong );
//             mHomePackName.put( "com.android.gallery3d",R.drawable.sf_tuku );
                mHomePackName.put( "com.mediatek.filemanager",R.drawable.sf_wjgl );
                mHomePackName.put( "com.android.documentsui",R.drawable.sf_download );
                mHomePackName.put( "com.awell.carsetting",R.drawable.sf_shezhi );
                mHomePackName.put( "com.awell.backcar",R.drawable.sf_wjsr );
                //mHomePackName.put( "cn.kuwo.kwmusiccar",R.drawable.kuwoyinyue );
//			 mHomePackName.put( "com.awell.soundeffect",R.drawable.sf_jhq );
                mHomePackName.put( "com.awell.eqselect",R.drawable.sf_jhq );
                mHomePackName.put( "com.awell.canbus",R.drawable.sf_yuanche );
                mHomePackName.put( "com.awell.canbus2",R.drawable.sf_yuanche );
                mHomePackName.put( "com.android.mms",R.drawable.sf_message );
                mHomePackName.put( "com.autonavi.amapauto",R.drawable.sf_navi );
                mHomePackName.put( "com.txznet.txzsetting",R.drawable.sf_ggvoice );
        //     mHomePackName.put( "com.tima.carnet.vt",R.drawable.sf_zlink );
         //    mHomePackName.put( "net.easyconn",R.drawable.sf_zlink );
                mHomePackName.put( "com.zjinnova.zlink",R.drawable.sf_zlink );
                mHomePackName.put( "com.awell.awellmanual",R.drawable.sf_manual );
                mHomePackName.put( "com.google.android.apps.maps",R.drawable.sf_googlemap );
                mHomePackName.put( "com.google.android.youtube",R.drawable.sf_youtube );
                mHomePackName.put( "com.android.vending",R.drawable.sf_playstore );
                mHomePackName.put( "com.android.chrome",R.drawable.sf_safri );
                mHomePackName.put( "com.tinyapp.smartcar",R.drawable.sf_ggvoice );
                mHomePackName.put( "com.awell.update",R.drawable.sf_store );
//             mHomePackName.put( "com.google.android.googlequicksearchbox",R.drawable.sf_gg );
                mHomePackName.put( "com.kugou.android.auto",R.drawable.sf_kugou );
                mHomePackName.put( "com.qiyi.video.pad",R.drawable.sf_aiqitv );
                mHomePackName.put( "com.tencent.qqmusic",R.drawable.sf_qqyinyue );
                mHomePackName.put( "com.tencent.qqlive.audiobox",R.drawable.sf_tenxuntv);
    }

    /**
     * 保存加载的插件文件路径
     */
    private static String pluginApkFilePath = null;

    public static final Set<String> mAppLevel_1 = Set.of(
            "com.awell.localmusic"
    );
    public static final Set<String> mAppLevel_2 = Set.of(
            "com.awell.radio"
    );

    public static final Set<String> mAppLevel_3 = Set.of(
            "com.awell.localvideo"
    );

    public static final Set<String> mAppLevel_4 = Set.of(
            "com.awell.bluetooth"
    );

    public static final Set<String> mAppLevel_5 = Set.of(
            "com.awell.smttest",
            "com.awell.soundeffect",
            "com.awell.eqselect",
            "com.google.android.apps.maps",
            "com.autonavi.amapauto",
            "com.awell.navigation",
            "com.android.chrome",
            "com.android.browser",
            "com.google.android.youtube",
            "com.awell.carsetting"
    );

    public static final Set<String> mAppLevel_6 = Set.of(
            "cn.kuwo.kwmusiccar"
    );

    public static final Set<String> mAppLevel_7 = Set.of(
            "com.pve.onekeysos",
            "com.pve.naviguide",
            "com.autochips.HDMI",
            "com.awell.soundeffect",
            "com.awell.eqselect",
            "com.android.chrome",
            "com.android.browser",
            "com.mediatek.filemanager",
            "com.awell.navigation",
            "com.autonavi.amapauto",
            "com.autonavi.minimap",
            "com.google.android.apps.maps"
    );

    public static final Set<String> mAppLevel_8 = Set.of(
            "com.tima.carnet.vt",
            "net.easyconn",
            "com.zjinnova.zlink",
            "com.awell.backcar",
            "com.android.vending"
    );

    public static final Set<String> mAppLevel_9 = Set.of(
            "com.android.documentsui",
            "com.android.dialer",
            "com.android.mms",
            "com.awell.canbus",
            "com.android.calculator2",
            "com.android.soundrecorder"

    );


    /**
     * icon背景图
     */
//    public static int[] iconBg = {R.drawable.sf_a_bg,R.drawable.sf_b_bg,R.drawable.sf_c_bg,
//            R.drawable.sf_d_bg,R.drawable.sf_e_bg};
    public static boolean startActivity(View v, Context context, Intent intent, Object tag) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.setFlags(intent.getFlags() & ~Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        try {
            // Only launch using the new animation if the shortcut has not opted
            // out (this is a
            // private contract between launcher and may be ignored in the
            // future).
            boolean useLaunchAnimation = (v != null) && !intent.hasExtra(INTENT_EXTRA_IGNORE_LAUNCH_ANIMATION);
            if (useLaunchAnimation) {
                ActivityOptions opts = ActivityOptions.makeScaleUpAnimation(v, 0, 0, v.getMeasuredWidth(), v.getMeasuredHeight());
                if (context != null) {
                    context.startActivity(intent, opts.toBundle());
                } else {
                    getmAppContext().startActivity(intent, opts.toBundle());
                }
            } else {
                if (context != null) {
                    context.startActivity(intent);
                } else {
                    getmAppContext().startActivity(intent);
                }
            }
            return true;
        } catch (SecurityException e) {
            Toast.makeText(getmAppContext(), R.string.activity_not_found, Toast.LENGTH_SHORT).show();
            Log.e(TAG, "Launcher does not have the permission to launch " + intent + ". Make sure to create a MAIN intent-filter for the corresponding activity " + "or use the exported attribute for this activity. " + "tag=" + tag + " intent=" + intent, e);
        }
        return false;
    }

    public static boolean startActivitySafely(View v, Context context, Intent intent, Object tag) {
        boolean success = false;
        try {
            success = startActivity(v, context, intent, tag);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(getmAppContext(), R.string.activity_not_found, Toast.LENGTH_SHORT).show();
            Log.e(TAG, "Unable to launch. tag=" + tag + " intent=" + intent, e);
        }
        return success;
    }

    public static String getPluginApkFilePath() {
        return pluginApkFilePath;
    }

    /**
     * 资源文件是否来源于插件apk
     *
     * @param value 资源ID
     * @return true:is Plugin apk resource ID.
     * false:host resource ID
     */
    public static boolean isHexStartWith7e(int value) {
        String hex = Integer.toHexString(value);
        return hex.startsWith("7e");
    }

    /**
     * 保存加载的插件apk文件路径
     * 在插件加载完成后保存 onCloseLoadingView
     * host --> plugin --> wallpaper chooser
     *
     * @param path 插件文件路径
     */
    public static void setPluginApkFilePath(String path) {
        pluginApkFilePath = path;
    }

    public static int getPluginWallPaperID(String path) {

        int resourceID = 0;

        File pluginApkFile = new File(path);
        if (!pluginApkFile.exists()) {
            return resourceID;
        }
        PackageInfo packageInfo = getPackageInfo(pluginApkFile);
        if (packageInfo == null) {
            return resourceID;
        }
        String pluginPackageName = packageInfo.packageName;

        try {
            // 3. 创建Resources对象
            Resources pluginResources = getPluginResources(pluginApkFile);

            if (pluginResources == null) {
                return resourceID;
            }
            // 获取字符串资源ID (假设资源名为"app_name")
            int arrayResId = pluginResources.getIdentifier("wallpapers", "array", pluginPackageName);
            Log.i(TAG, "getPluginWallPaperID: huang res id=>" + resourceID);
            if (arrayResId != 0) {
                String[] appName = pluginResources.getStringArray(arrayResId);
                return arrayResId;
            } else {
                Log.e(TAG, "getPluginWallPaperID: can not find wallpapers array ==>");
            }

        } catch (Exception e) {
            Log.e(TAG, "getPluginWallPaperID: failed=>" + e.getMessage());
            return resourceID;
        }
        return resourceID;
    }

    @Nullable
    public static PackageInfo getPackageInfo(File pluginApkFile) {
        PackageManager packageManager = getmAppContext().getPackageManager();
        PackageInfo packageInfo = packageManager.getPackageArchiveInfo(pluginApkFile.getAbsolutePath(),
                PackageManager.GET_ACTIVITIES | PackageManager.GET_META_DATA);
        return packageInfo;
    }

    /**
     * 通过文件获取文件apk的resources资源对象。
     *
     * @param pluginApkFile 插件apk文件
     * @return 插件的资源文件
     */
    public static Resources getPluginResources(File pluginApkFile) {
        Resources pluginResources = null;
        try {
            AssetManager assetManager = AssetManager.class.newInstance();
            Method addAssetPath = assetManager.getClass().getMethod("addAssetPath", String.class);
            addAssetPath.invoke(assetManager, pluginApkFile.getAbsolutePath());

            Resources superResources = getmAppContext().getResources();
            pluginResources = new Resources(assetManager, superResources.getDisplayMetrics(),
                    superResources.getConfiguration());
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }

        return pluginResources;
    }

    public static void setPluginWallpaper(Resources resources, int resourceId) {

        Thread thread = new Thread(new Runnable() {
            @Override
            public void run() {
                WallpaperManager wallpaperManager = WallpaperManager.getInstance(mAppContext);
                Bitmap bitmap = BitmapFactory.decodeResource(resources, resourceId);
                try {
                    // 获取屏幕分辨率宽度
                    DisplayMetrics metrics = new DisplayMetrics();
                    WindowManager wm = (WindowManager) mAppContext.getSystemService(Context.WINDOW_SERVICE);
                    wm.getDefaultDisplay().getRealMetrics(metrics);
                    int mScreenWidth = metrics.widthPixels;
                    int mScreenHeight = metrics.heightPixels;

                    //根据分辨率，设置壁纸大小
                    Bitmap tempBitmap = Bitmap.createBitmap(mScreenWidth, mScreenHeight, Bitmap.Config.ARGB_8888);
                    Canvas canvas = new Canvas(tempBitmap);
                    canvas.drawBitmap(tempBitmap, 88, 100, null);

                    wallpaperManager.suggestDesiredDimensions(mScreenWidth, mScreenHeight);
                    wallpaperManager.setBitmap(bitmap);

                } catch (IOException e) {
                    Log.e(TAG, "setPluginWallpaper: filed=>" + e.getMessage());
                }
            }
        });

        thread.start();
    }

    public static void startWallpaper() {
//        showWorkspace(true);
        Intent pickWallpaper = new Intent(Intent.ACTION_SET_WALLPAPER);
        List<ResolveInfo> lists = getmAppContext().getPackageManager().queryIntentActivities(pickWallpaper, 0);
        List<Intent> listIntent = new ArrayList<>();
        pickWallpaper = new Intent(Intent.ACTION_SET_WALLPAPER);
        pickWallpaper.setPackage(getmAppContext().getPackageName());
        if (Utils.getPluginApkFilePath() != null) {
            pickWallpaper.putExtra("pluginApkFilePath", Utils.getPluginApkFilePath());
        } else {
            pickWallpaper.putExtra("default", "default");
        }
        listIntent.add(pickWallpaper);
        for (ResolveInfo info : lists) {
            String pkgName = info.activityInfo.packageName;
            Log.d(TAG, pkgName);
            if (!pkgName.contains("launcher")) {
                pickWallpaper = new Intent(Intent.ACTION_SET_WALLPAPER);
                pickWallpaper.setPackage(pkgName);
                listIntent.add(pickWallpaper);
            }
        }
        Intent chooser = Intent.createChooser(new Intent(), getmAppContext().getText(R.string.chooser_wallpaper));
        // NOTE: Adds a configure option to the chooser if the wallpaper supports Removed in Eclair MR1
        // WallpaperManager wm = (WallpaperManager) getSystemService(Context.WALLPAPER_SERVICE);
        // WallpaperInfo wi = wm.getWallpaperInfo();
        // if (wi != null && wi.getSettingsActivity() != null) {
        // LabeledIntent li = new LabeledIntent(getPackageName(),
        // R.string.configure_wallpaper, 0);
        // li.setClassName(wi.getPackageName(), wi.getSettingsActivity());
        chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, listIntent.toArray(new Parcelable[]{}));
        // }
        startActivity(null, getmAppContext(), chooser, "startWallpaper");
        //startActivityForResult(chooser, REQUEST_PICK_WALLPAPER);

    }

    /**
     * 获取手机已安装应用列表
     *
     * @param context
     * @param isFilterSystem 是否过滤系统应用
     * @return
     */
    public static ArrayList<AppInfo> getAllAppInfo(Context context, boolean isFilterSystem) {
        ArrayList<AppInfo> appBeanList = new ArrayList<>();

        Intent intent = new Intent(Intent.ACTION_MAIN, null);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);

        PackageManager packageManager = context.getPackageManager();
        List<ResolveInfo> resolveInfos = packageManager.queryIntentActivities(intent, 0);

        // 获取所有输入法包名
        Set<String> imePackages = new HashSet<>();
        Intent imeIntent = new Intent("android.view.InputMethod");
        List<ResolveInfo> imeServices = packageManager.queryIntentServices(imeIntent, 0);
        for (ResolveInfo ri : imeServices) {
            imePackages.add(ri.serviceInfo.packageName);
        }

        // 获取所有launcher包名（CATEGORY_HOME）
        Set<String> launcherPackages = new HashSet<>();
        Intent homeIntent = new Intent(Intent.ACTION_MAIN);
        homeIntent.addCategory(Intent.CATEGORY_HOME);
        List<ResolveInfo> homeActivities = packageManager.queryIntentActivities(homeIntent, 0);
        for (ResolveInfo ri : homeActivities) {
            launcherPackages.add(ri.activityInfo.packageName);
        }

        // canbus 开关是双向的: 属性变成"不显示"时隐藏, 变回"显示"时必须能恢复
        List<String> noNeedToShow = new ArrayList<>(notDisplayedPackageName);
        if (CanBusDisplay()) {
            noNeedToShow.remove("com.awell.canbus");
        } else if (!noNeedToShow.contains("com.awell.canbus")) {
            noNeedToShow.add("com.awell.canbus");
        }

        // 首先从resolveInfos提取包名并获取PackageInfo，然后去重，再过滤
        List<PackageInfo> appList = new ArrayList<>();
        Set<String> processedPackages = new HashSet<>();
        for (ResolveInfo resolveInfo : resolveInfos) {
            String pkgName = resolveInfo.activityInfo.packageName;
            if (processedPackages.contains(pkgName)) continue;
            processedPackages.add(pkgName);
            try {
                PackageInfo pkgInfo = packageManager.getPackageInfo(pkgName, 0);
                // 过滤条件
                if (!imePackages.contains(pkgName) && !launcherPackages.contains(pkgName) && !noNeedToShow.contains(pkgName)) {
                    appList.add(pkgInfo);
                }
            } catch (PackageManager.NameNotFoundException e) {
                // ignore
            }
        }

        // 也可以像Kotlin那样先收集再过滤，但这里直接过滤。
        for (PackageInfo p : appList) {
            AppInfo bean = new AppInfo();
            bean.setLabel(packageManager.getApplicationLabel(p.applicationInfo).toString());
            bean.setPackage_name(p.applicationInfo.packageName);
            bean.setFlags(p.applicationInfo.flags);
            appBeanList.add(bean);
        }

        LogUtil.w("appBeanList size: " + appBeanList.size() + ", canbusDisplay=" + CanBusDisplay());
        return appBeanList;
    }

    /**
     * 设置主题, 并通知持有 {@link #PERMISSION_THEME_CHANGED} 权限的接收方。
     * <p>
     * 广播使用签名权限保护: 第三方应用既不持有该权限(收不到), 也无法伪造发送。
     * 广播仅作为尽力而为的通知(接收方进程不在线时会丢失), 接收方不要信任 extra,
     * 应通过 {@link #getTheme(int)} 读取持久化属性作为兜底/事实源。
     *
     * @param context 上下文
     * @param defaultTheme 默认主题
     * @param theme 主题
     */
    public static void setThemes(Context context, int defaultTheme, int theme){
        if(SystemProperties.getInt("persist.sys.awell.themeUI", defaultTheme) != theme) {
            SystemProperties.set("persist.sys.awell.themeUI", String.valueOf(theme));
            LogUtil.w("setThemes: " + theme);
            Intent intent = new Intent("com.awell.launcher.action.THEME_CHANGED");
            intent.putExtra("theme", theme);
            context.sendBroadcast(intent, "com.awell.launcher.permission.THEME_CHANGED");
        }
    }

}

