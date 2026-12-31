package org.nekograph.feature.chatmenu;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.view.View;
import android.view.ViewGroup;

import org.nekograph.Check;
import org.nekograph.Proof;
import org.nekograph.TestReceiver;
import org.nekograph.feature.chatbar.ChatBars;
import org.nekograph.feature.chatbar.PinnedChatsActivity;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.message.ChatHabits;
import org.nekograph.feature.message.ChatLook;
import org.nekograph.feature.message.MediaHabits;
import org.nekograph.feature.select.MessageActions;
import org.nekograph.feature.tabs.LocalTab;
import org.nekograph.feature.viewer.ViewedGif;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DownloadController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_keyboard;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ChatActionCell;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.Cells.HintDialogCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.ChatPullingDownDrawable;
import org.telegram.ui.Components.ChatActivityEnterView;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.LaunchActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;

/** The page of a chat around its messages. The list of made-up chats is there, no request leaves the phone. */
public final class ChatPageTest {

    private static final long PERSON = 880_000_001L, MEMBER = 880_000_002L, FAR = 880_000_501L, FARTHER = 880_000_502L, OLD = 990_101L, SUPER = 990_003L, MINE = 990_007L, CHANNEL = 990_004L;
    private static final String SMALL = "From the small group";
    private static final int SECRET = 77_002, DATE = 1_766_600_000, AWAY_MS = 600;

    private ChatPageTest() {
    }

    public static String run(int account, int part) throws Exception {
        switch (part) {
            case 0:
                return upgraded(account);
            case 1:
                return bars(account);
            case 2:
                return bottom(account);
            case 3:
                return wallpapers(account);
            default:
                return dates(account);
        }
    }

