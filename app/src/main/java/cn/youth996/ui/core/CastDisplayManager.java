package cn.youth996.ui.core;

import android.app.Activity;
import android.content.Context;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import cn.youth996.ui.R;
import cn.youth996.ui.service.CastReceiverService;

/**
 * 手机投屏卡片管理器
 *
 * 在三栏布局的中间栏位置显示一张投屏卡片：标题栏展示连接状态，
 * 正文用 TextureView 承载手机镜像画面（由 {@link CastReceiverManager} 的 MediaCodec 输出）。
 */
public final class CastDisplayManager {

    private static final String TAG = "CastDisplayManager";

    /** 卡片关闭回调（用户在卡片上点 ✕） */
    public interface OnCloseListener {
        void onClose();
    }

    private static CastDisplayManager sInstance;

    public static synchronized CastDisplayManager get() {
        if (sInstance == null) {
            sInstance = new CastDisplayManager();
        }
        return sInstance;
    }

    private Activity host;
    private FrameLayout layer;
    private Context appContext;
    private OnCloseListener closeListener;

    private View card;
    private TextureView textureView;
    private TextView statusText;
    private TextView hintTitle;
    private TextView hintDesc;
    private Surface surface;
    private int width;
    private int height;
    private int videoWidth = 1280;
    private int videoHeight = 720;

    private final CastReceiverManager.Listener stateListener = (state, info) -> {
        if (card == null) {
            return;
        }
        switch (state) {
            case CastReceiverManager.STATE_LISTENING:
                setStatus("等待连接");
                showHint("等待手机投屏", "车机地址 " + info);
                break;
            case CastReceiverManager.STATE_CONNECTED:
                setStatus("已连接");
                showHint("已连接手机", "正在协商画面…");
                break;
            case CastReceiverManager.STATE_STREAMING:
                setStatus("投屏中");
                showHint(null, null);
                updateVideoSize(info);
                break;
            case CastReceiverManager.STATE_ERROR:
                setStatus("连接失败");
                showHint("投屏不可用", info);
                break;
            default:
                setStatus("未启动");
                showHint("等待手机投屏", "请在手机端连接车机热点后发起投屏");
                break;
        }
    };

    private CastDisplayManager() {
    }

    /**
     * 绑定宿主桌面与卡片容器
     */
    public void attach(Activity activity, FrameLayout overlay, OnCloseListener listener) {
        if (activity == null) {
            return;
        }
        host = activity;
        layer = overlay;
        appContext = activity.getApplicationContext();
        closeListener = listener;
    }

    public boolean isShowing() {
        return card != null;
    }

    /**
     * 在指定矩形显示投屏卡片，并启动接收服务
     */
    public void show(int x, int y, int w, int h) {
        if (host == null || layer == null) {
            Log.w(TAG, "投屏卡片容器未绑定");
            return;
        }
        width = w;
        height = h;
        if (card == null) {
            card = LayoutInflater.from(host).inflate(R.layout.layout_cast_card, layer, false);
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(w, h);
            params.leftMargin = x;
            params.topMargin = y;
            layer.addView(card, params);
            layer.bringChildToFront(card);
            // 消费卡片区域的触摸，避免点击穿透到下层导航卡片（否则会弹出“打开导航应用”）
            card.setClickable(true);
            card.setFocusable(true);

            View close = card.findViewById(R.id.cast_card_close);
            statusText = card.findViewById(R.id.cast_card_status);
            hintTitle = card.findViewById(R.id.cast_card_hint_title);
            hintDesc = card.findViewById(R.id.cast_card_hint_desc);
            textureView = card.findViewById(R.id.cast_card_texture);
            // 视频区域同样吞掉触摸，避免事件下传
            textureView.setOnTouchListener((v, event) -> true);
            textureView.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
                if (r - l > 0 && b - t > 0) {
                    applyAspect();
                }
            });

            close.setOnClickListener(v -> {
                OnCloseListener target = closeListener;
                if (target != null) {
                    target.onClose();
                } else {
                    hide();
                }
            });
            textureView.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
                @Override
                public void onSurfaceTextureAvailable(SurfaceTexture surfaceTexture, int w1, int h1) {
                    attachSurface(surfaceTexture);
                }

