package org.nekograph.feature.files;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.nekograph.design.Ask;
import org.nekograph.design.ChatFace;
import org.nekograph.design.Choices;
import org.nekograph.design.HeaderSearch;
import org.nekograph.design.IconTitle;
import org.nekograph.design.Press;
import org.nekograph.feature.forward.ForwardMenu;
import org.nekograph.feature.select.ListSelection;
import org.nekograph.feature.select.MessageActions;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.EmptyTextProgressView;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.ViewPagerFixed;
import org.telegram.ui.Components.blur3.drawable.color.impl.BlurredBackgroundProviderImpl;
import org.telegram.ui.Components.blur3.utils.Blur3Utils;
import org.telegram.ui.DialogsActivity;
import org.telegram.utils.glass.BaseFragmentSimpleGlass;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Media, files, links, music and voice: of all chats what is stored on the phone, of one chat everything. */
public final class FilesPage extends BaseFragment implements NotificationCenter.NotificationCenterDelegate {

    private static final int FILTER = 1, GO_TO = 3, DELETE = 4;
    private static final int COLUMNS = 3, TABS = 48, CHAT_ROW = 40;
    /** Long enough for the next letter to come, or for a swipe to end. */
    private static final int SOON = 300;
    private static final int[] FILTERS = {R.string.NekoFilesAll, R.string.NekoFilesHere, R.string.NekoFilesMissing};

    private final boolean oneChat;
    private final long member;
    private final List<Shelf> shelves = new ArrayList<>(), shown = new ArrayList<>();
    private final Set<Shelf> waiting = new HashSet<>();
    private final Set<MessageObject> chosen = new LinkedHashSet<>();
    private final FileRows rows = new FileRows(this, chosen);
    private long dialog;
    private int filter, top, bottom;
    private String query = "";
    /** What is in front, or comes there as soon as its tab is here. */
    private MediaKind front;

    private ViewPagerFixed pager;
    private ViewPagerFixed.TabsView tabs;
    private LinearLayout strip;
    private View fade;
    private TextView chatRow;
    private EmptyTextProgressView empty;
    private ActionBarMenuItem searchIcon, filterIcon, goTo, bin;
    private final Runnable narrowing = this::narrow;
    private SimpleActionBarMenu selection;

    public FilesPage() {
        this(0, 0);
    }

    /** member 0: everybody in the chat. */
    public FilesPage(long dialog, long member) {
        this.dialog = dialog;
        this.member = member;
        oneChat = dialog != 0;
    }

    /** One chat, at what a tab of its media shows; false when that has no place here. */
    public static boolean open(BaseFragment page, long dialog, int tab) {
        if (!hasTab(tab)) return false;
        final FilesPage files = new FilesPage(dialog, 0);
        files.front = MediaKind.ofTab(tab);
        return page.presentFragment(files);
    }

    public static boolean hasTab(int tab) {
        return MediaKind.ofTab(tab) != null;
    }

    /** The chat that this page belongs to; 0 when it is for all chats. */
    public long getDialogId() {
        return oneChat ? dialog : 0;
    }

    @Override
    public boolean onFragmentCreate() {
        getNotificationCenter().addObserver(this, NotificationCenter.messagesDeleted);
        for (MediaKind kind : MediaKind.values()) shelves.add(new Shelf(currentAccount, member, kind, this::loaded));
        reload();
        return super.onFragmentCreate();
    }

    @Override
    public void onFragmentDestroy() {
        getNotificationCenter().removeObserver(this, NotificationCenter.messagesDeleted);
        AndroidUtilities.cancelRunOnUIThread(narrowing);
        for (Shelf shelf : shelves) shelf.close();
        super.onFragmentDestroy();
    }

