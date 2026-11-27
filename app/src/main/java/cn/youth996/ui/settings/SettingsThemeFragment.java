package cn.youth996.ui.settings;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import cn.youth996.ui.R;
import cn.youth996.ui.manager.ThemeManager;

public class SettingsThemeFragment extends Fragment {

    private ImageView imgCurrentWallpaper;
    private RecyclerView recyclerWallpapers;
    private RadioGroup radioGroupThemeMode;
    private RadioButton radioLight;
    private RadioButton radioAuto;
    private RadioButton radioDark;
    private Button btnSystemWallpapers;
    private Button btnGalleryWallpapers;

    private ThemeManager themeManager;
    private WallpaperAdapter adapter;

    private final ActivityResultLauncher<String[]> galleryLauncher =
        registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::onGalleryPicked);

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                            @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings_theme, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        initViews(view);
        setupWallpaperList();
        loadSettings();
        updateWallpaperPreview();
        setupListeners();
    }

    private ThemeManager getThemeManager() {
        if (themeManager == null) {
            themeManager = new ThemeManager(requireContext());
        }
        return themeManager;
    }

    private void initViews(View view) {
        imgCurrentWallpaper = view.findViewById(R.id.img_current_wallpaper);
        recyclerWallpapers = view.findViewById(R.id.recycler_wallpapers);
        radioGroupThemeMode = view.findViewById(R.id.radio_group_theme_mode);
        radioLight = view.findViewById(R.id.radio_light);
        radioAuto = view.findViewById(R.id.radio_auto);
        radioDark = view.findViewById(R.id.radio_dark);
        btnSystemWallpapers = view.findViewById(R.id.btn_system_wallpapers);
        btnGalleryWallpapers = view.findViewById(R.id.btn_gallery_wallpapers);
    }

    private void setupWallpaperList() {
        if (recyclerWallpapers == null) {
            return;
        }
        recyclerWallpapers.setLayoutManager(
            new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        adapter = new WallpaperAdapter();
        recyclerWallpapers.setAdapter(adapter);
    }

    /**
     * 读取并回显已保存的主题模式。
     *
     * 默认值为 AUTO（跟随系统），即首次启动时不覆盖系统昼夜设置。
     */
    private void loadSettings() {
        int mode = getThemeManager().getThemeMode();
        if (radioLight != null && radioAuto != null && radioDark != null) {
            if (mode == ThemeManager.ThemeMode.LIGHT) {
                radioLight.setChecked(true);
            } else if (mode == ThemeManager.ThemeMode.DARK) {
                radioDark.setChecked(true);
            } else {
                radioAuto.setChecked(true);
            }
        }
    }

    private void setupListeners() {
        if (radioGroupThemeMode != null) {
            radioGroupThemeMode.setOnCheckedChangeListener((group, checkedId) -> {
                int mode;
                if (checkedId == R.id.radio_light) {
                    mode = ThemeManager.ThemeMode.LIGHT;
                } else if (checkedId == R.id.radio_dark) {
                    mode = ThemeManager.ThemeMode.DARK;
                } else {
                    mode = ThemeManager.ThemeMode.AUTO;
                }
                ThemeManager previous = themeManager;
                getThemeManager().setThemeMode(mode);
                Toast.makeText(requireContext(), "主题模式已切换", Toast.LENGTH_SHORT).show();
                // setThemeMode 内部已调用 AppCompatDelegate.setDefaultNightMode，
                // recreate 之后 Activity 会从 values / values-night 里拿到对应配色
                if (getActivity() != null) {
                    getActivity().recreate();
                }
            });
        }

        if (btnSystemWallpapers != null) {
            btnSystemWallpapers.setOnClickListener(v -> {
                getThemeManager().clearWallpaperUri();
                getThemeManager().setWallpaperIndex(0);
                ThemeManager.notifyWallpaperChanged(requireContext());
                Toast.makeText(requireContext(), "已恢复默认壁纸", Toast.LENGTH_SHORT).show();
            });
        }

        if (btnGalleryWallpapers != null) {
            btnGalleryWallpapers.setOnClickListener(v ->
                galleryLauncher.launch(new String[]{"image/*"}));
        }
    }

    private void onGalleryPicked(@Nullable Uri uri) {
        if (uri == null) {
            return;
        }
        try {
            requireContext().getContentResolver().takePersistableUriPermission(
                uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (SecurityException ignore) {
            // 部分来源不支持持久化权限，不影响当前会话显示
        }
        getThemeManager().setWallpaper(uri);
        ThemeManager.notifyWallpaperChanged(requireContext());
        Toast.makeText(requireContext(), "相册壁纸已应用", Toast.LENGTH_SHORT).show();
    }

    private void selectBuiltInWallpaper(int index) {
        getThemeManager().clearWallpaperUri();
        getThemeManager().setWallpaperIndex(index);
        ThemeManager.notifyWallpaperChanged(requireContext());
        Toast.makeText(requireContext(), "壁纸已切换", Toast.LENGTH_SHORT).show();
    }

    private void updateWallpaperPreview() {
        if (imgCurrentWallpaper == null) {
            return;
        }
        Uri customUri = getThemeManager().getWallpaperUri();
        Object source = customUri != null
            ? customUri
            : ThemeManager.getBuiltInWallpaperUri(getThemeManager().getWallpaperIndex());

        Glide.with(this).load(source).centerCrop().into(imgCurrentWallpaper);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private class WallpaperAdapter extends RecyclerView.Adapter<WallpaperAdapter.Holder> {

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            Context context = parent.getContext();

            FrameLayout container = new FrameLayout(context);
            RecyclerView.LayoutParams containerParams =
                new RecyclerView.LayoutParams(dp(120), dp(68));
            containerParams.setMarginEnd(dp(12));
            container.setLayoutParams(containerParams);

            ImageView image = new ImageView(context);
            FrameLayout.LayoutParams imageParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT);
            image.setLayoutParams(imageParams);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setBackgroundResource(R.drawable.wallpaper_preview_background_dark);
            image.setClipToOutline(true);

            ImageView check = new ImageView(context);
            FrameLayout.LayoutParams checkParams = new FrameLayout.LayoutParams(
                dp(22), dp(22), Gravity.TOP | Gravity.END);
            checkParams.setMargins(0, dp(6), dp(6), 0);
            check.setLayoutParams(checkParams);
            check.setImageResource(R.drawable.ic_check_circle);

            container.addView(image);
            container.addView(check);

            return new Holder(container, image, check);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            Glide.with(SettingsThemeFragment.this)
                .load(ThemeManager.getBuiltInWallpaperUri(position))
                .override(dp(120), dp(68))
                .centerCrop()
                .into(holder.image);

            boolean selected = getThemeManager().getWallpaperUri() == null
                && getThemeManager().getWallpaperIndex() == position;
            holder.check.setVisibility(selected ? View.VISIBLE : View.GONE);

            holder.container.setOnClickListener(v -> {
                int currentPosition = holder.getBindingAdapterPosition();
                if (currentPosition != RecyclerView.NO_POSITION) {
                    selectBuiltInWallpaper(currentPosition);
                    notifyDataSetChanged();
                }
            });
        }

        @Override
        public int getItemCount() {
            return ThemeManager.BUILT_IN_WALLPAPERS.length;
        }

        class Holder extends RecyclerView.ViewHolder {
            final FrameLayout container;
            final ImageView image;
            final ImageView check;

            Holder(FrameLayout container, ImageView image, ImageView check) {
                super(container);
                this.container = container;
                this.image = image;
                this.check = check;
            }
        }
    }
}
