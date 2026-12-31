package org.nekograph.feature.message;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import org.nekograph.design.Clip;
import org.nekograph.design.Notes;
import org.nekograph.feature.ai.AiTools;
import org.nekograph.feature.chatmenu.Bookmarks;
import org.nekograph.feature.chatmenu.PartOfChat;
import org.nekograph.feature.download.DownloadAdder;
import org.nekograph.feature.download.FileSave;
import org.nekograph.feature.download.StickerSave;
import org.nekograph.feature.forward.ForwardMenu;
import org.nekograph.feature.general.FontFile;
import org.nekograph.feature.general.Fonts;
import org.nekograph.feature.input.UzbekText;
import org.nekograph.feature.kept.Kept;
import org.nekograph.feature.kept.KeptPage;
import org.nekograph.feature.links.LinkExtractor;
import org.nekograph.feature.multichat.MultiChatPage;
import org.nekograph.feature.proxy.ProxyTools;
import org.nekograph.feature.select.Hold;
import org.nekograph.feature.select.MessageActions;
import org.nekograph.items.ItemSet;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.ui.Cells.Messages.ChatItemType;
import org.telegram.ui.ChatActivity;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The menu of a message: the official entries and ours, in the order the user wants. */
public final class MessageMenu {

    private static final int DOWNLOAD = 9400, PIECE = 9401, FILE_NAME = 9402, DELETE_FILE = 9403, TO_SAVED = 9404, DETAILS = 9405, BOOKMARK = 9406, MEMBER = 9407, SPECIAL = 9408, FONT = 9409, UZBEK = 9398, REPEAT = 9397, COPY_PHOTO = 9396, EDITS = 9395, SAVE = 9394, GALLERY = 9393, ID = 9392, BACKGROUND = 9390, PROXIES = 9391;

    public static final ItemSet ITEMS = new ItemSet("message", R.string.NekoMessageItems, R.string.NekoZoneMenu);
    private static final Map<Integer, String> KEYS = new HashMap<>();
    private static final List<Integer> GALLERIES = Arrays.asList(ChatActivity.OPTION_SAVE_TO_GALLERY, ChatActivity.OPTION_SAVE_TO_GALLERY2);
    /** What the server refuses for a deleted message, and for an album that one was deleted of. */
    private static final List<Integer> NEEDS_MESSAGE = Arrays.asList(ChatActivity.OPTION_REPLY, ChatActivity.OPTION_COPY_LINK, ChatActivity.OPTION_REPORT_CHAT, ChatActivity.OPTION_UNVOTE, ChatActivity.OPTION_STOP_POLL_OR_QUIZ,
            ChatActivity.OPTION_VIEW_REPLIES_OR_THREAD, ChatActivity.OPTION_STATISTICS, ChatActivity.OPTION_VIEW_STATISTICS, ChatActivity.OPTION_FACT_CHECK, ChatActivity.OPTION_EDIT_TODO, ChatActivity.OPTION_ADD_TO_TODO, ChatActivity.OPTION_SUGGESTION_ADD_OFFER);
    private static final List<Integer> NEEDS_ALBUM = Arrays.asList(ChatActivity.OPTION_EDIT, ChatActivity.OPTION_PIN, ChatActivity.OPTION_UNPIN);

