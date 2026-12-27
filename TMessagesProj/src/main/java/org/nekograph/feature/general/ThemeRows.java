package org.nekograph.feature.general;

import android.util.SparseIntArray;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** What the pages of a pro theme color: page, group and row, and the keys of Telegram that belong to a row. */
final class ThemeRows {

    /** One color. */
    static final class Row {
        final int name;
        /** without the choice of how much shines through */
        final boolean solid;
        private final int[] keys;
        /** The same place while it is touched or chosen, its shadow, what is written on it, and what would cover it. */
        private int[] touched = {}, shadows = {}, texts = {}, covers = {};

        private Row(int name, boolean solid, int... keys) {
            this.name = name;
            this.solid = solid;
            this.keys = keys;
        }

        private Row touched(int... keys) {
            touched = keys;
            return this;
        }

        private Row shadows(int... keys) {
            shadows = keys;
            return this;
        }

        private Row texts(int... keys) {
            texts = keys;
            return this;
        }

        private Row covers(int... keys) {
            covers = keys;
            return this;
        }

        /** The one whose color the row shows. */
        int key() {
            return keys[0];
        }

        void paint(SparseIntArray colors, int color) {
            ThemeTint.paint(colors, color, keys);
            ThemeTint.paint(colors, ThemeTint.darker(color, 0.15f), touched);
            ThemeTint.paint(colors, ThemeTint.darker(color, 0.6f), shadows);
            ThemeTint.paint(colors, ThemeTint.over(color), texts);
            ThemeTint.paint(colors, 0, covers);
        }

        void clear(SparseIntArray colors) {
            for (int[] some : new int[][]{keys, touched, shadows, texts, covers}) for (int key : some) colors.delete(key);
        }
    }

    static final class Group {
        final int name;
        final List<Row> rows;

        private Group(int name, Row... rows) {
            this.name = name;
            this.rows = Arrays.asList(rows);
        }
    }

    static final class Page {
        final int name, icon;
        final Group[] groups;

        private Page(int name, int icon, Group... groups) {
            this.name = name;
            this.icon = icon;
            this.groups = groups;
        }

        List<Row> rows() {
            final List<Row> all = new ArrayList<>();
            for (Group group : groups) all.addAll(group.rows);
            return all;
        }
    }

    // where Telegram has one color for a place on all pages, their rows set the same keys
    private static final int[] SURFACE = {Theme.key_windowBackgroundWhite}, DIVIDER = {Theme.key_divider};
    private static final int[] TITLES = {Theme.key_windowBackgroundWhiteBlackText}, ICONS = {Theme.key_windowBackgroundWhiteGrayIcon};
    private static final int[] NOTES = {
            Theme.key_windowBackgroundWhiteGrayText, Theme.key_windowBackgroundWhiteGrayText2, Theme.key_windowBackgroundWhiteGrayText3, Theme.key_windowBackgroundWhiteGrayText4,
            Theme.key_windowBackgroundWhiteGrayText5, Theme.key_windowBackgroundWhiteGrayText6, Theme.key_windowBackgroundWhiteGrayText7, Theme.key_windowBackgroundWhiteGrayText8,
            Theme.key_windowBackgroundWhiteHintText, Theme.key_emptyListPlaceholder};
    private static final int[] ONLINE = {Theme.key_telegram_color_text, Theme.key_windowBackgroundWhiteBlueText, Theme.key_windowBackgroundWhiteBlueText3};
    /** A header has the color of its page. Only the few pages with an old one take the other keys. */
    private static final int[] BACK = {Theme.key_windowBackgroundGray, Theme.key_actionBarDefault, Theme.key_avatar_backgroundActionBarBlue, Theme.key_actionBarActionModeDefault};
    private static final int[] BAR_ICONS = {Theme.key_actionBarDefaultIcon, Theme.key_actionBarDefaultArchivedIcon, Theme.key_actionBarActionModeDefaultIcon, Theme.key_avatar_actionBarIconBlue};
    private static final int[] BAR_TITLE = {Theme.key_actionBarDefaultTitle, Theme.key_actionBarDefaultArchivedTitle};
    private static final int[] BAR_STATUS = {Theme.key_actionBarDefaultSubtitle, Theme.key_avatar_subtitleInProfileBlue};
    private static final int[] BAR_ONLINE = {Theme.key_chat_status, Theme.key_profile_status};

    /** The main color, from which others are made. It has no key of its own. */
    static final Row THEME = solid(R.string.NekoThemeColor);

