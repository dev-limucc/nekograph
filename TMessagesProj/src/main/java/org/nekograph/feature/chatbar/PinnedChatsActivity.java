package org.nekograph.feature.chatbar;

import static org.telegram.messenger.LocaleController.getString;

import android.os.Bundle;
import android.view.View;

import org.nekograph.core.ChatKind;
import org.nekograph.design.ManageCell;
import org.nekograph.design.ManagePage;
import org.nekograph.feature.lock.LockLists;
import org.nekograph.feature.select.ChatPickActivity;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;

import java.util.ArrayList;
import java.util.List;

/** The chats that always stand first in the bar of recent chats. */
public final class PinnedChatsActivity extends ManagePage<Long> {

    private ArrayList<Long> chats;

    @Override
    public boolean onFragmentCreate() {
        ChatBars.loadPinned(currentAccount, this::refresh);
        return super.onFragmentCreate();
    }

    @Override
    protected List<Long> rows() {
        if (chats == null) chats = LockLists.shown(currentAccount, ChatBars.pinned(currentAccount), Long::longValue);
        return chats;
    }

    @Override
    protected CharSequence pageTitle() {
        return getString(R.string.NekoPinnedChats);
    }

    @Override
    protected int infoText() {
        return R.string.NekoPinnedChatsInfo;
    }

    @Override
    protected int emptyText() {
        return R.string.NekoListEmpty;
    }

    @Override
    protected void bind(ManageCell cell, Long id, boolean divider) {
        final int kind = ChatKind.of(currentAccount, id);
        cell.setChat(currentAccount, id, kind == 0 ? "" : getString(ChatKind.nameOf(kind)), true, divider);
    }

    @Override
    protected void onTap(Long id) {
        final Bundle args = new Bundle();
        args.putLong(DialogObject.isUserDialog(id) ? "user_id" : "chat_id", Math.abs(id));
        presentFragment(new ChatActivity(args));
    }

    @Override
    protected void onBin(Long id) {
        chats.remove(id);
        saveOrder();
        refresh();
    }

    @Override
    protected void onAdd(View anchor) {
        if (chats.size() >= ChatBars.MAX_PINNED) {
            BulletinFactory.of(this).createErrorBulletin(getString(R.string.NekoPinnedChatsFull)).show();
            return;
        }
        final List<Long> free = new ArrayList<>();
        for (TLRPC.Dialog d : getMessagesController().getAllDialogs()) {
            if (!(d instanceof TLRPC.TL_dialogFolder) && !DialogObject.isEncryptedDialog(d.id) && !chats.contains(d.id)) free.add(d.id);
        }
        presentFragment(new ChatPickActivity(getString(R.string.NekoPinnedChats), free, picked -> {
            chats.addAll(0, picked);
            if (chats.size() > ChatBars.MAX_PINNED) chats.subList(ChatBars.MAX_PINNED, chats.size()).clear();
            saveOrder();
            refresh();
        }));
    }

    @Override
    protected void saveOrder() {
        ChatBars.savePinned(currentAccount, LockLists.withUnseen(currentAccount, chats, ChatBars.pinned(currentAccount), Long::longValue));
    }
}
