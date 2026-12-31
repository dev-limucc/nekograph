package org.nekograph.feature.chatmenu;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.SparseBooleanArray;
import android.view.View;
import android.view.ViewGroup;
import android.view.inspector.WindowInspector;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.nekograph.Check;
import org.nekograph.Proof;
import org.nekograph.core.Setting;
import org.nekograph.feature.chatbar.ChatBars;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.drafts.DraftsView;
import org.nekograph.feature.kept.ProtectedTest;
import org.nekograph.feature.lock.ManyLocksTest;
import org.nekograph.feature.profile.FolderTest;
import org.nekograph.feature.voice.CallVoice;
import org.nekograph.feature.voice.CallVoiceButton;
import org.nekograph.feature.voice.Voice;
import org.telegram.SQLite.SQLiteCursor;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.R;
import org.telegram.messenger.SecretChatHelper;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.voip.CallAudioDevice;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.RequestDelegate;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ActionBar.ActionBarPopupWindow;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HintDialogCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.FragmentSearchField;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.LaunchActivity;

import java.io.File;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** The three dots of every kind of chat and what opens from them. The list of made-up chats is there, no request leaves the phone. */
public final class MenuTest {

    private static final long PERSON = 880_000_001L, LONG_NAME = 880_000_002L, ME = 880_000_099L, GROUP = 990_101L, OTHER = 990_102L, SUPER = 990_003L, CHANNEL = 990_004L, OWN_CHANNEL = 990_008L;
    private static final int SECRET = 77_002, DATE = 1_766_600_000, FIRST_ID = 9500;
    private static final int AWAY_MS = 600;

    private MenuTest() {
    }

    public static String run(int account, int part) throws Exception {
        switch (part) {
            case 0:
                return menus(account);
            case 1:
                return leaving(account);
            case 2:
                return clearing(account);
            case 3:
                return silence(account);
            case 4:
                return questions(account);
            case 5:
                return bar(account);
            case 7:
                return story(account);
            default:
                return call();
        }
    }

    /** The entries of ours in each kind of chat, and the order of the official ones. */
    private static String menus(int account) {
        rules(account);
        put(account, group(GROUP, false), true);
        secret(account);
        final Proof proof = new Proof("menu");
        final String own = "ai_bot proxy settings instant_delete bookmark jump voice look favorites chat_stats", secret = "ai_bot proxy settings bookmark jump voice look";
        visit(proof, () -> { }, "chat_id", GROUP, chat -> {
            Check.same("a basic group: our entries", "ai_bot proxy settings instant_delete delete_mine bookmark jump voice look favorites events chat_stats", ours(chat.getHeaderItem()));
            Proof.that(names(chat.getHeaderItem()).contains(getString(R.string.NekoLeaveReturn)), "a basic group can be left with return", names(chat.getHeaderItem()));
        });
        visit(proof, () -> creator(account, SUPER, false), "chat_id", SUPER, chat -> {
            Check.same("a supergroup of others: our entries", "ai_bot proxy settings instant_delete delete_mine clear_local bookmark jump voice look favorites events chat_stats", ours(chat.getHeaderItem()));
            Proof.that(!names(chat.getHeaderItem()).contains(getString(R.string.NekoLeaveReturn)), "a supergroup can not", names(chat.getHeaderItem()));
        });
        visit(proof, () -> creator(account, SUPER, true), "chat_id", SUPER, chat ->
                Check.same("the own supergroup: our entries", "ai_bot proxy settings instant_delete delete_mine bookmark jump voice look favorites events chat_stats", ours(chat.getHeaderItem())));
        visit(proof, () -> { }, "chat_id", CHANNEL, chat ->
                Check.same("a channel of others: our entries", "ai_bot proxy settings instant_delete clear_local bookmark jump favorites chat_stats", ours(chat.getHeaderItem())));
        visit(proof, () -> { }, "chat_id", OWN_CHANNEL, chat -> Check.same("the own channel: our entries", own, ours(chat.getHeaderItem())));
        visit(proof, () -> { }, "user_id", PERSON, chat -> {
            Check.same("a person: our entries", own, ours(chat.getHeaderItem()));
            Check.same("mute is the first row", getString(R.string.Mute), rows(chat.getHeaderItem()).get(0).getTextView().getText());
        });
        visit(proof, () -> HeaderMenu.ITEMS.setting.setText(account, "delete,mute_row"), "user_id", PERSON, chat -> {
            final List<ActionBarMenuSubItem> rows = rows(chat.getHeaderItem());
            Check.same("mute goes where the order puts it", getString(R.string.DeleteChatUser) + ", " + getString(R.string.Mute), rows.get(0).getTextView().getText() + ", " + rows.get(1).getTextView().getText());
        });
        visit(proof, () -> HeaderMenu.ITEMS.setting.setText(account, "-mute,call"), "user_id", PERSON, chat -> {
            Proof.that(!names(chat.getHeaderItem()).contains("|" + getString(R.string.Mute) + "|"), "who has hidden it before does not get it back", names(chat.getHeaderItem()));
            HeaderMenu.ITEMS.setting.setText(account, "");
        });
        visit(proof, () -> { }, "enc_id", SECRET, chat -> {
            Check.same("a secret chat: our entries", secret, ours(chat.getHeaderItem()));
            Proof.that(Check.find(chat.getActionBar(), getString(R.string.NekoExtraMenu)) == null, "and no second button", "it is there");
            Check.same("into a folder goes its person, as from the chat list", "[" + PERSON + "]", FolderTest.into(chat, DialogObject.makeEncryptedDialogId(SECRET)));
        });
        visit(proof, () -> ChatMenu.extra.set(1), "enc_id", SECRET, chat -> {
            ChatMenu.extra.set(2);
            final View button = Check.find(chat.getActionBar(), getString(R.string.NekoExtraMenu));
            Check.same("a secret chat with our own button: the entries are behind it", secret, button instanceof ActionBarMenuItem ? ours((ActionBarMenuItem) button) : "no button");
            Check.same("and not behind the three dots", "", ours(chat.getHeaderItem()));
        });
        visit(proof, () -> {
            ChatMenu.extra.set(1);
            MessagesController.getInstance(account).getUser(PERSON).self = true;
        }, "user_id", PERSON, chat -> {
            ChatMenu.extra.set(2);
            chat.getCurrentUser().self = false;
            Proof.that(!ours(chat.getHeaderItem()).isEmpty(), "Saved Messages has not our button: our entries stay behind the three dots", "they are gone");
        });
        return proof.run();
    }

