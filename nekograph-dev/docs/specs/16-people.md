# 16. People: contacts tools, finder, mentions, member tools, profile extras (Telegraph behaviour spec)

Settings keys and defaults: 00-settings-tree.md sections 6 (Contacts), 14 (Contact changes), 15 (Special contacts), 3/General (online_indicator, user_avatar_open2, group_avatar_open2).
Entry-point order in main/menus: 01-entry-points.md. Multi-select basics: 11-multi-select.md.
Citations are class:line in apk/telegraph-src/sources/org/telegram (ui/ unless "messenger/").
Controllers in the original: contact changes = messenger/p4, contact tracker = messenger/s4, special contacts = messenger/k40. All three are per account.

## A. Where the screens open from
- Contacts page, rows above the list in this order: (0) official invite/new row, (1) official item, (2) Contact Changes, (3) Special Contact, (4) Contact Tracker (ContactsActivity:465-481, Adapters/ContactsAdapter).
- Main menu / quick links ids `online_contacts`, `contacts_changes`, `special_contact`, `contact_tracker`, `id_finder` (icons msg_online, msg_contacts_changes, msg_special_contact, msg_stats, msg_id_finder); drawer (x60:5410, 5850) has ID Finder.
- Telegraph settings > Contact Changes / Special Contacts / Contacts.

## B. Special contacts (screen tq1, adapter sq1)
### B.1 Screen
- Title "Special Contact"; action bar gear (msg_settings) opens the sound/vibrate/LED settings screen.
- Row 0: master switch "Enable special contact" with info text SpecialContactEnableInfo2 (says it drains battery). Key `special_contact_enable`=false (messenger/w40:905).
- Then the list of added users in order of date added (DB `ORDER BY date_added`), hidden (hidden-section) users skipped (tq1:339). Empty: "List is empty". Loading row while the DB loads.
- Each row: avatar (tap follows the avatar-tap setting, see H.3), name, status, gear button (edit what to notify) and remove button. Remove asks "Remove special contact / Are you sure" (sq1:100-134). Row tap opens the user (chat or profile: INFERRED).
- FAB (+, "Add"): opens contact picker (no username search, no bots) (x01:233-240). If list already has 500: bulletin SpecialContactFull.
### B.2 "What to notify" bottom sheet (tq1.A)
- Seven checkboxes + SAVE button. Bit values stored per user:
  1 Notify when online; 2 Notify when offline; 4 change avatar; 8 change name; 16 change username; 32 change phone; 64 read message.
- Defaults for a newly picked user: only "online" (j40(id,1)). Nothing is stored unless SAVE is pressed (w9:160-205).
- On save: REPLACE into table `special_contacts(uid, types, date_added=now)`; if the master switch was off it is turned on, the service is (re)started and the push connection is enforced (qf1:292, bh1/qf1 case 18).
### B.3 Other add points
- Contacts page, select exactly one contact > overflow "Add to special contact" (id 209, msg_special_contact) (rz:226).
- User profile overflow "Add to special contact" (id 103); the item is not shown when the user is already special (ProfileActivity:11018-11022, 6490).
### B.4 Triggers (messenger/ew:276-360, lu:13000-14077, ip:296)
- Online/offline: updateUserStatus whose status is Online/Offline; expires > now+5 s = online, else offline. "Recently/last week" statuses never notify.
- Avatar: updateUserPhoto. Text: empty photo "cleared avatar", `previous` flag "removed avatar", otherwise "add new avatar".
- Name/username: updateUserName. Phone: updateUserPhone. Read: the user reads my outgoing messages (read-outbox update).
- Never for myself; nothing while the master switch is off.
### B.5 Notification (messenger/k40)
- Channel `graph_special_contact`, title "Telegraph special contact", text "%name% become online" etc (SpecialContactNotify*), large icon = avatar, tap opens that chat in that account.
- Sound, vibrate, LED from settings (section 15). No sound/vibration while recording audio. "NoSound" = silent.
- One notification slot per (account, user, event type): a new one replaces the old. All 7 for a user are cancelled when their chat is opened (jt:27336 etc).
- If the user is in the hidden section: name shown as "H", no avatar, no tap action.
- Extra gate (k40:~120, same as messenger/ey:2300): the notification is shown only if "Show hidden accounts notifications" (`hidden_accounts_show_notification`) is on OR the receiving account is not hidden (17 §E).
### B.6 Original bugs, do not copy
1. The "change phone" checkbox is drawn from the username bit (tq1.A, bit 16 instead of 32), so it shows wrong state when re-editing.
2. Editing an existing contact appends it to the in-memory list again (w9 save adds without replacing): duplicate row until reload. It also moves to the end after reload because date_added is rewritten.
3. A username-only change reports "name changed" when "name" is on and "username" is off (ew).
4. Channels are built with a fixed vibration pattern, so per-setting vibrate/sound is unreliable on Android 8+. Build a proper channel per setting.
### B.7 Acceptance
1. Add user with default options, user goes online: exactly one "become online" notification; offline: none.
2. Enable all 7, re-open the sheet: the checkboxes match what was saved (phone independent of username).
3. Edit a contact 3 times: list still shows it once.
4. Open the chat: its special notifications disappear.
5. 501st add is refused with "Special contact list is full".
6. Master off: no notifications, no persistent service.

