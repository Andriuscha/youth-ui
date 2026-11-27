package cn.youth996.ui;

import android.app.Application;

import cn.youth996.ui.manager.ThemeManager;

/**
 * 应用级初始化。
 *
 * 在此尽早应用用户保存的昼夜模式，确保任何 Activity 加载资源时
 * values / values-night 选择已经确定。
 */
public class YouthApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        ThemeManager.applyNightMode(this);
    }
}
