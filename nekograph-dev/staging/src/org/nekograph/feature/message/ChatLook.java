package org.nekograph.feature.message;

import org.nekograph.core.ChatKind;
import org.nekograph.core.Setting;
import org.nekograph.design.Pages;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;

/** Small switches for the messages of a chat. */
public final class ChatLook {

    public static final Setting date = Setting.toggle("chat_floating_date", R.string.NekoFloatingDate, true).info(R.string.NekoFloatingDateInfo);
    public static final Setting username = Setting.toggle("chat_username", R.string.NekoUsername, false).info(R.string.NekoUsernameInfo);
    public static final Setting avatar = Setting.toggle("chat_contact_avatar", R.string.NekoContactAvatar, false).info(R.string.NekoContactAvatarInfo);
    public static final Setting swipe = Setting.toggle("reply_swipe", R.string.NekoSwipe, true);
    public static final Setting swipeVibrate = Setting.toggle("reply_swipe_vibrate", R.string.NekoSwipeVibrate, true).when(swipe::on);
    public static final Setting copyName = Setting.toggle("copy_name", R.string.NekoCopyNames, false).info(R.string.NekoCopyNamesInfo);
    public static final Setting fastSend = Setting.toggle("chat_fast_send", R.string.NekoFastSend, false).info(R.string.NekoFastSendInfo);

    public static final Setting photoRadius = Setting.slider("chat_avatar_radius", R.string.NekoAvatarRadius, 21, 1, 32).onChange(Pages::rebuild);
    public static final Setting photoSize = Setting.slider("chat_avatar_size", R.string.NekoAvatarSize, 42, 0, 56).onChange(Pages::rebuild);
    public static final Setting photoMargin = Setting.slider("chat_avatar_margin", R.string.NekoAvatarMargin, 6, 0, 12).onChange(Pages::rebuild);

    public static final Setting inputSize = Setting.slider("chat_input_size", R.string.NekoInputSize, 18, 12, 28).onChange(Pages::rebuild);
    /** Percent of Telegram's own size. */
    public static final Setting stickerSize = Setting.slider("chat_sticker_size", R.string.NekoStickerSize, 100, 40, 140).onChange(Pages::rebuild);
    public static final Setting stickerTime = Setting.toggle("chat_sticker_time", R.string.NekoStickerTime, true).info(R.string.NekoStickerTimeInfo).onChange(Pages::rebuild);

    private ChatLook() {
    }

    /** How wide and high a sticker may be. */
    public static int sticker(MessageObject m, int side) {
        return isSticker(m) ? side * stickerSize.get() / 100 : side;
    }

    /** The clock of a sticker that is on its way stays, and so does the time at which a planned one goes out. */
    public static boolean hidesTime(MessageObject m) {
        return !stickerTime.on() && isSticker(m) && !m.scheduled && !m.isSending() && !m.isSendError();
    }

    /** Dice and a single emoji are stickers for Telegram as well. */
    private static boolean isSticker(MessageObject m) {
        return m.isAnyKindOfSticker() && !m.isDice() && !m.isAnimatedEmoji();
    }

    public static String name(TLRPC.User user) {
        final String name = UserObject.getUserName(user), at = username.on() ? UserObject.getPublicUsername(user) : null;
        return at == null ? name : name + " [@" + at + "]";
    }

    public static boolean showsAvatar(MessageObject m) {
        return avatar.on() && !m.isOutOwner() && ChatKind.of(m.currentAccount, m.getDialogId()) == ChatKind.USER;
    }
}
