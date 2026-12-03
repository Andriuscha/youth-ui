package cn.youth996.ui.settings;

import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.Manifest;
import android.app.AlertDialog;
import android.app.AppOpsManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Process;
import android.provider.Settings;
import android.util.Log;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import android.text.Editable;
import android.text.TextWatcher;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import cn.youth996.ui.R;
import cn.youth996.ui.adb.AdbProtocolClient;
import cn.youth996.ui.core.DesktopCardSettings;
import cn.youth996.ui.core.FloatingWindowManager;
import cn.youth996.ui.core.MainActivity;
import cn.youth996.ui.core.YouthAccessibilityService;
import cn.youth996.ui.receiver.BootReceiver;
import cn.youth996.ui.service.MediaNotificationListenerService;

public class SettingsSystemFragment extends Fragment {

    private static final String PREFS_NAME = "system_settings";
    private static final String KEY_SHOW_STATUSBAR = "show_statusbar";
    private static final String KEY_SHOW_NAVBAR = "show_navbar";
    private static final String KEY_KEEP_SCREEN_ON = "keep_screen_on";

    private Switch switchShowStatusbar;
    private Switch switchShowNavbar;
    private Switch switchKeepScreenOn;
    private LinearLayout layoutWakeAdbPage;
    private Switch switchAdbAuthorized;
    private TextView textAdbStatus;
    private Switch switchDefaultLauncher;
    private TextView textHomeStatus;
    private LinearLayout layoutNotificationPermission;
    private TextView textNotificationStatus;
    /** 程序刷新开关状态时，跳过监听回调，避免与真实状态互相覆盖 */
    private boolean bindingPermissionSwitches;
    private LinearLayout layoutFloatMapApp;
    private ImageView imgFloatMapIcon;
    private TextView textFloatMapPackage;
    private Switch switchMapPipMode;
    private LinearLayout layoutMusicApp;
    private ImageView imgMusicIcon;
    private TextView textMusicPackage;
    private Switch switchMusicPipMode;
    private Switch switchOnlineLyrics;

    private RadioGroup radioGroupLayoutMode;
    private RadioButton radioLayoutTwo;
    private RadioButton radioLayoutThree;
    private LinearLayout groupThirdPip;
    private RadioGroup radioGroupThirdSource;
    private RadioButton radioThirdApp;
    private RadioButton radioThirdCast;
    private TextView textThirdCastHint;
    private LinearLayout layoutThirdPipApp;
    private ImageView imgThirdPipIcon;
    private TextView textThirdPipPackage;
    private LinearLayout layoutThirdPipSwitch;
    private Switch switchThirdPipMode;

    private LinearLayout layoutMapFloatCustomize;
    private TextView textMapFloatCustomStatus;

    private LinearLayout layoutMusicCardCustomize;
    private TextView textMusicCardCustomStatus;

    private LinearLayout layoutMapPipCustomize;
    private TextView textMapPipCustomStatus;

    private LinearLayout layoutMusicPipCustomize;
    private TextView textMusicPipCustomStatus;

