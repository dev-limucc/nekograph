# 30. Chat bars, side buttons, short messages, edited mark, bubble/check styles (Telegraph behaviour)

Paths under apk/telegraph-src/sources/org/telegram. vn=ui/Components/vn (bar view), tn=its adapter, n=ui/Cells/n (bar item),
an/dn=bar delegates, rt=pinned screen, b3=pinned store, jt=ChatActivity, s1=ChatMessageCell, w40=prefs, pn=MessageObject.

## 1. Chat bars
### 1.1 Two bars
| | Recent chats (bar 1) | Group members (bar 2) |
|---|---|---|
|pref (default)|chat_bars_recent (on)|chat_bars_group (on)|
|where|every chat screen (jt:14884)|basic groups and supergroups only; not broadcast channels, private chats, preview, partial-message or multi-chat views (jt:14903-14906)|
|round toggle button|48dp, RIGHT edge|48dp, LEFT edge (vn:128-133)|
|tutorial (once)|"Recent Chats Bar" / TutorialChatBar1|"Group Users Bar" / TutorialChatBar2|

Both sit at the top of the message list, shifted up 5dp (vn: setTranslationY). Icon msg_arrowright, rotated 0/180 with a 200 ms animation.
Opening one hides (fades) the other bar's button; closing brings it back (an L, dn L). While a bar is open the top panel
(pinned message etc.) fades out with the bar's alpha (jt:10026-10037). Both bars are gone while in in-chat search (jt:31290, p8 31933).

### 1.2 Geometry
- h = chat_bars_height (default 80, picker 4..200). Frame height h+14 dp, list height h, padding 7dp, margin 42dp on the button side.
- Rounded "glass" background (radius 18dp, inset 7dp). Open/close: alpha 0..1, scaleX .2..1, scaleY .5..1, pivot near the button, 200 ms, click sound.
- Item: width 0.8h, height h, scale s=h/100. Avatar 54*s dp circle, top 7*s. Name below (top 64*s), 2 lines, centred, ellipsized, 10*s sp.
- Horizontal list, no item animator. Empty list shows "List is empty" (18sp) in the bar.

### 1.3 Item decorations (n: drawChild)
- Unread badge, top right: count capped at 9999; muted chat = muted (grey) paint, else normal unread paint. Live-updated.
- Online dot, bottom right: non-bot users only and only when pref online_indicator (default on); colour follows status.
- Pinned marker, bottom left: 20dp circle with an icon, drawn for entries from the pinned list (bound as User/Chat rather than Dialog).
  INFERRED that the icon is a pin; check device.
- Saved Messages shows the bookmark avatar and name "Saved Messages".

### 1.4 Open state and closing
- Initial state = chat_bars_default_open (off) for every newly opened chat; not remembered per chat (jt:14889).
  Bar 2 starts closed; if bar 1 is open, bar 2's button starts hidden.
- chat_bars_close_when_scroll (on): any touch on the message list other than the initial down closes both bars (jt:~15183).
- Toggle only by the round button. No swipe-to-open found.

### 1.5 Recent bar content (default filter; messenger/lu ~18005-18480, 22506)
Order: Saved Messages first (chat_bars_recent_cloud, on) -> pinned chats in the user's order -> other chats in dialog-list order.
The "other chats" part is filtered by:
- chat_bars_dialog_types (31): 1 user, 2 group, 4 supergroup, 8 channel, 16 bot.
- chat_bars_dialog_status (7): 1 unread unmuted, 2 unread muted, 4 read. Unread = unread_count>0.
- archived chats (folder_id != 0) excluded; duplicates of pinned excluded; max chat_bars_count (100, picker 2..200).
- Hidden-section chats go to a separate list, shown only while hidden mode is active.
The current chat is NOT excluded (INFERRED; check).

### 1.6 Recent bar gestures
- Tap: opens that chat as a NEW screen pushed on top (an H). Back returns to the previous chat. Do not copy the unbounded stack: see bugs.
- Long press item: chat preview popup (peek) without marking read; not for hidden/locked chats, not while loading (an k:505).
- Long press the toggle button: popup menu (an f): "Pinned Chats" (opens 1.7), then a radio list: Default, All, User, Robot,
  Group, Super Groups, Channel, Admin. Default = the composed list of 1.5; the others ignore status/pinned settings and list every
  chat of that kind (still capped by count; Saved Messages still first if cloud item on) (vn e()). Choice is per chat screen, not saved.

