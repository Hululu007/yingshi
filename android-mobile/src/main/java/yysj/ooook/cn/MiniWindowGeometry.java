package yysj.ooook.cn;
/* loaded from: classes3.dex */
public final class MiniWindowGeometry {
    public static final float EDGE_DOCK_SLOP_DP = 28.0f;
    public static final float EDGE_VISIBLE_FRACTION = 0.42f;
    public static final float RESIZE_MAX_WIDTH_DP = 560.0f;
    public static final float RESIZE_MIN_WIDTH_DP = 160.0f;
    public static final long TAP_MAX_DURATION_MS = 400;
    public static final float TAP_SLOP_DP = 12.0f;

    public static float progressFraction(int i, int i2) {
        if (i2 <= 0 || i <= 0) {
            return 0.0f;
        }
        if (i >= i2) {
            return 1.0f;
        }
        return i / i2;
    }

    private MiniWindowGeometry() {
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

    public static int[] resizedRect(int[] iArr, float f, int i, int i2, float f2) {
        int[] fit169 = fit169(clampResizeWidth(Math.round(Math.max(1, iArr[2] - iArr[0]) * f), i, f2), i2);
        int i3 = fit169[0];
        int i4 = fit169[1];
        int i5 = ((iArr[0] + iArr[2]) / 2) - (i3 / 2);
        int i6 = ((iArr[1] + iArr[3]) / 2) - (i4 / 2);
        return clampRect(new int[]{i5, i6, i3 + i5, i4 + i6}, i, i2);
    }

    public static int[] cornerResizedRect(int[] iArr, float f, int i, int i2, float f2) {
        int[] fit169 = fit169(clampResizeWidth(Math.round((iArr[2] - iArr[0]) + f), i, f2), i2);
        int i3 = iArr[0];
        int i4 = iArr[1];
        return clampRect(new int[]{i3, i4, fit169[0] + i3, fit169[1] + i4}, i, i2);
    }

    public static int[] leftCornerResizedRect(int[] iArr, float f, int i, int i2, float f2) {
        int[] fit169 = fit169(clampResizeWidth(Math.round((iArr[2] - iArr[0]) + f), i, f2), i2);
        int i3 = iArr[2];
        int i4 = iArr[1];
        return clampRect(new int[]{i3 - fit169[0], i4, i3, fit169[1] + i4}, i, i2);
    }

    private static int[] fit169(int i, int i2) {
        int round = Math.round((i * 9.0f) / 16.0f);
        if (i2 <= 0 || round <= i2) {
            i2 = round;
        } else {
            i = Math.max(1, Math.round((i2 * 16.0f) / 9.0f));
        }
        return new int[]{i, i2};
    }

    private static int clampResizeWidth(int i, int i2, float f) {
        int i3 = i2 - 16;
        int min = Math.min(Math.round(160.0f * f), Math.max(1, i3));
        return Math.max(min, Math.min(Math.min(Math.round(f * 560.0f), Math.max(min, i3)), i));
    }

    public static int edgeSide(int[] iArr, int i, float f) {
        float f2 = f * 28.0f;
        int i2 = iArr[0];
        int i3 = i - iArr[2];
        boolean z = ((float) i2) <= f2;
        boolean z2 = ((float) i3) <= f2;
        if (z && z2) {
            return i2 <= i3 ? -1 : 1;
        } else if (z) {
            return -1;
        } else {
            return z2 ? 1 : 0;
        }
    }

    public static boolean isTap(float f, float f2, float f3, float f4, long j, long j2, float f5) {
        float f6 = f5 * 12.0f;
        return Math.abs(f3 - f) <= f6 && Math.abs(f4 - f2) <= f6 && j2 - j <= 400;
    }

    public static int dockSideForDrag(int[] iArr, int i, float f, float f2) {
        int edgeSide = edgeSide(iArr, i, f);
        float f3 = f * 28.0f;
        if (edgeSide >= 0 || f2 > (-f3)) {
            return (edgeSide <= 0 || f2 < f3) ? 0 : 1;
        }
        return -1;
    }

    public static int[] halfHiddenRect(int[] iArr, int i, int i2) {
        int i3 = iArr[2] - iArr[0];
        int max = Math.max(24, Math.round(i3 * 0.42f));
        int i4 = i < 0 ? -(i3 - max) : i2 - max;
        return new int[]{i4, iArr[1], i3 + i4, iArr[3]};
    }

    public static int[] unhiddenRect(int[] iArr, int i, int i2, int i3) {
        int i4 = iArr[2] - iArr[0];
        int i5 = i >= 0 ? i2 - i4 : 0;
        return clampRect(new int[]{i5, iArr[1], i4 + i5, iArr[3]}, i2, i3);
    }

    public static String rectToFraction(int[] iArr, int i, int i2) {
        if (i <= 0 || i2 <= 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        float f = i;
        sb.append(iArr[0] / f);
        sb.append(",");
        sb.append(iArr[1] / i2);
        sb.append(",");
        sb.append((iArr[2] - iArr[0]) / f);
        return sb.toString();
    }

    public static int[] rectFromFraction(String str, int i, int i2, float f) {
        if (str != null && !str.isEmpty()) {
            try {
                String[] split = str.split(",");
                if (split.length != 3) {
                    return null;
                }
                float f2 = i;
                int[] fit169 = fit169(clampResizeWidth(Math.round(Float.parseFloat(split[2]) * f2), i, f), i2);
                int round = Math.round(Float.parseFloat(split[0]) * f2);
                int round2 = Math.round(Float.parseFloat(split[1]) * i2);
                return clampRect(new int[]{round, round2, fit169[0] + round, fit169[1] + round2}, i, i2);
            } catch (Exception unused) {
            }
        }
        return null;
    }
}