    static {
        item("reply", R.string.Reply, R.drawable.menu_reply, ChatActivity.OPTION_REPLY);
        item("contact", R.string.AddContactTitle, R.drawable.msg_addcontact, ChatActivity.OPTION_ADD_CONTACT);
        item("copy", R.string.Copy, R.drawable.msg_copy, ChatActivity.OPTION_COPY);
        item("piece", R.string.NekoCopyPiece, R.drawable.neko_copy_piece, PIECE);
        item("translate", R.string.TranslateMessage, R.drawable.msg_translate, ChatActivity.OPTION_TRANSLATE);
        item("ai_tools", R.string.NekoAiTools, R.drawable.neko_ai_tools, AiTools.OPTION);
        item("ai_ask", R.string.NekoAiAsk, R.drawable.msg2_ask_question, AiTools.ASK);
        item("thread", R.string.ViewThread, R.drawable.msg_viewreplies, ChatActivity.OPTION_VIEW_REPLIES_OR_THREAD, ChatActivity.OPTION_VIEW_IN_TOPIC);
        item("call", R.string.Call, R.drawable.msg_callback, ChatActivity.OPTION_CALL, ChatActivity.OPTION_CALL_AGAIN, ChatActivity.OPTION_COPY_PHONE_NUMBER);
        item("link", R.string.CopyLink, R.drawable.msg_link, ChatActivity.OPTION_COPY_LINK);
        item("unvote", R.string.Unvote, R.drawable.msg_unvote, ChatActivity.OPTION_UNVOTE);
        item("poll_stop", R.string.StopPoll, R.drawable.msg_pollstop, ChatActivity.OPTION_STOP_POLL_OR_QUIZ);
        item("todo_edit", R.string.EditToDo, R.drawable.msg_edit, ChatActivity.OPTION_EDIT_TODO);
        item("todo_add", R.string.AddTasks, R.drawable.msg_addbot, ChatActivity.OPTION_ADD_TO_TODO);
        item("gif", R.string.SaveToGIFs, R.drawable.msg_gif, ChatActivity.OPTION_ADD_TO_GIFS);
        item("gallery", R.string.SaveToGallery, R.drawable.msg_gallery, ChatActivity.OPTION_SAVE_TO_GALLERY, ChatActivity.OPTION_SAVE_TO_GALLERY2, GALLERY);
        item("music", R.string.SaveToMusic, R.drawable.msg_download);
        ITEMS.was("save");
        item("save", R.string.SaveToDownloads, R.drawable.msg_download, ChatActivity.OPTION_SAVE_TO_DOWNLOADS_OR_MUSIC, SAVE);
        item("language", R.string.ApplyLocalizationFile, R.drawable.msg_language);
        ITEMS.was("apply");
        item("background", R.string.ApplyWallpaper, R.drawable.msg_theme, BACKGROUND);
        item("apply", R.string.ApplyThemeFile, R.drawable.msg_theme, ChatActivity.OPTION_APPLY_LOCALIZATION_OR_THEME);
        item("proxies", R.string.NekoPxFromFile, R.drawable.outline_shield_check, PROXIES);
        item("font", R.string.NekoFontApply, R.drawable.msg_text_outlined, FONT);
        item("stickers", R.string.AddToStickers, R.drawable.msg_sticker, ChatActivity.OPTION_ADD_TO_STICKERS_OR_MASKS);
        item("sticker", R.string.NekoFavouriteSticker, R.drawable.msg_fave, ChatActivity.OPTION_ADD_STICKER_TO_FAVORITES, ChatActivity.OPTION_DELETE_STICKER_FROM_FAVORITES);
        item("share", R.string.ShareFile, R.drawable.msg_shareout, ChatActivity.OPTION_SHARE);
        item("forward", R.string.Forward, R.drawable.msg_forward, ChatActivity.OPTION_FORWARD);
        ITEMS.add("forward_quote", R.string.NekoFwdQuote, R.drawable.neko_forward_quote, false, null);
        KEYS.put(ForwardMenu.QUOTE, "forward_quote");
        item("forward_special", R.string.NekoSf, R.drawable.neko_forward_special, SPECIAL);
        item("stats", R.string.Statistics, R.drawable.msg_stats, ChatActivity.OPTION_STATISTICS, ChatActivity.OPTION_VIEW_STATISTICS);
        item("pin", R.string.PinMessage, R.drawable.msg_pin, ChatActivity.OPTION_PIN, ChatActivity.OPTION_UNPIN);
        item("edit", R.string.Edit, R.drawable.msg_edit, ChatActivity.OPTION_EDIT);
        item("reschedule", R.string.MessageScheduleEditTime, R.drawable.msg_calendar2, ChatActivity.OPTION_EDIT_SCHEDULE_TIME);
        item("report", R.string.ReportChat, R.drawable.msg_report, ChatActivity.OPTION_REPORT_CHAT);
        item("delete", R.string.Delete, R.drawable.msg_delete, ChatActivity.OPTION_DELETE);
        ITEMS.add("delete_file", R.string.NekoDeleteFile, R.drawable.msg_clear, false, null);
        KEYS.put(DELETE_FILE, "delete_file");
        ITEMS.add("member", R.string.NekoMemberMessages, R.drawable.msg_discussion, false, null);
        KEYS.put(MEMBER, "member");
        item("download", R.string.NekoDmAdd, R.drawable.neko_download_manager, DOWNLOAD);
        item("file_name", R.string.NekoCopyFileName, R.drawable.msg_copy, FILE_NAME);
        ITEMS.add("saved", R.string.NekoSendToSaved, R.drawable.neko_cloud, false, null);
        KEYS.put(TO_SAVED, "saved");
        item("bookmark", R.string.NekoBookmark, R.drawable.msg_saved, BOOKMARK);
        item("details", R.string.NekoDetails, R.drawable.msg_info, DETAILS);
        ITEMS.add("copy_photo", R.string.NekoCopyPhoto, R.drawable.msg_copy, false, null);
        KEYS.put(COPY_PHOTO, "copy_photo");
        ITEMS.add("uzbek", R.string.NekoUzbekOther, R.drawable.msg_language, false, null);
        KEYS.put(UZBEK, "uzbek");
        ITEMS.add("repeat", R.string.NekoRepeat, R.drawable.msg_retry, false, null);
        KEYS.put(REPEAT, "repeat");
        item("edits", R.string.NekoEditsTitle, R.drawable.msg_edit, EDITS);
        ITEMS.add("id", R.string.NekoCopyId, R.drawable.neko_id, false, null);
        KEYS.put(ID, "id");
        ITEMS.lock("copy", "link", "unvote", "poll_stop", "todo_edit", "todo_add", "edit", "reschedule", "report", "delete");
    }

