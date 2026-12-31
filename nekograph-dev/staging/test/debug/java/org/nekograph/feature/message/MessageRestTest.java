package org.nekograph.feature.message;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Dialog;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;

import androidx.collection.LongSparseArray;
import androidx.recyclerview.widget.LinearLayoutManager;

import org.nekograph.Proof;
import org.nekograph.TestReceiver;
import org.nekograph.core.Setting;
import org.nekograph.feature.chatmenu.Bookmarks;
import org.nekograph.feature.chatmenu.InstantDelete;
import org.nekograph.feature.chatmenu.PartOfChat;
import org.nekograph.feature.download.DownloadItem;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.favorite.FavoriteMessages;
import org.nekograph.feature.favorite.FavoritesPage;
import org.nekograph.feature.general.Fonts;
import org.nekograph.feature.kept.ProtectedTest;
import org.nekograph.feature.links.VideoLinks;
import org.nekograph.feature.lock.ManyLocksTest;
import org.nekograph.feature.select.MessageActions;
import org.nekograph.feature.timeline.TimelinePage;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessageSuggestionParams;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.utils.EphemeralMessagesHelper;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.ChatActionCell;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.Cells.Messages.ChatItemType;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.TranslateAlert2;
import org.telegram.ui.Components.chat.layouts.ChatActivitySideControlsButtonsLayout;
import org.telegram.ui.LaunchActivity;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** What was still wrong around a message, on the chat that MessageTest makes up and on the pages beside it. */
final class MessageRestTest extends MessageTest {

    static final List<String> PARTS = Arrays.asList("instant", "marks", "albums", "planned", "news", "fontfile", "music", "links", "window");

    /** The small group that became GROUP, and a channel of his own. */
    private static final long OLDER = -991_777L, OWN = -990_008L, BOT = 880_000_901L;
    private static final int SERVICE = 20, FIRST = 21, SECOND = 22, NEW = 12, FAILED = -5, SENDING = -6, ONLY_HIM = 23, POSTS = 40;
    private static final int SPECIAL = 9408, BOOKMARK = 9406, HAS_GROUP = 131072, QUICK_REPLY = 1073741824;
    private static final String LINK = "https://youtu.be/abc", LANGUAGE = "translate_to_language", SHORTCUT = "neko";

    MessageRestTest(int account) {
        super(account);
    }

    @Override
    void run(String part) throws Exception {
        switch (part) {
            case "instant":
                instant();
                break;
            case "marks":
                marks();
                break;
            case "albums":
                albums();
                break;
            case "planned":
                planned();
                break;
            case "news":
                news();
                break;
            case "fontfile":
                fontfile();
                break;
            case "music":
                music();
                break;
            case "links":
                links();
                break;
            case "window":
                window();
                break;
        }
    }

    // region the parts

