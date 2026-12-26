package yysj.ooook.cn;

import android.content.Context;
import android.os.Build;
import com.google.common.base.Ascii;
import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;
/* loaded from: classes3.dex */
public final class PhpRuntimeStore {
    public static final String ABI = "arm64-v8a";
    public static final long ARCHIVE_BYTES = 13952791;
    public static final String ARCHIVE_FILE = "PHP-8.3-Android-arm64-PM5.tar.gz";
    public static final String ARCHIVE_SHA256 = "2ed1d768d736ce6a22d3c2949235cd15b3f89456933c5918a74d02a90795529c";
    public static final String ARCHIVE_URL = "https://gh-proxy.com/https://github.com/pmmp/PHP-Binaries/releases/download/pm5-php-8.3-latest/PHP-8.3-Android-arm64-PM5.tar.gz";
    public static final String BIN_NAME = "php";
    public static final String BIN_REL = "bin/php7/bin/php";
    public static final String CAPABILITY_FILE = "capability.json";
    public static final String DIR_NAME = "php-runtime";
    public static final String INI_NAME = "php.ini";
    public static final String OFFICIAL_ARCHIVE_URL = "https://github.com/pmmp/PHP-Binaries/releases/download/pm5-php-8.3-latest/PHP-8.3-Android-arm64-PM5.tar.gz";
    public static final String PARTIAL_SUFFIX = ".partial";
    public static final String[] SPIDER_EXTENSIONS = {"curl", "openssl", "mbstring", "json", "dom", "SimpleXML", "xml", "xmlreader", "xmlwriter", "fileinfo", "gd", "zip", "zlib", "sqlite3", "sockets", "hash", "pcre"};
    public static final String UPSTREAM = "pmmp/PHP-Binaries pm5-php-8.3-latest";
    public static final String VERSION = "8.3.29";

    private PhpRuntimeStore() {
    }

    public static File runtimeRoot(Context context) {
        return new File(context.getFilesDir(), DIR_NAME);
    }

    public static File runtimeDir(Context context) {
        return new File(runtimeRoot(context), ABI);
    }

    public static File interpreter(Context context) {
        return new File(runtimeDir(context), BIN_NAME);
    }

    public static File iniFile(Context context) {
        return new File(runtimeDir(context), INI_NAME);
    }

    public static File capabilityFile(Context context) {
        return new File(runtimeDir(context), "capability.json");
    }

    public static File partialArchive(Context context) {
        return new File(runtimeRoot(context), "PHP-8.3-Android-arm64-PM5.tar.gz.partial");
    }

    public static boolean deviceSupported() {
        String str;
        try {
            if (Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0) {
                str = Build.SUPPORTED_ABIS[0];
            } else {
                str = Build.CPU_ABI;
            }
        } catch (Throwable unused) {
            str = Build.CPU_ABI;
        }
        if (str == null) {
            str = "";
        }
        return ABI.equalsIgnoreCase(str);
    }

    public static boolean isInstalled(Context context) {
        return context != null && deviceSupported() && interpreter(context).isFile() && capabilityFile(context).isFile();
    }

    public static long installedBytes(Context context) {
        File interpreter = interpreter(context);
        if (interpreter.isFile()) {
            return interpreter.length();
        }
        return -1L;
    }

