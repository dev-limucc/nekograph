package org.nekograph;

import android.os.Build;

import org.nekograph.core.Section;
import org.nekograph.core.Setting;
import org.nekograph.core.SettingsRegistry;
import org.nekograph.design.Holiday;
import org.nekograph.design.MaterialPalette;
import org.nekograph.design.MaterialTheme;
import org.nekograph.feature.account.Accounts;
import org.nekograph.feature.ai.AiSettings;
import org.nekograph.feature.bubble.BubbleShape;
import org.nekograph.feature.bubble.ShortText;
import org.nekograph.feature.bubble.SideButtons;
import org.nekograph.feature.bubble.Tick;
import org.nekograph.feature.bubble.TimeMarks;
import org.nekograph.feature.categories.Categories;
import org.nekograph.feature.categories.CategoriesActivity;
import org.nekograph.feature.chatbar.ChatBars;
import org.nekograph.feature.chatbar.PinnedChatsActivity;
import org.nekograph.feature.chatlist.ChatActions;
import org.nekograph.feature.chatlist.ChatPreviewSheet;
import org.nekograph.feature.chatlist.LastChat;
import org.nekograph.feature.chatlist.ListLook;
import org.nekograph.feature.chatlist.ListTitle;
import org.nekograph.feature.chatlist.MainMenu;
import org.nekograph.feature.chatlist.PageRow;
import org.nekograph.feature.chatmenu.ChatMenu;
import org.nekograph.feature.chatmenu.ChatSettings;
import org.nekograph.feature.chatmenu.HeaderMenu;
import org.nekograph.feature.drafts.DraftTexts;
import org.nekograph.feature.drafts.DraftsActivity;
import org.nekograph.feature.emoji.FavoriteEmojis;
import org.nekograph.feature.favorite.FavoritesPage;
import org.nekograph.feature.files.AppCheck;
import org.nekograph.feature.files.AutoSave;
import org.nekograph.feature.files.Storage;
import org.nekograph.feature.forward.ForwardSheet;
import org.nekograph.feature.forward.LinkTools;
import org.nekograph.feature.general.Fonts;
import org.nekograph.feature.general.General;
import org.nekograph.feature.general.LastCrash;
import org.nekograph.feature.general.PersianCalendar;
import org.nekograph.feature.general.PictureTouch;
import org.nekograph.feature.general.ScreenLight;
import org.nekograph.feature.ghost.AlwaysOnline;
import org.nekograph.feature.ghost.Ghost;
import org.nekograph.feature.ghost.GhostMarks;
import org.nekograph.feature.hashtag.HashtagsActivity;
import org.nekograph.feature.input.Translator;
import org.nekograph.feature.input.UzbekScreen;
import org.nekograph.feature.input.UzbekText;
import org.nekograph.feature.kept.Kept;
import org.nekograph.feature.kept.KeptFiles;
import org.nekograph.feature.kept.Protection;
import org.nekograph.feature.links.InviteGuard;
import org.nekograph.feature.links.LinkCheck;
import org.nekograph.feature.links.QuickLinks;
import org.nekograph.feature.links.QuickLinksActivity;
import org.nekograph.feature.links.VideoLinks;
import org.nekograph.feature.lock.HiddenAccounts;
import org.nekograph.feature.lock.LockSettings;
import org.nekograph.feature.lock.PatternLook;
import org.nekograph.feature.lock.RecentsCard;
import org.nekograph.feature.message.BlockedPeople;
import org.nekograph.feature.message.ChatHabits;
import org.nekograph.feature.message.ChatLook;
import org.nekograph.feature.message.DoubleTap;
import org.nekograph.feature.message.EmojiHabits;
import org.nekograph.feature.message.MediaHabits;
import org.nekograph.feature.message.MessageMenu;
import org.nekograph.feature.message.SmallWindow;
import org.nekograph.feature.message.TextPinch;
import org.nekograph.feature.notify.AutoAnswer;
import org.nekograph.feature.notify.KeepAlive;
import org.nekograph.feature.notify.Notices;
import org.nekograph.feature.notify.ToastNotice;
import org.nekograph.feature.paint.Painting;
import org.nekograph.feature.people.OnlineTimes;
import org.nekograph.feature.people.PersonEvents;
import org.nekograph.feature.people.SpecialNotice;
import org.nekograph.feature.people.Watch;
import org.nekograph.feature.profile.AccountAge;
import org.nekograph.feature.profile.ProfileTabs;
import org.nekograph.feature.proxy.ProxyTools;
import org.nekograph.feature.proxy.ServersPage;
import org.nekograph.feature.select.ChatSelection;
import org.nekograph.feature.send.Beautifier;
import org.nekograph.feature.send.CleanLinks;
import org.nekograph.feature.send.LinkPreviews;
import org.nekograph.feature.send.RoundFromVideo;
import org.nekograph.feature.send.SendConfirm;
import org.nekograph.feature.tabs.TabLook;
import org.nekograph.feature.tabs.TabMenu;
import org.nekograph.feature.tabs.Tabs;
import org.nekograph.feature.timeline.TimelinePage;
import org.nekograph.feature.viewer.StorySave;
import org.nekograph.feature.voice.Voice;
import org.nekograph.feature.voice.VoicePage;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.AudioRecorderSettingsActivity;
import org.telegram.ui.Cells.AppIconsSelectorCell;
import org.telegram.ui.FiltersSetupActivity;
import org.telegram.ui.PasscodeActivity;
import org.telegram.ui.RoundVideoSettingsActivity;
import org.telegram.ui.ThemeActivity;
import org.webrtc.audio.JavaAudioDeviceModule;