    private void instant() throws Exception {
        final List<TLRPC.Message> all = new ArrayList<>(messages());
        all.add(0, service(PERSON, SERVICE));
        files(all);
        final ChatActivity chat = fill(all);
        final MessageObject answer = shownOnlyToHim();
        storage.putEphemeralMessages(new ArrayList<>(Collections.singletonList(EphemeralMessagesHelper.convertFakeDefaultToEphemeral(answer.messageOwner, 0))), false);
        came(PERSON, waiting(FAILED, MessageObject.MESSAGE_SEND_STATE_SEND_ERROR), waiting(SENDING, MessageObject.MESSAGE_SEND_STATE_SENDING), answer);
        seen("one message could not be sent, one is on its way", "true true", () -> main(() -> has(chat, FAILED) + " " + has(chat, SENDING)));
        deletesAtOnce(chat.getClassGuid());
        try {
            for (int id : new int[]{SERVICE, FAILED, SENDING, answer.getId()}) {
                jump(chat, id, false);
                is("instant delete takes the tap on message " + id, true, main(() -> InstantDelete.tap(chat, chat.findMessageCell(id, false))));
            }
            seen("what happened in the chat goes like a message, also from the phone", "false false", () -> main(() -> has(chat, SERVICE)) + " " + isStored(SERVICE));
            seen("what could not be sent goes", false, () -> main(() -> has(chat, FAILED)));
            is("what is on its way stays", true, main(() -> has(chat, SENDING)));
            seen("what a bot showed only to him goes from its own table and by its own number", "false 0 " + ONLY_HIM, () -> {
                final int stored = on(storage.getStorageQueue()::postRunnable, () -> storage.getEphemeralMessagesInternal(PERSON, new ArrayList<>(Collections.singletonList(ONLY_HIM))).size());
                final Map.Entry<Integer, TLMethod_ephemeral_deleteMessage> asked = Proof.asked(account, TLMethod_ephemeral_deleteMessage.class);
                return main(() -> has(chat, answer.getId())) + " " + stored + " " + (asked == null ? "not asked" : asked.getValue().id);
            });
            is("the date between them is no message", false, main(() -> {
                final ChatActionCell date = new ChatActionCell(chat.getParentActivity());
                date.setMessageObject(chat.messages.stream().filter(m -> m.isDateObject).findFirst().get());
                return InstantDelete.tap(chat, date);
            }));
        } finally {
            deletesAtOnce(0);
            storage.deleteEphemeralMessages(PERSON, ONLY_HIM);
            Proof.forget(account, TLMethod_ephemeral_deleteMessage.class);
        }
        gone(0, SENDING);
    }

    private static void deletesAtOnce(int page) throws Exception {
        main(() -> {
            put(InstantDelete.class, "ticked", 0);
            put(InstantDelete.class, "chatOn", page);
            return null;
        });
    }

    /** The group on the page is given an older half. */
    private void marks() throws Exception {
        final TLGen_Chat_chat small = new TLGen_Chat_chat();
        small.id = -OLDER;
        small.title = "Before it grew";
        small.photo = new TLRPC.TL_chatPhotoEmpty();
        main(() -> {
            mc.putChat(small, false);
            return null;
        });
        read(GROUP, LONG);
        final Bundle args = new Bundle();
        args.putLong("chat_id", -GROUP);
        final ChatActivity chat = open(args);
        final MessageObject newer = main(() -> find(chat, LONG)), older = shown(message(OLDER, ANSWER, "Written before the group grew", null));
        main(() -> {
            Proof.put(chat, "mergeDialogId", OLDER);
            Bookmarks.toggle(chat, older);
            return call(Bookmarks.class, "open", chat);
        });
        seen("a bookmark in the older half of a group is looked for there", ANSWER + " 1", () -> main(() -> SaveTest.field(chat, "startLoadFromMessageId") + " " + SaveTest.field(chat, "returnToLoadIndex")));
        main(() -> {
            final AlertDialog waits = (AlertDialog) SaveTest.field(chat, "progressDialog");
            if (waits != null) waits.dismiss();
            Bookmarks.toggle(chat, newer);
            return null;
        });
        is("both halves have one bookmark", "true false", main(() -> Bookmarks.has(newer) + " " + Bookmarks.has(older)));
        main(() -> {
            Bookmarks.toggle(chat, newer);
            Proof.put(chat, "mergeDialogId", 0L);
            return null;
        });
        favorites(Arrays.asList(older, newer));
    }

