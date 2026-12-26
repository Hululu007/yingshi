package yysj.ooook.cn;

import android.net.Uri;
import android.os.Build;
import android.os.StatFs;
import android.system.Os;
import android.system.OsConstants;
import com.pilipala.catpaw.NodeRuntime;
import com.pilipala.catpaw.NodeRuntimeStore;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Arrays;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.json.JSONObject;
/* loaded from: classes3.dex */
public final class NodeRuntimeDownloader {
    public static final long ARCHIVE_BYTES = 57287354;
    public static final String ARCHIVE_SHA256 = "bd7321eaa1a7602fbe0bb87302df2d79d87835cf4363fbdd17c350dbb485c2af";
    public static final String ARCHIVE_URL = "https://gh-proxy.com/https://github.com/nodejs-mobile/nodejs-mobile/releases/download/v18.20.4/nodejs-mobile-v18.20.4-android.zip";
    private static final int CONNECT_TIMEOUT_MS = 30000;
    private static final long MAX_ARCHIVE_BYTES = 268435456;
    private static final long MAX_MEMBER_BYTES = 167772160;
    private static final int READ_TIMEOUT_MS = 60000;
    private static final String USER_AGENT = "okhttp/3.15";
    public static final String VERSION = "18.20.4";

    /* loaded from: classes3.dex */
    public interface Listener {
        void onDone(Result result);

        void onProgress(long j, long j2);

        void onState(String str);
    }

    private NodeRuntimeDownloader() {
    }

    /* loaded from: classes3.dex */
    public static final class Result {
        public final String abi;
        public final String error;
        public final long installedBytes;
        public final boolean needsRestart;
        public final boolean ok;

        private Result(boolean z, String str, boolean z2, String str2, long j) {
            this.ok = z;
            this.error = str;
            this.needsRestart = z2;
            this.abi = str2;
            this.installedBytes = j;
        }

        public static Result success(boolean z, String str, long j) {
            return new Result(true, null, z, str, j);
        }

        public static Result failure(String str) {
            return new Result(false, str, false, null, -1L);
        }
    }

    public static String downloadUrl(MainActivity mainActivity) {
        String string;
        return (mainActivity == null || mainActivity.mobilePrefs() == null || (string = mainActivity.mobilePrefs().getString(Prefs.NODE_RUNTIME_URL, "")) == null || string.trim().isEmpty()) ? ARCHIVE_URL : string.trim();
    }

    public static void setDownloadUrl(MainActivity mainActivity, String str) {
        if (mainActivity == null || mainActivity.mobilePrefs() == null) {
            return;
        }
        mainActivity.mobilePrefs().edit().putString(Prefs.NODE_RUNTIME_URL, str == null ? "" : str.trim()).apply();
    }

    public static String resolveDownloadUrl(String str) {
        if (str == null) {
            return ARCHIVE_URL;
        }
        String trim = str.trim();
        if (trim.isEmpty()) {
            return ARCHIVE_URL;
        }
        if (trim.startsWith("http://") || trim.startsWith("https://")) {
            return trim;
        }
        return null;
    }

    public static JSONObject installedInfo(MainActivity mainActivity) {
        String string;
        if (mainActivity != null && mainActivity.mobilePrefs() != null && (string = mainActivity.mobilePrefs().getString(Prefs.NODE_RUNTIME_INFO, "")) != null && !string.trim().isEmpty()) {
            try {
                return new JSONObject(string);
            } catch (Exception unused) {
            }
        }
        return null;
    }

