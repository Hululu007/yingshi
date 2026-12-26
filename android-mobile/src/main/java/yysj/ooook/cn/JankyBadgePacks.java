package yysj.ooook.cn;

import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.Nullable;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Janky 1225 徽章包：轻量资源包（manifest.json + 可选图标），支持 .zip / .json 导入与本地持久化，
 * 提供「显示」四开关、内置最小包、徽章效果预览与媒体徽章配色覆盖。
 */
final class JankyBadgePacks {
    static final String BUILTIN_ID = "builtin_minimal";
    static final String PACK_DIR = "badge_packs";
    static final String PREVIEW_TAGS[] = {
        "4K", "Dolby Vision", "HEVC", "Dolby Atmos", "TrueHD", "7.1 Audio", "WebDL", "DD+", "5.1 Audio"
    };
    static final String PREVIEW_STYLES[] = {
        "uhdGold", "visionPurple", "codecSlate", "spatialAudio", "premiumCombo",
        "standardAudio", "streamTeal", "spatialAudio", "standardAudio"
    };

    static final class Pack {
        final String id;
        final String name;
        final String subtitle;
        final String version;
        final File file;
        final Map<String, int[]> palettes;

        Pack(String id, String name, String subtitle, String version, File file, Map<String, int[]> palettes) {
            this.id = id;
            this.name = name;
            this.subtitle = subtitle;
            this.version = version;
            this.file = file;
            this.palettes = palettes;
        }

        boolean isBuiltIn() {
            return BUILTIN_ID.equals(id);
        }
    }

    private static final Map<String, Pack> CACHE = new LinkedHashMap<String, Pack>();

    private JankyBadgePacks() {}

    static boolean enabled(MainActivity a) {
        return a == null || a.mobilePrefs().getBoolean(Prefs.BADGE_ENABLED, true);
    }

    static boolean showInPlayer(MainActivity a) {
        return a == null || a.mobilePrefs().getBoolean(Prefs.BADGE_SHOW_IN_PLAYER, true);
    }

    static boolean followControls(MainActivity a) {
        return a == null || a.mobilePrefs().getBoolean(Prefs.BADGE_FOLLOW_CONTROLS, true);
    }

    static boolean showOnCards(MainActivity a) {
        return a == null || a.mobilePrefs().getBoolean(Prefs.BADGE_SHOW_ON_CARDS, true);
    }

    static Pack builtIn() {
        return new Pack(
                BUILTIN_ID,
                "内置最小包",
                "内置最小包 · Janky · v1.0",
                "v1.0",
                null,
                new HashMap<String, int[]>());
    }

    static List<Pack> installed(MainActivity a) {
        List<Pack> out = new ArrayList<Pack>();
        out.add(builtIn());
        File dir = packDir(a);
        if (dir == null || !dir.isDirectory()) return out;
        File[] files = dir.listFiles();
        if (files == null) return out;
        for (File f : files) {
            if (!f.isFile()) continue;
            String n = f.getName().toLowerCase(Locale.ROOT);
            if (!n.endsWith(".json") && !n.endsWith(".zip")) continue;
            Pack p = parsePack(f.getName(), f);
            if (p != null) out.add(p);
        }
        return out;
    }

    static Pack selected(MainActivity a) {
        String id = a == null ? null : a.mobilePrefs().getString(Prefs.BADGE_SELECTED_PACK, BUILTIN_ID);
        if (id == null || id.isEmpty()) id = BUILTIN_ID;
        if (BUILTIN_ID.equals(id)) return builtIn();
        for (Pack p : installed(a)) {
            if (p.id.equals(id)) return p;
        }
        return builtIn();
    }

    /** Returns override palette {text, fill, stroke, solidFill} or null to keep default style. */
    @Nullable
    static int[] paletteFor(MainActivity a, String style) {
        if (a == null) return null;
        Pack p = selected(a);
        if (p == null || p.isBuiltIn() || style == null) return null;
        int[] direct = p.palettes.get(style);
        if (direct != null) return direct;
        return p.palettes.get("default");
    }

