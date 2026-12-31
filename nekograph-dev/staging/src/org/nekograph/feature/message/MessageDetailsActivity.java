package org.nekograph.feature.message;

import static org.telegram.messenger.LocaleController.getString;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;

import org.nekograph.core.Json;
import org.nekograph.design.Choices;
import org.nekograph.design.Clip;
import org.nekograph.design.ListPage;
import org.nekograph.design.Rows;
import org.nekograph.feature.download.FileSave;
import org.nekograph.feature.download.MediaFile;
import org.nekograph.feature.select.MessageActions;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.LanguageDetector;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_keyboard;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Cells.TextDetailSettingsCell;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.TranslateAlert2;
import org.telegram.ui.ProfileActivity;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Everything a message says about itself. A tap copies a line; of a person or a chat it asks what to do. */
public final class MessageDetailsActivity extends ListPage {

    private static final class Row {
        final int name;
        final CharSequence value;
        final Runnable tap;

        Row(int name, CharSequence value, Runnable tap) {
            this.name = name;
            this.value = value;
            this.tap = tap;
        }
    }

    private final MessageObject message;
    private final MessageObject.GroupedMessages group;
    private final List<Row> rows = new ArrayList<>();

    public MessageDetailsActivity(MessageObject message, MessageObject.GroupedMessages group) {
        this.message = message;
        this.group = group;
    }

    @Override
    public boolean onFragmentCreate() {
        fill();
        return super.onFragmentCreate();
    }

    @Override
    protected CharSequence pageTitle() {
        return getString(R.string.NekoDetails);
    }

    private void add(int name, CharSequence value) {
        addRow(name, value, () -> Clip.text(this, value));
    }

    private void addRow(int name, CharSequence value, Runnable tap) {
        if (!TextUtils.isEmpty(value)) rows.add(new Row(name, value, tap));
    }

    /** @param post a message there, 0 for none */
    private void addPeer(int name, long id, int post) {
        if (id == 0) return;
        final String title = getMessagesController().getPeerName(id), username = DialogObject.getPublicUsername(getMessagesController().getUserOrChat(id));
        final List<String> known = new ArrayList<>();
        if (!TextUtils.isEmpty(title)) known.add(title);
        if (!TextUtils.isEmpty(username)) known.add("@" + username);
        known.add(String.valueOf(id));
        addRow(name, TextUtils.join("\n", known), () -> {
            final Choices choices = new Choices().add(R.drawable.msg_openprofile, getString(R.string.Open), () -> open(id, post));
            if (!TextUtils.isEmpty(title)) choices.add(R.drawable.msg_copy, getString(R.string.NekoCopyName), () -> Clip.text(this, title));
            if (!TextUtils.isEmpty(username)) choices.add(R.drawable.msg_mention, getString(R.string.NekoCopyUsername), () -> Clip.text(this, "@" + username));
            choices.add(R.drawable.msg_copy, getString(R.string.NekoCopyId), () -> Clip.text(this, String.valueOf(id))).show(this, getString(name));
        });
    }

    /** What is known only later comes behind the last line of now. */
    private void insert(Row last, int name, CharSequence value) {
        final int at = rows.indexOf(last) + 1;
        rows.add(at, new Row(name, value, () -> Clip.text(this, value)));
        if (list != null) list.getAdapter().notifyItemInserted(at);
    }

    private Row last() {
        return rows.get(rows.size() - 1);
    }

    private void fill() {
        final TLRPC.Message m = message.messageOwner;
        final List<MessageObject> all = group != null ? group.messages : Collections.singletonList(message);
        final CharSequence text = MessageActions.text(all);
        final boolean isProtected = MessageActions.isProtected(this, all);
        addRow(message.isMediaEmpty() ? R.string.NekoDetailText : R.string.NekoDetailCaption, text, () -> {
            if (!isProtected) Clip.text(this, text);
        });
        add(R.string.NekoDetailId, String.valueOf(message.getRealId()));
        final long dialog = message.getDialogId();
        if (DialogObject.isChatDialog(dialog)) {
            addPeer(ChatObject.isChannelAndNotMegaGroup(getMessagesController().getChat(-dialog)) ? R.string.NekoTabChannel : R.string.NekoTabGroup, dialog, 0);
        }
        addPeer(R.string.NekoDetailFrom, message.getFromChatId(), 0);
        if (m.fwd_from != null) {
            if (m.fwd_from.from_id != null) addPeer(R.string.ForwardedFrom, MessageObject.getPeerId(m.fwd_from.from_id), m.fwd_from.channel_post);
            else add(R.string.ForwardedFrom, m.fwd_from.from_name);
        }
        if (message.replyMessageObject != null) addPeer(R.string.NekoDetailReplyTo, message.replyMessageObject.getFromChatId(), 0);
        if (m.reply_to != null && m.reply_to.reply_to_msg_id != 0) add(R.string.NekoDetailReply, String.valueOf(m.reply_to.reply_to_msg_id));
        addPeer(R.string.NekoDetailVia, m.via_bot_id, 0);
        add(R.string.NekoDetailDate, date(m.date));
        if (m.edit_date != 0 && !m.edit_hide) add(R.string.NekoDetailEdited, date(m.edit_date));
        topic();
        file();
        if (!m.restriction_reason.isEmpty()) {
            final List<String> reasons = new ArrayList<>();
            for (TLGen_RestrictionReason r : m.restriction_reason) reasons.add(r.reason + " - " + r.platform);
            add(R.string.NekoDetailRestriction, TextUtils.join("\n", reasons));
        }
        if (m.forwards > 0) add(R.string.NekoDetailForwards, String.valueOf(m.forwards));
        language(text);
        if (m.views > 0) add(R.string.NekoDetailViews, String.valueOf(m.views));
        buttons();
        if (isProtected) add(R.string.NekoDetailProtected, getString(R.string.NekoDetailProtectedInfo));
        else addRow(R.string.NekoDetailJson, getString(R.string.NekoDetailJsonInfo), () -> Clip.text(this, Json.of(m)));
    }

