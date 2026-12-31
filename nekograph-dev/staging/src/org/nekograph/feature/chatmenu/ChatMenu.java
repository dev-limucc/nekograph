package org.nekograph.feature.chatmenu;

import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.core.Setting;
import org.nekograph.design.Ask;
import org.nekograph.feature.ai.AiChatPage;
import org.nekograph.feature.favorite.FavoritesPage;
import org.nekograph.feature.kept.Kept;
import org.nekograph.feature.send.Beautifier;
import org.nekograph.feature.stats.StatsPage;
import org.nekograph.feature.voice.VoicePage;
import org.nekograph.items.ItemSet;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.ProxyListActivity;

import java.util.List;

/** Our entries in the three-dot menu of a chat. */
public final class ChatMenu {

    private static final int FIRST_ID = 9500;

    public static final ItemSet ITEMS = new ItemSet("chat_menu", R.string.NekoChatMenuItems, R.string.NekoZoneMenu)
            .add("ai_bot", R.string.NekoAiChat, R.drawable.neko_ai_tools)
            .add("proxy", R.string.ProxySettings, R.drawable.outline_shield_check)
            .add("settings", R.string.NekoChatSettings, R.drawable.msg_settings_old)
            .add("instant_delete", R.string.NekoInstant, R.drawable.msg_delete)
            .add("delete_mine", R.string.NekoMine, R.drawable.msg_clear)
            .add("clear_local", R.string.NekoClearLocal, R.drawable.msg_clear)
            .add("bookmark", R.string.NekoBookmarkShow, R.drawable.msg_saved)
            .add("jump", R.string.NekoJump, R.drawable.neko_jump)
            .add("first", R.string.NekoJumpFirst, R.drawable.msg_go_up, false, null)
            .add("voice", R.string.NekoVoice, R.drawable.neko_voice)
            .add("look", R.string.NekoLook, R.drawable.msg_text_outlined)
            .add("favorites", R.string.NekoFavMessages, R.drawable.neko_chat_star)
            .add("events", R.string.NekoEvents, R.drawable.msg_groups)
            .add("chat_stats", R.string.Statistics, R.drawable.msg_stats);

    private static final int OWN_BUTTON = 1, SEARCH = 2, PROXY = 3;
    /** The button before the three dots. */
    public static final Setting extra = Setting.pick("chat_extra_icon", R.string.NekoExtraIcon, SEARCH, R.string.Disable, R.string.NekoExtraMenu, R.string.NekoExtraSearch, R.string.Proxy)
            .keywords("search button header");

    /** Stands for everybody but the user where the official code removes from the phone what one person wrote. */
    private static final long OTHERS = Long.MIN_VALUE;

    private ChatMenu() {
    }

    public static boolean isExtraSearch() {
        return extra.get() == SEARCH;
    }

    /** A secret chat has no search and no button for it, but it can have one of ours. */
    public static ActionBarMenuItem secretIcon(ChatActivity chat, ActionBarMenu menu) {
        if (chat.getCurrentEncryptedChat() == null || extra.get() != OWN_BUTTON && extra.get() != PROXY) return null;
        final ActionBarMenuItem button = menu.addItem(0, R.drawable.outline_header_search);
        extraIcon(chat, button);
        return button;
    }

    /** Makes the search button of a chat to what is chosen; places where messages are only searched keep it. */
    public static void extraIcon(ChatActivity chat, ActionBarMenuItem button) {
        if (hasExtra(chat, OWN_BUTTON)) {
            button.setIcon(R.drawable.neko_settings);
            button.setContentDescription(getString(R.string.NekoExtraMenu));
            addTo(chat, button);
        } else if (hasExtra(chat, PROXY)) {
            final ItemSet.Item proxy = ITEMS.get("proxy");
            button.setIcon(proxy.icon);
            button.setContentDescription(getString(proxy.title));
            button.setTag(FIRST_ID + ITEMS.all().indexOf(proxy));
        }
    }

    private static boolean hasExtra(ChatActivity chat, int which) {
        return extra.get() == which && chat.getChatMode() == ChatActivity.MODE_DEFAULT && !UserObject.isUserSelf(chat.getCurrentUser());
    }

