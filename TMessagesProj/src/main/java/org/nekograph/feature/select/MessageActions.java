package org.nekograph.feature.select;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.SparseArray;
import android.view.View;
import android.view.ViewGroup;

import androidx.core.content.FileProvider;

import org.nekograph.design.Ask;
import org.nekograph.design.Choices;
import org.nekograph.design.Clip;
import org.nekograph.design.Notes;
import org.nekograph.design.TextPrompt;
import org.nekograph.feature.download.FileSave;
import org.nekograph.feature.download.MediaFile;
import org.nekograph.feature.kept.Kept;
import org.nekograph.feature.kept.KeptFiles;
import org.nekograph.feature.kept.Protection;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.Messages.ChatItemType;
import org.telegram.ui.Cells.SharedAudioCell;
import org.telegram.ui.Cells.SharedDocumentCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.AlertsCreator;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.TranslateAlert2;
import org.telegram.ui.ThemePreviewActivity;
import org.telegram.ui.WallpapersListActivity;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What can be done with several messages at once, the same from a chat, from shared media, from search and from a queue. */
public final class MessageActions {

    private MessageActions() {
    }

    /** Texts and captions, an empty line between them. */
    public static CharSequence text(List<MessageObject> messages) {
        final StringBuilder b = new StringBuilder();
        for (MessageObject m : messages) {
            final CharSequence text = m.caption != null ? m.caption : m.isMediaEmpty() ? m.messageText : null;
            if (TextUtils.isEmpty(text)) continue;
            if (b.length() > 0) b.append("\n\n");
            b.append(text);
        }
        return b;
    }

    public static void copyText(BaseFragment page, List<MessageObject> messages) {
        if (AndroidUtilities.addToClipboard(text(messages))) BulletinFactory.of(page).createCopyBulletin(getString(R.string.MessageCopied)).show();
    }

    /** A dialog with the text; what is selected there is copied, or all of it. */
    public static void copyPiece(BaseFragment page, List<MessageObject> messages) {
        page.showDialog(Ask.piece(page.getParentActivity(), page.getResourceProvider(), getString(R.string.NekoCopyPiece), text(messages), text -> Clip.text(page, text)).create());
    }

    /** At least one of them in its chat. */
    public static boolean canDelete(List<MessageObject> messages) {
        for (MessageObject m : messages) if (m.canDeleteMessage(false, null)) return true;
        return false;
    }

    /**
     * In their chats, as far as it is allowed; when nothing is, as in the channels of others, only the files on this phone.
     * Telegram's own question knows one chat only; for several there is a plain one.
     */
    public static void delete(BaseFragment page, List<MessageObject> messages, Runnable done) {
        final Map<Long, SparseArray<MessageObject>> chats = new LinkedHashMap<>();
        for (MessageObject m : messages) {
            if (!m.canDeleteMessage(false, null)) continue;
            if (!chats.containsKey(m.getDialogId())) chats.put(m.getDialogId(), new SparseArray<>());
            chats.get(m.getDialogId()).put(m.getId(), m);
        }
        if (chats.isEmpty()) {
            whenLoaded(messages, () -> askFiles(page, messages, done));
            return;
        }
        final MessagesController controller = page.getMessagesController();
        if (chats.size() == 1) {
            final long id = chats.keySet().iterator().next();
            AlertsCreator.createDeleteMessagesAlert(page, controller.getUser(id), controller.getChat(-id), secretChat(page, id), null, 0, null,
                    new SparseArray[]{chats.get(id), new SparseArray<>()}, null, 0, 0, null, done, null, page.getResourceProvider());
            return;
        }
        Ask.confirm(page, getString(R.string.Delete), getString(R.string.AreYouSureDeleteFewMessages), getString(R.string.Delete), true, () -> {
            done.run();
            for (Map.Entry<Long, SparseArray<MessageObject>> chat : chats.entrySet()) {
                final ArrayList<Integer> ids = new ArrayList<>();
                final ArrayList<Long> randoms = DialogObject.isEncryptedDialog(chat.getKey()) ? new ArrayList<>() : null;
                for (int i = 0; i < chat.getValue().size(); i++) {
                    ids.add(chat.getValue().keyAt(i));
                    final long random = chat.getValue().valueAt(i).messageOwner.random_id;
                    if (randoms != null && random != 0) randoms.add(random);
                }
                controller.deleteMessages(ids, randoms, secretChat(page, chat.getKey()), chat.getKey(), 0, false, 0);
            }
        });
    }

