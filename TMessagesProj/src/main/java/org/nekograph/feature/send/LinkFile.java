package org.nekograph.feature.send;

import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import org.nekograph.design.Notes;
import org.nekograph.design.Progress;
import org.nekograph.design.TextPrompt;
import org.nekograph.feature.ai.AiTools;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BotWebViewVibrationEffect;
import org.telegram.messenger.R;
import org.telegram.messenger.SendMessagesHelper;
import org.telegram.messenger.SendMessagesHelper.SendMessageParams;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.AlertsCreator;
import org.telegram.ui.Components.ChatActivityEnterView;
import org.telegram.ui.Components.ChatAttachAlert;
import org.telegram.ui.Components.ItemOptions;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Sends what is behind an address of the web. Telegram's server fetches it, the phone only names the address.
 * It is a row of the file page of the attach sheet and an entry in the menu of the send button.
 */
public final class LinkFile {

    private static final String ADDRESS = "(?i)https?://[^\\s/]+\\.\\S+", FILE = "(?i)https?://[^\\s/]+/\\S+";

    private final ChatAttachAlert sheet;
    /** The paths of the files that are chosen on the page. The address stands there like one of them, so the preview of the send button shows it. */
    private final List<String> chosen;
    private String address;
    private boolean photo;

    public LinkFile(ChatAttachAlert sheet, List<String> chosen) {
        this.sheet = sheet;
        this.chosen = chosen;
    }

    // region the row of the file page

    /** The server knows no secret chats, and what takes the place of a file in a message or a poll comes from the phone. */
    public boolean fits() {
        if (sheet == null || sheet.isPollAttach || sheet.getEditingMessageObject() != null || !(sheet.baseFragment instanceof ChatActivity)) return false;
        return ((ChatActivity) sheet.baseFragment).getCurrentEncryptedChat() == null;
    }

    public boolean isChosen() {
        return address != null && chosen.contains(address);
    }

    /** Asks for the address or takes it back. It goes alone: while {@code count} other things are chosen the row only shakes. */
    public void tap(View row, int count, Runnable changed) {
        if (isChosen()) {
            chosen.remove(address);
            changed.run();
            sheet.updateCountButton(2);
        } else if (count > 0) {
            BotWebViewVibrationEffect.APP_ERROR.vibrate();
            AndroidUtilities.shakeViewSpring(row, 4);
        } else {
            ask((ChatActivity) sheet.baseFragment, "", R.string.OK, (link, asPhoto) -> {
                address = link;
                photo = asPhoto;
                chosen.add(link);
                changed.run();
                sheet.updateCountButton(1);
            });
        }
    }

    /** Always true: the sheet stays open until the server has the file, so nothing is lost when it does not come. */
    public boolean send(boolean notify, int date, int repeat, long effect, boolean above) {
        final ChatActivity chat = (ChatActivity) sheet.baseFragment;
        final CharSequence[] words = {sheet.getCommentView().getText()};
        final ArrayList<TLRPC.MessageEntity> styles = chat.getMediaDataController().getEntities(words, true);
        allowed(chat, 1 + sheet.getAdditionalMessagesCount(), stars -> fetch(chat, address, photo, Notes.over(sheet.getContainer(), chat.getResourceProvider()), message -> {
            message.caption = words[0].toString();
            message.entities = styles;
            message.notify = notify;
            message.scheduleDate = date;
            message.scheduleRepeatPeriod = repeat;
            message.effect_id = effect;
            message.invert_media = above;
            message.payStars = stars;
            sheet.dismiss(true);
        }));
        return true;
    }

    // endregion

