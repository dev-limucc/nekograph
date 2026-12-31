package org.nekograph.feature.people;

import static org.telegram.messenger.LocaleController.formatPluralString;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.design.Ask;
import org.nekograph.design.Progress;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Takes everybody of one kind out of a group. Me, the owner and the admins always stay. */
public final class RemoveMembers {

    private static final int[] KINDS = {PeopleFilter.BOTS, PeopleFilter.CONTACTS, PeopleFilter.MUTUAL, PeopleFilter.DELETED, PeopleFilter.NOT_ADMINS, PeopleFilter.PREMIUM, PeopleFilter.NOT_PREMIUM};
    private static final int PAUSE = 300, MOST_ERRORS = 3;

    private final BaseFragment page;
    private final TLGen_Chat chat;
    private final int kind;
    private final Set<Long> found = new LinkedHashSet<>();
    private final Progress progress;
    private int removed, errors;

    private RemoveMembers(BaseFragment page, TLGen_Chat chat, int kind) {
        this.page = page;
        this.chat = chat;
        this.kind = kind;
        progress = new Progress(page);
    }

    public static boolean allowed(TLGen_Chat chat) {
        return chat != null && !ChatObject.isChannelAndNotMegaGroup(chat) && ChatObject.canBlockUsers(chat);
    }

    public static void ask(BaseFragment page, long chatId) {
        final TLGen_Chat chat = page.getMessagesController().getChat(chatId);
        if (allowed(chat)) PeopleFilter.pick(page, getString(R.string.NekoRemoveMembers), KINDS, -1, kind -> new RemoveMembers(page, chat, kind).start());
    }

    private void start() {
        final TLGen_ChatFull full = page.getMessagesController().getChatFull(chat.id);
        final List<TLRPC.ChatParticipant> loaded = full == null || full.participants == null ? new ArrayList<>() : full.participants.participants;
        if (ChatObject.isChannel(chat) && (full == null || loaded.size() < full.participants_count)) {
            Ask.pick(page, PeopleFilter.name(kind), new CharSequence[]{getString(R.string.NekoRemoveLoadAll), getString(R.string.NekoRemoveLoaded)}, -1, which -> {
                if (which == 0) load(0, full == null ? 0 : full.participants_count);
                else take(loaded);
            });
        } else {
            take(loaded);
        }
    }

    private void take(List<TLRPC.ChatParticipant> loaded) {
        for (TLRPC.ChatParticipant p : loaded) {
            if (p instanceof TLRPC.TL_chatChannelParticipant) take(((TLRPC.TL_chatChannelParticipant) p).channelParticipant);
            else if (p instanceof TLRPC.TL_chatParticipant) take(p.user_id);
        }
        confirm();
    }

    private void take(TLRPC.ChannelParticipant p) {
        if (!Members.isAdmin(p)) take(Members.id(p));
    }

    private void take(long id) {
        final int account = page.getCurrentAccount();
        if (id > 0 && id != UserConfig.getInstance(account).getClientUserId() && PeopleFilter.fits(account, page.getMessagesController().getUser(id), kind)) found.add(id);
    }

    private void load(int offset, int all) {
        progress.say(formatString(R.string.NekoRemoveLoading, offset, Math.max(offset, all)));
        Members.load(page, chat.id, new TLGen_ChannelParticipantsFilter_channelParticipantsRecent(), offset, (part, error) -> {
            if (progress.stopped) return;
            if (part == null) {
                end(error, true);
                return;
            }
            for (TLRPC.ChannelParticipant p : part.participants) take(p);
            if (part.participants.isEmpty() || offset + part.participants.size() >= part.count) confirm();
            else load(offset + part.participants.size(), part.count);
        });
    }

    private void confirm() {
        progress.hide();
        if (found.isEmpty()) {
            end(getString(R.string.NekoRemoveNobody), true);
            return;
        }
        Ask.confirm(page, PeopleFilter.name(kind), formatString(R.string.NekoRemoveMembersAsk, formatPluralString("Members", found.size()), chat.title), getString(R.string.Delete), true, () -> next(new ArrayList<>(found), 0));
    }

    /** One after the other, each when the server has answered; it refuses a burst. */
    private void next(List<Long> ids, int at) {
        if (progress.stopped || at == ids.size() || errors == MOST_ERRORS) {
            end(formatString(R.string.NekoRemoved, formatPluralString("Members", removed)), errors == MOST_ERRORS);
            return;
        }
        progress.say(formatString(R.string.NekoRemoving, at, ids.size()));
        page.getMessagesController().deleteParticipantFromChat(chat.id, page.getMessagesController().getInputPeer(ids.get(at)), false, false, new Step() {
            @Override
            public void run() {
                removed++;
                errors = 0;
                AndroidUtilities.runOnUIThread(() -> next(ids, at + 1), PAUSE);
            }

            @Override
            void failed() {
                errors++;
                AndroidUtilities.runOnUIThread(() -> next(ids, at + 1), PAUSE);
            }
        });
    }

    private void end(CharSequence text, boolean bad) {
        progress.hide();
        if (page.getParentActivity() == null) return;
        if (bad) BulletinFactory.of(page).createErrorBulletin(text).show();
        else BulletinFactory.of(page).createSimpleBulletin(R.raw.ic_ban, text).show();
    }

    /** Telegram calls run() only after a success. */
    private abstract static class Step implements Runnable {
        abstract void failed();
    }

    public static void failed(Runnable whenDone) {
        if (whenDone instanceof Step) AndroidUtilities.runOnUIThread(((Step) whenDone)::failed);
    }
}
