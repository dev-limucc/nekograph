package org.nekograph.feature.files;

import static org.telegram.messenger.LocaleController.formatPluralString;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.os.Bundle;
import android.text.Spanned;
import android.util.SparseArray;
import android.view.View;
import android.view.ViewGroup;
import android.view.inspector.WindowInspector;

import org.nekograph.Hook;
import org.nekograph.Proof;
import org.nekograph.TestReceiver;
import org.nekograph.core.NekoDb;
import org.nekograph.core.StoredMessages;
import org.nekograph.feature.download.MediaFile;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.input.Translator;
import org.nekograph.feature.kept.ProtectedTest;
import org.nekograph.feature.links.LinkMenu;
import org.nekograph.feature.message.MediaHabits;
import org.nekograph.feature.select.ChatSelection;
import org.nekograph.feature.select.ListSelection;
import org.nekograph.feature.select.MessageActions;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.DownloadController;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.messenger.SecretChatHelper;
import org.telegram.messenger.TranslateController;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.SimpleActionBar;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.Cells.CheckBoxCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.ScrollSlidingTextTabStrip;
import org.telegram.ui.Components.SearchDownloadsContainer;
import org.telegram.ui.Components.SearchViewPager;
import org.telegram.ui.Components.SharedMediaLayout;
import org.telegram.ui.Components.URLSpanReplacement;
import org.telegram.ui.Components.ViewPagerFixed;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.PhotoViewer;
import org.telegram.ui.ProfileActivity;
import org.telegram.ui.Stories.recorder.ButtonWithCounterView;

import java.io.File;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** The file manager of one chat and of all, "Select between" in every list of files, the questions about the storage, the switches of the player and the bin over the files of others. Needs the made-up chat list. */
public final class FilesTest {

    private static final long CHAT = -990_003L, PERSON = 880_000_001L;
    private static final int SECRET = 77_002, FILES = SharedMediaLayout.TAB_FILES, MANY = 130;
    /** the filter and the bin of FilesPage, the arrow of the chat list */
    private static final int FILTER = 1, DELETE = 4, DOWNLOADS = 3;
    /** as in ListSelection */
    private static final int TRANSLATE = 9437;

    private FilesTest() {
    }

    /** part: 0 one chat, over its profile; 1 all chats, over the page; 2 other lists, over the chat list; 3 the bin, over the page; 4 long lists of all chats, over the page; 5 a file and a picture of a secret chat, over the chat list */
    public static String run(int account, int part) throws Exception {
        return (part == 0 ? oneChat(account) : part == 1 ? allChats() : part == 2 ? lists(account) : part == 4 ? far(account) : part == 5 ? closed(account) : bin(account)).until(3000, () -> LaunchActivity.getLastFragment() instanceof DialogsActivity).run();
    }

    // region one chat

    private static Proof oneChat(int account) {
        final ProfileActivity[] profile = {null};
        return new Proof("files2")
                .until(8000, () -> {
                    if (LaunchActivity.getLastFragment() instanceof ProfileActivity) profile[0] = (ProfileActivity) LaunchActivity.getLastFragment();
                    return profile[0] != null && media(profile[0]) != null && media(profile[0]).scrollSlidingTextTabStrip.hasTab(FILES);
                })
                .then(300, () -> tab(profile[0]).performClick())
                .until(6000, () -> files(profile[0]).size() == 6)
                .then(900, () -> call(media(profile[0]), "onItemLongClick", files(profile[0]).get(0), null, 0))
                .then(400, () -> {
                    icons("shared media, one file", profile[0].getSimpleActionBar().getActionMode(), R.string.NekoDetails, R.string.AccDescrGoToMessage, R.string.Forward, R.string.Delete, R.string.AccDescrMoreOptions);
                    call(media(profile[0]), "onItemClick", 3, null, files(profile[0]).get(3), 0, FILES);
                })
                .then(400, () -> {
                    icons("shared media, two files", profile[0].getSimpleActionBar().getActionMode(), R.string.NekoSelectBetween, R.string.Forward, R.string.Delete, R.string.AccDescrMoreOptions);
                    media(profile[0]).onActionBarItemClick(null, Hook.SELECT_BETWEEN);
                    final int chosen = ((SparseArray<?>[]) SaveTest.field(media(profile[0]), "selectedFiles"))[0].size();
                    Proof.that(chosen == 4, "Select between in shared media takes the two between them", chosen);
                    media(profile[0]).closeActionMode();
                    Proof.forget(account, TLMethod_messages_search.class);
                    tab(profile[0]).performLongClick();
                })
                .until(6000, FilesTest::isReady)
                .then(700, () -> {
                    Proof.that(page().getDialogId() == CHAT && front() == MediaKind.FILES && rows(MediaKind.FILES) == 6, "a held tab opens the file manager with this chat and the same files", page().getDialogId() + ", " + front() + ", " + rows(MediaKind.FILES));
                    Proof.that(asksForMore(account), "what is older is asked from Telegram", "not asked");
                    call(page(), "toggle", shelf(MediaKind.FILES).rows.get(0));
                })
                .then(400, () -> {
                    icons("the file manager, one file", header().getActionMode(), R.string.NekoDetails, R.string.AccDescrGoToMessage, R.string.Forward, R.string.Delete, R.string.NekoSelectAll, R.string.AccDescrMoreOptions);
                    call(page(), "toggle", shelf(MediaKind.FILES).rows.get(3));
                })
                .then(1500, () -> {
                    icons("the file manager, two files", header().getActionMode(), R.string.NekoSelectBetween, R.string.Forward, R.string.Delete, R.string.NekoSelectAll, R.string.AccDescrMoreOptions);
                    call(page(), "onMenu", ListSelection.BETWEEN);
                    final int between = chosen();
                    call(page(), "onMenu", ListSelection.ALL);
                    Proof.that(between == 4 && chosen() == 6, "Select between takes four of six there, Select all takes them all", between + ", " + chosen());
                    profile[0].removeSelfFromStack();
                    page().finishFragment();
                });
    }

