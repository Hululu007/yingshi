package yysj.ooook.cn;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.net.Uri;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import com.pilipala.catpaw.CatPawHost;
import com.pilipala.catpaw.NodeRuntime;
import com.pilipala.catpaw.NodeRuntimeStore;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
/* loaded from: classes3.dex */
public final class NodeRuntimeSettings {
    public static final int PICK_NODE_RUNTIME_ZIP = 7633;
    private static final int TINT_AMBER = -680437;
    private static final int TINT_BLUE = -16745729;
    private static final int TINT_GREEN = -15681151;
    private static final int TINT_ROSE = -53931;
    private static final int TINT_TEAL = -15419226;
    private static final int TINT_VIOLET = -7643914;
    private static ProgressBar activeProgress = null;
    private static Runnable activeProgressRefresh = null;
    private static TextView activeProgressText = null;
    private static Runnable activeRefresh = null;
    private static TextView activeStatusValue = null;
    private static EditText activeUrlInput = null;
    private static volatile String downloadPhase = "";
    private static volatile long downloadedBytes;
    private static volatile boolean downloading;
    private static String pendingUrlText;
    private static volatile long totalBytes;

    /* loaded from: classes3.dex */
    public static final class NodeDetailState {
        public String abiText;
        public String deleteFooter;
        public boolean downloading;
        public boolean installed;
        public String progressHint;
        public int progressPercent;
        public boolean running;
        public String sizeText;
        public String statusFooter;
        public String statusText;
        public String versionText;
    }

    private NodeRuntimeSettings() {
    }

