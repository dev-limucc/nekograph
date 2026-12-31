package org.nekograph.feature.ai;

import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.core.RichText;
import org.nekograph.feature.select.MessageActions;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ActionBar.ActionBarPopupWindow;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.Messages.ChatItemType;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.ChatActivityEnterView;
import org.telegram.ui.Components.ItemOptions;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The AI entries of a message, whose answer stands in the bubble, and of the send button. */
public final class AiTools {

    public static final int OPTION = 9410, ASK = 9411;

    private static final AiTool[] FOR_FIELD = {AiTool.SUMMARIZE, AiTool.REWRITE, AiTool.EMOJI, AiTool.EXPLAIN};
    /** Answers of this run of the app, so that the same question is paid once. */
    private static final Map<String, TLRPC.TL_textWithEntities> answers = new HashMap<>();

    private AiTools() {
    }

    /** The one with the text; in an album that is the one with the caption. */
    private static MessageObject source(MessageObject message, MessageObject.GroupedMessages group) {
        if (group == null) return message;
        for (MessageObject m : group.messages) if (m.caption != null) return m;
        return message;
    }

    public static boolean fits(ChatActivity chat, MessageObject message, List<MessageObject> all) {
        if (message.contentType != ChatItemType.MESSAGE || message.isAnyKindOfSticker() || message.type == MessageObject.TYPE_ARTICLE || message.type == MessageObject.TYPE_POLL || chat.getCurrentEncryptedChat() != null) return false;
        for (MessageObject m : all) if (m.messageOwner != null && !m.isRestrictedMessage && (m.isMediaEmpty() || m.caption != null) && m.messageOwner.message != null && !m.messageOwner.message.trim().isEmpty()) return true;
        return false;
    }

    /** The owner asks what they want about a message. */
    public static void ask(ChatActivity chat, MessageObject message, MessageObject.GroupedMessages group) {
        AiChatPage.ask(chat, source(message, group).messageOwner.message, message.getDialogId());
    }

    /** Makes the entry of the message menu open the tools. */
    public static void menu(ChatActivity chat, ActionBarMenuSubItem cell, ActionBarPopupWindow.ActionBarPopupWindowLayout popup, MessageObject message, MessageObject.GroupedMessages group, Theme.ResourcesProvider colors) {
        if (popup.getSwipeBack() == null) return;
        final MessageObject m = source(message, group);
        final ItemOptions inside = ItemOptions.swipeback(popup, colors);
        inside.add(R.drawable.msg_arrow_back, getString(R.string.Back), () -> popup.getSwipeBack().closeForeground());
        inside.addGap();
        if (m.nekoAi != null) inside.add(R.drawable.msg_cancel, getString(R.string.NekoAiHide), () -> {
            chat.closeMenu();
            hide(m);
        });
        for (AiTool tool : AiTool.values()) {
            if (m.nekoAi != null && m.nekoAi.tool == tool) continue;
            inside.add(tool.icon, getString(tool.title), () -> {
                chat.closeMenu();
                if (AiSettings.ready(chat)) show(chat, m, tool);
            });
            // there the text could be copied
            if (MessageActions.isProtected(chat, Collections.singletonList(m))) continue;
            inside.getLast().setOnLongClickListener(v -> {
                chat.closeMenu();
                AiChatPage.open(chat, tool, m.messageOwner.message, m.getDialogId());
                return true;
            });
        }
        cell.setRightIcon(R.drawable.msg_arrowright);
        final int index = popup.addViewToSwipeBack(inside.getLinearLayout());
        cell.setOnClickListener(v -> popup.getSwipeBack().openForeground(index));
    }

    private static void show(ChatActivity chat, MessageObject m, AiTool tool) {
        if (m.nekoAi != null) hide(m);
        if (m.messageOwner.summarizedOpen) {
            m.messageOwner.summarizedOpen = false;
            changed(m);
        }
        final AiText now = new AiText(tool);
        m.nekoAi = now;
        final TLRPC.TL_textWithEntities text = AiMarkup.plain(m.messageOwner.message);
        text.entities = m.messageOwner.entities;
        final String order = tool.order(), key = m.currentAccount + " " + m.getDialogId() + " " + m.getId() + " " + AiSettings.model() + " " + order + " " + text.text;
        final TLRPC.TL_textWithEntities known = answers.get(key);
        if (known != null) {
            put(m, now, known);
            return;
        }
        loading(m);
        now.call = AiWork.run(order, text, answer -> {
            answers.put(key, answer);
            if (m.nekoAi == now) put(m, now, answer);
        }, error -> {
            if (m.nekoAi != now) return;
            m.nekoAi = null;
            loading(m);
            BulletinFactory.global().createErrorBulletin(error).show();
        });
    }

    private static void put(MessageObject m, AiText now, TLRPC.TL_textWithEntities answer) {
        now.text = answer;
        changed(m);
    }

    private static void hide(MessageObject m) {
        if (m.nekoAi.call != null) m.nekoAi.call.cancel();
        m.nekoAi = null;
        changed(m);
    }

    /** Draws the bubbles again: the light over the text starts or ends. */
    private static void loading(MessageObject m) {
        NotificationCenter.getInstance(m.currentAccount).postNotificationName(NotificationCenter.messageTranslating, m);
    }

    private static void changed(MessageObject m) {
        loading(m);
        NotificationCenter.getInstance(m.currentAccount).postNotificationName(NotificationCenter.messageTranslated, m, false);
        // the bubble may be off the screen
        m.updateTranslation(false);
    }

    /** The head of an answer was tapped: the own text comes back. */
    public static boolean back(MessageObject m) {
        if (m == null || m.nekoAi == null) return false;
        hide(m);
        return true;
    }

    /** The tools in the menu of the send button. */
    public static void sendMenu(ItemOptions options, ChatActivityEnterView field, ChatActivity chat) {
        if (chat == null || !AiSettings.sendMenu.on() || chat.getCurrentEncryptedChat() != null || field.getFieldText() == null || field.getFieldText().toString().trim().isEmpty()) return;
        final ItemOptions inside = options.makeSwipeback();
        inside.add(R.drawable.msg_arrow_back, getString(R.string.Back), options::closeSwipeback);
        inside.addGap();
        for (AiTool tool : FOR_FIELD) {
            inside.add(tool.icon, getString(tool.title), () -> {
                close(field);
                if (AiSettings.ready(chat)) new AiSheet(chat, tool, RichText.of(chat.getCurrentAccount(), field.getFieldText()), field).show();
            });
            inside.getLast().setOnLongClickListener(v -> {
                final String text = field.getFieldText().toString();
                close(field);
                AiChatPage.open(chat, tool, text, chat.getDialogId());
                return true;
            });
        }
        options.setSwipebackGravity(true, true);
        options.add(R.drawable.neko_ai_tools, getString(R.string.NekoAiTools), () -> options.openSwipeback(inside));
        options.getLast().setRightIcon(R.drawable.msg_arrowright);
    }

    /** The menu of the send button and the keyboard. */
    public static void close(ChatActivityEnterView field) {
        AndroidUtilities.hideKeyboard(field.getEditField());
        if (field.messageSendPreview == null) return;
        field.messageSendPreview.dismiss(false);
        field.messageSendPreview = null;
    }
}
