# 33 - Favourites, jump/bookmarks, draft texts, beautifier, voice changer, confirmations, painting, header menu

Refs: T = apk/telegraph-src/sources/org/telegram. O = app/TMessagesProj/src/main/java/org/telegram.

## 1. Favourite messages
- Local only. Table favorite_messages(mid, uid, date, date_added, show, data BLOB, PK(uid,mid)) (messenger/pd). Included in backup.
- Add: star button beside bubbles (spec 30; pref favorite_messages_show_button=31 = bitmask of message types, default all) or multi-select id 22 (spec 11). Tap again removes.
- Screens: per chat = header item "Show favorite messages" 507 (qn:1310) -> d90(dialogId); all chats = d90(0) (uv:336); list of chats with counts "Count : %1$d" (e90/h90) with "Delete this chat favorite messages".
- d90 is a chat-like screen: title "Favorite Messages", subtitle "Show all messages" (or "<chat> - Show all messages"). Menu: 1001 Delete all (msg_delete_forever; dialog "Delete all favorite messages"/Are you sure), 1002 Settings. Removing one: dialog "Delete favorite message", with "Delete message's file" checkbox when downloaded.
- Settings: "Show 'favorite message' button"; favorite_messages_sort_type 0 "Original date" / 1 "Added to favorites date" (also picks the date shown); favorite_messages_unread_first=true (title string UNKNOWN).
- Empty: "No favorite messages here yet… Click on the star icon on the chat page to add messages to the list".
- Hidden for secret chats and restricted chats (jt header condition). Deleted-on-server messages stay from BLOB: INFERRED, check.

## 2. Header menu extras (jt:22262-22340; handler qn). All reorderable via header-icon settings (spec 01)
| id | title | icon | shown | action |
| 500 | ChatSpecialSettings | msg_settings_old | always | per-chat settings |
| 501 | InstantDelete | msg_delete | not secret | toggle; toast "Instant delete enabled." (exact effect UNKNOWN) |
| 502 | ShowBookmarkMessage | msg_bookmark | always | scroll to bookmark; no-op if none |
| 503 | ShowGroupActions | msg_actions_only | supergroups | see below |
| 504 | JumpMessage | msg_jump | always | dialog |
| 514 | JumpFirstMessage | msg_jump_first | always | scroll to message 1 (topic: first of topic) |
| 505 | DeleteMyMessages | msg_clear | groups | see below |
| 506 | ClearMessagesHistory | msg_clear | creator/delete-messages admins | see below |
| 507 | ShowFavoriteMessages | msg_favorite_messages | not secret/restricted | d90 |
| 508 | VoiceChanger | voice_changer | users, groups | dialog |
| 509 | MessageBeautifier | msg_beautifier | users, groups | dialog |
| 510 | ProxySettings | msg2_proxy_on | pref-dependent | proxy screen |
- Jump dialog (qn:662-930): title "Jump to message"; buttons first message / "Jump up" / "Jump down" (which scrolls to loaded top or bottom: check mapping) and a number field "JumpMessageNumber" -> scrollToMessageId(n) (zr1). Non-numeric input: handle safely.
- Show actions only: alert "NOTE : In this mode all messages will be downloaded from the internet but only specific messages will be shown. ... click more > 'Show all messages'". OK opens new chat screen with show_actions_only=true (service messages only, jt:26896).
- Delete my messages: confirm "Are you sure". Supergroup with rights -> one server request channels.deleteParticipantHistory(self); otherwise search own messages and delete in batches behind a progress dialog.
- Clear messages history: confirm "Are you sure clear messages history?\nClear only viewed messages." Calls lu.k0 with self as 4th arg; decompiled branches are garbled, so server vs local effect is UNKNOWN. Ours: local cache only until tested with a throwaway group.

## 3. Draft texts
- Table drafts(id, name, value, data, entities BLOB, cat_id, ordering); local; unrelated to official cloud drafts.
- Manage: Telegraph Settings > Draft Texts (ft1): search, "+" -> "New draft text" (Title, Text), per item Copy / Edit / Delete, long-press drag to reorder. Empty "ListEmpty"/"SearchNoResults".
- In chat: long-press the emoji button -> emoji panel opens "Draft Texts" page (f00; showDraftsView). Choosing inserts into the input (INFERRED: at cursor, not sent). Empty: "No draft texts. You can add new draft text from Telegraph Settings > Draft Texts".
- Same panel is the replacement picker (title "LinkReplaceSelect") after "Replace links" in the input's text-selection menu (ids: 411 Delete links, 412 Replace links; zj:100-215). Type checkboxes: delete 1-5, replace 1-4 (spec 32); mask saved in history_chat_remove_replace_link_type.