/** All settings of the app, declared once and in screen order. */
public final class Neko {

    public static final Setting hidePromoRows = Setting.toggle("hide_promo_rows", R.string.NekoHidePromoRows, true)
            .info(R.string.NekoHidePromoRowsInfo).keywords("premium stars gift business ads wallet ton offer")
            .onChange(() -> NotificationCenter.getInstance(UserConfig.selectedAccount).postNotificationName(NotificationCenter.premiumPromoUpdated));
    public static final Setting hideMyNumber = Setting.toggle("hide_my_number", R.string.NekoHideMyNumber, false)
            .info(R.string.NekoHideMyNumberInfo).keywords("phone privacy")
            .onChange(() -> NotificationCenter.getInstance(UserConfig.selectedAccount).postNotificationName(NotificationCenter.updateInterfaces, MessagesController.UPDATE_MASK_NAME));

    public static final Setting hideSponsored = Setting.toggle("hide_sponsored", R.string.NekoHideSponsored, true)
            .info(R.string.NekoHideSponsoredInfo).keywords("ads advertisement promo");

    /** Telegram starts a secret chat on this phone as soon as somebody asks for one. */
    public static final Setting noSecretChats = Setting.toggle("no_secret_chats", R.string.NekoNoSecretChats, false)
            .info(R.string.NekoNoSecretChatsInfo).keywords("encrypted requests");

    public static final Setting separateMutual = Setting.toggle("separate_mutual", R.string.NekoSeparateMutual, true)
            .info(R.string.NekoSeparateMutualInfo).keywords("contacts icon number");

    /** Who draws Telegram's glass: Telegram itself or MaterialGlass. */
    public static final Setting glass = Setting.toggle("material_glass", R.string.NekoMaterialGlass, true).restart()
            .info(R.string.NekoMaterialGlassInfo).when(() -> Build.VERSION.SDK_INT >= 33).keywords("skin material ios liquid");

    /** {@link org.nekograph.design.PageMotion} */
    public static final Setting pageMotion = Setting.pick("page_motion", R.string.NekoPageMotion, 1, R.string.NekoPageMotionAndroid, R.string.NekoPageMotionTelegram, R.string.NekoPageMotionX).aside()
            .keywords("animation transition swipe back ios android");

