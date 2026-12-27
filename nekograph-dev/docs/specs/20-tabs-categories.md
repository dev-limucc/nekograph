# 20 - Chat-list tabs and categories
Sources: apk/telegraph-src/sources/org/telegram (messenger/: qt, w40, xw, w5, lu, u2, pd; ui/: x60 = DialogsActivity, Components/FilterTabsView, hb, pc, kc). `A/` = app/TMessagesProj/src/main/java/org/telegram.
Entry points are in 01-entry-points.md; settings rows in 00-settings-tree.md.

## 1. Tabs are local folders
A tab is a DialogFilter. localType 0 = cloud folder; 100..110 = local tab with id 10000..10010. Cloud "All" = id 0, label FilterAllChats; it is NOT shown in this bar.
Stored: table dialog_filter(id, ord, unread_count, flags, title, icon, local, show) (xw:678, w5:344).
Flags: 1 contacts, 2 non-contacts, 4 groups, 8 channels, 16 bots, 32 hide muted, 64 hide read, 128 hide archived. show bits: 1 main list, 2 forward picker (default 7).

| id | type | title | icon | ord | flags | shown by default |
|---|---|---|---|---|---|---|
|10000|100|All|chat bubble 💬|1|159|yes|
|10001|101|Unread|✅|2|223|yes|
|10002|102|Favorite|⭐|3|128|yes|
|10003|103|User|👤|4|131|yes|
|10004|104|Secret|🔒|5|128|no|
|10005|105|Group|👥|6|132|yes|
|10006|106|Channel|📢|7|136|yes|
|10007|107|Admin|👮|8|128|no|
|10008|108|Admin Group|👮|9|128|no|
|10009|109|Admin Channel|👮|10|128|no|
|10010|110|Robot|🤖|11|144|yes|
Icons: qt.c(); drawables via lu.I8 map, fallback folders_custom_active. Cloud folder uses its own emoticon, else 📁.

## 2. Membership (qt.g)
- Flag 128 drops archived. Flag 32 drops muted unless it has unread mentions. Flag 64 keeps only unread / marked unread / mention.
- User: bot -> flag 16; self or contact -> 1; other -> 2. Basic group and megagroup -> 4; broadcast channel -> 8.
- Favorite (102): only the explicit include list (favourites, see 23). The exclude list applies to types 0 and 102.
- Secret (104): encrypted dialogs only. Admin 107: groups+channels where creator or admin; 108 groups; 109 channels.
- Two extra checks on q3.Z/q3.Y chats: meaning UNKNOWN (INFERRED forum/monoforum); check on device with a forum in Admin and Group tabs.

## 3. Building the bar (x60:4400-4510)
- Take all filters except id 0, require show bit 1. If tabs_hide_local, keep only cloud folders (type 0) and "All" (100). If the only result is tab 100: no bar.
- Order = ord; reversed when RTL xor tabs_reverse_direction.
- Visible only if tabs_show; in Archive also needs tabs_show_in_archived_chats.
- Startup tab: tabs_default2; -1 = tabs_last_tab (default 10000), saved only from the main list (x60:2804).

## 4. Prefs (file "telegraph", w40:706-739)
tabs_show=true; tabs_show_in_archived_chats=true; tabs_hide_local=false; tabs_default2=-1; tabs_display_style=0 (0 top, 1 bottom); tabs_tab_style=0 (0 icon, 1 name, 2 both); tabs_tab_width3=1; tabs_infinite_swipe=true; tabs_reverse_direction=false; tabs_height=36; tabs_margin=24; tabs_badge_enabled=true; tabs_badge_type=0 (0 all, 1 muted only, 2 unmuted only); tabs_badge_count_dialogs=false (false counts messages); tabs_fill_selected; tabs_sort_unread2 = comma list of filter ids. Forward picker has its own mf_tabs_* set.

## 5. Look, badges, swipe
- Bar at top or bottom (x60:8271), 4dp side margins; icon-only with fixed width has none. Widths: icon 28dp; name = text; both = text+30dp; badge adds its width.
- Badge text is capped at 9999 unless counting chats. Tab 10000 uses the global unread counter; others the filter's own counter (archive has a separate one). No badges in forward mode. Computation: xw:10289-12555, 15785-16529.
- Swipe between tabs; with infinite swipe off, swiping stops at first/last (x60:11170-11215). On = wraps. A separate swipe_change_tabs pref exists: effect UNKNOWN; check the Dialogs settings page.

