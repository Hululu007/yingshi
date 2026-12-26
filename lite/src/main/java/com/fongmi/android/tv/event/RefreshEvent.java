package com.fongmi.android.tv.event;

/** Minimal Fongmi RefreshEvent shim forwarding plugin danmaku/subtitle pushes into Lite. */
public final class RefreshEvent {
    public static void danmaku(String path) {
        yysj.ooook.cn.lite.LiteCspEngine.onPluginDanmaku(path);
    }

    public static void subtitle(String path) {
        yysj.ooook.cn.lite.LiteCspEngine.onPluginSubtitle(path);
    }

    public static void config() {}

    public static void video() {}

    public static void history() {}

    public static void keep() {}

    public static void wall() {}

    public static void image() {}
}
