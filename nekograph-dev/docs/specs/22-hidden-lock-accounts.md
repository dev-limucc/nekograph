# 22 - Hidden Section, Lock Chats, Hidden Accounts, multi account
Sources (apk/telegraph-src/sources/org/telegram): messenger/{z5, i40, w40, w60, lu, ey, wx}; ui/{x60, g30, zt0, mu0, et0, Components/qg0, PasscodeActivity, TSettings*Activity, jt, ou1, g7}. `A/` = app/TMessagesProj/src/main/java/org/telegram.

## 1. Data and secrets
- pd table dialogs(id, user=account slot, did, fav, hidden, lock, private_read, private_typing, auto_download, bookmark_mid, block_send_message); z5 loads it into memory; included in settings backup.
- hidden counts only if a hidden passcode exists; lock only if a lock passcode exists.
- Three independent passcodes: hidden_key, lock_chats_key, hidden_accounts_key (+ _salt, _type, _use_fingerprint, pattern size), in SharedPreferences "telegraph". Stored as SHA-256(salt16+code+salt16); old unsalted MD5 upgraded on success (i40:729-761).
- _type: PIN (4 digits), password, pattern (min 2 dots accepted). Value mapping INFERRED 0 PIN / 1 password / 2 pattern.
- Attempt limit shared with app passcode (i40:948): from 3rd failure wait 5s, 10s, 15s, 20s, 25s (7th), 30s. Message TooManyTries.

## 2. Setup
Settings pages "Hidden Section", "Lock Chats", "Hidden Accounts": with no passcode, first an intro/create screen (CreatePasscode, EnterNewPasscode, ConfirmCreatePasscode; pattern: "Enter your new pattern" -> "Confirm", mismatch PasscodesDoNotMatchTryAgain / PatternDoNotMatch). With one set, the page asks for it first (TSettingsHiddenSectionActivity.W()).
Page rows: change passcode, switch PIN/password/pattern, fingerprint (default ON), access type, fake name, show in forward, notifications, LED/vibrate/sound, disable (DisablePasscodeTurnOff / AreYouSure). Forgot passcode row exists (ForgotPasscode, PasscodeReinstallNotice).
Feature used before enabled: dialog title TelegraphHelp, buttons GotoSettings / Close (g7): HiddenAccountsDisabled, LockChatsDisabled "Lock Chats feature isn't enabled. Please enable it from Telegraph Settings > Lock Chats.".
After first hide: tip TutorialHiddenMode "To access to the hidden section, use this way: %s ..." (contacts variant TutorialHiddenModeUser).

## 3. Entering / leaving the Hidden Section
Access type hidden_access_mode2 (only when not already inside; g30:30-100, x60:5873-6075):
0 long-press floating button (default), 1 long-press search, 2 long-press lock button, 3 long-press action bar, 4 long-press main menu button.
Entry (x60:2915-2965):
- no passcode required (empty, or hidden_without_password) -> enter at once;
- pattern type, or full-page mode (hidden_passcode_mode), or no inline field -> full passcode screen;
- else inline field in the title bar (hint EnterYourPasscode, IME Done) plus biometric prompt if enabled. Wrong code stays.
Inside: subtitle "Hidden"; only hidden chats listed; categories button gone.
Leave: system Back in main list (x60:12333), or account switch (LaunchActivity:1291). Nothing else found: it STAYS OPEN after backgrounding / screen off (verify).

## 4. What "hidden" covers
| surface | behaviour | source |
|---|---|---|
|chat list, tabs|excluded outside mode|lu:17872-18140, 29176|
|forward list, share sheet|excluded unless hidden_show_in_forward|x60, vt0:2692, 3174|
|search (chats, messages, contacts, global)|excluded|bz:232-302, lz:187, xw:6238-7997|
|contacts screen|excluded; selection action Hide/Unhide contacts, confirm "Are you sure want to hide %d contacts?"|ContactsActivity:814, rz|
|people pickers (add members etc.)|excludes hidden and secret|r52|
|launcher shortcuts, frequent hints|never for hidden or locked|MediaDataController:4125, 4254|
|on hide|existing notifications of the chat are removed|z5.j|
|profile|HideDialog / UnHideDialog in menu|ProfileActivity:9728|
Notifications (ey:21081-21140): shown only if hidden_show_notification (default true); text is "You have new message (Hidden)" or, if fake name set, fake name as sender with generic "message" text; separate LED (default green), vibrate, sound. In-app toast/popup follows the same flag (wx:130).
Call screen, widgets, Android Auto/Wear, Recents thumbnail, media gallery, storage usage list, Downloads: UNKNOWN - check each on device; ours must cover them.

## 5. Lock Chats
- Toggle: chat settings "Lock Chat" (see 23). Locked chats stay listed; last-message preview is replaced by "Locked Chat" (LockChatsText, if lock_chats_text_enable, else empty; thumbnails hidden) (b3:32113).
- Opening shows the passcode view over the chat (jt:16230); fingerprint if enabled. Back leaves the chat.
- Peek/preview disabled for locked chats; per-chat settings of a locked chat ask the passcode first.
- Notification: "You have new message (Locked)" style (LockChatsYouHaveNewMessage).
- Relock: asked on every open (INFERRED, no unlock timeout found; verify).