### 1.7 Pinned Chats screen (rt)
- Title "Pinned Chats". Rows: avatar rows with a remove control; drag up/down to reorder (no swipe-delete). Empty: "List is empty".
- FAB/+ ("Add"): opens the chat picker in multi-select; picked chats are inserted at the TOP. Limit 100; at >=100 the toast
  "Pinned chats list is full."; extra picks beyond 100 are silently ignored.
- Tap row: opens the chat.
- Storage: per account prefs "chat_bar_helper", key "pinned", comma list of  type|id|access_hash  (type u/g?/c) (b3:40-60,180).
  Store our own as a DB table/prefs of dialog ids instead.

### 1.8 Members bar (dn L, f, k)
- Filled when opened: members from chatInfo.participants (first chat_bars_group_count = 100, picker 2..200), self excluded.
  Sorted so that authors of the latest 100 loaded messages come first, most recent first.
- Tap: opens private chat with that user (new screen).
- Long press: mention in the input at cursor: "@username " or a name mention for users without username (also replaces selection).
- Long press toggle: radio list of member filter: All, Bots, Contacts, Mutual Contacts, Premium Users, Non Premium Users.
  (Strings also have Administrators / Deleted Accounts, not offered here.)
- Big supergroups may have no participants list: bar empty. Ours: request channels.getParticipants(recent) when missing.

## 2. Buttons beside bubbles ("direct operations")
### 2.1 Which chats
Bitmasks by chat type (1 user, 2 group, 4 supergroup, 8 channel, 16 bot) (jt:30833-30915):
share show_share_button=30 (all but users), save show_save_button=31, favourite favorite_messages_show_button=31 ("Show 'favorite message' button").
In the scheduled-messages mode all are off; saved-messages mode 7 only save (by channel bit).
### 2.2 Which buttons, order
User-editable lists (editor "Message direct operation items" and "Out ..."), separately for incoming and outgoing:
in default: whole_message, save_message, favorite, share (all shown). out default: whole_message on, save_message off, favorite off,
share off, edit on. Hidden items are never drawn (s1:69077-69100). Edit is offered only when the message is editable by me (s1:68063).
| key | icon | menu title | action |
|---|---|---|---|
|whole_message|button_message_more|Whole Message|expand/collapse (section 3)|
|save_message|button_cloud|Save Message|forward to Saved Messages|
|favorite|button_favorite|Favorite|toggle favourite; toast "Save to favorites" / "Delete from favorites" state; icon reflects state|
|share|share_arrow|Share Message|open share/forward sheet|
|edit|(pencil) UNKNOWN drawable|Edit Message|edit in input|
Each button takes 38dp of height (share 56dp when it carries a comment count).
### 2.3 Collapse into one button
If 2+ buttons apply and the bubble is shorter than count*38dp, draw ONE "more" button (s1:29574); tapping it opens a popup at the
bubble with the applicable items: Save Message (msg_cloud), Favorite toggle, Share Message (msg_share), Edit Message (msg_edit)
(ts:1681). Share is left out of the popup in scheduled mode.
### 2.4 Floating
floating_direct_operations (on): for a tall bubble the button stack sticks to the bottom of the visible list while scrolling, never
above the bubble top nor below the bubble end (xc:39-55, zn:732). Off: fixed at bubble bottom. +38dp offset when the collapsed flag is set.

## 3. Short messages (collapsed long text)
- Prefs: short_messages_in (on), short_messages_out (on), short_messages_lines=5, short_messages_button_type=0,
  short_messages_dialog_types=47 (1 user, 2 group, 4 supergroup, 8 channel, 16 bot, 32 Timeline) (pn:8270-8325).
- Collapse only if lines - limit > 2 (if lines is limit+1 or limit+2 show all). Never collapse when the text has quote or code blocks
  (and is spanned), or when the feature is off for that direction/type.
- Collapsed state is per MessageObject in memory, default collapsed; lost on reload.
- Button type 0 "End of massage (text button)" [sic]: a 36dp text button inside the bubble "Whole Message" (icon chatWholeButtonIcon),
  after expanding it reads "Collapse Message".
- Button type 1 "Out of message": no text row; a "........" hint is drawn in the bubble and the side button whole_message toggles.
  If whole_message is hidden in the list the message cannot be expanded (s1:69090-69100 area) -> ours: always keep a way.
