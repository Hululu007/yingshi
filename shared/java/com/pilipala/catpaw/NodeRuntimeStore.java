package com.pilipala.catpaw;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.os.Build;
import yysj.ooook.cn.PhpRuntimeStore;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.json.JSONObject;
/* loaded from: classes3.dex */
public final class NodeRuntimeStore {
    public static final String ARCHIVE_FILE = "nodejs-mobile-v18.20.4-android.zip";
    public static final String CAPABILITY_FILE = "capability.json";
    public static final String DIR_NAME = "node-runtime";
    public static final String LIBBRIDGE = "libmarco_node.so";
    private static final long MAX_ARCHIVE_MEMBER_BYTES = 167772160;
    public static final int MIN_API = 24;
    public static final String PARTIAL_SUFFIX = ".partial";
    public static final String RUNTIME_ARCHIVE_SHA256 = "bd7321eaa1a7602fbe0bb87302df2d79d87835cf4363fbdd17c350dbb485c2af";
    public static final int RUNTIME_MIN_API = 24;
    public static final String RUNTIME_SOURCE = "https://github.com/nodejs-mobile/nodejs-mobile";
    public static final String VERSION = "18.20.4";
    public static final String[] RUNTIME_ABIS = {"armeabi-v7a", PhpRuntimeStore.ABI, "x86_64"};
    public static final String LIBNODE = "libnode.so";
    public static final String[] RUNTIME_LIBRARIES = {LIBNODE};

    private NodeRuntimeStore() {
    }

    public static String pinnedLibnodeSha256(String str) {
        if (PhpRuntimeStore.ABI.equals(str)) {
            return "7c907316beb6e78e34495926c9ac1befe079369b14650d508ea812929258250c";
        }
        if ("armeabi-v7a".equals(str)) {
            return "d60451f64718354b1a3d4857d20fbe56cc3a3dbe2c319c2911342aea2bbef92d";
        }
        if ("x86_64".equals(str)) {
            return "9acba7e26a1e864f13b78f1b7121773643f3f33a4c6a2fe7d4f63eb06d4d3af1";
        }
        return null;
    }

    public static String primaryAbi() {
        String[] strArr = Build.SUPPORTED_ABIS;
        if (strArr == null || strArr.length <= 0) {
            return null;
        }
        return strArr[0];
    }

    public static File runtimeRoot(Context context) {
        return new File(context.getFilesDir(), DIR_NAME);
    }

    public static File runtimeDir(Context context, String str) {
        File runtimeRoot = runtimeRoot(context);
        if (str == null) {
            str = "";
        }
        return new File(runtimeRoot, str);
    }

    public static File runtimeDir(Context context) {
        return runtimeDir(context, primaryAbi());
    }

    public static File capabilityFile(Context context, String str) {
        return new File(runtimeDir(context, str), "capability.json");
    }

    public static File libraryFile(Context context, String str, String str2) {
        return new File(runtimeDir(context, str), str2);
    }

    public static boolean isInstalled(Context context) {
        return installedAbi(context) != null;
    }

    public static String installedAbi(Context context) {
        String primaryAbi = primaryAbi();
        if (primaryAbi == null || context == null) {
            return null;
        }
        File runtimeDir = runtimeDir(context, primaryAbi);
        if (capabilityFile(context, primaryAbi).isFile() && new File(runtimeDir, LIBNODE).isFile()) {
            return primaryAbi;
        }
        return null;
    }

    public static long installedBytes(Context context, String str) {
        if (str == null) {
            return -1L;
        }
        File libraryFile = libraryFile(context, str, LIBNODE);
        if (libraryFile.isFile()) {
            return libraryFile.length();
        }
        return -1L;
    }

    public static JSONObject readCapability(Context context, String str) throws Exception {
        FileInputStream fileInputStream = new FileInputStream(capabilityFile(context, str));
        try {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            byte[] bArr = new byte[2048];
            while (true) {
                int read = fileInputStream.read(bArr);
                if (read != -1) {
                    if (byteArrayOutputStream.size() + read > 16384) {
                        throw new IOException("Node 运行时 capability 过大");
                    }
                    byteArrayOutputStream.write(bArr, 0, read);
                } else {
                    return new JSONObject(new String(byteArrayOutputStream.toByteArray(), "UTF-8"));
                }
            }
        } finally {
            fileInputStream.close();
        }
    }

