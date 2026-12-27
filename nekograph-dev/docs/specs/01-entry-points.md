# 01 Entry points and icons outside settings (Telegraph map)
Paths are under apk/telegraph-src/sources. Key classes: x60 = chat list (DialogsActivity), jt = ChatActivity, zt0 = main tabs screen (bottom bar), m70 = Download Manager screen (ui/m70; messenger/m70 is another class), gw0 = File Manager, pq0 = search Downloads view, wy0 = shared media, nk0 = icon editor, p114lPt6/n = icon set store/defaults.

## A. Configurable icon/menu sets (defaults: p114lPt6/n.java 54-130)
Each set is a SQLite table of (name, show, order); user drags/hides in nk0. In the defaults, a leading `_` = hidden by default. `--more--` / `--more-top--` are movable separators: items after them go to an overflow menu. Ids, labels, drawables come from nk0.

### A1 main_page_icons2 (editor "Main page icons", MainPageIcons)
Default order: search, categories, lock, night_mode, space, _new, saved_messages, _bots, settings, proxy, archive, space2, timeline, hashtags, favorites, games, qr_scanner, browser, ai_bot, download_manager, files, screen_light, space3, id_finder, online_contacts, contacts_changes, special_contact, contact_tracker.
Separators inserted by index: `--more-top--` at pref main_page_icons_more_top=3, `--more--` at main_page_icons_more_down=20 (x60 14292-14320; w40 700). Reading: first 3 (search, categories, lock) are action-bar icons; the ones up to index 20 are the top part of the three-dot popup, the rest sit behind its "More" (MoreButton, msg_arrowright) sub-page. (Top/sub-page reading INFERRED from nk0 icons and x60 lists A4/A5 at 14340+.)
| id | label | drawable | menu id (x60 X3 ~5268-5700) |
|---|---|---|---|
|search|Search|outline_header_search|0|
|categories|DialogCategoriesSelect|ic_categories|7|
|lock|LockApp|outline_header_lock_24|1|
|night_mode|NightMode (SwitchThemeToDay/Night)|menu_night_mode_24 / menu_day_mode_24|26|
|new|QuickLinksNewFolder|msg_add|27|
|saved_messages|SavedMessages|outline_saved_24|2|
|bots|QuickLinksBots|msg_bot|28|
|settings|Settings|msg_settings_old|29|
|proxy|ProxySettings|animated proxy drawable|10|
|archive|ArchivedChats|msg_archive|13|
|timeline|TimeLine|msg_timeline|14|
|download_manager|DownloadManager|msg_download_manager|15 -> opens m70 (o40:325)|
|files|FileManager|msg_file_manager|16 -> gw0 (o40)|
|favorites|FavoriteMessages|msg_favorite_messages|17|
|hashtags|HashtagsPlus|msg_hashtags|21|
|games|GameCenter|msg_game|22 (hidden if no game URL)|
|qr_scanner|MediaScanQrCode|msg_qrcode|23|
|browser|InappBrowser|msg_browser|24|
|ai_bot|AIChatBot|msg_ai_tools|25|
|screen_light|ScreenLight|msg_screen_light|30|
|id_finder|IdFinder|msg_id_finder|31|
|online_contacts|OnlineContacts|msg_online|32|
|contacts_changes|ContactChanges|msg_contacts_changes|33|
|special_contact|SpecialContact|msg_special_contact|34|
|contact_tracker|ContactTracker|msg_stats|35|
|space/space2/space3|QuickLinksItemSpace|(gap)|-|

### A2 dialog_options (DialogOperationItems): chat long-press / multi-select bar
Default: favorite, pin, mute, delete, archive, read, clear, block, add_to_folder, remove_from_folder, add_to_home, add_to_category, remove_from_category, add_to_group, hide, copy_link, clear_cache, settings, preview. `--more--` inserted at index pref w40.Q (x60 13963; default UNKNOWN): before it = bar icons, after = overflow.
Icons: favorite msg_fave (AddFavDialog), pin msg_pin, mute msg_mute (long-press: separate action, g30 case 0 -> menu), delete msg_delete, archive msg_archive, read msg_markread, clear msg_clear, block msg_block, add_to_folder msg_addfolder, remove_from_folder msg_removefolder, add_to_home msg_home, add_to_category msg_category_add, remove_from_category msg_category_remove, add_to_group msg_addcontact, hide msg_hide, copy_link msg_link, clear_cache msg_clearcache, settings msg_settings (ChatSpecialSettings), preview msg_chat_preview.