    private static void saveInstalledInfo(MainActivity mainActivity, JSONObject jSONObject) {
        if (mainActivity == null || mainActivity.mobilePrefs() == null) {
            return;
        }
        mainActivity.mobilePrefs().edit().putString(Prefs.NODE_RUNTIME_INFO, jSONObject.toString()).apply();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static void clearInstalledInfo(MainActivity mainActivity) {
        if (mainActivity == null || mainActivity.mobilePrefs() == null) {
            return;
        }
        mainActivity.mobilePrefs().edit().remove(Prefs.NODE_RUNTIME_INFO).apply();
    }

    public static int installedCount(MainActivity mainActivity) {
        return (mainActivity == null || !NodeRuntimeStore.isInstalled(mainActivity)) ? 0 : 1;
    }

    public static boolean isRunning() {
        return NodeRuntime.isStarted();
    }

    public static void downloadAndInstall(final MainActivity mainActivity, String str, final Listener listener) {
        if (mainActivity == null || str == null) {
            if (listener != null) {
                listener.onDone(Result.failure("下载地址无效"));
                return;
            }
            return;
        }
        final String trim = str.trim();
        if (trim.startsWith("http://") || trim.startsWith("https://")) {
            mainActivity.worker.execute(new Runnable() { // from class: NodeRuntimeDownloader.1
                @Override // java.lang.Runnable
                public void run() {
                    final Result downloadAndInstallSync = NodeRuntimeDownloader.downloadAndInstallSync(mainActivity, trim, listener);
                    mainActivity.ui.post(new Runnable() { // from class: NodeRuntimeDownloader.1.1
                        @Override // java.lang.Runnable
                        public void run() {
                            if (listener != null) {
                                listener.onDone(downloadAndInstallSync);
                            }
                        }
                    });
                }
            });
        } else if (listener != null) {
            listener.onDone(Result.failure("下载地址须以 http:// 或 https:// 开头"));
        }
    }

    private static void postState(MainActivity mainActivity, final Listener listener, final String str) {
        if (listener == null) {
            return;
        }
        mainActivity.ui.post(new Runnable() { // from class: NodeRuntimeDownloader.2
            @Override // java.lang.Runnable
            public void run() {
                listener.onState(str);
            }
        });
    }

    private static void postProgress(MainActivity mainActivity, final Listener listener, final long j, final long j2) {
        if (listener == null) {
            return;
        }
        mainActivity.ui.post(new Runnable() { // from class: NodeRuntimeDownloader.3
            @Override // java.lang.Runnable
            public void run() {
                listener.onProgress(j, j2);
            }
        });
    }

    /** 内置 16 KB 兼容的 libnode.so 已随 APK 提供，直接离线安装，避免 54.6 MB 官方包在代理/16KB 页设备上失败。 */
    public static Result installBundledRuntime(MainActivity mainActivity, Listener listener) {
        String abi = NodeRuntimeStore.primaryAbi();
        if (mainActivity == null || abi == null) return null;
        try {
            File bundled = new File(mainActivity.getApplicationInfo().nativeLibraryDir, NodeRuntimeStore.LIBNODE);
            if (!bundled.isFile()) return null;
            long pageSize = Os.sysconf(OsConstants._SC_PAGESIZE);
            if (pageSize == 16384 && !NodeRuntimeStore.inspectElf(bundled).compatible16kb) return null;
            postState(mainActivity, listener, "正在安装内置 Node.js 运行环境…");
            File runtimeRoot = NodeRuntimeStore.runtimeRoot(mainActivity);
            if (!runtimeRoot.isDirectory() && !runtimeRoot.mkdirs()) return null;
            File staging = new File(runtimeRoot, ".install-bundled-" + System.currentTimeMillis());
            if (!staging.mkdirs()) return null;
            try {
                File target = new File(staging, NodeRuntimeStore.LIBNODE);
                copyFile(bundled, target);
                String sha256 = NodeRuntimeStore.sha256(target);
                NodeRuntimeStore.writeCapability(staging, abi, sha256,
                        "158d3ce1e6cd0559ae394407a4a464c4a606cd28865403394438385e40da93a5",
                        "bundled:arm64-v8a", target.length());
                File runtimeDir = NodeRuntimeStore.runtimeDir(mainActivity, abi);
                NodeRuntimeStore.deleteRecursive(runtimeDir);
                if (!staging.renameTo(runtimeDir)) {
                    copyRecursive(staging, runtimeDir);
                    NodeRuntimeStore.deleteRecursive(staging);
                }
                String problem = NodeRuntimeStore.installationProblem(mainActivity, abi, pageSize);
                if (problem != null) return Result.failure("内置 Node.js 运行环境校验失败：" + problem);
                JSONObject info = new JSONObject()
                        .put("version", VERSION)
                        .put("abi", abi)
                        .put("archiveSha256", "158d3ce1e6cd0559ae394407a4a464c4a606cd28865403394438385e40da93a5")
                        .put("libnodeSha256", sha256)
                        .put("sourceUrl", "bundled")
                        .put("installedBytes", target.length())
                        .put("installedAt", System.currentTimeMillis());
                saveInstalledInfo(mainActivity, info);
                return Result.success(NodeRuntime.isStarted(), abi, target.length());
            } catch (Throwable t) {
                NodeRuntimeStore.deleteRecursive(staging);
                return Result.failure("内置 Node.js 运行环境安装失败：" + t.getMessage());
            }
        } catch (Throwable ignored) {
            return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static Result downloadAndInstallSync(MainActivity mainActivity, String str, Listener listener) {
        NodeRuntimeStore.cleanupPartials(mainActivity);
        if (NodeRuntimeStore.primaryAbi() == null) {
            return Result.failure("无法识别设备架构");
        }
        Result bundled = installBundledRuntime(mainActivity, listener);
        if (bundled != null) return bundled;
        try {
            long availableBytes = new StatFs(mainActivity.getFilesDir().getAbsolutePath()).getAvailableBytes();
            if (availableBytes < 157950650) {
                return Result.failure("剩余空间不足：下载并安装 Node.js 需要约 " + NodeRuntimeStore.describeSize(157950650L) + "，当前可用 " + NodeRuntimeStore.describeSize(availableBytes));
            }
        } catch (Exception unused) {
        }
        File runtimeRoot = NodeRuntimeStore.runtimeRoot(mainActivity);
        if (runtimeRoot.isDirectory() || runtimeRoot.mkdirs()) {
            File file = new File(runtimeRoot, "nodejs-mobile-v18.20.4-android.zip.partial");
            File file2 = new File(runtimeRoot, NodeRuntimeStore.ARCHIVE_FILE);
            postState(mainActivity, listener, "正在下载 Node.js 安装包…");
            try {
                downloadWithResume(str, file, mainActivity, listener);
                postState(mainActivity, listener, "正在核对安装包校验值…");
                try {
                    if (!"bd7321eaa1a7602fbe0bb87302df2d79d87835cf4363fbdd17c350dbb485c2af".equals(NodeRuntimeStore.sha256(file))) {
                        file.delete();
                        return Result.failure("下载的文件校验值不符（可能下载不完整，或该地址不是官方安装包），已删除，请重试");
                    }
                    if (!file.renameTo(file2)) {
                        copyFile(file, file2);
                        file.delete();
                    }
                    Result installArchive = installArchive(mainActivity, file2, str, listener);
                    file2.delete();
                    return installArchive;
                } catch (Exception e) {
                    return Result.failure("校验失败：" + e.getMessage());
                }
            } catch (Exception e2) {
                return Result.failure("下载失败：" + e2.getMessage());
            }
        }
        return Result.failure("无法创建下载目录");
    }

    private static void downloadWithResume(String str, File file, MainActivity mainActivity, Listener listener) throws Exception {
        HttpURLConnection httpURLConnection;
        File file2;
        long length = file.isFile() ? file.length() : 0L;
        if (length > MAX_ARCHIVE_BYTES) {
            file.delete();
            length = 0;
        }
        HttpURLConnection httpURLConnection2 = null;
        try {
            HttpURLConnection httpURLConnection3 = (HttpURLConnection) new URL(str).openConnection();
            try {
                httpURLConnection3.setConnectTimeout(30000);
                httpURLConnection3.setReadTimeout(60000);
                boolean z = true;
                httpURLConnection3.setInstanceFollowRedirects(true);
                httpURLConnection3.setRequestProperty("User-Agent", "okhttp/3.15");
                if (length > 0) {
                    httpURLConnection3.setRequestProperty("Range", "bytes=" + length + "-");
                }
                int responseCode = httpURLConnection3.getResponseCode();
                if (responseCode == 416) {
                    file.delete();
                    httpURLConnection3.disconnect();
                    HttpURLConnection httpURLConnection4 = (HttpURLConnection) new URL(str).openConnection();
                    try {
                        httpURLConnection4.setConnectTimeout(30000);
                        httpURLConnection4.setReadTimeout(60000);
                        httpURLConnection4.setInstanceFollowRedirects(true);
                        httpURLConnection4.setRequestProperty("User-Agent", "okhttp/3.15");
                        httpURLConnection = httpURLConnection4;
                        length = 0;
                        responseCode = httpURLConnection4.getResponseCode();
                    } catch (Throwable th) {
                        th = th;
                        httpURLConnection2 = httpURLConnection4;
                        if (httpURLConnection2 != null) {
                            httpURLConnection2.disconnect();
                        }
                        throw th;
                    }
                } else {
                    httpURLConnection = httpURLConnection3;
                }
                if (responseCode != 206) {
                    if (responseCode == 200) {
                        if (file.isFile() && !file.delete()) {
                            throw new IOException("无法清理未完成的下载文件");
                        }
                        length = 0;
                    } else {
                        throw new IOException("服务器返回 HTTP " + responseCode);
                    }
                }
                long contentLengthLong = httpURLConnection.getContentLengthLong();
                long j = contentLengthLong > 0 ? contentLengthLong + length : -1L;
                if (j > MAX_ARCHIVE_BYTES) {
                    throw new IOException("安装包超过大小上限");
                }
                InputStream inputStream = httpURLConnection.getInputStream();
                if (length > 0) {
                    file2 = file;
                } else {
                    file2 = file;
                    z = false;
                }
                FileOutputStream fileOutputStream = new FileOutputStream(file2, z);
                byte[] bArr = new byte[65536];
                long currentTimeMillis = System.currentTimeMillis();
                while (true) {
                    long j2 = length;
                    int read = inputStream.read(bArr);
                    if (read != -1) {
                        fileOutputStream.write(bArr, 0, read);
                        length = j2 + read;
                        if (length > MAX_ARCHIVE_BYTES) {
                            throw new IOException("安装包超过大小上限");
                        }
                        long currentTimeMillis2 = System.currentTimeMillis();
                        if (currentTimeMillis2 - currentTimeMillis >= 400) {
                            postProgress(mainActivity, listener, length, j);
                            currentTimeMillis = currentTimeMillis2;
                        }
                    } else {
                        fileOutputStream.getFD().sync();
                        try {
                            inputStream.close();
                        } catch (IOException unused) {
                        }
                        try {
                            fileOutputStream.close();
                        } catch (IOException unused2) {
                        }
                        postProgress(mainActivity, listener, j2, j);
                        if (httpURLConnection != null) {
                            httpURLConnection.disconnect();
                            return;
                        }
                        return;
                    }
                }
            } catch (Throwable th2) {
                throw new java.io.IOException(th2);
            }
        } catch (Throwable th3) {
            throw new java.io.IOException(th3);
        }
    }

    static Result installArchive(MainActivity mainActivity, File file, String str, Listener listener) {
        String primaryAbi = NodeRuntimeStore.primaryAbi();
        if (primaryAbi == null) {
            return Result.failure("无法识别设备架构");
        }
        if (Build.VERSION.SDK_INT < 24) {
            return Result.failure("官方 Node.js 安装包需要 Android 7.0（API 24）或更高版本，当前系统版本过低，无法安装");
        }
        try {
            if (Os.sysconf(OsConstants._SC_PAGESIZE) == 16384) {
                return Result.failure("官方 Node.js 安装包不支持 16 KB 内存页设备，无法在此设备安装");
            }
        } catch (Exception unused) {
        }
        try {
            postState(mainActivity, listener, "正在核对安装包内每个文件…");
            JSONObject verifyArchive = NodeRuntimeStore.verifyArchive(file, primaryAbi);
            try {
                postState(mainActivity, listener, "正在安装运行环境…");
                ZipFile zipFile = new ZipFile(file);
                Result installVerifiedMembers = installVerifiedMembers(mainActivity, zipFile, primaryAbi, str, verifyArchive);
                zipFile.close();
                return installVerifiedMembers;
            } catch (Exception e) {
                return Result.failure("安装失败：" + e.getMessage());
            }
        } catch (Exception e2) {
            return Result.failure(e2.getMessage());
        }
    }

    private static Result installVerifiedMembers(MainActivity mainActivity, ZipFile zipFile, String str, String str2, JSONObject jSONObject) throws Exception {
        File runtimeRoot = NodeRuntimeStore.runtimeRoot(mainActivity);
        File file = new File(runtimeRoot, ".install-" + str + "-" + System.currentTimeMillis());
        if (file.mkdirs()) {
            try {
                long copyMemberToFile = copyMemberToFile(zipFile, "bin/" + str + "/libnode.so", new File(file, NodeRuntimeStore.LIBNODE));
                String sha256 = NodeRuntimeStore.sha256(new File(file, NodeRuntimeStore.LIBNODE));
                if (sha256.equals(jSONObject.getJSONObject("abis").getJSONObject(str).getJSONObject(NodeRuntimeStore.LIBNODE).optString("sha256")) && sha256.equals(NodeRuntimeStore.pinnedLibnodeSha256(str))) {
                    NodeRuntimeStore.writeCapability(file, str, sha256, "bd7321eaa1a7602fbe0bb87302df2d79d87835cf4363fbdd17c350dbb485c2af", str2, copyMemberToFile);
                    File runtimeDir = NodeRuntimeStore.runtimeDir(mainActivity, str);
                    NodeRuntimeStore.deleteRecursive(runtimeDir);
                    if (!file.renameTo(runtimeDir)) {
                        copyRecursive(file, runtimeDir);
                        NodeRuntimeStore.deleteRecursive(file);
                    }
                    if (NodeRuntimeStore.installedAbi(mainActivity) == null) {
                        return Result.failure("安装后无法读取运行环境");
                    }
                    JSONObject put = new JSONObject().put("version", "18.20.4").put("abi", str).put("archiveSha256", "bd7321eaa1a7602fbe0bb87302df2d79d87835cf4363fbdd17c350dbb485c2af").put("libnodeSha256", sha256);
                    if (str2 == null) {
                        str2 = "";
                    }
                    saveInstalledInfo(mainActivity, put.put("sourceUrl", str2).put("installedBytes", copyMemberToFile).put("installedAt", System.currentTimeMillis()));
                    return Result.success(NodeRuntime.isStarted(), str, copyMemberToFile);
                }
                return Result.failure("安装后校验失败，已取消安装");
            } catch (Exception e) {
                NodeRuntimeStore.deleteRecursive(file);
                throw e;
            }
        }
        return Result.failure("无法创建安装目录");
    }

    public static void installFromPickedFile(final MainActivity mainActivity, final Uri uri, final Listener listener) {
        if (mainActivity != null && uri != null) {
            mainActivity.worker.execute(new Runnable() { // from class: NodeRuntimeDownloader.4
                @Override // java.lang.Runnable
                public void run() {
                    final Result installFromPickedFileSync = NodeRuntimeDownloader.installFromPickedFileSync(mainActivity, uri, listener);
                    mainActivity.ui.post(new Runnable() { // from class: NodeRuntimeDownloader.4.1
                        @Override // java.lang.Runnable
                        public void run() {
                            if (listener != null) {
                                listener.onDone(installFromPickedFileSync);
                            }
                        }
                    });
                }
            });
        } else if (listener != null) {
            listener.onDone(Result.failure("未选择文件"));
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static Result installFromPickedFileSync(MainActivity mainActivity, Uri uri, Listener listener) {
        String primaryAbi = NodeRuntimeStore.primaryAbi();
        if (primaryAbi == null) {
            return Result.failure("无法识别设备架构");
        }
        try {
            InputStream openInputStream = mainActivity.getContentResolver().openInputStream(uri);
            if (openInputStream == null) {
                return Result.failure("无法打开所选文件");
            }
            byte[] readBounded = readBounded(openInputStream, MAX_ARCHIVE_BYTES);
            try {
                openInputStream.close();
            } catch (IOException unused) {
            }
            if (readBounded.length < 4) {
                return Result.failure("所选文件过小，无法识别");
            }
            byte[] copyOf = Arrays.copyOf(readBounded, 4);
            boolean z = false;
            byte b = copyOf[0];
            boolean z2 = b == 80 && copyOf[1] == 75 && copyOf[2] == 3 && copyOf[3] == 4;
            if (b == Byte.MAX_VALUE && copyOf[1] == 69 && copyOf[2] == 76 && copyOf[3] == 70) {
                z = true;
            }
            if (!z2) {
                if (z) {
                    return installBareLibnode(mainActivity, primaryAbi, readBounded, listener);
                }
                return Result.failure("无法识别的文件：请选择 nodejs-mobile-v18.20.4-android.zip，或解出来的 libnode.so");
            }
            postState(mainActivity, listener, "正在核对安装包校验值…");
            try {
                if (!"bd7321eaa1a7602fbe0bb87302df2d79d87835cf4363fbdd17c350dbb485c2af".equals(NodeRuntimeStore.sha256(readBounded))) {
                    return Result.failure("所选压缩包校验值与官方发布不符（不是 nodejs-mobile-v18.20.4-android.zip），拒绝安装");
                }
                File runtimeRoot = NodeRuntimeStore.runtimeRoot(mainActivity);
                if (runtimeRoot.isDirectory() || runtimeRoot.mkdirs()) {
                    File file = new File(runtimeRoot, NodeRuntimeStore.ARCHIVE_FILE);
                    try {
                        writeFile(file, readBounded);
                        Result installArchive = installArchive(mainActivity, file, "file", listener);
                        file.delete();
                        return installArchive;
                    } catch (Exception e) {
                        return Result.failure("保存安装包失败：" + e.getMessage());
                    }
                }
                return Result.failure("无法创建安装目录");
            } catch (Exception e2) {
                return Result.failure("校验失败：" + e2.getMessage());
            }
        } catch (Exception e3) {
            return Result.failure("读取文件失败：" + e3.getMessage());
        }
    }

    private static Result installBareLibnode(MainActivity mainActivity, String str, byte[] bArr, Listener listener) {
        postState(mainActivity, listener, "正在核对 libnode.so…");
        if (Build.VERSION.SDK_INT < 24) {
            return Result.failure("官方 Node.js 安装包需要 Android 7.0（API 24）或更高版本，当前系统版本过低，无法安装");
        }
        String pinnedLibnodeSha256 = NodeRuntimeStore.pinnedLibnodeSha256(str);
        if (pinnedLibnodeSha256 == null) {
            return Result.failure("当前设备架构没有已验证的 libnode.so");
        }
        try {
            if (!pinnedLibnodeSha256.equals(NodeRuntimeStore.sha256(bArr))) {
                return Result.failure("所选 libnode.so 与已验证版本不符（不是 " + str + " 的官方 18.20.4 构建），拒绝安装");
            }
            NodeRuntimeStore.ElfInfo inspectElf = NodeRuntimeStore.inspectElf(bArr, bArr.length, bArr.length);
            int i = "armeabi-v7a".equals(str) ? 32 : 64;
            int i2 = "armeabi-v7a".equals(str) ? 40 : PhpRuntimeStore.ABI.equals(str) ? 183 : 62;
            if (inspectElf.bits == i && inspectElf.machine == i2) {
                if (!inspectElf.compatible4kb) {
                    return Result.failure("所选 libnode.so 不是官方 4 KB 对齐版本，拒绝安装");
                }
                if (Os.sysconf(OsConstants._SC_PAGESIZE) == 16384) {
                    return Result.failure("官方 Node.js 安装包不支持 16 KB 内存页设备，无法在此设备安装");
                }
                File file = new File(NodeRuntimeStore.runtimeRoot(mainActivity), ".install-" + str + "-" + System.currentTimeMillis());
                if (file.mkdirs()) {
                    try {
                        writeFile(new File(file, NodeRuntimeStore.LIBNODE), bArr);
                        long length = bArr.length;
                        NodeRuntimeStore.writeCapability(file, str, pinnedLibnodeSha256, "bd7321eaa1a7602fbe0bb87302df2d79d87835cf4363fbdd17c350dbb485c2af", "file", length);
                        File runtimeDir = NodeRuntimeStore.runtimeDir(mainActivity, str);
                        NodeRuntimeStore.deleteRecursive(runtimeDir);
                        if (!file.renameTo(runtimeDir)) {
                            copyRecursive(file, runtimeDir);
                            NodeRuntimeStore.deleteRecursive(file);
                        }
                        if (NodeRuntimeStore.installedAbi(mainActivity) == null) {
                            return Result.failure("安装后无法读取运行环境");
                        }
                        saveInstalledInfo(mainActivity, new JSONObject().put("version", "18.20.4").put("abi", str).put("archiveSha256", "bd7321eaa1a7602fbe0bb87302df2d79d87835cf4363fbdd17c350dbb485c2af").put("libnodeSha256", pinnedLibnodeSha256).put("sourceUrl", "file").put("installedBytes", length).put("installedAt", System.currentTimeMillis()));
                        return Result.success(NodeRuntime.isStarted(), str, length);
                    } catch (Exception e) {
                        NodeRuntimeStore.deleteRecursive(file);
                        throw e;
                    }
                }
                return Result.failure("无法创建安装目录");
            }
            return Result.failure("所选 libnode.so 不是 " + str + " 架构");
        } catch (Exception e2) {
            return Result.failure("安装失败：" + e2.getMessage());
        }
    }

    public static void deleteRuntime(final MainActivity mainActivity, final Listener listener) {
        if (mainActivity != null) {
            mainActivity.worker.execute(new Runnable() { // from class: NodeRuntimeDownloader.5
                @Override // java.lang.Runnable
                public void run() {
                    Result result;
                    boolean isStarted = NodeRuntime.isStarted();
                    try {
                        NodeRuntimeStore.deleteRuntime(mainActivity);
                        NodeRuntimeDownloader.clearInstalledInfo(mainActivity);
                        result = Result.success(isStarted, null, -1L);
                    } catch (Exception e) {
                        result = Result.failure("删除失败：" + e.getMessage());
                    }
                    final Result failure = result;
                    mainActivity.ui.post(new Runnable() { // from class: NodeRuntimeDownloader.5.1
                        @Override // java.lang.Runnable
                        public void run() {
                            if (listener != null) {
                                listener.onDone(failure);
                            }
                        }
                    });
                }
            });
        } else if (listener != null) {
            listener.onDone(Result.failure("应用未就绪"));
        }
    }

    private static byte[] readBounded(InputStream inputStream, long j) throws IOException {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        byte[] bArr = new byte[65536];
        while (true) {
            int read = inputStream.read(bArr);
            if (read != -1) {
                if (byteArrayOutputStream.size() + read > j) {
                    throw new IOException("文件超过大小上限");
                }
                byteArrayOutputStream.write(bArr, 0, read);
            } else {
                return byteArrayOutputStream.toByteArray();
            }
        }
    }

    private static long copyMemberToFile(ZipFile zipFile, String str, File file) throws Exception {
        ZipEntry entry = zipFile.getEntry(str);
        if (entry == null) {
            throw new IOException("安装包缺少文件：" + str);
        }
        InputStream inputStream = zipFile.getInputStream(entry);
        FileOutputStream fileOutputStream = new FileOutputStream(file);
        try {
            byte[] bArr = new byte[65536];
            long j = 0;
            while (true) {
                int read = inputStream.read(bArr);
                if (read == -1) {
                    fileOutputStream.getFD().sync();
                    try {
                        fileOutputStream.close();
                    } catch (IOException unused) {
                    }
                    return j;
                }
                j += read;
                if (j > MAX_MEMBER_BYTES) {
                    throw new IOException("文件超过大小上限");
                }
                fileOutputStream.write(bArr, 0, read);
            }
        } finally {
            try {
                inputStream.close();
            } catch (IOException unused2) {
            }
            try {
                fileOutputStream.close();
            } catch (IOException unused3) {
            }
        }
    }

    private static void writeFile(File file, byte[] bArr) throws IOException {
        FileOutputStream fileOutputStream = new FileOutputStream(file);
        try {
            fileOutputStream.write(bArr);
            fileOutputStream.getFD().sync();
        } finally {
            fileOutputStream.close();
        }
    }

    private static void copyFile(File file, File file2) throws IOException {
        FileInputStream fileInputStream = new FileInputStream(file);
        FileOutputStream fileOutputStream = new FileOutputStream(file2);
        try {
            byte[] bArr = new byte[65536];
            while (true) {
                int read = fileInputStream.read(bArr);
                if (read == -1) {
                    break;
                }
                fileOutputStream.write(bArr, 0, read);
            }
            fileOutputStream.getFD().sync();
            try {
                fileOutputStream.close();
            } catch (IOException unused) {
            }
        } finally {
            try {
                fileInputStream.close();
            } catch (IOException unused2) {
            }
            try {
                fileOutputStream.close();
            } catch (IOException unused3) {
            }
        }
    }

    private static void copyRecursive(File file, File file2) throws IOException {
        if (file.isDirectory()) {
            if (!file2.mkdirs() && !file2.isDirectory()) {
                throw new IOException("无法创建目录");
            }
            File[] listFiles = file.listFiles();
            if (listFiles != null) {
                for (File file3 : listFiles) {
                    copyRecursive(file3, new File(file2, file3.getName()));
                }
                return;
            }
            return;
        }
        File parentFile = file2.getParentFile();
        if (parentFile != null) {
            parentFile.mkdirs();
        }
        copyFile(file, file2);
    }
}
