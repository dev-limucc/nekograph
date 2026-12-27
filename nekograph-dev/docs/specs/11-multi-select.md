# 11. Multi-select everywhere (Telegraph behaviour spec)

Citations: class:line in apk/telegraph-src/sources/org/telegram/ui unless noted. jt=ChatActivity, qn=its action-bar handler, wy0=SharedMediaLayout,
gw0/vv0=full shared-media screen, pq0=SearchViewPager, x60=DialogsActivity, o40=its action handler, vx=ChatUsersActivity (members),
x32=TopicsFragment, m70=download queue screen, yq1=Special forward screen. Download-to-queue rules are in 10-download-manager.md.

## A. Common rules
- "Select between" (icon msg_check_between) appears in every list: it selects every item between the FIRST and LAST currently selected ones. It does nothing with fewer than 2 selected or if they are adjacent. Already selected items stay.
- Where available, "Select all" uses msg_check_all.
- Start with long press (official behaviour); then tap toggles. Back / X leaves selection.

## B. Chat messages
### B.1 Start, drag, limit
- Long press starts selection (official; the message menu on tap stays as configured). Press-and-drag over further messages extends/shrinks selection (official ChatActivity drag select; Telegraph-specific change: UNKNOWN).
- Limit 1000 selected messages (official: 100). At the limit the counter shakes and the phone vibrates 200 ms (jt:13194).
- Select between (id 403) works on the loaded message list; skips service rows/sponsored (message type < 2 or 20), includes incoming and outgoing, respects the 1000 limit (qn:216-255). Hidden in the special multi-chat screens until 2+ selected (m70).
### B.2 Action bar: user-configurable
- Items come from table message_multi_options (show + order), edited on the screen "Message multi operation items" (Telegraph settings > Chat; nk0 "message_multi_options"; search row messageMultiOperationsRow). Drag to reorder, "more" divider separates icons from overflow, items can be hidden. Number of icons before overflow: pref message_multi_operations_more, default 9 (w40:815).
- "Select between" is always first and not configurable (jt:12210).
- Defaults in order (name: shown):
  edit(1), copy(1), forward_menu(1), forward(0), quote_forward(0), special_forward(0), delete(1), add_to_download(1), share(1), favorite(1), save_to_cloud(0), copy_link(1), translate(1). Plus "save" (Save to downloads / music; shown, first position) and "tag_message" (shown, position 1-2), inserted by DB migrations (messenger/pd.java).
- Items:
| key | label / icon | id | rule and action |
|---|---|---|---|
| edit | Edit, msg_edit | 23 | only when exactly one selected and editable |
| tag_message | Tag message (label/icon/behaviour UNKNOWN here; belongs to message-tagging feature) | UNKNOWN | listed by default |
| copy | Copy, msg_copy | 10 | hidden if chat forbids copying. Copies text/captions of selected, chronological (reverse in secret chats), blank line between; if setting "copy_name" is on and more than one message, each is prefixed with sender name (qn:150-182). "Copied" bar. Ends selection |
| forward_menu | Forward, msg_forward | 409 | Telegraph multi-recipient forward (see B.3) |
| forward | Forward | 11 | standard forward |
| quote_forward | Forward quote, msg_quote_forward | 400 | forward variant (qn:182: mode 0 vs 1) |
| special_forward | Special forward, msg_special_forward | 405 | opens editor screen with all selected (skips unsent and type 17), where texts/links/captions can be edited or removed before sending (qn:191-215, yq1). If chat forbids forwarding falls back to plain forward mode |
| delete | Delete, msg_delete | 12 | standard delete dialog |
| add_to_download | Add to download queue, msg_download_manager | 404 | see spec 10 |
| save | Save to downloads / Save to music, msg_download | 25 | shown only when EVERY selected item is saveable and all are the same class (all documents, or music) (jt:11691-11702). Saves all with MediaController.saveFilesFromMessages (qn:402). Long press with exactly one selected: view/change file name before saving (ai.java cases 3,4) |
| share | Share file, msg_shareout | 69 | system share sheet with the files |
| favorite | Add to favorites, msg_fave | 22 | toggles each selected message in the local favourites (added if missing, removed if present) (qn:495-505); only forwardable, non-protected ones |
| save_to_cloud | Save to my profile/Saved Messages, msg_cloud | 407 | forwards all straight to Saved Messages (own id), no dialog (qn:296) |
| copy_link | Copy link, msg_link | 408 | requests the t.me link of every selected message and copies them all (channels/supergroups only) (qn:308-331) |
| translate | Translate message, msg_translate | 406 | translates the joined text of selected (needs copyable text) |
- Secret chats remove: favorite, forward, share, quote_forward, add_to_download, save_to_cloud, copy_link, translate; forward_menu becomes special_forward (jt:12175-12195).
- Combined groups (multi-chat view) remove edit, tag_message, favorite (and delete if not allowed) (jt:~12225).
### B.3 Multi forward
- Settings: "Multi choice forward" (several recipients can be chosen) and "confirmation before forwarding in multi-choice forwarding" (strings MultiChoiceForward, ForwardConfirmInfo); first-use tutorial explains that the default Forward button is the multi-choice one. Full picker behaviour belongs to the forward spec; not analysed here.
### B.4 Links
- No "extract all links" action exists. Related: copy_link (above), Special forward's "delete links" tools (LinkDelete* strings), shared media Links tab.

