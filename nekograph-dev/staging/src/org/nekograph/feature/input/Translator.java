package org.nekograph.feature.input;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.text.Editable;
import android.text.SpannableStringBuilder;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.nekograph.core.Setting;
import org.nekograph.design.Notes;
import org.nekograph.design.Pages;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.Emoji;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.INavigationLayout;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.ChatActivityEnterView;
import org.telegram.ui.Components.EditTextCaption;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.TranslateAlert2;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.Stories.recorder.ButtonWithCounterView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Telegram's translation sheet with a copy button, also for the text that is being written. */
public final class Translator {

    public static final Setting google = Setting.toggle("translate_google", R.string.NekoTranslateGoogle, false).info(R.string.NekoTranslateGoogleInfo).keywords("translator language privacy");

    /** Accounts whose chats the server did not want to translate since the start of the app. */
    private static final Set<Integer> REFUSED = ConcurrentHashMap.newKeySet();
    private static final String[] REFUSALS = {"PREMIUM", "DISABLED", "QUOTA", "FLOOD"};

    public static final Setting chats = Setting.toggle("translate_chats", R.string.NekoTranslateChats, false).info(R.string.NekoTranslateChatsInfo).keywords("translator language premium bar").onChange(() -> {
        REFUSED.clear();
        Pages.rebuild();
    });

    private static final String LANGUAGE = "translate_to_language_input";

    private Translator() {
    }

    /** The server can tell the app to ask Google; "enabled" asks the server itself. */
    public static String route(String wanted) {
        return google.on() || "disabled".equals(wanted) ? wanted : "enabled";
    }

    /** The last gate before a text goes to Google. */
    public static boolean refuses(Utilities.Callback2<String, Boolean> done) {
        if (google.on()) return false;
        AndroidUtilities.runOnUIThread(() -> done.run(null, false));
        return true;
    }

    /** Whether whole chats can be translated: Telegram has its bar for Premium only. */
    public static boolean whole(int account) {
        return UserConfig.getInstance(account).isPremium() || chats.on() && !REFUSED.contains(account);
    }

