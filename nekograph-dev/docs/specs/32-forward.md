# 32 - Forward sheet, quote forward, Special Forward

Refs: T = apk/telegraph-src/sources/org/telegram. O = app/TMessagesProj/src/main/java/org/telegram.

## 1. Which picker opens
Forward (2) and Forward with quote (222): pref multi_choice_forward=true (default) -> multi-choice sheet Components/vt0; albums forward as all their messages. Off -> full-screen single-chat picker (dialogsType 3, topics selectable). Multi-select bar Forward: spec 11.
Option 222 passes forwardFromMyName=false, 2 passes true (jt ~32084+). INFERRED: plain Forward sends without "Forwarded from" header. Pref default_mf_quote=true also presets the sheet's Quote switch (vt0 ctor) -> the real default for plain Forward must be checked on a device.

## 2. Prefs (w40:831-849)
multi_choice_forward true; multi_choice_forward_confirm false; painting_multi_forward true; mf_tabs_show true; mf_tabs_hide_local false; mf_tabs_default2 -1 (= last opened); mf_tabs_tab_style 0; mf_tabs_tab_width3 1; mf_tabs_margin2 5; mf_tabs_swipe true; mf_tabs_infinite_swipe true; mf_tabs_reverse_direction false; mf_category_button true; mf_contact_tab true; mf_tabs_last_tab 10000; default_mf_quote true; default_mf_keep_caption true; default_mf_album false.

## 3. Sheet layout and behaviour (vt0)
- Search field, grid/list of chats (menu "Show as grid"/"Show as list", msg_media/msg_list), multi-selection, comment field "ShareComment", round send button (send_plane_24).
- Tabs = folders/categories that have "Show in forward" enabled (flag bit 2; strings FilterShowItem2, HiddenShowInForward), with folder icons; local ones skipped when hide_local (except All, id 100). Contacts tab (id 11000) if mf_contact_tab. Tab bar hidden when only All. Opening tab = mf_tabs_default2 or last opened (saved vt0:2926). RTL xor reverse_direction. Swipe between tabs per prefs.
- Two switches: "Quote" and "Caption" (vt0:560-600).
- Overflow: Select all (ic_selection), Send as album (ic_selection_on when on, persisted default_mf_album), Remove link preview, grid/list.
- Switch rules (vt0 1825-2020): album on => quote off; quote on => caption forced on; trying album while quote kept shows "can't use both Group Media and Keep Quote" (MultiForwardGroupQuoteAlert); switches locked in some modes show "You can't change this option in this section" (MultiForwardForceOption).
- Category button (msg_categories / _active, pref mf_category_button): single choice "Only Creator", "Only Admin", then user categories (title DialogCategoriesSelect); filters the list.
- Long-press send: popup "Send without sound" (input_notify_off), "Schedule message" (msg_calendar2; "Set reminder" for Saved Messages). Disabled during confirm step 1.
- Empty search / empty tab: "No result" / "No chats".
- Comment is sent to each target first, then the messages (vt0:1466-1600). With Quote on = real forward; off = copies re-sent. One target -> result undo/bulletin with chat name; several -> generic. Slow mode/paid-message limits checked per target (t4.h) and abort with alert.
### Confirm mode (multi_choice_forward_confirm=true)
Send button shows a tick (input_done). Tap 1: no sending; sheet switches to showing only selected chats and button becomes send. Tap 2 sends (vt0 w(), D1, :2571). INFERRED step-2 content; check on device whether back returns to step 1.
MultiForwardMassAlert string exists but no caller found: UNKNOWN threshold; ours: confirm when >10 targets.
### Painting
painting_multi_forward true: a drawing made in chat is offered to the chooser ("Forward"/"Send to this chat", PaintingForwardMulti, PaintingSendToThisChat) (jt:57838).

