package org.nekograph.feature.message;

import static org.telegram.messenger.AndroidUtilities.dp;

import org.nekograph.core.Setting;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;

public final class EmojiHabits {

    public static final Setting large = Setting.official("emoji_large", R.string.LargeEmoji, () -> SharedConfig.allowBigEmoji, SharedConfig::toggleBigEmoji);
    public static final Setting system = Setting.official("emoji_system", R.string.NekoSystemEmoji, () -> SharedConfig.useSystemEmoji, EmojiHabits::toggleSystem).restart();
    public static final Setting bigger = Setting.toggle("emoji_bigger", R.string.NekoBiggerEmoji, false).info(R.string.NekoBiggerEmojiInfo);
    public static final Setting noPacks = Setting.toggle("emoji_no_packs", R.string.NekoNoEmojiPacks, false);
    public static final Setting recentStickers = Setting.slider("recent_stickers", R.string.NekoRecentStickers, 20, 20, 200);

    private EmojiHabits() {
    }

    private static void toggleSystem() {
        SharedConfig.useSystemEmoji = !SharedConfig.useSystemEmoji;
        MessagesController.getGlobalMainSettings().edit().putBoolean("useSystemEmoji", SharedConfig.useSystemEmoji).apply();
    }

    /** How many recent stickers are kept; limit is what the server says. */
    public static int recent(int limit) {
        return Math.max(limit, recentStickers.get());
    }

    public static int size(int size) {
        return bigger.on() ? size + dp(3) : size;
    }
}
