package org.nekograph.feature.multichat;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.util.SparseArray;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.nekograph.core.NekoDb;
import org.nekograph.design.Clip;
import org.nekograph.feature.ai.AiTools;
import org.nekograph.feature.bubble.ShortText;
import org.nekograph.feature.download.DownloadAdder;
import org.nekograph.feature.download.FileSave;
import org.nekograph.feature.forward.ForwardMenu;
import org.nekograph.feature.forward.ForwardSheet;
import org.nekograph.feature.links.LinkExtractor;
import org.nekograph.feature.message.MessageDetailsActivity;
import org.nekograph.feature.message.MessageMenu;
import org.nekograph.feature.proxy.ProxyButton;
import org.nekograph.feature.select.ChatSelection;
import org.nekograph.feature.select.Hold;
import org.nekograph.feature.select.MessageActions;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Cells.Messages.ChatItemType;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.ChatActivityTopPanelLayout;
import org.telegram.ui.Components.CombinedDrawable;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RLottieImageView;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.chat.ChatInputViewsContainer;
import org.telegram.ui.Components.chat.layouts.ChatActivityActionsButtonsLayout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A chat page whose messages come from many chats: real bubbles, wallpaper and selection, but our own list and actions.
 * It runs in the official search mode with a search type of ours; hooks M1-M6 keep the search parts away.
 * On the page every message has a generated id (rising from top to bottom); getRealId() is the id in its chat. The actions here
 * are ours and get the original message; the official viewer, players and buttons take getRealId() (hooks RC1, RC3, RC4).
 */
public abstract class MultiChatPage extends ChatActivity {

    public static final int SEARCH_TYPE = 102;
    private static final int FIRST_ID = 1_000_000_000;
    /** Its ends are half circles. */
    protected static final int BAR_HEIGHT = 56;
    private static final int FORWARDS = 1049;
    protected static final int FORWARD = 1052, DELETE = 1053, MORE = 1054, SAVE = 1055, COPY = 1056, TRANSLATE = 1057, GO_TO = 1058, SHARE = 1059, COPY_NAME = 1060, QUEUE = 1061;
    /** Only in the menu of a bubble. */
    private static final int PIECE = 1062, SPECIAL = 1063, DETAILS = 1064;

    protected RecyclerListView list;
    private SparseArray<MessageObject>[] selected;
    private ChatActivityActionsButtonsLayout forwardBar;
    private int nextId = FIRST_ID, newestId = FIRST_ID;
    private final List<MessageObject> given = new ArrayList<>();

    protected MultiChatPage() {
        super(arguments());
    }

    private static Bundle arguments() {
        final Bundle args = new Bundle();
        args.putInt("chatMode", MODE_SEARCH);
        args.putInt("searchType", SEARCH_TYPE);
        args.putString("searchHashtag", "#neko");
        return args;
    }

    // region what a page gives

    /** The messages that were read last, the top one first. */
    protected abstract List<MessageObject> pageMessages();

    /** Are there older ones? Then {@link #whenReady} is called again when the user gets there. */
    protected boolean hasMore() {
        return false;
    }

    /** Runs the action once the list of the page is known. */
    protected void whenReady(Runnable action) {
        action.run();
    }

    /** When the message came into the list: the page shows this time. */
    protected abstract int pageDate(int index, MessageObject message);

    /** The message as it is in its chat. */
    public MessageObject original(MessageObject shown) {
        for (MessageObject m : given) if (isSame(m, shown)) return m;
        return null;
    }

    /** The number that a message of the page has in its chat. */
    public int numberInChat(MessageObject shown) {
        return shown.getRealId();
    }

    protected abstract CharSequence pageTitle();

    /** What the page shows, under the title and in the bar at the bottom; null for no line under the title. */
    public CharSequence pageNote() {
        return null;
    }

    /** A page like this one, to show a changed list. */
    protected abstract MultiChatPage again();