    private static final Setting appLock = Setting.open("app_lock_page", R.string.NekoAppLock, f -> f.presentFragment(PasscodeActivity.determineOpenFragment())).icon(R.drawable.msg_secret).keywords("passcode pattern pin fingerprint");
    private static final Setting pinnedInBar = Setting.open("chat_bars_pinned_page", R.string.NekoPinnedChats, f -> f.presentFragment(new PinnedChatsActivity())).when(() -> ChatBars.recent.on());

    public static final Setting systemColors = Setting.toggle("system_colors", R.string.NekoSystemColors, true)
            .info(R.string.NekoSystemColorsInfo).when(MaterialPalette::hasSystemColors).onChange(MaterialTheme::chosen).keywords("material you dynamic monet wallpaper");
    public static final Setting seedColor = Setting.color("seed_color", R.string.NekoSeedColor, MaterialPalette.DEFAULT_SEED)
            .when(() -> !MaterialPalette.hasSystemColors() || !Neko.systemColors.on()).onChange(MaterialTheme::chosen).keywords("accent theme");

    /** 0 normal, 1 fast, 2 fastest */
    public static final Setting downloadsBoost = Setting.pick("downloads_boost", R.string.NekoDownloadsBoost, 0, R.string.NekoBoostOff, R.string.NekoBoostFast, R.string.NekoBoostMax)
            .keywords("speed boost faster")
            .slide().info(R.string.NekoBoostInfo);

    public static final Setting songCovers = Setting.toggle("song_covers", R.string.NekoSongCovers, false)
            .info(R.string.NekoSongCoversInfo).keywords("music artwork apple itunes privacy");

    public static final Setting searchSuggestions = Setting.toggle("search_suggestions", R.string.NekoSearchSuggestions, false)
            .info(R.string.NekoSearchSuggestionsInfo).keywords("browser google privacy typing");

    public static final Setting newsTab = Setting.toggle("news_tab", R.string.NekoNewsTab, false).info(R.string.NekoNewsTabInfo).keywords("feed channels")
            .onChange(() -> NotificationCenter.getInstance(UserConfig.selectedAccount).postNotificationName(NotificationCenter.callTabsVisibleToggled));

    private static boolean ready;

    private Neko() {
    }

    private static Setting folders(String key) {
        return Setting.open(key, R.string.Filters, f -> f.presentFragment(new FiltersSetupActivity())).icon(R.drawable.msg_folders).keywords("tabs folder create");
    }

    private static Section section(String id, int title, int icon) {
        return new Section(id, title, 0, icon, 0);
    }

