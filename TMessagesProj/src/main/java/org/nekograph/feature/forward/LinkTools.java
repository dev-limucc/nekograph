package org.nekograph.feature.forward;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.graphics.PorterDuff;
import android.text.SpannableStringBuilder;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;

import org.nekograph.core.RichText;
import org.nekograph.core.Setting;
import org.nekograph.design.Ask;
import org.nekograph.design.Press;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.ChatActivityEnterTopView;
import org.telegram.ui.Components.LayoutHelper;

import java.util.function.IntConsumer;

/** Reset, replace links, delete links: the three icons over the input field while a message is edited. */
public final class LinkTools {

    private static final int WIDTH = 40;
    public static final Setting kinds = Setting.slider("special_link_kinds", R.string.NekoSfLinks, MessageText.TELEGRAM | MessageText.NAMES, 0, 31).when(() -> false);

    private LinkTools() {
    }

    /** Which kinds of links; the answer is kept for the next time. */
    static void choose(BaseFragment page, boolean delete, IntConsumer done) {
        final int[] names = delete ? new int[]{R.string.NekoSfLinkTelegram, R.string.NekoSfLinkName, R.string.NekoSfLinkTag, R.string.NekoSfLinkOther, R.string.NekoSfLinkSign}
                : new int[]{R.string.NekoSfLinkTelegram, R.string.NekoSfLinkName, R.string.NekoSfLinkTag, R.string.NekoSfLinkOther};
        Ask.tick(page, getString(delete ? R.string.NekoSfDeleteLinks : R.string.NekoSfReplaceLinks), kinds.get(), names, chosen -> {
            if (chosen == 0) return;
            kinds.set(chosen);
            done.accept(chosen);
        });
    }

    static View icons(ChatActivity chat, Runnable reset) {
        final LinearLayout row = new LinearLayout(chat.getContext());
        icon(chat, row, R.drawable.msg_reset, R.string.Reset, reset);
        icon(chat, row, R.drawable.neko_replace_link, R.string.NekoSfReplaceLinks, () -> choose(chat, false, chosen -> {
            chat.getChatActivityEnterView().showEmojiView();
            chat.getChatActivityEnterView().getEmojiView().switchToDrafts(with -> inField(chat, chosen, with));
        }));
        icon(chat, row, R.drawable.neko_delete_link, R.string.NekoSfDeleteLinks, () -> choose(chat, true, chosen -> inField(chat, chosen, "")));
        row.setLayoutParams(LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, 46, Gravity.RIGHT | Gravity.TOP, 0, 0.5f, 52, 0));
        return row;
    }

    private static void icon(ChatActivity chat, LinearLayout row, int icon, int text, Runnable click) {
        final ImageView view = new ImageView(chat.getContext());
        view.setImageResource(icon);
        view.setScaleType(ImageView.ScaleType.CENTER);
        view.setContentDescription(getString(text));
        ThemeBind.colorFilter(view, Theme.key_chat_replyPanelIcons, chat.getResourceProvider(), PorterDuff.Mode.SRC_IN);
        Press.icon(view, chat.getResourceProvider());
        view.setOnClickListener(v -> click.run());
        row.addView(view, LayoutHelper.createLinear(WIDTH, LayoutHelper.MATCH_PARENT));
    }

    private static void inField(ChatActivity chat, int chosen, CharSequence with) {
        final SpannableStringBuilder text = new SpannableStringBuilder(chat.getChatActivityEnterView().getEditField().getText());
        MessageText.replaceLinks(text, chosen, with);
        chat.getChatActivityEnterView().setFieldText(text);
    }

    /** Telegram's bar is made anew for every edited message, so this is called each time. */
    public static void show(ChatActivity chat, ChatActivityEnterTopView bar, boolean editing) {
        View row = bar.findViewWithTag(LinkTools.class);
        if (row == null) {
            if (!editing) return;
            row = icons(chat, () -> Ask.confirm(chat, getString(R.string.Reset), getString(R.string.AreYouSure), getString(R.string.Reset), true, () -> {
                if (chat.editingMessageObject != null) chat.getChatActivityEnterView().setFieldText(RichText.show(chat.editingMessageObject.messageOwner));
            }));
            row.setTag(LinkTools.class);
            bar.addView(row);
        }
        row.setVisibility(editing ? View.VISIBLE : View.GONE);
        if (!editing) return;
        ((FrameLayout.LayoutParams) bar.getReplyView().getLayoutParams()).rightMargin += dp(3 * WIDTH);
        for (ChatActivityEnterTopView.EditViewButton button : bar.getEditView().getButtons()) button.setOnlyIconMode(true);
    }
}