    /** Test group 3 is open with twelve messages of others. It was a basic group before. */
    private static String upgraded(int account) throws Exception {
        final ChatActivity chat = Proof.chat();
        final MessagesController mc = MessagesController.getInstance(account);
        final MessageObject before = new MessageObject(account, message(account, 4, -OLD, "From before"), false, false), after = new MessageObject(account, message(account, 5, -SUPER, "From after"), false, false);
        final String[] left = {""};
        mc.getChat(SUPER).creator = false;
        mc.putChat(MenuTest.group(OLD, false), false);
        Proof.put(chat, "mergeDialogId", -OLD);
        Proof.forget(account, TLMethod_messages_search.class);
        Proof.forget(account, TLMethod_channels_deleteMessages.class);
        return new Proof("chatpage")
                .then(0, () -> MenuTest.choose(chat, "delete_mine"))
                .then(AWAY_MS, () -> Proof.press(AlertDialog.BUTTON_POSITIVE))
                .until(3000, () -> search(account) != null)
                .then(0, () -> {
                    Check.same("own messages: first those of the group as it is now", SUPER, search(account).peer.channel_id);
                    final TLRPC.TL_messageService joined = new TLRPC.TL_messageService();
                    joined.id = 2;
                    joined.out = true;
                    joined.action = new TLGen_MessageAction_messageActionChatJoinedByLink();
                    Proof.answer(account, TLMethod_messages_search.class, found(own(message(account, 8, -SUPER, "Mine")), joined));
                })
                .until(3000, () -> Proof.asked(account, TLMethod_channels_deleteMessages.class) != null)
                .then(0, () -> Check.same("the note that I joined is left out, with it the server refuses them all", "[8]", Proof.asked(account, TLMethod_channels_deleteMessages.class).getValue().id))
                .until(3000, () -> search(account) != null)
                .then(0, () -> Proof.answer(account, TLMethod_messages_search.class, found()))
                .until(3000, () -> search(account) != null)
                .then(0, () -> {
                    Check.same("then those from before the group was upgraded", OLD, search(account) == null ? "not asked for" : search(account).peer.chat_id);
                    if (search(account) != null) Proof.refuse(account, TLMethod_messages_search.class, 400, "CHAT_ID_INVALID");
                })
                .then(AWAY_MS, () -> {
                    Proof.that(Proof.note().contains(formatString(R.string.NekoMineDone, 1)), "who was not in that one gets no error, the note counts what is gone", Proof.note());
                    Proof.forget(account, TLMethod_messages_getHistory.class);
                    Jump.first(chat);
                })
                .until(3000, () -> history(account, 1) != null)
                .then(0, () -> {
                    Check.same("the first message is looked for where the group began", OLD + " -1", history(account, 1) == null ? "not asked for" : history(account, 1).peer.chat_id + " " + history(account, 1).add_offset);
                    if (history(account, 1) != null) Proof.answer(account, TLMethod_messages_getHistory.class, found());
                })
                .then(AWAY_MS, () -> {
                    final TLGen_ChatFull_channelFull info = new TLGen_ChatFull_channelFull();
                    info.id = SUPER;
                    info.migrated_from_chat_id = OLD;
                    mc.putChatFull(info);
                    Proof.forget(account, TLMethod_messages_getHistory.class);
                    ChatExport.ask(chat, -SUPER);
                })
                .then(AWAY_MS, () -> Proof.press(AlertDialog.BUTTON_POSITIVE))
                .until(3000, () -> history(account, 100) != null)
                .then(0, () -> {
                    Check.same("saving the chat begins with what the group was before", OLD, history(account, 100).peer.chat_id);
                    Proof.refuse(account, TLMethod_messages_getHistory.class, 400, "CHAT_ID_INVALID");
                })
                .until(3000, () -> history(account, 100) != null)
                .then(0, () -> {
                    Check.same("who may not read that still gets the rest", SUPER, history(account, 100) == null ? "not asked for" : history(account, 100).peer.channel_id);
                    if (history(account, 100) != null) Proof.refuse(account, TLMethod_messages_getHistory.class, 400, "CHAT_ID_INVALID");
                })
                .then(AWAY_MS, () -> {
                    Proof.that(Proof.note().contains(getString(R.string.NekoExportFailed)), "when that is refused too, it says so", Proof.note());
                    Bookmarks.toggle(chat, before);
                    Bookmarks.open(chat);
                    Proof.that(Bookmarks.has(before) && !Proof.note().contains(getString(R.string.NekoBookmarkNone)), "a bookmark from before the upgrade is found", Proof.note());
                    Bookmarks.toggle(chat, after);
                    Proof.that(Bookmarks.has(after) && !Bookmarks.has(before), "the next bookmark takes its place", Bookmarks.has(after) + " " + Bookmarks.has(before));
                    Bookmarks.toggle(chat, after);
                    final TLRPC.TL_message answer = message(account, 6, -SUPER, "Answer");
                    answer.reply_to = new TLRPC.TL_messageReplyHeader();
                    answer.reply_to.reply_to_msg_id = 4;
                    answer.reply_to.reply_to_peer_id = mc.getPeer(-OLD);
                    final StringBuilder saved = new StringBuilder();
                    new ChatHtml(account, saved, "").add(answer);
                    Proof.that(saved.indexOf("\"#o4\"") > 0, "in the saved page an answer to a message from before the upgrade leads there", saved);
                    Proof.forget(account, TLMethod_messages_search.class);
                    Proof.show(new PartOfChat(-SUPER, PERSON));
                })
                .until(3000, () -> search(account) != null)
                .then(0, () -> {
                    Check.same("what a member wrote: first in the group as it is now", SUPER, search(account).peer.channel_id);
                    Proof.answer(account, TLMethod_messages_search.class, found());
                })
                .until(3000, () -> search(account) != null)
                .then(0, () -> {
                    Check.same("then in what it was before", OLD, search(account) == null ? "not asked for" : search(account).peer.chat_id);
                    if (search(account) != null) Proof.answer(account, TLMethod_messages_search.class, found(message(account, 1, -OLD, SMALL)));
                })
                .until(3000, () -> small() != null)
                .then(0, () -> {
                    Proof.that(small() != null, "and it is on the page", Proof.screen());
                    LaunchActivity.getLastFragment().finishFragment(false);
                    MessagesStorage.getInstance(account).putMessages(found(message(account, 5, -OLD, "After it"), message(account, 4, -OLD, SMALL), message(account, 3, -OLD, "Before it")), -OLD, -1, 0, false, 0, 0);
                })
                .then(AWAY_MS, () -> {
                    // the old part is not known yet: without its number it is never loaded
                    mc.getChatFull(SUPER).migrated_from_chat_id = 0;
                    mc.getChat(OLD).migrated_to = new TLGen_InputChannel_inputChannel();
                    mc.getChat(OLD).migrated_to.channel_id = SUPER;
                    MessageActions.goTo(chat, -OLD, 4);
                })
                .until(5000, () -> small() != null)
                .then(0, () -> {
                    Check.same("going to a message of the small group opens the group as it is now", -SUPER, Proof.chat().getDialogId());
                    Proof.that(Proof.chat() != chat && small() != null, "and goes to that message, not to the one with its number there", Proof.screen());
                    ChatSettings.setDownloads(account, -SUPER, 1 << 4);
                    Check.same("what loads by itself in the group does so in what it was before", true, ChatSettings.downloads(account, before));
                    ChatSettings.setDownloads(account, -SUPER, 0);
                    Proof.chat().finishFragment(false);
                })
                .then(AWAY_MS, () -> MenuTest.choose(chat, "clear_local"))
                .then(AWAY_MS, () -> {
                    MenuTest.stored(account, -OLD, left);
                    Proof.press(AlertDialog.BUTTON_POSITIVE);
                })
                .then(1000, () -> {
                    Check.same("the messages from before the upgrade are on the phone", "3 4 5", left[0]);
                    MenuTest.stored(account, -OLD, left);
                })
                .then(300, () -> Check.same("clearing the messages on this phone takes them too", "", left[0]))
                .run();
    }