    public static void writeCapability(File file, String str, String str2, String str3, String str4, long j) throws Exception {
        JSONObject put = new JSONObject().put("version", 2).put("pageSize", 4096).put("abi", str).put(LIBNODE, str2);
        if (str3 == null) {
            str3 = "";
        }
        JSONObject put2 = put.put("archiveSha256", str3);
        if (str4 == null) {
            str4 = "";
        }
        JSONObject put3 = put2.put("sourceUrl", str4).put("installedBytes", j);
        FileOutputStream fileOutputStream = new FileOutputStream(new File(file, "capability.json"));
        try {
            fileOutputStream.write(put3.toString().getBytes("UTF-8"));
            fileOutputStream.getFD().sync();
        } finally {
            fileOutputStream.close();
        }
    }

    public static String installationProblem(Context context, String str, long j) {
        if (str == null) {
            return "Node.js 运行环境未安装";
        }
        if (Build.VERSION.SDK_INT < 24) {
            return "官方 Node.js 运行包需要 Android 7.0（API 24）或更高版本，当前系统版本过低，无法运行猫源";
        }
        try {
            JSONObject readCapability = readCapability(context, str);
            if (readCapability.optInt("version") == 2 && readCapability.optInt("pageSize") == 4096 && str.equals(readCapability.optString("abi"))) {
                String optString = readCapability.optString(LIBNODE);
                if (optString.matches("[a-f0-9]{64}")) {
                    File libraryFile = libraryFile(context, str, LIBNODE);
                    if (libraryFile.isFile()) {
                        FileInputStream fileInputStream = new FileInputStream(libraryFile);
                        String sha256 = sha256(fileInputStream);
                        fileInputStream.close();
                        if (!optString.equals(sha256)) {
                            return "已下载的 Node.js 运行环境校验失败（libnode.so 已损坏），请重新下载安装";
                        }
                        if (j == 16384 && !inspectElf(libraryFile(context, str, LIBNODE)).compatible16kb) {
                            return "官方 Node.js 安装包不支持 16 KB 内存页设备，无法在此设备加载";
                        }
                        if (bridgePresent(context, str)) {
                            return null;
                        }
                        return "安装包缺少 CatPaw 桥组件（libmarco_node.so），请重新安装应用";
                    }
                    return "已下载的 Node.js 运行环境不完整，请重新下载安装";
                }
                return "已下载的 Node.js 运行环境信息损坏，请重新下载安装";
            }
            return "已下载的 Node.js 运行环境信息损坏，请重新下载安装";
        } catch (Exception unused) {
            return "已下载的 Node.js 运行环境无法读取，请重新下载安装";
        }
    }

    public static boolean bridgePresent(Context context, String str) {
        try {
            ApplicationInfo applicationInfo = context.getApplicationInfo();
            if (new File(applicationInfo.nativeLibraryDir, LIBBRIDGE).isFile()) {
                return true;
            }
            ZipFile zipFile = new ZipFile(applicationInfo.sourceDir);
            StringBuilder sb = new StringBuilder("lib/");
            sb.append(str);
            sb.append("/libmarco_node.so");
            boolean z = zipFile.getEntry(sb.toString()) != null;
            zipFile.close();
            return z;
        } catch (Exception unused) {
            return false;
        }
    }

    public static boolean bundledRuntimePresent(Context context) {
        try {
            ZipFile zipFile = new ZipFile(context.getApplicationInfo().sourceDir);
            for (String str : Build.SUPPORTED_ABIS) {
                if (zipFile.getEntry("lib/" + str + "/" + LIBNODE) != null) {
                    zipFile.close();
                    return true;
                }
            }
            zipFile.close();
        } catch (Exception unused) {
        }
        return false;
    }

    public static void deleteRuntime(Context context) throws IOException {
        deleteRecursive(runtimeRoot(context));
    }

    public static void cleanupPartials(Context context) {
        File[] listFiles;
        File runtimeRoot = runtimeRoot(context);
        File[] listFiles2 = runtimeRoot.isDirectory() ? runtimeRoot.listFiles() : null;
        if (listFiles2 == null) {
            return;
        }
        for (File file : listFiles2) {
            if (file.getName().endsWith(".partial")) {
                file.delete();
            }
            if (file.isDirectory() && (listFiles = file.listFiles()) != null) {
                for (File file2 : listFiles) {
                    if (file2.getName().endsWith(".partial")) {
                        file2.delete();
                    }
                }
            }
        }
    }