    /** All chats with {@link #MANY} files each: the only one on the phone is the oldest. */
    private static Proof far(int account) {
        final List<TLRPC.Message> all = new ArrayList<>();
        final File[] file = {null};
        final int[] round = {0};
        return new Proof("files2")
                .until(8000, FilesTest::isReady)
                .then(1500, () -> MessagesStorage.getInstance(account).getStorageQueue().postRunnable(() -> all.addAll(StoredMessages.list(account,
                        "SELECT data, mid, uid, date FROM media_v4 WHERE uid != 0 AND type = " + MediaKind.FILES.stored + " ORDER BY date DESC, mid DESC, uid DESC", 5000, (m, row) -> true))))
                .then(1500, () -> {
                    Proof.that(all.size() >= 2 * MANY && rows(MediaKind.FILES) < all.size(), "a long list opens with its first part", all.size() + ", " + rows(MediaKind.FILES));
                    file[0] = MediaFile.of(new MessageObject(account, all.get(all.size() - 1), false, false)).place();
                    put(file[0]);
                    turn(MediaKind.FILES);
                    call(page(), "onMenu", FILTER);
                })
                .then(700, () -> Proof.tap(getString(R.string.NekoFilesHere)))
                .until(8000, () -> rows(MediaKind.FILES) == 1)
                .then(400, () -> {
                    Proof.that(rows(MediaKind.FILES) == 1 && shelf(MediaKind.FILES).rows.get(0).getId() == all.get(all.size() - 1).id, "the filter finds the one file on the phone behind all others", rows(MediaKind.FILES));
                    call(page(), "onMenu", FILTER);
                })
                .then(700, () -> Proof.tap(getString(R.string.NekoFilesAll)))
                .until(20_000, () -> {
                    shelf(MediaKind.FILES).load();
                    return rows(MediaKind.FILES) >= all.size();
                })
                .then(600, () -> {
                    boolean same = rows(MediaKind.FILES) == all.size();
                    for (int i = 0; same && i < all.size(); i++) same = shelf(MediaKind.FILES).rows.get(i).getId() == all.get(i).id && shelf(MediaKind.FILES).rows.get(i).getDialogId() == all.get(i).dialog_id;
                    Proof.that(same, "scrolled to its end the list has every file once, newest first", rows(MediaKind.FILES) + " instead of " + all.size());
                    ((View) SaveTest.field(page(), "searchIcon")).performClick();
                })
                .then(900, () -> {
                    round[0] = (Integer) SaveTest.field(shelf(MediaKind.FILES), "round");
                    for (String typed : new String[]{"a", "ar", "arc", "archive"}) Proof.write(typed);
                })
                .then(2500, () -> {
                    final int searches = (Integer) SaveTest.field(shelf(MediaKind.FILES), "round") - round[0];
                    Proof.that(searches == 1 && rows(MediaKind.FILES) > 0, "four letters typed at once are one search", searches + " searches, " + rows(MediaKind.FILES) + " files");
                    file[0].delete();
                    page().finishFragment();
                });
    }

