package org.nekograph.feature.profile;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.text.TextUtils;
import android.view.View;

import org.nekograph.design.ChatFace;
import org.nekograph.design.Clip;
import org.nekograph.feature.people.DevicePicture;
import org.nekograph.feature.select.PeopleActions;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.ItemOptions;

import java.util.Collections;

/** What a hold on the name in a profile shows: since when, copy, number, mention, data center. */
public final class FaceMenu {

    private static final String[] CENTERS = {"MIA, Miami FL, USA", "AMS, Amsterdam, NL", "MIA, Miami FL, USA", "AMS, Amsterdam, NL", "SIN, Singapore, SG"};

    private FaceMenu() {
    }

    public static boolean show(BaseFragment page, View holder, long opened) {
        final long dialog = ChatFace.peer(page.getCurrentAccount(), opened);
        final TLRPC.User user = page.getMessagesController().getUser(dialog);
        final TLRPC.Chat chat = page.getMessagesController().getChat(-dialog);
        if (user == null && chat == null) return false;
        final String number = String.valueOf(Math.abs(dialog)), name = ChatFace.name(page.getCurrentAccount(), dialog).toString();
        final int center = user != null ? user.photo == null ? 0 : user.photo.dc_id : chat.photo == null ? 0 : chat.photo.dc_id;
        final ItemOptions menu = ItemOptions.makeOptions(page, holder).setDrawScrim(false);
        if (chat != null) menu.addText(since(chat), 13);
        menu.add(R.drawable.msg_copy, getString(R.string.Copy), () -> Clip.text(page, name)).add(R.drawable.neko_id, number, () -> Clip.text(page, number));
        if (user != null) {
            menu.add(R.drawable.neko_id, getString(R.string.NekoCopyMention), () -> Clip.text(page, PeopleActions.mentionId(user)))
                    .add(R.drawable.msg_shareout, getString(R.string.NekoShareMention), () -> PeopleActions.shareMention(page, user));
        }
        if (user != null && user.contact && user.photo != null && !TextUtils.isEmpty(user.phone)) {
            menu.add(R.drawable.msg_addphoto, getString(R.string.NekoDevicePicture), () -> DevicePicture.ask(page, Collections.singletonList(user), () -> { }));
        }
        if (center > 0 && center <= CENTERS.length) {
            final String place = "DC" + center + " - " + CENTERS[center - 1];
            menu.addGap().add(R.drawable.msg2_data, getString(R.string.NekoFaceCenter), place, () -> Clip.text(page, getString(R.string.NekoFaceCenter) + ": " + place));
        }
        menu.show();
        return true;
    }

    /** Telegram tells members when they joined and everybody else when the chat was made. */
    private static String since(TLRPC.Chat chat) {
        return formatString(chat.creator || ChatObject.isNotInChat(chat) ? R.string.NekoFaceCreated : R.string.NekoFaceJoined, LocaleController.formatDateTime(chat.date, true));
    }
}
