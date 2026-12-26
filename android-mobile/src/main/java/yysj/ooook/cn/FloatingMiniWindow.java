package yysj.ooook.cn;

import android.graphics.Outline;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import yysj.ooook.cn.MainActivity;
import yysj.ooook.cn.GlassTokens;
import yysj.ooook.cn.MobileIcons;
import yysj.ooook.cn.MobileTheme;
import yysj.ooook.cn.TrashUiKit;
import yysj.ooook.cn.AppLog;
import yysj.ooook.cn.Prefs;
import yysj.ooook.cn.hud.PlaybackStateProbe;
import yysj.ooook.cn.hud.StartSpecBanner;
import java.util.Collections;
import java.util.List;
/* loaded from: classes3.dex */
public final class FloatingMiniWindow {
    public static final float CLOSE_BUTTON_DP = 30.0f;
    public static final float CLOSE_BUTTON_MARGIN_DP = 6.0f;
    public static final float DETAIL_WINDOW_MARGIN_DP = 14.0f;
    public static final float DETAIL_WINDOW_TOP_FRACTION = 0.16f;
    private static final long DOUBLE_TAP_MS = 300;
    public static final float EDGE_DOCK_SLOP_DP = 28.0f;
    public static final float EDGE_VISIBLE_FRACTION = 0.42f;
    public static final float MINI_MARGIN_BOTTOM_DP = 96.0f;
    public static final float MINI_MARGIN_RIGHT_DP = 12.0f;
    public static final float MINI_TOP_CENTER_Y_FRACTION = 0.12f;
    public static final float MINI_WIDTH_FRACTION = 0.42f;
    public static final float MINI_WIDTH_MAX_DP = 420.0f;
    public static final float MINI_WIDTH_MIN_DP = 260.0f;
    public static final float RESIZE_MAX_WIDTH_DP = 560.0f;
    public static final float RESIZE_MIN_WIDTH_DP = 160.0f;
    public static final long TAP_MAX_DURATION_MS = 400;
    public static final float TAP_SLOP_DP = 12.0f;
    public static final float WINDOW_CORNER_RADIUS_DP = 14.0f;
    private final MainActivity a;
    private boolean anchorTopCenter;
    private View chrome;
    private boolean controlsHiddenOnDown;
    private final float density;
    private boolean doubleTapCandidate;
    private float downRawX;
    private float downRawY;
    private long downTimeMs;
    private boolean dragging;
    private int halfHiddenSide;
    private MiniWindowHud hud;
    private long lastTapUpMs;
    private boolean passThroughTouch;
    private Runnable pendingTapToggle;
    private int[] pinchStartRect;
    private float pinchStartSpan;
    private boolean pinching;
    private MobileIcons.IconView playIcon;
    private View playPauseControl;
    private LinearLayout specBadges;
    private String lastSpecSignature = "";
    private int[] rect;
    private int startHeight;
    private int startLeft;
    private int startTop;
    private int startWidth;
    private boolean userMoved;

    public FloatingMiniWindow(MainActivity mainActivity) {
        this.a = mainActivity;
        this.density = mainActivity.getResources().getDisplayMetrics().density;
    }

    public static int[] defaultRect(int i, int i2, float f) {
        float f2 = i;
        int max = Math.max(1, Math.min(Math.round(Math.max(260.0f * f, Math.min(420.0f * f, 0.42f * f2))), i));
        int round = Math.round((max * 9.0f) / 16.0f);
        if (round > i2) {
            round = Math.max(1, i2);
            max = Math.max(1, Math.round((round * 16.0f) / 9.0f));
        }
        int round2 = Math.round(f2 - (12.0f * f));
        int round3 = Math.round(i2 - (f * 96.0f));
        int max2 = Math.max(0, Math.min(round2 - max, i - max));
        int max3 = Math.max(0, Math.min(round3 - round, i2 - round));
        return new int[]{max2, max3, max + max2, round + max3};
    }

    public static int[] topCenterRect(int i, int i2, float f) {
        int max = Math.max(1, i - (Math.round(f * 14.0f) * 2));
        int round = Math.round((max * 9.0f) / 16.0f);
        if (round > i2) {
            max = Math.round((i2 * 16.0f) / 9.0f);
            round = i2;
        }
        int round2 = Math.round((i - max) / 2.0f);
        int round3 = Math.round(i2 * 0.16f);
        return clampRect(new int[]{round2, round3, max + round2, round + round3}, i, i2);
    }

    public static int[] clampRect(int[] iArr, int i, int i2) {
        int i3 = iArr[2];
        int i4 = iArr[0];
        int i5 = i3 - i4;
        int i6 = iArr[3] - iArr[1];
        if (i5 > i) {
            i5 = i;
        }
        if (i6 > i2) {
            i6 = i2;
        }
        int max = Math.max(0, Math.min(i4, i - i5));
        int max2 = Math.max(0, Math.min(iArr[1], i2 - i6));
        iArr[0] = max;
        iArr[1] = max2;
        iArr[2] = max + i5;
        iArr[3] = max2 + i6;
        return iArr;
    }

    public static boolean isTap(float f, float f2, float f3, float f4, long j, long j2, float f5) {
        return MiniWindowGeometry.isTap(f, f2, f3, f4, j, j2, f5);
    }

    public static int[] resizedRect(int[] iArr, float f, int i, int i2, float f2) {
        return MiniWindowGeometry.resizedRect(iArr, f, i, i2, f2);
    }

    public static int[] cornerResizedRect(int[] iArr, float f, int i, int i2, float f2) {
        return MiniWindowGeometry.cornerResizedRect(iArr, f, i, i2, f2);
    }

    public static int[] leftCornerResizedRect(int[] iArr, float f, int i, int i2, float f2) {
        return MiniWindowGeometry.leftCornerResizedRect(iArr, f, i, i2, f2);
    }

    public static int edgeSide(int[] iArr, int i, float f) {
        return MiniWindowGeometry.edgeSide(iArr, i, f);
    }

    public static int[] halfHiddenRect(int[] iArr, int i, int i2) {
        return MiniWindowGeometry.halfHiddenRect(iArr, i, i2);
    }

    public static int[] unhiddenRect(int[] iArr, int i, int i2, int i3) {
        return MiniWindowGeometry.unhiddenRect(iArr, i, i2, i3);
    }

    public static String rectToFraction(int[] iArr, int i, int i2) {
        return MiniWindowGeometry.rectToFraction(iArr, i, i2);
    }

