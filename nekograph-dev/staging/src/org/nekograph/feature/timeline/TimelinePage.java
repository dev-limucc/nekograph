package org.nekograph.feature.timeline;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;
import android.widget.FrameLayout;

import org.nekograph.core.Peers;
import org.nekograph.core.Setting;
import org.nekograph.core.StoredMessages;
import org.nekograph.design.Hint;
import org.nekograph.feature.bubble.ShortText;
import org.nekograph.feature.categories.Categories;
import org.nekograph.feature.categories.CategoriesActivity;
import org.nekograph.feature.categories.CategorySheet;
import org.nekograph.feature.lock.Locks;
import org.nekograph.feature.multichat.MultiChatPage;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.Components.ChatActivityTopPanelLayout;
import org.telegram.ui.Components.ItemOptions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The posts of all channels in one page, from what is stored on the phone. Nothing is marked as read. */
public final class TimelinePage extends MultiChatPage {

    private static final int CATEGORIES = 1001, SETTINGS = 1002, PAGE = 30;
    private static final int[] OWNERS = {R.string.NekoTimelineAll, R.string.NekoTimelineOwn, R.string.NekoTimelineOther};

    public static final Setting owners = Setting.pick("timeline_owner", R.string.NekoTimelineOwner, 0, OWNERS).aside();

    public static final Setting direction = Setting.pick("timeline_direction", R.string.NekoDirection, 0, R.string.NekoDirectionUp, R.string.NekoDirectionDown).aside();

    private final int owner, category;
    private final List<MessageObject> page = new ArrayList<>();
    private final StoredMessages.Place place = new StoredMessages.Place();

    public TimelinePage() {
        this(owners.get(), Categories.ALL);
    }

    private TimelinePage(int owner, int category) {
        this.owner = owner;
        this.category = category;
        reversed = direction.get() == 1;
    }

    private List<Long> channels() {
        final List<Long> ids = new ArrayList<>();
        for (TLGen_Dialog d : getMessagesController().getAllDialogs()) if (isShown(d)) ids.add(d.id);
        return ids;
    }

    private boolean isShown(TLGen_Dialog d) {
        final TLGen_Chat chat = d == null || d.folder_id != 0 || d.id >= 0 ? null : getMessagesController().getChat(-d.id);
        if (!ChatObject.isChannelAndNotMegaGroup(chat) || chat.restricted || !Categories.isIn(currentAccount, category, d.id) || Locks.isGuarded(currentAccount, d.id)) return false;
        final boolean own = chat.creator || chat.admin_rights != null;
        return owner == 0 || own == (owner == 1);
    }

    @Override
    protected void whenReady(Runnable action) {
        read(new ArrayList<>(), action);
    }

    private void read(List<TLRPC.Message> found, Runnable action) {
        StoredMessages.part(currentAccount, "data, mid, uid, date, media, forwards", "messages_v2", "uid IN(" + TextUtils.join(",", channels()) + ") AND mid > 0", place, PAGE, (m, row) -> {
            if (!isPost(m)) return false;
            if ((m.flags & TLRPC.MESSAGE_FLAG_HAS_VIEWS) != 0) {
                m.views = row.intValue(4);
                m.forwards = row.intValue(5);
            }
            return true;
        }, part -> {
            found.addAll(part);
            if (place.more && found.size() < PAGE) {
                read(found, action);
                return;
            }
            Peers.load(currentAccount, Collections.emptyList(), found, () -> {
                page.clear();
                for (TLRPC.Message m : found) page.add(0, post(m));
                action.run();
            });
        });
    }

    /** "The photo was changed" does not say of which channel. */
    private static boolean isPost(TLRPC.Message m) {
        return !(m instanceof TLRPC.TL_messageService);
    }

    private MessageObject post(TLRPC.Message m) {
        return ShortText.inTimeline(new MessageObject(currentAccount, m, false, true));
    }

    @Override
    protected List<MessageObject> news(long dialog, List<MessageObject> messages) {
        final List<MessageObject> posts = new ArrayList<>();
        if (isShown(getMessagesController().dialogs_dict.get(dialog))) for (MessageObject m : messages) if (isPost(m.messageOwner)) posts.add(post(m.messageOwner));
        return posts;
    }

    @Override
    protected List<MessageObject> pageMessages() {
        return page;
    }

    @Override
    protected boolean hasMore() {
        return place.more;
    }

    @Override
    protected int pageDate(int index, MessageObject message) {
        return message.messageOwner.date;
    }

    @Override
    protected boolean hasProxyButton() {
        return true;
    }

    @Override
    protected CharSequence pageTitle() {
        return getString(R.string.NekoTimeline);
    }

    @Override
    protected MultiChatPage again() {
        return new TimelinePage(owner, category);
    }

    private void change(int owner, int category) {
        if (owner != this.owner || category != this.category) presentFragment(new TimelinePage(owner, category), true, true);
    }

    @Override
    public CharSequence pageNote() {
        return getString(OWNERS[owner]) + (category == Categories.ALL ? "" : " - " + Categories.title(category));
    }

    @Override
    protected void onPageCreated(Context context, ChatActivityTopPanelLayout top) {
        setAvatar(R.drawable.neko_timeline);
        final ActionBarMenu menu = actionBar.createMenu();
        menu.addItem(CATEGORIES, category == Categories.ALL ? R.drawable.neko_categories : R.drawable.neko_categories_on).setContentDescription(getString(R.string.NekoCategories));
        menu.addItem(SETTINGS, R.drawable.msg_settings).setContentDescription(getString(R.string.Settings));
        Hint.TIMELINE.tell(this, null);
    }

    @Override
    public int leftIcon() {
        return R.drawable.msg_view_file;
    }

    @Override
    public void onLeftButton(View button) {
        final ItemOptions menu = ItemOptions.makeOptions(this, button);
        for (int i = 0; i < OWNERS.length; i++) {
            final int choice = i;
            menu.addChecked(i == owner, getString(OWNERS[i]), () -> change(choice, category));
        }
        menu.show();
    }

    @Override
    protected void onEmptyViewCreated(FrameLayout container) {
        addEmptyText(container, R.string.NekoTimelineEmpty);
    }

    @Override
    protected boolean onIconClick(int id) {
        switch (id) {
            case CATEGORIES:
                if (Categories.any(currentAccount)) CategorySheet.pick(this, category, chosen -> change(owner, chosen));
                else presentFragment(new CategoriesActivity());
                return true;
            case SETTINGS:
                NekoSettingsActivity.open(this, owners);
                return true;
        }
        return super.onIconClick(id);
    }

    @Override
    protected boolean canDelete() {
        return false;
    }

    @Override
    protected boolean isLive() {
        return true;
    }
}
