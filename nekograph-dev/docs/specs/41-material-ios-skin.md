# Skin "Material iOS" (orders 33-42)

**The rule (orders 41, 42).** Where: every place that has Liquid Glass in Telegram iOS, no other; Nekograph's own menus and buttons of the same kind get it too.
What: one thing, MaterialGlass, whole: optics, motion, press, glow, melting, in its own style (springs, circle to rounded square), not Apple's.
Layout stays Telegram Android's.

## Places in Telegram iOS (public source, commit 4334a02, read 2026-12-26)

| Place in iOS | How it moves there | Here |
|---|---|---|
| Header buttons, title capsule, search field | grow under a finger; the button turns into its menu | glass yes; menu yes (GC32-35); press of header buttons OPEN |
| Tab bar at the bottom, folder tabs, tabs of profile, attach and emoji panel | liquid lens slides, stretches | bottom, folders, tabs over lists yes; attach and emoji panel OPEN |
| Menus (three dots, hold on a message, on a chat), reactions bar | panel of glass | menus over a page GC37; hold on a message, reactions CHECK |
| Message field, attach, microphone, send (tinted blue) | send fades and grows in | yes; drop into send is ours (order 39) |
| Round buttons in a chat | fade, grow from .2 | yes; they come out of each other, ours |
| New message, camera | glass buttons of the header | floating here: glass, camera flows out of plus |
| Selection bar, search in chat, join/unblock bar at the bottom | glass | CHECK |
| Date over messages, share button at a message | glass capsule | OPEN |
| Mentions, commands, hashtags over the field | glass panel | CHECK |
| Dialogs, toasts, sheet buttons | glass panel, buttons grow | buttons yes; dialogs, toasts CHECK |
| Photo and video viewer, player buttons | glass | CHECK (10 s buttons without liquid, order 39) |
| Passcode keys, banner of a new message | glass | CHECK |
| Switches, sliders | the system's own glass | yes |
| Checkboxes, radio buttons | NO glass | kept: he asked for checkboxes by name (orders 34, 39) |

## How each control looks and moves

| Control | Look | Motion | In MaterialGlass |
|---|---|---|---|
| Switch | tinted glass track, white bead | each edge on its own spring, stretches, clears at speed, can turn round | no, ours |
| Checkbox, square and round | clear glass with a ring, filled when chosen | fill first, tick drawn after it | no, ours |
| Radio button | the same, white bead in the middle | bead pops out of the middle | no, ours |
| Slider, step slider | bead is a lens over its bar | held: grows and clears | no, ours |
| Buttons | rim light of glass over the button's colour | press grows up to 6dp a side, a tap shows 75% of it at least | yes |
| Bottom tabs | one pill of glass | slides, front edge first; follows a finger | yes (toolbar) |
| Folder tabs, tabs above lists | the same pill | stretches between tabs, also under a finger | yes (toolbar) |
| Menus | Telegram's | spring out of their corner | yes (FAB menu) |
| Header buttons, bars | Telegram's glass places with MaterialGlass optics (G1) | Telegram's | yes |

Springs (damping / stiffness): front edge .7/700, back edge .8/300, press .8/200, menu .75/300.

Left out on purpose: neighbours that make room (Telegram's rows do not move), merging (only inside one surface), glass over the background of rows (rule of MaterialGlass: no captured glass on content that scrolls; the bent bar is calculated instead).
Below Android 13 or on a software canvas: flat colour with a thin edge, same motion.

## Melting (orders 36-39)

One class, `GlassMelt`, and one shader, `neko_glass_melt.agsl` (MaterialGlass: smooth union, tint by the same weight, bevel, rim).
The piece on its way is drawn as one drop with the piece it leaves; that one goes on drawing itself, so the shader leaves its inside out.
Melting = 60/96 of the height x 4t(1-t): nothing at rest, then Telegram's own glass is drawn again.

| Place | What flows | Hook |
|---|---|---|
| Chat, round buttons over the field | the lowest out of the field, the others out of the one below | GC24-GC27 |
| Chat list, camera button | out of the round button, colour runs with it | GC28, GC29 |
| Message field, circle at the end | text typed: a drop from the left runs into the circle | GC30, GC31 |
| Header menus | Telegram's own overlay (SimpleActionBarMenuOverlay) for every header | GC32-GC35 |
| Checkbox | fill is a drop out of the middle, tick after it | GC3-GC5 |
| Press on round glass buttons | circle to rounded square, 36 % less radius | GlassPress |

Press: grows 12 %, glows, round ones become rounded squares (also plus and send).

Left out on purpose: round hold menu, 10 s buttons of the player (order 39); neighbours nudged by a press.
A menu with a view on top of it, in a sheet or in a page whose root is not a FrameLayout opens in a window as before.

## Checked against Telegram for iOS, 12-26 (order 50)
- Folder tabs are ONE bar of glass with a pill inside (3 pt from the edge); the date is a small round piece; the share button at a message is glass that does not move.
- Reactions bar, mentions / commands / hashtags panel, dialogs, photo viewer buttons, passcode keys: glass in both. Telegram for Android draws it itself; the round buttons over a photo also change their shape under a finger here (GC25); the passcode keys keep Telegram's own rim and only grow (GC11).
- Banner of a new message inside the app: iOS only, Android shows its own notification.
- Checkboxes and radio buttons: no glass on iOS; kept because the owner asked for them by name.