### A3 folder_options (FolderOperationItems): long-press on a folder tab (Components/FilterTabsView ~304)
Default: reorder, edit_folders, edit, delete, hide, sort_messages, read_all, mute_all, unmute_all, share. Seen strings/icons: FilterUnmuteAll msg_unmute, FilterDeleteItem msg_delete, MarkAllAsRead msg_markread; hide = FilterHideItem; sort uses TabsSortDate / TabsSortUnread.

### A4 chat_page_icons_1 (ChatPageIcons, official actions; jt 15331)
Default (all visible): open_direct, add_member, call, videocall, search, boost_group, translate, report, share_contact, enc_timer, view_as_topics, clear, change_colors, add_shortcut, mute, discuss, delete, leave, bot_settings, bot_help, reset_pinned. These filter/order the official header three-dot menu (mute is a submenu row when listed). Drawables: msg_markunread, msg_addcontact, msg_callback, msg_videocall, msg_search, msg_boosts, msg_translate, msg_report, msg_addcontact, msg_autodelete, msg_topics, msg_clear, msg_colors, msg_home, msg_mute, msg_groups, msg_delete, chats_leave_back, msg_settings, msg_help, chats_pin (same order).

### A5 chat_page_icons_2 (ChatPageTelegraphIcons; jt 22262-22330)
Default: ai_bot, proxy, chat_settings, instant_delete, clear_my_messages, clear_messages_history, show_bookmark, jump_message, _jump_first, change_voice, beautifier, favorite_messages, show_mode.
| id | label | drawable | condition |
|---|---|---|---|
|ai_bot|AIChatBot|msg_ai_tools| |
|proxy|ProxySettings|msg2_proxy_on|only if extra-icon setting is not Proxy(3)|
|chat_settings|ChatSpecialSettings|msg_settings_old (id 500)| |
|instant_delete|InstantDelete|msg_delete (501)|secret chats|
|clear_my_messages|DeleteMyMessages|msg_clear| |
|clear_messages_history|ClearMessagesHistory|msg_clear (506)|groups where user can delete|
|show_bookmark|ShowBookmarkMessage|msg_bookmark (502)| |
|jump_message|JumpMessage|msg_jump (504)| |
|jump_first|JumpFirstMessage|msg_jump_first (514)| |
|change_voice|VoiceChanger|voice_changer (508)|user or group chats|
|beautifier|MessageBeautifier|msg_beautifier| |
|favorite_messages|ShowFavoriteMessages|msg_favorite_messages (507)|not secret chat|
|show_mode|ShowGroupActions|msg_actions_only (503)| |
These are appended to whichever menu is the host: the Telegraph menu button if extra icon = 1, else the normal header menu (jt 15388).

### A6 message_options (MessageOperationItems): message long-press menu
Default: reply, addcontact, copy, copy_piece, translate, ai_tools, thread, call, copy_link, poll_unvote, poll_stop, todo_edit, todo_add, save_to_gif, save_to_gallery, save_to_music, save_to_download, set_background, apply_localization, apply_theme, apply_proxies, apply_font, add_to_stickers, fav_sticker, share, forward, _quote_forward, special_forward, stats, pin, edit, reschedule, report, delete, _delete_media, _user_messages, download_manager, copy_file_name, _save_to_cloud, bookmark_message, message_details.
Telegraph-only entries: copy_piece (CopyPieceOfText msg_copy_piece), quote_forward (ForwardQuote msg_quote_forward), special_forward (SpecialForward msg_special_forward), delete_media (DeleteMedia), user_messages (ShowMemberMessages msg_chat), download_manager (DownloadManagerAdd msg_download_manager), copy_file_name (CopyFileName msg_copy), save_to_cloud (SaveToMyProfile msg_cloud), bookmark_message, message_details (MessageDetails), apply_font/apply_proxies. The code reading this table was not located (no `.c("message_options")` call); runtime consumer UNKNOWN. Menu handling for add-to-download: ui/qn 261-290.

### A7 message_multi_options (MessageMultiOperationItems): multi-select bar in chat (jt 12158, 12500-12850)
Default: save, edit, tag_message, copy, forward_menu, _forward, _quote_forward, _special_forward, delete, share, add_to_download, favorite, _save_to_cloud, copy_link, translate. Separator `--more--` splits bar (jt 12500+) and overflow actionModeOtherItem (12800+).
Icons: save msg_download (SaveToDownloads/Music), edit msg_edit, tag_message menu_tag_edit, copy msg_copy, forward_menu msg_forward (ForwardMenu: submenu), forward msg_forward, quote_forward msg_quote_forward, special_forward msg_special_forward, delete msg_delete, share msg_shareout (ShareFile), add_to_download msg_download_manager (id 404), favorite msg_fave, save_to_cloud msg_cloud, copy_link msg_link, translate msg_translate.