    /** Called once while the app starts, before any screen exists. */
    static synchronized void init() {
        if (ready) return;
        ready = true;
        JavaAudioDeviceModule.changer = Voice.CALL::change;
        Fonts.start();
        // the order, the names and the grouping are Telegraph's; a section stays hidden until something in it works
        SettingsRegistry.add(section("general", R.string.NekoSectionGeneral, R.drawable.msg_settings)
                .group(R.string.NekoGroupFont, Fonts.normal, Fonts.bold, Fonts.italic, Fonts.mono, Fonts.painting, Fonts.emoji)
                .group(R.string.NekoScreenLayout, General.layout)
                .group(R.string.NekoAppIcon,
                        Setting.open("app_icon", R.string.NekoAppIcon, f -> f.presentFragment(new ThemeActivity(ThemeActivity.THEME_TYPE_BASIC)))
                                .view(f -> new AppIconsSelectorCell(f.getContext(), f, f.getCurrentAccount())).icon(R.drawable.msg_theme).keywords("launcher icon theme cat"))
                .group(R.string.NekoNotifyIcon, General.notify)
                .group(R.string.NekoDownloadsBoost, downloadsBoost, General.boostUpload)
                .group(R.string.NekoGroupSettings, pageMotion, General.seconds, PersianCalendar.on, General.passcodeWallpaper, hideMyNumber, General.noCalls, General.tablet, General.statusDot, PictureTouch.user, PictureTouch.group, hidePromoRows, UzbekScreen.letters, General.links)
                .group(R.string.NekoGroupConnection, ServersPage.open, ServersPage.ipv6, ProxyTools.offWithVpn, ProxyTools.sorted)
                .group(R.string.NekoGroupColors, glass, systemColors, seedColor, ScreenLight.page, ScreenLight.on, ScreenLight.color)
                .group(0, LastCrash.row));
        SettingsRegistry.add(section("dialogs", R.string.NekoSectionChats, R.drawable.msg_folders)
                .group(R.string.NekoGroupHeader, MainMenu.SET.setting, ListTitle.text, Holiday.title, ListLook.downloads, ListLook.stories, newsTab, QuickLinks.hold)
                .group(R.string.NekoGroupTabs,
                        folders("folders"),
                        Tabs.show, Tabs.archive, TabLook.LIST.hideLocal, Tabs.start, Tabs.place, TabLook.LIST.style, TabLook.LIST.width, TabLook.LIST.margin, TabLook.LIST.infinite, TabLook.LIST.invert,
                        Tabs.height, Tabs.counter, Tabs.counterType, Tabs.countChats, Tabs.filled, TabMenu.SET.setting,
                        Tabs.noMain, Tabs.order, Tabs.hidden, Tabs.hiddenInForward, Tabs.unreadFirst, Tabs.last, Tabs.pins)
                .group(R.string.NekoCategories,
                        Setting.open("categories", R.string.NekoCategories, f -> f.presentFragment(new CategoriesActivity())).icon(R.drawable.neko_categories).info(R.string.NekoCatInfo).keywords("groups sort manage"),
                        Categories.sort, Categories.start, Categories.last)
                .group(R.string.NekoGroupList, ChatActions.SET.setting, ChatPreviewSheet.type, ChatPreviewSheet.vibrate, ListLook.cleared, TabLook.LIST.swipe, ListLook.swipe, ListLook.archiveInTabs, ListLook.noContacts, ListLook.topicsAsMessages, ListLook.topicsBeside, LastChat.on)
                .group(R.string.NekoGroupSizes, Tabs.counterSize, ListLook.avatarRadius, ListLook.avatarSize, ListLook.avatarMargin)
                .group(0, MainMenu.open("recap").keywords("statistics stats year статистика")));
        SettingsRegistry.add(section("chat", R.string.NekoSectionChat, R.drawable.msg_msgbubble3)
                .group(R.string.NekoGroupHeader, HeaderMenu.ITEMS.setting, ChatMenu.ITEMS.setting, ChatMenu.extra, ChatHabits.shortCount, ChatHabits.titleScroll)
                .group(R.string.NekoBars, ChatBars.members, ChatBars.recent, ChatBars.startOpen, ChatBars.saved, ChatBars.closeOnScroll, ChatBars.count, ChatBars.memberCount, ChatBars.kinds, ChatBars.states, ChatBars.height, pinnedInBar, ChatBars.pinned)
                .group(R.string.NekoShort, ShortText.in, ShortText.out, ShortText.lines, ShortText.button, ShortText.kinds)
                .group(R.string.NekoGroupMedia, ChatSettings.favorites, MediaHabits.nextPhoto, MediaHabits.ownPlayer, SmallWindow.setting, MediaHabits.wideMedia, MediaHabits.tapEdge, MediaHabits.sensor, MediaHabits.keepNext, MediaHabits.stopNext, MediaHabits.gifBar, MediaHabits.loadRound)
                .group(R.string.NekoGroupList, MediaHabits.reactions, MessageMenu.ITEMS.setting, ChatSelection.ITEMS.setting, Holiday.chat, BubbleShape.style, Tick.style,
                        SideButtons.IN.setting, SideButtons.summary, SideButtons.OUT.setting, SideButtons.shareKinds, SideButtons.saveKinds, SideButtons.floating,
                        ChatLook.date, TimeMarks.type, ChatLook.username, ChatLook.swipe, ChatLook.swipeVibrate, ChatHabits.closeShared, ChatLook.copyName, ChatLook.avatar, MediaHabits.noGreeting, ChatHabits.nextChannel, MediaHabits.noThemes, TextPinch.setting,
                        DoubleTap.in, DoubleTap.out, BlockedPeople.ignore, Tick.hidden, Translator.chats)
                .group(R.string.NekoGroupPanel, ChatHabits.askJoin, ChatHabits.noMuteBar, ChatHabits.hideKeyboard, SendConfirm.kinds,
                        Setting.open("voice_changer", R.string.NekoVoice, f -> f.presentFragment(new VoicePage())).icon(R.drawable.neko_voice).info(R.string.NekoVoiceInfo).keywords("robot echo pitch call"),
                        ChatHabits.linkPreview, ChatHabits.linkText, Painting.button, MediaHabits.botButton, MediaHabits.attachCamera, MediaHabits.sendAs, MediaHabits.backCamera,
                        Setting.open("round_quality", R.string.NekoRoundQuality, f -> f.presentFragment(new RoundVideoSettingsActivity())), MediaHabits.stopMusic,
                        Voice.quality, MediaHabits.photoQuality, MediaHabits.photoSide, Beautifier.look,
                        SendConfirm.silent, UzbekText.typed, MediaHabits.askCamera, RoundFromVideo.on, ChatLook.fastSend,
                        Setting.open("voice_noise", R.string.NekoNoiseSuppression, f -> f.presentFragment(new AudioRecorderSettingsActivity())).keywords("recorder rnnoise microphone"))
                .group(0, Voice.MESSAGE.all()).group(0, Voice.CALL.all())
                .group(R.string.Emoji, FavoriteEmojis.shown, EmojiHabits.large, EmojiHabits.system, EmojiHabits.bigger, EmojiHabits.noPacks,
                        FavoriteEmojis.order, FavoriteEmojis.stickers, EmojiHabits.recentStickers, FavoriteEmojis.saved)
                .group(R.string.NekoGroupSizes, ChatLook.photoRadius, ChatLook.photoSize, ChatLook.photoMargin, ChatLook.inputSize, ChatLook.stickerSize, ChatLook.stickerTime)
                .group(R.string.NekoGroupLinks, VideoLinks.open, VideoLinks.send, ChatHabits.postBot, LinkPreviews.on, ChatHabits.instantView, LinkCheck.on, CleanLinks.on)
                .group(R.string.NekoKeptGroup, Kept.deleted, KeptFiles.on, Kept.edits, Kept.list).note(R.string.NekoGhostNote));
        SettingsRegistry.add(section(AiSettings.SECTION, R.string.NekoAiTools, R.drawable.neko_ai_tools).inside("chat")
                .group(R.string.NekoAiAccount, AiSettings.key, AiSettings.check, AiSettings.model, AiSettings.language, AiSettings.languageName, AiSettings.sent)
                .group(R.string.NekoGroupSettings, AiSettings.official, AiSettings.sendMenu)
                .group(R.string.NekoAiChat, AiSettings.chats, AiSettings.deleteChats));
        SettingsRegistry.add(section("forward", R.string.Forward, R.drawable.msg_forward)
                .group(R.string.NekoGroupSettings, Painting.several, ForwardSheet.many, ForwardSheet.confirm,
                        folders("forward_folders"), ForwardSheet.tabs, TabLook.FORWARD.hideLocal, ForwardSheet.startTab, TabLook.FORWARD.style, TabLook.FORWARD.width, TabLook.FORWARD.margin,
                        TabLook.FORWARD.swipe, TabLook.FORWARD.infinite, TabLook.FORWARD.invert, ForwardSheet.categoryButton, ForwardSheet.contactTab,
                        ForwardSheet.quote, ForwardSheet.caption, ForwardSheet.album, ForwardSheet.asList, ForwardSheet.lastTab, LinkTools.kinds));
        SettingsRegistry.add(section("contacts", R.string.Contacts, R.drawable.msg_contacts)
                .group(R.string.NekoGroupSettings, separateMutual)
                .group(0, MainMenu.open("online_contacts"), MainMenu.open("id_finder")));
        SettingsRegistry.add(section("links", R.string.NekoLinks, R.drawable.msg_link).direct()
                .group(0, Setting.open("quick_links", R.string.NekoLinks, f -> f.presentFragment(new QuickLinksActivity())).icon(R.drawable.msg_link).info(R.string.NekoLinksInfo).keywords("shortcuts menu hold chats tab"), QuickLinks.store));
        SettingsRegistry.add(section("storage", R.string.NekoSectionStorage, R.drawable.msg2_data)
                .group(R.string.NekoGroupSettings, Storage.device, Storage.folder, Storage.cleaner, Storage.names, AppCheck.on)
                .group(R.string.NekoGroupSaving, Protection.saving, StorySave.on, Protection.once, AutoSave.kinds).note(R.string.NekoRestrictedNote)
                .group(R.string.NekoDownloads, MainMenu.open(MainMenu.DOWNLOADS).keywords("queue schedule wi-fi parallel очередь расписание navbat jadval"), MainMenu.open("file_manager")));
        SettingsRegistry.add(section("draft_texts", R.string.NekoDrafts, R.drawable.msg_log).direct()
                .group(0, Setting.open("drafts", R.string.NekoDrafts, f -> f.presentFragment(new DraftsActivity())).icon(R.drawable.msg_log).keywords("template reply text"), DraftTexts.store));
        SettingsRegistry.add(section("notifications", R.string.NekoNtTitle, R.drawable.msg_notifications)
                .group(R.string.NekoGroupSettings, KeepAlive.allow, Notices.invert, Notices.inlineReply, Notices.directReply, Notices.directRead, Notices.popupRead, Notices.themed));
        SettingsRegistry.add(section("toast", R.string.NekoTnTitle, R.drawable.msg_viewchats)
                .group(R.string.NekoGroupSettings, ToastNotice.types)
                .group(0, ToastNotice.noGroups, ToastNotice.favorites, ToastNotice.noGames, ToastNotice.bottom,
                        ToastNotice.textColor, ToastNotice.backColor, ToastNotice.opacity, ToastNotice.side, ToastNotice.size, ToastNotice.margin, ToastNotice.test));
        SettingsRegistry.add(section("timeline", R.string.NekoTimelineTags, R.drawable.neko_timeline)
                .group(R.string.NekoTimeline, PageRow.TIMELINE.inList, TimelinePage.direction, TimelinePage.owners, PageRow.TIMELINE.onHome)
                .group(R.string.NekoTags, PageRow.HASHTAGS.inList, HashtagsActivity.direction, HashtagsActivity.sort, HashtagsActivity.saved, PageRow.HASHTAGS.onHome)
                .group(0, MainMenu.open("timeline"), MainMenu.open("hashtags")));
        SettingsRegistry.add(section("favorite_messages", R.string.NekoFavMessages, R.drawable.neko_tab_favorite)
                .group(R.string.NekoGroupSettings, FavoritesPage.unseenFirst, FavoritesPage.sort)
                .group(0, SideButtons.favoriteKinds)
                .group(0, MainMenu.open("favorites")));
        SettingsRegistry.add(section("contact_changes", R.string.NekoPeTitle, R.drawable.msg_contacts_name)
                .group(R.string.NekoGroupSettings, PersonEvents.unseenFirst, PersonEvents.view, PersonEvents.kinds, PersonEvents.whose)
                .group(0, MainMenu.open("contacts_changes")));
        SettingsRegistry.add(section("special_contacts", R.string.NekoSpTitle, R.drawable.neko_special_contact)
                .group(R.string.NekoGroupSettings, SpecialNotice.vibrate, SpecialNotice.sound, Watch.special, Watch.tracker, OnlineTimes.whose)
                .group(0, MainMenu.open("special_contact"), MainMenu.open("contact_tracker")));
        SettingsRegistry.add(section("accounts", R.string.NekoAcTitle, R.drawable.msg_openprofile)
                .group(R.string.NekoGroupSettings, Accounts.inTitle, Accounts.manual, Accounts.numbers, Accounts.most, Accounts.atStart, Accounts.manage));
        SettingsRegistry.add(section("auto_answer", R.string.NekoAaTitle, R.drawable.menu_premium_away)
                .group(R.string.NekoGroupSettings, AutoAnswer.enable, AutoAnswer.text));
        SettingsRegistry.add(section("profile", R.string.NekoSectionProfile, R.drawable.msg_openprofile)
                .group(R.string.NekoGroupSettings, ProfileTabs.ITEMS.setting, AccountAge.guess));
        SettingsRegistry.add(section("app_lock", R.string.NekoAppLock, R.drawable.msg_secret).header(R.string.NekoSectionPrivacy).inline()
                .group(0, appLock));
        SettingsRegistry.add(section(LockSettings.LOCKS, R.string.NekoLockChats, R.drawable.msg_permissions)
                .group(0, LockSettings.lockNote)
                .group(R.string.NekoGroupSettings, LockSettings.lockSet, LockSettings.lockOff, LockSettings.lockCode, LockSettings.lockFinger, LockSettings.quote)
                .group(R.string.NekoPatternGroup, PatternLook.LOCKS.vibrate, PatternLook.LOCKS.unseen, PatternLook.LOCKS.noError, PatternLook.LOCKS.size));
        SettingsRegistry.add(section(LockSettings.HIDDEN, R.string.NekoHiddenSection, R.drawable.neko_hide)
                .group(0, LockSettings.hiddenNote)
                .group(R.string.NekoGroupSettings, LockSettings.hiddenSet, LockSettings.hiddenOff, LockSettings.hiddenCode, LockSettings.hiddenFinger, LockSettings.access,
                        LockSettings.fakeName, LockSettings.noCode, LockSettings.fullPage, LockSettings.inForward)
                .group(R.string.NekoPatternGroup, PatternLook.HIDDEN.vibrate, PatternLook.HIDDEN.unseen, PatternLook.HIDDEN.noError, PatternLook.HIDDEN.size)
                .group(0, LockSettings.notify, LockSettings.vibrate, LockSettings.sound));
        SettingsRegistry.add(section(LockSettings.ACCOUNTS, R.string.NekoHiddenAccounts, R.drawable.msg_contacts)
                .group(0, HiddenAccounts.note)
                .group(R.string.NekoGroupSettings, HiddenAccounts.set, HiddenAccounts.off, HiddenAccounts.code, HiddenAccounts.finger, HiddenAccounts.noCode, HiddenAccounts.notify, HiddenAccounts.onLeave)
                .group(R.string.NekoPatternGroup, PatternLook.ACCOUNTS.vibrate, PatternLook.ACCOUNTS.unseen, PatternLook.ACCOUNTS.noError, PatternLook.ACCOUNTS.size));
        SettingsRegistry.add(section("join_links", R.string.NekoInvite, R.drawable.msg_block).power(InviteGuard.on)
                .group(0, InviteGuard.on).note(R.string.NekoInviteNote)
                .group(R.string.NekoGroupSettings, InviteGuard.notify, InviteGuard.type)
                .group(R.string.NekoInviteBlocked, InviteGuard.blocked)
                .group(R.string.NekoInviteTrusted, InviteGuard.trusted));
        SettingsRegistry.add(section("privacy", R.string.NekoSectionPrivacy, R.drawable.msg_secret).inline()
                .group(0, hideSponsored, noSecretChats, searchSuggestions, songCovers, Translator.google, RecentsCard.hide));
        SettingsRegistry.add(section("app_pattern", R.string.NekoPatternAppGroup, R.drawable.msg_secret)
                .group(R.string.NekoGroupSettings, PatternLook.APP.vibrate, PatternLook.APP.unseen, PatternLook.APP.noError, PatternLook.APP.size));
        SettingsRegistry.add(section("ghost", R.string.NekoGhost, R.drawable.neko_ghost)
                .group(R.string.NekoGroupSettings, Ghost.on, Ghost.what, Ghost.answer, GhostMarks.on, AlwaysOnline.on).note(R.string.NekoGhostNote));
        waiting();
    }

