# Nekograph

An unofficial Telegram client for Android with a lot of extras: tabs, a real download manager, hidden chats and accounts, Ghost mode, kept deleted messages, themes, and buttons made of moving glass.

Version `13.4.6-15` means: built on Telegram **13.4.6**, our build number **15**.

> **Read this first.** Nekograph is a hobby project. I make it for fun and for my own phone.
> - It comes **as it is, without any warranty**. I take no responsibility for lost messages, limited or banned accounts, broken phones or anything else that happens because of it.
> - **What you do with it is your responsibility**, not mine. Do not use it to harm, spy on or cheat anybody, and follow the law where you live.
> - It is **not made, checked or supported by Telegram**. It uses the Telegram API and is part of the Telegram ecosystem, but some features (Ghost mode, keeping view-once media, hiding sponsored messages, saving from restricted chats) go against [Telegram's rules for apps](https://core.telegram.org/api/terms). Telegram may limit accounts or the app because of them. If you do not want that risk, leave them off or use the official app.
> - Think of the other person too: something sent as "view once" was meant to be seen once.

## Install
1. Download the APK and open it. Android asks once whether this source may install apps.
2. "App not installed"? An old Nekograph from before December 2026 is still there. Uninstall it first; it was signed with another key. Your chats stay on Telegram's servers. Secret chats and settings of the old app are lost.
3. Samsung: *Settings > Security and privacy > Auto Blocker* has to be off while you install.
4. Log in with your number and the code. Allow the app to run in the background, or messages come late.

The app has no account of its own, no advertising and no statistics. It talks to Telegram, and to others only when you use what needs them (see *Privacy of the app itself*).

## Where everything is
**Settings > Nekograph settings.** The search at the top finds every switch. Hold a row to reset it or to copy a link to it. The three dots there hold *Backup & Restore*. After an update from a version before 15 the settings start anew once; *Backup & Restore > Settings before version 15* brings the old ones back.

✅ = on from the start, ⬜ = you switch it on yourself.

### Main screen: *Chats List (Main Page)*
| Feature | | What it does |
|---|---|---|
| Tabs | ✅ | All chats, then the built-in tabs (Unread, Favorite, User, Group, Channel, Bot), then your own Telegram folders. Hold a tab for its menu: hide, sort by unread, mark all as read, mute all |
| Icons and three-dot menu | ✅ | Choose which icons stand in the bar and what is in the menu. Download Manager can stand in the bar |
| Categories | ⬜ | Your own groups of chats, laid over all tabs |
| Chat Preview | ✅ | Hold a picture to look into a chat without marking it as read |
| Open last chat on launch | ⬜ | Starts where you stopped |
| Monthly recap | ✅ | What your month looked like, counted only on the phone |

### In a chat: *Chat*
| Feature | | What it does |
|---|---|---|
| Kept messages | ✅ | *Deleted and edited messages*: what others delete stays visible to you, with its files, and an edited message shows its earlier texts. Only what your phone had received can be kept |
| Menu of a message | ✅ | Choose its entries and their order: repeat, save, copy a part, details, translate, AI and more |
| Chat Bars | ✅ | Recent chats and group members as a bar inside the chat |
| Short Messages | ✅ | Long texts are folded |
| Video links | ✅ | *Links*: a link you send to a video arrives as the video, through @bruhloadbot. For received links the app asks |
| Voice changer, Noise suppression | ⬜ | *Bottom Panel*: for voice messages and calls |
| Quality of photos, voice and round videos | ✅ | *Bottom Panel* |
| Ask before sending | ✅ | *Bottom Panel*: round videos wait for Send, other kinds if you like |
| Bubble style, check style, emoji, sizes | ✅ | *List*, *Emoji*, *Sizes* |
| Translate whole chats | ⬜ | *List* |

### Saving and downloads: *Storage & Media*
| Feature | | What it does |
|---|---|---|
| Save from protected chats | ✅ | Save, forward and photograph in chats that forbid it. Secret chats and paid media stay closed |
| View-once photos, videos, voice | ✅ | A save button in the opened photo or video puts it into your gallery. *Keep view-once media* (⬜) keeps them by itself |
| Save stories | ✅ | A save button in stories |
| Save automatically | ⬜ | New media of chosen chats goes to the gallery |
| Download Manager | ✅ | Queues, times, speed, only on Wi-Fi, several files at once |
| File Manager | ✅ | All files of all chats, with filters |
| Storage cleaner | ✅ | Shows and clears what takes space |

### Forwarding: *Forward*
Forward to several chats at once, with or without the sender's name and the caption, edit before sending, tabs and folders in the sheet (✅).

### Privacy: the first page, under *Privacy*
| Feature | | What it does |
|---|---|---|
| Passcode or Pattern Lock | ⬜ | Locks the app |
| Lock Chats | ⬜ | A code for single chats |
| Hidden Section | ⬜ | Chats that nobody sees until the code is typed |
| Hidden Accounts | ⬜ | The same for whole accounts |
| Ghost mode | ⬜ | Others do not see that you are online, reading or typing. The ghost button above the chats switches it; hold it for its settings. A small ghost marks what you read that way |
| Always online | ⬜ | The opposite. The last row on the Ghost mode page |
| Join link blocker | ✅ | Other apps cannot push you into channels |
| Hide sponsored messages | ✅ | |

### People
| Feature | | Where |
|---|---|---|
| Online times and special contacts | ⬜ | *Special contacts*: tells you when a chosen person comes online |
| Name, photo and number changes | ✅ | *Contact changes* |
| Online contacts, ID finder | ✅ | *Contacts* |
| Several accounts, sorted, numbered, switched off | ✅ | *Accounts* |
| Auto answer | ⬜ | *Auto answer*: really sends your text to people who write to you |

### AI with your own Claude key: *Chat > AI Tools*
Off until you type your own key from Anthropic. The key stays on the phone, encrypted. Then: summarise, translate, rewrite, answer, *Ask AI* about a message, and an AI chat. Only the text you pick is sent.

### More
| Feature | Where |
|---|---|
| Draft texts, Quick Links, Favorite messages, Timeline, Hashtags+ | each has its own page |
| Toast notifications: a line on the screen when somebody types, reads or comes online | *Toast notifications* |
| Own fonts, app icon, faster downloads, proxy tools | *General* |

## Look
- **Themes:** *Settings > Chat Settings > Browse Themes*, 27 built in. The green one, "Telegraph", is worn from the start. *Create new theme* makes your own.
- **Material glass** (*General*, ✅): buttons, switches, menus and bars are glass that moves under your finger, made with [MaterialGlass](https://github.com/dev-limucc/MaterialGlass). It never changes the colours of a theme. Needs Android 13 or newer. Off = the normal look.

## Privacy of the app itself
No statistics, no crash reports, no server of ours. Connections besides Telegram, only when you use them: map pictures (OpenFreeMap, Esri), @bruhloadbot for video links (through Telegram), Anthropic for the AI tools. Off until you switch them on: translation by Google, song covers from Apple, search suggestions. If Telegram cannot be reached, Telegram's own code asks a public address service, as in the official app.

## Updates
A new version is a new APK; install it over the old one and nothing is lost. The number before the dash is Telegram's version, the number behind it counts ours.

## The source: where things are
- `TMessagesProj/src/main/java/org/nekograph/`: everything that is ours. One package for each feature.
- Official files are changed in single lines that end with `// NEKO:<id>`. `nekograph-dev/docs/HOOKS.md` says what each of them does.
- `nekograph-dev/staging/`: the same parts before they are laid over the official source, with the tests of the debug build.
- `nekograph-dev/tools/`: build, patches and tests. The patches are in `tools/patches/`.
- `nekograph-dev/docs/specs/`: what each feature does.

## Build
JDK 17, Android SDK 36. The scripts expect this tree as `app/`, with `staging/`, `tools/` and `docs/` beside it.

`bash tools/build.sh phone` makes the APK for a phone (arm64), `bash tools/build.sh lean` the one for the test phones.

## What is not here
- `local.properties`: the Android SDK folder, `apiId` and `apiHash` from my.telegram.org.
- `keys/`: the signing key. **Without it a new APK does not install over the old one. Keep a copy of that folder.**
- `TMessagesProj_AppStandalone/google-services.json`.

## Licence
Nekograph is built on [Telegram for Android](https://github.com/TelegramMessenger/Telegram-Android), GPL-2.0 (see LICENSE). Everybody who got the app may ask for the source of that version: write to the channel. "Telegram" is a trademark of Telegram FZ-LLC; this app is not affiliated with it.