### A8 direct_operation_icons / _out (buttons beside bubbles; Cells/s1 1403, 1894)
In default: whole_message, save_message, favorite, share. Out default: whole_message, _save_message, _favorite, _share, edit. Icons: whole_message button_message_more (WholeMessageButton), save_message button_cloud (MessageMoreSave), favorite button_favorite (MessageMoreFavorite), share share_arrow (MessageMoreShare), edit msg_edit. Which chat types show share/save/favourite: DirectShareButton (show_share_button=30), DirectSaveButton (show_save_button=31), FavoriteMessagesButton. Floating while scrolling: floating_direct_operations=true.

### A9 shared_media_items (SharedMediaItems; profile tabs order/visibility)
media, photos, videos, gifs, files, links, audios, voices, round (icons msg_profile_media, msg_photos, msg_profile_videos, msg_profile_gifs, msg_profile_file, msg_link, msg_profile_audio, msg_profile_voice, msg_profile_round_videos).

## B. Chat list (x60)
- Action bar (x60 14285-14465, order = list A1): items before `--more-top--`; then the official downloads button; three-dot `ic_ab_other` (tap: popup of remaining A1 items, "More" sub-page after `--more--`; long-press: hidden-section access, g30 case 1). If more than one account and the avatar switcher is on: account avatar button (tap switcher; long-press g30 case 2: reload contacts and open B4). Downloads button: see E.
- While searching/forwarding (W1) only search, categories are kept.
- Title bar: tap = title action (x60 7951); long-press on action bar (g30 case 6) and on search (4), lock (5), floating button (3), side tab button (7) opens the Hidden section, depending on HiddenAccessMode (hidden_access_mode2: 0 floating button, 1 search, 2 lock, 3 action bar).
- Title text/decoration: main_page_title, main_page_title_decoration; stories in title: main_page_show_stories.
- Speed button `avd_speed` (menu item -47) is the official premium-speed icon.
- Folder tabs row: official tabs with Telegraph options (top/bottom, style, width, badges; spec 00 section 3). Long-press = A3 menu.
- Categories: action icon `ic_categories` / `ic_categories_disable` (x60 ~6122) opens category selection; long-press selection bar has add_to_category (121, msg_category_add) / remove (128).
- Multi-select: bar = A2 (mute icon long-press g30 case 0).
- Bottom bar (zt0 777-781): tabs Chats(0), Contacts(1), Settings(2), Calls(3), Profile(4). Long-press AND swipe-up on a tab (zt0 782-2650):
  - Chats: Quick Links popup (items = user's quick_links table; header row msg_settings "QuickLinksSection" opens editor iw1; back row). A one-time hint QuickLinksHint "Long tap to show quick links" (pref quicklinkshint).
  - Contacts: OnlineContacts (msg_online), ContactChanges (msg_contacts_changes), SpecialContact (msg_special_contact), ContactTracker (msg_stats), NewContact (msg_contact_add), recent calls (msg_calls).
  - Calls: GroupCallCreate2 (menu_call_create), HideCallTab (msg_archive_hide), GroupCallShowInMainTabs (menu_add_tab_24).
  - Profile: account switcher popup (contents UNKNOWN).
- Quick link feature targets (messenger/ld `d`): download_manager, file_manager, categories, time_line, hashtags, favorite_messages, games, ai_bot, browser, qr_scanner, delete_account, contacts, online_contacts, contacts_changes, id_finder, contacts_special, contact_tracker, calls, new_group, new_channel, new_secret. Settings pages too (ld `b`: general, dialogs, chat, forward, hidden, hidden_accounts, lock_chats, quick_menu, drafts, notification, toast_notification, contact_changes, timeline, favorite_messages, special_contact, storage, multi_account, anti_advertise, auto_answer). Also chats/links. Default content of the list: UNKNOWN. Handler zt0 210-262.
- Normal Settings page row: see spec 00 section 0.

## C. Inside a chat (jt)
- Header extra icon (ChatExtraIcon, show_chat_extra_icon default 2): 0 none; 1 Telegraph menu button (msg_chats, id 515, content description "Telegraph Options", submenu = A5) (jt 15316); 2 labelled "Search button" in settings, code also uses 2 to show the audio-call icon when calls are available (jt 37742, 40637) - verify on device; 3 proxy button (jt T3).
- Three-dot menu = A4 then A5 entries. Saved Messages chat adds view-as-chats rows.
- Chat bars (ChatBars*): recent-chats bar and group-members bar at top of chat, optional cloud item, close on scroll.
- Jump buttons: official scroll buttons plus A5 jump_message / jump_first; extra floating buttons UNKNOWN.
- Beside bubbles: A8. Message long-press: A6. Multi-select: A7.
- Input field: painting icon (show_painting_icon), bot button (show_bot_icon), anonymous-posting button (show_anonymous_posting). Draft texts: a tab/panel inside the emoji view (Components/f00, draftTexts* fields; labelled Drafts) whose settings button opens ft1 (ChatActivityEnterView 1689); tapping a draft inserts it at cursor. Quick-links icon in input: none found (UNKNOWN). Attach camera: show_attach_camera.
- Mute bar can be removed (remove_mute_bar).

## D. Other surfaces
- Profile page (ProfileActivity ~11010-11135), three-dot additions under "SpecialItems": SpecialContactAdd (103, msg_special_contact), AddToGroupChannel (106, msg_addcontact), DialogCategoriesAdd (101, msg_category_add)/Remove, AddFavDialog/UnFavDialog, ShareUserMention (120, msg_shareout), CopyMentionId (122, ic_id), UpdateContactAvatar (130, msg_avatar; "ProfilePictureItems"). Member row long-press (~7427): ShowMemberMessages, ShowMemberMedia, CopyUsername, AdminRights, ShowUserInviter. Member filters ChatMembersFilter1-8, bulk RemoveMembersWithFilter1-7. Data-center / ID rows (DataCenterID, IdCopied). Settings: hide_shared_media_section, A9.
- Contacts page (ContactsActivity): HideDialog/UnHideDialog, OnlineContacts, AddToGroupChannel/Editors, SpecialContactAdd, UpdateContactAvatar, ContactsFilter; separate mutual contacts setting.
- Media viewer (PhotoViewer 8329-8437): painting button; overflow: draw (30, msg_photo_draw), MediaScanQrCode (35, msg_qrcode), ExtractText (36, msg_photo_text_framed3), SpecialForward (33, msg_special_forward), UpdateContactAvatar (31, msg_avatar). No Download Manager entry found in PhotoViewer.
- Shared media (profile tabs, wy0): selection bar adds SelectBetween, delete (101), overflow (120, ic_ab_other): SaveToDownloads (msg_download), DownloadManagerAdd (111, msg_download_manager), CopyLink, Copy, Translate, ...
- File manager (gw0 ~1470-1490) selection bar: GoToMessage (7), Forward (0, submenu: Forward 3, ForwardQuote 100, SpecialForward 104), Delete (4), overflow: SaveToDownloads 110, DownloadManagerAdd 102, CopyLink 107, Copy 106, Translate 109.
- Search > Downloads view (Components/pq0 ~1450): selection bar SelectBetween (210), speed (203), GoToMessage (200), DownloadManagerAdd (211), Forward (0, submenu 201...).
- Share sheet / forward (settings mf_*): category button (mf_category_button), contacts tab (mf_contact_tab), own folder tabs, multi choice, quote option; consumer class in jt / forward fragment (not mapped further).
- Notifications: direct reply and direct read buttons, inline reply, popup read (settings section 10); toast overlay (section 11).

## E. Every route to the Download Manager
1. Chat list three-dot popup item "DownloadManager" (A1 download_manager, id 15, msg_download_manager) -> new m70 (o40:325). By default in main list order it is near the end; the user can drag it above `--more-top--` to make it an action-bar icon.
2. Bottom-bar Chats tab long-press/swipe-up -> Quick Links popup, if "download_manager" link added (zt0 245).
3. Home-screen/quick-link deep handlers reuse the same ld entry (ld0/rt0); Telegraph Settings quick link editor iw1 adds it.
4. From queue manager u70 (opens m70 with queue bundle, u70:103).
Adding to it (not opening): message menu (A6 download_manager, qn 261), chat multi-select (404), shared media (111), file manager (102), search Downloads view (211). Several queues: sheet DownloadManagerSelectQueue (jt 32295); DownloadManagerAddZero toast when nothing downloadable.
Inside m70 (m70:406-427): title DownloadManager, queues button `ic_queue` (1002), overflow: Start (1003, msg_start), Stop (1004, msg_cancel), StartAll (1005), StopAll (1006), DeleteDownloaded (1007, msg_delete), DeleteAll (1008, msg_delete_forever), QueueSetting (1009, msg_settings).
Separate official download button: action bar item 18 "DownloadsTabs" with animated download_progress/finish icon, added after `--more-top--` only when main_page_show_downloads (default false), visible while there are unviewed/active downloads (x60 14382, 5523); tap opens the search Downloads tab (o40:168), NOT the Download Manager.
No drawer: this build uses the bottom tab bar; no drawer/side-menu route was found (UNKNOWN whether an old drawer layout exists).
