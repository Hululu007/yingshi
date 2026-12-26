package yysj.ooook.cn;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import yysj.ooook.cn.MainActivity;
import yysj.ooook.cn.MobileTheme;
/* loaded from: classes3.dex */
public final class TrashUiKit {
    public static final int DARK = -15724525;
    public static final int MUTED = -6184534;
    public static final int WHITE = -657929;

    /* loaded from: classes3.dex */
    public enum ButtonStyle {
        PRIMARY,
        SECONDARY
    }

    private TrashUiKit() {
    }

    public static int dp(Context context, float f) {
        return Math.round(f * context.getResources().getDisplayMetrics().density);
    }

    public static GradientDrawable bg(Context context, int i, float f) {
        GradientDrawable gradientDrawable = new GradientDrawable();
        gradientDrawable.setColor(i);
        gradientDrawable.setCornerRadius(dp(context, f));
        return gradientDrawable;
    }

    public static TextView text(Context context, String str, float f, int i) {
        TextView textView = new TextView(context);
        textView.setText(str);
        textView.setTextColor(i);
        textView.setTextSize(f);
        textView.setFontFeatureSettings("kern");
        textView.setLetterSpacing(0.01f);
        textView.setLineSpacing(0.0f, 1.08f);
        return textView;
    }

    public static LinearLayout vertical(Context context) {
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(1);
        return linearLayout;
    }

    public static LinearLayout row(Context context) {
        LinearLayout linearLayout = new LinearLayout(context);
        linearLayout.setOrientation(0);
        linearLayout.setGravity(16);
        return linearLayout;
    }

    public static void gap(Context context, LinearLayout linearLayout, int i) {
        linearLayout.addView(new View(context), new LinearLayout.LayoutParams(1, dp(context, i)));
    }

    public static void padGridRow(LinearLayout linearLayout, int i, int i2) {
        if (linearLayout == null || i <= 0) {
            return;
        }
        int childCount = linearLayout.getChildCount();
        while (childCount < i) {
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(0, 1, 1.0f);
            childCount++;
            if (childCount < i) {
                layoutParams.rightMargin = i2;
            }
            linearLayout.addView(new View(linearLayout.getContext()), layoutParams);
        }
    }

    public static void paragraph(Context context, LinearLayout linearLayout, String str) {
        paragraph(context, linearLayout, str, -6184534);
    }

    public static void paragraph(Context context, LinearLayout linearLayout, String str, int i) {
        TextView text = text(context, str, 16.0f, i);
        text.setLineSpacing(dp(context, 5.0f), 1.0f);
        linearLayout.addView(text);
        gap(context, linearLayout, 14);
    }

    public static void addButton(Context context, LinearLayout linearLayout, Button button) {
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-2, -2);
        layoutParams.setMargins(dp(context, 4.0f), dp(context, 5.0f), dp(context, 10.0f), dp(context, 8.0f));
        linearLayout.addView(button, layoutParams);
    }

    /* loaded from: classes3.dex */
    public static final class ButtonDef {
        static final int KIND_ACCENT = 0;
        static final int KIND_DESTRUCTIVE = 1;
        static final int KIND_SECONDARY = 2;
        final int kind;

        private ButtonDef(int i) {
            this.kind = i;
        }

        public static ButtonDef accent() {
            return new ButtonDef(0);
        }

        public static ButtonDef destructive() {
            return new ButtonDef(1);
        }

        public static ButtonDef secondary() {
            return new ButtonDef(2);
        }
    }

    public static TextView button(MainActivity mainActivity, LinearLayout linearLayout, String str, ButtonStyle buttonStyle, ButtonDef buttonDef, final Runnable runnable) {
        TextView text;
        MobileTheme.Palette of = MobileTheme.of(mainActivity);
        if (buttonStyle == ButtonStyle.SECONDARY) {
            text = text(mainActivity, str, 15.0f, of.textPrimary);
            text.setBackground(MobileTheme.subtleBg(mainActivity, 14.0f));
        } else if (buttonDef != null && buttonDef.kind == 1) {
            text = text(mainActivity, str, 15.0f, -1);
            text.setBackground(bg(mainActivity, of.danger, 14.0f));
        } else {
            text = text(mainActivity, str, 15.0f, of.accentOnFill);
            text.setBackground(bg(mainActivity, of.accent, 14.0f));
        }
        text.setTypeface(null, 1);
        text.setGravity(17);
        text.setMinimumHeight(dp(mainActivity, 48.0f));
        text.setPadding(dp(mainActivity, 16.0f), dp(mainActivity, 13.0f), dp(mainActivity, 16.0f), dp(mainActivity, 13.0f));
        MobileMotion.bindPress(text, 0.96f);
        if (runnable != null) {
            text.setOnClickListener(new View.OnClickListener() { // from class: yysj.ooook.cn.TrashUiKit$$ExternalSyntheticLambda0
                @Override // android.view.View.OnClickListener
                public final void onClick(View view) {
                    runnable.run();
                }
            });
        }
        linearLayout.addView(text, new LinearLayout.LayoutParams(-1, -2));
        return text;
    }
}