    private void favorites(List<MessageObject> both) throws Exception {
        final TLGen_ChatFull_channelFull info = new TLGen_ChatFull_channelFull();
        info.id = -GROUP;
        info.migrated_from_chat_id = -OLDER;
        main(() -> {
            mc.putChatFull(info);
            FavoriteMessages.set(account, both, true);
            return null;
        });
        final FavoritesPage page = main(() -> new FavoritesPage(GROUP));
        try {
            show(page);
            seen("the favourites of a group have those of its older half", "[" + OLDER + ", " + GROUP + "]", () -> main(() -> "" + chats(page)));
            is("who deletes one row of the list of chats keeps those of the other half", "true false", deleted(page, both, GROUP));
            main(() -> {
                FavoriteMessages.set(account, both, true);
                return null;
            });
            is("who deletes all of the page deletes both", "false false", deleted(page, both, GROUP, OLDER));
            halves(PERSON, TLMethod_messages_search.class, message(GROUP, LONG, "Written in the large group", null), message(OLDER, ANSWER, "Written before the group grew", null));
            halves(0, TLMethod_messages_getHistory.class, service(GROUP, LONG), service(OLDER, ANSWER));
        } finally {
            main(() -> {
                FavoriteMessages.set(account, both, false);
                ((LongSparseArray<?>) SaveTest.field(mc, "fullChats")).remove(-GROUP);
                return page.finishFragment(false);
            });
        }
    }

    /** The server has one message in each half. */
    private void halves(long member, Class<? extends TLObject> asked, TLRPC.Message newer, TLRPC.Message older) throws Exception {
        Proof.forget(account, asked);
        final PartOfChat page = main(() -> new PartOfChat(GROUP, member));
        show(page);
        for (TLObject answer : Arrays.asList(found(newer), found(older), found())) answer(asked, answer);
        seen((member == 0 ? "what happened in a group" : "what one member wrote") + " goes on into the older half", "[" + OLDER + ", " + GROUP + "]", () -> main(() -> "" + chats(page)));
        main(() -> page.finishFragment(false));
    }

    private static TLGen_messages_Messages_messages found(TLRPC.Message... messages) {
        final TLGen_messages_Messages_messages found = new TLGen_messages_Messages_messages();
        found.messages.addAll(Arrays.asList(messages));
        return found;
    }

    private static Object deleted(FavoritesPage page, List<MessageObject> both, Object... chats) throws Exception {
        final List<Object> with = new ArrayList<>(Arrays.asList(chats));
        with.add(0, page);
        return main(() -> {
            call(FavoriteMessages.class, "askDeleteAll", with.toArray());
            ((AlertDialog) page.getVisibleDialog()).getButton(Dialog.BUTTON_POSITIVE).performClick();
            return FavoriteMessages.has(both.get(0)) + " " + FavoriteMessages.has(both.get(1));
        });
    }

    private static Set<Long> chats(ChatActivity page) {
        final Set<Long> chats = new TreeSet<>();
        for (MessageObject m : page.messages) if (!m.isDateObject) chats.add(m.getDialogId());
        return chats;
    }

    private void albums() throws Exception {
        final List<TLRPC.Message> all = new ArrayList<>(messages());
        all.add(0, picture(FIRST));
        all.add(0, picture(SECOND));
        files(all);
        final ChatActivity chat = fill(all);
        jump(chat, SECOND, false);
        final int corner = main(() -> keys(cell(chat, FIRST)).isEmpty() ? SECOND : FIRST), other = FIRST + SECOND - corner;
        final MessageObject withButton = main(() -> find(chat, corner)), withText = main(() -> find(chat, other));
        main(() -> withText.caption = "The text of the album");
        press(chat, corner, "edit");
        seen("\"Edit\" beside an album takes the picture that has the text", other, () -> main(() -> {
            final MessageObject edited = chat.getChatActivityEnterView().getEditingMessageObject();
            return edited == null ? "none" : edited.getId();
        }));
        main(() -> {
            chat.hideFieldPanel(true);
            return null;
        });
        jump(chat, corner, false);
        is("with a text at both of them there is nothing to edit", "true false", main(() -> {
            final ChatMessageCell cell = cell(chat, corner);
            final boolean one = cell.nekoSide.wants(withButton);
            withButton.caption = "And another one";
            return one + " " + cell.nekoSide.wants(withButton);
        }));
        main(() -> withButton.caption = withText.caption = null);
        Proof.forget(account, TLMethod_messages_getMessageEditData.class);
    }

