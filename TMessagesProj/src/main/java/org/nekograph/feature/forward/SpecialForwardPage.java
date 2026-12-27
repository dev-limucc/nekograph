package org.nekograph.feature.forward;

import static org.telegram.messenger.LocaleController.formatPluralString;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.text.InputFilter;
import android.text.SpannableStringBuilder;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;

import org.nekograph.design.Ask;
import org.nekograph.design.TextPrompt;
import org.nekograph.feature.kept.Protection;
import org.nekograph.feature.multichat.MultiChatPage;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.ChatActivityEnterTopView;
import org.telegram.ui.Components.ChatActivityTopPanelLayout;
import org.telegram.ui.Components.ChatReplyContainer;
import org.telegram.ui.Components.chat.layouts.ChatActivitySideControlsButtonsLayout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

/** Copies of messages whose text, links and order can be changed before they are sent. The messages in the chat stay as they are. */
public final class SpecialForwardPage extends MultiChatPage {

    private static final int EDIT = 1101, SEND = 1102, PREVIEW = 1103, RESET = 1104, TEXT = 1105, REPLACE_LINKS = 1106, DELETE_LINKS = 1107, DELETE_CAPTIONS = 1108, REMOVE = 1109;

    private final List<MessageObject> before, copies = new ArrayList<>();
    private MessageObject edited;
    private CharSequence editedText;
    private boolean changed;
    private ActionBarMenuItem preview, send;
    private ChatActivityEnterTopView editorTop;
    private ChatReplyContainer editorTitle;

    SpecialForwardPage(List<MessageObject> messages) {
        before = messages;
        for (MessageObject m : messages) {
            final TLRPC.Message copy = copy(m);
            if (copy == null) continue;
            copy.fwd_from = null;
            copy.reply_to = null;
            copy.reactions = null;
            copy.reply_markup = null;
            copy.edit_date = 0;
            // alone in this page, together again when it is sent
            if (copy.params == null) copy.params = new HashMap<>();
            if (copy.grouped_id != 0) copy.params.put(MessageCopies.ALBUM, m.getDialogId() + "_" + copy.grouped_id);
            copy.grouped_id = 0;
            copy.flags &= ~(TLRPC.MESSAGE_FLAG_FWD | TLRPC.MESSAGE_FLAG_REPLY | TLRPC.MESSAGE_FLAG_EDITED | 64 | 131072 | 1048576);
            final MessageObject own = new MessageObject(currentAccount, copy, false, true);
            own.wasProtected = Protection.isProtected(m);
            copies.add(own);
        }
    }

    @Override
    protected List<MessageObject> pageMessages() {
        return copies;
    }

    /** The same for all, or there would be days between them. */
    @Override
    protected int pageDate(int index, MessageObject message) {
        return getConnectionsManager().getCurrentTime();
    }

    @Override
    protected CharSequence pageTitle() {
        return getString(R.string.NekoSf);
    }

    @Override
    public CharSequence pageNote() {
        final int count = messages.isEmpty() ? copies.size() : shown().size();
        return count > 1 ? formatPluralString("messages", count) : null;
    }

    @Override
    public boolean isPlain() {
        return true;
    }

    @Override
    protected CharSequence barText() {
        return getString(R.string.NekoSfHint);
    }

    @Override
    protected MultiChatPage again() {
        return new SpecialForwardPage(before);
    }

    @Override
    protected void onPageCreated(Context context, ChatActivityTopPanelLayout top) {
        setAvatar(R.drawable.neko_forward_special);
        final ActionBarMenu menu = actionBar.createMenu();
        addEditMenu(menu, null, true);
        preview = menu.addItem(PREVIEW, R.drawable.neko_eye);
        preview.setContentDescription(getString(R.string.NekoSfPreview));
        send = menu.addItem(SEND, R.drawable.ic_send);
        send.setContentDescription(getString(R.string.Send));
        sideButtons().setOnClickListener((id, v) -> {
            if (id == ChatActivitySideControlsButtonsLayout.BUTTON_PAGE_DOWN) onPageDownClicked();
            else move(id == ChatActivitySideControlsButtonsLayout.BUTTON_SEARCH_UP);
        });
        chatActivityEnterView.setAllowStickersAndGifs(true, false, false);
        chatActivityEnterView.setForceShowSendButton(true, false);
        createEditorTop();
        final MessageObject only = copies.size() == 1 ? copies.get(0) : null;
        edit(only != null && MessageText.canHave(only) ? only : null);
    }

