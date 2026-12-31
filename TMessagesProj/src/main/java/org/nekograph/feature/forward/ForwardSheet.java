package org.nekograph.feature.forward;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.PorterDuff;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.collection.LongSparseArray;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.nekograph.core.Setting;
import org.nekograph.design.Hint;
import org.nekograph.design.Press;
import org.nekograph.design.glass.GlassMenu;
import org.nekograph.feature.categories.Categories;
import org.nekograph.feature.categories.Category;
import org.nekograph.feature.kept.Protection;
import org.nekograph.feature.lock.Locks;
import org.nekograph.feature.tabs.TabBorder;
import org.nekograph.feature.tabs.TabLook;
import org.nekograph.feature.tabs.TabTitle;
import org.nekograph.feature.tabs.Tabs;
import org.telegram.messenger.AccountInstance;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesController.DialogFilter;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ActionBar.ActionBarPopupWindow;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Cells.DialogCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.AlertsCreator;
import org.telegram.ui.Components.Bulletin;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.ChatActivityEnterView;
import org.telegram.ui.Components.FilterTabsView;
import org.telegram.ui.Components.Forum.ForumUtilities;
import org.telegram.ui.Components.FragmentSearchField;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.ShareAlert;
import org.telegram.ui.Components.StickerEmptyView;
import org.telegram.ui.Components.Switch;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.PhotoViewer;
import org.telegram.ui.WrappedResourceProvider;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The official share sheet with the switches "Quote" (who wrote it) and "Caption", folder tabs and categories; sends to many chats at once. */
public class ForwardSheet extends ShareAlert {

    public static final Setting many = Setting.toggle("forward_many", R.string.NekoFwdMany, true).info(R.string.NekoFwdManyInfo);
    public static final Setting quote = Setting.toggle("forward_quote", R.string.Quote, true).when(() -> false);
    public static final Setting caption = Setting.toggle("forward_caption", R.string.Caption, true).when(() -> false);

    public static final Setting album = Setting.toggle("forward_album", R.string.NekoFwdAlbum, false).when(() -> false);
    public static final Setting tabs = Setting.toggle("forward_tabs", R.string.NekoFwdTabs, true).when(many::on);
    public static final Setting startTab = Tabs.startPick("forward_start_tab").when(() -> many.on() && tabs.on());
    public static final Setting confirm = Setting.toggle("forward_confirm", R.string.NekoFwdConfirm, false).info(R.string.NekoFwdConfirmInfo).when(many::on);
    public static final Setting categoryButton = Setting.toggle("forward_category_button", R.string.NekoFwdCategory, true).when(many::on);
    public static final Setting contactTab = Setting.toggle("forward_contact_tab", R.string.NekoFwdContacts, true).when(() -> many.on() && tabs.on());
    public static final Setting lastTab = Setting.text("forward_last_tab", 0, "").perAccount().when(() -> false);
    public static final Setting asList = Setting.toggle("forward_list", R.string.NekoFwdList, true).when(() -> false);
    private static final String CONTACTS = "contacts";
    private static final int TABS_HEIGHT = 50, EMPTY_HEIGHT = 200, ASK_ABOVE = 10, NEAR_END = 10;
    /** Beside the ids of {@link Categories}: chats that belong to this account, and chats it only helps to run. */
    private static final int CREATOR = -4, ADMIN = -5;
    /** The row for a story, which the official sheet puts first. */
    private static final long STORY = Long.MAX_VALUE;
    private static boolean copying;

    private BaseFragment page, toastPage;
    private final ArrayList<MessageObject> messages;
    private final boolean inViewer;
    private FilterTabsView strip;
    // made while the official constructor runs, so they must not get a value here
    private Boolean ours;
    private Switch quoteSwitch, captionSwitch;
    private View switches, bar;
    private DialogFilter tab;
    private boolean inContacts;
    private Integer category, extraHeight;
    private FragmentSearchField search;
    private ChatActivityEnterView.SendButton sendButton;
    /** How this sheet sends. The settings keep what was switched last. */
    private boolean quoted, captioned, grouped, noPreview;
    private boolean onlyCopies, confirming, quiet;
    private int date, repeat;
    /** The list, main (0) or archive (1), of which more chats are on their way; -1: none. */
    private int loading;
    /** Chats whose files are loaded or prepared first; what is told when the last of them has got its messages. */
    private int waiting;
    private boolean anySent;
    private Runnable sentNote;
    private ArrayList<TLGen_Dialog> shown;

    /** In place of the official sheet for messages; with {@link #many} off it is the official one. A copy has no place for the moment a video starts at. */
    public ForwardSheet(Context context, ChatActivity chat, ArrayList<MessageObject> messages, String text, String text2, boolean channel, String link, String link2, boolean full, boolean viewer, boolean story, Integer time, Theme.ResourcesProvider colors) {
        super(context, chat, messages, text, text2, channel, link, link2, full, viewer, story, Protection.all(messages) ? null : time, colors);
        page = toastPage = chat != null ? chat : LaunchActivity.getSafeLastFragment();
        inViewer = viewer;
        this.messages = messages;
        onlyCopies = Protection.all(messages);
        for (MessageObject m : messages) hasInvoice |= m.isInvoice();
        loading = isOurs() && shown.isEmpty() ? 0 : -1;
        begin(quote.on());
    }

