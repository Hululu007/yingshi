package yysj.ooook.cn;

import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.Window;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import io.flutter.embedding.android.FlutterActivity;
import io.flutter.embedding.engine.FlutterEngine;
import io.flutter.embedding.engine.plugins.FlutterPlugin;
import io.flutter.plugin.common.MethodChannel;
import io.flutter.plugins.sharedpreferences.SharedPreferencesApiRegistrar;

/**
 * 影音视界 - 内嵌的 novel-sound-master Flutter 引擎宿主。
 *
 * <p>阅读 / 短剧页在此 Activity 中直接运行 novel-sound-master 的 Dart 原版代码
 * （libapp.so + flutter_assets + libfqapi_core.so + 短剧解密 so），
 * 样式、书源、短剧源、阅读器与播放器逻辑与 novel 原版逐字节一致。
 *
 * <p>按原版 MainActivity.kt 的顺序注册全部原生插件；插件类来自 1.x 编译产物
 * novel-app-classes.jar，因此这里的注册顺序与类行为均保持原样。
 */
public final class NovelFlutterActivity extends FlutterActivity {
    private static final String[] NOVEL_PLUGINS = {
            "com.fqapp.fqapp.NativePlayerPlugin",
            "com.fqapp.fqapp.ReaderDevicePlugin",
            "com.fqapp.fqapp.PlayerSystemUiPlugin",
            "com.fqapp.fqapp.SystemTtsPlugin",
            "com.fqapp.fqapp.SecureKeyPlugin",
            "com.fqapp.fqapp.LocalBookPickerPlugin",
            "com.fqapp.fqapp.LibraryBackupPlugin",
            "com.fqapp.fqapp.SyncStoragePlugin",
            "com.fqapp.fqapp.CloudLoginPlugin",
            "com.fqapp.fqapp.CloudStoragePlugin",
            "com.fqapp.fqapp.FanqieAccountPlugin",
            "com.fqapp.fqapp.SharePlugin",
            "com.fqapp.fqapp.DownloadsPlugin",
            "com.fqapp.fqapp.EinkRefreshPlugin",
            "com.fqapp.fqapp.FairMemoryPlugin",
            "com.fqapp.fqapp.AiRequestPlugin",
            "com.fqapp.fqapp.Bytevc2TranscodePlugin",
    };

    private static final String FLUTTER_PREFS_NAME = "FlutterSharedPreferences";

    private MethodChannel hapticsChannel;
    private MethodChannel volumeChannel;
    private MethodChannel dramaStatusBarChannel;
    private boolean volumeKeyEnabled;
    private boolean dramaVideoFlow;

    /**
     * 沉浸式状态栏：让 Flutter 视图铺到状态栏下面，由 Dart 的 AnnotatedRegion
     * 决定状态栏是否透明/着色。若沿用系统默认 fitsSystemWindows，短剧视频会从
     * 状态栏下沿开始，顶部出现一条与画面割裂的白条。
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        ensureStatusBarFlags();
    }

    /** 屏蔽 novel 原版「界面UI已升级」一次性弹窗（LegacyUiNotice）。 */
    private void suppressNovelUpgradeNotice() {
        try {
            SharedPreferences flutterPrefs =
                    getSharedPreferences(FLUTTER_PREFS_NAME, MODE_PRIVATE);
            if (!flutterPrefs.getBoolean("flutter.ui_upgrade_notice_seen_v1", false)) {
                flutterPrefs.edit()
                        .putBoolean("flutter.ui_upgrade_notice_seen_v1", true)
                        .commit();
            }
        } catch (Throwable t) {
            android.util.Log.w("YysjNovel", "suppress upgrade notice failed", t);
        }
    }

