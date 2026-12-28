# Hook register
One line per `// NEKO:<id>` marker in official files. tools/check_hooks.sh compares this table with the code.

**Version of Nekograph:** the number of our build is `BUILD` at the top of `tools/patches/p171_start.py`, the only place where a new release changes it. Name = Telegram's version, a dash, our build (13.4.6-15). Code for Android = Telegram's code × 1000 + our build (7421015).

| Id | File | Anchor | Purpose |
|---|---|---|---|
| Q1 | ui/LoginActivity.java | PhoneView constructor, before bottomSpacer | extra login buttons |
| Q2 | messenger/MessagesController.java | processUpdateArray, before TL_updateServiceNotification | QR login confirmed on another device |
| Q3 | ui/LoginActivity.java | allowTestBackend | no "Test Backend" box |
| APP1 | messenger/ApplicationLoader.java | onCreate, right after applicationHandler (posting works from here) | declare our settings |
| SE1 | ui/SettingsActivity.java | fillItems, before the Help header | our rows, hides promo rows; "Accounts" stands in the card of the other accounts when some are shown |
| SE2 | ui/SettingsActivity.java | onClick switch | opens our settings, the accounts and the page of a bot |
| SE3 | ui/LinkManager.java | handleTg, before the official settings links | tg://settings/neko links: a page, a row, the search, a queue of downloads |
| SE4 | ui/ProfileActivity.java | SearchAdapter constructor | our settings in the official settings search |
| SE5 | ui/SettingsActivity.java | setInfo, phone number | hide my number |
| S5b | ui/SettingsActivity.java | setInfo, username | no leading dot when the number is hidden |
| N1 | ui/ActionBar/ActionBarLayout.java | startLayoutAnimation, before if (open) | our open/close animation |
| N1b | ui/ActionBar/ActionBarLayout.java | startLayoutAnimation duration | its length |
| N1c | ui/ActionBar/ActionBarLayout.java | onAnimationEndCheck end | reset offsets when cut short |
| N2 | ui/ActionBar/ActionBarLayout.java | onTouchEvent, before both prepareForMoving | finger swipe = shrinking page |
| N2b | ui/ActionBar/ActionBarLayout.java | onTouchEvent move | page offset for the finger |
| N2c | ui/ActionBar/ActionBarLayout.java | onTouchEvent move | same offset for the clip |
| N2d | ui/ActionBar/ActionBarLayout.java | onTouchEvent(null) | clear the back state |
| N3 | ui/ActionBar/ActionBarLayout.java | animateBackEndAnimation | page fades away |
| N3b | ui/ActionBar/ActionBarLayout.java | drawChild scrim | scrim fades with it |
| APP2 | ui/LaunchActivity.java | onResume | phone colours; always online is checked again; a file picker is over; the window may be photographed again |
| D1 | ui/ChatActivity.java | after fillMessageMenu in createMenu | "Add to downloads" in the message menu |
| D2 | ui/ChatActivity.java | processSelectedOption start | its click |
| D3 | ui/ChatActivity.java | createActionMode, before the visibilities | our "more" menu in the selection bar |
| D4 | ui/ChatActivity.java | addToSelectedMessages, after createActionMode | its entries follow the selection |
| D5 | ui/ChatActivity.java | action bar onItemClick start | its clicks; the bar is renewed once, after the last of many |
| D6 | ui/Components/SharedMediaLayout.java | after forwardItem | menus of forward and of the three dots in shared media |
| D7 | ui/Components/SharedMediaLayout.java | onActionBarItemClick start | its click |
| D8 | ui/Components/SearchViewPager.java | after forwardItem | menus of forward and of the three dots in search |
| D9 | ui/Components/SearchViewPager.java | onActionBarItemClick start | its click |
| D10 | ui/DialogsActivity.java | before downloadsItem | our icons in the bar (none by default) |
| D12 | messenger/FileLoadOperation.java | updateParams, before isStory | download speed |
| I1 | ui/IntroActivity.java | titles[0] | our name and texts |
| I2 | ui/IntroActivity.java | logo circle texture | our colour |
| LG1 | ui/LoginActivity.java | setPage | no call permissions |
| LG2 | ui/LoginActivity.java | field | no call permissions |
| LG3 | ui/LoginActivity.java | before createView | navigation bar in the page colour |
| LG4 | ui/IntroActivity.java | before createView | navigation bar in the page colour |
| LG5 | ui/IntroActivity.java | bottomPages | page dots in the theme colour |
| P1 | messenger/MessagesController.java | constructor, mapProvider | maps through Telegram |
| P2 | messenger/MessagesController.java | updateConfig, before putInt | maps through Telegram |
| P3 | ui/web/AddressBarList.java | setInput | no suggestions unless wanted |
| C1 | ui/DialogsActivity.java | showItemOptions, after archive | our three-dot menu |
| C1b | ui/DialogsActivity.java | showItemOptions, first line | the menu can open a second page ("More") |
| C2 | ui/DialogsActivity.java | checkUi_itemOptionsVisibility | our icons follow the three dots |
| C3 | ui/DialogsActivity.java | checkUi_itemPasscodeVisibility | official lock button off |
| C4 | ui/DialogsActivity.java | onResume | icons follow the passcode |
| U1 | ui/Components/UniversalAdapter.java | bind VIEW_TYPE_TEXT_CHECK | our descriptions wrap |
| M1 | ui/ChatActivity.java | firstLoadMessages, result list scroll, checkScrollForLoad (3 calls) | our multi-chat page loads its own messages |
| M2 | ui/ChatActivity.java | createView, before the search result list is shown | no result list on our page |
| M3 | ui/ChatActivity.java | updateBottomOverlay | no search bar on our page |
| M4 | ui/ChatActivity.java | createView, after bottomOverlay is filled | our bar in the place of the input |
| M5 | ui/ChatActivity.java | calculateInputIslandHeight, first line | height of that bar |
| M6 | ui/ChatActivity.java | createEmptyView, before isFiltered | our empty view |
| C5 | messenger/LocaleController.java | formatDateChat | the year is always shown between messages |
| M7 | ui/ChatActivity.java | isSkeletonVisible, first line | no grey placeholder bubbles on our page |
| M8 | ui/ChatActivity.java | updateActionModeTitle, start of a selection | only the number of selected messages |
| M9 | ui/ChatActivity.java | checkActionBarMenu, first condition | no auto-delete badge on our page |
| A1 | messenger/MessagesController.java | getSponsoredMessages, first line | no sponsored posts in channels and bots |
| A2 | messenger/video/VideoAds.java | load, after the loading check | no ads over videos |
| A3 | ui/Adapters/DialogsSearchAdapter.java | searchDialogs, sponsoredQuery | no sponsored search results |
| A4 | ui/NewsAds.java | Queue.load, after the loading check | no ads in the feed |
| A5 | messenger/MessagesController.java | checkPromoInfoInternal, res.peer == null | no sponsor channel of a proxy |
| G1 | ui/Components/blur3/LiquidGlassEffect.java | constructor | MaterialGlass shader for all glass, when chosen |
| G2 | messenger/LiteMode.java | loadPreference, value | glass on by default |
| G3 | ui/Components/blur3/drawable/BlurredBackgroundDrawable.java | lightAngle | the light comes from the top left, as in the shader |
| S1 | ui/DialogsActivity.java | selection bar of the chat list | Select between, Select all |
| S2 | ui/DialogsActivity.java | selection bar of the chat list | Select between, Select all |
| S3 | ui/DialogsActivity.java | selection bar of the chat list | Select between, Select all |
| S4 | ui/TopicsFragment.java | selection bar of topics | the same |
| S5 | ui/TopicsFragment.java | selection bar of topics | the same |
| S6 | ui/TopicsFragment.java | selection bar of topics | the same |
| S6b | ui/TopicsFragment.java | selection bar of topics | the same |
| S7 | ui/ProxyListActivity.java | selection bar of proxies | the same |
| S7b | ui/ProxyListActivity.java | selection bar of proxies | the same |
| S7c | ui/ProxyListActivity.java | selection bar of proxies | the same |
| S8 | ui/Components/SharedMediaLayout.java, SearchViewPager.java | constructor, first icon, also in secret chats, not for stories; showActionMode, before speedItem | Select between |
| S8b | ui/Components/SharedMediaLayout.java, SearchViewPager.java | selection bar | Select between |
| S8c | ui/Components/SharedMediaLayout.java, SearchViewPager.java | selection bar | Select between |
| S8d | ui/Components/SearchViewPager.java | onActionBarItemClick | Select between in the results and in the downloads |
| S9 | ui/DialogsActivity.java | onItemClick | our icons of the search selection reach the search |
| S10 | ui/Components/SharedMediaLayout.java, SearchViewPager.java | number of selected changes | what the three dots offer |
| S11 | ui/Components/SharedMediaLayout.java, SearchViewPager.java | number of selected changes | what the three dots offer |
| S12 | ui/ChatActivity.java, SharedMediaLayout.java, SearchViewPager.java | limit of 100 | 1000 |
| S13 | messenger/MessagesController.java | deleteMessages | more than 100 go in parts |
| P4 | ui/LoginActivity.java | field syncContacts | contacts are uploaded only when the user ticks the box |
| P5 | messenger/UserConfig.java | field syncContacts | the same default for the account |
| M10 | ui/ChatActivity.java | hashtagSearchUpdated, after endReached | a multi-chat page has no search results to refresh |
| S14 | ui/ChatUsersActivity.java | field | selecting members, removed users, exceptions |
| S14b | ui/ChatUsersActivity.java | createView, after the root view | selecting members, removed users, exceptions |
| S14c | ui/ChatUsersActivity.java | removeSelected | selecting members, removed users, exceptions |
| S14d | ui/ChatUsersActivity.java | bar clicks | selecting members, removed users, exceptions |
| S14e | ui/ChatUsersActivity.java | row tap | selecting members, removed users, exceptions |
| S14f | ui/ChatUsersActivity.java | long press | selecting members, removed users, exceptions |
| S14g | ui/ChatUsersActivity.java | row bind, twice | selecting members, removed users, exceptions |
| S14h | ui/ChatUsersActivity.java | back | selecting members, removed users, exceptions |
| S15 | ui/ContactsActivity.java | before the delete icon | select all, edit, block, share, add to a chat |
| S15b | ui/ContactsActivity.java | after the delete icon | select all, edit, block, share, add to a chat |
| S15c | ui/ContactsActivity.java | bar clicks | select all, edit, block, share, add to a chat |
| S15d | ui/ContactsActivity.java | updateSelectedCount | the bar of selected contacts: what fits those who are selected |
| T1 | messenger/MessagesController.java | getDialogFilters | the tabs: folders of the account and local ones |
| T2 | messenger/MessagesController.java | removeFolderTemporarily | freezes the shown tabs |
| T3 | messenger/MessagesController.java | maybeSaveFilterCache | sort by unread in a tab |
| T4 | messenger/MessagesController.java | sortDialogs | sort by unread in the main list |
| T5 | ui/Components/FilterTabsView.java | field TAB_PADDING_WIDTH | tab margin |
| T5b | ui/Components/FilterTabsView.java | removeTabs | tab margin |
| T6 | ui/Components/FilterTabsView.java | getNextPageId | infinite swipe |
| T7 | ui/Components/FilterTabsView.java | setIsEditing | saves the order of all tabs |
| T7b | ui/Components/FilterTabsView.java | setIsEditing | only real folders go to the server |
| T8 | ui/FilterCreateActivity.java | saveFilterToServer | local tabs are never sent |
| T8b | ui/FilterCreateActivity.java | after creating | only real folders |
| T9 | ui/FiltersSetupActivity.java | three lists | only real folders |
| T9b | ui/FiltersSetupActivity.java | createFolder | limit counts only real folders |
| T9c | ui/FiltersSetupActivity.java | suggested folder | order among real folders |
| T10 | ui/DialogsActivity.java | updateFilterTabs, main tab | icon and name of a tab of this account |
| T10b | ui/DialogsActivity.java | updateFilterTabs, other tabs | icon and name of a tab of this account |
| T11 | ui/DialogsActivity.java | updateFilterTabs | default tab |
| T11b | ui/DialogsActivity.java | updateFilterTabs | the tab a new page opens: the chosen one in the chat list, "All chats" in the archive and where a chat is chosen |
| T12 | ui/DialogsActivity.java | getTabCounter | own counters; tabs above the archive count the archived chats |
| T13 | ui/DialogsActivity.java | didSelectTab | menu of a held tab |
| T14 | ui/DialogsActivity.java | onPause | last opened tab |
| T15 | ui/DialogsActivity.java | updateCounters | no "remove from folder" in local tabs |
| T15b | ui/DialogsActivity.java | updateCounters | "add to folder" in local tabs |
| T16 | ui/DialogsActivity.java | swipe | infinite swipe |
| S16 | ui/DialogsActivity.java | end of updateCounters | entries of the bar of selected chats |
| S16b | ui/DialogsActivity.java | bar clicks | favourite, home screen, add to group, link, preview |
| S16c | ui/DialogsActivity.java | showChatPreview(long) | preview from the selection, also of a chat whose row is not on the screen |
| T17 | ui/FiltersSetupActivity.java | updateRows | two groups: ours with a line that says they are only on this phone, and the folders of the account |
| T17b | ui/FiltersSetupActivity.java | swapElements | order of ours, or of the folders of the account |
| T17c | ui/FiltersSetupActivity.java | moveElementToStart | main tab first |
| T17d | ui/FiltersSetupActivity.java | row tap | a local tab has nothing to edit: its places are asked |
| T17e | ui/FiltersSetupActivity.java | row menu | where the folder is shown: main page, forward sheet |
| K1 | ui/DialogsActivity.java | nekoCategory | only the chats of the active category |
| K1b | ui/DialogsActivity.java | getDialogsArray | uses it in the normal chat list and where a chat is chosen |
| T18 | ui/Components/FilterTabsView.java | Tab.setTitle | the icon of the first tab stays when the bar shortens its name |
| R1 | tgnet/ConnectionsManager.java | sendRequestInternal, first line | usage reports are refused at the network exit |
| R2 | messenger/FeedReports.java | enqueue, first line | opened links, media and channels are not stored or sent; likes pass |
| R3 | messenger/FeedReports.java | hold, before the copy | the same for timed actions |
| R4 | messenger/FeedReports.java | Reads.add, first line | how long a post was looked at is not kept |
| R5 | messenger/simbinding/SimBindDiagnostics.java | isEnabled, first line | no SIM and background diagnostics |
| QL1 | ui/MainTabsActivity.java | openFoldersSelector, after the first check | hold on Chats opens Quick Links; the folder list is still there as a choice |
| CP1 | ui/DialogsActivity.java | showChatPreview | holding the picture of a chat opens our preview sheet, which vibrates by itself |
| H1 | ui/DialogsActivity.java | createView, title | our name as text instead of Telegram's logo picture |
| H2 | ui/DialogsActivity.java | showScrollbars | another tab is open: its name becomes the title |
| H3 | ui/ActionBar/ActionBar.java | drawChild | snow or fireworks around the title |
| HB9 | ui/ActionBar/ActionBar.java | drawChild | Telegram's snow at the title only "by date" |
| HB10 | ui/Components/SizeNotifierFrameLayout.java | checkSnowflake | snow or fireworks behind messages |
| LO1 | ui/DialogsActivity.java | updateStoriesVisibility | stories in the title bar |
| LO2 | ui/DialogsActivity.java | updateProxyButton | icon of running downloads |
| LO3 | ui/DialogsActivity.java | ContentView onTouchEvent | change tabs by swiping |
| LO4 | messenger/MessageObject.java | text of a cleared history | "History was cleared" |
| LO5 | ui/Adapters/DialogsAdapter.java | updateItemList | contacts under a short list |
| T22 | ui/Components/FilterTabsView.java | onMeasure | all tabs on the bar |
| FW17 | ui/Components/ShareAlert.java | constructor | swiping between tabs in the forward sheet; more chats are loaded near its end |
| MH1 | ui/ChatActivity.java | createMenu | reactions in the message menu |
| MH2 | ui/Components/ChatActivityEnterView.java | updateSendAsButton | button to send as a channel |
| MH3 | ui/Components/ChatActivityEnterView.java | updateBotButton | bot button in groups; the keyboard of a bot always has its button |
| MH4 | ui/Components/ChatAttachAlert.java | constructor | camera in the attach menu |
| MH5 | messenger/MediaController.java | playNextMessageWithoutOrder | next music is not played: it stops at the ended track, whose place in the list stays, also when the list repeats |
| MH6 | messenger/MediaController.java | checkIsNextMusicFileDownloaded | next music is not downloaded |
| MH7 | ui/ChatActivity.java | createEmptyView | greeting sticker |
| MH8 | utils/recorder/round/RoundVideoSession.java | constructor | round video starts with the back camera |
| AT1 | ui/DialogsActivity.java | createView | tabs above the archived chats |
| AT2 | ui/DialogsActivity.java | switchToCurrentSelectedMode | a tab of the archive leaves the shared filter alone |
| AT3 | ui/DialogsActivity.java | getDialogsArray | chats of a tab of the archive, only in the archive itself |
| AT4 | ui/DialogsActivity.java | onResume | the archive does not follow the tab of the main list |
| U2 | ui/Components/UniversalAdapter.java | onBindViewHolder | no line before our switches |
| AV1 | ui/Cells/DialogCell.java | fields | margin before the photo |
| AV2 | ui/Cells/DialogCell.java | fields | text starts behind the photo |
| AV3 | ui/Cells/DialogCell.java | update | radius of the photo |
| AV4 | ui/Cells/DialogCell.java | buildLayout | photo, right to left |
| AV5 | ui/Cells/DialogCell.java | buildLayout | small pictures behind the photo |
| AV6 | ui/Cells/DialogCell.java | buildLayout | size of the photo |
| AV7 | ui/Cells/DialogCell.java | buildLayout | photo, right to left |
| AV8 | ui/Cells/DialogCell.java | buildLayout | small pictures behind the photo |
| AV9 | ui/Cells/DialogCell.java | buildLayout | size of the photo |
| AV10 | ui/Cells/ProfileChannelCell.java | constructor | text behind the photo |
| AV11 | ui/TopicsFragment.java | onBindViewHolder | text behind the photo |
| XI1 | ui/ChatActivity.java | onMeasure | search button in the header |
| XI2 | ui/ChatActivity.java | createView | own menu or proxy as the button before the dots |
| XI3 | ui/ChatActivity.java | onMeasure | search stays in the menu when the button is another one |
| XI4 | ui/ChatActivity.java | createView, didReceivedNotification | call goes to the menu when the button is another one |
| BT1 | ui/DialogsActivity.java | onMeasure | no room at the top |
| BT2 | ui/DialogsActivity.java | calculateListViewPaddingBottom | room at the bottom |
| BT3 | ui/DialogsActivity.java | updateContextViewPosition | place of the tab bar |
| BT4 | ui/DialogsActivity.java | onBottomOffsetChange | round button above the tabs |
| BT5 | ui/DialogsActivity.java | updateFloatingButtonOffset | round button above the tabs |
| BT6 | ui/DialogsActivity.java | blur3_InvalidateBlur | glass behind the tabs |
| BT7 | ui/DialogsActivity.java | blur3_InvalidateBlur | glass without the main tabs |
| BT8 | ui/DialogsActivity.java | createView | makes the tab bar known, with its list, before it is measured |
| PS1 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS2 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS3 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS4 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS5 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS6 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS7 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS8 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS9 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS10 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS11 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS12 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS13 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS14 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS15 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS16 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS17 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS18 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS19 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS20 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS21 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS22 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS23 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS24 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS25 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS26 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS27 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS28 | ui/Cells/ChatMessageCell.java | layout | room for the photo |
| PS30 | ui/Cells/ChatMessageCell.java | constructor | radius of the photo |
| PS31 | ui/Cells/ChatMessageCell.java | layout | place and size of the photo |
| PS32 | ui/ChatActivity.java | drawChild | height of the photo |
| PS33 | ui/ChatActivity.java | drawChild | height of the photo |
| PS34 | ui/ChatActivity.java | drawChild | height of the photo |
| PS35 | messenger/MessageObject.java | getMaxMessageTextWidth | text beside the photo |
| PS36 | messenger/MessageObject.java | getMaxMessageTextWidth | text beside the photo |
| IS1 | ui/Components/ChatActivityEnterView.java | createMessageEditText | text size of the message field |
| QU1 | messenger/AndroidUtilities.java | getPhotoSize | longest side of a photo |
| QU2 | messenger/MediaController.java | photo entry | quality of a photo |
| QU3 | messenger/SendMessagesHelper.java | generatePhotoSizes | quality of a photo |
| QU4 | ui/ChatActivity.java | ThemeDelegate.isThemeChangeAvailable | no themes of the other side, but the own wallpaper; the same in a secret chat |
| AT5 | ui/DialogsActivity.java | createView | second page for the tabs of the archive |
| AT6 | ui/Adapters/DialogsAdapter.java | updateItemList | no introduction in an empty tab of the archive |
| GE1 | messenger/LocaleController.java | getFormatterDay | times with seconds |
| GE2 | messenger/AndroidUtilities.java | isTabletForce | tablet mode off |
| GE3 | messenger/FileUploadOperation.java | startUploadRequest | bigger parts |
| GE4 | ui/Cells/DialogCell.java | onDraw | our status circle |
| GE5 | ui/Cells/DialogCell.java | update | redraw when the status changes |
| GE6 | ui/ChatActivity.java | drawChatForegroundElements | circle beside messages |
| GE7 | ui/Components/PasscodeView.java | onShow | plain passcode screen |
| GE8 | ui/Cells/SharedPhotoVideoCell2.java | setMessageObject | length and size on videos |
| CL1 | ui/ProfileActivity.java | call items | no calls |
| CL2 | ui/ProfileActivity.java | call items | no calls |
| CL3 | ui/ChatActivity.java | call items | no calls |
| CL4 | ui/ChatActivity.java | call items | no calls |
| CL5 | ui/ChatActivity.java | call items | no calls |
| CL6 | ui/ChatActivity.java | call items | no calls |
| CL7 | ui/ChatActivity.java | call items | no calls |
| CL8 | ui/ChatActivity.java | call items | no calls |
| TP1 | ui/Components/RecyclerListView.java | onPressItem | tap on a picture |
| TP2 | ui/Components/RecyclerListView.java | onPressItem | the same after the press |
| TP3 | ui/AvatarPreviewer.java | MenuItem | username, pictures, stories |
| FO1 | messenger/AndroidUtilities.java | getTypeface | own fonts |
| FO2 | ui/ActionBar/SimpleTextView.java | constructor | the normal font |
| FO3 | ui/Components/AnimatedTextView.java | drawable | the normal font |
| FO4 | ui/Components/Text.java | constructor | the normal font |
| FO5 | ui/ActionBar/Theme.java | createCommonMessageResources | the normal font |
| FO6 | ui/ActionBar/Theme.java | createCommonChatResources | the normal font |
| FO7 | ui/ActionBar/Theme.java | createDialogsResources | the normal font |
| FO8 | ui/ActionBar/Theme.java | createProfileResources | the normal font |
| NI1 | messenger/NotificationsController.java | small icon | own status bar icon |
| NI2 | messenger/NotificationsController.java | small icon | own status bar icon |
| NI3 | messenger/NotificationsController.java | small icon | own status bar icon |
| MM1 | ui/ProfileActivity.java | onMemberClick | menu of a member: messages |
| MM2 | ui/ProfileActivity.java | onMemberClick | menu of a member: media |
| MM3 | ui/ProfileActivity.java | onMemberClick | menu of a member: username |
| MM4 | ui/ChatUsersActivity.java | createMenuForParticipant | menu of a member: messages |
| MM5 | ui/ChatUsersActivity.java | createMenuForParticipant | menu of a member: media |
| MM6 | ui/ChatUsersActivity.java | createMenuForParticipant | menu of a member: username |
| MM7 | ui/ChatUsersActivity.java | createMenuForParticipant | the menu is there for everybody |
| MM8 | ui/ChatActivity.java | picture menu | more lines for a member |
| MM9 | ui/ChatActivity.java | picture menu | what they do |
| MM10 | ui/AvatarPreviewer.java | MenuItem | more lines |
| FD1 | messenger/ImageLoader.java | createMediaPaths | own name of the public folder |
| FD2 | messenger/ImageLoader.java | createMediaPaths | own name of the folder |
| FD3 | messenger/ImageLoader.java | createMediaPaths | own name of the folder, old Android and card |
| FD4 | messenger/FileLoader.java | loadFileInternal | readable file names |
| FD5 | messenger/MessageObject.java | getArtworkUrl | song names are not sent to Apple |
| SL1 | messenger/LocaleController.java | applyLanguage | direction of the screen |
| SL2 | ui/Components/ViewPagerFixed.java | TabView.setTab | name of a tab that is only a picture |
| MO1 | ui/PhotoViewer.java | setIndexToImage | neighbour photos are loaded only when wanted |
| MO2 | ui/PhotoViewer.java | onActionClick | video in another app |
| MO3 | ui/ChatActivity.java | didPressImage | video in another app |
| MO4 | messenger/AndroidUtilities.java | checkDisplaySize | size of round videos, tablet |
| MO5 | messenger/AndroidUtilities.java | checkDisplaySize | size of round videos |
| MO6 | messenger/Emoji.java | EmojiSpan | size of emojis in text |
| MO7 | ui/Components/EmojiView.java | processEmoji | no emoji packs |
| MO8 | ui/ChatActivity.java | createView | pinching text |
| MM11 | ui/ChatActivity.java | didLongPressUserAvatar | the same lines for a member without a photo |
| MM12 | ui/ChatActivity.java | didLongPressChannelAvatar | the same lines for a channel or group that writes |
| MM13 | ui/ChatActivity.java | didLongPressChannelAvatar | what they do |
| MM14 | ui/ChatActivity.java | didLongPressChannelAvatar | the same lines without a photo |
| MM15 | ui/AvatarPreviewer.java | MenuItem | permissions and removal |
| SW1 | ui/Cells/ChatMessageCell.java | field | small window button |
| SW2 | ui/Cells/ChatMessageCell.java | onTouchEvent | small window button |
| SW3 | ui/Cells/ChatMessageCell.java | drawOverlays | small window button |
| SW4 | ui/PhotoViewer.java | onRenderedFirstFrame | goes on in the small window |
| AB1 | messenger/MessagesController.java | sortDialogs | archive in every tab |
| AB2 | ui/DialogsActivity.java | getMovementFlags | no swiping of chats |
| AB3 | ui/DialogsActivity.java | onItemClick | groups with topics as messages |
| AB4 | ui/DialogsActivity.java | onItemClick | topics beside the chats |
| PR1 | ui/Adapters/DialogsAdapter.java | updateItemList | Timeline and Hashtags+ under the archive |
| PR2 | ui/Adapters/DialogsAdapter.java | onCreateViewHolder | their row |
| PR3 | ui/Adapters/DialogsAdapter.java | isMainList | only the main list has them |
| PR4 | ui/Adapters/DialogsAdapter.java | fixPosition | they are not chats |
| PR5 | ui/DialogsActivity.java | onItemClick | opens the page |
| PR6 | ui/DialogsActivity.java | onItemLongClick | nothing to hold |
| PR7 | ui/LaunchActivity.java | handleIntent | page from the home screen |
| PR8 | ui/Components/HashtagActivity.java | createView | results from the top |
| FE1 | messenger/MediaDataController.java | setFavorites | order of the favourite stickers |
| FE2 | ui/Components/EmojiView.java | EmojiGridAdapter field | the favourites of this list |
| FE3 | ui/Components/EmojiView.java | updateRows | their rows before the recent ones |
| FE4 | ui/Components/EmojiView.java | getItemViewType | their header |
| FE5 | ui/Components/EmojiView.java | getSpanSize | their header over the whole width |
| FE6 | ui/Components/EmojiView.java | onBindViewHolder | the text of the header |
| FE7 | ui/Components/EmojiView.java | onBindViewHolder | positions behind the favourites |
| FE8 | ui/Components/EmojiView.java | onBindViewHolder | a favourite in its cell |
| FE9 | ui/Components/EmojiView.java | updateEmojiTabsPosition | the tab follows the list |
| FE10 | ui/Components/EmojiView.java | onTabClick | the list follows the tab |
| FE11 | ui/Components/EmojiView.java | updateEmojiTabsPosition | rows before the first group |
| FE12 | ui/Components/EmojiView.java | long click | a recent emoji can become a favourite |
| FE13 | ui/Components/EmojiView.java | long click | start of the hold on a skin colour |
| FE14 | ui/Components/EmojiView.java | long click | add or remove |
| FE15 | ui/Components/EmojiView.java | onTouchEvent | another skin colour, the hold starts anew |
| FE16 | ui/Components/EmojiView.java | onTouchEvent | add or remove with its skin colour |
| FE17 | ui/Components/EmojiTabsStrip.java | methods | the tab with the star |
| FE18 | ui/Components/EmojiTabsStrip.java | onLayout | no place for the hidden tab |
| FE19 | ui/Components/EmojiTabsStrip.java | onMeasure | no width for the hidden tab |
| FE20 | ui/Components/EmojiTabsStrip.java | dispatchDraw | one tab more at the front |
| FE21 | ui/Components/EmojiTabsStrip.java | dispatchDraw | one tab more at the front |
| FE22 | ui/Components/EmojiTabsStrip.java | showRecent | one tab more at the front |
| FE23 | ui/Components/EmojiTabsStrip.java | select, updateClickListeners | the numbers of the others stay |
| FE24 | ui/Components/EmojiTabsStrip.java | select | the new tab can be chosen |
| FE25 | ui/Components/EmojiTabsStrip.java | select | one tab more at the front |
| FE26 | ui/Components/EmojiTabsStrip.java | select | one tab more at the front |
| FE27 | ui/Components/EmojiTabsStrip.java | select | one tab more at the front |
| FE28 | ui/Components/EmojiTabsStrip.java | updateColors | colour of the star |
| FE29 | ui/Components/EmojiView.java | constructor | makes the tab and its holds |
| FE30 | ui/ContentPreviewViewer.java | menu of an animated emoji | entry of the favourites |
| FE31 | ui/ContentPreviewViewer.java | menu of an animated emoji | what the entry does |
| H4 | ui/DialogsActivity.java | onResume | the title setting may have changed |
| NW1 | messenger/MessagesController.java | newsFeedAllowed | News is off unless the user wants it |
| T19 | ui/Components/FilterTabsView.java | TAB_COUNTER_HEIGHT | size of the counters |
| T19b | ui/Components/FilterTabsView.java | TAB_COUNTER_HEIGHT, removeTabs | size of the counters and of the list inside the bar |
| T20b | ui/DialogsActivity.java | list padding | height of the tab bar |
| T20c | ui/DialogsActivity.java | panels below | height of the tab bar |
| T20 | ui/Components/FilterTabsView.java | onMeasure | height of the tab bar |
| CB0 | ui/ChatActivity.java | field | the bars of this chat |
| CB1 | ui/ChatActivity.java | createView | bars above the panel below the header |
| CB2 | ui/ChatActivity.java | checkUi_topPanelPositions | bars follow the panel |
| CB3 | ui/ChatActivity.java | checkUi_topPanelLayoutVisibility | the panel fades while a bar is open |
| CB4 | ui/ChatActivity.java | checkUi_topPanelLayoutWidth | room for the round buttons, left |
| CB5 | ui/ChatActivity.java | checkUi_topPanelLayoutWidth | room for the round buttons, right |
| CB6 | ui/ChatActivity.java | onSearchCollapse | bars come back |
| CB7 | ui/ChatActivity.java | onSearchExpand | no bars while searching |
| CB8 | ui/ChatActivity.java | onFragmentDestroy | bars stop listening |
| CB9 | ui/ChatActivity.java | updateColors | bars take the new colours |
| T21 | ui/Components/FilterTabsView.java | Tab.getWidth | an icon tab is as wide as its icon |
| BK1 | ui/DialogsActivity.java | onBackPressed | a hold menu that is already closed does not take the next Back |
| SB1 | ui/Cells/ChatMessageCell.java | field | the buttons of this cell |
| SB2 | ui/Cells/ChatMessageCell.java | checkNeedDrawShareButton | a bubble leaves room for them |
| SB3 | ui/Cells/ChatMessageCell.java | setMessageContent | ours instead of the official share button |
| SB4 | ui/Cells/ChatMessageCell.java | drawSideButton | draws them, also while the quick share is open |
| SB5 | ui/Cells/ChatMessageCell.java | drawSummarizeButton | the summary button is above them |
| SB6 | ui/Cells/ChatMessageCell.java | onTouchEvent | taps |
| SB7 | ui/Cells/ChatMessageCell.java | setVisiblePart | floating while scrolling |
| SB8 | ui/ChatActivity.java | onCreateViewHolder | the cell learns its chat |
| SB9 | ui/ChatActivity.java | startEditingMessageObject | public, for the edit button |
| SB10 | ui/Cells/ChatMessageAudio.java | drawTranscribeButton | the voice-to-text button is above them |
| SH1 | messenger/MessageObject.java | field | is a long text collapsed |
| SH2 | messenger/MessageObject.java | generateLayout | a long text is cut |
| SH3 | messenger/MessageObject.java | TextLayoutBlocks | a long caption is cut |
| SH4 | ui/ChatActivity.java | didPressMessageUrl | "Whole message" |
| SH5 | ui/ChatActivity.java | updateMessageAnimated | public, to show the change |
| SH6 | messenger/MessageObject.java | field, generateLayout, TextLayoutBlocks | the shortened text that is drawn |
| SH7 | ui/Cells/ChatMessageCell.java | checkTextBlockMotionEvent, checkCaptionMotionEvent | a tap is looked up in the text that is drawn |
| SH8 | ui/Cells/ChatMessageCell.java | checkTextBlockMotionEvent, checkCaptionMotionEvent | and may be a little below its last line |
| ED1 | ui/Cells/ChatMessageCell.java | measureTime | bookmark and edited mark before the time |
| CM1 | ui/ChatActivity.java | createView | our entries in the chat menu |
| CM2 | ui/ChatActivity.java | onItemClick | a click on them |
| M11 | ui/Components/ChatAvatarContainer.java | updateSubtitle | the line under the title of a page with many chats |
| FW1 | ui/ChatActivity.java | openForward | selected messages go to the forward sheet |
| FW2 | ui/ChatActivity.java | OPTION_FORWARD | one message or album goes to the forward sheet |
| FW3 | ui/Components/ShareAlert.java | constructor, search field | the switches Quote and Caption |
| FW4 | ui/Components/ShareAlert.java | sendInternal | what the switches say, the date and how often it comes again; albums and messages without preview go as copies |
| FW5 | ui/Components/ShareAlert.java | onSendLongClick | the switches replace the choice of names |
| FW6 | ui/Components/ShareAlert.java | headerHeight | room for the tabs |
| FW7 | ui/Components/ShareAlert.java | fetchDialogs | only the chats of the tab and category |
| FW8 | ui/Components/ShareAlert.java | onMeasure | height of the rows, of the tabs and of the note |
| FW9 | ui/Components/ShareAlert.java | getSpanSize | one chat per row in a list, the note over the whole width |
| FW10 | ui/Components/ShareAlert.java | getItemOffsets | no gaps in a list |
| FW11 | ui/Components/ShareAlert.java | onCreateViewHolder | row of the list |
| FW12 | ui/Components/ShareAlert.java | onBindViewHolder | fills the row of the list |
| FW13 | ui/Components/ShareAlert.java | collapseTopics | finds the row of the list |
| FW14 | ui/Components/ShareAlert.java | after the send button is made | tick in the confirm step |
| FW15 | ui/Components/ShareAlert.java | onSendLongClick, before "Send message" | "Schedule message" |
| FW16 | ui/Components/ShareAlert.java | sendInternal, the comment | its date |
| SF1 | ui/Components/ChatActivityEnterView.java | sendMessageInternal, first line | Special forward sends the copies |
| SF2 | ui/ChatActivity.java | createMenu, after the selection check | a tap on a copy opens the editor |
| SF3 | ui/ChatActivity.java | onBindViewHolder, after isChat | Special forward: no names and photos |
| SF4 | ui/ChatActivity.java | showScheduledHint | no tip in Special forward |
| SF5 | ui/ChatActivity.java | showScheduledOrNoSoundHint | no tip in Special forward |
| LT1 | ui/ChatActivity.java | showFieldPanel, before messageObjectToEdit | reset, replace and delete links while editing |
| NM1 | messenger/LocaleController.java | getStringV2, first line | the app name is ours, not the one of the server |
| NM2 | messenger/LocaleController.java | getStringV2 | sentences about the app itself have our name (OwnName) |
| UP1 | ui/LaunchActivity.java | checkAppUpdate | "Update" on a message of a newer kind says that there is no update by itself, the server would offer the official app |
| VC1 | messenger/MediaController.java | both new AudioRecord | the rate of the microphone |
| VC2 | messenger/MediaController.java | recordRunnable | changes the voice |
| VC3 | utils/recorder/audio/AudioCapture.java | new AudioRecord | the rate of the microphone |
| VC4 | utils/recorder/audio/AudioCapture.java | encodeFrame | changes the voice |
| VC5 | ui/Components/ChatActivityEnterView.java | ControlsView | the voice button |
| VC6 | ui/Components/ChatActivityEnterView.java | ControlsView, onDraw | draws it |
| VC7 | ui/Components/ChatActivityEnterView.java | floatGlass | its glass |
| VC8 | ui/Components/ChatActivityEnterView.java | ControlsView, onTouchEvent | its taps |
| VC9 | org/webrtc/audio/JavaAudioDeviceModule.java | class | place for the voice of calls |
| VC10 | org/webrtc/audio/WebRtcAudioRecord.java | AudioRecordThread.run | changes the voice of calls |
| PT1 | ui/Components/ChatActivityEnterView.java | createView, before attachButton | the painting button |
| PT2 | ui/Components/ChatActivityEnterView.java | field | holds it |
| PT3 | ui/Components/ChatActivityEnterView.java | updateFieldRight | room for it |
| PT4 | ui/Components/Paint/Views/LPhotoPaintView.java | constructor | shape, background, sticker, save |
| PT5 | ui/Components/Paint/Views/LPhotoPaintView.java | field | holds them |
| PT6 | ui/Components/Paint/Views/LPhotoPaintView.java | zoom button | makes room for it |
| PT7 | ui/PhotoViewer.java | closePaintMode | X leaves the painting, not only the editor |
| PT8 | ui/PhotoViewer.java | method | changes the picture under the painting |
| PT9 | ui/Components/Paint/ColorPickerBottomSheet.java | show | the colour sheet works without an eyedropper |
| ID1 | ui/ChatActivity.java | onItemLongClickListener | instant delete |
| ID2 | ui/ChatActivity.java | onItemClickListener | instant delete |
| ID3 | ui/Cells/ChatMessageCell.java | onTouchEvent | instant delete: the bubble keeps no touch for itself |
| SC1 | ui/Components/ChatActivityEnterView.java | recordButton, finger lifted | a recording waits for the send button |
| SC2 | ui/Components/ChatActivityEnterView.java | recordButton, finger lifted | and is not sent by itself |
| SC3 | ui/Components/ChatActivityEnterView.java | sendMessageInternal | asks before a text |
| SC4 | ui/Components/ChatActivityEnterView.java | sendMessageInternal | the look of the text |
| SC5 | ui/Components/ChatActivityEnterView.java | doneEditingMessage | the look of an edited text, never longer than a message or a caption may be |
| SC6 | ui/Components/ChatActivityEnterView.java | onStickerSelected of the emoji panel | asks before a sticker |
| SC7 | ui/Components/ChatActivityEnterView.java | onGifSelected | asks before a GIF |
| SC8 | ui/ChatActivity.java | suggested stickers | asks before a sticker |
| DT1 | ui/Components/EmojiView.java | field | the tab with draft texts |
| DT2 | ui/Components/EmojiView.java | constructor, after the stickers tab | makes the tab and its icon |
| DT3 | ui/Components/EmojiView.java | setAllow | the tab is there with the emoji |
| DT4 | ui/Components/EmojiView.java | getPageIconDrawable | icons instead of words |
| DT5 | ui/Components/EmojiView.java | getPageTitle | its name |
| DT6 | ui/Components/EmojiView.java | onPageSelected | backspace and gear on this tab |
| DT7 | ui/Components/EmojiView.java | constructor, after the sticker settings | the gear |
| CS1 | messenger/ChatThemeController.java | getDialogWallpaper | chat settings: the wallpaper that stays on the phone; without the themes of others and in a secret chat no other one |
| CS2 | ui/ThemePreviewActivity.java | before saveWallpaperToServer | the chosen wallpaper is kept for one chat or for the chat list instead of being uploaded |
| CS3 | ui/ChatActivity.java | onResume | shows what was changed in the settings of the chat |
| CS4 | ui/ChatActivity.java | updateBottomOverlay, last inner branch, before the text field | writing is blocked: a bar wherever the text field would stand |
| CS5 | ui/ChatActivity.java | bottomOverlayChatText click | asks to allow writing again, or to come back into a group that was left with return |
| CS6 | messenger/SendMessagesHelper.java | sendMessage(list) | nothing is forwarded to such a chat |
| CS7 | messenger/DownloadController.java | canDownloadMedia | files that always download |
| LK1 | ui/ChatActivity.java | showFloatingDateView | the date while scrolling |
| LK2 | ui/ChatActivity.java | chatListView onInterceptTouchEvent | reply by swiping |
| LK3 | ui/ChatActivity.java | chatListView onTouchEvent | vibrates when the reply is ready |
| LK4 | ui/ChatActivity.java | copy of selected messages | names in copied messages |
| LK5 | ui/Cells/ChatMessageCell.java | getAuthorName | @username after the name |
| LK6 | messenger/MessageObject.java | constructor | photo of the contact beside messages |
| LK7 | ui/Cells/ChatMessageCell.java | setMessageContent, onLayout | room for the photo of the contact |
| LK8 | ui/Cells/ChatMessageCell.java | isNeedAuthorName | no name beside the photo of the contact |
| HB1 | ui/ChatActivity.java | click on the bottom button | asks before joining |
| HB2 | ui/ChatActivity.java | chatListView scrollVerticallyBy | pull to the next channel |
| HB3 | ui/ChatActivity.java | updateBottomOverlay | no mute bar in channels; whoever may edit gets the text field as with the bar |
| HB4 | ui/ChatActivity.java | chatListView onScrollStateChanged | scrolling hides the keyboard |
| HB5 | ui/ChatActivity.java | searchLinks | messages without link preview |
| HB6 | messenger/MediaDataController.java | getEntities | [text](link) |
| HB7 | ui/Components/ChatAvatarContainer.java | constructor | a long title scrolls |
| HB8 | ui/Components/ChatAvatarContainer.java | getChatSubtitle, number of members is known | members of groups and channels as a whole number or shortly |
| BB1 | ui/ActionBar/MessageDrawable.java | getBackgroundDrawable | bubble style: the cached picture belongs to one shape |
| BB2 | ui/ActionBar/MessageDrawable.java | getShadowDrawable | the same for the shadow |
| BB3 | ui/ActionBar/MessageDrawable.java | getTransitionDrawable | the same for the colour change |
| BB4 | ui/ActionBar/MessageDrawable.java | generatePath | our shapes |
| BB6 | ui/ActionBar/MessageDrawable.java | field | the shape of that picture |
| BB5 | ui/ActionBar/MessageDrawable.java | makePath | the whole area, for clipping |
| TK1 | ui/ActionBar/Theme.java | createChatResources | check style in chats |
| TK2 | ui/ActionBar/Theme.java | createDialogsResources | check style in the chat list |
| DT8 | ui/Components/EmojiView.java | setBlurredBackgroundDrawableFactory | the glass of the gear |
| DT9 | ui/Components/EmojiView.java | before switchToGifRecent | opens the tab |
| DT10 | ui/Components/EmojiView.java | closeSearch | empties its search |
| DT11 | ui/Components/ChatActivityEnterView.java | emojiButton | a hold opens the draft texts |
| DT12 | ui/Components/EmojiView.java | constructor, after the search button | the button is shown |
| DT13 | ui/Components/EmojiView.java | saveNewPage | the tab is not remembered as another one |
| DT14 | ui/Components/EmojiView.java | onOpen | next to the emoji only: opens with the emoji |
| DT15 | ui/Components/EmojiView.java | method | is this the tab with the draft texts |
| HM1 | ui/ActionBar/ActionBarMenuItem.java | fields | called before the entries of a menu are laid out |
| HM2 | ui/ActionBar/ActionBarMenuItem.java | layoutLazyItems | calls it |
| HM3 | ui/ChatActivity.java | updatePinnedMessageView | public, for "show pinned again" |
| SM1 | ui/Components/SharedMediaLayout.java | updateTabs | counts of hidden tabs are 0 |
| SM2 | ui/Components/SharedMediaLayout.java | updateTabs | Photos / Videos appeared or went away |
| SM3 | ui/Components/SharedMediaLayout.java | updateTabs, after the common groups | adds Photos and Videos, puts the tabs in order |
| SM4 | ui/Components/SharedMediaLayout.java | updateTabs, end | leaves a tab that was hidden |
| SM5 | ui/Components/SharedMediaLayout.java | updateTabs, end | Photos or Videos is the current tab: its filter |
| SM6 | ui/Components/SharedMediaLayout.java | before changeMediaFilterType | shows the media page with the filter of a tab |
| SM7 | ui/Components/SharedMediaLayout.java | changeMediaFilterType | the filter was changed in the menu: its tab becomes current |
| SM8 | ui/Components/SharedMediaLayout.java | onPageSelected | tab to page and filter |
| SM9 | ui/Components/SharedMediaLayout.java | onPageScrolled | the page stays when only the filter changes |
| SM10 | ui/Components/SharedMediaLayout.java | getSelectedTab | tab to page |
| SM11 | ui/Components/SharedMediaLayout.java | selectTabWithId | page to tab |
| SM12 | ui/Components/SharedMediaLayout.java | prepareForMoving | a swipe between tabs of the media page |
| SM13 | ui/Components/SharedMediaLayout.java | checkCurrentTabValid | tab to page and filter |
| VM1 | ui/PhotoViewer.java | menu, before Open in | QR code and text of the picture |
| VM2 | ui/PhotoViewer.java | onShowSubMenu | what fits the picture, and forwarding |
| VM3 | ui/PhotoViewer.java | onItemClick | reads the picture |
| VM4 | ui/PhotoViewer.java | before onSharePressed | the file of the picture |
| PM1 | ui/ProfileActivity.java | createActionBarMenu | special items, profile picture, cache, ID |
| PM2 | ui/ProfileActivity.java | onItemClick | cache and ID |
| PM11 | ui/ProfileActivity.java | createActionBarMenu | the ID as the last row |
| PM3 | ui/Components/FiltersListBottomSheet.java | field and constructor | any page may open it |
| PM4 | messenger/FilePathDatabase.java | before shield | files of one chat |
| PE1 | messenger/MessagesController.java | processUpdateArray, the loop | every update goes to the recorder of people first |
| PE2 | messenger/MessagesController.java | putUser | a user that came with an answer is compared with the known one |
| PE3 | ui/ChatActivity.java | onResume | notifications about this special contact go away |
| OC1 | ui/ContactsActivity.java | createView | sorting and filter under the three dots |
| OC2 | ui/ContactsActivity.java | createView | title of the online contacts |
| OC3 | ui/ContactsActivity.java | onItemClick | the filter |
| OC4 | ui/Adapters/ContactsAdapter.java | sortOnlineContacts | the filter for the list by time |
| OC5 | ui/Adapters/ContactsAdapter.java | constructor | the filter; the lists by letter come from it |
| MP1 | ui/ProfileActivity.java | onMemberClick | the menu opens for every member |
| MP2 | ui/ProfileActivity.java | onMemberClick | who invited the member |
| MP3 | ui/ProfileActivity.java | onMemberClick | name, username and date |
| MP4 | ui/ProfileActivity.java | onMemberClick | who made the member an admin |
| PM9 | ui/ProfileActivity.java | createView | menu of the name |
| PM10 | ui/ProfileActivity.java | onShowSubMenu | rows of the special items that change while the page stays open |
| RM1 | messenger/MessagesController.java | deleteParticipantFromChat | a refused removal is counted |
| ME1 | ui/ChatActivity.java | fillActionModeMenu | mention with ID, mention from contacts |
| ME2 | ui/Components/EditTextCaption.java | performMenuAction | the two entries |
| ME3 | ui/Components/EditTextCaption.java | notifySpansChanged | public |
| ME4 | ui/ActionBar/FloatingToolbar.java | STYLE_BUTTONS | the two entries stand with the styles |
| ME5 | messenger/MediaDataController.java | getEntities | the key of a person this phone has not met |
| ME6 | ui/iv/RichEditText.java | notifySpansChanged | public like the method it overrides |
| MF1 | ui/ChatUsersActivity.java | fields | the member filter |
| MF2 | ui/ChatUsersActivity.java | createView | made for member lists, its icon beside the search |
| MF3 | ui/ChatUsersActivity.java | onItemClick | the icon |
| MF4 | ui/ChatUsersActivity.java | updateRows | only the chosen kind stays |
| MF5 | ui/ChatUsersActivity.java | loadChatParticipantsRequests | the server picks the kind out when it can |
| MF6 | ui/ChatUsersActivity.java | onScrolled | the next members |
| OC6 | ui/ContactsActivity.java | checkUi_sortItem | sorting is under the three dots |
| OC7 | ui/Adapters/ContactsAdapter.java | onBindViewHolder | the empty text of a filter |
| OC8 | ui/Components/ContactsEmptyView.java | setColors | that text |
| MP5 | ui/ChatUsersActivity.java | createMenuForParticipant | name and date above the menu, who invited below |
| MP6 | ui/ChatUsersActivity.java | createMenuForParticipant | who promoted |
| VG1 | ui/Components/PasscodeView.java | passcodeType, checkPasscode, useFingerprint | the code page can be used with another code than the app's |
| VG2 | ui/Components/PasscodeView.java | checkFingerprint | the fingerprint question of our own code page does not wait for the app's |
| VG3 | ui/Components/PasscodeView.java | checkFingerprint | the fingerprint window has the title of the page |
| VG4 | ui/Components/PasscodeViewDialog.java | constructor, close | takes our code page; close() without its own checks |
| VG5 | ui/PasscodeActivity.java | storeCode, hasCode (3 places) | the official setup page can save another code |
| VG5b | ui/PasscodeActivity.java | codeInfo (2 places) | the page says what the code is for |
| VG6 | ui/ActionBar/BaseFragment.java | onResume | a locked page asks for its code |
| VG7 | ui/ActionBar/BaseFragment.java | onPause | the code page goes with its page |
| VG8 | ui/ActionBar/BaseFragment.java | onFragmentDestroy | the page is forgotten |
| VG9 | ui/ChatActivity.java | updateMessagesVisiblePart | nothing is marked as read behind the code page |
| VG10 | ui/LaunchActivity.java | flagSecureReason | Telegram's own passcode, or below Android 13 while the app is paused with something secret open: the window is protected |
| VG11 | ui/LaunchActivity.java | switchToAccount | another account is chosen: the hidden section closes, the hints of the launcher are built again |
| VG12 | ui/DialogsActivity.java | createView | holding the button, search field or title opens the hidden section |
| VG13 | ui/DialogsActivity.java | updateFilterTabs | no folders in the hidden section |
| VG14 | ui/DialogsActivity.java | onBackPressed | Back leaves the hidden section |
| VG15 | ui/DialogsActivity.java | showChatPreview | no preview of a locked chat |
| VG16 | ui/Cells/DialogCell.java | buildLayout | "Locked chat" in place of the last message |
| VG17 | ui/Cells/DialogCell.java | buildLayout | no gift picture of a locked chat |
| VG18 | ui/Cells/DialogCell.java | DialogUpdateHelper.update | the row is drawn again when the lock changes |
| VG19 | messenger/MessagesController.java | getAllDialogs, nekoAllDialogs | everyone gets the list without hidden chats |
| VG20 | messenger/MessagesController.java | hasHiddenArchive | no archive in the hidden section |
| VG21 | messenger/MessagesController.java | sortDialogs | folders without hidden chats |
| VG22 | messenger/MessagesController.java | sortDialogs | pickers without hidden chats, the forward list by the setting |
| VG23 | messenger/MessagesController.java | sortDialogs | the chat list: without hidden chats, or only them |
| VG24 | messenger/ContactsController.java | processLoadedContacts, buildContactsSectionsArrays | the contacts: the same |
| VG25 | messenger/ContactsController.java | nekoRebuildSections | builds the contacts again |
| VG26 | ui/Adapters/DialogsAdapter.java | contacts under the chat list | without hidden people |
| VG27 | ui/Adapters/ContactsAdapter.java | contacts by last seen | without hidden people |
| VG28 | ui/Adapters/SearchAdapter.java | search in contacts | without hidden people |
| VG29 | ui/GroupCreateActivity.java | people for a new group | without hidden people |
| VG30 | ui/Adapters/DialogsSearchAdapter.java | recent searches (2 places) | without hidden chats |
| VG31 | ui/Adapters/DialogsSearchAdapter.java | loadRecentSearch | the same, when read from the database |
| VG32 | ui/Adapters/DialogsSearchAdapter.java | found messages | none from locked and hidden chats |
| VG33 | ui/Adapters/DialogsSearchAdapter.java | putRecentSearch | adds to the real list, not to the filtered copy |
| VG34 | ui/FilteredSearchView.java | found media and messages | none from locked and hidden chats, unless the user is inside the chat |
| VG35 | ui/Adapters/SearchAdapterHelper.java | answers of the server | without hidden chats |
| VG36 | ui/Adapters/SearchAdapterHelper.java | search by phone number | without hidden people |
| VG37 | messenger/MessagesStorage.java | localSearch, chats | without hidden chats |
| VG38 | messenger/MessagesStorage.java | localSearch, contacts | without hidden people |
| VG39 | messenger/MessagesStorage.java | getWidgetDialogIds, getWidgetDialogs: chosen chats | no locked and hidden chats in widgets |
| VG40 | messenger/MessagesStorage.java | the same: default chats | the same |
| VG41 | messenger/MessagesStorage.java | the same: frequent contacts | the same |
| VG42 | ui/Components/ShareAlert.java | fetchDialogs | the share sheet without hidden chats, or by the setting |
| VG43 | ui/Components/ShareAlert.java | search in chats | the same |
| VG44 | ui/Components/ShareAlert.java | search in contacts | the same |
| VG45 | messenger/MediaDataController.java | buildShortcuts | no locked and hidden chats in the launcher and the system share sheet |
| VG46 | messenger/MediaDataController.java | increasePeerRaiting | they do not become frequent contacts |
| VG47 | messenger/NotificationsController.java | processNewMessages, after the invitations to calls | hidden chats without notifications, when so set |
| VG48 | messenger/NotificationsController.java | addToPopupMessages | no popup window of locked and hidden chats, of hidden accounts and of accounts whose notifications are off or paused |
| VG49 | messenger/NotificationsController.java | processDialogsUpdateRead | silent hidden chats do not count |
| VG50 | messenger/NotificationsController.java | processLoadedUnreadMessages | the same after a restart |
| VG51 | messenger/NotificationsController.java | number on the app icon | the same, by chats |
| VG52 | messenger/NotificationsController.java | number on the app icon | the same, by messages |
| VG53 | messenger/NotificationsController.java | getShortStringForMessage | a fixed text in place of the message |
| VG54 | messenger/NotificationsController.java | getStringForMessage | the same |
| VG55 | messenger/NotificationsController.java | showOrUpdateNotification | the fake name |
| VG56 | messenger/NotificationsController.java | showOrUpdateNotification | no photo of a hidden chat |
| VG57 | messenger/NotificationsController.java | showOrUpdateNotification | no phone number of a hidden person |
| VG58 | messenger/NotificationsController.java | resetNotificationSound | hidden chats and accounts use one channel, without their names |
| VG59 | messenger/NotificationsController.java | showExtraNotifications | the same |
| VG60 | messenger/NotificationsController.java | showExtraNotifications | no reply field; fake name and no photo for a hidden chat |
| VG61 | messenger/NotificationsController.java | showExtraNotifications | no buttons of bots |
| VG62 | messenger/NotificationsController.java | createNotificationShortcut | a hidden chat or account makes no conversation shortcut |
| VG64 | messenger/NotificationsController.java | showExtraNotifications | a sender without a name gets the shown name |
| NT1 | messenger/NotificationsController.java | processNewMessages, before the queue | auto answer sees new messages |
| NT2 | messenger/NotificationsController.java | showOrUpdateNotification | a paused or turned off account shows nothing |
| NT3 | messenger/NotificationsController.java | getTotalAllUnreadCount | such an account is not in the number on the icon |
| NT4 | messenger/NotificationsController.java | lines of the summary | invert notifications |
| NT4b | messenger/NotificationsController.java | lines of the summary | invert notifications |
| NT4c | messenger/NotificationsController.java | lines of the summary | invert notifications |
| NT5 | messenger/NotificationsController.java | builder of the summary | without single notifications the summary heads no group |
| NT6 | messenger/NotificationsController.java | before the reply button of Android 6 | direct reply and direct read buttons |
| NT7 | messenger/NotificationsController.java | showExtraNotifications | inline direct reply off: only the summary |
| NT8 | messenger/PopupReplyReceiver.java | onReceive | the direct read button |
| NT9 | ui/PopupNotificationActivity.java | handleIntent (3 lines) | messages of a reply window opened straight from the notification; it waits unseen while they are still being read |
| NT10 | ui/PopupNotificationActivity.java | updateInterfaceForCurrentMessage | read popup messages |
| NT11 | messenger/UserConfig.java | constants | 10 accounts |
| NT11b | messenger/UserConfig.java | constants | 10 accounts |
| NT11c | messenger/UserConfig.java | getMaxAccountCount | the "add account" page knows the same number |
| NT12 | messenger/UserConfig.java | clearConfig | a logout clears name, theme, pause and auto answer of the place |
| NT13 | jni/tgnet/Defines.h | MAX_ACCOUNT_COUNT | 10 accounts and the spare one (native build) |
| NT13b | jni/tgnet/ConnectionsManager.cpp | getInstance | their connections (native build) |
| NT14 | messenger/ApplicationLoader.java | postInitApplication, after the accounts are loaded | start in the default account |
| NT15 | tgnet/ConnectionsManager.java | checkConnection, setPushConnectionEnabled, init | a turned off account has no network |
| NT15b | tgnet/ConnectionsManager.java | checkConnection, setPushConnectionEnabled, init | a turned off account has no network |
| NT15c | tgnet/ConnectionsManager.java | checkConnection, setPushConnectionEnabled, init | a turned off account has no network |
| NT16 | messenger/MessagesController.java | processUpdates | nothing arrives from a socket still open |
| NT17 | ui/LaunchActivity.java | switchToAccount | account theme |
| NT18 | ui/MainTabsActivity.java | lists of accounts | manual order |
| NT18b | ui/SettingsActivity.java | lists of accounts | manual order |
| NT18c | ui/UserInfoActivity.java | lists of accounts | manual order |
| NT19 | ui/MainTabsActivity.java | openAccountSelector | "Manage accounts" |
| NT20 | ui/MainTabsActivity.java | openAccountSelector | a gear at the end of an account, or a hold on it, turns the popup to the menu of the account |
| NT21 | ui/MainTabsActivity.java | rows of accounts | display name and number |
| NT21b | ui/SettingsActivity.java | rows of accounts | display name and number |
| NT22 | ui/ProxyListActivity.java | createView | menu of the page |
| NT23 | ui/ProxyListActivity.java | action mode | icons of the selection; Export and Share behind the three dots |
| NT25 | ui/ProxyListActivity.java | action mode | menu of the selection; Edit only for one |
| NT24 | ui/ProxyListActivity.java | onItemClick | clicks of both menus |
| NT26 | ui/ProxyListActivity.java | proxySettingsChanged | the switch goes off when the proxy in use was deleted |
| NT27 | ui/ProxyListActivity.java | sorting | "Sort by ping" can be off |
| NT27b | messenger/SharedConfig.java | sorting | "Sort by ping" can be off |
| NT28 | ui/ProxyListActivity.java | new method | result of the file picker |
| NT29 | messenger/NotificationsController.java | constructor | accounts 4 to 10 do not take the numbers of the player, video and location notifications |
| NT47 | messenger/NotificationsController.java | showExtraNotifications | the same person can write to two accounts: each account has numbers of its own for its notifications, or the second one takes the place of the first |
| GI1 | ui/LaunchActivity.java | onPause | screen light goes away with the app |
| GI2 | ui/Components/TranslateAlert2.java | translate | the translation of a text is asked from Telegram, not from Google |
| GI3 | messenger/TranslateController.java | request of a chat translation | the same for a whole chat |
| GI4 | ui/Components/TranslateAlert2.java | alternativeTranslateInternal | nothing is sent to Google unless the user allows it |
| GI5 | ui/Components/TranslateAlert2.java | constructor, before translate | copy button; replace button for a typed text |
| GI6 | ui/Components/TranslateAlert2.java | openLanguagesSelect | typed texts have their own target language |
| GI7 | ui/Components/ChatActivityEnterView.java | onSendLongClick, before the schedule entry | translate in the menu of the send button |
| GI8 | ui/Components/Paint/PaintTypeface.java | ROBOTO_MEDIUM | painting text font |
| XS1 | ui/ChatActivity.java | hasDoubleTap | our action of a double tap |
| XS2 | ui/ChatActivity.java | onDoubleTap | runs it instead of the reaction |
| XS3 | ui/ChatActivity.java | nekoOption, before processSelectedOption | an entry of the message menu without the menu |
| XS4 | ui/Components/voip/VoIPHelper.java | startCall of a person | asks before a call |
| XS5 | messenger/SendMessagesHelper.java | sendMessage(params), SendMessageParams of a text and of a retry | always without sound, unless one message was sent with it |
| XS5b | messenger/SendMessagesHelper.java | sendMessage of forwards | the same |
| XS6 | tgnet/ConnectionsManager.java | init | no proxy while a VPN is on |
| XS7 | tgnet/ConnectionsManager.java | setProxySettings | the same |
| XS8 | messenger/ApplicationLoader.java | onCapabilitiesChanged | a VPN went on or off |
| XS9 | ui/MemberRequestsActivity.java | fields, constructor, menu, click (4 places) | accept or decline all requests |
| AI1 | tgnet/ConnectionsManager.java | sendRequestInternal, after R1 | Telegram's requests for its AI editor and summaries are answered by Claude and not sent, if there is a key and the switch is on |
| AI2 | tgnet/ConnectionsManager.java | cancelRequest | stops such an answer too |
| AI3 | messenger/TranslateController.java | isSummarizable | summary button also on long messages the server offers none for, if Claude answers |
| AI4 | messenger/TranslateController.java | isTranslating | the official light over the text while Claude writes |
| AI5 | messenger/MessageObject.java | field | the answer that stands in the bubble |
| AI6 | messenger/MessageObject.java | updateTranslation | puts it there |
| AI7 | messenger/MessageObject.java | getEntities | its styles |
| AI8 | messenger/MessageObject.java | generateCaption | the same for a caption |
| AI9 | ui/Cells/ChatMessageCell.java | loading of a translation | the text waits for an answer |
| AI10 | ui/Cells/ChatMessageCell.java | head of a summary | says which tool wrote it |
| AI11 | ui/ChatActivity.java | createMenu | the menu can hold a sub-menu when AI Tools is in it |
| AI12 | ui/ChatActivity.java | createMenu, before Translate | sub-menu of AI Tools |
| AI13 | ui/ChatActivity.java | didPressSummarize | tap on the head brings the own text back |
| AI14 | ui/Components/ChatActivityEnterView.java | onSendLongClick | that menu can hold a sub-menu |
| AI15 | ui/Components/ChatActivityEnterView.java | onSendLongClick, before setupSelectors | AI Tools in the menu of the send button |
| AI16 | ui/ChatActivity.java | startEditingMessageObject | who edits a message that shows an answer of Claude has the own text in the field |
| AI17 | ui/ChatActivity.java | the entry Translate of the message menu | the styles belong to the text that is shown |
| XS10 | ui/Cells/ChatMessageCell.java | setMessageContent, stickers | size of stickers |
| XS11 | messenger/MediaDataController.java | addRecentSticker, processLoadedRecentDocuments (2 places) | how many recent stickers are kept |
| XS12 | messenger/AndroidUtilities.java | openForView(File, …), APK | every way to open an app file asks first, before Android's own permission question |
| XS13 | messenger/browser/Browser.java | openUrl, tryTelegraph | any page can be asked for its Instant View |
| T24 | ui/Components/FilterTabsView.java | TabView.onDraw | a tab with the same name but another place is drawn anew |
| T23 | ui/DialogsActivity.java | updateFilterTabs | the open tab stays open when its place changes |
| H5 | ui/DialogsActivity.java | updateFilterTabs, behind both branches (p195 moves it) | the title follows the open tab, also when the tabs go away |
| H6 | ui/ActionBar/ActionBar.java | setTitle, setTitleAnimated | a new title waits under the note of the connection |
| H7 | ui/Stories/DialogStoriesCell.java | updateItems, setTitleOverlayText | the title of the list above the stories, not Telegram's logo |
| XS14 | messenger/AndroidUtilities.java | openForView(File, …), start | a backup from a chat asks before it is used |
| VM6 | ui/Stories/PeerStoriesView.java | story menu, before the stickers | QR code and text of a story |
| BL1 | ui/ChatActivity.java | adapter getItemViewType | the message of a blocked person gets an empty row |
| BL2 | ui/ChatActivity.java | adapter onCreateViewHolder, end | makes the empty row |
| BL3 | ui/ChatActivity.java | blockedUsersDidLoad | the list of blocked people is there |
| SF6 | ui/Components/ChatActivityEnterView.java | menu of the send button | sends the file behind a link |
| VG65 | ui/Adapters/DialogsAdapter.java | rows after the chats | no loading row in the hidden section |
| T25 | ui/Components/FilterTabsView.java | selectTabWithStableId | the chosen tab is in sight |
| VM7 | ui/PhotoViewer.java | openPhoto | an opened GIF has the bar of a video |
| VM8 | ui/PhotoViewer.java | mediaDidLoad | the GIFs beside it too |
| NW2 | tgnet/ConnectionsManager.java | getIpStrategy | IPv6 first, if wanted |
| XS15 | ui/Cells/ChatActionCell.java | setCustomText | a reused service text is read out with its new words |
| XS16 | ui/LaunchActivity.java | didSelectDialogs, one chat | sharing closes the open chats only when wanted |
| VG66 | ui/Components/PasscodeView.java | codeType | a pattern is laid out as a PIN |
| VG66b | ui/Components/PasscodeView.java | patternLook | how it is drawn |
| VG66c | ui/Components/PasscodeView.java | pattern | the drawing field |
| VG67 | ui/Components/PasscodeView.java | processDone | the drawn code |
| VG67b | ui/Components/PasscodeView.java | onPasscodeError | a wrong pattern turns red |
| VG68 | ui/Components/PasscodeView.java | onShow | drawing field in the place of the digits |
| VG69 | ui/Components/PasscodeView.java | checkFingerprintButton | its words |
| VG70 | ui/PasscodeActivity.java | createView | "Pattern" in the menu |
| VG70b | ui/PasscodeActivity.java | patternLook | how it is drawn |
| VG70c | ui/PasscodeActivity.java | pattern | the drawing field |
| VG71 | ui/PasscodeActivity.java | updateFields | drawing field in the place of the fields |
| VG71b | ui/PasscodeActivity.java | updateFields | its words |
| VG72 | ui/PasscodeActivity.java | onPasscodeError | a wrong pattern turns red |
| VG73 | ui/Adapters/DialogsAdapter.java | dialogsEmptyType | an empty hidden section is no new account |
| VG73b | ui/Adapters/DialogsAdapter.java | onBindViewHolder | its words |
| VG73c | ui/Cells/DialogsEmptyCell.java | setHidden | its words |
| VG74 | ui/MainTabsActivity.java | openAccountSelector | a hold on a row above the accounts shows the hidden accounts, and the popup opens again with them |
| VG75 | ui/Components/AlertsCreator.java | createAccountSelectDialog | no hidden accounts |
| MO9 | messenger/Emoji.java | loadEmoji | emoji of a font file |
| LB1 | ui/Adapters/MentionsAdapter.java | searchUsernameOrHashtag | inline bot for posts on X |
| NT40 | messenger/NotificationsController.java | showOrUpdateNotification, showExtraNotifications | colour of the theme |
| VG76 | ui/PasscodeActivity.java | processNext | text for a forgotten code of ours |
| VG77 | messenger/MessagesController.java | processUpdateArray, a call that has ended | the end of another call leaves the one that rings alone |
| VG78 | messenger/voip/VoIPPreNotificationService.java | show, after startRinging | without a connection the ringing stops when the caller has given up |
| KP1 | messenger/MessagesController.java | processUpdateArray | earlier texts of edited messages |
| KP2 | messenger/MessagesController.java | processUpdateArray | deleted messages stay |
| KO1 | messenger/MessagesController.java | isChatNoForwards | saving in protected chats |
| KO2 | messenger/MessagesController.java | isUserNoForwards | the same for people |
| KO3 | messenger/MessageObject.java | main constructor | protected single messages |
| KO4 | messenger/MessageObject.java | field | remembers that it was protected |
| KO5 | messenger/SendMessagesHelper.java | sendMessage(list), after the price | protected messages are sent as new ones |
| KO6 | ui/ChatActivity.java | click on a view-once picture | a copy is kept |
| KO7 | ui/ChatActivity.java | click on a view-once voice message | a copy is kept |
| KO8 | ui/Components/SearchDownloadsContainer.java | click on a loaded file | protected chats open files like others |
| KO9 | tgnet/TLRPC.java | TL_message.serializeToStream | the mark of a lifted message is kept |
| ST1 | ui/Stories/PeerStoriesView.java | allowScreenshots | protected stories |
| ST2 | ui/Stories/PeerStoriesView.java | menu of a story | "Save to gallery" for the stories of others |
| ST3 | ui/Stories/PeerStoriesView.java | saveToGallery, file is missing | loaded first, then saved |
| GC1 | ui/Components/Switch.java | onDraw, track | glass controls of Material glass |
| GC2 | ui/Components/Switch.java | onDraw, circle under the thumb | glass controls of Material glass |
| GC3 | ui/Components/Switch.java | onDraw, thumb | glass controls of Material glass |
| GC4 | ui/Components/CheckBoxBase.java | draw, round rect | glass controls of Material glass |
| GC5 | ui/Components/CheckBoxBase.java | draw, circle | glass controls of Material glass |
| GC6 | ui/Components/CheckBoxSquare.java | onDraw | glass controls of Material glass |
| GC7 | ui/Components/RadioButton.java | onDraw | glass controls of Material glass |
| GC8 | ui/Components/SeekBarView.java | onDraw, thumb | glass controls of Material glass |
| GC9 | ui/Components/SlideChooseView.java | onDraw, halo | glass controls of Material glass |
| GC10 | ui/Components/SlideChooseView.java | onDraw, thumb | glass controls of Material glass |
| GC11 | ui/Components/ScaleStateListAnimator.java | apply | glass controls of Material glass |
| GC12 | ui/Stories/recorder/ButtonWithCounterView.java | updateColors | glass controls of Material glass, in the theme of the sheet |
| GC13 | ui/Components/glass/GlassTabView.java | dispatchDraw, own pill off | motion of Material glass |
| GC14 | ui/Components/glass/GlassTabView.java | pulled() | motion of Material glass |
| GC15 | ui/MainTabsLayout.java | dispatchDraw, sliding pill | motion of Material glass |
| GC16 | ui/Components/FilterTabsView.java | drawSelector, edges | motion of Material glass |
| GC17 | ui/Components/FilterTabsView.java | drawSelector, glass | motion of Material glass |
| GC18 | ui/Components/ViewPagerFixed.java | drawChild, edges | motion of Material glass |
| GC19 | ui/Components/ViewPagerFixed.java | drawChild, glass | motion of Material glass |
| GC20 | ui/ActionBar/ActionBarPopupWindow.java | startAnimation | motion of Material glass |
| GC21 | ui/ActionBar/ActionBarPopupWindow.java | static startAnimation | motion of Material glass |
| GC22 | ui/Components/FragmentFloatingButton.java | updateColors | glass edge of the floating button |
| GC23 | ui/Components/blur3/drawable/BlurredBackgroundDrawable.java | field melt | melting glass of Material glass |
| GC24 | ui/Components/blur3/drawable/BlurredBackgroundDrawable.java | draw | melting glass of Material glass |
| GC25 | ui/Components/chat/buttons/ChatActivityBlurredRoundButton.java | setBlurredBackgroundDrawable | melting glass of Material glass |
| GC26 | ui/Components/chat/layouts/ChatActivitySideControlsButtonsLayout.java | checkButtonsPositionsAndVisibility | melting glass of Material glass |
| GC27 | ui/ChatActivity.java | createView | melting glass of Material glass |
| GC28 | ui/Components/FragmentFloatingButton.java | constructor | melting glass of Material glass |
| GC29 | ui/Components/FragmentFloatingButton.java | onFactorChanged | melting glass of Material glass |
| GC30 | ui/Components/ChatActivityEnterView.java | audioVideoButtonContainer dispatchDraw | melting glass of Material glass |
| GC31 | ui/Components/ChatActivityEnterView.java | SendButton onDraw | melting glass of Material glass |
| GC96 | ui/Components/ChatActivityEnterView.java | SendButton appear | the send button melts in, once, when it comes |
| GC97 | ui/Components/Switch.java | setChecked | a switch of glass that is seen flows to its new place, also where Telegram lets it jump |
| GC98 | ui/Components/Switch.java | setPressed | the bead swells while the row of the switch is held |
| GC99 | ui/ActionBar/ActionBarPopupWindow.java | GapView.setColor | a fine line between the groups of a glass menu |
| GC99b | ui/ActionBar/ActionBarPopupWindow.java | GapView.onDraw | the same, without the shadow of the grey band |
| GC32 | ui/ActionBar/ActionBarMenuItem.java | getSubMenuOverlay | header menus grow out of their button |
| GC33 | ui/ActionBar/ActionBarMenuItem.java | getSubMenuOverlayHost | header menus grow out of their button |
| GC34 | ui/ActionBar/ActionBar.java | createMenuGlass | header menus grow out of their button |
| GC35 | ui/ActionBar/ActionBar.java | getMenuGlassColorProvider | header menus grow out of their button |
| GC36 | ui/Components/ChatActivityEnterView.java | after sendButton is added | glass of Material glass: press, menus over a page |
| GC37 | ui/Components/ItemOptions.java | constructor with a page | glass of Material glass: press, menus over a page |
| GC38 | ui/ChatActivity.java | createMenu, before the menu is measured | one look for all menus |
| GC39 | ui/ActionBar/ActionBar.java | dispatchDraw, glass of the back button | press in Material glass |
| GC40 | ui/ActionBar/ActionBar.java | dispatchDraw, glass of the menu | press in Material glass |
| GC41 | ui/ActionBar/SimpleActionBarMenuOverlay.java | field pour | menus open like liquid in Material glass |
| GC42 | ui/ActionBar/SimpleActionBarMenuOverlay.java | open | menus open like liquid in Material glass |
| GC43 | ui/ActionBar/SimpleActionBarMenuOverlay.java | open, icon of the button | menus open like liquid in Material glass |
| GC44 | ui/ActionBar/SimpleActionBarMenuOverlay.java | stepAnimation | menus open like liquid in Material glass |
| GC45 | ui/ActionBar/SimpleActionBarMenuOverlay.java | getRawContentTop | menus open like liquid in Material glass |
| GC46 | ui/ActionBar/SimpleActionBarMenuOverlay.java | dispatchDraw | menus open like liquid in Material glass |
| GC47 | ui/ActionBar/SimpleActionBarMenuOverlay.java | pours | menus open like liquid in Material glass |
| GC48 | ui/ActionBar/ActionBar.java | isMenuPillInOverlay | menus open like liquid in Material glass |
| GC49 | ui/ActionBar/SimpleActionBar.java | isMenuPillInOverlay | menus open like liquid in Material glass |
| GC50 | ui/ActionBar/ActionBarPopupWindow.java | field pour | menus open like liquid in Material glass |
| GC51 | ui/ActionBar/ActionBarPopupWindow.java | constructor of the layout, background | menus open like liquid in Material glass |
| GC52 | ui/ActionBar/ActionBarPopupWindow.java | setBackgroundColor | menus open like liquid in Material glass |
| GC53 | ui/ActionBar/ActionBarPopupWindow.java | dispatchDraw of the layout | menus open like liquid in Material glass |
| GC54 | ui/ActionBar/ActionBarPopupWindow.java | dismiss | menus open like liquid in Material glass |
| GC55 | ui/ActionBar/ActionBarPopupWindow.java | showAtLocation | menus open like liquid in Material glass |
| GC56 | ui/ActionBar/ActionBarPopupWindow.java | showAsDropDown | menus open like liquid in Material glass |
| GC57 | ui/ActionBar/ActionBarLayout.java | dispatchTouchEvent | menus open like liquid in Material glass |
| GC58 | ui/Components/FragmentFloatingButton.java | setGlass | round buttons in Material glass |
| GC59 | ui/Components/FragmentFloatingButton.java | updateColors | round buttons in Material glass |
| GC60 | ui/DialogsActivity.java | createView, round buttons | round buttons in Material glass |
| GC61 | ui/DialogsActivity.java | invalidateBlurCaptures | round buttons in Material glass |
| GC62 | ui/IntroActivity.java | updateColors | bar under the start page in a dark theme |
| VL1 | ui/Components/ChatActivityEnterView.java | sendMessageInternal | a message that is only a video link is sent as the video |
| VL2 | ui/ChatActivity.java | didPressMessageUrl | a tap on a video link asks where to open it |
| GC69 | ui/ActionBar/SimpleActionBarMenuOverlay.java | computeRoom | the menu stays under its button when the keyboard is open |
| GC70 | ui/Cells/ChatActionCell.java | drawBackground | light of glass on the date |
| GC71 | ui/Components/glass/GlassTabView.java | dispatchDraw | light on the chosen tab of the attach panel |
| GC72 | ui/Components/PagerSlidingTabStrip.java | onDraw | light on the chosen tab of the emoji panel |
| GC73 | ui/Components/ScrollSlidingTextTabStrip.java | drawChild | the folder pill for the tabs of shared media |
| GC74 | ui/Components/Bulletin.java | dispatchDraw, moving | light on the edge of a notice |
| GC75 | ui/Components/Bulletin.java | dispatchDraw, still | light on the edge of a notice |
| ST2b | ui/Stories/PeerStoriesView.java | menu of a story | saving a story of somebody else |
| ST2c | ui/Stories/PeerStoriesView.java | menu of a story | saving a story of somebody else |
| GC76 | ui/Components/FilterTabsView.java | names | colour of a name on and next to the pill |
| GC77 | ui/Components/FilterTabsView.java | drawChild | the pill lies under the names |
| GC77b | ui/Components/FilterTabsView.java | drawChild | the pill lies under the names |
| GC80 | ui/Components/FilterTabsView.java | canHighlightChildAt | no grey field under a finger |
| GC81 | ui/Components/FilterTabsView.java | dispatchTouchEvent | a finger holds and pulls the pill |
| GC83a | ui/ActionBar/AlertDialog.java | setTextColor | colour on a glass button, in the theme of the dialog |
| GC83b | ui/ActionBar/AlertDialog.java | setTextColor | colour on a glass button, in the theme of the dialog |
| GC83c | ui/ActionBar/AlertDialog.java | setTextColor | colour on a glass button, in the theme of the dialog |
| GC83d | ui/ActionBar/AlertDialog.java | setTextColor | colour on a glass button, in the theme of the dialog |
| GC84a | ui/ActionBar/AlertDialog.java | setBackground | glass buttons of a dialog, in its theme |
| GC84b | ui/ActionBar/AlertDialog.java | setBackground | glass buttons of a dialog, in its theme |
| GC84c | ui/ActionBar/AlertDialog.java | setBackground | glass buttons of a dialog, in its theme |
| GC84d | ui/ActionBar/AlertDialog.java | setBackground | glass buttons of a dialog, in its theme |
| GC85a | ui/ActionBar/AlertDialog.java | setBackgroundDrawable | glass buttons of a dialog, in its theme |
| GC85b | ui/ActionBar/AlertDialog.java | setBackgroundDrawable | glass buttons of a dialog, in its theme |
| GC85c | ui/ActionBar/AlertDialog.java | setBackgroundDrawable | glass buttons of a dialog, in its theme |
| GC85d | ui/ActionBar/AlertDialog.java | setBackgroundDrawable | glass buttons of a dialog, in its theme |
| GC12b | ui/Stories/recorder/ButtonWithCounterView.java | updateColors | glass button of a sheet, not the main one, in the theme of the sheet |
| GC86 | ui/ChatActivity.java | reportSpamButton | glass button, in the theme of the chat |
| GC87 | ui/ChatActivity.java | addToContactsButton | glass button, the main one, in the theme of the chat |
| GC88 | ui/Components/PasscodeView.java | onShow | glass keys, background and text from the theme |
| GC89 | ui/Components/PasscodeView.java | onMeasure | keys as large as on the lock screen |
| GC90 | ui/Components/PasscodeView.java | background, onDraw | the glass sees a new background |
| GC91 | ui/Components/PasscodeView.java | checkTitle | the delete key takes the accent |
| PM20 | ui/Adapters/ContactsAdapter.java | onBindViewHolder | mark of mutual contacts |
| PM21 | ui/Components/SharedMediaLayout.java | members | mark of mutual contacts |
| PM22 | ui/ProfileActivity.java | members | mark of mutual contacts |
| SC90 | messenger/SecretChatHelper.java | processUpdateEncryption | secret chat requests refused |
| SC91 | ui/ActionBar/BaseFragment.java | isLightStatusBar | asks for the theme in use, not the one of the day |
| SC92 | ui/PasscodeActivity.java | getNavigationBarColor | the strip under the page has its colour |
| QL2 | ui/MainTabsActivity.java | openContactsSelector | entries about people first |
| QL3 | ui/MainTabsActivity.java | createView, after the tabs | a flick up is a hold; hold on Settings opens ours |
| BR1 | ui/ArticleViewer.java | before field actionBar | the browser of the menu starts with the field for an address |
| SV1 | messenger/MediaController.java | saveFileInternal, top | one own writer: a failed file leaves nothing, the right folder for the kind |
| SV2 | messenger/MediaController.java | saveFile, new Android | files keep their name |
| SV3 | messenger/MediaController.java | saveFilesFromMessages | loads what is missing, counts what was really saved |
| SV4 | messenger/MediaController.java | writeMotionPhoto | used by the own writer |
| VM9 | ui/PhotoViewer.java | Save, one | the same way as everywhere |
| VM10 | ui/PhotoViewer.java | Save, only this one of an album | the same |
| VM11 | ui/PhotoViewer.java | Save, the whole album | the same |
| VM12 | ui/PhotoViewer.java | Save, chosen quality | the same |
| FD6 | messenger/FileLoader.java | cancelLoadFile | a closed chat does not stop what is loaded to be saved or sent |
| KO10 | messenger/SendMessagesHelper.java | performSendMessageRequest | copies wait for the ones before them |
| KO11 | messenger/SendMessagesHelper.java | findMaxDelayedMessageForMessageId | copies wait behind a file or video too, what the user types does not |
| KO12 | messenger/SendMessagesHelper.java | findMaxDelayedMessageForMessageId | behind the closest one |
| KO13 | messenger/SendMessagesHelper.java | sendDelayedRequests | lets them go, or on to an older one that is still loading |
| KO14 | messenger/SendMessagesHelper.java | fileUploaded | the same for files and videos |
| KO15 | messenger/SendMessagesHelper.java | cancelSendingMessage | a deleted message that waits, alone or in an album, is not sent |
| KO16 | messenger/SendMessagesHelper.java | forward request, error | the server knows a protected chat that the phone does not |
| KO17 | messenger/SendMessagesHelper.java | DelayedMessage field, markAsError | it lets the others go at this moment |
| KO18 | messenger/SendMessagesHelper.java | sendMessage(list), top | the same as KO5 for secret chats |
| KO19 | messenger/SendMessagesHelper.java | performSendMessageRequest | a waiting scheduled message stays scheduled |
| KO20 | messenger/SendMessagesHelper.java | DelayedMessage method | see KO13 |
| KO21 | ui/SecretMediaViewer.java | openMedia | screenshots of view-once media |
| KO22 | ui/SecretVoicePlayer.java | onCreate | the same for voice and round video |
| KO23 | ui/Cells/ChatMessageCell.java | updateFlagSecure | the same for its bubble |
| KO30 | ui/SecretMediaViewer.java | openMedia, before toggleActionBar | a button that saves the open view-once photo or video |
| KO31 | ui/SecretVoicePlayer.java | setCell, after the close button | the same for voice and round video |
| GR1 | ui/ActionBar/ActionBarPopupWindow.java | static startAnimation | one motion for all menus |
| GR2 | ui/ActionBar/ActionBarPopupWindow.java | startAnimation | the same |
| GR3 | ui/ActionBar/ActionBarPopupWindow.java | layout, dispatchTouchEvent | a finger slides over the rows of a menu |
| GR4 | ui/ActionBar/ActionBarPopupWindow.java | layout, onAttachedToWindow | menus that something else holds have the same look |
| GR5 | ui/ActionBar/ActionBarPopupWindow.java | layout, drawChild | bands between rows on glass |
| GR6 | ui/ActionBar/ActionBarPopupWindow.java | layout, setEdgeRowsInset | edge of the sheet over its first row |
| GR7 | ui/ActionBar/ActionBarMenuSubItem.java | updateBackground | rows share one highlight |
| GR8 | ui/Components/PopupSwipeBackLayout.java | animateToState | pages of a menu change on the same spring |
| GR9 | ui/Components/ItemOptions.java | show | one look for all menus, before they are measured |
| GR10 | ui/Components/ItemOptions.java | show | a menu opens at the small icon that was tapped |
| GR11 | ui/Components/ItemOptions.java | setMenuGlassLook | the page gets equally dark behind every menu |
| GR12 | ui/Components/ItemOptions.java | init | the same |
| KO24 | messenger/SendMessagesHelper.java | uploadMultiMedia, sendReadyToSendGroup | an album whose files the server is still taking in keeps its place |
| KO25 | messenger/SendMessagesHelper.java | performSendMessageRequestMulti | an album waits for the copies before it |
| KO26 | ui/ChatActivity.java | forwardMessages | the chat does not wait for copies that come later |
| KO27 | messenger/SendMessagesHelper.java | SendMessageParams field, sendMessage | what is written in the chat stays when a copy goes there |
| KO28 | messenger/SendMessagesHelper.java | cancelSendingMessage | one file that goes to several chats is still sent to the others |
| KO29 | messenger/SendMessagesHelper.java | sendDelayedRequests | a poll without files that waited for a file before it crashed the app, at every start again |
| FD7 | messenger/FileLoadOperation.java | canFinishPreload | a story that is saved is loaded to its end |
| FD8 | messenger/FileLoader.java | cancelLoadAllFiles | after clearing the cache nothing counts as loading |
| FD9 | ui/Cells/ChatMessageCell.java and every other list and viewer | their stop buttons | the user stops a load that FD6 would keep |
| FW18 | messenger/MessagesController.java | canAddToForward | no read-only chats as targets |
| FW19 | ui/Components/ShareAlert.java | selectDialog | the list of the sheet knows chats that take messages only for Premium |
| AS1 | messenger/MessagesController.java | updateInterfaceWithMessages | voice and round messages are saved when they come in |
| PV1 | messenger/MessagesStorage.java | emptyMessagesMedia | opened view-once media stay |
| PV2 | ui/ChatActivity.java | sendSecretMediaDelete | the same |
| PV3 | messenger/MessagesController.java | checkDeletingTask | the same for media with a timer |
| PV4 | ui/SecretVoicePlayer.java | onBackPressed | then nothing is lost and nothing is asked |
| PV5 | messenger/MessagesStorage.java | putMessagesInternal | the server sends opened ones without their file: ours stays |
| PV6 | messenger/MessagesStorage.java | putMessages, history | the same |
| HC1 | messenger/MessagesController.java | putChat, after the check for the same object | a group that becomes a supergroup stays hidden, locked and marked |
| HC2 | messenger/MessagesController.java | reorderPinnedDialogs, pinDialog (the highest number), loadPinnedDialogs | the order of the pins holds those too that the list does not show |
| HC3 | ui/DialogsActivity.java | showChatPreview, performSelectedDialogsAction, pinDialog | hidden pins count in the limit; a chat of the archive is pinned alone from the open section |
| HC4 | ui/Components/Premium/LimitReachedBottomSheet.java | HeaderView constructor, TYPE_PIN_DIALOGS | the same number there |
| HC5 | ui/FilterCreateActivity.java | onClickCreateLink, FilterInvitesBottomSheet.createLink | the link to a folder never has a hidden group or channel |
| HC6 | ui/FilterCreateActivity.java | updateRows, LinkCell.setInvite | the page of a folder shows and counts only visible chats, and saves all of them |
| HC7 | ui/FilterChatlistActivity.java | createView (2 places), checkPeersChanged, save | hidden chats of a link are not shown and stay in it, new ones cannot be shared |
| HC8 | ui/UsersSelectActivity.java | a tap on a row, createView, onDonePressed | hidden chats of a folder are not shown among the chosen ones, count in the limit and stay chosen |
| HC9 | messenger/MessagesController.java | updateFilterDialogs, maybeSaveFilterCache | no hidden chats in the chats of a folder; what is kept of it for the next start never comes from the open section |
| HC10 | messenger/MessagesController.java | sortDialogs, hasArchivedChats and the end | in the open section all hidden chats are one list, those of the archive too |
| HC11 | ui/DialogsActivity.java | getMovementFlags, onMove, checkListLoad, isAllChatsUnreadOnlyList, getDialogsArray | the open section shows that list; dragging only within the folder of the page |
| HC12 | ui/Stories/StoriesController.java | the two lists, hasStories, getDialogListStories, getHiddenList, getTotalStoriesCount, hasHiddenStories, SearchStoriesList.load | no stories of hidden people and channels, all of them at once in the open section; takes the place of VG63 |
| HC13 | ui/Stories/StoryViewer.java | didReceivedNotification, storiesUpdated | an open story of a hidden chat closes with the section |
| HC14 | messenger/TelegramMediaSession.java | getMusicDialogsSortedByVisibleOrder, loadChildrenSync, applyQueueFor, onPlayFromMediaId, onPlayFromSearch | no music of hidden and locked chats for a car, a watch or another app |
| HC15 | messenger/car/HomeScreen.java | collectUnreadDuringDrive | no messages of hidden chats on the screen of a car |
| HC16 | ui/CallLogActivity.java | nekoSealed, fillItems | no calls with hidden people and in hidden groups |
| HC17 | ui/NotificationsSettingsActivity.java | loadExceptions (2 places) | hidden chats are not counted among the exceptions |
| HC18 | ui/NotificationsCustomSettingsActivity.java | loadExceptions (2 places) | nor listed there |
| HC19 | ui/CacheControlActivity.java | loadDialogEntities, fillDialogsEntitiesRecursive, onBindViewHolder | the storage lists no hidden chats, the total keeps their files |
| HC20 | ui/Components/SearchDownloadsContainer.java | updateListInternal | no downloads from hidden and locked chats |
| HC21 | messenger/BirthdayController.java | getState | no birthdays of hidden people |
| HC22 | ui/PrivacyUsersActivity.java | nekoShown, updateRows, a tap, a long tap, onBindViewHolder | blocked people and exceptions of privacy without hidden ones; what is saved stays complete |
| HC23 | ui/ChatUsersActivity.java | processSearch | no hidden contacts among people to make an admin |
| HC24 | ui/Components/ChatAttachAlertContactsLayout.java | ShareAdapter, ShareSearchAdapter.processSearch | no hidden contacts in the attach menu |
| HC25 | ui/Stories/recorder/StoryPrivacyBottomSheet.java | updateSpans, onBindViewHolder, getUsers | no hidden people where it is chosen who sees a story; who was chosen stays so |
| HC26 | ui/Components/GroupVoipInviteAlert.java | fillContacts | no hidden contacts to invite to a call |
| HC27 | ui/Components/InviteMembersBottomSheet.java | constructor | nor to a group |
| HC28 | ui/MultiContactsSelectorBottomSheet.java | filter | nor in the search of this sheet |
| HC29 | ui/Components/Premium/boosts/SelectorBottomSheet.java | loadData | no hidden chats to choose for a giveaway |
| HC30 | ui/Components/Premium/boosts/UserSelectorBottomSheet.java | search | no hidden people in its search |
| HC31 | ui/Gifts/GiftRecipientSheet.java | search | nor among those who can get a gift |
| HC32 | messenger/MediaDataController.java | buildShortcuts, after VG45 | no hidden bots among those that are used often |
| HC33 | messenger/HashtagSearchController.java | searchHashtag (3 places) | none from hidden and locked chats, and the search goes on behind them |
| HC34 | ui/Components/HashtagsSearchAdapter.java | fillItems | the same for posts with a hashtag |
| HC35 | ui/Adapters/DialogsSearchAdapter.java | searchMessagesInternal, searchDialogs | the same for found messages and public posts |
| HC36 | ui/Components/DialogsChannelsAdapter.java | fillItems, searchMessages | the same on the page Channels of the search |
| HC37 | ui/Components/DialogsBotsAdapter.java | fillItems, searchMessages | the same on the page Apps |
| HC38 | messenger/MediaController.java | loadMoreMusic (2 places) | the same for the music that follows; it also comes to its end |
| HC39 | ui/Components/ChatAttachAlertAudioLayout.java | fillItems (3 places) | the same for music to attach |
| HC40 | ui/Stories/recorder/SelectAudioAlert.java | addSection (2 places), only music from chats | the same for the music of a story |
| HC41 | ui/Components/ChatAttachAlertDocumentLayout.java | searchGlobal (3 places) | the same for files to attach |
| HC42 | ui/FilteredSearchView.java | search | the same for media, links, files, music and voice; it also comes to its end |
| HC43 | ui/Components/SharedMediaLayout.java | CommonGroupsAdapter.getChats | no hidden groups in common |
| HC44 | messenger/MessagesController.java | buildCommunityChats, CommonChatsList.load | no hidden chats in a community and among the groups in common |
| HC45 | ui/Components/FolderBottomSheet.java | init | a deleted or changed shared folder does not name hidden chats, and none of them is left with it |
| HC46 | ui/NewsActivity.java | createFeedList | no posts of hidden and locked channels in News |
| HC47 | ui/NewsHiddenChannelsActivity.java | fillItems | hidden chats are not listed among the channels without News |
| HC48 | ui/CacheChatsExceptionsFragment.java | updateRows | exceptions for kept files without hidden chats |
| HC49 | ui/KeepMediaPopupView.java | update, updateAvatarsPosition | nor are they counted and pictured there |
| HC50 | ui/SaveToGallerySettingsActivity.java | updateRows | exceptions for saving to the gallery without hidden chats |
| HC51 | ui/ChooseChannelFragment.java | fillItems | no hidden channel to choose for the own profile |
| HC52 | ui/ChatLinkActivity.java | loadChats | no hidden group to choose for a discussion |
| HC53 | ui/community/CommunityEditActivity.java | fillItems | no hidden chats on the page of a community |
| HC54 | ui/community/CommunitySheet.java | fillItemsChatsToAddImpl | nor among the chats to add |
| HC55 | ui/community/CommunityCreateActivity.java | fillItems | no hidden communities to add a chat to |
| HC56 | ui/Components/Premium/boosts/ReassignBoostBottomSheet.java | constructor | no boosts of hidden channels to move |
| HC57 | messenger/LocationSharingService.java | updateNotification | the notification of the shared location names no hidden or locked chat and nobody of a hidden account, which counts only when no other one shares |
| HC58 | ui/Components/FragmentContextView.java | a tap, checkLiveLocation | the bar of the shared location neither names nor opens a hidden chat, and tells nothing of a hidden account that is not in use |
| HC59 | ui/Components/SharingLocationsAlert.java | getLocation, getItemCount | nor does the list behind it |
| HC60 | messenger/MessagesStorage.java | readAllDialogs (3 places) | "Mark all as read" leaves the hidden chats out, and in the open section all others |
| HC61 | messenger/MusicPlayerService.java | createNotification | the notification of a playing voice or round message names and shows nobody of a hidden or locked chat or of a hidden account; a tap on it opens nothing of that account |
| HC62 | ui/Components/FragmentContextView.java | onAttachedToWindow, didReceivedNotification, checkPlayer, a tap | nor does the bar of the player above the chats while the section is closed or another account is in use |
| HC63 | messenger/MessagesController.java | checkCollapsedDialogsInCommunity, sortDialogs | the row of a collapsed community without the names, messages and numbers of its hidden chats; in the open section they stand by themselves |
| HC64 | messenger/MessagesStorage.java | calcUnreadCounters, updateFiltersReadCounter | hidden chats do not count in the numbers of unread chats |
| HC65 | ui/Components/BackButtonMenu.java | getStackedHistoryDialogs | the menu of the back button names no hidden chat |
| HC66 | ui/Components/ChatAttachAlert.java | ButtonsAdapter.notifyDataSetChanged | the attach menu offers no app of a hidden bot, but in the chat with that bot |
| HC67 | ui/DialogsActivity.java | menu of the three dots, apps of bots | no app of a hidden bot in the menu of the chat list |
| HC68 | messenger/ContactsController.java | performWriteContactsToPhoneBook (public now), performWriteContactsToPhoneBookInternal, addContactToPhoneBook | no hidden person and nobody of a hidden account stands in the address book of the phone |
| HC69 | messenger/MediaDataController.java | before loadHints | people and bots that are used often are read again: those a lock has taken out come back |
| HA1 | ui/LaunchActivity.java | startActivityForResult(Intent, int, Bundle), new override before onActivityResult | an app opened for a photo or a file does not count as leaving |
| HA2 | ui/LaunchActivity.java | onSaveInstanceState | the open page of a hidden account is not kept for a restart |
| HA3 | ui/LaunchActivity.java | switchToAvailableAccountOrLogout | after a logout the account that was used last opens, not a hidden one and not one that is turned off |
| HA4 | messenger/MessagesController.java | performLogout, without a window | the same |
| HA5 | messenger/MessagesController.java | processUpdateArray, phoneCallRequested after "ignoring too old call" | calls to a quiet account do not ring, nor does one from a hidden chat that is closed and makes no notifications |
| HA6 | messenger/voip/VoIPGroupNotification.java | request | the same for invitations into a group call, from messages and pushes |
| HA7 | messenger/ChatsWidgetService.java | onDataSetChanged | nothing of a hidden account |
| HA8 | messenger/ContactsWidgetService.java | onDataSetChanged | nothing of a hidden account |
| HA9 | messenger/FeedWidgetService.java | onDataSetChanged | nothing of a hidden account |
| HA10 | ui/WearAuthSheet.java | show, after the accounts are sorted | the watch is offered only the accounts that are shown |
| HA11 | ui/WearAuthSheet.java | show, selectedAccount | the chosen one is of this list |
| HA12 | messenger/MediaDataController.java | buildShortcuts start | hints of the launcher only for the account in use |
| HA13 | messenger/MediaDataController.java | buildShortcuts, hintsFinal | no hints of a hidden account |
| HA14 | ui/PhotoViewer.java | onUserLeaveHint | no small window for a video of a guarded chat or a hidden account |
| HA15 | ui/PhotoViewer.java | needsPipOutsideApp | the same for the automatic way |
| HA16 | ui/LaunchActivity.java | onPause | the card among the recent apps is held back; before Android 13 the window is protected from here to onResume |
| KE1 | messenger/ApplicationLoader.java | postInitApplication, after NT14 | marks of kept messages are loaded for every account |
| KE2 | messenger/PushListenerController.java | MESSAGE_DELETED | notifications of kept messages stay |
| KE3 | messenger/MessagesController.java | deleteMessagesByPush, first line | a deletion that comes as a push is kept too |
| KE4 | messenger/MessagesController.java | deleteMessages, after markMessagesAsDeleted, not cacheOnly | what the user deletes is forgotten |
| KE5 | messenger/MessagesController.java | deleteDialog(did, onlyHistory, revoke), not for 2 = only from this phone | the same for a whole chat |
| KE6 | messenger/MessagesController.java | deleteDialog(did, onlyHistory) | calls of the app itself go past KE5 |
| KE7 | ui/Components/AlertsCreator.java | showBlockReportSpamAlert, twice | the user's own "report and leave" goes through KE5 |
| KE8 | messenger/MessagesController.java | deleteMessagesRange, answer | a deleted range of days is forgotten |
| KE9 | messenger/MessagesStorage.java | deleteUserChatHistory | all deleted messages of a member are forgotten |
| KE10 | messenger/MessagesStorage.java | putMessages, history, after PV6 | missed edits are saved, kept messages are put back |
| KE11 | messenger/SendMessagesHelper.java | answer to editMessage without an error | the text before an own edit |
| KE12 | messenger/MessageObject.java | canSetReaction | no reactions on a kept message |
| KE13 | messenger/MessageObject.java | canEditMessage | no editing of a kept message |
| KE14 | ui/ChatActivity.java | swipe to reply | not for a kept message |
| KE15 | ui/ChatActivity.java | canShowQuote | no quote of a kept message |
| KE16 | ui/ChatActivity.java | reply button of the selection | not with a kept message |
| KE17 | ui/ChatActivity.java | translate | the text is sent, not the number of the message |
| KE18 | ui/ChatActivity.java | selectReaction, first line | a tap on a reaction does nothing |
| GH1 | messenger/MessagesController.java | markMessageAsRead | the sender in a secret chat is not told; the timer here still starts |
| GH2 | tgnet/ConnectionsManager.java | sendRequestInternal, end of the answer | offline again once the server has answered what shows the user online |
| GH3 | messenger/MessagesController.java | getChannelDifference, too long, before overwriteChannel | what was read here stays read |
| GH4 | ui/ProfileActivity.java | updateProfileData, own status, twice | own text instead of online while Ghost mode hides it |
| GH5 | ui/Stories/StoriesStorage.java | putStoriesInternal | the larger number of seen stories stays |
| GH6 | ui/Stories/StoriesController.java | markStoryAsRead | a story opened from a profile is noted as seen too |
| GH7 | ui/Stories/StoriesController.java | putToAllStories, loadAllStoriesForDialog, checkExpireStories | the larger number of seen stories stays in memory too |
| GH8 | ui/Stories/StoryViewer.java | requestPlayer of a live story, before LivePlayer | asks before joining: the author sees it |
| GH9 | messenger/ApplicationLoader.java | startPushService | the service also runs for Always online, special contacts and the tracker |
| GH10 | messenger/NotificationsService.java | onDestroy | it asks to be started again in the same cases |
| GH11 | messenger/AppStartReceiver.java | onReceive | and is started again |
| GH12 | tgnet/ConnectionsManager.java | setAppPaused | the network is not paused then |
| GH13 | tgnet/ConnectionsManager.java | resumeNetworkMaybe | and does not fall asleep again |
| GH14 | tgnet/ConnectionsManager.java | isPushConnectionEnabled | the push connection is on then; Telegram's own switch keeps its value |
| GH15 | ui/Cells/GroupCreateUserCell.java, ui/Cells/ManageChatUserCell.java, ui/Cells/UserCell.java, ui/Cells/UserCell2.java, ui/Cells/ProfileSearchCell.java | update | the own row is not called online while Ghost mode hides it |
| GH16 | messenger/LocaleController.java | formatUserStatus | its text then |
| GH17 | messenger/MessagesController.java | markDialogAsRead, at the start | what is read in Ghost mode gets its ghost |
| AL1 | messenger/AndroidUtilities.java | openDocument, before a file is handed to Android | app files from lists and viewers take the way they have in a chat: checked first |
| AL2 | messenger/AndroidUtilities.java | openForView, both | the check knows the message, so it can tell about the sender and delete the file |
| AL3 | messenger/DownloadController.java | canDownloadMediaInternal(MessageObject) | app files never load by themselves, neither in a bubble nor in a list |
| AL4 | messenger/DownloadController.java | canDownloadMedia(Message), first line | the same for new messages |
| AL5 | messenger/browser/Browser.java | openUrl, before the reports | asks before a suspicious link |
| AL6 | messenger/browser/Browser.java | openInTelegramBrowser, first line | the same for the browser inside Telegram |
| AL7 | messenger/browser/Browser.java | openInExternalBrowser, after the null check | the same for other browsers |
| AL8 | ui/Components/AlertsCreator.java | showOpenUrlAlert, before its dialog | our question stands in the place of Telegram's, never both |
| AL9 | ui/Components/AlertsCreator.java | showOpenExternalBrowserAlert, start | the same for the menu of a held link |
| AL10 | ui/ArticleViewer.java | openWebpageUrl, start | asks before a suspicious link in an article |
| UZ1 | messenger/SendMessagesHelper.java | sendMessage(SendMessageParams), first line | the one door for captions, comments and answers: Uzbek alphabet, links without tracking |
| UZ2 | messenger/SendMessagesHelper.java | SendMessageParams.asIs; processForwardFromMyName, sendMessage(messages) | a text that is ready or somebody else's stays as it is |
| UZ3 | ui/Components/ChatActivityEnterView.java | processSendingText, params of a text | the typed text went through the look already; its preview gets the clean link |
| UZ4 | ui/Components/ChatActivityEnterView.java | sendVoiceAsText | a dictated text gets the same look |
| UZ5 | ui/Components/ChatActivityEnterView.java | doneEditingMessage; SendMessagesHelper.editMessage, web page | the same for an edited and a suggested message; a preview that the server does not find is no error |
| UZ6 | ui/Components/ChatActivityEnterView.java | didPressedBotButton, text of a button | the bot gets the words of its own button |
| UZ7 | ui/ChatActivity.java | fillEditingMediaWithCaption, end | caption that comes with another photo or file |
| UZ8 | ui/PhotoViewer.java | openCurrentPhotoInPaintModeForSelect, sendMedia | the same out of the photo editor |
| UZ9 | messenger/LocaleController.java | getServerString, formatPluralStringComma, getStringV2, texts of the language pack and ours | the app in Uzbek Cyrillic or in the new Latin |
| UZ10 | messenger/LocaleController.java | createFormatter; recreateFormatters | names of days and months in these letters |
| UZ11 | messenger/LocaleController.java | applyLanguage, getCurrentLocale, saveRemoteLocaleStrings | names of countries, days and months that Android knows in Cyrillic |
| UZ12 | messenger/LocaleController.java | formatEntityFormattedDateRelative | "5 minutes ago" in these letters |
| UZ13 | messenger/time/FastDatePrinter.java | parsePattern | names of days and months in the new Latin |
| PX1 | messenger/MessagesStorage.java | putUsersInternal, the loop; checkLoadedRemoteFilters, only a type name that the desktop compiler knows | a person who is not in memory is compared with the database before that forgets the old state |
| PX2 | messenger/ContactsController.java | Contact.getLetter, processLoadedContacts, buildContactsSectionsArrays, formatName | section letters, initials and shortened names never cut a sign in half; the sorting takes the same letter |
| PX3 | ui/Components/AvatarDrawable.java | takeFirstCharacter | public, the one way to take the first sign |
| PX4 | messenger/NotificationsController.java | the texts of pinned messages, parseStoryPushes | text and names are shortened between two signs |
| PX5 | messenger/MessageObject.java | generatePinMessageText | the same |
| PX6 | messenger/BotForumHelper.java | beforeSendingFinalRequest, the title of a new topic | the same |
| PX7 | ui/SettingsActivity.java | fillItems, "is this still your number" | asks without the number when it is hidden |
| PX8 | ui/UserInfoActivity.java | fillItems, the phone row | no number when it is hidden |
| PX9 | ui/ProfileActivity.java | updateRowsIds, phoneRow | the own profile has no phone row when the number is hidden |
| PX10 | ui/Components/FragmentContextView.java | createPlaybackSpeedButton, a tap | the speeds of a tap go up to 3x |
| PX11 | ui/Components/AudioPlayerAlert.java | constructor, a tap on the speed | the same in the player |
| PX12 | ui/DialogsActivity.java | isPremiumRestoreHintVisible, isPremiumChristmasHintVisible, isPremiumHintVisible | no offers of Premium above the chats when the paid extras are hidden |
| PX13 | ui/DialogsActivity.java | updateFilterTabs | when the last tab goes away while it is open, its neighbour opens, also when it was "All chats" |
| SX1 | ui/Components/voip/VoIPHelper.java | startCall of a person, before requestPermissions | the answer about a call counts after the permission dialog |
| SX2 | ui/Components/AlertsCreator.java | createCallDialogAlert, positive button | Telegram's own question about a call is enough |
| SX3 | ui/Components/ChatActivityEnterView.java | onCommitContent | asks before a picture of the keyboard |
| SX4 | ui/ChatActivity.java | mentionsOnItemClickListener, an inline result | asks before what a bot offers |
| SX5 | messenger/SendMessagesHelper.java | sendGame, before random_id | a game without sound |
| SX6 | ui/Components/ChatActivityEnterView.java | updateScheduleButton | the bell shows that everything goes without sound |
| SX7 | ui/Components/ChatActivityEnterView.java | notifyButton, click | and says why |
| SX8 | ui/Components/ChatActivityEnterView.java | recordButton, short tap | asks for the camera of round videos |
| SX9 | ui/Components/ChatAttachAlertPhotoLayout.java | constructor, after the paid media entry | menu entry: Send as round video |
| SX10 | ui/Components/ChatAttachAlertPhotoLayout.java | onMenuItemClick, start | its click |
| SX11 | ui/Components/ChatAttachAlertPhotoLayout.java | onSelectedItemsCountChanged, end | when it is offered |
| SX12 | messenger/SendMessagesHelper.java | createCompressionSettings | public: size, rotation and length of a video |
| SX13 | messenger/DownloadController.java | canDownloadMediaInternal (2 places), canDownloadMedia(Message) | round videos load by themselves |
| SX14 | messenger/MessagesController.java | getDifference, error | a bot account goes on from now |
| SX15 | tgnet/ConnectionsManager.java | sendRequestInternal, an answer that cannot be read | the same |
| SX16 | messenger/MessagesController.java | resetDialogs, start | the same, a bot may not ask for its chat list |
| SX17 | messenger/MediaDataController.java | loadFeaturedStickers, start | not for a bot account |
| SX18 | ui/Cells/ChatMessageTransitionParams.java | createStatusDrawableParams, before notime | own messages without ticks |
| SX19 | ui/Cells/ChatMessageCell.java | field, end of measureTime (2 places) | the room of the ticks is left out |
| SX20 | ui/Cells/ChatMessageCell.java | drawTimeInternal (2 places) | the time beside views and replies stays at the edge then |
| SX21 | ui/recyclerview/ChatListItemAnimator.java | animateAddImpl, before the enter transitions | fast send animation |
| SX22 | ui/LaunchActivity.java | onCreate, before handleIntent | a start from the icon goes on in the last chat |
| SX23 | ui/ChatActivity.java | onResume, after PE3 | remembers the chat |
| SX24 | messenger/MessagesController.java | deleteDialog, start | forgets a deleted chat |
| SX25 | ui/ChatActivity.java | sendMedia, round video | no closing animation of the camera for a gallery video |
| SX26 | ui/ChatActivity.java | ChatActivityAdapter.onBindViewHolder, a round video on its way | no camera picture for it |
| MP7 | messenger/ApplicationLoader.java | onCreateMapsProvider | the map without Google |
| MP8 | messenger/ApplicationLoader.java | onCreateLocationServiceProvider | the own place without Google |
| LG6 | ui/LoginActivity.java | sentCodeTypeSetUpEmailRequired | no Google button: Google knows only the official app |
| LG7 | ui/LoginActivity.java | sentCodeTypeEmailCode | no Google button: Google knows only the official app |
| PK1 | ui/DialogsActivity.java | updateDialogsHint | no passkey offer: bound to the official signing key |
| PK2 | ui/LinkManager.java | settings/privacy/passkey | no passkey page |
| GR13 | ui/Components/ItemOptions.java | setDimAlpha | behind every menu the page gets equally dark |
| B12 | TMessagesProj/proguard-rules.pro | keep rules | names that Telegram looks up while it runs: colours changed on an open page, rows a search result points at |
| AV12 | ui/ProfileActivity.java | getThemeDescriptions | letters in place of a picture keep their colour when the theme changes |
| AV13 | ui/ChatActivity.java, ui/ChannelAdminLogActivity.java | onUpdateBackgroundDrawable | the blurred wallpaper behind the glass keeps its place when the theme changes while the chat is open |
| LG8 | ui/LaunchActivity.java | onCreate | clock and battery are dark on a light first page |
| LG9 | ui/ContactsActivity.java | getThemeDescriptions | the ground of the page is grey after a change of the theme too |
| LG10 | ui/PasscodeActivity.java | getThemeDescriptions | the title has the colour of titles after a change of the theme too |
| LG11 | ui/ActionBar/ActionBarLayout.java | setThemeAnimationValue | while the colours change the strip under a page changes with it |
| LG12 | ui/LaunchActivity.java | checkSystemBarColors | the strip under a page always has the colour of the page |
| LG13 | ui/ActionBar/DrawerLayoutContainer.java | setInternalNavigationBarColor | the container that paints the strip under a page is drawn again when its colour changes |
| LG14 | ui/ActionBar/BottomSheet.java | show | a sheet that is kept and opened again takes the colours that changed while it was closed |
| LG15 | ui/Components/AttachSheetDialog.java | show | the same for the attach menu, which is a window of its own kind |
| LG16 | ui/Components/ChatActivityEnterView.java | createEmojiView, attachEmojiView | the same for the emoji panel, which leaves the page each time it closes |
| LG17 | messenger/RichMessageLayout.java | RichButton, draw | the buttons inside a bubble change with the theme too |
| LG18 | ui/Components/ViewPagerFixed.java | updateViewForIndex | a page that was not shown takes the colours that changed meanwhile |
| LG19 | ui/ViewPagerActivity.java | bindView | the same for the pages of the bottom tabs |
| LG20 | ui/ActionBar/ThemeBind.java | apply, TEXT | glass answers change with the theme too |
| LG21 | ui/ActionBar/ActionBarMenuSubItem.java | setIconColor | the arrow of a row follows its icon |
| LG22 | ui/ActionBar/ActionBarLayout.java, ui/Charts/view_data/LegendSignatureView.java, ui/Components/BottomPagesView.java, ui/Components/MapPlaceholderDrawable.java, ui/IntroActivity.java, ui/WallpapersListActivity.java, ui/WebviewActivity.java | whether it is dark | the theme that is seen counts, not the one of the day: moon and sun on the start page, clock, numbers of a diagram, dots, empty map, order of the backgrounds, statistics |
| LG23 | ui/IntroActivity.java | themeFrameLayout | sun and moon on the start page change between the same two themes as the buttons inside the app |
| SC93 | ui/PasscodeActivity.java | onConfigurationChanged | no fault when the code page lies under another page |
| GC93 | ui/ActionBar/BaseFragment.java | performCreateViewImpl | no row runs through the second line of a title |
| GC94 | ui/ActionBar/SimpleActionBar.java | setSubtitle | the same when the second line comes later |
| GC95 | ui/ActionBar/TextViewWithLoading.java | setBackgroundDrawable | the glass of an answer stays when a page gives it a plain background |
| B13 | TMessagesProj_AppStandalone/build.gradle | dependencies | the tests can look at the map itself; nothing of it goes into the app |
| B14 | TMessagesProj_AppStandalone/build.gradle | android | the folder of pictures that take the place of Telegram's with the same name |
| B15 | TMessagesProj_AppStandalone/build.gradle | afat | only the libraries for the processor of this build: with those of other processors beside them a phone looks for ours in the wrong folder |
| B16 | TMessagesProj_AppStandalone/build.gradle | after the comment on the digit of the version | the number of our build: BUILD in tools/patches/p171_start.py, the one place where a new release changes it |
| B16b | TMessagesProj_AppStandalone/build.gradle | the same place | 13.4.6-15, for Android 7421015: Telegram's number, then ours in three digits |
| B16c | TMessagesProj_AppStandalone/build.gradle | the same place | given to every output after Telegram's plugin has made its own number |
| B16d | TMessagesProj_AppStandalone/build.gradle | the same place | the same for a plugin that uses Android's older way |
| B17 | tgnet/ConnectionsManager.java | constructor, appVersion | the server hears the version of Telegram's own app, 13.4.6 (74219), as before; nothing about our build |
| B17b | tgnet/ConnectionsManager.java | init, version | the same number for the native part: a new build of ours is no new version for the server |
| B17c | ui/SessionsActivity.java | the session of this phone before the list is there | the same as the server says |
| B17d | ui/web/BotWebViewContainer.java | user agent | the same for pages of bots |
| B17e | ui/LoginActivity.java, ui/PassportActivity.java | letters to the support | the same in the letters |
| B18 | ui/LoginActivity.java | versionType, two letters | the last digit is the kind of app; that of our build says nothing about it |
| B18b | messenger/ApplicationLoader.java | the first line of the log | the same |
| B18c | messenger/AndroidUtilities.java, ui/SettingsActivity.java | the version at the bottom of the settings | v13.4.6-15 (7421): Telegram's number in the brackets, not a part of ours |
| B18d | messenger/AndroidUtilities.java, ui/SettingsActivity.java | the version at the bottom of the settings | the kind of app, as B18 |
| B19 | messenger/SharedConfig.java | versionBiggerOrEqual | "6-15" is no number: only Telegram's part is compared |
| M12 | messenger/HashtagSearchController.java | getSearchResult | our pages of bubbles have no results of a hashtag: taking a bubble off them is no fault |
| NT41 | messenger/NotificationsService.java | onStartCommand | it runs in front under a quiet notification; before Android 11 unseen with Android's permission |
| NT42 | tgnet/ConnectionsManager.java | onInternalPushReceived | the phone stays awake until the messages are here |
| NT43 | ui/LaunchActivity.java | onCreate | asks for Android's permission, as Telegram does when Android has forbidden it |
| NT44 | messenger/AppStartReceiver.java | onReceive, after a restart of the phone | plans the next look too: a restart has wiped the alarm |
| NT45a | ui/NotificationsSettingsActivity.java | onItemClick | the two switches for waiting are those of the first account, as everywhere |
| NT45b | ui/NotificationsSettingsActivity.java | onItemClick | the two switches for waiting are those of the first account, as everywhere |
| NT45c | ui/NotificationsSettingsActivity.java | onBindViewHolder | the two switches for waiting are those of the first account, as everywhere |
| NT45d | ui/NotificationsSettingsActivity.java | onBindViewHolder | the two switches for waiting are those of the first account, as everywhere |
| NT46 | messenger/PushListenerController.java | GooglePushListenerServiceProvider | Google's push cannot reach this package, so Google's services are never asked for it |
| RL1 | messenger/MessagesStorage.java | deleteDialog, after both places that empty messages_topics | the notes how far the topics of the chat were loaded go too, as in overwriteChannel: else the statistics of a topic (and the topic itself) take a few new messages for all of them |
| RL2 | messenger/ContactsController.java | reloadContactsStatuses, for each status of the answer | the online tracker and the special contacts hear of statuses that Telegram asks for by itself: it writes them straight into the users, without an update |
| RK1 | ui/ChannelAdminLogActivity.java | showOpenUrlAlert, start | our question about a suspicious link stands in the place of Telegram's, never both |
| RI1 | messenger/MessagesController.java | reloadMessages, loop over the numbers | the server is not asked again for a kept message |
| RI2 | messenger/MessagesController.java | reloadMessages, start of the answer | an empty message does not take the place of a stored one |
| RI3 | messenger/MessagesController.java | deleteMessages, the list for the server | a kept message is deleted on the phone only |
| RI4 | messenger/MessagesController.java | performLogout, first line, not for type 0 | what was kept of the account goes when he logs out himself, not when the server has ended the session |
| RI5 | messenger/TranslateController.java | pushToTranslate, twice | kept messages go in requests of their own, as texts |
| RI6 | messenger/TranslateController.java | pushRichMessageToTranslate | no request for a kept article |
| RI7 | messenger/MessageObject.java | canDeleteMessage | a kept message can always be deleted |
| RI8 | ui/Components/AlertsCreator.java | createDeleteMessagesAlert, authors | a member without rights gets the simple question for a kept message |
| RI9 | ui/Components/AlertsCreator.java | createDeleteMessagesAlert, four places | no "also delete for" and no "for everyone" when all are kept ones |
| RI10 | ui/ChatActivity.java | applyDraftMaybe | a draft does not bring back an answer to a kept message |
| RI11 | ui/ChatActivity.java | nekoGone, before fallbackFieldPanel | an open menu, an edit and an answer end when their message is deleted, the selection is counted again |
| RI12 | ui/ChatActivity.java | createMenu, three places | no read time, no reactions and no author line in the menu of a kept message; its edit date stays |
| RI13 | ui/ChatActivity.java | didLongPressToDoButton | a kept task list opens the ordinary menu |
| RI14 | ui/ChatActivity.java | didLongPressPollOption | the same for a kept poll |
| RI15 | ui/ChatActivity.java | didPressReaction | the server is not asked for the reactions of a kept message |
| RI16 | ui/ChatActivity.java | processSelectedOption, OPTION_DELETE | of an album that he may not delete only the kept part goes |
| RI17 | messenger/MessagesStorage.java, messenger/TopicsController.java, ui/ChatActivity.java | deleteSavedDialog; deleteTopic; performHistoryClear, direct messages | what he deletes as a whole takes its kept messages with it |
| RJ1 | messenger/SendMessagesHelper.java | sendMessage(SendMessageParams), after the parameters are set | a message that the app sends by itself is no answer: it marks nothing as read |
| RJ2 | ui/Components/ChatActivityEnterView.java | recordButton, finger lifted (2 lines) | with the question on, what is too short is thrown away and the camera or the microphone stops |
| RJ3 | ui/Components/ChatActivityEnterView.java | recordButton, tap on the locked circle | among planned messages the voice waits first; its Send asks for the date |
| RJ4 | ui/LaunchActivity.java | handleIntent, a person chosen for tg://call, startCall | the person chosen in the list is called without a second question |
| RJ5 | ui/ChatActivity.java | greeting sticker, click (2 places), after MH7 | asks like every other sticker |
| RJ6 | ui/ContentPreviewViewer.java | open, a GIF | its menu comes after the delay that was asked for |
| RJ7 | messenger/video/MediaCodecVideoConvertor.java | convertVideoInternal, choice of the filter | a round video cut from a gallery video gets the better filter too |
| RG1 | ui/Cells/HintDialogCell.java | drawChild, over the photo | status circle at the people above the search |
| RG2 | ui/Cells/UserCell.java | update, change of the status; drawChild, over the photo | status circle in contacts, members, exceptions |
| RG3 | ui/Cells/ManageChatUserCell.java, ui/PrivacyUsersActivity.java | drawChild and update; didReceivedNotification, change of a status | status circle in the lists of members, admins and blocked people |
| RG4 | ui/Cells/GroupCreateUserCell.java | drawChild and update | status circle where people are picked |
| RG5 | ui/Cells/ProfileSearchCell.java | onDraw, over the photo | status circle in the results of a search |
| RG6 | ui/PrivacyUsersActivity.java | field; createView: menu, clicks, holds; onBackPressed; onBindViewHolder | blocked people: filter, search, selecting several |
| RG7 | ui/PrivacyUsersActivity.java | showUnblockAlert | hide or show the name in the small menu of a blocked person |
| RG8 | ui/PrivacyUsersActivity.java | updateRows; onBindViewHolder, header | only the rows that fit filter and search, and their number |
| RG9 | ui/NotificationsCustomSettingsActivity.java | field, nekoDelete; createView: clicks, holds; onBackPressed; onBindViewHolder | selecting several exceptions and deleting them |
| RG10 | ui/Adapters/ContactsAdapter.java, ui/ContactsActivity.java | places of the first section; onItemClick | rows above the contacts: contact changes, special contacts, contact tracker; new secret chat on "New message" |
| RG11 | ui/ProfileActivity.java | fields; member rows in updateRowsIds, clicks, changes of a member, loading of more, onBindViewHolder, getItemViewType, fillPositions | filter over the members of a group in its profile |
| RG12 | ui/Components/SharedMediaLayout.java | checkLoadMoreScroll, members tab | loads the next members although a filter shows few |
| RG13 | ui/ChatRightsEditActivity.java, ui/ChatUsersActivity.java | row "Stickers & GIFs": click, onBindViewHolder, getSendMediaSelectedCount, allDefaultMediaBanned | four boxes: stickers, GIFs, games, inline bots |
| RG14 | messenger/ChatObject.java | getAllowedSendString; isBannableAction; getBannedRight | GIFs, games and inline bots count on their own |
| RG15 | ui/PrivacyControlActivity.java | createView, click on "always" and "never" | people of a rule from the contacts or from the private chats |
| RG16 | ui/Cells/UserCell.java | constructor, setException, update | mark of a mutual contact at the end of the row, also among exceptions |
| RG17 | ui/ProfileActivity.java, ui/ChatUsersActivity.java | onMemberClick; createMenuForParticipant | the rights of an admin whom I may not change can be read |
| RG18 | ui/Adapters/MentionsAdapter.java, ui/ChatActivity.java | isLongClickEnabled; createView, list of mentions | a hold on a person after @ asks for the name to show |
| RG19 | ui/ProfileActivity.java | createActionBarMenu, before and after PM1 | "Profile picture" in the menu while the picture is open |
| RG20 | ui/PhotoViewer.java | onItemClick; setParentActivity, after "Set as" | device picture in the menu of the viewer |
| RG21 | ui/Components/EmojiView.java | field; setStickersBanned, end; onOpen; canScrollToTab; showStickerBanHint | the GIF tab is locked where only GIFs are forbidden |
| RG22 | ui/NotificationsCustomSettingsActivity.java | deleteException, twice | found by the person: the list may be a new one since they were chosen |
| RG23 | ui/ChatUsersActivity.java | ListAdapter.onCreateViewHolder, three dots of a member | while selecting they tick the row |
| RC1 | ui/PhotoViewer.java, messenger/MessageObject.java | setParentActivity, onItemClick: show all, show in chat, reply, delete; showShareAlert, copied link; getMessageObjectForBlock | the viewer opened from a list of many chats works on the real message in its chat, also with a picture of a link |
| RC2 | ui/PhotoViewer.java | setParentActivity, onItemClick: start of delete | Delete of the viewer is the deletion of the page behind it |
| RC3 | ui/Components/AudioPlayerAlert.java, FragmentContextView.java, TranscribeButton.java, messenger/MessagesController.java | onSubItemClick, saveToProfile, showOptions; checkCreateView, tap on the bar; transcribePressed; markMessageContentAsRead | player, voice to text and "heard" from a list of many chats mean the real message |
| RC4 | messenger/SendMessagesHelper.java | sendMessage (forwarding), editMessage (new answer of a poll), sendVote, toggleTodo, sendReaction, sendCallback, isSendingCallback | forwarding, voting, reactions and the buttons of a bot from a list of many chats mean the real message |
| RC5 | ui/Components/SearchViewPager.java | showActionMode, after gotoItem | the download queue is an icon in the selection bar of the search |
| RC6 | ui/Components/SearchViewPager.java | onActionBarItemClick start | Select between in the downloads of the search |
| RC7 | ui/Components/SharedMediaLayout.java | constructor, before gotoItem | details of one selected message |
| RC8 | ui/Components/SharedMediaLayout.java | createScrollingTextTabStrip, showOptions | a held tab opens the file manager of this chat; where Telegram has a menu for the tab it is its last entry, "Open" |
| RC9 | ui/Components/AudioPlayerAlert.java | showMenuOptions, last rows | favorite, to Saved Messages, the two switches of the music player |
| RC10 | ui/Components/AudioPlayerAlert.java | showOptions, own playlist, last rows | the same |
| RC11 | ui/Stars/StarsController.java, ui/Components/ReactedUsersListView.java, PollVotesAlert.java, Premium/boosts/BoostRepository.java, ui/PaymentFormActivity.java, messenger/MessagesController.java, SendMessagesHelper.java | MessageId.from, openPaymentForm; load; constructor, onScrolled; the three requests of an invoice; polls on the screen; deletePollOption, addPollOption, toggleTodo | the next steps of reactions, votes, payments and prizes from a list of many chats mean the real message |
| RC12 | ui/Cells/ChatMessageCell.java, ChatMessagePoll.java, ui/ChatActivity.java | field; checkPollButtonMotionEvent; onBindViewHolder | nobody votes or ticks in the preview of a special forward |
| RC13 | ui/CacheControlActivity.java | countDirJava, cleanDirJava | half a file and the list of its missing parts stay or go together |
| RD1 | ui/DialogsActivity.java, ui/Adapters/DialogsAdapter.java, ui/Cells/DialogCell.java | everywhere a tab asks for the folder that is open: onMove, showChatPreview, isDialogsTypeUnreadOnly, getPageFilter, isDialogPinned, performSelectedDialogsAction; the fixed rows, moveDialogs, getCurrentFilter; the pin and the folder tags of a row | a tab above the archive uses the pinned chats of the archive, not the folder that is open in the main list |
| RD2 | ui/Adapters/DialogsAdapter.java | moveDialogs, after the swap | a dragged pinned chat also moves in the list that a tab of the archive or a category was made from |
| RD3 | ui/DialogsActivity.java, ui/FilteredSearchView.java | onItemLongClick; the hold on a found message | what a hold on a picture does: preview, or select if there is none; also in the results of a search |
| RD4 | ui/TopicsFragment.java | createView, three dots, after "View as messages"; updateTopicsList | the order of topics of this group |
| RD5 | messenger/MessagesStorage.java, messenger/MessagesController.java, ui/FilterCreateActivity.java | checkLoadedRemoteFilters; processLoadedDialogFilters, after loadRemoteFilters, and removeFilter; saveFilterToServer, before the request | the icon of a cloud folder is kept and goes back to the server with every change |
| RD6 | ui/FilterCreateActivity.java, ui/FiltersSetupActivity.java | field, save, checkDoneButton, the name of the folder; end of the row of a folder | the icon of a folder is chosen and shown; in its row also the eye that hides the tab |
| RD7 | messenger/TranslateController.java | isSummarizable, before AI3 | the switch "Summary" of the buttons beside a message |
| RD8 | ui/DialogsActivity.java | onResume, after C4 | hint at the three dots |
| RD9 | ui/MainTabsActivity.java | onResume | hint at the tab Chats: hold it for Quick Links |
| RD10 | ui/ChatActivity.java | didPressUserAvatar, after openProfile | hint in the opened profile: the picture in the chat can be held |
| RD11 | ui/ContactsActivity.java | onResume | hints for contacts: mark of mutual contacts, hold for more |
| RF1 | messenger/MessagesController.java | processLoadedDialogs; processDialogsUpdate, twice: the check for groups the user is not in | a basic group that was left with return stays in the list, every other one is dropped as before |
| RF2 | ui/ChatActivity.java | updateBottomOverlay, text for a group the user is not in | "Return to group" instead of "Delete this group" |
| RF3 | ui/ChatActivity.java | createView, after the search icon | the second button of the header (own menu or proxy) also in a secret chat, which has no search |
| RF4 | messenger/MessagesStorage.java | deleteUserChatHistory, whose messages | also "everybody but the user", for Clear messages history |
| RF5 | messenger/SendMessagesHelper.java | sendMessage(SendMessageParams), first line | nothing new goes into a chat that is blocked for writing, wherever it is sent from |
| RF6 | messenger/NotificationsController.java | hasMessagesToReply; reply action of a notification | no answer from the notification into such a chat; the messages of locked and hidden chats are none for the reply window |
| RF7 | ui/PopupNotificationActivity.java | updateInterfaceForCurrentMessage, after setDialogId | no text field in the popup window for such a chat |
| RF8 | messenger/ApplicationLoader.java | postInitApplication, before initPushServices | what is remembered for single chats is read before the first message comes |
| RF9 | ui/Cells/HintDialogCell.java | nameTextView, counterView | the bars of recent chats set two lines and the color of the number |
| RF10 | ui/GroupCallActivity.java | field; constructor: after noiseItem, and where the choice of who may speak hides the other entries; updateItems, after the text of noiseItem | voice changer in the menu of a group call, below the noise suppression |
| RF11 | ui/VoIPFragment.java | field; createView, after speakerPhoneIcon; setInsets | voice changer on the screen of a private call |
| RF12 | ui/Components/Paint/Brush.java, Shape.java, Painting.java, ShaderSet.java, ShapeInput.java | SHAPES_LIST; getType; commitShapeInternal, uniform "type"; shader "shape"; start and process, before the shape is drawn | line, curve and oval among the shapes |
| RF13 | ui/Components/ChatAttachAlertPhotoLayout.java | PhotoAttachAdapter: number, kind and place of the cells; onItemClick; every place that counts from the grid to the photo | the cell "Select color" behind the camera |
| RF14 | ui/PhotoViewer.java, ui/ChatActivity.java, ui/Components/ChatActivityEnterView.java, messenger/MediaController.java, messenger/SendMessagesHelper.java | setParentActivity, before cropItem, and setIsAboutToSwitchToIndex; didPressedButton, sendPhotosGroup, sendMedia; the photo of the keyboard; PhotoEntry with copyFrom and reset; SendingMediaInfo, prepareSendingMedia | a photo goes out as a sticker: button in the photo editor, mark on the photo, small WebP right before sending |
| RF15 | messenger/voip/CallAudioDevice.java | getMode, name of the module | every call records with the Java module, the only one that has the voice changer; the server may ask for the other one |
| RE1 | ui/Cells/ChatMessageCell.java | setMessageContent, a chat that forbids forwarding | our buttons beside the bubble are there too |
| RE2 | ui/Cells/ChatMessageCell.java | end of setMessageContent, before the return | the caption is measured: choose the buttons again |
| RE3 | ui/Cells/ChatMessageCell.java | ChatMessageCellDelegate.didPressUrl, default | the words at the end of a cut text in lists that are no chat |
| RE4 | ui/ChannelAdminLogActivity.java | didPressUrl, first line | the same in the log of admins |
| RE5 | ui/ChatActivity.java | scrollToMessageId, the message is loaded | a jump with a mark opens a cut text |
| RE6 | ui/ChatActivity.java | didReceivedNotification_messagesDidLoad, the message of a jump is loaded | the same when they had to be loaded first |
| RE7 | ui/ChatActivity.java | didReceivedNotification_messagesDidLoad, the message to start at is found | the same when the chat is opened at a message |
| RE8 | ui/Cells/ChatMessageCell.java | measureTime, views | views as a whole number or shortly |
| RE9 | ui/Cells/ChatMessageCell.java | setMessageContent, useFullWidth | the whole width for wide media only with the switch |
| RE10 | ui/Cells/ChatMessageCell.java | getMessageSize | the same |
| RE11 | ui/ContentPreviewViewer.java | menu of a held sticker, before "send" | "Save to downloads" |
| RE12 | ui/ContentPreviewViewer.java | its click | asks for the kind of file |
| RE13 | ui/ContentPreviewViewer.java | menu of a held emoji, before "copy" | "Save to downloads" |
| RE14 | ui/ContentPreviewViewer.java | its click | saves it as it is |
| RE15 | ui/Components/StickersAlert.java | menu, after "Copy link" | save a whole set as files or GIFs |
| RE16 | ui/Components/StickersAlert.java | checkOptions, first line | GIFs only when something moves |
| RE17 | ui/Components/StickersAlert.java | onSubItemClick, first line | their clicks |
| RE18 | ui/Components/EmojiPacksAlert.java | menu, after "Copy link" | save a whole set as files or GIFs |
| RE19 | ui/Components/EmojiPacksAlert.java | click on the three dots | GIFs only when something moves |
| RE20 | ui/Components/EmojiPacksAlert.java | onSubItemClick, the set is known | their clicks |
| RE21 | ui/Components/SharedMediaLayout.java | after deleteItem | "Delete" of the selection can be held |
| RE23 | ui/ActionBar/AlertDialog.java | Builder, method nekoAdd | one more view in a question of Telegram, and something before its yes |
| RE24 | ui/Components/AlertsCreator.java | createDeleteMessagesAlert, before create() | ticks: with the file, only the file |
| RE25 | ui/Components/AlertsCreator.java | createClearOrDeleteDialogAlert, before create() | tick: the files of this chat too |
| RE26 | ui/Components/AlertsCreator.java | createClearDaysDialogAlert, after its yes | the same when everything is cleared |
| RE27 | messenger/MessagesController.java | deleteDialog, before onlyHistory == 2 | the chat goes now: its files too, when that was said |
| RE28 | ui/PhotoViewer.java | delete question, before create() | ticks: with the file, only the file |
| RE29 | ui/Components/DeleteMessagesBottomSheet.java | field | the row about the file |
| RE30 | ui/Components/DeleteMessagesBottomSheet.java | fillItems, after the last action | adds it |
| RE31 | ui/Components/DeleteMessagesBottomSheet.java | onClick, first line | its click |
| RE32 | ui/Components/DeleteMessagesBottomSheet.java | performDelete, first line | takes the files away |
| RE33 | ui/ChatActivity.java | fillActionModeMenu, after order = 6 | "Translate" first for a marked text, not in a secret chat |
| RE34 | ui/Components/EditTextCaption.java | translateSelected, the text is known | our translator replaces only what was marked |
| RE35 | messenger/TranslateController.java | isFeatureAvailable() | whole chats also without Premium |
| RE36 | messenger/TranslateController.java | isFeatureAvailable(dialogId) | the same for one chat |
| RE37 | messenger/TranslateController.java | pushToTranslate, error | the server refuses: the bar goes, a note says why |
| RE38 | messenger/TranslateController.java | pushPollToTranslate, error | the same for polls |
| RE39 | messenger/TranslateController.java | pushRichMessageToTranslate, error | the same for articles |
| RE40 | ui/ChatActivity.java | click on the bar "Translate" | translates instead of the Premium page |
| RE41 | ui/ChatActivity.java | updateTopPanel, whether the bar is shown | also without Premium |
| RE42 | ui/Components/TranslateButton.java | click on its icon | the menu instead of closing the bar |
| RE43 | ui/Components/TranslateButton.java | menu, "do not translate" | also without Premium |
| RE44 | ui/Components/TranslateButton.java | its icon | the icon of the menu |
| RE45 | ui/LanguageSelectActivity.java | "Translate Entire Chats", click | no Premium page |
| RE46 | ui/LanguageSelectActivity.java | "Translate Entire Chats", icon | no lock |
| RE47 | ui/ChatActivity.java | openForwardingPreview is public | our preview opens it |
| RE48 | ui/ChatActivity.java | openForwardingPreview, nothing is attached | our tab needs nothing attached |
| RE49 | ui/Components/MessagePreviewView.java | constructor, before the pager gets its pages | the tab with the message that is typed |
| RE50 | ui/Components/MessagePreviewView.java | Page constructor, before the overlay for marking text | its message and the ways to send it |
| RE51 | ui/Components/MessagePreviewView.java | updateSubtitle | its title |
| RE52 | ui/Components/ChatActivityEnterView.java | onSendLongClick, after GI7 | "Message preview" in the menu of the send button |
| RE53 | ui/Components/ChatActivityEnterView.java | before sendMessageInternal, method nekoSend | sends from the preview |
| RE54 | ui/Cells/ChatMessageCell.java | drawTimeInternal, first line | no time on stickers |
| RE55 | ui/ChatActivity.java | didPressImage, a file, before canPreviewDocument | a tap on a font shows how it looks |
| RE56 | ui/Components/EmojiView.java | updateStickerTabs, tab of the favourites | hold: clear them or bring them into an order |
| RE57 | ui/Components/EmojiView.java | updateStickerTabs, tab of the recent ones | hold: clear them |
| RE58 | ui/Components/EmojiView.java | constructor, typeTabs | hold on the tab of the GIFs: clear them |
| RE59 | messenger/MediaDataController.java | getRecentStickers | as many recent stickers as he wants, not always 20 |
| RH1 | ui/Cells/EditEmojiTextCell.java | the watcher of the text and keepsLines | a field with several lines keeps its line breaks: auto answer and draft texts |
| RH2 | ui/DialogsActivity.java, ui/ChatActivity.java, ui/TopicsFragment.java | createView, first in the panels above the list | the strip "Account is turned off.", a tap turns it on |
| RH3 | ui/LaunchActivity.java, ui/Components/ChatAvatarContainer.java | the connection state is told | "no network" is looked at again, because turning an account off or on does not change that state |
| RH4 | ui/LaunchActivity.java, ui/Components/ChatAvatarContainer.java | the title for "no network" | says "Turned off" while the account is |
| RH5 | ui/MainTabsActivity.java | openAccountSelector, makeOptions | the popup can turn to the menu of an account |
| RH6 | ui/MainTabsActivity.java | openAccountSelector, "Add account" | while the hidden accounts are shown: their title and "Hide" instead |
| RH7 | ui/MainTabsActivity.java, ui/SettingsActivity.java, ui/DialogsActivity.java | rows of accounts | a small mark at the picture: turned off, resting, paused, hidden, first, always active |
| RH8 | ui/DialogsActivity.java | accountView, the accounts on the page "Share to" | the display name of the account |
| RH11 | ui/UserInfoActivity.java | fillItems before "Log out", onClick, updateItems | "Manage accounts" on the page of the own profile; the list changes with the accounts |
| RH12 | ui/UserInfoActivity.java, ui/SettingsActivity.java | onLongClick | a hold on an account opens its menu |
| RH13 | ui/Components/Paint/ColorPickerBottomSheet.java | withoutAlpha | a colour that must not be transparent is chosen without that bar |
| RH14 | messenger/MessagesController.java, ui/Adapters/ContactsAdapter.java, ui/ChatActivity.java, ui/MainTabsActivity.java, ui/NewsLinks.java, ui/ProfileActivity.java | the tab "Calls", the row and the menu "Recent calls", the menus of a phone number and of a call message, a new voice chat | no calls |
| RH15 | ui/DialogsActivity.java | the hold on the main menu button | the fifth way into the hidden section |
| RH16 | ui/ChatActivity.java, ui/ContentPreviewViewer.java, ui/DialogsActivity.java, ui/PhotoAlbumPickerActivity.java, ui/PhotoPickerActivity.java, ui/PhotoViewer.java, ui/Components/AIEditorAlert.java, ui/Components/ChatActivityEnterView.java, ui/Components/ChatAttachAlert.java, ui/Components/ShareAlert.java, ui/Components/Premium/LimitReachedBottomSheet.java, ui/iv/ChatAttachAlertRichLayout.java, ui/iv/RichEditor.java | the menus of the send button, and what sends without a sound by itself | while everything goes silently the entry is "Send with sound", for this one message; the bell of the chat stays as it was; the two photo pickers really send without a sound |
| RH17 | ui/Components/ChatActivityEnterView.java, ui/Gifts/GiftMessageBottomSheet.java | SendButton.onDraw | a small bell with a line on the send button while everything goes silently; not on the button of a gift |
| RH18 | messenger/NotificationsController.java | showOrUpdateNotification, before Android 8 | the vibration of the hidden section |
| RH20 | ui/Components/PasscodeView.java | passwordFrameLayout | our code screen puts "Forgot passcode?" at the field |
| RH21 | ui/Cells/ThemesHorizontalListCell.java, ui/DefaultThemesPreviewCell.java, ui/ThemePreviewActivity.java | a theme is chosen | says that the open account has a theme of its own, and leaves it on |
| RH22 | ui/LogoutActivity.java | both questions before a logout | what this app forgets of the account |
| RH23 | messenger/MessagesController.java | deleteDialog, before the requests | the chat of a bot goes on this phone only: a bot cannot delete it at Telegram |
| RH24 | ui/PasscodeActivity.java | auto-lock, the click and the row | Telegram's own passcode can lock at once |
| RH25 | ui/SettingsActivity.java | fillItems, the row "Account" | for a bot: "Bot account operations" |
| RA1 | ui/LaunchActivity.java | handleIntent, after PR7 | invitations of other apps: asked about, blocked or let through |
| RA2 | ui/Components/JoinGroupAlert.java | constructor, before the buttons | names the other app that opened this invitation |
| RA3 | ui/ChatActivity.java | rows of the message menu | what a hold on Copy, Delete and Save does |
| RA4 | messenger/MessageObject.java | canForwardMessage | view-once media that is kept on this phone |
| RA5 | ui/ChatActivity.java | fillMessageMenu, condition of Forward | the same |
| RA6 | ui/Components/FilterTabsView.java | onMeasure, bar without the All tab | width of the tabs in the forward sheet and with "Hide All chats" |
| RA7 | ui/Components/ShareAlert.java | ShareDialogsAdapter.getItemCount | a tab without chats has a row for the note |
| RA8 | ui/Components/ShareAlert.java | ShareDialogsAdapter.onCreateViewHolder | that note, and the row for a story in a list |
| RA9 | ui/Components/ShareAlert.java | ShareDialogsAdapter.getItemViewType | the same |
| RA10 | ui/Components/ShareAlert.java | sendInternal, before onSend | tells it when files are loaded first |
| RA11 | ui/ChatActivity.java, ui/PhotoViewer.java | didPressSideButton, showShareAlert | our forward sheet instead of the official one |
| RA12 | ui/PhotoViewer.java | gallery_menu_send | one message goes through our sheet too |
| RA13 | ui/Cells/ChatMessageCell.java | before checkQuickShareMotionEvent, drawSideButton, getSideButtonStartY | our share button held: the official quick choice of chats |
| RA14 | ui/Components/quickforward/QuickShareSelectorOverlayLayout.java | fetchDialogs | no hidden and no read-only chats in it |
| RA15 | ui/PhotoViewer.java | setParentActivity, after gallery_menu_share | Forward with quote and Special forward |
| RA16 | ui/PhotoViewer.java | onItemClick | their clicks |
| RA17 | messenger/AndroidUtilities.java | openDocument, openForView | a tap on a list of proxies asks to add them |
| RA18 | ui/ChatActivity.java | didLongPressLink, before the options are set | Copy link text and its translation |
| RA19 | ui/ChatActivity.java | didLongPressBotButton | the menu of a held button with an address |
| RA20 | ui/DialogsActivity.java | createView, before fragmentSearchField | category button where a chat is chosen |
| RA21 | ui/Components/ChatAttachAlertDocumentLayout.java | the row, its tap and tick, the count, sending | Web file: a file by its web address |
| RA22 | ui/ChatActivity.java | onMeasure, right margin of the title | room for the proxy button |
| RU1 | ui/Stories/PeerStoriesView.java | setDialogId, the field for an answer | none while writing to this chat is blocked |
| RU2 | ui/Stories/PeerStoriesView.java | updatePosition, the field for an answer | the same when the story changes |
| RU3 | ui/Stories/PeerStoriesView.java | updatePosition, before createReplyDisabledView | the line that says so |
| RB1 | ui/Components/SuggestBirthdayActionLayout.java | set, start and the three numbers (4) | the card in a chat that suggests a birthday says it in the same calendar |
| RB2 | ui/Components/SuggestBirthdayActionLayout.java | getMonthName | and on the card |
| RB3 | messenger/LocaleController.java | createFormatter, return | every date of the app in the chosen calendar |
| RB4 | ui/Components/AlertsCreator.java | createBirthdayPickerDialog, check (3) | so many days has the wheel; without a year the longest month |
| RB5 | messenger/FileUploadOperation.java | startUploadRequest, uploadConnectionsCount | faster upload: as many connections as with Premium |
| RB6 | messenger/MediaController.java | startRecording: choice of the recorder; before startRecord (2) | quality of voice messages |
| RB7 | ui/DataSettingsActivity.java | updateRows; the two texts (3) | streaming of MKV files and of all videos is there for everybody |
| RB8 | ui/Stories/PeerStoriesView.java | checkSendView, start | stories that are looked at save themselves |
| RB9 | ui/LoginActivity.java | LoginActivitySmsView constructor, after the code field | tip where the code comes, and "Open Telegram" |
| RB10 | ui/ActionBar/ActionBarLayout.java | setInnerTranslationX; drawChild (corners, shade); newBackTransitions; animateBackEndAnimation (5) | page transition of Telegram X |
| RB11 | ui/ProfileActivity.java | setAvatarAnimationProgress, after the list; onCustomTransitionAnimation, duration (2) | the same transition for the profile |
| RB12 | ui/Stars/StarGiftSheet.java | createMoveToMyGiftsView, own number | the own number stays hidden there too |
| RB13 | ui/DialogsActivity.java | needRemoveHint | "Clear All" removes all people that are suggested in the search |
| RB14 | ui/ThemeActivity.java | createNewTheme | page with the theme to start from and own colors, instead of the dialog |
| RB15 | ui/ThemeActivity.java | field, updateRows (2), click, bind (2), getItemViewType (7) | row for the background of the chat list |
| RB16 | ui/WallpapersListActivity.java | updateRows (2), bind (3), click, marks of the chosen one (6) | the same page chooses the background of the chat list |
| RB17 | ui/DialogsActivity.java | ContentView: field; dispatchDraw before the header (2) | draws the background of the chat list |
| RB18 | ui/MainTabsActivity.java | getEstBackgroundColor | the same for the tabs at the bottom |
| RB19 | ui/Cells/ThemePreviewMessagesCell.java | onDraw, over the background | the effect in the preview |
| RB20 | ui/ThemeActivity.java | createView (menu), onItemClick (2) | "Import theme": a theme from a file of the phone |
| RO1 | ui/Components/ShareAlert.java, messenger/SendMessagesHelper.java | sendInternal, the comment; prepareSendingPhoto, prepareSendingMedia | how often it comes again, for a picture alone and for pictures as files too |
| RO2 | ui/Components/ShareAlert.java | constructor, didReceivedNotification, fetchDialogs | our sheet hears of loaded chats as long as it is open and loads on; a chat that it has added is not added a second time |
| RO3 | ui/Components/ShareAlert.java | hasPoll, hasInvoice, selectDialog | our sheet knows which polls and invoices a chat refuses |
| RO4 | ui/PhotoViewer.java, ui/Components/AudioPlayerAlert.java, ui/WallpapersListActivity.java, ui/Components/Premium/boosts/adapters/GiftInfoAdapter.java, ui/Components/Premium/boosts/PremiumPreviewGiftLinkBottomSheet.java, ui/bots/BotShareSheet.java | forward, share, the answer of the list of chats | without a sound, planned and repeated is sent as chosen, not at once; the comment to a gift link goes along |
| RO5 | ui/DialogsActivity.java | updateSelectedCount | a text that another app gives stays in the field when a chat is chosen |
| RO6 | ui/LaunchActivity.java, ui/DialogsActivity.java | didSelectDialogs (3 places), hasSharedTextOrLink made public | what stands in the field goes along with things of another app: not when it was taken out, to every chosen chat, as its own message when it is too long for a picture |
| RO7 | ui/LaunchActivity.java | didSelectDialogs (2 places) | things of another app that are planned: without a sound and again as chosen, files too |
| RO8 | ui/DialogsActivity.java | onItemClick, a community | what another app gives goes along into the list of its chats |
| RO9 | ui/DialogsActivity.java | onBackPressed, the arrow of the action bar | Back from the list of a community leads to the list before it, not out of both |
| RO10 | ui/Components/ShareAlert.java | collapseTopics, invalidateTopicsAnimation, the first row of the topics | the topics of a group can be left when its row is gone or was found by the search; our switches and tabs fade, the topics begin below our higher header |
| RO11 | ui/ProfileActivity.java | didSelectDialogs | a contact shared from its profile goes to every chosen chat, not only to the first |
| HF1 | ui/DialogsActivity.java | createView, the photo of the account on the page "Share to" | only when several accounts are shown |
| HF2 | ui/DialogsActivity.java | openAccountSelector, before the menu | the menu behind it has the accounts that are shown, in the order of the user |
| HF3 | ui/Components/AlertsCreator.java | createAccountSelectDialog | asks for an account only when several are shown |
| HF4 | ui/LaunchActivity.java | runLinkRequest, a link for a login | the same |
| HF5 | ui/ExternalActionActivity.java | onCreate, onNewIntent before handleIntent; handleIntent | the window that Android or another app opens starts with an account that is not hidden, and asks for one only when several are shown |
| HF6 | ui/NotificationsSettingsActivity.java | onFragmentCreate | "Show notifications from" only when several accounts are shown |
| HF7 | ui/OAuthSheet.java | handle, after the accounts are sorted | the login on a page offers only the accounts that are shown |
| HF8 | messenger/NotificationsController.java | showOrUpdateNotification, the text of the summary | the own name only beside another account that is not hidden, never the name of a hidden one |
| HF9 | messenger/voip/VoIPService.java | showIncomingNotification, before Android 12 | the same for a call that rings |
| HF10 | messenger/NotificationsController.java | showTonConnectNotification | no request of a wallet from a silent hidden account; with notifications on it uses the channel of a visible one |
| HF11 | messenger/NotificationsController.java | cleanup, its second half is nekoForgetChannels now | a hidden account has no groups with its name and no channels with names of chats in the settings of Android |
| HF12 | messenger/NotificationsController.java | hasMessagesToReply | no window to answer from the notification for messages of locked and hidden chats and accounts |
| HF13 | messenger/NotificationsController.java | forceShowPopupForReply | nor do they stand in it |
| HF14 | messenger/LocationController.java | stopService, getLocationsCount | the live location of a hidden account goes on, but the app counts it only while that account is in use |
| HF15 | ui/LaunchActivity.java | handleIntent, showLocations | the notification opens no empty list |
| HF16 | messenger/ContactsController.java | checkAppAccount, the comparison with the users | the account in the list of Android goes away while it is hidden |
| HF17 | messenger/ContactsController.java | checkAppAccount, deleteAllContacts, addAccountExplicitly | nor is it made again |
| HF18 | ui/NotificationPermissionDialog.java | updateCounter | the number of unread chats without hidden accounts |
| HF19 | messenger/TelegramMediaSession.java, messenger/car/HomeScreen.java | constructor, the change of the account | a car, a watch or another player sees an account that is not hidden |
| HF20 | ui/PopupNotificationActivity.java | handleIntent, didReceivedNotification | what was locked or hidden while it waited is not in the window over the lock screen |
| HF21 | messenger/NotificationsController.java | showExtraNotifications, the own person of the chat | an answer typed into the notification of a hidden account stands there without its photo |
| HF22 | ui/LoginActivity.java | nekoRefuses; PhoneView.onNextPressed, the number of an account that is here already | for a hidden account, while the section is closed and it is not in use, the page says "Too many attempts" instead of "already logged in"; nothing is sent in both cases |
| HF23 | ui/LaunchActivity.java | handleIntent, tg://openmessage with account_user_id | a link that names a hidden account finds none while the section is closed, as if it were not on this phone |
| HF24 | ui/LoginActivity.java | PhoneView.requestPasskey, the account that is here already | the same after a passkey |
| HF25 | messenger/voip/VoIPService.java | getUser, getChat | the pages and bars of a call have the neutral name of a hidden chat, and the name of the app for a silent hidden account while another one is in use; no photo and no number |
| HF26 | messenger/voip/VoIPService.java | getTitle, startRinging, getRoundAvatarBitmap | so do Android's notifications of a call, where a silent hidden account never has a name |
| HF27 | messenger/voip/VoIPPreNotificationService.java | State.getUser, makeNotification | the same while the call only rings |
| HF28 | messenger/voip/VoIPGroupNotification.java | State.getUser, showNotification | the same for an invitation into a group call; the names of all who take part stand in it only when the account has no hidden chats |
| HF29 | ui/VoIPFragment.java | ConferenceParticipantsView.set | the page of that invitation has the neutral names too |
| HF30 | ui/Components/FragmentContextView.java | updateAvatars, updateCallTitle | the bar of a voice chat shows no photos, no names and no title that tell of something hidden |
| HF31 | ui/Components/GroupCallPip.java, ui/Components/GroupCallPipAlertView.java | updateAvatars; onAttachedToWindow | nor do its round button and the window behind it |
| HF32 | ui/Components/voip/VoIPHelper.java | initiateCall, the names of a running group call | nor does the question that ends it for a new one |
| HF33 | ui/Components/voip/GroupCallPipContent.java | showPeer | nor does its small window |
| HF34 | ui/GroupCallActivity.java | create | the page of a voice chat or a live stream of a locked or hidden chat asks for the code first, and opens after it by itself |
| HF35 | messenger/SaveToGallerySettingsHelper.java | needSave | nothing of locked and hidden chats and of hidden accounts goes into the gallery of the phone by itself |
| HF36 | ui/Components/PasscodeView.java | onWrongCode, onRightCode, called where the tries were counted | each code of ours counts its own wrong tries; those of the app passcode are counted as before |
| HF37 | messenger/NotificationsController.java | createNotificationShortcut | the shortcut says whose it is: once that account is hidden Android forgets who wrote to it (its page of conversations, a tile on the home screen) |
| HF38 | messenger/ChatsWidgetService.java, messenger/ContactsWidgetService.java | getViewAt, the row to edit the widget | a tap on the empty widget of a hidden account opens the page in the account in use, so it asks for no code |
| HE1 | ui/GroupCreateActivity.java | select, checkDiscard, onDonePressed (exceptions of privacy) | hidden people among the exceptions are not shown and stay chosen |
| HE2 | ui/ChatPullingDownDrawable.java | getNextUnreadDialog | pulling up at the end of a channel never offers a hidden one |
| HE3 | ui/Stories/recorder/StoryPrivacyBottomSheet.java | nekoUnseen, updateSectionCell | "Deselect all" takes out only those that the page shows |
| HE4 | ui/CacheChatsExceptionsFragment.java, ui/SaveToGallerySettingsActivity.java | "Delete all exceptions" | the exceptions of hidden chats stay |
| HE5 | ui/CallLogActivity.java | a new call, activeGroupCallsUpdated, fillItems, showDeleteAlert, getCalls (2 places) | "Delete all calls" keeps the calls with hidden people, the menu goes when no call is shown, a selection of such a call ends, and the page loads on behind them |
| HE6 | ui/DialogsActivity.java, ui/ContactsActivity.java | didReceivedNotification, nekoLeave | a search and a selection end when the hidden section closes and when a chat is hidden |
| HE7 | messenger/MessagesController.java | putChat, putEncryptedChat | a secret chat is hidden with its person, the direct messages of a channel with the channel |
| HE8 | messenger/MessagesStorage.java | putWidgetDialogs | locked and hidden chats of a widget stay in it when its editor saves |
| HE9 | ui/DialogsActivity.java | getDialogsArray, a chat for a bot (2 places) | hidden people and groups without a loaded chat are not listed |
| HE10 | ui/Cells/DialogCell.java | onPopulateAccessibilityEvent (4 places) | TalkBack says of a locked chat what its row shows, neither the sender nor the message |
| HE11 | ui/bots/BotBiometrySettings.java, ui/PrivacySettingsActivity.java, ui/Cells/SessionCell.java, ui/SessionsActivity.java | the bots with biometry (2 places), a web session (its row, 3 places, and the question before it is ended) | no hidden bot is named in the settings |
| HE12 | ui/ChatEditActivity.java | updateFields, linkedCell | the page of a channel does not name its hidden discussion group, nor the other way round |
| HE13 | ui/NewsActivity.java | newsSettingsUpdated | the search in News drops the posts of channels that are hidden now |
| HE14 | ui/Components/ChatActivityEnterView.java, ui/Components/SenderSelectPopup.java, ui/Components/JoinCallAlert.java, ui/Components/CreateGroupCallBottomSheet.java, ui/GroupCallActivity.java, ui/Stories/recorder/StoryPrivacyBottomSheet.java, ui/Stars/StarsReactionsSheet.java, ui/Stories/LiveCommentsView.java, ui/Cells/ChatMessageCell.java, ui/Stars/BotStarsController.java, ui/Components/Premium/LimitReachedBottomSheet.java, ui/ChatEditTypeActivity.java, ui/ChannelCreateActivity.java, ui/TooManyCommunitiesActivity.java, ui/UserInfoActivity.java, ui/ProfileActivity.java | the lists of own channels to write, join a call, post, pay and react as, and of those to leave or to show on the profile; the row, avatar or name of the chosen one | while the section is closed no hidden channel is offered; one that was chosen before stays, with a neutral name and no photo |
| HE15 | ui/Stars/StarsIntroActivity.java, ui/Stars/StarsController.java, ui/Stars/BotStarsController.java, ui/ChannelMonetizationLayout.java, ui/DialogsActivity.java | subscriptions, StarsTransactionsLayout.Page.fillItems and botStarsTransactionsLoaded, hasTransactions (2 classes), the payments of a channel, the hint about too few stars (2 places) | payments and subscriptions with hidden chats are not listed |
| HE16 | ui/Stories/SelfStoryViewsPage.java, ui/Stories/PeerStoriesView.java | the rows and their number, loading in advance, told-again stories (2 places), the small avatars | hidden people are not among the viewers of an own story |
| HE17 | ui/Components/SharedMediaLayout.java, ui/Adapters/MessagesSearchAdapter.java, messenger/SavedMessagesController.java, ui/Components/TopicsSidePanel.java, ui/Components/MediaActivity.java, ui/Cells/DialogCell.java, ui/FilteredSearchView.java | the list of saved chats, the order of the pinned ones, savedMessagesDialogsUpdate, searchDialogs, the number of chats, the rows of found messages | "Saved Messages" does not name the hidden chats that something was saved from; the pinned ones among them keep their places |
| HE18 | ui/Business/BusinessChatbotController.java, ui/ChatActivity.java, ui/Cells/ChatMessageCell.java | getValue, notifyUpdate; the bar of the bot; its sign beside the time | a hidden bot that answers for the user counts as none |
| HE19 | messenger/MediaDataController.java | increaseInlineRating, increaseWebappRating | a hidden bot does not come back into the lists of often used ones |
| HE20 | ui/LaunchActivity.java, utils/pip/PipCoordinator.java, ui/PhotoViewer.java, ui/Stories/LiveStoryPipContent.java, ui/Components/voip/GroupCallPipContent.java, ui/Components/voip/RtmpStreamPipContent.java, ui/RtmpStreamActivity.java | onPictureInPictureModeChanged; invalidateSystem (public now); nekoIsSmall; nekoSmall, nekoHolds; needsPipOutsideApp, onUserLeaveHint; nekoCloseFloating | the small window of Android counts as leaving the app, and nothing of a guarded chat goes on in it or over other apps |
| HE21 | ui/ActionBar/BottomSheetTabs.java, ui/bots/BotWebViewSheet.java, ui/LaunchActivity.java, messenger/MessagesController.java | openTab (2 places); nekoProps; showAttachMenuBot, the link to a mini app (2 places); openApp (3 places) | the mini app of a guarded bot asks for the code first, and closes when the app is left |
| HE22 | messenger/voip/VoIPService.java, ui/Components/AvatarsDrawable.java, ui/Components/FragmentContextView.java, ui/Components/GroupCallPipAlertView.java | the person of the call, nekoHide; the two loads of a face; the names in the bar, nekoRename (3 places); the names in the window behind the round button | a call that begins with a hidden person never knows his name, so neither Android nor its contacts get it; who is hidden during the call loses his name everywhere at once |
| HE23 | ui/ChatActivity.java | nekoHold, nekoClosePanel, nekoAnswered, saveDraft (2 places), applyDraftMaybe | what is forwarded from a guarded chat or answered in another one is not shown after the section closed or the app was left; the draft keeps what it answers |
| HE24 | ui/ActionBar/BottomSheet.java, ui/ActionBar/AlertDialog.java, ui/Components/ScrimOptions.java, ui/MessageSendPreview.java, ui/PollItemMenu.java, ui/TodoItemMenu.java | show | sheets, questions and menus that belong to no page close when the app is left with something guarded open |
| HE25 | ui/Gifts/GiftSheet.java, ui/Stars/StarGiftSheet.java, ui/bots/ChannelAffiliateProgramsFragment.java | the photo on a gift; from whom it is, with which words, who gave a unique one first; the programs of bots (2 places) | gifts of hidden people are from nobody, and no program of a hidden bot is listed |
| HE26 | ui/PrivacySettingsActivity.java | onBindViewHolder, the row of blocked people | the number leaves out hidden ones, as its page does |
| RN1 | ui/Components/AudioPlayerAlert.java | saveToMusic, first line | Our own saving: a song that is not on the phone is loaded first, with a note |
| RN2 | messenger/FileLoader.java | cancelLoadAllFiles, first line | A queue goes on after the cleaner |
| RN3 | messenger/FileLoaderPriorityQueue.java | cancel | A file that waits behind a stopped one begins |
| RS1 | messenger/MessagesController.java | performLogout, before anything is sent | an account that is turned off gets its connection back, or the server never hears of the logout |
| RS2 | ui/LogoutActivity.java | showLogOutDialog, both; the button of the question | the question that names the money of the wallet, for the menu of any account; tells when it is done |
| RS3 | ui/ChatUsersActivity.java | createView, reload of the filter (MF2) | the first part of the old kind that is still on its way does not hold up the new one |
| RS4 | ui/PrivacyUsersActivity.java | a tap on a blocked row | a blocked channel opens too |
| RS5 | ui/ActionBar/Theme.java | setCurrentTheme, new | the theme of the day changes while the one of the night stays on |
| RS6 | ui/ActionBar/Theme.java | applyDayNightThemeMaybe, day (3 lines) | a dark theme of the open account is worn by day although the night is automatic |
| RS7 | ui/PopupNotificationActivity.java | onCreate | the window of the "Reply" button can be what starts the app: the accounts are loaded first, as in every other activity |
| RS8 | messenger/NotificationsController.java | notificationsQueue, public | to wait until what is unread has been read |
| RS9 | ui/ThemeActivity.java; ui/DefaultThemesPreviewCell.java | the button for day and night, both | a night put on by hand stays in all accounts, a dark theme from the list does not |
| RS10 | ui/Wallet/GramWallet.java | ensureLocalWalletBalances | an account without a network is not asked for its money: the question at a logout comes at once and says so |
| RS11 | ui/Components/ChatThemeBottomSheet.java | two fields; dismiss | the sheet shows the whole app by day or by night: the theme chosen before comes back, also that of an account |
| RP1 | ui/ChatActivity.java | processNewMessages, after the row of the day | in a list with the newest on top a new post stands under the row of its day |
| RP2 | ui/ChatActivity.java | processDeletedMessages, the last message of a day | the same list: the row of this day goes, not the one below |
| RP3 | ui/ChatActivity.java | processNewMessages, what he has sent himself | a page of many chats stays where he reads it: his own post from another phone does not pull it to the newest end |
| RP4 | ui/ChatActivity.java | onScrolled of the list of messages | in a list with the newest on top the button to the newest end comes when one scrolls up and goes when one scrolls down or is there |
| RP5 | ui/ChatActivity.java, ui/Components/chat/layouts/ChatActivitySideControlsButtonsLayout.java | createView; getOrCreateButtonHolder | the same list: this button points up |
| RT1 | messenger/MessagesStorage.java | readAllDialogs (3 places), processPendingRead | "Mark all as read" of a tab reads its chats that are not in memory, no others; after a chat is read the numbers on the tabs are counted again |
| RT2 | ui/DialogsActivity.java | delegate of the tabs, showDeleteAlert | the delete sign at a tab of ours asks to hide it; what was dragged before is kept |
| RT3 | ui/Components/FilterTabsView.java | tap on a tab while they are put in order | the delete sign works at the first tab too and never at the main list |
| RT4 | ui/Cells/DialogCell.java | isPointInsideAvatar (2 places) | the touched area is as large as the picture |
| RV1 | ui/ChatPullingDownDrawable.java | getNextUnreadDialog | the next unread channel is found from our own tabs as from a folder |
| RV2 | ui/ChatActivity.java | the three dots, when they are made and when the chat changes, 2 places | the direct messages of a channel stay in reach when its bar at the bottom is hidden |
| RV3 | messenger/DownloadController.java | canDownloadMediaType(message) | what loads by itself in one chat, also files, music and large videos, for the bubble |
| RV4 | messenger/ChatThemeController.java, ui/ChatActivity.java | getDialogTheme; ThemeDelegate.setCurrentTheme | no theme of the other side where only the own wallpaper counts |
| RV5 | ui/ChatActivity.java | updateMessagesVisiblePart | floating date off: a day scrolls away with its messages |
| RV6 | ui/ChatActivity.java | onFragmentCreate | a message found in what a group was before it became a supergroup: the chat opens as always, then goes to it |
| RV7 | ui/ChatActivity.java | calculateInputIslandHeight; updateMessagesVisiblePart | a channel without its bar keeps no room and no empty glass for it |
| RV8 | ui/ChatActivity.java | canSendMessage; didLongPressUserAvatar, didLongPressChannelAvatar; didPressViaBot; the sheet of a sticker, 3 places; checkRaiseSensors | a channel without its bar is still one where nobody may write: no mention, no quote, no keyboard, no sticker, no recording |
| RW1 | messenger/FileUploadOperation.java | startUploadRequest, fileKey | an upload that was broken off begins anew when its parts have another size now |
| RW2 | messenger/FileLoadOperation.java | start, after the ranges that are missing (2) | the rest of a file that is half loaded is asked for in parts that fit: no refusal, and nothing counted twice |
| RW3 | messenger/FileLoadOperation.java | startDownloadRequest, a preloaded part | one of another size is not taken for a whole part: the rest of it would never be asked for |
| VL3 | ui/LaunchActivity.java | didSelectDialogs, sendShareText | a video link shared from another app goes out as the video |
| VL4 | ui/ChatActivity.java | didPressWebPage | a tap on the card of a video link asks where to open it |
| IC1 | ui/LauncherIconController.java | DEFAULT | the first icon has the name of the app |
| IC2 | messenger/voip/VoIPService.java | addAccountToTelecomManager | the colour of the logo for the phone's own call list |
| IC3 | ui/Components/Premium/PremiumAppIconsPreviewView.java | constructor | the page about Premium shows three of our icons |
| TI1 | ui/ActionBar/BaseFragment.java | createActionBar | the signs of a title bar can be seen where the page gives the bar its own colour (two lines) |
| TI2 | ui/ActionBar/BaseFragment.java | isLightStatusBar | black or white icons of the status bar by the colour that is really behind them |
| TI3 | ui/ActionBar/ActionBar.java | createSubtitleTextView, createAdditionalSubtitleTextView, createTitleTextView, createAdditionalSubTitleOverlayContainer | title, subtitles and the note of the connection can be read on the bar as it is (four lines) |
| TI4 | ui/ActionBar/ActionBar.java | onAttachedToWindow, setBackgroundColor, blurredBackground | looks again at the colour of the bar: a page changes it after it was made, some while their list moves (three lines) |
| TI5 | ui/DialogsActivity.java, ui/Components/SearchViewPager.java, ui/TopicsFragment.java | createView, createActionMode, updateSearchActionBarItemsColors, updateExtraThemeColors; showActionMode, toggleItemSelection; avatarContainer, updateSearchProgressColors, updateColors, updateThemeColorsExtra | title, icons and "Done" of the main page, whose bar is the page itself, also that of a selection and of the search; a forum that is held in the list, the search in a forum and its selection while the theme changes |
| TI6 | ui/DialogsActivity.java | showItemOptions | the main menu has the colour of the title only where it can be read, also while the theme changes |
| TI7 | ui/Stories/DialogStoriesCell.java | constructor, getTextLogoColor, getTextColor | the title of the main page and of the archive and the note of the connection below it can be read on the page |
| TI8 | ui/ChatActivity.java, ui/ChannelAdminLogActivity.java | the glass of the header; the number of selected messages | glass above a chat in a colour that its title can be read on |
| TI9 | ui/DownloadProgressIcon.java | updateColors, onDraw | the sign of a download in the title of the main page can be seen (five lines) |
| TI10 | ui/ActionBar/Theme.java, ui/Cells/ThemesHorizontalListCell.java | getThemeFileValues; parseTheme | a theme file made on Windows or by hand has all its colours, on its card in the list too: other line ends, blanks round the sign, no end behind the last line (five lines each) |
| TI11 | ui/ActionBar/Theme.java | deleteTheme, loadRemoteThemes | the theme of the night deleted while it is on: another dark one comes and the theme of the day stays; that of the day deleted at night: the morning brings the default one; its key is forgotten (four lines) |
| TI12 | ui/ActionBar/Theme.java | deleteTheme, loadRemoteThemes | accounts that had the deleted theme as their own have the common one again (two lines) |
| TI13 | ui/MemberRequestsActivity.java | createView | what is typed in the search of the requests can be read while the bar has the colour of the page |
| TI14 | ui/Components/EmojiView.java | updateColorsInternal | the gear of the drafts changes its colour with the theme, like the buttons beside it |
| TI15 | ui/ProfileActivity.java | getThemedColor | a profile without an own colour is a page: with a strong title bar in the theme its arrow, menu and status stay readable |
| TI16 | ui/ActionBar/ActionBarLayout.java, ui/ActionBar/ThemeDescription.java | setThemeAnimationValue, addStartDescriptions, addEndDescriptions; viewToInvalidate | the title of an open page stays readable when the theme changes: the older way of renewing colours asks the title bar as well (three lines and a field that is public) |
| TI18 | ui/ActionBar/Theme.java | setThemeUploadInfo | a theme with a new key stays the one of the day, of the night and of its account |
| TI19 | ui/Components/ChatActivityEnterView.java, RecordedAudioPlayerView.java, FragmentContextView.java, ui/VoiceMessageEnterTransition.java | the circle, lock and time of a recording, the circle that flies up when it is sent, the strip of a recorded voice, the signs of the input bar at night, the speed in the player | a theme that has a colour for them is asked, as in Telegraph |
| TH1 | ui/ActionBar/Theme.java | static block, before the themes are sorted for the first time | Telegraph's built-in themes are in the list; a theme of the user with the same name goes first |
| TH2 | ui/ActionBar/Theme.java | ThemeInfo.getName | their names |
| TH3 | ui/ActionBar/Theme.java | ThemeInfo.isDark | light or dark without reading their files |
| TH6 | ui/ActionBar/Theme.java, ui/ThemeActivity.java | sortThemes; updateRows, the two lists of cards | one order everywhere: Material, Telegraph's order, then the themes of the user |
| TH7 | ui/ThemeActivity.java | updateRows, the list for the night | the list for the night as in Telegraph: the dark themes, and every one that comes from a file |
| TH8 | ui/ActionBar/Theme.java | applyDayNightThemeMaybe, evening and morning | a light theme of the night, and Graphite by day or in the place of another dark one, are put on and taken off too; Telegram only changes from light to dark and back, and puts Classic on by day in the place of a dark one |
| TH9 | ui/ThemeActivity.java | showOptionsForTheme, the items | "Theme Preview" is the first entry in the menu of a theme |
| TH10 | ui/ThemeActivity.java | showOptionsForTheme, "Export" | the file also stays in the folder "Themes" of the app, and a note says where |
| TH11 | ui/ThemePreviewActivity.java | "Apply" of the look at a theme, with and without accents | a theme of the list is put on as it is, not copied into a second one, and the button for day and night goes back to it |
| TH13 | ui/ActionBar/Theme.java | applyThemeTemporary, applyPreviousTheme | who goes back from a look at a theme has the one from before, also after a theme with accents and at night; the editor of accents works as before |
| TH14 | ui/Cells/ThemesHorizontalListCell.java | InnerThemeView.onDraw, before the two bubbles | the mark of the chosen theme can be seen on a light card |
| TH15 | ui/ThemePreviewActivity.java | onFragmentDestroy | the theme from before comes back also when the page of a look is closed because the account changes |
| TH16 | ui/ActionBar/Theme.java | fallbackKeys | the pressed circle in the bar of the selected chats, when a theme names only that of the title bar |
| TJ1 | ui/ThemeActivity.java | the menu of a theme, Edit | a pro theme opens its pages, every other one the color editor as before |
| TJ2 | ui/ActionBar/Theme.java | saveCurrentTheme, before the file is written | the lines of a pro theme at the top of its file stay when Telegram writes it anew |
| TJ3 | ui/ActionBar/Theme.java | createNewTheme(name) and the new createNewTheme(name, upload) | a new pro theme does not go to Telegram's cloud |
| TJ4 | ui/ActionBar/Theme.java | new method setColors | other colors for a theme: seen at once when it is in use, its background is loaded anew only when one of its colors changes |
| TJ5 | ui/ActionBar/Theme.java, ui/Cells/ThemesHorizontalListCell.java | field nekoPro of ThemeInfo; parseTheme; onDraw | the badge on the small picture of a pro theme |
| TJ6 | ui/ActionBar/Theme.java | tableOutBubble | a gradient color of 0 counts as none, as everywhere else: tables and code in an own bubble are not mixed with black |
| HA17 | ui/Components/PasscodeView.java | checkFingerprint; the question itself in nekoAskFinger | a finger is asked for in a message of its own, after the question before is gone: else that takes the new one away, and with it the keys |
| HA18 | ui/Components/PasscodeView.java | layout of the keys, showPin, onMeasure | the last row of keys ends above Android's bar, upright and on the side, and keeps that size after every fade |
| HA19 | ui/Components/PasscodeView.java | onShow, three places | the keys are back whenever the page comes up, also after a finger or a text password; not while the user has to wait |
| HA20 | ui/Components/PasscodeView.java | dispatchTouchEvent | a touch brings keys back that a question took away and never gave back |
| SC94 | ui/Components/CaptionPhotoViewer.java | showAiButton | No AI button at the caption of a picture for a secret chat, as in the input field and in the attach menu: what is written there would go to a server |
| FW20 | ui/PhotoViewer.java | onSwitch to a picture, forward arrow | No forward arrow (and with it no "Special forward") for a picture of a secret chat in File Manager, whose viewer is opened without a chat; the next picture of another chat has it again |
| SC95 | messenger/TranslateController.java | canTranslatePhoto | No "Translate" in the media viewer for the caption of a picture of a secret chat: the words would go to the server |
| T26 | ui/DialogsActivity.java | updateFilterTabs, before the chosen tab is marked | the open tab is gone (hidden, deleted, switched off): "All chats" opens, not its neighbour |
| T27 | ui/Components/FilterTabsView.java | selectFirstTab, isFirstTabSelected | Back and a locked tab lead to "All chats", also when the tabs run from right to left |
| T28 | ui/DialogsActivity.java, ui/Components/FilterTabsView.java | updateFilterTabs; onMeasure, updateTabsWidths, swapElements | the quiet line between our tabs and the folders of the account, with room of its own |
| T29 | ui/Components/FilterTabsView.java | getMovementFlags, onMove, resetDefaultPosition | a finger moves a tab only among its own kind; "All chats" stays |
| T30 | ui/FiltersSetupActivity.java | getMovementFlags, onMove | the same on the page of the folders |
| T31 | ui/NewsSettings.java, ui/NewsSettingsActivity.java, ui/ArchiveSettingsActivity.java | lists of folders | the folders of the account, also those that are hidden above the chat list, and none of ours |
| T32 | ui/Components/FilterTabsView.java | drawSelector | the marker of the chosen tab leaves its neighbours free when the tabs stand close together |
| GC92 | ui/Components/FilterTabsView.java | TabView, onDraw | the pill lies under the names: it is drawn once more when a name has got another width |
| PV7 | ui/SecretVoicePlayer.java | show, close button | "Close" when nothing is deleted |
| B9 | TMessagesProj_AppStandalone/build.gradle | standalone | `lean`: the phone build with the test key and the test name |
| B9b | TMessagesProj_AppStandalone/build.gradle | sourceSets | `lean`: with the test commands |
| B9c | TMessagesProj_AppStandalone/build.gradle | standalone | `lean`: names that the test helpers look up are kept |
| B10 | buildSrc/.../TelegramBuildPlugin.kt | localizationFiles | languages of our texts |
| B11 | buildSrc/.../TelegramBuildAppPlugin.kt | localizationFiles | our texts in other languages go into the tables of those languages |