    public static void fill(ChatActivity chat, ActionBarMenuItem menu) {
        new HeaderMenu(chat, menu);
        if (!hasExtra(chat, OWN_BUTTON)) addTo(chat, menu);
    }

    private static void addTo(ChatActivity chat, ActionBarMenuItem menu) {
        Bookmarks.load(chat.getCurrentAccount());
        Kept.opened(chat.getCurrentAccount(), chat.getDialogId());
        final List<ItemSet.Item> all = ITEMS.all();
        for (ItemSet.Item item : ITEMS.resolve().get(0)) {
            if (!fits(chat, item.key)) continue;
            menu.lazilyAddSubItem(FIRST_ID + all.indexOf(ITEMS.get(item.key)), item.icon, getString(item.title));
        }
    }

    private static boolean fits(ChatActivity chat, String key) {
        final TLGen_Chat group = chat.getCurrentChat();
        final boolean secret = chat.getCurrentEncryptedChat() != null;
        switch (key) {
            case "proxy":
                return !hasExtra(chat, PROXY);
            case "instant_delete":
            case "chat_stats":
                return !secret;
            case "favorites":
                return !secret && !chat.getMessagesController().isChatNoForwards(group);
            case "voice":
            case "look":
                return chat.getCurrentUser() != null || ChatObject.canWriteToChat(group);
            case "delete_mine":
                return DeleteMine.fits(chat);
            case "events":
                return DeleteMine.fits(chat) && !chat.isThreadChat();
            case "clear_local":
                return ChatObject.isChannel(group) && chat.getTopicId() == 0 && !ChatObject.canUserDoAdminAction(group, ChatObject.ACTION_DELETE_MESSAGES);
            default:
                return true;
        }
    }

    /** Whether {@link #OTHERS} are meant and this message is one of theirs; with the one that opened a topic the topic would go. */
    public static boolean clears(TLRPC.Message message, long from) {
        return from == OTHERS && !message.out && !(message.action instanceof TLGen_MessageAction_messageActionTopicCreate);
    }

    static boolean isOurs(int id) {
        return id >= FIRST_ID && id < FIRST_ID + ITEMS.all().size();
    }

    public static boolean click(ChatActivity chat, int id) {
        if (!isOurs(id)) return HeaderMenu.click(chat, id);
        final List<ItemSet.Item> all = ITEMS.all();
        switch (all.get(id - FIRST_ID).key) {
            case "proxy":
                chat.presentFragment(new ProxyListActivity());
                break;
            case "ai_bot":
                AiChatPage.open(chat);
                break;
            case "settings":
                chat.presentFragment(new ChatSettingsPage(chat.getDialogId()));
                break;
            case "instant_delete":
                InstantDelete.toggle(chat);
                break;
            case "delete_mine":
                DeleteMine.ask(chat);
                break;
            case "clear_local":
                Ask.confirm(chat, getString(R.string.NekoClearLocal), getString(R.string.NekoClearLocalInfo), getString(R.string.ClearButton), true, () -> {
                    chat.getMessagesStorage().deleteUserChatHistory(chat.getDialogId(), OTHERS);
                    // what a group was before it became a supergroup is another dialog of the same chat
                    if (chat.getMergeDialogId() != 0) chat.getMessagesStorage().deleteUserChatHistory(chat.getMergeDialogId(), OTHERS);
                    chat.getNotificationCenter().postNotificationName(NotificationCenter.closeChats, chat.getDialogId());
                });
                break;
            case "bookmark":
                Bookmarks.open(chat);
                break;
            case "jump":
                Jump.show(chat);
                break;
            case "first":
                Jump.first(chat);
                break;
            case "favorites":
                chat.presentFragment(new FavoritesPage(chat.getDialogId()));
                break;
            case "voice":
                chat.presentFragment(new VoicePage());
                break;
            case "events":
                Ask.confirm(chat, getString(R.string.NekoEvents), getString(R.string.NekoEventsInfo), getString(R.string.OK), false, () -> chat.presentFragment(new PartOfChat(chat.getDialogId(), 0)));
                break;
            case "look":
                Beautifier.choose(chat);
                break;
            case "chat_stats":
                StatsPage.open(chat);
                break;
        }
        return true;
    }
}