    /** Messages with numbers that mean something else for the server. */
    private void planned() throws Exception {
        final ChatActivity chat = chat();
        final MessageObject post = shown(message(CHANNEL, ANSWER, "A post", null)), answer = main(() -> find(chat, ANSWER));
        is("a post has an address and can go to Saved Messages", "true true", main(() -> reaches(chat, post)));
        post.scheduled = true;
        is("a planned one has neither", "false false", main(() -> reaches(chat, post)));
        is("a message can be sent on specially, bookmarked and a favourite", "true true true", offers(chat, answer));
        main(() -> answer.scheduled = true);
        is("a planned one is none of it", "false false false", offers(chat, answer));
        main(() -> answer.scheduled = false);
        main(() -> answer.messageOwner.flags |= QUICK_REPLY);
        is("nor is one of a quick reply", "false false false", offers(chat, answer));
        main(() -> answer.messageOwner.flags &= ~QUICK_REPLY);
        main(() -> answer.messageOwner.ephemeralReceiverBotId = -1);
        is("nor is one that greets new members", "false false false", offers(chat, answer));
        main(() -> answer.messageOwner.ephemeralReceiverBotId = 0);
        is("a planned one does not carry the bookmark of the message with its number", "true false", main(() -> {
            Bookmarks.toggle(chat, answer);
            final boolean marked = Bookmarks.has(answer);
            answer.scheduled = true;
            final boolean planned = Bookmarks.has(answer);
            answer.scheduled = false;
            Bookmarks.toggle(chat, answer);
            return marked + " " + planned;
        }));
        final MessageObject video = main(() -> find(chat, VIDEO));
        is("a video can be put into the download list, a planned one not", "true false", main(() -> {
            final boolean sent = DownloadItem.canAdd(video);
            video.scheduled = true;
            final boolean planned = DownloadItem.canAdd(video);
            video.scheduled = false;
            return sent + " " + planned;
        }));
        translated(chat);
    }

    private static String reaches(ChatActivity chat, MessageObject post) {
        return (MessageActions.link(chat, post, 0) != null) + " " + MessageActions.canSendToSaved(chat, Collections.singletonList(post));
    }

    private static String offers(ChatActivity chat, MessageObject m) throws Exception {
        final Map<Integer, String> menu = menu(chat, m.getId());
        return menu.containsKey(SPECIAL) + " " + menu.containsKey(BOOKMARK) + " " + FavoriteMessages.canMark(m);
    }

    private void translated(ChatActivity chat) throws Exception {
        final SharedPreferences settings = MessagesController.getGlobalMainSettings();
        final String before = settings.getString(LANGUAGE, null);
        settings.edit().putString(LANGUAGE, "de").commit();
        try {
            main(() -> {
                MessageActions.translateText(chat, "A short text");
                return null;
            });
            seen("what is selected is translated into the language that was chosen last", "de", () -> main(() -> {
                final Dialog sheet = chat.getVisibleDialog();
                return sheet instanceof TranslateAlert2 ? SaveTest.field(sheet, "toLanguage") : "no sheet";
            }));
            dismiss(chat);
        } finally {
            settings.edit().putString(LANGUAGE, before).commit();
            Proof.forget(account, TLMethod_messages_translateText.class);
        }
    }

    /** What comes while Timeline is open, in both directions. */
    private void news() throws Exception {
        final TLGen_messages_Messages_messages stored = new TLGen_messages_Messages_messages();
        stored.messages.add(service(OWN, LONG + 1));
        storage.putMessages(stored, OWN, -1, 0, false, 0, 0);
        settle();
        try {
            newestBelow();
            set(TimelinePage.direction, 1);
            newestOnTop();
            main(() -> {
                TestReceiver.fill(account, OWN, POSTS);
                return null;
            });
            settle();
            wayUp();
            reset(TimelinePage.direction);
            ownPost();
        } finally {
            reset(TimelinePage.direction);
            on(storage.getStorageQueue()::postRunnable, () -> {
                storage.getDatabase().executeFast("DELETE FROM messages_v2 WHERE uid=" + OWN + " AND mid>" + LONG).stepThis().dispose();
                return null;
            });
        }
    }