## C. Contact tracker (screen fz; log screen lz)
### C.1 List screen
- Title "Contact Tracker". Row 0 switch "Enable contact tracker" + ContactTrackerEnableInfo (battery warning); key `contact_tracker_enable`=false.
- Added users by date added; FAB + picks a contact (no bots); limit 500 ("The contact tracker list is full", b7:179). Row has remove button (no options button). Row tap opens that user's log. Hidden-section users are skipped.
- Adding saves immediately with types=3 (online+offline) in `contact_tracker_contacts(uid, types, date_added)` and switches the feature on if it was off (cz, fz:40-77).
- Removing deletes the user and their whole log (messenger/q4).
- Strings "Save online status"/"Save offline status" exist but no UI references them: per-user choice is not exposed. UNKNOWN whether intended.
### C.2 Recording
- Source: updateUserStatus for tracked users only, while enabled, never self. Table `contact_tracker(id, uid, type, date)`; type 1 = online, 2 = offline (lz pairs on type 2).
- The exact insert rules (duplicate suppression, which timestamp) could not be decompiled: UNKNOWN. Implement: insert on every real transition online<->offline, timestamp = server time of the transition (offline: was_online; online: now).
### C.3 Log screen
- Title = user name, subtitle "Contact Tracker". Actions: filter (ic_filter_list), clear (msg_delete, confirm "Are you sure want to clear this list?", deletes this user's rows).
- Filter sheet (single choice): Duration (msg_timeline, default), Online, Offline, All (msg_list). Duration shows paired rows: avatar + "Online date\ntime" and "Offline date\ntime" side by side with the elapsed time between them (Cells/w5:78-127); an unmatched online has an empty offline side. The other modes show one row per event "Online/Offline, <date> at <time>" (kz:55-75).
- Paged 50 rows, newest first. Empty: "List is empty".
### C.4 Background service (messenger/GraphTrackerService)
- Foreground service while special-contact OR tracker is enabled; ongoing notification (channel graph_special_contact) listing which of the two are on; tap opens the app with action opentrackerservice. Restarted by AppStartReceiver on "org.telegram.start.tracker" for Android < 8.
- On Android 14+ a foreground service type and time limit apply (onTimeout just stops it). We need a declared type and a graceful stop.
- Reality check: Telegram only sends status updates while connected; tracking is only as complete as the live connection.
### C.5 Acceptance
1. Enable, add user B; B toggles online/offline twice: 4 events, 2 duration rows.
2. Filter "Online" shows 2 rows. Clear empties the log but keeps B tracked.
3. Remove B: re-adding shows an empty log.
4. Disable both features: ongoing notification gone.
5. Log survives app restart and is separate per account.

## D. Contact changes (screen bz; recorder messenger/p4)
### D.1 Recording (p4:55-180)
Recorded from server updates for other users who are not bots:
| type bit | event | stored old/new |
| 1 | new profile photo | photo object |
| 2 | photo removed ("1") or cleared ("0") | previous photo |
| 4 | phone changed | old, new phone |
| 8 | name changed (updateUserName where username unchanged) | old, new full name |
| 16 | username changed | old, new |
| 32 | blocked | - |
| 64 | unblocked | - |
| 128 | contact added/removed (peer settings) | "1"/"0" |
- Saved only if the bit is in "Change Type" (`contact_changes_change_type`=127, so bit 128 is never saved and its texts ContactAdd/ContactRemove are dead) and the user passes "Contact Type" (`contact_changes_contact_type`): 0 all users, 1 my contacts, 2 mutual, 3 special contacts, 4 save nothing.
- Duplicate (same uid+type+date) is ignored. Row has `show`=1 (unread).
- Table `contact_changes(id, uid, type, show, date, old_data, new_data, photo)`.
### D.2 Screen
- Title "Contact Changes". Two views: "changed users" (default, one row per user with "Count : N" and unread mark; sorted unread first if `contact_changes_unread_first`, then latest date) and "all changes" (one row per event). Initial view = `contact_changes_default_show_type`.
- Action bar: filter icon (all-changes view only): All, Photo change, Photo remove, Phone, Name, Username, Blocked, Unblocked (single choice, uv:145-161). Overflow: "Delete all contact changes" (confirm), "Contact changes settings", "Show all changes"/"Show changed users" toggle.
- Event rows: user, description (UserAvatarAdd/Remove/Clear, NameChange "(old) to (new)", UsernameChange, UserPhoneChange, UserBlock, UserUnblock), "<date> at <time>", mutual icon if enabled; photo events show a thumbnail that opens the photo viewer.
- Users view: tap opens that user's own change list (same screen with `uid`) and marks their rows read; long press: "Delete this contact changes" (confirm).
- Events view: tap opens profile; long press sheet titled with the name: "Show user changes" (not inside a single-user list), "Show user profile", "Delete this change" (red, confirm) (xy, wi:255-280).
- Empty: "No changed contacts". Paged 50. Hidden-section users excluded.
### D.3 Acceptance
1. Another account renames itself: one "Name change" with old and new text.
2. Change username only: "Username change", not name.
3. Contact Type = mutual: a non-mutual user's change is not stored.
4. Open a user's list: unread mark clears; unread-first ordering works.
5. Delete one / delete per user / delete all each persist after restart.
6. Unchecking "Photo change" stops new photo rows, old ones stay.

## E. Contacts page additions (ContactsActivity, rz, Adapters/ContactsAdapter)
### E.1 Filter (overflow "Filter contacts", ic_filter_list; single choice, not persisted)
All; Mutual; Non mutual; Online (status expires in future, or in the server online map, plus self); Blocked (user in block list); "Contacts that probably blocked you" (status missing or empty, or deleted-like user: ContactsAdapter case 5); Premium; Non premium. Hidden contacts are always excluded. Applies to the alphabetical and the by-last-seen sort.
### E.2 Online Contacts
Same page opened with `onlineOnly`: title "Online Contacts", filter preset to Online (ContactsActivity:908, 1377).
### E.3 Selection mode (long press a contact; header count; official delete)
Toolbar: Select all (msg_check_all); Edit contact (one only); Hide/Unhide (msg_hide/msg_unhide; see 17 hidden section; one = instant, several = confirm "%d contacts"); Block/Unblock (icon/text follows whether selection is blockable; confirm); Delete.
Overflow: Share contacts (share sheet); Add to group or channel (pick chat, confirm AddToGroupAlertMulti "add %d users to %s chat?"); Add to editors (one; admin rights flow); Add to special contact (one); Add shortcut (home-screen shortcut per selected); Update device contact picture (confirm, bulk text with count).
There is also "Refresh" (msg_retry) in the page menu and "Select all" outside selection.
### E.4 Separate mutual contacts
`separate_mutual_contacts`=true: mutual users get an msg_groups mark next to the name in contacts, member lists, search and change rows (kc:513, ai1:951).
### E.5 Acceptance
1. Each filter shows the right subset with 1 mutual, 1 non-mutual, 1 blocked, 1 premium test contact.
2. Select 3, hide: they vanish from list and filters; unhide from hidden section brings them back.
3. Add 2 selected to a group: confirmation shows 2.
4. Switch off the mutual mark: icons gone without restart.

## F. Update device contact picture
- Entry points: contacts selection (bulk), profile overflow > "Profile Picture Items" submenu (id 130), media viewer overflow on a profile photo (id 31, PhotoViewer:8437). Writes the Telegram photo into the Android contact matched by phone.
- Errors: photo missing/not downloaded (Error1), contacts write permission denied (Error2), other failure (Error3). Bulk runs in a background thread with a blocking progress dialog. Users without phone/photo are skipped (INFERRED).
- Acceptance: with a device contact matching B's number, run it: the phone's contacts app shows B's avatar; denying permission shows Error2, no crash.

## G. ID Finder (screen oj0) and mention ID
### G.1 ID Finder
- One username field (no numeric-id lookup) + help text IdFinderInfo2. Validation as typed: leading/trailing "_" or bad char = invalid; starts with digit; shorter than 5; longer than 32. Then "Checking..." and account.checkUsername (debounced; delay UNKNOWN): free name = red "no username found", otherwise green "Id found".
- FAB arrow (Next): resolveUsername; user -> profile, group/channel -> chat.
- Action bar: "Add to group or channel" (msg_addcontact) and "Add to editors" (msg_admin_add): resolve, then dialog picker, then confirm (AddToTheGroupAlertText / AddToEditorAlert). Both only for users; other result: "no username found".
- Acceptance: type "ab" (short), "1abcd" (starts with number), an existing name (green, Next opens profile), a free name (red).
### G.2 Mention ID
- Format: hex(user id) + "_" + hex(access hash), lowercase (ProfileActivity:6678). An access hash is account-specific: an ID copied from another account may not work.
- Get it: profile overflow "Copy mention id" (id 122, ic_id), avatar long-press popup; "Share mention" (id 120, msg_shareout) asks for a display name ("Mention Name" dialog prefilled with the full name) and opens the share sheet with that name as a clickable mention (j70 case 22).
- Use it: composer text-selection toolbar (also in draft editor it1 and auto-answer editor) "Mention with ID" and "Mention from contact".
  - With ID: dialog, prefilled from clipboard if it parses as hex_hex or is a numeric id of a known user; buttons OK, Cancel, "Myself". Accepts plain numeric id only if the user is cached. Otherwise toast "This Mention ID is invalid".
  - From contact: contact picker (users only).
  - The selected text becomes the mention; with no selection a "Mention Name" prompt supplies the text (Components/zt:226, tt).
- Acceptance: copy ID of B, in a group select a word > Mention with ID > OK: sent message has a working mention; "zz_1" shows invalid toast; Myself inserts own mention.

## H. Member tools and profile extras
### H.1 Members list selection (vx, fx)
- Long press a member = select mode. Toolbar: Select between (msg_check_between), Select all (msg_check_all), Add to group or channel (ic_add_to_another), Delete/Unblock.
- Select all, when not everything is loaded: dialog "Load all members, then select all" (progress "Members Loaded x/y") or "Select only loaded members". Select between covers loaded rows between first and last selected, never the creator.
- Add to group: chat picker, confirm "add %d users". Delete: confirm SearchMembersMultiDelete (or ...Unblock in the removed list).
- Member filter (ic_filter_list; also a filter row in the profile member list): All, Administrators, Bots, Contacts, Mutual contacts, Deleted accounts, Premium, Non premium (ChatMembersFilter1-8). On supergroups changing it reloads from server.
### H.2 Remove all members with filter (ProfileActivity:6684, 11030-11040, 13265-13360)
- Profile overflow item, only for admins: supergroup needs ban and the second admin right checked by the app; basic group creator or ban right.
- Options: all Bots; all Contacts; all Mutual Contacts; all Deleted Accounts; all except Admins; all Premium; all Non Premium.
- Supergroup not fully loaded: "Load all members, then remove" (non-cancelable progress with Cancel button) or "Remove only loaded members".
- Self and admins/creator are never removed. Zero matches: "There is no filtered members". Else confirm with count, delete one by one (progress dialog when >200), then "%d filtered members removed".
- Ours: rate-limit and handle FLOOD_WAIT; report the real removed number (original reports the intended number).
### H.3 Member long-press popup in profile (ProfileActivity:7420-7465; same idea in vx:700-800)
Send message; Show messages (opens the chat filtered to that sender); Show media (shared media filtered to that sender); Copy username; "Promoted by <name>" (opens that user; only for admins promoted by someone else); Admin rights; official items (tag, set admin, permissions, remove); separator and "Invited by <name>" with avatar when the inviter is a different user.
### H.4 Avatar tap in lists
`user_avatar_open2` / `group_avatar_open2` (default 3): 0 nothing; 1 full-screen photos; 2 profile; 3 popup menu with Open profile, Avatar (if any), Stories (if any), Username (if any) (t4:30-60).
### H.5 Online dot
`online_indicator`=true: small circle beside user avatars in chat list, chat messages, contact/member cells: coloured = online, light grey = last seen recently, black = long ago, grey otherwise (string OnlineIndicatorInfo; drawn in Cells/b3, s1, n, p5). Never for bots/self (INFERRED).
### H.6 Profile
- Long press on the profile avatar/name opens a popup: title = creation date for chats; Copy (name); numeric id (tap copies); Copy mention id and Share mention (users); "Data Center" with subtext (only when there is a photo; tap copies "Data Center: DCn - city").
- DC table: 1 MIA Miami USA, 2 AMS Amsterdam NL, 3 MIA Miami USA, 4 AMS Amsterdam NL, 5 SIN Singapore (q.com3.c). DC also shown in message details.
- Overflow "Special items": Add to special contact, Add to group or channel, Add to editors, categories, Copy mention id, Share mention, Profile Picture Items > Update device contact picture.
- "Hide shared media section": setting section 22.
- NOT in Telegraph (AlfaGram list, 02): registration-date estimate (needs a local id->date interpolation table; show as "~month year", clearly approximate), "accept all join requests" (official messages.hideAllChatJoinRequests; add a button on the join-requests screen with confirm), chat statistics (official StatisticActivity; only expose where server allows). Behaviour of these: UNKNOWN, design ourselves.
### H.7 Acceptance
1. Group with 1 bot, 1 contact, 1 admin: "Remove all Bots" removes only the bot; admin survives "all except admins".
2. Member popup shows "Invited by" for an invited member and not for self-joined.
3. Show messages lists only that member's messages; Show media only their media.
4. Select 2 members > Add to group asks "add 2 users".
5. Each avatar-tap setting does its action; DC row copies text.
