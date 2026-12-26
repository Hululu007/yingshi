package yysj.ooook.cn;

import android.os.StatFs;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPInputStream;
/* loaded from: classes3.dex */
public final class PhpRuntimeDownloader {
    private static final int CONNECT_TIMEOUT_MS = 30000;
    private static final long MAX_ARCHIVE_BYTES = 67108864;
    private static final int READ_TIMEOUT_MS = 60000;
    private static final String USER_AGENT = "okhttp/3.15";

    /* loaded from: classes3.dex */
    public interface Listener {
        void onDone(Result result);

        void onProgress(long j, long j2);

        void onState(String str);
    }

    private PhpRuntimeDownloader() {
    }

    /* loaded from: classes3.dex */
    public static final class Result {
        public final String error;
        public final boolean ok;

        private Result(boolean z, String str) {
            this.ok = z;
            this.error = str;
        }

        public static Result success() {
            return new Result(true, null);
        }

        public static Result failure(String str) {
            return new Result(false, str);
        }
    }

    public static String downloadUrl(MainActivity mainActivity) {
        String string;
        return (mainActivity == null || mainActivity.mobilePrefs() == null || (string = mainActivity.mobilePrefs().getString(Prefs.PHP_RUNTIME_URL, "")) == null || string.trim().isEmpty()) ? PhpRuntimeStore.ARCHIVE_URL : string.trim();
    }