                @Override
                public void onSurfaceTextureSizeChanged(SurfaceTexture surfaceTexture, int w1, int h1) {
                    surfaceTexture.setDefaultBufferSize(width, height);
                }

                @Override
                public boolean onSurfaceTextureDestroyed(SurfaceTexture surfaceTexture) {
                    detachSurface();
                    return true;
                }

                @Override
                public void onSurfaceTextureUpdated(SurfaceTexture surfaceTexture) {
                }
            });
            CastReceiverManager.get().setListener(stateListener);
            setStatus("启动中");
            showHint("等待手机投屏", "正在启动投屏服务…");
            if (textureView.getSurfaceTexture() != null) {
                attachSurface(textureView.getSurfaceTexture());
            }
        } else {
            FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) card.getLayoutParams();
            params.width = w;
            params.height = h;
            params.leftMargin = x;
            params.topMargin = y;
            card.setLayoutParams(params);
            card.setVisibility(View.VISIBLE);
        }
    }

    /**
     * 隐藏卡片并停止接收服务
     */
    public void hide() {
        detachSurface();
        if (card != null && layer != null) {
            layer.removeView(card);
        }
        card = null;
        textureView = null;
        statusText = null;
        hintTitle = null;
        hintDesc = null;
        if (appContext != null) {
            CastReceiverService.stop(appContext);
        }
        CastReceiverManager.get().setListener(null);
        Log.i(TAG, "投屏卡片已关闭");
    }

    private void attachSurface(SurfaceTexture surfaceTexture) {
        if (surfaceTexture == null || appContext == null) {
            return;
        }
        releaseSurface();
        surface = new Surface(surfaceTexture);
        CastReceiverManager.get().setSurface(surface);
        CastReceiverService.start(appContext);
    }

    private void detachSurface() {
        CastReceiverManager.get().clearSurface();
        releaseSurface();
    }

    private void releaseSurface() {
        if (surface != null) {
            try {
                surface.release();
            } catch (Exception ignored) {
            }
            surface = null;
        }
    }

    /**
     * 从状态信息中解析视频分辨率（形如 1280x720）
     */
    private void updateVideoSize(String info) {
        if (info == null) {
            return;
        }
        int split = info.indexOf('x');
        if (split <= 0) {
            return;
        }
        try {
            int w = Integer.parseInt(info.substring(0, split).trim());
            int h = Integer.parseInt(info.substring(split + 1).trim());
            if (w > 0 && h > 0) {
                videoWidth = w;
                videoHeight = h;
                applyAspect();
            }
        } catch (NumberFormatException ignored) {
        }
    }

    /**
     * 按视频宽高比缩放画面，居中留黑边，避免拉伸
     */
    private void applyAspect() {
        if (textureView == null) {
            return;
        }
        int viewWidth = textureView.getWidth();
        int viewHeight = textureView.getHeight();
        if (viewWidth <= 0 || viewHeight <= 0 || videoWidth <= 0 || videoHeight <= 0) {
            return;
        }
        float scale = Math.min(viewWidth / (float) videoWidth, viewHeight / (float) videoHeight);
        Matrix matrix = new Matrix();
        matrix.setScale(scale * videoWidth / viewWidth, scale * videoHeight / viewHeight,
                viewWidth / 2f, viewHeight / 2f);
        textureView.setTransform(matrix);
    }

    private void setStatus(String text) {
        if (statusText != null) {
            statusText.setText(text);
        }
    }

    private void showHint(String title, String desc) {
        if (hintTitle == null || hintDesc == null) {
            return;
        }
        View hint = card == null ? null : card.findViewById(R.id.cast_card_hint);
        if (title == null) {
            if (hint != null) {
                hint.setVisibility(View.GONE);
            }
            return;
        }
        if (hint != null) {
            hint.setVisibility(View.VISIBLE);
        }
        hintTitle.setText(title);
        hintDesc.setText(desc);
    }
}
