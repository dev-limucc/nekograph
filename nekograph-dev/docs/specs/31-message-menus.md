# 31 - Message long-press menu and multi-select (Telegraph-only behaviour)

Refs: T = apk/telegraph-src/sources/org/telegram (ui/ unless noted). O = app/TMessagesProj/src/main/java/org/telegram.
Multi-select bar ids/defaults/forward_menu: spec 11. Menu config list/order/hiding: spec 01 A6 and 00 (not repeated).
NOT DECOMPILED: jt.fillMessageMenu (jt:19273) and jt createMenu (jt:14545). So every "shown when" below is INFERRED unless stated. Check each on a device (text, photo, album, file, sticker, service msg; private, group, channel, protected chat, Saved Messages).

## 1. Defaults and labels
Config key list in `message_options` (messenger/pd). Hidden by default: quote_forward, user_messages, delete_media, save_to_cloud. All others shown.

| key | title (string) | icon | option id (jt:245-300) |
|---|---|---|---|
| copy_piece | CopyPieceOfText | msg_copy_piece | 333 |
| quote_forward | ForwardQuote "Forward with quote" | msg_quote_forward | 222 (Forward = 2) |
| special_forward | SpecialForward | msg_special_forward | 2222 |
| download_manager | DownloadManagerAdd | msg_download_manager | 1000 (spec 10) |
| user_messages | ShowMemberMessages | msg_chat | 1001 |
| save_to_cloud | SaveToMyProfile | msg_cloud | 1003 |
| bookmark_message | BookmarkMessage / RemoveBookmarkMessage | msg_bookmark | 1004 |
| copy_file_name | CopyFileName | msg_copy | 1007 |
| message_details | MessageDetails | ic_info | 1009 |
| delete_media | DeleteMedia | msg_delete | 1010 |
| apply_font | ApplyFontFile | msg_font | - |
| apply_theme / apply_localization | ApplyThemeFile / ApplyLocalizationFile | msg_theme / msg_language | - |
| add contact | AddContactTitle | msg_addcontact | - |
Also SaveToDownloads/SaveToMusic msg_download, SaveToGIFs msg_gif, SaveToGallery msg_gallery, AddToStickers msg_sticker, AddToFavoriteStickers msg_fave (labels nk0 ~840-1060). Handler: jt.processSelectedOption jt:32084.

## 2. Actions
### Copy piece of text
md0.g (md0 ~420-475): dialog titled "Copy piece of text", selectable EditText pre-filled with the text (albums: the caption), buttons CLOSE, COPY. COPY copies the selection (INFERRED: whole text if nothing selected; check).
### Forward / Forward with quote / Special forward
See spec 32. Forward(2) passes forwardFromMyName=true, Forward with quote(222) false (jt ~32084+). INFERRED: plain Forward drops the "Forwarded from" header; verify on device.
### Show member messages (1001)
Opens a second chat screen: chat_id + show_messages_user_id=sender; only that sender's messages (jt:26895). Same entry in the member-row popup (vx.java:710, icon msg_message). Empty/loading state UNKNOWN.
### Message details (1009)
Full screen mw0(message), title "Message details". Rows (only if present): Message, Caption, Id, Group info/Channel info, From, Forwarded from, Reply, Via, Date, Edited, Topic ID, Topic name, Music, File name, File type, DataCenterID, file path, File size, Video thumbnail, Video cover, RestrictionReason, Forwards, Language; plus ForwardsRestrictedInfo* lines for protected content (mw0 ~315-410).
Tap: user row -> profile; chat row -> chat; text rows -> copy + "Copied ..." toast.
### Save to cloud (1003)
No picker: forwards the message(s) straight to own Saved Messages, then bulletin/undo bar (action 53) (jt:33247).
### Bookmark (1004)
One per dialog. Same message again = remove (stores 0); another message replaces. First use shows a one-time tooltip (TutorialBookmarkMessage, pref tip_bookmark_message). Stored: dialogs table column bookmark_mid per account; included in backup. Bubble shows a bookmark mark (setIsBookmark, jt:18756). Jump: header "Go to bookmark" id 502; silent no-op if none (qn:1303). Official source string says "Marking massage" [sic]; write "Bookmark message".
### Copy file name (1007)
Copies document name; toast FileNameCopied.
### Delete media only (1010; or long-press Delete)
Deletes only the downloaded file(s) (+ alternative video qualities); message stays, can be re-downloaded. Multi: dialog "Delete message's file" / "Are you sure" / Cancel, Delete (jt:10040-10070); skips messages without a local file.
Also: the normal Delete dialog (and clear history qn:1110, favourites d90) gets checkbox "Delete message's file" when a selected item has a downloaded file (jt:13464).
### Sticker "Save to downloads" (1006)
Dialog "Save to downloads": animated -> TGS or GIF; static -> WEBP, PNG, JPEG. Default name Graph_Stickers_<file> (use our own prefix).
### Apply font (.ttf message) (messenger/y:4375-4460, messenger/e:40-93)
Dialog "Apply font from file": preview FontTestTextLeft/Right drawn in that font; checkboxes: normal font (checked), build bold+italic from normal, bold, italic, mono, painting text font. Buttons Cancel, Open in external app, OK. OK copies to normal_font.ttf, bold_font.ttf, italic_font.ttf, mono_font.ttf, painting_font.ttf; prefs appearance_font_{normal,bold,italic,mono,painting} = file path or "CREATE"; UI restarts; toast "Font changed."
Edge: invalid/huge font file handling UNKNOWN. Our version: try-load before copying, show error.
### Apply proxies from file (messenger/y:3425-3440)
Confirm dialog "Add proxies from file" + "Are you sure", Cancel/OK. Parsing format UNKNOWN (check with a t.me/proxy link list). Do not auto-enable.