    public static void setDownloadUrl(MainActivity mainActivity, String str) {
        if (mainActivity == null || mainActivity.mobilePrefs() == null) {
            return;
        }
        mainActivity.mobilePrefs().edit().putString(Prefs.PHP_RUNTIME_URL, str == null ? "" : str.trim()).apply();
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
            mainActivity.worker.execute(new Runnable() { // from class: PhpRuntimeDownloader.1
                @Override // java.lang.Runnable
                public void run() {
                    final Result installSync = PhpRuntimeDownloader.installSync(mainActivity, trim, listener);
                    mainActivity.ui.post(new Runnable() { // from class: PhpRuntimeDownloader.1.1
                        @Override // java.lang.Runnable
                        public void run() {
                            if (listener != null) {
                                listener.onDone(installSync);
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
        mainActivity.ui.post(new Runnable() { // from class: PhpRuntimeDownloader.2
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
        mainActivity.ui.post(new Runnable() { // from class: PhpRuntimeDownloader.3
            @Override // java.lang.Runnable
            public void run() {
                listener.onProgress(j, j2);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public static Result installSync(MainActivity mainActivity, String str, Listener listener) {
        if (!PhpRuntimeStore.deviceSupported()) {
            return Result.failure("PHP 运行环境仅支持 arm64 设备，当前设备架构不兼容");
        }
        PhpRuntimeStore.cleanupPartials(mainActivity);
        try {
            long availableBytes = new StatFs(mainActivity.getFilesDir().getAbsolutePath()).getAvailableBytes();
            if (availableBytes < 76867351) {
                return Result.failure("剩余空间不足：安装 PHP 运行环境需要约 " + PhpRuntimeStore.describeSize(76867351L) + "，当前可用 " + PhpRuntimeStore.describeSize(availableBytes));
            }
        } catch (Throwable unused) {
        }
        File runtimeRoot = PhpRuntimeStore.runtimeRoot(mainActivity);
        if (runtimeRoot.isDirectory() || runtimeRoot.mkdirs()) {
            File partialArchive = PhpRuntimeStore.partialArchive(mainActivity);
            File file = new File(runtimeRoot, PhpRuntimeStore.ARCHIVE_FILE);
            postState(mainActivity, listener, "正在下载 PHP 运行环境…");
            try {
                downloadWithResume(str, partialArchive, mainActivity, listener);
                postState(mainActivity, listener, "正在核对安装包…");
                try {
                    String sha256 = PhpRuntimeStore.sha256(partialArchive);
                    if (!"2ed1d768d736ce6a22d3c2949235cd15b3f89456933c5918a74d02a90795529c".equalsIgnoreCase(sha256)) {
                        partialArchive.delete();
                        return Result.failure("安装包校验值不符（下载不完整或不是官方包），已删除，请重试");
                    }
                    if (!partialArchive.renameTo(file)) {
                        try {
                            copyFile(partialArchive, file);
                            partialArchive.delete();
                        } catch (Exception e) {
                            return Result.failure("无法保存安装包：" + e.getMessage());
                        }
                    }
                    postState(mainActivity, listener, "正在安装 PHP 运行环境…");
                    Result extractAndInstall = extractAndInstall(mainActivity, file, sha256);
                    file.delete();
                    return extractAndInstall;
                } catch (Exception e2) {
                    return Result.failure("校验失败：" + e2.getMessage());
                }
            } catch (Exception e3) {
                return Result.failure("下载失败：" + e3.getMessage());
            }
        }
        return Result.failure("无法创建 PHP 运行环境目录");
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
                            throw new IOException("无法清理未完成的下载");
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
                        closeQuietly(inputStream);
                        closeQuietly(fileOutputStream);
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

    private static Result extractAndInstall(MainActivity mainActivity, File file, String str) {
        File runtimeDir = PhpRuntimeStore.runtimeDir(mainActivity);
        File file2 = new File(PhpRuntimeStore.runtimeRoot(mainActivity), "staging");
        PhpRuntimeStore.deleteRecursive(file2);
        if (file2.isDirectory() || file2.mkdirs()) {
            File file3 = new File(file2, PhpRuntimeStore.BIN_NAME);
            try {
                GZIPInputStream gZIPInputStream = new GZIPInputStream(new BufferedInputStream(new FileInputStream(file), 65536));
                extractTarEntry(gZIPInputStream, PhpRuntimeStore.BIN_REL, file3, 83886080L);
                gZIPInputStream.close();
                if (!file3.isFile()) {
                    PhpRuntimeStore.deleteRecursive(file2);
                    return Result.failure("安装包内未找到 PHP 解释器");
                }
                try {
                    if (!PhpRuntimeStore.isArm64Elf(PhpRuntimeStore.inspectElf(file3))) {
                        PhpRuntimeStore.deleteRecursive(file2);
                        return Result.failure("PHP 解释器不是有效的 arm64 可执行文件，拒绝安装");
                    }
                    File file4 = new File(PhpRuntimeStore.runtimeRoot(mainActivity), "backup-old");
                    PhpRuntimeStore.deleteRecursive(file4);
                    if (runtimeDir.exists() && !runtimeDir.renameTo(file4)) {
                        PhpRuntimeStore.deleteRecursive(runtimeDir);
                    }
                    if (!file2.renameTo(runtimeDir)) {
                        try {
                            copyDirRecursive(file2, runtimeDir);
                            PhpRuntimeStore.deleteRecursive(file2);
                        } catch (Exception e) {
                            return Result.failure("无法写入 PHP 运行环境：" + e.getMessage());
                        }
                    }
                    File interpreter = PhpRuntimeStore.interpreter(mainActivity);
                    if (interpreter.isFile()) {
                        interpreter.setExecutable(true, false);
                    }
                    try {
                        PhpRuntimeStore.writeCapability(mainActivity, str, interpreter.isFile() ? interpreter.length() : -1L);
                        PhpRuntimeStore.deleteRecursive(file4);
                        PhpRuntimeStore.Probe probeInstalled = PhpRuntimeStore.probeInstalled(mainActivity);
                        if (!probeInstalled.ok) {
                            return Result.failure("已安装但设备无法执行 PHP（" + probeInstalled.detail + "）；运行环境已保留，可稍后重试");
                        }
                        return Result.success();
                    } catch (Exception e2) {
                        return Result.failure("无法写入版本信息：" + e2.getMessage());
                    }
                } catch (Exception e3) {
                    PhpRuntimeStore.deleteRecursive(file2);
                    return Result.failure("无法读取 PHP 解释器：" + e3.getMessage());
                }
            } catch (Exception e4) {
                PhpRuntimeStore.deleteRecursive(file2);
                return Result.failure("解压失败：" + e4.getMessage());
            }
        }
        return Result.failure("无法创建安装暂存目录");
    }

    private static void extractTarEntry(InputStream inputStream, String str, File file, long j) throws IOException {
        byte[] bArr = new byte[512];
        while (readFully(inputStream, bArr, 512)) {
            String parseTarString = parseTarString(bArr, 0, 100);
            String parseTarString2 = parseTarString(bArr, 345, 155);
            if (!parseTarString2.isEmpty()) {
                parseTarString = parseTarString2 + "/" + parseTarString;
            }
            byte b = bArr[156];
            char c = b == 0 ? '0' : (char) b;
            long parseTarOctal = parseTarOctal(bArr, 124, 12);
            boolean z = c == '0' || c == 0 || c == '7';
            if (parseTarString.endsWith("/" + str) || parseTarString.equals(str)) {
                if (!z) {
                    throw new IOException("目标不是普通文件");
                }
                if (parseTarOctal <= 0 || parseTarOctal > j) {
                    throw new IOException("文件大小异常：" + parseTarOctal);
                }
                FileOutputStream fileOutputStream = new FileOutputStream(file);
                try {
                    byte[] bArr2 = new byte[65536];
                    while (parseTarOctal > 0) {
                        int read = inputStream.read(bArr2, 0, (int) Math.min(65536, parseTarOctal));
                        if (read < 0) {
                            throw new IOException("文件数据不完整");
                        }
                        fileOutputStream.write(bArr2, 0, read);
                        parseTarOctal -= read;
                    }
                    fileOutputStream.flush();
                    return;
                } finally {
                    fileOutputStream.close();
                }
            }
            skipFully(inputStream, parseTarOctal + ((512 - (parseTarOctal % 512)) % 512));
        }
        throw new IOException("安装包内未找到 " + str);
    }

    private static boolean readFully(InputStream inputStream, byte[] bArr, int i) throws IOException {
        int i2 = 0;
        while (i2 < i) {
            int read = inputStream.read(bArr, i2, i - i2);
            if (read < 0) {
                return i2 > 0;
            }
            i2 += read;
        }
        return true;
    }

    private static void skipFully(InputStream inputStream, long j) throws IOException {
        byte[] bArr = new byte[8192];
        while (j > 0) {
            int read = inputStream.read(bArr, 0, (int) Math.min(8192, j));
            if (read < 0) {
                throw new IOException("tar 数据提前结束");
            }
            j -= read;
        }
    }

    private static String parseTarString(byte[] bArr, int i, int i2) {
        int i3 = i2 + i;
        int i4 = i;
        while (i4 < i3 && bArr[i4] != 0) {
            i4++;
        }
        return new String(bArr, i, i4 - i, StandardCharsets.UTF_8);
    }

    private static long parseTarOctal(byte[] bArr, int i, int i2) {
        long j = 0;
        for (int i3 = i; i3 < i + i2; i3++) {
            int i4 = bArr[i3] & 255;
            if (i4 < 48 || i4 > 55) {
                if (i4 != 0 && i4 != 32) {
                    break;
                }
            } else {
                j = (j * 8) + (i4 - 48);
            }
        }
        return j;
    }

    private static void copyFile(File file, File file2) throws IOException {
        FileInputStream fileInputStream = new FileInputStream(file);
        FileOutputStream fileOutputStream = new FileOutputStream(file2);
        try {
            byte[] bArr = new byte[65536];
            while (true) {
                int read = fileInputStream.read(bArr);
                if (read == -1) {
                    return;
                }
                fileOutputStream.write(bArr, 0, read);
            }
        } finally {
            closeQuietly(fileInputStream);
            closeQuietly(fileOutputStream);
        }
    }

    private static void copyDirRecursive(File file, File file2) throws IOException {
        if (!file2.isDirectory() && !file2.mkdirs()) {
            throw new IOException("无法创建目录");
        }
        File[] listFiles = file.listFiles();
        if (listFiles == null) {
            return;
        }
        for (File file3 : listFiles) {
            File file4 = new File(file2, file3.getName());
            if (file3.isDirectory()) {
                copyDirRecursive(file3, file4);
            } else {
                copyFile(file3, file4);
            }
        }
    }

    private static void closeQuietly(InputStream inputStream) {
        if (inputStream == null) {
            return;
        }
        try {
            inputStream.close();
        } catch (Throwable unused) {
        }
    }

    private static void closeQuietly(OutputStream outputStream) {
        if (outputStream == null) {
            return;
        }
        try {
            outputStream.close();
        } catch (Throwable unused) {
        }
    }
}
