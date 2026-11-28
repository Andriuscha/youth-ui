package cn.youth996.ui.carcontrol;

import android.content.Context;
import android.util.Log;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * 在应用进程内直接调用 BYD SDK。
 * 门锁等模块需要 BYDAUTO_*_COMMON 运行时权限，shell 进程没有该权限，
 * 所以不能走 accore 的 app_process。
 */
public final class CarSdkHelper {
    private static final String TAG = "CarSdkHelper";
    private static final int ERROR = Integer.MIN_VALUE;

    private static Class<?> settingClass;
    private static Object settingDevice;
    private static boolean settingInit;

    private CarSdkHelper() {
    }

    private static synchronized boolean initSetting(Context context) {
        if (settingInit) {
            return settingDevice != null;
        }
        settingInit = true;
        try {
            settingClass = Class.forName("android.hardware.bydauto.setting.BYDAutoSettingDevice");
            Method getInstance = settingClass.getMethod("getInstance", Context.class);
            settingDevice = getInstance.invoke(null, context.getApplicationContext());
            Log.i(TAG, "BYDAutoSettingDevice 初始化成功");
        } catch (Throwable e) {
            Log.w(TAG, "BYDAutoSettingDevice 初始化失败: " + e);
        }
        return settingDevice != null;
    }

    /**
     * 中控门锁，返回 0 表示命令下发成功。
     */
    public static int setDoorLock(Context context, boolean locked) {
        if (!initSetting(context)) {
            return ERROR;
        }
        int value = locked ? 1 : 0;
        try {
            Method method = settingClass.getMethod("setDoorLock", int.class);
            Object result = method.invoke(settingDevice, value);
            int ret = result instanceof Number ? ((Number) result).intValue() : ERROR;
            Log.i(TAG, "setDoorLock(" + value + ") -> " + ret);
            return ret;
        } catch (Throwable e) {
            Throwable cause = e instanceof InvocationTargetException && e.getCause() != null
                    ? e.getCause() : e;
            Log.w(TAG, "setDoorLock 失败(" + cause.getClass().getSimpleName() + "): "
                    + cause.getMessage(), cause);
            return ERROR;
        }
    }

    /**
     * 门锁状态：1=解锁 2=上锁，其他为无效或错误。
     */
    public static int readDoorLock(Context context) {
        if (!initSetting(context)) {
            return ERROR;
        }
        try {
            Method method = settingClass.getMethod("getDoorLock");
            Object result = method.invoke(settingDevice);
            return result instanceof Number ? ((Number) result).intValue() : ERROR;
        } catch (Throwable e) {
            Log.w(TAG, "getDoorLock 失败: " + e);
            return ERROR;
        }
    }
}
