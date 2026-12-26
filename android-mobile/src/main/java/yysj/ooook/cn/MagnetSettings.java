package yysj.ooook.cn;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import java.util.ArrayList;
import java.util.List;
/* loaded from: classes3.dex */
public final class MagnetSettings {
    private MagnetSettings() {
    }

    public static SharedPreferences prefsFor(Context context) {
        if (context == null) {
            return null;
        }
        try {
            return context.getApplicationContext().getSharedPreferences(Prefs.mobileFileFor(PrivacySpace.active), 0);
        } catch (Throwable unused) {
            return null;
        }
    }

    public static boolean wifiOnly(SharedPreferences sharedPreferences) {
        return sharedPreferences != null && sharedPreferences.getBoolean(Prefs.MAGNET_WIFI_ONLY, false);
    }

    public static int uploadLimitKbps(SharedPreferences sharedPreferences) {
        if (sharedPreferences == null) {
            return 128;
        }
        int i = sharedPreferences.getInt(Prefs.MAGNET_UPLOAD_LIMIT_KBPS, 128);
        if (i < 0) {
            return 0;
        }
        if (i > 1024) {
            return 1024;
        }
        return i;
    }

    public static boolean isWifiConnected(Context context) {
        NetworkInfo activeNetworkInfo;
        if (context == null) {
            return false;
        }
        try {
            ConnectivityManager connectivityManager = (ConnectivityManager) context.getSystemService("connectivity");
            if (connectivityManager == null || (activeNetworkInfo = connectivityManager.getActiveNetworkInfo()) == null || !activeNetworkInfo.isConnected()) {
                return false;
            }
            return activeNetworkInfo.getType() == 1;
        } catch (Throwable unused) {
            return false;
        }
    }

    public static boolean isConnected(Context context) {
        NetworkInfo activeNetworkInfo;
        if (context == null) {
            return false;
        }
        try {
            ConnectivityManager connectivityManager = (ConnectivityManager) context.getSystemService("connectivity");
            if (connectivityManager == null || (activeNetworkInfo = connectivityManager.getActiveNetworkInfo()) == null) {
                return false;
            }
            return activeNetworkInfo.isConnected();
        } catch (Throwable unused) {
            return false;
        }
    }

    /* loaded from: classes3.dex */
    public static final class Engine {
        public final boolean available;
        public final String id;
        public final String name;
        public final String status;

        Engine(String str, String str2, boolean z, String str3) {
            this.id = str;
            this.name = str2;
            this.available = z;
            this.status = str3;
        }
    }

    public static List<Engine> engines() {
        ArrayList arrayList = new ArrayList();
        arrayList.add(new Engine("libtorrent", "libtorrent（默认）", true, "已内置，可直接使用"));
        arrayList.add(new Engine("xunlei", "迅雷下载库（候选）", false, "未启用：没有公开免费 SDK，需注册、实名认证、API Key 并按授权收费；商务确认前不接入，不影响 libtorrent 播放"));
        return arrayList;
    }

    public static String defaultEngineId() {
        return "libtorrent";
    }
}