## 4. Message beautifier
Pref message_beautifier2 (0). Dialog: Default, Bold, Italic, Underline, Strike, then "Persian language beautifier 1..9" (order of values: 1-4 formatting, 5-13 decorations; exact mapping UNKNOWN). Applied at send time to the outgoing text (messenger/gc.e); styles 1-4 skipped for emoji-containing text (gc:2036). Persists until changed; show that it is active.

## 5. Voice changer
Prefs (w40:818-830): voice_changer_type 0, _transpose_semitone 5, _speed 2, _echo_delay 5, _echo_volume 7, _noise_volume 7; same set prefixed voice_changer_call_.
List (value): ❌Disable 0, ⏩Record speed (thick or thin) 1 (Speed1-4 sub-choice), 🤖Robotic 2, 👽Alien 3, 🗣️Hoarseness 4, 🎛️Modulation 5 (picker -12..+12 semitones), 🧒Child 6 (+9), 🐁Mouse 7 (+11), 👨Man 8 (-3), 👩Woman 9 (amount UNKNOWN), 👺Monster 10 (-8), 🎙️Echo 11 (volume 10-90%, delay 0.1-0.9 s), 💥Noise 12 (10-90%), 🎈Helium 13 (+12), 🎈Hexafluoride 14 (-5), 🕳️Cave 15.
- UI: chat header 508 (le1 sheet); settings screen tw1 with tabs "Message"/"Call"; a mic-changer icon in the voice recording panel (ChatActivityEnterView :7592-7665); group call menu item with Enabled/Disabled subtext.
- Applies while recording: type 1 records at 16 kHz with a changed rate (MediaController:4356), types >1 process PCM in real time (rd: time-stretch + resample / FFT). No preview-before-send found: INFERRED none; official record preview plays the processed result. Calls use the separate call settings (native path UNKNOWN).
- Error "(This voice changer mode not supported in your device)".

## 6. Send confirmations
Pref send_alert bitmask: Sticker 1, Voice 2, Text 4, GIF 8, Video message 16. Default 25 (sticker, GIF, video msg). Menu "Send confirmation alert", multi-choice. Text/sticker/GIF: dialog "Are you sure want to send this message?" Cancel/Send (ChatActivityEnterView:14204, 14607, 1516). Voice/video: when bit set and recording is pausable, releasing does not send straight away (:719, :959; b80:683). Ours: cancel must keep text/recording.

## 7. Painting
show_painting_icon=true: paint button in input bar opens a blank canvas (tools: line, oval, curve; fonts "PaintChangeFont"; backgrounds colour/gradient/transparent; PaintSave -> toast "Painting saved : %1$s"). Send, optionally to several chats (painting_multi_forward, spec 32). Detailed tool UI UNKNOWN.

## 8. Hooks (ours)
O ui/ChatActivity.java headerItem :4373, lazilyAddSubItem :4390-4557 (clear_history :4520), history clear :3959-3996, scrollToMessageId :18046, openSearchWithText :4086. ui/Components/EmojiView.java (drafts page). ChatActivityEnterView.java send :4950, saveDraft :15621. messenger/MediaController.java AudioRecord :1225/:1468, writeFrame :1333 (process PCM before encode). ui/Components/Paint/.

## 9. Acceptance tests
1. Star 3 messages, restart, header screen shows them; sort switch changes order; remove one.
2. Bookmark/jump: entering 1 lands on first message; letters do not crash.
3. Drafts: add, reorder, long-press emoji, insert; nothing is sent automatically.
4. Replace links in input uses the chosen draft for only checked types.
5. Beautifier Bold: sent text bold; emoji-only unchanged; Default restores.
6. Voice Mouse: recorded voice pitched up and duration unchanged; Disable restores; call setting independent.
7. Alert bits: text off by default sends at once; sticker asks; Cancel sends nothing.
8. Delete my messages in a test group removes only own; Clear history leaves server copy (check from second account).
