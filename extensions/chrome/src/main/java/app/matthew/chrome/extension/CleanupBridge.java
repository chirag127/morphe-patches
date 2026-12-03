package app.matthew.chrome.extension;

/** Exact-build native calls installed by DnsCleanupPatch; never exposed to JavaScript. */
public final class CleanupBridge {
    private CleanupBridge() {}
    public static boolean isPatched() { return false; }
    public static String source() { throw new IllegalStateException("Unpatched cleanup"); }
    public static Object contents(Object tab) { throw new IllegalStateException("Unpatched cleanup"); }
    public static Object proxy(Object contents) { throw new IllegalStateException("Unpatched cleanup"); }
    public static Object observedContents(Object observer) { throw new IllegalStateException("Unpatched cleanup"); }
    public static Object frame(Object contents) { throw new IllegalStateException("Unpatched cleanup"); }
    public static boolean isPrivate(Object contents) { throw new IllegalStateException("Unpatched cleanup"); }
    public static String url(Object frame) { throw new IllegalStateException("Unpatched cleanup"); }
    public static void execute(Object frame, String script) { throw new IllegalStateException("Unpatched cleanup"); }
}