    /** The bubble from the small group on the page in front. */
    private static View small() {
        return Proof.find(LaunchActivity.getLastFragment().getFragmentView(), v -> v instanceof ChatMessageCell && ((ChatMessageCell) v).getMessageObject() != null && SMALL.contentEquals(((ChatMessageCell) v).getMessageObject().messageText));
    }

    private static TLMethod_messages_search search(int account) throws Exception {
        final var asked = Proof.asked(account, TLMethod_messages_search.class);
        return asked == null ? null : asked.getValue();
    }

    /** The newest one with this limit: the chat itself asks for other numbers. */
    private static TLMethod_messages_getHistory history(int account, int limit) throws Exception {
        final var asked = Proof.asked(account, TLMethod_messages_getHistory.class);
        return asked == null || asked.getValue().limit != limit ? null : asked.getValue();
    }

    private static TLGen_messages_Messages_messages found(TLRPC.Message... messages) {
        final TLGen_messages_Messages_messages found = new TLGen_messages_Messages_messages();
        Collections.addAll(found.messages, messages);
        return found;
    }

    private static TLRPC.TL_message own(TLRPC.TL_message m) {
        m.out = true;
        return m;
    }

    private static TLRPC.TL_message message(int account, int id, long dialog, String text) {
        final TLRPC.TL_message m = new TLRPC.TL_message();
        m.id = id;
        m.date = DATE;
        m.dialog_id = dialog;
        m.peer_id = MessagesController.getInstance(account).getPeer(dialog);
        m.from_id = new TLGen_Peer_peerUser();
        m.from_id.user_id = PERSON;
        m.flags |= 256;
        m.message = text;
        m.media = new TLRPC.TL_messageMediaEmpty();
        return m;
    }