    private void newestBelow() throws Exception {
        final TimelinePage page = timeline();
        is("Timeline has posts and not what happened to a channel", 0, main(() -> page.messages.stream().filter(m -> m.contentType == ChatItemType.ACTION && !m.isDateObject).count()));
        final MessageObject post = shown(message(CHANNEL, NEW, "News of today", null));
        came(CHANNEL, post);
        came(CHANNEL, post);
        came(GROUP, shown(message(GROUP, NEW, "Not of a channel", null)));
        seen("a new post comes into the open Timeline", CHANNEL + " " + NEW, () -> main(() -> page.messages.get(0).getDialogId() + " " + page.messages.get(0).getRealId()));
        Thread.sleep(REST);
        is("once, and nothing of a group", "1 0", main(() -> count(page, CHANNEL, NEW) + " " + count(page, GROUP, NEW)));
        lock(true);
        try {
            came(CHANNEL, shown(message(CHANNEL, NEW + 1, "Behind the lock", null)));
            Thread.sleep(REST);
            is("of a locked channel nothing comes", 0, main(() -> count(page, CHANNEL, NEW + 1)));
        } finally {
            lock(false);
        }
        main(() -> page.finishFragment(false));
    }

    private void newestOnTop() throws Exception {
        final TimelinePage page = timeline();
        came(CHANNEL, shown(message(CHANNEL, NEW, "News of today", null)));
        seen("with the newest on top it stands under the row of its day", "its day, " + NEW, () -> main(() -> top(page)));
        gone(-CHANNEL, NEW);
        seen("this row goes with it, not the one of the day before", "its day, " + LONG, () -> main(() -> top(page)));
        main(() -> page.finishFragment(false));
    }

    /** The newest are on top and there are more posts than the screen holds. */
    private void wayUp() throws Exception {
        final TimelinePage page = timeline();
        is("with the newest on top the button to it comes on the way up", "false true", main(() -> {
            final RecyclerListView list = page.getChatListView();
            list.scrollBy(0, 3 * list.getHeight());
            final boolean down = leadsToNewest(page);
            list.scrollBy(0, -list.getHeight());
            return down + " " + leadsToNewest(page);
        }));
        main(() -> page.finishFragment(false));
    }

    private static boolean leadsToNewest(ChatActivity page) throws Exception {
        return ((ChatActivitySideControlsButtonsLayout) SaveTest.field(page, "sideControlsButtonsLayout")).isButtonVisible(ChatActivitySideControlsButtonsLayout.BUTTON_PAGE_DOWN);
    }

    /** He reads the oldest posts of the page and has written one on another phone. */
    private void ownPost() throws Exception {
        final TimelinePage page = timeline();
        final LinearLayoutManager rows = main(() -> (LinearLayoutManager) page.getChatListView().getLayoutManager());
        main(() -> {
            rows.scrollToPositionWithOffset(page.messages.size() - 1, 0);
            return null;
        });
        Thread.sleep(REST);
        came(OWN, shown(mine(message(OWN, POSTS + 1, "Written on another phone", null))));
        seen("his own post from another phone comes too", 1, () -> main(() -> count(page, OWN, POSTS + 1)));
        Thread.sleep(REST);
        is("and does not pull the page to its newest end", true, main(() -> rows.findFirstVisibleItemPosition() > 3));
        main(() -> page.finishFragment(false));
    }

    private TimelinePage timeline() throws Exception {
        final TimelinePage page = main(() -> new TimelinePage());
        show(page);
        for (int i = 0; i < 30 && main(() -> page.messages.isEmpty()); i++) Thread.sleep(100);
        settle();
        Thread.sleep(REST);
        return page;
    }