    /**
     * 影音视界集成：根据原生底栏入口（阅读/短剧）写入 Flutter 起始 tab。
     * Flutter 的 shared_preferences 在 Android 上以 {@code flutter.} 为 key 前缀，
     * 存于 FlutterSharedPreferences。
     *
     * <p>视界 1.0.3 起 Dart 侧改用 StartupPreferences 读 {@code startup_default_page}
     * （字符串：home/shelf/drama），RootShell 首帧据此选中 tab；旧版 1.0.207 的
     * {@code yysj_start_tab} 已不再被识别。这里两个键都写：新键直达短剧，旧键兼容
     * 旧 AOT，互不影响。必须在 Dart 引擎执行首帧（AppBootstrap 初始化）之前写入。
     */
    private void applyStartTabFromEntry() {
        try {
            String entry = getIntent() != null ? getIntent().getStringExtra("yysj_entry") : null;
            boolean drama = entry != null && entry.contains("短剧");
            SharedPreferences flutterPrefs =
                    getSharedPreferences(FLUTTER_PREFS_NAME, MODE_PRIVATE);
            flutterPrefs.edit()
                    .putString("flutter.startup_default_page", drama ? "drama" : "home")
                    .putInt("flutter.yysj_start_tab", drama ? 1 : 0)
                    .commit();
        } catch (Throwable t) {
            android.util.Log.w("YysjNovel", "applyStartTabFromEntry failed", t);
        }
    }

    @Override
    public void configureFlutterEngine(@NonNull FlutterEngine flutterEngine) {
        suppressNovelUpgradeNotice();
        applyStartTabFromEntry();
        // 早于 Dart 首帧补齐状态栏 flag，否则 Dart 首次下发的 statusBarColor 会被忽略。
        ensureStatusBarFlags();
        super.configureFlutterEngine(flutterEngine);
        // Dart 首帧会下发 AnnotatedRegion；在其后再兜底一次，防止透明状态栏
        // 在部分 ROM 上被画成白条。
        getWindow().getDecorView().post(this::forceDramaStatusBar);
        // novel 1.0.3 的 Dart AOT 走 Pigeon 30 native interop，Dart 侧通过 JNI 解析
        // SharedPreferencesApiRegistrar 默认实例。这里显式注册融合层的实现，
        // 否则 AppBootstrap 初始化时 SharedPreferences.getInstance() 直接失败。
        try {
            new SharedPreferencesApiRegistrar().register(
                    new YysjSharedPreferencesApi(this),
                    flutterEngine,
                    "PigeonDefaultClassName32uh4ui3lh445uh4h3l2l455g4y34u");
        } catch (Throwable t) {
            android.util.Log.w("YysjNovel", "register shared preferences api failed", t);
        }
        for (String name : NOVEL_PLUGINS) {
            try {
                Class<?> cls = Class.forName(name);
                Object instance = cls.getDeclaredConstructor().newInstance();
                flutterEngine.getPlugins().add((FlutterPlugin) instance);
            } catch (Throwable t) {
                // 单个插件不可用不能拖垮阅读/短剧；其它插件继续注册。
                android.util.Log.w("YysjNovel", "native plugin failed: " + name, t);
            }
        }
        // novel 1.0.207 新增的阅读角色标记通道，旧插件 jar 中没有对应类。
        flutterEngine.getPlugins().add(new YysjReaderCharactersPlugin());

        // Dart 短剧频道切换时告知原生：只有视频流频道才把状态栏兜底压成深色，
        // 看剧/漫剧等浅色频道仍由 Dart 正常着色，避免白页配黑状态栏。
        dramaStatusBarChannel = new MethodChannel(
                flutterEngine.getDartExecutor().getBinaryMessenger(),
                "fqapp/drama_status_bar");
        dramaStatusBarChannel.setMethodCallHandler((call, result) -> {
            if (!"setVideoFlow".equals(call.method)) {
                result.notImplemented();
            } else {
                dramaVideoFlow = call.arguments instanceof Boolean
                        && (Boolean) call.arguments;
                forceDramaStatusBar();
                result.success(null);
            }
        });

        hapticsChannel = new MethodChannel(
                flutterEngine.getDartExecutor().getBinaryMessenger(), "fqapp/haptics");
        hapticsChannel.setMethodCallHandler((call, result) -> {
            if (!"setEnabled".equals(call.method)) {
                result.notImplemented();
            } else if (!(call.arguments instanceof Boolean)) {
                result.error("BAD_ARGUMENT", "Expected a boolean", null);
            } else {
                getWindow().getDecorView().setHapticFeedbackEnabled((Boolean) call.arguments);
                result.success(true);
            }
        });

        volumeChannel = new MethodChannel(
                flutterEngine.getDartExecutor().getBinaryMessenger(), "fqapp/volume-key");
        volumeChannel.setMethodCallHandler((call, result) -> {
            if ("setEnabled".equals(call.method)) {
                volumeKeyEnabled = call.arguments instanceof Boolean && (Boolean) call.arguments;
                result.success(null);
            } else {
                result.notImplemented();
            }
        });
    }