    public static JSONObject installedInfo(Context context) {
        File capabilityFile = capabilityFile(context);
        if (!capabilityFile.isFile()) return null;
        try {
            byte[] bArr = new byte[(int) Math.min(capabilityFile.length(), 65536L)];
            try (FileInputStream in = new FileInputStream(capabilityFile)) {
                int read = in.read(bArr);
                if (read <= 0) return null;
                return new JSONObject(new String(bArr, 0, read, "UTF-8"));
            }
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static void writeCapability(Context context, String str, long j) throws IOException {
        File runtimeDir = runtimeDir(context);
        if (!runtimeDir.isDirectory() && !runtimeDir.mkdirs()) {
            throw new IOException("无法创建 PHP 运行环境目录");
        }
        JSONObject jSONObject = new JSONObject();
        try {
            jSONObject.put("version", "8.3.29").put("abi", ABI).put("archiveSha256", str).put("installedBytes", j);
        } catch (Throwable unused) {
        }
        writeText(new File(runtimeDir, "capability.json"), jSONObject.toString());
    }

    public static String sha256(File file) throws IOException {
        try {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            BufferedInputStream bufferedInputStream = new BufferedInputStream(new FileInputStream(file), 65536);
            try {
                byte[] bArr = new byte[65536];
                while (true) {
                    int read = bufferedInputStream.read(bArr);
                    if (read == -1) {
                        closeQuietly(bufferedInputStream);
                        return hex(messageDigest.digest());
                    }
                    messageDigest.update(bArr, 0, read);
                }
            } catch (Throwable th) {
                closeQuietly(bufferedInputStream);
                throw th;
            }
        } catch (Throwable th2) {
            throw new IOException("SHA-256 不可用", th2);
        }
    }

    static String hex(byte[] bArr) {
        StringBuilder sb = new StringBuilder(bArr.length * 2);
        for (byte b : bArr) {
            sb.append(Character.forDigit((b >> 4) & 15, 16));
            sb.append(Character.forDigit(b & Ascii.SI, 16));
        }
        return sb.toString();
    }

    public static int[] inspectElf(File file) throws IOException {
        FileInputStream fileInputStream = new FileInputStream(file);
        try {
            byte[] bArr = new byte[20];
            int i = 0;
            while (i < 20) {
                int read = fileInputStream.read(bArr, i, 20 - i);
                if (read < 0) {
                    break;
                }
                i += read;
            }
            return inspectElfPrefix(bArr, i);
        } finally {
            closeQuietly(fileInputStream);
        }
    }

    static int[] inspectElfPrefix(byte[] bArr, int i) {
        if (i >= 20) {
            int i2 = 0;
            if (bArr[0] == Byte.MAX_VALUE && bArr[1] == 69 && bArr[2] == 76 && bArr[3] == 70) {
                byte b = bArr[4];
                if (b == 2) {
                    i2 = 64;
                } else if (b == 1) {
                    i2 = 32;
                }
                return new int[]{i2, ((bArr[19] & 255) << 8) | (bArr[18] & 255)};
            }
            return null;
        }
        return null;
    }

    public static boolean isArm64Elf(int[] iArr) {
        return iArr != null && iArr[0] == 64 && iArr[1] == 183;
    }

    public static Probe probeInstalled(Context context) {
        if (!isInstalled(context)) {
            return new Probe(false, "PHP 运行环境未安装");
        }
        File interpreter = interpreter(context);
        if (interpreter.canRead()) {
            try {
                ProcessBuilder processBuilder = new ProcessBuilder(interpreter.getAbsolutePath(), "-v");
                processBuilder.redirectErrorStream(true);
                Process start = processBuilder.start();
                String readBounded = readBounded(start.getInputStream(), 16384);
                if (!start.waitFor(8L, TimeUnit.SECONDS)) {
                    start.destroyForcibly();
                    return new Probe(false, "PHP 探测超时（设备可能禁止执行该二进制）");
                }
                int exitValue = start.exitValue();
                String lowerCase = readBounded == null ? "" : readBounded.toLowerCase(Locale.ROOT);
                if (exitValue == 0 && lowerCase.contains("php ")) {
                    return new Probe(true, readBounded.trim().isEmpty() ? "PHP 8.3.29" : readBounded.trim());
                }
                return new Probe(false, "PHP 探测失败（exit " + exitValue + "）：" + shortTail(readBounded));
            } catch (Throwable th) {
                return new Probe(false, "PHP 无法执行（" + th.getClass().getSimpleName() + "：" + th.getMessage() + "）");
            }
        }
        return new Probe(false, "PHP 解释器不可读");
    }

    private static String readBounded(InputStream inputStream, int i) throws IOException {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        byte[] bArr = new byte[4096];
        while (true) {
            int read = inputStream.read(bArr);
            if (read == -1 || byteArrayOutputStream.size() + read > i) {
                break;
            }
            byteArrayOutputStream.write(bArr, 0, read);
        }
        return new String(byteArrayOutputStream.toByteArray(), "UTF-8");
    }

    private static String shortTail(String str) {
        if (str == null) {
            return "";
        }
        String replace = str.trim().replace('\n', ' ');
        return replace.length() > 160 ? replace.substring(0, 160) : replace;
    }

    /* loaded from: classes3.dex */
    public static final class Probe {
        public final String detail;
        public final boolean ok;

        /* JADX INFO: Access modifiers changed from: package-private */
        public Probe(boolean z, String str) {
            this.ok = z;
            this.detail = str;
        }
    }

    public static void deleteRuntime(Context context) throws IOException {
        deleteRecursive(runtimeRoot(context));
    }

    public static void cleanupPartials(Context context) {
        File partialArchive = partialArchive(context);
        if (partialArchive.isFile()) {
            partialArchive.delete();
        }
    }

    public static void deleteRecursive(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        File[] listFiles = file.listFiles();
        if (listFiles != null) {
            for (File file2 : listFiles) {
                deleteRecursive(file2);
            }
        }
        file.delete();
    }

    static void writeText(File file, String str) throws IOException {
        FileOutputStream fileOutputStream = new FileOutputStream(file);
        try {
            fileOutputStream.write(str.getBytes("UTF-8"));
            fileOutputStream.flush();
        } finally {
            fileOutputStream.close();
        }
    }

    static void closeQuietly(InputStream inputStream) {
        if (inputStream == null) {
            return;
        }
        try {
            inputStream.close();
        } catch (Throwable unused) {
        }
    }

    public static String describeSize(long j) {
        if (j >= 1024) {
            return j < 1048576 ? String.format(Locale.ROOT, "%.1f KB", Double.valueOf(j / 1024.0d)) : String.format(Locale.ROOT, "%.1f MB", Double.valueOf(j / 1048576.0d));
        }
        return j + " B";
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
}
