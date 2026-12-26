package yysj.ooook.cn;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.BatteryManager;
import android.os.Build;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import androidx.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Janky 1225 外观与导航 + 片源与直播增强项：
 * 自定义强调色色相/饱和度、功耗档位、低电量自动省电、详情封面转场、评分角标样式、
 * 图标风格、导航栏排序与隐藏、纯图标导航、片源与直播添加、接口弹窗与提示。
 */
final class JankyAppearanceFeatures {
    static final String[] POWER_LABELS = {"画质优先", "平衡", "省电"};
    static final String[] POWER_LONG = {"画质优先（放开高功耗效果）", "平衡（默认）", "省电（暂停高功耗效果）"};
    static final String[] RATING_STYLE_NAMES = {
        "经典", "玻璃拟态", "渐变色块", "像素游戏", "票根胶片", "手绘涂鸦", "霓虹发光", "徽章拟物"
    };
    static final String[] RATING_STYLE_DESCS = {
        "现行品牌色块", "半透磨砂底 + 细白边", "品牌色竖向渐变 + 白字标", "方角描边 + 等宽字标",
        "胶片齿孔 + 品牌票面", "双线错位 + 字标微倾", "深色底板 + 品牌色发光边", "金属边框 + 珐琅面高光"
    };
    static final int[] DOCK_TABS = {
        MobileRootShell.TAB_HOME,
        MobileRootShell.TAB_LIVE,
        MobileRootShell.TAB_LIBRARY,
        MobileRootShell.TAB_SETTINGS,
        MobileRootShell.TAB_READ,
        MobileRootShell.TAB_DRAMA
    };
    static final String[] DOCK_TAB_NAMES = {"发现", "直播", "我的", "设置", "阅读", "短剧"};

    private static BroadcastReceiver batteryReceiver;
    private static boolean batteryRegistered;

    private JankyAppearanceFeatures() {}

    // ---------------------------------------------------------------------
    // PREFERENCE ACCESSORS
    // ---------------------------------------------------------------------
    /** 0 = 画质优先, 1 = 平衡 (default), 2 = 省电. */
    static int powerMode(MainActivity a) {
        if (a == null) return 1;
        int v = a.mobilePrefs().getInt(Prefs.POWER_MODE, 1);
        return v >= 0 && v <= 2 ? v : 1;
    }

    static boolean lowBatteryAuto(MainActivity a) {
        return a != null && a.mobilePrefs().getBoolean(Prefs.POWER_SAVER_AUTO_LOW_BATTERY, false);
    }

    static boolean powerSaverActive(MainActivity a) {
        return powerMode(a) == 2;
    }

    /** Quality-first (0) and balanced (1) keep high-power effects; saver (2) pauses them. */
    static boolean highPowerEffectsAllowed(MainActivity a) {
        return powerMode(a) != 2;
    }

    /** Quality-first forces live HQ, saver forces SD, balanced respects the live HQ pref. */
    static boolean preferHighQuality(MainActivity a, boolean fallback) {
        int mode = powerMode(a);
        if (mode == 0) return true;
        if (mode == 2) return false;
        return a == null || a.prefs == null
                || a.prefs.getBoolean(Prefs.LIVE_HIGH_QUALITY, fallback);
    }

    /** Auto danmaku loading pauses in power-saver mode. */
    static boolean autoDanmakuAllowed(MainActivity a) {
        return highPowerEffectsAllowed(a)
                && a != null
                && a.prefs != null
                && a.prefs.getBoolean(Prefs.DANMAKU_DEFAULT, true);
    }

    static boolean detailCoverTransition(MainActivity a) {
        return a == null || a.mobilePrefs().getBoolean(Prefs.DETAIL_COVER_TRANSITION, true);
    }

    static int ratingBadgeStyle(MainActivity a) {
        if (a == null) return 1;
        int v = a.mobilePrefs().getInt(Prefs.RATING_BADGE_STYLE, 1);
        return v >= 0 && v <= 7 ? v : 1;
    }

    /** 0 = 彩色 (default), 1 = 无色单色. */
    static int iconColorStyle(MainActivity a) {
        if (a == null) return 0;
        int v = a.mobilePrefs().getInt(Prefs.MOBILE_ICON_COLOR_STYLE, 0);
        return v >= 0 && v <= 1 ? v : 0;
    }

    static boolean dockIconOnly(MainActivity a) {
        return a != null && a.mobilePrefs().getBoolean(Prefs.DOCK_ICON_ONLY, false);
    }

    /** Resolves an icon badge tint, honoring 图标风格=无色 (monochrome). */
    static int iconTint(MainActivity a, int tint) {
        if (iconColorStyle(a) == 0) return tint;
        MobileTheme.Palette p = MobileTheme.of(a);
        return p.isDark ? 0xFFC7CCD6 : 0xFF4A5364;
    }

    static boolean blockPluginStartupNotice(MainActivity a) {
        return a == null || a.mobilePrefs().getBoolean(Prefs.PLUGIN_STARTUP_NOTICE_BLOCK, true);
    }