    /** The views of the chat exist. */
    protected abstract void onPageCreated(Context context, ChatActivityTopPanelLayout top);

    protected CharSequence barText() {
        return pageNote();
    }

    /** Fills the bar that is in the place of the input. */
    protected void onBarCreated(FrameLayout bar) {
        final TextView text = new TextView(getContext());
        text.setText(barText());
        text.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        text.setGravity(Gravity.CENTER);
        ThemeBind.textColor(text, Theme.key_chat_fieldOverlayText, getResourceProvider());
        bar.addView(text, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
    }

    /** The round button at the top left, 0 for none. */
    public int leftIcon() {
        return 0;
    }

    public void onLeftButton(View button) {
    }

    protected abstract void onEmptyViewCreated(FrameLayout container);

    /** A tap on a bubble; false opens its menu. */
    public boolean messageTapped(MessageObject bubble) {
        return false;
    }

    /** The send button of the input; true when the page has done it. */
    public boolean sendTyped() {
        return false;
    }

    /** The arrow of the header; true when the page has done it. */
    protected boolean onBackIcon() {
        return false;
    }

    /** Only the messages: no names, photos, dates, chat bars and no button under the selection. */
    public boolean isPlain() {
        return false;
    }

    /** Beside a bubble stand only the cloud and the arrow: the star and "Edit" belong to its chat. */
    public boolean hasSideButton(String key) {
        return !isPlain() && !"favorite".equals(key) && !"edit".equals(key);
    }

    /** The first icon of the header, while a proxy is switched on. */
    protected boolean hasProxyButton() {
        return false;
    }

    /** Icons of the selection bar before "Forward". */
    protected void addSelectionIcons(ActionBarMenu bar, List<View> views) {
    }

    protected boolean canDelete() {
        return true;
    }

    /** Whether files can be added to a download queue from here. */
    protected boolean canQueue() {
        return true;
    }

    /** Takes them off the list, after a question. */
    protected void delete(List<MessageObject> shown) {
    }

    /** Whether the page shows its chats as they are: what is deleted there leaves it too. */
    protected boolean isLive() {
        return false;
    }

    /** What came into a chat while the page is open, as {@link #pageMessages} gives it. */
    protected List<MessageObject> news(long dialog, List<MessageObject> messages) {
        return Collections.emptyList();
    }

    private interface Menu {
        void add(int option, int icon, int text);
    }

    // endregion
    // region loading

    /** M1: the chat page asks for messages. A call after the end gets an empty page. */
    public final void load(int loadIndex) {
        if (nextId < FIRST_ID && !hasMore()) deliver(loadIndex, Collections.emptyList());
        else whenReady(() -> deliver(loadIndex, pageMessages()));
    }

    private void deliver(int loadIndex, List<MessageObject> source) {
        given.addAll(source);
        final int first = nextId, last = source.size() - 1;
        final int[] dates = new int[source.size()];
        for (int i = 0; i <= last; i++) dates[i] = pageDate(i, source.get(i));
        nextId -= Math.max(1, source.size());
        // a queue of some hundred files would hold the screen up
        Utilities.globalQueue.postRunnable(() -> {
            final ArrayList<MessageObject> page = new ArrayList<>();
            for (int i = last; i >= 0; i--) {
                final MessageObject copy = copy(source.get(i), first - (last - i), dates[i]);
                if (copy != null) page.add(copy);
            }
            AndroidUtilities.runOnUIThread(() -> show(loadIndex, page));
        });
    }

    /** They stand at the newest end; what was read from the phone a moment ago can come again. */
    private void add(List<MessageObject> news) {
        news.removeIf(m -> m.getId() <= 0 || original(m) != null);
        if (news.isEmpty()) return;
        given.addAll(news);
        final int first = newestId + 1;
        newestId += news.size();
        Utilities.globalQueue.postRunnable(() -> {
            final ArrayList<MessageObject> bubbles = new ArrayList<>();
            for (int i = 0; i < news.size(); i++) {
                final MessageObject copy = copy(news.get(i), first + i, news.get(i).messageOwner.date);
                if (copy != null) bubbles.add(copy);
            }
            AndroidUtilities.runOnUIThread(() -> {
                if (list != null) super.didReceivedNotification(NotificationCenter.didReceiveNewMessages, currentAccount, 0L, bubbles, false, MODE_SEARCH);
            });
        });
    }

    private void show(int loadIndex, ArrayList<MessageObject> page) {
        final NotificationCenter center = NotificationCenter.getInstance(currentAccount);
        center.postNotificationName(NotificationCenter.messagesDidLoad, 0L, Math.max(1, page.size()), page, false, 0, 0, 0, 0, 2, true, classGuid, loadIndex, 0, 0, MODE_SEARCH);
        // only this one tells the chat that the list has ended; without it the chat asks again on every frame
        center.postNotificationName(NotificationCenter.hashtagSearchUpdated, classGuid, page.size(), !hasMore(), 0, 0, 0);
        if (isPlain() && messages.removeIf(m -> m.isDateObject)) redraw();
    }

    private MessageObject copy(MessageObject from, int id, int date) {
        try {
            final TLRPC.Message m = copy(from);
            if (m == null) return null;
            m.realId = from.getRealId();
            m.id = id;
            m.date = date;
            m.unread = false;
            if (isPlain()) {
                m.out = m.mentioned = m.media_unread = false;
                m.from_id = m.peer_id = getMessagesController().getPeer(getUserConfig().getClientUserId());
            }
            return ShortText.like(from, new MessageObject(currentAccount, m, null, null, null, null, null, true, true, 0, false, false, false, isPlain() ? 0 : SEARCH_TYPE));
        } catch (Exception e) {
            FileLog.e(e);
            return null;
        }
    }

    protected static TLRPC.Message copy(MessageObject from) {
        final TLRPC.Message m = NekoDb.unpack(NekoDb.pack(from.messageOwner), from.getDialogId());
        if (m != null) m.attachPath = from.messageOwner.attachPath;
        return m;
    }

    protected static boolean isSame(MessageObject a, MessageObject b) {
        return a.getRealId() == b.getRealId() && a.getDialogId() == b.getDialogId();
    }

    /** The bubbles on the page, without dates and service rows; the newest first. */
    protected final List<MessageObject> shown() {
        final List<MessageObject> result = new ArrayList<>();
        for (MessageObject m : messages) {
            if (m.contentType == ChatItemType.MESSAGE && m.messageOwner.realId != 0) result.add(m);
        }
        return result;
    }

    /** Takes bubbles off the page; new ones need {@link #reopen}. */
    protected final void removeShown(List<MessageObject> gone) {
        final ArrayList<Integer> ids = new ArrayList<>();
        for (MessageObject m : gone) ids.add(m.getId());
        if (!ids.isEmpty()) didReceivedNotification(NotificationCenter.messagesDeleted, currentAccount, ids, 0L, false);
    }

    protected final void reopen() {
        presentFragment(again(), true, true);
    }

    /** The chat page takes news only from its own chat and by the ids that it shows. */
    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        super.didReceivedNotification(id, account, args);
        if (id == NotificationCenter.messageTranslated || id == NotificationCenter.messageTranslating) {
            if (messages.contains(args[0])) textChanged((MessageObject) args[0], id == NotificationCenter.messageTranslated);
        } else if (id == NotificationCenter.messagesReadContent) {
            for (MessageObject m : shown()) {
                if (m.getDialogId() != (Long) args[0] || !((List<?>) args[1]).contains(m.getRealId())) continue;
                m.setContentIsRead();
                if (list != null) list.invalidateViews();
            }
        } else if (id == NotificationCenter.messagesDeleted && isLive() && !(Boolean) args[2]) {
            final List<MessageObject> gone = shown();
            gone.removeIf(m -> m.getChannelId() != (Long) args[1] || !((List<?>) args[0]).contains(m.getRealId()));
            removeShown(gone);
        } else if (id == NotificationCenter.didReceiveNewMessages && nextId < FIRST_ID && (Integer) args[3] == MODE_DEFAULT) {
            add(news((Long) args[0], (List<MessageObject>) args[1]));
        }
    }

