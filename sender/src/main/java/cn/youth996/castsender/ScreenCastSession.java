package cn.youth996.castsender;

import android.content.res.Resources;
import android.hardware.display.VirtualDisplay;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.projection.MediaProjection;
import android.os.Build;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Surface;

import org.json.JSONObject;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.util.Arrays;

/**
 * 最小验证版投屏会话：屏幕采集 -> H.264 编码 -> TCP 推送到车机
 *
 * 与车机接收端约定：
 *   [4 字节长度 大端][1 字节类型][payload]
 *   type 1 = AnnexB SPS/PPS，type 2 = H.264 帧，type 3 = JSON 控制
 */
public class ScreenCastSession {

    private static final String TAG = "ScreenCastSession";

    public static final int PORT = 9010;

    /** 采集画面长边上限：车机端全屏显示足够清晰，同时控制手机编码压力 */
    private static final int MAX_LONG_SIDE = 1600;
    private static final int DPI = 160;
    /** 基准帧率与码率：用户调整帧率时按比例换算码率 */
    private static final int BASE_FRAME_RATE = 30;
    private static final int BASE_BIT_RATE = 4_000_000;
    private static final int MIN_BIT_RATE = 1_500_000;
    private static final int MAX_BIT_RATE = 8_000_000;
    private static final int I_FRAME_INTERVAL = 2;

    /** 画面填充方式：完整显示 / 铺满裁切 / 拉伸铺满 */
    public static final int FILL_FIT = 0;
    public static final int FILL_CROP = 1;
    public static final int FILL_STRETCH = 2;

    public interface Listener {
        void onState(String text);
    }

    private final MediaProjection projection;
    private final String host;
    private final Listener listener;

    /** 编码帧率，由用户选择 */
    private final int frameRate;
    /** 车机端显示比例（宽/高），0 表示跟随手机原始比例 */
    private volatile float displayAspect;
    /** 车机端填充方式，见 FILL_* 常量 */
    private volatile int fillMode;

    /** 按手机实际屏幕比例采集，车机端才能完整显示整个手机屏幕 */
    private final int captureWidth;
    private final int captureHeight;

    private volatile boolean stopped;

    private Thread worker;
    private Thread controlThread;

    private Socket socket;
    private DataOutputStream out;
    private DataInputStream in;

    private MediaCodec codec;
    private Surface inputSurface;
    private VirtualDisplay virtualDisplay;

    private byte[] codecConfig;

    public ScreenCastSession(MediaProjection projection, String host, int frameRate,
                             float displayAspect, int fillMode, Listener listener) {
        this.projection = projection;
        this.host = host;
        this.frameRate = frameRate > 0 ? frameRate : BASE_FRAME_RATE;
        this.displayAspect = displayAspect;
        this.fillMode = fillMode;
        this.listener = listener;
        DisplayMetrics metrics = Resources.getSystem().getDisplayMetrics();
        int shortSide = Math.min(metrics.widthPixels, metrics.heightPixels);
        int longSide = Math.max(metrics.widthPixels, metrics.heightPixels);
        if (shortSide <= 0 || longSide <= 0) {
            shortSide = 720;
            longSide = 1280;
        }
        float scale = Math.min(1f, MAX_LONG_SIDE / (float) longSide);
        this.captureWidth = toEvenSize(Math.round(shortSide * scale));
        this.captureHeight = toEvenSize(Math.round(longSide * scale));
    }

    /**
     * 投屏过程中实时调整车机端画面比例与填充方式（无需重新建立连接）
     */
    public void updateDisplayConfig(float aspect, int mode) {
        this.displayAspect = aspect;
        this.fillMode = mode;
        try {
            synchronized (this) {
                if (out != null) {
                    sendControl(buildDisplayJson());
                }
            }
        } catch (IOException e) {
            Log.w(TAG, "下发画面配置失败: " + e.getMessage());
        }
    }

    /**
     * H.264 要求宽高为偶数，避免编码器拒绝或裁切
     */
    private static int toEvenSize(int value) {
        int even = value & ~1;
        return Math.max(2, even);
    }