    private ForwardSheet(BaseFragment page, ArrayList<MessageObject> messages) {
        this(page.getParentActivity(), page instanceof ChatActivity ? (ChatActivity) page : null, messages, null, null, false, null, null, false, false, false, null, page.getResourceProvider());
        this.page = toastPage = page;
    }

    private void begin(boolean withQuote) {
        quoted = withQuote && !onlyCopies;
        captioned = quoted || caption.on();
        grouped = album.on() && !quoted;
        if (isOurs()) showSwitches(false);
    }

    /** False: it behaves as the official sheet. Asked before the constructor is through. */
    public boolean isOurs() {
        if (ours == null) ours = copying || many.on();
        return ours;
    }

    /**
     * @param withQuote null: as it was switched last
     * @return false when it is switched off: then the official list of chats has to be opened
     */
    public static boolean open(BaseFragment page, ArrayList<MessageObject> messages, Boolean withQuote, Runnable sent) {
        if (!many.on() || messages.isEmpty() || page.getParentActivity() == null) return false;
        final ForwardSheet sheet = new ForwardSheet(page, messages);
        if (withQuote != null) sheet.begin(withQuote);
        show(page, sheet, sent);
        return true;
    }

    /** The sheet, or the official list of chats when it is switched off. */
    public static void start(BaseFragment from, ArrayList<MessageObject> list, Boolean withQuote, Runnable sent) {
        if (open(from, list, withQuote, sent)) return;
        final boolean hide = Boolean.FALSE.equals(withQuote);
        final Bundle args = new Bundle();
        args.putBoolean("onlySelect", true);
        args.putBoolean("canSelectTopics", true);
        args.putInt("dialogsType", DialogsActivity.DIALOGS_TYPE_FORWARD);
        args.putInt("messagesCount", list.size());
        int poll = 0;
        for (MessageObject m : list) {
            poll = Math.max(poll, m.isTodo() ? 3 : !m.isPoll() ? 0 : m.isPublicPoll() ? 2 : 1);
            if (m.isInvoice()) args.putBoolean("hasInvoice", true);
        }
        args.putInt("hasPoll", poll);
        final DialogsActivity picker = new DialogsActivity(args);
        picker.setDelegate((page, dids, message, param, notify, scheduleDate, scheduleRepeatPeriod, topics) -> {
            for (MessagesStorage.TopicKey key : dids) {
                final int why = MessageCopies.denied(from.getCurrentAccount(), list, key.dialogId);
                if (why == 0) continue;
                AlertsCreator.showSendMediaAlert(why, page, null);
                return false;
            }
            sent.run();
            final long first = dids.get(0).dialogId;
            if (dids.size() > 1 || first == from.getUserConfig().getClientUserId() || message != null || scheduleDate != 0 || !notify) {
                for (MessagesStorage.TopicKey key : dids) {
                    if (message != null) from.getSendMessagesHelper().sendMessage(SendMessagesHelper.SendMessageParams.of(message.toString(), key.dialogId, null, null, null, true, null, null, null, notify, scheduleDate, scheduleRepeatPeriod, null, false));
                    from.getSendMessagesHelper().sendMessage(list, key.dialogId, hide, false, notify, scheduleDate, scheduleRepeatPeriod, null, -1, 0, 0, null);
                }
                page.finishFragment();
                tell(from, dids.size(), first, list.size());
            } else {
                final Bundle chat = new Bundle();
                chat.putBoolean("scrollToTopOnResume", true);
                if (DialogObject.isEncryptedDialog(first)) chat.putInt("enc_id", DialogObject.getEncryptedChatId(first));
                else if (first > 0) chat.putLong("user_id", first);
                else chat.putLong("chat_id", -first);
                if (!DialogObject.isEncryptedDialog(first) && !from.getMessagesController().checkCanOpenChat(chat, page)) return true;
                final ChatActivity target = new ChatActivity(chat);
                final boolean topic = topics != null || dids.get(0).topicId != 0;
                if (topic) ForumUtilities.applyTopic(target, dids.get(0));
                if (from.presentFragment(target, true)) {
                    target.showFieldPanelForForward(true, list);
                    if (hide && target.messagePreviewParams != null) {
                        target.messagePreviewParams.hideForwardSendersName = true;
                        target.showFieldPanelForForward(true, list);
                    }
                }
                if (topic) page.removeSelfFromStack();
            }
            return true;
        });
        from.presentFragment(picker);
    }

