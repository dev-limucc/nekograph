package org.nekograph.feature.bubble;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.ViewGroup;

import org.nekograph.core.ChatKind;
import org.nekograph.core.NekoDb;
import org.nekograph.core.Setting;
import org.nekograph.design.Pages;
import org.nekograph.design.glass.GlassPour;
import org.nekograph.design.glass.GlassRim;
import org.nekograph.feature.favorite.FavoriteMessages;
import org.nekograph.feature.kept.Kept;
import org.nekograph.feature.multichat.MultiChatPage;
import org.nekograph.feature.select.MessageActions;
import org.nekograph.items.ItemSet;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.TranslateController;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.ItemOptions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The round buttons beside the bubble of one cell, the last one of {@link #IN} or {@link #OUT} at the bottom. */
public final class SideButtons {

    /** Value of ChatMessageCell.drawSideButton: instead of the official button, ours are drawn. */
    private static final int OURS = 6;
    private static final int OFFICIAL_SHARE = 1, OFFICIAL_GO_TO = 2;
    /** The official way to the original message, as one of ours. */
    private static final ItemSet.Item GO_TO = new ItemSet.Item("go_to", R.string.NekoDmGoTo, R.drawable.filled_open_message, true);

    /** Telegram's own button for the summary of a long message; it stands only beside received ones. */
    public static final Setting summary = Setting.toggle("side_summary", R.string.SummaryTitle, true).when(() -> false).onChange(Pages::rebuild);
    public static final ItemSet IN = new ItemSet("side_in", R.string.NekoSideIn, R.string.NekoZoneSide).with(summary)
            .add("whole", R.string.NekoShortWhole, R.drawable.neko_whole)
            .add("save", R.string.NekoSendToSaved, R.drawable.neko_cloud)
            .add("favorite", R.string.NekoFavoriteAdd, R.drawable.neko_tab_favorite)
            .add("share", R.string.ShareFile, R.drawable.msg_shareout);
    public static final ItemSet OUT = new ItemSet("side_out", R.string.NekoSideOut, R.string.NekoZoneSide)
            .add("whole", R.string.NekoShortWhole, R.drawable.neko_whole)
            .add("save", R.string.NekoSendToSaved, R.drawable.neko_cloud, false, null)
            .add("favorite", R.string.NekoFavoriteAdd, R.drawable.neko_tab_favorite, false, null)
            .add("share", R.string.ShareFile, R.drawable.msg_shareout, false, null)
            .add("edit", R.string.Edit, R.drawable.msg_edit);
    public static final Setting saveKinds = Setting.flags("side_save_kinds", R.string.NekoSideSaveKinds, ChatKind.ALL, ChatKind.NAMES);
    public static final Setting favoriteKinds = Setting.flags("side_favorite_kinds", R.string.NekoSideFavoriteKinds, ChatKind.ALL, ChatKind.NAMES).info(R.string.NekoSideFavoriteKindsInfo);
    public static final Setting shareKinds = Setting.flags("side_share_kinds", R.string.NekoSideShareKinds, ChatKind.ALL & ~ChatKind.USER, ChatKind.NAMES);
    public static final Setting floating = Setting.toggle("side_floating", R.string.NekoSideFloating, true).info(R.string.NekoSideFloatingInfo);

    private final ChatMessageCell cell;
    /** null: a cell outside of a chat, it has only the official button. */
    private ChatActivity page;
    private final RectF rect = new RectF();
    private List<ItemSet.Item> items = Collections.emptyList();
    /** There is an original to go to; that button stays the lowest one. */
    private boolean goesBack;
    private int pressed = -1, held = -1;
    private float x, y, bottom;
    private final Runnable hold = this::startQuickShare;

    public SideButtons(ChatMessageCell cell) {
        this.cell = cell;
    }

    /** An open summary keeps its button, or nobody could close it. */
    public static boolean showsSummary(MessageObject m) {
        return summary.on() || m.messageOwner.summarizedOpen;
    }

    public ChatActivity page() {
        return page;
    }

    public void setPage(ChatActivity page) {
        this.page = page;
    }

    /** The page when it shows messages of many chats; its bubbles are copies with ids of their own. */
    private MultiChatPage many() {
        return page instanceof MultiChatPage ? (MultiChatPage) page : null;
    }

    /** Nothing stands beside a message that is planned or not sent yet. */
    private static boolean isReady(MessageObject m) {
        return m != null && !m.scheduled && !m.isQuickReply() && m.isSent();
    }

    private List<ItemSet.Item> find(MessageObject bubble, boolean isLong) {
        final MultiChatPage many = many();
        final MessageObject m = many == null ? bubble : many.original(bubble);
        if (page == null || !isReady(m)) return Collections.emptyList();
        final List<MessageObject> one = Collections.singletonList(m);
        // for a page of many chats and for what a search has found the switches of the channels count; 0: a protected or a secret chat, nothing is taken out of it
        final int kind = !FavoriteMessages.canMark(page, one) ? 0 : many != null || m.searchType != 0 ? ChatKind.CHANNEL : ChatKind.of(page.getCurrentAccount(), m.getDialogId());
        final List<ItemSet.Item> found = new ArrayList<>();
        for (ItemSet.Item item : (m.isOutOwner() ? OUT : IN).resolve().get(0)) {
            if (many == null ? !belongs(item.key, m) : !many.hasSideButton(item.key)) continue;
            if ("whole".equals(item.key) ? isLong && showsWhole(bubble) : fits(item.key, m, one, kind)) found.add(item);
        }
        return found;
    }

    /** A search, the own Saved Messages and the pinned messages have only some of the buttons. */
    private boolean belongs(String key, MessageObject m) {
        if ("whole".equals(key)) return true;
        if (m.searchType != 0) return "save".equals(key) || "share".equals(key) && m.searchType == ChatActivity.SEARCH_CHANNEL_POSTS && m.needDrawShareButton();
        if (m.isSaved) return "edit".equals(key) || "favorite".equals(key) && page.getChatMode() != ChatActivity.MODE_SAVED;
        return !"share".equals(key) || page.getChatMode() != ChatActivity.MODE_PINNED;
    }

    private boolean fits(String key, MessageObject m, List<MessageObject> one, int kind) {
        switch (key) {
            case "save":
                return (saveKinds.get() & kind) != 0 && MessageActions.canSendToSaved(page, one);
            case "favorite":
                return (favoriteKinds.get() & kind) != 0;
            case "share":
                return (shareKinds.get() & kind) != 0 && m.canForwardMessage() && (many() != null || !Kept.isDeleted(m));
            case "edit":
                return m.canEditMessage(page.getCurrentChat()) && m.getDialogId() != page.getMergeDialogId() && m.type != MessageObject.TYPE_STORY && m.type != MessageObject.TYPE_POLL && edited(m) != null;
        }
        return false;
    }

    /** What "Edit" changes: an album has its text at one of its messages. null: at several, as in the menu nothing can be changed then. */
    private MessageObject edited(MessageObject m) {
        final MessageObject.GroupedMessages group = cell.getCurrentMessagesGroup();
        if (group == null || group.isDocuments || group.messages.isEmpty()) return m;
        MessageObject found = null;
        for (MessageObject one : group.messages) {
            if (TextUtils.isEmpty(one.caption)) continue;
            if (found != null) return null;
            found = one;
        }
        return found != null ? found : group.messages.get(0);
    }

    /** The button that opens a long text. An album has its buttons at another message than its text. */
    private boolean showsWhole(MessageObject m) {
        final MultiChatPage many = many();
        return ShortText.button.get() == 1 && isReady(m) && cell.getCurrentMessagesGroup() == null && (many == null || many.hasSideButton("whole")) && (m.isOutOwner() ? OUT : IN).isShown("whole");
    }

    /** Keeps the place beside the bubble free. */
    public boolean wants(MessageObject m) {
        return !find(m, ShortText.mayBeLong(m)).isEmpty() || page != null && TranslateController.isSummarizable(m);
    }

    /** What the cell should draw: the official button, ours, or none. */
    public int prepare(MessageObject m, int button) {
        pressed = -1;
        items = Collections.emptyList();
        if (page == null) return button;
        final boolean free = isFree(m, button);
        ShortText.setBeside(m, free && showsWhole(m));
        if (!free) return button;
        goesBack = many() == null && button == OFFICIAL_GO_TO && (cell.isPinnedChat || m.needDrawShareButton());
        return choose(m);
    }

    private boolean isFree(MessageObject m, int button) {
        if (button == OFFICIAL_SHARE || button == OFFICIAL_GO_TO && !cell.isPinnedChat) return true;
        // there the official code gives every picture of an album the same button
        return cell.getCurrentPosition() == null && (button == OFFICIAL_GO_TO || m.searchType == ChatActivity.SEARCH_MY_MESSAGES && !cell.isCompactMode());
    }

    /** The caption is measured: now it is known whether it is a long one. */
    public int finish(MessageObject m, int button) {
        return page != null && (button == OURS || button == OFFICIAL_GO_TO || button == 0) && ShortText.isBeside(m) ? choose(m) : button;
    }

    private int choose(MessageObject m) {
        items = find(m, ShortText.isLong(m));
        if (goesBack && !items.isEmpty()) items.add(GO_TO);
        return !items.isEmpty() ? OURS : goesBack ? OFFICIAL_GO_TO : 0;
    }

    private boolean isCollapsed() {
        if (items.size() < 2) return false;
        final int height = cell.getBackgroundDrawableBottom() - cell.getBackgroundDrawableTop(), needed = items.size() * dp(38);
        // the button of the summary stands above them
        return height < needed || height < needed + dp(47) && TranslateController.isSummarizable(cell.getMessageObject());
    }

    private int count() {
        return isCollapsed() ? 1 : items.size();
    }

    public boolean isOurs() {
        return !items.isEmpty();
    }

    /** false: the official button is to be drawn. During the quick share the held one is drawn there, only the others here. */
    public boolean draw(Canvas canvas, float x, float y, boolean quick, boolean there) {
        if (items.isEmpty()) return false;
        this.x = x;
        bottom = y;
        this.y = place();
        final Paint paint = cell.getThemedPaint(Theme.key_paint_chatActionBackground), selected = cell.getThemedPaint(Theme.key_paint_chatActionBackgroundSelected);
        cell.applyServiceShaderMatrix();
        for (int i = 0, n = count(); i < n; i++) {
            if (quick && there != (i == held)) continue;
            final float cx = x + dp(16), cy = top(i) + dp(16);
            canvas.drawCircle(cx, cy, dp(16), pressed == i ? selected : paint);
            if (cell.hasGradientService()) canvas.drawCircle(cx, cy, dp(16), Theme.chat_actionBackgroundGradientDarkenPaint);
            rect.set(cx - dp(16), cy - dp(16), cx + dp(16), cy + dp(16));
            GlassRim.light(canvas, rect, 1);
            final Drawable icon = icon(i);
            icon.setBounds((int) cx - dp(10), (int) cy - dp(10), (int) cx + dp(10), (int) cy + dp(10));
            icon.draw(canvas);
        }
        return true;
    }

    private Drawable icon(int i) {
        final int id = isCollapsed() ? R.drawable.ic_ab_other : isMarked(items.get(i)) ? R.drawable.neko_tab_favorite_on : isOpen(items.get(i)) ? R.drawable.neko_whole_less : items.get(i).icon;
        return SideIcons.get(cell.getContext(), id, cell.getThemedColor(Theme.key_chat_serviceIcon));
    }

    private boolean isMarked(ItemSet.Item item) {
        return "favorite".equals(item.key) && FavoriteMessages.has(cell.getMessageObject());
    }

    private boolean isOpen(ItemSet.Item item) {
        return "whole".equals(item.key) && ShortText.isWhole(cell.getMessageObject());
    }

    private float top(int i) {
        return y - (count() - 1 - i) * dp(38);
    }

    /** Where the lowest button is: beside a tall bubble it stays at the end of what can be seen of it. */
    private float place() {
        if (!floating.on() || !(cell.getParent() instanceof ViewGroup)) return bottom;
        final ViewGroup list = (ViewGroup) cell.getParent();
        final float visible = list.getHeight() - list.getPaddingBottom() - cell.getY() - dp(41);
        final float highest = Math.min(bottom, cell.getBackgroundDrawableTop() + (count() - 1) * dp(38));
        return Math.max(highest, Math.min(bottom, visible));
    }

    /** For something the cell draws over its button. */
    public float above(float official) {
        return items.isEmpty() ? official : official + y - bottom - (count() - 1) * dp(38);
    }

    /** Where the quick share begins. */
    public float heldTop(float official) {
        return items.isEmpty() || held < 0 ? official : top(held);
    }

    public void scrolled() {
        if (!items.isEmpty() && place() != y) cell.invalidate();
    }

    public boolean touch(MotionEvent e) {
        if (items.isEmpty()) return false;
        final int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            press(cell.getDelegate() != null && cell.getDelegate().canPerformActions() ? at(e.getX(), e.getY()) : -1);
            if (pressed >= 0 && isShare(pressed)) cell.postDelayed(hold, ViewConfiguration.getLongPressTimeout());
            return pressed >= 0;
        }
        if (pressed < 0) return false;
        final int was = pressed;
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL || at(e.getX(), e.getY()) != was) press(-1);
        if (action == MotionEvent.ACTION_UP) click(was);
        return true;
    }

    private void press(int i) {
        cell.removeCallbacks(hold);
        if (pressed == i) return;
        pressed = i;
        cell.invalidate();
    }

    private boolean isShare(int i) {
        for (ItemSet.Item item : isCollapsed() ? items : Collections.singletonList(items.get(i))) if ("share".equals(item.key)) return true;
        return false;
    }

    /** "Share", held: the official quick choice of chats takes over, with the finger that is still down. */
    private void startQuickShare() {
        if (pressed < 0 || cell.getDelegate() == null) return;
        held = pressed;
        press(-1);
        cell.startQuickShare();
    }

    private int at(float px, float py) {
        if (px < x - dp(8) || px > x + dp(40)) return -1;
        for (int i = 0, n = count(); i < n; i++) if (py >= top(i) - dp(3) && py < top(i) + dp(35)) return i;
        return -1;
    }

    private void click(int i) {
        if (!isCollapsed()) {
            if (i < items.size()) run(items.get(i));
            return;
        }
        final ItemOptions menu = ItemOptions.makeOptions(page, cell);
        for (ItemSet.Item item : items) {
            final int icon = isMarked(item) ? R.drawable.msg_unfave : isOpen(item) ? R.drawable.neko_whole_less : item.icon;
            menu.add(icon, getString(isMarked(item) ? R.string.NekoFavoriteRemove : isOpen(item) ? R.string.NekoShortLess : item.title), () -> run(item));
        }
        rect.set(x, top(0), x + dp(32), top(0) + dp(32));
        GlassPour.from(cell, rect);
        menu.show();
    }

    private void run(ItemSet.Item item) {
        final MessageObject m = cell.getMessageObject();
        final MessageObject.GroupedMessages group = cell.getCurrentMessagesGroup();
        final List<MessageObject> messages = group == null || group.isDocuments ? Collections.singletonList(m) : new ArrayList<>(group.messages);
        final MultiChatPage many = many();
        switch (item.key) {
            case "whole":
                ShortText.toggle(page, m);
                break;
            case "save":
                MessageActions.sendToSaved(page, many != null ? many.originals(messages) : m.searchType != 0 ? originals(messages) : messages);
                break;
            case "favorite":
                FavoriteMessages.toggle(page, messages);
                cell.invalidate();
                break;
            case "share":
            case "go_to":
                if (many == null) cell.getDelegate().didPressSideButton(cell);
                else many.forward(messages);
                break;
            case "edit":
                // a recording that waits keeps the input
                if (!page.getChatActivityEnterView().hasAudioToSend()) page.startEditingMessageObject(edited(m));
                break;
        }
    }

    /** What a search has found has made-up ids; only the real ones can be sent on. */
    private List<MessageObject> originals(List<MessageObject> found) {
        final List<MessageObject> result = new ArrayList<>();
        for (MessageObject m : found) {
            final TLRPC.Message message = NekoDb.unpack(NekoDb.pack(m.messageOwner), m.getDialogId());
            if (message == null) continue;
            message.id = m.getRealId();
            result.add(new MessageObject(page.getCurrentAccount(), message, false, false));
        }
        return result;
    }
}