    /** Who is pinned but not in memory, who is tapped while the list moves on, who is held where nobody may write. */
    private static String bars(int account) {
        final MessagesController mc = MessagesController.getInstance(account);
        final ChatActivity[] chat = {null};
        MessagesStorage.getInstance(account).putUsersAndChats(new ArrayList<>(Arrays.asList(person(FAR, "Faraway"), person(FARTHER, "Farther"))), null, true, true);
        return new Proof("chatpage")
                .then(300, () -> {
                    mc.getChat(MINE).creator = true;
                    ChatBars.pinned.setText(account, "" + FAR);
                    Proof.that(mc.getUser(FAR) == null, "a pinned person is only in the database, as after a start", mc.getUser(FAR));
                    MenuTest.open("chat_id", MINE);
                })
                .then(AWAY_MS, () -> {
                    chat[0] = Proof.chat();
                    Check.press(chat[0].getFragmentView(), getString(R.string.NekoBarRecent));
                })
                .then(AWAY_MS, () -> {
                    final HintDialogCell cell = MenuTest.cell(chat[0], FAR);
                    Check.same("the bar has the name", "Faraway", cell == null ? "no cell" : cell.nameTextView.getText());
                    final View row = row(chat[0], PERSON);
                    ((RecyclerListView.OnItemClickListener) SaveTest.field(row.getParent(), "onItemClickListener")).onItemClick(row, 500);
                })
                .then(AWAY_MS, () -> {
                    Check.same("a tap opens the chat under the finger, whatever has become of its place", PERSON, Proof.chat().getDialogId());
                    Proof.chat().finishFragment(false);
                })
                .then(AWAY_MS, () -> {
                    if (!Check.press(chat[0].getFragmentView(), getString(R.string.NekoBarRecent))) Check.say("FAIL the bar does not close");
                    ChatSettings.setReadOnly(account, -MINE, true);
                    chat[0].updateBottomOverlay();
                    Proof.put(SaveTest.field(chat[0], "nekoBars"), "loadedMembers", new ArrayList<>(Collections.singletonList(MEMBER)));
                })
                .then(AWAY_MS, () -> Check.press(chat[0].getFragmentView(), getString(R.string.NekoBarMembers)))
                .then(AWAY_MS, () -> {
                    MenuTest.hold(chat[0], MEMBER);
                    Check.same("writing is blocked: holding a member writes nothing", 0, written(chat[0]));
                    ChatSettings.setReadOnly(account, -MINE, false);
                    chat[0].updateBottomOverlay();
                })
                .then(AWAY_MS, () -> {
                    MenuTest.hold(chat[0], MEMBER);
                    Proof.that(written(chat[0]) > 0, "allowed again: it mentions them", "nothing is written");
                    chat[0].getChatActivityEnterView().setFieldText("");
                    ChatBars.pinned.setText(account, "" + FARTHER);
                    Proof.show(new PinnedChatsActivity());
                })
                .then(AWAY_MS, () -> {
                    Check.shows("the page of the pinned chats has the name too", Proof.page(), "Farther", true);
                    ChatBars.pinned.setText(account, "");
                    LaunchActivity.getLastFragment().finishFragment(false);
                })
                .run();
    }

    private static TLGen_User person(long id, String name) {
        final TLGen_User_user user = new TLGen_User_user();
        user.id = id;
        user.first_name = name;
        user.flags |= 2;
        return user;
    }

    private static View row(ChatActivity chat, long dialog) {
        View row = MenuTest.cell(chat, dialog);
        while (!(row.getParent() instanceof RecyclerListView)) row = (View) row.getParent();
        return row;
    }

    private static int written(ChatActivity chat) {
        final CharSequence text = chat.getChatActivityEnterView().getFieldText();
        return text == null ? 0 : text.length();
    }