    private static SharedMediaLayout media(ProfileActivity profile) {
        return profile.sharedMediaLayout;
    }

    private static List<MessageObject> files(ProfileActivity profile) throws Exception {
        return ((SharedMediaLayout.SharedMediaData[]) SaveTest.field(media(profile), "sharedMediaData"))[FILES].messages;
    }

    private static View tab(ProfileActivity profile) {
        final ScrollSlidingTextTabStrip strip = media(profile).scrollSlidingTextTabStrip;
        return strip.getTabsContainer().getChildAt(strip.getTabIds().indexOf(FILES));
    }

    /** The oldest of the made-up files is number 47. */
    private static boolean asksForMore(int account) throws Exception {
        for (Object waits : ((Map<?, ?>) SaveTest.field(ConnectionsManager.getInstance(account), "requestCallbacks")).values()) {
            final TLMethod_messages_search search = SaveTest.caught(waits, TLMethod_messages_search.class);
            if (search != null && search.filter instanceof TLGen_MessagesFilter_inputMessagesFilterDocument && search.peer.channel_id == -CHAT && search.offset_id == 47) return true;
        }
        return false;
    }

    // endregion
    // region all chats

    private static Proof allChats() throws Exception {
        final MessageObject[] file = {null};
        final String[] place = {null};
        final File folder = FileLoader.checkDirectory(FileLoader.MEDIA_DIR_DOCUMENT);
        return new Proof("files2")
                .until(6000, FilesTest::isReady)
                .then(700, () -> {
                    Proof.that(page().getDialogId() == 0 && rows(MediaKind.FILES) == 12, "all chats: the files of both groups", page().getDialogId() + ", " + rows(MediaKind.FILES));
                    file[0] = shelf(MediaKind.FILES).rows.get(0);
                    put(MediaFile.of(file[0]).place());
                    turn(MediaKind.FILES);
                })
                .then(900, () -> {
                    Proof.that(front() == MediaKind.FILES && hasSearch(), "after a tap on Files its search is there", front() + ", " + hasSearch());
                    call(page(), "onMenu", FILTER);
                })
                .then(700, () -> Proof.tap(getString(R.string.NekoFilesHere)))
                .until(3000, () -> rows(MediaKind.FILES) == 1)
                .then(400, () -> {
                    Proof.that(rows(MediaKind.FILES) == 1 && shelf(MediaKind.FILES).rows.get(0).getId() == file[0].getId(), "the filter leaves what is on the phone", rows(MediaKind.FILES));
                    turn(MediaKind.VOICE);
                })
                .then(900, () -> {
                    Proof.that(rows(MediaKind.VOICE) == 0 && !hasSearch(), "it holds for the next tab, which has no search", rows(MediaKind.VOICE) + ", " + hasSearch());
                    call(page(), "onMenu", FILTER);
                })
                .then(700, () -> Proof.tap(getString(R.string.NekoFilesAll)))
                .until(3000, () -> rows(MediaKind.VOICE) == 12)
                .then(400, () -> turn(MediaKind.FILES))
                .then(900, () -> {
                    Proof.that(rows(MediaKind.FILES) == 12, "without the filter all of them are back", rows(MediaKind.FILES));
                    ((View) SaveTest.field(page(), "searchIcon")).performClick();
                })
                .then(700, () -> Proof.write("archive"))
                .until(3000, () -> rows(MediaKind.FILES) == 4)
                .then(400, () -> {
                    Proof.that(rows(MediaKind.FILES) == 4, "words find the names of files", rows(MediaKind.FILES));
                    turn(MediaKind.MUSIC);
                })
                .then(900, () -> {
                    Proof.that(rows(MediaKind.MUSIC) == 4, "they hold for the next tab with a search", rows(MediaKind.MUSIC));
                    turn(MediaKind.VOICE);
                })
                .then(900, () -> {
                    Proof.that(rows(MediaKind.VOICE) == 12 && !header().isSearchFieldVisible(), "a tab without one closes the search", rows(MediaKind.VOICE) + ", " + header().isSearchFieldVisible());
                    place[0] = Storage.about(AndroidUtilities.getRootDirs().get(0), false).replace('\n', '|');
                    call(Storage.class, "chooseDevice", page());
                })
                .then(600, () -> {
                    Proof.that(place[0].startsWith(getString(R.string.InternalStorage) + "|") && Proof.dialog().contains(place[0]), "the place for files is asked with its free space", Proof.dialog() + " instead of " + place[0]);
                    final File card = new File("/storage/1234-ABCD");
                    final String none = AndroidUtilities.formatFileSize(0), name = getString(R.string.SdCard) + "\n";
                    Proof.that(Storage.about(card, false).equals(name + formatString(R.string.StoragePathFreeExternal, none)) && Storage.about(card, true).equals(name + formatString(R.string.StoragePathFreeValueExternal, none, card.getPath())),
                            "a card is called slow, several cards by their paths", Storage.about(card, false) + ", " + Storage.about(card, true));
                    page().getVisibleDialog().dismiss();
                    MediaFile.of(file[0]).place().delete();
                    for (int i = 0; i < 3; i++) put(new File(folder, "made_up_" + i + ".pdf"));
                })
                .then(600, () -> call(Storage.class, "askClean", page()))
                .then(700, () -> {
                    boxes("the cleaner offers all but the kept files", 0b0111111, R.string.LocalPhotoCache, R.string.LocalVideoCache, R.string.LocalDocumentCache, R.string.LocalMusicCache, R.string.LocalAudioCache, R.string.LocalOther, R.string.NekoStorageKept);
                    press(0, 1, 3, 4, 5);
                })
                .until(4000, () -> !Proof.note().isEmpty())
                .then(400, () -> {
                    final String freed = formatString(R.string.NekoStorageFreed, formatPluralString("Files", 3), AndroidUtilities.formatFileSize(9));
                    Proof.that(Proof.note().contains(freed) && !new File(folder, "made_up_0.pdf").exists(), "it says how many files went and how much that was", Proof.note() + " instead of " + freed);
                    MediaHabits.askMusic(page().getParentActivity(), null);
                })
                .then(700, () -> {
                    boxes("the settings of the player are its two switches", 0, MediaHabits.keepNext.title, MediaHabits.stopNext.title);
                    press(0);
                    Proof.that(MediaHabits.keepNext.on() && !MediaHabits.stopNext.on(), "Save keeps what is ticked", MediaHabits.keepNext.on() + ", " + MediaHabits.stopNext.on());
                    MediaHabits.keepNext.set(false);
                    page().finishFragment();
                });
    }

