package org.nekograph.feature.message;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.app.Dialog;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Movie;
import android.graphics.Paint;
import android.graphics.PointF;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ClickableSpan;
import android.util.Log;
import android.view.Menu;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inspector.WindowInspector;
import android.widget.PopupMenu;

import org.nekograph.Check;
import org.nekograph.Hook;
import org.nekograph.Proof;
import org.nekograph.core.NekoDb;
import org.nekograph.core.Setting;
import org.nekograph.core.StoredMessages;
import org.nekograph.feature.bubble.ShortText;
import org.nekograph.feature.chatlist.ChatActions;
import org.nekograph.feature.download.FileSave;
import org.nekograph.feature.download.MediaFile;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.download.StickerSave;
import org.nekograph.feature.emoji.PanelHolds;
import org.nekograph.feature.input.Translator;
import org.nekograph.feature.kept.ProtectedTest;
import org.nekograph.feature.kept.Protection;
import org.nekograph.items.ItemSet;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FilePathDatabase;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagePreviewParams;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.Cells.CheckBoxCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.AlertsCreator;
import org.telegram.ui.Components.AnimatedLinearLayout;
import org.telegram.ui.Components.ChatActivityEnterView;
import org.telegram.ui.Components.ChatAvatarContainer;
import org.telegram.ui.Components.DeleteMessagesBottomSheet;
import org.telegram.ui.Components.EmojiView;
import org.telegram.ui.Components.MessagePreviewView;
import org.telegram.ui.Components.PagerSlidingTabStrip;
import org.telegram.ui.Components.TranslateAlert2;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.ViewPagerFixed;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.ThemePreviewActivity;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Cut texts, the menu of a message, stickers as files, deleting with the file, the preview of what is typed, details, fonts, the holds of the panel and translated chats, each on its whole way.
 * A part runs on a thread of its own, waits until the others are through and judges by what is shown and what is on the disk. Needs the made-up list of chats ("home 24") and no login, so nothing
 * leaves the phone.
 */
public class MessageTest {

    static final long PERSON = 880_000_001L, OTHER = 880_000_002L, GROUP = -990_003L, CHANNEL = -990_004L;
    /** The messages of the chat, the oldest first. */
    static final int LONG = 1, PHOTO = 2, FILE = 3, STICKER = 4, FONT = 5, VIDEO = 6, MINE = 7, GONE = 8, ANSWER = 9, EXTRA = 10;
    /** Entries in the menu of a message and of a set. */
    private static final int SAVE = 9394, BACKGROUND = 9390, SET_FILES = 10;
    static final int FILES = 7_100_000, REST = 600;
    private static final String END = "These are the very last words.", SET = "neko_test_set", OWN_FILES = "relative_path LIKE '%/Telegram/%' AND (_display_name LIKE 'sticker_71000%' OR _display_name LIKE '" + SET + "%')";
    private static final Setting[] USED = {ShortText.lines, ShortText.button, ChatHabits.shortCount, MediaHabits.wideMedia, ChatLook.stickerTime, EmojiHabits.recentStickers, Protection.saving, Translator.chats};

    interface Content {
        void write(OutputStream out) throws Exception;
    }

    final int account, now = (int) (System.currentTimeMillis() / 1000);
    final MessagesController mc;
    final MessagesStorage storage;

    MessageTest(int account) {
        this.account = account;
        mc = MessagesController.getInstance(account);
        storage = MessagesStorage.getInstance(account);
    }

    public static String run(int account, String part) {
        new Thread(() -> {
            say("begin " + part);
            try {
                (MessageRestTest.PARTS.contains(part) ? new MessageRestTest(account) : new MessageTest(account)).run(part);
            } catch (Throwable e) {
                final Throwable cause = e.getCause() == null ? e : e.getCause();
                say("FAIL " + part + ": " + cause + " at " + Arrays.stream(cause.getStackTrace()).filter(line -> line.getClassName().contains("nekograph")).findFirst().orElse(null));
                Log.e("NekoTest", part, e);
            }
            say(part + " is through");
        }, "message2").start();
        return "message2 " + part;
    }

    void run(String part) throws Exception {
        try {
            switch (part) {
                case "promoted":
                    promoted();
                    break;
                case "logic":
                    logic();
                    break;
                case "texts":
                    texts();
                    break;
                case "menu":
                    menu();
                    break;
                case "stickers":
                    stickers();
                    break;
                case "delete":
                    delete();
                    break;
                case "preview":
                    preview();
                    break;
                case "details":
                    details();
                    break;
                case "font":
                    font();
                    break;
                case "holds":
                    holds();
                    break;
                case "chats":
                    chats();
                    break;
                default:
                    throw new IllegalArgumentException("no such part");
            }
        } finally {
            main(() -> {
                for (Setting setting : USED) setting.reset(account);
                return null;
            });
        }
    }

    // region the parts

    /** The list of chats is in front. */
    private void promoted() throws Exception {
        final int[] ours = {R.string.NekoAddHome, R.string.NekoCatAddDialog, R.string.Hide, R.string.ClearCache, R.string.NekoChatSettings, R.string.NekoChatPreview, R.string.NekoLockChat};
        is("a selected chat of the list has all our entries", ours.length, count(actions(false), ours));
        is("one that Telegram puts into everybody's list has none of them", 0, count(actions(true), ours));
    }

    /** What stands behind the three dots when the channel is selected. */
    private String actions(boolean promoted) throws Exception {
        return main(() -> {
            final BaseFragment list = LaunchActivity.getSafeLastFragment();
            final ActionBar top = new ActionBar(list.getParentActivity());
            final ActionBarMenu bar = new ActionBarMenu(list.getParentActivity(), top);
            Proof.put(mc, "promoDialog", promoted ? mc.dialogs_dict.get(CHANNEL) : null);
            Proof.put(mc, "isLeftPromoChannel", promoted);
            try {
                ChatActions.build(bar, new ArrayList<>(), top, () -> {
                });
                ChatActions.update(list, bar, Collections.singletonList(CHANNEL), new int[5], null, null, null, null, null, null, null, null, null, null);
                return Check.texts(((ActionBarMenuItem) Check.find(bar, getString(R.string.AccDescrMoreOptions))).getPopupLayout());
            } finally {
                Proof.put(mc, "promoDialog", null);
                Proof.put(mc, "isLeftPromoChannel", false);
            }
        });
    }

    private static int count(String texts, int[] wanted) {
        int count = 0;
        for (int text : wanted) if (texts.contains("|" + getString(text) + "|")) count++;
        return count;
    }

