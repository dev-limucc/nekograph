# 17 — Locks, hidden section, privacy tools

Settings keys, defaults and settings-screen rows: `00-settings-tree.md` §18 Lock chats, §19 Hidden section, §20 Hidden accounts, §21 Ad blocker, General and root rows. Not repeated here.
Sources are decompiled Telegraph classes under `apk/telegraph-src/sources/org/telegram/`. jadx inverts some conditions; such places are flagged.

## A. Shared passcode component (used by lock chats, hidden section, hidden accounts)
- Each of the three features has its OWN secret, separate from the app passcode and from each other: 4-digit PIN (type 0), text password (1) or pattern (2). Keys `lock_chats_key*`, `hidden_key*`, `hidden_accounts_key*`.
- Storage (messenger/z5 static methods; HiddenAccounts activity :144-161): SHA-256 over salt+code+salt with random 16-byte salt, hex. Legacy unsalted MD5 is accepted and upgraded on first success.
- Entry UI = the official passcode view in a "custom check" mode (ui/Components/qg0.p, delegate og0.C): PIN pad / password field / pattern grid, optional fingerprint button.
- Wrong code increments the SAME bad-try counter and back-off as the app passcode (i40.v: 5, 10, 15, 20, 25, 30 s "TooManyTries"), shared across all four locks.
- Pattern options per feature: vibrate, hidden path, hide error, grid size (picker 2..5 for lock chats, default 3). At least 2 nodes needed to save (LockChats activity :416,555). Pattern digits are also accepted in Persian numerals.
- Grid size cannot be reset while a pattern secret exists (changing it would make the pattern unenterable) (HiddenSection activity :186).
- Setup: opening a feature's settings with a secret already set first asks for it; with none set, shows an "enable" intro page (com9) → create screen (enter, re-enter; strings PatternEnterNew/PatternReEnter/PatternDoNotMatch).
- Disable feature: erases the secret. What happens to existing lock/hidden flags: they remain in the local `dialogs` table; effects are conditional on a secret existing for lock (see C). For hidden: UNKNOWN whether disable unhides all.
- Build note: give the salted hash a slow KDF (PBKDF2/scrypt); a 4-digit SHA-256 is trivially brute-forced.

## B. Passcode background (`show_passcode_background`, default true)
- When on and the current theme is flagged as dark-wallpaper capable (theme flag l7.f26980b0), the passcode screen shows the chat wallpaper with a translucent overlay, and PIN digits/labels turn white (Components/lg0:38, qg0:1683-1732). Two specific built-in theme/wallpaper ids are excepted.
- Off: plain theme-colour background. Applies to app lock and all section locks.

## C. Lock chats
Entry points
- Long-press chat → "Chat settings" (ui/ou1) → switch "Lock Chat" (info: LockChatsLockInfo). Also the Lock Chats settings screen.
- If no lock secret exists, toggling shows the dialog "Lock Chats feature isn't enabled" with "Go to settings"/Close (ui/g7); flag unchanged.
- Flag = `lock` column per (account, dialog) in local `dialogs` table. Toggle refreshes notifications and media cache.
Behaviour when a secret exists and the dialog is locked
- Opening the chat (ui/jt createView) or its profile (ProfileActivity createView) covers it with the passcode view; success reveals it, leaving cancels.
- Chat list: the message preview is replaced by "Locked Chat" if `lock_chats_text_enable`, else left blank (ui/Cells/b3).
- Long-press avatar preview is disabled for locked chats (x60 ~:7384); multi-selection with a single locked chat is flagged to restrict menu actions (x60 ~:3267; exact hidden items UNKNOWN).
- Notifications: text replaced by "You have new message (Locked)" (messenger/ey).
- Saved Messages can be locked (02-alfagram-features).
- Gaps in the original (close them): no gate established for global/in-chat search results, shared media opened from elsewhere, forward target preview, widgets, or the share sheet (UNKNOWN). The chat is built BEFORE the cover is drawn, so content may flash and messages may be marked read.
Acceptance tests
1. Without a secret, toggle Lock Chat → dialog, switch stays off.
2. Lock a chat: list shows "Locked Chat"; tap → lock screen; wrong code 5 times → 5 s wait; correct → chat.
3. Open the same chat from search, a notification tap, a t.me link and profile → all must ask.
4. Incoming message: notification hides text. Restart app → still locked.
5. Lock flag is per account.

