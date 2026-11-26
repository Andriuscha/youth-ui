package cn.youth996.car;

import android.content.Context;
import android.os.Looper;
import android.util.Log;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.net.ServerSocket;
import java.net.Socket;

/**
 * 空调核心服务（参考千古桌面方案）
 *
 * 由于比亚迪车辆 SDK（android.hardware.bydauto.*）需要系统/特权权限，
 * 普通应用进程无法直接调用。这里通过 app_process 以 shell 身份启动本服务，
 * 在特权进程中反射调用 BYD SDK，再通过本地 Socket 暴露给桌面 UI 使用。
 *
 * 协议（每行一条，端口 18928）：
 *   STATE                  -> STATE power=1 temp=26 wind=3 mode=0 cycle=0 front=0 rear=0
 *   SET power 0|1          -> OK power=1
 *   SET temp 16..30        -> OK temp=24
 *   SET wind 0..7          -> OK wind=2
 *   SET mode 0..7          -> OK mode=1
 *   SET cycle 0|1          -> OK cycle=1
 *   SET frontDefrost 0|1   -> OK frontDefrost=1
 *   SET rearDefrost 0|1    -> OK rearDefrost=1
 *   失败时返回 ERR <原因>
 */
public final class AcCoreServer {

    private static final String TAG = "AcCoreServer";
    private static final int PORT = 18928;

    private static Object acDevice;
    private static Class<?> acClass;
    private static boolean sdkReady;

    public static void main(String[] args) {
        Looper.prepareMainLooper();
        Log.i(TAG, "空调核心服务启动");
        Context context = null;
        try {
            context = systemContext();
        } catch (Throwable e) {
            Log.e(TAG, "获取系统 Context 失败: " + e);
        }
        initDevice(context);
        Thread serverThread = new Thread(new Runnable() {
            @Override
            public void run() {
                serve();
            }
        }, "ac-core-server");
        serverThread.start();
        Looper.loop();
    }

    /**
     * 获取系统 Context（app_process 中通过 ActivityThread 反射获取）
     */
    private static Context systemContext() throws Exception {
        Class<?> activityThread = Class.forName("android.app.ActivityThread");
        Method current = activityThread.getDeclaredMethod("currentActivityThread");
        current.setAccessible(true);
        Object thread = current.invoke(null);
        if (thread == null) {
            Method systemMain = activityThread.getDeclaredMethod("systemMain");
            systemMain.setAccessible(true);
            thread = systemMain.invoke(null);
        }
        Method getSystemContext = activityThread.getDeclaredMethod("getSystemContext");
        getSystemContext.setAccessible(true);
        return (Context) getSystemContext.invoke(thread);
    }

    private static void initDevice(Context context) {
        try {
            acClass = Class.forName("android.hardware.bydauto.ac.BYDAutoAcDevice");
            acDevice = getInstance(acClass, context);
            sdkReady = acDevice != null;
            Log.i(TAG, "BYD 空调设备初始化" + (sdkReady ? "成功" : "失败"));
        } catch (Throwable e) {
            sdkReady = false;
            Log.e(TAG, "BYD 空调 SDK 不可用: " + e);
        }
    }