    /** What needs no chat on the screen. */
    private void logic() throws Exception {
        final PointF wide = main(() -> ChatMessageCell.getMessageSize(800, 600)), tall = main(() -> ChatMessageCell.getMessageSize(600, 800));
        final String all = members(true) + ", " + members(false);
        set(ChatHabits.shortCount, 1);
        set(MediaHabits.wideMedia, 0);
        is("members are counted to the last one, as in Telegraph", "12,345 members, 120 online, 12,345 subscribers", all);
        is("or shortly, when he wants that", "12.3K members, 120 online, 12.3K subscribers", members(true) + ", " + members(false));
        final PointF narrow = main(() -> ChatMessageCell.getMessageSize(800, 600)), same = main(() -> ChatMessageCell.getMessageSize(600, 800));
        is("a picture that is wider than tall takes the whole width only with the switch, a tall one stays as it was", "true true", (wide.x > narrow.x) + " " + tall.equals(same));

        final String[][] names = {{"New name", "old.pdf"}, {"New name.PDF", "old.pdf"}, {"a/b", "old.txt"}, {"   ", "old.txt"}, {".hidden", "old.txt"}, {"x", "noending"}};
        final List<String> named = new ArrayList<>();
        for (String[] name : names) named.add(FileSave.named(name[0], name[1]));
        is("a file that is saved under another name keeps its ending", "[New name.pdf, New name.pdf, ab.txt, null, null, x]", named);
        is("a name is never too long for the phone", 120, FileSave.named(TextUtils.join("", Collections.nCopies(200, "n")), "old.pdf").length());

        is("\"Translate\" is the first entry for a marked text", 0, translateAt(null));
        is("but what is written in a secret chat is not shown to the server", -1, translateAt(new TLRPC.TL_encryptedChat()));

        final MessageObject sticker = shown(message(PERSON, STICKER, "", file(still(STICKER)))), text = shown(message(PERSON, ANSWER, "Text", null));
        is("a sticker has its time", false, main(() -> ChatLook.hidesTime(sticker)));
        set(ChatLook.stickerTime, 0);
        is("or none, when he wants that; a text always has it", "true false", main(() -> ChatLook.hidesTime(sticker) + " " + ChatLook.hidesTime(text)));

        final TLRPC.Message closed = message(PERSON, ANSWER, "Text", null);
        closed.noforwards = true;
        final boolean open = Protection.forbids(shown(closed));
        set(Protection.saving, 0);
        closed.noforwards = true;
        is("one question for all: a protected message is closed only when he does not lift that", "false true", open + " " + Protection.forbids(shown(closed)));

        final StringBuilder order = new StringBuilder(" ");
        for (ItemSet.Item item : MessageMenu.ITEMS.resolve().get(0)) order.append(item.key).append(' ');
        is("\"Set as background\" stands behind the entry that saves, shown from the start", "true true", order.toString().contains(" save language background ") + " " + MessageMenu.ITEMS.isShown("background"));
    }

    private static String members(boolean group) throws Exception {
        final TLGen_Chat_channel chat = new TLGen_Chat_channel();
        chat.megagroup = group;
        final TLGen_ChatFull_channelFull info = new TLGen_ChatFull_channelFull();
        info.participants_count = 12_345;
        return main(() -> "" + ChatAvatarContainer.getChatSubtitle(chat, info, 120));
    }

    /** The place of "Translate" in the menu of a marked text, -1 without it. */
    private static int translateAt(TLRPC.EncryptedChat secret) throws Exception {
        return main(() -> {
            final Activity activity = LaunchActivity.getSafeLastFragment().getParentActivity();
            final Menu menu = new PopupMenu(activity, new View(activity)).getMenu();
            ChatActivity.fillActionModeMenu(menu, secret, true, true);
            for (int i = 0; i < menu.size(); i++) if (menu.getItem(i).getItemId() == R.id.menu_translate) return i;
            return -1;
        });
    }

    private void texts() throws Exception {
        final ChatActivity chat = chat();
        final String cut = "cut, " + getString(R.string.NekoShortWhole), all = "all, " + getString(R.string.NekoShortLess);
        jump(chat, LONG, false);
        seen("a long text is cut and says so", cut, () -> look(chat, LONG));
        tapLink(chat, LONG);
        seen("a tap on that shows all of it", all, () -> look(chat, LONG));
        Thread.sleep(REST);
        is("from its beginning", true, main(() -> cell(chat, LONG).getTop() >= 0));
        tapLink(chat, LONG);
        seen("another one cuts it again", cut, () -> look(chat, LONG));
        Thread.sleep(REST);
        jump(chat, LONG, true);
        seen("a jump to the message opens it: what is looked for may be in the rest", all, () -> look(chat, LONG));
        tapLink(chat, LONG);
        outside(cut, all);
        caption(cut, all);

        set(ShortText.button, 1);
        // the bubble has to be high enough for all buttons
        set(ShortText.lines, 8);
        redraw(chat);
        seen("the button beside the bubble instead: no words at the end", "cut, nothing", () -> look(chat, LONG));
        seen("it stands above the others", "whole save favorite", () -> buttons(chat, LONG));
        press(chat, LONG, "whole");
        seen("it opens the text", "all, nothing", () -> look(chat, LONG));
        Thread.sleep(REST);
        press(chat, LONG, "whole");
        seen("and closes it", "cut, nothing", () -> look(chat, LONG));
        set(Protection.saving, 0);
        protect(chat, true);
        seen("a protected text has this button alone", "whole", () -> buttons(chat, LONG));
        jump(chat, MINE, false);
        seen("his own one can be edited too", "whole edit", () -> buttons(chat, MINE));
        protect(chat, false);
        for (Setting setting : new Setting[]{ShortText.button, ShortText.lines, Protection.saving}) reset(setting);

        final Bundle args = new Bundle();
        args.putLong("user_id", PERSON);
        args.putInt("message_id", LONG);
        final ChatActivity again = open(args);
        seen("a chat that is opened at the message shows all of it", all, () -> look(again, LONG));
    }