    public static int[] rectFromFraction(String str, int i, int i2, float f) {
        return MiniWindowGeometry.rectFromFraction(str, i, i2, f);
    }

    public void markUserMoved() {
        this.userMoved = true;
    }

    public int[] currentRect() {
        int[] iArr = this.rect;
        if (iArr == null) {
            return null;
        }
        return new int[]{iArr[0], iArr[1], iArr[2], iArr[3]};
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* JADX WARN: Removed duplicated region for block: B:14:0x003a  */
    /* JADX WARN: Removed duplicated region for block: B:16:0x0040  */
    /* JADX WARN: Removed duplicated region for block: B:18:0x0046  */
    /* JADX WARN: Removed duplicated region for block: B:20:0x0054  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public int[] screenSize() {
        int w = 0;
        int h = 0;
        try {
            android.view.Window win = this.a.getWindow();
            android.view.View decor = win == null ? null : win.getDecorView();
            if (decor != null) {
                w = decor.getWidth();
                h = decor.getHeight();
            }
        } catch (Throwable ignored) {
        }
        if (w <= 0) w = this.a.usableWidth;
        if (h <= 0) h = this.a.usableHeight;
        if (w <= 0 || h <= 0) {
            android.util.DisplayMetrics metrics = this.a.getResources().getDisplayMetrics();
            if (w <= 0) w = metrics.widthPixels;
            if (h <= 0) h = metrics.heightPixels;
        }
        return new int[]{Math.max(1, w), Math.max(1, h)};
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void applyRect() {
        if (this.a.playerOverlayRoot == null || this.rect == null) {
            return;
        }
        int[] iArr = this.rect;
        int max = Math.max(1, iArr[2] - iArr[0]);
        int[] iArr2 = this.rect;
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(max, Math.max(1, iArr2[3] - iArr2[1]), 51);
        layoutParams.leftMargin = this.rect[0];
        layoutParams.topMargin = this.rect[1];
        this.a.playerOverlayRoot.setLayoutParams(layoutParams);
        applyGestureExclusion();
    }

    public boolean attach() {
        return attach(null);
    }

    public boolean attach(int[] iArr) {
        return attachInternal(iArr, false);
    }

    public boolean reattachPreserving() {
        int[] iArr = this.rect;
        if (iArr == null) {
            return false;
        }
        return attachInternal((int[]) iArr.clone(), true);
    }

    public void detachChromeForRebuild() {
        detach();
    }

    private boolean attachInternal(int[] iArr, boolean z) {
        int[] defaultRect;
        String sb;
        int i;
        if (this.a.playerOverlayRoot == null || this.a.playerOverlayRoot.getParent() == null) {
            AppLog.w("MiniWindow", "attach failed: overlayRoot 不在视图树上");
            return false;
        } else if (this.chrome != null) {
            return true;
        } else {
            int[] screenSize = screenSize();
            if (screenSize[0] <= 0 || screenSize[1] <= 0) {
                AppLog.w("MiniWindow", "attach failed: screenSize=" + screenSize[0] + "x" + screenSize[1]);
                return false;
            }
            if (!z) {
                this.anchorTopCenter = iArr != null;
                this.userMoved = false;
                this.halfHiddenSide = 0;
            }
            int[] loadRememberedRect = (z || iArr != null) ? null : loadRememberedRect(screenSize);
            if (iArr != null) {
                defaultRect = clampRect((int[]) iArr.clone(), screenSize[0], screenSize[1]);
            } else {
                defaultRect = loadRememberedRect != null ? loadRememberedRect : defaultRect(screenSize[0], screenSize[1], this.density);
            }
            this.rect = defaultRect;
            if (z && (i = this.halfHiddenSide) != 0) {
                this.rect = halfHiddenRect(defaultRect, i, screenSize[0]);
            }
            if (loadRememberedRect != null) {
                this.userMoved = true;
            }
            try {
                FrameLayout frameLayout = this.a.playerOverlayRoot;
                frameLayout.setVisibility(0);
                frameLayout.setAlpha(1.0f);
                frameLayout.setTranslationX(0.0f);
                frameLayout.setTranslationY(0.0f);
                frameLayout.setScaleX(1.0f);
                frameLayout.setScaleY(1.0f);
                frameLayout.bringToFront();
            } catch (Throwable unused) {
            }
            applyRect();
            applyCornerClip(true);
            try {
                this.a.playerOverlayRoot.setElevation(TrashUiKit.dp(this.a, 12.0f));
            } catch (Throwable unused2) {
            }
            this.chrome = buildChrome();
            this.a.playerOverlayRoot.addView(this.chrome, new FrameLayout.LayoutParams(-1, -1, 51));
            applyGestureExclusion();
            if (!verifyAttached()) {
                StringBuilder sb2 = new StringBuilder("attach failed: 校验未通过 overlayAttached=");
                sb2.append(this.a.playerOverlayRoot != null && this.a.playerOverlayRoot.isAttachedToWindow());
                sb2.append(" chromeVisible=");
                View view = this.chrome;
                sb2.append(view != null && view.getVisibility() == 0);
                sb2.append(" rect=");
                if (this.rect == null) {
                    sb = "null";
                } else {
                    StringBuilder sb3 = new StringBuilder();
                    int[] iArr2 = this.rect;
                    sb3.append(iArr2[2] - iArr2[0]);
                    sb3.append("x");
                    int[] iArr3 = this.rect;
                    sb3.append(iArr3[3] - iArr3[1]);
                    sb = sb3.toString();
                }
                sb2.append(sb);
                AppLog.w("MiniWindow", sb2.toString());
                detach();
                return false;
            }
            setPlaying(this.a.playing);
            refreshSpecBadges();
            MiniWindowHud miniWindowHud = this.hud;
            if (miniWindowHud != null) {
                miniWindowHud.start();
                if (this.halfHiddenSide != 0) {
                    this.hud.hideNow();
                }
            }
            return true;
        }
    }

    private boolean verifyAttached() {
        View view;
        int[] iArr;
        FrameLayout frameLayout = this.a.playerOverlayRoot;
        return frameLayout != null && frameLayout.getParent() != null && frameLayout.isAttachedToWindow() && frameLayout.isShown() && frameLayout.getVisibility() == 0 && (view = this.chrome) != null && view.getVisibility() == 0 && (iArr = this.rect) != null && iArr[2] - iArr[0] > 0 && iArr[3] - iArr[1] > 0;
    }

    private void applyCornerClip(boolean z) {
        FrameLayout frameLayout = this.a.playerOverlayRoot;
        if (frameLayout == null) {
            return;
        }
        try {
            if (!z) {
                frameLayout.setClipToOutline(false);
                frameLayout.setClipChildren(false);
                frameLayout.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
                if (this.a.playbackLayer != null) {
                    this.a.playbackLayer.setClipToOutline(false);
                    this.a.playbackLayer.setClipChildren(false);
                    this.a.playbackLayer.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
                    return;
                }
                return;
            }
            frameLayout.setClipChildren(true);
            if (this.a.playbackLayer != null) {
                this.a.playbackLayer.setClipChildren(true);
            }
            final float f = this.density * 14.0f;
            frameLayout.setOutlineProvider(new ViewOutlineProvider() { // from class: yysj.ooook.cn.FloatingMiniWindow.1
                @Override // android.view.ViewOutlineProvider
                public void getOutline(View view, Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), f);
                }
            });
            frameLayout.setClipToOutline(true);
            if (this.a.playbackLayer != null) {
                this.a.playbackLayer.setClipToOutline(true);
                this.a.playbackLayer.setOutlineProvider(new ViewOutlineProvider() { // from class: yysj.ooook.cn.FloatingMiniWindow.2
                    @Override // android.view.ViewOutlineProvider
                    public void getOutline(View view, Outline outline) {
                        outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), f);
                    }
                });
            }
        } catch (Throwable unused) {
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void cancelPendingTap() {
        View view;
        Runnable runnable = this.pendingTapToggle;
        if (runnable != null && (view = this.chrome) != null) {
            view.removeCallbacks(runnable);
        }
        this.pendingTapToggle = null;
        this.lastTapUpMs = 0L;
        this.doubleTapCandidate = false;
    }

    public void detach() {
        cancelPendingTap();
        MiniWindowHud miniWindowHud = this.hud;
        if (miniWindowHud != null) {
            miniWindowHud.stop();
            this.hud = null;
        }
        this.controlsHiddenOnDown = false;
        View view = this.chrome;
        if (view != null) {
            try {
                if (view.getParent() instanceof ViewGroup) {
                    ((ViewGroup) this.chrome.getParent()).removeView(this.chrome);
                } else if (this.a.playerOverlayRoot != null) {
                    this.a.playerOverlayRoot.removeView(this.chrome);
                }
            } catch (Exception unused) {
            }
        }
        this.chrome = null;
        this.playIcon = null;
        this.playPauseControl = null;
        this.specBadges = null;
        this.lastSpecSignature = "";
        this.dragging = false;
        this.pinching = false;
        this.passThroughTouch = false;
        applyCornerClip(false);
        try {
            if (this.a.playerOverlayRoot != null) {
                this.a.playerOverlayRoot.setElevation(0.0f);
            }
        } catch (Throwable unused2) {
        }
    }

    public void onConfigurationChanged() {
        if (this.rect == null || this.a.playerOverlayRoot == null) {
            return;
        }
        scheduleReflow();
    }

    private void scheduleReflow() {
        View view = null;
        try {
            if (this.a.getWindow() != null) {
                view = this.a.getWindow().getDecorView();
            }
        } catch (Throwable unused) {
        }
        if (view != null) {
            view.post(new Runnable() { // from class: yysj.ooook.cn.FloatingMiniWindow$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    FloatingMiniWindow.this.reflowToCurrentScreen();
                }
            });
            view.postDelayed(new Runnable() { // from class: yysj.ooook.cn.FloatingMiniWindow$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    FloatingMiniWindow.this.reflowToCurrentScreen();
                }
            }, 140L);
            view.postDelayed(new Runnable() { // from class: yysj.ooook.cn.FloatingMiniWindow$$ExternalSyntheticLambda1
                @Override // java.lang.Runnable
                public final void run() {
                    FloatingMiniWindow.this.reflowToCurrentScreen();
                }
            }, 360L);
            return;
        }
        reflowToCurrentScreen();
    }

    public void reflowToCurrentScreen() {
        int[] screenSize;
        int i;
        int i2;
        int[] defaultRect;
        if (this.rect == null || this.a.playerOverlayRoot == null || this.a.miniWindow != this || (i = (screenSize = screenSize())[0]) <= 0 || (i2 = screenSize[1]) <= 0) {
            return;
        }
        int[] iArr = this.rect;
        int i3 = iArr[2];
        int i4 = iArr[0];
        if (i3 - i4 <= 0 || iArr[3] - iArr[1] <= 0) {
            this.userMoved = false;
            this.halfHiddenSide = 0;
        }
        if (!this.userMoved) {
            if (this.anchorTopCenter) {
                defaultRect = topCenterRect(i, i2, this.density);
            } else {
                defaultRect = defaultRect(i, i2, this.density);
            }
            this.rect = defaultRect;
        } else {
            int max = Math.max(1, Math.min(Math.min(i3 - i4, i), Math.round((screenSize[1] * 16.0f) / 9.0f)));
            int round = Math.round((max * 9.0f) / 16.0f);
            int[] iArr2 = this.rect;
            int i5 = ((iArr2[0] + iArr2[2]) / 2) - (max / 2);
            int i6 = ((iArr2[1] + iArr2[3]) / 2) - (round / 2);
            this.rect = new int[]{i5, i6, max + i5, round + i6};
        }
        clampRect(this.rect, screenSize[0], screenSize[1]);
        int i7 = this.halfHiddenSide;
        if (i7 != 0) {
            this.rect = halfHiddenRect(this.rect, i7, screenSize[0]);
        }
        applyRect();
        this.a.ensureMiniHostOnTop();
        StringBuilder sb = new StringBuilder("reflow: screen=");
        sb.append(screenSize[0]);
        sb.append("x");
        sb.append(screenSize[1]);
        sb.append(" rect=");
        sb.append(this.rect[0]);
        sb.append(",");
        sb.append(this.rect[1]);
        sb.append(" ");
        int[] iArr3 = this.rect;
        sb.append(iArr3[2] - iArr3[0]);
        sb.append("x");
        int[] iArr4 = this.rect;
        sb.append(iArr4[3] - iArr4[1]);
        sb.append(" topCenter=");
        sb.append(this.anchorTopCenter);
        sb.append(" moved=");
        sb.append(this.userMoved);
        AppLog.i("MiniWindow", sb.toString());
    }

    private int[] loadRememberedRect(int[] iArr) {
        try {
            return rectFromFraction(this.a.mobilePrefs().getString(Prefs.MINI_WINDOW_RECT, ""), iArr[0], iArr[1], this.density);
        } catch (Throwable unused) {
            return null;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void rememberRect() {
        if (this.rect != null && this.halfHiddenSide == 0) {
            try {
                int[] screenSize = screenSize();
                this.a.mobilePrefs().edit().putString(Prefs.MINI_WINDOW_RECT, rectToFraction(this.rect, screenSize[0], screenSize[1])).apply();
            } catch (Throwable unused) {
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean isOverSkipControl(float f, float f2) {
        View findViewWithTag;
        if (this.a.playbackLayer != null && (findViewWithTag = this.a.playbackLayer.findViewWithTag("mobile-manual-skip")) != null && findViewWithTag.getVisibility() == 0 && findViewWithTag.isShown()) {
            int[] iArr = new int[2];
            findViewWithTag.getLocationOnScreen(iArr);
            int i = iArr[0];
            if (f < i || f >= i + findViewWithTag.getWidth()) {
                return false;
            }
            int i2 = iArr[1];
            return f2 >= ((float) i2) && f2 < ((float) (i2 + findViewWithTag.getHeight()));
        }
        return false;
    }

    private void snapshotDown(MotionEvent motionEvent) {
        this.downRawX = motionEvent.getRawX();
        this.downRawY = motionEvent.getRawY();
        this.downTimeMs = motionEvent.getEventTime();
        int[] iArr = this.rect;
        this.startLeft = iArr != null ? iArr[0] : 0;
        this.startTop = iArr != null ? iArr[1] : 0;
        this.startWidth = rectWidth();
        this.startHeight = rectHeight();
        this.dragging = false;
        this.pinching = false;
    }

    private int dockSideForDrag(float f) {
        if (this.rect == null) {
            return 0;
        }
        return MiniWindowGeometry.dockSideForDrag(this.rect, screenSize()[0], this.density, f);
    }

    private boolean unhideIfNeeded() {
        if (this.halfHiddenSide == 0 || this.rect == null) {
            return false;
        }
        int[] screenSize = screenSize();
        this.rect = unhiddenRect(this.rect, this.halfHiddenSide, screenSize[0], screenSize[1]);
        this.halfHiddenSide = 0;
        applyRect();
        rememberRect();
        MiniWindowHud miniWindowHud = this.hud;
        if (miniWindowHud != null) {
            miniWindowHud.showAndSchedule();
        }
        return true;
    }

    private void applyGestureExclusion() {
        Rect rect;
        if (this.chrome != null && Build.VERSION.SDK_INT >= 29) {
            try {
                if (this.halfHiddenSide != 0 && this.rect != null) {
                    int rectWidth = rectWidth();
                    int rectHeight = rectHeight();
                    int max = Math.max(24, Math.round(rectWidth * 0.42f));
                    if (this.halfHiddenSide < 0) {
                        rect = new Rect(rectWidth - max, 0, rectWidth, rectHeight);
                    } else {
                        rect = new Rect(0, 0, max, rectHeight);
                    }
                    this.chrome.setSystemGestureExclusionRects(Collections.singletonList(rect));
                    return;
                }
                this.chrome.setSystemGestureExclusionRects(Collections.emptyList());
            } catch (Throwable unused) {
            }
        }
    }

    private void installClickShield() {
        if (this.rect == null) {
            return;
        }
        try {
            final View decorView = this.a.getWindow() == null ? null : this.a.getWindow().getDecorView();
            if (decorView instanceof ViewGroup) {
                final View view = new View(this.a);
                view.setTag("mini-window-click-shield");
                view.setClickable(true);
                int[] iArr = this.rect;
                int max = Math.max(1, iArr[2] - iArr[0]);
                int[] iArr2 = this.rect;
                FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(max, Math.max(1, iArr2[3] - iArr2[1]), 51);
                layoutParams.leftMargin = Math.max(0, this.rect[0]);
                layoutParams.topMargin = Math.max(0, this.rect[1]);
                ((ViewGroup) decorView).addView(view, layoutParams);
                new Handler(Looper.getMainLooper()).postDelayed(new Runnable() { // from class: yysj.ooook.cn.FloatingMiniWindow$$ExternalSyntheticLambda2
                    @Override // java.lang.Runnable
                    public final void run() {
                        ((ViewGroup) decorView).removeView(view);
                    }
                }, 400L);
            }
        } catch (Throwable unused) {
        }
    }

    private void finishDrag(float f) {
        MiniWindowHud miniWindowHud;
        if (this.rect == null) {
            return;
        }
        int[] screenSize = screenSize();
        clampRect(this.rect, screenSize[0], screenSize[1]);
        int dockSideForDrag = dockSideForDrag(f);
        this.halfHiddenSide = dockSideForDrag;
        if (dockSideForDrag != 0) {
            this.rect = halfHiddenRect(this.rect, dockSideForDrag, screenSize[0]);
        }
        applyRect();
        rememberRect();
        if (dockSideForDrag == 0 || (miniWindowHud = this.hud) == null) {
            return;
        }
        miniWindowHud.hideNow();
    }

    private View buildChrome() {
        FrameLayout frameLayout = new FrameLayout(this.a) { // from class: yysj.ooook.cn.FloatingMiniWindow.3
            @Override // android.view.ViewGroup, android.view.View
            public boolean dispatchTouchEvent(MotionEvent motionEvent) {
                if (motionEvent.getActionMasked() == 0 && FloatingMiniWindow.this.isOverSkipControl(motionEvent.getRawX(), motionEvent.getRawY())) {
                    FloatingMiniWindow.this.passThroughTouch = true;
                    return false;
                }
                return super.dispatchTouchEvent(motionEvent);
            }
        };
        frameLayout.setTag("mini-window-chrome");
        frameLayout.setClickable(false);
        frameLayout.setMotionEventSplittingEnabled(false);
        this.hud = new MiniWindowHud(this.a, frameLayout);
        frameLayout.setOnTouchListener(new View.OnTouchListener() { // from class: yysj.ooook.cn.FloatingMiniWindow$$ExternalSyntheticLambda5
            @Override // android.view.View.OnTouchListener
            public final boolean onTouch(View view, MotionEvent motionEvent) {
                return FloatingMiniWindow.this.m9449lambda$buildChrome$3$comjankymobileplayerFloatingMiniWindow(view, motionEvent);
            }
        });
        frameLayout.addView(this.hud.progressView(), new FrameLayout.LayoutParams(-1, this.hud.progressHeightPx(), 80));
        LinearLayout specBadges = new LinearLayout(this.a);
        specBadges.setTag("mini-window-spec-badges");
        specBadges.setOrientation(LinearLayout.HORIZONTAL);
        specBadges.setGravity(Gravity.CENTER_VERTICAL);
        specBadges.setClickable(false);
        specBadges.setFocusable(false);
        specBadges.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        FrameLayout.LayoutParams specLp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START);
        int specMargin = marginPx0();
        specLp.leftMargin = specMargin;
        specLp.topMargin = specMargin;
        specLp.rightMargin = TrashUiKit.dp(this.a, 44.0f);
        frameLayout.addView(specBadges, specLp);
        this.specBadges = specBadges;
        this.hud.registerControl(specBadges);
        applyBadgeFollowControls();
        View view = new View(this.a);
        view.setTag("mini-window-resize-grip");
        // 隐藏左下角缩放把手的黑色圆点，但保留 40dp 隐形触控区，缩放手势仍可用
        view.setBackground(null);
        FrameLayout frameLayout2 = new FrameLayout(this.a);
        frameLayout2.setContentDescription("拖动缩放小窗");
        int round = Math.round(this.density * 26.0f);
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(round, round, 8388691);
        layoutParams.leftMargin = marginPx0();
        layoutParams.bottomMargin = marginPx0();
        frameLayout2.addView(view, layoutParams);
        frameLayout2.setOnTouchListener(new View.OnTouchListener() { // from class: yysj.ooook.cn.FloatingMiniWindow.4
            private float downX;
            private int[] startRect;

            @Override // android.view.View.OnTouchListener
            public boolean onTouch(View view2, MotionEvent motionEvent) {
                int actionMasked = motionEvent.getActionMasked();
                if (actionMasked != 0) {
                    if (actionMasked != 1) {
                        if (actionMasked == 2) {
                            if (this.startRect != null) {
                                int[] screenSize = FloatingMiniWindow.this.screenSize();
                                FloatingMiniWindow.this.rect = FloatingMiniWindow.leftCornerResizedRect(this.startRect, this.downX - motionEvent.getRawX(), screenSize[0], screenSize[1], FloatingMiniWindow.this.density);
                                FloatingMiniWindow.this.userMoved = true;
                                FloatingMiniWindow.this.applyRect();
                            }
                            return true;
                        } else if (actionMasked != 3) {
                            return true;
                        }
                    }
                    if (FloatingMiniWindow.this.hud != null) {
                        FloatingMiniWindow.this.hud.onTouchEnd();
                    }
                    FloatingMiniWindow.this.rememberRect();
                    return true;
                }
                FloatingMiniWindow.this.cancelPendingTap();
                if (FloatingMiniWindow.this.hud != null) {
                    FloatingMiniWindow.this.hud.onTouchDown();
                }
                this.downX = motionEvent.getRawX();
                this.startRect = FloatingMiniWindow.this.rect == null ? null : (int[]) FloatingMiniWindow.this.rect.clone();
                if (FloatingMiniWindow.this.halfHiddenSide != 0 && FloatingMiniWindow.this.rect != null) {
                    int[] screenSize2 = FloatingMiniWindow.this.screenSize();
                    FloatingMiniWindow floatingMiniWindow = FloatingMiniWindow.this;
                    floatingMiniWindow.rect = FloatingMiniWindow.unhiddenRect(floatingMiniWindow.rect, FloatingMiniWindow.this.halfHiddenSide, screenSize2[0], screenSize2[1]);
                    FloatingMiniWindow.this.halfHiddenSide = 0;
                    this.startRect = (int[]) FloatingMiniWindow.this.rect.clone();
                    FloatingMiniWindow.this.applyRect();
                }
                return true;
            }
        });
        int dp = TrashUiKit.dp(this.a, 40.0f);
        frameLayout.addView(frameLayout2, new FrameLayout.LayoutParams(dp, dp, 8388691));
        this.hud.registerControl(frameLayout2);
        Button button = new Button(this.a);
        button.setText("✕");
        button.setTextSize(2, 15.0f);
        button.setTextColor(-1);
        button.setPadding(0, 0, 0, 0);
        // 与详情页顶部返回按钮同款玻璃胶囊样式（0x450E121C 底 + 0x33FFFFFF 细描边）
        MobileHomePage.styleHeaderButtonBg(this.a, button, true, MobileTheme.of(this.a));
        button.setClickable(false);
        button.setFocusable(false);
        FrameLayout frameLayout3 = new FrameLayout(this.a);
        frameLayout3.setContentDescription("关闭小窗");
        frameLayout3.setClickable(true);
        frameLayout3.setOnTouchListener(this.hud.observeTouch());
        frameLayout3.setOnClickListener(new View.OnClickListener() { // from class: yysj.ooook.cn.FloatingMiniWindow$$ExternalSyntheticLambda6
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                FloatingMiniWindow.this.m9450lambda$buildChrome$4$comjankymobileplayerFloatingMiniWindow(view2);
            }
        });
        int round2 = Math.round(this.density * 30.0f);
        int round3 = Math.round(this.density * 6.0f);
        FrameLayout.LayoutParams layoutParams2 = new FrameLayout.LayoutParams(round2, round2, 8388661);
        layoutParams2.topMargin = round3;
        layoutParams2.rightMargin = round3;
        frameLayout3.addView(button, layoutParams2);
        int dp2 = TrashUiKit.dp(this.a, 44.0f);
        frameLayout.addView(frameLayout3, new FrameLayout.LayoutParams(dp2, dp2, 8388661));
        this.hud.registerControl(frameLayout3);
        View hudButton = hudButton(isMiniWindowPlaying(this.a.playing) ? 31 : 30, 20.0f, 44, 44, 17, "播放或暂停", new Runnable() { // from class: yysj.ooook.cn.FloatingMiniWindow$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                FloatingMiniWindow.this.m9451lambda$buildChrome$5$comjankymobileplayerFloatingMiniWindow();
            }
        });
        int dp3 = TrashUiKit.dp(this.a, 44.0f);
        frameLayout.addView(hudButton, new FrameLayout.LayoutParams(dp3, dp3, 17));
        this.hud.registerControl(hudButton);
        View hudButton2 = hudButton(38, 15.0f, 30, 44, 8388693, "放大到全屏", new Runnable() { // from class: yysj.ooook.cn.FloatingMiniWindow$$ExternalSyntheticLambda8
            @Override // java.lang.Runnable
            public final void run() {
                FloatingMiniWindow.this.m9452lambda$buildChrome$6$comjankymobileplayerFloatingMiniWindow();
            }
        });
        int dp4 = TrashUiKit.dp(this.a, 44.0f);
        frameLayout.addView(hudButton2, new FrameLayout.LayoutParams(dp4, dp4, 8388693));
        this.hud.registerControl(hudButton2);
        return frameLayout;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$buildChrome$3$com-janky-mobile-player-FloatingMiniWindow  reason: not valid java name */
    public /* synthetic */ boolean m9449lambda$buildChrome$3$comjankymobileplayerFloatingMiniWindow(View view, MotionEvent motionEvent) {
        int actionMasked = motionEvent.getActionMasked();
        if (actionMasked == 0) {
            this.passThroughTouch = false;
            snapshotDown(motionEvent);
            if (isOverSkipControl(motionEvent.getRawX(), motionEvent.getRawY())) {
                this.passThroughTouch = true;
                return false;
            }
            MiniWindowHud miniWindowHud = this.hud;
            this.controlsHiddenOnDown = (miniWindowHud == null || miniWindowHud.isVisible()) ? false : true;
            MiniWindowHud miniWindowHud2 = this.hud;
            if (miniWindowHud2 != null) {
                miniWindowHud2.onTouchDown();
            }
            this.doubleTapCandidate = false;
            if (this.pendingTapToggle != null && motionEvent.getEventTime() - this.lastTapUpMs <= DOUBLE_TAP_MS) {
                this.doubleTapCandidate = true;
                view.removeCallbacks(this.pendingTapToggle);
                view.postDelayed(this.pendingTapToggle, 450L);
            }
            return true;
        } else if (actionMasked == 1) {
            if (this.passThroughTouch) {
                return true;
            }
            MiniWindowHud miniWindowHud3 = this.hud;
            if (miniWindowHud3 != null) {
                miniWindowHud3.onTouchEnd();
            }
            boolean isTap = isTap(this.downRawX, this.downRawY, motionEvent.getRawX(), motionEvent.getRawY(), this.downTimeMs, motionEvent.getEventTime(), this.density);
            boolean z = this.dragging;
            this.dragging = false;
            if (this.pinching) {
                this.pinching = false;
                rememberRect();
                return true;
            } else if (isTap && this.halfHiddenSide != 0) {
                int[] screenSize = screenSize();
                this.rect = unhiddenRect(this.rect, this.halfHiddenSide, screenSize[0], screenSize[1]);
                this.halfHiddenSide = 0;
                applyRect();
                rememberRect();
                return true;
            } else if (z && this.rect != null) {
                finishDrag(motionEvent.getRawX() - this.downRawX);
                return true;
            } else {
                if (isTap && !this.a.isDestroyed() && !this.a.isFinishing()) {
                    if (this.doubleTapCandidate && this.pendingTapToggle != null) {
                        cancelPendingTap();
                        this.a.expandPlayback();
                    } else if (this.controlsHiddenOnDown) {
                        this.lastTapUpMs = motionEvent.getEventTime();
                        Runnable runnable = new Runnable() { // from class: yysj.ooook.cn.FloatingMiniWindow$$ExternalSyntheticLambda3
                            @Override // java.lang.Runnable
                            public final void run() {
                                FloatingMiniWindow.this.m9447lambda$buildChrome$1$comjankymobileplayerFloatingMiniWindow();
                            }
                        };
                        this.pendingTapToggle = runnable;
                        view.postDelayed(runnable, DOUBLE_TAP_MS);
                    } else {
                        this.lastTapUpMs = motionEvent.getEventTime();
                        Runnable runnable2 = new Runnable() { // from class: yysj.ooook.cn.FloatingMiniWindow$$ExternalSyntheticLambda4
                            @Override // java.lang.Runnable
                            public final void run() {
                                FloatingMiniWindow.this.m9448lambda$buildChrome$2$comjankymobileplayerFloatingMiniWindow();
                            }
                        };
                        this.pendingTapToggle = runnable2;
                        view.postDelayed(runnable2, DOUBLE_TAP_MS);
                    }
                } else {
                    this.doubleTapCandidate = false;
                }
                return true;
            }
        } else if (actionMasked == 2) {
            if (this.passThroughTouch) {
                return true;
            }
            if (this.pinching && motionEvent.getPointerCount() == 2 && this.pinchStartSpan <= 0.0f && pointerSpan(motionEvent) > 0.0f) {
                this.pinchStartSpan = pointerSpan(motionEvent);
                int[] iArr = this.rect;
                this.pinchStartRect = iArr == null ? null : (int[]) iArr.clone();
            }
            if (this.pinching && motionEvent.getPointerCount() == 2 && this.pinchStartRect != null && this.pinchStartSpan > 0.0f) {
                int[] screenSize2 = screenSize();
                this.rect = resizedRect(this.pinchStartRect, pointerSpan(motionEvent) / this.pinchStartSpan, screenSize2[0], screenSize2[1], this.density);
                this.userMoved = true;
                applyRect();
                return true;
            } else if (this.rect == null) {
                return true;
            } else {
                float rawX = motionEvent.getRawX() - this.downRawX;
                float rawY = motionEvent.getRawY() - this.downRawY;
                float f = this.density * 12.0f;
                if (!this.dragging && (Math.abs(rawX) > f || Math.abs(rawY) > f)) {
                    this.dragging = true;
                    cancelPendingTap();
                }
                if (this.dragging) {
                    this.userMoved = true;
                    int[] screenSize3 = screenSize();
                    this.rect[0] = this.startLeft + Math.round(rawX);
                    this.rect[1] = this.startTop + Math.round(rawY);
                    int[] iArr2 = this.rect;
                    iArr2[2] = iArr2[0] + this.startWidth;
                    int i = iArr2[1];
                    int i2 = this.startHeight;
                    iArr2[3] = i + i2;
                    iArr2[1] = Math.max(0, Math.min(i, screenSize3[1] - i2));
                    int[] iArr3 = this.rect;
                    iArr3[3] = iArr3[1] + i2;
                    applyRect();
                }
                return true;
            }
        } else if (actionMasked == 3) {
            if (this.passThroughTouch) {
                return true;
            }
            MiniWindowHud miniWindowHud4 = this.hud;
            if (miniWindowHud4 != null) {
                miniWindowHud4.onTouchEnd();
            }
            boolean z2 = this.dragging;
            boolean z3 = this.pinching;
            this.dragging = false;
            this.pinching = false;
            if (z3) {
                if (this.rect != null) {
                    int[] screenSize4 = screenSize();
                    clampRect(this.rect, screenSize4[0], screenSize4[1]);
                    applyRect();
                }
                rememberRect();
            } else if (z2) {
                finishDrag(motionEvent.getRawX() - this.downRawX);
            }
            return true;
        } else if (actionMasked == 5) {
            if (this.passThroughTouch) {
                return true;
            }
            cancelPendingTap();
            MiniWindowHud miniWindowHud5 = this.hud;
            if (miniWindowHud5 != null) {
                miniWindowHud5.onTouchDown();
            }
            if (motionEvent.getPointerCount() == 2 && this.rect != null) {
                this.pinching = true;
                this.dragging = false;
                this.pinchStartSpan = pointerSpan(motionEvent);
                this.pinchStartRect = (int[]) this.rect.clone();
                if (this.halfHiddenSide != 0) {
                    int[] screenSize5 = screenSize();
                    int[] unhiddenRect = unhiddenRect(this.rect, this.halfHiddenSide, screenSize5[0], screenSize5[1]);
                    this.rect = unhiddenRect;
                    this.halfHiddenSide = 0;
                    this.pinchStartRect = (int[]) unhiddenRect.clone();
                    applyRect();
                }
            }
            return true;
        } else if (actionMasked == 6 && !this.passThroughTouch) {
            if (motionEvent.getPointerCount() >= 2 && this.rect != null) {
                int i3 = motionEvent.getActionIndex() == 0 ? 1 : 0;
                float rawX2 = motionEvent.getRawX() - motionEvent.getX(0);
                float rawY2 = motionEvent.getRawY() - motionEvent.getY(0);
                this.downRawX = motionEvent.getX(i3) + rawX2;
                this.downRawY = motionEvent.getY(i3) + rawY2;
                this.downTimeMs = motionEvent.getEventTime();
                int[] iArr4 = this.rect;
                this.startLeft = iArr4[0];
                this.startTop = iArr4[1];
                this.startWidth = rectWidth();
                this.startHeight = rectHeight();
                this.dragging = true;
            }
            this.pinching = false;
            return true;
        } else {
            return true;
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$buildChrome$1$com-janky-mobile-player-FloatingMiniWindow  reason: not valid java name */
    public /* synthetic */ void m9447lambda$buildChrome$1$comjankymobileplayerFloatingMiniWindow() {
        this.pendingTapToggle = null;
        this.lastTapUpMs = 0L;
        this.doubleTapCandidate = false;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$buildChrome$2$com-janky-mobile-player-FloatingMiniWindow  reason: not valid java name */
    public /* synthetic */ void m9448lambda$buildChrome$2$comjankymobileplayerFloatingMiniWindow() {
        this.pendingTapToggle = null;
        this.lastTapUpMs = 0L;
        this.doubleTapCandidate = false;
        if (this.a.isDestroyed() || this.a.isFinishing()) {
            return;
        }
        PlaybackController.togglePlayback(this.a);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$buildChrome$4$com-janky-mobile-player-FloatingMiniWindow  reason: not valid java name */
    public /* synthetic */ void m9450lambda$buildChrome$4$comjankymobileplayerFloatingMiniWindow(View view) {
        cancelPendingTap();
        if (unhideIfNeeded()) {
            return;
        }
        installClickShield();
        this.a.closeMiniWindow();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$buildChrome$5$com-janky-mobile-player-FloatingMiniWindow  reason: not valid java name */
    public /* synthetic */ void m9451lambda$buildChrome$5$comjankymobileplayerFloatingMiniWindow() {
        PlaybackController.togglePlayback(this.a);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$buildChrome$6$com-janky-mobile-player-FloatingMiniWindow  reason: not valid java name */
    public /* synthetic */ void m9452lambda$buildChrome$6$comjankymobileplayerFloatingMiniWindow() {
        this.a.expandPlayback();
    }

    private FrameLayout hudButton(int i, float f, int i2, int i3, int i4, String str, final Runnable runnable) {
        FrameLayout frameLayout = new FrameLayout(this.a);
        frameLayout.setContentDescription(str);
        FrameLayout frameLayout2 = new FrameLayout(this.a);
        // 与详情页顶部返回按钮同款玻璃胶囊样式
        MobileHomePage.styleHeaderButtonBg(this.a, frameLayout2, true, MobileTheme.of(this.a));
        MobileIcons.IconView create = MobileIcons.create(this.a, i, f, -1);
        if (i == 30 || i == 31) {
            this.playIcon = create;
            this.playPauseControl = frameLayout;
        }
        int dp = TrashUiKit.dp(this.a, Math.round(f));
        frameLayout2.addView(create, new FrameLayout.LayoutParams(dp, dp, 17));
        int dp2 = TrashUiKit.dp(this.a, i2);
        FrameLayout.LayoutParams layoutParams = new FrameLayout.LayoutParams(dp2, dp2, i4);
        if (i4 != 17) {
            layoutParams.rightMargin = marginPx0();
            layoutParams.bottomMargin = marginPx0();
        }
        frameLayout.addView(frameLayout2, layoutParams);
        frameLayout.setClickable(true);
        MiniWindowHud miniWindowHud = this.hud;
        if (miniWindowHud != null) {
            frameLayout.setOnTouchListener(miniWindowHud.observeTouch());
        }
        frameLayout.setOnClickListener(new View.OnClickListener() { // from class: yysj.ooook.cn.FloatingMiniWindow$$ExternalSyntheticLambda0
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FloatingMiniWindow.this.m9453lambda$hudButton$7$comjankymobileplayerFloatingMiniWindow(runnable, view);
            }
        });
        return frameLayout;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$hudButton$7$com-janky-mobile-player-FloatingMiniWindow  reason: not valid java name */
    public /* synthetic */ void m9453lambda$hudButton$7$comjankymobileplayerFloatingMiniWindow(Runnable runnable, View view) {
        cancelPendingTap();
        if (unhideIfNeeded()) {
            return;
        }
        MiniWindowHud miniWindowHud = this.hud;
        if (miniWindowHud != null) {
            miniWindowHud.showAndSchedule();
        }
        runnable.run();
    }

    /** 依据 Activity 播放标记与播放器真实状态，判断当前是否处于播放（含缓冲）中。 */
    private boolean isMiniWindowPlaying(boolean fallback) {
        if (this.a == null) return fallback;
        try {
            return PlaybackStateProbe.isPlaybackIntended(
                    this.a.playing, PlaybackStateProbe.inspect(this.a.player));
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    /** 播放/暂停图标按真实播放状态实时对应：播放中显示暂停，暂停时显示播放。 */
    public void syncPlayIcon() {
        syncPlayIcon(this.a != null && this.a.playing);
    }

    private void syncPlayIcon(boolean fallback) {
        MobileIcons.IconView iconView = this.playIcon;
        if (iconView == null) return;
        boolean playing = isMiniWindowPlaying(fallback);
        iconView.setIcon(playing ? MobileIcons.IC_PAUSE : MobileIcons.IC_PLAY);
        if (this.playPauseControl != null) {
            this.playPauseControl.setContentDescription(playing ? "暂停" : "播放");
        }
    }

    public void setPlaying(boolean z) {
        syncPlayIcon(z);
        MiniWindowHud miniWindowHud = this.hud;
        if (miniWindowHud != null) {
            miniWindowHud.refreshProgress();
        }
    }

    /** 左上角规格徽标条：画质 / 音轨 / 播放内核 / 线路名，与右上角关闭按钮共用 HUD 显隐。 */
    /** Applies 徽章包「随播放控件显示或隐藏」 to the mini window spec badges. */
    public void applyBadgeFollowControls() {
        if (this.specBadges == null || this.hud == null) return;
        if (JankyBadgePacks.followControls(this.a)) {
            this.hud.registerControl(this.specBadges);
            if (!this.hud.isVisible()) this.specBadges.setVisibility(4);
        } else {
            this.hud.unregisterControl(this.specBadges);
        }
    }

    public void refreshSpecBadges() {
        if (this.specBadges == null || this.a == null) return;
        List<StartSpecBanner.Badge> fused =
                this.a.playerChrome != null && this.a.playerChrome.startSpecBanner != null
                        ? this.a.playerChrome.startSpecBanner.getLatestBadges()
                        : Collections.emptyList();
        String kernel = "";
        if (this.a.player != null) {
            kernel = this.a.player.activeEngineShortLabel();
        } else if (this.a.prefs != null) {
            int eng = this.a.prefs.getInt(Prefs.PLAYER_ENGINE, 0);
            kernel = eng == 3 ? "MPV" : (eng == 2 ? "IJK" : (eng == 1 ? "系统" : "Media3"));
        }
        String line =
                this.a.activeLine != null && this.a.activeLine.name != null
                        ? this.a.activeLine.name.trim()
                        : "";
        int limit = Math.min(2, fused.size());
        StringBuilder sig = new StringBuilder();
        for (int i = 0; i < limit; i++) {
            sig.append(fused.get(i).label).append('|');
        }
        sig.append('k').append(kernel).append('l').append(line);
        String next = sig.toString();
        if (next.equals(this.lastSpecSignature)) return;
        this.lastSpecSignature = next;
        this.specBadges.removeAllViews();
        boolean solid =
                this.a.prefs != null
                        && this.a.prefs.getBoolean(Prefs.REDUCED_TRANSPARENCY, false);
        int added = 0;
        for (int i = 0; i < limit; i++) {
            StartSpecBanner.Badge b = fused.get(i);
            addSpecPill(
                    b.label,
                    b.textArgb,
                    solid ? b.solidFillArgb : b.fillArgb,
                    b.strokeArgb,
                    added > 0);
            added++;
        }
        if (kernel != null && !kernel.isEmpty()) {
            int accent = MobileTheme.of(this.a).accent;
            addSpecPill(
                    kernel,
                    0xFFF3F5F9,
                    MobileTheme.withAlpha(accent, solid ? 0x99 : 0x45),
                    MobileTheme.withAlpha(accent, 0x99),
                    added > 0);
            added++;
        }
        if (!line.isEmpty()) {
            addSpecPill(
                    line,
                    0xFF70D7FF,
                    solid ? 0xEB142C38 : 0x2964D2FF,
                    0x5C64D2FF,
                    added > 0);
        }
    }

    private void addSpecPill(
            String label, int textArgb, int fillArgb, int strokeArgb, boolean marginLeft) {
        TextView pill = new TextView(this.a);
        pill.setText(label);
        pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f);
        pill.setTextColor(textArgb);
        pill.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        pill.setSingleLine(true);
        pill.setEllipsize(TextUtils.TruncateAt.END);
        pill.setMaxWidth(TrashUiKit.dp(this.a, 150.0f));
        pill.setIncludeFontPadding(false);
        pill.setGravity(Gravity.CENTER);
        pill.setPadding(
                TrashUiKit.dp(this.a, 5.5f),
                TrashUiKit.dp(this.a, 1.5f),
                TrashUiKit.dp(this.a, 5.5f),
                TrashUiKit.dp(this.a, 1.5f));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(TrashUiKit.dp(this.a, 4.5f));
        bg.setColor(fillArgb);
        bg.setStroke(MobileTheme.hairlinePx(this.a), strokeArgb);
        pill.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        if (marginLeft) lp.leftMargin = TrashUiKit.dp(this.a, 4.0f);
        this.specBadges.addView(pill, lp);
    }

    private int marginPx0() {
        return Math.round(this.density * 6.0f);
    }

    private static float pointerSpan(MotionEvent motionEvent) {
        return (float) Math.hypot(motionEvent.getX(0) - motionEvent.getX(1), motionEvent.getY(0) - motionEvent.getY(1));
    }

    private int rectWidth() {
        int[] iArr = this.rect;
        if (iArr == null) {
            return 0;
        }
        return iArr[2] - iArr[0];
    }

    private int rectHeight() {
        int[] iArr = this.rect;
        if (iArr == null) {
            return 0;
        }
        return iArr[3] - iArr[1];
    }
}
