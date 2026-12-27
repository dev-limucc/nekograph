# 21 - Icon/menu editor and Quick Links
Sources (apk/telegraph-src/sources): org/telegram/ui/{nk0, lk0 (adapter), mk0 (drag), kc0, iw1, gw1, hw1, st1, yv1, zt0}, p114lPt6/n (icon store), messenger/{ld, kd, pd}. `A/` = app/TMessagesProj/src/main/java/org/telegram.

## 1. One editor, many icon sets (nk0(setName))
| set | title key | entry | cannot be hidden |
|---|---|---|---|
|dialog_options|DialogOperationItems|Dialogs settings|mute, delete, read|
|folder_options|FolderOperationItems|Dialogs settings|reorder, delete, hide|
|main_page_icons2|MainPageIcons|Dialogs settings|-|
|message_options|MessageOperationItems|Chat settings|copy, copy_link, poll_unvote, poll_stop, todo_edit, todo_add, edit, reschedule, report, delete|
|message_multi_options|MessageMultiOperationItems|Chat settings|edit, copy, delete|
|chat_page_icons_1|ChatPageIcons|Chat settings|search, delete|
|chat_page_icons_2|ChatPageTelegraphIcons|Chat settings|-|
|direct_operation_icons / _out|MessageDirectOperations / Out|Chat settings|-|
|shared_media_items|SharedMediaItems|Profile settings|-|

### Defaults (order; "_" prefix = hidden by default)
- dialog_options: favorite, pin, mute, delete, archive, read, clear, block, add_to_folder, remove_from_folder, add_to_home, add_to_category, remove_from_category, add_to_group, hide, copy_link, clear_cache, settings, preview. "More" divider after 4th (dialog_operations_more=4).
- folder_options: reorder, edit_folders, edit, delete, hide, sort_messages, read_all, mute_all, unmute_all, share.
- main_page_icons2: search, categories, lock, night_mode, space, _new, saved_messages, _bots, settings, proxy, archive, space2, timeline, hashtags, favorites, games, qr_scanner, browser, ai_bot, download_manager, files, screen_light, space3, id_finder, online_contacts, contacts_changes, special_contact, contact_tracker. Dividers: main_page_icons_more_top=3, _more_down=20.
- message_multi_options: save, edit, tag_message, copy, forward_menu, _forward, _quote_forward, _special_forward, delete, share, add_to_download, favorite, _save_to_cloud, copy_link, translate.
- shared_media_items: media, photos, videos, gifs, files, links, audios, voices, round.
- Other sets: p114lPt6/n.java:30-200.

## 2. Screen behaviour
- Action bar: back, info button (Info), reset button (ic_reset, "Reset this section settings").
- Rows: items (icon + label), help row ItemsEditHelp "To hide items, touch them. To rearrange the items, tap and hold them, then move them up or down."; the message_options-type sets may add a "Summary" switch row (lk0: summarizeButtonRow).
- Tap toggles visibility (hidden = 40% alpha). Locked items ignore taps silently.
- Long-press drag, one adjacent step at a time (mk0). Dividers are draggable rows: "--more--" (dialog, message_multi, main page) and "--more-top--" (main page only).
- main_page_icons2 constraint: top divider index <= 3 and bottom divider >= top+3, otherwise the move is rejected.
- Divider meaning: items after "--more--" go to the overflow submenu; main page: before top = action bar, between = menu, after = more (INFERRED for main page; check on device).
- Save happens only when the screen is destroyed and something changed (nk0.onFragmentDestroy): per item (ordering, show) into a table named after the set; main_page_icons2 and dialog_options post a refresh notification.
- Info button shows the help row animated at top (kc0:136-142, INFERRED).
- Reset: dialog AppName / "Are you sure you want to reset this section settings?" / Reset (red) / Cancel (kc0:127-134).
- No live preview. A second entry renders nk0 inside another component (Components/ok0:144/192): purpose UNKNOWN (likely in-context quick edit).
Store API: p114lPt6.n.c(name) returns ordered names, hidden ones prefixed "_"; every menu builder iterates it and skips "_".
Data model for ours: menu_layout(set, name, ordering, show); unknown new items append at end, removed ones are ignored.