    /** The owner may delete nothing in this group. */
    private static Proof bin(int account) throws Exception {
        final TLGen_Chat group = MessagesController.getInstance(account).getChat(-CHAT);
        final MessageObject[] file = {null};
        return new Proof("files2")
                .until(6000, FilesTest::isReady)
                .then(700, () -> {
                    group.creator = false;
                    for (MessageObject m : shelf(MediaKind.FILES).rows) if (m.getDialogId() == CHAT) file[0] = m;
                    call(page(), "toggle", file[0]);
                })
                .then(700, () -> {
                    Proof.that(!hasBin(), "no bin over a file of others that is not on this phone", "there is one");
                    call(page(), "toggle", file[0]);
                    put(MediaFile.of(file[0]).place());
                    call(page(), "toggle", file[0]);
                })
                .until(3000, FilesTest::hasBin)
                .then(400, () -> {
                    Proof.that(hasBin(), "there is one as soon as it is", "there is none");
                    Proof.forget(account, TLMethod_channels_deleteMessages.class);
                    call(page(), "onMenu", DELETE);
                })
                .then(600, () -> {
                    Proof.that(Proof.dialog().contains(getString(R.string.NekoDeleteFileInfo)), "it asks about the file, not about the message", Proof.dialog());
                    Proof.press(AlertDialog.BUTTON_POSITIVE);
                })
                .until(3000, () -> !MediaFile.of(file[0]).place().exists())
                .then(400, () -> {
                    final boolean gone = !MediaFile.of(file[0]).place().exists(), asked = Proof.asked(account, TLMethod_channels_deleteMessages.class) != null;
                    Proof.that(gone && chosen() == 0 && !asked, "then the file is gone, nothing is chosen any more and no server is asked", gone + ", " + chosen() + ", " + asked);
                    put(MediaFile.of(file[0]).place());
                    MessageActions.delete(page(), lastOfMany(account, file[0]), () -> {
                    });
                })
                .then(600, () -> {
                    Proof.that(Proof.dialog().contains(getString(R.string.NekoDeleteFileInfo)), "of many files it finds the only one that is there", Proof.dialog());
                    Proof.press(AlertDialog.BUTTON_NEGATIVE);
                    group.creator = true;
                    call(page(), "toggle", file[0]);
                })
                .then(700, () -> ((View) SaveTest.field(page(), "bin")).performLongClick())
                .then(600, () -> {
                    Proof.that(Proof.dialog().contains(getString(R.string.NekoDeleteFileInfo)), "held it asks the same where the message could go too", Proof.dialog());
                    Proof.press(AlertDialog.BUTTON_POSITIVE);
                })
                .until(3000, () -> !MediaFile.of(file[0]).place().exists())
                .then(400, () -> {
                    final boolean gone = !MediaFile.of(file[0]).place().exists(), asked = Proof.asked(account, TLMethod_channels_deleteMessages.class) != null;
                    Proof.that(gone && !asked, "and again only the file goes", gone + ", " + asked);
                    page().finishFragment();
                });
    }