    private static TLRPC.EncryptedChat secretChat(BaseFragment page, long dialog) {
        return DialogObject.isEncryptedDialog(dialog) ? page.getMessagesController().getEncryptedChat(DialogObject.getEncryptedChatId(dialog)) : null;
    }

    /** Only the files on this phone; the messages stay and can be loaded again. @return false when there is no file */
    public static boolean deleteFiles(BaseFragment page, List<MessageObject> messages) {
        if (!hasLoaded(messages)) return false;
        askFiles(page, messages, () -> {
        });
        return true;
    }

    private static void askFiles(BaseFragment page, List<MessageObject> messages, Runnable done) {
        Ask.confirm(page, getString(R.string.NekoDeleteFile), getString(Kept.isAnyDeleted(messages) ? R.string.NekoDeleteFileKept : R.string.NekoDeleteFileInfo), getString(R.string.Delete), true, () -> {
            done.run();
            clearFiles(page, messages);
        });
    }

    /** Takes the files away, then the page shows it. */
    public static void clearFiles(BaseFragment page, List<MessageObject> messages) {
        MediaFile.disk.postRunnable(() -> {
            removeFiles(messages);
            AndroidUtilities.runOnUIThread(() -> {
                if (page instanceof ChatActivity) ((ChatActivity) page).updateVisibleRows();
                else if (page != null) redraw(page.getFragmentView());
            });
        });
    }

