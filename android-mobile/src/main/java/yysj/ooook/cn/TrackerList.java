package yysj.ooook.cn;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import kotlin.text.Typography;
/* loaded from: classes3.dex */
public final class TrackerList {
    static final String CACHE_DIR = "tracker-list";
    static final String CACHE_FILE = "best.txt";
    public static final int MAX_TRACKERS_PER_TASK = 25;
    public static final long SUBSCRIPTION_MAX_AGE_MS = 86400000;
    public static final String SUBSCRIPTION_URL = "https://cf.trackerslist.com/best.txt";
    public static final String[] SUBSCRIPTION_FALLBACKS = {"https://raw.githubusercontent.com/XIU2/TrackersListCollection/master/best.txt", "https://cdn.jsdelivr.net/gh/XIU2/TrackersListCollection@master/best.txt"};
    public static final String[] BUILTIN_TRACKERS = {"udp://tracker.opentrackr.org:1337/announce", "udp://open.tracker.cl:1337/announce", "udp://tracker.openbittorrent.com:6969/announce", "udp://tracker.torrent.eu.org:451/announce", "udp://open.stealth.si:80/announce", "udp://tracker.moeking.me:6969/announce", "udp://tracker.tiny-vps.com:6969/announce", "udp://tracker.bittor.pw:1337/announce", "udp://tracker.leechers-paradise.org:6969/announce", "udp://tracker.internetwarriors.net:1337/announce", "udp://tracker.zer0day.to:1337/announce", "udp://tracker.cyberia.is:6969/announce", "udp://tracker2.dler.org:80/announce", "udp://tracker.dutchtracking.nl:6969/announce", "udp://tracker.coppersurfer.tk:6969/announce", "udp://tracker.opentrackr.org:1337/announce", "https://tracker.torrent.eu.org:443/announce", "udp://tracker.openbittorrent.com:80/announce", "udp://tracker.torrent.eu.org:451/announce", "udp://open.stealth.si:80/announce"};
    public static final String[] DHT_BOOTSTRAP_NODES = {"dht.libtorrent.org:25401", "router.bittorrent.com:6881", "router.utorrent.com:6881", "dht.transmissionbt.com:6881", "dht.aelitis.com:6881"};
    private static final Pattern ANNOUNCE_URL = Pattern.compile("^(udp|https?)://[^\\s/:]+(:\\d+)?(/\\S*)?$");

    private TrackerList() {
    }

    public static List<String> parseSubscription(String str) {
        ArrayList arrayList = new ArrayList();
        LinkedHashSet linkedHashSet = new LinkedHashSet();
        if (str == null) {
            return arrayList;
        }
        for (String str2 : str.split("\n")) {
            String trim = str2.trim();
            if (!trim.isEmpty() && !trim.startsWith("#") && ANNOUNCE_URL.matcher(trim).matches() && trim.contains("/announce") && linkedHashSet.add(trim)) {
                arrayList.add(trim);
            }
        }
        return arrayList;
    }

    public static List<String> takeForTask(List<String> list) {
        ArrayList arrayList = new ArrayList();
        if (list == null) {
            return arrayList;
        }
        for (String str : list) {
            if (str != null && !str.trim().isEmpty()) {
                if (!arrayList.contains(str.trim())) {
                    arrayList.add(str.trim());
                }
                if (arrayList.size() >= 25) {
                    break;
                }
            }
        }
        return arrayList;
    }

    public static String withTrackers(String str, List<String> list) throws IOException {
        String[] split;
        if (str == null) {
            throw new IOException("磁力地址为空");
        }
        List<String> takeForTask = takeForTask(list);
        if (takeForTask.isEmpty()) {
            return str;
        }
        LinkedHashSet linkedHashSet = new LinkedHashSet();
        for (String str2 : str.split("&")) {
            if (str2.startsWith("tr=")) {
                try {
                    linkedHashSet.add(URLDecoder.decode(str2.substring(3), "UTF-8"));
                } catch (Exception unused) {
                }
            }
        }
        StringBuilder sb = new StringBuilder(str);
        boolean z = str.indexOf(63) >= 0;
        for (String str3 : takeForTask) {
            if (!linkedHashSet.contains(str3)) {
                sb.append(z ? Typography.amp : '?');
                sb.append("tr=");
                sb.append(URLEncoder.encode(str3, "UTF-8").replace("+", "%20"));
                z = true;
            }
        }
        return sb.toString();
    }