    /** For messages that differ from the ones in the chat: there is no author to name. */
    static void openCopies(BaseFragment page, BaseFragment toastPage, ArrayList<MessageObject> messages, Runnable sent) {
        copying = true;
        final ForwardSheet sheet = new ForwardSheet(page, messages);
        copying = false;
        sheet.onlyCopies = true;
        sheet.toastPage = toastPage;
        sheet.begin(false);
        show(page, sheet, sent);
    }

    private static void show(BaseFragment page, ForwardSheet sheet, Runnable sent) {
        sheet.setDelegate(new ShareAlertDelegate() {
            @Override
            public void didShare() {
                // empty when none of the chats has taken them
                if (sheet.selectedDialogs.size() > 0) sent.run();
            }
        });
        page.showDialog(sheet);
        Hint.FORWARD.tell(sheet.currentAccount, sheet.bulletinContainer2, sheet.resourcesProvider, getString(R.string.Forward));
    }

    public void addSwitches(FrameLayout header, FragmentSearchField field) {
        search = field;
        final LinearLayout row = new LinearLayout(getContext());
        switches = row;
        quoteSwitch = addSwitch(row, R.string.Quote, quote);
        captionSwitch = addSwitch(row, R.string.Caption, caption);
        final boolean categories = categoryButton.on() && extraHeight() == 0;
        if (categories) row.addView(createCategoryButton(), LayoutHelper.createLinear(40, 40));
        final ImageView dots = new ImageView(getContext());
        dots.setScaleType(ImageView.ScaleType.CENTER);
        dots.setImageResource(R.drawable.ic_ab_other);
        dots.setContentDescription(getString(R.string.AccDescrMoreOptions));
        ThemeBind.colorFilter(dots, Theme.key_dialogTextBlack, resourcesProvider, PorterDuff.Mode.SRC_IN);
        Press.icon(dots, resourcesProvider);
        dots.setOnClickListener(this::showMenu);
        row.addView(dots, LayoutHelper.createLinear(40, 40));
        header.addView(row, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, 40, Gravity.BOTTOM | Gravity.RIGHT, 0, 0, 11, 11));
        final FrameLayout.LayoutParams place = (FrameLayout.LayoutParams) search.getLayoutParams();
        place.rightMargin = AndroidUtilities.dp(11 + 2 * 48 + 40 + 4 + (categories ? 40 : 0));
        if (extraHeight() == 0) return;
        place.bottomMargin += AndroidUtilities.dp(TABS_HEIGHT);
        ((FrameLayout.LayoutParams) row.getLayoutParams()).bottomMargin += AndroidUtilities.dp(TABS_HEIGHT);
        addTabs(header);
    }

    /** The tabs of the sheet; null stands for the contacts, a tab of ours like those before it. */
    private ArrayList<DialogFilter> folders() {
        final ArrayList<DialogFilter> all = Tabs.forward(currentAccount);
        if (contactTab.on()) all.add(Tabs.border(TabLook.FORWARD, all), null);
        return all;
    }

    /** What the row of tabs adds to the header; it stays the same as long as the sheet is open. */
    public int extraHeight() {
        if (extraHeight == null) extraHeight = tabs.on() && folders().size() > 1 ? TABS_HEIGHT : 0;
        return extraHeight;
    }

    private ImageView createCategoryButton() {
        final ImageView button = new ImageView(getContext());
        button.setScaleType(ImageView.ScaleType.CENTER);
        button.setImageResource(R.drawable.neko_categories);
        button.setContentDescription(getString(R.string.NekoCategories));
        ThemeBind.colorFilter(button, Theme.key_dialogTextBlack, resourcesProvider, PorterDuff.Mode.SRC_IN);
        Press.icon(button, resourcesProvider);
        button.setOnClickListener(v -> chooseCategory(button));
        return button;
    }

    /** The topics of a group have no use for the switches and the tabs: they fade with the search field, as in Telegraph. */
    public void fadeHeader(float shown) {
        fade(switches, shown);
        if (bar != null) fade(bar, shown);
    }

    private static void fade(View part, float shown) {
        part.setAlpha(shown);
        part.setVisibility(shown == 0 ? View.INVISIBLE : View.VISIBLE);
    }

    private void addTabs(FrameLayout header) {
        final FrameLayout bar = new FrameLayout(getContext());
        this.bar = bar;
        final BlurredBackgroundDrawable glass = createTabsGlass(bar);
        glass.setRadius(AndroidUtilities.dp(18));
        glass.setPadding(AndroidUtilities.dp(6.666f));
        bar.setBackground(glass);
        if (categoryButton.on()) bar.addView(createCategoryButton(), LayoutHelper.createFrame(TABS_HEIGHT, TABS_HEIGHT, Gravity.LEFT));
        final ArrayList<DialogFilter> folders = folders();
        strip = new FilterTabsView(getContext(), resourcesProvider);
        strip.setTag(TabLook.FORWARD);
        // it takes the margins of its tabs from there only when it begins anew
        strip.removeTabs();
        strip.setColors(Theme.key_dialogCheckboxSquareBackground, Theme.key_dialogCheckboxSquareBackground, Theme.key_dialogTextBlack, Theme.key_dialogButtonSelector, Theme.key_dialogBackground);
        strip.setPadding(0, AndroidUtilities.dp(7), 0, AndroidUtilities.dp(7));
        strip.setDelegate(new FilterTabsView.FilterTabsViewDelegate() {
            @Override
            public void onPageSelected(FilterTabsView.Tab t, boolean forward) {
                open(folders.get(t.id));
                lastTab.setText(currentAccount, inContacts ? CONTACTS : Tabs.key(tab));
                setConfirming(false);
                reloadChats();
            }

            @Override
            public void onPageScrolled(float progress) {
            }

            @Override
            public void onSamePageSelected() {
            }

            @Override
            public int getTabCounter(int id) {
                return 0;
            }

            @Override
            public boolean didSelectTab(FilterTabsView.TabView view, boolean selected) {
                return false;
            }

            @Override
            public boolean isTabMenuVisible() {
                return false;
            }

            @Override
            public void onDeletePressed(int id) {
            }

            @Override
            public void onPageReorder(int from, int to) {
            }

            @Override
            public boolean canPerformActions() {
                return true;
            }
        });
        final String start = Tabs.startKey(startTab, lastTab, currentAccount);
        int selected = TabLook.FORWARD.first(folders.size());
        for (int i = 0; i < folders.size(); i++) {
            final DialogFilter f = folders.get(i);
            if ((f == null ? CONTACTS : Tabs.key(f)).equals(start)) selected = i;
            if (f == null) strip.addTab(i, Integer.MAX_VALUE, TabTitle.of(strip, i, R.drawable.neko_tab_contacts, R.drawable.neko_tab_contacts_on, getString(R.string.Contacts)), false, false, false);
            else strip.addTab(i, f.isDefault() ? 0 : f.localId, TabTitle.of(currentAccount, strip, i, f, f.isDefault() ? getString(R.string.FilterAllChats) : strip.text(f.name, f.entities)), f.title_noanimate, false, false);
        }
        TabBorder.show(strip, folders, resourcesProvider);
        strip.finishAddingTabs(false);
        strip.selectTabWithId(selected, 1f);
        open(folders.get(selected));
        bar.addView(strip, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, TABS_HEIGHT, Gravity.TOP, categoryButton.on() ? TABS_HEIGHT - 9 : 0, 0, 0, 0));
        header.addView(bar, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, TABS_HEIGHT, Gravity.BOTTOM, 4, 0, 4, 0));
    }

    /** null: the contacts */
    private void open(DialogFilter folder) {
        tab = folder;
        inContacts = folder == null;
    }

    /** Swiping over the chats changes the tab; the id of a tab is its place here. */
    public void onList(RecyclerListView list) {
        list.addOnLayoutChangeListener((v, l, t, r, b, oldL, oldT, oldR, oldB) -> AndroidUtilities.runOnUIThread(this::loadMore));
        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView view, int dx, int dy) {
                AndroidUtilities.runOnUIThread(ForwardSheet.this::loadMore);
            }
        });
        final GestureDetector swipes = new GestureDetector(getContext(), new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onFling(MotionEvent from, @NonNull MotionEvent to, float speedX, float speedY) {
                if (strip == null || confirming || !TabLook.FORWARD.swipe.on() || Math.abs(speedX) < 2 * Math.abs(speedY)) return false;
                final int next = strip.getNextPageId(speedX < 0);
                if (next >= 0) strip.scrollToTab(strip.getTab(next), next);
                return next >= 0;
            }
        });
        list.addOnItemTouchListener(new RecyclerView.SimpleOnItemTouchListener() {
            @Override
            public boolean onInterceptTouchEvent(@NonNull RecyclerView view, @NonNull MotionEvent e) {
                return swipes.onTouchEvent(e);
            }
        });
    }

    /** The official sheet shows the chats that are loaded so far. A tab can have its own further down, so here they are loaded on near the end, as in the list of chats. */
    public void loadMore() {
        final MessagesController controller = MessagesController.getInstance(currentAccount);
        final RecyclerListView list = chatsView();
        if (confirming || !list.isShown() || loading >= 0 && controller.isLoadingDialogs(loading)) return;
        if (loading >= 0) {
            loading = -1;
            reloadChats();
            return;
        }
        if (inContacts || ((LinearLayoutManager) list.getLayoutManager()).findLastVisibleItemPosition() < list.getAdapter().getItemCount() - NEAR_END) return;
        for (int folder = 0; folder < 2; folder++) {
            final boolean stored = !controller.isDialogsEndReached(folder);
            if (!stored && controller.isServerDialogsEndReached(folder)) continue;
            loading = folder;
            controller.loadDialogs(folder, -1, 100, stored);
            return;
        }
    }

    private void chooseCategory(ImageView button) {
        final ItemOptions menu = GlassMenu.popup(ItemOptions.makeOptions(container, resourcesProvider, button), resourcesProvider);
        addCategory(menu, button, Categories.ALL, Categories.title(Categories.ALL));
        addCategory(menu, button, CREATOR, getString(R.string.NekoFwdCreator));
        addCategory(menu, button, ADMIN, getString(R.string.NekoFwdAdmin));
        for (Category c : Categories.sorted(currentAccount)) if (!Categories.chats(currentAccount, c.id).isEmpty()) addCategory(menu, button, c.id, c.name);
        menu.show();
    }

    private void addCategory(ItemOptions menu, ImageView button, int id, String name) {
        menu.addChecked((category == null ? Categories.ALL : category) == id, name, () -> {
            category = id;
            button.setImageResource(id == Categories.ALL ? R.drawable.neko_categories : R.drawable.neko_categories_on);
            reloadChats();
        });
    }

    /** Leaves the chats of the tab and of the category. */
    public void filter(ArrayList<TLGen_Dialog> chats) {
        shown = chats;
        if (confirming) {
            chats.clear();
            for (int i = 0; i < selectedDialogs.size(); i++) chats.add(selectedDialogs.valueAt(i));
            return;
        }
        final AccountInstance account = AccountInstance.getInstance(currentAccount);
        if (isList()) addSecret(account.getMessagesController(), chats);
        if (inContacts) showContacts(account, chats);
        else keepFound(chats);
        chats.removeIf(d -> tab != null && !tab.isDefault() && !tab.includesDialog(account, d.id, d, true) || !isInCategory(account.getMessagesController(), d.id));
    }

    /** A chosen chat that the search has found need not be among the loaded ones. It stands where the official sheet puts it. */
    private void keepFound(ArrayList<TLGen_Dialog> chats) {
        final Set<Long> there = new HashSet<>();
        for (TLGen_Dialog d : chats) there.add(d.id);
        for (int i = 0; i < selectedDialogs.size(); i++) {
            final TLGen_Dialog chosen = selectedDialogs.valueAt(i);
            if (!there.contains(chosen.id) && (isList() || !DialogObject.isEncryptedDialog(chosen.id))) chats.add(Math.min(1, chats.size()), chosen);
        }
    }

    private boolean isInCategory(MessagesController controller, long chat) {
        if (category == null || category == Categories.ALL) return true;
        if (category != CREATOR && category != ADMIN) return Categories.chats(currentAccount, category).contains(chat);
        final TLGen_Chat group = controller.getChat(-chat);
        return group != null && (category == CREATOR ? group.creator : !group.creator && ChatObject.hasAdminRights(group));
    }

    /** The official sheet leaves them out, because its round cells cannot show them. */
    private void addSecret(MessagesController controller, ArrayList<TLGen_Dialog> chats) {
        final long self = AccountInstance.getInstance(currentAccount).getUserConfig().getClientUserId();
        for (TLGen_Dialog d : Locks.shareDialogs(currentAccount)) {
            if (!DialogObject.isEncryptedDialog(d.id) || !(controller.getEncryptedChat(DialogObject.getEncryptedChatId(d.id)) instanceof TLRPC.TL_encryptedChat)) continue;
            // behind the story, the saved messages and everything that is pinned or newer
            int at = 0;
            while (at < chats.size() && (chats.get(at).id == STORY || chats.get(at).id == self || chats.get(at).pinned || chats.get(at).last_message_date >= d.last_message_date)) at++;
            chats.add(at, d);
        }
    }

    private Switch addSwitch(LinearLayout row, int name, Setting setting) {
        final Context context = getContext();
        final FrameLayout box = new FrameLayout(context);
        final TextView label = new TextView(context);
        label.setText(getString(name));
        label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10);
        label.setSingleLine();
        label.setGravity(Gravity.CENTER);
        ThemeBind.textColor(label, Theme.key_dialogTextBlack, resourcesProvider);
        box.addView(label, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP, 0, 2, 0, 0));
        final Switch view = new Switch(context, resourcesProvider);
        view.setColors(Theme.key_switchTrack, Theme.key_switchTrackChecked, Theme.key_dialogBackground, Theme.key_dialogBackground);
        box.addView(view, LayoutHelper.createFrame(37, 20, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL, 0, 0, 0, 3));
        box.setContentDescription(getString(name));
        box.setOnClickListener(v -> toggle(setting));
        row.addView(box, LayoutHelper.createLinear(48, 40));
        return view;
    }

    /** Telegram can only leave out a caption together with the name, so the name needs the caption. */
    private void toggle(Setting setting) {
        if (setting == quote && (grouped || onlyCopies)) {
            BulletinFactory.of(container, resourcesProvider).createErrorBulletin(getString(onlyCopies ? R.string.NekoFwdOnlyCopies : R.string.NekoFwdAlbumQuote)).show();
            return;
        }
        if (setting == quote) quoted = !quoted;
        else captioned = !captioned;
        if (setting == quote && quoted) {
            captioned = true;
            noPreview = false;
        }
        if (!captioned) quoted = false;
        remember();
        showSwitches(true);
    }

    /** The next sheet begins the way this one was set. */
    private void remember() {
        if (!onlyCopies) quote.set(quoted);
        caption.set(captioned);
    }

    private void showSwitches(boolean animated) {
        show(quoteSwitch, quoted, animated);
        show(captionSwitch, captioned, animated);
    }

    private static void show(Switch view, boolean on, boolean animated) {
        view.setChecked(on, animated);
        ((View) view.getParent()).setSelected(on);
    }

    private void showMenu(View dots) {
        GlassMenu.popup(ItemOptions.makeOptions(container, resourcesProvider, dots), resourcesProvider)
                .add(box(allSelected()), getString(R.string.SelectAll), this::selectAll)
                .add(box(grouped), getString(R.string.NekoFwdAlbum), () -> {
                    grouped = !grouped;
                    album.set(grouped);
                    if (!grouped) return;
                    dropQuote();
                    remember();
                })
                .add(box(noPreview), getString(R.string.NekoFwdNoPreview), () -> {
                    noPreview = !noPreview;
                    if (noPreview) dropQuote();
                })
                .addGap()
                .add(asList.on() ? R.drawable.neko_categories : R.drawable.msg_list, getString(asList.on() ? R.string.NekoFwdGrid : R.string.NekoFwdList), () -> {
                    asList.set(!asList.on());
                    chatsView().setAdapter(chatsView().getAdapter());
                })
                .show();
    }

    private static int box(boolean ticked) {
        return ticked ? R.drawable.iv_checkbox_on : R.drawable.iv_checkbox_off;
    }

    /** Copies have no author. */
    private void dropQuote() {
        quoted = false;
        showSwitches(true);
    }

    private boolean isFree(TLGen_Dialog d) {
        if (d.id == STORY) return false;
        final MessagesController controller = MessagesController.getInstance(currentAccount);
        final TLGen_Chat chat = controller.getChat(-d.id);
        if (DialogObject.isEncryptedDialog(d.id) && (hasPoll != 0 || hasInvoice) || hasPoll > 1 && ChatObject.isChannelAndNotMegaGroup(chat)) return false;
        if (ChatObject.isMonoForum(chat) && ChatObject.canManageMonoForum(currentAccount, chat)) return false;
        return controller.getSendPaidMessagesStars(d.id) <= 0 && !DialogObject.isPremiumBlocked(controller.isUserContactBlocked(d.id));
    }

    private boolean allSelected() {
        boolean any = false;
        for (TLGen_Dialog d : shown) {
            if (!isFree(d)) continue;
            if (selectedDialogs.indexOfKey(d.id) < 0) return false;
            any = true;
        }
        return any;
    }

    /** Never the chats where a message costs something or that take none from this account, and none that a tap refuses. A group with topics gets it in "General". */
    private void selectAll() {
        final boolean off = allSelected();
        for (TLGen_Dialog d : shown) {
            if (off) {
                selectedDialogs.remove(d.id);
                selectedDialogTopics.remove(d);
            } else if (isFree(d)) {
                selectedDialogs.put(d.id, d);
            }
        }
        updateSelectedCount(2);
        reloadChats();
    }

    @Override
    protected void sendInternal(boolean withSound) {
        if (isOurs()) send(withSound, 0, 0);
        else super.sendInternal(withSound);
    }

    /** What was chosen before the confirm step counts after it too; every other tap starts anew. */
    private void send(boolean withSound, int when, int again) {
        if (isRefused()) return;
        if (!confirming || when != 0) {
            date = when;
            repeat = again;
        }
        quiet = !withSound || confirming && quiet;
        if (confirm.on() && !confirming) {
            setConfirming(true);
            return;
        }
        if (selectedDialogs.size() <= ASK_ABOVE) {
            super.sendInternal(!quiet);
            return;
        }
        new AlertDialog.Builder(getContext(), resourcesProvider).setTitle(getString(R.string.Forward))
                .setMessage(LocaleController.formatString(R.string.NekoFwdManyAsk, selectedDialogs.size()))
                .setNegativeButton(getString(R.string.Cancel), null)
                .setPositiveButton(getString(R.string.Send), (d, w) -> super.sendInternal(!quiet))
                .show();
    }

    /** Asked before anything is sent, as the official list of chats does. Chats that do not take the messages are taken out of the choice. */
    private boolean isRefused() {
        final boolean one = selectedDialogs.size() == 1;
        final List<String> names = new ArrayList<>();
        for (int i = selectedDialogs.size() - 1; i >= 0; i--) {
            final TLGen_Dialog d = selectedDialogs.valueAt(i);
            final int why = MessageCopies.denied(currentAccount, messages, d.id);
            if (why == 0) continue;
            if (one) {
                AlertsCreator.showSendMediaAlert(why, page, null);
                return true;
            }
            names.add(DialogObject.getName(currentAccount, d.id));
            selectedDialogs.removeAt(i);
            selectedDialogTopics.remove(d);
        }
        if (names.isEmpty()) return false;
        if (selectedDialogs.size() == 0) setConfirming(false);
        updateSelectedCount(2);
        reloadChats();
        BulletinFactory.of(container, resourcesProvider).createErrorBulletin(getString(R.string.UnableForward) + ": " + TextUtils.join(", ", names)).show();
        return true;
    }

    public void setSendButton(ChatActivityEnterView.SendButton button) {
        sendButton = button;
        if (confirm.on()) button.setResourceId(R.drawable.input_done);
    }

    /** The step before sending: only the chosen chats are left in the list. */
    private void setConfirming(boolean on) {
        if (confirming == on) return;
        confirming = on;
        sendButton.setResourceId(on ? R.drawable.send_plane_24 : R.drawable.input_done);
        search.editText.setText("");
        reloadChats();
    }

    @Override
    public void onBackPressed() {
        if (confirming) setConfirming(false);
        else super.onBackPressed();
    }

    public int scheduleDate() {
        return date;
    }

    public int scheduleRepeat() {
        return repeat;
    }

    /** "Schedule message" in the menu of the send button. */
    public void addSchedule(ActionBarPopupWindow.ActionBarPopupWindowLayout menu, Runnable close) {
        if (hasSecret()) return;
        final long self = AccountInstance.getInstance(currentAccount).getUserConfig().getClientUserId();
        final long only = selectedDialogs.size() == 1 ? selectedDialogs.keyAt(0) : 0;
        final ActionBarMenuSubItem item = new ActionBarMenuSubItem(getContext(), false, false, resourcesProvider);
        item.setTextAndIcon(getString(only == self ? R.string.SetReminder : R.string.ScheduleMessage), R.drawable.msg_calendar2);
        item.setOnClickListener(v -> {
            close.run();
            AlertsCreator.createScheduleDatePickerDialog(getContext(), only, this::send, resourcesProvider);
        });
        menu.addView(item, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));
    }

    /** Nothing can be planned for a secret chat, it would go at once; and the official forwarding leaves every caption there. */
    private boolean hasSecret() {
        for (int i = 0; i < selectedDialogs.size(); i++) if (DialogObject.isEncryptedDialog(selectedDialogs.keyAt(i))) return true;
        return false;
    }

    public boolean hidesSender() {
        return !quoted;
    }

    public boolean hidesCaption() {
        return !captioned;
    }

    /** False when the official forwarding does the same; only that can name the moment a video starts at. */
    public boolean canSendCopies(ArrayList<MessageObject> messages) {
        return onlyCopies || Protection.any(messages) || !captioned && hasSecret() || !quoted && (grouped || noPreview) && (timestampCheckbox == null || !timestampCheckbox.isChecked());
    }

    /** @return 0 or why the chat did not take all of them */
    public int sendCopies(ArrayList<MessageObject> messages, long chat, boolean notify, MessageObject topic, long stars, long monoForum) {
        final MessageCopies copies = MessageCopies.of(!quoted, !captioned, notify, date, repeat, topic, stars, monoForum);
        copies.album = grouped;
        copies.preview = !noPreview;
        copies.sent = any -> {
            anySent |= any;
            if (--waiting == 0 && anySent && sentNote != null) sentNote.run();
        };
        if (copies.send(currentAccount, messages, chat)) waiting++;
        return copies.result;
    }

    /** While chats wait for their files it is told when the last of them has got its messages, on the page that is open by then. */
    public void sent(int count, boolean showToast) {
        final LongSparseArray<TLGen_Dialog> chats = named();
        final TLRPC.TL_forumTopic topic = chats.size() == 1 ? selectedDialogTopics.get(chats.valueAt(0)) : null;
        if (waiting == 0) onSend(chats, count, topic, showToast);
        else if (showToast) sentNote = () -> {
            final BaseFragment now = LaunchActivity.getSafeLastFragment();
            if (now == toastPage && inViewer == (PhotoViewer.hasInstance() && PhotoViewer.getInstance().isVisible())) onSend(chats, count, topic, true);
            else tell(now, chats.size(), chats.keyAt(0), count);
        };
    }

    /** The chosen chats; a secret one alone goes by its person. */
    private LongSparseArray<TLGen_Dialog> named() {
        final long chat = selectedDialogs.keyAt(0);
        final TLRPC.EncryptedChat secret = selectedDialogs.size() == 1 && DialogObject.isEncryptedDialog(chat) ? MessagesController.getInstance(currentAccount).getEncryptedChat(DialogObject.getEncryptedChatId(chat)) : null;
        if (secret == null) return selectedDialogs;
        final TLGen_Dialog person = new TLGen_Dialog_dialog();
        person.id = secret.user_id;
        final LongSparseArray<TLGen_Dialog> one = new LongSparseArray<>();
        one.put(person.id, person);
        return one;
    }

    @Override
    protected void onSend(LongSparseArray<TLGen_Dialog> chats, int count, TLRPC.TL_forumTopic topic, boolean showToast) {
        if (showToast) tell(toastPage, chats.size(), chats.keyAt(0), count);
    }

    /** The official "forwarded to ..." */
    public static void tell(BaseFragment page, int chats, long first, int messages) {
        if (page == null || page.getParentActivity() == null) return;
        BulletinFactory.createForwardedBulletin(page.getParentActivity(), page, page.getLayoutContainer(), chats, first, messages, page.getThemedColor(Theme.key_undo_background), page.getThemedColor(Theme.key_undo_infoColor), Bulletin.DURATION_SHORT).show();
    }

    private void showContacts(AccountInstance account, ArrayList<TLGen_Dialog> chats) {
        chats.clear();
        final MessagesController controller = account.getMessagesController();
        for (TLGen_Contact c : account.getContactsController().contacts) {
            if (c.user_id == account.getUserConfig().getClientUserId() || !Locks.canForward(account.getCurrentAccount(), c.user_id) || controller.getUser(c.user_id) == null) continue;
            TLGen_Dialog d = controller.dialogs_dict.get(c.user_id);
            if (d == null) {
                d = new TLGen_Dialog_dialog();
                d.id = c.user_id;
            }
            chats.add(d);
        }
        Collections.sort(chats, (a, b) -> UserObject.getUserName(controller.getUser(a.id)).compareToIgnoreCase(UserObject.getUserName(controller.getUser(b.id))));
    }

    // region rows of the list

    public boolean isList() {
        return asList.on();
    }

    /** What the chats take of the height, at least the room for the note that there are none. */
    public int rowsHeight(int chats, int official) {
        return Math.max(shown.isEmpty() ? AndroidUtilities.dp(EMPTY_HEIGHT) : 0, isList() ? chats * AndroidUtilities.dp(72) : official) + AndroidUtilities.dp(extraHeight());
    }

    public View createEmpty() {
        final StickerEmptyView view = new StickerEmptyView(getContext(), null, StickerEmptyView.STICKER_TYPE_SEARCH, resourcesProvider);
        view.title.setText(getString(R.string.FilterNoChats));
        view.setLayoutParams(new RecyclerView.LayoutParams(LayoutHelper.MATCH_PARENT, AndroidUtilities.dp(EMPTY_HEIGHT)));
        return view;
    }

    /** The dark colours of the page with a photo know no chat rows: these are those of Night. */
    private Theme.ResourcesProvider rowColors() {
        return !inViewer ? resourcesProvider : new WrappedResourceProvider(resourcesProvider) {
            @Override
            public void appendColors() {
                for (int key : new int[]{Theme.key_chats_message, Theme.key_chats_message_threeLines, Theme.key_chats_attachMessage, Theme.key_chats_date}) sparseIntArray.put(key, 0xFF828282);
                for (int key : new int[]{Theme.key_chats_nameMessage, Theme.key_chats_nameMessage_threeLines}) sparseIntArray.put(key, 0xFFEBEBEB);
                sparseIntArray.put(Theme.key_chats_actionMessage, 0xFF64AFE9);
                sparseIntArray.put(Theme.key_chats_draft, 0xFFFC474A);
            }
        };
    }

    /** The row for a story in the list; between the round cells the official one is used. */
    public View createStory() {
        final DialogCell cell = new DialogCell(null, getContext(), true, false, currentAccount, rowColors());
        cell.setIsShareToStoryCell();
        final DialogCell.CustomDialog story = new DialogCell.CustomDialog();
        story.name = getString(R.string.StoriesForwardTitle);
        story.message = getString(R.string.StoriesForwardText);
        cell.setDialog(story);
        cell.checkHeight();
        cell.setLayoutParams(new RecyclerView.LayoutParams(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        return cell;
    }

    /** null for the official cell */
    public View createRow() {
        if (!isList()) return null;
        final DialogCell cell = new DialogCell(null, getContext(), true, false, currentAccount, rowColors());
        cell.setLayoutParams(new RecyclerView.LayoutParams(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        return cell;
    }

    public boolean bindRow(View row, TLGen_Dialog dialog) {
        if (!(row instanceof DialogCell)) return false;
        if (dialog != null) {
            ((DialogCell) row).setDialog(dialog, DialogsActivity.DIALOGS_TYPE_FORWARD, 0);
            ((DialogCell) row).setChecked(selectedDialogs.indexOfKey(dialog.id) >= 0, false);
        }
        return true;
    }

    @Override
    public void updateSelectedCount(int animated) {
        super.updateSelectedCount(animated);
        for (int i = 0; i < chatsView().getChildCount(); i++) {
            final View row = chatsView().getChildAt(i);
            if (row instanceof DialogCell) ((DialogCell) row).setChecked(selectedDialogs.indexOfKey(((DialogCell) row).getDialogId()) >= 0, true);
        }
    }

    // endregion
}