## C. Shared media
### C.1 Profile tabs (wy0)
- Long press item starts; limit 1000 (wy0:~2640).
- Action bar: count, Select between (110), Message details (116, single, saved-messages views), Go to message (102), Forward (121) with submenu Forward / Forward quote / Special forward, Pin/Unpin (103/104, where allowed), Delete (101), overflow (120): Save to downloads, Add to download queue (111), Copy link, Copy, Translate message (wy0:838-880, 1461-1495). Exact per-tab visibility of copy/translate/link: UNKNOWN.
### C.2 Full media/files screen (gw0/vv0)
- Bar: Select between (101), Message details (108, one item), Go to message (7), Forward submenu (3 / 100 quote / 104 special), Delete (4), overflow: Save to downloads (110, long press renames), Add to download queue (102), Copy link (107), Copy (106), Translate (109) (gw0:1400-1500).
- Filter (103): All / Downloaded / Not downloaded.
### C.3 Search results (pq0)
- Select between (210), download speed (203, premium, official), Go to message (200), Add to download queue (211), Delete (202), Forward (+ quote) (pq0:1435-1470).

## D. Chat list (x60)
- Long press starts selection (official). Telegraph adds to the bar: Select between (id 12, hidden until 2+ selected), Select all (6), Done (5) in the Telegraph selection mode (x60:14474-14482).
- Select between: all chats between first and last selected in the current tab/folder list, skipping the archive folder row (o40, id 12).
- Operations follow the configurable list "Dialog operation items" (table dialog_options), default order: favorite, pin, mute, delete, archive, read, clear, block, add_to_folder, remove_from_folder, add_to_home, add_to_category, remove_from_category, add_to_group, hide, copy_link, settings, preview, clear_cache (all shown). Each applies to all selected where it makes sense; per-item conditions when several are selected: UNKNOWN (belongs to chat-list spec).
- Selection limit: UNKNOWN (no explicit limit found).
- Bots: separate "Delete Selected Chats / by filter" screen (w5/x5, BotOperations* strings): filter, shows "Count: N", confirm, delete all matching.

## E. Forum topics (x32)
Select all (50), Select between (51), Delete (7), Hide/Show (12/13), overflow incl. Mark as read (8), Close (9), Restart (10) (x32:1630-1665).

## F. Contacts (ContactsActivity)
Selection bar: Select all (202), Edit (203, one contact), Hide (204, hidden-section feature), Delete (100), overflow: Add to editors (208), Add to special contacts (209), Add shortcut (210), Update contact avatar (211). Telegraph has no Select between here.

## G. Group/channel members (vx)
- Selection bar: Select between (5), Select all (6), Add to group/channel (4: copies the selected users into another chat), Remove or Unblock (3: trash icon for members, block icon for blacklist) (vx:3015-3060).
- Select all on big groups asks "Load all members, then select all" / "Select only loaded members" (MembersLoad1/2, fx:149).
- Confirmations: "Are you sure want to delete selected members?" / "...unblock selected users?".
- Also "Show member messages/media" single actions (not multi).

## H. Proxies (ProxyListActivity)
- Selection bar: Select all (25), Select between (23), Edit (24, one), Copy link (21), Re-check (22), Delete (0), overflow (100): Export to file (20), Share file (1) (ProxyListActivity:340-400). Copy/share/export apply to the selected proxies; delete asks confirmation ("Delete proxies").
- Screen menu (no selection): Import from clipboard/file, Export all to file, Copy all, Share all, Recheck all, Delete unavailable, Delete all (ids 11-18); sort type option.

## I. Favourites and other lists
- Favourite messages screen is a chat-style screen, so chat selection rules apply (assumed like m70; verify).
- Download queue screen: see spec 10 section 3.3.
- Special forward screen (yq1): Select between (403) plus Delete.
- Privacy / notification-exception user lists (me1): Select all (401), Hide/Unhide (402), Unblock (403), Select between.
- ki0: a user picker (premium "blocked non-premium" sheet) with only "Select all".

## Acceptance tests
1. Long-press a message, tap a message 30 rows away, press Select between: all in between selected, counter correct.
2. Select all 1000+ in a long chat via repeated select-between: stops at 1000 with shake + vibration.
3. Drag from a long-pressed message downward: range selects.
4. Select 3 texts > Copy: clipboard has 3 blocks separated by blank lines in time order; with "copy name" on, names are included.
5. Select 2 channel posts > Copy link: two t.me links in clipboard.
6. Select 4 photos/files > Add to favorites: all appear in favourites; repeat removes them.
7. Select 3 > Save to Saved Messages: 3 messages arrive there without a picker.
8. Select 5 documents > Save to downloads: 5 files in Downloads. Select document + text: no save item.
9. Select one file > long-press save: name dialog shown.
10. Settings > Message multi operation items: move "Delete" into "more" and hide "Share"; reopen chat selection: layout follows.
11. Special forward 3 messages, edit a caption, remove links, send: recipient gets edited versions.
12. Secret chat selection shows none of forward/share/favorite/copy link/translate/download.
13. Profile > Media: select 2 distant items > Select between > Delete / Forward / Add to queue each work on the whole range.
14. Full files screen: filter "Not downloaded", select between, Add to download queue: only those are added.
15. Search > Files: select several > Add to download queue / Delete / Forward.
16. Chat list: select 2 chats far apart > Select between selects the range; mute applies to all; Select all selects whole tab.
17. Members list: Select all asks load-all/loaded-only; Add to another group moves the selection; Remove asks confirmation.
18. Proxies: select between, Re-check, Copy link, Export to file, Delete all work on the selection.
19. Contacts: Select all > Delete asks confirmation and removes contacts.
20. Topics: Select between then Mark as read / Close / Delete.
21. Rotate the device or leave the chat while selecting: no crash, selection cleared on leave.