    /** Which row brings back the ones that are hidden now: the search goes there. */
    private static void waiting() {
        systemColors.holds(seedColor);
        Tabs.show.holds(Tabs.archive, Tabs.place, Tabs.noMain);
        Tabs.counter.holds(Tabs.counterSize, Tabs.counterType, Tabs.countChats);
        TabLook.LIST.width.holds(TabLook.LIST.margin);
        ChatPreviewSheet.type.holds(ChatPreviewSheet.vibrate);
        ChatBars.members.holds(ChatBars.memberCount);
        ChatBars.recent.holds(ChatBars.startOpen, ChatBars.saved, ChatBars.closeOnScroll, ChatBars.count, ChatBars.kinds, ChatBars.states, ChatBars.height, pinnedInBar);
        ChatLook.swipe.holds(ChatLook.swipeVibrate);
        Kept.deleted.holds(KeptFiles.on);
        AiSettings.key.holds(AiSettings.check, AiSettings.official);
        AiSettings.language.holds(AiSettings.languageName);
        Painting.button.holds(Painting.several);
        ForwardSheet.many.holds(ForwardSheet.confirm, ForwardSheet.tabs, ForwardSheet.categoryButton);
        ForwardSheet.tabs.holds(ForwardSheet.startTab, ForwardSheet.contactTab);
        TabLook.FORWARD.width.holds(TabLook.FORWARD.margin);
        Watch.tracker.holds(OnlineTimes.whose);
        InviteGuard.on.holds(InviteGuard.notify, InviteGuard.type);
        Ghost.on.holds(Ghost.what, AlwaysOnline.on);
        Ghost.what.holds(Ghost.answer);
        appLock.holds(PatternLook.APP.vibrate, PatternLook.APP.unseen, PatternLook.APP.noError, PatternLook.APP.size);
        LockSettings.lockSet.holds(LockSettings.lockOff, LockSettings.lockCode, LockSettings.lockFinger, LockSettings.quote);
        LockSettings.lockCode.holds(PatternLook.LOCKS.vibrate, PatternLook.LOCKS.unseen, PatternLook.LOCKS.noError, PatternLook.LOCKS.size);
        LockSettings.hiddenSet.holds(LockSettings.hiddenOff, LockSettings.hiddenCode, LockSettings.hiddenFinger, LockSettings.access, LockSettings.fakeName, LockSettings.noCode, LockSettings.inForward, LockSettings.notify, LockSettings.vibrate, LockSettings.sound);
        LockSettings.hiddenCode.holds(LockSettings.fullPage, PatternLook.HIDDEN.vibrate, PatternLook.HIDDEN.unseen, PatternLook.HIDDEN.noError, PatternLook.HIDDEN.size);
        HiddenAccounts.set.holds(HiddenAccounts.off, HiddenAccounts.code, HiddenAccounts.finger, HiddenAccounts.noCode, HiddenAccounts.notify, HiddenAccounts.onLeave);
        HiddenAccounts.code.holds(PatternLook.ACCOUNTS.vibrate, PatternLook.ACCOUNTS.unseen, PatternLook.ACCOUNTS.noError, PatternLook.ACCOUNTS.size);
    }
}
