package org.nekograph.feature.people;

import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.design.Ask;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC.TL_chatBannedRights;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.CheckBoxCell;

/** Stickers, GIFs, games and inline bots are four rights. Telegram has one row for them; a tap on it opens four boxes. */
public final class StickerRights {

    private static final int[] NAMES = {R.string.StickersName, R.string.AccDescrGIFs, R.string.NekoRightGames, R.string.NekoRightInline};
    private static final int ALL = (1 << NAMES.length) - 1;

    private StickerRights() {
    }

    /** @param group what nobody may do in this group, so no single member can be allowed it; null for the rights of the group itself */
    public static void ask(BaseFragment page, TL_chatBannedRights rights, TL_chatBannedRights group, Runnable done) {
        final int locked = banned(group);
        final int[] names = new int[NAMES.length - Integer.bitCount(locked)], bits = new int[names.length];
        int ticked = 0;
        for (int i = 0, at = 0; i < NAMES.length; i++) {
            if ((locked & 1 << i) != 0) continue;
            names[at] = NAMES[i];
            bits[at] = 1 << i;
            if ((banned(rights) & 1 << i) == 0) ticked |= 1 << at;
            at++;
        }
        Ask.tick(page, getString(R.string.SendMediaPermissionStickersGifs), ticked, names, chosen -> {
            int banned = banned(rights);
            for (int at = 0; at < bits.length; at++) banned = (chosen & 1 << at) != 0 ? banned & ~bits[at] : banned | bits[at];
            rights.send_stickers = (banned & 1) != 0;
            rights.send_gifs = (banned & 2) != 0;
            rights.send_games = (banned & 4) != 0;
            rights.send_inline = (banned & 8) != 0;
            done.run();
        });
    }

    public static void bind(CheckBoxCell row, TL_chatBannedRights rights, TL_chatBannedRights group, boolean animated) {
        final int allowed = NAMES.length - Integer.bitCount(banned(rights) | banned(group));
        row.setText(getString(R.string.SendMediaPermissionStickersGifs), allowed % NAMES.length == 0 ? "" : allowed + "/" + NAMES.length, allowed > 0, true, animated);
        row.setIcon(banned(group) == ALL ? R.drawable.permission_locked : 0);
    }

    /** Whether at least one of the four is allowed. */
    public static boolean any(TL_chatBannedRights rights, TL_chatBannedRights group) {
        return (banned(rights) | banned(group)) != ALL;
    }

    /** What of stickers and GIFs may be sent here, or null. */
    public static String names(TLGen_Chat chat) {
        final boolean stickers = ChatObject.canSendStickers(chat), gifs = gifs(chat);
        if (stickers && gifs) return getString(R.string.SendMediaPermissionStickersGifs);
        return stickers ? getString(R.string.StickersName) : gifs ? getString(R.string.AccDescrGIFs) : null;
    }

    private static boolean gifs(TLGen_Chat chat) {
        return ChatObject.isIgnoredChatRestrictionsForBoosters(chat) || ChatObject.canUserDoAction(chat, ChatObject.ACTION_SEND_GIFS);
    }

    public static boolean forbidsGifs(int account, long chatId) {
        final TLGen_Chat chat =MessagesController.getInstance(account).getChat(chatId);
        return chat != null && !gifs(chat);
    }

    private static int banned(TL_chatBannedRights rights) {
        if (rights == null) return 0;
        return (rights.send_stickers ? 1 : 0) | (rights.send_gifs ? 2 : 0) | (rights.send_games ? 4 : 0) | (rights.send_inline ? 8 : 0);
    }
}
