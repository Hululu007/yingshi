package yysj.ooook.cn;

import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import okhttp3.HttpUrl;
import org.json.JSONArray;
import org.json.JSONObject;
/* loaded from: classes3.dex */
public final class ParseSourcesPage {
    public static final String AUTO_SELECT_NAME = "自动选择";
    public static final int DEFAULT_TYPE = 1;
    public static final String INDEX_KEY = "ms-parse-sources";
    static final int MAX_REMOVED_PARSES = 1000;
    static final int MAX_USER_PARSES = 100;
    private static Runnable activeRefresh;

    private ParseSourcesPage() {
    }

    /* loaded from: classes3.dex */
    public static final class Row {
        public final boolean autoSelect;
        public final String extJson;
        public final String name;
        public final int type;
        public final String url;
        public final boolean userAdded;

        public Row(String str, String str2, int i, boolean z, String str3) {
            this(str, str2, i, z, false, str3);
        }

        private Row(String str, String str2, int i, boolean z, boolean z2, String str3) {
            this.name = str == null ? "" : str;
            this.url = str2 == null ? "" : str2;
            this.type = i;
            this.userAdded = z;
            this.autoSelect = z2;
            this.extJson = (str3 == null || str3.trim().isEmpty()) ? "{}" : str3.trim();
        }

        public static Row autoSelect() {
            return new Row("自动选择", "", -1, false, true, "{}");
        }

        public String identity() {
            return ParseSourcesPage.identityOf(this.name, this.url);
        }
    }

    public static String identityOf(String str, String str2) {
        StringBuilder sb = new StringBuilder();
        if (str == null) {
            str = "";
        }
        sb.append(str);
        sb.append("\n");
        if (str2 == null) {
            str2 = "";
        }
        sb.append(str2);
        return sb.toString();
    }

    public static String typeLabel(int i) {
        if (i == 0) {
            return "网页解析";
        }
        if (i == 1 || i == 2 || i == 3) {
            return "JSON 解析";
        }
        return ParseSources.GENERIC_NAME;
    }

    public static String sourceLabel(boolean z) {
        return z ? "自己加的" : "接口自带";
    }

    public static String defaultNameForUrl(String str) {
        String coreNameForUrl;
        return (str == null || (coreNameForUrl = SourceController.coreNameForUrl(str)) == null || coreNameForUrl.isEmpty()) ? "自定义解析" : coreNameForUrl;
    }

    public static List<Row> listParses(List<Cms.Parse> list, String str, String str2) {
        return rowsOf(ParseSources.collect(list, (File) null, str, str2));
    }

    public static List<Row> visibleRows(MainActivity mainActivity) {
        return rowsOf(collectParses(mainActivity));
    }

    static ParseSources.Collected collectParses(MainActivity mainActivity) {
        if (mainActivity == null) {
            return ParseSources.collect((List<Cms.Parse>) null, (File) null, HttpUrl.PATH_SEGMENT_ENCODE_SET_URI, HttpUrl.PATH_SEGMENT_ENCODE_SET_URI);
        }
        return ParseSources.collect((mainActivity.config == null || mainActivity.config.parses == null) ? null : mainActivity.config.parses, mainActivity.configStore != null ? mainActivity.configStore.directory : null, mainActivity.mobilePrefs().getString(Prefs.USER_PARSES, HttpUrl.PATH_SEGMENT_ENCODE_SET_URI), mainActivity.mobilePrefs().getString(Prefs.REMOVED_PARSES, HttpUrl.PATH_SEGMENT_ENCODE_SET_URI));
    }

    public static List<Row> rowsOf(ParseSources.Collected collected) {
        ArrayList arrayList = new ArrayList();
        arrayList.add(Row.autoSelect());
        if (collected != null && collected.parses != null) {
            for (Cms.Parse parse : collected.parses) {
                if (parse != null) {
                    String trim = parse.url == null ? "" : parse.url.trim();
                    if (!trim.isEmpty()) {
                        arrayList.add(new Row(ParseSources.nameOf(parse), trim, parse.type, collected.isUserAdded(parse), parse.ext == null ? "{}" : parse.ext.toString()));
                    }
                }
            }
        }
        return arrayList;
    }

