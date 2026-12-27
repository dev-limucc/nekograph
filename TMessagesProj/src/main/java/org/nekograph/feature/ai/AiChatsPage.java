package org.nekograph.feature.ai;

import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.design.Ask;
import org.nekograph.design.ManageCell;
import org.nekograph.design.ManagePage;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** The earlier AI chats. */
final class AiChatsPage extends ManagePage<AiChats.Chat> {

    private final List<AiChats.Chat> chats = new ArrayList<>();
    private final Consumer<AiChats.Chat> open;

    AiChatsPage(Consumer<AiChats.Chat> open) {
        this.open = open;
    }

    @Override
    public boolean onFragmentCreate() {
        AiChats.list(currentAccount, all -> {
            chats.addAll(all);
            refresh();
        });
        return super.onFragmentCreate();
    }

    @Override
    protected CharSequence pageTitle() {
        return getString(R.string.NekoAiChats);
    }

    @Override
    protected int emptyText() {
        return R.string.NekoAiChatsEmpty;
    }

    @Override
    protected List<AiChats.Chat> rows() {
        return chats;
    }

    @Override
    protected void bind(ManageCell cell, AiChats.Chat chat, boolean divider) {
        cell.set(R.drawable.neko_ai_tools, chat.title, LocaleController.formatDateTime(chat.date, true), 0, null, true, divider);
        cell.setGear(false);
    }

    @Override
    protected void onTap(AiChats.Chat chat) {
        finishFragment();
        open.accept(chat);
    }

    @Override
    protected void onBin(AiChats.Chat chat) {
        Ask.confirm(this, chat.title, getString(R.string.NekoAiDeleteChatAsk), getString(R.string.Delete), true, () -> {
            AiChats.delete(chat);
            chats.remove(chat);
            refresh();
        });
    }

    @Override
    protected boolean canAdd() {
        return false;
    }

    @Override
    protected boolean canSort() {
        return false;
    }

    @Override
    protected void saveOrder() {
    }
}
