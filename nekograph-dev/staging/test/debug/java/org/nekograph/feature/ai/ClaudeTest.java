package org.nekograph.feature.ai;

/** Points the AI at the made-up server of the tests, with a made-up key. */
public final class ClaudeTest {

    private ClaudeTest() {
    }

    public static String use(String key, int port) {
        Claude.base = "http://127.0.0.1:" + port;
        if ("none".equals(key)) ClaudeKey.remove();
        else if (!key.isEmpty() && !ClaudeKey.set(key)) return "claude key not saved";
        return "claude " + ClaudeKey.shown();
    }
}
