package yysj.ooook.cn;

/* loaded from: classes3.dex */
public class TrashScreen {
    public String focus;
    public boolean home;
    public String homeReturnFocus;
    public boolean mobileDetail;
    public MobileRootShell mobileHome;
    public boolean player;
    public Runnable render;
    public int scroll;
    public int episodeFocus = -1;
    public String episodeFocusLine = "";
    public final EpisodeSelection selection = new EpisodeSelection();

    public TrashScreen(Runnable runnable) {
        this.render = runnable;
    }
}
