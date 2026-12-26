// Copyright (C) 2026 Pilipala
// SPDX-License-Identifier: GPL-3.0-only
package yysj.ooook.cn;

import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * iOS Software Update (`通用 -> 软件更新`) inspired update center for Android Mobile and Android TV.
 * Prioritizes the mirror station for both metadata feeds and APK packages with automatic GitHub
 * fallback and SHA-256 + signature verification before installation.
 */
final class UpdateScreen {
    static final int INSTALL = 1401;
    final MainActivity a;
    final UpdateManager updates;
    TextView status;
    private TextView heroVersionTitle;
    private TextView heroMetaSubtitle;
    private TextView notesHeading;
    private TextView notesBody;
    private View progressWrap;
    private View progressFill;
    private TextView progressPercentView;
    private Button primaryBtn;
    private Button secondaryActionBtn;
    private TextView modeValueView;

    UpdateScreen(MainActivity host) {
        a = host;
        updates = UpdateManager.get(a);
    }

    private GradientDrawable cardSurface(
            int topColor, int bottomColor, float radiusDp, int stroke) {
        GradientDrawable d =
                new GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM, new int[] {topColor, bottomColor});
        d.setCornerRadius(a.dp(radiusDp));
        if (stroke != 0) {
            d.setStroke(Math.max(1, a.dp(0.8f)), stroke);
        }
        return d;
    }

    void show() {
        // 影音视界：不提供任何 APP 升级/更新界面。此方法保留仅为兼容编译，
        // 所有入口均已移除，调用时直接返回主界面，不渲染任何升级内容。
        a.renderPage("", "");
    }
    void refresh() {
        String installedVer = UpdateManager.installedVersion(a);
        boolean tv = a.isTvDevice();
        MobileTheme.Palette p = tv ? null : MobileTheme.of(a);
        String platformLabel = tv ? "Android TV 端" : "Android 手机端";
        UpdateManager.Release rel = updates.available;

        if (status != null) {
            status.setText(
                    "当前版本 "
                            + installedVer
                            + " · 正式版\n"
                            + updates.message
                            + (updates.percent >= 0 ? " · " + updates.percent + "%" : "")
                            + "\n"
                            + modeName(updates.mode()));
            if (updates.ready() || (rel == null && !updates.busy)) {
                status.setTextColor(tv ? 0xff34d399 : p.success);
            } else if (updates.busy) {
                status.setTextColor(tv ? 0xff5ac8fa : p.accent);
            } else {
                status.setTextColor(tv ? 0xfffbbf24 : p.warning);
            }
        }

        if (heroVersionTitle != null) {
            if (rel != null) {
                heroVersionTitle.setText("Marco Movie " + rel.version);
            } else {
                heroVersionTitle.setText("Marco Movie " + installedVer);
            }
        }

        if (heroMetaSubtitle != null) {
            if (rel != null && rel.size > 0) {
                String sizeMb = String.format(Locale.US, "%.1f MB", rel.size / (1024f * 1024f));
                heroMetaSubtitle.setText(platformLabel + " · 新版本可用 · " + sizeMb);
            } else {
                heroMetaSubtitle.setText(platformLabel + " · 已安装当前版本 " + installedVer);
            }
        }

        if (progressWrap != null && progressFill != null && progressPercentView != null) {
            if (updates.busy && updates.percent >= 0) {
                progressWrap.setVisibility(View.VISIBLE);
                int pct = Math.max(0, Math.min(100, updates.percent));
                progressPercentView.setText(pct + "%");
                View parent = (View) progressFill.getParent();
                int totalW =
                        parent != null && parent.getWidth() > 0
                                ? parent.getWidth()
                                : (a.windowWidth() - a.dp(80));
                FrameLayout.LayoutParams lp =
                        (FrameLayout.LayoutParams) progressFill.getLayoutParams();
                lp.width = Math.max(a.dp(8), Math.round(totalW * (pct / 100f)));
                progressFill.setLayoutParams(lp);
            } else {
                progressWrap.setVisibility(View.GONE);
            }
        }

        if (notesHeading != null && notesBody != null) {
            if (rel != null && rel.notes != null && !rel.notes.trim().isEmpty()) {
                notesHeading.setText("版本 " + rel.version + " 更新摘要");
                notesBody.setText(buildStyledNotes(rel.notes, tv, p));
            } else {
                notesHeading.setText("版本特性与安全保障");
                notesBody.setText(
                        "• 镜像站优先加速：检查更新与下载 APK 均优先拉取镜像站资源，异常时自动切换 GitHub\n"
                                + "• 平台独立演进：手机端与电视端按各自平台节奏独立发布版本号\n"
                                + "• 完整性与签名保护：安装前严格校验 SHA-256 与应用签名，覆盖升级保留全部片源配置与历史记录");
            }
        }

        if (primaryBtn != null && secondaryActionBtn != null) {
            if (updates.busy) {
                primaryBtn.setText("正在处理… 取消任务");
                secondaryActionBtn.setVisibility(View.GONE);
            } else if (updates.ready() && rel != null) {
                primaryBtn.setText("现在安装 " + rel.version);
                secondaryActionBtn.setText("重新检查");
                secondaryActionBtn.setVisibility(View.VISIBLE);
            } else if (rel != null) {
                primaryBtn.setText("下载并更新 (" + rel.version + ")");
                secondaryActionBtn.setText("重新检查");
                secondaryActionBtn.setVisibility(View.VISIBLE);
            } else {
                primaryBtn.setText("检查软件更新");
                secondaryActionBtn.setVisibility(View.GONE);
            }
        }

        if (modeValueView != null) {
            modeValueView.setText(
                    tv ? (modeName(updates.mode()) + "  ›") : modeName(updates.mode()));
        }
    }

    static CharSequence buildStyledNotes(String rawNotes) {
        return buildStyledNotes(rawNotes, true, null);
    }

    static CharSequence buildStyledNotes(String rawNotes, boolean tv, MobileTheme.Palette p) {
        int overviewColor = tv || p == null ? 0xffe5e7eb : p.textPrimary;
        int mutedColor = tv || p == null ? 0xff9ca3af : p.textSecondary;
        int headerColor = tv || p == null ? 0xff5ac8fa : p.accent;
        int strongColor = tv || p == null ? MainActivity.WHITE : p.textPrimary;
        ReleaseNotesFormatter.Summary summary = ReleaseNotesFormatter.summarize(rawNotes);
        if (summary.sections.isEmpty()) {
            return summary.overview.isEmpty() ? rawNotes.trim() : summary.overview;
        }
        SpannableStringBuilder sb = new SpannableStringBuilder();
        if (!summary.overview.isEmpty()) {
            int start = sb.length();
            sb.append(summary.overview);
            sb.setSpan(
                    new ForegroundColorSpan(overviewColor),
                    start,
                    sb.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.append("\n\n");
        } else if (summary.totalItems >= 2) {
            int start = sb.length();
            sb.append("共整理 ").append(String.valueOf(summary.totalItems)).append(" 项重点升级改进");
            sb.setSpan(
                    new ForegroundColorSpan(mutedColor),
                    start,
                    sb.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.append("\n\n");
        }
        boolean showHeaders = summary.sections.size() > 1 || summary.totalItems >= 3;
        for (int i = 0; i < summary.sections.size(); i++) {
            ReleaseNotesFormatter.Section sec = summary.sections.get(i);
            if (showHeaders) {
                int hStart = sb.length();
                sb.append("▎ ").append(sec.title);
                sb.setSpan(
                        new StyleSpan(Typeface.BOLD),
                        hStart,
                        sb.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                sb.setSpan(
                        new ForegroundColorSpan(headerColor),
                        hStart,
                        sb.length(),
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                sb.append("\n");
            }
            for (String item : sec.items) {
                sb.append("• ");
                int colon = item.indexOf('：');
                if (colon > 0 && colon <= 24) {
                    int bStart = sb.length();
                    sb.append(item.substring(0, colon + 1));
                    sb.setSpan(
                            new StyleSpan(Typeface.BOLD),
                            bStart,
                            sb.length(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    sb.setSpan(
                            new ForegroundColorSpan(strongColor),
                            bStart,
                            sb.length(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    sb.append(item.substring(colon + 1));
                } else {
                    sb.append(item);
                }
                sb.append("\n");
            }
            if (i + 1 < summary.sections.size()) {
                sb.append("\n");
            }
        }
        while (sb.length() > 0 && sb.charAt(sb.length() - 1) == '\n') {
            sb.delete(sb.length() - 1, sb.length());
        }
        return sb;
    }

    static String modeName(String mode) {
        return "off".equals(mode) ? "仅手动检查" : "download".equals(mode) ? "自动下载后提醒" : "自动检查并提醒";
    }

    void mode() {
        String[] modes = {"notify", "download", "off"};
        new AppDialog.Builder(a)
                .setTitle("更新方式")
                .setMessage("自动检查至少间隔六小时，仅在应用首页运行时发起。播放过程中不弹出更新窗口；安装始终由你确认。")
                .setSingleChoiceItems(
                        new String[] {"自动检查并提醒", "自动下载后提醒", "仅手动检查"},
                        java.util.Arrays.asList(modes).indexOf(updates.mode()),
                        (d, n) -> {
                            updates.setMode(modes[n]);
                            refresh();
                        })
                .setNegativeButton("返回", null)
                .show();
    }

    static final String XIAOMI_TV_SECURITY_ACTION = "com.xiaomi.mitv.settings.SECURITY_SETTINGS";

    static boolean canRequestPackageInstallsCompat(Context c) {
        if (Build.VERSION.SDK_INT < 26) return true;
        if (c == null || c.getPackageManager() == null) return false;
        try {
            return c.getPackageManager().canRequestPackageInstalls();
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    /**
     * Pure-JVM fallback order for opening unknown-app installation settings across Android phones,
     * standard Android TV, and OEM TVs (such as Xiaomi HyperOS TV / MiTV) that strip AOSP's
     * per-app {@code ACTION_MANAGE_UNKNOWN_APP_SOURCES} activity.
     */
    static List<String> unknownSourcesSettingsActionOrder(boolean tvDevice) {
        List<String> actions = new ArrayList<String>();
        actions.add(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES + "|package");
        actions.add(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
        if (tvDevice) {
            actions.add(XIAOMI_TV_SECURITY_ACTION);
        }
        actions.add(Settings.ACTION_SECURITY_SETTINGS);
        actions.add(Settings.ACTION_APPLICATION_DETAILS_SETTINGS + "|package");
        actions.add(Settings.ACTION_SETTINGS);
        return actions;
    }

    static List<Intent> unknownSourcesSettingsFallbacks(String packageName, boolean tvDevice) {
        String pkg = packageName == null ? "" : packageName.trim();
        Uri pkgUri = pkg.isEmpty() ? null : Uri.parse("package:" + pkg);
        List<Intent> out = new ArrayList<Intent>();
        if (pkgUri != null) {
            out.add(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, pkgUri));
        }
        out.add(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES));
        if (tvDevice) {
            out.add(new Intent(XIAOMI_TV_SECURITY_ACTION));
        }
        out.add(new Intent(Settings.ACTION_SECURITY_SETTINGS));
        if (pkgUri != null) {
            out.add(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri));
        }
        out.add(new Intent(Settings.ACTION_SETTINGS));
        return out;
    }

    static boolean hasUnknownSourcesSettingsActivity(PackageManager pm, String packageName) {
        if (pm == null) return false;
        String pkg = packageName == null ? "" : packageName.trim();
        if (!pkg.isEmpty()) {
            Intent withPkg =
                    new Intent(
                            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            Uri.parse("package:" + pkg));
            if (pm.resolveActivity(withPkg, 0) != null) return true;
        }
        Intent generic = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
        return pm.resolveActivity(generic, 0) != null;
    }

    /**
     * Pure-JVM installer action order: API 29+ prioritizes {@code ACTION_VIEW} (since {@code
     * ACTION_INSTALL_PACKAGE} is deprecated on Android 10+ and blocked on some HyperOS/Android 12+
     * TVs), while API 23-28 retains {@code ACTION_INSTALL_PACKAGE} first with {@code ACTION_VIEW}
     * fallback.
     */
    static List<String> installActionOrder(int sdkInt) {
        List<String> order = new ArrayList<String>();
        if (sdkInt >= 29) {
            order.add(Intent.ACTION_VIEW);
            order.add(Intent.ACTION_INSTALL_PACKAGE);
        } else {
            order.add(Intent.ACTION_INSTALL_PACKAGE);
            order.add(Intent.ACTION_VIEW);
        }
        return order;
    }

    static String exportApkFileName(String version, boolean tvDevice) {
        String cleanVer = version == null ? "" : version.replaceAll("[^0-9A-Za-z._-]", "");
        while (cleanVer.contains("..")) {
            cleanVer = cleanVer.replace("..", "");
        }
        while (cleanVer.startsWith(".") || cleanVer.startsWith("-")) {
            cleanVer = cleanVer.substring(1);
        }
        while (cleanVer.endsWith(".") || cleanVer.endsWith("-")) {
            cleanVer = cleanVer.substring(0, cleanVer.length() - 1);
        }
        if (cleanVer.isEmpty()) cleanVer = "update";
        return "MarcoMovie-" + cleanVer + (tvDevice ? "-android-tv.apk" : "-android-mobile.apk");
    }

    private boolean openUnknownSourcesSettings() {
        List<Intent> candidates =
                unknownSourcesSettingsFallbacks(a.getPackageName(), a.isTvDevice());
        for (Intent intent : candidates) {
            try {
                if (a.getPackageManager().resolveActivity(intent, 0) == null) continue;
                a.startActivity(intent);
                return true;
            } catch (RuntimeException ignored) {
            }
        }
        for (Intent intent : candidates) {
            try {
                a.startActivity(intent);
                return true;
            } catch (RuntimeException ignored) {
            }
        }
        return false;
    }

    void install() {
        if (updates.busy) {
            a.toast("请等待当前任务完成");
            return;
        }
        if (!updates.ready()) {
            a.toast("请先下载并校验新版");
            return;
        }
        boolean tv = a.isTvDevice();
        String deviceName = tv ? "电视" : "手机";
        if (!canRequestPackageInstallsCompat(a)) {
            boolean hasPerAppSettings =
                    hasUnknownSourcesSettingsActivity(a.getPackageManager(), a.getPackageName());
            if (!tv) {
                if (hasPerAppSettings) {
                    MobileBottomSheet.showConfirm(
                            a,
                            "允许安装更新",
                            "手机需要允许 Marco Movie 安装应用。打开系统授权后返回本页再次点击安装。",
                            "打开授权页面",
                            false,
                            () -> {
                                if (!openUnknownSourcesSettings()) {
                                    a.notice(
                                            "当前设备未提供授权页面，请前往系统设置开启允许安装未知来源应用，或保存到「下载 (Download)」目录点击安装。");
                                }
                            });
                } else {
                    MobileBottomSheet.showConfirm(
                            a,
                            "安装 " + updates.available.version,
                            "系统未提供应用内授权页，可先尝试直接安装或将安装包保存到本机「下载 (Download)」目录安装。",
                            "直接尝试安装",
                            false,
                            this::prepareInstall);
                }
                return;
            }
            if (hasPerAppSettings) {
                new AppDialog.Builder(a)
                        .setTitle("允许安装更新")
                        .setMessage(
                                deviceName
                                        + "需要允许 Marco Movie 安装应用。打开系统授权后返回本页再次点击安装；若电视已在系统安全设置中开启全局未知来源，也可直接尝试安装。")
                        .setPositiveButton(
                                "打开授权页面",
                                (d, n) -> {
                                    if (!openUnknownSourcesSettings()) {
                                        a.notice("当前设备未提供授权页面，请前往系统设置开启未知来源安装，或直接尝试安装。");
                                    }
                                })
                        .setNeutralButton("直接尝试安装", (d, n) -> prepareInstall())
                        .setNegativeButton("稍后", null)
                        .show();
            } else {
                new AppDialog.Builder(a)
                        .setTitle("安装 " + updates.available.version)
                        .setMessage(
                                "该电视未提供应用级安装授权页（如小米澎湃 OS 电视）。可先点「直接尝试安装」；若系统拦截，请前往「设置 → 账号与安全 → 安装未知来源的应用」开启允许，或点击「保存到本机下载」后在电视「媒体中心 / 电视管家」中直接安装。")
                        .setPositiveButton("直接尝试安装", (d, n) -> prepareInstall())
                        .setNeutralButton(
                                "打开安全设置",
                                (d, n) -> {
                                    if (!openUnknownSourcesSettings()) {
                                        a.notice("请使用遥控器打开电视「设置 → 账号与安全 → 安装未知来源的应用」并设为允许。");
                                    }
                                })
                        .setNegativeButton("保存到本机下载", (d, n) -> exportVerifiedApkToDownloads())
                        .show();
            }
            return;
        }
        if (!tv) {
            MobileBottomSheet.showConfirm(
                    a,
                    "安装 " + updates.available.version + "？",
                    "将打开系统安装确认页面。覆盖升级保留配置、收藏与观看记录。",
                    "继续安装",
                    false,
                    this::prepareInstall);
            return;
        }
        new AppDialog.Builder(a)
                .setTitle("安装 " + updates.available.version + "？")
                .setMessage("将打开系统的安装确认页面。覆盖升级保留配置、收藏和观看记录。")
                .setPositiveButton("继续安装", (d, n) -> prepareInstall())
                .setNegativeButton("稍后", null)
                .show();
    }

    static Intent installIntent() {
        Intent intent =
                new Intent(Intent.ACTION_INSTALL_PACKAGE)
                        .setDataAndType(
                                UpdateApkProvider.URI, "application/vnd.android.package-archive")
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        .putExtra(Intent.EXTRA_RETURN_RESULT, true);
        intent.setClipData(ClipData.newRawUri("Marco Movie update", UpdateApkProvider.URI));
        return intent;
    }

    static Intent viewInstallIntent() {
        Intent intent =
                new Intent(Intent.ACTION_VIEW)
                        .setDataAndType(
                                UpdateApkProvider.URI, "application/vnd.android.package-archive")
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.setClipData(ClipData.newRawUri("Marco Movie update", UpdateApkProvider.URI));
        return intent;
    }

    private boolean launchSystemInstaller() {
        List<String> order = installActionOrder(Build.VERSION.SDK_INT);
        for (String action : order) {
            Intent intent =
                    Intent.ACTION_VIEW.equals(action) ? viewInstallIntent() : installIntent();
            try {
                a.startActivityForResult(intent, INSTALL);
                return true;
            } catch (RuntimeException ignored) {
            }
        }
        try {
            Intent detached = viewInstallIntent().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            a.startActivity(detached);
            return true;
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    private void showInstallBlockedDialog() {
        if (!a.isTvDevice()) {
            MobileBottomSheet.showConfirm(
                    a,
                    "系统限制了应用内直接安装",
                    "请确认已在系统设置开启「允许安装未知来源应用」，或将已校验的安装包保存到「下载 (Download)」目录后点击安装包升级（配置与观看记录全部保留）。",
                    "保存到本机下载",
                    false,
                    this::exportVerifiedApkToDownloads);
            return;
        }
        new AppDialog.Builder(a)
                .setTitle("电视系统限制了应用内直接安装")
                .setMessage(
                        "当前电视系统拒绝直接拉起安装器。请确认已在「设置 → 账号与安全」开启「安装未知来源的应用」；也可将已校验的新版安装包保存到本机 Download 目录，直接在电视自带的「媒体中心 / 高清播放器 / 电视管家」中点击安装（无需 U 盘或电脑）。")
                .setPositiveButton("保存到本机下载", (d, n) -> exportVerifiedApkToDownloads())
                .setNeutralButton(
                        "打开安全设置",
                        (d, n) -> {
                            if (!openUnknownSourcesSettings()) {
                                a.notice("请前往电视「设置 → 账号与安全 → 安装未知来源的应用」开启允许。");
                            }
                        })
                .setNegativeButton("关闭", null)
                .show();
    }

    private void exportVerifiedApkToDownloads() {
        final UpdateManager.Release release = updates.available;
        if (release == null || updates.busy) return;
        final int epoch = a.generation;
        updates.busy = true;
        updates.resetCancellation();
        updates.message = "正在校验并保存到本机下载目录…";
        refresh();
        updates.worker.execute(
                () -> {
                    try {
                        File apkFile = updates.apk();
                        UpdateManager.verifyApk(a, apkFile, release);
                        String fileName = exportApkFileName(release.version, a.isTvDevice());
                        String savedPath = saveApkToPublicDownloads(a, apkFile, fileName);
                        a.ui.post(
                                () -> {
                                    updates.busy = false;
                                    updates.message = "安装包已保存到 " + savedPath;
                                    refresh();
                                    if (!a.isFinishing() && epoch == a.generation) {
                                        if (!a.isTvDevice()) {
                                            a.notice(
                                                    "安装包已保存至："
                                                            + savedPath
                                                            + "\n\n请在手机系统「文件管理」的「下载 (Download)」目录中找到该安装包点击覆盖升级，配置与观看记录全部保留。");
                                        } else {
                                            new AppDialog.Builder(a)
                                                    .setTitle("已保存到本机下载目录")
                                                    .setMessage(
                                                            "保存位置："
                                                                    + savedPath
                                                                    + "\n\n请打开电视自带的「媒体中心 / 高清播放器 / 文件管理 / 电视管家」，在「下载 (Download)」文件夹中点击该安装包即可覆盖升级（无需 U 盘或电脑，配置与观看记录全部保留）。")
                                                    .setPositiveButton("知道了", null)
                                                    .show();
                                        }
                                    }
                                });
                    } catch (final Exception error) {
                        a.ui.post(
                                () -> {
                                    updates.busy = false;
                                    updates.message = "保存安装包失败，请检查存储权限或使用 U 盘 / 局域网安装";
                                    refresh();
                                    a.notice("保存到本机下载目录失败：" + a.message(error));
                                });
                    }
                });
    }

    private static String saveApkToPublicDownloads(Context ctx, File srcApk, String fileName)
            throws IOException {
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                ContentValues cv = new ContentValues();
                cv.put(OpenableColumns.DISPLAY_NAME, fileName);
                cv.put("mime_type", "application/vnd.android.package-archive");
                cv.put("relative_path", Environment.DIRECTORY_DOWNLOADS + "/MarcoMovie");
                Uri target =
                        ctx.getContentResolver()
                                .insert(Uri.parse("content://media/external/downloads"), cv);
                if (target != null) {
                    try (InputStream in = new FileInputStream(srcApk);
                            OutputStream out = ctx.getContentResolver().openOutputStream(target)) {
                        if (out == null) throw new IOException("无法写入系统下载目录");
                        copyStream(in, out);
                        return "Download/MarcoMovie/" + fileName;
                    } catch (IOException | RuntimeException e) {
                        try {
                            ctx.getContentResolver().delete(target, null, null);
                        } catch (RuntimeException ignored) {
                        }
                        throw e;
                    }
                }
            } catch (Exception ignored) {
                // Fall through to legacy Download directory on OEM TVs without MediaStore Downloads
            }
        }
        File downloadsDir =
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        if (downloadsDir != null && (downloadsDir.isDirectory() || downloadsDir.mkdirs())) {
            File outFile = new File(downloadsDir, fileName);
            try {
                try (InputStream in = new FileInputStream(srcApk);
                        OutputStream out = new FileOutputStream(outFile)) {
                    copyStream(in, out);
                }
                try {
                    MediaScannerConnection.scanFile(
                            ctx,
                            new String[] {outFile.getAbsolutePath()},
                            new String[] {"application/vnd.android.package-archive"},
                            null);
                } catch (RuntimeException ignored) {
                }
                return "Download/" + fileName;
            } catch (IOException | SecurityException ignored) {
                // Fall back to app-scoped external Download directory when legacy storage is denied
            }
        }
        File appExternal = ctx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
        if (appExternal != null && (appExternal.isDirectory() || appExternal.mkdirs())) {
            File outFile = new File(appExternal, fileName);
            try (InputStream in = new FileInputStream(srcApk);
                    OutputStream out = new FileOutputStream(outFile)) {
                copyStream(in, out);
            }
            return outFile.getAbsolutePath();
        }
        throw new IOException("系统 Download 目录不可写");
    }

    private static void copyStream(InputStream in, OutputStream out) throws IOException {
        byte[] buf = new byte[32768];
        int n;
        while ((n = in.read(buf)) != -1) {
            out.write(buf, 0, n);
        }
        out.flush();
    }

    void prepareInstall() {
        final UpdateManager.Release release = updates.available;
        if (release == null || updates.busy) return;
        final int epoch = a.generation;
        updates.busy = true;
        updates.resetCancellation();
        updates.message = "正在核对安装包…";
        refresh();
        updates.worker.execute(
                () -> {
                    try {
                        UpdateManager.verifyApk(a, updates.apk(), release);
                        a.ui.post(
                                () -> {
                                    updates.busy = false;
                                    if (!a.foreground
                                            || a.isFinishing()
                                            || a.isDestroyed()
                                            || epoch != a.generation
                                            || updates.cancelled()
                                            || status == null
                                            || !status.isAttachedToWindow()) {
                                        updates.message = "校验完成，回到软件更新页后可继续安装";
                                        return;
                                    }
                                    updates.prefs
                                            .edit()
                                            .putInt("pending_code", release.code)
                                            .apply();
                                    if (launchSystemInstaller()) {
                                        updates.message = "请在系统安装页面确认或返回";
                                    } else {
                                        updates.prefs.edit().remove("pending_code").apply();
                                        updates.message = "电视系统拦截了直接安装，可保存到本机下载目录安装";
                                        showInstallBlockedDialog();
                                    }
                                    refresh();
                                });
                    } catch (Exception error) {
                        a.ui.post(
                                () -> {
                                    updates.busy = false;
                                    updates.message = "安装包校验失败，请重新下载";
                                    refresh();
                                });
                    }
                });
    }

    static void result(MainActivity a) {
        UpdateManager updates = UpdateManager.get(a);
        updates.prefs.edit().remove("pending_code").apply();
        if (a.isTvDevice()
                && !canRequestPackageInstallsCompat(a)
                && !hasUnknownSourcesSettingsActivity(a.getPackageManager(), a.getPackageName())) {
            updates.message = "系统未完成安装。可确认「电视设置 → 账号与安全 → 安装未知来源的应用」已开启，或点击安装选择「保存到本机下载」通过电视媒体中心安装";
        } else {
            updates.message = "已返回应用；若取消安装，原版本继续保留";
        }
        // 影音视界：软件更新中心已从所有入口移除，无需刷新。
    }
}
