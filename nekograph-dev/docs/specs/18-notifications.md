# 18 — Notification options, toast notifications, auto answer, silent sending

Keys, defaults and rows: `00-settings-tree.md` §10 Notifications, §11 Toast, §17 Auto answer. Sources: decompiled classes under `org/telegram/`.
Entry points: Telegraph Settings → Notification / Toast Notifications / Auto Answer (each screen: long-press root row → copy link; reset). Quick link `auto_answer` opens Auto answer (messenger/kd, ld; ui/zt0:189).

## A. Notification options (all global, apply to every account)
- Invert notifications (`notifications_invert`=true): message lines inside a chat's notification and the summary are listed newest-first (messenger/ey ~:558, 655, 1189-1692). Off = official order. Applies from the next rebuild.
- Inline direct reply (`notifications_inline_direct_reply`=true): off → only the single summary notification is posted; per-chat notifications (with the inline reply box) are not built (ey ~:2958).
- Direct reply (`notifications_direct_reply`=true): adds a "Reply" button on the SUMMARY notification opening the popup reply window (PopupReplyReceiver). Only when no app passcode is set and an extra device check passes (ey ~:13414; the check is UNKNOWN).
- Direct read (`notifications_direct_read`=true): adds a "Read" button which marks the listed chats read; only without app passcode and when there is something unread (ey ~:13419). Off also removes the same "read" action from wearable extenders (~:3886).
- So Reply/Read buttons matter only when inline reply is off; per-chat notifications keep the official "Mark as read"/reply actions.
- Read popup messages (`notifications_popup_read`=false): the popup notification window marks a message read when it is shown (ui/PopupNotificationActivity :487-1556). Off = never from the popup. Ghost mode must override (no read receipt).
- Modern Android: popup activities launched from a notification are restricted; verify on API 34 or replace with inline reply.
Related rules elsewhere: hidden/locked text replacement (17), special contacts (16), hidden-account suppression (17 §E).
Tests
1. Two chats, 3 messages each: invert on → newest first; off → oldest first.
2. Inline off → exactly one notification; Reply and Read buttons present; Read clears unread badge and the peer sees read.
3. With app passcode: no Reply/Read buttons.
4. popup_read off: popup shown, peer still unread; on: read.

## B. Toast notifications
In-app pop-up banner drawn as a system overlay window (ui/Components/e71; LaunchActivity.I0 ~:1106-1200).

Settings
- "Enable toast notifications" multi-choice → bit mask `toast_notifications_types2` default 0: 1 typing, 2 online, 4 offline, 8 read message. None selected = shown as "Disabled". Enabling needs "draw over other apps" (Settings.canDrawOverlays; ToastNotificationPermission).
- Position `toast_notifications_position` default 1 (Left 0 / Center 1 / Right 2); bottom switch puts it at the bottom instead of the top; margin `_padding` is the distance from that edge; text size 13; text colour white; background 0x88000000; transparency 100 = final window alpha in percent.
- "Don't show typing in group", "Show only favorites", "Override notifications when playing".
- A test action shows a sample toast ("Test toast notification").
- `toast_notifications_dialog_collection_type` is read but unused.

Triggers (only while the app is in the foreground: nothing if paused; events of the account the UI observes)
- Typing (bit 1): when the typing list changes and is non-empty (messenger/jp ~:87). Text = "<name>: <typing phrase>", up to the first two chats, one per line; group chats skipped if no-group-typing.
- Online/offline (bits 2/4): on updateUserStatus for another user (messenger/lu ~:13083, 14147). "<name> offline" when status is offline; "<name> Online" only if the status expiry is at least 300 s ahead of server time. Only for contacts (unless it is a read event).
- Read (bit 8): when the other side reads your messages and that chat is not the one open (messenger/ip ~:278). "<name> read the message". Not for yourself.
- Names cut at 26 characters.