    private void lock(boolean on) throws Exception {
        main(() -> {
            ManyLocksTest.guard(account, CHANNEL, false, on);
            return null;
        });
    }

    private static long count(ChatActivity page, long dialog, int id) {
        return page.messages.stream().filter(m -> m.getDialogId() == dialog && m.getRealId() == id).count();
    }

    /** The first two rows. */
    private static String top(ChatActivity page) {
        final MessageObject row = page.messages.get(0), post = page.messages.get(1);
        return (row.isDateObject ? row.dateKeyInt == post.dateKeyInt ? "its day" : "another day" : row.getRealId()) + ", " + post.getRealId();
    }

    private void fontfile() throws Exception {
        final File file = new File(ApplicationLoader.applicationContext.getFilesDir(), Fonts.painting.key), fresh = new File(file.getPath() + ".new");
        final File[] fonts = new File("/system/fonts").listFiles((dir, name) -> name.matches("(Roboto|DroidSansMono).*\\.ttf"));
        Arrays.sort(fonts, Comparator.comparingLong(File::length));
        final File small = fonts[0], large = fonts[fonts.length - 1], none = new File(file.getPath() + ".none");
        AndroidUtilities.copyFile(small, file);
        AndroidUtilities.copyFile(new ByteArrayInputStream(new byte[5000]), none);
        try {
            is("a file that is no font is not taken", false, take(none));
            is("and the font in use is still there", small.length() + " false", file.length() + " " + fresh.exists());
            is("another font takes its place", "true " + large.length(), take(large) + " " + file.length());
        } finally {
            file.delete();
            none.delete();
        }
    }

    private static Object take(File from) throws Exception {
        return call(Fonts.class, "take", Fonts.painting, Uri.fromFile(from));
    }

    /** The second of three tracks has ended, and none of them is on the phone. */
    private void music() throws Exception {
        final MediaController player = MediaController.getInstance();
        final ArrayList<MessageObject> tracks = new ArrayList<>();
        for (int i = 0; i < 3; i++) tracks.add(shown(message(PERSON, 30 + i, "Track", null)));
        final String[] fields = {"playlist", "currentPlaylistNum", "forceLoopCurrentPlaylist"};
        final Object[] before = {SaveTest.field(player, fields[0]), SaveTest.field(player, fields[1]), SaveTest.field(player, fields[2])};
        final int repeat = SharedConfig.repeatMode;
        final boolean shuffle = SharedConfig.shuffleMusic;
        try {
            for (Setting habit : new Setting[]{MediaHabits.stopNext, MediaHabits.keepNext}) {
                set(habit, 1);
                for (int again = 0; again < 2; again++) {
                    final int mode = again;
                    is("\"" + getString(habit.title) + "\"" + (again == 1 ? " also in a list that repeats" : "") + ": the place in the list stays", 1, main(() -> {
                        SharedConfig.shuffleMusic = false;
                        SharedConfig.repeatMode = mode;
                        put(player, fields, tracks, 1, false);
                        final Method next = MediaController.class.getDeclaredMethod("playNextMessageWithoutOrder", boolean.class);
                        next.setAccessible(true);
                        next.invoke(player, true);
                        return SaveTest.field(player, "currentPlaylistNum");
                    }));
                }
                reset(habit);
            }
        } finally {
            reset(MediaHabits.stopNext);
            reset(MediaHabits.keepNext);
            main(() -> {
                SharedConfig.shuffleMusic = shuffle;
                SharedConfig.repeatMode = repeat;
                put(player, fields, before);
                return null;
            });
        }
    }