    /* JADX WARN: Removed duplicated region for block: B:49:0x008a A[EXC_TOP_SPLITTER, SYNTHETIC] */
    public static java.util.List<Row> loadUserParses(java.lang.String raw) {
        java.util.List<Row> rows = new java.util.ArrayList<>();
        if (raw == null || raw.trim().isEmpty()) return rows;
        try {
            JSONArray arr = new JSONArray(raw.trim());
            java.util.Set<String> seen = new java.util.LinkedHashSet<>();
            for (int i = 0; i < arr.length() && rows.size() < 100; i++) {
                try {
                    JSONObject obj = arr.optJSONObject(i);
                    if (obj == null) continue;
                    String url = obj.optString("url", "").trim();
                    if (url.isEmpty() || Prefs.sanitizeHttpUrl(url) == null || !seen.add(url)) {
                        continue;
                    }
                    String name = obj.optString("name", "").trim();
                    if (name.isEmpty()) name = defaultNameForUrl(url);
                    int type = obj.optInt("type", 1);
                    if (type < 0 || type > 3) type = 1;
                    String extJson = "{}";
                    if (obj.has("ext")) {
                        Object ext = obj.opt("ext");
                        if (ext instanceof JSONObject) extJson = ext.toString();
                        else if (ext instanceof String) extJson = (String) ext;
                    }
                    rows.add(new Row(name, url, type, true, extJson));
                } catch (Exception ignored) {
                }
            }
        } catch (Exception ignored) {
        }
        return rows;
    }

    public static java.lang.String saveUserParses(java.util.List<Row> rows) {
        JSONArray arr = new JSONArray();
        if (rows != null) {
            java.util.Set<String> seen = new java.util.LinkedHashSet<>();
            for (Row row : rows) {
                if (row == null || row.url == null) continue;
                String url = row.url.trim();
                if (url.isEmpty() || Prefs.sanitizeHttpUrl(url) == null || !seen.add(url)) continue;
                try {
                    JSONObject obj = new JSONObject();
                    obj.put("name", row.name == null ? "" : row.name.trim());
                    obj.put("type", row.type);
                    obj.put("url", url);
                    try {
                        obj.put("ext", new JSONObject(row.extJson == null ? "{}" : row.extJson));
                    } catch (Exception ignored) {
                        obj.put("ext", new JSONObject());
                    }
                    arr.put(obj);
                } catch (Exception ignored) {
                }
            }
        }
        return arr.toString();
    }

    public static Set<String> loadRemoved(String str) {
        int indexOf;
        LinkedHashSet linkedHashSet = new LinkedHashSet();
        if (str != null && !str.trim().isEmpty()) {
            try {
                JSONArray jSONArray = new JSONArray(str.trim());
                for (int i = 0; i < jSONArray.length() && linkedHashSet.size() < 1000; i++) {
                    String optString = jSONArray.optString(i, null);
                    if (optString != null && (indexOf = optString.indexOf(10)) > 0 && indexOf != optString.length() - 1) {
                        String trim = optString.substring(0, indexOf).trim();
                        String trim2 = optString.substring(indexOf + 1).trim();
                        if (!trim.isEmpty() && Prefs.sanitizeHttpUrl(trim2) != null) {
                            linkedHashSet.add(trim + "\n" + trim2);
                        }
                    }
                }
            } catch (Exception unused) {
            }
        }
        return linkedHashSet;
    }

    public static String saveRemoved(Set<String> set) {
        JSONArray jSONArray = new JSONArray();
        if (set != null) {
            for (String str : set) {
                if (str != null && str.indexOf(10) > 0) {
                    jSONArray.put(str);
                }
            }
        }
        return jSONArray.toString();
    }

    public static String validateNewParse(String str, String str2) {
        String trim = str2 == null ? "" : str2.trim();
        if (trim.isEmpty()) {
            return "请填写解析地址";
        }
        if (Prefs.sanitizeHttpUrl(trim) == null) {
            return "地址须以 http:// 或 https:// 开头，且包含域名";
        }
        if (str == null || str.trim().length() <= 120) {
            return null;
        }
        return "名字不能超过 120 个字";
    }