    /** Files like it that are not on this phone, then this one. */
    private static List<MessageObject> lastOfMany(int account, MessageObject file) {
        final List<MessageObject> many = new ArrayList<>();
        for (int i = 1000; i <= 25_000; i += 1000) {
            final TLRPC.Message m = NekoDb.unpack(NekoDb.pack(file.messageOwner), CHAT);
            m.id += i;
            m.media.document.id += i;
            many.add(new MessageObject(account, m, false, false));
        }
        many.add(file);
        return many;
    }

    private static boolean hasBin() throws Exception {
        return ((View) SaveTest.field(page(), "bin")).getVisibility() == View.VISIBLE;
    }

    private static void put(File file) throws Exception {
        file.getParentFile().mkdirs();
        Files.write(file.toPath(), new byte[]{1, 2, 3});
    }

    /** What the boxes of the sheet in front say, and which are ticked. */
    private static void boxes(String claim, int ticked, int... names) {
        final StringBuilder has = new StringBuilder(), wanted = new StringBuilder();
        for (CheckBoxCell box : views(CheckBoxCell.class)) has.append(Proof.texts(box).split("\\|")[0]).append(box.isChecked() ? " yes, " : " no, ");
        for (int i = 0; i < names.length; i++) wanted.append(getString(names[i])).append((ticked & 1 << i) != 0 ? " yes, " : " no, ");
        Proof.that(has.toString().contentEquals(wanted), claim, has);
    }

    /** Taps these boxes, then the button below them. */
    private static void press(int... boxes) {
        final List<CheckBoxCell> all = views(CheckBoxCell.class);
        for (int i : boxes) all.get(i).performClick();
        views(ButtonWithCounterView.class).get(0).performClick();
    }

    /** All views of a kind in the newest window. */
    private static <T extends View> List<T> views(Class<T> kind) {
        final List<View> windows = WindowInspector.getGlobalWindowViews();
        final List<T> found = new ArrayList<>();
        collect(windows.get(windows.size() - 1), kind, found);
        return found;
    }

    private static <T extends View> void collect(View in, Class<T> kind, List<T> found) {
        if (kind.isInstance(in)) found.add(kind.cast(in));
        else for (int i = 0; in instanceof ViewGroup && i < ((ViewGroup) in).getChildCount(); i++) collect(((ViewGroup) in).getChildAt(i), kind, found);
    }

    // endregion
    // region the file manager

    private static FilesPage page() {
        return (FilesPage) LaunchActivity.getLastFragment();
    }

    /** Every tab has read what the phone has stored. */
    private static boolean isReady() throws Exception {
        return LaunchActivity.getLastFragment() instanceof FilesPage && page().getFragmentView() != null && ((Collection<?>) SaveTest.field(page(), "waiting")).isEmpty();
    }

    @SuppressWarnings("unchecked")
    private static Shelf shelf(MediaKind kind) throws Exception {
        return ((List<Shelf>) SaveTest.field(page(), "shelves")).get(kind.ordinal());
    }

    private static int rows(MediaKind kind) throws Exception {
        return shelf(kind).rows.size();
    }

    private static int chosen() throws Exception {
        return ((Collection<?>) SaveTest.field(page(), "chosen")).size();
    }

    private static MediaKind front() throws Exception {
        return ((Shelf) call(page(), "current")).kind;
    }

    /** A tap on this tab. */
    private static void turn(MediaKind kind) throws Exception {
        final int place = ((List<?>) SaveTest.field(page(), "shown")).indexOf(shelf(kind));
        ((ViewPagerFixed.TabsView) SaveTest.field(page(), "tabs")).scrollToTab(kind.ordinal(), place);
    }

    private static SimpleActionBar header() throws Exception {
        return (SimpleActionBar) SaveTest.field(page(), "simpleActionBar");
    }

