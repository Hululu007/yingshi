package yysj.ooook.cn;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import yysj.ooook.cn.MainActivity;
import yysj.ooook.cn.MobileTheme;
import yysj.ooook.cn.TrashUiKit;
import java.util.ArrayList;
import java.util.List;
/* JADX INFO: Access modifiers changed from: package-private */
/* loaded from: classes3.dex */
public final class MiniWindowHud {
    static final long AUTO_HIDE_MS = 3000;
    private static final long FADE_MS = 180;
    static final int PROGRESS_HEIGHT_DP = 3;
    private static final long PROGRESS_POLL_MS = 500;
    private final MainActivity a;
    private boolean active;
    private int fadeGen;
    private final View host;
    private final MiniProgressView progress;
    private boolean touchActive;
    private final List<View> controls = new ArrayList();
    private boolean visible = true;
    private final Runnable hideRunnable = new Runnable() { // from class: yysj.ooook.cn.MiniWindowHud$$ExternalSyntheticLambda0
        @Override // java.lang.Runnable
        public final void run() {
            MiniWindowHud.this.beginFadeOut();
        }
    };
    private final Runnable pollRunnable = new Runnable() { // from class: yysj.ooook.cn.MiniWindowHud.1
        @Override // java.lang.Runnable
        public void run() {
            if (MiniWindowHud.this.active) {
                MiniWindowHud.this.refreshProgress();
                MiniWindowHud.this.host.postDelayed(this, 500L);
            }
        }
    };

