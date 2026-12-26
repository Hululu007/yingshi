package yysj.ooook.cn;

/** Clears cached HTTP state when compatibility toggles change. */
final class OkHttp {
    private static final OkHttp INSTANCE = new OkHttp();
    private OkHttp() {}
    static OkHttp get() { return INSTANCE; }
    void clear() {
        // Compatibility options are read on each new request; no persistent client to reset.
    }
}
