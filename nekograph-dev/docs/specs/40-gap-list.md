# 40 - Gap list: old Nekograph, AlfaGram, aka against the new app (2026-12-26)

States: HAVE (our class, under org.nekograph; code is there, nothing was run) | OFFICIAL (Telegram 13.4.6 file) | F13 | MISSING (effort S/M/L, module to extend) | SKIP.
"not sure" = not proven in code. F13 note: wip/f13 did not exist on disk when this was written; some F13 code (feature/voice, general/Fonts, screen layout) is already in staging.
Terms-gated items are only in the last section. A feature in two sources has its own row in each.

## A. Old Nekograph (C:\nekograph: Nekogram base + own additions)

| Feature | What it does | State | Effort, extend |
|---|---|---|---|
| Download queues | named queues, background service, progress | HAVE feature.download.Downloads, DownloadService | |
| Queue order, simultaneous, Wi-Fi, schedule | per-queue rules | HAVE download.DownloadSchedule, QueueSettingsActivity | |
| Downloads button in chat list | shows running downloads | HAVE chatlist.ListLook | |
| Download speed boost | faster transfer | HAVE Neko.downloadsBoost, general.General.boostUpload | |
| Special contacts | notify on presence/name/photo events | HAVE people.Watch, SpecialNotice | |
| Online tracker | keeps online times | HAVE people.Watch, WatchPage | |
| Contact changes log | name, photo, username, phone, block | HAVE people.PersonEvents | |
| "Who added me" list (contact adds/removals) | people who added your number | HAVE people.PersonEvents | |
| Hidden vault | hidden chats, code, chosen way in | HAVE lock.LockSettings, Vault | |
| Pattern-lock passcode | pattern instead of PIN | HAVE lock.PatternPad | |
| Hidden accounts, per-account passcode, panic code | hide or log out an account by code | PART lock.HiddenAccounts: one code for all of them, no code per account; panic code SKIP (in none of the specs) | |
| Chat-type tabs | All/Users/Groups/Channels/Bots | HAVE tabs.Tabs, LocalTab | |
| Hide "All chats" tab | removes the default tab | HAVE tabs.Tabs.noMain | |
| Tab titles: text, icon, both; tabs top/bottom; last tab | tab look | HAVE tabs.TabLook, Tabs | |
| Remove sponsored messages | no ads in chats | HAVE Neko.hideSponsored | |
| AI hub (own URL, key, model) | rewrite, summarise, translate text | wip/f19 (order 32) | L, core.SettingsRegistry + message.MessageMenu |
| OCR | text from a picture | HAVE viewer.ViewerMenu (on-device) | |
| Favourite messages | local bookmarks and list | HAVE favorite.FavoritesPage, chatmenu.Bookmarks | |
| Custom fonts | own font files per role | F13 | |
| Multi-forward, no sender / no caption | many targets, cleaned copy | HAVE forward.ForwardSheet, SpecialForwardPage | |
| Message beautifier | styled outgoing text | HAVE send.Beautifier | |
| Select between | range selection | HAVE select.Between | |
| Select text piece | copy part of a message | HAVE select.MessageActions (copy piece) | |
| Screen Light | dimmer overlay | F13 | |
| Voice changer | effects on voice and calls | F13 (feature.voice already in staging) | |
| Proxy check, sort, import, export | proxy tools | HAVE proxy.ProxyTools | |
| Proxy off while VPN is on | auto disable | HAVE proxy.ProxyTools.offWithVpn | |
| Proxy rotation | switches dead proxy | OFFICIAL ProxyRotationController.java | |
| 10 accounts | more logins | HAVE account.Accounts (hooks NT11, NT13; needs native build) | |
| Bot-token login | sign in as a bot | HAVE login.BotLogin | |
| QR login | sign in by scanning | HAVE login.QrLoginSheet | |
| Scan a QR code in a picture | read QR | HAVE viewer.ViewerMenu | |
| Hide phone number | hidden in own UI | HAVE Neko.hideMyNumber | |
| Send no-quote / repeat / save / mention from menu | extra message actions | HAVE message.MessageMenu, forward, send.Mention (except repeat) | |
| Repeat message | sends the same message again | HAVE select.MessageActions.repeat (off in the menu by default) | |
| Message details, copy ID | technical info | HAVE message.MessageDetailsActivity | |
| View/copy message as JSON | raw dump | HAVE core.Json (Message details) | |
| Copy photo to clipboard | copy image | HAVE design.Clip.picture (off in the menu by default) | |
| Copy callback data / inline query | from bot buttons | HAVE message.MessageDetailsActivity | |
| Delete downloaded file | free one file | HAVE select.MessageActions | |
| Delete all own messages | wipe own messages in a chat | HAVE chatmenu.DeleteMine | |
| Ignore blocked users | hides their group messages | HAVE message.BlockedPeople | |
| Double-tap action (in/out) | reply, edit, save etc. | HAVE message.DoubleTap | |
| Confirm before voice/video/sticker/GIF | send guard | HAVE send.SendConfirm | |
| Ask before calling | confirm a call | HAVE send.SendConfirm | |
| Translator: providers, target, auto translate, in-message | translation without Premium | F13 | |
| Voice transcription (free provider) | voice to text | OFFICIAL TranscribeButton (without Premium on the phone itself) | |
| Larger photos, original video quality | send/view quality | HAVE message.MediaHabits.photoSide; OFFICIAL PhotoViewer.java quality menu | |
| Rear/front camera for round video | camera choice | HAVE message.MediaHabits.backCamera | |
| Voice enhancements | noise suppression | OFFICIAL AudioRecorderSettingsActivity.java | |
| Proximity off, keep/hide keyboard, greeting off, next channel off, mute bar off | chat habits | HAVE message.MediaHabits, ChatHabits | |
| Seconds in time, exact counts, tablet mode, predictive back | display | HAVE general.General, ChatHabits.shortCount, design.PageMotion | |
| Auto pause video on lock | pauses playback | OFFICIAL PhotoViewer.onStop | |
| Sticker size, hide time on stickers | sticker look | HAVE message.ChatLook.sticker (size; time stays) | |
| Max recent stickers | longer recent list | HAVE message.EmojiHabits.recent | |
| System emoji | phone emoji | HAVE message.EmojiHabits | |
| Custom emoji set import | own emoji pack file | HAVE general.Fonts (font file) | |
| Send file from URL | Telegram fetches a web file | HAVE send.LinkFile | |
| Markdown in the input | formatting by symbols | OFFICIAL MediaDataController.java (entities) | |
| Try to open all links in Instant View | reader for any link | HAVE message.ChatHabits.instant | |
| Fix link preview of other sites | rewrites links for previews (third-party sites) | HAVE send.LinkPreviews | |
| Auto inline bot | queries a bot from typed link | HAVE message.ChatHabits.postBot (off by default) | |
| Hide stories | no story row | HAVE chatlist.ListLook.stories | |
| Archive on pull down | reveals archive | OFFICIAL DialogsActivity.java | |
| Silence non-contacts | quiet strangers | OFFICIAL PrivacySettingsActivity.java (archive and mute new) | |
| Chat ID in profile | ID row | HAVE profile.ProfileMenu | |
| Visible mutual-contact mark | mark on a profile or row (filter exists: people.PeopleFilter) | HAVE profile.ProfileMenu | |
| Registration date (estimate) | account age (official Cells/UserInfoCell.java shows the month for new strangers only) | HAVE profile.ProfileMenu, only the month Telegram tells, no guess | |
| Datacenter status | ping of Telegram DCs | HAVE proxy.ServersPage | |
| Prefer IPv6 | network choice | HAVE proxy.ServersPage.ipv6 | |
| Accent as notification colour, sidebar/blur-avatar/glare/shadow tweaks | cosmetics | HAVE notify.Notices.themed, design.Holiday; sidebar/avatar tweaks SKIP (Telegram has no sidebar now); shadows go to the UI batch | |
| Alternative app icons | launcher icon | F13 | |
| Settings backup to a file | save and restore | HAVE core.NekoBackup | |
| Settings cloud sync | via Saved Messages | HAVE settings.BackupFile | |
| Diagnostics, anonymous data, bug report upload | crash/usage reports to a server | SKIP (data collection, own server) | |
| In-app update check from a channel | fetches APKs | SKIP (app is never published) | |
| Donate page | payments | SKIP (paid) | |
| Test backend box removed | no test-server switch | HAVE (hook Q3) | |