    private MessageMenu() {
    }

    private static void item(String key, int title, int icon, int... options) {
        ITEMS.add(key, title, icon);
        for (int option : options) KEYS.put(option, key);
    }

    /** The entry of an option. Two official options are two entries each: music or another file, a language or a theme. */
    private static String key(int option, MessageObject message) {
        final String key = KEYS.get(option);
        if ("save".equals(key) && message.isMusic()) return "music";
        return "apply".equals(key) && !fileName(message).toLowerCase(Locale.ROOT).endsWith("attheme") ? "language" : key;
    }

    public static List<MessageObject> messages(MessageObject message, MessageObject.GroupedMessages group) {
        return group != null ? new ArrayList<>(group.messages) : Collections.singletonList(message);
    }

    /** Is the message only kept on this phone, and does this entry need it on the server? */
    static boolean isRefused(int option, MessageObject message, List<MessageObject> group) {
        // the translation of an article is made from the message itself, of others from the text
        final boolean needsMessage = NEEDS_MESSAGE.contains(option) || option == ChatActivity.OPTION_TRANSLATE && message.type == MessageObject.TYPE_ARTICLE;
        return needsMessage && Kept.isDeleted(message) || NEEDS_ALBUM.contains(option) && Kept.isAnyDeleted(group);
    }

    /** The part of an album whose text was edited, or null. */
    private static MessageObject edited(List<MessageObject> messages) {
        for (MessageObject m : messages) if (Kept.wasEdited(m)) return m;
        return null;
    }

