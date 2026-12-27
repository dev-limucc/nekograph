# 34 - Timeline and Hashtags+

Refs: T = apk/telegraph-src/sources/org/telegram. O = app/TMessagesProj/src/main/java/org/telegram. Entry points: spec 01; owner bar geometry: spec 30.

## 1. Entry points (both screens)
- Drawer/menu items: Timeline (msg_timeline, x60 id 14), Hashtags+ (msg_hashtags, id 21); also o40:292-296.
- Option "Add To List Of Chats" (timeline_add_to_chats / hashtags_add_to_chats, default false): pseudo rows in the chat list titled "Timeline" / "Hashtags+" (lu:2100-2110). Tap opens screen (x60:1063-1069).

## 2. Timeline (ui/m12, extends jt, read-only feed; no input)
### Source
Channels only (broadcast, not megagroups, not restricted), main list only (folder_id==0), excluding hidden/locked dialogs (c50:88-120). Data is LOCAL: messages_v2 rows of those channel ids, ORDER BY date DESC, mid DESC, pages of 31 (tu:112). No network fetch found; uncached posts do not appear until the channel syncs (INFERRED; check offline and after a fresh login). Ads/sponsored loader present: do not copy.
### Filters
- Owner bar (3 cells): "All channels" / "Your channels" (creator or admin) / "Other channels". Default pref timeline_default_type=0. Header shows the choice. Button msg_view_file on bar toggles it (INFERRED).
- Menu 1001 categories (icon ic_categories, or ic_categories_disable when a category is active): category picker (spec 20); shows category name.
- Menu 1002 Settings -> Timeline settings.
### Display
pref timeline_direction: 0 = "Top To Bottom" or 1 = "Bottom To Top" (code: reversed = value 1; which label is 0: check settings nw1). Messages show channel name/avatar as in a multi-source chat. Title "Timeline". Empty: "No channel messages here yet...". First open shows a tutorial popup (tutorial_time_line) on the back button.
Tapping name/message -> open source channel at that message: INFERRED, check. Read state: whether viewing marks channels read UNKNOWN (ours: do not mark read).

## 3. Hashtags+ (ui/jj0, list screen)
- Title "Hashtags+". Header: 1 Info, 2 Settings. Floating "+" (msg_filled_plus).
- "+": dialog "Hashtags+" with single-line field "Name" -> adds. Limit 1000: "Can't add more than 1000 hashtags." (ma0:470-495). Duplicate/empty/leading-# handling UNKNOWN; ours: strip #, reject empty and duplicates.
- Tap row: opens hashtag results screen (tc0, args type=3, hashtag) (hj0:110-170). What it searches (local vs public global search) UNKNOWN; verify on device.
- Row menu: Change, Remove; delete confirmation "Are you sure" / Delete, Cancel.
- Reorder: long-press drag (ItemTouchHelper) in manual sort only; otherwise "Set the sort type to manual first." Order saved on leaving (jj0:182-188).
- Sort Type (pref hashtags_sort_type): 0 Manual, 1 Name. Direction pref hashtags_direction=0: affects results feed (INFERRED).
- Empty: "There are no hashtags." List footer: "To add a hashtag to the list, touch the circle button. To rearrange the hashtags, tap and hold them, then move them up or down."

## 4. Data model
Hashtags: per-account SharedPreferences file "graph_hashtags", key hashtags_list = JSON array of [name, number] pairs (messenger/ce:20-57; number meaning UNKNOWN, constructed with 0). Ours: same shape under our own name; include in backup.
Timeline: no storage of its own.

## 5. Hooks (ours)
Timeline: a new read-only feed; either a ChatActivity mode in O ui/ChatActivity.java (createView :3641, chatListView :4710) or own fragment with ChatMessageCell list; storage query belongs beside O messenger/MessagesStorage (table messages_v2). Hashtags: own fragment; results via O ui/ChatActivity openSearchWithText :4086 style or the official hashtag search. Drawer entries + chat-list pseudo rows: spec 01/23.

## 6. Acceptance tests
1. Two channels (one owned) with posts: All shows both by date; Your only owned; Other only the other.
2. Group and archived/hidden/locked channel messages never appear.
3. Airplane mode: cached posts still shown; scrolling loads older pages without duplicates.
4. Category filter limits to its channels; icon changes; clearing restores.
5. Direction setting reverses order and keeps scroll at newest.
6. Add 3 hashtags, reorder, restart: order kept. Switch to Name: sorted, drag shows the error.
7. Change and Remove work; empty state after removing all.
8. No unread counters change after browsing the timeline.
9. No ads anywhere.
