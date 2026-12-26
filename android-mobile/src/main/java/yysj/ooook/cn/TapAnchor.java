package yysj.ooook.cn;
/* loaded from: classes3.dex */
public final class TapAnchor {
    public static final long FRESH_WINDOW_MS = 2000;
    private static boolean hasTap;
    private static long lastTimeMs;
    private static float lastX;
    private static float lastY;

    public static boolean isFresh(long j, long j2, long j3) {
        long j4 = j2 - j;
        return j4 >= 0 && j4 <= j3;
    }

    private TapAnchor() {
    }

    public static void record(float f, float f2) {
        lastX = f;
        lastY = f2;
        lastTimeMs = System.currentTimeMillis();
        hasTap = true;
    }

    static void recordAt(float f, float f2, long j) {
        lastX = f;
        lastY = f2;
        lastTimeMs = j;
        hasTap = true;
    }

    static void clear() {
        hasTap = false;
        lastTimeMs = 0L;
    }

    public static float[] peekFresh(long j) {
        if (hasTap) {
            long currentTimeMillis = System.currentTimeMillis() - lastTimeMs;
            if (currentTimeMillis < 0 || currentTimeMillis > j) {
                return null;
            }
            return new float[]{lastX, lastY};
        }
        return null;
    }
}