    /** The rows of other lists look for their file only when they are filled. */
    private static void redraw(View view) {
        if (view instanceof SharedDocumentCell) ((SharedDocumentCell) view).updateFileExistIcon(true);
        else if (view instanceof SharedAudioCell) ((SharedAudioCell) view).updateButtonState(false, true);
        else if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) redraw(((ViewGroup) view).getChildAt(i));
    }

    public static void removeFiles(List<MessageObject> messages) {
        for (MessageObject m : messages) {
            if (!hasFile(m) || !MediaFile.deleteLoaded(m)) continue;
            KeptFiles.delete(m);
            m.attachPathExists = m.mediaExists = false;
            m.checkMediaExistance();
        }
    }

    /** A sticker belongs to its set and the picture of an address to the page: neither is a file of the message. */
    static boolean hasFile(MessageObject m) {
        return m.messageOwner != null && m.storyItem == null && !m.isAnyKindOfSticker()
                && (m.getDocument() != null || !(MessageObject.getMedia(m) instanceof TLRPC.TL_messageMediaWebPage) && MediaFile.of(m).exists());
    }

    /** Whether {@link #removeFiles} would find something. */
    public static boolean hasLoaded(List<MessageObject> messages) {
        if (isKnownLoaded(messages)) return true;
        // asking the disk for hundreds would hold up the page
        int left = 20;
        for (MessageObject m : messages) if (left > 0 && hasFile(m) && left-- > 0 && MediaFile.isLoaded(m)) return true;
        return false;
    }

    /** A message does not know what was loaded while it was not shown. */
    private static boolean isKnownLoaded(List<MessageObject> messages) {
        for (MessageObject m : messages) if (m.mediaExists && hasFile(m) && !m.needDrawBluredPreview()) return true;
        return false;
    }

    /** As {@link #hasLoaded} for any number of messages. @param yes at once when that is known, otherwise a moment later */
    public static void whenLoaded(List<MessageObject> messages, Runnable yes) {
        if (isKnownLoaded(messages)) yes.run();
        else MediaFile.disk.postRunnable(() -> {
            for (MessageObject m : messages) {
                if (!hasFile(m) || !MediaFile.isLoaded(m)) continue;
                AndroidUtilities.runOnUIThread(yes);
                return;
            }
        });
    }

    public static void translate(BaseFragment page, List<MessageObject> messages) {
        translateText(page, text(messages));
    }

    public static void translateText(BaseFragment page, CharSequence text) {
        TranslateAlert2.showAlert(page.getParentActivity(), page, page.getCurrentAccount(), "und", TranslateAlert2.getToLanguage(), text, null, false, null, null);
    }

    /** The t.me address of a message, or null: only channels and supergroups have them, and not of what is planned or was deleted. Made here, nothing is asked from the server. */
    public static String link(BaseFragment page, MessageObject m, long topic) {
        final long dialog = m.getDialogId();
        if (dialog >= 0 || m.scheduled || Kept.isDeleted(m)) return null;
        final TLGen_Chat chat = page.getMessagesController().getChat(-dialog);
        if (!ChatObject.isChannel(chat)) return null;
        final String name = ChatObject.getPublicUsername(chat);
        final StringBuilder b = new StringBuilder("https://").append(page.getMessagesController().linkPrefix).append('/');
        if (TextUtils.isEmpty(name)) b.append("c/").append(chat.id);
        else b.append(name);
        if (topic > 0) b.append('/').append(topic);
        return b.append('/').append(m.getRealId()).toString();
    }

    public static boolean hasLinks(BaseFragment page, List<MessageObject> messages) {
        for (MessageObject m : messages) if (link(page, m, 0) == null) return false;
        return !messages.isEmpty();
    }

    public static void copyLinks(BaseFragment page, List<MessageObject> messages, long topic) {
        final List<String> links = new ArrayList<>();
        for (MessageObject m : messages) links.add(link(page, m, topic));
        Clip.links(page, links);
    }

    public static boolean isProtected(BaseFragment page, List<MessageObject> messages) {
        for (MessageObject m : messages) if (Protection.forbids(m)) return true;
        return false;
    }

    /** One of them is from a secret chat: Telegram forwards nothing out of it, and none of its words goes to a server. */
    public static boolean isSecret(List<MessageObject> messages) {
        for (MessageObject m : messages) if (DialogObject.isEncryptedDialog(m.getDialogId())) return true;
        return false;
    }

    /** The file on this phone, or null. */
    public static File file(BaseFragment page, MessageObject m) {
        if (m.messageOwner == null) return null;
        final MediaFile file = MediaFile.onPhone(m);
        return file.isLocked() ? null : file.file();
    }

    public static void goTo(BaseFragment page, MessageObject m) {
        goTo(page, m.getDialogId(), m.getRealId());
    }

    public static void goTo(BaseFragment page, long dialog, int message) {
        final Bundle args = new Bundle();
        final TLGen_Chat group = page.getMessagesController().getChat(-dialog);
        if (DialogObject.isEncryptedDialog(dialog)) {
            args.putInt("enc_id", DialogObject.getEncryptedChatId(dialog));
        } else if (dialog > 0) {
            args.putLong("user_id", dialog);
        } else if (group != null && group.migrated_to != null) {
            // it is a supergroup now, which shows the messages from before too
            args.putLong("chat_id", group.migrated_to.channel_id);
            args.putLong("migrated_to", dialog);
        } else {
            args.putLong("chat_id", -dialog);
        }
        args.putInt("message_id", message);
        args.putBoolean("need_remove_previous_same_chat_activity", false);
        if (page.getMessagesController().checkCanOpenChat(args, page)) page.presentFragment(new ChatActivity(args));
    }

    /** Opens Telegram's own preview with the picture: for all chats or, where Telegram can do that, for this one. */
    public static void setBackground(ChatActivity chat, File picture) {
        if (picture == null) return;
        if (!chat.themeDelegate.isThemeChangeAvailable(true)) {
            previewBackground(chat, picture, 0);
            return;
        }
        new Choices().add(getString(R.string.AllChats), () -> previewBackground(chat, picture, 0))
                .add(getString(R.string.SearchThisChat), () -> previewBackground(chat, picture, chat.getDialogId()))
                .show(chat, getString(R.string.ApplyWallpaper));
    }

    private static void previewBackground(BaseFragment page, File picture, long dialog) {
        final ThemePreviewActivity preview = new ThemePreviewActivity(new WallpapersListActivity.FileWallpaper("", picture, picture), null);
        preview.setDialogId(dialog);
        page.presentFragment(preview);
    }

    /** At least one of them is on this phone. */
    public static boolean hasFiles(BaseFragment page, List<MessageObject> messages) {
        for (MessageObject m : messages) if (file(page, m) != null) return true;
        return false;
    }

    public static void share(BaseFragment page, List<MessageObject> messages) {
        final Activity activity = page.getParentActivity();
        if (activity == null) return;
        final ArrayList<Uri> files = new ArrayList<>();
        String type = null;
        for (MessageObject m : messages) {
            final File file = file(page, m);
            if (file == null) continue;
            files.add(FileProvider.getUriForFile(activity, ApplicationLoader.getApplicationId() + ".provider", file));
            final String mime = m.getMimeType();
            type = type == null || type.equals(mime) ? mime : "*/*";
        }
        send(activity, files, type);
    }

    /** Files with an address other apps can read. */
    public static void send(Activity activity, ArrayList<Uri> files, String type) {
        if (files.isEmpty()) return;
        final Intent intent = new Intent(files.size() == 1 ? Intent.ACTION_SEND : Intent.ACTION_SEND_MULTIPLE).setType(TextUtils.isEmpty(type) ? "*/*" : type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        if (files.size() == 1) intent.putExtra(Intent.EXTRA_STREAM, files.get(0));
        else intent.putParcelableArrayListExtra(Intent.EXTRA_STREAM, files);
        final ClipData clip = ClipData.newRawUri(null, files.get(0));
        for (int i = 1; i < files.size(); i++) clip.addItem(new ClipData.Item(files.get(i)));
        intent.setClipData(clip);
        activity.startActivity(Intent.createChooser(intent, getString(R.string.ShareFile)));
    }

    /** At least one of them; what is not on this phone is loaded first. */
    public static boolean canSave(List<MessageObject> messages) {
        for (MessageObject m : messages) if (FileSave.can(m)) return true;
        return false;
    }

    public static void saveToDownloads(List<MessageObject> messages) {
        final List<MessageObject> files = new ArrayList<>(messages);
        files.removeIf(m -> !FileSave.can(m));
        FileSave.save(files, FileSave.Place.DOWNLOADS, Notes.HERE);
    }

    /** One file, under a name that the user gives. */
    public static void saveAs(BaseFragment page, MessageObject message, FileSave.Place place) {
        TextPrompt.show(page, getString(R.string.NekoDetailFileName), FileSave.name(message, place), R.string.Save, TextPrompt.NAME, name -> FileSave.saveAs(message, place, name, Notes.HERE));
    }

    /** Planned messages, quick replies and welcome messages have numbers of their own: in their chat and for the server these mean other messages. */
    public static boolean isApart(MessageObject m) {
        return m.scheduled || m.isQuickReply() || m.isWelcomeMessage() && !m.isWelcomeAnchored();
    }

    public static boolean canSendToSaved(BaseFragment page, List<MessageObject> messages) {
        final long self = page.getUserConfig().getClientUserId();
        for (MessageObject m : messages) if (m.getDialogId() == self || isApart(m) || !m.canForwardMessage()) return false;
        return !messages.isEmpty() && !isProtected(page, messages);
    }

    public static boolean canRepeat(ChatActivity chat, List<MessageObject> messages) {
        for (MessageObject m : messages) if (m.contentType != ChatItemType.MESSAGE || !m.canForwardMessage()) return false;
        return chat.getChatMode() == ChatActivity.MODE_DEFAULT && chat.canSendMessage() && chat.getMessagesController().getSendPaidMessagesStars(chat.getDialogId()) == 0 && !isProtected(chat, messages);
    }

    /** The same once more, without "forwarded from". */
    public static void repeat(ChatActivity chat, List<MessageObject> messages) {
        if (!chat.checkSlowModeAlert()) return;
        AlertsCreator.showSendMediaAlert(chat.getSendMessagesHelper().sendMessage(new ArrayList<>(messages), chat.getDialogId(), true, false, true, 0, 0, chat.getThreadMessage(), -1, 0, chat.getSendMonoForumPeerId(), null), chat, null);
    }

    public static void sendToSaved(BaseFragment page, List<MessageObject> messages) {
        page.getSendMessagesHelper().sendMessage(new ArrayList<>(messages), page.getUserConfig().getClientUserId(), false, false, true, 0, 0);
        BulletinFactory.of(page).createSimpleBulletin(R.raw.saved_messages, AndroidUtilities.replaceTags(getString(messages.size() == 1 ? R.string.FwdMessageToSavedMessages : R.string.FwdMessagesToSavedMessages))).show();
    }
}
