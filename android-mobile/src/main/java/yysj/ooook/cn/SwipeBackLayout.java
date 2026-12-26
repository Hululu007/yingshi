package yysj.ooook.cn;

import android.content.Context;
import android.view.MotionEvent;
import android.widget.FrameLayout;
/* loaded from: classes3.dex */
public class SwipeBackLayout extends FrameLayout {
    private final SwipeBackGesture gesture;
    private final Runnable onBack;

    public SwipeBackLayout(Context context, Runnable runnable) {
        super(context);
        this.gesture = new SwipeBackGesture(context);
        this.onBack = runnable;
    }

    @Override // android.view.ViewGroup, android.view.View
    public boolean dispatchTouchEvent(MotionEvent motionEvent) {
        int handle = this.gesture.handle(motionEvent, this, motionEvent.getActionMasked() == 0 && SwipeBackGesture.hitAdjustable(this, motionEvent.getRawX(), motionEvent.getRawY()), motionEvent.getX(), this.onBack);
        if (handle != 2) {
            if (handle == 1) {
                return true;
            }
            return super.dispatchTouchEvent(motionEvent);
        }
        MotionEvent obtain = MotionEvent.obtain(motionEvent);
        obtain.setAction(3);
        super.dispatchTouchEvent(obtain);
        obtain.recycle();
        return true;
    }
}