    private static boolean hasSearch() throws Exception {
        return ((View) SaveTest.field(page(), "searchIcon")).getVisibility() == View.VISIBLE;
    }

    // endregion
    // region other lists

    private static Proof lists(int account) throws Exception {
        final DialogsActivity home = (DialogsActivity) LaunchActivity.getLastFragment();
        final ChatActivity chat = secret(account);
        final boolean translates = translates();
        return new Proof("files2")
                .then(0, () -> home.presentFragment(chat))
                .until(6000, () -> cells(chat).size() == 4)
                .then(700, () -> {
                    final List<ChatMessageCell> cells = cells(chat);
                    call(chat, "createMenu", cells.get(0), false, true, 10f, 10f, true);
                    call(chat, "processRowSelect", cells.get(3), true, 10f, 10f);
                })
                .then(400, () -> {
                    chat.getActionBar().actionBarMenuOnItemClick.onItemClick(ChatSelection.BETWEEN);
                    final int chosen = ((SparseArray<?>[]) SaveTest.field(chat, "selectedMessagesIds"))[0].size();
                    Proof.that(chosen == 4, "Select between works in a secret chat", chosen);
                    Proof.that(translates && !translates(), "what is written at a picture is translated elsewhere, not for a secret chat", translates + ", " + translates());
                    silent(chat);
                    chat.finishFragment();
                })
                .then(900, () -> {
                    for (int i = 11; i < 15; i++) {
                        final MessageObject m = TestReceiver.message(account, i);
                        put(FileLoader.getInstance(account).getPathToMessage(m.messageOwner));
                        DownloadController.getInstance(account).recentDownloadingFiles.add(m);
                    }
                    home.getActionBar().actionBarMenuOnItemClick.onItemClick(DOWNLOADS);
                })
                .until(6000, () -> loads(home).size() == 4)
                .then(700, () -> {
                    search(home).showActionMode();
                    search(home).toggleItemSelection(loads(home).get(0), null, 0);
                })
                .then(400, () -> {
                    icons("downloads in the search, one file", search(home).getActionMode(), R.string.AccDescrGoToMessage, R.string.NekoDmAdd, R.string.Forward, R.string.Delete, R.string.AccDescrMoreOptions);
                    search(home).toggleItemSelection(loads(home).get(3), null, 0);
                })
                .then(400, () -> {
                    icons("downloads in the search, two files", search(home).getActionMode(), R.string.NekoSelectBetween, R.string.NekoDmAdd, R.string.Forward, R.string.Delete, R.string.AccDescrMoreOptions);
                    home.getActionBar().actionBarMenuOnItemClick.onItemClick(Hook.SELECT_BETWEEN);
                    final int chosen = ((Map<?, ?>) SaveTest.field(search(home), "selectedFiles")).size();
                    Proof.that(chosen == 4, "Select between works there", chosen);
                    Hook.selectionChanged(home, search(home).getActionMode(), Collections.singletonList(new MessageObject(account, said(account, 9), false, false)));
                    final List<String> icons = names(search(home).getActionMode());
                    Proof.that(icons.contains(getString(R.string.Delete)) && !icons.contains(getString(R.string.Forward)), "a file of a secret chat among them is not forwarded", icons);
                });
    }

    /** Whether the menu of marked text offers it where the field does not know its chat. */
    private static boolean translates() throws Exception {
        return (boolean) call(Translator.class, "allows", (Object) null);
    }

    /** What would send the words of a secret chat to a server is not offered there. */
    private static void silent(ChatActivity chat) throws Exception {
        int entries = 0;
        for (ChatMessageCell cell : cells(chat)) {
            final CharSequence text = cell.getMessageObject().messageText;
            final URLSpanReplacement[] links = text instanceof Spanned ? ((Spanned) text).getSpans(0, text.length(), URLSpanReplacement.class) : new URLSpanReplacement[0];
            if (links.length == 0) continue;
            final ItemOptions menu = ItemOptions.makeOptions(chat, cell);
            LinkMenu.add(menu, chat, cell, links[0]);
            entries += menu.getItemsCount();
        }
        Proof.that(entries == 1, "the words of a link there can be copied, not translated", entries);
        PhotoViewer.getInstance().setParentActivity(LaunchActivity.instance);
        final Object caption = SaveTest.field(PhotoViewer.getInstance(), "captionEdit");
        call(caption, "showAiButton", true);
        Proof.that(!(boolean) SaveTest.field(caption, "shownAiButton"), "and what is written at a picture does not go to the AI", "its button is there");
    }