    /** Found out on this phone. */
    private void language(CharSequence text) {
        final Row last = last();
        if (!TextUtils.isEmpty(text)) LanguageDetector.detectLanguage(text.toString(), code -> {
            final String name = TranslateAlert2.languageNameCapital(code);
            if (name != null) insert(last, R.string.Language, name);
        }, null);
    }

    /** What the buttons of a bot send. */
    private void buttons() {
        if (!(message.messageOwner.reply_markup instanceof TLRPC.TL_replyInlineMarkup)) return;
        for (TL_keyboard.KeyboardInlineButtonRow row : ((TLRPC.TL_replyInlineMarkup) message.messageOwner.reply_markup).rows) {
            for (TL_keyboard.KeyboardInlineButton button : row.buttons) {
                if (button.type instanceof TL_keyboard.TL_inlineButtonTypeCallback) addButton(R.string.NekoDetailCallback, button, new String(((TL_keyboard.TL_inlineButtonTypeCallback) button.type).data, StandardCharsets.UTF_8));
                else if (button.type instanceof TL_keyboard.TL_inlineButtonTypeSwitchInline) addButton(R.string.NekoDetailInline, button, ((TL_keyboard.TL_inlineButtonTypeSwitchInline) button.type).query);
            }
        }
    }

    private void addButton(int name, TL_keyboard.KeyboardInlineButton button, String sent) {
        addRow(name, button.text + "\n" + sent, () -> Clip.text(this, sent));
    }

    private void topic() {
        final long chat = -message.getDialogId();
        if (chat <= 0 || !ChatObject.isForum(getMessagesController().getChat(chat))) return;
        final long id = MessageObject.getTopicId(currentAccount, message.messageOwner, true);
        final TLRPC.TL_forumTopic topic = getMessagesController().getTopicsController().findTopic(chat, id);
        if (topic != null) add(R.string.NekoDetailTopic, topic.title + "\n" + id);
    }

    private void file() {
        final TLRPC.Document document = message.getDocument();
        final TLRPC.Photo photo = message.messageOwner.media == null ? null : message.messageOwner.media.photo;
        if (document == null && photo == null) return;
        if (message.isMusic()) add(R.string.NekoDetailMusic, message.getMusicTitle(true) + " - " + message.getMusicAuthor(true));
        add(R.string.NekoDetailFileName, MessageMenu.fileName(message));
        if (message.isVideo() && FileSave.can(message)) {
            addPicture(R.string.NekoDetailThumb, MediaFile.thumb(message));
            addPicture(R.string.NekoDetailCover, MediaFile.cover(message));
        }
        if (document != null) add(R.string.NekoDetailFileType, document.mime_type);
        add(R.string.NekoDetailServer, "DC" + (document != null ? document.dc_id : photo.dc_id));
        path(last());
        final MediaFile best = MediaFile.of(message);
        final TLRPC.PhotoSize size = best.photo;
        add(R.string.NekoDetailFileSize, AndroidUtilities.formatFileSize(best.size));
        final int w = document == null ? size == null ? 0 : size.w : message.isVideo() ? MessageObject.getVideoWidth(document) : 0;
        final int h = document == null ? size == null ? 0 : size.h : message.isVideo() ? MessageObject.getVideoHeight(document) : 0;
        if (w > 0 && h > 0) add(R.string.NekoDetailResolution, w + " × " + h);
    }

    private void addPicture(int name, MediaFile picture) {
        if (picture.exists()) addRow(name, getString(R.string.SaveToGallery), () -> FileSave.savePicture(message, picture));
    }

    private void path(Row last) {
        Utilities.globalQueue.postRunnable(() -> {
            final File file = MessageActions.file(this, message);
            if (file != null) AndroidUtilities.runOnUIThread(() -> insert(last, R.string.NekoDetailPath, file.getPath()));
        });
    }

    private static String date(int seconds) {
        final LocaleController l = LocaleController.getInstance();
        return l.getFormatterYear().format(seconds * 1000L) + " " + l.getFormatterDayWithSeconds().format(seconds * 1000L);
    }

    @Override
    protected void onRow(View view, int position) {
        rows.get(position).tap.run();
    }

    private void open(long id, int post) {
        if (id < 0 && (post != 0 || id != message.getDialogId())) {
            MessageActions.goTo(this, id, post);
            return;
        }
        final Bundle args = new Bundle();
        args.putLong(id > 0 ? "user_id" : "chat_id", Math.abs(id));
        presentFragment(new ProfileActivity(args));
    }

    @Override
    protected RecyclerListView.SelectionAdapter createAdapter() {
        return new Rows<>(() -> rows.size(), context -> {
            final TextDetailSettingsCell cell = new TextDetailSettingsCell(context);
            cell.setMultilineDetail(true);
            ThemeBind.textColor(cell.getTextView(), Theme.key_windowBackgroundWhiteBlackText, resourceProvider);
            return cell;
        }, (cell, i, divider) -> cell.setTextAndValue(getString(rows.get(i).name), rows.get(i).value, divider));
    }
}