## 3. Hidden long-press actions (ai.java)
| where | long-press | result |
|---|---|---|
| selection bar Copy | ai 7/9 -> jt:26477 | link extractor over all selected messages |
| selection bar Delete | ai 8/10 -> jt.O6 | delete media files (dialog above) |
| selection bar Save to downloads/music | ai 3/4 | with exactly 1 file: "File name" dialog, save under new name |
| popup row (likely Copy) | ai case 1 | link extractor for that message (INFERRED row) |
| popup row (likely Delete) | ai case 2 | delete file only (INFERRED row) |
| sponsored link rows | ai case 0/11 | copy link |
### Link extractor (messenger/dn:382, sheet "Link Extractor"; CORRECTS spec 11 §B.4)
Items: Copy all links, Copy text links, Copy bot button links, Copy Telegram links, Copy usernames, Copy hashtags, Copy emails, Copy phone numbers. Result newline-joined to clipboard; toasts LinkCopied/UsernameCopied/HashtagCopied/PhoneCopied/EmailCopied. Empty category: hidden or empty copy UNKNOWN. Ours: show only non-empty categories. Also used in the files screen (gw0:1520,1569).
Pref copy_name (default false): multi-copy prefixes sender names.

## 4. Hook points (ours)
O ui/ChatActivity.java: fillMessageMenu :47214 (add options), createMenu :32268/:32343/:32348, processSelectedOption :34990, OPTION_COPY :1252 (official ids reach ~119: give ours a separate range, e.g. 1000+, and check collisions), createActionMode :10948.
Keep every new row behind a pref key so the settings editor (spec 01 A6) can hide/reorder it. Disable copy/forward/save/details-copy for noforwards chats and secret chats (official checks apply).

## 5. Acceptance tests
1. Fresh install: quote forward, member messages, delete media, save to cloud absent from the menu; enabling each in settings makes it appear.
2. Copy piece: select 3 chars in the dialog, COPY -> clipboard holds exactly them; CLOSE leaves clipboard unchanged.
3. Bookmark A, bookmark B, header jump goes to B; bookmark B again, jump does nothing; tooltip appears only once; survives restart.
4. Delete media only on a downloaded photo: file gone from disk, message still there and downloadable; absent on a text message.
5. Normal delete with a downloaded file shows the checkbox; unchecked keeps the file.
6. Copy file name on a document -> exact name, toast.
7. Save to cloud -> message appears in Saved Messages, no picker.
8. Member messages shows only that sender; back returns to the normal chat position.
9. Details: tap Id copies and toasts; From opens profile; absent fields have no row.
10. Long-press selection Copy on 2 messages with links -> extractor; "Copy all links" gives all, newline separated.
11. Apply font: Cancel changes nothing; OK restarts UI with the font; a corrupt .ttf shows an error.
12. Protected chat: no copy/forward/save/extractor entries.