    /** A file and a picture of a secret chat. The phone was just started: only the storage knows the chat. */
    private static Proof closed(int account) {
        final MessagesController controller = MessagesController.getInstance(account);
        final PhotoViewer viewer = PhotoViewer.getInstance();
        final TLRPC.Message sent = said(account, 9), picture = said(account, 10);
        sent.media = TestReceiver.message(account, 20).messageOwner.media;
        picture.media = ProtectedTest.photo(761_079);
        picture.originalLanguage = "de";
        final MessageObject[] file = {null};
        return new Proof("files2")
                .then(0, () -> {
                    final MessagesStorage storage = MessagesStorage.getInstance(account);
                    storage.putEncryptedChat(secretChat(), controller.getUser(PERSON), null);
                    storage.putMessages(new ArrayList<>(Collections.singletonList(sent)), false, true, true, 0, 0, 0);
                    ((Map<?, ?>) SaveTest.field(controller, "encryptedChats")).remove(SECRET);
                    LaunchActivity.getLastFragment().presentFragment(new FilesPage());
                })
                .until(8000, FilesTest::isReady)
                .then(900, () -> turn(MediaKind.FILES))
                .then(900, () -> {
                    for (MessageObject m : shelf(MediaKind.FILES).rows) if (m.getDialogId() == sent.dialog_id && m.getId() == sent.id) file[0] = m;
                    Proof.that(file[0] != null && file[0].messageOwner.random_id == sent.random_id, "a file of a secret chat has the number by which the other phone knows it", file[0] == null ? "no file" : file[0].messageOwner.random_id);
                    call(page(), "toggle", file[0]);
                })
                .then(700, () -> {
                    final List<String> icons = names(header().getActionMode());
                    Proof.that(icons.contains(getString(R.string.Delete)) && !icons.contains(getString(R.string.Forward)), "it can be deleted, not forwarded", icons);
                    final ActionBarMenuItem dots = (ActionBarMenuItem) Proof.find(header().getActionMode(), v -> v instanceof ActionBarMenuItem && getString(R.string.AccDescrMoreOptions).contentEquals("" + v.getContentDescription()));
                    Proof.that(!dots.isSubItemVisible(TRANSLATE), "and its words are not translated", "they are");
                    Proof.forget(account, TLMethod_messages_sendEncryptedService.class);
                    call(page(), "onMenu", DELETE);
                })
                .then(700, () -> {
                    Proof.that(!Proof.dialog().isEmpty(), "Delete asks, although nobody has opened the chat yet", "nothing happens");
                    Proof.press(AlertDialog.BUTTON_POSITIVE);
                })
                .until(4000, () -> Proof.asked(account, TLMethod_messages_sendEncryptedService.class) != null)
                .then(200, () -> {
                    Proof.that(Proof.asked(account, TLMethod_messages_sendEncryptedService.class) != null, "then the other phone is told to delete it too", "it is not told");
                    Proof.forget(account, TLMethod_messages_sendEncryptedService.class);
                    viewer.setParentActivity(LaunchActivity.instance);
                    final TLRPC.Message usual = TestReceiver.message(account, 21).messageOwner;
                    usual.media = ProtectedTest.photo(761_080);
                    final ArrayList<MessageObject> pictures = new ArrayList<>();
                    for (TLRPC.Message m : new TLRPC.Message[]{usual, picture}) pictures.add(new MessageObject(account, m, false, true));
                    viewer.openPhoto(pictures, 0, 0, 0, 0, new PhotoViewer.EmptyPhotoViewerProvider());
                })
                .then(1200, () -> {
                    final View arrow = (View) SaveTest.field(viewer, "sendItem");
                    call(viewer, "setImageIndex", 1);
                    Proof.that(arrow.getVisibility() != View.VISIBLE, "a picture of it has no forward arrow in the viewer", "there is one");
                    call(viewer, "setImageIndex", 0);
                    Proof.that(arrow.getVisibility() == View.VISIBLE, "the picture beside it, of a usual chat, has it again", "there is none");
                    viewer.closePhoto(false, false);
                    final TranslateController translate = controller.getTranslateController();
                    final boolean here = translate.canTranslatePhoto(new MessageObject(account, picture, false, false), "de");
                    picture.dialog_id = CHAT;
                    Proof.that(!here && translate.canTranslatePhoto(new MessageObject(account, picture, false, false), "de"), "the viewer translates the words at a picture of a group, not those of a secret chat", here);
                    page().finishFragment();
                });
    }