    private void addEditMenu(ActionBarMenu bar, List<View> views, boolean all) {
        final ActionBarMenuItem item = icon(bar, views, EDIT, R.drawable.msg_edit, R.string.Edit);
        if (all) item.addSubItem(RESET, R.drawable.msg_reset, getString(R.string.NekoSfResetAll));
        item.addSubItem(TEXT, R.drawable.neko_replace_text, getString(all ? R.string.NekoSfTextAll : R.string.NekoSfText));
        item.addSubItem(REPLACE_LINKS, R.drawable.neko_replace_link, getString(all ? R.string.NekoSfReplaceLinksAll : R.string.NekoSfReplaceLinks));
        item.addSubItem(DELETE_LINKS, R.drawable.neko_delete_link, getString(all ? R.string.NekoSfDeleteLinksAll : R.string.NekoSfDeleteLinks));
        item.addSubItem(DELETE_CAPTIONS, R.drawable.neko_delete_text, getString(all ? R.string.NekoSfDeleteCaptionsAll : R.string.NekoSfDeleteCaptions));
    }

    @Override
    protected void onEmptyViewCreated(FrameLayout container) {
    }

    // region editor

    private void createEditorTop() {
        for (int i = 0; i < chatActivityEnterView.getChildCount(); i++) {
            if (chatActivityEnterView.getChildAt(i) instanceof ChatActivityEnterTopView) editorTop = (ChatActivityEnterTopView) chatActivityEnterView.getChildAt(i);
        }
        for (int i = 0; i < editorTop.getChildCount(); i++) {
            final View v = editorTop.getChildAt(i);
            if (v instanceof ChatReplyContainer) editorTitle = (ChatReplyContainer) v;
            else if (v instanceof ImageView) v.setOnClickListener(x -> {
                store();
                edit(null);
            });
        }
        editorTop.addView(LinkTools.icons(this, () -> {
            store();
            change(RESET, Collections.singletonList(edited));
        }));
    }

    /** null closes the editor. */
    private void edit(MessageObject copy) {
        edited = copy;
        // the input shows its top line only while it is visible itself
        if (copy != null) setEditorShown(true);
        if (copy == null) {
            chatActivityEnterView.hideTopView(false);
            chatActivityEnterView.closeKeyboard();
            chatActivityEnterView.getEditField().clearFocus();
        } else {
            final ChatReplyContainer.Layout title = editorTitle.current();
            title.icon.setImageResource(R.drawable.group_edit);
            title.name.setText(getString(copy.isMediaEmpty() ? R.string.EditMessage : R.string.EditCaption));
            title.obj.setText("");
            title.image.setVisibility(View.INVISIBLE);
            chatActivityEnterView.getEditField().setFilters(new InputFilter[]{new InputFilter.LengthFilter(getMessagesController().maxMessageLength)});
            showText();
            chatActivityEnterView.showTopView(false, false);
            chatActivityEnterView.setFieldFocused();
        }
        preview.setVisibility(copy != null ? View.VISIBLE : View.GONE);
        send.setVisibility(copy == null ? View.VISIBLE : View.GONE);
        if (copy == null) setEditorShown(false);
    }

    private void showText() {
        editedText = MessageText.get(edited).toString();
        chatActivityEnterView.setFieldText(MessageText.get(edited), true, true);
    }

    private CharSequence typed() {
        final CharSequence text = chatActivityEnterView.getFieldText();
        return text == null ? "" : text;
    }