    /** Adds our entries, takes out the hidden ones and sorts the rest. */
    public static void fill(ChatActivity chat, MessageObject message, MessageObject.GroupedMessages group, List<Integer> icons, List<CharSequence> names, List<Integer> options) {
        if (message == null || message.messageOwner == null || message.isSponsored() || message.isSending()) return;
        final List<MessageObject> messages = messages(message, group);
        for (int i = options.size() - 1; i >= 0; i--) {
            if (!isRefused(options.get(i), message, messages)) continue;
            options.remove(i);
            icons.remove(i);
            names.remove(i);
        }
        final boolean open = !MessageActions.isProtected(chat, messages);
        final Map<Integer, Boolean> ours = new HashMap<>();
        ours.put(DOWNLOAD, DownloadAdder.canAddAny(Collections.singletonList(message)));
        ours.put(PIECE, open && MessageActions.text(messages).length() > 0);
        ours.put(UZBEK, ours.get(PIECE));
        ours.put(FONT, FontFile.is(message) && MessageActions.file(chat, message) != null);
        ours.put(PROXIES, ProxyTools.canRead(message) && MessageActions.file(chat, message) != null);
        ours.put(SPECIAL, open && message.contentType == ChatItemType.MESSAGE && chat.getCurrentEncryptedChat() == null && !MessageActions.isApart(message) && message.canForwardMessage());
        ours.put(ForwardMenu.QUOTE, open && options.contains(ChatActivity.OPTION_FORWARD));
        ours.put(AiTools.OPTION, AiTools.fits(chat, message, messages));
        // there the text could be copied
        ours.put(AiTools.ASK, open && ours.get(AiTools.OPTION));
        ours.put(FILE_NAME, open && !fileName(message).isEmpty());
        ours.put(MEMBER, chat.getCurrentChat() != null && !(chat instanceof MultiChatPage) && message.getFromChatId() != chat.getDialogId());
        ours.put(DELETE_FILE, MessageActions.hasLoaded(messages));
        ours.put(TO_SAVED, MessageActions.canSendToSaved(chat, messages));
        ours.put(REPEAT, !(chat instanceof MultiChatPage) && MessageActions.canRepeat(chat, messages));
        ours.put(COPY_PHOTO, open && message.isPhoto() && MessageActions.file(chat, message) != null);
        // the server gets the picture of a background
        ours.put(BACKGROUND, open && chat.getCurrentEncryptedChat() == null && isPicture(message) && MessageActions.file(chat, message) != null);
        ours.put(ID, message.getRealId() > 0 && !message.scheduled);
        ours.put(DETAILS, message.contentType == ChatItemType.MESSAGE);
        ours.put(EDITS, edited(messages) != null);
        final boolean saves = FileSave.canAll(messages) || open && StickerSave.can(message), seen = FileSave.isSeen(message);
        ours.put(GALLERY, saves && seen && ITEMS.isShown("gallery") && Collections.disjoint(options, GALLERIES));
        ours.put(SAVE, saves && !seen && !options.contains(ChatActivity.OPTION_SAVE_TO_DOWNLOADS_OR_MUSIC));
        ours.put(BOOKMARK, message.contentType == ChatItemType.MESSAGE && !MessageActions.isApart(message) && (message.getId() > 0 || chat.getCurrentEncryptedChat() != null));

        final List<Integer> oldOptions = new ArrayList<>(options), oldIcons = new ArrayList<>(icons);
        final List<CharSequence> oldNames = new ArrayList<>(names);
        final List<String> order = new ArrayList<>();
        for (ItemSet.Item item : ITEMS.resolve().get(0)) order.add(item.key);
        options.clear();
        icons.clear();
        names.clear();
        // an official entry that is not in the list stays behind the one it followed
        final Map<String, List<Integer>> followers = new HashMap<>();
        String last = "";
        for (int i = 0; i < oldOptions.size(); i++) {
            final String key = key(oldOptions.get(i), message);
            // a round video is something to look at, not a file
            if (ours.get(GALLERY) && "save".equals(key)) continue;
            if (key != null) last = key;
            followers.computeIfAbsent(last, k -> new ArrayList<>()).add(i);
        }
        order.add(0, "");
        for (Map.Entry<Integer, Boolean> e : ours.entrySet()) {
            final String key = key(e.getKey(), message);
            if (!e.getValue() && !followers.containsKey(key)) order.remove(key);
        }
        for (String key : followers.keySet()) {
            // hidden, but something that is not in the list may follow it
            if (!order.contains(key)) order.add(key);
        }
        for (String key : order) {
            for (int i : followers.getOrDefault(key, Collections.emptyList())) {
                final String own = key(oldOptions.get(i), message);
                if (own != null && !ITEMS.isShown(own)) continue;
                options.add(oldOptions.get(i));
                icons.add(oldIcons.get(i));
                names.add(oldNames.get(i));
            }
            for (int option : ours.keySet()) {
                if (!key.equals(key(option, message)) || !ours.get(option)) continue;
                options.add(option);
                icons.add(ITEMS.get(key).icon);
                names.add(name(message, option, ITEMS.get(key).title));
            }
        }
    }