    /**
     * 原生层状态栏兜底：某些 Android 12+/14+ 厂商 ROM 不会替 Flutter 窗口自动加上
     * FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS，也不尊重主题的 enforceStatusBarContrast=false，
     * 导致 Dart 通过 SystemChrome.setSystemUIOverlayStyle 下发的 statusBarColor 被忽略，
     * 状态栏退化成纯黑。这里在窗口获得焦点时主动补齐 flag 并关掉系统黑纱；颜色与图标亮度
     * 仍完全交给 Dart 的 AnnotatedRegion 按页面控制（阅读护眼色 / 短剧透明 / 深色反转），
     * 因此不会出现写死颜色破坏自适应的问题。
     */
    private void ensureStatusBarFlags() {
        try {
            Window w = getWindow();
            if (w == null) return;
            w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            w.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            w.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
            if (Build.VERSION.SDK_INT >= 29) {
                w.setStatusBarContrastEnforced(false);
            }
        } catch (Throwable t) {
            android.util.Log.w("YysjNovel", "ensureStatusBarFlags failed", t);
        }
    }

    private boolean isDramaEntry() {
        String entry = getIntent() != null ? getIntent().getStringExtra("yysj_entry") : null;
        return entry != null && entry.contains("短剧");
    }

    /**
     * 短剧视频流频道：原生兜底把状态栏压成深色，避免部分 ROM 把透明状态栏画成白条。
     * 切到浅色频道时恢复白色状态栏 + 深色图标，保持与原版一致。
     */
    private void forceDramaStatusBar() {
        if (!isDramaEntry()) return;
        try {
            Window w = getWindow();
            if (w == null) return;
            w.setStatusBarColor(dramaVideoFlow ? 0xFF0A0B0E : 0xFFFFFFFF);
            WindowInsetsControllerCompat controller =
                    WindowCompat.getInsetsController(w, w.getDecorView());
            if (controller != null) {
                controller.setAppearanceLightStatusBars(!dramaVideoFlow);
            }
        } catch (Throwable t) {
            android.util.Log.w("YysjNovel", "forceDramaStatusBar failed", t);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            ensureStatusBarFlags();
            forceDramaStatusBar();
        }
    }

    @Override
    public void cleanUpFlutterEngine(@NonNull FlutterEngine flutterEngine) {
        if (hapticsChannel != null) {
            hapticsChannel.setMethodCallHandler(null);
            hapticsChannel = null;
        }
        if (volumeChannel != null) {
            volumeChannel.setMethodCallHandler(null);
            volumeChannel = null;
        }
        if (dramaStatusBarChannel != null) {
            dramaStatusBarChannel.setMethodCallHandler(null);
            dramaStatusBarChannel = null;
        }
        super.cleanUpFlutterEngine(flutterEngine);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (volumeKeyEnabled && event != null) {
            int key = event.getKeyCode();
            if (key == KeyEvent.KEYCODE_VOLUME_DOWN || key == KeyEvent.KEYCODE_VOLUME_UP) {
                if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
                    int direction = key == KeyEvent.KEYCODE_VOLUME_DOWN ? 1 : -1;
                    if (volumeChannel != null) {
                        volumeChannel.invokeMethod("volumeKey", direction);
                    }
                }
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }
}