    /** What stands at the bottom of a chat, what comes after its end, and what loads by itself. */
    private static String bottom(int account) {
        final MessagesController mc = MessagesController.getInstance(account);
        final TLGen_Chat channel = mc.getChat(CHANNEL);
        final String direct = "|" + getString(R.string.ChannelOpenDirect) + "|";
        return new Proof("chatpage")
                .then(300, () -> {
                    channel.creator = false;
                    channel.linked_monoforum_id = 990_301L;
                    channel.broadcast_messages_allowed = true;
                    MenuTest.open("chat_id", CHANNEL);
                })
                .then(AWAY_MS, () -> {
                    Check.shows("a channel that takes messages: its bar leads to them, not the menu", MenuTest.names(Proof.chat().getHeaderItem()), direct, false);
                    MenuTest.close();
                })
                .then(250, () -> {
                    ChatHabits.noMuteBar.set(1);
                    MenuTest.open("chat_id", CHANNEL);
                })
                .then(AWAY_MS, () -> {
                    Check.shows("without the bar the menu does", MenuTest.names(Proof.chat().getHeaderItem()), direct, true);
                    Check.same("and no room is kept for the bar", 0f, Proof.chat().chatInputViewsContainer.getInputBubbleHeight());
                    Check.same("nothing takes it for a chat one may write in", false, Proof.chat().canSendMessage());
                    channel.admin_rights = new TLRPC.TL_chatAdminRights();
                    channel.admin_rights.edit_messages = true;
                    Check.same("an admin who may not post has no bar either", true, ChatHabits.hidesMuteBar(Proof.chat()));
                    Check.same("and is offered no sticker to send", null, Proof.chat().getChatActivityEnterViewForStickers());
                    channel.admin_rights.post_messages = true;
                    Check.same("who may post has the text field there", false, ChatHabits.hidesMuteBar(Proof.chat()));
                    channel.admin_rights = null;
                    channel.linked_monoforum_id = 0;
                    channel.broadcast_messages_allowed = false;
                    ChatHabits.noMuteBar.set(0);
                    MenuTest.close();
                })
                .then(250, () -> {
                    // the made-up list does not mark its channels
                    for (TLGen_Dialog d : mc.getAllDialogs()) if (ChatObject.isChannelAndNotMegaGroup(mc.getChat(-d.id))) d.flags |= 1;
                    final MessagesController.DialogFilter shown = mc.selectedDialogFilter[0];
                    for (MessagesController.DialogFilter tab : new ArrayList<>(mc.getDialogFilters())) {
                        if (!(tab instanceof LocalTab) || ((LocalTab) tab).type != LocalTab.Type.CHANNEL) continue;
                        mc.selectDialogFilter(tab, 0);
                        final TLGen_Dialog next = ChatPullingDownDrawable.getNextUnreadDialog(-CHANNEL, 0, tab.id);
                        Proof.that(next != null && next.unread_count > 0, "a channel opened from our own tab: pulling at its end leads to the next unread one", next);
                    }
                    mc.selectDialogFilter(shown, 0);

                    final MessageObject file = TestReceiver.message(account, 4);
                    file.getDocument().size = 1_500_000_000L;
                    final DownloadController loads = DownloadController.getInstance(account);
                    Check.same("a very large file waits for a tap", 0, loads.canDownloadMediaType(file));
                    ChatSettings.setDownloads(account, file.getDialogId(), 1 << 4);
                    Check.same("in a chat whose files load by themselves its bubble loads it", 1, loads.canDownloadMediaType(file));
                    ChatSettings.setDownloads(account, file.getDialogId(), 0);
                    outside(account);

                    MediaHabits.botButton.set(0);
                    MenuTest.open("chat_id", MINE);
                })
                .then(AWAY_MS, () -> {
                    final ChatActivityEnterView input = Proof.chat().getChatActivityEnterView();
                    input.setButtons(new MessageObject(account, keyboard(account), false, false), false, false);
                    final View button = (View) SaveTest.field(input, "botButton");
                    Proof.that(button != null && button.getVisibility() == View.VISIBLE, "no bot button in groups: the keyboard of a bot can still be opened", button);
                    input.setButtons(null);
                    MediaHabits.botButton.set(1);
                    MenuTest.close();
                })
                .run();
    }

    /** Another app plays the videos, and a GIF has the bar of a video. */
    private static void outside(int account) throws Exception {
        final File picture = new File(ApplicationLoader.applicationContext.getCacheDir(), "made-up.mp4");
        try (FileOutputStream out = new FileOutputStream(picture)) {
            out.write(1);
        }
        final TLRPC.Message m = TestReceiver.message(account, 3).messageOwner;
        m.attachPath = picture.getPath();
        m.media.document.attributes.add(new TLRPC.TL_documentAttributeAnimated());
        MediaHabits.ownPlayer.set(0);
        MediaHabits.gifBar.set(1);
        final MessageObject gif = ViewedGif.of(new MessageObject(account, m, false, true));
        Proof.that(gif instanceof ViewedGif && gif.attachPathExists && !MediaHabits.playsOutside(gif, LaunchActivity.instance), "videos are played by another app: a GIF stays here", gif.attachPathExists);
        MediaHabits.ownPlayer.set(1);
        MediaHabits.gifBar.set(0);
        picture.delete();
    }