## B. AlfaGram (spec 02)

| Feature | What it does | State | Effort, extend |
|---|---|---|---|
| Hidden chats via title + code | separate list | HAVE lock.LockSettings, Gate | |
| Chat lock incl. Saved Messages | code per chat | HAVE lock.Locks | |
| Dangerous link and APK warnings | phishing alerts | HAVE files.AppCheck (links: official asks before hidden and odd addresses) | |
| Auto tabs with counters, automatic folders | type tabs | HAVE tabs.Tabs, TabCounters | |
| Hide "All chats" | no default tab | HAVE tabs.Tabs.noMain | |
| Remember last folder | reopen it | HAVE tabs.Tabs.last | |
| News tab hidden by default | off unless wanted | HAVE Neko.newsTab | |
| New Year decoration | snow, fireworks | HAVE design.Holiday | |
| Text recognition in photos | copy text | HAVE viewer.ViewerMenu | |
| Text recognition in stories, translate the result | same for stories | HAVE viewer.ViewerMenu.story | |
| 2.5x / 3x voice and video speed | faster playback | OFFICIAL ActionBar/ActionBarMenuSlider.java (up to 3x) | |
| Round video from gallery | send a file as round video | F13 (not sure F13 covers it) | |
| Camera choice for round video | front/back | HAVE message.MediaHabits.backCamera | |
| Auto-download round videos | fetch automatically | OFFICIAL DownloadController.java (not sure) | |
| Save others' stories to gallery | keep a story | MISSING for non-Premium (official button is Premium, Stories/PeerStoriesView.java; respect noforwards) | S, viewer.ViewerMenu |
| Uzbek Latin / Cyrillic / new alphabet, type-convert, UI | alphabets | F13 | |
| No sponsored messages | no ads | HAVE Neko.hideSponsored (owner order 24) | |
| User ID in profile menu | tap to copy | HAVE profile.ProfileMenu | |
| Estimated registration date | account age | HAVE profile.ProfileMenu, only the month Telegram tells, no guess | |
| Mutual contact marks | visible mark | HAVE profile.ProfileMenu | |
| Accept all join requests | one tap | HAVE people.JoinRequests | |
| Chat statistics | graphs | OFFICIAL StatisticActivity.java (admins) | |
| Separate Photos and Videos tabs | shared media | HAVE profile.ProfileTabs | |
| Go to beginning, copy message ID | jump, ID | HAVE chatmenu.Jump, message.MessageDetailsActivity | |
| QR login | sign in | HAVE login.QrLoginSheet | |
| Bot-token login | sign in as bot | HAVE login.BotLogin | |
| Chat export | save a chat to files | HAVE chatmenu.ChatExport | |
| Up to 10 accounts | logins | HAVE account.Accounts (native build needed) | |
| Silent sending for everything | every message without sound | HAVE send.SendConfirm.silent | |
| Question before calling | confirm | HAVE send.SendConfirm | |
| Pause one account's notifications | per account | HAVE account.Accounts | |
| AlfaGram page, Yandex ads | their server, ads | SKIP | |