    /** When the server does not want to translate chats without Premium, the bar goes and a note says why. */
    public static boolean refused(int account, long dialog, TLRPC.TL_error error) {
        if (error == null || error.text == null || UserConfig.getInstance(account).isPremium() || !whole(account)) return false;
        final MessagesController messages = MessagesController.getInstance(account);
        final TLGen_Chat chat = messages.getChat(-dialog);
        if (chat != null && chat.autotranslation || google.on() && "TRANSLATIONS_DISABLED_ALT".equalsIgnoreCase(error.text)) return false;
        if (Arrays.stream(REFUSALS).noneMatch(error.text::contains)) return false;
        messages.getTranslateController().toggleTranslatingDialog(dialog, false);
        REFUSED.add(account);
        NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.dialogTranslate, dialog, false);
        Notes.HERE.bad(formatString(R.string.NekoTranslateRefused, error.text));
        return true;
    }

    public static void buttons(TranslateAlert2 sheet, FrameLayout bar, TextView close, TextView result) {
        final ViewGroup.LayoutParams place = close.getLayoutParams();
        final LinearLayout row = new LinearLayout(bar.getContext());
        final ButtonWithCounterView copy = new ButtonWithCounterView(bar.getContext(), false, null).setRound();
        copy.setText(getString(R.string.Copy), false);
        copy.setVisibility(View.GONE);
        copy.setOnClickListener(v -> {
            if (AndroidUtilities.addToClipboard(result.getText())) BulletinFactory.of((FrameLayout) bar.getParent(), null).createCopyBulletin(getString(R.string.TextCopied)).show();
        });
        // a protected text cannot be selected, and a page has no plain text
        result.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> copy.post(() -> copy.setVisibility(result.length() > 0 && result.isTextSelectable() ? View.VISIBLE : View.GONE)));
        bar.removeView(close);
        row.addView(copy, LayoutHelper.createLinear(0, 48, 1f, 0, 0, 8, 0));
        row.addView(close, LayoutHelper.createLinear(0, 48, 1f, 0, 0, 0, 0));
        bar.addView(row, place);
        if (!(sheet instanceof Typed)) return;
        close.setText(getString(R.string.Replace));
        close.setOnClickListener(v -> ((Typed) sheet).replace(result.getText()));
    }

    /** What is written goes into another language than what is read. */
    public static boolean remembers(TranslateAlert2 sheet, String language) {
        if (!(sheet instanceof Typed)) return false;
        MessagesController.getGlobalMainSettings().edit().putString(LANGUAGE, language).apply();
        return true;
    }

    public static void item(ItemOptions options, ChatActivityEnterView field) {
        final ChatActivity chat = field.getParentFragment();
        if (field.getFieldText() == null || !allows(chat == null ? null : chat.getCurrentEncryptedChat())) return;
        options.add(R.drawable.msg_translate, getString(R.string.TranslateMessage), () -> {
            SendPreview.close(field);
            translate(field.getEditField(), 0, field.getEditField().length());
        });
    }

    /** What is written in a secret chat is not shown to the server. */
    private static boolean allows(TLRPC.EncryptedChat secret) {
        return secret == null && !isSecretOpen() && MessagesController.getInstance(UserConfig.selectedAccount).isTranslationsManualEnabled();
    }

    /** The field for the caption of a picture does not know its chat: that is the nearest one below it. */
    public static boolean isSecretOpen() {
        final BaseFragment page = LaunchActivity.getSafeLastFragment();
        // a tablet has its chats in a second column
        return page != null && isSecret(page.getParentLayout()) || LaunchActivity.instance != null && isSecret(LaunchActivity.instance.rightActionBarLayout);
    }

    private static boolean isSecret(INavigationLayout window) {
        final List<BaseFragment> pages = window == null ? new ArrayList<>() : window.getFragmentStack();
        for (int i = pages.size() - 1; i >= 0; i--) if (pages.get(i) instanceof ChatActivity) return ((ChatActivity) pages.get(i)).getCurrentEncryptedChat() != null;
        return false;
    }

    /** The first entry of the menu of marked text, in every field. */
    public static int mark(Menu menu, TLRPC.EncryptedChat secret, int order) {
        if (!allows(secret)) return order;
        menu.add(R.id.menu_groupbolditalic, R.id.menu_translate, order, getString(R.string.TranslateMessage));
        return order + 1;
    }

    /** Opens the sheet for a part of what is written; the space around it stays as it is. */
    public static boolean translate(EditTextCaption field, int from, int to) {
        final Editable all = field.getText();
        while (from < to && Character.isWhitespace(all.charAt(from))) from++;
        while (from < to && Character.isWhitespace(all.charAt(to - 1))) to--;
        if (from >= to) return true;
        final CharSequence[] text = {new SpannableStringBuilder(all, from, to)};
        final ArrayList<TLRPC.MessageEntity> entities = MediaDataController.getInstance(UserConfig.selectedAccount).getEntities(text, true);
        new Typed(field, from, to, text[0], entities).show();
        return true;
    }

    private static final class Typed extends TranslateAlert2 {

        private final EditTextCaption field;
        private final int from, to;

        Typed(EditTextCaption field, int from, int to, CharSequence text, ArrayList<TLRPC.MessageEntity> entities) {
            super(field.getContext(), "und", MessagesController.getGlobalMainSettings().getString(LANGUAGE, getToLanguage()), text, entities, null);
            this.field = field;
            this.from = from;
            this.to = to;
        }

        void replace(CharSequence text) {
            if (text.length() == 0 || to > field.length()) return;
            field.getText().replace(from, to, Emoji.replaceEmoji(new SpannableStringBuilder(text), field.getPaint().getFontMetricsInt(), false));
            field.invalidateQuotes(true);
            field.setSelection(Math.min(from + text.length(), field.length()));
            dismiss();
        }
    }
}
