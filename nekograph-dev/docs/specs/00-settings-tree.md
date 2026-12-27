# 00 Telegraph Settings tree

Sources: decompiled org/telegram/ui/TelegraphSettings*Activity, TSettings*, ft1 (Drafts), iw1 (Quick Links), their adapter classes (tu1, tv1, lv1, dv1, pv1, hv1, xv1, lw1, wv1, qw1, nw1, mv1/nv1, gv1, jw1, vv1, av1, xu1, lu1, cu1, rt1), prefs loader messenger/w40, search index md0, icon editor nk0.
Row line format: **Title** (StringName) | control | `pref key`=default | options / effect. Controls: SW switch, PICK single-choice dialog, MULTI checkbox dialog, NUM number/size picker dialog, OPEN opens a screen, ACT action, INFO text.
Picker option order is the order strings are referenced; that the stored int equals the list index is INFERRED (verify per feature). Prefs file is `telegraph` (w40 writes to SharedPreferences "telegraph") unless noted. "~" marks an effect described from the string/key only.


## 0. Entry: Telegraph Settings row in normal Settings

- Row in the main Settings page (class oq1, around line 430): item id 100, green gradient icon cell, drawable `settings_setting`, title TelegraphSettings ("Telegraph Settings"). Position: in its own card AFTER the Premium/Stars/business block (a spacer follows that block) and it is the first row of the group: Telegraph Settings (100), Delete Account (101, settings_delete_account), About page (102, settings_info). A "new" badge is added to a nearby row (id 25) for 28 days after a fixed timestamp.
- Other ways in: deep links `tg://settings/graph`, `tg://settings/graph/search?query=X`, `tg://settings/graph/<itemId>` (parser wo0 ~603; ids listed in section 8); side/menu handlers in ld0, qz, zt0 also open it.

## 1. Telegraph Settings root (TelegraphSettingsActivity; adapter tu1)

