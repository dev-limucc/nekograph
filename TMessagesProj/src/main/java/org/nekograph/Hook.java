package org.nekograph;

import static org.telegram.messenger.LocaleController.getString;

import android.animation.AnimatorSet;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.SpannableString;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.SparseArray;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import androidx.collection.LongSparseArray;
import androidx.recyclerview.widget.RecyclerView;

import org.nekograph.core.ChatFlags;
import org.nekograph.core.OwnName;
import org.nekograph.core.SettingsRegistry;
import org.nekograph.design.Hint;
import org.nekograph.design.Holiday;
import org.nekograph.design.IconTitle;
import org.nekograph.design.MaterialTheme;
import org.nekograph.design.Notes;
import org.nekograph.design.PageMotion;
import org.nekograph.design.glass.GlassMenu;
import org.nekograph.feature.account.AccountsPage;
import org.nekograph.feature.bubble.BubbleShape;
import org.nekograph.feature.bubble.ShortText;
import org.nekograph.feature.bubble.Tick;
import org.nekograph.feature.bubble.TimeMarks;
import org.nekograph.feature.categories.Categories;
import org.nekograph.feature.chatlist.ChatActions;
import org.nekograph.feature.chatlist.ListBackground;
import org.nekograph.feature.chatlist.ListLook;
import org.nekograph.feature.chatlist.ListTitle;
import org.nekograph.feature.chatlist.MainBar;
import org.nekograph.feature.chatlist.MainMenu;
import org.nekograph.feature.chatlist.PageRow;
import org.nekograph.feature.chatlist.TopicOrder;
import org.nekograph.feature.chatmenu.ChatMenu;
import org.nekograph.feature.chatmenu.ChatSettings;
import org.nekograph.feature.chatmenu.InstantDelete;
import org.nekograph.feature.chatmenu.LeaveGroup;
import org.nekograph.feature.chatmenu.OwnWallpaper;
import org.nekograph.feature.download.Downloads;
import org.nekograph.feature.download.FileSave;
import org.nekograph.feature.download.MediaFile;
import org.nekograph.feature.download.QueuePage;
import org.nekograph.feature.drafts.DraftsView;
import org.nekograph.feature.files.AutoSave;
import org.nekograph.feature.files.Storage;
import org.nekograph.feature.forward.ForwardMenu;
import org.nekograph.feature.forward.ForwardSheet;
import org.nekograph.feature.forward.MessageCopies;
import org.nekograph.feature.general.Fonts;
import org.nekograph.feature.general.General;
import org.nekograph.feature.general.LastCrash;
import org.nekograph.feature.general.NewThemePage;
import org.nekograph.feature.general.PersianCalendar;
import org.nekograph.feature.general.PictureTouch;
import org.nekograph.feature.general.ScreenLight;
import org.nekograph.feature.general.StatusDot;
import org.nekograph.feature.hashtag.HashtagsActivity;
import org.nekograph.feature.input.UzbekScreen;
import org.nekograph.feature.input.UzbekText;
import org.nekograph.feature.kept.Protection;
import org.nekograph.feature.lock.Gate;
import org.nekograph.feature.lock.LockLists;
import org.nekograph.feature.lock.Locks;
import org.nekograph.feature.lock.RecentsCard;
import org.nekograph.feature.login.BotPage;
import org.nekograph.feature.login.LoginExtras;
import org.nekograph.feature.login.QrLoginSession;
import org.nekograph.feature.message.ChatHabits;
import org.nekograph.feature.message.ChatLook;
import org.nekograph.feature.message.EmojiHabits;
import org.nekograph.feature.message.MediaHabits;
import org.nekograph.feature.message.MemberMenu;
import org.nekograph.feature.message.MessageMenu;
import org.nekograph.feature.message.SmallWindow;
import org.nekograph.feature.message.TextPinch;
import org.nekograph.feature.multichat.MultiChatPage;
import org.nekograph.feature.notify.KeepAlive;
import org.nekograph.feature.paint.GradientCell;
import org.nekograph.feature.paint.Painting;
import org.nekograph.feature.select.BlockedSelection;
import org.nekograph.feature.select.ChatSelection;
import org.nekograph.feature.select.ContactSelection;
import org.nekograph.feature.select.ExceptionSelection;
import org.nekograph.feature.select.ListSelection;
import org.nekograph.feature.select.MemberSelection;
import org.nekograph.feature.send.Beautifier;
import org.nekograph.feature.send.CleanLinks;
import org.nekograph.feature.send.LinkPreviews;
import org.nekograph.feature.send.Outgoing;
import org.nekograph.feature.send.SendConfirm;
import org.nekograph.feature.tabs.LocalTab;
import org.nekograph.feature.tabs.TabCounters;
import org.nekograph.feature.tabs.TabLook;
import org.nekograph.feature.tabs.TabMenu;
import org.nekograph.feature.tabs.TabTitle;
import org.nekograph.feature.tabs.Tabs;
import org.nekograph.feature.voice.Voice;
import org.nekograph.settings.CleanStart;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.ImageReceiver;
import org.telegram.messenger.LiteMode;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.browser.Browser;
import org.telegram.messenger.time.FastDateFormat;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;
import org.telegram.tgnet.tl.TL_stories;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.SimpleActionBar;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Adapters.DialogsAdapter;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.ChatUsersActivity;
import org.telegram.ui.Components.ChatActivityEnterView;
import org.telegram.ui.Components.ChatAttachAlert;
import org.telegram.ui.Components.ColoredImageSpan;
import org.telegram.ui.Components.IconBackgroundColors;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.NumberPicker;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.ShareAlert;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;
import org.telegram.ui.DataSettingsActivity;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.NotificationsSettingsActivity;
import org.telegram.ui.ProfileActivity;
import org.telegram.ui.SettingsActivity;
import org.telegram.ui.TopicsFragment;
import org.telegram.utils.recorder.round.RoundVideoSession.CameraFacing;

import java.io.File;
import java.text.DateFormatSymbols;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.IntFunction;
import java.util.function.LongConsumer;
import java.util.function.LongFunction;
import java.util.function.Supplier;

/** The only class official files call. Every call is listed in docs/HOOKS.md. */
public final class Hook {

    private static final RectF PHOTO = new RectF();

    /** Ids of our rows in the official settings. */
    public static final int SETTINGS_ROW = 9400, ACCOUNTS_ROW = 9401, BOT_ROW = 9402;
    private static final int FIRST_SEARCH_GUID = 0x40000000;

    private Hook() {
    }

    /** The app process has started. */
    public static void appStarted() {
        CleanStart.first();
        KeepAlive.first();
        LastCrash.install();
        Neko.init();
        org.nekograph.design.BuiltInThemes.first();
        MaterialTheme.refresh();
        AndroidUtilities.runOnUIThread(org.nekograph.feature.people.OnlineTimes::start, 3000);
        AndroidUtilities.runOnUIThread(Downloads::processStarted, 1500);
        AndroidUtilities.runOnUIThread(KeepAlive::started, 3000);
        AndroidUtilities.runOnUIThread(Locks::dropChannels, 3000);
        AndroidUtilities.runOnUIThread(LockLists::meet, 3000);
    }

    public static void appLeft() {
        ScreenLight.front(false);
        KeepAlive.left();
    }

    /** The app is on screen again; the phone's colours may have changed. */
    public static void appResumed() {
        MaterialTheme.refresh();
        ScreenLight.front(true);
        Gate.expect(false);
        RecentsCard.front(true);
        org.nekograph.feature.ghost.AlwaysOnline.back();
        CleanStart.resumed();
    }

    /** Another account is in use now. The hints of the launcher are always of this one. */
    public static void accountSwitched(int account) {
        Gate.closeSection();
        MediaDataController.getInstance(account).buildShortcuts();
    }

    /** The icon at the end of a row of the contacts list or of group members. */
    public static int mutual(TLRPC.User user) {
        return user != null && user.mutual_contact && !user.self && Neko.separateMutual.on() ? R.drawable.msg_groups : 0;
    }

    /** The contacts page has come: what the icon means and what a hold does is told once. */
    public static void contactsShown(BaseFragment page) {
        final ContactsController people = ContactsController.getInstance(page.getCurrentAccount());
        if (Neko.separateMutual.on() && !people.sortedUsersMutualSectionsArray.isEmpty()) {
            final SpannableString icon = new SpannableString("-");
            icon.setSpan(new ColoredImageSpan(R.drawable.msg_groups), 0, 1, 0);
            Hint.MUTUAL.tell(page, null, icon);
        }
        if (!people.contacts.isEmpty()) Hint.CONTACT.tell(page, null);
    }

    public static boolean refusesSecretChats() {
        return Neko.noSecretChats.on();
    }