    /** In the menu of the send button when the text is one link and nothing else. */
    public static void item(ItemOptions options, ChatActivityEnterView field, ChatActivity chat) {
        if (chat == null || chat.getCurrentEncryptedChat() != null || field.isEditingMessage() || chat.isInScheduleMode() || field.getFieldText() == null) return;
        final String link = field.getFieldText().toString().trim();
        if (!link.matches(FILE)) return;
        options.add(R.drawable.msg_download, getString(R.string.NekoLinkFile), () -> {
            AiTools.close(field);
            ask(chat, link, R.string.Send, (address, photo) -> allowed(chat, 1, stars -> fetch(chat, address, photo, Notes.HERE, message -> {
                message.payStars = stars;
                if (field.getFieldText() != null && field.getFieldText().toString().trim().equals(link)) field.setFieldText("");
            })));
        });
    }

    private static void ask(ChatActivity chat, String link, int button, BiConsumer<String, Boolean> done) {
        TextPrompt.address(chat, getString(R.string.NekoWebFile), getString(R.string.NekoWebFileText), link, button, R.string.NekoPaintPhoto, (typed, photo) -> {
            final String address = typed.contains("://") ? typed : "https://" + typed;
            if (!address.matches(ADDRESS)) return false;
            done.accept(address, photo);
            return true;
        });
    }

    /** Telegram's own questions before something is sent: slow mode and the price of a message. */
    private static void allowed(ChatActivity chat, int messages, Utilities.Callback<Long> go) {
        if (chat.checkSlowModeAlert()) AlertsCreator.ensurePaidMessageConfirmation(chat.getCurrentAccount(), chat.getDialogId(), messages, go);
    }

    /** last gets the message before it goes out. */
    private static void fetch(ChatActivity chat, String link, boolean photo, Notes notes, Consumer<SendMessageParams> last) {
        final TLMethod_messages_uploadMedia request = new TLMethod_messages_uploadMedia();
        request.peer = chat.getMessagesController().getInputPeer(chat.getDialogId());
        request.media = media(link, photo);
        final Progress progress = new Progress(chat);
        progress.say(getString(R.string.Loading));
        chat.getConnectionsManager().sendRequest(request, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
            progress.hide();
            if (progress.stopped || chat.getParentActivity() == null) return;
            final SendMessageParams message = message(chat, response instanceof TLRPC.MessageMedia ? (TLRPC.MessageMedia) response : null);
            if (message == null) {
                notes.bad(getString(R.string.NekoLinkFileFailed));
                return;
            }
            last.accept(message);
            SendMessagesHelper.getInstance(chat.getCurrentAccount()).sendMessage(message);
            chat.hideFieldPanel(true);
        }));
    }

    private static TLRPC.InputMedia media(String link, boolean photo) {
        if (photo) {
            final TLRPC.TL_inputMediaPhotoExternal media = new TLRPC.TL_inputMediaPhotoExternal();
            media.url = link;
            return media;
        }
        final TLRPC.TL_inputMediaDocumentExternal media = new TLRPC.TL_inputMediaDocumentExternal();
        media.url = link;
        return media;
    }

    /** null when the server gave back no file. */
    private static SendMessageParams message(ChatActivity chat, TLRPC.MessageMedia media) {
        final long to = chat.getDialogId();
        final SendMessageParams message;
        if (media != null && media.document instanceof TLRPC.TL_document) {
            message = SendMessageParams.of((TLRPC.TL_document) media.document, null, null, to, chat.getReplyMessage(), chat.getThreadMessage(), null, null, null, null, true, 0, 0, 0, null, null, false);
        } else if (media != null && media.photo instanceof TLRPC.TL_photo) {
            message = SendMessageParams.of((TLRPC.TL_photo) media.photo, null, to, chat.getReplyMessage(), chat.getThreadMessage(), null, null, null, null, true, 0, 0, 0, null, false);
        } else {
            return null;
        }
        message.replyQuote = chat.getReplyQuote();
        message.sendMessageChatArguments = chat.getMessageChatSendParams();
        message.monoForumPeer = chat.getSendMonoForumPeerId();
        message.suggestionParams = chat.getSendMessageSuggestionParams();
        return message;
    }
}