    /**
     * 帧率越高分配越多码率，避免高帧率下画面发糊
     */
    private int computeBitRate() {
        int bitRate = (int) ((long) BASE_BIT_RATE * frameRate / BASE_FRAME_RATE);
        return Math.max(MIN_BIT_RATE, Math.min(MAX_BIT_RATE, bitRate));
    }

    public void start() {
        worker = new Thread(this::run, "cast-sender");
        worker.start();
    }

    public void stop() {
        stopped = true;
        closeSocket();
        Thread t = worker;
        if (t != null) {
            t.interrupt();
        }
    }

    private void run() {
        while (!stopped) {
            try {
                connect();
                notifyState("已连接 " + host + "，开始采集屏幕");
                runEncoder();
            } catch (Exception e) {
                Log.w(TAG, "投屏中断", e);
                if (!stopped) {
                    notifyState(describeError(e));
                }
            } finally {
                releaseEncoder();
                closeSocket();
            }
            if (stopped) {
                break;
            }
            sleepQuietly(2000);
        }
        notifyState("已停止");
    }

    private void connect() throws IOException {
        Socket s = new Socket();
        s.connect(new InetSocketAddress(host, PORT), 4000);
        s.setTcpNoDelay(true);
        socket = s;
        out = new DataOutputStream(s.getOutputStream());
        in = new DataInputStream(s.getInputStream());
        // 告知车机解码分辨率与画面显示配置（纵向画面也原样呈现）
        sendControl(buildDisplayJson());
        startControlReader();
    }

    /**
     * 画面配置随每个连接下发一次，车机据此决定缩放方式
     */
    private String buildDisplayJson() {
        return "{\"width\":" + captureWidth + ",\"height\":" + captureHeight
                + ",\"rotation\":0,\"aspect\":" + displayAspect + ",\"mode\":" + fillMode + "}";
    }

    private void runEncoder() throws IOException {
        MediaCodec encoder = MediaCodec.createEncoderByType("video/avc");
        MediaFormat format = MediaFormat.createVideoFormat("video/avc", captureWidth, captureHeight);
        format.setInteger(MediaFormat.KEY_COLOR_FORMAT,
                MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
        format.setInteger(MediaFormat.KEY_BIT_RATE, computeBitRate());
        format.setInteger(MediaFormat.KEY_FRAME_RATE, frameRate);
        format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, I_FRAME_INTERVAL);
        // Android 10 起支持让 Surface 输入的编码器按上限丢帧，帧率设置才能真正生效
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            format.setInteger(MediaFormat.KEY_MAX_FPS_TO_ENCODER, frameRate);
        }
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
        Surface surface = encoder.createInputSurface();
        encoder.start();

        synchronized (this) {
            codec = encoder;
            inputSurface = surface;
        }

