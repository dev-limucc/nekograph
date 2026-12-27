package org.nekograph.feature.select;

import static org.telegram.messenger.LocaleController.formatPluralString;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;

import org.nekograph.design.Ask;
import org.nekograph.design.TextPrompt;
import org.nekograph.feature.lock.LockSettings;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ChatRightsEditActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.URLSpanUserMention;
import org.telegram.ui.ContactsActivity;
import org.telegram.ui.DialogsActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** What can be done with several people at once. {@code done} runs only when the user went through with it. */
public final class PeopleActions {

    private PeopleActions() {
    }

    /** "Ann" or "5 members". */
    private static String names(List<TLRPC.User> users) {
        return users.size() == 1 ? UserObject.getUserName(users.get(0)) : formatPluralString("Members", users.size());
    }

    public static void addToChat(BaseFragment page, ArrayList<TLRPC.User> users, Runnable done) {
        if (users.isEmpty()) return;
        pickChat(page, (dialogs, chat) -> Ask.confirm(dialogs, getString(R.string.NekoAddToChat), formatString(R.string.NekoAddToChatAsk, names(users), chat.title), getString(R.string.Add), false, () -> {
            dialogs.finishFragment();
            done.run();
            page.getMessagesController().addUsersToChat(chat, page, users, 0, null, null, null);
        }));
    }

    /** Telegram's page with the rights opens for the picked chat. */
    public static void addToEditors(BaseFragment page, TLRPC.User user) {
        pickChat(page, (dialogs, chat) -> {
            if (!ChatObject.canAddAdmins(chat)) {
                BulletinFactory.of(dialogs).createErrorBulletin(getString(R.string.NekoNoEditorRight)).show();
                return;
            }
            page.getMessagesController().checkIsInChat(false, chat, user, (member, rights, rank) -> AndroidUtilities.runOnUIThread(() ->
                    dialogs.presentFragment(new ChatRightsEditActivity(user.id, chat.id, rights, null, null, rank, ChatRightsEditActivity.TYPE_ADMIN, true, !member, null), true)));
        });
    }

    public static void pickContact(BaseFragment page, Consumer<TLRPC.User> picked) {
        final Bundle args = new Bundle();
        for (String yes : new String[]{"onlyUsers", "destroyAfterSelect", "returnAsResult", "disableSections"}) args.putBoolean(yes, true);
        for (String no : new String[]{"allowUsernameSearch", "allowBots", "allowSelf"}) args.putBoolean(no, false);
        final ContactsActivity contacts = new ContactsActivity(args);
        contacts.setDelegate((user, param, list) -> picked.accept(user));
        page.presentFragment(contacts);
    }

    private static void pickChat(BaseFragment page, BiConsumer<DialogsActivity, TLRPC.Chat> picked) {
        final Bundle args = new Bundle();
        args.putBoolean("onlySelect", true);
        args.putBoolean("checkCanWrite", false);
        // after "Cancel" another chat can be picked
        args.putBoolean("resetDelegate", false);
        args.putInt("dialogsType", DialogsActivity.DIALOGS_TYPE_ADD_USERS_TO);
        final DialogsActivity chooser = new DialogsActivity(args);
        chooser.setDelegate((dialogs, ids, message, param, notify, date, repeat, topics) -> {
            final TLRPC.Chat chat = ids.isEmpty() ? null : page.getMessagesController().getChat(-ids.get(0).dialogId);
            if (chat != null) picked.accept(dialogs, chat);
            return true;
        });
        page.presentFragment(chooser);
    }

    public static void share(BaseFragment page, ArrayList<TLRPC.User> users, Runnable done) {
        if (users.isEmpty()) return;
        final Bundle args = new Bundle();
        args.putString("selectAlertString", getString(R.string.SendContactToText));
        args.putString("selectAlertStringGroup", getString(R.string.SendContactToGroupText));
        send(page, args, done, (dialog, notify, date, repeat) -> {
            for (TLRPC.User user : users) page.getSendMessagesHelper().sendMessage(SendMessagesHelper.SendMessageParams.of(user, dialog, null, null, null, null, notify, date, repeat));
        });
    }

    /** Works only for the account it was made with. */
    public static String mentionId(TLRPC.User user) {
        return Long.toHexString(user.id) + "_" + Long.toHexString(user.access_hash);
    }

    /** Asks for the name to show and sends it as a mention. */
    public static void shareMention(BaseFragment page, TLRPC.User user) {
        TextPrompt.show(page, getString(R.string.NekoMentionName), UserObject.getUserName(user), R.string.OK, TextPrompt.NAME, name -> {
            if (name.isEmpty()) return false;
            final SpannableString text = new SpannableString(name);
            text.setSpan(new URLSpanUserMention(String.valueOf(user.id), 3), 0, name.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            send(page, new Bundle(), () -> { }, (dialog, notify, date, repeat) -> page.getSendMessagesHelper().sendMessage(SendMessagesHelper.SendMessageParams.of(name, dialog, null, null, null, true,
                    page.getMediaDataController().getEntities(new CharSequence[]{text}, true), null, null, notify, date, repeat, null, false)));
            return true;
        });
    }

    private interface Sender {
        void send(long dialog, boolean notify, int date, int repeat);
    }

    private static void send(BaseFragment page, Bundle args, Runnable done, Sender sender) {
        args.putBoolean("onlySelect", true);
        args.putInt("dialogsType", DialogsActivity.DIALOGS_TYPE_FORWARD);
        final DialogsActivity chooser = new DialogsActivity(args);
        chooser.setDelegate((dialogs, ids, message, param, notify, date, repeat, topics) -> {
            dialogs.finishFragment();
            done.run();
            for (MessagesStorage.TopicKey key : ids) {
                sender.send(key.dialogId, notify, date, repeat);
                if (!TextUtils.isEmpty(message)) SendMessagesHelper.prepareSendingText(page.getAccountInstance(), message, key.dialogId, notify, date, repeat, 0);
            }
            return true;
        });
        page.presentFragment(chooser);
    }

    /** What the icon would do with these people: hide them or bring them back. */
    static void showHide(ActionBarMenuItem icon, int account, List<Long> people) {
        final boolean hides = LockSettings.hides(account, people);
        icon.setIcon(hides ? R.drawable.neko_hide : R.drawable.neko_eye);
        icon.setContentDescription(getString(hides ? R.string.Hide : R.string.Unhide));
    }

    /** Blocks them; when all are blocked already it lets them go. */
    public static void block(BaseFragment page, ArrayList<TLRPC.User> users, Runnable done) {
        if (users.isEmpty()) return;
        final MessagesController controller = page.getMessagesController();
        final boolean unblock = allBlocked(page, users);
        final String button = getString(unblock ? R.string.Unblock : R.string.BlockContact);
        Ask.confirm(page, button, formatString(unblock ? R.string.NekoUnblockPeopleAsk : R.string.AreYouSureBlockContact2, names(users)), button, !unblock, () -> {
            done.run();
            for (TLRPC.User user : users) {
                if (unblock) controller.unblockPeer(user.id);
                else if (controller.blockePeers.indexOfKey(user.id) < 0) controller.blockPeer(user.id);
            }
        });
    }

    static boolean allBlocked(BaseFragment page, List<TLRPC.User> users) {
        for (TLRPC.User user : users) if (page.getMessagesController().blockePeers.indexOfKey(user.id) < 0) return false;
        return !users.isEmpty();
    }
}