Filtering and display
- Hidden-section rule: in normal mode hidden chats never toast; in hidden mode only hidden chats toast (LaunchActivity.s ~:555).
- Only-favourites: dialog must have the favourite flag.
- A new toast within the window appends one line to the previous single-line text; identical text is not re-shown. Auto-removed about 3 s after the last update; fade-in 150 ms.
- "Playing" flag: set from the override switch when a game is opened from a chat (ui/jt ~:39800) and cleared on return to app; while set, no toasts.
- Locked chats are NOT filtered in the original.

Bugs / limits not to copy
- Uses an overlay permission for something shown only over our own app: draw inside our own window instead (no permission needed). Window type depends on API (2038/2003/2005).
- Overlay is full-screen sized with touch-through flags; make sure it never eats touches.
- Online condition is written in a fragile way; define it as `status is online && expires > now`.
- Leaks names of locked chats; filter them.
Tests
1. All types off → nothing. Each bit alone → only that event toasts (second account types, goes online, goes offline, reads).
2. Group typing with no-group switch on → none.
3. Only favourites → non-favourite silent.
4. Hidden chat: no toast in normal mode.
5. Background the app → no toast, no overlay left behind.
6. Change colour, size, position, margin, bottom → test toast reflects each.
7. Burst of events → lines appended, disappears 3 s after last.

## C. Auto answer
Screen: enable switch (per account) + multiline answer editor with formatting menu (bold, italic, mono, strike, underline, spoiler, link, mention with ID, mention with contact, translate, regular) and Done; Reset (action-bar icon, or reset on root row) removes both keys.
Storage (per account, prefs "telegraph_user" via messenger/x40, x0): `auto_answer_enable`, `auto_answer_text` (default "User is not available right now, please leave a message. (Telegraph auto answer)"), `auto_answer_entities` (serialized entities, hex).
Behaviour (messenger/ey ~:2346 → tx → w0 case 0)
- Runs for the batch of new messages that the notification controller processes; each message handled 1 s apart.
- Sends the text (with entities) as a REPLY to the incoming message, then runs the official "read/reaction bookkeeping" for that message (lu.s3: at least clears mention state; whether it marks the chat read is UNKNOWN).
- Skips: disabled or empty text; groups/channels (dialog id must be positive) and missing user; bots; reply-to-story messages; the chat currently open (z5.f26295b, set in ui/jt); a chat already answered. The answered set is in memory only, cleared on account cleanup/restart → ONE reply per chat per process lifetime.
Bugs / gaps not to copy
- After an app restart everyone gets the message again: persist answered chats with a timestamp; add cool-down (e.g. 24 h) and "reset when disabled".
- Two auto-answering clients can ping-pong once per restart; no exclusion of secret chats, service account 777000, Saved Messages, archived/muted or blocked users is visible (UNKNOWN) — exclude them.
- Replying should not happen for old messages delivered after being offline (no age check visible).
- Do not mark read in ghost mode. Sending without the app in foreground depends on the push process: verify.
Tests
1. Enable, send from account B: one reply quoting the message; second message → no reply.
2. Group message, bot message, open chat → no reply.
3. Bold + mention in the template arrive formatted.
4. Per account: enabling on A does not answer on B.
5. Restart app, B writes again → per our fix, no repeat within cool-down.
6. Reset → switch off, default text.

## D. Silent sending for everything (AlfaGram item, 02-alfagram-features; no Telegraph equivalent found)
Specification for us:
- One global switch "Send silently by default" (default off), in Notification screen.
- When on, every outgoing send path sets the silent flag: text, media, albums, stickers, GIFs, voice/round video, polls, contacts, location, forwards, inline-bot results, share-sheet, notification/inline reply, auto answer, scheduled sends.
- Send button long-press keeps the official menu and offers "Send with sound" as the override; show a muted icon on the send button while active.
- AlfaGram's exact behaviour and location of its switch: UNKNOWN.
Tests: switch on, each send type from list → recipient notification is silent; "Send with sound" overrides once; switch off → normal.