    static boolean blockPluginDanmakuNotice(MainActivity a) {
        return a == null || a.mobilePrefs().getBoolean(Prefs.PLUGIN_DANMAKU_NOTICE_BLOCK, true);
    }

    static String noticeKeywords(MainActivity a) {
        return a == null ? "" : a.mobilePrefs().getString(Prefs.PLUGIN_NOTICE_BLOCK_KEYWORDS, "");
    }

    /** Returns true when a third-party JAR notice/danmaku prompt should be suppressed. */
    static boolean shouldBlockPluginPrompt(MainActivity a, String text, boolean danmakuPrompt) {
        if (a == null) return false;
        if (danmakuPrompt && !blockPluginDanmakuNotice(a)) return false;
        if (!danmakuPrompt && !blockPluginStartupNotice(a)) return false;
        if (TextUtils.isEmpty(text)) return false;
        String kw = noticeKeywords(a);
        if (!TextUtils.isEmpty(kw)) {
            for (String part : kw.split("[\n,，;；]+")) {
                String k = part.trim();
                if (k.length() >= 2 && text.contains(k)) return true;
            }
        }
        return true;
    }

    /** Returns ordered tab ids for the dock, honoring nav_order_csv and nav_hidden_csv. */
    static int[] navOrder(MainActivity a) {
        List<Integer> list = new ArrayList<Integer>();
        String csv = a == null ? null : a.mobilePrefs().getString(Prefs.NAV_ORDER_CSV, "");
        if (!TextUtils.isEmpty(csv)) {
            for (String part : csv.split(",")) {
                try {
                    int id = Integer.parseInt(part.trim());
                    if (contains(DOCK_TABS, id) && !list.contains(id)) list.add(id);
                } catch (Throwable ignored) {
                }
            }
        }
        for (int t : DOCK_TABS) {
            if (!list.contains(t)) list.add(t);
        }
        int[] out = new int[list.size()];
        for (int i = 0; i < out.length; i++) out[i] = list.get(i);
        return out;
    }

    static Set<Integer> navHidden(MainActivity a) {
        Set<Integer> hidden = new LinkedHashSet<Integer>();
        String csv = a == null ? null : a.mobilePrefs().getString(Prefs.NAV_HIDDEN_CSV, "");
        if (!TextUtils.isEmpty(csv)) {
            for (String part : csv.split(",")) {
                try {
                    int id = Integer.parseInt(part.trim());
                    if (contains(DOCK_TABS, id) && id != MobileRootShell.TAB_HOME) hidden.add(id);
                } catch (Throwable ignored) {
                }
            }
        } else if (a != null) {
            int legacy = a.mobilePrefs().getInt(Prefs.NAV_HIDDEN_TAB, -1);
            if (contains(DOCK_TABS, legacy) && legacy != MobileRootShell.TAB_HOME) hidden.add(legacy);
        }
        return hidden;
    }

    static void saveNavConfig(MainActivity a, int[] order, Set<Integer> hidden) {
        StringBuilder ob = new StringBuilder();
        for (int i = 0; i < order.length; i++) {
            if (i > 0) ob.append(',');
            ob.append(order[i]);
        }
        StringBuilder hb = new StringBuilder();
        for (int id : hidden) {
            if (hb.length() > 0) hb.append(',');
            hb.append(id);
        }
        int legacy = hidden.isEmpty() ? -1 : hidden.iterator().next();
        a.mobilePrefs()
                .edit()
                .putString(Prefs.NAV_ORDER_CSV, ob.toString())
                .putString(Prefs.NAV_HIDDEN_CSV, hb.toString())
                .putInt(Prefs.NAV_HIDDEN_TAB, legacy)
                .apply();
    }

    private static boolean contains(int[] arr, int value) {
        for (int v : arr) if (v == value) return true;
        return false;
    }