## 3. Quick Links popup
- Open: long-press (or swipe up) the Chats bottom tab; an entry "Quick Links" (msg_settings icon) is in that popup and leads to the editor (zt0:814-960). Hint "Long tap to show quick links", pref quicklinkshint (set to 3 once used).
- Only items with show=true, ordered by ordering; folders open a sub-page with "Back" (ic_ab_back).
Types (ld/kd, st1/aw1):
| type | label | data | icon in add menu | action |
|---|---|---|---|---|
|0|Folder|-|msg_folders|sub-page|
|1|Space|-|photo_rectangle|gap/separator|
|2|Setting section|key|msg_settings|opens settings page|
|3|App section|key|msg_extention|opens screen|
|4|Link|url|msg_link|in-app browser|
|5|Chat|username|msg_chat|resolve and open|
|6|Bots|-|msg_bot|attach-menu bots list (INFERRED)|
Setting keys: general, dialogs, chat, forward, hidden, hidden_accounts, lock_chats, quick_menu, drafts, notification, toast_notification, contact_changes, timeline, favorite_messages, special_contact, storage, multi_account, anti_advertise, auto_answer (+ "comment" = rate/comment dialog). Unknown key opens settings root.
App keys: download_manager, file_manager, categories, time_line, hashtags, favorite_messages, games, ai_bot, browser, qr_scanner (asks CAMERA), delete_account, contacts, online_contacts, contacts_changes, id_finder, contacts_special, contact_tracker, calls, new_group, new_channel, new_secret.

Default list (pd:16-20): 1 chat "Graph Messenger" (GraphMessenger), 2 chat "Graph Messenger Tips", 3 setting "comment", 4 space, 5 download_manager, 6 file_manager, 7 favorite_messages, 8 categories, 9 contacts_changes, 10 id_finder, 11 contacts_special, 12 contact_tracker, 13 space, 14 Bots.
OURS: drop 1-3 (promotion) and anything we do not build.

## 4. Editor (iw1; subtitle "Quick Links" under "TelegraphSettings")
- Action bar: info (QuickLinksInfo), reset (ResetTelegraphSection; confirm flow INFERRED same as section 2). FAB msg_filled_plus "Add".
- Add -> type menu in order Space, Folder, Link, Chat, Bots, Setting section, App section. Setting/App show a list titled QuickLinksItemType; Chat asks "Insert username", Link asks for a URL; then name prompt QuickLinksItemName (not for Space and Bots). Buttons Add / Change. Success bulletin QuickLinksItemAdded.
- Validation: bad username bulletin QuickLinksItemUsernameError; link must be a web URL or start with tg://settings, tg://scanqr, tg://openmessage, else QuickLinksItemLinkError (yv1:110-116).
- Tap a row = show/hide; hiding a folder hides its children (iw1:62-80).
- Long-press drag reorders (hw1). Row buttons: settings (Change, set parent: "QuickLinksSetParent" list of folders or "None"; toast QuickLinksNoParent if no folder) and remove (confirm "Are you sure want to delete?" Delete/Cancel) (gw1).
- Deleting a folder moves children to root except types 0 and 3 (ld delete query): their parent id dangles. BUG - move ALL children to root.
- Saves order/show on leave.
Data: quick_links(id, name, icon, type, show, ordering, parent, data, data2) (pd:414).

## 5. Hook points in app/
- A/ui/MainTabsActivity.java:383-387 long-click listeners (Quick Links on Chats tab; folders selector already uses it: merge both in one popup).
- A/ui/DialogsActivity.java: action mode showOrUpdateActionMode :10169; createView :3123 (header icons).
- A/ui/Components/FilterTabsView.java tab long-press menu; A/ui/ChatActivity.java createView :3641 (header and message menus).
- New classes: ItemsEditorFragment(setName), MenuLayoutStore, QuickLinksStore, QuickLinksEditor.

## 6. Acceptance tests
1. Hide "pin" in dialog options, leave screen, long-press a chat: no Pin; reopen editor: dimmed.
2. Tapping "delete" there does nothing.
3. Drag an item below "more": it appears in the overflow.
4. Reset asks, then restores default order and visibility.
5. Killing the app before leaving the editor must not lose changes (ours: save on each change; Telegraph loses them).
6. Main page set: cannot drag more than 3 items above the top divider.
7. Long-press Chats tab shows visible quick links in order; folder opens with Back.
8. Add link "abc": refused; "https://example.com": added.
9. Delete a folder containing an app item: the item stays visible at root.
10. Hide a folder: its items disappear from the popup.
