package cn.youth996.castsender;

import android.Manifest;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

/**
 * 投屏发送端（最小验证版）
 *
 * 使用方式：手机与车机连同一热点 -> 输入车机卡片上显示的 IP -> 开始投屏。
 */
public class CastSenderActivity extends Activity {

    private static final int REQUEST_CAPTURE = 1000;
    private static final int REQUEST_NOTIFICATION = 1001;

    private static final String PREFS_NAME = "cast_sender";
    private static final String KEY_LAST_HOST = "last_host";

    private EditText editHost;
    private Button btnStart;
    private Button btnStop;
    private TextView textState;
    private TextView textLocalIp;

    private BroadcastReceiver stateReceiver;
    private boolean casting;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cast_sender);

        editHost = findViewById(R.id.edit_host);
        btnStart = findViewById(R.id.btn_start);
        btnStop = findViewById(R.id.btn_stop);
        textState = findViewById(R.id.text_state);
        textLocalIp = findViewById(R.id.text_local_ip);

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        editHost.setText(prefs.getString(KEY_LAST_HOST, ""));

        btnStart.setOnClickListener(v -> startCast());
        btnStop.setOnClickListener(v -> stopCast());
        updateButtons();
    }

    private void startCast() {
        String host = normalizeHost(editHost.getText().toString());
        if (host.isEmpty()) {
            Toast.makeText(this, "请先输入车机 IP", Toast.LENGTH_SHORT).show();
            return;
        }
        // 用户可能直接粘贴了“IP:9010”，统一回填为纯地址
        editHost.setText(host);
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit().putString(KEY_LAST_HOST, host).apply();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    REQUEST_NOTIFICATION);
        }

        MediaProjectionManager manager =
                (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
        if (manager == null) {
            textState.setText("当前系统不支持屏幕采集");
            return;
        }
        startActivityForResult(manager.createScreenCaptureIntent(), REQUEST_CAPTURE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_CAPTURE) {
            return;
        }
        if (resultCode != RESULT_OK || data == null) {
            textState.setText("已取消屏幕采集授权");
            return;
        }
        String host = normalizeHost(editHost.getText().toString());
        CastService.start(this, resultCode, data, host);
        casting = true;
        updateButtons();
        textState.setText("正在启动投屏…");
    }

    private void stopCast() {
        stopService(new Intent(this, CastService.class));
        casting = false;
        updateButtons();
        textState.setText("已停止");
    }

    private void updateButtons() {
        btnStart.setEnabled(!casting);
        btnStop.setEnabled(casting);
        editHost.setEnabled(!casting);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (textLocalIp != null) {
            textLocalIp.setText("本机 IP：" + getLocalIp() + "（需与车机同一网段）");
        }
    }

    /**
     * 容忍用户粘贴 "192.168.1.2:9010"、"http://192.168.1.2/" 等写法
     */
    private static String normalizeHost(String raw) {
        if (raw == null) {
            return "";
        }
        String s = raw.trim();
        int scheme = s.indexOf("://");
        if (scheme >= 0) {
            s = s.substring(scheme + 3);
        }
        int slash = s.indexOf('/');
        if (slash >= 0) {
            s = s.substring(0, slash);
        }
        if (s.startsWith("[")) {
            int end = s.indexOf(']');
            return end > 0 ? s.substring(1, end) : s;
        }
        int colon = s.indexOf(':');
        if (colon > 0) {
            s = s.substring(0, colon);
        }
        return s.trim();
    }

    /**
     * 优先取 Wi-Fi 网卡的 IPv4 地址，便于和车机地址对比是否同网段
     */
    private static String getLocalIp() {
        try {
            java.util.List<java.net.NetworkInterface> list =
                    java.util.Collections.list(java.net.NetworkInterface.getNetworkInterfaces());
            for (String prefer : new String[]{"wlan", ""}) {
                for (java.net.NetworkInterface nif : list) {
                    if (!nif.isUp() || nif.isLoopback()) {
                        continue;
                    }
                    if (prefer.isEmpty() ? nif.getName().startsWith("wlan") : !nif.getName().startsWith(prefer)) {
                        continue;
                    }
                    for (java.net.InetAddress address
                            : java.util.Collections.list(nif.getInetAddresses())) {
                        if (!address.isLoopbackAddress() && address instanceof java.net.Inet4Address) {
                            String ip = address.getHostAddress();
                            if (ip != null && !ip.startsWith("169.254")) {
                                return ip;
                            }
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return "未知（请确认已连接 Wi-Fi）";
    }

    @Override
    protected void onStart() {
        super.onStart();
        stateReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String state = intent.getStringExtra(CastService.EXTRA_STATE);
                if (state != null) {
                    textState.setText(state);
                }
            }
        };
        IntentFilter filter = new IntentFilter(CastService.ACTION_STATE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(stateReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(stateReceiver, filter);
        }
    }

    @Override
    protected void onStop() {
        if (stateReceiver != null) {
            unregisterReceiver(stateReceiver);
            stateReceiver = null;
        }
        super.onStop();
    }
}