    private interface Look {
        void at(ChatActivity chat) throws Exception;
    }

    private static void visit(Proof proof, Proof.Step before, String kind, long id, Look look) {
        proof.then(250, () -> {
            before.run();
            open(kind, id);
        }).then(AWAY_MS, () -> look.at(Proof.chat())).then(50, MenuTest::close);
    }

    static void open(String kind, long id) {
        final Bundle args = new Bundle();
        if (kind.equals("enc_id")) args.putInt(kind, (int) id);
        else args.putLong(kind, id);
        LaunchActivity.getLastFragment().presentFragment(new ChatActivity(args), false, true);
    }

    static void close() {
        if (LaunchActivity.getLastFragment() instanceof ChatActivity) LaunchActivity.getLastFragment().finishFragment(false);
    }

    /** Who may leave and come back, and what the list keeps. */
    private static void rules(int account) {
        final SharedPreferences marks = marks();
        final String mark = mark(account);
        final TLGen_Chat_chat group = group(GROUP, false);
        marks.edit().remove(mark).apply();
        rule(account, "in the group", group, true, false);
        group.left = true;
        rule(account, "left the usual way", group, false, true);
        marks.edit().putBoolean(mark, true).apply();
        rule(account, "left with return", group, false, false);
        group.kicked = true;
        rule(account, "removed by an admin", group, false, true);
        group.kicked = false;
        group.left = false;
        rule(account, "in it again", group, true, false);
        Proof.that(!marks.contains(mark), "then the mark is gone", marks.getAll().keySet());
        group.migrated_to = new TLGen_InputChannel_inputChannel();
        rule(account, "became a supergroup", group, false, false);
        rule(account, "a supergroup", MessagesController.getInstance(account).getChat(SUPER), false, false);

        final SendMessagesHelper.SendMessageParams words = SendMessagesHelper.SendMessageParams.of("made up", PERSON);
        Proof.that(!ChatSettings.refuses(account, words), "a message goes into a free chat", "refused");
        ChatSettings.setReadOnly(account, PERSON, true);
        Proof.that(ChatSettings.refuses(account, words), "writing is blocked: a new message is refused", "taken");
        words.quick_reply_shortcut = "hello";
        Proof.that(!ChatSettings.refuses(account, words), "a template is none", "refused");
        words.quick_reply_shortcut = null;
        words.retryMessageObject = new MessageObject(account, message(-PERSON), false, false);
        Proof.that(!ChatSettings.refuses(account, words), "one that waited before the block may go", "refused");
        ChatSettings.setReadOnly(account, PERSON, false);
    }

