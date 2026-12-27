package org.nekograph.feature.people;

import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.design.Choices;
import org.nekograph.feature.general.StatusDot;
import org.nekograph.feature.select.ChatPickActivity;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Who a privacy rule is for: from the contacts and groups on Telegram's page, or from the private chats, where people stand who are no contacts. */
public final class RulePeople {

    private RulePeople() {
    }

    /** @param taken who is in the rule already; done gets them together with the new ones */
    public static void ask(BaseFragment page, BaseFragment contacts, List<Long> taken, Consumer<ArrayList<Long>> done) {
        new Choices()
                .add(R.drawable.msg_addcontact, getString(R.string.NekoRuleContacts), () -> page.presentFragment(contacts))
                .add(R.drawable.msg_msgbubble3, getString(R.string.NekoRuleChats), () -> page.presentFragment(new ChatPickActivity(getString(R.string.NekoRuleChats), others(page, taken), picked -> {
                    final ArrayList<Long> all = new ArrayList<>(taken);
                    all.addAll(picked);
                    done.accept(all);
                })))
                .sheet(page);
    }

    private static List<Long> others(BaseFragment page, List<Long> taken) {
        final List<Long> people = new ArrayList<>();
        for (TLRPC.Dialog chat : page.getMessagesController().getAllDialogs()) {
            if (!taken.contains(chat.id) && StatusDot.isPerson(page.getMessagesController().getUser(chat.id))) people.add(chat.id);
        }
        return people;
    }
}