    public static void deleteRecursive(File file) {
        File[] listFiles;
        if (file == null || !file.exists()) {
            return;
        }
        if (file.isDirectory() && (listFiles = file.listFiles()) != null) {
            for (File file2 : listFiles) {
                deleteRecursive(file2);
            }
        }
        file.delete();
    }

    public static String sha256(InputStream inputStream) throws Exception {
        MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
        byte[] bArr = new byte[65536];
        while (true) {
            int read = inputStream.read(bArr);
            if (read == -1) {
                return hex(messageDigest.digest());
            }
            messageDigest.update(bArr, 0, read);
        }
    }

    public static String sha256(File file) throws Exception {
        FileInputStream fileInputStream = new FileInputStream(file);
        try {
            return sha256(fileInputStream);
        } finally {
            fileInputStream.close();
        }
    }

    public static String sha256(byte[] bArr) throws Exception {
        return hex(MessageDigest.getInstance("SHA-256").digest(bArr));
    }

    static String hex(byte[] bArr) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bArr) {
            sb.append(String.format(Locale.US, "%02x", Integer.valueOf(b & 255)));
        }
        return sb.toString();
    }

    public static String describeSize(long j) {
        if (j < 0) {
            return "未知";
        }
        if (j >= 1024) {
            return j < 1048576 ? String.format(Locale.US, "%.1f KB", Double.valueOf(j / 1024.0d)) : String.format(Locale.US, "%.1f MB", Double.valueOf(j / 1048576.0d));
        }
        return j + " B";
    }

    static Set<String> expectedArchiveMembers() {
        String[] strArr;
        HashSet hashSet = new HashSet();
        for (String str : RUNTIME_ABIS) {
            hashSet.add("bin/" + str + "/libnode.so");
        }
        return hashSet;
    }

    public static JSONObject verifyArchive(File file, String str) throws IOException {
        String str2;
        int i;
        String str3;
        String name;
        String str4 = "armeabi-v7a";
        try {
            ZipFile zipFile = new ZipFile(file);
            String str5 = "无法识别设备架构";
            try {
                try {
                    if (str == null) {
                        throw new IOException("无法识别设备架构");
                    }
                    Set<String> expectedArchiveMembers = expectedArchiveMembers();
                    HashSet<String> hashSet = new HashSet();
                    Iterator it = Collections.list(zipFile.entries()).iterator();
                    while (true) {
                        String str6 = "/";
                        if (it.hasNext()) {
                            ZipEntry zipEntry = (ZipEntry) it.next();
                            name = zipEntry.getName();
                            if (name == null || name.contains("..") || name.startsWith("/") || zipEntry.isDirectory()) {
                                break;
                            } else if (!hashSet.add(name)) {
                                throw new IOException("安装包包含重复文件：" + name);
                            }
                        } else if (!hashSet.containsAll(expectedArchiveMembers)) {
                            throw new IOException("安装包内容与官方发布不一致（缺少 libnode.so），拒绝安装");
                        } else {
                            for (String str7 : hashSet) {
                                if (!expectedArchiveMembers.contains(str7) && !str7.startsWith("include/")) {
                                    throw new IOException("安装包内容与官方发布不一致（多余文件：" + str7 + "），拒绝安装");
                                }
                            }
                            JSONObject jSONObject = new JSONObject();
                            String[] strArr = RUNTIME_ABIS;
                            int length = strArr.length;
                            int i2 = 0;
                            while (i2 < length) {
                                String str8 = strArr[i2];
                                String str9 = "bin/" + str8 + str6 + LIBNODE;
                                ZipEntry entry = zipFile.getEntry(str9);
                                if (entry != null && entry.getSize() > 0) {
                                    String[] strArr2 = strArr;
                                    int i3 = length;
                                    if (entry.getSize() <= MAX_ARCHIVE_MEMBER_BYTES) {
                                        String pinnedLibnodeSha256 = pinnedLibnodeSha256(str8);
                                        if (pinnedLibnodeSha256 == null) {
                                            throw new IOException(str5);
                                        }
                                        try {
                                            ElfInfo elfPrefix = elfPrefix(zipFile, str9);
                                            int i4 = str4.equals(str8) ? 32 : 64;
                                            if (str4.equals(str8)) {
                                                str3 = str6;
                                                str2 = str4;
                                                i = 40;
                                            } else {
                                                str2 = str4;
                                                i = PhpRuntimeStore.ABI.equals(str8) ? 183 : 62;
                                                str3 = str6;
                                            }
                                            if (elfPrefix.bits != i4 || elfPrefix.machine != i) {
                                                throw new IOException("安装包架构不符：" + str9);
                                            } else if (!elfPrefix.compatible4kb) {
                                                throw new IOException("安装包 libnode.so 不是官方 4 KB 对齐版本：" + str9);
                                            } else {
                                                String str10 = str5;
                                                try {
                                                    String hashMember = hashMember(zipFile, str9, MAX_ARCHIVE_MEMBER_BYTES);
                                                    if (!hashMember.equals(pinnedLibnodeSha256)) {
                                                        throw new IOException("安装包文件校验失败：" + str9);
                                                    }
                                                    jSONObject.put(str8, new JSONObject().put(LIBNODE, new JSONObject().put("sha256", hashMember).put("bytes", entry.getSize()).put("bits", elfPrefix.bits).put("machine", elfPrefix.machine)));
                                                    i2++;
                                                    strArr = strArr2;
                                                    str5 = str10;
                                                    length = i3;
                                                    str4 = str2;
                                                    str6 = str3;
                                                } catch (Exception unused) {
                                                    throw new IOException("安装包文件校验失败：" + str9);
                                                }
                                            }
                                        } catch (Exception unused2) {
                                            throw new IOException("安装包架构不符：" + str9);
                                        }
                                    }
                                }
                                throw new IOException("安装包文件大小不符：" + str9);
                            }
                            try {
                                JSONObject put = new JSONObject().put("version", 1).put("kind", "nodejs-mobile-android").put("source", RUNTIME_SOURCE).put("archiveSha256", sha256(file)).put("minApi", 24).put("abis", jSONObject);
                                try {
                                    zipFile.close();
                                } catch (IOException unused3) {
                                }
                                return put;
                            } catch (Exception unused4) {
                                throw new IOException("安装包校验失败");
                            }
                        }
                    }
                    throw new IOException("安装包包含非法路径：" + name);
                } catch (Throwable th) {
                    try {
                        zipFile.close();
                    } catch (IOException unused5) {
                    }
                    throw th;
                }
            } catch (IOException e) {
                throw e;
            } catch (Exception e2) {
                throw new IOException("安装失败：" + e2.getMessage());
            }
        } catch (Exception unused6) {
            throw new IOException("安装包不是有效的 ZIP 文件");
        }
    }

    static String hashMember(ZipFile zipFile, String str, long j) throws Exception {
        ZipEntry entry = zipFile.getEntry(str);
        if (entry == null) {
            throw new IOException("安装包缺少文件：" + str);
        }
        InputStream inputStream = zipFile.getInputStream(entry);
        try {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            byte[] bArr = new byte[65536];
            long j2 = 0;
            while (true) {
                int read = inputStream.read(bArr);
                if (read == -1) {
                    return hex(messageDigest.digest());
                }
                j2 += read;
                if (j2 > j) {
                    throw new IOException("文件超过大小上限");
                }
                messageDigest.update(bArr, 0, read);
            }
        } finally {
            try {
                inputStream.close();
            } catch (IOException unused) {
            }
        }
    }

    public static ElfInfo elfPrefix(ZipFile zipFile, String str) throws Exception {
        ZipEntry entry = zipFile.getEntry(str);
        if (entry == null) {
            throw new IOException("安装包缺少文件：" + str);
        }
        InputStream inputStream = zipFile.getInputStream(entry);
        try {
            byte[] bArr = new byte[16384];
            int i = 0;
            while (i < 16384) {
                int read = inputStream.read(bArr, i, 16384 - i);
                if (read == -1) {
                    break;
                }
                i += read;
            }
            return inspectElf(bArr, i, entry.getSize());
        } finally {
            try {
                inputStream.close();
            } catch (IOException unused) {
            }
        }
    }

    /* loaded from: classes3.dex */
    public static final class ElfInfo {
        public final int bits;
        public final boolean compatible16kb;
        public final boolean compatible4kb;
        public final int machine;

        ElfInfo(int i, int i2, boolean z, boolean z2) {
            this.bits = i;
            this.machine = i2;
            this.compatible16kb = z;
            this.compatible4kb = z2;
        }
    }

    public static ElfInfo inspectElf(File file) throws IOException {
        FileInputStream fileInputStream = new FileInputStream(file);
        try {
            byte[] bArr = new byte[16384];
            int i = 0;
            while (i < 16384) {
                int read = fileInputStream.read(bArr, i, 16384 - i);
                if (read == -1) {
                    break;
                }
                i += read;
            }
            if (i < 16) {
                throw new IOException("不是 ELF 文件");
            }
            return inspectElf(bArr, i, file.length());
        } finally {
            fileInputStream.close();
        }
    }

    public static ElfInfo inspectElf(byte[] bArr, int i, long j) throws IOException {
        boolean z;
        long u32;
        int u16;
        int u162;
        long u322;
        long u323;
        long u324;
        long u325;
        long u326;
        if (i < 16 || bArr[0] != Byte.MAX_VALUE || bArr[1] != 69 || bArr[2] != 76 || bArr[3] != 70 || bArr[5] != 1) {
            throw new IOException("不是小端 ELF 文件");
        }
        byte b = bArr[4];
        if (b == 2) {
            z = true;
        } else if (b != 1) {
            throw new IOException("不支持的 ELF 类型");
        } else {
            z = false;
        }
        if (i < (z ? 64 : 52)) {
            throw new IOException("ELF 头被截断");
        }
        int u163 = u16(bArr, 18);
        if (z) {
            u32 = u64(bArr, 32);
            u16 = u16(bArr, 54);
            u162 = u16(bArr, 56);
        } else {
            u32 = u32(bArr, 28);
            u16 = u16(bArr, 42);
            u162 = u16(bArr, 44);
        }
        int i2 = z ? 56 : 32;
        if (u162 == 0 || u162 == 65535 || u16 < i2) {
            throw new IOException("无效的 ELF 程序表");
        }
        if ((u16 * u162) + u32 <= i) {
            int i3 = 0;
            boolean z2 = true;
            boolean z3 = true;
            for (int i4 = 0; i4 < u162; i4++) {
                int i5 = ((int) u32) + (u16 * i4);
                if (u32(bArr, i5) == 1) {
                    if (z) {
                        u322 = u64(bArr, i5 + 8);
                        u323 = u64(bArr, i5 + 16);
                        u324 = u64(bArr, i5 + 32);
                        u325 = u64(bArr, i5 + 40);
                        u326 = u64(bArr, i5 + 48);
                    } else {
                        u322 = u32(bArr, i5 + 4);
                        u323 = u32(bArr, i5 + 8);
                        u324 = u32(bArr, i5 + 16);
                        u325 = u32(bArr, i5 + 20);
                        u326 = u32(bArr, i5 + 28);
                    }
                    if (u324 > u325 || u322 + u324 > j) {
                        throw new IOException("ELF 段超出文件范围");
                    }
                    z2 = z2 && (u326 >= 16384 && (u326 & (u326 - 1)) == 0 && u322 % 16384 == u323 % 16384);
                    z3 = z3 && !(u326 < 1 || u326 > 4096 || (u326 & (u326 - 1)) != 0 || u322 % 4096 != u323 % 4096);
                    i3++;
                }
            }
            if (i3 == 0) {
                throw new IOException("ELF 没有 LOAD 段");
            }
            return new ElfInfo(b * 32, u163, z2, z3);
        }
        throw new IOException("ELF 程序表被截断");
    }

    private static int u16(byte[] bArr, int i) {
        return ((bArr[i + 1] & 255) << 8) | (bArr[i] & 255);
    }

    private static long u32(byte[] bArr, int i) {
        return ((bArr[i + 3] & 255) << 24) | (bArr[i] & 255) | ((bArr[i + 1] & 255) << 8) | ((bArr[i + 2] & 255) << 16);
    }

    private static long u64(byte[] bArr, int i) {
        return (u32(bArr, i + 4) << 32) | u32(bArr, i);
    }
}
