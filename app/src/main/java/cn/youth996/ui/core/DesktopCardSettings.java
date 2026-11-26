package cn.youth996.ui.core;

import android.content.Context;

/**
 * 桌面卡片画中画设置
 *
 * 音乐卡片支持选择默认音乐应用，并切换为画中画窗口替代显示。
 * 地图卡片的默认应用与画中画开关沿用 {@link FloatingWindowManager}。
 */
public final class DesktopCardSettings {

    private static final String PREFS_NAME = "desktop_card_settings";
    private static final String KEY_MUSIC_PACKAGE = "music_package";
    private static final String KEY_MUSIC_PIP_MODE = "music_pip_mode";

    private DesktopCardSettings() {
    }

    /**
     * 获取默认音乐应用包名，未设置时返回空字符串
     */
    public static String getMusicPackage(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_MUSIC_PACKAGE, "");
    }

    /**
     * 保存默认音乐应用包名
     */
    public static void setMusicPackage(Context context, String packageName) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_MUSIC_PACKAGE, packageName == null ? "" : packageName)
                .apply();
    }

    /**
     * 音乐卡片是否以画中画模式显示
     */
    public static boolean isMusicPipMode(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_MUSIC_PIP_MODE, false);
    }

    /**
     * 保存音乐卡片画中画模式开关
     */
    public static void setMusicPipMode(Context context, boolean enabled) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_MUSIC_PIP_MODE, enabled)
                .apply();
    }
}