    public static void show(final MainActivity mainActivity) {
        if (mainActivity == null) {
            return;
        }
        MainActivity.Screen trashScreen = new MainActivity.Screen(new Runnable() { // from class: ParseSourcesPage$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                ParseSourcesPage.renderPage(mainActivity);
            }
        });
        trashScreen.focus = "mobile-parse-sources-page";
        mainActivity.open(trashScreen, true);
    }

    static void refreshActive() {
        Runnable runnable = activeRefresh;
        if (runnable != null) {
            runnable.run();
        }
    }

    public static void setActiveRefresh(Runnable runnable) {
        activeRefresh = runnable;
    }

    public static void clearActiveRefresh(Runnable runnable) {
        if (activeRefresh == runnable) {
            activeRefresh = null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void renderPage(final MainActivity mainActivity) {
        final MobileTheme.Palette of = MobileTheme.of(mainActivity);
        SwipeBackLayout swipeBackLayout = new SwipeBackLayout(mainActivity, new Runnable() { // from class: ParseSourcesPage$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                ParseSourcesPage.lambda$renderPage$1(mainActivity);
            }
        });
        swipeBackLayout.setTag("parse-sources-page");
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
        frameLayout.setTag("parse-sources-back");
        frameLayout.setBackground(MobileTheme.cardBg(mainActivity, 999.0f));
        frameLayout.addView(MobileIcons.create(mainActivity, 10, 18.0f, of.textPrimary), new FrameLayout.LayoutParams(TrashUiKit.dp(mainActivity, 18.0f), TrashUiKit.dp(mainActivity, 18.0f), 17));
        MobileMotion.bindPress(frameLayout, 0.92f);
        frameLayout.setOnClickListener(new View.OnClickListener() { // from class: ParseSourcesPage$$ExternalSyntheticLambda7
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ParseSourcesPage.lambda$renderPage$2(mainActivity, view);
            }
        });
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(TrashUiKit.dp(mainActivity, 38.0f), TrashUiKit.dp(mainActivity, 38.0f));
        layoutParams.rightMargin = TrashUiKit.dp(mainActivity, 12.0f);
        row.addView(frameLayout, layoutParams);
        TextView text = TrashUiKit.text(mainActivity, "解析源管理", 22.0f, of.textPrimary);
        text.setTypeface(null, 1);
        row.addView(text, new LinearLayout.LayoutParams(0, -2, 1.0f));
        vertical.addView(row, new LinearLayout.LayoutParams(-1, -2));
        ScrollView scrollView = new ScrollView(mainActivity);
        mainActivity.scroll = scrollView;
        scrollView.setVerticalScrollBarEnabled(false);
        final LinearLayout vertical2 = TrashUiKit.vertical(mainActivity);
        vertical2.setPadding(TrashUiKit.dp(mainActivity, 16.0f), 0, TrashUiKit.dp(mainActivity, 16.0f), mainActivity.navigationBarHeight() + TrashUiKit.dp(mainActivity, 32.0f));
        scrollView.addView(vertical2, new FrameLayout.LayoutParams(-1, -2));
        vertical.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1.0f));
        if (ComposeSettingsLauncher.tryMountParse(mainActivity, vertical2)) {
            return;
        }
        final LinearLayout vertical3 = TrashUiKit.vertical(mainActivity);
        Runnable runnable = new Runnable() { // from class: ParseSourcesPage.1
            @Override // java.lang.Runnable
            public void run() {
                if (UiCompat.isAttached(vertical2)) {
                    vertical3.removeAllViews();
                    vertical3.addView(ParseSourcesPage.buildListSection(mainActivity, of));
                    vertical3.addView(ParseSourcesPage.buildRemovedSection(mainActivity, of));
                }
            }
        };
        activeRefresh = runnable;
        vertical2.addView(vertical3, new LinearLayout.LayoutParams(-1, -2));
        runnable.run();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$renderPage$1(MainActivity mainActivity) {
        activeRefresh = null;
        mainActivity.onBackPressed();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$renderPage$2(MainActivity mainActivity, View view) {
        activeRefresh = null;
        mainActivity.onBackPressed();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static LinearLayout buildListSection(final MainActivity mainActivity, MobileTheme.Palette palette) {
        List<Row> visibleRows = visibleRows(mainActivity);
        ArrayList arrayList = new ArrayList();
        arrayList.add(MobileSectionGroup.navRow(mainActivity, 18, MobileSettingsScreen.TINT_BLUE, "添加解析", null, new Runnable() { // from class: ParseSourcesPage$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                ParseSourcesPage.showAddDialog(mainActivity);
            }
        }));
        if (mainActivity.config == null) {
            arrayList.add(infoRow(mainActivity, palette, "当前没有生效的片源配置", "已保存的订阅仍会合并进来；导入片源后当前配置的解析也会出现在这里，自己加的解析不受影响。"));
        }
        for (Row row : visibleRows) {
            arrayList.add(buildParseRow(mainActivity, palette, row));
        }
        return MobileSectionGroup.create(mainActivity, "解析源（" + visibleRows.size() + " 条）", "自动选择排第一：所有 JSON 解析并发竞速，谁快用谁，未指定解析时默认用它。解析源来自所有已导入接口（自动合并）：当前片源配置 + 每个已保存订阅 + 自己加的，按地址去重、最多 100 条；删除只记录在本机，不改源配置；自己加的解析默认 JSON 解析（type=1），只保存在本机。", arrayList);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static LinearLayout buildRemovedSection(final MainActivity mainActivity, MobileTheme.Palette palette) {
        final Set<String> loadRemoved = loadRemoved(mainActivity.mobilePrefs().getString(Prefs.REMOVED_PARSES, HttpUrl.PATH_SEGMENT_ENCODE_SET_URI));
        if (loadRemoved.isEmpty()) {
            LinearLayout vertical = TrashUiKit.vertical(mainActivity);
            TextView text = TrashUiKit.text(mainActivity, "已删除的接口自带解析不再参与播放解析；重新导入该源也不会恢复（若它来自已保存订阅，重新导入该订阅同样不会恢复），重新添加相同地址可恢复。", 12.0f, palette.textSecondary);
            text.setLineSpacing(TrashUiKit.dp(mainActivity, 2.5f), 1.0f);
            text.setPadding(TrashUiKit.dp(mainActivity, 16.0f), 0, TrashUiKit.dp(mainActivity, 16.0f), 0);
            vertical.addView(text, new LinearLayout.LayoutParams(-1, -2));
            return vertical;
        }
        ArrayList arrayList = new ArrayList();
        arrayList.add(MobileSectionGroup.navRow(mainActivity, 16, MobileSettingsScreen.TINT_GREEN, "恢复全部已删除的解析", loadRemoved.size() + " 条", new Runnable() { // from class: ParseSourcesPage$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                MainActivity mainActivity2 = mainActivity;
                Set set = loadRemoved;
                MobileBottomSheet.showConfirm(mainActivity2, "恢复已删除的解析？", "将恢复全部 " + set.size() + " 条已删除的接口自带解析。", "恢复", false, new Runnable() { // from class: ParseSourcesPage$$ExternalSyntheticLambda5
                    @Override // java.lang.Runnable
                    public final void run() {
                        ParseSourcesPage.lambda$buildRemovedSection$4(mainActivity);
                    }
                });
            }
        }));
        return MobileSectionGroup.create(mainActivity, "已删除（" + loadRemoved.size() + " 条）", "已删除的解析不再参与播放解析；重新导入该源也不会恢复，重新添加相同地址、或点上面恢复全部，可恢复。", arrayList);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$buildRemovedSection$4(MainActivity mainActivity) {
        mainActivity.mobilePrefs().edit().putString(Prefs.REMOVED_PARSES, HttpUrl.PATH_SEGMENT_ENCODE_SET_URI).apply();
        clearDeletionTombstonePrefix();
        mainActivity.toast("已恢复全部已删除的解析");
        refreshActive();
    }

    private static LinearLayout infoRow(MainActivity mainActivity, MobileTheme.Palette palette, String str, String str2) {
        LinearLayout row = TrashUiKit.row(mainActivity);
        row.setGravity(16);
        row.setPadding(TrashUiKit.dp(mainActivity, 14.0f), TrashUiKit.dp(mainActivity, 12.0f), TrashUiKit.dp(mainActivity, 14.0f), TrashUiKit.dp(mainActivity, 12.0f));
        LinearLayout vertical = TrashUiKit.vertical(mainActivity);
        vertical.addView(TrashUiKit.text(mainActivity, str, 15.0f, palette.textPrimary));
        vertical.addView(TrashUiKit.text(mainActivity, str2, 12.0f, palette.textSecondary));
        row.addView(vertical, new LinearLayout.LayoutParams(0, -2, 1.0f));
        return row;
    }

    private static LinearLayout buildParseRow(final MainActivity mainActivity, MobileTheme.Palette palette, final Row row) {
        LinearLayout row2 = TrashUiKit.row(mainActivity);
        row2.setGravity(16);
        row2.setPadding(TrashUiKit.dp(mainActivity, 14.0f), TrashUiKit.dp(mainActivity, 12.0f), TrashUiKit.dp(mainActivity, 14.0f), TrashUiKit.dp(mainActivity, 12.0f));
        row2.addView(MobileIcons.badge(mainActivity, 94, row.userAdded ? MobileSettingsScreen.TINT_GREEN : MobileSettingsScreen.TINT_BLUE, 28, 15), new LinearLayout.LayoutParams(TrashUiKit.dp(mainActivity, 28.0f), TrashUiKit.dp(mainActivity, 28.0f)));
        LinearLayout vertical = TrashUiKit.vertical(mainActivity);
        vertical.setPadding(TrashUiKit.dp(mainActivity, 12.0f), 0, TrashUiKit.dp(mainActivity, 8.0f), 0);
        TextView text = TrashUiKit.text(mainActivity, row.name, 15.0f, palette.textPrimary);
        text.setSingleLine(true);
        text.setEllipsize(TextUtils.TruncateAt.END);
        vertical.addView(text);
        if (row.autoSelect) {
            TextView text2 = TrashUiKit.text(mainActivity, "并发竞速，谁快用谁", 12.0f, palette.textSecondary);
            text2.setSingleLine(true);
            text2.setEllipsize(TextUtils.TruncateAt.END);
            vertical.addView(text2);
            TextView text3 = TrashUiKit.text(mainActivity, "默认选择 · 排第一", 11.0f, palette.textTertiary);
            text3.setSingleLine(true);
            text3.setEllipsize(TextUtils.TruncateAt.END);
            vertical.addView(text3);
        } else {
            TextView text4 = TrashUiKit.text(mainActivity, row.url, 12.0f, palette.textSecondary);
            text4.setSingleLine(true);
            text4.setEllipsize(TextUtils.TruncateAt.END);
            vertical.addView(text4);
            TextView text5 = TrashUiKit.text(mainActivity, sourceLabel(row.userAdded) + MotionTokens.LITE_BADGE_SEPARATOR + typeLabel(row.type) + " · type " + row.type, 11.0f, palette.textTertiary);
            text5.setSingleLine(true);
            text5.setEllipsize(TextUtils.TruncateAt.END);
            vertical.addView(text5);
        }
        row2.addView(vertical, new LinearLayout.LayoutParams(0, -2, 1.0f));
        String string = mainActivity.mobilePrefs().getString(Prefs.SELECTED_PARSE, "");
        if (!row.autoSelect ? !(string == null || !string.equals(row.identity())) : !(string != null && !string.isEmpty())) {
            TextView text6 = TrashUiKit.text(mainActivity, "使用中", 13.0f, palette.accent);
            text6.setSingleLine(true);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
            layoutParams.rightMargin = TrashUiKit.dp(mainActivity, 6.0f);
            row2.addView(text6, layoutParams);
        }
        if (!row.autoSelect) {
            TextView smallAction = smallAction(mainActivity, palette, "删除");
            smallAction.setTextColor(palette.danger);
            smallAction.setOnClickListener(new View.OnClickListener() { // from class: ParseSourcesPage$$ExternalSyntheticLambda4
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    ParseSourcesPage.confirmDelete(mainActivity, row);
                }
            });
            row2.addView(smallAction, new LinearLayout.LayoutParams(-2, -2));
        }
        MobileSectionGroup.bindPressHighlight(row2, palette.bgPressed);
        return row2;
    }

    public static void confirmDelete(final MainActivity mainActivity, final Row row) {
        String str;
        if (row.userAdded) {
            str = "将从你的解析列表中移除“" + row.name + "”。";
        } else {
            str = "将不再使用接口自带的解析“" + row.name + "”。源配置本身不变，重新添加相同地址可恢复。";
        }
        MobileBottomSheet.showConfirm(mainActivity, "删除解析？", str, "删除", true, new Runnable() { // from class: ParseSourcesPage$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                ParseSourcesPage.lambda$confirmDelete$7(mainActivity, row);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$confirmDelete$7(MainActivity mainActivity, Row row) {
        deleteRow(mainActivity, row);
        mainActivity.toast("已删除解析：" + row.name);
        refreshActive();
    }

    static void deleteRow(MainActivity mainActivity, Row row) {
        if (mainActivity == null || row == null || row.autoSelect) {
            return;
        }
        LinkedHashMap linkedHashMap = new LinkedHashMap();
        linkedHashMap.put(parseKey(row.identity()), Long.valueOf(System.currentTimeMillis()));
        recordDeletionTombstones();
        if (row.userAdded) {
            ArrayList arrayList = new ArrayList();
            for (Row row2 : loadUserParses(mainActivity.mobilePrefs().getString(Prefs.USER_PARSES, HttpUrl.PATH_SEGMENT_ENCODE_SET_URI))) {
                if (!row2.identity().equals(row.identity()) && !row2.url.equals(row.url)) {
                    arrayList.add(row2);
                }
            }
            mainActivity.mobilePrefs().edit().putString(Prefs.USER_PARSES, saveUserParses(arrayList)).apply();
        } else {
            Set<String> loadRemoved = loadRemoved(mainActivity.mobilePrefs().getString(Prefs.REMOVED_PARSES, HttpUrl.PATH_SEGMENT_ENCODE_SET_URI));
            if (loadRemoved.add(row.identity())) {
                while (loadRemoved.size() > 1000) {
                    loadRemoved.remove(loadRemoved.iterator().next());
                }
                mainActivity.mobilePrefs().edit().putString(Prefs.REMOVED_PARSES, saveRemoved(loadRemoved)).apply();
            }
        }
        String string = mainActivity.mobilePrefs().getString(Prefs.SELECTED_PARSE, "");
        if (string == null || !string.equals(row.identity())) {
            return;
        }
        mainActivity.mobilePrefs().edit().putString(Prefs.SELECTED_PARSE, "").apply();
    }

    public static void showAddDialog(final MainActivity mainActivity) {
        final EditText editText = new EditText(mainActivity);
        editText.setSingleLine(true);
        editText.setHint("名字（可不填，自动取域名）");
        editText.setInputType(97);
        final EditText editText2 = new EditText(mainActivity);
        editText2.setSingleLine(true);
        editText2.setHint("解析地址，如 https://jx.example.com/?url=");
        editText2.setInputType(17);
        LinearLayout vertical = TrashUiKit.vertical(mainActivity);
        vertical.setPadding(TrashUiKit.dp(mainActivity, 20.0f), TrashUiKit.dp(mainActivity, 8.0f), TrashUiKit.dp(mainActivity, 20.0f), 0);
        vertical.addView(editText, new LinearLayout.LayoutParams(-1, -2));
        TrashUiKit.gap(mainActivity, vertical, 10);
        vertical.addView(editText2, new LinearLayout.LayoutParams(-1, -2));
        TextView text = TrashUiKit.text(mainActivity, "类型：JSON 解析（type=1）", 12.0f, MobileTheme.of(mainActivity).textSecondary);
        text.setPadding(0, TrashUiKit.dp(mainActivity, 8.0f), 0, 0);
        vertical.addView(text, new LinearLayout.LayoutParams(-1, -2));
        final AppDialog show = new AppDialog.Builder(mainActivity).setTitle("添加解析").setMessage("只保存在本机。地址须以 http:// 或 https:// 开头。").setView(vertical).setNegativeButton("取消", null).setPositiveButton("添加", null).show();
        show.getButton(-1).setOnClickListener(new View.OnClickListener() { // from class: ParseSourcesPage$$ExternalSyntheticLambda2
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                ParseSourcesPage.lambda$showAddDialog$8(editText, editText2, mainActivity, show, view);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public static /* synthetic */ void lambda$showAddDialog$8(EditText editText, EditText editText2, MainActivity mainActivity, AppDialog appDialog, View view) {
        String str;
        String validateNewParse = validateNewParse(editText.getText().toString(), editText2.getText().toString());
        if (validateNewParse != null) {
            editText2.setError(validateNewParse);
            return;
        }
        String sanitizeHttpUrl = Prefs.sanitizeHttpUrl(editText2.getText().toString().trim());
        String trim = editText.getText().toString().trim();
        if (trim.isEmpty()) {
            trim = defaultNameForUrl(sanitizeHttpUrl);
        }
        for (Row row : visibleRows(mainActivity)) {
            if (row.url.equals(sanitizeHttpUrl)) {
                editText2.setError("该解析地址已在列表中");
                return;
            }
        }
        Set<String> loadRemoved = loadRemoved(mainActivity.mobilePrefs().getString(Prefs.REMOVED_PARSES, HttpUrl.PATH_SEGMENT_ENCODE_SET_URI));
        Iterator<String> it = loadRemoved.iterator();
        while (true) {
            if (!it.hasNext()) {
                str = null;
                break;
            }
            String next = it.next();
            int indexOf = next.indexOf(10);
            if (indexOf > 0 && next.substring(indexOf + 1).equals(sanitizeHttpUrl)) {
                str = next.substring(0, indexOf);
                loadRemoved.remove(next);
                break;
            }
        }
        if (str != null) {
            mainActivity.mobilePrefs().edit().putString(Prefs.REMOVED_PARSES, saveRemoved(loadRemoved)).apply();
            clearDeletionTombstonePrefix();
            appDialog.dismiss();
            StringBuilder sb = new StringBuilder("已恢复接口自带解析：");
            sb.append(str);
            mainActivity.toast(sb.toString());
            refreshActive();
            return;
        }
        List<Row> loadUserParses = loadUserParses(mainActivity.mobilePrefs().getString(Prefs.USER_PARSES, HttpUrl.PATH_SEGMENT_ENCODE_SET_URI));
        if (loadUserParses.size() >= 100) {
            editText2.setError("自己加的解析最多 100 条");
            return;
        }
        loadUserParses.add(new Row(trim, sanitizeHttpUrl, 1, true, "{}"));
        mainActivity.mobilePrefs().edit().putString(Prefs.USER_PARSES, saveUserParses(loadUserParses)).apply();
        clearDeletionTombstonePrefix();
        appDialog.dismiss();
        StringBuilder sb2 = new StringBuilder("已添加解析：");
        sb2.append(trim);
        mainActivity.toast(sb2.toString());
        refreshActive();
    }

    private static String parseKey(String identity) {
        return identity == null ? "" : identity.trim();
    }

    private static void recordDeletionTombstones() {
        // Local parse deletions are tracked by Prefs.REMOVED_PARSES; no cloud tombstone sync here.
    }

    private static void clearDeletionTombstonePrefix() {
        // Local parse deletions are tracked by Prefs.REMOVED_PARSES; no cloud tombstone sync here.
    }

    private static TextView smallAction(MainActivity a, MobileTheme.Palette p, String label) {
        TextView tv = TrashUiKit.text(a, label, 12.5f, p.textPrimary);
        tv.setPadding(a.dp(8), a.dp(4), a.dp(2), a.dp(4));
        return tv;
    }
}
