package org.nekograph.feature.chatbar;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.nekograph.core.ChatKind;
import org.nekograph.core.Peers;
import org.nekograph.core.Setting;
import org.nekograph.feature.lock.Locks;
import org.nekograph.feature.multichat.MultiChatPage;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.ChatActivityEnterView;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.URLSpanUserMention;
import org.telegram.ui.Components.blur3.BlurredBackgroundDrawableViewFactory;
import org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundColorProvider;
import org.telegram.ui.Components.chat.buttons.ChatActivityBlurredRoundButton;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** The two bars of a chat: recent chats on the right, members of the group on the left. */
public final class ChatBars implements NotificationCenter.NotificationCenterDelegate {

    public static final Setting recent = Setting.toggle("chat_bars_recent", R.string.NekoBarRecent, true).info(R.string.NekoBarRecentInfo).keywords("quick switch");
    public static final Setting members = Setting.toggle("chat_bars_group", R.string.NekoBarMembers, true).info(R.string.NekoBarMembersInfo);
    public static final Setting startOpen = Setting.toggle("chat_bars_default_open", R.string.NekoBarStartOpen, false).when(recent::on);
    public static final Setting saved = Setting.toggle("chat_bars_recent_cloud", R.string.NekoBarSaved, true).when(recent::on);
    public static final Setting closeOnScroll = Setting.toggle("chat_bars_close_when_scroll", R.string.NekoBarCloseOnScroll, true).when(ChatBars::any);
    public static final Setting count = Setting.slider("chat_bars_count", R.string.NekoBarCount, 100, 2, 200).when(recent::on);
    public static final Setting memberCount = Setting.slider("chat_bars_group_count", R.string.NekoBarMemberCount, 100, 2, 200).when(members::on);
    public static final Setting kinds = Setting.flags("chat_bars_dialog_types", R.string.NekoBarKinds, ChatKind.ALL, ChatKind.NAMES).when(recent::on);
    public static final Setting states = Setting.flags("chat_bars_dialog_status", R.string.NekoBarStates, 7, R.string.NekoBarUnread, R.string.NekoBarUnreadMuted, R.string.NekoBarRead).when(recent::on);
    public static final Setting height = Setting.slider("chat_bars_height", R.string.NekoBarHeight, 80, 30, 200).when(ChatBars::any);
    public static final Setting pinned = Setting.text("chat_bars_pinned", 0, "").perAccount().chats().when(() -> false);

    static final int MAX_PINNED = 100;
    private static final String FROM_BAR = "neko_from_bar";
    private static final int UNREAD = 1, UNREAD_MUTED = 2, READ = 4;
    private static final int[] EVENTS = {NotificationCenter.updateInterfaces, NotificationCenter.dialogsNeedReload, NotificationCenter.notificationsSettingsUpdated};

    private final ChatActivity page;
    private final MessagesController mc;
    private final int account;
    private final Runnable panelChanged;
    private ChatBar recentBar, memberBar;
    private View leftButton;
    private int recentFilter, memberFilter;
    private List<Long> loadedMembers;
    private boolean searching;

    private static boolean any() {
        return recent.on() || members.on();
    }

    /** Null when this chat has no bars. */
    public static ChatBars attach(ChatActivity page, FrameLayout content, Theme.ResourcesProvider colors, BlurredBackgroundDrawableViewFactory glass, BlurredBackgroundColorProvider round, Runnable panelChanged) {
        final TLGen_Chat chat = page.getCurrentChat();
        final boolean group = members.on() && chat != null && !ChatObject.isChannelAndNotMegaGroup(chat) && page.getDialogId() != 0 && page.getChatMode() == 0;
        if (page.isInsideContainer || page.isInPreviewMode() || page instanceof MultiChatPage && ((MultiChatPage) page).isPlain() || !recent.on() && !group && leftIcon(page) == 0) return null;
        return new ChatBars(page, content, colors, glass, round, panelChanged, group);
    }

    private static int leftIcon(ChatActivity page) {
        return page instanceof MultiChatPage ? ((MultiChatPage) page).leftIcon() : 0;
    }