    /** The bot answers with a text: what counts is where it is sent. */
    private void links() throws Exception {
        final ChatActivity chat = chat();
        final TLGen_Chat_channel group = new TLGen_Chat_channel();
        group.id = 990900;
        group.megagroup = true;
        group.default_banned_rights = new TLRPC.TL_chatBannedRights();
        group.default_banned_rights.send_videos = true;
        is("a link that goes with an offer stays a link", false, main(() -> looksUp(chat, "messageSuggestionParams", MessageSuggestionParams.empty())));
        is("so does a welcome message, the video would go to the group itself", false, main(() -> looksUp(chat, "chatMode", ChatActivity.MODE_WELCOME_MESSAGES)));
        is("and a link in a group that takes no videos", false, main(() -> {
            MessagesController.getInstance(account).putChat(group, true);
            return looksUp(chat, "dialog_id", -group.id);
        }));
        is("one that is typed for a quick reply is looked up", true, main(() -> {
            chat.quickReplyShortcut = SHORTCUT;
            try {
                return looksUp(chat, "chatMode", ChatActivity.MODE_QUICK_REPLIES);
            } finally {
                chat.quickReplyShortcut = null;
            }
        }));
        answer(TLMethod_contacts_resolveUsername.class, bot());
        answer(TLMethod_messages_getInlineBotResults.class, video());
        seen("and the video becomes a part of this quick reply", SHORTCUT, () -> {
            final Map.Entry<Integer, TLMethod_messages_sendInlineBotResult> sent = Proof.asked(account, TLMethod_messages_sendInlineBotResult.class);
            final TLGen_InputQuickReplyShortcut to = sent == null ? null : sent.getValue().quick_reply_shortcut;
            return to instanceof TLGen_InputQuickReplyShortcut_inputQuickReplyShortcut ? ((TLGen_InputQuickReplyShortcut_inputQuickReplyShortcut) to).shortcut : sent == null ? "not sent" : "sent into the chat";
        });
        Proof.forget(account, TLMethod_messages_sendInlineBotResult.class);
    }

    /** Whether the bot is asked for the video when this field of the chat has this value. */
    private static boolean looksUp(ChatActivity chat, String field, Object value) throws Exception {
        final Object before = SaveTest.field(chat, field);
        Proof.put(chat, field, value);
        try {
            return VideoLinks.sends(chat, LINK, true, () -> {
            }, () -> {
            });
        } finally {
            Proof.put(chat, field, before);
        }
    }

    private static TLGen_contacts_ResolvedPeer bot() {
        final TLGen_User_user bot = new TLGen_User_user();
        bot.id = BOT;
        bot.access_hash = 1;
        bot.first_name = "Videos";
        bot.username = "bruhloadbot";
        bot.bot = true;
        bot.flags |= 1 | 2 | 8;
        final TLGen_contacts_ResolvedPeer found = new TLGen_contacts_ResolvedPeer();
        found.peer = new TLGen_Peer_peerUser();
        found.peer.user_id = BOT;
        found.users.add(bot);
        return found;
    }

    private static TLGen_messages_BotResults_botResults video() {
        final TLGen_BotInlineResult_botInlineResult video = new TLGen_BotInlineResult_botInlineResult();
        video.id = "g.1";
        video.type = "video";
        video.send_message = new TLGen_BotInlineMessage_botInlineMessageText();
        video.send_message.message = "The video";
        final TLGen_messages_BotResults_botResults all = new TLGen_messages_BotResults_botResults();
        all.query_id = 1;
        all.results.add(video);
        return all;
    }

    /** As soon as the server is asked. */
    private void answer(Class<? extends TLObject> kind, TLObject answer) throws Exception {
        for (int i = 0; i < 25 && Proof.asked(account, kind) == null; i++) Thread.sleep(120);
        Proof.answer(account, kind, answer);
    }

    private void window() throws Exception {
        final ChatActivity chat = chat();
        jump(chat, ANSWER, false);
        is("a chat is touched again: the next video stays in the viewer", "true false", main(() -> {
            put(SmallWindow.class, "wantedUntil", SystemClock.elapsedRealtime() + 15_000L);
            final boolean wanted = SmallWindow.isWanted();
            for (int action : new int[]{MotionEvent.ACTION_DOWN, MotionEvent.ACTION_CANCEL}) {
                final MotionEvent touch = MotionEvent.obtain(SystemClock.uptimeMillis(), SystemClock.uptimeMillis(), action, 1, 1, 0);
                cell(chat, ANSWER).onTouchEvent(touch);
                touch.recycle();
            }
            return wanted + " " + SmallWindow.take();
        }));
    }