    /** Installs low-battery auto power-saver monitoring (<20% enter, >=30% or charging exit). */
    static void ensureBatteryMonitor(MainActivity a) {
        if (a == null || batteryRegistered) return;
        batteryReceiver =
                new BroadcastReceiver() {
                    @Override
                    public void onReceive(Context ctx, Intent intent) {
                        MainActivity act = MainActivity.activeActivity;
                        if (act == null || !lowBatteryAuto(act)) return;
                        int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                        int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                        int plug = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
                        int pct = scale > 0 ? Math.round(level * 100f / scale) : -1;
                        if (pct < 0) return;
                        int current = powerMode(act);
                        if (plug != 0) {
                            if (current == 2) setPowerMode(act, 1, null);
                        } else if (pct <= 20 && current != 2) {
                            setPowerMode(act, 2, null);
                        } else if (pct >= 30 && current == 2) {
                            setPowerMode(act, 1, null);
                        }
                    }
                };
        try {
            a.registerReceiver(batteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            batteryRegistered = true;
        } catch (Throwable ignored) {
        }
    }

    static void setPowerMode(MainActivity a, int mode, Runnable onChanged) {
        if (a == null) return;
        a.mobilePrefs().edit().putInt(Prefs.POWER_MODE, mode).apply();
        if (onChanged != null) onChanged.run();
    }

    // ---------------------------------------------------------------------
    // APPEARANCE SETTINGS UI
    // ---------------------------------------------------------------------
    static View buildAccentCustomControls(
            MainActivity a, Runnable onThemeChanged) {
        final MobileTheme.Palette p = MobileTheme.of(a);
        LinearLayout wrap = a.vertical();
        wrap.setPadding(a.dp(14), a.dp(2), a.dp(14), a.dp(12));

        final int[] hue = {a.mobilePrefs().getInt(Prefs.ACCENT_CUSTOM_HUE, Prefs.HUE_DEFAULT)};
        final int[] sat = {a.mobilePrefs().getInt(Prefs.ACCENT_CUSTOM_SAT, Prefs.SAT_DEFAULT)};
        final TextView[] hueVal = new TextView[1];
        final TextView[] satVal = new TextView[1];
        final View[] dot = new View[1];

        SeekBar hueBar = slider(a, 0, 359, hue[0]);
        SeekBar satBar = slider(a, 0, 100, sat[0]);
        hueVal[0] = a.text("色相", 13f, p.textSecondary);
        satVal[0] = a.text("饱和度", 13f, p.textSecondary);
        dot[0] = new View(a);
        dot[0].setBackground(a.bg(Prefs.customAccentColor(hue[0], sat[0], Prefs.VAL_DEFAULT), 999));

        wrap.addView(sliderRow(a, hueVal[0], dot[0], hueBar), new LinearLayout.LayoutParams(-1, -2));
        wrap.addView(sliderRow(a, satVal[0], null, satBar), new LinearLayout.LayoutParams(-1, -2));

        final Runnable commit =
                () -> {
                    a.mobilePrefs()
                            .edit()
                            .putInt(Prefs.ACCENT_CUSTOM_HUE, hue[0])
                            .putInt(Prefs.ACCENT_CUSTOM_SAT, sat[0])
                            .putInt(Prefs.ACCENT_PRESET, 8)
                            .apply();
                    dot[0].setBackground(
                            a.bg(Prefs.customAccentColor(hue[0], sat[0], Prefs.VAL_DEFAULT), 999));
                    if (onThemeChanged != null) onThemeChanged.run();
                };
        hueBar.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {
                    @Override public void onStartTrackingTouch(SeekBar s) {}
                    @Override public void onStopTrackingTouch(SeekBar s) { commit.run(); }
                    @Override public void onProgressChanged(SeekBar s, int v, boolean fromUser) {
                        hue[0] = v;
                        hueVal[0].setText("色相 " + v + "°");
                        dot[0].setBackground(
                                a.bg(Prefs.customAccentColor(hue[0], sat[0], Prefs.VAL_DEFAULT), 999));
                    }
                });
        satBar.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {
                    @Override public void onStartTrackingTouch(SeekBar s) {}
                    @Override public void onStopTrackingTouch(SeekBar s) { commit.run(); }
                    @Override public void onProgressChanged(SeekBar s, int v, boolean fromUser) {
                        sat[0] = v;
                        satVal[0].setText("饱和度 " + v + "%");
                        dot[0].setBackground(
                                a.bg(Prefs.customAccentColor(hue[0], sat[0], Prefs.VAL_DEFAULT), 999));
                    }
                });
        hueVal[0].setText("色相 " + hue[0] + "°");
        satVal[0].setText("饱和度 " + sat[0] + "%");
        return wrap;
    }

    private static SeekBar slider(MainActivity a, int min, int max, int value) {
        SeekBar sb = new SeekBar(a);
        sb.setMin(min);
        sb.setMax(max);
        sb.setProgress(value);
        int accent = MobileTheme.accentColor(a);
        if (Build.VERSION.SDK_INT >= 21) {
            sb.setProgressTintList(android.content.res.ColorStateList.valueOf(accent));
            sb.setThumbTintList(android.content.res.ColorStateList.valueOf(accent));
            sb.setProgressBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(MobileTheme.withAlpha(accent, 0x40)));
        }
        return sb;
    }

    private static LinearLayout sliderRow(MainActivity a, TextView label, View dot, SeekBar sb) {
        LinearLayout row = a.row();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, a.dp(6), 0, a.dp(6));
        label.setMinWidth(a.dp(76));
        row.addView(label, new LinearLayout.LayoutParams(a.dp(76), -2));
        if (dot != null) {
            row.addView(dot, new LinearLayout.LayoutParams(a.dp(18), a.dp(18)));
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.leftMargin = a.dp(8);
        row.addView(sb, lp);
        return row;
    }

    static View buildPowerRows(MainActivity a, Runnable onChanged) {
        LinearLayout out = a.vertical();
        final int cur = powerMode(a);
        LinearLayout tier = a.vertical();
        tier.setTag("ms-power-mode");
        tier.setPadding(a.dp(14), a.dp(12), a.dp(14), a.dp(8));
        LinearLayout header =
                coloredRowHeader(a, 0xFF10B981, MobileIcons.IC_BATTERY, "功耗档位", null);
        header.addView(
                MobileSectionGroup.segmentedControl(
                        a,
                        POWER_LABELS,
                        null,
                        cur,
                        idx -> setPowerMode(a, idx, onChanged),
                        true),
                new LinearLayout.LayoutParams(a.dp(198), -2));
        tier.addView(header, new LinearLayout.LayoutParams(-1, -2));
        TextView note = a.text("平衡保留超分/弹幕/帧率，只压后台与预取；省电暂停高功耗效果；默认平衡", 12f, MobileTheme.of(a).textSecondary);
        note.setPadding(0, a.dp(8), 0, 0);
        tier.addView(note, new LinearLayout.LayoutParams(-1, -2));
        out.addView(tier, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout auto =
                MobileSectionGroup.toggleRow(
                        a,
                        MobileIcons.IC_BATTERY,
                        0xFFFF9F0A,
                        "低电量自动省电",
                        lowBatteryAuto(a),
                        next -> {
                            a.mobilePrefs()
                                    .edit()
                                    .putBoolean(Prefs.POWER_SAVER_AUTO_LOW_BATTERY, next)
                                    .apply();
                            if (next) ensureBatteryMonitor(a);
                            if (onChanged != null) onChanged.run();
                        });
        auto.setTag("ms-power-saver-auto");
        replaceBadge(auto, 0xFFFF9F0A, MobileIcons.IC_BATTERY);
        TextView autoSub =
                a.text(
                        "电量低于 20% 且未充电时自动开启省电，充电或回升到 30% 退出；手动省电开关状态不变",
                        12f,
                        MobileTheme.of(a).textSecondary);
        autoSub.setPadding(a.dp(52), 0, a.dp(14), a.dp(12));
        LinearLayout autoWrap = a.vertical();
        autoWrap.addView(auto, new LinearLayout.LayoutParams(-1, -2));
        autoWrap.addView(autoSub, new LinearLayout.LayoutParams(-1, -2));
        out.addView(autoWrap, new LinearLayout.LayoutParams(-1, -2));
        ensureBatteryMonitor(a);
        return out;
    }

    static View buildDetailCoverTransitionRow(MainActivity a, Runnable onChanged) {
        LinearLayout row =
                MobileSectionGroup.toggleRow(
                        a,
                        MobileIcons.IC_PALETTE,
                        0xFF14B8A6,
                        "详情封面转场",
                        detailCoverTransition(a),
                        next -> {
                            a.mobilePrefs().edit().putBoolean(Prefs.DETAIL_COVER_TRANSITION, next).apply();
                            if (onChanged != null) onChanged.run();
                        });
        row.setTag("ms-detail-cover-transition");
        replaceBadge(row, 0xFF14B8A6, MobileIcons.IC_SPARKLE);
        return row;
    }

    static View buildRatingBadgeStyleBlock(MainActivity a, Runnable onChanged) {
        final MobileTheme.Palette p = MobileTheme.of(a);
        LinearLayout outer = a.vertical();
        outer.setPadding(a.dp(16), a.dp(14), a.dp(16), a.dp(6));
        outer.setTag("ms-rating-badge-style");
        outer.addView(
                coloredRowHeader(a, 0xFFFF9F0A, MobileIcons.IC_STAR, "评分角标样式", RATING_STYLE_NAMES[ratingBadgeStyle(a)]),
                new LinearLayout.LayoutParams(-1, -2));
        a.gap(outer, 10);

        LinearLayout pair = null;
        for (int i = 0; i < RATING_STYLE_NAMES.length; i++) {
            final int style = i;
            if (i % 2 == 0) {
                pair = a.row();
                outer.addView(pair, new LinearLayout.LayoutParams(-1, -2));
            }
            LinearLayout card = ratingStyleCard(a, style, onChanged);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            lp.leftMargin = (i % 2 == 1) ? a.dp(6) : 0;
            lp.rightMargin = (i % 2 == 0) ? a.dp(6) : 0;
            lp.bottomMargin = a.dp(8);
            pair.addView(card, lp);
        }
        return outer;
    }

    private static LinearLayout ratingStyleCard(MainActivity a, final int style, Runnable onChanged) {
        LinearLayout card = a.vertical();
        card.setPadding(a.dp(12), a.dp(12), a.dp(12), a.dp(12));
        card.setBackground(
                outlinedBg(
                        a,
                        0xFF11141B,
                        style == ratingBadgeStyle(a) ? a.dp(2) : a.dp(1),
                        style == ratingBadgeStyle(a) ? MobileTheme.accentColor(a) : 0x22FFFFFF,
                        14));
        card.addView(ratingPreviewChips(a, style), new LinearLayout.LayoutParams(-1, -2));
        a.gap(card, 10);
        TextView name = a.text(RATING_STYLE_NAMES[style], 14.5f, 0xFFF3F5F9);
        name.setTypeface(null, Typeface.BOLD);
        card.addView(name, new LinearLayout.LayoutParams(-1, -2));
        card.addView(a.text(RATING_STYLE_DESCS[style], 11.5f, 0xFF949BA8), new LinearLayout.LayoutParams(-1, -2));
        MobileMotion.bindPress(card, 0.97f);
        card.setOnClickListener(
                v -> {
                    a.mobilePrefs().edit().putInt(Prefs.RATING_BADGE_STYLE, style).apply();
                    a.toast("评分角标样式：" + RATING_STYLE_NAMES[style]);
                    if (onChanged != null) onChanged.run();
                });
        return card;
    }

    static LinearLayout ratingPreviewChips(MainActivity a, int style) {
        LinearLayout row = a.row();
        row.setGravity(Gravity.CENTER_VERTICAL);
        String[][] data = {
            {"IMDb", "8.5", "#FFC107", "#2A1E00"},
            {"豆", "7.2", "#10B981", "#06281E"},
            {"番", "92%", "#FF3B30", "#2E0C0A"}
        };
        for (int i = 0; i < data.length; i++) {
            TextView chip = a.text("", style == 3 ? 8.5f : 9f, 0xFFFFFFFF);
            chip.setTypeface(null, Typeface.BOLD);
            chip.setSingleLine(true);
            chip.setIncludeFontPadding(false);
            chip.setText(data[i][0] + " " + data[i][1]);
            applyRatingChipStyle(a, chip, style, Color.parseColor(data[i][2]), Color.parseColor(data[i][3]));
            chip.setPadding(a.dp(5), a.dp(2), a.dp(5), a.dp(2));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = a.dp(3);
            row.addView(chip, lp);
        }
        return row;
    }

    static void applyRatingChipStyle(MainActivity a, TextView chip, int style, int brand, int darkBrand) {
        int padH = a.dp(8);
        int padV = a.dp(4);
        chip.setPadding(padH, padV, padH, padV);
        chip.setTypeface(null, Typeface.BOLD);
        chip.setElevation(0);
        chip.setRotation(0f);
        boolean dark = MobileTheme.of(a).isDark;
        int surface = dark ? 0xFF0B0D12 : 0xFFFFFFFF;
        int edge = dark ? 0x66FFFFFF : 0x33101418;
        switch (style) {
            case 0: // 经典：现行品牌色块
                chip.setTextColor(dark ? 0xFFFFFFFF : 0xFF0B1320);
                chip.setBackground(
                        a.bg(MobileTheme.withAlpha(brand, dark ? 0x4D : 0x26), 999));
                break;
            case 1: // 玻璃拟态
                chip.setTextColor(MobileTheme.of(a).textPrimary);
                chip.setBackground(outlinedBg(a, dark ? 0x3814181F : 0x14FFFFFF, a.dp(1), edge, 8));
                break;
            case 2: // 渐变色块
                chip.setTextColor(0xFFFFFFFF);
                GradientDrawable gd =
                        new GradientDrawable(
                                GradientDrawable.Orientation.TOP_BOTTOM,
                                new int[] {brand, darkBrand});
                gd.setCornerRadius(a.dp(8));
                chip.setBackground(gd);
                break;
            case 3: // 像素游戏
                chip.setTypeface(Typeface.MONOSPACE);
                chip.setTextColor(brand);
                chip.setBackground(outlinedBg(a, surface, a.dp(1), brand, 1));
                break;
            case 4: // 票根胶片
                chip.setTextColor(0xFFFFFFFF);
                chip.setBackground(outlinedBg(a, darkBrand, a.dp(1), brand, 2));
                break;
            case 5: // 手绘涂鸦
                chip.setTextColor(dark ? 0xFFFFFFFF : darkBrand);
                chip.setBackground(outlinedBg(a, surface, a.dp(1), brand, 7));
                chip.setRotation(-2f);
                break;
            case 6: // 霓虹发光
                chip.setTextColor(brand);
                chip.setBackground(outlinedBg(a, surface, a.dp(1), brand, 8));
                break;
            case 7: // 徽章拟物
            default:
                chip.setTextColor(0xFFFFFFFF);
                chip.setBackground(outlinedBg(a, brand, a.dp(1), 0xAAFFFFFF, 999));
                break;
        }
    }

    /** Restyles ratings chips in detail page according to rating_badge_style. */
    static void applyRatingStyleToDetail(MainActivity a, ViewGroup ratingRow) {
        if (a == null || ratingRow == null) return;
        int style = ratingBadgeStyle(a);
        for (int i = 0; i < ratingRow.getChildCount(); i++) {
            View v = ratingRow.getChildAt(i);
            if (!(v instanceof TextView)) continue;
            TextView tv = (TextView) v;
            Object tag = tv.getTag();
            if (!(tag instanceof String)) continue;
            String t = (String) tag;
            int brand = t.contains("rt") ? 0xFFFF3B30 : 0xFF10B981;
            int dark = t.contains("rt") ? 0xFF2E0C0A : 0xFF06281E;
            applyRatingChipStyle(a, tv, style, brand, dark);
        }
    }

    static View buildIconStyleRow(MainActivity a, Runnable onChanged) {
        LinearLayout outer = a.vertical();
        outer.setPadding(a.dp(14), a.dp(12), a.dp(14), a.dp(10));
        outer.setTag("ms-icon-style");
        outer.addView(
                coloredRowHeader(
                        a,
                        0xFFFF9F0A,
                        MobileIcons.IC_PALETTE,
                        "图标风格",
                        iconColorStyle(a) == 0 ? "彩色徽章" : "无色单色"),
                new LinearLayout.LayoutParams(-1, -2));
        a.gap(outer, 8);
        outer.addView(
                MobileSectionGroup.segmentedControl(
                        a,
                        new String[] {"彩色", "无色"},
                        null,
                        iconColorStyle(a),
                        idx -> {
                            a.mobilePrefs().edit().putInt(Prefs.MOBILE_ICON_COLOR_STYLE, idx).apply();
                            MobileRootShell.applyAppearanceNow(a);
                            if (onChanged != null) onChanged.run();
                        }),
                new LinearLayout.LayoutParams(-1, -2));
        return outer;
    }

    static View buildNavOrderRow(MainActivity a, Runnable onChanged) {
        String order = navOrderDisplay(a);
        LinearLayout row =
                MobileSectionGroup.navRow(
                        a,
                        MobileIcons.IC_SORT,
                        0xFF007AFF,
                        "导航栏排序与隐藏",
                        order,
                        () -> showNavOrderSheet(a, onChanged));
        row.setTag("ms-nav-order");
        replaceBadge(row, 0xFF007AFF, MobileIcons.IC_SORT);
        return row;
    }

    static String navOrderDisplay(MainActivity a) {
        StringBuilder sb = new StringBuilder();
        Set<Integer> hidden = navHidden(a);
        for (int tab : navOrder(a)) {
            if (sb.length() > 0) sb.append(" · ");
            sb.append(DOCK_TAB_NAMES[tab]);
        }
        sb.append("（已隐藏 ").append(hidden.size()).append(" 个）");
        return sb.toString();
    }

    static View buildDockIconOnlyRow(MainActivity a, Runnable onChanged) {
        LinearLayout row =
                MobileSectionGroup.toggleRow(
                        a,
                        MobileIcons.IC_SWITCH_SOURCE,
                        0xFF007AFF,
                        "纯图标导航",
                        dockIconOnly(a),
                        next -> {
                            a.mobilePrefs().edit().putBoolean(Prefs.DOCK_ICON_ONLY, next).apply();
                            MobileRootShell.applyAppearanceNow(a);
                            if (onChanged != null) onChanged.run();
                        });
        row.setTag("ms-dock-icon-only");
        replaceBadge(row, 0xFF007AFF, MobileIcons.IC_SWITCH_SOURCE);
        return row;
    }

    static void showNavOrderSheet(MainActivity a, Runnable onChanged) {
        final MobileTheme.Palette p = MobileTheme.of(a);
        LinearLayout content = a.vertical();
        TextView desc =
                a.text(
                        "长按拖动排序，开关控制是否显示，点保存后导航栏立即重建生效。导航最多显示 6 个、至少保留 1 个；首页（发现）锁定不能隐藏；被隐藏的页面在抽屉快捷入口里保留入口。搜索按钮固定分离，不参与排序与隐藏。",
                        12.5f,
                        p.textSecondary);
        desc.setPadding(a.dp(4), 0, a.dp(4), a.dp(14));
        content.addView(desc, new LinearLayout.LayoutParams(-1, -2));

        final List<Integer> order = new ArrayList<Integer>();
        for (int t : navOrder(a)) order.add(t);
        final Set<Integer> hidden = navHidden(a);
        final LinearLayout list = a.vertical();
        content.addView(list, new LinearLayout.LayoutParams(-1, -2));

        final Runnable[] refresh = new Runnable[1];
        refresh[0] =
                () -> {
                    list.removeAllViews();
                    for (int i = 0; i < order.size(); i++) {
                        final int idx = i;
                        final int tab = order.get(i);
                        final boolean isHidden = hidden.contains(tab);
                        final LinearLayout row = a.row();
                        row.setGravity(Gravity.CENTER_VERTICAL);
                        row.setMinimumHeight(a.dp(58));
                        row.setPadding(a.dp(12), a.dp(8), a.dp(12), a.dp(8));
                        row.setBackground(a.bg(p.isDark ? 0xFF20232D : 0xFFEFF2F7, 14));
                        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
                        rlp.bottomMargin = a.dp(8);
                        View handle = MobileIcons.create(a, MobileIcons.IC_MENU, 16f, p.textTertiary);
                        row.addView(handle, new LinearLayout.LayoutParams(a.dp(24), -2));
                        row.addView(
                                MobileIcons.create(a, MobileRootShell.TAB_ICON_IDS[tab], 18f, p.textPrimary),
                                new LinearLayout.LayoutParams(a.dp(22), a.dp(22)));
                        TextView name = a.text(DOCK_TAB_NAMES[tab], 15f, p.textPrimary);
                        name.setPadding(a.dp(10), 0, 0, 0);
                        row.addView(name, new LinearLayout.LayoutParams(0, -2, 1f));
                        boolean locked = tab == MobileRootShell.TAB_HOME;
                        TextView state =
                                a.text(
                                        locked ? "首页锁定" : (isHidden ? "隐藏" : "显示"),
                                        12.5f,
                                        locked ? 0xFFFF9F0A : p.textSecondary);
                        row.addView(state, new LinearLayout.LayoutParams(-2, -2));
                        UiWidgets.IosSwitchView sw = new UiWidgets.IosSwitchView(a, !isHidden);
                        sw.setEnabled(!locked);
                        row.addView(sw, new LinearLayout.LayoutParams(a.dp(48), a.dp(28)));
                        sw.setOnClickListener(
                                v -> {
                                    if (locked) return;
                                    boolean show = !sw.isChecked();
                                    if (!show) {
                                        if (order.size() - hidden.size() <= 1) {
                                            a.toast("至少保留 1 个导航入口");
                                            return;
                                        }
                                        hidden.add(tab);
                                    } else {
                                        if (order.size() - hidden.size() >= 6) {
                                            a.toast("导航栏最多显示 6 个，请先隐藏一个");
                                            return;
                                        }
                                        hidden.remove(tab);
                                    }
                                    refresh[0].run();
                                });
                        final float[] startY = {-1};
                        handle.setOnTouchListener(
                                (v, ev) -> {
                                    if (ev.getAction() == MotionEvent.ACTION_DOWN) {
                                        startY[0] = ev.getRawY();
                                        return true;
                                    }
                                    if (ev.getAction() == MotionEvent.ACTION_MOVE && startY[0] >= 0) {
                                        float delta = ev.getRawY() - startY[0];
                                        int step = Math.round(delta / Math.max(1, a.dp(66)));
                                        int target = Math.max(0, Math.min(order.size() - 1, idx + step));
                                        if (target != idx) {
                                            int moved = order.remove(idx);
                                            order.add(target, moved);
                                            startY[0] = ev.getRawY();
                                            refresh[0].run();
                                        }
                                        return true;
                                    }
                                    startY[0] = -1;
                                    return true;
                                });
                        list.addView(row, rlp);
                    }
                };
        refresh[0].run();
        final MobileBottomSheet.SheetHandle[] handle = new MobileBottomSheet.SheetHandle[1];
        handle[0] =
                MobileBottomSheet.showHandle(
                        a,
                        "导航栏排序与隐藏",
                        "拖动左侧把手调整顺序，开关控制显示",
                        "保存",
                        () -> {
                            int[] arr = new int[order.size()];
                            for (int i = 0; i < order.size(); i++) arr[i] = order.get(i);
                            saveNavConfig(a, arr, hidden);
                            if (handle[0] != null) handle[0].dismiss();
                            MobileRootShell.show(a);
                            a.toast("导航栏已更新");
                            if (onChanged != null) onChanged.run();
                        },
                        content,
                        true);
    }

    // ---------------------------------------------------------------------
    // SOURCES & LIVE + INTERFACE POPUP BLOCK
    // ---------------------------------------------------------------------
    static View buildInterfacePopupBlock(MainActivity a, Runnable onChanged) {
        List<View> rows = new ArrayList<View>();
        rows.add(
                coloredToggle(
                        a,
                        0xFFFF9F0A,
                        MobileIcons.IC_BELL,
                        "屏蔽接口弹窗通知",
                        Prefs.PLUGIN_STARTUP_NOTICE_BLOCK,
                        true,
                        "ms-plugin-startup-block",
                        onChanged));
        rows.add(
                coloredToggle(
                        a,
                        0xFFFF9F0A,
                        MobileIcons.IC_BELL,
                        "屏蔽弹幕获取通知",
                        Prefs.PLUGIN_DANMAKU_NOTICE_BLOCK,
                        true,
                        "ms-plugin-danmaku-block",
                        onChanged));
        String kw = noticeKeywords(a);
        LinearLayout kwRow =
                MobileSectionGroup.navRow(
                        a,
                        MobileIcons.IC_FILTER,
                        0xFF14B8A6,
                        "自定义屏蔽关键词",
                        TextUtils.isEmpty(kw) ? "未添加" : kw.split("[\n,，;；]+").length + " 个",
                        () -> showKeywordsSheet(a, onChanged));
        kwRow.setTag("ms-plugin-notice-keywords");
        replaceBadge(kwRow, 0xFF14B8A6, MobileIcons.IC_FILTER);
        rows.add(kwRow);
        return MobileSectionGroup.create(
                a,
                "接口弹窗与提示",
                "只屏蔽接口自带提示，不影响登录/扫码等弹窗，会有些许漏的。",
                rows);
    }

    static void showKeywordsSheet(MainActivity a, Runnable onChanged) {
        final MobileTheme.Palette p = MobileTheme.of(a);
        LinearLayout content = a.vertical();
        content.setPadding(0, 0, 0, a.dp(6));
        TextView sub =
                a.text(
                        "只针对接口（JAR）弹窗\n每行一个关键词，命中即屏蔽（需开上方开关）接口的设置、登录、扫码等交互弹窗仍会放行。单个字不生效。",
                        13f,
                        p.textSecondary);
        sub.setPadding(a.dp(4), 0, a.dp(4), a.dp(12));
        content.addView(sub, new LinearLayout.LayoutParams(-1, -2));
        final EditText edit = new EditText(a);
        edit.setText(noticeKeywords(a));
        edit.setHint("例如：\n加群\n赞助\n引流广告");
        edit.setMinLines(5);
        edit.setGravity(Gravity.TOP | Gravity.START);
        edit.setTextColor(p.textPrimary);
        edit.setHintTextColor(p.textTertiary);
        edit.setBackground(a.bg(p.isDark ? 0xFF20232D : 0xFFEFF2F7, 12));
        edit.setPadding(a.dp(14), a.dp(12), a.dp(14), a.dp(12));
        content.addView(edit, new LinearLayout.LayoutParams(-1, a.dp(180)));
        final MobileBottomSheet.SheetHandle[] handle = new MobileBottomSheet.SheetHandle[1];
        handle[0] =
                MobileBottomSheet.showHandle(
                        a,
                        "自定义屏蔽关键词",
                        "每行一个关键词",
                        "保存关键词",
                        () -> {
                            a.mobilePrefs()
                                    .edit()
                                    .putString(
                                            Prefs.PLUGIN_NOTICE_BLOCK_KEYWORDS,
                                            edit.getText() == null
                                                    ? ""
                                                    : edit.getText().toString().trim())
                                    .apply();
                            if (handle[0] != null) handle[0].dismiss();
                            a.toast("关键词已保存");
                            if (onChanged != null) onChanged.run();
                        },
                        content,
                        true);
    }

    static View buildSourceAndLiveAddRows(MainActivity a, Runnable onReload) {
        LinearLayout wrap = a.vertical();
        List<View> rows = new ArrayList<View>();
        rows.add(
                taggedNav(
                        a,
                        "ms-url-import",
                        0xFF10B981,
                        MobileIcons.IC_LINK,
                        "导入订阅或片源",
                        a.configOrigin.isEmpty() ? "未导入" : "已导入",
                        () -> UiWidgets.showMobileImportDialog(a)));
        rows.add(
                taggedNav(
                        a,
                        "ms-live-import",
                        0xFFFF9F0A,
                        MobileIcons.IC_LIVE,
                        "电视直播源管理",
                        "M3U / TXT",
                        () -> SourceController.showLiveImportDialog(a)));
        wrap.addView(
                MobileSectionGroup.create(a, "片源与直播添加", null, rows),
                new LinearLayout.LayoutParams(-1, -2));
        return wrap;
    }

    // ---------------------------------------------------------------------
    // SHARED ROW HELPERS
    // ---------------------------------------------------------------------
    private static LinearLayout coloredRowHeader(
            MainActivity a, int tint, int icon, String title, String value) {
        LinearLayout row = a.row();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(
                JankyBadgePacks.coloredBadge(a, iconTint(a, tint), icon),
                new LinearLayout.LayoutParams(a.dp(34), a.dp(34)));
        TextView label = a.text(title, 15f, MobileTheme.of(a).textPrimary);
        label.setPadding(a.dp(12), 0, 0, 0);
        row.addView(label, new LinearLayout.LayoutParams(0, -2, 1f));
        if (!TextUtils.isEmpty(value)) {
            TextView val = a.text(value, 13f, MobileTheme.of(a).textTertiary);
            row.addView(val, new LinearLayout.LayoutParams(-2, -2));
        }
        return row;
    }

    private static void replaceBadge(View row, int tint, int icon) {
        View b = row.findViewWithTag("section-badge");
        if (!(b instanceof FrameLayout)) return;
        FrameLayout box = (FrameLayout) b;
        MainActivity a = (MainActivity) row.getContext();
        int resolved = iconTint(a, tint);
        box.removeAllViews();
        box.setBackground(a.bg(resolved, 10));
        box.addView(
                MobileIcons.create(a, icon, 16f, 0xFFFFFFFF),
                new FrameLayout.LayoutParams(a.dp(16), a.dp(16), Gravity.CENTER));
    }

    private static View coloredToggle(
            MainActivity a,
            int tint,
            int icon,
            String title,
            final String key,
            boolean def,
            String tag,
            Runnable onChanged) {
        LinearLayout row =
                MobileSectionGroup.toggleRow(
                        a,
                        icon,
                        tint,
                        title,
                        a.mobilePrefs().getBoolean(key, def),
                        next -> {
                            a.mobilePrefs().edit().putBoolean(key, next).apply();
                            if (onChanged != null) onChanged.run();
                        });
        row.setTag(tag);
        replaceBadge(row, tint, icon);
        return row;
    }

    private static View coloredNav(
            MainActivity a, int tint, int icon, String title, String value, Runnable onClick) {
        LinearLayout row = MobileSectionGroup.navRow(a, icon, tint, title, value, onClick);
        replaceBadge(row, tint, icon);
        return row;
    }

    private static View taggedNav(
            MainActivity a,
            String tag,
            int tint,
            int icon,
            String title,
            String value,
            Runnable onClick) {
        LinearLayout row = (LinearLayout) coloredNav(a, tint, icon, title, value, onClick);
        row.setTag(tag);
        return row;
    }

    private static GradientDrawable outlinedBg(
            MainActivity a, int fill, int strokePx, int strokeColor, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(a.dp(radiusDp));
        d.setStroke(Math.max(1, strokePx), strokeColor);
        return d;
    }
}
