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
import cn.youth996.ui.receiver.BootReceiver;

public class SettingsSystemFragment extends Fragment {

    private static final String PREFS_NAME = "system_settings";
    private static final String KEY_SHOW_STATUSBAR = "show_statusbar";
    private static final String KEY_SHOW_NAVBAR = "show_navbar";
    private static final String KEY_KEEP_SCREEN_ON = "keep_screen_on";
    private static final String KEY_WIFI = "wifi";
    private static final String KEY_BLUETOOTH = "bluetooth";
    private static final String KEY_MOBILE_DATA = "mobile_data";
    private static final String KEY_TOUCH_SOUND = "touch_sound";
    private static final String KEY_VIBRATION = "vibration";

    private Switch switchShowStatusbar;
    private Switch switchShowNavbar;
    private Switch switchKeepScreenOn;
    private Switch switchWifi;
    private Switch switchBluetooth;
    private Switch switchMobileData;
    private Switch switchTouchSound;
    private Switch switchVibration;
    private Switch switchAdbAuthorized;
    private TextView textAdbStatus;
    private Switch switchDefaultLauncher;
    private TextView textHomeStatus;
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
        switchWifi = view.findViewById(R.id.switch_wifi);
        switchBluetooth = view.findViewById(R.id.switch_bluetooth);
        switchMobileData = view.findViewById(R.id.switch_mobile_data);
        switchTouchSound = view.findViewById(R.id.switch_touch_sound);
        switchVibration = view.findViewById(R.id.switch_vibration);
        switchAdbAuthorized = view.findViewById(R.id.switch_adb_authorized);
        textAdbStatus = view.findViewById(R.id.text_adb_status);
        switchDefaultLauncher = view.findViewById(R.id.switch_default_launcher);
        textHomeStatus = view.findViewById(R.id.text_home_status);
        layoutFloatMapApp = view.findViewById(R.id.layout_float_map_app);
        imgFloatMapIcon = view.findViewById(R.id.img_float_map_icon);
        textFloatMapPackage = view.findViewById(R.id.text_float_map_package);
        switchMapPipMode = view.findViewById(R.id.switch_map_pip_mode);
        layoutMusicApp = view.findViewById(R.id.layout_music_app);
        imgMusicIcon = view.findViewById(R.id.img_music_icon);
        textMusicPackage = view.findViewById(R.id.text_music_package);
        switchMusicPipMode = view.findViewById(R.id.switch_music_pip_mode);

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
        boolean wifi = prefs.getBoolean(KEY_WIFI, true);
        boolean bluetooth = prefs.getBoolean(KEY_BLUETOOTH, true);
        boolean mobileData = prefs.getBoolean(KEY_MOBILE_DATA, true);
        boolean touchSound = prefs.getBoolean(KEY_TOUCH_SOUND, true);
        boolean vibration = prefs.getBoolean(KEY_VIBRATION, true);