    private ChatBars(ChatActivity page, FrameLayout content, Theme.ResourcesProvider colors, BlurredBackgroundDrawableViewFactory glass, BlurredBackgroundColorProvider look, Runnable panelChanged, boolean group) {
        this.page = page;
        this.panelChanged = panelChanged;
        account = page.getCurrentAccount();
        mc = page.getMessagesController();
        if (group) content.addView(memberBar = new ChatBar(page.getContext(), true, R.string.NekoBarMembers, colors, glass, look, new Members()));
        if (leftIcon(page) != 0) {
            final ChatActivityBlurredRoundButton round = ChatActivityBlurredRoundButton.create(page.getContext(), glass, look, colors);
            round.setIcon(leftIcon(page));
            round.setContentDescription(getString(R.string.NekoTimelineOwner));
            round.setOnClickListener(((MultiChatPage) page)::onLeftButton);
            content.addView(leftButton = round, LayoutHelper.createFrame(48, 48, Gravity.TOP | Gravity.LEFT));
        }
        if (recent.on()) content.addView(recentBar = new ChatBar(page.getContext(), false, R.string.NekoBarRecent, colors, glass, look, new Recent()));
        for (int event : EVENTS) NotificationCenter.getInstance(account).addObserver(this, event);
        page.getChatListView().addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView view, int state) {
                if (state == RecyclerView.SCROLL_STATE_DRAGGING && closeOnScroll.on()) close();
            }
        });
        if (recentBar != null) loadPinned(account, recentBar::refresh);
        if (recentBar != null && startOpen.on()) content.post(() -> recentBar.setOpen(true, false));
        each(bar -> bar.explain(page));
    }

    public void destroy() {
        for (int event : EVENTS) NotificationCenter.getInstance(account).removeObserver(this, event);
    }

    private void each(Consumer<ChatBar> action) {
        if (recentBar != null) action.accept(recentBar);
        if (memberBar != null) action.accept(memberBar);
    }

    private void close() {
        each(bar -> bar.setOpen(false, true));
    }

    public void move(float y) {
        each(bar -> bar.setTranslationY(y));
        if (leftButton != null) leftButton.setTranslationY(y);
    }

    public void setSearching(boolean searching) {
        if (this.searching == searching) return;
        this.searching = searching;
        close();
        each(bar -> bar.setVisibility(searching ? View.GONE : View.VISIBLE));
        panelChanged.run();
    }

    public void updateColors() {
        each(ChatBar::updateColors);
    }

    /** What is left of the panel below the header while a bar covers it. */
    public float panelAlpha() {
        return (1 - openness(recentBar)) * (1 - openness(memberBar));
    }

    private static float openness(ChatBar bar) {
        return bar == null ? 0 : bar.openness();
    }

    public int roomLeft() {
        return memberBar != null && !searching ? dp(42) : 0;
    }

    public int roomRight() {
        return recentBar != null && !searching ? dp(42) : 0;
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.updateInterfaces) each(bar -> bar.update((Integer) args[0]));
        else if (recentBar != null) recentBar.refresh();
    }

    static ArrayList<Long> pinned(int account) {
        final ArrayList<Long> ids = new ArrayList<>();
        for (String id : pinned.getText(account).split(",")) {
            if (!id.isEmpty()) ids.add(Utilities.parseLong(id));
        }
        return ids;
    }

    /** After a start only the newest chats are in memory, a pinned one may be far below them. */
    static void loadPinned(int account, Runnable then) {
        final List<Long> missing = pinned(account);
        missing.removeIf(id -> ChatKind.of(account, id) != 0);
        if (!missing.isEmpty()) Peers.load(account, missing, Collections.emptyList(), then);
    }

    static void savePinned(int account, List<Long> ids) {
        final StringBuilder s = new StringBuilder();
        for (long id : ids) s.append(s.length() == 0 ? "" : ",").append(id);
        pinned.setText(account, s.toString());
    }

    private void openChat(long id) {
        if (id == page.getDialogId()) {
            close();
            return;
        }
        // chats opened from the bar take each other's place, so Back leads to the first one
        page.presentFragment(chat(id), page.getArguments() != null && page.getArguments().getBoolean(FROM_BAR));
    }

    private ChatActivity chat(long id) {
        final Bundle args = new Bundle();
        if (DialogObject.isEncryptedDialog(id)) args.putInt("enc_id", DialogObject.getEncryptedChatId(id));
        else if (DialogObject.isUserDialog(id)) args.putLong("user_id", id);
        else args.putLong("chat_id", -id);
        args.putBoolean(FROM_BAR, true);
        return new ChatActivity(args);
    }

    private abstract class Side implements ChatBar.Owner {

        @Override
        public void onOpen(ChatBar bar, boolean open) {
            final ChatBar other = bar == recentBar ? memberBar : recentBar;
            if (other != null) other.setAway(open);
            panelChanged.run();
        }

        @Override
        public void onTap(long id) {
            openChat(id);
        }

        @Override
        public boolean isPinned(long id) {
            return false;
        }

        final void filters(ItemOptions menu, int[] names, int chosen, IntConsumer choose) {
            for (int i = 0; i < names.length; i++) {
                final int filter = i;
                menu.addChecked(i == chosen, getString(names[i]), () -> choose.accept(filter));
            }
            menu.show();
        }
    }

    private final class Recent extends Side {

        private static final int DEFAULT = 0, EVERYTHING = 1, ADMIN = 7;
        private final int[] kindOf = {0, ChatKind.ALL, ChatKind.USER, ChatKind.BOT, ChatKind.GROUP, ChatKind.SUPERGROUP, ChatKind.CHANNEL, 0};
        private final int[] names = {R.string.Default, R.string.NekoBarAll, R.string.NekoTabUser, R.string.NekoTabBot, R.string.NekoTabGroup, R.string.NekoKindSupergroup, R.string.NekoTabChannel, R.string.NekoTabAdmin};
        private List<Long> pins = new ArrayList<>();

        @Override
        public List<Long> chats() {
            final long self = page.getUserConfig().getClientUserId();
            final Set<Long> ids = new LinkedHashSet<>();
            if (saved.on()) ids.add(self);
            pins = pinned(account);
            if (recentFilter == DEFAULT) ids.addAll(pins);
            int left = count.get();
            for (TLGen_Dialog d : mc.getAllDialogs()) {
                if (left == 0) break;
                if (d instanceof TLGen_Dialog_dialogFolder || d.id == self || !fits(d) || !ids.add(d.id)) continue;
                left--;
            }
            ids.removeIf(id -> Locks.sealed(account, id));
            return new ArrayList<>(ids);
        }

        private boolean fits(TLGen_Dialog d) {
            if (recentFilter == ADMIN) return ChatKind.isAdmin(account, d.id);
            final int kind = ChatKind.of(account, d.id);
            if (recentFilter != DEFAULT) return (kindOf[recentFilter] & kind) != 0;
            final int state = d.unread_count == 0 && !d.unread_mark ? READ : mc.isDialogMuted(d.id, 0) ? UNREAD_MUTED : UNREAD;
            return d.folder_id == 0 && (kinds.get() & kind) != 0 && (states.get() & state) != 0;
        }

        @Override
        public boolean isPinned(long id) {
            return recentFilter == DEFAULT && pins.contains(id);
        }

        @Override
        public void onHold(long id) {
            if (!Locks.isGuarded(account, id)) page.presentFragmentAsPreview(chat(id));
        }

        @Override
        public void onButtonHold(View button) {
            final ItemOptions menu = ItemOptions.makeOptions(page, button).add(R.drawable.msg_pin, getString(R.string.NekoPinnedChats), () -> page.presentFragment(new PinnedChatsActivity()));
            menu.addGap();
            filters(menu, names, recentFilter, filter -> {
                recentFilter = filter;
                if (recentBar.isOpen()) recentBar.refresh();
                else recentBar.setOpen(true, true);
            });
        }
    }

    private final class Members extends Side {

        private final int[] names = {R.string.NekoBarAll, R.string.NekoTabBot, R.string.Contacts, R.string.NekoBarMutual, R.string.NekoBarPremium, R.string.NekoBarNotPremium};

        @Override
        public List<Long> chats() {
            final Set<Long> all = new LinkedHashSet<>(), ids = new LinkedHashSet<>();
            final List<Long> known = known();
            // who wrote last comes first
            for (int i = 0; i < Math.min(100, page.messages.size()); i++) {
                final MessageObject m = page.messages.get(i);
                if (known.contains(m.getFromChatId())) all.add(m.getFromChatId());
            }
            all.addAll(known);
            for (long id : all) {
                final TLGen_User user = mc.getUser(id);
                if (user == null || UserObject.isUserSelf(user) || UserObject.isDeleted(user) || !fits(user)) continue;
                ids.add(id);
                if (ids.size() == memberCount.get()) break;
            }
            return new ArrayList<>(ids);
        }

        private boolean fits(TLGen_User user) {
            switch (memberFilter) {
                case 1:
                    return user.bot;
                case 2:
                    return user.contact;
                case 3:
                    return user.mutual_contact;
                case 4:
                    return user.premium;
                case 5:
                    return !user.premium;
                default:
                    return true;
            }
        }

        private List<Long> known() {
            if (loadedMembers != null) return loadedMembers;
            final List<Long> ids = new ArrayList<>();
            final TLGen_ChatFull info = page.getCurrentChatInfo();
            if (info != null && info.participants != null) {
                for (TLRPC.ChatParticipant p : info.participants.participants) ids.add(p.user_id);
            }
            if (ids.isEmpty() && ChatObject.isChannel(page.getCurrentChat())) load();
            return ids;
        }

        private void load() {
            loadedMembers = new ArrayList<>();
            mc.loadChannelParticipants(page.getCurrentChat().id, result -> {
                if (result == null) {
                    loadedMembers = null;
                    return;
                }
                for (TLRPC.ChannelParticipant p : result.participants) loadedMembers.add(MessageObject.getPeerId(p.peer));
                memberBar.refresh();
            }, memberCount.get());
        }

        /** Holding a member mentions them in the input. */
        @Override
        public void onHold(long id) {
            final ChatActivityEnterView input = page.getChatActivityEnterView();
            final TLGen_User user = mc.getUser(id);
            if (input == null || input.getVisibility() != View.VISIBLE || input.getEditField() == null || user == null) return;
            final String username = UserObject.getPublicUsername(user);
            final SpannableString mention = new SpannableString((username != null ? "@" + username : UserObject.getFirstName(user, false)) + " ");
            if (username == null) mention.setSpan(new URLSpanUserMention(String.valueOf(id), 3), 0, mention.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            final int start = input.getEditField().getSelectionStart(), end = input.getEditField().getSelectionEnd();
            input.replaceWithText(Math.max(0, start), Math.max(0, end - start), mention, false);
        }

        @Override
        public void onButtonHold(View button) {
            filters(ItemOptions.makeOptions(page, button), names, memberFilter, filter -> {
                memberFilter = filter;
                if (memberBar.isOpen()) memberBar.refresh();
                else memberBar.setOpen(true, true);
            });
        }
    }
}