    private static Object getInstance(Class<?> cls, Context context) {
        try {
            Method method = cls.getMethod("getInstance", Context.class);
            method.setAccessible(true);
            return method.invoke(null, context);
        } catch (Throwable ignored) {
        }
        try {
            Method method = cls.getMethod("getInstance");
            method.setAccessible(true);
            return method.invoke(null);
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static void serve() {
        ServerSocket serverSocket = null;
        try {
            serverSocket = new ServerSocket(PORT);
            Log.i(TAG, "监听 127.0.0.1:" + PORT);
            while (true) {
                final Socket socket = serverSocket.accept();
                Thread worker = new Thread(new Runnable() {
                    @Override
                    public void run() {
                        handleClient(socket);
                    }
                }, "ac-core-client");
                worker.start();
            }
        } catch (Throwable e) {
            Log.e(TAG, "服务异常退出: " + e);
        } finally {
            if (serverSocket != null) {
                try {
                    serverSocket.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static void handleClient(Socket socket) {
        try {
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), "UTF-8"));
            OutputStream out = socket.getOutputStream();
            String line;
            while ((line = reader.readLine()) != null) {
                String response = handleCommand(line.trim());
                out.write((response + "\n").getBytes("UTF-8"));
                out.flush();
            }
        } catch (Throwable e) {
            Log.w(TAG, "客户端连接结束: " + e);
        } finally {
            try {
                socket.close();
            } catch (Exception ignored) {
            }
        }
    }

    private static String handleCommand(String command) {
        if (command.isEmpty()) {
            return "ERR EMPTY";
        }
        Log.i(TAG, "命令: " + command);
        if ("STATE".equalsIgnoreCase(command)) {
            return stateLine();
        }
        if (command.toUpperCase().startsWith("SET ")) {
            String[] parts = command.split("\\s+");
            if (parts.length != 3) {
                return "ERR FORMAT";
            }
            try {
                return setValue(parts[1], Integer.parseInt(parts[2]));
            } catch (NumberFormatException e) {
                return "ERR VALUE";
            }
        }
        return "ERR UNKNOWN_CMD";
    }

    private static String stateLine() {
        if (!sdkReady) {
            return "ERR BYD_SDK_UNAVAILABLE";
        }
        StringBuilder builder = new StringBuilder("STATE");
        builder.append(" power=").append(readInt(new String[]{"getAcPowerState", "getAcPower", "getAcStartState", "getAcState"}));
        builder.append(" temp=").append(readInt(new String[]{"getAcTemperature", "getAcMainTemp", "getAcTemp"}));
        builder.append(" wind=").append(readInt(new String[]{"getAcWindLevel"}));
        builder.append(" mode=").append(readInt(new String[]{"getAcWindMode"}));
        builder.append(" cycle=").append(readInt(new String[]{"getAcCycleMode"}));
        builder.append(" front=").append(readInt(new String[]{"getAcDefrostState", "getAcFrontDefrost"}));
        builder.append(" rear=").append(readInt(new String[]{"getAcRearDefrost", "getAcRearDefrostState"}));
        return builder.toString();
    }

    private static String setValue(String key, int value) {
        if (!sdkReady) {
            return "ERR BYD_SDK_UNAVAILABLE";
        }
        if (!checkRange(key, value)) {
            return "ERR RANGE";
        }
        String[] setters;
        if ("power".equals(key)) {
            setters = new String[]{"setAcPowerState", "setAcPower", "setAcStartState"};
        } else if ("temp".equals(key)) {
            setters = new String[]{"setAcTemperature", "setAcTemp"};
        } else if ("wind".equals(key)) {
            setters = new String[]{"setAcWindLevel"};
        } else if ("mode".equals(key)) {
            setters = new String[]{"setAcWindMode"};
        } else if ("cycle".equals(key)) {
            setters = new String[]{"setAcCycleMode"};
        } else if ("frontDefrost".equals(key)) {
            setters = new String[]{"setAcDefrostState", "setAcFrontDefrost"};
        } else if ("rearDefrost".equals(key)) {
            setters = new String[]{"setAcRearDefrostState", "setAcRearDefrost"};
        } else {
            return "ERR UNKNOWN_KEY";
        }
        Method method = findMethod(acClass, setters, 1);
        if (method == null) {
            return "ERR NO_SETTER_" + key;
        }
        try {
            method.setAccessible(true);
            method.invoke(acDevice, convert(method.getParameterTypes()[0], value));
            Log.i(TAG, "写入成功: " + key + "=" + value);
            return "OK " + key + "=" + value;
        } catch (Throwable e) {
            Log.e(TAG, "写入失败: " + key + "=" + value + ", " + e);
            return "ERR " + e.getClass().getSimpleName();
        }
    }

    private static boolean checkRange(String key, int value) {
        if ("power".equals(key) || "cycle".equals(key)
                || "frontDefrost".equals(key) || "rearDefrost".equals(key)) {
            return value == 0 || value == 1;
        }
        if ("temp".equals(key)) {
            return value >= 16 && value <= 30;
        }
        if ("wind".equals(key)) {
            return value >= 0 && value <= 7;
        }
        if ("mode".equals(key)) {
            return value >= 0 && value <= 7;
        }
        return false;
    }

    private static int readInt(String[] names) {
        Method method = findMethod(acClass, names, 0);
        if (method == null) {
            return -1;
        }
        try {
            method.setAccessible(true);
            Object result = method.invoke(acDevice);
            return result instanceof Number ? ((Number) result).intValue() : -1;
        } catch (Throwable e) {
            Log.w(TAG, "读取失败: " + names[0] + ", " + e);
            return -1;
        }
    }

    private static Method findMethod(Class<?> cls, String[] names, int paramCount) {
        if (cls == null) {
            return null;
        }
        for (String name : names) {
            Method[] methods = cls.getMethods();
            for (Method method : methods) {
                if (method.getName().equals(name)
                        && method.getParameterTypes().length == paramCount) {
                    return method;
                }
            }
        }
        return null;
    }

    private static Object convert(Class<?> type, int value) {
        if (type == int.class || type == Integer.class) {
            return value;
        }
        if (type == boolean.class || type == Boolean.class) {
            return value != 0;
        }
        if (type == byte.class || type == Byte.class) {
            return (byte) value;
        }
        if (type == short.class || type == Short.class) {
            return (short) value;
        }
        if (type == long.class || type == Long.class) {
            return (long) value;
        }
        if (type == float.class || type == Float.class) {
            return (float) value;
        }
        if (type == double.class || type == Double.class) {
            return (double) value;
        }
        return value;
    }
}