    /** Four messages of a made-up secret chat, the first with a link behind a word. */
    private static ChatActivity secret(int account) {
        MessagesController.getInstance(account).putEncryptedChat(secretChat(), false);
        final ArrayList<TLRPC.Message> messages = new ArrayList<>();
        for (int i = 0; i < 4; i++) messages.add(said(account, i));
        final TLRPC.MessageEntity link = new TLRPC.TL_messageEntityTextUrl();
        link.length = 6;
        link.url = "https://example.com";
        messages.get(0).entities.add(link);
        messages.get(0).flags |= TLRPC.MESSAGE_FLAG_HAS_ENTITIES;
        MessagesStorage.getInstance(account).putMessages(messages, false, true, true, 0, 0, 0);
        final Bundle args = new Bundle();
        args.putInt("enc_id", SECRET);
        return new ChatActivity(args);
    }

    private static TLRPC.EncryptedChat secretChat() {
        final TLRPC.TL_encryptedChat chat = new TLRPC.TL_encryptedChat();
        chat.id = SECRET;
        chat.access_hash = 1;
        chat.admin_id = chat.user_id = PERSON;
        chat.layer = SecretChatHelper.CURRENT_SECRET_CHAT_LAYER;
        chat.auth_key = new byte[256];
        Utilities.random.nextBytes(chat.auth_key);
        return chat;
    }

    private static TLRPC.Message said(int account, int i) {
        final TLRPC.TL_message_secret m = new TLRPC.TL_message_secret();
        m.local_id = m.id = UserConfig.getInstance(account).getNewMessageId();
        m.date = 1766600000 + i * 60;
        m.dialog_id = DialogObject.makeEncryptedDialogId(SECRET);
        m.from_id = MessagesController.getInstance(account).getPeer(PERSON);
        m.peer_id = new TLGen_Peer_peerUser();
        m.message = "Secret " + i;
        m.media = new TLRPC.TL_messageMediaEmpty();
        m.random_id = Utilities.random.nextLong();
        m.flags = TLRPC.MESSAGE_FLAG_HAS_MEDIA | TLRPC.MESSAGE_FLAG_HAS_FROM_ID;
        return m;
    }

    private static List<ChatMessageCell> cells(ChatActivity chat) {
        final List<ChatMessageCell> cells = new ArrayList<>();
        final ViewGroup list = chat.getChatListView();
        for (int i = 0; list != null && i < list.getChildCount(); i++) if (list.getChildAt(i) instanceof ChatMessageCell) cells.add((ChatMessageCell) list.getChildAt(i));
        return cells;
    }

    private static SearchViewPager search(DialogsActivity home) throws Exception {
        return (SearchViewPager) SaveTest.field(home, "searchViewPager");
    }

    /** What the downloads of the search show. */
    @SuppressWarnings("unchecked")
    private static List<MessageObject> loads(DialogsActivity home) throws Exception {
        final View list = search(home) == null ? null : search(home).getCurrentView();
        return list instanceof SearchDownloadsContainer ? (List<MessageObject>) SaveTest.field(list, "recentLoadingFiles") : new ArrayList<>();
    }

    // endregion

    /** The icons that a bar shows now, from left to right. */
    private static void icons(String claim, ViewGroup bar, int... names) {
        final List<String> has = names(bar), wanted = new ArrayList<>();
        for (int name : names) wanted.add(getString(name));
        Proof.that(has.equals(wanted), claim, has);
    }

    private static List<String> names(ViewGroup bar) {
        final List<String> names = new ArrayList<>();
        for (int i = 0; i < bar.getChildCount(); i++) {
            final View icon = bar.getChildAt(i);
            if (icon.getVisibility() == View.VISIBLE && icon.getContentDescription() != null) names.add(icon.getContentDescription().toString());
        }
        return names;
    }

    /** Calls what a class keeps to itself, found by its name and the number of its arguments. of = an object, or a class for something static. */
    private static Object call(Object of, String name, Object... with) throws Exception {
        for (Class<?> c = of instanceof Class ? (Class<?>) of : of.getClass(); c != null; c = c.getSuperclass()) {
            for (Method one : c.getDeclaredMethods()) {
                if (!one.getName().equals(name) || one.getParameterCount() != with.length) continue;
                one.setAccessible(true);
                return one.invoke(of instanceof Class ? null : of, with);
            }
        }
        throw new NoSuchMethodException(name);
    }
}