## 6. Long-press on a tab (menu "folder_options", editor in 21)
Default order: reorder, edit_folders, edit, delete, hide, sort_messages, read_all, mute_all, unmute_all, share.
| key | label | icon | shown / action |
|---|---|---|---|
|reorder|FilterReorder|tabs_reorder|>1 tab; drag mode in the bar|
|edit_folders|folders screen|-|opens FiltersSetupActivity|
|edit|edit folder|-|opens that folder's editor|
|delete|FilterDeleteItem "Delete"|msg_delete|cloud folders only, never All|
|hide|FilterHideItem|-|confirm "Are you sure you want to hide this folder?"; clears show bit 1|
|sort_messages|TabsSortUnread "Sort by unread messages" / TabsSortDate "Sort by last messages"|dialog_type_unread / ic_time|toggles per tab, stored in tabs_sort_unread2 (lu:17857, 19053)|
|read_all|MarkAllAsRead|msg_markread|marks every chat of the tab, incl. mentions and reactions; confirm string TabsReadAllAlert "Are you sure want to mark as read all chats?" exists (whether shown: check)|
|mute_all / unmute_all|Mute All / Unmute All|msg_mute / msg_unmute|all chats of the tab, with bulletin|
|share|LinkActionShare|msg_share|only shareable cloud folders (no type rules, no excludes)|
Items hidden in the editor are skipped. reorder, delete, hide cannot be hidden in the editor.
Folder settings: each row has "Hide/Show" (FilterHideShowItem) for main page and forward separately; local folders are labelled "Local Folder (No Sync)". Limit toast FoldersMaxCloud2 "You can't create more than %d folders."

## 7. Categories
Separate, manual grouping laid OVER tabs.
Data (pd:36, 93-113): categories(id, name, ordering, icon, tab_order=-1, tab_order_forward=-1), global to the app; category_dialogs(user=account slot, cat_id, did) per account.
Pseudo entries: -1 "Not Categorized" (complement of all categorized), -2 "All Chats", -3 "Add". Max 50 (toast "Can't add more than 50 categories.").
- Bar button: ic_categories, ic_categories_disable while a filter is active; shown only if some category is non-empty; hidden in hidden mode, forward mode 2 and passcode input (x60:2968-2976, 5487).
- Tap: picker sheet (kc) with All Chats and Add rows and a gear to the manager (o40:269). Choosing filters every tab (lu:17875, 18082, 29179); title subtitle shows the category name. Empty text DialogCategoriesEmpty. Choice saved in categories_last_open (-2 = All).
- Startup: categories_default (-3 last used, -2 all, -1 uncategorized, else id); applied only if it exists and is non-empty (x60:12795).
- Manager (hb, title DialogCategories): info button (DialogCategoriesListInfo), gear, FAB "Add", empty state. Tap a non-empty one = activate and close. Drag to reorder only in manual sort. Sort categories_sort_type: 0 manual, 1 by unread in unmuted chats, 2 by unread in muted chats (u2.c; INFERRED which is which, verify).
- Row remove: dialog AppName / AreYouSure / Delete, Cancel. Row settings sheet: Edit; Add chats (first choose show all / only uncategorized, then multi-picker); Remove chats (picker of members); Create cloud folder (empty category toast IsEmpty; folder limit toast; opens folder editor prefilled).
- Editor (pc): name field (DialogCategoriesName), icon grid of 95 drawables, Done. Empty name, "/" or the list separator in the name: 200ms vibrate + shake (pc:155).
- Other add/remove places: chat multi-select, chat preview sheet (toast DialogCategoriesAdded), profile menu (ProfileActivity), timeline filter, Quick Links app section.

## 8. Hook points in app/
- A/ui/DialogsActivity.java: updateFilterTabs :6800 (tab list), updateFilterTabsVisibility :7729, unread lookup :3550-3660, getDialogsArray :11175 (category filter), createView :3123.
- A/ui/Components/FilterTabsView.java: addTab :1402/:1421, finishAddingTabs :1451, onPageSelected :1308-1332.
- A/messenger/MessagesController.java: DialogFilter :1115, includesDialog :1146/:1162, selectDialogFilter :2341, sortDialogs :20631.
- A/messenger/MessagesStorage.java: dialog_filter schema :602, calcUnreadCounters :3532, saveDialogFilter :4440.
- A/ui/MainTabsActivity.java:383 openFoldersSelector. A/ui/FiltersSetupActivity.java: updateRows :640, createView :740.
Advice: keep local tabs in our own table, not in the cloud filter list, so sync can never delete or upload them.

## 9. Telegraph bugs - do not copy
- lv1:366: the "default category" summary checks the default-TAB pref (w40.C) instead of categories_default.
- Categories are global but membership is per account slot: another account sees empty categories; a new login in the slot INHERITS memberships (INFERRED).

## 10. Acceptance tests
1. Fresh install: bar = All, Unread, Favorite, User, Group, Channel, Robot; Secret and Admin tabs hidden.
2. Muted chat with unread and no mention: visible in All (flags 159 include 128|16|8|4|2|1; no 32).
3. Unread tab: reading a chat removes it; "mark unread" adds it.
4. Favorite tab is empty until a chat is favourited.
5. Show only All enabled: no bar.
6. Restart with default = last opened: same tab; opening Archive tabs does not change it.
7. Infinite swipe off: swipe right on first tab does nothing; on: wraps to last.
8. Badge type "unmuted only" ignores muted chats; "count chats" shows number of chats.
9. Sort by unread on one tab does not affect others and survives restart.
10. Hide a tab via long-press, confirm; it returns via folder settings Show.
11. Bottom placement moves the bar and its popup menu upward.
12. Category filter applies to every tab and shows subtitle; "All Chats" clears it.
13. Category button absent while every category is empty.
14. 51st category is refused with the toast.
