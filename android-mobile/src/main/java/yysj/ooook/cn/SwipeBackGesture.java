package yysj.ooook.cn;

import android.content.Context;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
/* loaded from: classes3.dex */
public final class SwipeBackGesture {
    public static final int CANCEL_CHILDREN = 2;
    public static final int CONSUME = 1;
    public static final int PASS = 0;
    private boolean armed;
    private final Context ctx;
    private long downAt;
    private float downRawX;
    private float downRawY;
    private boolean dragging;
    private boolean swallowing;

    public SwipeBackGesture(Context context) {
        this.ctx = context;
    }

    public void reset() {
        this.armed = false;
        this.dragging = false;
        this.swallowing = false;
    }

    public int handle(MotionEvent motionEvent, View view, boolean z, float f, Runnable runnable) {
        int actionMasked = motionEvent.getActionMasked();
        boolean z2 = true;
        boolean z3 = false;
        if (actionMasked == 0) {
            if (z && f > TrashUiKit.dp(this.ctx, 20.0f)) {
                z2 = false;
            }
            this.armed = z2;
            this.dragging = false;
            this.swallowing = false;
            this.downRawX = motionEvent.getRawX();
            this.downRawY = motionEvent.getRawY();
            this.downAt = motionEvent.getEventTime();
            if (view != null) {
                view.animate().cancel();
            }
            return 0;
        }
        if (actionMasked != 1) {
            if (actionMasked == 2) {
                if (this.swallowing) {
                    return 1;
                }
                if (this.armed) {
                    float rawX = motionEvent.getRawX() - this.downRawX;
                    float rawY = motionEvent.getRawY() - this.downRawY;
                    if (!this.dragging) {
                        if ((Math.abs(rawY) > TrashUiKit.dp(this.ctx, 24.0f) && Math.abs(rawY) >= Math.abs(rawX)) || rawX < (-TrashUiKit.dp(this.ctx, 24.0f))) {
                            this.armed = false;
                            return 0;
                        } else if (rawX <= TrashUiKit.dp(this.ctx, 16.0f) || rawX <= Math.abs(rawY) * 1.5f) {
                            return 0;
                        } else {
                            this.dragging = true;
                            moveFollow(view, rawX);
                            return 2;
                        }
                    }
                    moveFollow(view, rawX);
                    return 1;
                }
                return 0;
            } else if (actionMasked != 3) {
                if (actionMasked != 5) {
                    return (this.swallowing || this.dragging) ? 1 : 0;
                } else if (this.dragging) {
                    this.dragging = false;
                    this.armed = false;
                    this.swallowing = true;
                    if (view != null) {
                        view.animate().cancel();
                        view.animate().translationX(0.0f).setDuration(160L).start();
                    }
                    return 1;
                } else {
                    this.armed = false;
                    return 0;
                }
            }
        }
        boolean z4 = this.dragging;
        boolean z5 = this.swallowing;
        this.armed = false;
        this.dragging = false;
        this.swallowing = false;
        if (z4) {
            float rawX2 = motionEvent.getRawX() - this.downRawX;
            float rawY2 = motionEvent.getRawY() - this.downRawY;
            float max = (1000.0f * rawX2) / ((float) Math.max(1L, motionEvent.getEventTime() - this.downAt));
            if (motionEvent.getActionMasked() == 1 && rawX2 > Math.abs(rawY2) * 1.5f && (rawX2 >= TrashUiKit.dp(this.ctx, 72.0f) || (rawX2 >= TrashUiKit.dp(this.ctx, 36.0f) && max >= TrashUiKit.dp(this.ctx, 600.0f)))) {
                z3 = true;
            }
            if (view != null) {
                view.animate().cancel();
                if (z3) {
                    view.setTranslationX(0.0f);
                } else {
                    view.animate().translationX(0.0f).setDuration(160L).start();
                }
            }
            if (z3 && runnable != null) {
                runnable.run();
            }
            return 1;
        }
        return z5 ? 1 : 0;
    }

    private void moveFollow(View view, float f) {
        if (view == null) {
            return;
        }
        view.animate().cancel();
        view.setTranslationX(Math.max(0.0f, f) * 0.6f);
    }

    public static boolean hitAdjustable(View view, float f, float f2) {
        if (view != null && view.getVisibility() == 0) {
            int[] iArr = new int[2];
            view.getLocationOnScreen(iArr);
            if (f >= iArr[0] && f <= iArr[0] + view.getWidth()) {
                if (f2 >= iArr[1] && f2 <= iArr[1] + view.getHeight()) {
                    String simpleName = view.getClass().getSimpleName();
                    if ((view instanceof EditText) || simpleName.contains("SeekBar") || simpleName.contains("Slider") || simpleName.contains("Switch") || simpleName.contains("SegmentedTrackView") || simpleName.contains("HorizontalScrollView")) {
                        return true;
                    }
                    if (view instanceof ViewGroup) {
                        ViewGroup viewGroup = (ViewGroup) view;
                        for (int childCount = viewGroup.getChildCount() - 1; childCount >= 0; childCount--) {
                            if (hitAdjustable(viewGroup.getChildAt(childCount), f, f2)) {
                                return true;
                            }
                        }
                    }
                    return false;
                }
            }
        }
        return false;
    }
}