    public static String dhtBootstrapNodesValue() {
        StringBuilder sb = new StringBuilder();
        int i = 0;
        while (true) {
            String[] strArr = DHT_BOOTSTRAP_NODES;
            if (i < strArr.length) {
                if (i > 0) {
                    sb.append(',');
                }
                sb.append(strArr[i]);
                i++;
            } else {
                return sb.toString();
            }
        }
    }

    public static List<String> cachedOrBuiltin(File file) {
        String[] strArr;
        List<String> readCache = readCache(file);
        if (readCache.isEmpty()) {
            ArrayList arrayList = new ArrayList();
            for (String str : BUILTIN_TRACKERS) {
                if (!arrayList.contains(str)) {
                    arrayList.add(str);
                }
            }
            return arrayList;
        }
        return readCache;
    }

    static List<String> readCache(File file) {
        ArrayList arrayList = new ArrayList();
        if (file == null) {
            return arrayList;
        }
        File file2 = new File(new File(file, CACHE_DIR), CACHE_FILE);
        if (file2.isFile()) {
            try {
                return parseSubscription(readText(file2, 262144));
            } catch (Exception unused) {
                return arrayList;
            }
        }
        return arrayList;
    }

    static boolean cacheIsFresh(File file) {
        if (file == null) {
            return false;
        }
        File file2 = new File(new File(file, CACHE_DIR), CACHE_FILE);
        return file2.isFile() && System.currentTimeMillis() - file2.lastModified() < 86400000;
    }

    static void writeCache(File file, String str) throws IOException {
        File file2 = new File(file, CACHE_DIR);
        if (!file2.isDirectory() && !file2.mkdirs()) {
            throw new IOException("无法保存 Tracker 列表缓存");
        }
        File file3 = new File(file2, "best.txt.tmp");
        try {
            FileOutputStream fileOutputStream = new FileOutputStream(file3);
            fileOutputStream.write(str.getBytes("UTF-8"));
            fileOutputStream.flush();
            fileOutputStream.close();
            File file4 = new File(file2, CACHE_FILE);
            if (!file3.renameTo(file4) && file4.delete()) {
                file3.renameTo(file4);
            }
        } finally {
            file3.delete();
        }
    }

    static String readText(File file, int i) throws IOException {
        FileInputStream fileInputStream = new FileInputStream(file);
        try {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            byte[] bArr = new byte[8192];
            while (true) {
                int read = fileInputStream.read(bArr);
                if (read != -1) {
                    if (byteArrayOutputStream.size() + read > i) {
                        throw new IOException("Tracker 列表缓存过大");
                    }
                    byteArrayOutputStream.write(bArr, 0, read);
                } else {
                    return new String(byteArrayOutputStream.toByteArray(), "UTF-8");
                }
            }
        } finally {
            fileInputStream.close();
        }
    }

    public static void refreshAsync(final File file) {
        if (file == null || cacheIsFresh(file)) {
            return;
        }
        Thread thread = new Thread(new Runnable() { // from class: TrackerList.1
            @Override // java.lang.Runnable
            public void run() {
                int length = TrackerList.SUBSCRIPTION_FALLBACKS.length + 1;
                String[] strArr = new String[length];
                strArr[0] = TrackerList.SUBSCRIPTION_URL;
                System.arraycopy(TrackerList.SUBSCRIPTION_FALLBACKS, 0, strArr, 1, TrackerList.SUBSCRIPTION_FALLBACKS.length);
                for (int i = 0; i < length; i++) {
                    try {
                        String fetch = Cms.fetch(strArr[i], null);
                        if (TrackerList.parseSubscription(fetch).size() >= 5) {
                            TrackerList.writeCache(file, fetch);
                            return;
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
        }, "tracker-list-refresh");
        thread.setDaemon(true);
        thread.start();
    }

    public static String statusLine(File file) {
        List<String> readCache = readCache(file);
        if (readCache.isEmpty()) {
            return String.format(Locale.ROOT, "未缓存订阅，使用内置 %d 个 Tracker", Integer.valueOf(BUILTIN_TRACKERS.length));
        }
        return String.format(Locale.ROOT, "已缓存 %d 个 Tracker（%d 小时前更新）", Integer.valueOf(readCache.size()), Long.valueOf(Math.max(0L, (System.currentTimeMillis() - new File(new File(file, CACHE_DIR), CACHE_FILE).lastModified()) / 3600000L)));
    }
}