    private SharedPreferences prefs;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                            @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings_system, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getContext() != null) {
            prefs = requireContext().getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE);
        }

        initViews(view);
        if (prefs != null) {
            loadSettings();
        }
        setupListeners();
    }

    private void initViews(View view) {
        switchShowStatusbar = view.findViewById(R.id.switch_show_statusbar);
        switchShowNavbar = view.findViewById(R.id.switch_show_navbar);
        switchKeepScreenOn = view.findViewById(R.id.switch_keep_screen_on);
        layoutWakeAdbPage = view.findViewById(R.id.layout_wake_adb_page);
        switchAdbAuthorized = view.findViewById(R.id.switch_adb_authorized);
        textAdbStatus = view.findViewById(R.id.text_adb_status);
        switchDefaultLauncher = view.findViewById(R.id.switch_default_launcher);
        textHomeStatus = view.findViewById(R.id.text_home_status);
        layoutNotificationPermission = view.findViewById(R.id.layout_notification_permission);
        textNotificationStatus = view.findViewById(R.id.text_notification_status);
        layoutFloatMapApp = view.findViewById(R.id.layout_float_map_app);
        imgFloatMapIcon = view.findViewById(R.id.img_float_map_icon);
        textFloatMapPackage = view.findViewById(R.id.text_float_map_package);
        switchMapPipMode = view.findViewById(R.id.switch_map_pip_mode);
        layoutMusicApp = view.findViewById(R.id.layout_music_app);
        imgMusicIcon = view.findViewById(R.id.img_music_icon);
        textMusicPackage = view.findViewById(R.id.text_music_package);
        switchMusicPipMode = view.findViewById(R.id.switch_music_pip_mode);
        switchOnlineLyrics = view.findViewById(R.id.switch_online_lyrics);

        radioGroupLayoutMode = view.findViewById(R.id.radio_group_layout_mode);
        radioLayoutTwo = view.findViewById(R.id.radio_layout_two);
        radioLayoutThree = view.findViewById(R.id.radio_layout_three);
        groupThirdPip = view.findViewById(R.id.group_third_pip);
        radioGroupThirdSource = view.findViewById(R.id.radio_group_third_source);
        radioThirdApp = view.findViewById(R.id.radio_third_app);
        radioThirdCast = view.findViewById(R.id.radio_third_cast);
        textThirdCastHint = view.findViewById(R.id.text_third_cast_hint);
        layoutThirdPipApp = view.findViewById(R.id.layout_third_pip_app);
        imgThirdPipIcon = view.findViewById(R.id.img_third_pip_icon);
        textThirdPipPackage = view.findViewById(R.id.text_third_pip_package);
        layoutThirdPipSwitch = view.findViewById(R.id.layout_third_pip_switch);
        switchThirdPipMode = view.findViewById(R.id.switch_third_pip_mode);

        layoutMapFloatCustomize = view.findViewById(R.id.layout_map_float_customize);
        textMapFloatCustomStatus = view.findViewById(R.id.text_map_float_custom_status);

        layoutMusicCardCustomize = view.findViewById(R.id.layout_music_card_customize);
        textMusicCardCustomStatus = view.findViewById(R.id.text_music_card_custom_status);

        layoutMapPipCustomize = view.findViewById(R.id.layout_map_pip_customize);
        textMapPipCustomStatus = view.findViewById(R.id.text_map_pip_custom_status);

        layoutMusicPipCustomize = view.findViewById(R.id.layout_music_pip_customize);
        textMusicPipCustomStatus = view.findViewById(R.id.text_music_pip_custom_status);
    }

    private void loadSettings() {
        if (prefs == null) return;

        boolean showStatusbar = prefs.getBoolean(KEY_SHOW_STATUSBAR, true);
        boolean showNavbar = prefs.getBoolean(KEY_SHOW_NAVBAR, true);
        boolean keepScreenOn = prefs.getBoolean(KEY_KEEP_SCREEN_ON, false);

        if (switchShowStatusbar != null) switchShowStatusbar.setChecked(showStatusbar);
        if (switchShowNavbar != null) switchShowNavbar.setChecked(showNavbar);
        if (switchKeepScreenOn != null) switchKeepScreenOn.setChecked(keepScreenOn);
        if (switchMapPipMode != null && getContext() != null) {
            switchMapPipMode.setChecked(FloatingWindowManager.isMapPipMode(requireContext()));
        }
        if (switchMusicPipMode != null && getContext() != null) {
            switchMusicPipMode.setChecked(DesktopCardSettings.isMusicPipMode(requireContext()));
        }
        if (switchOnlineLyrics != null && getContext() != null) {
            switchOnlineLyrics.setChecked(DesktopCardSettings.isOnlineLyricsEnabled(requireContext()));
        }

        refreshFloatMapApp();
        refreshMusicApp();

        int layoutMode = DesktopCardSettings.getLayoutMode(requireContext());
        if (radioLayoutTwo != null) {
            radioLayoutTwo.setChecked(layoutMode == DesktopCardSettings.LAYOUT_TWO_COLUMN);
        }
        if (radioLayoutThree != null) {
            radioLayoutThree.setChecked(layoutMode == DesktopCardSettings.LAYOUT_THREE_COLUMN);
        }
        if (switchThirdPipMode != null) {
            switchThirdPipMode.setChecked(DesktopCardSettings.isThirdPipMode(requireContext()));
        }
        int thirdSource = DesktopCardSettings.getThirdColumnSource(requireContext());
        if (radioThirdApp != null) {
            radioThirdApp.setChecked(thirdSource == DesktopCardSettings.THIRD_SOURCE_APP);
        }
        if (radioThirdCast != null) {
            radioThirdCast.setChecked(thirdSource == DesktopCardSettings.THIRD_SOURCE_CAST);
        }
        updateThirdSourceUi(thirdSource);
        updateLayoutModeUi(layoutMode);
        refreshThirdPipApp();
        refreshMapFloatCustomizeStatus();
        refreshMusicCardCustomizeStatus();
        refreshMapPipCustomizeStatus();
        refreshMusicPipCustomizeStatus();
        updatePipCustomizeVisibility();
    }

    /**
     * 画中画模式与普通窗口形态的自定义入口二选一显示：
     * 开启画中画时只显示画中画自定义，关闭时只显示悬浮地图/音乐卡片自定义。
     */
    private void updatePipCustomizeVisibility() {
        boolean mapPip = switchMapPipMode != null && switchMapPipMode.isChecked();
        boolean musicPip = switchMusicPipMode != null && switchMusicPipMode.isChecked();
        if (layoutMapPipCustomize != null) {
            layoutMapPipCustomize.setVisibility(mapPip ? View.VISIBLE : View.GONE);
        }
        if (layoutMapFloatCustomize != null) {
            layoutMapFloatCustomize.setVisibility(mapPip ? View.GONE : View.VISIBLE);
        }
        if (layoutMusicPipCustomize != null) {
            layoutMusicPipCustomize.setVisibility(musicPip ? View.VISIBLE : View.GONE);
        }
        if (layoutMusicCardCustomize != null) {
            layoutMusicCardCustomize.setVisibility(musicPip ? View.GONE : View.VISIBLE);
        }
    }

    /**
     * 根据布局模式显示/隐藏三栏布局专属项
     */
    private void updateLayoutModeUi(int layoutMode) {
        if (groupThirdPip != null) {
            groupThirdPip.setVisibility(layoutMode == DesktopCardSettings.LAYOUT_THREE_COLUMN
                    ? View.VISIBLE : View.GONE);
        }
    }

    /**
     * 第三栏内容切换：选「手机投屏」时隐藏应用选择与画中画开关，并显示投屏地址提示
     */
    private void updateThirdSourceUi(int source) {
        boolean cast = source == DesktopCardSettings.THIRD_SOURCE_CAST;
        if (layoutThirdPipApp != null) {
            layoutThirdPipApp.setVisibility(cast ? View.GONE : View.VISIBLE);
        }
        if (layoutThirdPipSwitch != null) {
            layoutThirdPipSwitch.setVisibility(cast ? View.GONE : View.VISIBLE);
        }
        if (textThirdCastHint != null) {
            textThirdCastHint.setVisibility(cast ? View.VISIBLE : View.GONE);
            if (cast) {
                textThirdCastHint.setText("手机与车机连接同一热点后，在手机端投屏到 "
                        + cn.youth996.ui.core.CastReceiverManager.getLocalIp() + ":"
                        + cn.youth996.ui.core.CastReceiverManager.PORT
                        + "（一期为自研协议，手机发送端将在后续版本提供）");
            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        // 首次展示以及从系统设置页返回后，刷新两个权限开关的真实状态
        refreshPermissionSwitches();
    }

    /**
     * 同步 ADB 授权 / 默认桌面开关的真实状态
     */
    private void refreshPermissionSwitches() {
        if (getContext() == null) return;

        boolean adbAuthorized = isAdbAuthorized();
        if (adbAuthorized) {
            // 只要检测到授权完整生效，就记住状态，供重启后自动恢复
            cn.youth996.ui.adb.AdbAuthorizationKeeper.setEnabled(requireContext(), true);
        }
        bindingPermissionSwitches = true;
        if (switchAdbAuthorized != null) {
            switchAdbAuthorized.setChecked(adbAuthorized);
        }
        if (textAdbStatus != null) {
            textAdbStatus.setText(adbAuthorized
                    ? "已授权：通知监听、无障碍等特殊权限已生效"
                    : "未授权，开启开关自动授权");
        }

        boolean defaultLauncher = isDefaultLauncher();
        if (switchDefaultLauncher != null) {
            switchDefaultLauncher.setChecked(defaultLauncher);
        }
        if (textHomeStatus != null) {
            textHomeStatus.setText(defaultLauncher
                    ? "当前已是默认桌面"
                    : "未设为默认桌面，开启开关后选择Youth桌面");
        }

        // 通知监听权限：模拟器/普通环境可在系统设置里手动开启；
        // 真机通常由 ADB 授权一并开启，这里仅展示状态并提供入口
        boolean notificationEnabled = isNotificationListenerEnabled();
        if (textNotificationStatus != null) {
            textNotificationStatus.setText(notificationEnabled
                    ? "已开启"
                    : "未开启，点击去授权（真机可通过ADB授权开启）");
        }
        bindingPermissionSwitches = false;
    }

    /** 检查通知监听器是否已启用 */
    private boolean isNotificationListenerEnabled() {
        if (getContext() == null) {
            return false;
        }
        try {
            String flat = android.provider.Settings.Secure.getString(
                    requireContext().getContentResolver(),
                    "enabled_notification_listeners");
            return flat != null && flat.contains(requireContext().getPackageName());
        } catch (Exception e) {
            return false;
        }
    }

    /** 打开系统通知监听权限设置页 */
    private void openNotificationListenerSettings() {
        if (getContext() == null) {
            return;
        }
        try {
            Intent intent = new Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(requireContext(),
                    "无法打开设置，请手动开启'通知访问权限'", Toast.LENGTH_LONG).show();
        }
    }

    /**
     * ADB 授权是否完整生效（写设置、悬浮窗、用量统计、通知监听、无障碍）
     */
    private boolean isAdbAuthorized() {
        if (getContext() == null) return false;
        Context context = requireContext();
        try {
            if (!Settings.System.canWrite(context)) {
                return false;
            }
            if (context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS)
                    != PackageManager.PERMISSION_GRANTED) {
                return false;
            }

            AppOpsManager appOps = (AppOpsManager) context.getSystemService(Context.APP_OPS_SERVICE);
            if (appOps != null) {
                int uid = Process.myUid();
                String pkg = context.getPackageName();
                if (appOps.checkOpNoThrow(AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW, uid, pkg)
                        != AppOpsManager.MODE_ALLOWED) {
                    return false;
                }
                if (appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, uid, pkg)
                        != AppOpsManager.MODE_ALLOWED) {
                    return false;
                }
            }

            String listeners = Settings.Secure.getString(context.getContentResolver(),
                    "enabled_notification_listeners");
            if (listeners == null || !listeners.contains(context.getPackageName())) {
                return false;
            }

            String accessibility = Settings.Secure.getString(context.getContentResolver(),
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            return accessibility != null
                    && accessibility.contains(context.getPackageName() + "/")
                    && accessibility.contains("YouthAccessibilityService");
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 当前是否为默认桌面（HOME）。
     *
     * Android 10+ 默认桌面由 RoleManager 管理，优先查询角色归属；
     * 仅当角色机制不可用时才回退到解析 HOME Intent。
     */
    private boolean isDefaultLauncher() {
        if (getContext() == null) return false;
        Context context = requireContext();
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                android.app.role.RoleManager roleManager =
                        (android.app.role.RoleManager) context.getSystemService(Context.ROLE_SERVICE);
                if (roleManager != null && roleManager.isRoleAvailable(
                        android.app.role.RoleManager.ROLE_HOME)) {
                    return roleManager.isRoleHeld(android.app.role.RoleManager.ROLE_HOME);
                }
            }
        } catch (Exception e) {
            android.util.Log.w("SettingsSystemFragment", "查询 HOME 角色失败: " + e.getMessage());
        }
        try {
            Intent homeIntent = new Intent(Intent.ACTION_MAIN);
            homeIntent.addCategory(Intent.CATEGORY_HOME);
            ResolveInfo resolveInfo = context.getPackageManager()
                    .resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY);
            return resolveInfo != null
                    && resolveInfo.activityInfo != null
                    && context.getPackageName().equals(resolveInfo.activityInfo.packageName);
        } catch (Exception e) {
            return false;
        }
    }

    private void confirmRevokeAdbAuthorized() {
        if (getContext() == null) return;
        new android.app.AlertDialog.Builder(requireContext())
                .setTitle("关闭ADB授权")
                .setMessage("将撤销通过ADB授予的通知监听、无障碍、悬浮窗等特殊权限，"
                        + "画中画与通知控制等功能可能失效。\n\n确定要关闭吗？")
                .setPositiveButton("撤销授权", (dialog, which) -> revokeAdbAuthorized())
                .setNegativeButton("取消", (dialog, which) -> refreshPermissionSwitches())
                .setOnCancelListener(dialog -> refreshPermissionSwitches())
                .show();
    }

    private void revokeAdbAuthorized() {
        if (getContext() == null) return;
        // 先清除授权标记，避免撤销过程中“设置变化监听”又把权限重新写回
        cn.youth996.ui.adb.AdbAuthorizationKeeper.setEnabled(requireContext(), false);
        String packageName = requireContext().getPackageName();
        new AdbProtocolClient(requireContext(), "127.0.0.1", 5555)
                .revokePermissions(packageName, new AdbProtocolClient.AdbCallback() {
                    @Override
                    public void onConnectionSuccess() {}

                    @Override
                    public void onConnectionFailed(String error) {
                        if (getActivity() == null) return;
                        requireActivity().runOnUiThread(() -> {
                            showResultDialog("撤销失败",
                                    "无法连接本机ADB端口（127.0.0.1:5555）：\n" + error
                                            + "\n\n请确认车机已开启ADB调试。");
                        });
                    }

                    @Override
                    public void onCommandExecuted(boolean success, String output) {
                        if (getActivity() == null) return;
                        saveAdbNotificationAuthorized(requireContext(), false);
                        saveAdbAccessibilityAuthorized(requireContext(), false);
                        cn.youth996.ui.adb.AdbAuthorizationKeeper
                                .setEnabled(requireContext(), false);
                        requireActivity().runOnUiThread(() ->
                                showResultDialog("撤销完成", output));
                    }

                    @Override
                    public void onPermissionGranted() {}
                });
    }

    private void showResultDialog(String title, String message) {
        if (getContext() == null) return;
        new android.app.AlertDialog.Builder(requireContext())
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("确定", (dialog, which) -> refreshPermissionSwitches())
                .setOnCancelListener(dialog -> refreshPermissionSwitches())
                .show();
    }

    private void confirmSwitchAwayFromHome() {
        if (getContext() == null) return;
        new android.app.AlertDialog.Builder(requireContext())
                .setTitle("切换默认桌面")
                .setMessage("默认桌面需要在系统设置中更换，打开设置后选择其它桌面应用即可。")
                .setPositiveButton("去设置", (dialog, which) -> openHomeSettings())
                .setNegativeButton("取消", (dialog, which) -> refreshPermissionSwitches())
                .setOnCancelListener(dialog -> refreshPermissionSwitches())
                .show();
    }

    /**
     * 打开车机 ADB 开关页。
     * <p>
     * 车机的 ADB 开关页不对外导出，且进入时会校验 shared_prefs 里的 IS_VERIFY 标记，
     * 未校验会立即退出。流程：写入 IS_VERIFY=1 → 结束开发工具旧进程 → 打开开发工具 →
     * 无障碍点开「LOG控制/测试工具」页，后续开关由用户自行操作。
     */
    private void wakeAdbPage() {
        if (getContext() == null) return;
        final Context context = requireContext();
        Toast.makeText(context, "正在打开 ADB 开关页…", Toast.LENGTH_SHORT).show();

        writeDevToolsVerifyFlag(context);

        new Thread(() -> {
            killDevToolsProcessIfAdbReady(context);
            try {
                Thread.sleep(300);
            } catch (InterruptedException ignored) {
            }
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> openDevToolsAndGuide(context));
            }
        }).start();
    }

    /** 向 BYD 账号服务写入开发工具校验标记，跳过扫码校验，否则 LOG 页会立即退出 */
    private void writeDevToolsVerifyFlag(Context context) {
        try {
            Intent save = new Intent("byd.intent.action.SAVE_FILE");
            save.setPackage("com.byd.accountservice");
            save.putExtra("file_path", "/data/data/com.byd.byddevelopmenttools/shared_prefs/");
            save.putExtra("file_name", "com.byd.byddevelopmenttools.xml");
            save.putExtra("str_value", "<map><int name=\"IS_VERIFY\" value=\"1\" /></map>");
            context.sendBroadcast(save);
        } catch (Exception e) {
            Log.w("SettingsSystemFragment", "写入开发工具校验标记失败: " + e.getMessage());
        }
    }

    /** 本机 ADB 可用时结束开发工具旧进程，否则它缓存了旧的 SharedPreferences，页面会被判定为未校验 */
    private void killDevToolsProcessIfAdbReady(Context context) {
        boolean reachable = false;
        try (java.net.Socket probe = new java.net.Socket()) {
            probe.connect(new java.net.InetSocketAddress("127.0.0.1", 5555), 400);
            reachable = true;
        } catch (Exception ignored) {
        }
        if (!reachable) return;

        final java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(1);
        try {
            new AdbProtocolClient(context, "127.0.0.1", 5555).executeShellCommands(
                    new String[]{"am kill com.byd.byddevelopmenttools"},
                    new AdbProtocolClient.AdbCallback() {
                        @Override
                        public void onConnectionSuccess() {
                        }

                        @Override
                        public void onConnectionFailed(String error) {
                            latch.countDown();
                        }

                        @Override
                        public void onCommandExecuted(boolean success, String output) {
                            latch.countDown();
                        }

                        @Override
                        public void onPermissionGranted() {
                        }
                    });
            latch.await(1200, java.util.concurrent.TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            Log.w("SettingsSystemFragment", "结束开发工具进程失败: " + e.getMessage());
        }
    }

    private void openDevToolsAndGuide(Context context) {
        try {
            Intent devTools = new Intent("android.byd.intent.action.BYD_DEVELOPMENT_TOOLS");
            devTools.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(devTools);
        } catch (Exception e) {
            Log.w("SettingsSystemFragment", "打开开发工具失败: " + e.getMessage());
            dialAdbVerifyCode();
            return;
        }
        autoNavigateToAdbSwitch();
    }

    /** 用无障碍打开开发工具里的「LOG控制/测试工具」页；页面内的开关由用户自行操作 */
    private void autoNavigateToAdbSwitch() {
        final YouthAccessibilityService service = YouthAccessibilityService.getInstance();
        if (service == null) {
            if (getContext() != null) {
                Toast.makeText(requireContext(), "请点「LOG控制/测试工具」进入 ADB 开关页",
                        Toast.LENGTH_LONG).show();
            }
            return;
        }
        new Thread(() -> {
            try {
                Thread.sleep(600);
                if (service.hasNodeText("LOG控制开关")) return;
                if (!clickByText(service, "LOG控制/测试工具", 16)) {
                    Log.w("SettingsSystemFragment", "无障碍：未找到开发工具入口");
                }
            } catch (InterruptedException ignored) {
            }
        }).start();
    }

    private boolean clickByText(YouthAccessibilityService service, String text, int attempts)
            throws InterruptedException {
        for (int i = 0; i < attempts; i++) {
            if (service.findAndClickNodeByText(text)) return true;
            Thread.sleep(300);
        }
        return false;
    }

    private void dialAdbVerifyCode() {
        try {
            Intent dial = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:*#91532547#*"));
            dial.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(dial);
        } catch (Exception e) {
            if (getContext() != null) {
                Toast.makeText(requireContext(), "当前车型不支持，请手动打开开发工具",
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    private void openHomeSettings() {
        if (getContext() == null) return;
        try {
            startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS));
            } catch (Exception ignored) {
                Toast.makeText(requireContext(), "无法打开系统设置，请手动设置默认桌面",
                        Toast.LENGTH_SHORT).show();
            }
        }
    }

    /**
     * 状态栏 / 导航栏开关同时控制桌面内与其它应用上方的全局悬浮栏：
     * 保存开关状态并同步悬浮窗服务。
     */
    private void applyBarSwitch(boolean isChecked, String key) {
        if (prefs == null || getContext() == null) {
            return;
        }
        prefs.edit().putBoolean(key, isChecked).apply();
        cn.youth996.ui.service.GlobalBarService.sync(requireContext());
        if (isChecked && !Settings.canDrawOverlays(requireContext())) {
            Toast.makeText(requireContext(), "已开启；未授权悬浮窗，其他应用上方暂时不显示",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void setupListeners() {
        if (switchShowStatusbar != null) {
            switchShowStatusbar.setOnCheckedChangeListener((buttonView, isChecked) ->
                    applyBarSwitch(isChecked, KEY_SHOW_STATUSBAR));
        }

        if (layoutWakeAdbPage != null) {
            layoutWakeAdbPage.setOnClickListener(v -> wakeAdbPage());
        }

        if (layoutNotificationPermission != null) {
            layoutNotificationPermission.setOnClickListener(v -> openNotificationListenerSettings());
        }

        if (switchShowNavbar != null) {
            switchShowNavbar.setOnCheckedChangeListener((buttonView, isChecked) ->
                    applyBarSwitch(isChecked, KEY_SHOW_NAVBAR));
        }

        if (switchKeepScreenOn != null) {
            switchKeepScreenOn.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (prefs != null) {
                    prefs.edit().putBoolean(KEY_KEEP_SCREEN_ON, isChecked).apply();
                }
            });
        }

        if (switchAdbAuthorized != null) {
            switchAdbAuthorized.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (bindingPermissionSwitches || getContext() == null) return;
                if (isChecked) {
                    if (isAdbAuthorized()) return;
                    // 静默授权：直接连接并授予权限，过程与错误只写日志
                    executeAdbGrant();
                } else {
                    confirmRevokeAdbAuthorized();
                }
            });
        }

        if (switchDefaultLauncher != null) {
            switchDefaultLauncher.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (bindingPermissionSwitches || getContext() == null) return;
                if (isChecked) {
                    if (!isDefaultLauncher()) {
                        setAsHomeLauncher();
                    }
                } else {
                    if (isDefaultLauncher()) {
                        confirmSwitchAwayFromHome();
                    }
                }
            });
        }

        if (layoutFloatMapApp != null) {
            layoutFloatMapApp.setOnClickListener(v -> showMapAppPickerDialog());
        }

        if (layoutMusicApp != null) {
            layoutMusicApp.setOnClickListener(v -> showMusicAppPickerDialog());
        }

        if (switchMusicPipMode != null) {
            switchMusicPipMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (getContext() == null) return;
                DesktopCardSettings.setMusicPipMode(requireContext(), isChecked);
                updatePipCustomizeVisibility();
                applyCardPipSettings();
                if (isChecked && DesktopCardSettings.getMusicPackage(requireContext()).isEmpty()) {
                    Toast.makeText(requireContext(), "请先选择默认音乐应用",
                            Toast.LENGTH_SHORT).show();
                }
            });
        }

        if (switchOnlineLyrics != null) {
            switchOnlineLyrics.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (getContext() == null) return;
                DesktopCardSettings.setOnlineLyricsEnabled(requireContext(), isChecked);
                if (isChecked) {
                    // 开启后立即为当前歌曲重新匹配歌词
                    MediaNotificationListenerService service =
                            MediaNotificationListenerService.getInstance();
                    if (service != null) {
                        service.requestOnlineLyricsRefresh();
                    }
                }
            });
        }

        if (switchMapPipMode != null) {
            switchMapPipMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (getContext() == null) return;
                FloatingWindowManager.setMapPipMode(requireContext(), isChecked);
                updatePipCustomizeVisibility();
                // 切换模式时先关闭悬浮窗形态，再按卡片画中画模式重新应用
                if (FloatingWindowManager.isAmapFloatShowing()) {
                    FloatingWindowManager.hideAmapFloatMap(requireContext());
                }
                applyCardPipSettings();
            });
        }

        if (radioGroupLayoutMode != null) {
            radioGroupLayoutMode.setOnCheckedChangeListener((group, checkedId) -> {
                if (getContext() == null) return;
                if (checkedId != R.id.radio_layout_two && checkedId != R.id.radio_layout_three) {
                    return;
                }
                int mode = checkedId == R.id.radio_layout_three
                        ? DesktopCardSettings.LAYOUT_THREE_COLUMN
                        : DesktopCardSettings.LAYOUT_TWO_COLUMN;
                updateLayoutModeUi(mode);
                if (DesktopCardSettings.getLayoutMode(requireContext()) != mode) {
                    DesktopCardSettings.setLayoutMode(requireContext(), mode);
                    applyCardPipSettings();
                }
            });
        }

        if (radioGroupThirdSource != null) {
            radioGroupThirdSource.setOnCheckedChangeListener((group, checkedId) -> {
                if (getContext() == null) return;
                if (checkedId != R.id.radio_third_app && checkedId != R.id.radio_third_cast) {
                    return;
                }
                int source = checkedId == R.id.radio_third_cast
                        ? DesktopCardSettings.THIRD_SOURCE_CAST
                        : DesktopCardSettings.THIRD_SOURCE_APP;
                updateThirdSourceUi(source);
                if (DesktopCardSettings.getThirdColumnSource(requireContext()) != source) {
                    DesktopCardSettings.setThirdColumnSource(requireContext(), source);
                    applyCardPipSettings();
                }
            });
        }

        if (layoutThirdPipApp != null) {
            layoutThirdPipApp.setOnClickListener(v -> showThirdPipAppPickerDialog());
        }

        if (switchThirdPipMode != null) {
            switchThirdPipMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (getContext() == null) return;
                if (isChecked && DesktopCardSettings.getThirdPipPackage(requireContext()).isEmpty()) {
                    buttonView.setChecked(false);
                    showThirdPipAppPickerDialog();
                    return;
                }
                DesktopCardSettings.setThirdPipMode(requireContext(), isChecked);
                applyCardPipSettings();
            });
        }

        if (layoutMapFloatCustomize != null) {
            layoutMapFloatCustomize.setOnClickListener(v -> showMapFloatCustomizeDialog());
        }

        if (layoutMusicCardCustomize != null) {
            layoutMusicCardCustomize.setOnClickListener(v -> showMusicCardCustomizeDialog());
        }

        if (layoutMapPipCustomize != null) {
            layoutMapPipCustomize.setOnClickListener(v -> showPipCustomizeDialog(true));
        }

        if (layoutMusicPipCustomize != null) {
            layoutMusicPipCustomize.setOnClickListener(v -> showPipCustomizeDialog(false));
        }
    }

    /**
     * 通知桌面按最新设置重新应用音乐/地图卡片画中画
     */
    private void applyCardPipSettings() {
        if (getActivity() instanceof cn.youth996.ui.core.MainActivity) {
            ((cn.youth996.ui.core.MainActivity) getActivity()).applyCardPipWindows();
        }
    }

    /**
     * 回显当前选择的悬浮地图应用（图标 + 包名）
     */
    private void refreshFloatMapApp() {
        if (getContext() == null || textFloatMapPackage == null) return;

        String mapPackage = FloatingWindowManager.getMapPackage(requireContext());
        textFloatMapPackage.setText(mapPackage);

        if (imgFloatMapIcon != null) {
            try {
                PackageManager pm = requireContext().getPackageManager();
                imgFloatMapIcon.setImageDrawable(pm.getApplicationIcon(mapPackage));
            } catch (Exception e) {
                imgFloatMapIcon.setImageDrawable(null);
            }
        }
    }

    /**
     * 回显当前选择的默认音乐应用（图标 + 包名）
     */
    private void refreshMusicApp() {
        if (getContext() == null || textMusicPackage == null) return;

        String musicPackage = DesktopCardSettings.getMusicPackage(requireContext());
        textMusicPackage.setText(musicPackage.isEmpty() ? "未选择" : musicPackage);

        if (imgMusicIcon != null) {
            if (musicPackage.isEmpty()) {
                imgMusicIcon.setImageDrawable(null);
                return;
            }
            try {
                PackageManager pm = requireContext().getPackageManager();
                imgMusicIcon.setImageDrawable(pm.getApplicationIcon(musicPackage));
            } catch (Exception e) {
                imgMusicIcon.setImageDrawable(null);
            }
        }
    }

    private interface OnAppSelectedListener {
        void onAppSelected(String packageName);
    }

    /**
     * 弹出已安装应用列表，选择作为悬浮地图的应用
     */
    private void showMapAppPickerDialog() {
        showAppPickerDialog("选择默认地图应用",
                FloatingWindowManager.getMapPackage(requireContext()),
                packageName -> {
                    FloatingWindowManager.setMapPackage(requireContext(), packageName);
                    refreshFloatMapApp();
                    // 地图画中画开启时立即切换到新应用
                    applyCardPipSettings();
                    Toast.makeText(requireContext(), "已设置默认地图: " + packageName,
                            Toast.LENGTH_SHORT).show();
                });
    }

    /**
     * 弹出已安装应用列表，选择作为默认音乐的应用
     */
    private void showMusicAppPickerDialog() {
        showAppPickerDialog("选择默认音乐应用",
                DesktopCardSettings.getMusicPackage(requireContext()),
                packageName -> {
                    DesktopCardSettings.setMusicPackage(requireContext(), packageName);
                    refreshMusicApp();
                    // 音乐画中画开启时立即切换到新应用
                    applyCardPipSettings();
                    Toast.makeText(requireContext(), "已设置默认音乐: " + packageName,
                            Toast.LENGTH_SHORT).show();
                });
    }

    /**
     * 弹出已安装应用列表，选择三栏布局中间栏的画中画应用
     */
    private void showThirdPipAppPickerDialog() {
        showAppPickerDialog("选择第三栏画中画应用",
                DesktopCardSettings.getThirdPipPackage(requireContext()),
                packageName -> {
                    DesktopCardSettings.setThirdPipPackage(requireContext(), packageName);
                    DesktopCardSettings.setThirdPipMode(requireContext(), true);
                    if (switchThirdPipMode != null) {
                        switchThirdPipMode.setChecked(true);
                    }
                    refreshThirdPipApp();
                    applyCardPipSettings();
                });
    }

    /**
     * 回显第三栏画中画应用（图标 + 应用名）
     */
    private void refreshThirdPipApp() {
        if (getContext() == null || textThirdPipPackage == null) return;

        String packageName = DesktopCardSettings.getThirdPipPackage(requireContext());
        if (packageName.isEmpty()) {
            textThirdPipPackage.setText("未选择");
            if (imgThirdPipIcon != null) {
                imgThirdPipIcon.setImageDrawable(null);
            }
            return;
        }
        try {
            PackageManager pm = requireContext().getPackageManager();
            android.content.pm.ApplicationInfo info = pm.getApplicationInfo(packageName, 0);
            textThirdPipPackage.setText(pm.getApplicationLabel(info));
            if (imgThirdPipIcon != null) {
                imgThirdPipIcon.setImageDrawable(pm.getApplicationIcon(info));
            }
        } catch (Exception e) {
            textThirdPipPackage.setText(packageName);
            if (imgThirdPipIcon != null) {
                imgThirdPipIcon.setImageDrawable(null);
            }
        }
    }

    /**
     * 通用应用选择弹窗
     */
    private void showAppPickerDialog(String title, String currentPackage,
                                     OnAppSelectedListener listener) {
        if (getContext() == null) return;

        PackageManager pm = requireContext().getPackageManager();
        Intent launcherIntent = new Intent(Intent.ACTION_MAIN);
        launcherIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        java.util.List<android.content.pm.ResolveInfo> resolveInfos = pm.queryIntentActivities(launcherIntent, 0);

        java.util.List<android.content.pm.ResolveInfo> apps = new java.util.ArrayList<>();
        for (android.content.pm.ResolveInfo info : resolveInfos) {
            // 排除自身
            if (!info.activityInfo.packageName.equals(requireContext().getPackageName())) {
                apps.add(info);
            }
        }
        apps.sort((a, b) -> a.loadLabel(pm).toString().compareToIgnoreCase(b.loadLabel(pm).toString()));

        int checkedIndex = -1;
        for (int i = 0; i < apps.size(); i++) {
            if (apps.get(i).activityInfo.packageName.equals(currentPackage)) {
                checkedIndex = i;
                break;
            }
        }

        android.widget.ArrayAdapter<android.content.pm.ResolveInfo> adapter =
            new android.widget.ArrayAdapter<android.content.pm.ResolveInfo>(requireContext(), R.layout.item_app_choice, apps) {
                @NonNull
                @Override
                public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                    View itemView = convertView;
                    if (itemView == null) {
                        itemView = LayoutInflater.from(getContext()).inflate(R.layout.item_app_choice, parent, false);
                    }
                    android.content.pm.ResolveInfo info = getItem(position);
                    if (info != null) {
                        ((ImageView) itemView.findViewById(R.id.img_app_icon)).setImageDrawable(info.loadIcon(pm));
                        ((TextView) itemView.findViewById(R.id.text_app_name)).setText(info.loadLabel(pm));
                        ((TextView) itemView.findViewById(R.id.text_app_package)).setText(info.activityInfo.packageName);
                    }
                    return itemView;
                }
            };

        new android.app.AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setSingleChoiceItems(adapter, checkedIndex, (dialog, which) -> {
                String packageName = apps.get(which).activityInfo.packageName;
                listener.onAppSelected(packageName);
                dialog.dismiss();
            })
            .setNegativeButton("取消", null)
            .show();
    }

    /**
     * 静默授权：直接连接本机 ADB 并授予权限，不弹窗、不提示；
     * 连接失败或授权异常只记录日志，并把开关恢复为真实状态。
     */
    private void executeAdbGrant() {
        if (getContext() == null) return;

        String packageName = requireContext().getPackageName();
        Log.i("SettingsSystemFragment", "开始静默ADB授权");
        AdbProtocolClient adbClient = new AdbProtocolClient(requireContext(), "127.0.0.1", 5555);
        adbClient.connectAndGrantPermission(packageName, new AdbProtocolClient.AdbCallback() {
            @Override
            public void onConnectionSuccess() {
                Log.i("SettingsSystemFragment", "ADB已连接，开始授权");
            }

            @Override
            public void onConnectionFailed(String error) {
                Log.e("SettingsSystemFragment", "ADB授权连接失败: " + error);
                if (getActivity() == null) return;
                requireActivity().runOnUiThread(() -> refreshPermissionSwitches());
            }

            @Override
            public void onCommandExecuted(boolean success, String output) {
                Log.i("SettingsSystemFragment", "ADB授权结果 success=" + success + "\n" + output);
                if (getActivity() == null) return;
                if (!success) {
                    requireActivity().runOnUiThread(() -> refreshPermissionSwitches());
                }
            }

            @Override
            public void onPermissionGranted() {
                Log.i("SettingsSystemFragment", "ADB授权完成");
                if (getActivity() == null) return;
                requireActivity().runOnUiThread(() -> {
                    // 保存ADB授权标记，用于重启后自动恢复 ADB / 通知监听 / 无障碍
                    saveAdbNotificationAuthorized(requireContext(), true);
                    saveAdbAccessibilityAuthorized(requireContext(), true);
                    cn.youth996.ui.adb.AdbAuthorizationKeeper
                            .setEnabled(requireContext(), true);

                    refreshPermissionSwitches();

                    android.os.Handler mainHandler = new android.os.Handler(requireContext().getMainLooper());
                    mainHandler.postDelayed(() -> {
                        restartMusicListening();
                    }, 2000);
                });
            }
        });
    }

    // ==================== 悬浮地图窗口自定义 ====================

    /** 回显"悬浮地图窗口自定义"行的副标题（当前值 or "未启用，使用默认位置"） */
    private void refreshMapFloatCustomizeStatus() {
        if (getContext() == null || textMapFloatCustomStatus == null) return;
        if (cn.youth996.ui.core.FloatingWindowManager.isMapCustomizeEnabled(requireContext())) {
            cn.youth996.ui.core.FloatingWindowManager.MapCustomize c =
                    cn.youth996.ui.core.FloatingWindowManager.getMapCustomize(requireContext());
            textMapFloatCustomStatus.setText("已启用：top=" + c.topDp + "dp  left=" + c.leftDp
                    + "dp  " + c.widthDp + "x" + c.heightDp + "dp");
        } else {
            textMapFloatCustomStatus.setText("未启用：使用默认位置，点击自定义");
        }
    }

    // ==================== 音乐卡片窗口自定义 ====================

    /** 回显"音乐卡片窗口自定义"行的副标题 */
    private void refreshMusicCardCustomizeStatus() {
        if (getContext() == null || textMusicCardCustomStatus == null) return;
        if (cn.youth996.ui.core.FloatingWindowManager.isMusicCustomizeEnabled(requireContext())) {
            cn.youth996.ui.core.FloatingWindowManager.MapCustomize c =
                    cn.youth996.ui.core.FloatingWindowManager.getMusicCustomize(requireContext());
            textMusicCardCustomStatus.setText("已启用：top=" + c.topDp + "dp  left=" + c.leftDp
                    + "dp  " + c.widthDp + "x" + c.heightDp + "dp");
        } else {
            textMusicCardCustomStatus.setText("未启用：使用默认位置（紧贴悬浮地图右侧）");
        }
    }

    /**
     * 弹出"音乐卡片窗口自定义"对话框。
     * 复用地图自定义对话框的布局与逻辑，仅数据来源和默认值不同。
     */
    private void showMusicCardCustomizeDialog() {
        if (getContext() == null) return;
        final Context ctx = requireContext();
        final MainActivity activity = mainActivity();
        LayoutInflater inflater = LayoutInflater.from(ctx);
        View dialogView = inflater.inflate(R.layout.dialog_map_pip_customize, null);

        final boolean wasEnabled = FloatingWindowManager.isMusicCustomizeEnabled(ctx);
        final FloatingWindowManager.MapCustomize oldValue = FloatingWindowManager.getMusicCustomize(ctx);
        final boolean[] confirmed = {false};

        FloatingWindowManager.MapCustomize current = wasEnabled
                ? oldValue
                : FloatingWindowManager.getDefaultMusicCustomize(ctx);

        float density = ctx.getResources().getDisplayMetrics().density;
        int screenW = ctx.getResources().getDisplayMetrics().widthPixels;
        int screenH = ctx.getResources().getDisplayMetrics().heightPixels;
        int screenWDp = Math.round(screenW / density);
        int screenHDp = Math.round(screenH / density);

        // left 上限允许到"屏宽 - 最小宽度(150dp) - 8dp 安全边距"，让用户能把卡片贴到右边缘
        int maxLeftForMusic = Math.max(200, screenWDp - 150 - 8);
        int maxTopForMusic = Math.max(200, screenHDp - 80 - 8);

        final int[] values = new int[] {
                clamp(current.topDp, 0, maxTopForMusic),
                clamp(current.leftDp, 8, maxLeftForMusic),
                clamp(current.widthDp, 150, 2000),
                clamp(current.heightDp, 80, 2000),
                clamp(current.cornerDp, 0, 60)
        };

        int[] step = new int[] { 2, 2, 2, 2, 2 };
        int[] min = new int[] { 0, 8, 150, 80, 0 };
        int[] max = new int[] { maxTopForMusic, maxLeftForMusic, 2000, 2000, 60 };
        int[] ids = new int[] {
                R.id.stepper_top, R.id.stepper_left, R.id.stepper_width,
                R.id.stepper_height, R.id.stepper_corner
        };

        // 参数变化即写入并实时应用到桌面上的真实音乐卡片
        Runnable applyLive = () -> {
            FloatingWindowManager.setMusicCustomize(ctx, toCustomize(values));
            if (activity != null) activity.applyMusicCardCustomizeLive();
        };

        android.app.Dialog dialog = createCustomizeDialog(dialogView,
                "音乐卡片窗口自定义", false);

        for (int i = 0; i < ids.length; i++) {
            LinearLayout stepper = dialogView.findViewById(ids[i]);
            bindStepperEditText(stepper, values, i, step[i], min[i], max[i], applyLive);
        }

        dismissSettingsDialog();
        applyLive.run();

        dialog.setOnDismissListener(d -> {
            if (!confirmed[0]) {
                // 取消：恢复原有配置并还原桌面窗口状态
                FloatingWindowManager.setMusicCustomize(ctx,
                        new FloatingWindowManager.MapCustomize(wasEnabled,
                                oldValue.topDp, oldValue.leftDp, oldValue.widthDp,
                                oldValue.heightDp, oldValue.cornerDp));
                if (activity != null) activity.restoreDesktopWindowsAfterCustomize();
            }
            refreshMusicCardCustomizeStatus();
        });

        dialogView.findViewById(R.id.btn_reset).setOnClickListener(v -> {
            FloatingWindowManager.MapCustomize def =
                    FloatingWindowManager.getDefaultMusicCustomize(ctx);
            values[0] = clamp(def.topDp, 0, maxTopForMusic);
            values[1] = clamp(def.leftDp, 8, maxLeftForMusic);
            values[2] = clamp(def.widthDp, 150, 2000);
            values[3] = clamp(def.heightDp, 80, 2000);
            values[4] = clamp(def.cornerDp, 0, 60);
            // 同步所有步进器的 EditText 显示（setText 会触发 TextWatcher，幂等安全）
            for (int i = 0; i < ids.length; i++) {
                LinearLayout stepper = dialogView.findViewById(ids[i]);
                EditText edit = stepper.findViewById(R.id.text_value);
                edit.setText(String.valueOf(values[i]));
            }
            applyLive.run();
        });

        dialogView.findViewById(R.id.btn_ok).setOnClickListener(v -> {
            confirmed[0] = true;
            FloatingWindowManager.setMusicCustomize(ctx, toCustomize(values));
            if (activity != null) activity.applyMusicCardCustomizeLive();
            refreshMusicCardCustomizeStatus();
            dialog.dismiss();
        });
    }

    // ==================== 画中画窗口自定义（地图/音乐） ====================

    /** 回显"地图画中画窗口自定义"行的副标题 */
    private void refreshMapPipCustomizeStatus() {
        if (getContext() == null || textMapPipCustomStatus == null) return;
        if (cn.youth996.ui.core.FloatingWindowManager.isMapPipCustomizeEnabled(requireContext())) {
            cn.youth996.ui.core.FloatingWindowManager.MapCustomize c =
                    cn.youth996.ui.core.FloatingWindowManager.getMapPipCustomize(requireContext());
            textMapPipCustomStatus.setText("已启用：left=" + c.leftDp + "dp  top=" + c.topDp
                    + "dp  " + c.widthDp + "x" + c.heightDp + "dp");
        } else {
            textMapPipCustomStatus.setText("未启用：使用默认位置与大小，点击自定义");
        }
    }

    /** 回显"音乐画中画窗口自定义"行的副标题 */
    private void refreshMusicPipCustomizeStatus() {
        if (getContext() == null || textMusicPipCustomStatus == null) return;
        if (cn.youth996.ui.core.FloatingWindowManager.isMusicPipCustomizeEnabled(requireContext())) {
            cn.youth996.ui.core.FloatingWindowManager.MapCustomize c =
                    cn.youth996.ui.core.FloatingWindowManager.getMusicPipCustomize(requireContext());
            textMusicPipCustomStatus.setText("已启用：left=" + c.leftDp + "dp  top=" + c.topDp
                    + "dp  " + c.widthDp + "x" + c.heightDp + "dp");
        } else {
            textMusicPipCustomStatus.setText("未启用：使用默认位置与大小，点击自定义");
        }
    }

    /**
     * 弹出画中画窗口自定义对话框（地图/音乐共用）。
     * 画中画卡片圆角由背景 drawable 固定，因此隐藏圆角设置行。
     */
    private void showPipCustomizeDialog(boolean map) {
        if (getContext() == null) return;
        final Context ctx = requireContext();
        final MainActivity activity = mainActivity();
        LayoutInflater inflater = LayoutInflater.from(ctx);
        View dialogView = inflater.inflate(R.layout.dialog_map_pip_customize, null);

        View cornerRow = dialogView.findViewById(R.id.row_corner);
        if (cornerRow != null) {
            cornerRow.setVisibility(View.GONE);
        }

        final boolean wasEnabled = map
                ? FloatingWindowManager.isMapPipCustomizeEnabled(ctx)
                : FloatingWindowManager.isMusicPipCustomizeEnabled(ctx);
        final FloatingWindowManager.MapCustomize oldValue = map
                ? FloatingWindowManager.getMapPipCustomize(ctx)
                : FloatingWindowManager.getMusicPipCustomize(ctx);
        final boolean[] confirmed = {false};

        FloatingWindowManager.MapCustomize current;
        if (wasEnabled) {
            current = oldValue;
        } else {
            current = map
                    ? FloatingWindowManager.getDefaultMapPipCustomize(ctx)
                    : FloatingWindowManager.getDefaultMusicPipCustomize(ctx);
        }

        float density = ctx.getResources().getDisplayMetrics().density;
        int screenWDp = Math.round(
                ctx.getResources().getDisplayMetrics().widthPixels / density);
        int screenHDp = Math.round(
                ctx.getResources().getDisplayMetrics().heightPixels / density);

        int minWidth = map ? 200 : 150;
        int minHeight = map ? 150 : 80;
        int maxLeft = Math.max(200, screenWDp - minWidth - 8);
        int maxTop = Math.max(200, screenHDp - minHeight - 8);

        final int[] values = new int[] {
                clamp(current.topDp, 0, maxTop),
                clamp(current.leftDp, 0, maxLeft),
                clamp(current.widthDp, minWidth, 2000),
                clamp(current.heightDp, minHeight, 2000),
                16
        };

        int[] step = new int[] { 2, 2, 2, 2 };
        int[] min = new int[] { 0, 0, minWidth, minHeight };
        int[] max = new int[] { maxTop, maxLeft, 2000, 2000 };
        int[] ids = new int[] {
                R.id.stepper_top, R.id.stepper_left, R.id.stepper_width, R.id.stepper_height
        };

        // 参数变化即写入并实时应用到桌面上的真实画中画窗口
        Runnable applyLive = () -> {
            FloatingWindowManager.MapCustomize value = toCustomize(values);
            if (map) {
                FloatingWindowManager.setMapPipCustomize(ctx, value);
            } else {
                FloatingWindowManager.setMusicPipCustomize(ctx, value);
            }
            if (activity != null) activity.applyPipCustomizeLive();
        };

        // 地图窗口在左侧，面板放右边；音乐窗口在右侧，面板放左边
        android.app.Dialog dialog = createCustomizeDialog(dialogView,
                map ? "地图画中画窗口自定义" : "音乐画中画窗口自定义", map);

        for (int i = 0; i < ids.length; i++) {
            LinearLayout stepper = dialogView.findViewById(ids[i]);
            bindStepperEditText(stepper, values, i, step[i], min[i], max[i], applyLive);
        }

        dismissSettingsDialog();
        applyLive.run();

        dialog.setOnDismissListener(d -> {
            if (!confirmed[0]) {
                // 取消：恢复原有配置并还原桌面窗口状态
                FloatingWindowManager.MapCustomize restore =
                        new FloatingWindowManager.MapCustomize(wasEnabled,
                                oldValue.topDp, oldValue.leftDp, oldValue.widthDp,
                                oldValue.heightDp, oldValue.cornerDp);
                if (map) {
                    FloatingWindowManager.setMapPipCustomize(ctx, restore);
                } else {
                    FloatingWindowManager.setMusicPipCustomize(ctx, restore);
                }
                if (activity != null) activity.restoreDesktopWindowsAfterCustomize();
            }
            refreshMapPipCustomizeStatus();
            refreshMusicPipCustomizeStatus();
        });

        dialogView.findViewById(R.id.btn_reset).setOnClickListener(v -> {
            FloatingWindowManager.MapCustomize def = map
                    ? FloatingWindowManager.getDefaultMapPipCustomize(ctx)
                    : FloatingWindowManager.getDefaultMusicPipCustomize(ctx);
            values[0] = clamp(def.topDp, 0, maxTop);
            values[1] = clamp(def.leftDp, 0, maxLeft);
            values[2] = clamp(def.widthDp, minWidth, 2000);
            values[3] = clamp(def.heightDp, minHeight, 2000);
            for (int i = 0; i < ids.length; i++) {
                LinearLayout stepper = dialogView.findViewById(ids[i]);
                EditText edit = stepper.findViewById(R.id.text_value);
                edit.setText(String.valueOf(values[i]));
            }
            applyLive.run();
        });

        dialogView.findViewById(R.id.btn_ok).setOnClickListener(v -> {
            confirmed[0] = true;
            FloatingWindowManager.MapCustomize value = toCustomize(values);
            if (map) {
                FloatingWindowManager.setMapPipCustomize(ctx, value);
                refreshMapPipCustomizeStatus();
            } else {
                FloatingWindowManager.setMusicPipCustomize(ctx, value);
                refreshMusicPipCustomizeStatus();
            }
            if (activity != null) activity.applyPipCustomizeLive();
            dialog.dismiss();
        });
    }

    /**
     * 弹出"悬浮地图窗口自定义"对话框（参考叁迪UI 设置页的悬浮地图窗口自定义面板）。
     * 实时预览：拖动步进器时预览区域同步更新模拟悬浮窗的位置/尺寸/圆角。
     */
    private void showMapFloatCustomizeDialog() {
        if (getContext() == null) return;
        final Context ctx = requireContext();
        final MainActivity activity = mainActivity();
        LayoutInflater inflater = LayoutInflater.from(ctx);
        View dialogView = inflater.inflate(R.layout.dialog_map_pip_customize, null);

        final boolean wasEnabled = FloatingWindowManager.isMapCustomizeEnabled(ctx);
        final boolean wasShowing = FloatingWindowManager.isAmapFloatShowing();
        final FloatingWindowManager.MapCustomize oldValue = FloatingWindowManager.getMapCustomize(ctx);
        final boolean[] confirmed = {false};

        // --- 当前编辑的值（dp） ---
        FloatingWindowManager.MapCustomize current = wasEnabled
                ? oldValue
                : FloatingWindowManager.getDefaultCustomize(ctx);

        // left/top 上限按设备屏宽动态计算（悬浮地图大面板最小宽 200dp，最小高 150dp）
        int screenWMap = ctx.getResources().getDisplayMetrics().widthPixels;
        int screenHMap = ctx.getResources().getDisplayMetrics().heightPixels;
        int densityMap = (int) ctx.getResources().getDisplayMetrics().density;
        int maxLeftForMap = Math.max(200, Math.round(screenWMap / (float) densityMap) - 200 - 8);
        int maxTopForMap = Math.max(200, Math.round(screenHMap / (float) densityMap) - 150 - 8);

        final int[] values = new int[] {
                clamp(current.topDp, 8, maxTopForMap),
                clamp(current.leftDp, 8, maxLeftForMap),
                clamp(current.widthDp, 200, 2000),
                clamp(current.heightDp, 150, 1200),
                clamp(current.cornerDp, 0, 60)
        };

        // --- 绑定 5 个步进器（支持 +/- 和直接输入数字） ---
        int[] step = new int[] { 2, 2, 2, 2, 2 };
        int[] min = new int[] { 8, 8, 200, 150, 0 };
        int[] max = new int[] { maxTopForMap, maxLeftForMap, 2000, 1200, 60 };
        int[] ids = new int[] {
                R.id.stepper_top, R.id.stepper_left, R.id.stepper_width,
                R.id.stepper_height, R.id.stepper_corner
        };

        // 参数变化即写入并实时应用到桌面上的真实悬浮地图
        Runnable applyLive = () -> {
            FloatingWindowManager.setMapCustomize(ctx, toCustomize(values));
            if (activity != null) activity.applyMapFloatCustomizeLive();
        };

        // 悬浮地图在左侧，调参面板贴右边
        android.app.Dialog dialog = createCustomizeDialog(dialogView, "悬浮地图窗口自定义", true);

        for (int i = 0; i < ids.length; i++) {
            LinearLayout stepper = dialogView.findViewById(ids[i]);
            bindStepperEditText(stepper, values, i, step[i], min[i], max[i], applyLive);
        }

        dismissSettingsDialog();
        applyLive.run();

        dialog.setOnDismissListener(d -> {
            if (!confirmed[0]) {
                // 取消：恢复原有配置；如果之前没显示悬浮地图则直接关闭
                FloatingWindowManager.setMapCustomize(ctx,
                        new FloatingWindowManager.MapCustomize(wasEnabled,
                                oldValue.topDp, oldValue.leftDp, oldValue.widthDp,
                                oldValue.heightDp, oldValue.cornerDp));
                if (FloatingWindowManager.isAmapFloatShowing()) {
                    FloatingWindowManager.hideAmapFloatMap(ctx);
                }
                if (wasShowing) {
                    FloatingWindowManager.showAmapFloatMap(ctx);
                }
            }
            refreshMapFloatCustomizeStatus();
        });

        // --- 底部按钮 ---
        dialogView.findViewById(R.id.btn_reset).setOnClickListener(v -> {
            FloatingWindowManager.MapCustomize def =
                    FloatingWindowManager.getDefaultCustomize(ctx);
            values[0] = clamp(def.topDp, 8, maxTopForMap);
            values[1] = clamp(def.leftDp, 8, maxLeftForMap);
            values[2] = clamp(def.widthDp, 200, 2000);
            values[3] = clamp(def.heightDp, 150, 1200);
            values[4] = clamp(def.cornerDp, 0, 60);
            // 同步所有步进器的 EditText 显示
            for (int i = 0; i < ids.length; i++) {
                LinearLayout stepper = dialogView.findViewById(ids[i]);
                EditText edit = stepper.findViewById(R.id.text_value);
                edit.setText(String.valueOf(values[i]));
            }
            applyLive.run();
        });

        dialogView.findViewById(R.id.btn_ok).setOnClickListener(v -> {
            confirmed[0] = true;
            FloatingWindowManager.setMapCustomize(ctx, toCustomize(values));
            refreshMapFloatCustomizeStatus();
            if (activity != null) activity.applyMapFloatCustomizeLive();
            dialog.dismiss();
        });
    }

    /**
     * 创建"悬浮调参面板"：小尺寸、靠一侧悬浮，不压暗桌面，
     * 方便一边看桌面上的真实窗口一边调参数。
     *
     * @param panelOnRight true 贴右上角，false 贴左上角（避开被调整的窗口）
     */
    private android.app.Dialog createCustomizeDialog(View dialogView, String title, boolean panelOnRight) {
        android.app.Dialog dialog = new android.app.Dialog(requireContext(),
                android.R.style.Theme_Translucent_NoTitleBar);
        dialog.setContentView(dialogView);

        TextView titleView = dialogView.findViewById(R.id.text_customize_title);
        if (titleView != null) titleView.setText(title);
        // 自定义时桌面上直接显示真实窗口，去掉缩放模拟预览区
        View preview = dialogView.findViewById(R.id.preview_container);
        if (preview != null) preview.setVisibility(View.GONE);

        dialog.setCanceledOnTouchOutside(true);
        dialog.show();

        android.view.Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(
                    new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
            android.util.DisplayMetrics dm = getResources().getDisplayMetrics();
            final int margin = Math.round(24 * dm.density);
            final int panelWidth = Math.min(Math.round(440 * dm.density),
                    Math.round(dm.widthPixels * 0.42f));
            final int screenW = dm.widthPixels;
            window.setLayout(panelWidth, android.view.WindowManager.LayoutParams.WRAP_CONTENT);
            android.view.WindowManager.LayoutParams lp = window.getAttributes();
            lp.gravity = android.view.Gravity.TOP | android.view.Gravity.START;
            lp.x = panelOnRight ? screenW - panelWidth - margin : margin;
            lp.y = margin;
            window.setAttributes(lp);

            // 标题栏可拖动，避免面板挡住正在调整的真实窗口
            if (titleView != null) {
                final float[] down = new float[2];
                final int[] origin = new int[2];
                titleView.setOnTouchListener((v, event) -> {
                    switch (event.getActionMasked()) {
                        case android.view.MotionEvent.ACTION_DOWN:
                            down[0] = event.getRawX();
                            down[1] = event.getRawY();
                            origin[0] = window.getAttributes().x;
                            origin[1] = window.getAttributes().y;
                            return true;
                        case android.view.MotionEvent.ACTION_MOVE:
                            android.view.WindowManager.LayoutParams p = window.getAttributes();
                            p.x = Math.max(0, Math.min(screenW - panelWidth,
                                    origin[0] + Math.round(event.getRawX() - down[0])));
                            p.y = Math.max(0,
                                    origin[1] + Math.round(event.getRawY() - down[1]));
                            window.setAttributes(p);
                            return true;
                        default:
                            return false;
                    }
                });
            }
        }
        return dialog;
    }

    /** 关闭此前的设置弹窗，让桌面上的真实窗口露出来 */
    private void dismissSettingsDialog() {
        if (getParentFragment() instanceof SettingsDialogFragment) {
            ((SettingsDialogFragment) getParentFragment()).dismissAllowingStateLoss();
        }
    }

    private MainActivity mainActivity() {
        return getActivity() instanceof MainActivity ? (MainActivity) getActivity() : null;
    }

    private static FloatingWindowManager.MapCustomize toCustomize(int[] values) {
        return new FloatingWindowManager.MapCustomize(true,
                values[0], values[1], values[2], values[3], values[4]);
    }

    private static int clamp(int v, int min, int max) {
        if (v < min) return min;
        if (v > max) return max;
        return v;
    }

    /**
     * 绑定一个步进器（layout_map_custom_stepper.xml）。
     * EditText 直接输入和 +/- 按钮双向联动：
     *   - 输入 → 同步到 values[index] + 实时调用 onChanged（刷新预览）
     *   - 按钮 → 修改 values[index] → setText 更新 EditText（内部会忽略我们自己 set 的文字事件）
     *   - 失焦 → clamp 范围
     *
     * @param stepper  inflate 出来的步进器 LinearLayout（含 id=btn_minus/text_value/btn_plus）
     * @param values   外部维护的值数组（会被就地修改）
     * @param index    当前步进器对应的数组下标
     * @param step     +/- 的步长
     * @param min      最小允许值
     * @param max      最大允许值
     * @param onChanged 值变化时的回调（用来刷新预览/底部按钮状态）
     */
    private static void bindStepperEditText(LinearLayout stepper,
                                            final int[] values, final int index,
                                            final int step, final int min, final int max,
                                            final Runnable onChanged) {
        final EditText edit = stepper.findViewById(R.id.text_value);
        ImageView btnMinus = stepper.findViewById(R.id.btn_minus);
        ImageView btnPlus = stepper.findViewById(R.id.btn_plus);

        // 标记：防止我们自己 setText 时触发 TextWatcher
        final boolean[] editingFromCode = new boolean[]{false};

        // 初始显示
        edit.setText(String.valueOf(values[index]));

        btnMinus.setOnClickListener(v -> {
            values[index] = clamp(values[index] - step, min, max);
            editingFromCode[0] = true;
            edit.setText(String.valueOf(values[index]));
            editingFromCode[0] = false;
            edit.setSelection(edit.getText().length());
            onChanged.run();
        });
        btnPlus.setOnClickListener(v -> {
            values[index] = clamp(values[index] + step, min, max);
            editingFromCode[0] = true;
            edit.setText(String.valueOf(values[index]));
            editingFromCode[0] = false;
            edit.setSelection(edit.getText().length());
            onChanged.run();
        });

        edit.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                if (editingFromCode[0]) return;
                if (s.length() == 0) return; // 允许暂时为空，失焦再补
                try {
                    int parsed = Integer.parseInt(s.toString());
                    // 输入过程中不回流改写文本，否则中间值（如 7、71）被 clamp 成最小值后
                    // 会让后续输入继续拼接，永远输不进 200~2000 之间的目标值。
                    values[index] = clamp(parsed, min, max);
                    onChanged.run();
                } catch (NumberFormatException ignored) {
                }
            }
        });

        edit.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                // 失焦时 clamp + 清理空值
                try {
                    int parsed = Integer.parseInt(edit.getText().toString());
                    values[index] = clamp(parsed, min, max);
                } catch (NumberFormatException e) {
                    values[index] = clamp(values[index], min, max);
                }
                editingFromCode[0] = true;
                edit.setText(String.valueOf(values[index]));
                editingFromCode[0] = false;
            }
        });
    }

    /**
     * 重新启动音乐监听
     * ADB 权限授予后调用
     */
    private void restartMusicListening() {
        try {
            android.util.Log.i("SettingsSystemFragment", "═══════════════════════════════════════════════════════════");
            android.util.Log.i("SettingsSystemFragment", "【音乐监听重启】正在重新启动音乐监听...");
            android.util.Log.i("SettingsSystemFragment", "═══════════════════════════════════════════════════════════");
            
            BootReceiver.requestNotificationListenerSetup(requireContext());
            
            android.os.Handler mainHandler = new android.os.Handler(requireContext().getMainLooper());
            mainHandler.postDelayed(() -> {
                try {
                    android.app.Activity activity = requireActivity();
                    if (activity instanceof cn.youth996.ui.core.MainActivity) {
                        cn.youth996.ui.core.MainActivity mainActivity = (cn.youth996.ui.core.MainActivity) activity;
                        mainActivity.restartMusicMonitoring();
                        android.util.Log.i("SettingsSystemFragment", "【音乐监听重启】✓ 音乐监听已重新启动");
                    } else {
                        android.util.Log.w("SettingsSystemFragment", "【音乐监听重启】当前不是 MainActivity，无法重启音乐监听");
                    }
                } catch (Exception e) {
                    android.util.Log.e("SettingsSystemFragment", "【音乐监听重启】重启失败: " + e.getMessage());
                }
            }, 2000);
            
        } catch (Exception e) {
            android.util.Log.e("SettingsSystemFragment", "【音乐监听重启】失败: " + e.getMessage());
        }
    }

    /**
     * 设置默认桌面：优先通过本机 ADB 设置，失败时回退到系统默认应用设置页
     */
    private void setAsHomeLauncher() {
        if (getContext() == null) return;
        // 桌面入口别名默认为 disabled（规避系统安装器对桌面类应用的安装拦截），
        // 设置默认桌面前先确保别名已启用，否则 HOME 角色/组件解析找不到入口。
        cn.youth996.ui.YouthApp.ensureHomeAliasEnabled(requireContext());
        String packageName = requireContext().getPackageName();
        String component = packageName + "/" + cn.youth996.ui.YouthApp.HOME_ALIAS;

        new AdbProtocolClient(requireContext(), "127.0.0.1", 5555)
                .executeShellCommands(new String[]{
                                // Android 10+ 默认桌面由 HOME 角色管理，优先申请角色
                                "cmd role add-role-holder --user 0 android.app.role.HOME " + packageName,
                                // 兼容旧机制：设置默认 HOME Activity
                                "cmd package set-home-activity --user 0 " + component
                        },
                        new AdbProtocolClient.AdbCallback() {
                            @Override
                            public void onConnectionSuccess() {}

                            @Override
                            public void onConnectionFailed(String error) {
                                if (getActivity() == null) return;
                                requireActivity().runOnUiThread(this::stillNotDefaultHome);
                            }

                            @Override
                            public void onCommandExecuted(boolean success, String output) {
                                if (getActivity() == null) return;
                                requireActivity().runOnUiThread(this::stillNotDefaultHome);
                            }

                            private void stillNotDefaultHome() {
                                new android.os.Handler(requireContext().getMainLooper())
                                        .postDelayed(() -> {
                                            boolean ok = isDefaultLauncher();
                                            android.util.Log.i("SettingsSystemFragment",
                                                    "设置默认桌面结果: " + ok);
                                            if (ok) {
                                                refreshPermissionSwitches();
                                            } else {
                                                openHomeSettings();
                                            }
                                        }, 1200);
                            }

                            @Override
                            public void onPermissionGranted() {}
                        });
    }
    
    /**
     * 保存ADB通知监听器授权标记
     * 用于应用重启后恢复通知监听器权限
     */
    private void saveAdbNotificationAuthorized(Context context, boolean authorized) {
        if (context == null) return;
        try {
            SharedPreferences prefs = context.getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE);
            prefs.edit().putBoolean("adb_notification_authorized", authorized).apply();
            android.util.Log.i("SettingsSystemFragment", "已保存ADB授权标记: " + authorized);
        } catch (Exception e) {
            android.util.Log.e("SettingsSystemFragment", "保存ADB授权标记失败: " + e.getMessage());
        }
    }
    
    /**
     * 保存ADB无障碍服务授权标记
     * 用于应用重启后恢复无障碍服务权限
     */
    private void saveAdbAccessibilityAuthorized(Context context, boolean authorized) {
        if (context == null) return;
        try {
            SharedPreferences prefs = context.getSharedPreferences("launcher_prefs", Context.MODE_PRIVATE);
            prefs.edit().putBoolean("adb_accessibility_authorized", authorized).apply();
            android.util.Log.i("SettingsSystemFragment", "已保存无障碍服务ADB授权标记: " + authorized);
        } catch (Exception e) {
            android.util.Log.e("SettingsSystemFragment", "保存无障碍服务授权标记失败: " + e.getMessage());
        }
    }
}