    private static void rule(int account, String what, TLGen_Chat group, boolean leaves, boolean gone) {
        Check.same(what + ": can be left " + leaves + ", dropped from the list " + gone, leaves + " " + gone, LeaveGroup.canLeave(group) + " " + LeaveGroup.isGone(account, group));
    }

    /** Leaves a basic group, is asked at its bottom, comes back. The answers of the server are made here. */
    private static String leaving(int account) throws Exception {
        final MessagesController mc = MessagesController.getInstance(account);
        put(account, group(GROUP, false), true);
        put(account, group(OTHER, true), false);
        Proof.forget(account, TLMethod_messages_deleteChatUser.class);
        Proof.forget(account, TLMethod_messages_addChatUser.class);
        return new Proof("menu")
                .then(300, () -> open("chat_id", GROUP))
                .then(AWAY_MS, () -> ChatMenu.click(Proof.chat(), 9482))
                .then(AWAY_MS, () -> {
                    Proof.that(Proof.dialog().contains(getString(R.string.NekoLeaveReturnInfo)), "leaving asks first", Proof.dialog());
                    Proof.that(Proof.asked(account, TLMethod_messages_deleteChatUser.class) == null, "nothing is sent before the answer", "sent");
                    Proof.press(AlertDialog.BUTTON_POSITIVE);
                })
                .until(3000, () -> Proof.asked(account, TLMethod_messages_deleteChatUser.class) != null)
                .then(0, () -> {
                    final Map.Entry<Integer, TLMethod_messages_deleteChatUser> asked = Proof.asked(account, TLMethod_messages_deleteChatUser.class);
                    Proof.that(asked != null && asked.getValue().chat_id == GROUP && asked.getValue().user_id instanceof TLGen_InputUser_inputUserSelf && !asked.getValue().revoke_history, "only the leaving itself is asked for", asked);
                    Proof.that(Proof.asked(account, TLMethod_messages_deleteHistory.class) == null, "the history is not deleted", "asked for");
                    if (asked != null) answer(account, asked.getKey(), updates(true));
                })
                .until(3000, () -> mc.getChat(GROUP).left)
                .then(AWAY_MS, () -> {
                    Proof.that(mc.dialogs_dict.get(-GROUP) != null && mc.getAllDialogs().contains(mc.dialogs_dict.get(-GROUP)), "the chat stays in the list", mc.dialogs_dict.get(-GROUP));
                    Check.same("the bar at the bottom", getString(R.string.NekoReturnGroup), bottom().isShown() ? bottom().getContentDescription() : "hidden");
                    Proof.that(!names(Proof.chat().getHeaderItem()).contains(getString(R.string.NekoLeaveReturn)), "who is out can not leave once more", names(Proof.chat().getHeaderItem()));
                    // as after a new start: the list comes from the phone
                    for (long id : new long[]{-GROUP, -OTHER}) {
                        mc.getAllDialogs().remove(mc.dialogs_dict.get(id));
                        mc.dialogs_dict.remove(id);
                    }
                    ((SparseBooleanArray) SaveTest.field(mc, "loadingDialogs")).put(0, false);
                    mc.loadDialogs(0, 0, 100, true);
                })
                .until(5000, () -> mc.dialogs_dict.get(-GROUP) != null)
                .then(300, () -> {
                    Proof.that(mc.dialogs_dict.get(-GROUP) != null, "it is still there when the list is read again", "gone");
                    Proof.that(mc.dialogs_dict.get(-OTHER) == null, "a group that was left the usual way is not", "it is there");
                    bottom().performClick();
                })
                .then(AWAY_MS, () -> {
                    Proof.that(Proof.dialog().contains(getString(R.string.NekoReturnGroupInfo)), "coming back asks first", Proof.dialog());
                    final TLGen_User_user me = new TLGen_User_user();
                    me.id = ME;
                    me.self = true;
                    Proof.put(UserConfig.getInstance(account), "currentUser", me);
                    try {
                        Proof.press(AlertDialog.BUTTON_POSITIVE);
                    } finally {
                        Proof.put(UserConfig.getInstance(account), "currentUser", null);
                    }
                })
                .until(3000, () -> Proof.asked(account, TLMethod_messages_addChatUser.class) != null)
                .then(0, () -> {
                    final Map.Entry<Integer, TLMethod_messages_addChatUser> asked = Proof.asked(account, TLMethod_messages_addChatUser.class);
                    Proof.that(asked != null && asked.getValue().chat_id == GROUP && asked.getValue().user_id instanceof TLGen_InputUser_inputUserSelf, "the user puts themself back in", asked);
                    if (asked == null) return;
                    final TLGen_messages_InvitedUsers back = new TLGen_messages_InvitedUsers();
                    back.updates = updates(false);
                    answer(account, asked.getKey(), back);
                })
                .until(3000, () -> !mc.getChat(GROUP).left)
                .then(AWAY_MS, () -> {
                    Proof.that(!bottom().isShown(), "the text field is there again", bottom().getContentDescription());
                    Proof.that(!marks().contains(mark(account)), "nothing of it is remembered", "the mark is there");
                    close();
                })
                .run();
    }

