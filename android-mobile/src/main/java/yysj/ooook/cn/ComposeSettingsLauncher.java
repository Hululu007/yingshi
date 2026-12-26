package yysj.ooook.cn;

import android.widget.LinearLayout;
import android.widget.ScrollView;

/** Java fallback launcher: Compose settings screens are not part of this build. */
final class ComposeSettingsLauncher {
    static final int BADGE_SECTION_MAIN = 0;
    static final int BADGE_SECTION_PREVIEW = 1;
    static final int NODE_SECTION_DETAIL = 1;
    static final int NODE_SECTION_LIST = 0;
    static final int SERVICES_SECTION_DRIVES = 0;
    static final int SERVICES_SECTION_PROXY = 1;
    private ComposeSettingsLauncher() {}
    static boolean tryMountParse(MainActivity a, LinearLayout l) { return false; }
    static boolean tryMountNode(MainActivity a, LinearLayout l, int section) { return false; }
    static boolean tryMountPhp(MainActivity a, LinearLayout l) { return false; }
    static boolean tryMountRoot(MainActivity a, LinearLayout l, String s) { return false; }
    static boolean tryMountAppearance(MainActivity a, LinearLayout l, String s) { return false; }
    static boolean tryMountIconLibrary(MainActivity a, LinearLayout l, ScrollView s) { return false; }
    static boolean tryMountSources(MainActivity a, LinearLayout l, String s) { return false; }
    static boolean tryMountSync(MainActivity a, LinearLayout l, String s) { return false; }
    static boolean tryMountStorage(MainActivity a, LinearLayout l, String s) { return false; }
    static boolean tryMountTmdb(MainActivity a, LinearLayout l, String s) { return false; }
    static boolean tryMountSubtitle(MainActivity a, LinearLayout l, String s) { return false; }
    static boolean tryMountServices(MainActivity a, LinearLayout l, String s, int section) { return false; }
    static boolean tryMountPlayback(MainActivity a, LinearLayout l, String s) { return false; }
    static boolean tryMountAi(MainActivity a, LinearLayout l, String s) { return false; }
    static boolean tryMountBadge(MainActivity a, LinearLayout l, int section) { return false; }
    static boolean tryMountAppIcon(MainActivity a, LinearLayout l) { return false; }
    static boolean tryMountGestureGuide(MainActivity a, LinearLayout l, String s) { return false; }
}