        if (switchShowStatusbar != null) switchShowStatusbar.setChecked(showStatusbar);
        if (switchShowNavbar != null) switchShowNavbar.setChecked(showNavbar);
        if (switchKeepScreenOn != null) switchKeepScreenOn.setChecked(keepScreenOn);
        if (switchWifi != null) switchWifi.setChecked(wifi);
        if (switchBluetooth != null) switchBluetooth.setChecked(bluetooth);
        if (switchMobileData != null) switchMobileData.setChecked(mobileData);
        if (switchTouchSound != null) switchTouchSound.setChecked(touchSound);
        if (switchVibration != null) switchVibration.setChecked(vibration);
        if (switchMapPipMode != null && getContext() != null) {
            switchMapPipMode.setChecked(FloatingWindowManager.isMapPipMode(requireContext()));
        }
        if (switchMusicPipMode != null && getContext() != null) {
            switchMusicPipMode.setChecked(DesktopCardSettings.isMusicPipMode(requireContext()));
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
        bindingPermissionSwitches = false;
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
     * 当前是否为默认桌面（HOME）
     */
    private boolean isDefaultLauncher() {
        if (getContext() == null) return false;
        try {
            Intent homeIntent = new Intent(Intent.ACTION_MAIN);
            homeIntent.addCategory(Intent.CATEGORY_HOME);
            ResolveInfo resolveInfo = requireContext().getPackageManager()
                    .resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY);
            return resolveInfo != null
                    && resolveInfo.activityInfo != null
                    && requireContext().getPackageName().equals(resolveInfo.activityInfo.packageName);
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

    private void setupListeners() {
        if (switchShowStatusbar != null) {
            switchShowStatusbar.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (prefs != null) {
                    prefs.edit().putBoolean(KEY_SHOW_STATUSBAR, isChecked).apply();
                }
            });
        }

        if (switchShowNavbar != null) {
            switchShowNavbar.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (prefs != null) {
                    prefs.edit().putBoolean(KEY_SHOW_NAVBAR, isChecked).apply();
                }
            });
        }

        if (switchKeepScreenOn != null) {
            switchKeepScreenOn.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (prefs != null) {
                    prefs.edit().putBoolean(KEY_KEEP_SCREEN_ON, isChecked).apply();
                }
            });
        }

        if (switchWifi != null) {
            switchWifi.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (prefs != null) {
                    prefs.edit().putBoolean(KEY_WIFI, isChecked).apply();
                }
            });
        }

        if (switchBluetooth != null) {
            switchBluetooth.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (prefs != null) {
                    prefs.edit().putBoolean(KEY_BLUETOOTH, isChecked).apply();
                }
            });
        }

        if (switchMobileData != null) {
            switchMobileData.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (prefs != null) {
                    prefs.edit().putBoolean(KEY_MOBILE_DATA, isChecked).apply();
                }
            });
        }

        if (switchTouchSound != null) {
            switchTouchSound.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (prefs != null) {
                    prefs.edit().putBoolean(KEY_TOUCH_SOUND, isChecked).apply();
                }
            });
        }

        if (switchVibration != null) {
            switchVibration.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (prefs != null) {
                    prefs.edit().putBoolean(KEY_VIBRATION, isChecked).apply();
                }
            });
        }

        if (switchAdbAuthorized != null) {
            switchAdbAuthorized.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (bindingPermissionSwitches || getContext() == null) return;
                if (isChecked) {
                    if (isAdbAuthorized()) return;
                    showAdbPermissionDialog();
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

    private void showAdbPermissionDialog() {
        if (getContext() == null) return;

        String packageName = requireContext().getPackageName();
        String localIp = getLocalIpAddress();
        
        new android.app.AlertDialog.Builder(requireContext())
            .setTitle("ADB授权")
            .setMessage("选择授权方式：")
            .setPositiveButton("自动执行授权", (dialog, which) -> executeAdbGrant())
            .setNeutralButton("查看连接命令", (dialog, which) -> showAdbCommands(localIp, packageName))
            .setNegativeButton("取消", (dialog, which) -> refreshPermissionSwitches())
            .setOnCancelListener(dialog -> refreshPermissionSwitches())
            .show();
    }

    private void showAdbCommands(String localIp, String packageName) {
        String adbCommands = "【1. 设备连接】\n" +
            "adb connect " + localIp + ":5555\n\n" +
            "【2. 授予权限】\n" +
            "adb shell appops set " + packageName + " WRITE_SETTINGS allow\n\n" +
            "adb shell appops set " + packageName + " SYSTEM_ALERT_WINDOW allow\n\n" +
            "adb shell appops set " + packageName + " GET_USAGE_STATS allow";

        new android.app.AlertDialog.Builder(requireContext())
            .setTitle("ADB命令")
            .setMessage(adbCommands)
            .setPositiveButton("复制连接命令", (dialog, which) -> {
                copyToClipboard("adb connect " + localIp + ":5555");
                Toast.makeText(requireContext(), "已复制", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("关闭", null)
            .show();
    }

    private void executeAdbGrant() {
        if (getContext() == null) return;
        
        String packageName = requireContext().getPackageName();
        // 本机 ADB 环回端口，比局域网 IP 更可靠
        String deviceIp = "127.0.0.1";
        
        new android.app.AlertDialog.Builder(requireContext())
            .setTitle("ADB协议授权")
            .setMessage("将通过本机ADB端口直接授权：\n\n" +
                       "车机地址: " + deviceIp + ":5555\n\n" +
                       "请确保：\n" +
                       "✓ 车机已开启ADB调试（5555端口）")
            .setPositiveButton("开始连接", (dialog, which) -> {
                Toast.makeText(requireContext(), "正在连接ADB服务...", Toast.LENGTH_SHORT).show();
                
                AdbProtocolClient adbClient = new AdbProtocolClient(requireContext(), deviceIp, 5555);
                adbClient.connectAndGrantPermission(packageName, new AdbProtocolClient.AdbCallback() {
                    @Override
                    public void onConnectionSuccess() {
                        requireActivity().runOnUiThread(() -> {
                            Toast.makeText(requireContext(), "连接成功，正在授权...", Toast.LENGTH_SHORT).show();
                        });
                    }
                    
                    @Override
                    public void onConnectionFailed(String error) {
                        if (getActivity() == null) return;
                        requireActivity().runOnUiThread(() -> {
                            showResultDialog("连接失败", error
                                    + "\n\n请确认车机已开启ADB调试（127.0.0.1:5555）。");
                        });
                    }
                    
                    @Override
                    public void onCommandExecuted(boolean success, String output) {
                        if (getActivity() == null) return;
                        requireActivity().runOnUiThread(() ->
                                showResultDialog(success ? "授权完成" : "授权结果", output));
                    }
                    
                    @Override
                    public void onPermissionGranted() {
                        if (getActivity() == null) return;
                        requireActivity().runOnUiThread(() -> {
                            // 保存ADB授权标记，用于应用重启后恢复通知监听器与无障碍服务
                            saveAdbNotificationAuthorized(requireContext(), true);
                            saveAdbAccessibilityAuthorized(requireContext(), true);

                            refreshPermissionSwitches();

                            android.os.Handler mainHandler = new android.os.Handler(requireContext().getMainLooper());
                            mainHandler.postDelayed(() -> {
                                restartMusicListening();
                            }, 2000);
                        });
                    }
                });
            })
            .setNegativeButton("取消", (dialog, which) -> refreshPermissionSwitches())
            .setOnCancelListener(dialog -> refreshPermissionSwitches())
            .show();
    }

    private void copyToClipboard(String text) {
        android.content.ClipboardManager clipboard = (android.content.ClipboardManager)
            requireContext().getSystemService(android.content.Context.CLIPBOARD_SERVICE);
        android.content.ClipData clip = android.content.ClipData.newPlainText("ADB", text);
        if (clipboard != null) {
            clipboard.setPrimaryClip(clip);
        }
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
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        View dialogView = inflater.inflate(R.layout.dialog_map_pip_customize, null);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("音乐卡片窗口自定义")
                .setView(dialogView)
                .create();

        dialog.setCancelable(true);
        dialog.show();

        FrameLayout framePreview = dialogView.findViewById(R.id.frame_pip_preview);

        cn.youth996.ui.core.FloatingWindowManager.MapCustomize current;
        if (cn.youth996.ui.core.FloatingWindowManager.isMusicCustomizeEnabled(requireContext())) {
            current = cn.youth996.ui.core.FloatingWindowManager.getMusicCustomize(requireContext());
        } else {
            current = cn.youth996.ui.core.FloatingWindowManager.getDefaultMusicCustomize(requireContext());
        }

        float density = requireContext().getResources().getDisplayMetrics().density;
        int screenW = requireContext().getResources().getDisplayMetrics().widthPixels;
        int screenH = requireContext().getResources().getDisplayMetrics().heightPixels;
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

        int previewContainerW = (int) (360 * density);
        int previewContainerH = (int) (200 * density);

        int[] step = new int[] { 2, 2, 2, 2, 2 };
        int[] min = new int[] { 0, 8, 150, 80, 0 };
        int[] max = new int[] { maxTopForMusic, maxLeftForMusic, 2000, 2000, 60 };
        int[] ids = new int[] {
                R.id.stepper_top, R.id.stepper_left, R.id.stepper_width,
                R.id.stepper_height, R.id.stepper_corner
        };

        Runnable refreshPreview = () -> applyPreview(framePreview, values[0], values[1],
                values[2], values[3], values[4], previewContainerW, previewContainerH, density);

        for (int i = 0; i < ids.length; i++) {
            LinearLayout stepper = dialogView.findViewById(ids[i]);
            bindStepperEditText(stepper, values, i, step[i], min[i], max[i], refreshPreview);
        }
        refreshPreview.run();

        dialogView.findViewById(R.id.btn_reset).setOnClickListener(v -> {
            cn.youth996.ui.core.FloatingWindowManager.MapCustomize def =
                    cn.youth996.ui.core.FloatingWindowManager.getDefaultMusicCustomize(requireContext());
            values[0] = clamp(def.topDp, 0, maxTopForMusic);
            values[1] = clamp(def.leftDp, 8, maxLeftForMusic);
            values[2] = clamp(def.widthDp, 150, 2000);
            values[3] = clamp(def.heightDp, 80, 2000);
            values[4] = clamp(def.cornerDp, 0, 60);
            // 同步所有步进器的 EditText 显示（setText 会触发 bindStepperEditText 里的 TextWatcher，幂等安全）
            for (int i = 0; i < ids.length; i++) {
                LinearLayout stepper = dialogView.findViewById(ids[i]);
                EditText edit = stepper.findViewById(R.id.text_value);
                edit.setText(String.valueOf(values[i]));
            }
            refreshPreview.run();
        });

        dialogView.findViewById(R.id.btn_ok).setOnClickListener(v -> {
            cn.youth996.ui.core.FloatingWindowManager.MapCustomize newValue =
                    new cn.youth996.ui.core.FloatingWindowManager.MapCustomize(
                            true, values[0], values[1], values[2], values[3], values[4]);
            cn.youth996.ui.core.FloatingWindowManager.setMusicCustomize(requireContext(), newValue);
            refreshMusicCardCustomizeStatus();
            // 通知 MainActivity 立即重新应用（如果音乐卡当前 VISIBLE）
            if (getActivity() instanceof cn.youth996.ui.core.MainActivity) {
                ((cn.youth996.ui.core.MainActivity) getActivity()).applyMusicCardCustomize();
            }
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
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        View dialogView = inflater.inflate(R.layout.dialog_map_pip_customize, null);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle(map ? "地图画中画窗口自定义" : "音乐画中画窗口自定义")
                .setView(dialogView)
                .create();
        dialog.setCancelable(true);
        dialog.show();

        View cornerRow = dialogView.findViewById(R.id.row_corner);
        if (cornerRow != null) {
            cornerRow.setVisibility(View.GONE);
        }

        FrameLayout framePreview = dialogView.findViewById(R.id.frame_pip_preview);

        boolean enabled = map
                ? cn.youth996.ui.core.FloatingWindowManager.isMapPipCustomizeEnabled(requireContext())
                : cn.youth996.ui.core.FloatingWindowManager.isMusicPipCustomizeEnabled(requireContext());
        cn.youth996.ui.core.FloatingWindowManager.MapCustomize current;
        if (enabled) {
            current = map
                    ? cn.youth996.ui.core.FloatingWindowManager.getMapPipCustomize(requireContext())
                    : cn.youth996.ui.core.FloatingWindowManager.getMusicPipCustomize(requireContext());
        } else {
            current = map
                    ? cn.youth996.ui.core.FloatingWindowManager.getDefaultMapPipCustomize(requireContext())
                    : cn.youth996.ui.core.FloatingWindowManager.getDefaultMusicPipCustomize(requireContext());
        }

        float density = requireContext().getResources().getDisplayMetrics().density;
        int screenWDp = Math.round(
                requireContext().getResources().getDisplayMetrics().widthPixels / density);
        int screenHDp = Math.round(
                requireContext().getResources().getDisplayMetrics().heightPixels / density);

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

        int previewContainerW = (int) (360 * density);
        int previewContainerH = (int) (200 * density);

        int[] step = new int[] { 2, 2, 2, 2 };
        int[] min = new int[] { 0, 0, minWidth, minHeight };
        int[] max = new int[] { maxTop, maxLeft, 2000, 2000 };
        int[] ids = new int[] {
                R.id.stepper_top, R.id.stepper_left, R.id.stepper_width, R.id.stepper_height
        };

        Runnable refreshPreview = () -> applyPreview(framePreview, values[0], values[1],
                values[2], values[3], values[4], previewContainerW, previewContainerH, density);

        for (int i = 0; i < ids.length; i++) {
            LinearLayout stepper = dialogView.findViewById(ids[i]);
            bindStepperEditText(stepper, values, i, step[i], min[i], max[i], refreshPreview);
        }
        refreshPreview.run();

        dialogView.findViewById(R.id.btn_reset).setOnClickListener(v -> {
            cn.youth996.ui.core.FloatingWindowManager.MapCustomize def = map
                    ? cn.youth996.ui.core.FloatingWindowManager.getDefaultMapPipCustomize(requireContext())
                    : cn.youth996.ui.core.FloatingWindowManager.getDefaultMusicPipCustomize(requireContext());
            values[0] = clamp(def.topDp, 0, maxTop);
            values[1] = clamp(def.leftDp, 0, maxLeft);
            values[2] = clamp(def.widthDp, minWidth, 2000);
            values[3] = clamp(def.heightDp, minHeight, 2000);
            for (int i = 0; i < ids.length; i++) {
                LinearLayout stepper = dialogView.findViewById(ids[i]);
                EditText edit = stepper.findViewById(R.id.text_value);
                edit.setText(String.valueOf(values[i]));
            }
            refreshPreview.run();
        });

        dialogView.findViewById(R.id.btn_ok).setOnClickListener(v -> {
            cn.youth996.ui.core.FloatingWindowManager.MapCustomize newValue =
                    new cn.youth996.ui.core.FloatingWindowManager.MapCustomize(
                            true, values[0], values[1], values[2], values[3], values[4]);
            if (map) {
                cn.youth996.ui.core.FloatingWindowManager.setMapPipCustomize(requireContext(), newValue);
                refreshMapPipCustomizeStatus();
            } else {
                cn.youth996.ui.core.FloatingWindowManager.setMusicPipCustomize(requireContext(), newValue);
                refreshMusicPipCustomizeStatus();
            }
            // 画中画正在显示时立即按新位置/尺寸重新应用
            applyCardPipSettings();
            dialog.dismiss();
        });
    }

    /**
     * 弹出"悬浮地图窗口自定义"对话框（参考叁迪UI 设置页的悬浮地图窗口自定义面板）。
     * 实时预览：拖动步进器时预览区域同步更新模拟悬浮窗的位置/尺寸/圆角。
     */
    private void showMapFloatCustomizeDialog() {
        if (getContext() == null) return;
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        View dialogView = inflater.inflate(R.layout.dialog_map_pip_customize, null);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("悬浮地图窗口自定义")
                .setView(dialogView)
                .setNegativeButton(null, null)   // 不用 AlertDialog 默认按钮，我们用自定义布局里的
                .setPositiveButton(null, null)
                .create();

        // 先 inflate 后才能 setTitle（setTitle 要 dialog 已 create）
        dialog.setCancelable(true);
        dialog.show();

        FrameLayout framePreview = dialogView.findViewById(R.id.frame_pip_preview);

        // --- 当前编辑的值（dp） ---
        cn.youth996.ui.core.FloatingWindowManager.MapCustomize current =
                cn.youth996.ui.core.FloatingWindowManager.getMapCustomize(requireContext());
        if (!cn.youth996.ui.core.FloatingWindowManager.isMapCustomizeEnabled(requireContext())) {
            current = cn.youth996.ui.core.FloatingWindowManager.getDefaultCustomize(requireContext());
        }

        // left/top 上限按设备屏宽动态计算（悬浮地图大面板最小宽 200dp，最小高 150dp）
        int screenWMap = requireContext().getResources().getDisplayMetrics().widthPixels;
        int screenHMap = requireContext().getResources().getDisplayMetrics().heightPixels;
        int densityMap = (int) requireContext().getResources().getDisplayMetrics().density;
        int maxLeftForMap = Math.max(200, Math.round(screenWMap / (float) densityMap) - 200 - 8);
        int maxTopForMap = Math.max(200, Math.round(screenHMap / (float) densityMap) - 150 - 8);

        final int[] values = new int[] {
                clamp(current.topDp, 8, maxTopForMap),
                clamp(current.leftDp, 8, maxLeftForMap),
                clamp(current.widthDp, 200, 2000),
                clamp(current.heightDp, 150, 1200),
                clamp(current.cornerDp, 0, 60)
        };

        // 预览区：屏幕宽/高用 200dp/360dp（dialog 的预览容器），scale 后显示模拟窗口
        float density = requireContext().getResources().getDisplayMetrics().density;
        int previewContainerW = (int) (360 * density); // 估 dialog 的 content 宽
        int previewContainerH = (int) (200 * density);

        // --- 绑定 5 个步进器（支持 +/- 和直接输入数字） ---
        int[] step = new int[] { 2, 2, 2, 2, 2 };
        int[] min = new int[] { 8, 8, 200, 150, 0 };
        int[] max = new int[] { maxTopForMap, maxLeftForMap, 2000, 1200, 60 };
        int[] ids = new int[] {
                R.id.stepper_top, R.id.stepper_left, R.id.stepper_width,
                R.id.stepper_height, R.id.stepper_corner
        };

        Runnable refreshPreview = () -> applyPreview(framePreview, values[0], values[1],
                values[2], values[3], values[4], previewContainerW, previewContainerH, density);

        for (int i = 0; i < ids.length; i++) {
            LinearLayout stepper = dialogView.findViewById(ids[i]);
            bindStepperEditText(stepper, values, i, step[i], min[i], max[i], refreshPreview);
        }
        refreshPreview.run();

        // --- 底部按钮 ---
        dialogView.findViewById(R.id.btn_reset).setOnClickListener(v -> {
            cn.youth996.ui.core.FloatingWindowManager.MapCustomize def =
                    cn.youth996.ui.core.FloatingWindowManager.getDefaultCustomize(requireContext());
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
            refreshPreview.run();
        });

        dialogView.findViewById(R.id.btn_ok).setOnClickListener(v -> {
            cn.youth996.ui.core.FloatingWindowManager.MapCustomize newValue =
                    new cn.youth996.ui.core.FloatingWindowManager.MapCustomize(
                            true, values[0], values[1], values[2], values[3], values[4]);
            cn.youth996.ui.core.FloatingWindowManager.setMapCustomize(requireContext(), newValue);
            refreshMapFloatCustomizeStatus();
            // 如果悬浮地图正在显示，立即用新参数重建
            if (cn.youth996.ui.core.FloatingWindowManager.isAmapFloatShowing()) {
                cn.youth996.ui.core.FloatingWindowManager.hideAmapFloatMap(requireContext());
                cn.youth996.ui.core.FloatingWindowManager.showAmapFloatMap(requireContext());
            }
            dialog.dismiss();
        });
    }

    /**
     * 在预览 FrameLayout 里，根据 dp 值和预览容器尺寸，动态设置模拟悬浮窗的位置/大小/圆角。
     * 缩放：模拟窗的 dp 值 → 映射到预览容器（取屏宽/预览容器宽度比作为 scale）。
     */
    private static void applyPreview(View previewFrame,
                                     int topDp, int leftDp, int widthDp, int heightDp, int cornerDp,
                                     int containerW, int containerH, float density) {
        // 参考屏幕宽（以设备实际宽度为准），这样 topDp/leftDp/widthDp 是真实设备上的 dp
        int realScreenW = previewFrame.getResources().getDisplayMetrics().widthPixels;
        int realScreenH = previewFrame.getResources().getDisplayMetrics().heightPixels;

        float scaleX = (float) containerW / realScreenW;
        float scaleY = (float) containerH / realScreenH;
        float scale = Math.min(scaleX, scaleY);

        int topPx = Math.round(topDp * density * scale);
        int leftPx = Math.round(leftDp * density * scale);
        int widthPx = Math.round(widthDp * density * scale);
        int heightPx = Math.round(heightDp * density * scale);

        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) previewFrame.getLayoutParams();
        // FrameLayout.LayoutParams 的 x/y 只在 API 19+ 生效，用 marginStart + marginTop 模拟
        lp.width = widthPx;
        lp.height = heightPx;
        lp.setMargins(leftPx, topPx, 0, 0);
        previewFrame.setLayoutParams(lp);

        // 圆角（drawable 目前是 card_background_rounded.xml，圆角固定 16dp；
        // 直接给 FrameLayout 设置 GradientDrawable 覆盖背景）
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE);
        gd.setCornerRadius(Math.max(0, cornerDp) * density);
        gd.setStroke((int) (1 * density), 0x26000000);
        gd.setColor(0x331A1A2E);
        previewFrame.setBackground(gd);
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

    private String getLocalIpAddress() {
        try {
            java.net.NetworkInterface networkInterface = null;
            java.util.Enumeration<java.net.NetworkInterface> interfaces = java.net.NetworkInterface.getNetworkInterfaces();
            
            while (interfaces.hasMoreElements()) {
                networkInterface = interfaces.nextElement();
                java.util.Enumeration<java.net.InetAddress> addresses = networkInterface.getInetAddresses();
                
                while (addresses.hasMoreElements()) {
                    java.net.InetAddress inetAddress = addresses.nextElement();
                    if (!inetAddress.isLoopbackAddress()) {
                        String ip = inetAddress.getHostAddress();
                        if (ip != null && ip.length() > 0 && !ip.contains(":")) {
                            if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) {
                                return ip;
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return "192.168.1.100";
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
        String component = requireContext().getPackageName() + "/" + MainActivity.class.getName();

        new AdbProtocolClient(requireContext(), "127.0.0.1", 5555)
                .executeShellCommands(new String[]{"cmd package set-home-activity " + component},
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
                                            if (isDefaultLauncher()) {
                                                refreshPermissionSwitches();
                                            } else {
                                                openHomeSettings();
                                            }
                                        }, 600);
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