    /** Our rows in the official settings; takes out the promo rows when the user wants that. card: the other accounts stand above. */
    public static void settingsRows(ArrayList<UItem> items, boolean card) {
        try {
            if (Neko.hidePromoRows.on()) {
                // Premium, Stars, TON, Business, Gift, Wallet
                items.removeIf(item -> item.id >= 11 && item.id <= 13 || item.id == 15 || item.id == 16 || item.id == 25);
                for (int i = items.size() - 1; i > 0; i--) {
                    if (items.get(i).viewType == UniversalAdapter.VIEW_TYPE_SHADOW && items.get(i - 1).viewType == UniversalAdapter.VIEW_TYPE_SHADOW) items.remove(i);
                }
            }
            // as in Telegraph: above Telegram's own rows, below the accounts
            final UItem own = SettingsActivity.SettingCell.Factory.of(SETTINGS_ROW, 0xFF3A4654, 0xFF202731, R.drawable.neko_settings, getString(R.string.NekoSettings));
            int at = 0;
            while (at < items.size() && items.get(at).viewType != own.viewType) at++;
            final UItem accounts = SettingsActivity.SettingCell.Factory.of(ACCOUNTS_ROW, 0xFF46B9DC, 0xFF2C93B8, R.drawable.settings_account, getString(R.string.NekoAcManage));
            if (card) items.add(at++ - 1, accounts);
            else Collections.addAll(items.subList(0, at), UItem.asHeader(getString(R.string.SettingsAccounts)), accounts, UItem.asShadow(null));
            at = items.indexOf(accounts) + 2;
            items.add(at, own);
            items.add(at + 1, UItem.asShadow(null));
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    /** As in Telegraph: for a bot instead of Telegram's page of the account, which has nothing that a bot may change. */
    public static UItem botRow() {
        return SettingsActivity.SettingCell.Factory.of(BOT_ROW, IconBackgroundColors.BLUE.top, IconBackgroundColors.BLUE.bottom, R.drawable.neko_tab_bot_on, getString(R.string.NekoBotOps), getString(R.string.NekoBotOpsRow));
    }

    /** row: "Manage accounts" on the page of the own profile, before the accounts. */
    public static void accountsRow(ArrayList<UItem> items, UItem row) {
        int at = 0;
        while (at < items.size() && !items.get(at).instanceOf(SettingsActivity.AccountCell.Factory.class)) at++;
        items.add(at, row);
    }

    /** Premium is not offered above the chats. */
    public static boolean hidesOffers() {
        return Neko.hidePromoRows.on();
    }

    /** The page one of our rows opens. */
    public static BaseFragment settingsPage(int row) {
        return row == ACCOUNTS_ROW ? new AccountsPage() : row == BOT_ROW ? new BotPage() : new NekoSettingsActivity();
    }

    /** Opens tg://settings/neko, and behind it a section, a setting, downloads/queue or search?query=words. False when the link is not ours. */
    public static boolean settingsLink(List<String> path, Uri link) {
        final BaseFragment page = LaunchActivity.getSafeLastFragment();
        if (page == null || path.size() < 2 || !"settings".equalsIgnoreCase(path.get(0)) || !"neko".equalsIgnoreCase(path.get(1))) return false;
        final String name = path.size() > 2 ? path.get(2) : "";
        final SettingsRegistry.Hit hit = SettingsRegistry.named(name);
        if (name.equals("downloads")) page.presentFragment(new QueuePage(path.size() > 3 ? Utilities.parseInt(path.get(3)) : Downloads.defaultQueue()));
        else if (name.equals("search")) page.presentFragment(NekoSettingsActivity.search(TextUtils.isEmpty(link.getQueryParameter("query")) ? "" : link.getQueryParameter("query")));
        else if (hit != null) NekoSettingsActivity.open(page, hit);
        else page.presentFragment(new NekoSettingsActivity());
        return true;
    }

    /** Our settings in the search of the official settings. */
    public static ProfileActivity.SearchAdapter.SearchResult[] settingsSearch(ProfileActivity.SearchAdapter.SearchResult[] official, BaseFragment f) {
        final ArrayList<ProfileActivity.SearchAdapter.SearchResult> all = new ArrayList<>(Arrays.asList(official));
        all.add(dataRow(R.string.NekoStreamMkv, "enableMkvRow", f));
        all.add(dataRow(R.string.NekoStreamAll, "enableAllStreamRow", f));
        all.add(new ProfileActivity.SearchAdapter.SearchResult(FIRST_SEARCH_GUID | "listBackgroundRow".hashCode() & 0x3fffffff, getString(R.string.NekoListBackgroundChange), null, getString(R.string.ChatSettings), R.drawable.msg2_discussion, () -> ListBackground.open(f)));
        for (SettingsRegistry.Hit hit : SettingsRegistry.hits()) {
            all.add(new ProfileActivity.SearchAdapter.SearchResult(FIRST_SEARCH_GUID | hit.id().hashCode() & 0x3fffffff, hit.title(), null, getString(R.string.NekoSettings), hit.setting == null ? null : hit.place(), 0, () -> NekoSettingsActivity.open(f, hit)));
        }
        return all.toArray(new ProfileActivity.SearchAdapter.SearchResult[0]);
    }

    private static ProfileActivity.SearchAdapter.SearchResult dataRow(int name, String row, BaseFragment f) {
        return new ProfileActivity.SearchAdapter.SearchResult(FIRST_SEARCH_GUID | row.hashCode() & 0x3fffffff, getString(name), row, getString(R.string.DataSettings), R.drawable.msg2_data, () -> f.presentFragment(new DataSettingsActivity()));
    }

    /** Streaming of MKV files and of all videos: Telegram has these rows only in its test versions. */
    public static final boolean STREAM_ROWS = true;

    /** May the user's own number be shown in the settings and on the own profile? */
    public static boolean showMyNumber() {
        return !Neko.hideMyNumber.on();
    }

    /** Extra login buttons on the phone number page. */
    public static void loginPhoneView(LinearLayout view, int account, Utilities.Callback<TLRPC.TL_auth_authorization> onAuthorized, Runnable onPasswordNeeded) {
        try {
            LoginExtras.attach(view, account, onAuthorized, onPasswordNeeded);
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    /** The page of the login code, below its field. */
    public static void loginCodeView(LinearLayout view) {
        LoginExtras.attachTip(view);
    }

    /** Another device has confirmed our login QR code. */
    public static void loginTokenAccepted(int account) {
        try {
            QrLoginSession.onTokenAccepted(account);
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    /** One frame of opening or closing a page; false = the official animation runs. */
    public static boolean pageStep(View front, View back, boolean open, float progress) {
        return PageMotion.step(front, back, open, progress);
    }

    public static float pageDuration(float official) {
        return PageMotion.duration(official);
    }

    /** The animation ended or was cut short. */
    public static void pageReset(View front, View back) {
        PageMotion.reset(front, back);
    }

    /** The finger swipe uses the shrinking page of the system back gesture. */
    public static boolean androidBack() {
        return PageMotion.isAndroidBack();
    }

    public static float backOffset(float fraction, float official) {
        return PageMotion.backOffset(fraction, official);
    }

    /** Telegram asks for a name only. */
    public static boolean newTheme(BaseFragment page) {
        page.presentFragment(new NewThemePage());
        return true;
    }

    /** Pages slide over the whole width, as in Telegram X. */
    public static boolean pageSlide() {
        return PageMotion.isSlide();
    }

    public static void pageUnder(View lower, float way) {
        PageMotion.under(lower, way);
    }

    public static void profileSlide(View list, float progress) {
        PageMotion.slideList(list, progress);
    }

    /** The page leaves after a back swipe or gesture. */
    public static boolean pageExit(AnimatorSet set, View page, Object layout) {
        return PageMotion.exit(set, page, layout);
    }

    // region downloads and selection

    /** Our entries in the menu of a message. */
    public static void messageMenu(ChatActivity chat, MessageObject message, MessageObject.GroupedMessages group, ArrayList<Integer> icons, ArrayList<CharSequence> items, ArrayList<Integer> options) {
        try {
            if (chat instanceof MultiChatPage) ((MultiChatPage) chat).fillMenu(message, icons, items, options);
            else MessageMenu.fill(chat, message, group, icons, items, options);
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    /** One of them was chosen. @return whether the official code has nothing to do any more */
    public static boolean messageOption(ChatActivity chat, int option, MessageObject message, MessageObject.GroupedMessages group) {
        if (!(chat instanceof MultiChatPage)) return MessageMenu.click(chat, option, message, group);
        ((MultiChatPage) chat).menuClicked(option, Collections.singletonList(message));
        return false;
    }

    public static CharSequence shortText(MessageObject message, CharSequence text, android.text.Layout layout) {
        return message == null ? text : ShortText.cut(message, text, layout);
    }

    /** true: the link was ours. */
    public static boolean shortLink(ChatActivity chat, Object span, boolean hold) {
        return ShortText.click(chat, span, hold);
    }

    public static boolean shortLink(ChatMessageCell cell, Object span, boolean hold) {
        return ShortText.click(cell, span, hold);
    }

    /** The chat jumps to this message. @return true: the jump comes again when the text is open */
    public static boolean opensText(ChatActivity chat, MessageObject message, Runnable jump) {
        return message != null && ShortText.open(chat, message, jump);
    }

    public static TLRPC.WallPaper ownWallpaper(int account, long dialogId) {
        return OwnWallpaper.of(account, dialogId);
    }

    public static boolean keepsWallpaper(File picture, Theme.OverrideWallpaperInfo info, TLRPC.WallPaper made) {
        return OwnWallpaper.keep(picture, info, made);
    }

    public static boolean isReadOnly(ChatActivity chat) {
        return ChatSettings.isReadOnly(chat);
    }

    public static boolean isReadOnly(int account, long dialogId) {
        return ChatSettings.isReadOnly(account, dialogId);
    }

    public static boolean refuses(int account, SendMessagesHelper.SendMessageParams message) {
        return ChatSettings.refuses(account, message);
    }

    public static boolean asksToWrite(ChatActivity chat) {
        return ChatSettings.askToWrite(chat) || LeaveGroup.askToReturn(chat);
    }

    public static boolean chatSettingsChanged(long dialogId) {
        return ChatSettings.takeChange(dialogId);
    }

    public static boolean downloads(int account, MessageObject message) {
        return ChatSettings.downloads(account, message);
    }

    public static boolean showsDate() {
        return ChatLook.date.on();
    }

    public static boolean repliesBySwipe() {
        return ChatLook.swipe.on();
    }

    public static boolean vibratesOnSwipe() {
        return ChatLook.swipeVibrate.on();
    }

    public static boolean copiesName() {
        return ChatLook.copyName.on();
    }

    public static String authorName(TLRPC.User user) {
        return ChatLook.name(user);
    }

    public static boolean showsAvatar(MessageObject message) {
        return ChatLook.showsAvatar(message);
    }

    public static boolean asksToJoin(ChatActivity chat, View button) {
        return ChatHabits.asksToJoin(chat, button);
    }

    public static boolean searchIcon(ChatActivity chat) {
        return ChatMenu.extra.get() != 0 && !chat.isInPreviewMode() && !(chat instanceof MultiChatPage);
    }

    public static boolean jumpsToNext() {
        return ChatHabits.nextChannel.on();
    }

    /** What is kept and comes back, a sheet or a panel, has missed the colours that changed while it was away. Asked once when it is new. */
    public static void sheetOpens(View sheet) {
        final Object seen = sheet.getTag(R.id.theme_generation);
        sheet.setTag(R.id.theme_generation, ThemeBind.generation());
        if (seen != null && (int) seen != ThemeBind.generation()) ThemeBind.updateTree(sheet, true);
    }

    public static void tabComes(BaseFragment page) {
        sheetOpens(page.getFragmentView());
        if (page.getActionBar() != null) sheetOpens(page.getActionBar());
    }

    public static boolean hidesMuteBar(ChatActivity chat) {
        return ChatHabits.hidesMuteBar(chat);
    }

    public static boolean directInMenu(TLRPC.Chat channel) {
        return ChatHabits.noMuteBar.on() && channel.broadcast_messages_allowed;
    }

    public static void chatDragged(ChatActivity chat) {
        if (ChatHabits.hideKeyboard.on() && chat.getParentActivity() != null) AndroidUtilities.hideKeyboard(chat.getParentActivity().getCurrentFocus());
    }

    public static boolean skipsLinkPreview(ChatActivityEnterView field, MessageObject editing) {
        if (field == null || editing != null || ChatHabits.linkPreview.on()) return false;
        field.setWebPage(null, false);
        return true;
    }

    public static CharSequence linkTexts(CharSequence text) {
        return ChatHabits.linkTexts(text);
    }

    public static boolean scrollsTitle() {
        return ChatHabits.titleScroll.on();
    }

    public static String count(int number) {
        return ChatHabits.count(number);
    }

    public static String members(boolean group, int members, int online) {
        return ChatHabits.members(group, members, online);
    }

    public static int bubbleKey(int radius) {
        return BubbleShape.key(radius);
    }

    public static boolean bubble(Path path, Rect bounds, boolean out, boolean grouped, boolean above, boolean below, int radius, int near) {
        return BubbleShape.build(path, bounds, out, grouped, above, below, radius, near);
    }

    public static void chatTicks() {
        Theme.chat_msgOutCheckDrawable = new Tick(Theme.chat_msgOutCheckDrawable, false, 0);
        Theme.chat_msgOutCheckSelectedDrawable = new Tick(Theme.chat_msgOutCheckSelectedDrawable, false, 0);
        Theme.chat_msgOutCheckReadDrawable = new Tick(Theme.chat_msgOutCheckReadDrawable, false, 0);
        Theme.chat_msgOutCheckReadSelectedDrawable = new Tick(Theme.chat_msgOutCheckReadSelectedDrawable, false, 0);
        Theme.chat_msgMediaCheckDrawable = new Tick(Theme.chat_msgMediaCheckDrawable, false, 0);
        Theme.chat_msgStickerCheckDrawable = new Tick(Theme.chat_msgStickerCheckDrawable, false, 0);
        Theme.chat_msgOutHalfCheckDrawable = new Tick(Theme.chat_msgOutHalfCheckDrawable, true, 0);
        Theme.chat_msgOutHalfCheckSelectedDrawable = new Tick(Theme.chat_msgOutHalfCheckSelectedDrawable, true, 0);
        Theme.chat_msgMediaHalfCheckDrawable = new Tick(Theme.chat_msgMediaHalfCheckDrawable, true, 0);
        Theme.chat_msgStickerHalfCheckDrawable = new Tick(Theme.chat_msgStickerHalfCheckDrawable, true, 0);
    }

    public static void listTicks() {
        Theme.dialogs_checkDrawable = new Tick(Theme.dialogs_checkDrawable, false, 1);
        Theme.dialogs_checkReadDrawable = new Tick(Theme.dialogs_checkReadDrawable, false, 1);
        Theme.dialogs_halfCheckDrawable = new Tick(Theme.dialogs_halfCheckDrawable, true, -.5f);
    }

    public static CharSequence timeMarks(MessageObject message, MessageObject.GroupedMessages group, CharSequence full, String official, boolean edited, int date) {
        return TimeMarks.add(message, group, full, official, edited, date);
    }

    public static void extraIcon(ChatActivity chat, ActionBarMenuItem button) {
        ChatMenu.extraIcon(chat, button);
    }

    public static ActionBarMenuItem secretIcon(ChatActivity chat, ActionBarMenu menu) {
        return ChatMenu.secretIcon(chat, menu);
    }

    /** Our rows at this place of the main list: under the archive. */
    public static List<Integer> pageRows(DialogsAdapter adapter, List<TLRPC.Dialog> dialogs, int index) {
        final int place = dialogs.get(0) instanceof TLRPC.TL_dialogFolder && dialogs.size() > 1 ? 1 : 0;
        return index == place && adapter.getDialogsType() == DialogsActivity.DIALOGS_TYPE_DEFAULT && adapter.isMainList() ? PageRow.types() : Collections.emptyList();
    }

    public static int withoutPageRows(DialogsAdapter adapter, int position) {
        int dialogs = position;
        for (int i = 0; i < Math.min(position, adapter.getItemCount()); i++) if (PageRow.isRow(adapter.getItemViewType(i))) dialogs--;
        return dialogs;
    }

    public static boolean isPageRow(int type) {
        return PageRow.isRow(type);
    }

    public static View pageRow(Context context, int type) {
        return PageRow.view(context, type);
    }

    public static boolean isPageRow(View view) {
        return view.getTag() instanceof PageRow;
    }

    public static boolean openPage(BaseFragment from, View row) {
        return PageRow.open(from, row);
    }

    public static boolean openPage(LaunchActivity activity, Intent intent) {
        return org.nekograph.feature.account.Accounts.open(activity, intent) || PageRow.open(activity, intent);
    }

    public static boolean hashtagsFromTop() {
        return HashtagsActivity.direction.get() == 1;
    }

    public static void archiveInTabs(MessagesController controller, MessagesController.DialogFilter[] tabs) {
        ListLook.addArchive(controller, tabs);
    }

    public static boolean swipesChats(int account) {
        return ListLook.swipe.on() && !(Locks.isOpen(account) && ListLook.archivesBySwipe(account));
    }

    public static boolean topicsAsMessages() {
        return ListLook.topicsAsMessages.on();
    }

    public static boolean topicsBeside() {
        return ListLook.topicsBeside.on();
    }

    /** Telegram's list of topics in the order chosen for this group. */
    public static ArrayList<TLRPC.TL_forumTopic> topics(int account, long group, ArrayList<TLRPC.TL_forumTopic> topics) {
        return TopicOrder.sort(account, group, topics);
    }

    public static void topicsMenu(ActionBarMenuItem menu, TopicsFragment page, Runnable changed) {
        TopicOrder.addTo(menu, page, changed);
    }

    public static boolean isExtraSearch() {
        return ChatMenu.isExtraSearch();
    }

    public static void chatMenu(ChatActivity chat, ActionBarMenuItem menu) {
        ChatMenu.fill(chat, menu);
    }

    /** true: the entry was ours. */
    public static boolean chatMenuClick(ChatActivity chat, int id) {
        return ChatMenu.click(chat, id);
    }

    public static void chatCell(ChatActivity chat, ChatMessageCell cell) {
        cell.nekoSide.setPage(chat);
    }

    /** Our icons in the selection bar of a chat. */
    public static void chatSelectionBar(ChatActivity chat, ActionBarMenu bar, ArrayList<View> views) {
        if (chat instanceof MultiChatPage) ((MultiChatPage) chat).selectionBarCreated(bar, views);
        else ChatSelection.create(chat, bar, views);
    }

    /** The selection has changed. */
    public static void chatSelectionChanged(ChatActivity chat, ActionBarMenu bar, SparseArray<MessageObject>[] selected) {
        if (chat instanceof MultiChatPage) ((MultiChatPage) chat).selectionChanged(bar, selected);
        else ChatSelection.update(chat, bar, selected);
    }

    /** True when the click was ours. */
    public static boolean chatSelectionClick(ChatActivity chat, int id, SparseArray<MessageObject>[] selected, Utilities.Callback<MessageObject> toggle) {
        return ChatSelection.click(chat, id, selected, toggle) || chat instanceof MultiChatPage && ((MultiChatPage) chat).iconClicked(id);
    }

    /** The three dots in the selection bar of shared media and of search. */
    public static final int SELECTION_MORE = ListSelection.MORE;

    /** The three dots and the ways to forward in the results of a search. */
    public static void selectionMenus(ActionBarMenuItem dots, ActionBarMenuItem arrow) {
        ListSelection.dots(dots);
        ForwardMenu.fill(ListSelection.mark(arrow, ListSelection.FORWARD));
    }

    /** The same in shared media. A tap in their menus has to be given back there: the header they are in knows only its own buttons. */
    public static void mediaMenus(ActionBarMenuItem dots, ActionBarMenuItem arrow, ActionBarMenuItem.ActionBarMenuItemDelegate click) {
        ListSelection.dots(dots);
        ForwardMenu.fill(arrow);
        for (ActionBarMenuItem item : new ActionBarMenuItem[]{dots, arrow}) {
            item.setOnClickListener(v -> item.toggleSubMenu());
            item.setDelegate(click);
        }
    }

    /** "Select between", in chats also "Select all". */
    public static <T extends View> T betweenIcon(T item) {
        return selectionIcon(item, ListSelection.BETWEEN);
    }

    /** Hidden until the selection has something for it. */
    public static <T extends View> T selectionIcon(T item, int id) {
        item.setVisibility(View.GONE);
        return ListSelection.mark(item, id);
    }

    /** The official "Delete" of shared media, for a hold. */
    public static void deleteIcon(View item) {
        ListSelection.mark(item, ListSelection.DELETE);
    }

    public static final int SELECT_BETWEEN = ListSelection.BETWEEN, SELECTION_QUEUE = ListSelection.DOWNLOAD, SELECTION_DETAILS = ListSelection.DETAILS;

    /** Two parts of a list, one under the other. */
    public static <T> List<T> joined(List<T> first, List<T> second) {
        final List<T> all = new ArrayList<>(first);
        all.addAll(second);
        return all;
    }

    public static void listIcons(ActionBarMenu bar, ArrayList<View> views) {
        ListSelection.icons(bar, views);
        ListSelection.allFirst(bar);
    }

    public static void listIcons(SimpleActionBarMenu bar) {
        ListSelection.icons(bar);
        ListSelection.allFirst(bar);
    }

    public static void listCount(ViewGroup bar, int count) {
        ListSelection.count(bar, count);
    }

    /** "Select between" and "Select all" in any list; true when it was one of them. */
    public static <T> boolean listClick(int id, List<? extends T> list, Utilities.CallbackReturn<T, Boolean> selected, Utilities.Callback<T> select) {
        return ListSelection.click(id, list, selected, select);
    }

    /** Cancels what the page has asked and asks anew. A request gets its page at once but is cancelled a moment later: asked in one go, the new one would be cancelled too while there is no network. */
    public static void askAnew(BaseFragment page, Runnable ask) {
        page.getConnectionsManager().cancelRequestsForGuid(page.getClassGuid());
        Utilities.stageQueue.postRunnable(() -> AndroidUtilities.runOnUIThread(() -> {
            if (!page.isFinished) ask.run();
        }));
    }

    public static MemberSelection members(BaseFragment page, SimpleActionBar bar, int type, Supplier<RecyclerListView> list, IntFunction<TLObject> row, LongFunction<TLObject> participant, Supplier<TLRPC.Chat> chat, LongConsumer remove) {
        if (type != ChatUsersActivity.TYPE_USERS && type != ChatUsersActivity.TYPE_BANNED && type != ChatUsersActivity.TYPE_KICKED) return null;
        return new MemberSelection(page, bar, type, new MemberSelection.Page() {
            @Override
            public RecyclerView list() {
                return list.get();
            }

            @Override
            public TLObject row(int position) {
                return position < 0 ? null : row.apply(position);
            }

            @Override
            public TLObject participant(long id) {
                return participant.apply(id);
            }

            @Override
            public TLRPC.Chat chat() {
                return chat.get();
            }

            @Override
            public void remove(long id) {
                remove.accept(id);
            }
        });
    }

    /** The second entry in the small menu of a blocked person. */
    public static CharSequence hideName(int account, long who) {
        return BlockedSelection.hideName(account, who);
    }

    public static void forgetExceptions(int account, List<NotificationsSettingsActivity.NotificationException> exceptions, int topic) {
        ExceptionSelection.forget(account, exceptions, topic);
    }

    public static void contactsBefore(SimpleActionBarMenu bar) {
        ContactSelection.before(bar);
    }

    public static void contactsAfter(SimpleActionBarMenu bar) {
        ContactSelection.after(bar);
    }

    public static boolean contactsClick(BaseFragment page, int id, RecyclerView.Adapter<?> list, LongSparseArray<TLRPC.User> selected, Runnable changed, Runnable close) {
        return ContactSelection.click(page, id, list, selected, changed, close);
    }

    public static void contactsChanged(BaseFragment page, SimpleActionBarMenu bar, LongSparseArray<TLRPC.User> selected) {
        ContactSelection.changed(page, bar, selected);
    }

    /** The click belongs to the selection bar of the search. */
    public static boolean isSelectionClick(int id) {
        return ListSelection.isOurs(id);
    }

    /** A click in shared media; true when it was ours. */
    public static boolean selectionClick(BaseFragment fragment, int id, SparseArray<MessageObject>[] selected, Runnable close) {
        return ListSelection.messageClick(fragment, id, flat(selected), close);
    }

    /** The same for search results. */
    public static boolean selectionClick(BaseFragment fragment, int id, Collection<MessageObject> selected, Runnable close) {
        return ListSelection.messageClick(fragment, id, selected, close);
    }

    public static void selectionChanged(BaseFragment fragment, ViewGroup bar, SparseArray<MessageObject>[] selected) {
        ListSelection.changed(fragment, bar, flat(selected));
    }

    public static void selectionChanged(BaseFragment fragment, ViewGroup bar, Collection<MessageObject> selected) {
        ListSelection.changed(fragment, bar, new ArrayList<>(selected));
    }

    private static ArrayList<MessageObject> flat(SparseArray<MessageObject>[] selected) {
        final ArrayList<MessageObject> messages = new ArrayList<>();
        for (SparseArray<MessageObject> part : selected) {
            for (int i = 0; i < part.size(); i++) messages.add(part.valueAt(i));
        }
        return messages;
    }

    /** How many messages can be selected. Telegram deletes and forwards them in parts of 100. */
    public static final int SELECT_LIMIT = 1000;

    /** Our icons in the bar of the chat list. */
    public static void mainBar(DialogsActivity fragment, ActionBarMenu menu) {
        MainBar.create(fragment, menu, false);
    }

    /** The same where a chat is chosen. */
    public static void chooserBar(DialogsActivity fragment, ActionBarMenu menu) {
        if (fragment.getClass() == DialogsActivity.class) MainBar.create(fragment, menu, true);
    }

    /** The three-dot menu of the chat list; true when it was built and shown. */
    public static boolean mainMenu(DialogsActivity fragment, ItemOptions options, View anchor) {
        Hint.MORE.done();
        try {
            MainMenu.fill(fragment, options, anchor);
            options.setDimAlpha(GlassMenu.dim(0x08));
            options.show();
            options.setTranslationY(-AndroidUtilities.dp(64));
            return true;
        } catch (Exception e) {
            FileLog.e(e);
            return false;
        }
    }

    /** Our icons come and go together with the three dots. */
    public static void mainBarVisibility(ActionBar bar, float value) {
        if (bar != null) MainBar.setVisibility(bar.createMenu(), value);
    }

    /** Is the lock button ours? */
    public static boolean hasMainBar(ActionBar bar) {
        return bar != null && bar.createMenu().getTag() instanceof MainBar;
    }

    /** The page is in front again. */
    public static void mainBarResumed(ActionBar bar) {
        if (bar != null) MainBar.onResume(bar.createMenu());
    }

    /** Bigger parts, more of them at once; 0 = leave the official values. */
    public static int downloadPart() {
        final int boost = Neko.downloadsBoost.get();
        return boost == 2 ? 1024 * 1024 : boost == 1 ? 512 * 1024 : 0;
    }

    public static int downloadRequests() {
        return Neko.downloadsBoost.get() == 2 ? 12 : 8;
    }

    /** For what is missing between two points: the server gives no part that crosses a whole MB, and what is there already would be counted twice. It may have come in smaller parts. */
    public static int fittingPart(int part, long from, long to) {
        final long fits = Long.lowestOneBit(from | to);
        return fits < 32 * 1024 ? part : (int) Math.min(part, fits);
    }

    // endregion

    /** The circle behind our mark on the welcome screen, the graphite of the icon. */
    public static final int LOGO_COLOR = 0xFF3A4654;

    /** Our name and texts on the welcome screen. */
    public static void intro(CharSequence[] titles, String[] messages) {
        titles[0] = getString(R.string.NekoName);
        final int[] own = {R.string.NekoIntro, R.string.NekoIntroFast, R.string.NekoIntroFree, R.string.NekoIntroPowerful, R.string.NekoIntroSecure};
        for (int i = 0; i < own.length; i++) messages[i] = getString(own[i]);
    }

    /** The official login wants to read calls and the phone number to type them in by itself. We never ask. */
    public static final boolean ASK_CALL_PERMISSIONS = false;

    /** Map pictures come through Telegram's own servers; Yandex and Google never see the place. */
    public static final int MAPS_BY_TELEGRAM = 2;

    /** While typing in the browser bar, every letter would go to the search engine. */
    public static boolean searchSuggestions() {
        return Neko.searchSuggestions.on();
    }

    /** True when the page is one of ours and loads its own messages. */
    public static boolean multiChatLoad(BaseFragment page, int loadIndex) {
        if (!(page instanceof MultiChatPage)) return false;
        ((MultiChatPage) page).load(loadIndex);
        return true;
    }

    /** Search mode without the official result list and search bar. */
    public static boolean isMultiChat(BaseFragment page) {
        return page instanceof MultiChatPage;
    }

    /** The number that the message of an opened picture has in its chat. */
    public static int numberInChat(ChatActivity page, MessageObject message) {
        return page instanceof MultiChatPage ? ((MultiChatPage) page).numberInChat(message) : message.getRealId();
    }

    /** Sponsored content is not requested at all. */
    public static boolean hideSponsored() {
        return Neko.hideSponsored.on();
    }

    /** With Material glass Telegram's own glass is on from the start too; the switch stays in Power Saving. */
    public static int liteDefault(int flags) {
        return org.nekograph.design.glass.Glass.on() && SharedConfig.getDevicePerformanceClass() != SharedConfig.PERFORMANCE_CLASS_LOW
                ? flags | LiteMode.FLAG_LIQUID_GLASS | LiteMode.FLAG_CHAT_BLUR : flags;
    }

    /** How much of the header the icons take, in dp. */
    public static int titleMargin(BaseFragment page, int margin) {
        return page instanceof MultiChatPage ? ((MultiChatPage) page).titleMargin(margin) : margin;
    }

    /** The bar in the place of the input. */
    public static void multiChatBar(BaseFragment page, FrameLayout bar) {
        if (page instanceof MultiChatPage) ((MultiChatPage) page).barCreated(bar);
    }

    /** The date between messages always has its year. */
    public static final boolean CHAT_DATE_YEAR = true;

    /** The title of the selection is only the number. */
    public static String selectedTitle(int count) {
        return String.valueOf(count);
    }

    public static float multiChatBarHeight(BaseFragment page, boolean target) {
        return ((MultiChatPage) page).barHeight(target);
    }

    /** The viewer's "Delete" on a page with a list of its own. */
    public static boolean deletesFromList(ChatActivity page, MessageObject message, Runnable close) {
        return page instanceof MultiChatPage && ((MultiChatPage) page).deleteShown(message, close);
    }

    public static boolean messageTapped(ChatActivity chat, View cell) {
        return chat instanceof MultiChatPage && cell instanceof ChatMessageCell && ((MultiChatPage) chat).messageTapped(((ChatMessageCell) cell).getMessageObject());
    }

    /** The word list of the server calls every app Telegram. */
    public static int ownName(int text) {
        return OwnName.isName(text) ? R.string.NekoName : text;
    }

    /** The server would offer the official app: it has another key and would stand beside this one. */
    public static void noUpdate(Browser.Progress progress) {
        if (progress != null) progress.end();
        Notes.HERE.tip(getString(R.string.NekoNoUpdate));
    }

    public static boolean hasLetters(Locale language) {
        return UzbekScreen.isChosen(language);
    }

    public static String letters(String key, String text, Locale language) {
        return UzbekScreen.text(key, text, language);
    }

    /** The language for names that Android knows: countries, days, currencies. */
    public static Locale language(Locale language) {
        return UzbekScreen.locale(language);
    }

    public static Locale dateLanguage(Locale language) {
        return UzbekScreen.dates(language);
    }

    public static DateFormatSymbols dateNames(DateFormatSymbols names, Locale language) {
        return UzbekScreen.dateNames(names, language);
    }

    public static void editTools(ChatActivity chat, org.telegram.ui.Components.ChatActivityEnterTopView bar, boolean editing) {
        org.nekograph.feature.forward.LinkTools.show(chat, bar, editing);
    }

    public static View paintButton(android.widget.LinearLayout bar, BaseFragment page, boolean story) {
        return Painting.addButton(bar, page, story);
    }

    public static View paintTools(android.widget.FrameLayout header, java.util.function.Supplier<android.graphics.Bitmap> drawn) {
        return Painting.addTools(header, drawn);
    }

    public static boolean leavesPainting() {
        return Painting.isEmpty();
    }

    public static boolean offersGradient(ChatAttachAlert panel) {
        return GradientCell.isOffered(panel);
    }

    public static boolean opensGradient(View view, ChatAttachAlert panel) {
        return GradientCell.open(view, panel);
    }

    public static boolean deletesNow(ChatActivity chat) {
        return InstantDelete.isOn(chat);
    }

    public static boolean deletesAt(ChatActivity chat, View view) {
        return InstantDelete.tap(chat, view);
    }

    public static boolean newRecorder(boolean official) {
        return official && Voice.isFine();
    }

    public static int voiceRate() {
        return Voice.recorded();
    }

    public static int recordRate(int rate) {
        return Voice.MESSAGE.rate(rate);
    }

    public static void voice(java.nio.ByteBuffer sound, int length, int rate) {
        Voice.MESSAGE.change(sound, length, rate);
    }

    public static CharSequence look(CharSequence text) {
        return edited(text, Integer.MAX_VALUE);
    }

    /** An edited text cannot become two messages, so what would make it too long is left out. */
    public static CharSequence edited(CharSequence text, int most) {
        final CharSequence clean = CleanLinks.apply(text), letters = Outgoing.fit(clean, UzbekText.outgoing(clean), most), look = Outgoing.fit(letters, Beautifier.apply(letters), most);
        return Outgoing.fit(look, LinkPreviews.apply(look), most);
    }

    /** Everything else that is sent, see {@link #look}. */
    public static void outgoing(int account, SendMessagesHelper.SendMessageParams message) {
        Outgoing.message(account, message);
    }

    public static void newCaption(int account, MessageObject message) {
        Outgoing.caption(account, message);
    }

    public static TLRPC.WebPage preview(TLRPC.WebPage page) {
        return Outgoing.preview(page);
    }

    public static boolean keepsRecording(boolean video) {
        return SendConfirm.keepsRecording(video);
    }

    public static boolean askText(ChatActivity chat, CharSequence text, Runnable go) {
        return SendConfirm.text(chat, text, go);
    }

    public static boolean askMedia(ChatActivity chat, Object media, String query, Object parent, SendConfirm.Send send) {
        return SendConfirm.media(chat, media, query, parent, send);
    }

    public static DraftsView draftTexts(ChatActivity chat, Runnable openSearch) {
        return new DraftsView(chat, openSearch);
    }

    /** The gear is where Telegram has its own round buttons of the panel, and looks like one of them. */
    public static void draftSettings(DraftsView drafts, android.widget.FrameLayout bar, android.widget.ImageView like) {
        if (drafts == null) return;
        drafts.settings.setColorFilter(like.getColorFilter());
        org.telegram.ui.Components.ScaleStateListAnimator.apply(drafts.settings);
        bar.addView(drafts.settings, LayoutHelper.createFrame(48, 48, Gravity.BOTTOM | Gravity.LEFT, 2, 0, 2, 0));
    }

    public static boolean openDrafts(ChatActivityEnterView input) {
        input.showEmojiView();
        if (input.getEmojiView() != null) input.getEmojiView().switchToDrafts(null);
        return input.getEmojiView() != null;
    }

    public static boolean plainBubbles(ChatActivity chat) {
        return chat instanceof MultiChatPage && ((MultiChatPage) chat).isPlain();
    }

    public static boolean sendTyped(ChatActivity chat) {
        return chat instanceof MultiChatPage && ((MultiChatPage) chat).sendTyped();
    }

    /** The line under the title; null for the official one. */
    public static CharSequence multiChatNote(ChatActivity chat) {
        return chat instanceof MultiChatPage ? ((MultiChatPage) chat).pageNote() : null;
    }

    /** True when the page has filled its own empty view. */
    public static boolean multiChatEmpty(BaseFragment page, FrameLayout container) {
        if (!(page instanceof MultiChatPage)) return false;
        ((MultiChatPage) page).emptyViewCreated(container);
        return true;
    }

    /** Rows of ours show their whole description instead of one cut line. */
    public static final Object WRAP = new Object();

    // T: tabs of the chat list

    public static ArrayList<MessagesController.DialogFilter> tabs(int account, ArrayList<MessagesController.DialogFilter> folders) {
        return Tabs.shown(account, folders);
    }

    public static MessagesController.DialogFilter folder(int account, int id) {
        return Tabs.byId(account, id);
    }

    public static void sortTab(int account, MessagesController.DialogFilter filter, ArrayList<TLRPC.Dialog> dialogs) {
        Tabs.sort(account, filter, dialogs);
    }

    public static float tabMargin(org.telegram.ui.Components.FilterTabsView bar) {
        final TabLook look = TabLook.of(bar);
        return look == null ? 24 : look.gap();
    }

    /** What each tab gets so that all of them fill the bar, or fit on it. */
    public static int tabExtra(org.telegram.ui.Components.FilterTabsView bar, int extra, int left, int count) {
        final TabLook look = TabLook.of(bar);
        return look != null && look.fits() ? left / count : extra;
    }

    public static boolean tabsBelow(org.telegram.ui.Components.FilterTabsView bar) {
        return bar != null && Tabs.place.get() == 1 && TabCounters.knows(bar);
    }

    /** The room a tab bar at the bottom takes from the list. */
    public static int bottomTabs(org.telegram.ui.Components.FilterTabsView bar) {
        return tabsBelow(bar) && bar.getVisibility() == View.VISIBLE ? (int) (AndroidUtilities.dp(tabHeight(bar) + 7) * bar.getAlpha()) : 0;
    }

    public static boolean placeTabs(org.telegram.ui.Components.FilterTabsView bar, int bottom, float slide) {
        if (!tabsBelow(bar)) return false;
        bar.setTranslationY(((View) bar.getParent()).getHeight() - bottom - bar.getMeasuredHeight() + AndroidUtilities.dp(7) - bar.getTop() - slide);
        return true;
    }

    public static int tabHeight(org.telegram.ui.Components.FilterTabsView bar) {
        return TabCounters.knows(bar) ? Tabs.height.get() : 36;
    }

    /** Returns the height of a counter. */
    public static float tabsResize(org.telegram.ui.Components.FilterTabsView bar, View list, android.graphics.Paint counter) {
        if (!TabCounters.knows(bar)) return 17.333f;
        final int height = AndroidUtilities.dp(tabHeight(bar));
        if (list.getLayoutParams().height != height) {
            list.getLayoutParams().height = height;
            list.requestLayout();
        }
        if (bar.getBackground() instanceof BlurredBackgroundDrawable) ((BlurredBackgroundDrawable) bar.getBackground()).setRadius(height / 2f);
        counter.setTextSize(AndroidUtilities.dpf2(Tabs.counterSize.get()));
        return 17.333f * Tabs.counterSize.get() / 11f;
    }

    public static CharSequence tabTitle(int account, org.telegram.ui.Components.FilterTabsView bar, int id, MessagesController.DialogFilter filter, CharSequence name) {
        return TabTitle.of(account, bar, id, filter, name);
    }

    public static int tabTitleWidth(CharSequence title, int measured) {
        return TabTitle.width(title, measured);
    }

    public static int tabCounter(org.telegram.ui.Components.FilterTabsView bar, int account, int tab, int folder) {
        return TabCounters.get(bar, account, tab, folder == 1);
    }

    /** The tab beside this one; behind the last comes the first. */
    public static int nextTab(org.telegram.ui.Components.FilterTabsView bar, int position, int count) {
        final TabLook look = TabLook.of(bar);
        return look != null && look.infinite.on() && count > 1 ? (position + count) % count : position;
    }

    public static boolean tabsInfinite(org.telegram.ui.Components.FilterTabsView bar) {
        return bar != null && bar.getTabsCount() > 1 && TabLook.LIST.infinite.on();
    }

    public static void tabsReordered(org.telegram.ui.Components.FilterTabsView bar, int account) {
        if (TabCounters.knows(bar)) Tabs.saveOrder(account);
    }

    public static boolean savedLocally(BaseFragment fragment, MessagesController.DialogFilter filter, Runnable done) {
        return Tabs.savedLocally(fragment.getCurrentAccount(), filter, done);
    }

    public static ItemOptions tabMenu(DialogsActivity f, android.view.View tab, int index, Runnable reorder, Utilities.Callback<MessagesController.DialogFilter> delete, Utilities.Callback<ArrayList<TLRPC.Dialog>> read) {
        final ArrayList<MessagesController.DialogFilter> tabs = f.getMessagesController().getDialogFilters();
        return index < 0 || index >= tabs.size() ? null : TabMenu.show(f, tab, tabs.get(index), reorder, delete, read);
    }

    /** The delete sign of a tab, also while the tabs are put in order: one of ours is only hidden. */
    public static boolean hidesTab(DialogsActivity f, org.telegram.ui.Components.FilterTabsView bar, MessagesController.DialogFilter tab) {
        if (bar.isEditing()) Tabs.saveOrder(f.getCurrentAccount());
        if (!(tab instanceof LocalTab)) return false;
        TabMenu.askHide(f, tab);
        return true;
    }

    /** On the thread of the database. */
    public static void chatRead(int account) {
        TabCounters.chatRead(account);
    }

    public static boolean archiveTabs(int type, int folder) {
        return type == DialogsActivity.DIALOGS_TYPE_DEFAULT && folder == 1 && Tabs.show.on() && Tabs.archive.on();
    }

    public static ArrayList<TLRPC.Dialog> archiveTab(int account, int index) {
        return Tabs.archived(account, index);
    }

    public static void pinMoved(int account, ArrayList<TLRPC.Dialog> shown, int type, int folder, TLRPC.Dialog from, TLRPC.Dialog to) {
        Tabs.pinMoved(account, shown, type, folder, from, to);
    }

    public static int startTab(int account, ArrayList<MessagesController.DialogFilter> tabs) {
        return Tabs.startIndex(account, tabs);
    }

    /** The place of "All chats", or of the tab that stands first without it. */
    public static int homeTab(ArrayList<MessagesController.DialogFilter> tabs) {
        return TabLook.LIST.first(tabs.size());
    }

    public static int homeTab(org.telegram.ui.Components.FilterTabsView bar) {
        final TabLook look = TabLook.of(bar);
        return look == null ? 0 : look.first(bar.getTabsCount());
    }

    /** A finger moves a tab only among its own kind. to: -1 while it is only lifted. */
    public static boolean tabStays(org.telegram.ui.Components.FilterTabsView bar, int from, int to) {
        if (!TabCounters.knows(bar)) return false;
        final ArrayList<MessagesController.DialogFilter> tabs = MessagesController.getInstance(UserConfig.selectedAccount).getDialogFilters();
        return from < 0 || from >= tabs.size() || to >= tabs.size() || !Tabs.canMove(tabs.get(from), tabs.get(to < 0 ? from : to));
    }

    public static void tabLeft(int account, int index) {
        Tabs.saveLast(account, index);
    }

    public static boolean isLocalTab(int account, int index) {
        final ArrayList<MessagesController.DialogFilter> tabs = MessagesController.getInstance(account).getDialogFilters();
        return index >= 0 && index < tabs.size() && tabs.get(index) instanceof LocalTab;
    }

    // S16: the bar of selected chats

    public static ActionBarMenu chatActions(ActionBarMenu bar, ArrayList<View> views, org.telegram.ui.ActionBar.ActionBar parent, Runnable muteHold) {
        ListSelection.icons(bar, views);
        return ChatActions.build(bar, views, parent, muteHold);
    }

    public static void chatActionsUpdate(BaseFragment page, ViewGroup bar, ArrayList<Long> selected, int[] can, View pin, View pin2, View archive, View archive2, View delete, View read, View clear, View block, View toFolder, View fromFolder) {
        ChatActions.update(page, bar, selected, can, pin, pin2, archive, archive2, delete, read, clear, block, toFolder, fromFolder);
    }

    public static boolean chatActionClick(BaseFragment page, int id, ArrayList<Long> selected, Runnable close, LongConsumer preview) {
        return ChatActions.click(page, id, selected, close, preview);
    }

    // T17: the page of the folders

    public static ArrayList<MessagesController.DialogFilter> allTabs(int account) {
        return Tabs.all(account);
    }

    public static void swapTabs(int account, MessagesController.DialogFilter a, MessagesController.DialogFilter b) {
        Tabs.swap(account, a, b);
    }

    public static void mainTabFirst(int account) {
        Tabs.mainFirst(account);
    }

    /** Where it is shown; true when the folder has no other options. */
    public static boolean folderOptions(ItemOptions options, BaseFragment page, MessagesController.DialogFilter filter, Runnable changed) {
        options.add(R.drawable.neko_preview, getString(R.string.NekoTabPlaces), () -> TabMenu.places(page, filter, changed));
        return filter instanceof LocalTab;
    }

    /** There is nothing else to set in a folder of ours. */
    public static boolean folderClick(BaseFragment page, MessagesController.DialogFilter filter, Runnable changed) {
        if (!(filter instanceof LocalTab)) return false;
        TabMenu.places(page, filter, changed);
        return true;
    }

    /** The bar renames its first tab when there is little room; the icon stays. */
    public static CharSequence firstTab(org.telegram.ui.Components.FilterTabsView bar, int id, CharSequence title) {
        final int account = UserConfig.selectedAccount;
        final ArrayList<MessagesController.DialogFilter> tabs = MessagesController.getInstance(account).getDialogFilters();
        return TabCounters.knows(bar) && id >= 0 && id < tabs.size() && tabs.get(id).isDefault() ? TabTitle.of(account, bar, id, tabs.get(id), title) : title;
    }

    public static org.nekograph.feature.chatbar.ChatBars chatBars(org.telegram.ui.ChatActivity page, FrameLayout content, org.telegram.ui.ActionBar.Theme.ResourcesProvider colors,
                                                                  org.telegram.ui.Components.blur3.BlurredBackgroundDrawableViewFactory glass,
                                                                  org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundColorProvider round, Runnable panelChanged) {
        return org.nekograph.feature.chatbar.ChatBars.attach(page, content, colors, glass, round, panelChanged);
    }

    public static boolean newsWanted() {
        return Neko.newsTab.on();
    }

    public static String listTitle(int account) {
        return ListTitle.of(account, -1);
    }

    public static void listTitleChanged(ActionBar bar, org.telegram.ui.Stories.DialogStoriesCell stories, android.graphics.drawable.Drawable status, int account, int tab) {
        ListTitle.update(bar, stories, status, account, tab);
    }

    public static CharSequence storiesTitle(View stories, int account, CharSequence official) {
        return ListTitle.overStories(stories, account, official);
    }

    public static void titleEffect(ActionBar bar, android.graphics.Canvas canvas) {
        Holiday.draw(Holiday.title, bar, bar, canvas);
    }

    public static boolean holidayTitle() {
        return Holiday.byDate(Holiday.title);
    }

    /** Returns true: Telegram's own snow, which only the title of the chat list can start, does not fall. */
    public static boolean chatEffect(View owner, View over, android.graphics.Canvas canvas) {
        if (over != null && LiteMode.isEnabled(LiteMode.FLAG_CHAT_BACKGROUND)) Holiday.draw(Holiday.chat, owner, over, canvas);
        return true;
    }

    public static boolean listStories() {
        return ListLook.stories.on();
    }

    public static int photoSide() {
        return MediaHabits.SIDES[MediaHabits.photoSide.get()];
    }

    public static int photoQuality() {
        return MediaHabits.photoQuality.get();
    }

    /** What the other side has chosen for the chat is not shown there. */
    public static boolean onlyOwnWallpaper(long dialogId) {
        return MediaHabits.noThemes.on() || DialogObject.isEncryptedDialog(dialogId);
    }

    /** The calendar that dates are shown in. */
    public static Calendar calendar() {
        return PersianCalendar.now();
    }

    public static FastDateFormat dates(FastDateFormat usual) {
        return PersianCalendar.dates(usual);
    }

    public static String[] months(String[] usual) {
        return PersianCalendar.months(usual);
    }

    public static String month(int month, String usual) {
        return PersianCalendar.month(month, usual);
    }

    public static void nameMonths(NumberPicker wheel) {
        PersianCalendar.nameMonths(wheel);
    }

    /** A birthday in the calendar of the app, and back in that of Telegram. */
    public static TL_account.TL_birthday birthdayShown(TL_account.TL_birthday birthday) {
        return PersianCalendar.shown(birthday);
    }

    public static TL_account.TL_birthday birthdayChosen(TL_account.TL_birthday wheels, TL_account.TL_birthday before) {
        return PersianCalendar.chosen(wheels, before);
    }

    /** Days of a month, which counts from 0. */
    public static int monthLength(int year, int month, int usual) {
        return PersianCalendar.monthLength(year, month, usual);
    }

    public static boolean seconds() {
        return General.seconds.on();
    }

    public static boolean tabletMode() {
        return General.tablet.on();
    }

    /** Kilobytes, a power of two. */
    public static int uploadChunk(int official) {
        return General.boostUpload.on() ? official * 2 : official;
    }

    /** As many connections as with Premium. */
    public static boolean fastUpload(boolean premium) {
        return premium || General.boostUpload.on();
    }

    public static boolean statusDot() {
        return General.statusDot.on();
    }

    public static boolean statusDot(Canvas canvas, int account, TLRPC.User user, RectF photo, boolean covered, Theme.ResourcesProvider colors) {
        if (user != null && !covered) StatusDot.draw(canvas, account, user, photo, colors);
        return user != null;
    }

    /** The same for a row whose picture is a view, right after that was drawn. around: the colour behind the row. */
    public static boolean statusDot(Canvas canvas, int account, Object person, View photo, int around, Theme.ResourcesProvider colors) {
        if (!(person instanceof TLRPC.User)) return false;
        StatusDot.draw(canvas, account, (TLRPC.User) person, photo, around, colors);
        return true;
    }

    /** The circle belongs to the row, not to the picture that draws itself again. */
    public static void statusChanged(View row, int mask) {
        if ((mask & MessagesController.UPDATE_MASK_STATUS) != 0 && General.statusDot.on()) row.invalidate();
    }

    public static void messageDot(Canvas canvas, MessageObject message, ImageReceiver photo, Theme.ResourcesProvider colors) {
        if (message == null || !General.statusDot.on()) return;
        PHOTO.set(photo.getImageX(), photo.getImageY(), photo.getImageX2(), photo.getImageY2());
        StatusDot.draw(canvas, message.currentAccount, MessagesController.getInstance(message.currentAccount).getUser(message.getFromChatId()), PHOTO, colors);
    }

    public static boolean pictureTouch(RecyclerListView list, View cell, float x, float y) {
        return PictureTouch.tap(list, cell, x, y);
    }

    public static void memberMessages(BaseFragment page, long chat, long member) {
        MemberMenu.messages(page, chat, member);
    }

    public static void memberMedia(BaseFragment page, long chat, long member) {
        MemberMenu.media(page, chat, member);
    }

    public static void memberUsername(BaseFragment page, long member) {
        MemberMenu.username(page, member);
    }

    public static boolean hasUsername(TLRPC.User member) {
        return MemberMenu.hasUsername(member);
    }

    public static boolean isRightToLeft(boolean language) {
        return General.isRightToLeft(language);
    }

    public static CharSequence tabName(CharSequence title) {
        return IconTitle.nameOf(title);
    }

    public static boolean songCovers() {
        return Neko.songCovers.on();
    }

    public static TextPaint paint(TextPaint paint) {
        return Fonts.paint(paint);
    }

    public static void themePaints(TextPaint probe) {
        Fonts.theme(probe);
    }

    public static String folder() {
        return Storage.folder();
    }

    public static String fileName(TLRPC.Document document) {
        return Storage.nameOf(document);
    }

    public static Typeface font(String asset) {
        return Fonts.replacing(asset);
    }

    public static int notifyIcon() {
        return General.notifyIcon();
    }

    public static String videoLabel(String length, MessageObject message) {
        return message.getSize() > 0 ? length + " - " + AndroidUtilities.formatFileSize(message.getSize()) : length;
    }

    public static boolean passcodeWallpaper() {
        return General.passcodeWallpaper.on();
    }

    public static boolean calls() {
        return !General.noCalls.on();
    }

    public static int inputSize() {
        return ChatLook.inputSize.get();
    }

    /** Photos beside messages; the chat list has its own numbers. */
    public static int photoRadius() {
        return ChatLook.photoRadius.get();
    }

    public static int photoSize() {
        return ChatLook.photoSize.get();
    }

    public static int photoMargin() {
        return ChatLook.photoMargin.get();
    }

    public static int photoSpace() {
        return photoSize() + photoMargin();
    }

    public static int avatarRadius() {
        return ListLook.avatarRadius.get();
    }

    public static int avatarSize() {
        return ListLook.avatarSize.get();
    }

    public static int avatarMargin() {
        return ListLook.avatarMargin.get();
    }

    /** Up to there a touch means the picture of a row. Topics have one of their own size. */
    public static int avatarEnd(org.telegram.ui.Cells.DialogCell row) {
        return !row.drawAvatar ? 60 : avatarSize() == 0 ? 0 : row.avatarStart + avatarSize() - 3;
    }

    /** official is the size Telegram uses in this row: 52, or 56 in rows with three lines. */
    public static void avatarRect(RectF rect, int left, int top, int official) {
        final int size = AndroidUtilities.dp(avatarSize() + official - 52);
        final int y = top + (AndroidUtilities.dp(official) - size) / 2;
        rect.set(left, y, left + size, y + size);
    }

    public static boolean listDownloads() {
        return ListLook.downloads.on();
    }

    public static boolean listContacts() {
        return !ListLook.noContacts.on();
    }

    public static boolean tabsBySwipe() {
        return TabLook.LIST.swipe.on();
    }

    public static String clearedText() {
        return ListLook.clearedText();
    }

    /** Holding the picture of a chat. False: Telegram's own preview opens. */
    public static boolean chatPreview(DialogsActivity page, long dialogId, boolean unread, android.os.Bundle args, Runnable read, java.util.function.IntConsumer act) {
        return org.nekograph.feature.chatlist.ChatPreviewSheet.hold(page, dialogId, unread, args, read, act);
    }

    /** From the menu of a selected chat or from the search. */
    public static void openPreview(DialogsActivity page, long dialogId, Runnable read, java.util.function.IntConsumer act) {
        org.nekograph.feature.chatlist.ChatPreviewSheet.open(page, dialogId, read, act);
    }

    /** False: holding the picture of a chat selects it. */
    public static boolean peeks(int account, android.view.View cell, boolean ownOnly) {
        return org.nekograph.feature.chatlist.ChatPreviewSheet.peeks(account, (org.telegram.ui.Cells.DialogCell) cell, ownOnly);
    }

    public static boolean peeksFound(DialogsActivity page, android.view.View cell, float x, float y) {
        return org.nekograph.feature.chatlist.ChatPreviewSheet.peeksFound(page, cell, x, y);
    }

    public static boolean menuReactions() {
        return MediaHabits.reactions.on();
    }

    public static boolean showsSendAs() {
        return MediaHabits.sendAs.on();
    }

    public static boolean showsBotButton(long dialogId) {
        return dialogId > 0 || MediaHabits.botButton.on();
    }

    public static boolean attachCamera() {
        return MediaHabits.attachCamera.on();
    }

    public static boolean stopsMusic(ArrayList<MessageObject> list, int next) {
        return MediaHabits.stopsMusic(list, next);
    }

    public static boolean keepsNextMusic() {
        return MediaHabits.keepNext.on();
    }

    public static boolean loadsNextPhoto() {
        return MediaHabits.nextPhoto.on();
    }

    public static boolean playsOutside(MessageObject message, Activity activity) {
        return MediaHabits.playsOutside(message, activity);
    }

    public static boolean startsInWindow() {
        return SmallWindow.take();
    }

    /** Whether a photo, video or GIF that is wider than high takes the whole width. */
    public static boolean widensMedia() {
        return MediaHabits.wideMedia.on();
    }

    public static float roundVideoShare() {
        return MediaHabits.wideMedia.on() ? 0.7f : 0.6f;
    }

    public static int emojiSize(int size) {
        return EmojiHabits.size(size);
    }

    public static boolean hidesEmojiPacks() {
        return EmojiHabits.noPacks.on();
    }

    public static RecyclerView.OnItemTouchListener textPinch(ChatActivity chat) {
        return new TextPinch(chat);
    }

    public static boolean noGreeting() {
        return MediaHabits.noGreeting.on();
    }

    public static CameraFacing roundCamera(CameraFacing last) {
        return MediaHabits.roundCamera(last);
    }

    public static boolean asksCamera(ViewGroup window, Theme.ResourcesProvider colors, View button) {
        return MediaHabits.asksCamera(window, colors, button);
    }

    public static boolean loadsRound(TLRPC.Message message) {
        return MediaHabits.loadsRound(message);
    }

    // quick links

    /** A long press on the Chats tab. */
    public static boolean quickLinks(BaseFragment page, android.view.View tab) {
        return org.nekograph.feature.links.QuickLinksMenu.open(page, tab);
    }

    // no usage reports

    public static boolean noReports() {
        return true;
    }

    // protected chats

    /** @return null when nothing is protected; otherwise they are sent as new ones: 0 or why the chat did not take all of them */
    public static Integer resend(int account, ArrayList<MessageObject> messages, long chat, boolean noName, boolean noCaption, boolean notify, int date, int repeat, MessageObject topic, long stars, long monoForum) {
        final MessageCopies how = MessageCopies.of(noName, noCaption, notify, date, repeat, topic, stars, monoForum);
        return how.resend(account, messages, chat) ? (Integer) how.result : null;
    }

    /** The server says that the chat is protected. @return whether they are sent as new ones instead */
    public static boolean refused(int account, TLRPC.TL_error error, TLRPC.TL_messages_forwardMessages request, ArrayList<MessageObject> messages, ArrayList<MessageObject> sent, ArrayList<TLRPC.Message> rows, long chat, int repeat, MessageObject topic, long stars, long monoForum) {
        return MessageCopies.of(request.drop_author, request.drop_media_captions, SendConfirm.flag(!request.silent), request.schedule_date, repeat, topic, stars, monoForum).refused(account, error, request, messages, sent, rows, chat);
    }

    public static boolean keepsOrder(MessageObject message) {
        return MessageCopies.keepsOrder(message);
    }

    /** @return whether nothing is left of an album that waits for older messages */
    public static boolean withdraw(int account, int id, ArrayList<MessageObject> album, ArrayList<String> paths, ArrayList<Object> sources, TLObject request) {
        return MessageCopies.withdraw(account, id, album, paths, sources, request);
    }

    public static boolean isIn(java.util.Collection<? extends java.util.Collection<?>> lists, Object one) {
        for (java.util.Collection<?> list : lists) if (list.contains(one)) return true;
        return false;
    }

    /** A chat that is scrolled or closed does not stop what is loaded to be saved or sent. */
    public static boolean keepsLoading(int account, String file) {
        return MediaFile.keeps(account, file);
    }

    /** But the user does. */
    public static void stopsLoading(MessageObject message) {
        MediaFile.stop(message);
    }

    public static void arrived(int account, long dialog, ArrayList<MessageObject> messages) {
        AutoSave.came(account, dialog, messages);
    }

    public static void storySeen(int account, long dialog, TL_stories.StoryItem story) {
        AutoSave.seen(account, dialog, story);
    }

    /** Any thread. */
    public static void groupMoved(int account, TLRPC.Chat group) {
        final long to = -group.migrated_to.channel_id;
        if (to == 0) return;
        Locks.moved(account, -group.id, to);
        ChatFlags.move(account, -group.id, to);
    }

    public static boolean allowsPhotos(MessageObject message) {
        return Protection.allowsPhotos(message);
    }

    // files for other apps

    public static android.net.Uri saveFile(int type, File file, String name) {
        return FileSave.save(type, file, name);
    }

    public static void saveFiles(ArrayList<MessageObject> messages, org.telegram.messenger.MessagesStorage.IntCallback saved) {
        FileSave.save(messages, count -> {
            if (saved != null) saved.run(count);
        });
    }

    /** From the media viewer and the music player. */
    public static boolean saveShown(java.util.List<MessageObject> messages, android.widget.FrameLayout box, Theme.ResourcesProvider colors) {
        return FileSave.save(messages, FileSave.Place.GALLERY, Notes.over(box, colors));
    }

    public static boolean blockReport(int account, org.telegram.tgnet.TLObject request, org.telegram.tgnet.RequestDelegate done, org.telegram.tgnet.RequestDelegateTimestamp doneAt) {
        return org.nekograph.core.NoReports.block(request, done, doneAt) || org.nekograph.feature.ghost.Ghost.block(account, request, done, doneAt);
    }

    public static boolean feedAction(org.telegram.messenger.FeedTelemetry.Event event) {
        return org.nekograph.core.NoReports.isAction(event);
    }

    // categories

    public static boolean inCategory(DialogsActivity page, int account, int folder) {
        return folder == 0 && page.getClass() == DialogsActivity.class && !Locks.isOpen(account) && Categories.active(account) != Categories.ALL;
    }

    public static ArrayList<TLRPC.Dialog> categoryChats(int account, ArrayList<TLRPC.Dialog> dialogs) {
        return Categories.filter(account, dialogs);
    }

    // forwarding

    public static boolean forward(ChatActivity chat, SparseArray<MessageObject>[] selected) {
        return ForwardSheet.open(chat, ChatSelection.all(selected), null, chat::clearSelectionMode);
    }

    public static boolean forward(ChatActivity chat, MessageObject message, MessageObject.GroupedMessages album) {
        return ForwardSheet.open(chat, album != null ? new ArrayList<>(album.messages) : new ArrayList<>(java.util.Collections.singletonList(message)), null, () -> {});
    }

    /** null for a sheet that has to behave as the official one */
    private static ForwardSheet own(ShareAlert sheet) {
        return sheet instanceof ForwardSheet && ((ForwardSheet) sheet).isOurs() ? (ForwardSheet) sheet : null;
    }

    public static void forwardButton(ShareAlert sheet, org.telegram.ui.Components.ChatActivityEnterView.SendButton button) {
        final ForwardSheet own = own(sheet);
        if (own != null) own.setSendButton(button);
    }

    public static void forwardSchedule(ShareAlert sheet, org.telegram.ui.ActionBar.ActionBarPopupWindow.ActionBarPopupWindowLayout menu, Runnable close) {
        final ForwardSheet own = own(sheet);
        if (own != null) own.addSchedule(menu, close);
    }

    public static int forwardDate(ShareAlert sheet) {
        final ForwardSheet own = own(sheet);
        return own == null ? 0 : own.scheduleDate();
    }

    public static int forwardRepeat(ShareAlert sheet) {
        final ForwardSheet own = own(sheet);
        return own == null ? 0 : own.scheduleRepeat();
    }

    public static boolean isForwardSheet(ShareAlert sheet) {
        return own(sheet) != null;
    }

    public static void forwardSwitches(ShareAlert sheet, FrameLayout header, org.telegram.ui.Components.FragmentSearchField search) {
        final ForwardSheet own = own(sheet);
        if (own != null) own.addSwitches(header, search);
    }

    public static int forwardHeader(ShareAlert sheet, int official) {
        final ForwardSheet own = own(sheet);
        return own == null ? official : official + own.extraHeight();
    }

    /** The topics of a group come over the chats or go. @param chats how much of the chats is to be seen, 0 to 1 */
    public static void forwardTopics(ShareAlert sheet, float chats) {
        final ForwardSheet own = own(sheet);
        if (own != null) own.fadeHeader(chats);
    }

    public static void forwardChats(ShareAlert sheet, ArrayList<TLRPC.Dialog> chats) {
        final ForwardSheet own = own(sheet);
        if (own != null) own.filter(chats);
    }

    public static boolean canSendCopies(ShareAlert sheet, ArrayList<MessageObject> messages) {
        final ForwardSheet own = own(sheet);
        return own != null && own.canSendCopies(messages);
    }

    public static int sendCopies(ShareAlert sheet, ArrayList<MessageObject> messages, long chat, boolean notify, MessageObject topic, long stars, long monoForum) {
        return ((ForwardSheet) sheet).sendCopies(messages, chat, notify, topic, stars, monoForum);
    }

    /** Whether our sheet cares for the note "forwarded to ...". */
    public static boolean forwarded(ShareAlert sheet, int count, boolean showToast) {
        final ForwardSheet own = own(sheet);
        if (own != null) own.sent(count, showToast);
        return own != null;
    }

    public static int forwardRows(ShareAlert sheet, int chats, int official) {
        final ForwardSheet own = own(sheet);
        return own == null ? official : own.rowsHeight(chats, official);
    }

    /** The row for a story in a list, or what is shown instead of the chats when there are none. */
    public static View forwardExtra(ShareAlert sheet, boolean story) {
        return story ? ((ForwardSheet) sheet).createStory() : ((ForwardSheet) sheet).createEmpty();
    }

    /** What goes with things of another app: the text that stands in the field of the list of chats now. alone: there is nothing but the text. */
    public static CharSequence sharedText(DialogsActivity page, CharSequence text, boolean alone) {
        if (page == null || !page.hasSharedMediaEntries() && !page.hasSharedTextOrLink()) return text;
        final CharSequence field = page.getSharedMediaCaption();
        return field == null && alone ? text : field;
    }

    /** The list of chats has changed. @return whether our sheet cares for that */
    public static boolean forwardLoaded(ShareAlert sheet) {
        final ForwardSheet own = own(sheet);
        if (own != null) own.loadMore();
        return own != null;
    }

    public static void forwardSwipes(ShareAlert sheet, org.telegram.ui.Components.RecyclerListView list) {
        final ForwardSheet own = own(sheet);
        if (own != null) own.onList(list);
    }

    public static boolean forwardList(ShareAlert sheet) {
        final ForwardSheet own = own(sheet);
        return own != null && own.isList();
    }

    public static View forwardRow(ShareAlert sheet) {
        final ForwardSheet own = own(sheet);
        return own == null ? null : own.createRow();
    }

    public static boolean bindForwardRow(ShareAlert sheet, View row, TLRPC.Dialog dialog) {
        final ForwardSheet own = own(sheet);
        return own != null && own.bindRow(row, dialog);
    }

    public static boolean isForwardRow(View row, long dialog) {
        return row instanceof org.telegram.ui.Cells.DialogCell && ((org.telegram.ui.Cells.DialogCell) row).getDialogId() == dialog;
    }

    public static boolean hideSender(ShareAlert sheet, boolean official) {
        final ForwardSheet own = own(sheet);
        return own == null ? official : own.hidesSender();
    }

    public static boolean hideCaption(ShareAlert sheet) {
        final ForwardSheet own = own(sheet);
        return own != null && own.hidesCaption();
    }
}