    // endregion
    // region what is made up

    private TLRPC.Message service(long dialog, int id) {
        final TLRPC.TL_messageService m = new TLRPC.TL_messageService();
        m.id = id;
        m.date = now;
        m.dialog_id = dialog;
        m.peer_id = mc.getPeer(dialog);
        m.from_id = new TLGen_Peer_peerUser();
        m.from_id.user_id = PERSON;
        m.flags = TLRPC.MESSAGE_FLAG_HAS_FROM_ID;
        final TLGen_MessageAction_messageActionCustomAction said = new TLGen_MessageAction_messageActionCustomAction();
        said.message = "Something happened";
        m.action = said;
        return m;
    }

    /** His own, not on the server. */
    private MessageObject waiting(int id, int state) throws Exception {
        final TLRPC.Message m = mine(message(PERSON, id, "Written without a net", null));
        m.send_state = state;
        return shown(m);
    }

    /** The answer of a bot in the way Telegram keeps it. */
    private MessageObject shownOnlyToHim() throws Exception {
        final TLRPC.Message m = message(PERSON, MessageObject.ephemeralMessageIdPack(ONLY_HIM), "Only you see this", null);
        m.date = now;
        m.ephemeralReceiverBotId = BOT;
        return shown(m);
    }

    /** One of an album. */
    private TLRPC.Message picture(int id) {
        final TLRPC.Message m = mine(message(PERSON, id, "", ProtectedTest.photo(FILES + id)));
        m.flags |= HAS_GROUP;
        m.grouped_id = 77_001L;
        return m;
    }

    private TLRPC.Message mine(TLRPC.Message m) {
        m.out = true;
        m.from_id.user_id = UserConfig.getInstance(account).getClientUserId();
        m.flags |= 2;
        m.date = now;
        return m;
    }

    // endregion
    // region what the server tells

    private void came(long dialog, MessageObject... messages) throws Exception {
        tell(NotificationCenter.didReceiveNewMessages, dialog, new ArrayList<>(Arrays.asList(messages)), false, ChatActivity.MODE_DEFAULT);
    }

    private void gone(long channel, Integer... ids) throws Exception {
        tell(NotificationCenter.messagesDeleted, new ArrayList<>(Arrays.asList(ids)), channel, false, false);
    }

    private void tell(int what, Object... with) throws Exception {
        main(() -> {
            NotificationCenter.getInstance(account).postNotificationName(what, with);
            return null;
        });
        settle();
    }

    // endregion
    // region ways in

    /** Over the page in front, but not while that one is still coming in. */
    private static void show(BaseFragment page) throws Exception {
        boolean shown = false;
        for (int i = 0; i < 20 && !shown; i++) {
            Thread.sleep(150);
            shown = main(() -> LaunchActivity.getSafeLastFragment().presentFragment(page, false, true));
        }
        if (!shown) throw new IllegalStateException("the page does not open");
    }

    private static void put(Object of, String[] names, Object... values) throws Exception {
        for (int i = 0; i < names.length; i++) Proof.put(of, names[i], values[i]);
    }

    private static void put(Class<?> of, String name, Object value) throws Exception {
        final Field field = of.getDeclaredField(name);
        field.setAccessible(true);
        field.set(null, value);
    }

    private static Object call(Class<?> of, String name, Object... with) throws Exception {
        for (Method method : of.getDeclaredMethods()) {
            if (!method.getName().equals(name) || method.getParameterCount() != with.length) continue;
            method.setAccessible(true);
            return method.invoke(null, with);
        }
        throw new NoSuchMethodException(name);
    }

    // endregion
}