    private static SharedPreferences marks() {
        return ApplicationLoader.applicationContext.getSharedPreferences("neko_left_groups", Context.MODE_PRIVATE);
    }

    private static String mark(int account) {
        return UserConfig.getInstance(account).getClientUserId() + "_" + GROUP;
    }

    private static View bottom() throws Exception {
        return (View) SaveTest.field(Proof.chat(), "bottomOverlayChatText");
    }

    private static TLGen_Updates_updates updates(boolean left) {
        final TLGen_Updates_updates updates = new TLGen_Updates_updates();
        updates.date = DATE;
        updates.chats.add(group(GROUP, left));
        return updates;
    }

    /** The server has answered: what waited gets it, on the thread on which answers come. */
    private static void answer(int account, int request, TLObject answer) throws Exception {
        final Map<?, ?> waiting = (Map<?, ?>) SaveTest.field(ConnectionsManager.getInstance(account), "requestCallbacks");
        final RequestDelegate asked = SaveTest.caught(waiting.remove(request), RequestDelegate.class);
        Utilities.stageQueue.postRunnable(() -> asked.run(answer, null));
    }

    /** Test group 3 is open with twelve messages, 2 and 8 are the user's own. */
    private static String clearing(int account) {
        final ChatActivity chat = Proof.chat();
        final String[] left = {""};
        creator(account, SUPER, false);
        return new Proof("menu")
                .then(0, () -> stored(account, chat.getDialogId(), left))
                .then(300, () -> {
                    Check.same("before: the messages on the phone", "1 2 3 4 5 6 7 8 9 10 11 12", left[0]);
                    choose(chat, "clear_local");
                })
                .then(AWAY_MS, () -> {
                    Proof.that(Proof.dialog().contains(getString(R.string.NekoClearLocalInfo)), "the question says what is removed and what is not", Proof.dialog());
                    Proof.press(AlertDialog.BUTTON_POSITIVE);
                })
                .then(1000, () -> {
                    stored(account, chat.getDialogId(), left);
                    Proof.that(LaunchActivity.getLastFragment() != chat, "the chat is closed", "it is open");
                    Proof.that(Proof.asked(account, TLMethod_channels_deleteMessages.class) == null && Proof.asked(account, TLMethod_channels_deleteHistory.class) == null, "the server is asked for nothing", "it is asked");
                })
                .then(300, () -> Check.same("after: only the own ones and the first of the chat", "1 2 8", left[0]))
                .run();
    }

