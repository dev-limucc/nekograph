# aka Messenger 1.8.6 (org.aka.messenger), read with Craft Anything on 2026-12-26
Sources: its class list (package `com.aka`, `org.telegram.aka`) and the 624 texts official Telegram does not have (`logs/aka-strings.txt`, made by `tools/own_strings.py`). Method bodies not read yet.

Already covered by us or planned: folder tabs at top/bottom with icon or name, folder name in header, marked message (our bookmark), first message, advanced forward and quote, contact changes, special contacts, online contacts, cache cleaner, edited/deleted filter, tap on the picture opens the profile, own fonts, ten accounts, hide stories, reset of all settings, ask before sending sticker / GIF / voice, hidden chats (long press on the round button + code, F11), ghost mode and saved deleted/edited messages (F17).

To build
- Speech to text: a dictation button in the input field. Android's own recognizer; use the on-device one only, so that no voice leaves the phone.
- ID finder and number finder: enter an ID or a phone number, get the account. The number finder is Telegram's own phone lookup.
- GIFs as videos: a GIF opens in the video player with its seek bar; or fills the screen.
- Contact changes also know "hid the phone number" and "shows the phone number now".

Left out: premium shop, aka's proxies (their server), IPTV, feedback, full-screen and list adverts.
Advertising libraries seen in its texts: AppLovin, Bigo, Moloco, Fyber/FairBid, Yandex. None of them may ever reach our app.
