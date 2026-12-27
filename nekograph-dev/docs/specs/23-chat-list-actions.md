# 23 - Chat long-press, multi-select, preview, chat settings, favourites
Sources (apk/telegraph-src/sources/org/telegram): ui/{x60, o40, ou1, nu1, Components/oo}, messenger/{z5, w40}. `A/` = app/TMessagesProj/src/main/java/org/telegram.

## 1. Selection menu (x60:13960-14135)
Built from the "dialog_options" layout (21): first always Select all (msg_check_all), hidden items skipped, items past index dialog_operations_more (default 4) go to overflow.
| key | label | icon | visible when |
|---|---|---|---|
|favorite|Add to favorites / Delete from favorites|msg_fave / msg_unfave|"Add" if any selected is not favourite|
|pin|pin/unpin|msg_pin/msg_unpin|official rules; limit toast PinFolderLimitReached|
|mute|mute/unmute||official|
|delete|delete||official|
|archive|archive/unarchive||official|
|read|MarkAsRead||any unread; hidden for muted-forum-only selection|
|clear|ClearHistory||official|
|block|BlockUser||only if every selected is blockable|
|add_to_folder|||tabs visible and some folder accepts|
|remove_from_folder|||current tab is a cloud folder|
|add_to_home|AddShortcut|msg_home|adds one launcher shortcut per chat, exits selection|
|add_to_category|category picker (with Add row)|msg_category_add|
|remove_from_category||msg_category_remove|single selection that is in a category|
|add_to_group|AddToGroupChannel|msg_addcontact|only users selected; picker titled DialogsAddUsersTitle|
|hide|HideDialog / UnHideDialog|msg_hide / msg_unhide|"Hide" if any not hidden|
|copy_link|CopyLink|msg_link|every selected has a public username; copies one https link per line, bulletin|
|clear_cache|||single, not locked|
|settings|ChatSpecialSettings "Chat Settings"|msg_settings|single|
|preview|Chat Preview|msg_chat_preview|single, not locked|
Some special selections (flag z8, meaning UNKNOWN: check with forum/community chats) hide favorite, hide, add_to_home.
Dispatch: o40:~230-245 -> x60.g4.
Hide action: needs Hidden Section enabled (else setup dialog); toggles each chat, reloads, then a delayed tip (1s) on how to open the section (x60:10250).

## 2. Favourites
z5 fav flag per chat; favourite chats are the include list of the Favorite tab (10002). Toggle from: selection menu, preview sheet, profile. Purely local, no effect on ordering elsewhere (INFERRED). Saved Messages can be favourited (INFERRED).

## 3. Chat preview
chat_preview_type2 (default 4): 0 Disabled, 1 Only Telegram, 2 Only Telegraph, 3 Both, 4 Telegraph instead of Telegram. Optional vibration chat_preview_vibrate. One-time tip "To show more options, touch and hold on user avatar." (tip_chat_avatar).
- Long-press on the AVATAR area (not the row) previews when value is 1, 3 or 4 (x60:7372); row long-press stays selection. Value 2: preview only from the menu item (INFERRED).
- Value 4 or a search result: Telegraph sheet (Components/oo); else official peek popup (x60:14870-14935).
- Never for locked chats; hidden chats only while in hidden mode.
Sheet rows: Open (msg_open_chat), Pin/Unpin, MarkAsRead (msg_markread), Clear history / Clear cache (msg_clear), Leave channel/group (msg_leave) or Delete chat (msg_delete), Mute/Unmute, Add/Delete favorite, Add to category (toasts DialogCategoriesAdded / DialogCategoriesEmpty), Hide/Unhide.
Confirms (title AppName, OK/Cancel): AreYouSureClearHistory, ...Channel, ...Group, ChannelLeaveAlert, MegaLeaveAlert, AreYouSureDeleteAndExit, AreYouSureDeleteThisChat. Pin limit is checked.

## 4. Per-chat settings (ou1, title "Chat Settings")
Opened from: selection menu, chat header menu (skips lock prompt), deep link chat_settings. A locked chat asks its passcode first (Back closes).
Action bar: back, reset (ic_reset, "Reset this section settings"; what it clears is UNKNOWN - check on device).
| row | control | behaviour |
|---|---|---|
|Lock Chat (+ LockChatsLockInfo)|checkbox|no lock passcode -> "Lock Chats feature isn't enabled..." dialog; else toggle, refresh list, clean shortcuts|
|Block sending message|checkbox|info "Preventing you from sending messages to this chat. Helps to prevent messages from being sent by mistake."; send is blocked in chat|
|Chat background|Default / Select|shows "Custom" when set; this chat only|
|Auto download media|multi-check|bits 1 photo, 2 voice, 4 video, 8 files, 16 music, 32 GIF, 64 round video; none = NoMediaAutoDownload|
|info|-|"Auto download this chat media."|
Data: columns lock, block_send_message, auto_download in pd dialogs (22 §1). String BlockSendMessageEndInfo "Are you sure want to unblock sending message?" implies a composer "Unblock sending message" button with confirm (INFERRED; check).
Ours: show a visible bar in place of the input when blocked; also block share-sheet, forward, inline reply from notification, Auto Answer.

## 5. Hook points in app/
- A/ui/DialogsActivity.java: action ids :707-717, showOrUpdateActionMode :10169, updateCounters :9909 (visibility), performSelectedDialogsAction :9306-9310, showChatPreview :8471 (peek + menu).
- A/ui/ActionBar/BaseFragment.java presentFragmentAsPreview :815 / WithMenu :819.
- A/ui/ProfileActivity.java createActionBarMenu :12994. A/ui/ChatActivity.java createView :3641 (header item, blocked composer).
- A/ui/Components/ShareAlert.java :2885 (send block). New: ChatSettingsFragment, ChatFlagsStore (keyed by user id + dialog id).

## 6. Acceptance tests
1. Long-press a row: selection with Select all first and 4 primary items, rest in overflow.
2. Mixed favourite/non-favourite selection shows "Add to favorites" and favourites all.
3. Unfavourite removes the chat from the Favorite tab at once.
4. Add to group appears for users only; copy link only when all are public.
5. Settings and preview disappear with 2+ selected.
6. Preview type 4: long-press avatar opens the sheet; row long-press selects. Type 0: avatar long-press selects.
7. Locked chat: no preview, no clear cache; its settings ask the code.
8. Block send: typing, forwarding into, sharing into and notification reply are all refused; unblock asks confirmation.
9. Auto download with all bits off downloads nothing in that chat even if global auto-download is on.
10. Delete from the preview sheet asks the matching confirmation.