    private boolean isTyped() {
        return edited != null && !TextUtils.equals(typed().toString(), editedText.toString());
    }

    /** What was typed goes into the bubble. */
    private void store() {
        if (edited == null) return;
        changed |= isTyped();
        MessageText.set(currentAccount, edited, typed());
        editedText = typed().toString();
        refresh(Collections.singletonList(edited));
    }

    /** True: the tap opens the editor and no menu. */
    @Override
    public boolean messageTapped(MessageObject bubble) {
        final MessageObject copy = original(bubble);
        if (copy == null || copy == edited || !MessageText.canHave(copy)) return true;
        store();
        edit(copy);
        return true;
    }

    @Override
    public boolean sendTyped() {
        store();
        send(ordered(false));
        return true;
    }

    // endregion
    // region changes

    @Override
    protected boolean onIconClick(int id) {
        if (id == EDIT) return true;
        if (id < EDIT || id > REMOVE) return false;
        store();
        final boolean some = actionBar.isActionModeShowed();
        final List<MessageObject> targets = ordered(some);
        if (id == SEND) send(targets);
        else if (id == REMOVE) delete(selected());
        else if (id != PREVIEW) change(id, targets);
        return true;
    }

    private void change(int id, List<MessageObject> targets) {
        switch (id) {
            case RESET:
                ask(R.string.NekoSfResetAsk, R.string.Reset, () -> {
                    for (MessageObject m : targets) reset(m);
                    refresh(targets);
                });
                break;
            case TEXT:
                showDialog(new ReplaceTextSheet(this, change -> apply(targets, change)));
                break;
            case REPLACE_LINKS:
                LinkTools.choose(this, false, kinds -> TextPrompt.show(this, getString(R.string.NekoSfReplaceLinks), "", R.string.Done, TextPrompt.ADDRESS, with -> {
                    if (with.isEmpty()) return false;
                    apply(targets, text -> MessageText.replaceLinks(text, kinds, with));
                    return true;
                }));
                break;
            case DELETE_LINKS:
                LinkTools.choose(this, true, kinds -> apply(targets, text -> MessageText.replaceLinks(text, kinds, "")));
                break;
            case DELETE_CAPTIONS:
                final List<MessageObject> media = new ArrayList<>(targets);
                media.removeIf(MessageObject::isMediaEmpty);
                ask(R.string.NekoSfDeleteCaptions, R.string.Delete, () -> apply(media, SpannableStringBuilder::clear));
                break;
        }
    }

    private void ask(int title, int button, Runnable yes) {
        Ask.confirm(this, getString(title), getString(R.string.AreYouSure), getString(button), true, yes);
    }

    private void apply(List<MessageObject> targets, Utilities.Callback<SpannableStringBuilder> change) {
        for (MessageObject m : targets) {
            if (!MessageText.canHave(m)) continue;
            final SpannableStringBuilder text = MessageText.get(m);
            change.run(text);
            MessageText.set(currentAccount, m, text);
        }
        changed = true;
        refresh(targets);
    }

    private void reset(MessageObject copy) {
        for (MessageObject m : before) {
            if (!isSame(m, copy)) continue;
            copy.messageOwner.message = m.messageOwner.message;
            copy.messageOwner.entities = new ArrayList<>(m.messageOwner.entities);
            copy.messageOwner.media = m.messageOwner.media;
            copy.messageOwner.params.remove(MessageCopies.CHANGED);
        }
    }

    /** Draws the bubbles again and the text in the editor. */
    private void refresh(List<MessageObject> targets) {
        for (MessageObject bubble : shown()) {
            final MessageObject copy = original(bubble);
            if (!targets.contains(copy)) continue;
            bubble.messageOwner.message = copy.messageOwner.message;
            bubble.messageOwner.entities = copy.messageOwner.entities;
            bubble.messageOwner.media = copy.messageOwner.media;
            if (bubble.isMediaEmpty()) {
                bubble.applyNewText(MessageText.isEmptyText(copy) ? getString(R.string.NekoSfEmpty) : copy.messageOwner.message);
            } else {
                bubble.caption = null;
                bubble.generateCaption();
            }
            bubble.forceUpdate = true;
            bubble.resetLayout();
        }
        if (edited != null && targets.contains(edited) && !TextUtils.equals(typed().toString(), edited.messageOwner.message)) showText();
        redraw();
    }

