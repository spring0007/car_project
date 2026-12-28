package com.awell.utils;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.SystemProperties;


import androidx.core.app.ActivityCompat;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Random;

/**
 * 车速数据源统一门面（GPS 真实定位 / 调试模拟）。
 *
 * 插件把原来直接调用 LocationManager.requestLocationUpdates("gps", ...) 的地方换成
 * {@link #requestLocationUpdates(Context, Looper, LocationListener)}，停止时调用
 * {@link #removeUpdates(LocationListener)} 即可：
 *
 * 1. 正常模式（release 构建，或 debug 构建但未打开开关）：
 *    完全走原 ui4 的 GPS 逻辑 requestLocationUpdates("gps", MEMENTINE, MAXINSTANCES, listener, looper)。
 * 2. 调试模拟模式（仅 BuildConfig.DEBUG 构建 + 系统属性 persist.sys.awell.speed.sim=1）：
 *    不依赖真实 GPS，以 500~2500ms 的随机间隔（小于插件侧 3 秒清 0 超时）构造一个与真实 GPS
 *    结构一致的 Location（provider=gps、带 speed/bearing）回调给插件既有的 onLocationChanged，
 *    车速在 0~240 km/h 之间自动往返，并按概率模拟急刹车。
 *
 * 调试打开方式（仅 debug 包有效）：
 *   adb shell setprop persist.sys.awell.speed.sim 1
 * 关闭：
 *   adb shell setprop persist.sys.awell.speed.sim 0
 */
public final class SpeedSimulator {

    private static final String TAG = "SpeedSimulator";

    /** 调试模拟开关（仅 BuildConfig.DEBUG 构建生效） */
    private static final String PROP_SIM_ENABLE = "persist.sys.awell.speed.sim";

    /** 模拟上报间隔随机范围，需小于插件侧 3 秒清 0 的超时（最大值留出 500ms 余量） */
    private static final long SIM_INTERVAL_MIN_MS = 500L;
    private static final long SIM_INTERVAL_MAX_MS = 2500L;
    /** 模拟车速上限 (km/h) */
    private static final int SIM_SPEED_MAX_KMH = 240;
    /** 每次变化步长 (km/h)，0 -> 240 约 12 秒，再 240 -> 0 */
    private static final int SIM_SPEED_STEP_KMH = 5;
    /** 急刹车触发概率 */
    private static final float SIM_BRAKE_PROBABILITY = 0.15f;
    /** 急刹车最低触发车速 (km/h) */
    private static final int SIM_BRAKE_MIN_SPEED_KMH = 60;
    /** 急刹车后车速降为原车速的这个比例以内（0~20%） */
    private static final int SIM_BRAKE_RATIO_DIVISOR = 5;

    private static final Map<LocationListener, SimTask> sSimTasks = new IdentityHashMap<>();
    private static final Map<LocationListener, LocationManager> sRealUpdates = new IdentityHashMap<>();

    private SpeedSimulator() {
    }

    /**
     * 是否处于调试模拟模式：仅 debug 构建且属性开关打开时生效，release 包恒为 false。
     */
    public static boolean isSimEnabled() {
        if (Build.TYPE.equals("user")) {
            return false;
        }
        return "1".equals(SystemProperties.get(PROP_SIM_ENABLE, "0"));
    }

    public static void requestLocationUpdates(Context context, LocationListener listener) {
        requestLocationUpdates(context, Looper.getMainLooper(), listener);
    }