## C. aka Messenger (spec 25)

| Feature | What it does | State | Effort, extend |
|---|---|---|---|
| Folder tabs top/bottom, icon or name; folder name in header | tab look | HAVE tabs.TabLook, chatlist.ListTitle | |
| Marked message, first message | bookmark, jump | HAVE chatmenu.Bookmarks, Jump | |
| Advanced forward and quote | edit before forwarding | HAVE forward.SpecialForwardPage | |
| Contact changes, special and online contacts | people watch | HAVE people.PersonEvents, Watch, FinderPage | |
| Cache cleaner | free space | HAVE files.Storage | |
| Tap picture opens profile | touch action | HAVE general.PictureTouch | |
| Own fonts | fonts | F13 | |
| Ten accounts | logins | HAVE account.Accounts | |
| Hide stories | no row | HAVE chatlist.ListLook.stories | |
| Reset all settings | defaults | HAVE core.NekoBackup / settings.NekoSettingsActivity | |
| Ask before sticker/GIF/voice | send guard | HAVE send.SendConfirm | |
| Hidden chats (hold round button + code) | vault | HAVE lock.LockSettings.access | |
| Dictation button | speech to text, on-device only | OFFICIAL ui/Dictation (on the phone, own models, swipe from the microphone) | |
| ID finder, phone number finder | open an account | HAVE people.FinderPage | |
| GIFs as videos | seek bar | HAVE viewer.ViewedGif | |
| "Hid" / "shows" phone number events | own wording for these | HAVE people.PersonEvents | |
| Premium shop, aka proxies, IPTV, feedback, adverts and ad SDKs | shop, their server, ads | SKIP | |

## Last, off by default (Telegram terms)

None of these is built (PLAN2 F17). Each needs its own switch.

| Feature | Source | What it does | State | Effort, extend |
|---|---|---|---|---|
| Ghost mode; separate "no read receipts"; quick tiles | old, AlfaGram, aka | hides online, typing, read | MISSING | M, core (beside NoReports) |
| Anonymous story view | AlfaGram | no view mark | MISSING | S, same switch page |
| Always online | AlfaGram | online while closed | MISSING | M, download.DownloadService pattern |
| Keep deleted messages + list | old, AlfaGram, aka | stays with trash mark | MISSING | L, core.NekoDb / StoredMessages |
| Edit history | old, AlfaGram, aka | earlier texts with times | MISSING | M, core.NekoDb |
| Typed-not-sent log | AlfaGram | keeps drafts never sent | MISSING | S, drafts |
| Online history, profile change log | AlfaGram | local logs | HAVE people.Watch, PersonEvents (already built) | |
| Keep view-once photo/video/voice/round | old, AlfaGram | save and replay | MISSING | M, viewer.ViewerMenu |
| Save from restricted chats, re-send instead of forward | old | bypass protected content | MISSING | M, forward.MessageCopies |
| Ignore content restriction | old (Nekogram) | shows restricted chats | MISSING | S, message.ChatHabits |

Also gated by Telegram Premium, not by the terms list above but worth a decision: saving others' stories (section B).

## Not checked
- Nothing was built or run; HAVE means the class and its setting row exist in staging, not that it works.
- Old features were taken from docs, strings, NekoConfig keys and two class headers, not by walking the old app.
- aka method bodies were not read; aka items come from spec 25 only.

12-26: rows 155-164 (ghost, view-once, kept and edited messages, protected chats) were built in m64; left out on purpose: always online, typed-not-sent log, ignoring content restriction, saving others' stories.
Hidden section "Show full page input": since m80 the code is asked in the title bar, on the full page only when the switch is on. "Close chat when added": in Telegraph it only acts when something is shared into one chat (LaunchActivity), so ours is named after that.
