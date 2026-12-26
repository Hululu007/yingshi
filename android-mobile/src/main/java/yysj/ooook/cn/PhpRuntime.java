package yysj.ooook.cn;

import android.app.Application;
import android.content.Context;
import java.io.IOException;
/* loaded from: classes3.dex */
public final class PhpRuntime {
    public static final String UPSTREAM = "pmmp/PHP-Binaries pm5-php-8.3-latest";
    public static final long UPSTREAM_DOWNLOAD_BYTES_ANDROID = 13952791;
    public static final long UPSTREAM_INSTALLED_BYTES_ANDROID = 37748736;
    public static final String UPSTREAM_SHA256_ANDROID = "2ed1d768d736ce6a22d3c2949235cd15b3f89456933c5918a74d02a90795529c";
    public static final String VERSION = "8.3.29";
    public static final String[] SPIDER_EXTENSIONS = PhpRuntimeStore.SPIDER_EXTENSIONS;
    public static final String[] MISSING_EXTENSIONS = {"intl"};

    private PhpRuntime() {
    }

    public static Context appContext() {
        try {
            Application application = (Application) Class.forName("android.app.ActivityThread").getMethod("currentApplication", null).invoke(null, null);
            if (application != null) {
                return application.getApplicationContext();
            }
            return null;
        } catch (Throwable unused) {
            return null;
        }
    }

    public static boolean isAvailable() {
        Context appContext = appContext();
        return appContext != null && PhpRuntimeStore.isInstalled(appContext);
    }

    public static boolean isAvailableProbed() {
        Context appContext = appContext();
        if (appContext == null) {
            return false;
        }
        return PhpRuntimeStore.probeInstalled(appContext).ok;
    }

    public static PhpRuntimeStore.Probe probe() {
        Context appContext = appContext();
        if (appContext == null) {
            return new PhpRuntimeStore.Probe(false, "无法获取应用上下文");
        }
        return PhpRuntimeStore.probeInstalled(appContext);
    }

    public static String statusCode() {
        return !PhpRuntimeStore.deviceSupported() ? "php_runtime_unsupported_abi" : isAvailable() ? "php_runtime_installed" : "php_runtime_not_installed";
    }

    public static String statusMessage() {
        if (PhpRuntimeStore.deviceSupported()) {
            return isAvailable() ? "PHP 运行环境已安装（8.3.29），设备端 PHP 爬虫可用。" : "PHP 运行环境未安装。请在“设置 > 第三方环境插件配置 > PHP 运行环境”里下载安装（约 14 MB 压缩包，仅 arm64）。服务端 PHP 生成的配置（Apple CMS）不受影响，可正常导入。";
        }
        return "PHP 运行环境仅支持 arm64 设备，当前设备不兼容。";
    }

    public static void requireAvailable() throws IOException {
        if (!isAvailable()) {
            throw new IOException(statusMessage());
        }
    }
}
