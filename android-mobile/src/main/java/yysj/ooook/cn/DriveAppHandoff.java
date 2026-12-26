package yysj.ooook.cn;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.SystemClock;
import android.widget.ImageView;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import java.lang.ref.WeakReference;
import java.util.List;

/** Hands only the selected provider's active QR to its Android app. */
final class DriveAppHandoff {
    private static WeakReference<MainActivity> owner = new WeakReference<>(null);
    private static String expectedDrive = "";
    private static long expiresAt;

    private DriveAppHandoff() {}

    static void expectPluginQr(MainActivity a, String key) {
        owner = new WeakReference<>(a);
        expectedDrive = key;
        expiresAt = SystemClock.elapsedRealtime() + 15000L;
    }

    static void bindPluginQr(MainActivity a, ImageView view) {
        final String drive = expectedDrive;
        if (a != owner.get()
                || SystemClock.elapsedRealtime() > expiresAt
                || ExtendedQrLogin.appPackage(drive).isEmpty()
                || view.hasOnClickListeners()) return;
        if (!(view.getDrawable() instanceof BitmapDrawable)) return;
        view.setOnClickListener(
                v -> {
                    Drawable drawable = view.getDrawable();
                    if (!(drawable instanceof BitmapDrawable)) return;
                    Bitmap bitmap = ((BitmapDrawable) drawable).getBitmap();
                    a.worker.execute(
                            () -> {
                                String url = decode(bitmap);
                                if (url == null) return;
                                a.ui.post(
                                        () -> {
                                            if (!a.isFinishing()
                                                    && view.isAttachedToWindow()
                                                    && view.getDrawable() == drawable) {
                                                open(a, drive, url);
                                            }
                                        });
                            });
                });
    }

    private static String decode(Bitmap bitmap) {
        if (bitmap == null || bitmap.isRecycled()) return null;
        try {
            int width = bitmap.getWidth(), height = bitmap.getHeight();
            if (width < 32 || height < 32) return null;
            if (Math.max(width, height) > 800) {
                float scale = 800f / Math.max(width, height);
                bitmap =
                        Bitmap.createScaledBitmap(
                                bitmap,
                                Math.max(1, Math.round(width * scale)),
                                Math.max(1, Math.round(height * scale)),
                                false);
                width = bitmap.getWidth();
                height = bitmap.getHeight();
            }
            int[] pixels = new int[width * height];
            bitmap.getPixels(pixels, 0, width, 0, 0, width, height);
            RGBLuminanceSource image = new RGBLuminanceSource(width, height, pixels);
            return new QRCodeReader()
                    .decode(new BinaryBitmap(new HybridBinarizer(image)))
                    .getText();
        } catch (Exception ignored) {
            return null;
        }
    }

    static void open(MainActivity a, String key, String url) {
        String pkg = ExtendedQrLogin.appPackage(key);
        if (pkg.isEmpty()) {
            a.toast("未检测到可跳转的对应网盘 App");
            return;
        }
        List<String> links = new java.util.ArrayList<>();
        // Janky 1:1：先用 qklink://open?url= 携带扫码登录 URL，再直接把官方登录 URL 交给对应 App，
        // 让夸克/UC 弹出「即将通过扫码登录 … PC 端 / 确认登录」，而不是只打开网盘首页。
        links.addAll(NetdiskAuthService.buildSameDeviceDeepLinks(key, url));
        if (url != null && !url.trim().isEmpty()
                && (url.startsWith("https://") || url.startsWith("http://"))) {
            links.add(Math.min(1, links.size()), url.trim());
        }
        for (String link : links) {
            try {
                a.startActivity(
                        new Intent(Intent.ACTION_VIEW, Uri.parse(link))
                                .setPackage(pkg)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return;
            } catch (ActivityNotFoundException | SecurityException ignored) {
                // Some app versions only accept their own scanner's input.
            }
        }
        String name = NetdiskCookieSync.displayNameForDrive(key);
        Intent launch = a.getPackageManager().getLaunchIntentForPackage(pkg);
        if (launch == null) {
            a.toast("未检测到可处理此二维码的 " + name + " App，可用另一台设备扫码");
            return;
        }
        MobileBottomSheet.showConfirm(
                a,
                name + " · 从相册扫码",
                "已截下登录二维码时，可打开 App，在「扫一扫」中从相册选取。还没有截图时，点取消返回二维码。",
                "打开 " + name,
                false,
                () -> {
                    try {
                        a.startActivity(launch);
                    } catch (ActivityNotFoundException | SecurityException e) {
                        a.toast("无法打开 App，请使用另一台设备扫码");
                    }
                });
    }
}
