package com.pilipala.catpaw;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.os.Build;
import android.system.Os;
import android.system.OsConstants;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.json.JSONObject;
/* loaded from: classes3.dex */
public final class NodeRuntime {
    private static boolean exited;
    private static String rootPath;
    private static boolean started;

    /* JADX INFO: Access modifiers changed from: private */
    public static native int run(String str, String str2, String str3);

    /* loaded from: classes3.dex */
    public static class RuntimeUnavailableException extends IOException {
        RuntimeUnavailableException(String str) {
            super(str);
        }
    }

    /* loaded from: classes3.dex */
    public static final class RuntimeNotInstalledException extends RuntimeUnavailableException {
        public RuntimeNotInstalledException(String str) {
            super(str);
        }
    }

    public static synchronized boolean isStarted() {
        boolean z = false;
        synchronized (NodeRuntime.class) {
            if (started) {
                z = exited ? false : true;
            }
        }
        return z;
    }

    public static synchronized void start(Context context, final String str, final String str2, final String str3) throws IOException {
        synchronized (NodeRuntime.class) {
            if (exited || (started && !str2.equals(rootPath))) {
                throw new IOException("请重新打开应用以启动 CatPaw");
            }
            if (started) {
                return;
            }
            long sysconf = Os.sysconf(OsConstants._SC_PAGESIZE);
            String installedAbi = NodeRuntimeStore.installedAbi(context);
            if (installedAbi != null) {
                if (Build.VERSION.SDK_INT < 24) {
                    throw new RuntimeUnavailableException("官方 Node.js 运行包需要 Android 7.0（API 24）或更高版本，当前系统版本过低，无法运行猫源");
                }
                String installationProblem = NodeRuntimeStore.installationProblem(context, installedAbi, sysconf);
                if (installationProblem != null) {
                    throw new RuntimeUnavailableException(installationProblem);
                }
                File runtimeDir = NodeRuntimeStore.runtimeDir(context, installedAbi);
                try {
                    try {
                        System.loadLibrary("c++_shared");
                    } catch (UnsatisfiedLinkError unused) {
                        throw new RuntimeUnavailableException("已下载的 CatPaw 运行组件无法加载，请重新下载安装");
                    }
                } catch (UnsatisfiedLinkError unused2) {
                    System.load(new File(context.getApplicationInfo().nativeLibraryDir, "libc++_shared.so").getAbsolutePath());
                }
                System.load(new File(runtimeDir, NodeRuntimeStore.LIBNODE).getAbsolutePath());
                System.loadLibrary("marco_node");
                new File(str3).delete();
                rootPath = str2;
                started = true;
                new Thread(null, new Runnable() { // from class: com.pilipala.catpaw.NodeRuntime.1
                    @Override // java.lang.Runnable
                    public void run() {
                        try {
                            NodeRuntime.run(str, str2, str3);
                            synchronized (NodeRuntime.class) {
                                boolean unused3 = NodeRuntime.exited = true;
                            }
                        } catch (Throwable th) {
                            synchronized (NodeRuntime.class) {
                                boolean unused4 = NodeRuntime.exited = true;
                                throw th;
                            }
                        }
                    }
                }, "catpaw-node", 8388608L).start();
            } else if (NodeRuntimeStore.bundledRuntimePresent(context)) {
                if (sysconf > 4096 && !legacyVerifiedPageSize(context, sysconf)) {
                    throw new RuntimeUnavailableException("当前 CatPaw 运行组件尚不支持此设备的 16 KB 内存页，请使用其他片源");
                }
                try {
                    System.loadLibrary("node");
                    System.loadLibrary("marco_node");
                    new File(str3).delete();
                    rootPath = str2;
                    started = true;
                    new Thread(null, new Runnable() { // from class: com.pilipala.catpaw.NodeRuntime.1
                        @Override // java.lang.Runnable
                        public void run() {
                            try {
                                NodeRuntime.run(str, str2, str3);
                                synchronized (NodeRuntime.class) {
                                    boolean unused3 = NodeRuntime.exited = true;
                                }
                            } catch (Throwable th) {
                                synchronized (NodeRuntime.class) {
                                    boolean unused4 = NodeRuntime.exited = true;
                                    throw th;
                                }
                            }
                        }
                    }, "catpaw-node", 8388608L).start();
                } catch (UnsatisfiedLinkError unused3) {
                    throw new RuntimeUnavailableException("安装包缺少兼容的 CatPaw 本机运行组件");
                }
            } else {
                throw new RuntimeNotInstalledException("Node.js 运行环境未安装（约 55 MB）。猫源与 drpy-node 本地包需要它才能运行，请在“设置 > 第三方环境插件配置 > Node.js”里下载安装");
            }
        }
    }