## D. Hidden section
Hide / unhide
- Long-press chat (chat-list bottom sheet, Components/oo ~:420) or contact (ui/me1, u01, nz; contacts multi-select icon) → "Hide" → toast "Chat going to hidden section"; "Unhide" inside the section → "Chat removed from hidden section". Forum topics and channels included (dialog id based).
- Feature disabled → dialog "Hidden Section disabled ... Telegraph Settings > Hidden Section" (ui/g7). Info string also names the current access gesture.
- Flag = `hidden` column per (account, dialog). Hiding also removes that dialog's current notifications and rebuilds lists.
Filtering (messenger/z5: a session flag "showing hidden")
- Normal mode: hidden dialogs are absent from main list, folders, archive, contacts, forward/share list (unless `hidden_show_in_forward`; Components/dt0, jt0, vt0, lu.java:17874).
- Hidden mode: the same screens show ONLY hidden dialogs; subtitle/title "Hidden"; categories/tabs UI off.
Entering
- Gesture chosen by `hidden_access_mode2`: 0 long-press floating button, 1 search icon, 2 lock icon, 3 action bar/title, 4 main-menu button (ui/g30, x60:5873-6080).
- `hidden_without_password` → opens immediately. Else the passcode view; full page if `hidden_passcode_mode` or secret type is pattern; otherwise typed into the action-bar search field, and a matching code reveals the section (x60.j4, :11445).
- Fingerprint option available.
Leaving
- Back button (x60 ~:12336), switching account (LaunchActivity ~:1291), the close paths in x60.L3(false). Auto-exit on app going to background/screen off: UNKNOWN — build it (exit on background).
Notifications (messenger/ey)
- `hidden_show_notification` true: notification shown but anonymised: title = `hidden_fake_name` if set, else generic "hidden" name; text "You have new message (Hidden)". Own vibrate (0 default/1..4), sound and LED colour from §19.
- false: no notification, and hidden dialogs are excluded from the unread badge/counters (ey ~:595, 1242).
Also: settings export writes hidden/lock/block-send flags as JSON and re-imports them (z5.i/q) — codes are not part of that JSON.
Acceptance tests
1. Enable with PIN, hide a private chat, a group, a channel: gone from list, folders, archive, contacts, share sheet.
2. Each of 5 access modes opens it; other gestures do not.
3. Wrong PIN → stays; correct → only hidden chats; Back → normal list.
4. Message to hidden chat with show_notification on → fake name, no content; off → nothing, badge unchanged.
5. show_in_forward on → appears in forward list only.
6. Background the app while in hidden mode → must be normal list on return.
7. Global search, frequent contacts, direct-share shortcuts, recent-search and widgets must not leak hidden chats (original: not established).

## E. Hidden accounts
- Enable in §20 (own secret). Each account then gets "Hide"/"Unhide" in the account list menu (ui/mu0 :312, et0 :145-160). Without the feature → "You must enter passcode... enable in Telegraph Settings > Hidden Accounts" dialog. First use shows a one-time tip (`tip_hidden_accounts`).
- State per account: `visible` boolean in that account's user config (w60, default true).
- Reveal: long-press the "Add account" button in the account menu (ui/zt0 :540-565) or account list (ui/d :374). Already revealed → same gesture hides again. `hidden_accounts_without_password` skips the passcode. While revealed, the account list shows ONLY hidden accounts with subtitle "Hidden Accounts" (filters in zt0, oq1, mu0, UserInfoActivity: visible XOR reveal flag). The reveal flag is in memory only.
- `hidden_accounts_hide_on_back` (label "Hide when goes to background", ui/un0): on background, if the current account is hidden, switch to a visible account (master account if visible, else first visible) and clear reveal mode. If no visible account exists, nothing happens.
- `hidden_accounts_show_notification` default false: notifications of hidden accounts are dropped entirely (ey :2300, :12556; also the special-contact notifier k40:120).
- Edge: opening a notification/link for a hidden account while not revealed — UNKNOWN; require the passcode.
- Do not copy: hiding is not blocked for the current or last visible account.
Acceptance tests
1. Two accounts, hide B: B absent from drawer/switcher and from the launcher shortcuts and share targets.
2. Long-press Add account → passcode → only B; long-press again → only A.
3. Message to B: no notification by default; with option on, shown.
4. Use B, background app with hide-on-background → returns on A.
5. Attempt to hide the only visible account → refuse (improvement).

## F. Disable secret-chat requests (`privacy_disable_secret`, false)
- Root settings row. Incoming `encryptedChatRequested` for an unknown chat is ignored: no chat created, no notification (messenger/z00 ~:1184).
- It is NOT discarded on the server: the other side sees "waiting", and other devices of yours can still accept. State whether we send messages.discardEncryption (recommended, opt-in).
- Does not affect existing secret chats or starting your own.
Tests: (1) on → request from second account produces nothing; (2) off → normal; (3) existing secret chat still works with option on.

