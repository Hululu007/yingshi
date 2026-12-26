package yysj.ooook.cn;

import android.graphics.drawable.GradientDrawable;

/**
 * Minimal adapter for the Janky player mini-window chrome tokens.
 * Only the two APIs consumed by FloatingMiniWindow are needed here.
 */
public final class GlassTokens {
    private GlassTokens() {
    }

    static int playerCapsuleFill(MainActivity a) {
        MobileTheme.Palette p = MobileTheme.playerPalette();
        if (a == null || !a.isReducedTransparency()) {
            return MobileTheme.withAlpha(p.bgCard, 0xEB);
        }
        return p.bgCard;
    }

    static GradientDrawable playerCapsuleBg(MainActivity a, float radius, int strokeColor) {
        MobileTheme.Palette p = MobileTheme.playerPalette();
        GradientDrawable bg = TrashUiKit.bg(a, playerCapsuleFill(a), radius);
        bg.setStroke(MobileTheme.hairlinePx(a), strokeColor == 0 ? p.hairline : strokeColor);
        return bg;
    }
}