    /**
     * 请求 GPS 车速数据。模拟开启时由内部定时器回调假 Location；否则走真实 GPS。
     */
    public static void requestLocationUpdates(Context context, Looper looper, LocationListener listener) {
        if (listener == null) {
            return;
        }
        removeUpdates(listener);

        Looper callbackLooper = looper != null ? looper : Looper.getMainLooper();
        if (isSimEnabled()) {
            Context appContext = context != null ? context.getApplicationContext() : null;
            SimTask task = new SimTask(appContext, callbackLooper, listener);
            sSimTasks.put(listener, task);
            LogUtil.i("requestLocationUpdates: simulated gps speed started");
            task.start();
            return;
        }

        try {
            LocationManager lm = context != null
                    ? (LocationManager) context.getSystemService(Context.LOCATION_SERVICE) : null;
            if (lm != null) {
                if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                        && ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                    // TODO: Consider calling
                    //    ActivityCompat#requestPermissions
                    // here to request the missing permissions, and then overriding
                    //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
                    //                                          int[] grantResults)
                    // to handle the case where the user grants the permission. See the documentation
                    // for ActivityCompat#requestPermissions for more details.
                    LogUtil.e("requestLocationUpdates: no location permission");
                    return;
                }
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER,
                        CommonData.MEMENTINE, CommonData.MAXINSTANCES, listener, callbackLooper);
                sRealUpdates.put(listener, lm);
            } else {
                LogUtil.e("requestLocationUpdates: LocationManager is null");
            }
        } catch (Exception e) {
            LogUtil.e("requestLocationUpdates failed: " + e.getMessage(), e);
        }
    }

    /**
     * 移除 GPS 车速监听（真实或模拟均适用）。
     */
    public static void removeUpdates(LocationListener listener) {
        if (listener == null) {
            return;
        }
        SimTask task = sSimTasks.remove(listener);
        if (task != null) {
            task.stop();
        }
        LocationManager lm = sRealUpdates.remove(listener);
        if (lm != null) {
            try {
                lm.removeUpdates(listener);
            } catch (Exception e) {
                LogUtil.e("removeUpdates failed: " + e.getMessage(), e);
            }
        }
    }

    /**
     * 模拟任务：按 1 秒间隔向 listener 回调真实结构的 Location，车速 0~240 自动往返。
     */
    private static final class SimTask implements Runnable {

        private final Context appContext;
        private final Looper looper;
        private final Handler handler;
        private final LocationListener listener;
        private final Random random = new Random();

        private int speedKmh = 0;
        private int stepKmh = SIM_SPEED_STEP_KMH;
        private float bearing = 0f;
        private boolean running = false;

        private long nextIntervalMs() {
            long range = SIM_INTERVAL_MAX_MS - SIM_INTERVAL_MIN_MS + 1;
            return SIM_INTERVAL_MIN_MS + Math.abs(random.nextLong()) % range;
        }

        SimTask(Context appContext, Looper looper, LocationListener listener) {
            this.appContext = appContext;
            this.looper = looper;
            this.handler = new Handler(looper);
            this.listener = listener;
        }

        void start() {
            running = true;
            handler.post(this);
        }

        void stop() {
            running = false;
            handler.removeCallbacks(this);
        }

        @Override
        public void run() {
            if (!running) {
                return;
            }
            // 运行中开关被关闭：停止模拟并尝试切回真实 GPS
            if (!isSimEnabled()) {
                fallbackToRealGPS();
                return;
            }

            Location location = buildLocation(speedKmh, bearing);
            try {
                listener.onLocationChanged(location);
            } catch (Throwable t) {
                LogUtil.e( "onLocationChanged callback error: " + t.getMessage());
            }

            // 按比例触发急刹车：车速较高时随机急降为原车速的 0~20%，随后重新加速
            if (speedKmh >= SIM_BRAKE_MIN_SPEED_KMH && random.nextFloat() < SIM_BRAKE_PROBABILITY) {
                int maxAfterBrake = Math.max(1, speedKmh / SIM_BRAKE_RATIO_DIVISOR);
                speedKmh = random.nextInt(maxAfterBrake + 1);
                stepKmh = SIM_SPEED_STEP_KMH;
            } else {
                // 推进自动循环车速：0 -> 240 -> 0
                speedKmh += stepKmh;
                if (speedKmh >= SIM_SPEED_MAX_KMH) {
                    speedKmh = SIM_SPEED_MAX_KMH;
                    stepKmh = -SIM_SPEED_STEP_KMH;
                } else if (speedKmh <= 0) {
                    speedKmh = 0;
                    stepKmh = SIM_SPEED_STEP_KMH;
                }
            }
            bearing = (bearing + 10f) % 360f;

            handler.postDelayed(this, nextIntervalMs());
        }

        private void fallbackToRealGPS() {
            stop();
            sSimTasks.remove(listener);
            LogUtil.i("simulated gps speed stopped by switch, fallback to real gps");
            if (appContext == null) {
                return;
            }
            try {
                LocationManager lm = (LocationManager) appContext.getSystemService(Context.LOCATION_SERVICE);
                if (lm != null) {
                    if (ActivityCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                            && ActivityCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                        // TODO: Consider calling
                        //    ActivityCompat#requestPermissions
                        // here to request the missing permissions, and then overriding
                        //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
                        //                                          int[] grantResults)
                        // to handle the case where the user grants the permission. See the documentation
                        // for ActivityCompat#requestPermissions for more details.
                        LogUtil.e("fallbackToRealGPS: permission denied");
                        return;
                    }
                    lm.requestLocationUpdates(LocationManager.GPS_PROVIDER,
                            CommonData.MEMENTINE, CommonData.MAXINSTANCES, listener, looper);
                    sRealUpdates.put(listener, lm);
                }
            } catch (Exception e) {
                LogUtil.e(" fallbackToRealGPS failed: " + e.getMessage(), e);
            }
        }
    }

    private static Location buildLocation(int speedKmh, float bearing) {
        Location location = new Location(LocationManager.GPS_PROVIDER);
        location.setLatitude(31.2304);
        location.setLongitude(121.4737);
        location.setAccuracy(1.0f);
        location.setTime(System.currentTimeMillis());
        location.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
        location.setAltitude(10.0);
        location.setSpeed(speedKmh / 3.6f);
        location.setBearing(bearing);
        return location;
    }
}