Action bar: back, title "Telegraph Settings", search icon `outline_header_search` (hint SearchInTelegraphSettings), three-dot `ic_ab_other` with: 1) Backup/Restore (`ic_backup_restore`, BackupRestore), 2) Reset telegraph settings (`ic_reset`, ResetTelegraph). No section headers above the first group.
- **General** (GeneralSection) | OPEN screen 2 | icon `msg_settings`
- **Chats List (Main Page)** (DialogsSection) | OPEN screen 3 | icon `menu_chats_list`
- **Chat** (ChatSection) | OPEN screen 4 | icon `msg_chat`
- **Forward** (ForwardSection) | OPEN screen 5 | icon `menu_forward`
- **Contacts** (ContactsSection) | OPEN screen 6 | icon `msg_contacts`
- **Quick Links** (QuickLinksSection) | OPEN screen 7 (iw1) | icon `msg_link`
- **Storage & Media** (StorageSection) | OPEN screen 8 | icon `msg2_data`
- **Draft Texts** (DraftsSection) | OPEN screen 9 (ft1) | icon `menu_draft`
- **Notification** (NotificationSection) | OPEN screen 10 | icon `msg_notifications`
- **Toast Notifications** (ToastNotificationSection) | OPEN screen 11 | icon `menu_toast_notifications`
- **Timeline & Hashtags+** (TimeLineSection) | OPEN screen 12 | icon `msg_timeline`
- **Favorite Messages** (FavoriteMessagesSection) | OPEN screen 13 | icon `msg_favorite_messages`
- **Contact Changes** (ContactChangesSection) | OPEN screen 14 | icon `msg_contacts_changes`
- **Special Contacts** (SpecialContactSection) | OPEN screen 15 | icon `msg_special_contact`
- **Multi Account** (MultiAccountSection) | OPEN screen 16 | icon `menu_accounts`
- **Auto Answer** (AutoAnswerSection) | OPEN screen 17 | icon `menu_auto_answer`
(divider)
### header: Privacy (PrivacySection)
- **Passcode or Pattern Lock** (GraphPasscode) | OPEN official PasscodeActivity (Telegraph variant) | icon `msg_secret`
- **Lock Chats** (LockChatsSection) | OPEN screen 18 | icon `menu_locked_chats`
- **Hidden Section** (HiddenSection) | OPEN screen 19 | icon `menu_hidden`
- **Hidden Accounts** (HiddenAccounts) | OPEN screen 20 | icon `menu_hidden_account`
- **Advertise Blocker** (AdBlocker) | SW + OPEN screen 21 | `ad_blocker_enable`=true | Two-part row: tapping the switch area (76dp) toggles, rest opens screen 21
- **Disable secret chat requests** (DisableSecretChatRequests) | SW | `privacy_disable_secret`=false | If you enable this option, others won't be able to engage in secret chats with you.
(divider) + footer text cell showing the string Developer (no control). Profile section screen (screen 22) has a route (row id 500 in the click map) but no visible row in the root; it is reached by search/deep link and from the profile page. ~
Row order note: the assigned row indexes are general, dialogs, chat, forward, contacts, quick links, storage, drafts, notification, toast, timeline, favourite messages, contact changes, special contact, multi account, auto answer, divider, privacy header, lock, lock chats, hidden, hidden accounts, ad blocker, secret requests, divider, info (TelegraphSettingsActivity 735-761).
Long-press on a root row: bottom sheet with CopyLink (copies tg://settings/graph/<id>, then toast LinkCopied); some rows additionally offer Reset (`ic_reset`, red). Which root rows offer Reset is UNKNOWN (decompiler mangled the branch, lines 378-470).
Common to every sub-screen: action bar back, title "Telegraph Settings", a reset icon `ic_reset` (ResetTelegraphSection, confirm ResetTelegraphSectionAlert) that resets only that screen; long-press on a setting row: sheet CopyLink / Reset (that one setting) (class mt1).
In-screen search: typing filters a flat list built from the index md0 (title, breadcrumb of section, icon); empty query shows recent searches (SettingsRecent / SettingsNoRecent) with a ClearSearch confirm button.
Backup/Restore menu (jn): BackupPublicSettings (ic_backup), BackupUserSettings (ic_backup), RestorePublicSettings (ic_restore), RestoreUserSettings (ic_restore). Each opens a checklist sheet headed Backup / RestoreSettings with footer RestoreInfo when restoring. Public items: Telegraph Public Settings, Quick Links, Categories (Only Name), Download Manager Queues Name, Favorite Emojis, Draft Texts, Icons & Items. User (per account) items: Special Contacts, Contact Changes, Chat settings (Favorite, Hidden, Locked, ...), Categories Chats, Download Manager Queues Messages, Favorite Messages, Telegram Settings, Folders, Hashtags, plus ContactTracker. Restore from a file asks RestoreAlert first; applying may show RestartApp.
Full reset (ResetTelegraph, confirm ResetTelegraphAlert) clears public + user prefs and the icon tables main_page_icons2, dialog_options, chat_page_icons_1/2, message_options, message_multi_options, shared_media_items, direct_operation_icons(_out), folder_options (TelegraphSettingsActivity.w ~505).

## 2. General (TelegraphSettingsGeneralActivity)

### header: Font (Font)
- **Normal font** (Font1) | OPEN font chooser (wc0) | `appearance_font_normal`="asset://fonts/custom/iran-sans-l.ttf" | ~ font used for that text style; value CREATE = derived from normal
- **Bold font** (Font2) | OPEN font chooser (wc0) | `appearance_font_bold`="CREATE" | ~ font used for that text style; value CREATE = derived from normal
- **Italic font** (Font3) | OPEN font chooser (wc0) | `appearance_font_italic`="CREATE" | ~ font used for that text style; value CREATE = derived from normal
- **Mono font** (Font4) | OPEN font chooser (wc0) | `appearance_font_mono`="asset://fonts/custom/iran-sans-l.ttf" | ~ font used for that text style; value CREATE = derived from normal
- A painting font (string Font5, key `appearance_font_painting`=DEF) is in the search index; its row (fontPaintingRow) is declared but not assigned here.
(divider)
### header: Screen layout (ScreenLayout)
- **Screen layout** (ScreenLayout) | visual selector (cards) | `appearance_screen_layout`=0 | ~ app layout style; option names UNKNOWN (custom selector cell)
### header: App Icon (AppIcon)
- **App Icon** (AppIcon) | horizontal icon selector | ~ launcher icon; variant list UNKNOWN (selector cell)
### header: Notification icon (IconNotification)
- **Notification icon** (IconNotification) | icon selector | `icon_notification`=0 | ~ status-bar notification icon
### header: Boost Download Speed (BoostDownloadSpeed)
- **Boost Download Speed** (BoostDownloadSpeed) | segmented/slider selector | `boost_download_speed`=0 | options: Off / Fast / Ultra | ~ parallel download speed; info text BoostDownloadSpeedUltraInfo
- **Boost Upload Speed** (BoostUploadSpeed) | SW | `boost_upload_speed`=false | ~ faster uploads
### header: Settings (SettingsSection)
- **Animation type** (AnimationType) | PICK | `appearance_animation_type`=0 | options: Telegram / Telegram X | screen transition style
- **Format time with seconds** (FormatTimeWithSeconds) | SW | `time_with_seconds`=false | ~ message times show seconds
- **Persian calendar** (PersianDate) | SW | `persian_date`=false | Display the Persian date across all app sections.
- **PassCode background** (PassCodeBack) | SW | `show_passcode_background`=true | ~ show wallpaper behind passcode screen
- **Scratch phone number** (ScratchNumber) | SW | `scratch_number`=false | Scratches phone number from the settings page.
- **Disable call feature** (DisableCalls) | SW | `disable_call_settings`=false | The menu and pages will not display any items related to call features.
- **Tablet view mode** (TabletMode) | SW (restart) | `tablet_mode`=true
- **Show status indicator** (OnlineIndicator) | SW | `online_indicator`=true | Display the status by placing a single circle beside the user's avatar. If it is colored, it is online. If it is light gray, it was last seen recently. If it is black, it
- **Touch on User Picture** (OpenUserAvatar) | PICK | `user_avatar_open2`=3 | options: Disable / Open Profile Pictures / Open Profile Page / Open Profile Menu | tap on a user avatar
- **Touch on Group/Channel Picture** (OpenGroupAvatar) | PICK | `group_avatar_open2`=3 | options: Disable / Open Profile Pictures / Open Profile Page / Open Profile Menu | tap on group/channel avatar

## 3. Chat list ("Dialogs", TelegraphSettingsDialogsActivity; lv1)

### header: Header (HeaderSection)
- **Main page icons** (MainPageIcons) | OPEN icon editor nk0 | action-bar/menu icons of the main page (01-entry-points)
- **Main page title** (MainPageTitle) | PICK | `main_page_title`=1 | options: Telegraph / Tab Name | what the title bar shows
- **Title bar decoration** (MainPageTitleDecoration) | PICK | `main_page_title_decoration`=0 | options: Disabled / Depends on date / Snowflakes / Fireworks | ~ animated decoration over the title bar
- **Show active downloads button** (ShowActiveDownloadsButton) | SW | `main_page_show_downloads`=false | download button in the main title bar while downloads exist (see 01)
- **Show stories in the title bar** (ShowStoriesInTitle) | SW | `main_page_show_stories`=true
### header: Tabs (TabsSection)
- **Folders** (Filters) | OPEN FiltersSetupActivity
- **Show tab bar** (TabsShow) | SW | `tabs_show`=true
- **Tabs in the archived chats** (TabsShowInArchivedChats) | SW | `tabs_show_in_archived_chats`=true
- **Hide local folders** (TabsHideLocals) | SW | `tabs_hide_local`=false
- **Default tab** (TabsDefault) | PICK | `tabs_default2`=-1 | options: Last opened tab / All / Unread / Favorite / User / Secret / Group / Channel / Admin / Admin Group / Admin Channel / Robot | tab opened on start
- **Tab Bar display style** (TabsDisplayStyle) | PICK | `tabs_display_style`=0 | options: Top Bar / Bottom Bar | tab bar at top or bottom
- **Tab style** (TabsTabStyle) | PICK | `tabs_tab_style`=0 | options: Icon / Name / Icon & Name
- **Tab width** (TabsTabWidth) | PICK | `tabs_tab_width3`=1 | options: Display all tabs on the bar / Based on the tab content
- **Tab margin** (TabsTabMargin) | NUM | `tabs_margin`=24
- **Infinite swipe between tabs** (TabsInfinite) | SW | `tabs_infinite_swipe`=true | You have the ability to swipe between tabs infinitely with this option. If you also enable the 'Change tabs with swiping' option.
- **Invert tab bar direction** (TabsReverseDirection) | SW | `tabs_reverse_direction`=false | Invert tabs in the tab bar. If the app's layout is from right to left, this option will display tabs from left to right.
- **Tab Bar height** (TabsHeight) | NUM | `tabs_height`=36
- **Tabs unread counter** (TabsBadge) | SW | `tabs_badge_enabled`=true | Display the amount of unread messages on the tab bar.
- **Tabs unread counter type** (TabsBadgeType) | PICK | `tabs_badge_type`=0 | options: All / Mute / Unmute
- **Count chats in tabs** (TabsBadgeDialogs) | SW | `tabs_badge_count_dialogs`=false | Instead of counting unread messages in the tab bar counter, count unread chats.
- **Filled icon for the selected tab** (TabsFillSelected) | SW | `tabs_fill_selected`=true
- **Folder operation items** (FolderOperationItems) | OPEN icon editor nk0 | folder-tab long-press menu
### header: Categories (CategoriesSection)
- **Manage Categories** (DialogCategoriesManage) | OPEN category manager | ~
- **Sort type** (DialogCategoriesSortType) | PICK | `categories_sort_type`=0 | options: Manual / Unread counts (Unmute) / Unread counts (Mute)
- **Default category** (DialogCategoriesDefault) | PICK | `categories_default`=-3 | options: Last selected / All Chats / Not Categorized / Select an category | default category (-3 = one of the fixed entries; 4th opens category selection)
### header: List (ListSection)
- **Dialog operation items** (DialogOperationItems) | OPEN icon editor nk0 | chat long-press / selection actions
- **Enable Chat Preview** (ChatPreviewEnable) | PICK | `chat_preview_type2`=4 | options: Disabled / Only Telegram / Only Telegraph / Telegram & Telegraph / Telegraph Instead Telegram
- **Chat preview vibrate on show** (ChatPreviewVibrate) | SW | `chat_preview_vibrate`=true
- **Quotation history was cleared** (ClearedHistoryTextEnable) | SW | `show_cleared_history`=true | Put a quote like 'History was cleared' on chats that indicate chat history has been cleared.
- **Change tabs with swiping** (TabsSwipe) | SW | `swipe_change_tabs`=true | If enabled, it is possible to move between tabs by touching and swiping left or right.
- **Archive chat with swiping** (ArchiveSwipe) | SW | `swipe_archive_chat`=true | The chat will be archived when you swipe from the right to the left on the screen.
- **Show Archived Chats in the all tabs** (ArchiveInAllTabs) | SW | `show_archive_in_tabs`=true
- **Hide contacts from the chat list** (HideContactsFromChatList) | SW | `hide_contacts_from_chat_list`=false
- **Show groups with topics as messages** (TopicShowGroupsAsMessages) | SW | `topic_show_group_as_messages`=false
- **Show chat bar in the topics page** (TopicShowBar) | SW | `topics_show_bar`=true
### header: Sizes (SizesSection)
- **Tabs unread counter size** (TabsBadgeSize) | NUM | `tabs_badge_size`=13
- **Avatar radius** (AvatarRadius) | NUM | `dialogs_avatar_radius`=28
- **Avatar size** (AvatarSize) | NUM | `dialogs_avatar_size`=52
- **Avatar margin** (AvatarMargin) | NUM | `dialogs_avatar_margin`=11

## 4. Chat (TelegraphSettingsChatActivity; dv1)

### header: Header (HeaderSection)
- **Chat page icons** (ChatPageIcons) | OPEN icon editor nk0 | official chat menu actions
- **Chat page icons (Graph)** (ChatPageTelegraphIcons) | OPEN icon editor nk0 | Telegraph extra chat actions
- **Show extra icon** (ChatExtraIcon) | PICK | `show_chat_extra_icon`=2 | values: 0 Disabled, 1 Telegraph extra menu, 2 Search button (default), 3 Proxy (dv1 420-428). Which extra icon sits in the chat header; see 01 section C for the call-icon caveat
- **Rounding members count** (ShowShortMember) | SW | `show_short_member`=false | Show the number of members and visits in a concise form, like 50K instead of 50000.
- **Auto scrolling the chat title** (ChatAutoScrollingTitle) | SW | `chat_auto_scrolling_title`=true
### header: Chat Bars (ChatBarsSection)
- **Chat Bar group members** (ChatBarsGroup) | SW | `chat_bars_group`=true | Shows a bar on the group chat page that contains the recent group members. You can chat with the recent members without closing the current chat or mention them by touchi
- **Chat Bar recent chats** (ChatBarsRecent) | SW | `chat_bars_recent`=true | Displays the bar that displays recent chats on the chat page. You have the option to open past chats without closing the current one.
- **Chat Bar open by default** (ChatBarsDefaultOpen) | SW | `chat_bars_default_open`=false
- **Show cloud item in chat bar** (ChatBarsCloud) | SW | `chat_bars_recent_cloud`=true
- **Chat Bar close when scroll** (ChatBarsCloseWhenScroll) | SW | `chat_bars_close_when_scroll`=true
- **Chat Bar number of chats** (ChatBarsCount) | NUM | `chat_bars_count`=100
- **Chat Bar number of group users** (ChatBarsCountGroup) | NUM | `chat_bars_group_count`=100
- **Chat Bar chat types** (ChatBarsDialogTypes) | MULTI | `chat_bars_dialog_types`=31 | options: User / Group / Super Groups / Channel / Robot | bitmask
- **Chat Bar chat status** (ChatBarsDialogStatus) | MULTI | `chat_bars_dialog_status`=7 | options: Unread (Unmute) / Unread (Mute) / Read | bitmask
- **Chat Bar height** (ChatBarsHeight) | NUM | `chat_bars_height`=80
### header: Short Messages (ShortMessagesSection)
- **Shortening received messages** (ShortMessagesIn) | SW | `short_messages_in`=true | In case the messages received are too long, the app reduces their length.
- **Shortening sent messages** (ShortMessagesOut) | SW | `short_messages_out`=true | If the messages that were sent are lengthy, the app reduces their length.
- **Lines count** (ShortMessagesLines) | NUM | `short_messages_lines`=5
- **Button type** (ShortMessagesButtonType) | PICK | `short_messages_button_type`=0 | options: End of massage (text button) / Out of message
- **Chat types** (ShortMessagesDialogTypes) | MULTI | `short_messages_dialog_types`=47 | options: User / Group / Super Groups / Channel / Robot / Timeline | bitmask
### header: Media (MediaSection)
- **Auto download favorites** (FavoriteDialogAutoDownload) | MULTI | `fav_download_mask`=0 | options: Photos / Voice messages / Video Messages / Videos / Files / Music / GIF | auto-download for favourite chats; 0 = NoMediaAutoDownload
- **Download next photo** (DownloadNextPhoto) | SW | `download_next_photo`=false | Ensure that the next photo is downloaded when viewing a photo.
- **In-App Video Player** (InAppPlayer) | SW | `in_app_player`=true
- **Show video PIP button** (VideoPIPButton) | SW | `video_pip_button`=true | It is possible to view videos using picture-in-picture.
- **Full width media** (UseFullWidthForMedia) | SW | `use_full_width_for_media`=true | Display media messages using the entire screen width.
- **Switching media with tap on the edge** (SwitchingMediaWithTapOnEdge) | SW | `next_media_on_tap`=false
- **Stop voice with sensor** (AudioStop) | SW | `audio_stop_with_sensor`=true
- **Don't download next music** (DontDownloadNextMusic) | SW | `dont_download_next_music`=false
- **Don't play next music** (DontPlayNextMusic) | SW | `dont_play_next_music`=false
### header: List (ListSection)
- **Show reactions in message menu** (ShowReactionsInMenu) | SW | `show_reactions_in_menu`=true
- **Message operation items** (MessageOperationItems) | OPEN icon editor nk0
- **Message multi operation items** (MessageMultiOperationItems) | OPEN icon editor nk0
- **Background Effect** (ChatBackgroundEffect) | PICK | `chat_back_effect`=0 | options: Disabled / Depends on date / Snowflakes / Fireworks
- **Bubble Style** (ThemingBubbleStyle) | PICK with preview (vj0) | `bubble_style`=0 | style list UNKNOWN
- **Check Style** (ThemingCheckStyle) | PICK with preview (vj0) | `check_style`=0 | style list UNKNOWN
- **Message direct operation items** (MessageDirectOperations) | OPEN icon editor nk0 | Sort, hide and show message direct operation items.
- **Out message direct operation items** (MessageDirectOperationsOut) | OPEN icon editor nk0 | Sort, hide and show out message direct operation items.
- **Show 'direct share' button** (DirectShareButton) | MULTI | `show_share_button`=30 | options: User / Group / Super Groups / Channel / Robot | bitmask of chat types showing side share button
- **Show 'direct save' button** (DirectSaveButton) | MULTI | `show_save_button`=31 | options: User / Group / Super Groups / Channel / Robot | bitmask of chat types showing side save button
- **Floating message direct operations** (MessageDirectOperationsFloating) | SW | `floating_direct_operations`=true | Move the direct operation buttons as you scroll through the messages list.
- **Floating date** (FloatingDate) | SW | `show_floating_date`=true | Display a floating date when scrolling through the message list.
- **Show edited indicator** (ShowEditedIndicator) | PICK | `edited_indicator_type`=1 | options: Disabled / Pencil icon / Pencil icon with edit time / "Edited" text | Show edited message indicator at end of edited messages.
- **Show sender username in group** (ShowUsernameInGroup) | SW | `show_username_in_group`=false | Display the username of the sender on the top of group messages.
- **Reply with swipe** (ReplayWithSwipe) | SW | `reply_with_swipe`=true | Reply to the message by swiping to the left.
- **Vibrate when reply with swipe** (ReplayWithSwipeVibrate) | SW | `reply_with_swipe_vibrate`=true
- **Close chat when added to channel** (CloseChat) | SW | `close_chat`=false | Close any other chats when joining channels or groups.
- **Copy name** (CopyName) | SW | `copy_name`=false | The sender's name should be copied when copying several messages.
- **Show contact avatar in chat** (AvatarContact) | SW | `chat_contact_avatar`=false
- **Show own avatar in chat** (AvatarOwn) | SW | `chat_own_avatar`=false
- **Show own avatar in group** (AvatarOwnInGroup) | SW | `chat_own_avatar_in_group`=false
- **Don't send greeting sticker** (DontSendGreetingSticker) | SW | `chat_dont_send_greeting`=false
- **Jump to next channel** (JumpToNextChannel) | SW | `chat_jump_next_channel`=true
- **Disable users theme modifications** (DisableThemeModifications) | SW | `chat_disable_theme_mod`=false
- **Pinch to change the text size** (PinchToChangeTextSize) | SW | `chat_pinch_to_resize_text`=true
### header: Bottom Panel (BottomPanelSection)
- **Show confirmation alert for joining** (JoinConfirmationAlert) | SW | `join_confirmation_alert`=true | Clicking on the join button on the chat page prompts a confirmation alert.
- **Remove mute/unmute bar** (RemoveMuteBar) | SW | `remove_mute_bar`=false | The mute/unmute bar will not be present at the bottom of the chat screen anymore. The top menu of the chat screen allows you to mute/unmute a channel.
- **Hide keyboard with touch** (HideKeyboard) | SW | `hide_keyboard_on_click`=false | When scrolling through messages, hide the keyboard.
- **Send confirmation alert** (SendAlert) | MULTI | `send_alert`=25 | options: Sticker / Voice Message / Video Message / Text / GIF | confirm before sending those kinds (bitmask; none = SendAlertNone)
- **Voice Changer** (VoiceChanger) | OPEN (tw1) | In order to show an alert before sending voice messages, refer to the section below: "Telegraph Settings > Chat section > Show send alert" then select "Voice Message" ite
- **Send link preview** (SendLinkPreview) | SW | `send_link_preview`=true | Locate the links within the message being sent and send a preview of the link included.
- **Enable text link markdown format** (TextLinkMarkdown) | SW | `text_link_markdown`=true
- **Show painting icon** (ShowPainting) | SW | `show_painting_icon`=true | Show the painting icon in the chat page.
- **Show bot button in group** (BotButtonInGroup) | SW | `show_bot_icon`=true
- **Show camera in attach** (ShowAttachCamera) | SW | `show_attach_camera`=true | Show camera in attachment alert.
- **Show anonymous posting button** (ShowAnonymousPosting) | SW | `show_anonymous_posting`=true
- **Round video rear-facing camera** (RoundVideoBackCamera) | SW | `chat_round_video_back_camera`=false
- **Round Video Quality** (RoundVideoQuality) | PICK | `chat_round_video_quality`=1 | options: Low / Medium / High | plus a Default entry
- **Stop music when recording voice** (StopMusicWhenRecord) | SW | `chat_stop_music_when_record`=true
- **Voice Recording Quality** (VoiceRecordingQuality) | PICK | `chat_voice_record_quality`=0 | options: Default | other quality entries are numeric; full list UNKNOWN
- **Photos quality** (PhotosQuality) | slider dialog (jk1) | `photo_quality`=87 | ~ JPEG quality of sent photos
- **Photos maximum dimensions** (PhotosDimensions) | PICK | `image_dimension`=1280 | max side of sent photos; choices UNKNOWN (includes Default)
- **Message Beautifier** (MessageBeautifier) | PICK | options: Normal Text / Bold Text / Italic Text / Underline Text / Strike Text | auto formatting of typed messages; further options/key UNKNOWN
### header: Emoji (EmojiPanelSection)
- **Show favorite emojis** (ShowFavEmojis) | SW | `show_fav_emojis`=true | Display your favourite emojis in the list of emojis.
- **Large Emoji** (LargeEmoji) | SW | `allowBigEmoji`=true (official MessagesController/SharedConfig pref, not `telegraph`)
- **Use system default emoji** (EmojiUseDefault) | SW | `useSystemEmoji`=false (official pref)
- **Bigger emoji's** (BigEmoji) | SW | `big_emoji`=false | If the emoji doesn't match the chosen font, activate this option to make it larger.
- **Hide animated emojis tab** (HideAnimatedEmojisTab) | SW | `emoji_hide_animated_tab`=false
- **Reorder favorite emojis** (FavEmojisReorder) | OPEN reorder screen (b90)
- **Reorder favorite stickers** (FavStickersReorder) | OPEN reorder screen (b90)
### header: Sizes (SizesSection)
- **Avatar radius** (AvatarRadius) | NUM (jd0) | `chat_avatar_radius`=21
- **Avatar size** (AvatarSize) | NUM (jd0) | `chat_avatar_size`=42
- **Avatar margin** (AvatarMargin) | NUM (jd0) | `chat_avatar_margin`=6
- **Message input size** (TextInputSize) | NUM (jd0) | `chat_text_input_size`=18

## 5. Forward (TelegraphSettingsForwardActivity; pv1): settings of the forward/share sheet

### header: Settings (SettingsSection)
- **Painting multi forward** (PaintingMultiForward) | SW | `painting_multi_forward`=true | If enabled, when sending a painting, you can select to send it to the current chat or multi-forward it.
- **Multi choice forward** (MultiChoiceForward) | SW | `multi_choice_forward`=true | Multiple recipients can be selected when forwarding messages.
- **Show confirmation alert** (ForwardConfirm) | SW | `multi_choice_forward_confirm`=false | Confirmation alert should be displayed prior to forwarding in multi-choice forwarding.
- **Folders** (Filters) | OPEN FiltersSetupActivity
- **Show tab bar** (TabsShow) | SW | `mf_tabs_show`=true
- **Hide local folders** (TabsHideLocals) | SW | `mf_tabs_hide_local`=false
- **Default tab** (TabsDefault) | PICK | `mf_tabs_default2`=-1 | options: Last opened tab / All / Unread / Favorite / User / Secret / Group / Channel / Admin / Admin Group / Admin Channel / Robot
- **Tab style** (TabsTabStyle) | PICK | `mf_tabs_tab_style`=0 | options: Icon / Name / Icon & Name
- **Tab width** (TabsTabWidth) | PICK | `mf_tabs_tab_width3`=1 | options: Display all tabs on the bar / Based on the tab content
- **Tab margin** (TabsTabMargin) | NUM | `mf_tabs_margin2`=5
- **Change tabs with swiping** (TabsSwipe) | SW | `mf_tabs_swipe`=true | If enabled, it is possible to move between tabs by touching and swiping left or right.
- **Infinite swipe between tabs** (TabsInfinite) | SW | `mf_tabs_infinite_swipe`=true | You have the ability to swipe between tabs infinitely with this option. If you also enable the 'Change tabs with swiping' option.
- **Invert tab bar direction** (TabsReverseDirection) | SW | `mf_tabs_reverse_direction`=false | Invert tabs in the tab bar. If the app's layout is from right to left, this option will display tabs from left to right.
- **Show category button** (MultiForwardShowCategory) | SW | `mf_category_button`=true
- **Show contact tab** (MultiForwardShowContactTab) | SW | `mf_contact_tab`=true

## 6. Contacts (TelegraphSettingsContactsActivity)

### header: Settings (SettingsSection)
- **Separate mutual contacts** (SeparateMutual) | SW | `separate_mutual_contacts`=true | If the contact has your phone number, it will be displayed with a distinct icon next to its name.

## 7. Quick Links (iw1; gw1)

- INFO QuickLinksInfo: You have the ability to modify the quick links items in this list. A new item can be added using the + button. To hide items, touch them. To rearrange the items, tap and hold them, then move them up or down.  To add an item to a folder subset, tap on the settings icon beside the item and select the 'Set Folder' option.
### header: Quick Links (QuickLinksSection)
- reorderable list of user links (the quick-menu entries); add button uses QuickLinksNewFolder-style items. Item editing details: UNKNOWN (other spec).

## 8. Storage (TelegraphSettingsStorageActivity)

### header: Settings (SettingsSection)
- **Files storage device** (StorageDevice) | PICK | storageCacheDir (official SharedConfig); lists available volumes (StoragePath)
- **Telegram directory** (TelegramDir) | text input dialog (Change) | `telegram_dir`="Telegram" | folder name for downloaded files. Change "Telegram" folder's name. Cache files folder name.
- **Storage cleaner** (StorageCleaner) | OPEN/dialog cleaner | options: Photos / Videos / Documents / Music / Voice messages / Other | button ClearMediaCache clears the checked types
- **Keep original file name** (OriginalFileName) | SW | `keep_original_file_name`=false | Files will be saved using the name_date format instead of using numbers as file names.

## 9. Drafts (ft1)

- Screen = saved draft texts. Top INFO DraftsInfo: To add a new draft text, touch the + button. To rearrange the items, tap and hold them, then move them up or down. To access draft texts in the chat window, touch and hold the emoji button.
- Reorderable list; action-bar + button adds a draft; row editing per ft1/ct1/dt1.

## 10. Notifications (TelegraphSettingsNotificationActivity)

### header: Settings (SettingsSection)
- **Invert notifications** (NotificationInvert) | SW | `notifications_invert`=true | Reverse messages in the notification and display the last message first.
- **Inline direct reply** (NotificationInlineDirectReply) | SW | `notifications_inline_direct_reply`=true | Respond to the notification message from the notification body.
- **Direct reply** (NotificationDirectReplay) | SW | `notifications_direct_reply`=true | Show a direct reply button on notifications. When clicked, a popup window will appear and you can reply to messages. (When inline direct reply is disabled in Android 7 an
- **Direct read** (NotificationDirectRead) | SW | `notifications_direct_read`=true | Show a direct read button on notifications. (When inline direct reply is disabled in Android 7 and later)
- **Read popup messages** (NotificationPopupRead) | SW | `notifications_popup_read`=false | Send read status for messages that are shown in popup notifications.

## 11. Toast notifications (TelegraphSettingsToastNotificationsActivity)

### header: Settings (SettingsSection)
- **Enable toast notifications** (ToastNotificationType) | MULTI (needs draw-over-apps permission, ToastNotificationPermission) | options: Typing status / Online status / Offline status / Read message | key UNKNOWN. INFO: In order for online and offline status to be displayed, either your and the contact's 'Last Seen' should be set to 'My Contacts' or 'Everybody'.
- **Don't show typing in group** (ToastNotificationNoGroupTyping) | SW | `toast_notifications_no_group_typing`=false | Don't show typing status in the group.
- **Show only favorites** (ToastNotificationOnlyFav) | SW | `toast_notifications_only_fav`=false | Display only toast notifications for your favorite chats.
- **Override notifications when playing** (ToastNotificationOverridePlaying) | SW | `toast_notifications_override_when_playing`=false | Disable toast notifications when playing game.
- **Toast notification bottom** (ToastNotificationBottom) | SW | `toast_notifications_bottom`=false | Show toast notification at the bottom of the screen.
- **Text color** (ToastNotificationTextColor) | color picker (pw1) | `toast_notifications_text_color`=-1
- **Background color** (ToastNotificationBackColor) | color picker (pw1) | `toast_notifications_back_color`=-2013265920
- **Transparency** (ToastNotificationTransparency) | slider (ow1) | `toast_notifications_transparency`=100
- **Toast notification position** (ToastNotificationPosition) | PICK | options: Left / Center / Right | key UNKNOWN; Choose where to place the toast notification on the side.
- **Toast notification size** (ToastNotificationSize) | NUM | `toast_notifications_size`=13 | Change toast notification text size.
- **Toast notification margin** (ToastNotificationPadding) | NUM | `toast_notifications_padding`=0 | Adjust the toast notification margin to the top or bottom of the screen.

## 12. Timeline & Hashtags+ (TelegraphSettingsTimeLineActivity)

### header: Timeline (TimeLine)
- **Add To List Of Chats** (TimeLineAddToChatsList) | SW | `timeline_add_to_chats`=false | show Timeline as an entry in the chat list
- **Message Direction** (TimeLineMessageDirection) | PICK | `timeline_direction`=0 | options: Bottom To Top / Top To Bottom
- **Default Type Of Channels** (TimeLineDefaultType) | PICK | `timeline_default_type`=0 | options: All channels / Your channels / Other channels
- **Add to Home screen** (AddShortcut) | ACT | adds Timeline shortcut to Android home screen
### header: Hashtags+ (HashtagsPlus)
- **Add To List Of Chats** (TimeLineAddToChatsList) | SW | `hashtags_add_to_chats`=false
- **Message Direction** (TimeLineMessageDirection) | PICK | `hashtags_direction`=0 | options: Bottom To Top / Top To Bottom
- **Sort Type** (HashtagsPlusSortType) | PICK | `hashtags_sort_type`=0 | options: Manual / Name
- **Add to Home screen** (AddShortcut) | ACT | adds Hashtags+ shortcut

## 13. Favorite messages (TelegraphSettingsFavoriteMessagesActivity)

### header: Settings (SettingsSection)
- **Not showed favorite messages first** (FavoriteMessagesUnreadFirst) | SW | `favorite_messages_unread_first`=true | Display favorite messages that have not yet been read at the top of the list.
- **Messages sort date type** (FavoriteMessagesSortType) | PICK | `favorite_messages_sort_type`=0 | options: Original date / Added to favorites date | Display the date of favorite messages by either the date of the message or the date it was added to favorites.
- **Show 'favorite message' button** (FavoriteMessagesButton) | MULTI | options: User / Group / Super Groups / Channel / Robot | chat types that show the favourite side button; key UNKNOWN

## 14. Contact changes (TelegraphSettingsContactChangesActivity)

### header: Settings (SettingsSection)
- **Not showed changes first** (ContactChangesUnreadFirst) | SW | `contact_changes_unread_first`=true | Changes were not shown at first
- **Default show type** (ContactChangesShowType) | PICK | `contact_changes_default_show_type`=0 | options: Show changed users / Show all changes | Default show type of Contact changes page.
- **Change Type** (ContactChangesChangeType) | MULTI | options: Photo change / Photo remove / Phone number change / Name change / Username change / Blocked / Unblocked | change kinds to record; key UNKNOWN
- **Contact Type** (ContactChangesContactType) | PICK | `contact_changes_contact_type`=0 | options: All Users / All device contacts / Mutual contacts / Special contacts / Don't save contact changes | Types of contacts that need to be saved. No contacts were saved when the last item was selected.

## 15. Special contacts (TelegraphSettingsSpecialContactActivity)

### header: Settings (SettingsSection)
- **LED Color** (LedColor) | color dialog | `special_contact_led`=-16711936
- **Vibrate** (Vibrate) | PICK | `special_contact_vibrate`=0 | options: Disabled / Default / Short / Long / Only if silent
- **Sound** (Sound) | sound picker | `special_contact_sound`=null | options: Default / No sound | or a system ringtone

## 16. Multi account (TelegraphSettingsMultiAccountActivity)

### header: Settings (SettingsSection)
- **Show account name in title** (MultiAccountShowNameInTitle) | SW | `multi_account_show_name_in_title`=false | Display the account name in the main page title rather than the app name. You can change the account name from the "Account Settings".
- **Sort accounts manually** (MultiAccountSortManual) | SW | `multi_account_sort_type`=true | If enabled, accounts can be manually sorted. Otherwise, they are sorted based on login time.
- **Numbering the list** (MultiAccountNumbering) | SW | `multi_account_numbering_list`=false | Numbering the list of accounts.
- **Max number of active accounts** (MultiAccountMaxActiveCount) | NUM (restart) | `multi_account_max_active_count`=10 | If the number of active accounts exceeds the number of this option when the new account is activated, the oldest active account will be deactivated. (Accounts that are al
- **Number of active accounts when start** (MultiAccountStartActiveCount) | NUM | `multi_account_start_active_count`=10 | Choose the amount of active accounts at the start of the application.

## 17. Auto answer (TelegraphSettingsAutoAnswerActivity)

- **Enable auto answer** (AutoAnswerEnable) | SW | `auto_answer_enable`=false | per-account prefs (x40). If you're unable to respond to the message sent to you, the app will send a message to the contact.
### header: Answer message: (AutoAnswerMessageTitle)
- multiline text field: the reply text. Action bar has ResetTelegraphSection.

## 18. Lock chats (TSettingsLockChatsActivity; lu1) - entry asks the passcode first ~

- Animated header + INFO LockChatsInfo2: Locking your chats is possible after enabling this feature. Select 'Chat settings' by touching and holding the chat in the chat list. Enable the 'Lock Chat' item in the chat settings.
- **Disable Lock Chats** (LockChatsDisable) | ACT (confirm AreYouSure / DisablePasscodeTurnOff)
- **Change Passcode or Pattern** (GraphChangePasscode) | OPEN passcode setup | `lock_chats_key`=""
- **Unlock with Fingerprint** (UnlockFingerprint) | SW | `lock_chats_key_use_fingerprint`=true
- **Quotation locked chat** (LockChatsTextEnable) | SW | `lock_chats_text_enable`=true | Organize the locked chats cell by displaying the quotation 'Locked Chat'.
(divider)
- **Pattern vibrate** (PatternVibrate) | SW | `lock_chats_pattern_vibrate`=true | Vibration occurs when drawing patterns.
- **Pattern hidden mode** (PatternHidden) | SW | `lock_chats_pattern_hidden`=false | Avoid displaying patterns when drawing.
- **Hide wrong pattern** (PatternHideError) | SW | `lock_chats_pattern_hide_error`=false | When finished, do not display the incorrect pattern.
- **Pattern size (Row and Column)** (PatternSize) | PICK | `lock_chats_pattern_size`=3

## 19. Hidden section (TSettingsHiddenSectionActivity; cu1)

- Animated header + INFO HiddenSectionInfo: Enabling this feature will allow you to hide your chats and contacts. To hide a chat or contact in the chat or contacts list, touch and hold it, then select "Hide".
- **Disable Hidden Section** (HiddenSectionDisable) | ACT (confirm)
- **Change Passcode or Pattern** (GraphChangePasscode) | OPEN passcode setup | `hidden_key`=""
- **Unlock with Fingerprint** (UnlockFingerprint) | SW | `hidden_key_use_fingerprint`=true
- **Access type** (HiddenAccessMode) | PICK | `hidden_access_mode2`=0 | options: Long press floating circle button / Long press search button / Long press lock button / Long press actionbar | how to open the hidden list; The access type for the hidden section can be changed using this item. (Hidden chats and contacts placed in hidden section)
- **Fake name** (HiddenSectionFakeName) | text input | `hidden_fake_name`=null | value Disabled when unset
- **Enter without password** (HiddenWithoutPassword) | SW | `hidden_without_password`=false
- **Show full page input** (HiddenPasscodeMode) | SW | `hidden_passcode_mode`=false | The passcode input will be displayed in fullscreen after enabling this item.
- **Show in forward** (HiddenShowInForward) | SW | `hidden_show_in_forward`=false | Show hidden chats in the forward list.
(divider)
- **Pattern vibrate** (PatternVibrate) | SW | `hidden_pattern_vibrate`=true | Vibration occurs when drawing patterns.
- **Pattern hidden mode** (PatternHidden) | SW | `hidden_pattern_hidden`=false | Avoid displaying patterns when drawing.
- **Hide wrong pattern** (PatternHideError) | SW | `hidden_pattern_hide_error`=false | When finished, do not display the incorrect pattern.
- **Pattern size (Row and Column)** (PatternSize) | PICK | `hidden_pattern_size`=3
(divider)
- **show notification** (HiddenShowNotification) | SW | `hidden_show_notification`=true | Display new messages from hidden chats in the notification area when you receive them.
- **Vibrate** (Vibrate) | PICK | `hidden_vibrate`=0 | options: Disabled / Default / Short / Long / Only if silent
- **Sound** (Sound) | sound picker | `hidden_sound`=null
- **LED Color** (LedColor) | color dialog | `hidden_led`=-16711936

## 20. Hidden accounts (TSettingsHiddenAccountsActivity; rt1)

- Animated header + INFO HiddenAccountsInfo2: Enabling this feature will allow you to hide your accounts. By touching and holding the add account button, you can either show or hide hidden accounts.
- **Disable Hidden Accounts** (HiddenAccountsDisable) | ACT (confirm)
- **Change Passcode or Pattern** (GraphChangePasscode) | OPEN passcode setup | `hidden_accounts_key`=""
- **Unlock with Fingerprint** (UnlockFingerprint) | SW | `hidden_accounts_key_use_fingerprint`=true
- **Enter without password** (HiddenWithoutPassword) | SW | `hidden_accounts_without_password`=false
- **Show hidden accounts notifications** (HiddenAccountsNotification) | SW | `hidden_accounts_show_notification`=false
- **Hide when goes to background** (HiddenAccountsHideOnBackground) | SW | `hidden_accounts_hide_on_back`=false
(divider)
- **Pattern vibrate** (PatternVibrate) | SW | `hidden_accounts_pattern_vibrate`=true | Vibration occurs when drawing patterns.
- **Pattern hidden mode** (PatternHidden) | SW | `hidden_accounts_pattern_hidden`=false | Avoid displaying patterns when drawing.
- **Hide wrong pattern** (PatternHideError) | SW | `hidden_accounts_pattern_hide_error`=false | When finished, do not display the incorrect pattern.
- **Pattern size (Row and Column)** (PatternSize) | PICK | `hidden_accounts_pattern_size`=3

## 21. Ad blocker (TelegraphSettingsAdBlockerActivity; xu1)

- **Enable advertise blocker** (AdBlockerEnable) | SW | `ad_blocker_enable`=true | Turn ON this option if you want block invitation requests which sent from other applications.
### header: Settings (SettingsSection)
- **Show notification** (AdBlockerShowBlockNotify) | SW | `ad_blocker_block_notify`=true | Show notification when block invitation requests.
- **Block type** (AdBlockerType) | PICK | `ad_blocker_type`=0 | options: Selected / All
### header: Blocked applications (AdBlockerBlockedApps)
- app rows; tap: AdBlockerAppsInfo / AdBlockerAppsRemove
### header: Reliable applications (AdBlockerReliableApps)
- app rows (same actions)

## 22. Profile (TelegraphSettingsProfileActivity)

### header: Settings (SettingsSection)
- **Hide shared media section** (HideSharedMediaSection) | SW | `hide_shared_media_section`=false | Hide shared media section by default in profile page.
- **Shared media items** (SharedMediaItems) | OPEN icon editor nk0 | Sort, hide and show shared media items in profile page.

## 23. Icon editor (nk0, used by all "items" rows)

Title = the row name; action bar: info icon `ic_info` and reset `ic_reset` (ResetTelegraphSection). Rows are drag-reorderable (ItemTouchHelper mk0) and tap toggles visibility. Special separator rows "--more--" (MoreButton, items below go to an overflow/submenu) and "--more-top--" (main page icons). Storage: SQLite tables named after the set (class p114lPt6/n; columns name, show, order). Default order and hidden items: see 01-entry-points.md.

## 24. Settings search index / deep-link ids (md0)

Root ids: 1 theme, 3 disable secret requests, 100 General, 200 Dialogs, 300 Chat, 400 Forward, 500 Profile, 600 Contacts, 700 Quick links, 800 Storage, 900 Drafts, 1000 Notification, 1100 Toast, 1200 Favorite msgs, 1300 Contact changes, 1400 Special contact, 1500 Multi account, 1600 Auto answer, 1700 Passcode, 1800 Lock chats, 1900 Hidden, 2000 Hidden accounts, 2200 Ad blocker, 2300 Timeline; rows are section+01.. . 200/300 series ids for Chat that jadx replaced with library constant names still exist (about 30 entries). The index also lists rows not bound above (e.g. search entries for General Font5, Theme).
- Telegraph "Show own avatar in chat / in group": its message cell never reads them, the switches do nothing. Not built.
- Telegraph "Hide shared media section": only stored, its profile page never reads it. Not built.
- "Round videos" tab in a profile: Telegram 13.4.6 keeps round videos inside the voice type; a tab of its own needs a new type in media_v4. Not built, on the list of differences.
- 12-26: order of the rows in every page is Telegraph's; rows only we have are at the end of their group.