    // region page

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }

    @Override
    public void onInsets(int left, int top, int right, int bottom) {
        this.top = top;
        this.bottom = bottom;
        place();
    }

    @Override
    public boolean isSwipeBackEnabled(MotionEvent event) {
        return pager == null || pager.getCurrentPosition() == 0;
    }

    @Override
    public boolean onBackPressed(boolean invoked) {
        if (chosen.isEmpty()) return super.onBackPressed(invoked);
        if (invoked) clear();
        return false;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);
        simpleActionBar.setBackButtonImage(R.drawable.ic_ab_back);
        simpleActionBar.setTitle(member == 0 ? getString(R.string.NekoFiles) : ChatFace.name(currentAccount, member));
        if (oneChat) simpleActionBar.setSubtitle(ChatFace.name(currentAccount, dialog));
        simpleActionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id != -1) onMenu(id);
                else if (chosen.isEmpty()) finishFragment();
                else clear();
            }
        });
        final SimpleActionBarMenu menu = simpleActionBar.createMenu();
        searchIcon = HeaderSearch.add(menu, text -> {
            query = text;
            AndroidUtilities.cancelRunOnUIThread(narrowing);
            AndroidUtilities.runOnUIThread(narrowing, SOON);
        });
        filterIcon = menu.addItem(FILTER, R.drawable.neko_filter);
        filterIcon.setContentDescription(getString(R.string.NekoFilesFilter));
        createSelection();

        final FrameLayout root = new FrameLayout(context);
        ThemeBind.backgroundColor(root, Theme.key_windowBackgroundWhite, resourceProvider);
        pager = new ViewPagerFixed(context, resourceProvider) {
            @Override
            protected void onItemSelected(View page, View old, int position, int before) {
                turned();
            }

            @Override
            protected int tabMarginDp() {
                return 8;
            }
        };
        tabs = pager.createTabsView(true, ViewPagerFixed.SELECTOR_TYPE_BUBBLE_STYLE);
        root.addView(pager, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        empty = new EmptyTextProgressView(context, null, resourceProvider);
        empty.setText(getString(R.string.NoResult));
        root.addView(empty, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        fade = new View(context);
        root.addView(fade, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 0, Gravity.TOP));

        strip = new LinearLayout(context);
        strip.setOrientation(LinearLayout.VERTICAL);
        strip.setPadding(dp(4), dp(4), dp(4), dp(4));
        strip.addView(tabs, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, TABS));
        if (!oneChat) strip.addView(createChatRow(context), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, CHAT_ROW, 8, -6, 8, 6));
        final BaseFragmentSimpleGlass glass = getBaseSimpleGlass();
        strip.setBackground(glass.factory.create(strip).setColorProvider(BlurredBackgroundProviderImpl.simpleActionBar(resourceProvider)).setPadding(dp(9.66f)).setRadius(dp(18)));
        glass.setViews(root, pager, simpleActionBar, resourceProvider);
        glass.setCapture((canvas, position) -> {
            for (View page : pager.getViewPages()) {
                if (page != null) Blur3Utils.captureRelativeParent((RecyclerListView) page, canvas, position, (RecyclerListView) page, root);
            }
        });
        glass.setClipView(null);
        root.addView(strip, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.TOP, -4, 0, -4, 0));
        fade.setBackground(glass.createActionBarFadeDrawable(fade));
        simpleActionBar.setBackground(null);

        fragmentView = root;
        if (waiting.isEmpty()) fillTabs();
        else update();
        return root;
    }

    private TextView createChatRow(Context context) {
        chatRow = new TextView(context);
        chatRow.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        ThemeBind.textColor(chatRow, Theme.key_windowBackgroundWhiteBlackText, resourceProvider);
        chatRow.setGravity(Gravity.CENTER_VERTICAL);
        chatRow.setSingleLine();
        chatRow.setPadding(dp(10), 0, dp(10), 0);
        chatRow.setCompoundDrawablePadding(dp(8));
        Press.round(chatRow, 14, resourceProvider);
        final Drawable icon = context.getDrawable(R.drawable.msg_discussion).mutate();
        ThemeBind.drawableColorFilter(chatRow, icon, Theme.key_windowBackgroundWhiteGrayIcon, resourceProvider, PorterDuff.Mode.SRC_IN);
        chatRow.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, null, null, null);
        chatRow.setOnClickListener(v -> new Choices()
                .add(R.drawable.msg_discussion, getString(R.string.SelectChat), this::pickChat)
                .add(R.drawable.neko_all_chats, getString(R.string.AllChats), () -> choose(0))
                .sheet(this));
        return chatRow;
    }

    private void pickChat() {
        final Bundle args = new Bundle();
        args.putBoolean("onlySelect", true);
        args.putBoolean("checkCanWrite", false);
        final DialogsActivity picker = new DialogsActivity(args);
        picker.setDelegate((page, ids, message, param, notify, date, repeat, topics) -> {
            page.finishFragment();
            choose(ids.get(0).dialogId);
            return true;
        });
        presentFragment(picker);
    }

    private void choose(long id) {
        if (dialog == id) return;
        dialog = id;
        simpleActionBar.closeSearchField();
        reload();
    }

    private void place() {
        if (strip == null) return;
        final int under = oneChat ? 42 : 42 + CHAT_ROW;
        strip.setTranslationY(BaseFragmentSimpleGlass.getPillGlassTop(top) - dp(9.66f));
        fade.getLayoutParams().height = top + ActionBar.getCurrentActionBarHeight() + dp(under);
        fade.requestLayout();
        for (View page : pager.getViewPages()) {
            if (page != null) BaseFragmentSimpleGlass.setListViewParams((RecyclerListView) page, top, bottom, ActionBar.getCurrentActionBarHeight() + dp(under), 0);
        }
    }

    // endregion
    // region tabs

    private final class Tabs extends ViewPagerFixed.Adapter {

        @Override
        public int getItemCount() {
            return shown.size();
        }

        @Override
        public int getItemId(int position) {
            return shown.get(position).kind.ordinal();
        }

        @Override
        public CharSequence getItemTitle(int position) {
            final MediaKind kind = shown.get(position).kind;
            return IconTitle.of(kind.icon, getString(kind.title));
        }

        @Override
        public View createView(int viewType) {
            final RecyclerListView list = new RecyclerListView(getContext(), resourceProvider);
            glassEngine.addScrolledView(list);
            list.setItemAnimator(null);
            list.setOnItemClickListener((row, i) -> onRow(adapterOf(list), row, i));
            list.setOnItemLongClickListener((row, i) -> {
                final MessageObject m = adapterOf(list).message(i);
                if (m != null) toggle(m);
                return m != null;
            });
            list.addOnScrollListener(new RecyclerView.OnScrollListener() {
                @Override
                public void onScrolled(@NonNull RecyclerView view, int dx, int dy) {
                    final LinearLayoutManager lines = (LinearLayoutManager) list.getLayoutManager();
                    final Shelf shelf = adapterOf(list).shelf;
                    if (dy > 0 && lines.findLastVisibleItemPosition() > list.getAdapter().getItemCount() - 15) shelf.load();
                }
            });
            return list;
        }

        @Override
        public void bindView(View view, int position, int viewType) {
            final RecyclerListView list = (RecyclerListView) view;
            final Shelf shelf = shown.get(position);
            shelf.narrow(filter, query);
            final FileRows.Adapter adapter = rows.adapter(shelf);
            final GridLayoutManager lines = new GridLayoutManager(getContext(), shelf.kind.isGrid() ? COLUMNS : 1);
            lines.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
                @Override
                public int getSpanSize(int i) {
                    return adapter.message(i) == null ? lines.getSpanCount() : 1;
                }
            });
            list.setLayoutManager(lines);
            list.setAdapter(adapter);
            place();
        }
    }

    private static FileRows.Adapter adapterOf(View list) {
        return (FileRows.Adapter) ((RecyclerListView) list).getAdapter();
    }

    private Shelf current() {
        final int at = pager == null ? 0 : pager.getCurrentPosition();
        return at < shown.size() ? shown.get(at) : null;
    }

    private void reload() {
        clear();
        waiting.addAll(shelves);
        for (Shelf shelf : shelves) shelf.show(dialog);
        update();
    }

    private void loaded(Shelf shelf) {
        if (isFinished) return;
        if (!waiting.isEmpty()) {
            if (!waiting.remove(shelf) || !waiting.isEmpty()) return;
            shown.clear();
            fillTabs();
        } else if (pager != null) {
            // what is not on the phone comes later; in the middle of a swipe its tab waits
            if (shelf.rows.isEmpty() || shown.contains(shelf)) refresh();
            else if (pager.getViewPages()[1] == null) fillTabs();
            else AndroidUtilities.runOnUIThread(() -> loaded(shelf), SOON);
        }
    }

    /** Only the tabs that have something in this chat. */
    private void fillTabs() {
        if (pager == null) return;
        final Shelf now = current();
        final List<Shelf> before = new ArrayList<>(shown);
        shown.clear();
        for (Shelf shelf : shelves) if (!shelf.rows.isEmpty() || before.contains(shelf)) shown.add(shelf);
        tabs.setVisibility(shown.isEmpty() ? View.INVISIBLE : View.VISIBLE);
        if (!shown.isEmpty()) showTabs(shown.indexOf(now));
        update();
    }

    /** now: where the list in front has its tab, or -1 when it belongs to the chat before. */
    private void showTabs(int now) {
        final MediaKind wanted = front;
        final int found = wanted == null ? -1 : shown.indexOf(shelves.get(wanted.ordinal())), place = found >= 0 ? found : Math.max(0, now);
        if (pager.adapter == null) {
            pager.setAdapter(new Tabs());
        } else {
            pager.currentPosition = now;
            pager.fillTabs(false);
        }
        pager.setPosition(place);
        tabs.selectTab(place, place, 1f);
        front = wanted;
    }

    private void turned() {
        final Shelf shelf = current();
        if (shelf == null) return;
        front = shelf.kind;
        if (!shelf.kind.hasSearch() && simpleActionBar.isSearchFieldVisible()) simpleActionBar.closeSearchField();
        update();
    }

    /** The filter and the words hold for every tab; one that is not on the screen follows when it comes there. */
    private void narrow() {
        if (pager == null || !waiting.isEmpty()) return;
        for (View page : pager.getViewPages()) if (page != null) adapterOf(page).shelf.narrow(filter, query);
        update();
    }

    private void refresh() {
        for (View page : pager.getViewPages()) if (page != null) adapterOf(page).update();
        update();
    }

    private void update() {
        if (fragmentView == null) return;
        final Shelf shelf = current();
        if (chatRow != null) chatRow.setText(dialog == 0 ? getString(R.string.AllChats) : ChatFace.name(currentAccount, dialog));
        searchIcon.setVisibility(shelf != null && shelf.kind.hasSearch() ? View.VISIBLE : View.GONE);
        filterIcon.setVisibility(shelf != null && shelf.kind.hasFilter() ? View.VISIBLE : View.GONE);
        final boolean starts = !waiting.isEmpty();
        boolean busy = starts || shelf != null && shelf.isLoading();
        if (shelf == null) for (Shelf one : shelves) busy |= one.isLoading();
        empty.setVisibility(starts || shelf == null || shelf.rows.isEmpty() ? View.VISIBLE : View.GONE);
        pager.setVisibility(starts || shelf == null ? View.INVISIBLE : View.VISIBLE);
        if (busy) empty.showProgress();
        else empty.showTextView();
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if ((boolean) args[2]) return;
        final List<Integer> gone = (List<Integer>) args[0];
        final long channel = (long) args[1];
        for (Shelf shelf : shelves) {
            shelf.rows.removeIf(m -> m.getChannelId() == channel && gone.contains(m.getId()));
        }
        chosen.removeIf(m -> m.getChannelId() == channel && gone.contains(m.getId()));
        if (pager == null) return;
        showSelection();
        refresh();
    }

    // endregion
    // region selection

    private void createSelection() {
        selection = simpleActionBar.createActionMode();
        ListSelection.between(selection);
        ListSelection.mark(icon(ListSelection.DETAILS, R.drawable.msg_info, R.string.NekoDetails), ListSelection.DETAILS);
        goTo = icon(GO_TO, R.drawable.msg_message, R.string.AccDescrGoToMessage);
        ForwardMenu.fill(ListSelection.mark(icon(0, R.drawable.msg_forward, R.string.Forward), ListSelection.FORWARD));
        bin = ListSelection.mark(icon(DELETE, R.drawable.msg_delete, R.string.Delete), ListSelection.DELETE);
        ListSelection.all(selection);
        ListSelection.dots(icon(ListSelection.MORE, R.drawable.ic_ab_other, R.string.AccDescrMoreOptions));
    }

    private ActionBarMenuItem icon(int id, int image, int name) {
        final ActionBarMenuItem item = selection.addItemWithWidth(id, image, dp(42));
        item.setContentDescription(getString(name));
        return item;
    }

    private void onRow(FileRows.Adapter list, View row, int i) {
        final MessageObject m = list.message(i);
        if (m == null) return;
        if (chosen.isEmpty()) rows.open(list.shelf, row, m);
        else toggle(m);
    }

    private void toggle(MessageObject m) {
        if (!chosen.remove(m)) chosen.add(m);
        changed();
    }

    private void clear() {
        chosen.clear();
        if (pager != null) changed();
    }

    private void changed() {
        showSelection();
        for (View page : pager.getViewPages()) if (page != null) rows.showTicks((RecyclerListView) page);
    }

    private void showSelection() {
        if (chatRow != null) {
            chatRow.setEnabled(chosen.isEmpty());
            chatRow.setAlpha(chosen.isEmpty() ? 1f : .5f);
        }
        if (chosen.isEmpty()) {
            simpleActionBar.hideActionMode();
            return;
        }
        simpleActionBar.showActionMode();
        simpleActionBar.setActionModeCount(chosen.size(), true);
        goTo.setVisibility(chosen.size() == 1 ? View.VISIBLE : View.GONE);
        final List<MessageObject> messages = new ArrayList<>(chosen);
        bin.setVisibility(MessageActions.canDelete(messages) ? View.VISIBLE : View.GONE);
        MessageActions.whenLoaded(messages, () -> {
            if (chosen.containsAll(messages)) bin.setVisibility(View.VISIBLE);
        });
        ListSelection.changed(this, selection, messages);
    }

    private void onMenu(int id) {
        if (id == FILTER) {
            Ask.pickSheet(this, getString(R.string.NekoFilesFilterTitle), names(), filter, picked -> {
                filter = picked;
                narrow();
            });
            return;
        }
        if (chosen.isEmpty() || current() == null || ListSelection.click(id, current().rows, chosen::contains, chosen::add)) {
            changed();
            return;
        }
        if (ListSelection.messageClick(this, id, chosen, this::clear)) return;
        final ArrayList<MessageObject> messages = new ArrayList<>(chosen);
        messages.sort(Comparator.comparingInt(m -> m.messageOwner.date));
        switch (id) {
            case GO_TO:
                clear();
                MessageActions.goTo(this, messages.get(0));
                break;
            case DELETE:
                MessageActions.delete(this, messages, this::clear);
                break;
            default:
                if (ForwardMenu.has(id)) ForwardMenu.click(this, id, messages, this::clear);
        }
    }

    private static CharSequence[] names() {
        final CharSequence[] names = new CharSequence[FILTERS.length];
        for (int i = 0; i < names.length; i++) names[i] = getString(FILTERS[i]);
        return names;
    }

    // endregion
}