    public static void show(final MainActivity mainActivity) {
        if (mainActivity == null) {
            return;
        }
        MainActivity.Screen trashScreen = new MainActivity.Screen(new Runnable() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda16
            @Override // java.lang.Runnable
            public final void run() {
                NodeRuntimeSettings.renderListPage(mainActivity);
            }
        });
        trashScreen.focus = "mobile-node-runtime-list-page";
        mainActivity.open(trashScreen, true);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void showNodeDetail(final MainActivity mainActivity) {
        if (mainActivity == null) {
            return;
        }
        if (!NodeRuntimeStore.isInstalled(mainActivity)
                && NodeRuntimeStore.bundledRuntimePresent(mainActivity)) {
            mainActivity.worker.execute(
                    () -> {
                        NodeRuntimeDownloader.installBundledRuntime(mainActivity, null);
                        mainActivity.ui.post(NodeRuntimeSettings::refreshActive);
                    });
        }
        MainActivity.Screen trashScreen = new MainActivity.Screen(new Runnable() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                NodeRuntimeSettings.renderNodeDetail(mainActivity);
            }
        });
        trashScreen.focus = "mobile-node-runtime-detail-page";
        mainActivity.open(trashScreen, true);
    }

    public static boolean offerDownloadIfMissing(final MainActivity mainActivity, Throwable th) {
        if (mainActivity == null) {
            return false;
        }
        while (th != null) {
            if (th instanceof NodeRuntime.RuntimeNotInstalledException) {
                MobileBottomSheet.showConfirm(mainActivity, "Node.js 未安装", "猫源与 drpy-node 本地包需要在本机 Node.js 里运行。Node.js 约 55 MB，没有放进安装包，需要时在这里装一次。装好后不用重启，可直接重试导入。", "去下载", false, new Runnable() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda30
                    @Override // java.lang.Runnable
                    public final void run() {
                        NodeRuntimeSettings.showNodeDetail(mainActivity);
                    }
                });
                return true;
            }
            th = th.getCause();
        }
        return false;
    }

    public static void onPickResult(final MainActivity mainActivity, Uri uri) {
        if (mainActivity == null) {
            return;
        }
        if (uri == null) {
            mainActivity.toast("未选择文件");
        } else if (downloading) {
            mainActivity.toast("正在下载安装包，请稍后再试");
        } else {
            mainActivity.toast("正在安装运行环境…");
            downloading = true;
            downloadPhase = "正在安装…";
            NodeRuntimeDownloader.installFromPickedFile(mainActivity, uri, new NodeRuntimeDownloader.Listener() { // from class: NodeRuntimeSettings.1
                @Override // NodeRuntimeDownloader.Listener
                public void onProgress(long j, long j2) {
                }

                @Override // NodeRuntimeDownloader.Listener
                public void onState(String str) {
                    String unused = NodeRuntimeSettings.downloadPhase = str;
                    NodeRuntimeSettings.refreshActive();
                }

                @Override // NodeRuntimeDownloader.Listener
                public void onDone(NodeRuntimeDownloader.Result result) {
                    boolean unused = NodeRuntimeSettings.downloading = false;
                    String unused2 = NodeRuntimeSettings.downloadPhase = "";
                    if (result.ok) {
                        MainActivity mainActivity2 = mainActivity;
                        StringBuilder sb = new StringBuilder("Node.js 已安装（");
                        sb.append(result.abi);
                        sb.append("）");
                        sb.append(result.needsRestart ? "，请重启应用后使用" : "，可直接使用");
                        mainActivity2.toast(sb.toString());
                    } else {
                        mainActivity.toast(result.error == null ? "安装失败" : result.error);
                    }
                    NodeRuntimeSettings.refreshActive();
                }
            });
        }
    }

    static void refreshActive() {
        Runnable runnable = activeRefresh;
        if (runnable != null) {
            runnable.run();
        }
    }

    public static NodeDetailState composeNodeDetailState(MainActivity mainActivity) {
        String str;
        String str2;
        String str3;
        NodeDetailState nodeDetailState = new NodeDetailState();
        boolean bundled = NodeRuntimeStore.bundledRuntimePresent(mainActivity);
        boolean isInstalled = NodeRuntimeStore.isInstalled(mainActivity) || bundled;
        String primaryAbi = NodeRuntimeStore.primaryAbi();
        long installedBytes = isInstalled ? NodeRuntimeStore.installedBytes(mainActivity, primaryAbi) : -1L;
        if (isInstalled && installedBytes <= 0 && bundled) {
            try {
                installedBytes = new java.io.File(mainActivity.getApplicationInfo().nativeLibraryDir,
                        NodeRuntimeStore.LIBNODE).length();
            } catch (Throwable ignored) {
            }
        }
        nodeDetailState.installed = isInstalled;
        nodeDetailState.running = NodeRuntime.isStarted();
        nodeDetailState.downloading = downloading;
        nodeDetailState.versionText = isInstalled ? "Node.js 18.20.4" : "未安装";
        if (primaryAbi == null) {
            primaryAbi = "未知";
        }
        nodeDetailState.abiText = primaryAbi;
        if (isInstalled) {
            str = NodeRuntimeStore.describeSize(installedBytes);
        } else {
            str = "压缩包约 " + NodeRuntimeStore.describeSize(NodeRuntimeDownloader.ARCHIVE_BYTES);
        }
        nodeDetailState.sizeText = str;
        nodeDetailState.statusText = nodeStatusText(mainActivity);
        nodeDetailState.progressPercent = totalBytes > 0 ? (int) Math.min(100L, (downloadedBytes * 100) / totalBytes) : 0;
        if (totalBytes > 0) {
            str2 = NodeRuntimeStore.describeSize(downloadedBytes) + " / " + NodeRuntimeStore.describeSize(totalBytes);
        } else {
            str2 = downloadPhase;
        }
        nodeDetailState.progressHint = str2;
        nodeDetailState.statusFooter = (isInstalled && nodeDetailState.running) ? "Node.js 正在运行。删除或重新安装后请重启应用，正在运行的服务不会自动切换到新版本。" : null;
        if (nodeDetailState.running) {
            str3 = "Node.js 正在运行：删除后请重启应用，运行中的猫源服务将在重启后停止。";
        } else {
            str3 = "删除后猫源与 drpy-node 本地包无法运行，可随时重新下载安装。";
        }
        nodeDetailState.deleteFooter = str3;
        return nodeDetailState;
    }

    public static String composeNodeStatusShort(MainActivity mainActivity) {
        return nodeStatusShort(mainActivity);
    }

    public static void composeShowNodeDetail(MainActivity mainActivity) {
        showNodeDetail(mainActivity);
    }

    public static void composeShowMagnetEngines(MainActivity mainActivity) {
        showMagnetEnginesDialog(mainActivity);
    }

    public static void composeStartNodeDownload(MainActivity mainActivity) {
        startDownload(mainActivity);
    }

    public static void composePickNodeFile(MainActivity mainActivity) {
        pickRuntimeFile(mainActivity);
    }

    public static void composeConfirmDeleteNode(MainActivity mainActivity) {
        confirmDelete(mainActivity);
    }

    public static EditText composeCreateNodeUrlInput(MainActivity mainActivity) {
        return createUrlInput(mainActivity, MobileTheme.of(mainActivity), NodeRuntimeDownloader.downloadUrl(mainActivity));
    }

    public static void composePasteNodeUrl(MainActivity mainActivity) {
        EditText editText = activeUrlInput;
        if (editText != null) {
            pasteInto(mainActivity, editText);
        }
    }

    public static void composeRegisterNodeRefresh(Runnable runnable, Runnable runnable2) {
        activeRefresh = runnable;
        activeProgressRefresh = runnable2;
    }

    public static void composeUnregisterNodeRefresh(Runnable runnable) {
        if (activeRefresh == runnable) {
            activeRefresh = null;
            activeProgressRefresh = null;
        }
    }

    public static List<Cms.Site> composeCatSources(MainActivity mainActivity) {
        return installedCatSources(mainActivity);
    }

    public static void composeProbeCatAddress(final MainActivity mainActivity, final Cms.Site site, final Consumer<String> consumer) {
        mainActivity.worker.execute(new Runnable() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda22
            @Override // java.lang.Runnable
            public final void run() {
                NodeRuntimeSettings.lambda$composeProbeCatAddress$5(mainActivity, site, consumer);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$composeProbeCatAddress$5(MainActivity mainActivity, Cms.Site site, final Consumer consumer) {
        try {
            final String str = new CatPawHost(mainActivity).settings(site.api);
            mainActivity.ui.post(new Runnable() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda28
                @Override // java.lang.Runnable
                public final void run() {
                    consumer.accept(str);
                }
            });
        } catch (Exception unused) {
            mainActivity.ui.post(new Runnable() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda29
                @Override // java.lang.Runnable
                public final void run() {
                    consumer.accept("配置页暂时打不开");
                }
            });
        }
    }

    public static void composeOpenCatSource(MainActivity mainActivity, Cms.Site site) {
        CatPawSettings.open(mainActivity, site);
    }

    public static void composeCopyText(MainActivity mainActivity, String str, String str2) {
        copyText(mainActivity, str, str2);
    }

    public static void composeCertCompatChanged(MainActivity mainActivity) {
        OkHttp.get().clear();
        mainActivity.closeEngines();
    }

    private static void clearActivePageState(MainActivity mainActivity) {
        if (mainActivity != null) {
            commitUrlInput(mainActivity, true);
        }
        activeRefresh = null;
        activeProgressRefresh = null;
        activeProgress = null;
        activeProgressText = null;
        activeStatusValue = null;
        activeUrlInput = null;
        pendingUrlText = null;
    }

    private static LinearLayout renderShell(final MainActivity mainActivity, String str, View view) {
        MobileTheme.Palette of = MobileTheme.of(mainActivity);
        SwipeBackLayout swipeBackLayout = new SwipeBackLayout(mainActivity, new Runnable() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda14
            @Override // java.lang.Runnable
            public final void run() {
                NodeRuntimeSettings.lambda$renderShell$6(mainActivity);
            }
        });
        swipeBackLayout.setTag("node-runtime-page");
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
        frameLayout.setTag("node-runtime-back");
        frameLayout.setBackground(MobileTheme.cardBg(mainActivity, 999.0f));
        frameLayout.addView(MobileIcons.create(mainActivity, 10, 18.0f, of.textPrimary), new FrameLayout.LayoutParams(TrashUiKit.dp(mainActivity, 18.0f), TrashUiKit.dp(mainActivity, 18.0f), 17));
        MobileMotion.bindPress(frameLayout, 0.92f);
        frameLayout.setOnClickListener(new View.OnClickListener() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda15
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                NodeRuntimeSettings.lambda$renderShell$7(mainActivity, view2);
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(TrashUiKit.dp(mainActivity, 38.0f), TrashUiKit.dp(mainActivity, 38.0f));
        layoutParams.rightMargin = TrashUiKit.dp(mainActivity, 12.0f);
        row.addView(frameLayout, layoutParams);
        TextView text = TrashUiKit.text(mainActivity, str, 22.0f, of.textPrimary);
        text.setTypeface(null, 1);
        row.addView(text, new LinearLayout.LayoutParams(0, -2, 1.0f));
        vertical.addView(row, new LinearLayout.LayoutParams(-1, -2));
        ScrollView scrollView = new ScrollView(mainActivity);
        mainActivity.scroll = scrollView;
        scrollView.setVerticalScrollBarEnabled(false);
        view.setPadding(TrashUiKit.dp(mainActivity, 16.0f), 0, TrashUiKit.dp(mainActivity, 16.0f), mainActivity.navigationBarHeight() + TrashUiKit.dp(mainActivity, 32.0f));
        scrollView.addView(view, new FrameLayout.LayoutParams(-1, -2));
        vertical.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        return vertical;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$renderShell$6(MainActivity mainActivity) {
        clearActivePageState(mainActivity);
        mainActivity.onBackPressed();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$renderShell$7(MainActivity mainActivity, View view) {
        clearActivePageState(mainActivity);
        mainActivity.onBackPressed();
    }

    private static LinearLayout.LayoutParams sectionLp(MainActivity mainActivity) {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, -2);
        layoutParams.bottomMargin = TrashUiKit.dp(mainActivity, 20.0f);
        return layoutParams;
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
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.leftMargin = TrashUiKit.dp(mainActivity, 12.0f);
        row.addView(text, layoutParams);
        return row;
    }

    private static TextView paragraphRow(MainActivity mainActivity, MobileTheme.Palette palette, String str) {
        TextView text = TrashUiKit.text(mainActivity, str, 13.5f, palette.textSecondary);
        text.setLineSpacing(TrashUiKit.dp(mainActivity, 3.0f), 1.0f);
        text.setPadding(TrashUiKit.dp(mainActivity, 14.0f), TrashUiKit.dp(mainActivity, 12.0f), TrashUiKit.dp(mainActivity, 14.0f), TrashUiKit.dp(mainActivity, 12.0f));
        return text;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void pasteInto(MainActivity mainActivity, EditText editText) {
        CharSequence text;
        try {
            ClipData primaryClip = ((ClipboardManager) mainActivity.getSystemService("clipboard")).getPrimaryClip();
            if (primaryClip != null && primaryClip.getItemCount() > 0 && (text = primaryClip.getItemAt(0).getText()) != null) {
                editText.setText(text);
                editText.setSelection(editText.getText().length());
                return;
            }
            mainActivity.toast("剪贴板为空");
        } catch (Exception unused) {
            mainActivity.toast("粘贴失败");
        }
    }

    private static void copyText(MainActivity mainActivity, String str, String str2) {
        try {
            ((ClipboardManager) mainActivity.getSystemService("clipboard")).setPrimaryClip(ClipData.newPlainText(str, str2));
            mainActivity.toast("已复制：" + str);
        } catch (Exception unused) {
            mainActivity.toast("复制失败");
        }
    }

    private static View coreToggleRow(final MainActivity mainActivity, String str, int i, int i2, String str2, final String str3, boolean z, final Runnable runnable) {
        LinearLayout linearLayout = MobileSectionGroup.toggleRow(mainActivity, i, i2, str2, mainActivity.prefs.getBoolean(str3, z), new UiWidgets.BooleanAction() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda18
            @Override // ui.UiWidgets.BooleanAction
            public final void onToggle(boolean z2) {
                NodeRuntimeSettings.lambda$coreToggleRow$8(mainActivity, str3, runnable, z2);
            }
        });
        linearLayout.setTag(str);
        return linearLayout;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$coreToggleRow$8(MainActivity mainActivity, String str, Runnable runnable, boolean z) {
        mainActivity.prefs.edit().putBoolean(str, z).apply();
        if (runnable != null) {
            runnable.run();
        }
    }

    private static View mobileToggleRow(final MainActivity mainActivity, String str, int i, int i2, String str2, final String str3, boolean z, final Runnable runnable) {
        LinearLayout linearLayout = MobileSectionGroup.toggleRow(mainActivity, i, i2, str2, mainActivity.mobilePrefs().getBoolean(str3, z), new UiWidgets.BooleanAction() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda25
            @Override // ui.UiWidgets.BooleanAction
            public final void onToggle(boolean z2) {
                NodeRuntimeSettings.lambda$mobileToggleRow$9(mainActivity, str3, runnable, z2);
            }
        });
        linearLayout.setTag(str);
        return linearLayout;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$mobileToggleRow$9(MainActivity mainActivity, String str, Runnable runnable, boolean z) {
        mainActivity.mobilePrefs().edit().putBoolean(str, z).apply();
        if (runnable != null) {
            runnable.run();
        }
    }

    private static View coreIntRow(final MainActivity mainActivity, String str, int i, int i2, final String str2, final String str3, final String[] strArr, String[] strArr2, final int[] iArr, int i3) {
        String str4;
        int i4 = mainActivity.mobilePrefs().getInt(str3, i3);
        int i5 = 0;
        for (int i6 = 0; i6 < iArr.length; i6++) {
            if (iArr[i6] == i4) {
                i5 = i6;
            }
        }
        if (strArr2 != null && i5 < strArr2.length) {
            str4 = strArr2[i5];
        } else {
            str4 = strArr[i5];
        }
        final int selected = i5;
        LinearLayout navRow = MobileSectionGroup.navRow(mainActivity, i, i2, str2, str4, new Runnable() {
            @Override // java.lang.Runnable
            public final void run() {
                MobileBottomSheet.showPicker(mainActivity, str2, "下次磁力播放生效", strArr, selected, new PlayerBubble.IntAction() {
            @Override
            public final void accept(int i7) {
                NodeRuntimeSettings.lambda$coreIntRow$10(mainActivity, str3, iArr, i7);
                    }
                });
            }
        });
        navRow.setTag(str);
        return navRow;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$coreIntRow$10(MainActivity mainActivity, String str, int[] iArr, int i) {
        mainActivity.mobilePrefs().edit().putInt(str, iArr[i]).apply();
        reloadListPagePreservingScroll(mainActivity);
    }

    private static void reloadListPagePreservingScroll(MainActivity mainActivity) {
        ScrollView findScrollView = findScrollView(mainActivity.root);
        final int scrollY = findScrollView == null ? 0 : findScrollView.getScrollY();
        renderListPage(mainActivity);
        final ScrollView findScrollView2 = findScrollView(mainActivity.root);
        if (findScrollView2 != null) {
            findScrollView2.post(new Runnable() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda3
                @Override // java.lang.Runnable
                public final void run() {
                    findScrollView2.scrollTo(0, scrollY);
                }
            });
        }
    }

    private static ScrollView findScrollView(View view) {
        if (view == null) {
            return null;
        }
        if (view instanceof ScrollView) {
            return (ScrollView) view;
        }
        if (view instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup) view;
            for (int i = 0; i < viewGroup.getChildCount(); i++) {
                ScrollView findScrollView = findScrollView(viewGroup.getChildAt(i));
                if (findScrollView != null) {
                    return findScrollView;
                }
            }
        }
        return null;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static void showMagnetEnginesDialog(MainActivity mainActivity) {
        StringBuilder sb = new StringBuilder();
        for (MagnetSettings.Engine engine : MagnetSettings.engines()) {
            if (sb.length() > 0) {
                sb.append("\n\n");
            }
            sb.append(engine.available ? "● " : "○ ");
            sb.append(engine.name);
            sb.append("\n");
            sb.append(engine.status);
        }
        new AppDialog.Builder(mainActivity).setTitle("磁力引擎").setMessage(sb.toString()).setPositiveButton("知道了", null).show();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void renderListPage(final MainActivity mainActivity) {
        String str;
        MobileTheme.of(mainActivity);
        LinearLayout vertical = TrashUiKit.vertical(mainActivity);
        renderShell(mainActivity, "兼容性环境", vertical);
        if (ComposeSettingsLauncher.tryMountNode(mainActivity, vertical, 0)) {
            return;
        }
        ArrayList arrayList = new ArrayList();
        arrayList.add(MobileSectionGroup.navRow(mainActivity, 98, -7643914, "Node.js 运行环境", nodeStatusShort(mainActivity), new Runnable() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                NodeRuntimeSettings.showNodeDetail(mainActivity);
            }
        }));
        if (PhpRuntimeStore.isInstalled(mainActivity)) {
            str = PhpRuntimeStore.probeInstalled(mainActivity).ok ? "已安装 · 可执行" : "已安装";
        } else {
            str = "未安装";
        }
        arrayList.add(MobileSectionGroup.navRow(mainActivity, 94, -15681151, "PHP 运行环境", str, new Runnable() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                PhpRuntimeSettings.show(mainActivity);
            }
        }));
        vertical.addView(MobileSectionGroup.create(mainActivity, "运行环境", "这些都不随安装包带，用到时在各自的页面里下载安装。", arrayList), sectionLp(mainActivity));
        ArrayList arrayList2 = new ArrayList();
        arrayList2.add(mobileToggleRow(mainActivity, "ms-magnet-wifi", 74, -16745729, "仅 WiFi 下载", Prefs.MAGNET_WIFI_ONLY, false, new Runnable() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                DownloadManager.get(mainActivity).reevaluateWifiPolicy();
            }
        }));
        arrayList2.add(mobileToggleRow(mainActivity, "ms-smart-download", 74, -15681151, "智能下载", Prefs.SMART_DOWNLOAD, false, null));
        arrayList2.add(coreIntRow(mainActivity, "ms-magnet-upload", 45, -680437, "磁力上传限速", Prefs.MAGNET_UPLOAD_LIMIT_KBPS, new String[]{"不限速", "64 KB/s", "128 KB/s · 默认", "256 KB/s", "512 KB/s"}, new String[]{"不限速", "64", "128", "256", "512"}, new int[]{0, 64, 128, 256, 512}, 128));
        LinearLayout navRow = MobileSectionGroup.navRow(mainActivity, 1, -15419226, "Tracker 列表", TrackerList.statusLine(mainActivity.getFilesDir()), new Runnable() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                NodeRuntimeSettings.lambda$renderListPage$16(mainActivity);
            }
        });
        navRow.setTag("ms-magnet-trackers");
        arrayList2.add(navRow);
        LinearLayout navRow2 = MobileSectionGroup.navRow(mainActivity, 45, -7643914, "磁力引擎", "libtorrent（默认）", new Runnable() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda9
            @Override // java.lang.Runnable
            public final void run() {
                NodeRuntimeSettings.showMagnetEnginesDialog(mainActivity);
            }
        });
        navRow2.setTag("ms-magnet-engine");
        arrayList2.add(navRow2);
        vertical.addView(MobileSectionGroup.create(mainActivity, "磁力播放", "仅 WiFi 下载覆盖磁力、手动下载与智能下载预缓存：移动网络下任务排队等待，连上 WiFi 自动开始；智能下载自动缓存下一集，看完自动删除。", arrayList2), sectionLp(mainActivity));
        ArrayList arrayList3 = new ArrayList();
        Objects.requireNonNull(mainActivity);
        arrayList3.add(coreToggleRow(mainActivity, "ms-ext-csp", 49, -680437, "第三方 JAR 扩展源", Prefs.EXPERIMENTAL_CSP, true, new Runnable() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() {
                mainActivity.closeEngines();
            }
        }));
        Objects.requireNonNull(mainActivity);
        arrayList3.add(coreToggleRow(mainActivity, "ms-ext-js", 77, -16745729, "WebView JS 兼容兜底", Prefs.WEBVIEW_JS_FALLBACK, true, new Runnable() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() {
                mainActivity.closeEngines();
            }
        }));
        arrayList3.add(coreToggleRow(mainActivity, "ms-cert-compat", 85, -53931, "源站证书兼容模式", Prefs.SOURCE_CERT_COMPAT, false, new Runnable() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda11
            @Override // java.lang.Runnable
            public final void run() {
                NodeRuntimeSettings.lambda$renderListPage$18(mainActivity);
            }
        }));
        Objects.requireNonNull(mainActivity);
        arrayList3.add(coreToggleRow(mainActivity, "ms-https-only", 85, -53931, "仅允许 HTTPS 插件", Prefs.ONLY_ALLOW_HTTPS_PLUGINS, false, new Runnable() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda10
            @Override // java.lang.Runnable
            public final void run() {
                mainActivity.closeEngines();
            }
        }));
        vertical.addView(MobileSectionGroup.create(mainActivity, "扩展源与插件", "第三方扩展源与插件内核的开关。", arrayList3), sectionLp(mainActivity));
        vertical.addView(MobileSectionGroup.create(mainActivity, "说明", "磁力播放插件、Node.js、PHP 运行环境都很大，不随安装包带；用到时在各自的页面里下载安装一次，之后直接读本机文件。", new ArrayList()), sectionLp(mainActivity));
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$renderListPage$16(MainActivity mainActivity) {
        TrackerList.refreshAsync(mainActivity.getFilesDir());
        mainActivity.toast("正在后台刷新 Tracker 列表…");
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$renderListPage$18(MainActivity mainActivity) {
        OkHttp.get().clear();
        mainActivity.closeEngines();
    }

    private static String nodeStatusShort(MainActivity mainActivity) {
        boolean installed = NodeRuntimeStore.isInstalled(mainActivity)
                || NodeRuntimeStore.bundledRuntimePresent(mainActivity);
        return !installed ? "未安装" : NodeRuntime.isStarted() ? "运行中" : "已安装";
    }

    private static String nodeStatusText(MainActivity mainActivity) {
        if (!downloading) {
            boolean installed = NodeRuntimeStore.isInstalled(mainActivity)
                    || NodeRuntimeStore.bundledRuntimePresent(mainActivity);
            return !installed ? "未安装" : NodeRuntime.isStarted() ? "运行中" : "已安装 · 可执行";
        } else if (totalBytes <= 0) {
            return downloadPhase.isEmpty() ? "下载中…" : downloadPhase;
        } else {
            int min = (int) Math.min(100L, (downloadedBytes * 100) / totalBytes);
            return "下载中 " + min + "%";
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void renderNodeDetail(final MainActivity mainActivity) {
        String str;
        final MobileTheme.Palette of = MobileTheme.of(mainActivity);
        final LinearLayout vertical = TrashUiKit.vertical(mainActivity);
        renderShell(mainActivity, "Node.js 运行环境", vertical);
        activeUrlInput = null;
        pendingUrlText = null;
        activeRefresh = null;
        activeProgressRefresh = null;
        if (ComposeSettingsLauncher.tryMountNode(mainActivity, vertical, 1)) {
            return;
        }
        final LinearLayout vertical2 = TrashUiKit.vertical(mainActivity);
        final LinearLayout vertical3 = TrashUiKit.vertical(mainActivity);
        final LinearLayout vertical4 = TrashUiKit.vertical(mainActivity);
        Runnable runnable = new Runnable() { // from class: NodeRuntimeSettings.2
            @Override // java.lang.Runnable
            public void run() {
                if (UiCompat.isAttached(vertical)) {
                    vertical2.removeAllViews();
                    vertical2.addView(NodeRuntimeSettings.buildStatusSection(mainActivity, of));
                    vertical3.removeAllViews();
                    vertical3.addView(NodeRuntimeSettings.buildInstallSection(mainActivity, of));
                    vertical4.removeAllViews();
                    vertical4.addView(NodeRuntimeSettings.buildRunningSourcesSection(mainActivity, of));
                }
            }
        };
        activeUrlInput = null;
        pendingUrlText = null;
        activeRefresh = runnable;
        vertical.addView(vertical2, new LinearLayout.LayoutParams(-1, -2));
        vertical.addView(MobileSectionGroup.create(mainActivity, "说明", (String) null, paragraphRow(mainActivity, of, "猫源（地址常是 …/index.js.md5）和 drpy-node (DS) 本地包都是用 Node.js 写的，要在本机的 Node.js 里运行。Node.js 有 55 MB 左右，没有放进安装包：需要时在这里装一次。装好后猫源到“资源 > 添加”里填地址；drpy-node 本地包在“资源 > 添加 > ZIP 本地包”里导入压缩包。")), sectionLp(mainActivity));
        vertical.addView(vertical3, new LinearLayout.LayoutParams(-1, -2));
        vertical.addView(vertical4, new LinearLayout.LayoutParams(-1, -2));
        if (NodeRuntimeStore.isInstalled(mainActivity)) {
            ArrayList arrayList = new ArrayList();
            arrayList.add(MobileSectionGroup.actionRow(mainActivity, 19, of.danger, "删除运行环境", null, of.danger, new Runnable() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda21
                @Override // java.lang.Runnable
                public final void run() {
                    NodeRuntimeSettings.confirmDelete(mainActivity);
                }
            }));
            if (NodeRuntime.isStarted()) {
                str = "Node.js 正在运行：删除后请重启应用，运行中的猫源服务将在重启后停止。";
            } else {
                str = "删除后猫源与 drpy-node 本地包无法运行，可随时重新下载安装。";
            }
            vertical.addView(MobileSectionGroup.create(mainActivity, "删除", str, arrayList), sectionLp(mainActivity));
        }
        runnable.run();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static LinearLayout buildStatusSection(MainActivity mainActivity, MobileTheme.Palette palette) {
        String str;
        String str2;
        String str3;
        int i;
        String str4;
        ArrayList arrayList = new ArrayList();
        boolean isInstalled = NodeRuntimeStore.isInstalled(mainActivity);
        String primaryAbi = NodeRuntimeStore.primaryAbi();
        long installedBytes = isInstalled ? NodeRuntimeStore.installedBytes(mainActivity, primaryAbi) : -1L;
        arrayList.add(infoRow(mainActivity, palette, "已装版本", isInstalled ? "Node.js 18.20.4" : "未安装"));
        if (primaryAbi == null) {
            primaryAbi = "未知";
        }
        arrayList.add(infoRow(mainActivity, palette, "架构", primaryAbi));
        if (isInstalled) {
            str = NodeRuntimeStore.describeSize(installedBytes);
        } else {
            str = "压缩包约 " + NodeRuntimeStore.describeSize(NodeRuntimeDownloader.ARCHIVE_BYTES);
        }
        arrayList.add(infoRow(mainActivity, palette, "大小", str));
        LinearLayout row = TrashUiKit.row(mainActivity);
        row.setGravity(16);
        row.setPadding(TrashUiKit.dp(mainActivity, 14.0f), TrashUiKit.dp(mainActivity, 11.0f), TrashUiKit.dp(mainActivity, 14.0f), TrashUiKit.dp(mainActivity, 11.0f));
        row.addView(TrashUiKit.text(mainActivity, "状态", 14.0f, palette.textSecondary), new LinearLayout.LayoutParams(-2, -2));
        TextView text = TrashUiKit.text(mainActivity, nodeStatusText(mainActivity), 14.0f, palette.textPrimary);
        text.setGravity(5);
        text.setSingleLine(true);
        text.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, -2, 1.0f);
        layoutParams.leftMargin = TrashUiKit.dp(mainActivity, 12.0f);
        row.addView(text, layoutParams);
        activeStatusValue = text;
        arrayList.add(row);
        if (downloading) {
            LinearLayout vertical = TrashUiKit.vertical(mainActivity);
            vertical.setPadding(TrashUiKit.dp(mainActivity, 14.0f), TrashUiKit.dp(mainActivity, 4.0f), TrashUiKit.dp(mainActivity, 14.0f), TrashUiKit.dp(mainActivity, 12.0f));
            ProgressBar progressBar = new ProgressBar(mainActivity, null, 16842872);
            progressBar.setMax(100);
            if (totalBytes > 0) {
                str3 = "状态";
                i = (int) Math.min(100L, (downloadedBytes * 100) / totalBytes);
            } else {
                str3 = "状态";
                i = 0;
            }
            progressBar.setProgress(i);
            vertical.addView(progressBar, new LinearLayout.LayoutParams(-1, TrashUiKit.dp(mainActivity, 6.0f)));
            if (totalBytes > 0) {
                str4 = NodeRuntimeStore.describeSize(downloadedBytes) + " / " + NodeRuntimeStore.describeSize(totalBytes);
            } else {
                str4 = downloadPhase;
            }
            TextView text2 = TrashUiKit.text(mainActivity, str4, 12.0f, palette.textSecondary);
            text2.setPadding(0, TrashUiKit.dp(mainActivity, 6.0f), 0, 0);
            vertical.addView(text2);
            activeProgress = progressBar;
            activeProgressText = text2;
            arrayList.add(vertical);
            str2 = null;
        } else {
            str2 = null;
            str3 = "状态";
            activeProgress = null;
            activeProgressText = null;
            activeStatusValue = null;
        }
        return MobileSectionGroup.create(mainActivity, str3, (isInstalled && NodeRuntime.isStarted()) ? "Node.js 正在运行。删除或重新安装后请重启应用，正在运行的服务不会自动切换到新版本。" : str2, arrayList);
    }

    private static EditText createUrlInput(final MainActivity mainActivity, MobileTheme.Palette palette, String str) {
        EditText editText = new EditText(mainActivity);
        editText.setSingleLine(true);
        editText.setInputType(17);
        editText.setTextSize(12.5f);
        editText.setTextColor(palette.textPrimary);
        editText.setHintTextColor(palette.textTertiary);
        editText.setHint(str);
        String str2 = pendingUrlText;
        if (str2 != null) {
            str = str2;
        }
        editText.setText(str);
        editText.setSelection(editText.getText().length());
        editText.setPadding(TrashUiKit.dp(mainActivity, 10.0f), TrashUiKit.dp(mainActivity, 8.0f), TrashUiKit.dp(mainActivity, 10.0f), TrashUiKit.dp(mainActivity, 8.0f));
        editText.setBackground(MobileTheme.subtleBg(mainActivity, 12.0f));
        editText.addTextChangedListener(new TextWatcher() { // from class: NodeRuntimeSettings.3
            @Override // android.text.TextWatcher
            public void beforeTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void onTextChanged(CharSequence charSequence, int i, int i2, int i3) {
            }

            @Override // android.text.TextWatcher
            public void afterTextChanged(Editable editable) {
                String unused = NodeRuntimeSettings.pendingUrlText = editable.toString();
            }
        });
        editText.setOnFocusChangeListener(new View.OnFocusChangeListener() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda20
            @Override // android.view.View.OnFocusChangeListener
            public final void onFocusChange(View view, boolean z) {
                NodeRuntimeSettings.lambda$createUrlInput$20(mainActivity, view, z);
            }
        });
        activeUrlInput = editText;
        return editText;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$createUrlInput$20(MainActivity mainActivity, View view, boolean z) {
        if (z) {
            return;
        }
        commitUrlInput(mainActivity, false);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static LinearLayout buildInstallSection(final MainActivity mainActivity, MobileTheme.Palette palette) {
        ArrayList arrayList = new ArrayList();
        String downloadUrl = NodeRuntimeDownloader.downloadUrl(mainActivity);
        LinearLayout row = TrashUiKit.row(mainActivity);
        row.setGravity(16);
        row.setPadding(TrashUiKit.dp(mainActivity, 14.0f), TrashUiKit.dp(mainActivity, 12.0f), TrashUiKit.dp(mainActivity, 14.0f), TrashUiKit.dp(mainActivity, 12.0f));
        TextView text = TrashUiKit.text(mainActivity, "下载地址", 15.0f, palette.textPrimary);
        text.setPadding(0, 0, TrashUiKit.dp(mainActivity, 10.0f), 0);
        row.addView(text, new LinearLayout.LayoutParams(-2, -2));
        final EditText createUrlInput = createUrlInput(mainActivity, palette, downloadUrl);
        row.addView(createUrlInput, new LinearLayout.LayoutParams(0, -2, 1.0f));
        TextView text2 = TrashUiKit.text(mainActivity, "粘贴", 13.0f, palette.accent);
        text2.setTypeface(null, 1);
        text2.setPadding(TrashUiKit.dp(mainActivity, 10.0f), TrashUiKit.dp(mainActivity, 5.0f), TrashUiKit.dp(mainActivity, 10.0f), TrashUiKit.dp(mainActivity, 5.0f));
        text2.setBackground(MobileTheme.subtleBg(mainActivity, 999.0f));
        MobileMotion.bindPress(text2, 0.94f);
        text2.setOnClickListener(new View.OnClickListener() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                NodeRuntimeSettings.pasteInto(mainActivity, createUrlInput);
            }
        });
        row.addView(text2, new LinearLayout.LayoutParams(-2, -2));
        MobileSectionGroup.bindPressHighlight(row, palette.bgPressed);
        arrayList.add(row);
        arrayList.add(MobileSectionGroup.actionRow(mainActivity, 74, -15681151, downloading ? "正在下载…" : "下载并安装", null, downloading ? palette.textSecondary : palette.accent, new Runnable() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                NodeRuntimeSettings.startDownload(mainActivity);
            }
        }));
        arrayList.add(MobileSectionGroup.navRow(mainActivity, 75, -16745729, "从文件安装", "nodejs-mobile-v18.20.4-android.zip / libnode.so", new Runnable() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda2
            @Override // java.lang.Runnable
            public final void run() {
                NodeRuntimeSettings.pickRuntimeFile(mainActivity);
            }
        }));
        return MobileSectionGroup.create(mainActivity, "安装", (String) null, arrayList);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void startDownload(final MainActivity mainActivity) {
        if (downloading) {
            mainActivity.toast("正在下载，请稍候…");
            return;
        }
        String currentDownloadUrl = currentDownloadUrl(mainActivity);
        if (currentDownloadUrl == null) {
            mainActivity.toast("下载地址须以 http:// 或 https:// 开头");
            return;
        }
        downloading = true;
        downloadedBytes = 0L;
        totalBytes = -1L;
        downloadPhase = "正在下载…";
        mainActivity.toast("开始下载 Node.js（约 55 MB）…");
        refreshActive();
        NodeRuntimeDownloader.downloadAndInstall(mainActivity, currentDownloadUrl, new NodeRuntimeDownloader.Listener() { // from class: NodeRuntimeSettings.4
            @Override // NodeRuntimeDownloader.Listener
            public void onProgress(long j, long j2) {
                long unused = NodeRuntimeSettings.downloadedBytes = j;
                long unused2 = NodeRuntimeSettings.totalBytes = j2;
                ProgressBar progressBar = NodeRuntimeSettings.activeProgress;
                TextView textView = NodeRuntimeSettings.activeProgressText;
                TextView textView2 = NodeRuntimeSettings.activeStatusValue;
                if (progressBar != null && j2 > 0) {
                    progressBar.setProgress((int) Math.min(100L, (j * 100) / j2));
                }
                if (textView != null && j2 > 0) {
                    textView.setText(NodeRuntimeStore.describeSize(j) + " / " + NodeRuntimeStore.describeSize(j2));
                }
                if (textView2 != null && j2 > 0) {
                    textView2.setText("下载中 " + ((int) Math.min(100L, (j * 100) / j2)) + "%");
                }
                Runnable runnable = NodeRuntimeSettings.activeProgressRefresh;
                if (runnable != null) {
                    runnable.run();
                }
            }

            @Override // NodeRuntimeDownloader.Listener
            public void onState(String str) {
                String unused = NodeRuntimeSettings.downloadPhase = str;
                NodeRuntimeSettings.refreshActive();
            }

            @Override // NodeRuntimeDownloader.Listener
            public void onDone(NodeRuntimeDownloader.Result result) {
                String str;
                boolean unused = NodeRuntimeSettings.downloading = false;
                String unused2 = NodeRuntimeSettings.downloadPhase = "";
                long unused3 = NodeRuntimeSettings.downloadedBytes = 0L;
                long unused4 = NodeRuntimeSettings.totalBytes = -1L;
                if (result.ok) {
                    MainActivity mainActivity2 = mainActivity;
                    StringBuilder sb = new StringBuilder("Node.js 已安装（");
                    sb.append(result.abi);
                    sb.append("，");
                    sb.append(NodeRuntimeStore.describeSize(result.installedBytes));
                    sb.append("）");
                    if (result.needsRestart) {
                        str = "：Node.js 正在运行，请重启应用后使用新版本";
                    } else {
                        str = "，现在可以导入猫源了";
                    }
                    sb.append(str);
                    mainActivity2.toast(sb.toString());
                } else {
                    mainActivity.toast("Node.js 下载失败"
                            + (result.error == null || result.error.isEmpty() ? "" : "：" + result.error));
                }
                NodeRuntimeSettings.refreshActive();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void pickRuntimeFile(MainActivity mainActivity) {
        if (downloading) {
            mainActivity.toast("正在下载，请稍候…");
            return;
        }
        try {
            Intent intent = new Intent("android.intent.action.GET_CONTENT");
            intent.setType("*/*");
            intent.addCategory("android.intent.category.OPENABLE");
            mainActivity.startActivityForResult(Intent.createChooser(intent, "选择 nodejs-mobile-v18.20.4-android.zip 或 libnode.so"), PICK_NODE_RUNTIME_ZIP);
        } catch (Exception unused) {
            mainActivity.toast("当前设备没有系统文件选择器，请改用链接下载");
        }
    }

    private static void commitUrlInput(MainActivity mainActivity, boolean z) {
        EditText editText = activeUrlInput;
        if (editText == null) {
            return;
        }
        String obj = editText.getText().toString();
        String resolveDownloadUrl = NodeRuntimeDownloader.resolveDownloadUrl(obj);
        if (resolveDownloadUrl == null) {
            editText.setError("地址须以 http:// 或 https:// 开头");
            return;
        }
        boolean isEmpty = obj.trim().isEmpty();
        if (resolveDownloadUrl.equals(NodeRuntimeDownloader.ARCHIVE_URL)) {
            resolveDownloadUrl = "";
        }
        NodeRuntimeDownloader.setDownloadUrl(mainActivity, resolveDownloadUrl);
        if (isEmpty) {
            editText.setText(NodeRuntimeDownloader.ARCHIVE_URL);
            editText.setSelection(editText.getText().length());
            if (!z) {
                mainActivity.toast("已恢复官方下载地址");
            }
        }
        pendingUrlText = null;
    }

    private static String currentDownloadUrl(MainActivity mainActivity) {
        EditText editText = activeUrlInput;
        if (editText == null) {
            return NodeRuntimeDownloader.downloadUrl(mainActivity);
        }
        commitUrlInput(mainActivity, true);
        return NodeRuntimeDownloader.resolveDownloadUrl(editText.getText().toString());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void confirmDelete(final MainActivity mainActivity) {
        String str;
        if (NodeRuntime.isStarted()) {
            str = "Node.js 正在运行，删除后请重启应用，运行中的猫源服务将在重启后停止。";
        } else {
            str = "";
        }
        MobileBottomSheet.showConfirm(mainActivity, "删除运行环境？", "将删除本机已下载的 Node.js 运行环境。之后猫源与 drpy-node 本地包无法运行，可随时重新下载安装。".concat(str), "删除", true, new Runnable() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda19
            @Override // java.lang.Runnable
            public final void run() {
                NodeRuntimeSettings.lambda$confirmDelete$24(mainActivity);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$confirmDelete$24(final MainActivity mainActivity) {
        mainActivity.toast("正在删除运行环境…");
        NodeRuntimeDownloader.deleteRuntime(mainActivity, new NodeRuntimeDownloader.Listener() { // from class: NodeRuntimeSettings.5
            @Override // NodeRuntimeDownloader.Listener
            public void onProgress(long j, long j2) {
            }

            @Override // NodeRuntimeDownloader.Listener
            public void onState(String str) {
            }

            @Override // NodeRuntimeDownloader.Listener
            public void onDone(NodeRuntimeDownloader.Result result) {
                if (result.ok) {
                    mainActivity.toast("已删除 Node.js 运行环境".concat(result.needsRestart ? "，请重启应用" : ""));
                } else {
                    mainActivity.toast(result.error == null ? "删除失败" : result.error);
                }
                NodeRuntimeSettings.refreshActive();
            }
        });
    }

    private static List<Cms.Site> installedCatSources(MainActivity mainActivity) {
        String host;
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        if (mainActivity.config != null && mainActivity.config.sites != null) {
            for (Cms.Site site : mainActivity.config.sites) {
                if (site != null && site.api != null && site.api.startsWith("catpaw://") && (host = Uri.parse(site.api).getHost()) != null && !host.isEmpty() && !linkedHashMap.containsKey(host)) {
                    linkedHashMap.put(host, site);
                }
            }
        }
        return new ArrayList(linkedHashMap.values());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static LinearLayout buildRunningSourcesSection(final MainActivity mainActivity, MobileTheme.Palette palette) {
        List<Cms.Site> installedCatSources = installedCatSources(mainActivity);
        ArrayList arrayList = new ArrayList();
        if (installedCatSources.isEmpty()) {
            arrayList.add(paragraphRow(mainActivity, palette, "暂无已安装的猫源。装好 Node.js 后，到“资源 > 添加”里填 index.js.md5 地址导入猫源。"));
        } else if (!NodeRuntimeStore.isInstalled(mainActivity)) {
            for (Cms.Site site : installedCatSources) {
                arrayList.add(buildSourceRow(mainActivity, palette, site, "未运行（Node.js 未安装）"));
            }
        } else {
            boolean isStarted = NodeRuntime.isStarted();
            for (final Cms.Site site2 : installedCatSources) {
                LinearLayout buildSourceRow = buildSourceRow(mainActivity, palette, site2, isStarted ? "正在探测…" : "未运行，点开启动");
                final TextView findAddressView = findAddressView(buildSourceRow);
                arrayList.add(buildSourceRow);
                if (isStarted) {
                    mainActivity.worker.execute(new Runnable() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda27
                        @Override // java.lang.Runnable
                        public final void run() {
                            NodeRuntimeSettings.lambda$buildRunningSourcesSection$27(mainActivity, site2, findAddressView);
                        }
                    });
                }
            }
        }
        return MobileSectionGroup.create(mainActivity, "正在运行的猫源", "猫源自带一个配置网页，网盘 Cookie、站点开关都在那里设置；点一下打开配置页，长按复制地址。配置页只绑本机回环地址，端口每次启动都不一样，地址以这里探测到的为准。", arrayList);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$buildRunningSourcesSection$27(MainActivity mainActivity, Cms.Site site, final TextView textView) {
        try {
            final String str = new CatPawHost(mainActivity).settings(site.api);
            mainActivity.ui.post(new Runnable() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda23
                @Override // java.lang.Runnable
                public final void run() {
                    NodeRuntimeSettings.lambda$buildRunningSourcesSection$25(textView, str);
                }
            });
        } catch (Exception unused) {
            mainActivity.ui.post(new Runnable() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda24
                @Override // java.lang.Runnable
                public final void run() {
                    NodeRuntimeSettings.lambda$buildRunningSourcesSection$26(textView);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$buildRunningSourcesSection$25(TextView textView, String str) {
        if (textView == null || !UiCompat.isAttached(textView)) {
            return;
        }
        textView.setText(str);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$buildRunningSourcesSection$26(TextView textView) {
        if (textView == null || !UiCompat.isAttached(textView)) {
            return;
        }
        textView.setText("配置页暂时打不开");
    }

    private static LinearLayout buildSourceRow(final MainActivity mainActivity, MobileTheme.Palette palette, final Cms.Site site, String str) {
        LinearLayout row = TrashUiKit.row(mainActivity);
        row.setGravity(16);
        row.setPadding(TrashUiKit.dp(mainActivity, 14.0f), TrashUiKit.dp(mainActivity, 12.0f), TrashUiKit.dp(mainActivity, 14.0f), TrashUiKit.dp(mainActivity, 12.0f));
        row.addView(MobileIcons.badge(mainActivity, 98, -7643914, 28, 15), new LinearLayout.LayoutParams(TrashUiKit.dp(mainActivity, 28.0f), TrashUiKit.dp(mainActivity, 28.0f)));
        LinearLayout vertical = TrashUiKit.vertical(mainActivity);
        vertical.setPadding(TrashUiKit.dp(mainActivity, 12.0f), 0, TrashUiKit.dp(mainActivity, 8.0f), 0);
        TextView text = TrashUiKit.text(mainActivity, site.name == null ? "猫源" : site.name, 15.0f, palette.textPrimary);
        text.setSingleLine(true);
        text.setEllipsize(TextUtils.TruncateAt.END);
        vertical.addView(text);
        final TextView text2 = TrashUiKit.text(mainActivity, str, 12.0f, palette.textSecondary);
        text2.setSingleLine(true);
        text2.setEllipsize(TextUtils.TruncateAt.END);
        text2.setTag("node-runtime-source-address");
        vertical.addView(text2);
        row.addView(vertical, new LinearLayout.LayoutParams(0, -2, 1.0f));
        MobileSectionGroup.bindPressHighlight(row, palette.bgPressed);
        row.setOnClickListener(new View.OnClickListener() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda12
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                CatPawSettings.open(mainActivity, site);
            }
        });
        row.setOnLongClickListener(new View.OnLongClickListener() { // from class: NodeRuntimeSettings$$ExternalSyntheticLambda13
            @Override // android.view.View.OnLongClickListener
            public final boolean onLongClick(View view) {
                return NodeRuntimeSettings.lambda$buildSourceRow$29(text2, mainActivity, view);
            }
        });
        return row;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ boolean lambda$buildSourceRow$29(TextView textView, MainActivity mainActivity, View view) {
        String charSequence = textView.getText().toString();
        if (charSequence.startsWith("http://127.0.0.1:")) {
            copyText(mainActivity, "配置页地址", charSequence);
            return true;
        }
        mainActivity.toast("配置页地址需先启动服务");
        return true;
    }

    private static TextView findAddressView(View view) {
        TextView findAddressView;
        if (view instanceof ViewGroup) {
            ViewGroup viewGroup = (ViewGroup) view;
            for (int i = 0; i < viewGroup.getChildCount(); i++) {
                View childAt = viewGroup.getChildAt(i);
                if ((childAt instanceof TextView) && "node-runtime-source-address".equals(childAt.getTag())) {
                    return (TextView) childAt;
                }
                if ((childAt instanceof ViewGroup) && (findAddressView = findAddressView(childAt)) != null) {
                    return findAddressView;
                }
            }
            return null;
        }
        return null;
    }
}