    /** An answer of the AI. */
    private void textChanged(MessageObject bubble, boolean ready) {
        if (ready) bubble.updateTranslation(false);
        bubble.forceUpdate = true;
        updateMessageAnimated(bubble, false);
    }

    protected final void redraw() {
        if (list != null && list.getAdapter() != null) list.getAdapter().notifyDataSetChanged();
    }

    // endregion
    // region views

    @Override
    public View createView(Context context) {
        final View view = super.createView(context);
        list = null;
        ChatActivityTopPanelLayout top = null;
        for (int i = 0; i < contentView.getChildCount(); i++) {
            final View v = contentView.getChildAt(i);
            if (v instanceof ChatActivityTopPanelLayout) top = (ChatActivityTopPanelLayout) v;
            else if (v instanceof RecyclerListView && list == null) list = (RecyclerListView) v;
        }
        final ViewGroup island = chatInputViewsContainer.getInputIslandBubbleContainer();
        for (int i = 0; i < island.getChildCount(); i++) {
            if (!(island.getChildAt(i) instanceof ChatActivityActionsButtonsLayout)) continue;
            forwardBar = (ChatActivityActionsButtonsLayout) island.getChildAt(i);
            forwardBar.setForwardButtonOnClickListener(v -> forward(selected()));
            forwardBar.showReplyButton(false, false);
        }
        avatarContainer.ignoreTouches = true;
        updateTitle(false);
        if (hasProxyButton()) ProxyButton.add(this, actionBar.createMenu());
        onPageCreated(context, top);
        updateBottomOverlay(false);
        return view;
    }

    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
        list = null;
    }

    @Override
    public void updateTitle(boolean animated) {
        if (avatarContainer != null) avatarContainer.setTitle(pageTitle());
    }

    /** RA22: beside the title there is room for one icon; more of them need more, in the steps of Telegram. */
    public final int titleMargin(int one) {
        final ActionBarMenu menu = actionBar.createMenu();
        int icons = 0;
        for (int i = 0; i < menu.getChildCount(); i++) if (menu.getChildAt(i).getVisibility() == View.VISIBLE) icons++;
        return one + 40 * Math.max(icons - 1, 0);
    }

    protected final void setAvatar(int icon) {
        final Drawable image = getContext().getDrawable(icon).mutate();
        image.setColorFilter(new PorterDuffColorFilter(0xFFFFFFFF, PorterDuff.Mode.SRC_IN));
        final CombinedDrawable avatar = new CombinedDrawable(Theme.createCircleDrawable(dp(42), getThemedColor(Theme.key_avatar_backgroundBlue), getThemedColor(Theme.key_avatar_background2Blue)), image);
        avatar.setCustomSize(dp(42), dp(42));
        avatar.setIconSize(dp(24), dp(24));
        avatarContainer.avatarImageView.setImageDrawable(avatar);
    }

    protected final void addEmptyText(FrameLayout container, int string) {
        final LinearLayout box = new LinearLayout(getContext());
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(10), dp(4), dp(10), dp(6));
        box.setBackground(Theme.createServiceDrawable(dp(6), box, contentView, getResourceProvider()));
        final RLottieImageView duck = new RLottieImageView(getContext());
        duck.setAnimation(R.raw.utyan_gallery, 120, 120);
        duck.setAutoRepeat(true);
        duck.playAnimation();
        box.addView(duck, LayoutHelper.createLinear(120, 120, Gravity.CENTER_HORIZONTAL, 0, 0, 0, 12));
        final TextView text = new TextView(getContext());
        text.setText(getString(string));
        text.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        text.setGravity(Gravity.CENTER);
        text.setMaxWidth(dp(260));
        ThemeBind.textColor(text, Theme.key_chat_serviceText, getResourceProvider());
        box.addView(text, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));
        container.addView(box, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER));
    }

    private FrameLayout bar;
    private boolean editorShown;

    /** M4 */
    public final void barCreated(FrameLayout bar) {
        this.bar = bar;
        bar.removeAllViews();
        // the official bar can take the focus: Android gives the first tap to that and it never becomes a click
        bar.setFocusableInTouchMode(false);
        onBarCreated(bar);
    }

    /** M6 */
    public final void emptyViewCreated(FrameLayout container) {
        onEmptyViewCreated(container);
    }

    @Override
    public void updateBottomOverlay(boolean animated) {
        super.updateBottomOverlay(animated);
        if (bar == null || chatActivityEnterView == null) return;
        chatActivityEnterView.setVisibility(editorShown ? View.VISIBLE : View.INVISIBLE);
        bar.setVisibility(editorShown ? View.INVISIBLE : View.VISIBLE);
        chatInputViewsContainer.blurredBackgroundDrawable.setRadius(dp(editorShown ? ChatInputViewsContainer.INPUT_BUBBLE_RADIUS : BAR_HEIGHT / 2f));
    }

    /** The official input in the place of the bar. */
    protected final void setEditorShown(boolean shown) {
        editorShown = shown;
        updateBottomOverlay(false);
        contentView.requestLayout();
    }

    /** M5 */
    public final float barHeight(boolean target) {
        return editorShown ? Math.max(chatActivityEnterView.getIslandTotalHeight(target), dp(44)) : dp(BAR_HEIGHT);
    }

    /** No link of these pages is looked up on the server. */
    @Override
    public void searchLinks(CharSequence text, boolean force) {
    }

    // endregion
    // region selection

    /** D3: the official icons would act on the generated ids; ours take their places. */
    public final void selectionBarCreated(ActionBarMenu bar, List<View> views) {
        for (View v : views) bar.removeView(v);
        views.clear();
        ChatSelection.addBetween(bar, views);
        fillSelectionBar(bar, views);
    }

    protected void fillSelectionBar(ActionBarMenu bar, List<View> views) {
        addSelectionIcons(bar, views);
        ForwardMenu.fill(icon(bar, views, FORWARDS, R.drawable.msg_forward, R.string.Forward));
        if (canDelete()) icon(bar, views, DELETE, R.drawable.msg_delete, R.string.Delete);
        final ActionBarMenuItem more = icon(bar, views, MORE, R.drawable.ic_ab_other, R.string.AccDescrMoreOptions);
        Hold.on(more.addSubItem(SAVE, R.drawable.msg_download, getString(R.string.SaveToDownloads)));
        Hold.on(more.addSubItem(COPY, R.drawable.msg_copy, getString(R.string.Copy)));
        if (canQueue()) more.addSubItem(QUEUE, R.drawable.neko_download_manager, getString(R.string.NekoDmAdd));
        more.addSubItem(TRANSLATE, R.drawable.msg_translate, getString(R.string.TranslateMessage));
    }

    protected void onSelectionChanged(ActionBarMenu bar, List<MessageObject> selected) {
        show(bar, ChatSelection.BETWEEN, selected.size() > 1);
        final ActionBarMenuItem more = bar.getItem(MORE);
        if (more == null) return;
        final List<MessageObject> real = originals(selected);
        final boolean save = MessageActions.canSave(real), text = text(selected).length() > 0, queue = canQueue() && DownloadAdder.canAddAny(real);
        more.setSubItemShown(SAVE, save);
        more.setSubItemShown(COPY, text);
        more.setSubItemShown(QUEUE, queue);
        more.setSubItemShown(TRANSLATE, text);
        more.setVisibility(save || text || queue ? View.VISIBLE : View.GONE);
    }

    /** A click on an icon of the header or of the selection bar. */
    protected boolean onIconClick(int id) {
        if (id == MORE || id == FORWARDS) return true;
        if (ForwardMenu.has(id)) {
            ForwardMenu.click(this, id, originals(selected()), this::clearSelectionMode);
            return true;
        }
        if (id < FORWARD || id > QUEUE) return false;
        final List<MessageObject> selected = selected();
        if (id != FORWARD && id != DELETE && !(id == COPY && Hold.now())) clearSelectionMode();
        onMenuClick(id, selected);
        return true;
    }

    /** D4 */
    public final void selectionChanged(ActionBarMenu bar, SparseArray<MessageObject>[] selected) {
        this.selected = selected;
        onSelectionChanged(bar, selected());
        // the official code decides about "Reply" after this call
        AndroidUtilities.runOnUIThread(() -> {
            if (forwardBar == null) return;
            forwardBar.showReplyButton(false, false);
            if (isPlain()) forwardBar.showForwardButton(false, false);
        });
    }

    /** D5 */
    public final boolean iconClicked(int id) {
        return id == -1 ? !actionBar.isActionModeShowed() && onBackIcon() : onIconClick(id);
    }

    /** The bubbles that are selected, from top to bottom. */
    protected final List<MessageObject> selected() {
        final List<MessageObject> result = new ArrayList<>();
        if (selected == null) return result;
        for (SparseArray<MessageObject> part : selected) {
            for (int i = 0; i < part.size(); i++) result.add(part.valueAt(i));
        }
        Collections.sort(result, (a, b) -> a.getId() - b.getId());
        return result;
    }

    // endregion
    // region menu of a bubble

    /** D1 */
    public final void fillMenu(MessageObject message, ArrayList<Integer> icons, ArrayList<CharSequence> items, ArrayList<Integer> options) {
        icons.clear();
        items.clear();
        options.clear();
        onMenu(message, (option, icon, text) -> {
            icons.add(icon);
            items.add(getString(text));
            options.add(option);
        });
    }

    private void onMenu(MessageObject message, Menu menu) {
        final List<MessageObject> one = Collections.singletonList(message), real = originals(one);
        final boolean secret = DialogObject.isEncryptedDialog(message.getDialogId());
        menu.add(GO_TO, R.drawable.msg_views, R.string.NekoDmGoTo);
        if (text(one).length() > 0) {
            menu.add(COPY, R.drawable.msg_copy, R.string.Copy);
            menu.add(PIECE, R.drawable.neko_copy_piece, R.string.NekoCopyPiece);
            menu.add(TRANSLATE, R.drawable.msg_translate, R.string.TranslateMessage);
        }
        if (!secret && AiTools.fits(this, message, one)) {
            menu.add(AiTools.OPTION, R.drawable.neko_ai_tools, R.string.NekoAiTools);
            if (!MessageActions.isProtected(this, real)) menu.add(AiTools.ASK, R.drawable.msg2_ask_question, R.string.NekoAiAsk);
        }
        if (MessageActions.canSave(real)) menu.add(SAVE, R.drawable.msg_download, R.string.SaveToDownloads);
        if (MessageActions.hasFiles(this, one)) menu.add(SHARE, R.drawable.msg_shareout, R.string.ShareFile);
        menu.add(FORWARD, R.drawable.msg_forward, R.string.Forward);
        if (!secret && message.contentType == ChatItemType.MESSAGE && message.canForwardMessage() && !MessageActions.isProtected(this, real)) menu.add(SPECIAL, R.drawable.neko_forward_special, R.string.NekoSf);
        if (canDelete()) menu.add(DELETE, R.drawable.msg_delete, R.string.Delete);
        if (canQueue() && DownloadAdder.canAddAny(real)) menu.add(QUEUE, R.drawable.neko_download_manager, R.string.NekoDmAdd);
        if (!MessageMenu.fileName(message).isEmpty()) menu.add(COPY_NAME, R.drawable.msg_copy, R.string.NekoCopyFileName);
        // an earlier text has no id of its own
        if (message.contentType == ChatItemType.MESSAGE && message.getRealId() > 0) menu.add(DETAILS, R.drawable.msg_info, R.string.NekoDetails);
    }

    /** D2 */
    public final void menuClicked(int option, List<MessageObject> messages) {
        onMenuClick(option, messages);
    }

    /** Held, "Copy" shows the links and "Save" asks for a name. */
    public static boolean canHold(int option) {
        return option == COPY || option == SAVE;
    }

    private void onMenuClick(int option, List<MessageObject> messages) {
        final ArrayList<MessageObject> real = originals(messages);
        if (real.isEmpty()) return;
        switch (option) {
            case GO_TO:
                goTo(messages.get(0));
                break;
            case COPY:
                if (Hold.now()) LinkExtractor.show(this, messages);
                else MessageActions.copyText(this, messages);
                break;
            case PIECE:
                MessageActions.copyPiece(this, messages);
                break;
            case TRANSLATE:
                MessageActions.translate(this, messages);
                break;
            case AiTools.ASK:
                AiTools.ask(this, messages.get(0), null);
                break;
            case SAVE:
                if (Hold.now() && real.size() == 1) MessageActions.saveAs(this, real.get(0), FileSave.Place.DOWNLOADS);
                else MessageActions.saveToDownloads(real);
                break;
            case SHARE:
                MessageActions.share(this, real);
                break;
            case FORWARD:
                forward(messages);
                break;
            case SPECIAL:
                ForwardMenu.click(this, ForwardMenu.SPECIAL, real, () -> {});
                break;
            case DELETE:
                delete(messages);
                break;
            case QUEUE:
                DownloadAdder.add(this, real);
                break;
            case COPY_NAME:
                Clip.text(this, MessageMenu.fileName(messages.get(0)));
                break;
            case DETAILS:
                presentFragment(new MessageDetailsActivity(real.get(0), null));
                break;
        }
    }

    // endregion
    // region actions, all with the original messages

    protected void goTo(MessageObject shown) {
        MessageActions.goTo(this, shown);
    }

    public final ArrayList<MessageObject> originals(List<MessageObject> shown) {
        final ArrayList<MessageObject> result = new ArrayList<>();
        for (MessageObject m : shown) {
            final MessageObject o = original(m);
            if (o != null) result.add(o);
        }
        return result;
    }

    /** RC2: "Delete" of the viewer; false when it is the deletion in the chat. */
    public final boolean deleteShown(MessageObject bubble, Runnable close) {
        if (bubble == null || !canDelete()) return false;
        close.run();
        delete(Collections.singletonList(bubble));
        return true;
    }

    private static CharSequence text(List<MessageObject> shown) {
        return MessageActions.text(shown);
    }

    public final void forward(List<MessageObject> shown) {
        final ArrayList<MessageObject> list = originals(shown);
        if (!list.isEmpty()) ForwardSheet.start(this, list, null, this::clearSelectionMode);
    }

    protected static ActionBarMenuItem icon(ActionBarMenu bar, List<View> views, int id, int icon, int text) {
        final ActionBarMenuItem item = bar.addItemWithWidth(id, icon, AndroidUtilities.dp(44), getString(text));
        if (views != null) views.add(item);
        return item;
    }

    private static void show(ActionBarMenu bar, int id, boolean shown) {
        final View item = bar.getItem(id);
        if (item != null) item.setVisibility(shown ? View.VISIBLE : View.GONE);
    }

    // endregion
}