    static boolean verifiedPageSize(Context context, long j) {
        if (j > 16384 || j <= 0) {
            return false;
        }
        String installedAbi = NodeRuntimeStore.installedAbi(context);
        if (installedAbi != null) {
            return NodeRuntimeStore.installationProblem(context, installedAbi, j) == null;
        }
        return legacyVerifiedPageSize(context, j);
    }

    private static boolean legacyVerifiedPageSize(Context context, long j) {
        String[] strArr;
        String str = "";
        if (j <= 16384 && j > 0) {
            try {
                InputStream open = context.getAssets().open("catpaw/runtime-capabilities.json");
                ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                byte[] bArr = new byte[2048];
                while (true) {
                    int read = open.read(bArr);
                    if (read != -1) {
                        if (byteArrayOutputStream.size() + read > 16384) {
                            if (open != null) {
                                open.close();
                            }
                            return false;
                        }
                        byteArrayOutputStream.write(bArr, 0, read);
                    } else {
                        String str2 = new String(byteArrayOutputStream.toByteArray(), "UTF-8");
                        if (open != null) {
                            open.close();
                        }
                        JSONObject jSONObject = new JSONObject(str2);
                        if (jSONObject.optInt("version") == 1 && jSONObject.optInt("maxPageSize") == 16384) {
                            JSONObject jSONObject2 = jSONObject.getJSONObject("abis");
                            ApplicationInfo applicationInfo = context.getApplicationInfo();
                            String[] strArr2 = {NodeRuntimeStore.LIBNODE, NodeRuntimeStore.LIBBRIDGE, "libc++_shared.so"};
                            for (String str3 : Build.SUPPORTED_ABIS) {
                                JSONObject optJSONObject = jSONObject2.optJSONObject(str3);
                                if (optJSONObject != null) {
                                    for (int i = 0; i < 3; i++) {
                                        String str4 = strArr2[i];
                                        String optString = optJSONObject.optString(str4);
                                        if (!optString.matches("[a-f0-9]{64}")) {
                                            break;
                                        }
                                        File file = new File(applicationInfo.nativeLibraryDir, str4);
                                        if (file.isFile()) {
                                            FileInputStream fileInputStream = new FileInputStream(file);
                                            str = digest(fileInputStream);
                                            fileInputStream.close();
                                        } else {
                                            ZipFile zipFile = new ZipFile(applicationInfo.sourceDir);
                                            ZipEntry entry = zipFile.getEntry("lib/" + str3 + "/" + str4);
                                            if (entry != null) {
                                                InputStream inputStream = zipFile.getInputStream(entry);
                                                String digest = digest(inputStream);
                                                if (inputStream != null) {
                                                    inputStream.close();
                                                }
                                                zipFile.close();
                                                str = digest;
                                            } else {
                                                zipFile.close();
                                            }
                                        }
                                        if (!optString.equals(str)) {
                                            break;
                                        }
                                    }
                                    return true;
                                }
                            }
                        }
                        return false;
                    }
                }
            } catch (Exception unused) {
            }
        }
        return false;
    }

    private static String digest(InputStream inputStream) throws Exception {
        MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
        byte[] bArr = new byte[65536];
        while (true) {
            int read = inputStream.read(bArr);
            if (read == -1) {
                break;
            }
            messageDigest.update(bArr, 0, read);
        }
        StringBuilder sb = new StringBuilder();
        for (byte b : messageDigest.digest()) {
            sb.append(String.format(Locale.US, "%02x", Integer.valueOf(b & 255)));
        }
        return sb.toString();
    }
}