    /** A cell in a list that is not a chat, as in the search for posts. */
    /** The words under a picture are laid out by the cell and not by the message. */
    private void caption(String cut, String all) throws Exception {
        final MessageObject m = shown(message(PERSON, 41, words(), ProtectedTest.photo(FILES + PHOTO)));
        final ChatMessageCell cell = main(() -> {
            final Activity activity = LaunchActivity.getSafeLastFragment().getParentActivity();
            final ChatMessageCell made = new ChatMessageCell(activity, account);
            made.setDelegate(new ChatMessageCell.ChatMessageCellDelegate() {
                @Override
                public boolean canPerformActions() {
                    return true;
                }
            });
            made.setAlpha(.02f);
            activity.addContentView(made, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            made.setMessageObject(m, null, false, false, false);
            return made;
        });
        for (String then : new String[]{cut, all, cut}) {
            Thread.sleep(REST);
            seen("a long caption, tapped with a finger: " + then, then, () -> main(() -> look(cell.captionLayout.textLayoutBlocks)));
            main(() -> {
                fingerOnLink(cell, cell.captionLayout.textLayoutBlocks, (Float) SaveTest.field(cell, "captionX"), cell.captionY);
                return null;
            });
        }
        main(() -> {
            ((ViewGroup) cell.getParent()).removeView(cell);
            return null;
        });
    }

    private void outside(String cut, String all) throws Exception {
        final TLRPC.Message post = message(PERSON, 40, words(), null);
        post.flags |= TLRPC.MESSAGE_FLAG_HAS_VIEWS;
        post.views = 12_345;
        final MessageObject m = shown(post);
        final ChatMessageCell cell = main(() -> {
            final Activity activity = LaunchActivity.getSafeLastFragment().getParentActivity();
            final ChatMessageCell made = new ChatMessageCell(activity, account);
            made.setDelegate(new ChatMessageCell.ChatMessageCellDelegate() {
                @Override
                public boolean canPerformActions() {
                    return true;
                }
            });
            made.setAlpha(.02f); // drawn, or it does not know where its text is
            activity.addContentView(made, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            made.setMessageObject(m, null, false, false, false);
            return made;
        });
        Thread.sleep(REST);
        is("in a list that is no chat it is cut too", cut, main(() -> look(m)));
        is("its views are counted to the last one", "12,345", main(() -> SaveTest.field(cell, "currentViewsString")));
        main(() -> {
            fingerOnLink(cell);
            return null;
        });
        is("a tap opens it there too", all, main(() -> look(m)));
        set(ChatHabits.shortCount, 1);
        main(() -> {
            cell.setMessageObject(new MessageObject(account, post, true, false), null, false, false, false);
            return null;
        });
        is("the views shortly, when he wants that", "12.3K", main(() -> SaveTest.field(cell, "currentViewsString")));
        reset(ChatHabits.shortCount);
        main(() -> {
            ((ViewGroup) cell.getParent()).removeView(cell);
            return null;
        });
    }

    private void menu() throws Exception {
        final ChatActivity chat = chat();
        Check.shows("a picture can become the background, right behind the entry that saves it", "|" + TextUtils.join("|", menu(chat, PHOTO).values()) + "|",
                "|" + getString(R.string.SaveToGallery) + "|" + getString(R.string.ApplyWallpaper) + "|", true);
        is("not a file, a sticker or a picture that is not here", "false false false", menu(chat, FILE).containsKey(BACKGROUND) + " " + menu(chat, STICKER).containsKey(BACKGROUND) + " " + menu(chat, GONE).containsKey(BACKGROUND));
        is("a sticker can be saved", getString(R.string.SaveToDownloads), menu(chat, STICKER).get(SAVE));

        final int[] places = {R.string.SearchThisChat, R.string.AllChats};
        final long[] dialogs = {PERSON, 0};
        for (int i = 0; i < places.length; i++) {
            final int place = places[i];
            main(() -> MessageMenu.click(chat, BACKGROUND, find(chat, PHOTO), null));
            seen("the picture asks where it is to be, " + getString(place), true, () -> main(() -> Proof.dialog().contains(getString(place))));
            main(() -> Proof.tap(getString(place)));
            seen("Telegram's own preview opens for that", dialogs[i], () -> main(() -> {
                final BaseFragment last = LaunchActivity.getSafeLastFragment();
                return last instanceof ThemePreviewActivity ? SaveTest.field(last, "dialogId") : "nothing";
            }));
            back(chat);
        }
    }

    private void stickers() throws Exception {
        final ChatActivity chat = chat();
        final ContentResolver resolver = ApplicationLoader.applicationContext.getContentResolver();
        resolver.delete(saved(), OWN_FILES, null);
        for (String kind : new String[]{"PNG", "JPEG"}) {
            main(() -> MessageMenu.click(chat, SAVE, find(chat, STICKER), null));
            seen("saving a sticker asks for the kind of file", "WEBP PNG JPEG", MessageTest::kinds);
            main(() -> Proof.tap(kind));
            seen("it is there as " + kind, "PNG".equals(kind) ? "PNG, its clear part is clear" : "JPEG, its clear part is white", () -> picture(saved("sticker_" + (FILES + STICKER), "PNG".equals(kind) ? ".png" : ".jpg")));
        }

        final TLRPC.TL_messages_stickerSet set = new TLRPC.TL_messages_stickerSet();
        set.set = new TLRPC.TL_stickerSet();
        set.set.id = 77;
        set.set.short_name = SET;
        for (int i = 11; i <= 13; i++) {
            set.documents.add(still(i));
            final File file = FileLoader.getInstance(account).getPathToAttach(set.documents.get(i - 11), null, true, true);
            if (i < 13) draw(file, 512, 512, Bitmap.CompressFormat.WEBP);
            else file.delete();
        }
        main(() -> StickerSave.click(SET_FILES, account, set));
        seen("a whole set asks once for all", "WEBP PNG JPEG", MessageTest::kinds);
        main(() -> Proof.tap("PNG"));
        seen("one of them is not here: it says how many are", true, () -> main(() -> Proof.screen().contains(formatString(R.string.NekoStickersMissing, 3, 2))));
        main(() -> Proof.tap(getString(R.string.Save)));
        seen("those are saved, in a folder with the name of the set", "[" + SET + "_001.png, " + SET + "_002.png]", () -> names(SET));
        seen("a note says where", true, () -> main(() -> Proof.note().contains("Download/Telegram/" + SET)));

        final TLRPC.TL_document moving = document(14, null, "application/x-tgsticker", stickerOf(new TLGen_InputStickerSet_inputStickerSetEmpty()), size(512));
        final TLRPC.TL_photoSizeEmpty thumb = new TLRPC.TL_photoSizeEmpty();
        thumb.type = "m";
        moving.flags |= 1;
        moving.thumbs.add(thumb);
        write(FileLoader.getInstance(account).getPathToAttach(moving, null, true, true), out -> out.write(AndroidUtilities.readRes(R.raw.ic_download).getBytes(StandardCharsets.UTF_8)));
        for (String kind : new String[]{"TGS", "GIF"}) {
            main(() -> {
                StickerSave.save(account, moving, null);
                return null;
            });
            seen("a moving one has kinds of its own", "TGS GIF", MessageTest::kinds);
            main(() -> Proof.tap(kind));
            if ("TGS".equals(kind)) seen("a TGS is packed, as other programs know it", true, () -> {
                final byte[] data = saved("sticker_" + moving.id, ".tgs");
                return data != null && data.length > 2 && (data[0] & 0xFF) == 0x1F && (data[1] & 0xFF) == 0x8B;
            });
            else seen("a GIF is 512 wide and moves", "512 x 512, moves", 150, () -> {
                final byte[] data = saved("sticker_" + moving.id, ".gif");
                final Movie movie = data == null ? null : Movie.decodeByteArray(data, 0, data.length);
                return movie == null ? "nothing" : movie.width() + " x " + movie.height() + (movie.duration() > 0 ? ", moves" : ", stands still");
            });
        }
        resolver.delete(saved(), OWN_FILES, null);
    }

    private void delete() throws Exception {
        final ChatActivity chat = chat();
        final int[] ticks = {R.string.NekoDmDeleteFile, R.string.NekoDmDeleteOnlyFile};
        final File file = fileOf(chat, FILE), extra = fileOf(chat, EXTRA), photo = fileOf(chat, PHOTO);
        openDelete(chat, FILE, false);
        seen("the question about a message with a file has two ticks, none is set", "empty empty", () -> boxes(ticks));
        main(() -> Proof.tap(getString(ticks[1])));
        seen("only one of them can be set", "empty set", () -> boxes(ticks));
        yes();
        seen("\"only the file\": the file is gone, the message is not", "false true true", () -> file.exists() + " " + isStored(FILE) + " " + main(() -> has(chat, FILE)));
        openDelete(chat, FILE, false);
        Thread.sleep(REST);
        seen("a message without its file has no tick", "none none", () -> boxes(ticks));
        dismiss(chat);

        openDelete(chat, EXTRA, false);
        seen("the other tick", "empty empty", () -> boxes(ticks));
        main(() -> Proof.tap(getString(ticks[0])));
        yes();
        seen("takes the message with its file", "false false", () -> extra.exists() + " " + isStored(EXTRA));

        openDelete(chat, PHOTO, true);
        seen("\"Delete\" that is held asks for the file alone", true, () -> main(() -> Proof.dialog().contains(getString(R.string.NekoDeleteFile))));
        yes();
        seen("and the message stays", "false true", () -> photo.exists() + " " + isStored(PHOTO));

        sheet(chat);
        cleared(chat);
    }

    /** Deleting in a group, where the sender can be banned too. */
    private void sheet(ChatActivity chat) throws Exception {
        final MessageObject m = shown(message(GROUP, 50, "", file(document(50, "group.txt", "text/plain"))));
        write(MediaFile.of(m).place(), out -> out.write(new byte[100]));
        m.checkMediaExistance();
        final DeleteMessagesBottomSheet sheet = main(() -> {
            final TLGen_Chat group = mc.getChat(-GROUP);
            group.creator = true;
            if (group.default_banned_rights == null) group.default_banned_rights = new TLRPC.TL_chatBannedRights();
            final DeleteMessagesBottomSheet made = new DeleteMessagesBottomSheet(chat, group, new ArrayList<>(Collections.singletonList(m)), new ArrayList<>(Collections.singletonList(mc.getUser(PERSON))),
                    new TLRPC.ChannelParticipant[1], 0, 0, ChatActivity.MODE_DEFAULT, false, () -> {
            });
            made.show();
            return made;
        });
        seen("the sheet of a group has the tick too", true, () -> main(() -> {
            final UniversalAdapter rows = (UniversalAdapter) SaveTest.field(sheet, "adapter");
            for (int i = 0; i < rows.getItemCount(); i++) if (rows.getItem(i) != null && TextUtils.equals(rows.getItem(i).text, getString(R.string.NekoDmDeleteFile))) return true;
            return false;
        }));
        main(() -> {
            sheet.dismiss();
            return null;
        });
        Thread.sleep(REST);
    }

    /** The history of another chat goes, first without its files, then with them. */
    private void cleared(ChatActivity chat) throws Exception {
        final File file = new File(FileLoader.getDirectory(FileLoader.MEDIA_DIR_CACHE), "neko_test.bin");
        write(file, out -> out.write(new byte[1000]));
        final FilePathDatabase.FileMeta where = new FilePathDatabase.FileMeta();
        where.dialogId = OTHER;
        where.messageId = 1;
        FileLoader.getInstance(account).getFileDatabase().saveFileDialogId(file, where);
        for (boolean with : new boolean[]{false, true}) {
            main(() -> {
                AlertsCreator.createClearOrDeleteDialogAlert(chat, true, null, mc.getUser(OTHER), false, true, all -> mc.deleteDialog(OTHER, 1));
                return null;
            });
            seen("clearing the history can take the files of the chat with it", "empty", () -> boxes(R.string.NekoDeleteChatFiles));
            if (with) main(() -> Proof.tap(getString(R.string.NekoDeleteChatFiles)));
            yes();
            if (!with) Thread.sleep(REST);
            seen(with ? "with the tick they are gone" : "without the tick they stay", !with, file::exists);
        }
    }

    private void preview() throws Exception {
        final ChatActivity chat = chat();
        final ChatActivityEnterView field = main(chat::getChatActivityEnterView);
        final String typed = "What is typed before it is sent";
        main(() -> {
            field.setFieldText(typed);
            return null;
        });
        Thread.sleep(REST);
        main(() -> field.getSendButtonInternal().performLongClick());
        seen("the held send button offers a preview", true, () -> main(() -> Proof.screen().contains(getString(R.string.NekoMessagePreview))));
        main(() -> Proof.tap(getString(R.string.NekoMessagePreview)));
        seen("it shows the message as it will be", typed, () -> main(() -> typedPreview(chat)));
        seen("and the ways to send it", 3, () -> main(() -> {
            final String texts = "|" + Proof.texts((View) SaveTest.field(chat, "forwardingPreviewView"));
            return count(texts, new int[]{R.string.Send, R.string.ScheduleMessage, R.string.SendWithoutSound});
        }));
        main(() -> {
            ((MessagePreviewView) SaveTest.field(chat, "forwardingPreviewView")).dismiss(false);
            return null;
        });
        is("closed, the text is still in its field and nothing hangs on it", typed + ", null", main(() -> field.getFieldText() + ", " + chat.messagePreviewParams));

        final Constructor<?> sheet = Class.forName("org.nekograph.feature.input.Translator$Typed").getDeclaredConstructors()[0];
        sheet.setAccessible(true);
        main(() -> {
            field.setFieldText("one two three");
            final TranslateAlert2 open = (TranslateAlert2) sheet.newInstance(field.getEditField(), 4, 7, "two", new ArrayList<>());
            open.show();
            final Method replace = open.getClass().getDeclaredMethod("replace", CharSequence.class);
            replace.setAccessible(true);
            replace.invoke(open, "zwei");
            return null;
        });
        is("a translated piece takes the place of what was marked, the rest stays", "one zwei three", main(() -> "" + field.getFieldText()));
        main(() -> {
            field.setFieldText("");
            return null;
        });
    }

    /** The text of the message on the tab that is open. */
    private static String typedPreview(ChatActivity chat) throws Exception {
        final Object view = SaveTest.field(chat, "forwardingPreviewView");
        if (view == null) return "nothing";
        final View page = ((ViewPagerFixed) SaveTest.field(view, "viewPager")).getCurrentView();
        final MessagePreviewParams.Messages messages = page == null ? null : (MessagePreviewParams.Messages) SaveTest.field(page, "messages");
        return messages == null || messages.previewMessages.isEmpty() ? "nothing" : "" + messages.previewMessages.get(0).messageText;
    }

    private void details() throws Exception {
        final ChatActivity chat = chat();
        final MessageDetailsActivity text = main(() -> {
            final MessageObject answer = find(chat, ANSWER);
            answer.replyMessageObject = find(chat, LONG);
            return filled(answer);
        }), video = main(() -> filled(find(chat, VIDEO)));
        Check.shows("the details say whom the message answers", rows(text).get(R.string.NekoDetailReplyTo) + "", mc.getPeerName(PERSON), true);
        seen("and the language of the text", "English", () -> rows(text).get(R.string.Language));
        is("of a video its two pictures can be saved", getString(R.string.SaveToGallery) + ", " + getString(R.string.SaveToGallery), rows(video).get(R.string.NekoDetailThumb) + ", " + rows(video).get(R.string.NekoDetailCover));
        main(() -> {
            find(chat, ANSWER).replyMessageObject = null;
            text.onFragmentDestroy();
            video.onFragmentDestroy();
            return null;
        });
    }

    private static MessageDetailsActivity filled(MessageObject m) {
        final MessageDetailsActivity page = new MessageDetailsActivity(m, null);
        page.onFragmentCreate();
        return page;
    }

    /** The lines of the page by the name of their text. */
    private static Map<Integer, String> rows(MessageDetailsActivity page) throws Exception {
        return main(() -> {
            final Map<Integer, String> rows = new LinkedHashMap<>();
            for (Object row : (List<?>) SaveTest.field(page, "rows")) rows.put((int) SaveTest.field(row, "name"), "" + SaveTest.field(row, "value"));
            return rows;
        });
    }

    private void font() throws Exception {
        final ChatActivity chat = chat();
        jump(chat, FONT, false);
        main(() -> {
            final ChatMessageCell cell = cell(chat, FONT);
            cell.getDelegate().didPressImage(cell, 0, 0, false);
            return null;
        });
        seen("a tap on a font shows how it looks, with both things to do", "true true true", () -> main(() -> {
            final String texts = Proof.dialog();
            return texts.contains("The quick brown fox") + " " + texts.contains(getString(R.string.NekoFontApply)) + " " + texts.contains(getString(R.string.OpenInExternalApp));
        }));
        dismiss(chat);
    }

    private void holds() throws Exception {
        final ChatActivity chat = chat();
        final MediaDataController data = MediaDataController.getInstance(account);
        // what is kept replaces the lists only once
        main(() -> {
            data.loadRecents(MediaDataController.TYPE_IMAGE, true, true, false);
            data.loadRecents(MediaDataController.TYPE_IMAGE, false, true, false);
            data.loadRecents(MediaDataController.TYPE_FAVE, false, true, false);
            return null;
        });
        settle();
        final List<TLRPC.Document> favorites = data.getRecentStickersNoCopy(MediaDataController.TYPE_FAVE), recent = data.getRecentStickersNoCopy(MediaDataController.TYPE_IMAGE);
        final TLRPC.Document sticker = still(30);
        final int[] taps = new int[1];
        final View tab = main(() -> {
            final View made = new View(chat.getParentActivity());
            made.setOnClickListener(v -> taps[0]++);
            PanelHolds.gifs(made, account, null);
            data.addRecentGif(document(31, null, "video/mp4", new TLRPC.TL_documentAttributeAnimated()), now, false);
            return made;
        });
        main(tab::performLongClick);
        seen("a hold on the GIFs goes there and asks", "1 true", () -> main(() -> taps[0] + " " + Proof.screen().contains(getString(R.string.NekoGifsClear))));
        main(() -> Proof.tap(getString(R.string.ClearButton)));
        seen("after the yes there are none", 0, () -> main(() -> data.getRecentGifs().size()));
        Thread.sleep(REST);
        main(tab::performLongClick);
        Thread.sleep(REST);
        is("without GIFs it only goes there", "2 false", main(() -> taps[0] + " " + Proof.screen().contains(getString(R.string.NekoGifsClear))));

        main(() -> {
            PanelHolds.favoriteStickers(tab, account, chat, null);
            favorites.add(sticker);
            return tab.performLongClick();
        });
        seen("a hold on the favourites: clear them or bring them into an order", "true true", () -> main(() -> Proof.dialog().contains(getString(R.string.NekoFavStickersClear)) + " " + Proof.dialog().contains(getString(R.string.NekoFavStickersOrder))));
        main(() -> Proof.tap(getString(R.string.NekoFavStickersClear)));
        seen("clearing asks once more", true, () -> main(() -> Proof.screen().contains(getString(R.string.AreYouSure))));
        main(() -> Proof.tap(getString(R.string.ClearButton)));
        seen("after the yes there are none", 0, () -> main(favorites::size));

        main(() -> {
            PanelHolds.recentStickers(tab, account, null);
            return tab.performLongClick();
        });
        seen("a hold on the recent ones asks Telegram's own question", true, () -> main(() -> Proof.screen().contains(getString(R.string.ClearRecentStickersAlertTitle))));
        main(() -> Proof.tap(getString(R.string.Cancel)));

        final ChatActivityEnterView field = main(chat::getChatActivityEnterView);
        main(() -> {
            favorites.add(sticker);
            recent.add(sticker);
            field.showEmojiView();
            return null;
        });
        seen("in the real panel the tabs of the GIFs, favourites and recent ones can be held", "true true true", () -> main(() -> {
            final EmojiView panel = field.getEmojiView();
            return panel == null ? "no panel" : holdsGifs(panel) + " " + canHold(panel, R.string.FavoriteStickers) + " " + canHold(panel, R.string.RecentStickers);
        }));
        is("20 recent stickers are shown, or as many as he wants", "20 30", main(() -> {
            field.hidePopup(false);
            favorites.remove(sticker);
            recent.remove(sticker);
            final List<TLRPC.Document> before = new ArrayList<>(recent);
            for (int i = recent.size(); i < 30; i++) recent.add(still(40 + i));
            final int usual = data.getRecentStickers(MediaDataController.TYPE_IMAGE).size();
            EmojiHabits.recentStickers.set(50);
            final int more = data.getRecentStickers(MediaDataController.TYPE_IMAGE).size();
            recent.clear();
            recent.addAll(before);
            return usual + " " + more;
        }));
    }

    private static boolean canHold(EmojiView panel, int name) throws Exception {
        final View tab = Check.find((View) SaveTest.field(panel, "stickersTab"), getString(name));
        return tab != null && tab.isLongClickable();
    }

    private static boolean holdsGifs(EmojiView panel) throws Exception {
        final List<?> tabs = (List<?>) SaveTest.field(panel, "currentTabs");
        final PagerSlidingTabStrip strip = (PagerSlidingTabStrip) SaveTest.field(panel, "typeTabs");
        final int gifs = (int) SaveTest.field(EmojiView.class, "TAB_GIFS");
        for (int i = 0; i < tabs.size(); i++) if ((int) SaveTest.field(tabs.get(i), "type") == gifs) return strip.getTab(i).isLongClickable();
        return false;
    }

    /** Telegram's bar that translates a whole chat. */
    @SuppressWarnings("unchecked")
    private void chats() throws Exception {
        final ChatActivity chat = chat();
        final boolean before = main(() -> mc.getTranslateController().isFeatureAvailable(PERSON));
        set(Translator.chats, 1);
        is("whole chats can be translated without Premium when he wants that", "false true", before + " " + main(() -> mc.getTranslateController().isFeatureAvailable(PERSON)));
        Thread.sleep(REST);
        main(() -> {
            ((Set<Long>) SaveTest.field(mc.getTranslateController(), "translatableDialogs")).add(PERSON);
            NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.dialogIsTranslatable, PERSON);
            return null;
        });
        seen("a chat in another language has the bar", true, () -> hasBar(chat));
        final TLRPC.TL_error error = new TLRPC.TL_error();
        error.text = "PREMIUM_ACCOUNT_REQUIRED";
        main(() -> Translator.refused(account, PERSON, error));
        seen("the server refuses: a note says why", true, () -> main(() -> Proof.note().contains(formatString(R.string.NekoTranslateRefused, error.text))));
        seen("and the bar goes", false, () -> hasBar(chat));
    }

    private static boolean hasBar(ChatActivity chat) throws Exception {
        return main(() -> {
            final AnimatedLinearLayout bars = (AnimatedLinearLayout) SaveTest.field(chat, "topPanelLayout");
            final View bar = (View) SaveTest.field(chat, "translateButton");
            return bars != null && bar != null && bars.isViewVisible(bar);
        });
    }

    // endregion
    // region the made-up chat

    TLRPC.Message message(long dialog, int id, String text, TLRPC.MessageMedia media) {
        final TLRPC.TL_message m = new TLRPC.TL_message();
        m.id = id;
        // young enough to be edited
        m.date = now - 1200 + id * 60;
        m.dialog_id = dialog;
        m.peer_id = mc.getPeer(dialog);
        m.out = dialog == PERSON && id == MINE;
        m.from_id = new TLGen_Peer_peerUser();
        m.from_id.user_id = m.out ? UserConfig.getInstance(account).getClientUserId() : PERSON;
        m.flags = TLRPC.MESSAGE_FLAG_HAS_FROM_ID | (m.out ? 2 : 0) | (media == null ? 0 : TLRPC.MESSAGE_FLAG_HAS_MEDIA);
        m.message = text;
        m.media = media == null ? new TLRPC.TL_messageMediaEmpty() : media;
        return m;
    }

    MessageObject shown(TLRPC.Message m) throws Exception {
        return main(() -> new MessageObject(account, m, true, false));
    }

    /** Far more lines than a cut text has, all of them fit on the screen. */
    private static String words() {
        final StringBuilder text = new StringBuilder();
        for (int i = 1; i <= 24; i++) text.append("This is sentence number ").append(i).append(" of a long text. ");
        return text.append(END).toString();
    }

    private static TLRPC.TL_document document(int id, String name, String kind, TLRPC.DocumentAttribute... attributes) {
        final TLRPC.TL_document document = new TLRPC.TL_document();
        document.id = FILES + id;
        document.dc_id = 2;
        document.size = 4096;
        document.file_reference = new byte[0];
        document.mime_type = kind;
        if (name != null) {
            final TLRPC.TL_documentAttributeFilename called = new TLRPC.TL_documentAttributeFilename();
            called.file_name = name;
            document.attributes.add(called);
        }
        document.attributes.addAll(Arrays.asList(attributes));
        return document;
    }

    private static TLRPC.TL_document still(int id) {
        return document(id, null, "image/webp", stickerOf(new TLGen_InputStickerSet_inputStickerSetEmpty()), size(512));
    }

    private static TLRPC.DocumentAttribute stickerOf(TLGen_InputStickerSet set) {
        final TLRPC.TL_documentAttributeSticker sticker = new TLRPC.TL_documentAttributeSticker();
        sticker.alt = "";
        sticker.stickerset = set;
        return sticker;
    }

    private static TLRPC.DocumentAttribute size(int side) {
        final TLRPC.TL_documentAttributeImageSize size = new TLRPC.TL_documentAttributeImageSize();
        size.w = size.h = side;
        return size;
    }

    private static TLRPC.TL_messageMediaDocument file(TLRPC.Document document) {
        final TLRPC.TL_messageMediaDocument media = new TLRPC.TL_messageMediaDocument();
        media.flags = 1;
        media.document = document;
        return media;
    }

    private static TLRPC.MessageMedia video() {
        final TLRPC.TL_documentAttributeVideo video = new TLRPC.TL_documentAttributeVideo();
        video.w = 640;
        video.h = 360;
        video.duration = 5;
        final TLRPC.TL_messageMediaDocument media = file(document(VIDEO, "clip.mp4", "video/mp4", video));
        media.document.flags |= 1;
        media.document.thumbs.add(ProtectedTest.photo(FILES + 20).photo.sizes.get(0));
        media.flags |= 512;
        media.video_cover = ProtectedTest.photo(FILES + 21).photo;
        return media;
    }

    /** The newest first, as the server sends them. */
    List<TLRPC.Message> messages() {
        return Arrays.asList(
                message(PERSON, EXTRA, "", file(document(EXTRA, "extra.txt", "text/plain"))),
                message(PERSON, ANSWER, "This is a short answer that is written in plain English.", null),
                message(PERSON, GONE, "", ProtectedTest.photo(FILES + GONE)),
                message(PERSON, MINE, words(), null),
                message(PERSON, VIDEO, "", video()),
                message(PERSON, FONT, "", file(document(FONT, "Sample.ttf", "font/ttf"))),
                message(PERSON, STICKER, "", file(still(STICKER))),
                message(PERSON, FILE, "", file(document(FILE, "notes.txt", "text/plain"))),
                message(PERSON, PHOTO, "", ProtectedTest.photo(FILES + PHOTO)),
                message(PERSON, LONG, words(), null));
    }

    /** Only the video and one of the photos are not on the phone. */
    void files(List<TLRPC.Message> messages) throws Exception {
        for (TLRPC.Message message : messages) {
            final MessageObject m = new MessageObject(account, message, false, false);
            switch (message.id) {
                case PHOTO:
                    draw(MediaFile.of(m).place(), 800, 600, Bitmap.CompressFormat.JPEG);
                    break;
                case STICKER:
                    draw(MediaFile.of(m).place(), 512, 512, Bitmap.CompressFormat.WEBP);
                    break;
                case FILE:
                case EXTRA:
                    write(MediaFile.of(m).place(), out -> out.write("Some notes".getBytes(StandardCharsets.UTF_8)));
                    break;
                case FONT:
                    final File[] fonts = new File("/system/fonts").listFiles((dir, name) -> name.startsWith("Roboto") && name.endsWith(".ttf"));
                    AndroidUtilities.copyFile(fonts[0], MediaFile.of(m).place());
                    break;
                case GONE:
                    MediaFile.of(m).place().delete();
                    break;
            }
        }
    }

    /** A blue circle on nothing. */
    private static void draw(File file, int w, int h, Bitmap.CompressFormat format) throws Exception {
        final Bitmap picture = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(0xFF3B6FD4);
        new Canvas(picture).drawCircle(w / 2f, h / 2f, Math.min(w, h) / 3f, paint);
        write(file, out -> picture.compress(format, 90, out));
        picture.recycle();
    }

    static void write(File file, Content content) throws Exception {
        file.getParentFile().mkdirs();
        try (OutputStream out = new FileOutputStream(file)) {
            content.write(out);
        }
    }

    // endregion
    // region the screen

    /** The chat with all its messages and files; it stays open from part to part. */
    ChatActivity chat() throws Exception {
        final List<TLRPC.Message> messages = messages();
        files(messages);
        final ChatActivity last = main(() -> {
            final BaseFragment front = LaunchActivity.getSafeLastFragment();
            if (!(front instanceof ChatActivity) || ((ChatActivity) front).getDialogId() != PERSON) return null;
            for (TLRPC.Message m : messages) if (!has((ChatActivity) front, m.id)) return null;
            return (ChatActivity) front;
        });
        final ChatActivity chat = last != null ? last : fill(messages);
        main(() -> {
            for (MessageObject m : chat.messages) m.checkMediaExistance();
            return null;
        });
        return chat;
    }

    ChatActivity fill(List<TLRPC.Message> messages) throws Exception {
        final int newest = messages.get(0).id;
        on(storage.getStorageQueue()::postRunnable, () -> {
            for (String table : new String[]{"messages_v2", "messages_holes"}) storage.getDatabase().executeFast("DELETE FROM " + table + " WHERE uid=" + PERSON).stepThis().dispose();
            return null;
        });
        read(PERSON, newest);
        main(() -> {
            // his own bubble needs to know who writes it
            final TLGen_User_user me = new TLGen_User_user();
            me.id = UserConfig.getInstance(account).getClientUserId();
            me.first_name = "Me";
            mc.putUser(me, false);
            return null;
        });
        final TLGen_messages_Messages_messages page = new TLGen_messages_Messages_messages();
        page.messages.addAll(messages);
        storage.putMessages(page, PERSON, -1, 0, false, 0, 0);
        settle();
        final Bundle args = new Bundle();
        args.putLong("user_id", PERSON);
        final ChatActivity chat = open(args);
        is("the chat shows its messages", messages.size(), main(() -> messages.stream().filter(m -> has(chat, m.id)).count()));
        return chat;
    }

    /** Telegram asks the server for unread messages that are not on the phone, and shows nothing until it answers. */
    void read(long dialog, int newest) throws Exception {
        on(storage.getStorageQueue()::postRunnable, () -> {
            storage.getDatabase().executeFast("UPDATE dialogs SET unread_count=0, last_mid=" + newest + ", inbox_max=" + newest + ", outbox_max=" + newest + " WHERE did=" + dialog).stepThis().dispose();
            return null;
        });
        main(() -> {
            final TLGen_Dialog d = mc.dialogs_dict.get(dialog);
            d.unread_count = 0;
            d.top_message = d.read_inbox_max_id = d.read_outbox_max_id = newest;
            mc.dialogs_read_inbox_max.put(dialog, newest);
            return null;
        });
    }

    /** In the place of the last chat. */
    ChatActivity open(Bundle args) throws Exception {
        final ChatActivity chat = main(() -> new ChatActivity(args));
        boolean opened = false;
        // not while another page is still coming in
        for (int i = 0; i < 20 && !opened; i++) {
            Thread.sleep(150);
            opened = main(() -> {
                final BaseFragment last = LaunchActivity.getSafeLastFragment();
                return last.presentFragment(chat, last instanceof ChatActivity);
            });
        }
        if (!opened) throw new IllegalStateException("the chat does not open");
        for (int i = 0; i < 120 && main(() -> !has(chat, LONG)); i++) Thread.sleep(100);
        settle();
        Thread.sleep(REST);
        return chat;
    }

    /** Closes what was opened over the chat. */
    static void back(ChatActivity chat) throws Exception {
        for (int i = 0; i < 20 && main(() -> LaunchActivity.getSafeLastFragment() != chat); i++) {
            main(() -> {
                LaunchActivity.getSafeLastFragment().finishFragment(false);
                return null;
            });
            Thread.sleep(200);
        }
    }

    static boolean has(ChatActivity chat, int id) {
        for (MessageObject m : chat.messages) if (m.getId() == id) return true;
        return false;
    }

    static MessageObject find(ChatActivity chat, int id) {
        for (MessageObject m : chat.messages) if (m.getId() == id) return m;
        throw new IllegalStateException("message " + id + " is not in the chat");
    }

    static ChatMessageCell cell(ChatActivity chat, int id) {
        final View cell = chat.findMessageCell(id, false);
        if (cell == null) throw new IllegalStateException("message " + id + " is not on the screen");
        return (ChatMessageCell) cell;
    }

    /** Scrolls to the message and waits until the list stands still. */
    static void jump(ChatActivity chat, int id, boolean select) throws Exception {
        // a list that is just taking a row out scrolls away again
        for (int round = 0; round < 4; round++) {
            main(() -> {
                chat.scrollToMessageId(id, 0, select, 0, true, 0);
                return null;
            });
            for (int i = 0; i < 20 && main(() -> chat.findMessageCell(id, false) == null); i++) Thread.sleep(100);
            Thread.sleep(REST);
            if (main(() -> chat.findMessageCell(id, false) != null)) return;
        }
    }

    /** Both long texts are measured and drawn again. */
    private static void redraw(ChatActivity chat) throws Exception {
        main(() -> {
            for (int id : new int[]{LONG, MINE}) {
                final MessageObject m = find(chat, id);
                m.resetLayout();
                m.forceUpdate = true;
                chat.updateMessageAnimated(m, false);
            }
            return null;
        });
        Thread.sleep(REST);
    }

    private static void protect(ChatActivity chat, boolean yes) throws Exception {
        main(() -> {
            for (int id : new int[]{LONG, MINE}) find(chat, id).messageOwner.noforwards = yes;
            return null;
        });
        redraw(chat);
    }

    private static String look(ChatActivity chat, int id) throws Exception {
        return main(() -> has(chat, id) ? look(find(chat, id)) : "not there");
    }

    /** Is the end of the text to be seen, and what stands below it to be tapped? */
    private static String look(MessageObject m) {
        return look(m.textLayoutBlocks);
    }

    private static String look(List<MessageObject.TextLayoutBlock> blocks) {
        if (blocks == null || blocks.isEmpty()) return "not drawn";
        final StringBuilder text = new StringBuilder();
        for (MessageObject.TextLayoutBlock block : blocks) text.append(block.textLayout.getText());
        return (text.indexOf(END) >= 0 ? "all, " : "cut, ") + (link(blocks) == null ? "nothing" : text.substring(text.lastIndexOf("\n") + 1));
    }

    private static ClickableSpan link(List<MessageObject.TextLayoutBlock> blocks) {
        final CharSequence text = blocks.get(blocks.size() - 1).textLayout.getText();
        final ClickableSpan[] links = text instanceof Spanned ? ((Spanned) text).getSpans(0, text.length(), ClickableSpan.class) : new ClickableSpan[0];
        return links.length == 0 ? null : links[links.length - 1];
    }

    private static void tapLink(ChatActivity chat, int id) throws Exception {
        main(() -> {
            final ChatMessageCell cell = cell(chat, id);
            fingerOnLink(cell);
            return null;
        });
    }

    /** With a finger: what is under it is found by the cell, not by the test. */
    private static void fingerOnLink(ChatMessageCell cell) {
        fingerOnLink(cell, cell.getMessageObject().textLayoutBlocks, cell.getTextX(), cell.getTextY());
    }

    private static void fingerOnLink(ChatMessageCell cell, List<MessageObject.TextLayoutBlock> blocks, float left, float top) {
        final MessageObject.TextLayoutBlock last = blocks.get(blocks.size() - 1);
        final android.text.Layout text = last.textLayout;
        final int line = text.getLineCount() - 1;
        final float x = left + (text.getLineLeft(line) + text.getLineRight(line)) / 2;
        final float y = top + last.textYOffset(new ArrayList<>(blocks), cell.transitionParams) + (text.getLineTop(line) + text.getLineBottom(line)) / 2f;
        final long now = SystemClock.uptimeMillis();
        for (int action : new int[]{MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP}) {
            final MotionEvent touch = MotionEvent.obtain(now, now, action, x, y, 0);
            cell.dispatchTouchEvent(touch);
            touch.recycle();
        }
    }

    /** Our buttons beside a bubble, from top to bottom. */
    private static String buttons(ChatActivity chat, int id) throws Exception {
        return main(() -> TextUtils.join(" ", keys(cell(chat, id))));
    }

    static List<String> keys(ChatMessageCell cell) throws Exception {
        final List<String> keys = new ArrayList<>();
        for (Object item : (List<?>) SaveTest.field(cell.nekoSide, "items")) keys.add(((ItemSet.Item) item).key);
        return keys;
    }

    static void press(ChatActivity chat, int id, String key) throws Exception {
        main(() -> {
            final ChatMessageCell cell = cell(chat, id);
            final List<String> keys = keys(cell);
            final float x = (float) SaveTest.field(cell.nekoSide, "x"), lowest = (float) SaveTest.field(cell.nekoSide, "y");
            final float y = lowest - (keys.size() - 1 - keys.indexOf(key)) * AndroidUtilities.dp(38);
            for (int action : new int[]{MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP}) {
                final MotionEvent touch = MotionEvent.obtain(SystemClock.uptimeMillis(), SystemClock.uptimeMillis(), action, x + AndroidUtilities.dp(16), y + AndroidUtilities.dp(16), 0);
                cell.onTouchEvent(touch);
                touch.recycle();
            }
            return null;
        });
    }

    /** The menu of a message as it comes up: every entry and its name. */
    static Map<Integer, String> menu(ChatActivity chat, int id) throws Exception {
        return main(() -> {
            final MessageObject m = find(chat, id);
            final ArrayList<Integer> icons = new ArrayList<>(), options = new ArrayList<>();
            final ArrayList<CharSequence> names = new ArrayList<>();
            Proof.put(chat, "selectedObject", m);
            chat.fillMessageMenu(m, icons, names, options);
            Hook.messageMenu(chat, m, null, icons, names, options);
            Proof.put(chat, "selectedObject", null);
            final Map<Integer, String> menu = new LinkedHashMap<>();
            for (int i = 0; i < options.size(); i++) menu.put(options.get(i), "" + names.get(i));
            return menu;
        });
    }

    /** Opens the menu of a message as with a finger and presses or holds "Delete" in it. */
    private static void openDelete(ChatActivity chat, int id, boolean hold) throws Exception {
        jump(chat, id, false);
        main(() -> {
            final ChatMessageCell cell = cell(chat, id);
            cell.getDelegate().didPressOther(cell, cell.getWidth() / 2f, cell.getHeight() / 2f);
            return null;
        });
        Thread.sleep(REST);
        final String delete = getString(R.string.Delete);
        if (!main(() -> hold ? hold(delete) : Proof.tap(delete))) throw new IllegalStateException("no \"" + delete + "\" in the menu of message " + id);
    }

    /** Holds what carries exactly this text, in the newest window that has it. */
    private static boolean hold(String text) {
        final List<View> windows = WindowInspector.getGlobalWindowViews();
        for (int i = windows.size() - 1; i >= 0; i--) {
            View view = Check.find(windows.get(i), text);
            while (view != null && !view.isLongClickable()) view = view.getParent() instanceof View ? (View) view.getParent() : null;
            if (view != null) return view.performLongClick();
        }
        return false;
    }

    /** The boxes of the question in front: none, empty or set. */
    private static String boxes(int... names) throws Exception {
        return main(() -> {
            final Dialog dialog = LaunchActivity.getLastFragment().getVisibleDialog();
            final List<String> boxes = new ArrayList<>();
            for (int name : names) {
                View box = dialog == null ? null : Check.find(dialog.getWindow().getDecorView(), getString(name));
                while (box != null && !(box instanceof CheckBoxCell)) box = box.getParent() instanceof View ? (View) box.getParent() : null;
                boxes.add(dialog == null ? "no question" : box == null || !box.isShown() ? "none" : ((CheckBoxCell) box).isChecked() ? "set" : "empty");
            }
            return TextUtils.join(" ", boxes);
        });
    }

    private static void yes() throws Exception {
        main(() -> {
            Proof.press(AlertDialog.BUTTON_POSITIVE);
            return null;
        });
    }

    static void dismiss(ChatActivity chat) throws Exception {
        main(() -> {
            chat.dismissCurrentDialog();
            return null;
        });
        Thread.sleep(REST);
    }

    /** The kinds of files that are offered now. */
    private static String kinds() throws Exception {
        return main(() -> {
            final List<String> texts = Arrays.asList(Proof.screen().split("\\|"));
            return Stream.of("WEBP", "PNG", "JPEG", "TGS", "GIF").filter(texts::contains).collect(Collectors.joining(" "));
        });
    }

    // endregion
    // region what is kept

    boolean isStored(int id) throws Exception {
        return on(storage.getStorageQueue()::postRunnable, () -> StoredMessages.find(account, PERSON, id) != null);
    }

    private static File fileOf(ChatActivity chat, int id) throws Exception {
        return MediaFile.of(main(() -> find(chat, id))).place();
    }

    private static Uri saved() {
        return MediaStore.Files.getContentUri("external");
    }

    /** What this app has saved in Download/Telegram, by its name. */
    private static Map<String, Uri> files(String start) {
        final Map<String, Uri> files = new TreeMap<>();
        try (Cursor c = ApplicationLoader.applicationContext.getContentResolver().query(saved(), new String[]{"_id", "_display_name"}, OWN_FILES, null, null)) {
            while (c != null && c.moveToNext()) if (c.getString(1).startsWith(start)) files.put(c.getString(1), ContentUris.withAppendedId(saved(), c.getLong(0)));
        }
        return files;
    }

    private static String names(String start) {
        return "" + files(start).keySet();
    }

    private static byte[] saved(String start, String ending) throws Exception {
        for (Map.Entry<String, Uri> file : files(start).entrySet()) {
            if (!file.getKey().endsWith(ending)) continue;
            try (InputStream in = ApplicationLoader.applicationContext.getContentResolver().openInputStream(file.getValue())) {
                final ByteArrayOutputStream all = new ByteArrayOutputStream();
                final byte[] part = new byte[1 << 16];
                for (int n; (n = in.read(part)) > 0; ) all.write(part, 0, n);
                return all.toByteArray();
            }
        }
        return null;
    }

    /** What the first bytes say, and what became of the clear part of the sticker. */
    private static String picture(byte[] data) {
        final Bitmap picture = data == null ? null : BitmapFactory.decodeByteArray(data, 0, data.length);
        if (picture == null) return "nothing";
        final int corner = picture.getPixel(0, 0);
        return ((data[0] & 0xFF) == 0x89 ? "PNG" : (data[0] & 0xFF) == 0xFF ? "JPEG" : "something else") + ", its clear part is "
                + (Color.alpha(corner) == 0 ? "clear" : Math.min(Color.red(corner), Math.min(Color.green(corner), Color.blue(corner))) > 250 ? "white" : "dark");
    }

    // endregion
    // region threads and claims

    static <T> T on(Consumer<Runnable> thread, Callable<T> work) throws Exception {
        final FutureTask<T> task = new FutureTask<>(work);
        thread.accept(task);
        return task.get(20, TimeUnit.SECONDS);
    }

    static <T> T main(Callable<T> work) throws Exception {
        return on(AndroidUtilities::runOnUIThread, work);
    }

    /** Everything goes from thread to thread; after a few rounds nothing is left on the way. */
    void settle() throws Exception {
        final List<Consumer<Runnable>> threads = Arrays.asList(Utilities.stageQueue::postRunnable, storage.getStorageQueue()::postRunnable, NekoDb.queue::postRunnable, MediaFile.disk::postRunnable, AndroidUtilities::runOnUIThread);
        for (int i = 0; i < 6; i++) for (Consumer<Runnable> thread : threads) on(thread, () -> null);
    }

    static void set(Setting setting, int value) throws Exception {
        main(() -> {
            setting.set(value);
            return null;
        });
    }

    void reset(Setting setting) throws Exception {
        main(() -> {
            setting.reset(account);
            return null;
        });
    }

    /** What is on the screen or on the disk comes a little later. */
    static void seen(String claim, Object expected, Callable<?> now) throws Exception {
        seen(claim, expected, 25, now);
    }

    static void seen(String claim, Object expected, int times, Callable<?> now) throws Exception {
        Object got = null;
        for (int i = 0; i < times && !Objects.equals(expected, got); i++) {
            Thread.sleep(120);
            got = now.call();
        }
        is(claim, expected, got);
    }

    static void is(String claim, Object expected, Object got) {
        say(Objects.equals("" + expected, "" + got) ? "ok: " + claim : "FAIL " + claim + ": \"" + got + "\" instead of \"" + expected + "\"");
    }

    static void say(String text) {
        Log.i("NekoTest", text);
    }

    // endregion
}