    // endregion
    // region selection and order

    /** From top to bottom, the way they will be sent. */
    private List<MessageObject> ordered(boolean onlySelected) {
        final List<MessageObject> result = new ArrayList<>(), selected = selected();
        for (MessageObject bubble : shown()) if (!onlySelected || selected.contains(bubble)) result.add(0, original(bubble));
        return result;
    }

    @Override
    protected void fillSelectionBar(ActionBarMenu bar, List<View> views) {
        icon(bar, views, RESET, R.drawable.msg_reset, R.string.Reset);
        icon(bar, views, REMOVE, R.drawable.msg_delete, R.string.Delete);
        addEditMenu(bar, views, false);
        icon(bar, views, SEND, R.drawable.ic_send, R.string.Send);
    }

    @Override
    protected void onSelectionChanged(ActionBarMenu bar, List<MessageObject> selected) {
        super.onSelectionChanged(bar, selected);
        final boolean one = selected.size() == 1 && shown().size() > 1;
        sideButtons().showButton(ChatActivitySideControlsButtonsLayout.BUTTON_SEARCH_UP, one, true);
        sideButtons().showButton(ChatActivitySideControlsButtonsLayout.BUTTON_SEARCH_DOWN, one, true);
    }

    private void move(boolean up) {
        final List<MessageObject> selected = selected();
        if (selected.size() != 1) return;
        // the newest one, at the bottom, is the first
        final int from = messages.indexOf(selected.get(0)), to = from + (up ? 1 : -1);
        if (from < 0 || to < 0 || to >= messages.size() || !shown().contains(messages.get(to))) return;
        Collections.swap(messages, from, to);
        changed = true;
        redraw();
    }

    @Override
    protected void delete(List<MessageObject> gone) {
        final List<MessageObject> targets = originals(gone);
        ask(R.string.Delete, R.string.Delete, () -> {
            clearSelectionMode();
            if (targets.contains(edited)) edit(null);
            removeShown(gone);
            changed = true;
            if (shown().isEmpty()) finishFragment();
            else avatarContainer.setSubtitle(pageNote());
        });
    }

    private void send(List<MessageObject> chosen) {
        final ArrayList<MessageObject> ready = new ArrayList<>(chosen);
        ready.removeIf(MessageText::isEmptyText);
        if (ready.isEmpty()) {
            BulletinFactory.of(this).createErrorBulletin(getString(R.string.NekoSfEmpty)).show();
            return;
        }
        final boolean all = chosen.size() == shown().size();
        final BaseFragment below = getParentLayout().getBackgroundFragment();
        ForwardSheet.openCopies(this, all && below != null ? below : this, ready, () -> {
            clearSelectionMode();
            if (all) finishFragment();
        });
    }

    // endregion

    @Override
    protected boolean onBackIcon() {
        if (!askToLeave()) finishFragment();
        return true;
    }

    @Override
    public boolean onBackPressed(boolean invoked) {
        if (!super.onBackPressed(invoked)) return false;
        if (!changed && !isTyped()) return true;
        if (invoked) askToLeave();
        return false;
    }

    private boolean askToLeave() {
        if (!changed && !isTyped()) return false;
        ask(R.string.DiscardChanges, R.string.Discard, this::finishFragment);
        return true;
    }

    private ChatActivitySideControlsButtonsLayout sideButtons() {
        final ViewGroup content = contentView;
        for (int i = 0; i < content.getChildCount(); i++) {
            if (content.getChildAt(i) instanceof ChatActivitySideControlsButtonsLayout) return (ChatActivitySideControlsButtonsLayout) content.getChildAt(i);
        }
        return null;
    }
}