## G. Invitation blocker ("Advertise Blocker", `ad_blocker_*`)
- Purpose: other apps on the phone firing join-invite intents at Telegraph.
- Trigger (LaunchActivity ~:7952-8070): enabled and incoming VIEW intent with an http(s) path starting `/joinchat/`, or a `tg:` join link, not originated by Telegraph itself (internal marker extra). Sender = calling package, else referrer host; its app label is looked up.
- Type 0 "Selected" (default): per sender — previously blocked forever → block; "show forever" → pass; else dialog "One app sent invitation request... App name, Package name" with Show / Block / Show for ever / Block for ever. Type 1 "All": block without asking. (Code reads as inverted after decompilation; this mapping follows the string array order.)
- Blocking shows a toast "ad blocker is enabled. Invitation request blocked" + sender if `ad_blocker_block_notify`.
- Lists: prefs file `ad_blocker` with `block_<pkg>` / `show_<pkg>`; settings screen lists Blocked and Reliable apps, each with App info / Remove (removed app → "App removed"). Reset clears them.
- When the user is allowed to see it, the join sheet gets an extra warning paragraph (AdBlockerJoinTo, AdBlockerJoinToSender) saying another app sent it.
- Bugs/gaps not to copy: `https://t.me/+hash` links are not matched; unknown sender must be treated as external; referrer is spoofable.
Tests: `adb shell am start` with t.me/joinchat/X and t.me/+X and tg://join?invite=X → dialog with sender; "Block forever" → next one silent + toast; internal tapping of an invite link never triggers; list shows the entry and Remove restores the dialog.

## H. Scratch number (`scratch_number`, false)
- Own phone number shown as "########" in the settings/profile header rows (ui/ai1 :350,:467) and drawer (ui/oq1 :724). Cosmetic only: it is not hidden from other people, copy menus or other screens (e.g. change-number, session list: UNKNOWN). We should cover every place own number appears, including copy actions.
Test: enable, visit drawer, Settings, own profile, Saved Messages profile → no digits anywhere.

## I. Turn account off
- Menu item in the account list per-account menu (ui/mu0 :152): "Turn Off account" / "Turn On account"; confirm text TurnOffTelegraphInfo (whether a confirm dialog appears on this path: UNKNOWN; require one).
- Effect: if turning off an active account first sends account.updateStatus(offline=true); then stores `turnOff`=true in that account config, drops the push connection, and reports network unavailable.
- While off: every API request returns immediately without sending (ConnectionsManager :2249), updates are ignored (lu :10979), push payloads dropped (PushListenerController ~:1014), pending-update processing skipped (lu :7649).
- UI: header bar strip "Account is turned off." with tap to turn on (Components/FragmentContextView :293,:395); connection title "TurnOff mode" (Components/pn :1025); account cells show a marker (ui/Cells/com9, bd0).
- Turning on restores push and reconnects. Persists across restarts.
- Do not copy: silent request drop returns token 0 with no callback, so spinners hang and messages composed while off can stall. Queue or refuse sends with a message.
Tests: off → second account sends a message: not received, no notification; strip visible after restart; tap strip → message arrives; the other logged-in account unaffected.

## J. Delete-account tool (quick-link `delete_account`; settings row "Delete Account", ui/r20)
- Three steps, using the website my.telegram.org through HTTP, not MTProto (messenger/ub):
  1. Info1 warning + country/phone picker → POST auth/send_password → gets random_hash.
  2. Info2: paste the password Telegram sends as a chat message → POST auth/login. Phone and random_hash are saved in prefs `delete_account`, so leaving (to copy the password) and coming back resumes at step 2; the X button clears to start over.
  3. Info3: retype a displayed number code and confirm → GET deactivate, scrape hash, POST deactivate/do_delete with reason "Remove all contacts and chats." → "Account deleted."
- BUG: the "random" code uses a fixed seed (ui/q20:195, Random(1395)), so it is the same for everyone. Range 1111..12220, can be 5 digits while the string says 4.
- Recommendation: do NOT scrape the website or handle web passwords. Offer a row that opens https://my.telegram.org/auth?to=deactivate in the browser, or use account.deleteAccount (API terms require care). Irreversible: needs explicit confirmation.
Tests: entry opens; cancel at every step leaves the account intact; no code path can delete without a fresh typed confirmation.

## K. Question before calling; disable calls
- Telegraph-specific "ask before calling" setting: none found. The confirm dialog used is the official one (CallAlert, AlertsCreator.createCallDialogAlert). The requirement comes from AlfaGram: build a switch (default on) that shows that dialog (voice/video title, avatar, name) before every outgoing call from any entry point: profile buttons, chat header, call messages, call log, contact menus.
- Telegraph "Disable call feature" (`disable_call_settings`, false): hides call buttons/menus in chat header and profile and related rows (jt :15288,16542; ProfileActivity :10678). Info string: menus and pages show no call items. Incoming-call handling under this option: UNKNOWN.
Tests: with confirm on, each entry point asks, Cancel places no call; with calls disabled no call icon/menu anywhere.

## Not in this file
Dangerous link / APK warnings and fingerprint app lock (official) — not part of this assignment's list.
