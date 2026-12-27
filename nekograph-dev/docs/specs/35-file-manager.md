# 35. File Manager (Telegraph gw0, menu clicks vv0, cells wv0/yv0)

From the code, 2026-12-26. Not looked at live yet (see "Check live").

## What it is
- Shared media of ALL chats in one page. Opened from the chat list icon / menu / Quick Links ("file_manager"), or for one chat from the profile.
- Rows come from the phone only: `SELECT data, mid FROM media_v4 WHERE uid != 0 AND type = ? ORDER BY date DESC, mid DESC`, 50 at a time.

## Page
- Title "File Manager"; subtitle = topic owner when opened for one chat. Icons: search, filter. Tabs under the title, extra bar "All Chats" below them.
- Tabs, only those with content, in this order: Media 0, Photos 6, Videos 7, GIFs 5, Files 1, Links 3, Music 4, Voice 2, Round videos 8 (their number, see below).
- "All Chats" bar: choose one chat; resetting it loads all chats again.
- Filter (popup, one of three): All, Downloaded, Not downloaded.
- Empty: "No result" + hint.

## Selecting
- Between, Details (one), Go to message (one), Forward (menu: Forward, Quote forward, Special forward), Delete, three dots:
  Save to Downloads, Add to Download Manager (queue choice if several; message if nothing can be added), Copy link, Copy, Translate.

## Ours
- Selection from `feature/select` (ListSelection, MessageActions); list frame from `design/ListPage`; Telegram's own cells for the rows.
- media_v4 has no own type for round videos in 13.4.6: type 8 is MEDIA_POLL there. Round videos are inside MEDIA_AUDIO (voice): split by isRoundVideo().
- Read on the storage queue, never on the UI thread; next page when the end of the list comes near.

## More from the code
- Search only on Files, Links, Music; the filter on all but Links.
- Tap on the "All Chats" bar: bottom sheet "Select Chat" / "All Chats". Opened for one chat: no bar, the chat's name under the title.
- Tapping a row does what it does in shared media.

## Check live
Tab look and order, icon of the filter, position of the "All Chats" bar, tap and hold on a row, title of the page while a chat is chosen.
