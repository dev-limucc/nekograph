package org.nekograph.feature.chatmenu;

import static org.telegram.messenger.LocaleController.getString;

import android.os.Bundle;
import android.view.View;

import androidx.collection.LongSparseArray;

import org.nekograph.items.ItemSet;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.GroupCreateActivity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The three-dot menu of a chat: mute, the official entries in the chosen order, a line, our entries. */
public final class HeaderMenu {

    private static final int ADD_MEMBER = 9480, DISCUSS = 9481, LEAVE = 9482, PINNED = 9483;
    private static final String MUTE = "mute_row";
    private static final Map<String, Integer> IDS = new HashMap<>();

    public static final ItemSet ITEMS = new ItemSet("chat_header", R.string.NekoHeaderMenu, R.string.NekoZoneMenu);

    static {
        add(MUTE, 0, R.string.ChatsMute, R.drawable.msg_mute);
        ITEMS.was("mute");
        add("direct", 70, R.string.ChannelOpenDirect, R.drawable.msg_markunread);
        add("add_member", ADD_MEMBER, R.string.AddMember, R.drawable.msg_addcontact);
        add("call", 32, R.string.Call, R.drawable.msg_callback);
        add("video_call", 33, R.string.VideoCall, R.drawable.msg_videocall);
        add("search", 40, R.string.Search, R.drawable.msg_search);
        ITEMS.lock();
        add("boost", 29, R.string.BoostingBoostGroupMenu, R.drawable.filled_boost_plus);
        add("translate", 62, R.string.TranslateMessage, R.drawable.msg_translate);
        add("report", 21, R.string.ReportChat, R.drawable.msg_report);
        add("contact", 17, R.string.AddToContacts, R.drawable.msg_addcontact);
        add("timer", 13, R.string.SetTimer, R.drawable.msg_autodelete);
        add("topics", 59, R.string.TopicViewAsTopics, R.drawable.msg_topics);
        add("clear", 15, R.string.ClearHistory, R.drawable.msg_clear);
        add("wallpaper", 27, R.string.SetWallpapers, R.drawable.msg_background);
        add("shortcut", 24, R.string.AddShortcut, R.drawable.msg_home);
        add("discuss", DISCUSS, R.string.NekoDiscuss, R.drawable.msg_groups);
        add("delete", 16, R.string.DeleteChatUser, R.drawable.msg_delete);
        ITEMS.lock();
        add("leave", LEAVE, R.string.NekoLeaveReturn, R.drawable.msg_leave);
        add("bot_settings", 31, R.string.BotSettings, R.drawable.msg_settings_old);
        add("bot_help", 30, R.string.BotHelp, R.drawable.msg_help);
        add("pinned", PINNED, R.string.NekoPinnedAgain, R.drawable.chats_pin);
    }

    private static void add(String key, int id, int title, int icon) {
        ITEMS.add(key, title, icon);
        IDS.put(key, id);
    }

    private final ChatActivity chat;
    private final ActionBarMenuItem.Item line;
    private ActionBarMenuItem.Item discuss, leave, pinned;

    HeaderMenu(ChatActivity chat, ActionBarMenuItem menu) {
        this.chat = chat;
        final TLGen_Chat c = chat.getCurrentChat();
        if (c != null && ChatObject.canAddUsers(c)) put(menu, "add_member");
        if (ChatObject.isChannelAndNotMegaGroup(c)) discuss = put(menu, "discuss");
        if (LeaveGroup.isBasic(c)) leave = put(menu, "leave");
        if (chat.getCurrentEncryptedChat() == null) pinned = put(menu, "pinned");
        line = menu.lazilyAddColoredGap();
        menu.nekoBefore = this::arrange;
    }

    private ActionBarMenuItem.Item put(ActionBarMenuItem menu, String key) {
        final ItemSet.Item item = ITEMS.get(key);
        return menu.lazilyAddSubItem(IDS.get(key), item.icon, getString(item.title));
    }

    /** Before each opening; the list has the entries that were not laid out yet. */
    private void arrange(List<ActionBarMenuItem.Item> list) {
        final TLGen_ChatFull info = chat.getCurrentChatInfo();
        if (discuss != null) discuss.setVisibility(info != null && info.linked_chat_id != 0 ? View.VISIBLE : View.GONE);
        if (leave != null) leave.setVisibility(LeaveGroup.canLeave(chat.getCurrentChat()) ? View.VISIBLE : View.GONE);
        if (pinned != null) pinned.setVisibility(MessagesController.getNotificationsSettings(chat.getCurrentAccount()).contains(pinKey()) ? View.VISIBLE : View.GONE);
        if (!list.contains(line)) return;

        final Map<Integer, ActionBarMenuItem.Item> official = new HashMap<>();
        final List<ActionBarMenuItem.Item> top = new ArrayList<>(), own = new ArrayList<>(), rest = new ArrayList<>();
        for (ActionBarMenuItem.Item item : list) {
            if (item.viewType == ActionBarMenuItem.VIEW_TYPE_SUBITEM && ChatMenu.isOurs(item.id)) own.add(item);
            else if (item.viewType == ActionBarMenuItem.VIEW_TYPE_SUBITEM && IDS.containsValue(item.id)) official.put(item.id, item);
            else if (item != line) (official.isEmpty() ? top : rest).add(item);
        }
        list.clear();
        final boolean mutes = !top.isEmpty() && top.get(0).viewType == ActionBarMenuItem.VIEW_TYPE_SWIPEBACKITEM;
        if (!mutes) list.addAll(top);
        for (ItemSet.Item item : ITEMS.resolve().get(0)) {
            final ActionBarMenuItem.Item found = official.get(IDS.get(item.key));
            if (found != null) list.add(found);
            // the line below it belongs to the top of the menu
            else if (mutes && item.key.equals(MUTE)) list.addAll(list.isEmpty() ? top : top.subList(0, 1));
        }
        list.addAll(rest);
        if (own.isEmpty()) return;
        list.add(line);
        list.addAll(own);
    }

    private String pinKey() {
        return "pin_" + chat.getDialogId();
    }

    static boolean click(ChatActivity chat, int id) {
        final TLGen_Chat c = chat.getCurrentChat();
        final TLGen_ChatFull info = chat.getCurrentChatInfo();
        switch (id) {
            case ADD_MEMBER:
                addMember(chat, c, info);
                return true;
            case DISCUSS:
                if (info != null) chat.presentFragment(ChatActivity.of(-info.linked_chat_id));
                return true;
            case LEAVE:
                LeaveGroup.ask(chat);
                return true;
            case PINNED:
                MessagesController.getNotificationsSettings(chat.getCurrentAccount()).edit().remove("pin_" + chat.getDialogId()).apply();
                chat.updatePinnedMessageView(true);
                return true;
        }
        return false;
    }

    private static void addMember(ChatActivity chat, TLGen_Chat c, TLGen_ChatFull info) {
        final Bundle args = new Bundle();
        args.putBoolean("addToGroup", true);
        args.putLong("chatId", c.id);
        final GroupCreateActivity page = new GroupCreateActivity(args);
        page.setInfo(info);
        if (info != null && info.participants != null) {
            final LongSparseArray<TLObject> members = new LongSparseArray<>();
            for (TLRPC.ChatParticipant member : info.participants.participants) members.put(member.user_id, null);
            page.setIgnoreUsers(members);
        }
        page.setDelegate2((users, forward) -> chat.getMessagesController().addUsersToChat(c, chat, users, forward, user -> { }, user -> { }, () -> { }));
        chat.presentFragment(page);
    }
}