## 4. Special Forward (ui/yq1, a chat-like screen; extends jt)
Entry: menu "Special forward" (2222) and also from media viewer, shared media, etc. (PhotoViewer, pq0, wy0, vv0, com1). Shows copies of the chosen messages as a preview chat: forward header, reply, reactions, buttons, edit mark stripped, albums split (grouped_id=0), short-text collapsing off. Subtitle "%1$d Messages". Bottom hint "Tap on message to edit it" (SpecialForwardInfo; long variant SpecialForwardInfo2 mentions hold for more options / change order). Stickers and GIF panel allowed, send button always shown.
### Editing one message
Tap (or long-press: opens editing too, yq1:319) -> input bar pre-filled with text/caption under header "Edit message"/"Edit caption" (icon group_edit); send = save into the preview only; empty => placeholder "Empty message" for text messages, empty caption allowed; typed formatting/entities kept. Editing text menu extras: "Reset to original" (confirm), "Delete links" / "Replace links" (dialog with type checkboxes).
### Header overflow (icon msg_edit)
| id | title | icon |
| 1005 | SFResetAll | msg_reset |
| 1006 | SFReplaceTextAll | msg_replace_texts |
| 1002 | SFReplaceLinkAll | msg_replace_link |
| 1001 | SFDeleteLinkAll | msg_delete_link |
| 1007 | SFDeleteMediaCaptionAll | msg_delete_captions |
Plus header buttons 1003 (msg_unhide: stores the text being edited into the current message; INFERRED) and 1004 (ic_send: send all).
### Selection mode (action bar)
403 Select between (msg_check_between), 1027 Reset selected to original, 1021 Delete (confirm; removes from the send list only), submenu: delete captions, replace texts, delete links, replace links for selected, 1020 Send selected. Exactly one selected: side buttons up/down (ids 7, 8) reorder it (yq1:584). "Reorder" also reachable per SpecialForwardInfo2; details UNKNOWN.
### Link dialogs
Checkboxes: 1 Telegram Join Links, 2 Telegram Short Links, 3 Hashtags, 4 Other Links, and (delete only) 5 Hashtag Signs; button DELETE/REPLACE (*AllMessages variant). Replace: the replacement is picked from the draft-texts panel (spec 33 §3); whether header "replace all" uses the same panel is UNKNOWN.
### Replace text dialog (zq1, title "Replace text")
Field "Text"; checkboxes "Add at start" (SFSignStart), "Add at end" (SFSignEnd), "Replace" (SFReplace) which reveals field "Search for"; Done. Replace checked with empty search -> vibrate, stays open. Applies to text or caption of each target. Case-sensitivity UNKNOWN.
### Leaving / sending
Back: first closes selection; if anything changed -> "Discard changes" / Are you sure / Cancel, Discard. Send opens the multi-choice sheet (mode 1, quote forced off: yq1:r9); after sending the screen closes (com9 callback).

## 5. Data model
Temporary in-memory list of message copies; no DB writes; originals never modified. Sending uses new messages (media re-used by file reference, so protected chats must be blocked).

## 6. Hooks (ours)
O ui/Components/ShareAlert.java (extend for tabs, switches, overflow, confirm step) or own sheet; MessagePreviewView.java:79 + messenger/MessagePreviewParams.java:23 (official hide-names/captions flags to reuse); SendMessagesHelper.java:2225/2229 sendMessage(list, peer, forwardFromMyName, hideCaption, notify, schedule, stars); edited copies via SendMessagesHelper:4441 sendMessage(SendMessageParams); ui/ChatActivity.java openForward :12942, openForwardingPreview :11651.

## 7. Acceptance tests
1. Forward 2 messages to 3 chats: each gets both, in original order; comment arrives before them.
2. Quote off: no header. Quote on: header, Caption switch locked on.
3. Album on turns Quote off; 3 photos arrive as one album.
4. Caption off: media without captions.
5. Folder with "Show in forward" off gets no tab; last tab restored next time; only All -> no tab bar.
6. Confirm mode: first tap sends nothing; second sends.
7. Long-press send -> silent and scheduled both honoured.
8. Special Forward: edit caption, replace text across all, delete join links only (others stay); originals in source chat unchanged.
9. Reorder one message up; received order matches.
10. Reset all restores originals; back with changes asks Discard.
11. Protected chat: no entry to either flow.

## 8. Seen live (2026-12-25, shots/tgf3.png)
- List is the default: rows of the chat list with last message, time, counter; first row Saved Messages "Forward here to save."
- Header: "Send to...", labels QUOTE and CAP above the switches, dots. Below it the tab bar of the home page in one rounded bar, category button first inside it, Contacts last. No counters.
- The sheet gets lower when a tab has few chats.
- Dots: Select All, Send as album, Remove link preview (all with a check box), gap, Show as grid.
- A public post has the bar "Copy link" until a chat is chosen (official code, ours too).

## 9. Special forward seen live (2026-12-25, shots/tgsf1.png, tgs4.png, tgs6.png)
- Way in: icon "Forward menu" of the selection bar: Forward, Forward with quote, Special forward.
- Header: round arrow, title, "3 Messages" only when there are several, pencil menu, then the send icon; the eye takes its place while a message is edited.
- Pencil: Reset all, Replace all texts, Replace all links, Delete all links, Delete all media captions.
- One message opens in the editor at once; several show the bar "Tap on message to edit it".
- Editor: the normal input with "Edit Caption", icons reset, replace links, delete links, X. Its send button sends everything.
- Link sheet: Telegram join links, Telegram short links (both ticked), Hashtags, Other links, button. Text sheet: Text, start, end, replace, Done.
- Selection: number, reset, delete, pencil, send; with one message two round buttons up and down at the right.
- Ours differs: a changed text that is empty is never sent (Telegraph sends the words "Empty message"); offsets of bold text stay right.