    static void stored(int account, long dialog, String[] to) {
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            final StringBuilder all = new StringBuilder();
            try {
                final SQLiteCursor c = storage.getDatabase().queryFinalized("SELECT mid FROM messages_v2 WHERE uid = " + dialog + " ORDER BY mid");
                while (c.next()) all.append(all.length() == 0 ? "" : " ").append(c.intValue(0));
                c.dispose();
            } catch (Exception e) {
                all.append(e);
            }
            to[0] = all.toString();
        });
    }

    /** A chat is open that the user may write to. */
    private static String silence(int account) {
        final ChatActivity chat = Proof.chat();
        final long dialog = chat.getDialogId();
        return new Proof("menu")
                .then(0, () -> {
                    ChatSettings.setReadOnly(account, dialog, true);
                    SendMessagesHelper.getInstance(account).sendMessage(SendMessagesHelper.SendMessageParams.of("made up and refused", dialog));
                })
                .then(AWAY_MS, () -> {
                    Proof.that(waiting(chat).isEmpty(), "writing is blocked: nothing goes out, wherever it is sent from", waiting(chat));
                    Proof.that(Proof.note().contains(getString(R.string.NekoNoWritingBar)), "a note says why", Proof.note());
                    ChatSettings.setReadOnly(account, dialog, false);
                    SendMessagesHelper.getInstance(account).sendMessage(SendMessagesHelper.SendMessageParams.of("made up and sent", dialog));
                })
                .until(3000, () -> !waiting(chat).isEmpty())
                .then(0, () -> {
                    Check.same("allowed again: it goes", "made up and sent|", waiting(chat));
                    // who comments need not be in the group
                    chat.getCurrentChat().left = true;
                    ChatSettings.setReadOnly(account, dialog, true);
                    final Bundle args = new Bundle();
                    args.putLong("chat_id", -dialog);
                    final ChatActivity comments = new ChatActivity(args);
                    comments.setThreadMessages(new ArrayList<>(chat.messages.subList(0, 1)), chat.getCurrentChat(), 1, 1, 1, null);
                    chat.presentFragment(comments);
                })
                .then(1500, () -> {
                    Proof.that(Proof.chat() != chat && blocked(), "the bar stands under a post too", Proof.screen());
                    ChatSettings.askToWrite(Proof.chat());
                })
                .then(AWAY_MS, () -> Proof.press(AlertDialog.BUTTON_POSITIVE))
                .then(AWAY_MS, () -> {
                    Proof.that(Proof.chat() != chat && !blocked() && Proof.chat().getChatActivityEnterView().getVisibility() == View.VISIBLE, "a tap on it and OK: the text field is back", Proof.screen());
                    chat.getCurrentChat().left = false;
                    Proof.chat().finishFragment(false);
                })
                .then(AWAY_MS, () -> {
                    final Theme.OverrideWallpaperInfo info = new Theme.OverrideWallpaperInfo();
                    info.fileName = info.originalFileName = "made-up.jpg";
                    info.intensity = .5f;
                    OwnWallpaper.choose(chat, dialog);
                    OwnWallpaper.keep(new File(ApplicationLoader.getFilesDirFixed(), info.fileName), info, null);
                    Check.same("a photo behind one chat is as bright in the dark as in its preview", 0, OwnWallpaper.of(account, dialog).settings.intensity);
                    OwnWallpaper.remove(account, dialog);
                })
                .run();
    }

    /** An answer to a story goes to the chat of its owner. */
    private static String story(int account) {
        final String none = getString(R.string.StoryReplyDisabled);
        return new Proof("menu")
                .then(0, () -> {
                    ChatSettings.setReadOnly(account, PERSON, true);
                    ProtectedTest.story(account, PERSON, false);
                })
                .then(2500, () -> {
                    Proof.that(Proof.screen().contains(none), "writing is blocked: a story takes no answer", Proof.screen());
                    LaunchActivity.getLastFragment().getOrCreateStoryViewer().close(false);
                    ChatSettings.setReadOnly(account, PERSON, false);
                })
                .then(AWAY_MS, () -> ProtectedTest.story(account, PERSON, false))
                .then(2500, () -> {
                    Proof.that(LaunchActivity.getLastFragment().getOrCreateStoryViewer().isShown() && !Proof.screen().contains(none), "allowed again: it takes one", Proof.screen());
                    LaunchActivity.getLastFragment().getOrCreateStoryViewer().close(false);
                })
                .run();
    }

    private static boolean blocked() throws Exception {
        final ChatActivity page = Proof.chat();
        final View bar = (View) SaveTest.field(page, "bottomOverlayChatText");
        return page.getChatActivityEnterView().getVisibility() != View.VISIBLE && bar.isShown() && getString(R.string.NekoNoWritingBar).contentEquals(String.valueOf(bar.getContentDescription()));
    }

    /** The texts of this chat that wait to be sent. */
    private static String waiting(ChatActivity chat) {
        final StringBuilder all = new StringBuilder();
        for (MessageObject m : chat.messages) if (m.getId() < 0) all.append(m.messageOwner.message).append('|');
        return all.toString();
    }

    /** Any group is open. */
    private static String questions(int account) {
        final ChatActivity chat = Proof.chat();
        return new Proof("menu")
                .then(0, () -> choose(chat, "events"))
                .then(AWAY_MS, () -> {
                    Proof.that(Proof.dialog().contains(getString(R.string.NekoEventsInfo)), "the list of joins and leaves says first what it costs", Proof.dialog());
                    chat.getVisibleDialog().dismiss();
                })
                .then(AWAY_MS, () -> choose(chat, "instant_delete"))
                .then(AWAY_MS, () -> {
                    final String texts = Check.texts(chat.getVisibleDialog().getWindow().getDecorView());
                    final int info = texts.indexOf(getString(R.string.NekoInstantInfo)), tick = texts.indexOf(getString(R.string.NekoInstantFile));
                    Proof.that(info >= 0 && tick > info, "deleting with one tap says what will happen, above the ticks", texts);
                    chat.getVisibleDialog().dismiss();
                    Proof.that(!InstantDelete.isOn(chat), "closing the question turns nothing on", "it is on");
                })
                .then(100, () -> {
                    final DraftsView drafts = new DraftsView(chat, () -> { });
                    final TextView empty = (TextView) SaveTest.field(drafts, "empty");
                    final FragmentSearchField search = (FragmentSearchField) SaveTest.field(drafts, "search");
                    search.editText.setText("nobody has written this");
                    Check.same("draft texts without a hit", getString(R.string.NoResult), empty.getText());
                    search.editText.setText("");
                    Check.same("draft texts without a search", getString(R.string.NekoDraftsEmpty), empty.getText());
                })
                .run();
    }

    /** A chat is open, the bar of recent chats is closed. */
    private static String bar(int account) {
        final ChatActivity chat = Proof.chat();
        final MessagesController mc = MessagesController.getInstance(account);
        final NotificationsController sounds = NotificationsController.getInstance(account);
        final TLGen_User person = mc.getUser(LONG_NAME);
        person.first_name = "Alexandra";
        person.last_name = "Petrovskaya";
        // the newest ones stand where the bar shows them without scrolling
        for (long id : new long[]{LONG_NAME, -SUPER}) mc.dialogs_dict.get(id).last_message_date = (int) (System.currentTimeMillis() / 1000) + 60;
        mc.sortDialogs(null);
        mc.dialogs_dict.get(-SUPER).unread_count = 3;
        return new Proof("menu")
                .then(0, () -> {
                    Check.same("the bar: lowest, highest and usual", "30 200 80", ChatBars.height.min + " " + ChatBars.height.max + " " + ChatBars.height.get());
                    Proof.that(Check.press(chat.getFragmentView(), getString(R.string.NekoBarRecent)), "the round button is there", "not found");
                })
                .then(AWAY_MS, () -> {
                    final HintDialogCell cell = cell(chat, LONG_NAME);
                    Check.same("a long name stands there in full, in two lines", "Alexandra Petrovskaya, 2, 0 cut off", cell == null ? "no cell" : cell.nameTextView.getText() + ", " + cell.nameTextView.getLineCount() + ", " + cell.nameTextView.getLayout().getEllipsisCount(1) + " cut off");
                    Check.same("the number of a chat with sound", Theme.key_chats_unreadCounter, circle(cell(chat, -SUPER)));
                    sounds.setDialogNotificationsSettings(-SUPER, 0, NotificationsController.SETTING_MUTE_FOREVER);
                })
                .then(AWAY_MS, () -> {
                    Check.same("the number of a muted chat is grey", Theme.key_chats_unreadCounterMuted, circle(cell(chat, -SUPER)));
                    sounds.setDialogNotificationsSettings(-SUPER, 0, NotificationsController.SETTING_MUTE_UNMUTE);
                    ManyLocksTest.guard(account, -SUPER, false, true);
                })
                .then(AWAY_MS, () -> hold(chat, -SUPER))
                .then(AWAY_MS, () -> {
                    Proof.that(LaunchActivity.getLastFragment() == chat, "a locked chat that is held does not open", LaunchActivity.getLastFragment());
                    ManyLocksTest.guard(account, -SUPER, false, false);
                })
                .then(AWAY_MS, () -> hold(chat, LONG_NAME))
                .then(AWAY_MS + 400, () -> {
                    Proof.that(chat.getParentLayout().isInPreviewMode(), "any other one that is held opens over this one", LaunchActivity.getLastFragment());
                    chat.getParentLayout().finishPreviewFragment();
                })
                .run();
    }

    private static HintDialogCell cell(View in, long dialog) {
        if (in instanceof HintDialogCell && ((HintDialogCell) in).getDialogId() == dialog) return (HintDialogCell) in;
        for (int i = 0; in instanceof ViewGroup && i < ((ViewGroup) in).getChildCount(); i++) {
            final HintDialogCell found = cell(((ViewGroup) in).getChildAt(i), dialog);
            if (found != null) return found;
        }
        return null;
    }

    static HintDialogCell cell(ChatActivity chat, long dialog) {
        return cell(chat.getFragmentView(), dialog);
    }

    private static Object circle(HintDialogCell cell) throws Exception {
        return cell == null ? "no cell" : SaveTest.field(cell.counterView.counterDrawable, "circleColorKey");
    }

    static void hold(ChatActivity chat, long dialog) throws Exception {
        View row = cell(chat, dialog);
        while (!(row.getParent() instanceof RecyclerListView)) row = (View) row.getParent();
        final RecyclerListView list = (RecyclerListView) row.getParent();
        ((RecyclerListView.OnItemLongClickListener) SaveTest.field(list, "onItemLongClickListener")).onItemClick(row, list.getChildAdapterPosition(row));
    }

    /** The voice changer of calls, as far as it goes without a call. Its sheet stays open for a picture. */
    private static String call() throws Exception {
        final Context context = LaunchActivity.instance;
        final Setting voice = (Setting) SaveTest.field(Voice.CALL, "kind"), forMessages = (Setting) SaveTest.field(Voice.MESSAGE, "kind");
        voice.set(0);
        forMessages.set(0);
        final ActionBarMenuItem menu = new ActionBarMenuItem(context, null, 0, 0);
        final ActionBarMenuSubItem item = CallVoice.item(menu);
        return new Proof("menu")
                .then(0, () -> {
                    final Object device = MessagesController.getInstance(UserConfig.selectedAccount).config.callAudioDevice;
                    final Field value = device.getClass().getDeclaredField("value");
                    value.setAccessible(true);
                    final Object before = value.get(device);
                    value.set(device, CallAudioDevice.NAME_OPENSLES);
                    Check.same("a call takes the recorder with the voice changer, whatever the server wants", CallAudioDevice.MODE_JAVA, CallAudioDevice.getMode(UserConfig.selectedAccount));
                    value.set(device, before);

                    final View noise = new View(context);
                    CallVoice.refresh(item, noise);
                    Check.same("group call: name and state", getString(R.string.NekoVoice) + ", " + getString(R.string.VoipNoiseCancellationDisabled), item.getTextView().getText() + ", " + item.getSubtextView().getText());
                    noise.setVisibility(View.GONE);
                    CallVoice.refresh(item, noise);
                    Check.same("it is there together with the noise suppression", View.GONE, item.getVisibility());

                    final FrameLayout screen = new FrameLayout(context);
                    final View speaker = new View(context), other = new View(context);
                    screen.addView(speaker, new FrameLayout.LayoutParams(dp(56), dp(56)));
                    screen.addView(other, new FrameLayout.LayoutParams(dp(56), dp(56)));
                    final CallVoiceButton button = new CallVoiceButton(screen, new View(context), speaker, other);
                    button.place(40);
                    Check.same("private call: the button in the corner, the others below it", "40 " + (40 + dp(56)) + " " + (40 + 2 * dp(56)), top(button) + " " + top(speaker) + " " + top(other));
                    button.onPreDraw();
                    Check.same("without a call it is not seen", View.INVISIBLE, button.getVisibility());
                    item.performClick();
                })
                .then(AWAY_MS + 200, () -> {
                    final String texts = Check.texts(newest());
                    Proof.that(texts.contains(getString(R.string.NekoVoiceRobot)) && !texts.contains(getString(R.string.NekoVoiceSpeed)), "the sheet of a call: all voices but the speed", texts);
                    final RecyclerListView list = list(newest());
                    list.clickItem(list.getChildAt(1), 1);
                })
                .then(300, () -> {
                    Check.same("what is chosen there counts for calls only", "2 0", voice.get() + " " + forMessages.get());
                    CallVoice.refresh(item, new View(context));
                    Check.same("then the menu says it is on", getString(R.string.VoipNoiseCancellationEnabled), item.getSubtextView().getText());
                    voice.set(0);
                })
                .run();
    }

    private static int top(View view) {
        return ((FrameLayout.LayoutParams) view.getLayoutParams()).topMargin;
    }

    private static View newest() {
        final List<View> windows = WindowInspector.getGlobalWindowViews();
        return windows.get(windows.size() - 1);
    }

    private static RecyclerListView list(View in) {
        if (in instanceof RecyclerListView) return (RecyclerListView) in;
        for (int i = 0; in instanceof ViewGroup && i < ((ViewGroup) in).getChildCount(); i++) {
            final RecyclerListView found = list(((ViewGroup) in).getChildAt(i));
            if (found != null) return found;
        }
        return null;
    }

    static void choose(ChatActivity chat, String key) {
        ChatMenu.click(chat, FIRST_ID + ChatMenu.ITEMS.all().indexOf(ChatMenu.ITEMS.get(key)));
    }

    /** The rows that the menu shows now, from the top. */
    private static List<ActionBarMenuSubItem> rows(ActionBarMenuItem menu) {
        menu.prepareSubMenu();
        final ActionBarPopupWindow.ActionBarPopupWindowLayout all = menu.getPopupLayout();
        final List<ActionBarMenuSubItem> rows = new ArrayList<>();
        for (int i = 0; i < all.getItemsCount(); i++) {
            final View row = all.getItemAt(i);
            if (row instanceof ActionBarMenuSubItem && row.getVisibility() == View.VISIBLE) rows.add((ActionBarMenuSubItem) row);
        }
        return rows;
    }

    static String names(ActionBarMenuItem menu) {
        final StringBuilder names = new StringBuilder("|");
        for (ActionBarMenuSubItem row : rows(menu)) names.append(row.getTextView().getText()).append('|');
        return names.toString();
    }

    /** The keys of our entries among them. */
    private static String ours(ActionBarMenuItem menu) {
        final StringBuilder keys = new StringBuilder();
        for (ActionBarMenuSubItem row : rows(menu)) {
            if (row.getTag() instanceof Integer && ChatMenu.isOurs((Integer) row.getTag())) keys.append(ChatMenu.ITEMS.all().get((Integer) row.getTag() - FIRST_ID).key).append(' ');
        }
        return keys.toString().trim();
    }

    private static void creator(int account, long id, boolean on) {
        MessagesController.getInstance(account).getChat(id).creator = on;
    }

    static TLGen_Chat_chat group(long id, boolean left) {
        final TLGen_Chat_chat group = new TLGen_Chat_chat();
        group.id = id;
        group.title = "Small group " + id % 100;
        group.photo = new TLRPC.TL_chatPhotoEmpty();
        group.participants_count = 3;
        group.date = DATE;
        group.version = 1;
        group.left = left;
        return group;
    }

    private static TLRPC.TL_message message(long dialog) {
        final TLRPC.TL_message m = new TLRPC.TL_message();
        m.id = 1;
        m.date = DATE;
        m.dialog_id = dialog;
        m.from_id = new TLGen_Peer_peerUser();
        m.from_id.user_id = PERSON;
        m.peer_id = dialog > 0 ? new TLGen_Peer_peerUser() : new TLGen_Peer_peerChat();
        m.peer_id.user_id = Math.max(0, dialog);
        m.peer_id.chat_id = Math.max(0, -dialog);
        m.flags |= 256;
        m.message = "The first one";
        m.media = new TLRPC.TL_messageMediaEmpty();
        return m;
    }

    /** A basic group with one message on the phone, and in the list as well if wanted. */
    private static void put(int account, TLGen_Chat group, boolean listed) {
        final MessagesController mc = MessagesController.getInstance(account);
        final long id = -group.id;
        final TLGen_Dialog_dialog dialog = new TLGen_Dialog_dialog();
        dialog.id = id;
        dialog.peer = new TLGen_Peer_peerChat();
        dialog.peer.chat_id = group.id;
        dialog.top_message = dialog.read_inbox_max_id = dialog.read_outbox_max_id = 1;
        dialog.last_message_date = DATE;
        dialog.notify_settings = new TLGen_PeerNotifySettings_peerNotifySettings();
        final TLGen_messages_Dialogs_dialogs all = new TLGen_messages_Dialogs_dialogs();
        all.dialogs.add(dialog);
        all.messages.add(message(id));
        all.chats.add(group);
        MessagesStorage.getInstance(account).putDialogs(all, 0);
        if (!listed) return;
        mc.putChat(group, false);
        mc.dialogMessage.put(id, new ArrayList<>(Arrays.asList(new MessageObject(account, message(id), false, false))));
        mc.getAllDialogs().remove(mc.dialogs_dict.get(id));
        mc.dialogs_dict.put(id, dialog);
        mc.getAllDialogs().add(dialog);
        mc.sortDialogs(null);
    }

    static void secret(int account) {
        final TLRPC.TL_encryptedChat chat = new TLRPC.TL_encryptedChat();
        chat.id = SECRET;
        chat.access_hash = 1;
        chat.date = DATE;
        chat.admin_id = chat.user_id = PERSON;
        chat.layer = SecretChatHelper.CURRENT_SECRET_CHAT_LAYER;
        chat.auth_key = new byte[256];
        new Random(SECRET).nextBytes(chat.auth_key);
        MessagesController.getInstance(account).putEncryptedChat(chat, false);
    }
}
