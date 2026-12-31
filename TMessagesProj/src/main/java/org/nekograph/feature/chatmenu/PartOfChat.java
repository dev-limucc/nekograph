package org.nekograph.feature.chatmenu;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.widget.FrameLayout;

import org.nekograph.core.Peers;
import org.nekograph.core.ServerMessages;
import org.nekograph.design.ChatFace;
import org.nekograph.feature.multichat.MultiChatPage;
import org.nekograph.feature.select.MessageActions;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.Components.ChatActivityTopPanelLayout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** What one member wrote in a group, or only the joins, leaves and other events. */
public final class PartOfChat extends MultiChatPage {

    private static final int PAGE = 100, ENOUGH = 20;

    private final long dialog, member;
    private final List<MessageObject> page = new ArrayList<>();
    /** The group, then the chat that it was before it became a supergroup. */
    private long half;
    private int before;
    private boolean more = true;

    /** member 0: only events. */
    public PartOfChat(long dialog, long member) {
        this.dialog = dialog;
        this.member = member;
        half = dialog;
    }

    @Override
    protected void whenReady(Runnable action) {
        ask(new ArrayList<>(), action);
    }

    private void ask(List<TLRPC.Message> found, Runnable action) {
        ServerMessages.load(currentAccount, half, member == 0 ? ServerMessages.all(currentAccount, half, before, PAGE) : ServerMessages.ofMember(currentAccount, half, member, new TLGen_MessagesFilter_inputMessagesFilterEmpty(), before, PAGE), got -> {
            if (isFinishing()) return;
            for (TLRPC.Message m : got) if (member != 0 || m instanceof TLRPC.TL_messageService) found.add(m);
            more = !got.isEmpty() && got.get(got.size() - 1).id > 1;
            if (more) {
                before = got.get(got.size() - 1).id;
            } else if (half == dialog && Peers.older(currentAccount, dialog) != 0) {
                half = Peers.older(currentAccount, dialog);
                before = 0;
                more = true;
            }
            if (more && found.size() < ENOUGH) ask(found, action);
            else show(found, action);
        });
    }

    private void show(List<TLRPC.Message> found, Runnable action) {
        Peers.load(currentAccount, Collections.emptyList(), found, () -> {
            page.clear();
            for (TLRPC.Message m : found) page.add(new MessageObject(currentAccount, m, false, true));
            action.run();
        });
    }

    @Override
    protected boolean hasMore() {
        return more;
    }

    @Override
    protected List<MessageObject> pageMessages() {
        return page;
    }

    @Override
    protected int pageDate(int index, MessageObject message) {
        return message.messageOwner.date;
    }

    @Override
    protected MultiChatPage again() {
        return new PartOfChat(dialog, member);
    }

    @Override
    protected CharSequence pageTitle() {
        return member == 0 ? getString(R.string.NekoEvents) : ChatFace.name(currentAccount, member);
    }

    @Override
    public CharSequence pageNote() {
        return ChatFace.name(currentAccount, dialog);
    }

    @Override
    protected void onPageCreated(Context context, ChatActivityTopPanelLayout top) {
        setAvatar(R.drawable.msg_groups);
    }

    @Override
    protected void onEmptyViewCreated(FrameLayout container) {
        addEmptyText(container, R.string.NoMessages);
    }

    @Override
    protected boolean canDelete() {
        final TLGen_Chat chat = getMessagesController().getChat(-dialog);
        return !ChatObject.isChannel(chat) || member == getUserConfig().getClientUserId() || ChatObject.canUserDoAdminAction(chat, ChatObject.ACTION_DELETE_MESSAGES);
    }

    @Override
    protected void delete(List<MessageObject> shown) {
        MessageActions.delete(this, originals(shown), this::clearSelectionMode);
    }

    @Override
    protected boolean isLive() {
        return true;
    }
}