    private static TLRPC.TL_message keyboard(int account) {
        final TL_keyboard.TL_keyboardButton button = new TL_keyboard.TL_keyboardButton();
        button.text = "One";
        button.type = new TL_keyboard.TL_buttonTypeDefault();
        final TLGen_KeyboardButtonRow row = new TLGen_KeyboardButtonRow();
        row.buttons.add(button);
        final TLRPC.TL_replyKeyboardMarkup keys = new TLRPC.TL_replyKeyboardMarkup();
        keys.rows.add(row);
        final TLRPC.TL_message m = message(account, 9, -MINE, "Choose");
        m.reply_markup = keys;
        return m;
    }

    /** The own wallpaper of a chat where nothing of the other side is shown. */
    private static String wallpapers(int account) {
        final Proof proof = new Proof("chatpage");
        proof.then(0, () -> MenuTest.secret(account));
        wallpaper(proof, account, "a secret chat", "enc_id", SECRET);
        proof.then(0, () -> MediaHabits.noThemes.set(1));
        wallpaper(proof, account, "without the themes of others", "user_id", PERSON);
        return proof.then(0, () -> MediaHabits.noThemes.set(0)).run();
    }

    private static void wallpaper(Proof proof, int account, String what, String kind, long id) {
        final long[] dialog = {0};
        proof.then(250, () -> MenuTest.open(kind, id))
                .then(AWAY_MS, () -> {
                    dialog[0] = Proof.chat().getDialogId();
                    Check.same(what + ": no wallpaper at first", null, shown());
                    final Theme.OverrideWallpaperInfo info = new Theme.OverrideWallpaperInfo();
                    info.color = 0xff336699;
                    OwnWallpaper.choose(Proof.chat(), dialog[0]);
                    OwnWallpaper.keep(null, info, null);
                })
                .then(1000, () -> MenuTest.open(kind, id))
                .then(AWAY_MS, () -> {
                    Proof.that(shown() != null, what + ": the own one is shown", "none");
                    OwnWallpaper.remove(account, dialog[0]);
                    MenuTest.close();
                })
                .then(250, MenuTest::close);
    }

    private static Object shown() throws Exception {
        return SaveTest.field(Proof.chat().themeDelegate, "wallpaper");
    }

    /** Forty messages, three a day, moved past slowly: does a day stop at the top? */
    private static String dates(int account) {
        final int count = 40;
        TestReceiver.fill(account, MEMBER, count);
        final TLGen_messages_Messages_messages days = new TLGen_messages_Messages_messages();
        for (int i = count; i > 0; i--) {
            final TLRPC.TL_message m = message(account, i, MEMBER, "Message " + i);
            m.date = DATE - (count - i) * 30_000;
            days.messages.add(m);
        }
        MessagesStorage.getInstance(account).putMessages(days, MEMBER, -1, 0, false, 0, 0);
        final Proof proof = new Proof("chatpage");
        for (boolean floating : new boolean[]{true, false}) {
            final boolean[] stopped = {false};
            proof.then(300, () -> {
                ChatLook.date.set(floating ? 1 : 0);
                MenuTest.open("user_id", MEMBER);
            }).then(1000, () -> { });
            for (int i = 0; i < 40; i++) {
                proof.then(40, () -> {
                    stopped[0] |= stands(Proof.chat());
                    Proof.chat().getChatListView().scrollBy(0, -dp(24));
                });
            }
            proof.then(100, () -> {
                Check.same(floating ? "with the floating date a day stops at the top" : "without it no day does", floating, stopped[0]);
                ChatLook.date.set(1);
                MenuTest.close();
            });
        }
        return proof.run();
    }

    private static boolean stands(ChatActivity chat) throws Exception {
        final View date = (View) SaveTest.field(chat, "floatingDateView");
        if (date.isShown() && date.getAlpha() > 0) return true;
        final ViewGroup list = chat.getChatListView();
        for (int i = 0; i < list.getChildCount(); i++) if (list.getChildAt(i) instanceof ChatActionCell && list.getChildAt(i).getAlpha() < 1) return true;
        return false;
    }
}