- Toggle: flips flag, re-layout, rebinds the cell; list scroll is adjusted after collapsing so the message stays in view (ts:2950).
- Accessibility label follows state.

## 4. Edited indicator (edited_indicator_type, default 1; s1:1635-1670)
0 Disabled: time only. 1 Pencil icon then time. 2 "Pencil icon with edit time": edit time + pencil + send time. 3 "Edited" text + time.
Pencil drawables: msgIn/OutEditedDrawable (+Selected), msgMediaEdited, msgStickerEdited. Imported/saved messages keep official rules.

## 5. Bubble and check style (screen vj0, title "Bubble Style" / "Check Style")
- List with a drawn preview per row, tap applies at once, one selected.
- bubble_style 0..13: Telegram, TelegramX, Lex, Hangouts, Notepad, Ed, Edge, iOS, Telegram_old, OvaLex, MaxSquare, MaxLines,
  LineFineLex, PictuLineLex (ActionBar/l7:6495). Picking a style also resets the official bubbleRadius to a per-style value
  (17/5/7/15/10...; exact map aux.java ~340-370, UNKNOWN per index). Some styles (3,10,11) have zero tail offset (s1 Q1).
- check_style 0..11: Stock, EdCheck, Lex, Gladiator, MaxChecks, ElipLex, CubeLex, MaxLines, RLex, MaxLinesPro, ReadLex, MaxHeart.
  Applies to chat ticks and dialog-list ticks (dialogs_check_N / halfcheck_N drawables).
- Art must be redrawn or taken from an open fork; do not copy Telegraph drawables. UNKNOWN: exact shapes -> screenshot each on device.

## 6. Related list options (see spec 00 §4)
reply_with_swipe (on)+vibrate (on), show_floating_date (on), show_username_in_group (off: "@username" after the sender name),
chat_contact_avatar/own avatar (off), pinch to resize text (on), chat_back_effect (snow/fireworks).

## 7. Our hook points (app/TMessagesProj/src/main/java/org/telegram)
- Bars: ui/ChatActivity.java createView:3641, topPanelLayout created :4200 and added :7957 (add bars after it, alpha-link it);
  chatListView :4710 (touch listener for close-on-scroll). Preview popup: official dialog preview (presentFragmentAsPreview).
- Side buttons: ui/Cells/ChatMessageCell.java drawSideButton :1611, set :6459-6475, touch :4640/:4805, delegate didPressSideButton :674;
  replace single button by a list. ui/ChatActivity.java handles didPressSideButton.
- Ticks: ui/ActionBar/Theme.java :7936-7942. Bubble path: Theme.MessageDrawable (:5128 area).
- Short text: MessageObject layout generation + ChatMessageCell height/measure; edited mark: ChatMessageCell measureTime.

## Acceptance tests
1. Open a group: right button (recent) and left button (members) visible; channel/private: only right.
2. Open recent bar: left button hides, pinned message panel fades; scroll list: bar closes; with option off it stays.
3. Default filter order: Saved Messages, pinned in order, then chats matching types/status; unread badge grey for muted.
4. Disable status "Read": read chats (not pinned) disappear from the bar.
5. Long-press item shows preview, chat stays unread; tap opens it, Back returns.
6. Long-press button > Robot lists only bots; reopen chat: Default again.
7. Pinned screen: add 3, reorder, remove 1, kill app: order kept, shown in bar with marker.
8. Members bar: recent posters first; long press inserts mention (with and without username).
9. Height 120 and 50: items scale, names stay 2 lines.
10. Short bubble with save+favorite+share shows one "more" button whose popup has all three.
11. Tall message: side buttons float while scrolling; option off: stay at bottom.
12. Channel post with 30 lines: collapsed to 5 lines with "Whole Message"; 7 lines: not collapsed; code block: not collapsed.
13. Button type "Out of message": side button toggles.
14. Edit a sent message: each of the 4 indicator types renders as listed.
15. Every bubble and check style survives restart, dark mode and selection state.

## Bugs / do not copy
- Tapping bar items stacks unlimited chat screens; ours: replace current chat screen or reuse existing one, keeping one "back to previous".
- Arrow initial rotation in the constructor contradicts the toggle animation (vn:128 vs c()); UNKNOWN which shows; draw ours consistently.
- "Out of message" type with whole_message hidden makes long messages unreadable.