        virtualDisplay = projection.createVirtualDisplay("youthcast", captureWidth, captureHeight, DPI,
                android.hardware.display.DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                surface, null, null);

        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        while (!stopped) {
            int index = encoder.dequeueOutputBuffer(info, 5000);
            if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                captureCodecConfig(encoder.getOutputFormat());
                continue;
            }
            if (index < 0) {
                continue;
            }
            if (info.size > 0) {
                ByteBuffer buffer = encoder.getOutputBuffer(index);
                if (buffer != null) {
                    buffer.position(info.offset);
                    buffer.limit(info.offset + info.size);
                    byte[] data = new byte[info.size];
                    buffer.get(data);
                    sendVideo(data);
                    buffer.clear();
                }
            }
            encoder.releaseOutputBuffer(index, false);
        }
    }

    private void captureCodecConfig(MediaFormat format) {
        ByteBuffer csd0 = format.getByteBuffer("csd-0");
        ByteBuffer csd1 = format.getByteBuffer("csd-1");
        byte[] first = toBytes(csd0);
        byte[] second = toBytes(csd1);
        if (first == null && second == null) {
            return;
        }
        byte[] merged = first == null ? second
                : (second == null ? first : concat(first, second));
        codecConfig = merged;
        Log.i(TAG, "编码参数已获取，长度 " + merged.length);
    }

    private void sendVideo(byte[] data) throws IOException {
        if (codecConfig != null) {
            sendPacket(1, codecConfig);
            codecConfig = null;
        }
        sendPacket(2, data);
    }

    private void sendControl(String json) throws IOException {
        byte[] payload = json.getBytes("UTF-8");
        sendPacket(3, payload);
    }

    private void sendPacket(int type, byte[] payload) throws IOException {
        DataOutputStream stream = out;
        Socket current = socket;
        if (stream == null || current == null || current.isClosed()) {
            throw new IOException("连接已断开");
        }
        synchronized (this) {
            stream.writeInt(payload.length);
            stream.writeByte(type);
            stream.write(payload);
            stream.flush();
        }
    }

    /**
     * 车机在解码器就绪后会下发 {"cmd":"keyframe"}，这里请求编码器立刻输出关键帧
     */
    private void startControlReader() {
        controlThread = new Thread(() -> {
            try {
                while (!stopped) {
                    int length = in.readInt();
                    int type = in.readUnsignedByte();
                    if (length <= 0 || length > 64 * 1024) {
                        break;
                    }
                    byte[] payload = new byte[length];
                    in.readFully(payload);
                    if (type != 3) {
                        continue;
                    }
                    JSONObject json = new JSONObject(new String(payload, "UTF-8"));
                    if ("keyframe".equals(json.optString("cmd"))) {
                        requestSyncFrame();
                    }
                }
            } catch (Exception e) {
                Log.d(TAG, "控制通道结束: " + e.getMessage());
            }
        }, "cast-control");
        controlThread.start();
    }

    private void requestSyncFrame() {
        MediaCodec encoder;
        synchronized (this) {
            encoder = codec;
        }
        if (encoder == null) {
            return;
        }
        try {
            Bundle params = new Bundle();
            params.putInt(MediaCodec.PARAMETER_KEY_REQUEST_SYNC_FRAME, 0);
            encoder.setParameters(params);
            Log.i(TAG, "已请求关键帧");
        } catch (Exception e) {
            Log.w(TAG, "请求关键帧失败: " + e.getMessage());
        }
    }

    private void releaseEncoder() {
        MediaCodec encoder;
        Surface surface;
        VirtualDisplay display;
        synchronized (this) {
            encoder = codec;
            surface = inputSurface;
            display = virtualDisplay;
            codec = null;
            inputSurface = null;
            virtualDisplay = null;
        }
        if (display != null) {
            try {
                display.release();
            } catch (Exception ignored) {
            }
        }
        if (surface != null) {
            try {
                surface.release();
            } catch (Exception ignored) {
            }
        }
        if (encoder != null) {
            try {
                encoder.stop();
            } catch (Exception ignored) {
            }
            try {
                encoder.release();
            } catch (Exception ignored) {
            }
        }
    }

    private void closeSocket() {
        Socket current;
        synchronized (this) {
            current = socket;
            socket = null;
            out = null;
            in = null;
        }
        if (current != null) {
            try {
                current.close();
            } catch (IOException ignored) {
            }
        }
    }

    private void notifyState(String text) {
        if (listener != null) {
            listener.onState(text);
        }
    }

    /**
     * 把网络异常转换成用户能看懂的提示
     */
    private String describeError(Exception e) {
        if (e instanceof java.net.SocketTimeoutException) {
            return "连接超时：手机与车机可能不在同一 WiFi（" + host + ":" + PORT + "）";
        }
        if (e instanceof java.net.ConnectException) {
            return "无法连接 " + host + ":" + PORT + "：车机不可达或地址有误";
        }
        if (e instanceof java.net.UnknownHostException) {
            return "地址无效：" + host;
        }
        return "投屏失败：" + e.getClass().getSimpleName()
                + (e.getMessage() == null ? "" : "（" + e.getMessage() + "）");
    }

    private static byte[] toBytes(ByteBuffer buffer) {
        if (buffer == null) {
            return null;
        }
        ByteBuffer copy = buffer.duplicate();
        copy.rewind();
        byte[] data = new byte[copy.remaining()];
        copy.get(data);
        return data;
    }

    private static byte[] concat(byte[] a, byte[] b) {
        byte[] merged = Arrays.copyOf(a, a.length + b.length);
        System.arraycopy(b, 0, merged, a.length, b.length);
        return merged;
    }

    private static void sleepQuietly(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {
        }
    }
}