    static final Page GENERAL = new Page(R.string.NekoTp, 0, new Group(R.string.NekoSectionGeneral,
            THEME,
            solid(R.string.NekoTpDialog, Theme.key_dialogButton, Theme.key_dialogTextBlue, Theme.key_dialogTextBlue2, Theme.key_dialogTextBlue4, Theme.key_dialogTextLink,
                    Theme.key_dialogRadioBackgroundChecked, Theme.key_dialogInputFieldActivated, Theme.key_dialogRoundCheckBox)));

    static final List<Page> SCREENS = Collections.unmodifiableList(Arrays.asList(
            new Page(R.string.NekoTpMain, R.drawable.msg_viewchats,
                    new Group(R.string.NekoGroupHeader,
                            solid(R.string.NekoTpHeader, Theme.key_glass_targetMainTopPanel),
                            row(R.string.NekoTpHeaderTitle, Theme.key_telegram_color_dialogsLogo),
                            row(R.string.NekoTpHeaderIcons, BAR_ICONS),
                            solid(R.string.NekoTpTabs, Theme.key_glass_targetMainTabs),
                            row(R.string.NekoTpTab, Theme.key_glass_tabSelected, Theme.key_glass_tabSelectedText, Theme.key_actionBarTabActiveText, Theme.key_actionBarTabLine),
                            row(R.string.NekoTpTabOther, Theme.key_glass_tabUnselected, Theme.key_actionBarTabUnactiveText),
                            row(R.string.NekoTpTabCount, Theme.key_chats_tabUnreadActiveBackground),
                            row(R.string.NekoTpTabSilent, Theme.key_chats_tabUnreadUnactiveBackground)),
                    new Group(R.string.NekoTpChats,
                            solid(R.string.NekoTpRow, SURFACE),
                            row(R.string.NekoTpPinned, Theme.key_chats_pinnedOverlay),
                            row(R.string.NekoTpDivider, DIVIDER),
                            row(R.string.NekoTpName, Theme.key_chats_name, Theme.key_chats_secretName, Theme.key_chats_nameArchived),
                            row(R.string.NekoTpPin, Theme.key_chats_pinnedIcon),
                            row(R.string.NekoTpMute, Theme.key_chats_muteIcon),
                            row(R.string.NekoTpTicks, Theme.key_chats_sentReadCheck, Theme.key_chats_sentCheck, Theme.key_chats_sentClock),
                            row(R.string.NekoTpMessage, Theme.key_chats_message, Theme.key_chats_message_threeLines, Theme.key_chats_messageArchived),
                            row(R.string.NekoTpMember, Theme.key_chats_nameMessage, Theme.key_chats_nameMessage_threeLines, Theme.key_chats_nameMessageArchived, Theme.key_chats_nameMessageArchived_threeLines),
                            row(R.string.NekoTpMedia, Theme.key_chats_attachMessage),
                            row(R.string.NekoTpTyping, Theme.key_chats_actionMessage),
                            row(R.string.NekoTpTime, Theme.key_chats_date, Theme.key_chats_date_bold),
                            row(R.string.NekoTpCount, Theme.key_chats_unreadCounterText),
                            row(R.string.NekoTpCountBack, Theme.key_chats_unreadCounter),
                            row(R.string.NekoTpCountSilent, Theme.key_chats_unreadCounterMuted),
                            row(R.string.NekoTpPencil, Theme.key_chats_actionIcon),
                            row(R.string.NekoTpFloating, Theme.key_featuredStickers_addButton, Theme.key_chats_actionBackground)
                                    .touched(Theme.key_featuredStickers_addButtonPressed, Theme.key_chats_actionPressedBackground).texts(Theme.key_featuredStickers_buttonText))),
            new Page(R.string.NekoTpChat, R.drawable.msg_discussion,
                    new Group(R.string.NekoGroupHeader,
                            solid(R.string.NekoTpHeader, Theme.key_chat_topPanelBackground),
                            row(R.string.NekoTpHeaderIcons, BAR_ICONS),
                            row(R.string.NekoTpName, BAR_TITLE),
                            row(R.string.NekoTpStatus, BAR_STATUS),
                            row(R.string.NekoTpOnline, BAR_ONLINE)),
                    new Group(R.string.NekoTpChatList,
                            row(R.string.NekoTpRightText, Theme.key_chat_messageTextOut, Theme.key_chat_outFileNameText, Theme.key_chat_outFileInfoText, Theme.key_chat_outFileInfoSelectedText,
                                    Theme.key_chat_outAudioTitleText, Theme.key_chat_outAudioPerformerText, Theme.key_chat_outReplyMessageText),
                            row(R.string.NekoTpRightLink, Theme.key_chat_messageLinkOut, Theme.key_chat_outPreviewLine, Theme.key_chat_outSiteNameText, Theme.key_chat_outPreviewInstantText, Theme.key_chat_outInstant),
                            row(R.string.NekoTpLeftText, Theme.key_chat_messageTextIn, Theme.key_chat_inFileNameText, Theme.key_chat_inFileInfoText, Theme.key_chat_inFileInfoSelectedText,
                                    Theme.key_chat_inAudioTitleText, Theme.key_chat_inAudioPerformerText, Theme.key_chat_inReplyMessageText),
                            row(R.string.NekoTpLeftLink, Theme.key_chat_messageLinkIn, Theme.key_chat_inPreviewLine, Theme.key_chat_inSiteNameText, Theme.key_chat_inPreviewInstantText, Theme.key_chat_inInstant),
                            row(R.string.NekoTpSelected, Theme.key_chat_selectedBackground, Theme.key_chat_textSelectBackground, Theme.key_chat_linkSelectBackground),
                            row(R.string.NekoTpRightTime, Theme.key_chat_outTimeText, Theme.key_chat_outTimeSelectedText, Theme.key_chat_outViews, Theme.key_chat_outViewsSelected,
                                    Theme.key_chat_outMenu, Theme.key_chat_outMenuSelected, Theme.key_chat_outAudioDurationText, Theme.key_chat_outAudioDurationSelectedText),
                            row(R.string.NekoTpLeftTime, Theme.key_chat_inTimeText, Theme.key_chat_inTimeSelectedText, Theme.key_chat_inViews, Theme.key_chat_inViewsSelected,
                                    Theme.key_chat_inMenu, Theme.key_chat_inMenuSelected, Theme.key_chat_inAudioDurationText, Theme.key_chat_inAudioDurationSelectedText),
                            row(R.string.NekoTpTicks, Theme.key_chat_outSentCheckRead, Theme.key_chat_outSentCheckReadSelected, Theme.key_chat_outSentCheck, Theme.key_chat_outSentCheckSelected,
                                    Theme.key_chat_outSentClock, Theme.key_chat_outSentClockSelected),
                            row(R.string.NekoTpDate, Theme.key_chat_serviceText, Theme.key_chat_serviceLink, Theme.key_chat_serviceIcon, Theme.key_chat_unreadMessagesStartText, Theme.key_chat_unreadMessagesStartArrowIcon),
                            row(R.string.NekoTpRightBubble, Theme.key_chat_outBubble).touched(Theme.key_chat_outBubbleSelected).shadows(Theme.key_chat_outBubbleShadow)
                                    .covers(Theme.key_chat_outBubbleGradient1, Theme.key_chat_outBubbleGradient2, Theme.key_chat_outBubbleGradient3, Theme.key_chat_outBubbleGradientAnimated),
                            row(R.string.NekoTpLeftBubble, Theme.key_chat_inBubble).touched(Theme.key_chat_inBubbleSelected).shadows(Theme.key_chat_inBubbleShadow),
                            row(R.string.NekoTpDateBubble, Theme.key_chat_serviceBackground, Theme.key_chat_unreadMessagesStartBackground).touched(Theme.key_chat_serviceBackgroundSelected),
                            row(R.string.NekoTpMember, Theme.keys_avatar_nameInMessage),
                            row(R.string.NekoTpRightForward, Theme.key_chat_outForwardedNameText, Theme.key_chat_outViaBotNameText, Theme.key_chat_outReplyNameText, Theme.key_chat_outReplyLine, Theme.key_chat_outReplyLine2,
                                    Theme.key_chat_outReplyMediaMessageText),
                            row(R.string.NekoTpLeftForward, Theme.key_chat_inForwardedNameText, Theme.key_chat_inViaBotNameText, Theme.key_chat_inReplyNameText, Theme.key_chat_inReplyLine, Theme.key_chat_inReplyMediaMessageText),
                            row(R.string.NekoTpSend, Theme.key_chat_messagePanelSend),
                            row(R.string.NekoTpInput, Theme.key_chat_messagePanelText, Theme.key_glass_defaultText),
                            solid(R.string.NekoTpInputBack, Theme.key_chat_messagePanelBackground),
                            row(R.string.NekoTpInputIcons, Theme.key_glass_defaultIcon, Theme.key_chat_messagePanelIcons, Theme.key_chat_messagePanelVoiceDelete, Theme.key_chat_searchPanelIcons, Theme.key_chat_searchPanelText),
                            solid(R.string.NekoTpEmojiBack, Theme.key_chat_emojiPanelBackground),
                            row(R.string.NekoTpEmojiIcons, Theme.key_chat_emojiPanelIcon, Theme.key_chat_emojiPanelBackspace, Theme.key_chat_emojiPanelEmptyText, Theme.key_chat_emojiPanelStickerSetName, Theme.key_chat_emojiPanelStickerSetNameIcon),
                            row(R.string.NekoTpEmojiTab, Theme.key_chat_emojiPanelIconSelected))),
            new Page(R.string.NekoTpContacts, R.drawable.msg_contacts,
                    new Group(R.string.NekoTpPeople,
                            solid(R.string.NekoTpRow, SURFACE),
                            row(R.string.NekoTpIcons, ICONS),
                            row(R.string.NekoTpName, TITLES),
                            row(R.string.NekoTpStatus, NOTES),
                            row(R.string.NekoTpOnline, ONLINE))),
            // the drawer of Telegraph is the three-dot menu here
            new Page(R.string.NekoTpMenus, R.drawable.msg_list,
                    new Group(R.string.NekoTpOptions,
                            solid(R.string.NekoTpList, Theme.key_actionBarDefaultSubmenuBackground),
                            row(R.string.NekoTpListDivider, Theme.key_actionBarDefaultSubmenuSeparator),
                            row(R.string.NekoTpOptionIcon, Theme.key_actionBarDefaultSubmenuItemIcon),
                            row(R.string.NekoTpOption, Theme.key_actionBarDefaultSubmenuItem))),
            new Page(R.string.NekoTpProfile, R.drawable.msg_openprofile,
                    new Group(R.string.NekoGroupHeader,
                            solid(R.string.NekoTpHeader, BACK),
                            row(R.string.NekoTpHeaderIcons, BAR_ICONS),
                            row(R.string.NekoTpName, Theme.key_profile_title),
                            row(R.string.NekoTpStatus, BAR_STATUS),
                            row(R.string.NekoTpOnline, BAR_ONLINE)),
                    new Group(R.string.NekoTpOptions,
                            solid(R.string.NekoTpRow, SURFACE),
                            row(R.string.NekoTpTitle, TITLES),
                            row(R.string.NekoTpNote, NOTES),
                            row(R.string.NekoTpOnline, ONLINE),
                            row(R.string.NekoTpIcons, ICONS),
                            row(R.string.NekoTpCreator, Theme.key_chat_tagCreator, Theme.key_profile_creatorIcon),
                            row(R.string.NekoTpAdmin, Theme.key_chat_tagAdmin))),
            new Page(R.string.NekoTpSettings, R.drawable.msg_settings,
                    new Group(R.string.NekoTpOptions,
                            solid(R.string.NekoTpBack, BACK),
                            solid(R.string.NekoTpRow, SURFACE),
                            row(R.string.NekoTpShadow, Theme.key_windowBackgroundGrayShadow, Theme.key_switchTrack, Theme.key_radioBackground),
                            row(R.string.NekoTpSection, Theme.key_windowBackgroundWhiteBlueHeader, Theme.key_windowBackgroundWhiteValueText, Theme.key_windowBackgroundWhiteBlueText2, Theme.key_windowBackgroundWhiteBlueText4,
                                    Theme.key_windowBackgroundWhiteInputFieldActivated, Theme.key_sharedMedia_startStopLoadIcon, Theme.key_featuredStickers_addedIcon,
                                    Theme.key_switchTrackChecked, Theme.key_radioBackgroundChecked, Theme.key_windowBackgroundChecked),
                            row(R.string.NekoTpTitle, TITLES),
                            row(R.string.NekoTpNote, NOTES),
                            row(R.string.NekoTpIcons, ICONS),
                            row(R.string.NekoTpDivider, DIVIDER)))));

    private ThemeRows() {
    }

    private static Row row(int name, int... keys) {
        return new Row(name, false, keys);
    }

    private static Row solid(int name, int... keys) {
        return new Row(name, true, keys);
    }
}
