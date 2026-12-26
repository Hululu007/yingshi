package yysj.ooook.cn;

import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.Objects;
/* loaded from: classes3.dex */
public final class PhpRuntimeSettings {
    private static Runnable activeRefresh = null;
    private static ProgressBar progressBar = null;
    private static TextView progressHint = null;
    private static volatile String progressHintText = "";
    private static volatile int progressPercent;
    private static View progressWrap;
    private static TextView statusValue;
    private static volatile boolean working;

    /* loaded from: classes3.dex */
    public static final class PhpState {
        public String progressHint;
        public int progressPercent;
        public String statusText;
        public boolean working;
    }

    private PhpRuntimeSettings() {
    }

    public static void show(final MainActivity mainActivity) {
        mainActivity.open(new MainActivity.Screen(new Runnable() { // from class: PhpRuntimeSettings$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                PhpRuntimeSettings.render(mainActivity);
            }
        }), true);
    }

    private static String statusText(MainActivity mainActivity) {
        if (working) {
            return "处理中…";
        }
        if (PhpRuntimeStore.deviceSupported()) {
            if (PhpRuntimeStore.isInstalled(mainActivity)) {
                return PhpRuntimeStore.probeInstalled(mainActivity).ok ? "已安装 · 可执行" : "已安装 · 探测失败";
            }
            return "未安装";
        }
        return "当前设备不支持（仅 arm64）";
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void render(final MainActivity mainActivity) {
        MobileTheme.Palette of = MobileTheme.of(mainActivity);
        Objects.requireNonNull(mainActivity);
        SwipeBackLayout swipeBackLayout = new SwipeBackLayout(mainActivity, () -> mainActivity.onBackPressed());
        swipeBackLayout.setTag("php-runtime-page");
        swipeBackLayout.setBackgroundColor(of.bgCanvas);
        mainActivity.applyMobileSystemBars(false);
        mainActivity.root = swipeBackLayout;
        mainActivity.setContentView(swipeBackLayout);
        LinearLayout vertical = TrashUiKit.vertical(mainActivity);
        swipeBackLayout.addView(vertical, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout row = TrashUiKit.row(mainActivity);
        row.setGravity(16);
        row.setPadding(TrashUiKit.dp(mainActivity, 16.0f), Math.max(TrashUiKit.dp(mainActivity, 16.0f), mainActivity.statusBarHeight()) + TrashUiKit.dp(mainActivity, 8.0f), TrashUiKit.dp(mainActivity, 16.0f), TrashUiKit.dp(mainActivity, 12.0f));
        FrameLayout frameLayout = new FrameLayout(mainActivity);
        frameLayout.setTag("php-runtime-back");
        frameLayout.setBackground(MobileTheme.cardBg(mainActivity, 999.0f));
        frameLayout.addView(MobileIcons.create(mainActivity, 10, 18.0f, of.textPrimary), new FrameLayout.LayoutParams(TrashUiKit.dp(mainActivity, 18.0f), TrashUiKit.dp(mainActivity, 18.0f), 17));
        MobileMotion.bindPress(frameLayout, 0.92f);
        frameLayout.setOnClickListener(new View.OnClickListener() { // from class: PhpRuntimeSettings$$ExternalSyntheticLambda1
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                mainActivity.onBackPressed();
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(TrashUiKit.dp(mainActivity, 38.0f), TrashUiKit.dp(mainActivity, 38.0f));
        layoutParams.rightMargin = TrashUiKit.dp(mainActivity, 12.0f);
        row.addView(frameLayout, layoutParams);
        TextView text = TrashUiKit.text(mainActivity, "PHP 运行环境", 22.0f, of.textPrimary);
        text.setTypeface(null, 1);
        row.addView(text, new LinearLayout.LayoutParams(0, -2, 1.0f));
        vertical.addView(row, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout vertical2 = TrashUiKit.vertical(mainActivity);
        ScrollView scrollView = new ScrollView(mainActivity);
        mainActivity.scroll = scrollView;
        scrollView.setVerticalScrollBarEnabled(false);
        vertical2.setPadding(TrashUiKit.dp(mainActivity, 16.0f), 0, TrashUiKit.dp(mainActivity, 16.0f), mainActivity.navigationBarHeight() + TrashUiKit.dp(mainActivity, 32.0f));
        scrollView.addView(vertical2, new FrameLayout.LayoutParams(-1, -2));
        vertical.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        statusValue = null;
        progressHint = null;
        progressBar = null;
        progressWrap = null;
        activeRefresh = null;
        if (ComposeSettingsLauncher.tryMountPhp(mainActivity, vertical2)) {
            return;
        }
        LinearLayout create = MobileSectionGroup.create(mainActivity, "状态", (String) null, infoRow(mainActivity, of, "版本", "8.3.29"), infoRow(mainActivity, of, "架构", "arm64（静态二进制，扩展内置）"), infoRow(mainActivity, of, "安装大小", "约 " + PhpRuntimeStore.describeSize(PhpRuntime.UPSTREAM_INSTALLED_BYTES_ANDROID)), infoRow(mainActivity, of, "当前状态", statusText(mainActivity)));
        statusValue = (TextView) create.getChildAt(1).findViewWithTag("php-status-value");
        vertical2.addView(create, sectionLp(mainActivity));
        ProgressBar progressBar2 = new ProgressBar(mainActivity, null, 16842872);
        progressBar = progressBar2;
        progressBar2.setMax(100);
        progressHint = TrashUiKit.text(mainActivity, "", 12.5f, of.textSecondary);
        LinearLayout vertical3 = TrashUiKit.vertical(mainActivity);
        vertical3.setVisibility(working ? 0 : 8);
        vertical3.addView(progressBar, new LinearLayout.LayoutParams(-1, -2));
        vertical3.addView(progressHint, new LinearLayout.LayoutParams(-1, -2));
        vertical3.setTag("php-progress");
        progressWrap = vertical3;
        vertical2.addView(vertical3, sectionLp(mainActivity));
        final EditText createUrlInput = createUrlInput(mainActivity, of);
        LinearLayout row2 = TrashUiKit.row(mainActivity);
        row2.setGravity(16);
        row2.setPadding(TrashUiKit.dp(mainActivity, 14.0f), TrashUiKit.dp(mainActivity, 8.0f), TrashUiKit.dp(mainActivity, 14.0f), TrashUiKit.dp(mainActivity, 8.0f));
        row2.addView(createUrlInput, new LinearLayout.LayoutParams(0, -2, 1.0f));
        vertical2.addView(MobileSectionGroup.create(mainActivity, "下载地址", "留空使用内置镜像（gh-proxy）。也可填入官方地址或其他镜像；安装前会校验官方 SHA-256，不符则拒绝。", row2), sectionLp(mainActivity));
        LinearLayout vertical4 = TrashUiKit.vertical(mainActivity);
        // 三个操作按钮统一高度、四周等距内边距，并等距分开
        TrashUiKit.button(mainActivity, vertical4, "下载并安装 PHP 运行环境", TrashUiKit.ButtonStyle.PRIMARY, null, new Runnable() { // from class: PhpRuntimeSettings$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                PhpRuntimeSettings.startDownload(mainActivity, createUrlInput.getText().toString());
            }
        });
        TrashUiKit.button(mainActivity, vertical4, "探测运行环境（实际执行 php -v）", TrashUiKit.ButtonStyle.SECONDARY, null, new Runnable() { // from class: PhpRuntimeSettings$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                PhpRuntimeSettings.probe(mainActivity);
            }
        });
        TrashUiKit.button(mainActivity, vertical4, "删除运行环境", TrashUiKit.ButtonStyle.SECONDARY, null, new Runnable() { // from class: PhpRuntimeSettings$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                PhpRuntimeSettings.confirmDelete(mainActivity);
            }
        });
        int childCount = vertical4.getChildCount();
        for (int i = 0; i < childCount; i++) {
            View btn = vertical4.getChildAt(i);
            btn.setMinimumHeight(TrashUiKit.dp(mainActivity, 48.0f));
            btn.setPadding(TrashUiKit.dp(mainActivity, 16.0f), TrashUiKit.dp(mainActivity, 12.0f),
                    TrashUiKit.dp(mainActivity, 16.0f), TrashUiKit.dp(mainActivity, 12.0f));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, TrashUiKit.dp(mainActivity, 48.0f));
            if (i > 0) lp.topMargin = TrashUiKit.dp(mainActivity, 10.0f);
            btn.setLayoutParams(lp);
        }
        vertical2.addView(MobileSectionGroup.create(mainActivity, "操作", (String) null, vertical4), sectionLp(mainActivity));
        vertical2.addView(MobileSectionGroup.create(mainActivity, "说明", "PHP 运行环境用于执行设备端 PHP 爬虫（.php 脚本 / csp_Php），下载约 14 MB、解压约 36 MB。仅 arm64 设备可用；本应用 targetSdk 28，可在私有目录直接执行二进制。服务端 PHP 生成的配置（Apple CMS）无需此环境，可正常导入。", (View[]) null), sectionLp(mainActivity));
    }

    private static EditText createUrlInput(final MainActivity mainActivity, MobileTheme.Palette palette) {
        final EditText editText = new EditText(mainActivity);
        editText.setSingleLine(true);
        editText.setTextColor(palette.textPrimary);
        editText.setTextSize(14.0f);
        editText.setHint(PhpRuntimeStore.ARCHIVE_URL);
        editText.setText(PhpRuntimeDownloader.downloadUrl(mainActivity).equals(PhpRuntimeStore.ARCHIVE_URL) ? "" : PhpRuntimeDownloader.downloadUrl(mainActivity));
        editText.setTag("php-url-input");
        editText.setOnFocusChangeListener(new View.OnFocusChangeListener() { // from class: PhpRuntimeSettings$$ExternalSyntheticLambda5
            @Override // android.view.View.OnFocusChangeListener
            public final void onFocusChange(View view, boolean z) {
                PhpRuntimeSettings.lambda$createUrlInput$5(editText, mainActivity, view, z);
            }
        });
        return editText;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$createUrlInput$5(EditText editText, MainActivity mainActivity, View view, boolean z) {
        if (z) {
            return;
        }
        String trim = editText.getText().toString().trim();
        if (PhpRuntimeStore.resolveDownloadUrl(trim) == null) {
            editText.setError("地址须以 http:// 或 https:// 开头");
        } else {
            PhpRuntimeDownloader.setDownloadUrl(mainActivity, trim);
        }
    }

    private static LinearLayout infoRow(MainActivity mainActivity, MobileTheme.Palette palette, String str, String str2) {
        LinearLayout row = TrashUiKit.row(mainActivity);
        row.setGravity(16);
        row.setPadding(TrashUiKit.dp(mainActivity, 14.0f), TrashUiKit.dp(mainActivity, 11.0f), TrashUiKit.dp(mainActivity, 14.0f), TrashUiKit.dp(mainActivity, 11.0f));
        row.addView(TrashUiKit.text(mainActivity, str, 14.0f, palette.textSecondary), new LinearLayout.LayoutParams(-2, -2));
        if (str2 == null) {
            str2 = "";
        }
        TextView text = TrashUiKit.text(mainActivity, str2, 14.0f, palette.textPrimary);
        text.setGravity(5);
        text.setSingleLine(true);
        text.setEllipsize(TextUtils.TruncateAt.END);
        if ("当前状态".equals(str)) {
            text.setTag("php-status-value");
        }
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.leftMargin = TrashUiKit.dp(mainActivity, 12.0f);
        row.addView(text, layoutParams);
        return row;
    }

    private static LinearLayout.LayoutParams sectionLp(MainActivity mainActivity) {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.bottomMargin = TrashUiKit.dp(mainActivity, 20.0f);
        return layoutParams;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void refreshStatus(MainActivity mainActivity) {
        TextView textView = statusValue;
        if (textView != null) {
            textView.setText(statusText(mainActivity));
        }
        notifyComposeRefresh();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void notifyComposeRefresh() {
        Runnable runnable = activeRefresh;
        if (runnable != null) {
            runnable.run();
        }
    }

    public static PhpState composePhpState(MainActivity mainActivity) {
        PhpState phpState = new PhpState();
        phpState.statusText = statusText(mainActivity);
        phpState.working = working;
        phpState.progressPercent = progressPercent;
        phpState.progressHint = progressHintText;
        return phpState;
    }

    public static void composeRegisterPhpRefresh(Runnable runnable) {
        activeRefresh = runnable;
    }

    public static void composeUnregisterPhpRefresh(Runnable runnable) {
        if (activeRefresh == runnable) {
            activeRefresh = null;
        }
    }

    public static EditText composeCreatePhpUrlInput(MainActivity mainActivity) {
        return createUrlInput(mainActivity, MobileTheme.of(mainActivity));
    }

    public static void composeStartPhpDownload(MainActivity mainActivity, String str) {
        startDownload(mainActivity, str);
    }

    public static void composeProbePhp(MainActivity mainActivity) {
        probe(mainActivity);
    }

    public static void composeConfirmDeletePhp(MainActivity mainActivity) {
        confirmDelete(mainActivity);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void setProgressVisible(boolean z) {
        View view = progressWrap;
        if (view != null) {
            view.setVisibility(z ? 0 : 8);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void startDownload(final MainActivity mainActivity, String str) {
        if (working) {
            mainActivity.toast("正在处理，请稍候…");
            return;
        }
        String resolveDownloadUrl = PhpRuntimeStore.resolveDownloadUrl(str);
        if (resolveDownloadUrl == null) {
            mainActivity.toast("下载地址须以 http:// 或 https:// 开头");
            return;
        }
        PhpRuntimeDownloader.setDownloadUrl(mainActivity, str == null ? "" : str.trim());
        working = true;
        progressPercent = 0;
        progressHintText = "开始下载…";
        setProgressVisible(true);
        ProgressBar progressBar2 = progressBar;
        if (progressBar2 != null) {
            progressBar2.setProgress(0);
        }
        TextView textView = progressHint;
        if (textView != null) {
            textView.setText("开始下载…");
        }
        mainActivity.toast("开始下载 PHP 运行环境（约 14 MB）…");
        refreshStatus(mainActivity);
        PhpRuntimeDownloader.downloadAndInstall(mainActivity, resolveDownloadUrl, new PhpRuntimeDownloader.Listener() { // from class: PhpRuntimeSettings.1
            @Override // PhpRuntimeDownloader.Listener
            public void onProgress(long j, long j2) {
                int i = (j2 > 0L ? 1 : (j2 == 0L ? 0 : -1));
                if (i > 0) {
                    int unused = PhpRuntimeSettings.progressPercent = (int) Math.min(100L, (j * 100) / j2);
                    String unused2 = PhpRuntimeSettings.progressHintText = PhpRuntimeStore.describeSize(j) + " / " + PhpRuntimeStore.describeSize(j2);
                }
                if (PhpRuntimeSettings.progressBar != null && i > 0) {
                    PhpRuntimeSettings.progressBar.setProgress(PhpRuntimeSettings.progressPercent);
                }
                if (PhpRuntimeSettings.progressHint != null && i > 0) {
                    PhpRuntimeSettings.progressHint.setText(PhpRuntimeSettings.progressHintText);
                }
                PhpRuntimeSettings.notifyComposeRefresh();
            }

            @Override // PhpRuntimeDownloader.Listener
            public void onState(String str2) {
                String unused = PhpRuntimeSettings.progressHintText = str2;
                if (PhpRuntimeSettings.progressHint != null) {
                    PhpRuntimeSettings.progressHint.setText(str2);
                }
                PhpRuntimeSettings.notifyComposeRefresh();
            }

            @Override // PhpRuntimeDownloader.Listener
            public void onDone(PhpRuntimeDownloader.Result result) {
                boolean unused = PhpRuntimeSettings.working = false;
                PhpRuntimeSettings.setProgressVisible(false);
                PhpRuntimeSettings.refreshStatus(mainActivity);
                if (result.ok) {
                    mainActivity.toast("PHP 运行环境已安装，可用了");
                    return;
                }
                MainActivity mainActivity2 = mainActivity;
                StringBuilder sb = new StringBuilder("PHP 安装失败：");
                sb.append(result.error == null ? "未知原因" : result.error);
                mainActivity2.toast(sb.toString());
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void probe(MainActivity mainActivity) {
        if (working) {
            mainActivity.toast("正在处理，请稍候…");
            return;
        }
        mainActivity.toast("正在探测 PHP 运行环境…");
        PhpRuntimeStore.Probe probeInstalled = PhpRuntimeStore.probeInstalled(mainActivity);
        AppDialog.Builder title = new AppDialog.Builder(mainActivity).setTitle("PHP 运行环境探测");
        StringBuilder sb = probeInstalled.ok ? new StringBuilder("可执行：\n") : new StringBuilder("不可用：\n");
        sb.append(probeInstalled.detail);
        title.setMessage(sb.toString()).setPositiveButton("知道了", null).show();
        refreshStatus(mainActivity);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void confirmDelete(final MainActivity mainActivity) {
        MobileBottomSheet.showConfirm(mainActivity, "删除 PHP 运行环境？", "将删除本机已下载的 PHP 运行环境，之后设备端 PHP 爬虫无法运行，可随时重新下载。", "删除", true, new Runnable() { // from class: PhpRuntimeSettings$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                PhpRuntimeSettings.lambda$confirmDelete$6(mainActivity);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$confirmDelete$6(MainActivity mainActivity) {
        try {
            PhpRuntimeStore.deleteRuntime(mainActivity);
            mainActivity.toast("已删除 PHP 运行环境");
        } catch (Exception e) {
            mainActivity.toast("删除失败：" + e.getMessage());
        }
        refreshStatus(mainActivity);
    }
}