    /* JADX INFO: Access modifiers changed from: package-private */
    public MiniWindowHud(MainActivity mainActivity, View view) {
        this.a = mainActivity;
        this.host = view;
        MiniProgressView miniProgressView = new MiniProgressView(mainActivity);
        this.progress = miniProgressView;
        miniProgressView.setTag("mini-window-progress");
        miniProgressView.setContentDescription("播放进度");
        miniProgressView.setClickable(false);
        miniProgressView.setFocusable(false);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public View progressView() {
        return this.progress;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public int progressHeightPx() {
        return Math.max(1, TrashUiKit.dp(this.a, 3.0f));
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public void registerControl(View view) {
        if (view == null || this.controls.contains(view)) {
            return;
        }
        this.controls.add(view);
    }

    public void unregisterControl(View view) {
        if (view == null) return;
        this.controls.remove(view);
        view.animate().cancel();
        view.setAlpha(1.0f);
        view.setVisibility(0);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public boolean isVisible() {
        return this.visible;
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public void start() {
        this.active = true;
        this.touchActive = false;
        show();
        scheduleHide();
        this.host.removeCallbacks(this.pollRunnable);
        this.pollRunnable.run();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public void stop() {
        this.active = false;
        this.touchActive = false;
        this.fadeGen++;
        this.host.removeCallbacks(this.hideRunnable);
        this.host.removeCallbacks(this.pollRunnable);
        for (View view : this.controls) {
            view.animate().cancel();
        }
        this.progress.stopAnimation();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public void showAndSchedule() {
        show();
        scheduleHide();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public void hideNow() {
        this.fadeGen++;
        this.host.removeCallbacks(this.hideRunnable);
        this.visible = false;
        for (View view : this.controls) {
            view.animate().cancel();
            view.setAlpha(1.0f);
            view.setVisibility(4);
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public void onTouchDown() {
        this.touchActive = true;
        this.host.removeCallbacks(this.hideRunnable);
        show();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public void onTouchEnd() {
        this.touchActive = false;
        scheduleHide();
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public View.OnTouchListener observeTouch() {
        return new View.OnTouchListener() { // from class: yysj.ooook.cn.MiniWindowHud$$ExternalSyntheticLambda1
            @Override // android.view.View.OnTouchListener
            public final boolean onTouch(View view, MotionEvent motionEvent) {
                return MiniWindowHud.this.m9460lambda$observeTouch$0$comjankymobileplayerMiniWindowHud(view, motionEvent);
            }
        };
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$observeTouch$0$com-janky-mobile-player-MiniWindowHud  reason: not valid java name */
    public /* synthetic */ boolean m9460lambda$observeTouch$0$comjankymobileplayerMiniWindowHud(View view, MotionEvent motionEvent) {
        int actionMasked = motionEvent.getActionMasked();
        if (actionMasked == 0) {
            onTouchDown();
            return false;
        } else if (actionMasked == 1 || actionMasked == 3) {
            onTouchEnd();
            return false;
        } else {
            return false;
        }
    }

    void scheduleHide() {
        this.host.removeCallbacks(this.hideRunnable);
        if (this.active && this.visible && !this.touchActive) {
            this.host.postDelayed(this.hideRunnable, 3000L);
        }
    }

    private void show() {
        this.fadeGen++;
        boolean z = this.visible;
        this.visible = true;
        for (View view : this.controls) {
            view.animate().cancel();
            if (view.getVisibility() != 0) {
                view.setVisibility(0);
                view.setAlpha(0.0f);
            }
            if (!z || view.getAlpha() < 1.0f) {
                view.animate().alpha(1.0f).setDuration(180L).start();
            } else {
                view.setAlpha(1.0f);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void beginFadeOut() {
        if (!this.active || this.touchActive) {
            return;
        }
        this.visible = false;
        final int i = this.fadeGen + 1;
        this.fadeGen = i;
        for (final View view : this.controls) {
            view.animate().cancel();
            view.animate().alpha(0.0f).setDuration(180L).withEndAction(new Runnable() { // from class: yysj.ooook.cn.MiniWindowHud$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    MiniWindowHud.this.m9459lambda$beginFadeOut$1$comjankymobileplayerMiniWindowHud(i, view);
                }
            }).start();
        }
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    /* renamed from: lambda$beginFadeOut$1$com-janky-mobile-player-MiniWindowHud  reason: not valid java name */
    public /* synthetic */ void m9459lambda$beginFadeOut$1$comjankymobileplayerMiniWindowHud(int i, View view) {
        if (i != this.fadeGen) {
            return;
        }
        view.setVisibility(4);
        view.setAlpha(1.0f);
    }

    /* JADX INFO: Access modifiers changed from: package-private */
    public void refreshProgress() {
        int pos = 0;
        int dur = 0;
        int buf = 0;
        try {
            if (this.a.player != null) {
                pos = this.a.player.getCurrentPosition();
                dur = this.a.player.getDuration();
                buf = this.a.player.getBufferedPosition();
            }
        } catch (Throwable ignored) {
        }
        boolean buffering = this.a.prepared || SeekCommitGuard.forHost(this.a).buffering;
        int accent = MobileTheme.playerPalette().accent;
        this.progress.setState(pos, dur, buf, this.a.playing, buffering, accent);
        if (this.a.miniWindow != null) {
            this.a.miniWindow.syncPlayIcon();
            this.a.miniWindow.refreshSpecBadges();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* loaded from: classes3.dex */
    public static final class MiniProgressView extends View {
        private int accent;
        private boolean animating;
        private float bufferedFraction;
        private boolean buffering;
        private boolean durationKnown;
        private final Paint paint;
        private float playedFraction;
        private boolean playing;

        MiniProgressView(MainActivity mainActivity) {
            super(mainActivity);
            this.paint = new Paint(1);
            this.accent = -1;
        }

        void setState(int i, int i2, int i3, boolean z, boolean z2, int i4) {
            boolean z3 = true;
            this.durationKnown = i2 > 0;
            float progressFraction = MiniWindowGeometry.progressFraction(i, i2);
            this.playedFraction = progressFraction;
            this.bufferedFraction = Math.max(progressFraction, MiniWindowGeometry.progressFraction(i3, i2));
            this.playing = z;
            this.buffering = z2;
            this.accent = i4;
            if (!z2 && (this.durationKnown || !z)) {
                z3 = false;
            }
            this.animating = z3;
            invalidate();
        }

        void stopAnimation() {
            this.animating = false;
        }

        @Override // android.view.View
        protected void onDetachedFromWindow() {
            this.animating = false;
            super.onDetachedFromWindow();
        }

        @Override // android.view.View
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int width = getWidth();
            int height = getHeight();
            if (width <= 0 || height <= 0) {
                return;
            }
            this.paint.setColor(1090519039);
            float f = width;
            float f2 = height;
            canvas.drawRect(0.0f, 0.0f, f, f2, this.paint);
            if (this.durationKnown) {
                if (this.bufferedFraction > this.playedFraction) {
                    this.paint.setColor(1946157055);
                    canvas.drawRect(0.0f, 0.0f, f * this.bufferedFraction, f2, this.paint);
                }
                if (this.playedFraction > 0.0f) {
                    this.paint.setColor(this.accent);
                    this.paint.setAlpha(playedAlpha());
                    canvas.drawRect(0.0f, 0.0f, f * this.playedFraction, f2, this.paint);
                    this.paint.setAlpha(255);
                }
            } else if (this.playing || this.buffering) {
                float f3 = 0.3f * f;
                float uptimeMillis = ((((float) (SystemClock.uptimeMillis() % 1400)) / 1400.0f) * (f + f3)) + (-f3);
                this.paint.setColor(this.accent);
                this.paint.setAlpha(playedAlpha());
                canvas.drawRect(uptimeMillis, 0.0f, uptimeMillis + f3, f2, this.paint);
                this.paint.setAlpha(255);
            }
            if (this.animating && isAttachedToWindow()) {
                postInvalidateDelayed(50L);
            }
        }

        private int playedAlpha() {
            if (this.buffering) {
                return (int) Math.round((((Math.sin(SystemClock.uptimeMillis() / 280.0d) * 0.5d) + 0.5d) * 105.0d) + 150.0d);
            }
            return this.playing ? 255 : 140;
        }
    }
}
