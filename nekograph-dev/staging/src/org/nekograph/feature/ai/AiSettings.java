package org.nekograph.feature.ai;

import static org.telegram.messenger.LocaleController.getString;

import android.text.InputType;

import org.nekograph.core.Setting;
import org.nekograph.core.SettingsRegistry;
import org.nekograph.design.Ask;
import org.nekograph.design.Choices;
import org.nekograph.design.TextPrompt;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;

/** What the owner chooses for the AI. Without a key all of it is off. */
public final class AiSettings {

    public static final String SECTION = "ai_tools";

    private static final int LANGUAGE_OF_TEXT = 0, LANGUAGE_OF_APP = 1, LANGUAGE_CHOSEN = 2;
    private static final String[] MODELS = {"claude-opus-5-6", "claude-sonnet-5-6", "claude-haiku-5-5"};
    private static final int[] MODEL_NAMES = {R.string.NekoAiOpus, R.string.NekoAiSonnet, R.string.NekoAiHaiku};

    /** The text of this setting stays empty, so no backup can have the key. */
    public static final Setting key = Setting.text("ai_key", R.string.NekoAiKey, "").named(v -> ClaudeKey.shown()).page(AiSettings::askKey).keywords("claude anthropic api token");

    public static final Setting check = Setting.action("ai_check", R.string.NekoAiCheck, AiSettings::check).when(ClaudeKey::isSet);

    public static final Setting model = Setting.pick("ai_model", R.string.NekoAiModel, 0, R.string.NekoAiOpusPrice, R.string.NekoAiSonnetPrice, R.string.NekoAiHaikuPrice)
            .keywords("claude opus sonnet haiku price");

    public static final Setting language = Setting.pick("ai_language", R.string.NekoAiLanguage, LANGUAGE_OF_TEXT, R.string.NekoAiLanguageText, R.string.NekoAiLanguageApp, R.string.NekoAiLanguageChosen);

    public static final Setting languageName = Setting.text("ai_language_name", R.string.NekoAiLanguageName, "English").when(() -> language.get() == LANGUAGE_CHOSEN);

    public static final Setting official = Setting.toggle("ai_official", R.string.NekoAiOfficial, true).info(R.string.NekoAiOfficialInfo).when(ClaudeKey::isSet).keywords("summary editor premium");

    public static final Setting sendMenu = Setting.toggle("ai_send_menu", R.string.NekoAiSendMenu, true);

    public static final Setting sent = Setting.open("ai_sent", R.string.NekoAiSent, f -> Browser.openUrl(f.getParentActivity(), "https://platform.claude.com/docs/en/manage-claude/api-and-data-retention")).info(R.string.NekoAiSentInfo).keywords("privacy data");

    public static final Setting chats = Setting.open("ai_chats", R.string.NekoAiChat, AiChatPage::open).icon(R.drawable.neko_ai_tools).keywords("bot assistant claude");

    public static final Setting deleteChats = Setting.action("ai_delete_chats", R.string.NekoAiDeleteChats, f ->
            Ask.confirm(f, getString(R.string.NekoAiDeleteChats), getString(R.string.NekoAiDeleteChatsAsk), getString(R.string.Delete), true, AiChats::deleteAll));

    private AiSettings() {
    }

    static String model() {
        return MODELS[model.get()];
    }

    static String modelName() {
        return getString(MODEL_NAMES[model.get()]);
    }

    static void pickModel(BaseFragment page, Runnable done) {
        final CharSequence[] names = new CharSequence[model.options.length];
        for (int i = 0; i < names.length; i++) names[i] = getString(model.options[i]);
        Ask.pick(page, getString(R.string.NekoAiModel), names, model.get(), i -> {
            model.set(i);
            done.run();
        });
    }

    /** A sentence for the model; source is the language to keep if nothing else is chosen. */
    static String languageRule(String source) {
        switch (language.get()) {
            case LANGUAGE_OF_APP:
                return "Answer in " + LocaleController.getInstance().getCurrentLocaleInfo().nameEnglish + ".";
            case LANGUAGE_CHOSEN:
                return "Answer in this language: " + languageName.getText(UserConfig.selectedAccount) + ".";
            default:
                return "Answer in the language of " + source + ".";
        }
    }

    /** false: there is no key, and the page to type one is open now. */
    static boolean ready(BaseFragment page) {
        if (ClaudeKey.isSet()) return true;
        NekoSettingsActivity.open(page, SettingsRegistry.section(SECTION));
        return false;
    }

    private static void askKey(BaseFragment page) {
        if (!ClaudeKey.isSet()) {
            typeKey(page);
            return;
        }
        new Choices().add(R.drawable.msg_edit, getString(R.string.NekoAiKeyReplace), () -> typeKey(page))
                .add(R.drawable.msg_delete, getString(R.string.NekoAiKeyRemove), () -> {
                    ClaudeKey.remove();
                    refresh(page);
                }).red().sheet(page);
    }

    private static void typeKey(BaseFragment page) {
        TextPrompt.show(page, getString(R.string.NekoAiKey), "", R.string.Save, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD, text -> {
            if (!ClaudeKey.looksRight(text)) return false;
            if (ClaudeKey.set(text)) {
                refresh(page);
                check(page);
            } else {
                BulletinFactory.of(page).createErrorBulletin(getString(R.string.NekoAiKeyNotSaved)).show();
            }
            return true;
        }, R.string.NekoAiKeyGet, () -> Browser.openUrl(page.getParentActivity(), "https://platform.claude.com/settings/keys"));
    }

    private static void refresh(BaseFragment page) {
        if (page instanceof NekoSettingsActivity) ((NekoSettingsActivity) page).applied(key);
    }

    private static void check(BaseFragment page) {
        Claude.check(error -> {
            if (page.getParentActivity() == null) return;
            if (error == null) BulletinFactory.of(page).createSimpleBulletin(R.raw.contact_check, getString(R.string.NekoAiKeyWorks)).show();
            else BulletinFactory.of(page).createErrorBulletin(error).show();
        });
    }
}