    private static String name(MessageObject message, int option, int title) {
        if (option == ID) return getString(title) + " (#" + message.getRealId() + ")";
        return getString(option == BOOKMARK && Bookmarks.has(message) ? R.string.NekoBookmarkRemove : title);
    }

    /** Sent as a photo or as a file. */
    private static boolean isPicture(MessageObject message) {
        return message.isPhoto() || message.getDocument() != null && message.getMimeType().startsWith("image/") && !message.isAnyKindOfSticker() && !message.isGif();
    }

    public static String fileName(MessageObject message) {
        final String name = message.getDocument() == null ? null : message.getDocumentName();
        return name == null ? "" : name;
    }

    /** Held, "Copy" shows the links and "Delete" takes only the files. */
    public static void row(View row, int option) {
        if (option == ChatActivity.OPTION_COPY || option == ChatActivity.OPTION_DELETE || MultiChatPage.canHold(option)) Hold.on(row);
    }

    /** @return whether it is done; the official code does the rest */
    public static boolean click(ChatActivity chat, int option, MessageObject message, MessageObject.GroupedMessages group) {
        final List<MessageObject> messages = messages(message, group);
        switch (option) {
            case ChatActivity.OPTION_COPY:
                if (!Hold.now()) return false;
                LinkExtractor.show(chat, messages);
                break;
            case ChatActivity.OPTION_DELETE:
                if (!Hold.now() || !MessageActions.hasLoaded(messages)) return false;
                MessageActions.deleteFiles(chat, messages);
                break;
            case ChatActivity.OPTION_SAVE_TO_GALLERY:
            case ChatActivity.OPTION_SAVE_TO_GALLERY2:
            case GALLERY:
                return FileSave.save(messages, FileSave.Place.GALLERY, Notes.HERE);
            case ChatActivity.OPTION_SAVE_TO_DOWNLOADS_OR_MUSIC:
            case SAVE:
                if (!StickerSave.can(message)) return FileSave.save(messages, FileSave.Place.DOWNLOADS, Notes.HERE);
                StickerSave.save(message);
                break;
            case DOWNLOAD:
                // also of an album only the one that was held
                DownloadAdder.add(chat, Collections.singletonList(message));
                break;
            case PIECE:
                MessageActions.copyPiece(chat, messages);
                break;
            case UZBEK:
                UzbekText.show(chat, MessageActions.text(messages));
                break;
            case FONT:
                Fonts.apply(chat, MessageActions.file(chat, message), fileName(message));
                break;
            case PROXIES:
                final File list = MessageActions.file(chat, message);
                if (list != null) ProxyTools.addFrom(chat, list);
                break;
            case SPECIAL:
            case ForwardMenu.QUOTE:
                ForwardMenu.click(chat, option == SPECIAL ? ForwardMenu.SPECIAL : option, new ArrayList<>(messages), () -> {});
                break;
            case FILE_NAME:
                Clip.text(chat, fileName(message));
                break;
            case DELETE_FILE:
                MessageActions.deleteFiles(chat, messages);
                break;
            case MEMBER:
                chat.presentFragment(new PartOfChat(chat.getDialogId(), message.getFromChatId()));
                break;
            case TO_SAVED:
                MessageActions.sendToSaved(chat, messages);
                break;
            case COPY_PHOTO:
                Clip.picture(chat, MessageActions.file(chat, message));
                break;
            case BACKGROUND:
                MessageActions.setBackground(chat, MessageActions.file(chat, message));
                break;
            case REPEAT:
                MessageActions.repeat(chat, messages);
                break;
            case AiTools.ASK:
                AiTools.ask(chat, message, group);
                break;
            case BOOKMARK:
                Bookmarks.toggle(chat, message);
                break;
            case ID:
                Clip.text(chat, String.valueOf(message.getRealId()));
                break;
            case EDITS:
                final MessageObject edited = edited(messages);
                if (edited != null) chat.presentFragment(KeptPage.texts(edited.getDialogId(), edited.getRealId()));
                break;
            case DETAILS:
                chat.presentFragment(new MessageDetailsActivity(message, group));
                break;
            default:
                return false;
        }
        return true;
    }
}