## 6. Hidden Accounts
- Account flag visible (default true). Lists show only visible accounts, or only hidden ones while in hidden-accounts mode (title "HiddenAccounts").
- Reveal/conceal: long-press "Add account" in the switcher popup, or long-press the FAB in Manage Accounts. No passcode set: nothing happens. hidden_accounts_without_password: toggles at once; else passcode screen. In the mode that row reads "Hide" (msg_topic_close).
- Hide an account: account popup -> Hide / Unhide (msg_hide/msg_unhide). Not set up -> HiddenAccountsDisabled dialog. First time shows "By touching and holding the add account button, you can either show or hide hidden accounts."
- Notifications of hidden accounts only if hidden_accounts_show_notification.
- hide-on-back: when app goes to background while a hidden account is current, it switches to a visible one (un0:15-30).

## 7. Multi account
Prefs: multi_account_show_name_in_title=false, sort_type=true (manual), numbering_list=false ("1 Name"), max_active_count=10, start_active_count=10. Sliders 0..100. Lowering max below active count asks restart.
- Order: by login time, then manual order if enabled.
- Startup activates min(accounts, start, max); when activating beyond max, one not "always active" account is deactivated (oldest/newest rule INFERRED; verify).
- Switcher (long-press Profile tab): Add account, rows with 34dp avatar + unread badge, ring on current.
- Account popup: Set/Remove default (ic_home, "App will start in this account."), Always active Enable/Disable, Deactivate (only if active, not current, not always-active), Turn Off / Turn On account (confirm "Are you sure want to turnoff account? ... internet connection will be interrupted..."), Add shortcut (With Avatar / Without Avatar), Change name (local display name), Account theme (Default / Select), Hide/Unhide, Log out (msg_leave, red).
- Manage Accounts (MultiAccountManage): search, info (MultiAccountManageInfo), FAB Add, empty ListEmpty, active and other sections, tap switches, long-press avatar side = preview, else drag to reorder.
- Official app/ has MAX_ACCOUNT_COUNT = 4 (A/messenger/UserConfig.java:29): all of the above beyond 4 needs raising it and auditing per-account arrays.

## 8. Weaknesses - ours must be better
1. Fast single SHA-256 over a short code in plain prefs: use PBKDF2/Argon2 with a Keystore-wrapped key; min 4 digits / 4 dots.
2. Chats, flags, cache are plaintext: hiding is UI only. Say so, or encrypt our flag table.
3. No relock on background: relock on stop/screen off, add FLAG_SECURE in hidden mode and locked chats.
4. Flags keyed by account SLOT: clear them on logout (INFERRED Telegraph does not) and key by user id.
5. One filter check scattered over many surfaces: put a single isHidden() at the data layer and test each surface.
6. Settings backup carries the flags: exclude or encrypt.

## 9. Hook points in app/
- A/messenger/MessagesController.java sortDialogs :20631; A/ui/DialogsActivity.java getDialogsArray :11175, onBackPressed :7271, createView :3123.
- A/ui/Adapters/DialogsSearchAdapter.java filterRecent (:538), searchDialogsInternal :965, searchDialogs :1099; SearchAdapterHelper mergeResults :424; MessagesStorage localSearch :19383.
- A/ui/Components/ShareAlert.java fetchDialogs :2885, searchDialogs :3395; A/ui/ContactsActivity.java :250; ContactsAdapter :542.
- A/messenger/NotificationsController.java processNewMessages :1090, getStringForMessage :2565, showOrUpdateNotification :4180, showExtraNotifications :4905 (Wear/Auto).
- A/messenger/MediaDataController.java buildShortcuts :5001, loadHints :5194.
- A/ui/ChatActivity.java createView :3641; A/ui/Components/PasscodeView.java setDelegate :1090, onShow :1428; A/ui/Cells/DialogCell.java buildLayout :1299.
- A/ui/MainTabsActivity.java openAccountSelector :679; A/ui/LaunchActivity.java switchToAccount :1227, onPause :6918, onPasscodePause :8413.

## 10. Acceptance tests
1. Without a passcode, "Hide" shows the setup dialog and hides nothing.
2. Hidden chat is absent from list, every tab, search (name and message text), share sheet, contacts, shortcuts.
3. Its notification reveals neither name nor text; with fake name it shows that name.
4. Each of the 5 access gestures works only when selected.
5. 3 wrong codes: 5s wait; survives app restart (ours).
6. Home button then return: hidden mode closed (ours).
7. Locked chat: list shows "Locked Chat"; open needs code; no peek; tapping its notification needs code.
8. Hidden account absent from switcher; long-press Add account reveals after code; backgrounding switches away.
9. Log out, log in another user in the same slot: nothing hidden/locked/favourited.