    private static File packDir(Context c) {
        if (c == null) return null;
        File dir = new File(c.getFilesDir(), PACK_DIR);
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    private static Pack parsePack(String id, File f) {
        if (f == null || !f.isFile()) return null;
        synchronized (CACHE) {
            Pack cached = CACHE.get(f.getAbsolutePath() + ":" + f.lastModified());
            if (cached != null) return cached;
        }
        try {
            byte[] bytes = new byte[(int) Math.min(f.length(), 8L * 1024 * 1024)];
            InputStream in = new java.io.FileInputStream(f);
            try {
                int off = 0;
                while (off < bytes.length) {
                    int r = in.read(bytes, off, bytes.length - off);
                    if (r <= 0) break;
                    off += r;
                }
                String json;
                if (f.getName().toLowerCase(Locale.ROOT).endsWith(".zip")) {
                    json = readManifestFromZip(bytes);
                } else {
                    json = new String(bytes, 0, off, "UTF-8");
                }
                if (TextUtils.isEmpty(json)) return null;
                JSONObject root = new JSONObject(json);
                String name = root.optString("name", f.getName());
                String version = root.optString("version", "v1.0");
                String subtitle = name + " · " + version;
                Map<String, int[]> palettes = new HashMap<String, int[]>();
                JSONObject styles = root.optJSONObject("styles");
                if (styles == null) styles = root.optJSONObject("palettes");
                if (styles != null) {
                    JSONArray keys = styles.names();
                    if (keys != null) {
                        for (int i = 0; i < keys.length(); i++) {
                            String k = keys.getString(i);
                            Object v = styles.opt(k);
                            int[] pal = parsePalette(v);
                            if (pal != null) palettes.put(k, pal);
                        }
                    }
                }
                Pack p = new Pack(f.getName(), name, subtitle, version, f, palettes);
                synchronized (CACHE) {
                    CACHE.put(f.getAbsolutePath() + ":" + f.lastModified(), p);
                }
                return p;
            } finally {
                in.close();
            }
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String readManifestFromZip(byte[] bytes) throws Exception {
        ZipInputStream zis = new ZipInputStream(new java.io.ByteArrayInputStream(bytes));
        try {
            ZipEntry e;
            while ((e = zis.getNextEntry()) != null) {
                String n = e.getName();
                if (!e.isDirectory() && (n.endsWith("manifest.json") || n.equals("badges.json"))) {
                    StringBuilder sb = new StringBuilder();
                    byte[] buf = new byte[4096];
                    int r;
                    while ((r = zis.read(buf)) > 0) sb.append(new String(buf, 0, r, "UTF-8"));
                    return sb.toString();
                }
            }
        } finally {
            zis.close();
        }
        return null;
    }

    private static int[] parsePalette(Object raw) {
        if (raw instanceof JSONObject) {
            JSONObject o = (JSONObject) raw;
            int[] p = new int[4];
            p[0] = color(o.optString("text", o.optString("fg", "#FFFFFF")), 0xFFFFFFFF);
            p[1] = color(o.optString("fill", "#26000000"), 0x26000000);
            p[2] = color(o.optString("stroke", "#66FFFFFF"), 0x66FFFFFF);
            p[3] = color(o.optString("solidFill", o.optString("fill", "#EB000000")), 0xEB000000);
            return p;
        }
        if (raw instanceof JSONArray) {
            JSONArray arr = (JSONArray) raw;
            if (arr.length() < 3) return null;
            int[] p = new int[4];
            p[0] = color(arr.optString(0), 0xFFFFFFFF);
            p[1] = color(arr.optString(1), 0x26000000);
            p[2] = color(arr.optString(2), 0x66FFFFFF);
            p[3] = arr.length() > 3 ? color(arr.optString(3), 0xEB000000) : p[1];
            return p;
        }
        return null;
    }

    private static int color(String s, int fallback) {
        if (TextUtils.isEmpty(s)) return fallback;
        try {
            String v = s.trim();
            if (v.startsWith("#")) v = v.substring(1);
            if (v.length() == 6) v = "FF" + v;
            if (v.length() == 8) return (int) Long.parseLong(v, 16);
        } catch (Throwable ignored) {
        }
        return fallback;
    }

    static void importFromUri(MainActivity a, Uri uri, Runnable onDone) {
        if (a == null || uri == null) return;
        a.toast("正在导入徽章包…");
        AppLog.i("JankyBadgePacks", "import uri=" + uri);
        new Thread(
                        () -> {
                            try {
                                File dir = packDir(a);
                                if (dir == null) throw new IllegalStateException("无法创建徽章包目录");
                                String name = safeName(uri);
                                File out = new File(dir, name);
                                InputStream in = a.getContentResolver().openInputStream(uri);
                                if (in == null) throw new IllegalStateException("无法读取文件");
                                FileOutputStream fos = new FileOutputStream(out);
                                try {
                                    byte[] buf = new byte[8192];
                                    int r;
                                    while ((r = in.read(buf)) > 0) fos.write(buf, 0, r);
                                } finally {
                                    fos.close();
                                    in.close();
                                }
                                Pack p = parsePack(name, out);
                                if (p == null) {
                                    out.delete();
                                    throw new IllegalStateException("不是有效的 .zip / .json 徽章包");
                                }
                                a.runOnUiThread(
                                        () -> {
                                            a.mobilePrefs()
                                                    .edit()
                                                    .putString(Prefs.BADGE_SELECTED_PACK, p.id)
                                                    .apply();
                                            a.toast("已安装并使用徽章包：" + p.name);
                                            if (onDone != null) onDone.run();
                                        });
                            } catch (Throwable t) {
                                AppLog.w("JankyBadgePacks", "import failed", t);
                                a.runOnUiThread(() -> a.toast("徽章包导入失败：" + t.getMessage()));
                            }
                        },
                        "yysj-badge-pack-import")
                .start();
    }

    private static String safeName(Uri uri) {
        String base = "badge_pack.json";
        try {
            String disp = uri.getLastPathSegment();
            if (!TextUtils.isEmpty(disp)) base = disp;
        } catch (Throwable ignored) {
        }
        base = base.replaceAll("[^A-Za-z0-9._\\u4e00-\\u9fff-]", "_");
        if (!base.toLowerCase(Locale.ROOT).endsWith(".zip")
                && !base.toLowerCase(Locale.ROOT).endsWith(".json")) {
            base += ".json";
        }
        return base;
    }

    static void pickFile(MainActivity a) {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[] {"application/zip", "application/json", "text/plain"});
            a.startActivityForResult(Intent.createChooser(intent, "选择徽章包文件（.zip / .json）"), 9317);
        } catch (Throwable t) {
            a.toast("无法打开文件选择器");
        }
    }

    // =========================================================================
    // SETTINGS PAGE (1:1 Janky 1225 徽章包页)
    // =========================================================================
    static LinearLayout buildPage(MainActivity a, Runnable onChanged) {
        final MobileTheme.Palette p = MobileTheme.of(a);
        final Runnable changed =
                () -> {
                    if (a.miniWindow != null) a.miniWindow.applyBadgeFollowControls();
                    if (onChanged != null) onChanged.run();
                };
        LinearLayout body = a.vertical();

        List<View> displayRows = new ArrayList<View>();
        displayRows.add(
                toggleRow(
                        a, 0xFFFF3B30, "启用媒体徽章", Prefs.BADGE_ENABLED, true, changed));
        displayRows.add(
                toggleRow(
                        a, 0xFF10B981, "在播放器中显示", Prefs.BADGE_SHOW_IN_PLAYER, true, changed));
        displayRows.add(
                toggleRow(
                        a, 0xFF10B981, "随播放控件显示或隐藏", Prefs.BADGE_FOLLOW_CONTROLS, true, changed));
        displayRows.add(
                toggleRow(
                        a, 0xFF007AFF, "在资源卡片/详情上显示", Prefs.BADGE_SHOW_ON_CARDS, true, changed));
        body.addView(
                MobileSectionGroup.create(a, "显示", null, displayRows),
                new LinearLayout.LayoutParams(-1, -2));

        final Pack selected = selected(a);
        List<View> packRows = new ArrayList<View>();
        LinearLayout builtInRow = a.row();
        builtInRow.setGravity(Gravity.CENTER_VERTICAL);
        builtInRow.setPadding(a.dp(12), a.dp(12), a.dp(12), a.dp(12));
        builtInRow.addView(coloredBadge(a, 0xFF8B5CF6, MobileIcons.IC_SPARKLE), new LinearLayout.LayoutParams(a.dp(34), a.dp(34)));
        LinearLayout builtInText = a.vertical();
        builtInText.setPadding(a.dp(12), 0, 0, 0);
        builtInText.addView(a.text("内置最小包", 15f, p.textPrimary));
        builtInText.addView(a.text("内置最小包 · Janky · v1.0", 12f, p.textSecondary));
        builtInRow.addView(builtInText, new LinearLayout.LayoutParams(0, -2, 1f));
        if (selected.isBuiltIn()) {
            TextView chosen = a.text("已选择", 13f, MobileTheme.accentColor(a));
            chosen.setPadding(a.dp(8), 0, 0, 0);
            builtInRow.addView(chosen);
        } else {
            MobileMotion.bindPress(builtInRow, 0.97f);
            builtInRow.setOnClickListener(
                    v -> {
                        a.mobilePrefs().edit().putString(Prefs.BADGE_SELECTED_PACK, BUILTIN_ID).apply();
                        a.toast("已恢复内置最小包");
                        if (changed != null) changed.run();
                    });
        }
        packRows.add(builtInRow);

        for (final Pack pack : installed(a)) {
            if (pack.isBuiltIn()) continue;
            LinearLayout row = a.row();
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(a.dp(12), a.dp(12), a.dp(12), a.dp(12));
            row.addView(coloredBadge(a, 0xFF8B5CF6, MobileIcons.IC_SPARKLE), new LinearLayout.LayoutParams(a.dp(34), a.dp(34)));
            LinearLayout txt = a.vertical();
            txt.setPadding(a.dp(12), 0, 0, 0);
            txt.addView(a.text(pack.name, 15f, p.textPrimary));
            txt.addView(a.text(pack.subtitle, 12f, p.textSecondary));
            row.addView(txt, new LinearLayout.LayoutParams(0, -2, 1f));
            if (selected.id.equals(pack.id)) {
                row.addView(a.text("已选择", 13f, MobileTheme.accentColor(a)));
            } else {
                MobileMotion.bindPress(row, 0.97f);
                row.setOnClickListener(
                        v -> {
                            a.mobilePrefs().edit().putString(Prefs.BADGE_SELECTED_PACK, pack.id).apply();
                            a.toast("已使用徽章包：" + pack.name);
                            if (changed != null) changed.run();
                        });
            }
            row.setOnLongClickListener(
                    v -> {
                        MobileBottomSheet.showConfirm(
                                a,
                                "删除徽章包？",
                                "确定删除「" + pack.name + "」？内置包不可删除。",
                                "删除",
                                true,
                                () -> {
                                    if (pack.file != null) pack.file.delete();
                                    a.mobilePrefs()
                                            .edit()
                                            .putString(Prefs.BADGE_SELECTED_PACK, BUILTIN_ID)
                                            .apply();
                                    a.toast("已删除徽章包：" + pack.name);
                                    if (changed != null) changed.run();
                                });
                        return true;
                    });
            packRows.add(row);
        }

        packRows.add(
                MobileSectionGroup.navRow(
                        a,
                        MobileIcons.IC_PLUS,
                        0xFFFF3B30,
                        "添加徽章包",
                        null,
                        () -> pickFile(a)));
        body.addView(
                MobileSectionGroup.create(
                        a,
                        "徽章包",
                        "支持 .zip 和 .json 徽章包。已下载的包保存在本机。",
                        packRows),
                new LinearLayout.LayoutParams(-1, -2));

        TextView previewTitle = a.text("效果预览", 13f, p.textSecondary);
        previewTitle.setTypeface(null, Typeface.BOLD);
        previewTitle.setPadding(a.dp(16), a.dp(14), a.dp(16), a.dp(8));
        body.addView(previewTitle, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout previewCard = a.vertical();
        previewCard.setBackground(a.bg(0xFF11141B, 14));
        previewCard.setPadding(a.dp(12), a.dp(12), a.dp(12), a.dp(14));
        if (Build.VERSION.SDK_INT >= 21) {
            previewCard.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            UiCompat.setClipToOutline(previewCard, true);
        }
        ViewGroup chips = new MediaBadgeView.BadgeFlowLayout(a, a.dp(7), false);
        for (int i = 0; i < PREVIEW_TAGS.length; i++) {
            MediaBadges.Badge b =
                    new MediaBadges.Badge("preview_" + i, "preview", PREVIEW_TAGS[i], i, PREVIEW_STYLES[i]);
            TextView pill = MediaBadgeView.createPill(a, b, false, false);
            chips.addView(pill, new LinearLayout.LayoutParams(-2, -2));
        }
        previewCard.addView(chips, new LinearLayout.LayoutParams(-1, -2));
        body.addView(previewCard, new LinearLayout.LayoutParams(-1, -2));
        return body;
    }

    private static View toggleRow(
            MainActivity a,
            int tint,
            String title,
            final String key,
            boolean def,
            Runnable onChanged) {
        LinearLayout row =
                MobileSectionGroup.toggleRow(
                        a,
                        MobileIcons.IC_CHECK,
                        tint,
                        title,
                        a.mobilePrefs().getBoolean(key, def),
                        next -> {
                            a.mobilePrefs().edit().putBoolean(key, next).apply();
                            if (onChanged != null) onChanged.run();
                        });
        View badge = row.findViewWithTag("section-badge");
        if (badge instanceof FrameLayout) {
            FrameLayout box = (FrameLayout) badge;
            box.removeAllViews();
            box.setBackground(a.bg(tint, 10));
            box.addView(
                    MobileIcons.create(a, badgeIcon(key), 16f, 0xFFFFFFFF),
                    new FrameLayout.LayoutParams(a.dp(16), a.dp(16), Gravity.CENTER));
        }
        return row;
    }

    private static int badgeIcon(String key) {
        if (Prefs.BADGE_SHOW_IN_PLAYER.equals(key) || Prefs.BADGE_SHOW_ON_CARDS.equals(key)) {
            return MobileIcons.IC_PLAY;
        }
        if (Prefs.BADGE_FOLLOW_CONTROLS.equals(key)) return MobileIcons.IC_BELL;
        return MobileIcons.IC_STAR;
    }

    static FrameLayout coloredBadge(MainActivity a, int color, int icon) {
        FrameLayout box = new FrameLayout(a);
        box.setBackground(a.bg(JankyAppearanceFeatures.iconTint(a, color), 10));
        MobileIcons.IconView iv = MobileIcons.create(a, icon, 18f, 0xFFFFFFFF);
        box.addView(iv, new FrameLayout.LayoutParams(a.dp(18), a.dp(18), Gravity.CENTER));
        box.setMinimumWidth(a.dp(34));
        box.setMinimumHeight(a.dp(34));
        return box;
    }
}
