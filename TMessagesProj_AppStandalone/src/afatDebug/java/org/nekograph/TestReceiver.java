package org.nekograph;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

import org.nekograph.core.Setting;
import org.nekograph.core.SettingsRegistry;
import org.nekograph.feature.download.DownloadItem;
import org.nekograph.feature.download.DownloadQueue;
import org.nekograph.feature.download.Downloads;
import org.nekograph.feature.download.QueueSettingsActivity;
import org.nekograph.feature.people.Watch;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Cells.Messages.ChatItemType;
import org.telegram.ui.ChatUsersActivity;
import org.telegram.ui.ContactsActivity;
import org.telegram.ui.DialogsActivity;
import org.telegram.ui.LaunchActivity;

import java.util.ArrayList;
import java.util.List;

/** Debug build only: opens pages and prepares data for tests. adb shell am broadcast -n .../org.nekograph.TestReceiver -a org.nekograph.TEST --es do page --es a downloads */
public final class TestReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        final String what = String.valueOf(intent.getStringExtra("do")), a = String.valueOf(intent.getStringExtra("a"));
        Proof.still(() -> {
            try {
                say(run(what, a, intent.getIntExtra("n", 0)));
            } catch (Throwable e) {
                Log.e("NekoTest", "FAILED " + what, e);
            }
        }, 30);
    }

    static String run(String what, String a, int n) throws Exception {
        final int account = UserConfig.selectedAccount;
        if (!"hints".equals(what)) org.nekograph.design.HintTest.quiet();
        switch (what) {
            case "page": {
                final BaseFragment top = LaunchActivity.getLastFragment();
                final BaseFragment page = "qpage".equals(a) ? new org.nekograph.feature.download.QueuePage(n == 0 ? DownloadQueue.MAIN : n) : "queues".equals(a) ? new org.nekograph.feature.download.QueueListActivity() : "queue".equals(a) ? new QueueSettingsActivity(Downloads.queue(n == 0 ? DownloadQueue.MAIN : n))
                        : "menu".equals(a) ? new org.nekograph.items.ItemSetActivity(org.nekograph.feature.chatlist.MainMenu.SET)
                        : "favorites".equals(a) ? new org.nekograph.feature.favorite.FavoriteChatsActivity()
                        : "timeline".equals(a) ? new org.nekograph.feature.timeline.TimelinePage()
                        : "hashtags".equals(a) ? new org.nekograph.feature.hashtag.HashtagsActivity()
                        : "changes".equals(a) ? new org.nekograph.feature.people.PersonEventsPage()
                        : "special".equals(a) ? new org.nekograph.feature.people.WatchPage(false)
                        : "tracker".equals(a) ? new org.nekograph.feature.people.WatchPage(true)
                        : "online".equals(a) ? org.nekograph.feature.people.ContactFilter.online()
                        : "finder".equals(a) ? new org.nekograph.feature.people.FinderPage()
                        : "drafts".equals(a) ? new org.nekograph.feature.drafts.DraftsActivity()
                        : "bubbles".equals(a) ? new org.nekograph.feature.bubble.StylePage(org.nekograph.feature.bubble.BubbleShape.style)
                        : "ticks".equals(a) ? new org.nekograph.feature.bubble.StylePage(org.nekograph.feature.bubble.Tick.style)
                        : "links".equals(a) ? new org.nekograph.feature.links.QuickLinksActivity()
                        : "accounts".equals(a) ? new org.nekograph.feature.account.AccountsPage()
                        : "servers".equals(a) ? new org.nekograph.feature.proxy.ServersPage()
                        : "passcode".equals(a) ? new org.telegram.ui.PasscodeActivity(org.telegram.ui.PasscodeActivity.TYPE_SETUP_CODE)
                        : "neko".equals(a) ? new NekoSettingsActivity() : new NekoSettingsActivity(SettingsRegistry.section(a), null);
                return "page " + a + " " + top.presentFragment(page);
            }
            // presses everything on the page a, see Finger
            case "finger":
                return Finger.run(account, a, n == 1);
            // from the first page of the settings through every entry
            case "walk":
                return WalkTest.run();
            case "set":
                SettingsRegistry.find(a).setting.set(n);
                return a + "=" + SettingsRegistry.find(a).setting.get();
            case "font":
                SettingsRegistry.find(a).setting.setText(account, n == 0 ? "" : n == 1 ? "=" : n == 2 ? "/system/fonts/DancingScript-Regular.ttf" : "/system/fonts/CutiveMono.ttf");
                return a;
            case "get": {
                final Setting s = SettingsRegistry.find(a).setting;
                return a + "=" + s.get() + " default=" + s.isDefault(account);
            }
            case "zones": {
                final StringBuilder b = new StringBuilder();
                for (List<org.nekograph.items.ItemSet.Item> zone : org.nekograph.feature.chatlist.MainMenu.SET.resolve()) {
                    for (org.nekograph.items.ItemSet.Item item : zone) b.append(item.key).append(' ');
                    b.append("| ");
                }
                return b + " saved=" + org.nekograph.feature.chatlist.MainMenu.SET.setting.getText(account);
            }
            case "text":
                org.nekograph.feature.chatlist.MainMenu.SET.setting.setText(account, a);
                return "ok";
            // a = key of the saved order, e.g. chat_menu; the entries named by "first" are shown at the top
            case "first":
                SettingsRegistry.find(a).setting.setText(account, "first,ai_bot");
                return "first";
            case "search":
                return "search " + a + " hits=" + SettingsRegistry.search(a).size();
            case "files": {
                final List<MessageObject> list = new ArrayList<>();
                for (int i = 1; i <= n; i++) list.add(message(account, i));
                final Downloads d = Downloads.get(account);
                d.whenLoaded(() -> {
                    final Downloads.AddResult r = d.add(DownloadQueue.MAIN, list);
                    say("files added=" + r.added + " existing=" + r.existing);
                });
                return "files";
            }
            // n messages of every kind in each of two chats, then the file manager
            case "media":
                for (int i : new int[]{3, 5}) media(account, -CHATS - i, n);
                MessagesStorage.getInstance(account).getStorageQueue().postRunnable(() -> org.telegram.messenger.AndroidUtilities.runOnUIThread(
                        () -> say("media opened " + LaunchActivity.getLastFragment().presentFragment(new org.nekograph.feature.files.FilesPage()))));
                return "media " + n;
            // people 1 and 2 are watched, then the server tells that they changed
            case "events":
                return events(account);
            // the profile of a chat with n messages of every kind
            case "profile":
                media(account, -CHATS - 3, n);
                return profile(account, -CHATS - 3);
            case "people":
                return people(account, a, n == 0 ? 12 : n);
            case "home":
                return home(account, n == 0 ? 24 : n, "tabs".equals(a));
            // hidden chats of that list; a = step of HiddenTest
            case "hiding":
                return org.nekograph.feature.lock.HiddenTest.run(account, a);
            // three made-up accounts, one of them gets hidden; a = step of HiddenAccountsTest
            case "hiding2":
                return org.nekograph.feature.lock.HiddenAccountsTest.run(a);
            // every second made-up chat goes to the archive, in memory only
            case "archive":
                return archive(account);
            // a = dialog id, n = how many messages
            case "chat":
                return chat(account, Long.parseLong(a), n == 0 ? 30 : n);
            // the same chat, its last two messages are a video and a round video, both from the pushed file
            case "copy":
                org.telegram.messenger.AndroidUtilities.addToClipboard(a);
                return "copied";
            // n = 1 blocks the person a on this phone only, 0 takes it back
            case "block": {
                final MessagesController mc = MessagesController.getInstance(account);
                if (n == 1) mc.blockePeers.put(Long.parseLong(a), 1); else mc.blockePeers.delete(Long.parseLong(a));
                org.telegram.messenger.NotificationCenter.getInstance(account).postNotificationName(org.telegram.messenger.NotificationCenter.blockedUsersDidLoad);
                return "blocked " + mc.blockePeers.size();
            }
            // opens the app file a, or this app's own
            case "apk": {
                final android.app.Activity page = LaunchActivity.instance;
                final java.io.File file = new java.io.File(a == null || a.isEmpty() ? page.getPackageCodePath() : a);
                if (n == 1) return "backup " + org.telegram.messenger.AndroidUtilities.openForView(file, "nekograph-2026-12-26.json", "application/json", page, null, false);
                return "apk " + org.telegram.messenger.AndroidUtilities.openForView(file, "Photo.apk", "application/vnd.android.package-archive", page, null, false);
            }
            // the names of app files and the addresses that the checks must know, and those they must leave alone
            case "checks":
                return org.nekograph.feature.files.AppCheckTest.names() + " " + org.nekograph.feature.links.LinkCheckTest.table();
            // the newest messages of the chat a are app files of every kind, n = 1: links
            case "risky":
                fill(account, Long.parseLong(a), QuestionsTest.LAST);
                if (n == 1) org.nekograph.feature.links.LinkCheckTest.fill(account, Long.parseLong(a));
                else org.nekograph.feature.files.AppCheckTest.fill(account, Long.parseLong(a));
                open(account, Long.parseLong(a));
                return "risky " + a;
            // opens these files one after another as the lists and the photo viewer do
            case "risks":
                return org.nekograph.feature.files.AppCheckTest.open(account, Long.parseLong(a));
            // opens addresses in every way there is; n = 1: how many are asked about with the switch off
            case "doors":
                return n == 1 ? org.nekograph.feature.links.LinkCheckTest.off() : org.nekograph.feature.links.LinkCheckTest.doors();
            // how one of these two went; n = 1: what is asked on the screen now
            case "asked":
                return n == 1 ? QuestionsTest.shown() : QuestionsTest.result();
            case "appstate":
                return org.nekograph.feature.files.AppCheckTest.state(account, a);
            case "apploads":
                return org.nekograph.feature.files.AppCheckTest.loads(account, Long.parseLong(a));
            // the file manager with the files of one chat
            case "chatfiles":
                return "files " + LaunchActivity.getLastFragment().presentFragment(new org.nekograph.feature.files.FilesPage(Long.parseLong(a), 0));
            case "article":
                return org.nekograph.feature.links.LinkCheckTest.article();
            case "pages":
                return org.nekograph.feature.links.LinkCheckTest.pages();
            // a = key, "none" or nothing, n = port of the made-up server
            case "claude":
                return org.nekograph.feature.ai.ClaudeTest.use(a, n);
            // a = a part of UzbekTest, else the table of words
            case "uzbek":
                return org.nekograph.feature.input.UzbekTest.run(account, a, n);
            // a = a part of Uzbek2Test, which says by itself how it went
            case "uzbek2":
                return org.nekograph.feature.input.Uzbek2Test.run(account, a, n);
            // the chats that the list on screen really shows
            case "names":
                return "names" + names(account, LaunchActivity.getLastFragment().getFragmentView());
            // locks the chat a or takes the lock off, without the questions
            case "lock":
                org.nekograph.feature.lock.ManyLocksTest.guard(account, Long.parseLong(a), false, !org.nekograph.feature.lock.Locks.isLocked(account, Long.parseLong(a)));
                return "lock " + a;
            // leaving the app, coming back, and what hidden accounts stay out of; a = steps with commas, e.g. section:1,pick:21
            case "away":
                return org.nekograph.feature.lock.AwayTest.run(a);
            // online times and the change log, step a
            case "people2":
                return org.nekograph.feature.people.PeopleTest.run(account, a);
            // the lists of people, parts of it with commas in a
            case "people3":
                return org.nekograph.feature.people.People3Test.run(account, a);
            // after "accounts": what comes for an account that is not open, and answers of the server
            case "people4":
                return org.nekograph.feature.people.People4Test.run(account);
            case "locks":
                return org.nekograph.feature.lock.ManyLocksTest.run(account, a);
            // the small additions, step a
            case "small":
                return SmallTest.run(account, a);
            // the hints that come once; n = 1 to 3 leaves one on the screen
            case "hints":
                return n == 0 ? org.nekograph.design.HintTest.run(account) : org.nekograph.design.HintTest.show(account, n);
            // the chat list, its tabs and its menus; a = part
            case "chatlist":
                return org.nekograph.feature.chatlist.ChatListTest.run(account, a);
            // the code of locked chats
            case "code":
                return n == 1 ? org.nekograph.feature.lock.LockTest.setAppCode(a) : org.nekograph.feature.lock.LockTest.setCode(a);
            // a = logic, chat, month, many (n messages), open, recap, refused
            case "stats":
                return org.nekograph.feature.stats.StatsTest.run(account, a, n);
            // n made-up accounts, only without a network: Telegram would log them out
            case "accounts":
                if (org.telegram.messenger.ApplicationLoader.isNetworkOnline()) return "accounts: network is on";
                for (int i = 0; i < n; i++) {
                    final UserConfig config = UserConfig.getInstance(i);
                    config.setCurrentUser(person(i, 21 + i, false));
                    config.loginTime = i + 1;
                    config.saveConfig(true);
                }
                org.nekograph.feature.notify.WaitTest.unasked();
                return "accounts " + UserConfig.getActivatedAccountsCount() + " selected " + UserConfig.selectedAccount;
            // after "accounts" with three: logging out of the last one, themes at night
            case "accounts4":
                return org.nekograph.feature.account.Accounts4Test.run();
            case "edited":
            case "deleted":
                return org.nekograph.feature.kept.KeptTest.update(account, what.equals("edited"));
            // a = a part of Kept2Test, n = the number of a made-up group
            case "kept2":
                return org.nekograph.feature.kept.Kept2Test.run(account, a, n);
            // a = a part of MessageTest
            case "message2":
                return org.nekograph.feature.message.MessageTest.run(account, a);
            case "glass":
                return org.nekograph.design.glass.GlassTest.open();
            // what the map on the screen shows; a = something else to do with it
            case "map":
                return org.nekograph.feature.map.MapTest.run(account, a);
            // a chat that forbids saving; n = 1: the whole chat, 0: each message
            case "protect":
                org.nekograph.feature.kept.ProtectedTest.fill(account, Long.parseLong(a), n == 1);
                open(account, Long.parseLong(a));
                return "protected " + a;
            // what the app would tell the server when it goes to the background
            case "status":
                return org.nekograph.feature.kept.KeptTest.leave(account);
            case "arrive":
                return org.nekograph.feature.kept.ProtectedTest.arrive(account);
            case "waiting":
                return org.nekograph.feature.kept.ProtectedTest.waiting(account, Long.parseLong(a));
            case "story":
                return org.nekograph.feature.kept.ProtectedTest.story(account, Long.parseLong(a), n == 1);
            // every kind of file in one chat. n: 0 protected and here, 1 protected and missing, 2 seen once, 3 nothing is forbidden
            case "kinds":
                org.nekograph.feature.download.SaveTest.fill(account, Long.parseLong(a), n);
                open(account, Long.parseLong(a));
                return "kinds " + n;
            case "save":
                return org.nekograph.feature.download.SaveTest.save(n == 1);
            case "come":
                return org.nekograph.feature.download.SaveTest.arrive(account, Long.parseLong(a), n);
            case "saved":
                return org.nekograph.feature.download.SaveTest.saved();
            case "copies":
                return org.nekograph.feature.download.SaveTest.copies(account, Long.parseLong(a), n == 1);
            case "queue":
                return org.nekograph.feature.download.SaveTest.queue(account);
            case "uploaded":
                return org.nekograph.feature.download.SaveTest.uploaded(account, n);
            case "cancel":
                return org.nekograph.feature.download.SaveTest.cancel(account, Long.parseLong(a), n);
            case "sends":
                return Proof.sends(account);
            case "typed":
                return org.nekograph.feature.download.SaveTest.typed(account, Long.parseLong(a));
            case "where":
                return org.nekograph.feature.download.SaveTest.where(n);
            case "once":
                return org.nekograph.feature.download.SaveTest.once(account, Long.parseLong(a));
            case "emptied":
                return org.nekograph.feature.download.SaveTest.emptied(account, Long.parseLong(a), n == 1);
            // n = 1: nobody may send files, voice and videos to the group a
            case "forbid":
                return org.nekograph.feature.download.SaveTest.forbid(account, Long.parseLong(a), n == 1);
            case "reopen":
                open(account, Long.parseLong(a));
                return "reopen " + a;
            case "toggle":
                return org.nekograph.design.glass.GlassTest.toggle();
            case "ghost":
                return org.nekograph.feature.kept.KeptTest.ghost(account);
            case "leaks":
                return org.nekograph.feature.ghost.GhostTest.run(account, a, n);
            case "export":
                return org.nekograph.feature.chatmenu.ExportTest.write(account);
            case "gif":
                clips(account, Long.parseLong(a), n, true);
                return "gif";
            case "clip":
                clips(account, Long.parseLong(a), n, false);
                return "clip " + a;
            // two fingers at a = x,y go apart to n percent of where they began
            case "pinch":
                return pinch(a.split(","), n);
            // n posts in each of two channels, the second one is the user's own
            case "posts":
                for (int i : new int[]{4, 8}) fill(account, -CHATS - i, n);
                return "posts " + n;
            case "tabs": {
                final StringBuilder b = new StringBuilder("tabs");
                for (MessagesController.DialogFilter f : MessagesController.getInstance(account).getDialogFilters()) b.append(' ').append(org.nekograph.feature.tabs.Tabs.key(f)).append('=').append(f.dialogs.size());
                return b.toString();
            }
            // a = names, with commas; the n-th chats of the list go into the first, the next n into the second, and so on
            // n = 1: as if somebody were logged in, only without a network
            case "signed":
                return org.nekograph.feature.notify.WaitTest.signed(n == 1);
            case "reach":
                return org.nekograph.feature.notify.WaitTest.reach();
            case "reports":
                return org.nekograph.core.NoReportsTest.run(account);
            case "categories":
                return org.nekograph.feature.categories.CategoriesTest.fill(account, a.split(","), n);
            case "category":
                org.nekograph.feature.categories.Categories.activate(account, n);
                return "category " + org.nekograph.feature.categories.Categories.title(n);
            // edits the newest own text of the chat on screen, however old it is
            case "edit": {
                final org.telegram.ui.ChatActivity chat = (org.telegram.ui.ChatActivity) org.telegram.ui.LaunchActivity.getLastFragment();
                for (org.telegram.messenger.MessageObject m : chat.messages) {
                    if (m.contentType != ChatItemType.MESSAGE || !m.isOut() || !m.isMediaEmpty()) continue;
                    chat.startEditingMessageObject(m);
                    return "edit " + m.getId();
                }
                return "edit nothing";
            }
            // stars the n newest messages of the chat on screen
            case "stars": {
                final org.telegram.ui.ChatActivity chat = (org.telegram.ui.ChatActivity) org.telegram.ui.LaunchActivity.getLastFragment();
                final java.util.List<org.telegram.messenger.MessageObject> marked = new java.util.ArrayList<>();
                for (org.telegram.messenger.MessageObject m : chat.messages) if (m.contentType == ChatItemType.MESSAGE && marked.size() < n) marked.add(m);
                org.nekograph.feature.favorite.FavoriteMessages.set(account, marked, true);
                return "stars " + marked.size();
            }
            case "favorite":
                org.nekograph.core.ChatFlags.set(account, java.util.Collections.singletonList(Long.parseLong(a)), org.nekograph.core.ChatFlags.FAVORITE, n != 0);
                return "favorite " + a;
            case "state": {
                final Downloads d = Downloads.get(account);
                final StringBuilder b = new StringBuilder("queues=" + Downloads.queues().size());
                for (DownloadQueue q : Downloads.queues()) {
                    b.append(" | ").append(q.id).append(' ').append(q.title()).append(" run=").append(d.isRunning(q.id)).append(" items=").append(d.items(q.id).size());
                    for (DownloadItem.State s : DownloadItem.State.values()) b.append(' ').append(s).append('=').append(d.count(q.id, s));
                }
                return b.toString();
            }
            // a = which one, see Proof.of
            case "proof":
                return Proof.of(account, a, n);
        }
        return "unknown " + what;
    }

    private static final long PEOPLE = 880_000_000L, CHATS = 990_000L, OWN_CHANNEL = -CHATS - 8;

    private static TLGen_User person(int account, int i, boolean contact) {
        return person(account, i, contact, false);
    }

    private static TLGen_User person(int account, int i, boolean contact, boolean mutual) {
        final TLGen_User_user u = new TLGen_User_user();
        u.id = PEOPLE + i;
        u.first_name = i % 10 == 9 ? "Robot " + i : "Person " + i;
        u.access_hash = i;
        u.username = "tester_" + i;
        u.flags |= 1 | 2 | 8;
        u.bot = i % 10 == 9;
        u.contact = contact;
        u.mutual_contact = mutual;
        u.status = i % 4 == 0 ? null : i % 4 == 1 ? new TLGen_UserStatus_userStatusRecently() : i % 4 == 2 ? new TLGen_UserStatus_userStatusLastMonth() : new TLGen_UserStatus_userStatusOnline();
        if (i % 4 == 3) u.status.expires = (int) (System.currentTimeMillis() / 1000) + 3600;
        if (u.status != null) u.flags |= 64;
        MessagesController.getInstance(account).putUser(u, false);
        return u;
    }

    private static String events(int account) {
        final TLGen_User one = person(account, 1, true), two = person(account, 2, true);
        person(account, 5, true);
        for (TLGen_User u : new TLGen_User[]{one, two}) {
            Watch.setSpecial(account, u.id, 3711);
            Watch.setTracked(account, u.id, true);
        }
        final int now = (int) (System.currentTimeMillis() / 1000);
        final ArrayList<TLGen_Update> all = new ArrayList<>();
        final TLGen_Update_updateUserName name = new TLGen_Update_updateUserName();
        name.user_id = one.id;
        name.first_name = "Renamed";
        name.last_name = "Person";
        final TLGen_Username login = new TLGen_Username();
        login.active = true;
        login.username = "new_name_1";
        name.usernames.add(login);
        all.add(name);
        final TLGen_Update_updateUserPhone phone = new TLGen_Update_updateUserPhone();
        phone.user_id = two.id;
        phone.phone = "12025550123";
        all.add(phone);
        final TLGen_Update_updatePeerBlocked blocked = new TLGen_Update_updatePeerBlocked();
        blocked.peer_id = new TLGen_Peer_peerUser();
        blocked.peer_id.user_id = two.id;
        blocked.blocked = true;
        all.add(blocked);
        for (int i = 0; i < 3; i++) {
            all.add(status(one.id, new TLGen_UserStatus_userStatusOnline(), now + 300));
            all.add(status(one.id, new TLGen_UserStatus_userStatusOffline(), now + 60 * (i + 1)));
        }
        all.add(status(two.id, new TLGen_UserStatus_userStatusOnline(), now + 300));
        final TLGen_Update_updateReadHistoryOutbox read = new TLGen_Update_updateReadHistoryOutbox();
        read.peer = new TLGen_Peer_peerUser();
        read.peer.user_id = one.id;
        read.max_id = 5;
        all.add(read);
        Utilities.stageQueue.postRunnable(() -> MessagesController.getInstance(account).processUpdateArray(all, null, null, false, 0));
        AndroidUtilities.runOnUIThread(() -> person(account, 5, true, true), 500);
        return "events " + all.size();
    }

    private static TLGen_Update status(long id, TLGen_UserStatus status, int expires) {
        final TLGen_Update_updateUserStatus u = new TLGen_Update_updateUserStatus();
        u.user_id = id;
        u.status = status;
        u.status.expires = expires;
        return u;
    }

    /** kind 0 group, 1 channel */
    private static TLGen_Chat chat(int account, int i, int kind, boolean admin) {
        final TLGen_Chat_channel c = new TLGen_Chat_channel();
        c.id = CHATS + i;
        c.title = (kind == 0 ? "Test group " : "Test channel ") + i;
        c.megagroup = kind == 0;
        c.broadcast = kind == 1;
        c.access_hash = i;
        c.flags |= 8192;
        c.photo = new TLRPC.TL_chatPhotoEmpty();
        c.date = 1766600000;
        if (admin) {
            c.creator = true;
            c.flags |= 1;
        }
        MessagesController.getInstance(account).putChat(c, false);
        return c;
    }

    private static String people(int account, String a, int n) {
        final BaseFragment top = LaunchActivity.getLastFragment();
        if ("contacts".equals(a)) {
            final ContactsController cc = ContactsController.getInstance(account);
            cc.contacts.clear();
            cc.contactsDict.clear();
            cc.usersSectionsDict.clear();
            cc.sortedUsersSectionsArray.clear();
            final ArrayList<TLGen_Contact> section = new ArrayList<>();
            for (int i = 1; i <= n; i++) {
                final TLGen_Contact c = new TLGen_Contact();
                c.user_id = person(account, i % 10 == 9 ? i + 101 : i, true).id;
                section.add(c);
                cc.contacts.add(c);
                cc.contactsDict.put(c.user_id, c);
            }
            cc.usersSectionsDict.put("P", section);
            cc.sortedUsersSectionsArray.add("P");
            return "contacts " + top.presentFragment(new ContactsActivity(null));
        }
        final TLGen_Chat_chat group = new TLGen_Chat_chat();
        group.id = 990001;
        group.title = "Test group";
        group.photo = new TLRPC.TL_chatPhotoEmpty();
        group.participants_count = n;
        group.creator = true;
        group.flags |= 1;
        MessagesController.getInstance(account).putChat(group, false);
        final TLGen_ChatFull_chatFull full = new TLGen_ChatFull_chatFull();
        full.id = group.id;
        full.participants = new TLGen_ChatParticipants_chatParticipants();
        full.participants.chat_id = group.id;
        for (int i = 1; i <= n; i++) {
            final TLRPC.ChatParticipant p = i == 1 ? new TLRPC.TL_chatParticipantCreator() : i == 2 ? new TLRPC.TL_chatParticipantAdmin() : new TLRPC.TL_chatParticipant();
            p.user_id = person(account, i, false).id;
            p.inviter_id = PEOPLE + 1;
            p.date = 1766600000;
            full.participants.participants.add(p);
        }
        final android.os.Bundle args = new android.os.Bundle();
        args.putLong("chat_id", group.id);
        args.putInt("type", ChatUsersActivity.TYPE_USERS);
        final ChatUsersActivity page = new ChatUsersActivity(args);
        page.setInfo(full);
        return "members " + top.presentFragment(page);
    }

    private static String names(int account, android.view.View view) {
        if (!view.isShown()) return "";
        if (view instanceof org.telegram.ui.Cells.DialogCell) return " [" + org.telegram.messenger.DialogObject.getName(account, ((org.telegram.ui.Cells.DialogCell) view).getDialogId()) + "]";
        final StringBuilder all = new StringBuilder();
        for (int i = 0; view instanceof android.view.ViewGroup && i < ((android.view.ViewGroup) view).getChildCount(); i++) all.append(names(account, ((android.view.ViewGroup) view).getChildAt(i)));
        return all.toString();
    }

    /** Without the page that explains the archive the first time. */
    public static void knowsArchive() {
        MessagesController.getGlobalMainSettings().edit().putBoolean("archivehint", false).commit();
    }

    private static String archive(int account) {
        final MessagesController mc = MessagesController.getInstance(account);
        for (int i = 0; i < mc.getAllDialogs().size(); i += 2) mc.getAllDialogs().get(i).folder_id = 1;
        mc.sortDialogs(null);
        final Bundle args = new Bundle();
        args.putInt("folderId", 1);
        knowsArchive();
        return "archive " + mc.getDialogs(1).size() + " " + LaunchActivity.getLastFragment().presentFragment(new DialogsActivity(args));
    }

    /** A chat list of made-up people, bots, groups and channels, in memory and in the database (the counters read it there). */
    private static String home(int account, int n, boolean tabs) {
        final MessagesController mc = MessagesController.getInstance(account);
        final ArrayList<TLGen_User> users = new ArrayList<>();
        final ArrayList<TLGen_Chat> chats = new ArrayList<>();
        final ArrayList<TLGen_Dialog> dialogs = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            final TLGen_Dialog_dialog d = new TLGen_Dialog_dialog();
            if (i % 4 == 1 || i % 4 == 2 || i % 10 == 9) {
                final TLGen_User u = person(account, i, i % 3 != 0);
                users.add(u);
                d.id = u.id;
                d.peer = new TLGen_Peer_peerUser();
                d.peer.user_id = u.id;
            } else {
                final TLGen_Chat c = chat(account, i, i % 4 == 3 ? 0 : 1, i % 8 == 0);
                chats.add(c);
                d.id = -c.id;
                d.peer = new TLGen_Peer_peerChannel();
                d.peer.channel_id = c.id;
            }
            d.unread_count = i % 3 == 0 ? i : 0;
            d.top_message = 1;
            d.last_message_date = 1766600000 - i * 4000;
            d.notify_settings = new TLGen_PeerNotifySettings_peerNotifySettings();
            final TLRPC.TL_message m = new TLRPC.TL_message();
            m.id = 1;
            m.date = d.last_message_date;
            m.dialog_id = d.id;
            m.peer_id = d.peer;
            m.from_id = d.peer;
            m.message = "Message number " + i;
            m.media = new TLRPC.TL_messageMediaEmpty();
            final ArrayList<MessageObject> messages = new ArrayList<>();
            messages.add(new MessageObject(account, m, false, false));
            mc.dialogMessage.put(d.id, messages);
            // the first load of the list reads the last messages from the database
            final TLGen_messages_Messages_messages last = new TLGen_messages_Messages_messages();
            last.messages.add(m);
            MessagesStorage.getInstance(account).putMessages(last, d.id, -1, 0, false, 0, 0);
            if (mc.dialogs_dict.get(d.id) != null) mc.getAllDialogs().remove(mc.dialogs_dict.get(d.id));
            mc.dialogs_dict.put(d.id, d);
            mc.getAllDialogs().add(d);
            dialogs.add(d);
        }
        if (mc.dialogFiltersById.get(2) == null) {
            mc.dialogFilters.clear();
            mc.dialogFiltersById.clear();
            final MessagesController.DialogFilter all = new MessagesController.DialogFilter();
            all.name = "ALL_CHATS";
            final MessagesController.DialogFilter work = new MessagesController.DialogFilter();
            work.id = 2;
            work.order = 1;
            work.name = "Work";
            work.alwaysShow.add(dialogs.get(0).id);
            work.alwaysShow.add(dialogs.get(2).id);
            for (MessagesController.DialogFilter f : new MessagesController.DialogFilter[]{all, work}) {
                mc.dialogFilters.add(f);
                mc.dialogFiltersById.put(f.id, f);
            }
        }
        mc.dialogFiltersLoaded = true;
        mc.dialogsLoaded = true;
        // pictures of the hidden section
        org.telegram.messenger.SharedConfig.allowScreenCapture = true;
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.putUsersAndChats(users, chats, true, true);
        storage.getStorageQueue().postRunnable(() -> {
            try {
                for (TLGen_Dialog d : dialogs) {
                    storage.getDatabase().executeFast("REPLACE INTO dialogs(did, date, unread_count, last_mid, inbox_max, outbox_max, last_mid_i, unread_count_i, pts, date_i, pinned, flags, folder_id, data, unread_reactions, last_mid_group, ttl_period, unread_poll_votes) VALUES("
                            + d.id + "," + d.last_message_date + "," + d.unread_count + ",1,0,0,0,0,0,0,0,0,0,NULL,0,NULL,0,0)").stepThis().dispose();
                }
                say("home saved " + dialogs.size());
            } catch (Exception e) {
                Log.e("NekoTest", "FAILED home", e);
            }
        });
        mc.sortDialogs(null);
        final boolean ok = LaunchActivity.getLastFragment().presentFragment(tabs ? new org.telegram.ui.MainTabsActivity() : new DialogsActivity(null));
        org.telegram.messenger.NotificationCenter.getInstance(account).postNotificationName(org.telegram.messenger.NotificationCenter.dialogsNeedReload);
        return "home " + ok;
    }

    /** Texts, links and files for a chat of the made-up list. */
    public static void fill(int account, long dialog, int n) {
        final TLGen_messages_Messages_messages list = new TLGen_messages_Messages_messages();
        final boolean post = dialog < 0 && ChatObject.isChannelAndNotMegaGroup(MessagesController.getInstance(account).getChat(-dialog));
        for (int i = n; i >= 1; i--) {
            final TLRPC.Message m = i % 4 == 0 ? message(account, i).messageOwner : new TLRPC.TL_message();
            m.id = i;
            m.date = 1766600000 - (n - i) * 60;
            m.dialog_id = dialog;
            m.peer_id = MessagesController.getInstance(account).getPeer(dialog);
            m.from_id = new TLGen_Peer_peerUser();
            m.out = i % 6 == 2;
            m.from_id.user_id = m.out ? UserConfig.getInstance(account).getClientUserId() : dialog > 0 ? dialog : PEOPLE + 1 + i % 3;
            if (m.out) m.flags |= 2;
            m.flags |= 256;
            if (post) {
                m.post = true;
                m.out = false;
                m.from_id = m.peer_id;
            }
            if (i % 4 != 0) {
                m.message = (post && dialog == OWN_CHANNEL ? "Mine: " : "") + (i % 4 == 1 ? "Message " + i + " with a link https://example.com/page" + i : i % 4 == 2 ? "Short " + i
                        : "Message " + i + " is longer, so that it takes several lines and shows how the bubble looks when there is more to read in it.");
                if (i % 9 == 0 || i % 9 == 8) m.message += new String(new char[6]).replace("\0", " And it goes on with one more sentence, because a really long message has to be cut.");
                m.media = new TLRPC.TL_messageMediaEmpty();
            }
            if (i % 5 == 0) {
                m.edit_date = m.date + 30;
                m.flags |= 32768;
            }
            list.messages.add(m);
        }
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.putMessages(list, dialog, -1, 0, false, 0, 0);
        final MessagesController mc = MessagesController.getInstance(account);
        final TLGen_Dialog d = mc.dialogs_dict.get(dialog);
        if (d != null) {
            d.unread_count = 0;
            d.top_message = d.read_inbox_max_id = d.read_outbox_max_id = n;
        }
        mc.dialogs_read_inbox_max.put(dialog, n);
        if (dialog < 0) mc.getChat(-dialog).creator = !post || dialog == OWN_CHANNEL;
        storage.getStorageQueue().postRunnable(() -> {
            try {
                storage.getDatabase().executeFast("UPDATE dialogs SET unread_count = 0, last_mid = " + n + ", inbox_max = " + n + ", outbox_max = " + n + " WHERE did = " + dialog).stepThis().dispose();
            } catch (Exception e) {
                Log.e("NekoTest", "FAILED chat", e);
            }
        });
    }

    private static void clips(int account, long dialog, int n, boolean gif) {
        fill(account, dialog, n);
        final TLGen_messages_Messages_messages list = new TLGen_messages_Messages_messages();
        for (int i = 0; i < 2; i++) {
            final TLRPC.Message m = message(account, 60 + i).messageOwner;
            m.id = n - i;
            m.date = 1766600000 - i * 60;
            m.dialog_id = dialog;
            m.peer_id = MessagesController.getInstance(account).getPeer(dialog);
            m.from_id = new TLGen_Peer_peerUser();
            m.from_id.user_id = PEOPLE + 1;
            final TLRPC.Document doc = m.media.document;
            doc.mime_type = "video/mp4";
            doc.attributes.clear();
            final TLRPC.TL_documentAttributeVideo video = new TLRPC.TL_documentAttributeVideo();
            video.w = i == 0 ? 640 : 360;
            video.h = 360;
            video.duration = 12;
            video.round_message = i == 1 && !gif;
            video.supports_streaming = true;
            doc.attributes.add(video);
            if (gif) doc.attributes.add(new TLRPC.TL_documentAttributeAnimated());
            final java.io.File folder = org.telegram.messenger.ApplicationLoader.applicationContext.getExternalFilesDir(null);
            final TLRPC.TL_photoCachedSize picture = new TLRPC.TL_photoCachedSize();
            picture.type = "m";
            picture.w = 320;
            picture.h = i == 0 ? 180 : 320;
            picture.location = new TLRPC.TL_fileLocationToBeDeprecated();
            try {
                picture.bytes = java.nio.file.Files.readAllBytes(new java.io.File(folder, "clip.jpg").toPath());
                final java.io.File file = org.telegram.messenger.FileLoader.getInstance(account).getPathToAttach(doc, true);
                org.telegram.messenger.AndroidUtilities.copyFile(new java.io.File(folder, "clip.mp4"), file);
                final java.io.File other = org.telegram.messenger.FileLoader.getInstance(account).getPathToAttach(doc, false);
                if (!other.equals(file)) org.telegram.messenger.AndroidUtilities.copyFile(file, other);
                doc.size = file.length();
            } catch (Exception e) {
                Log.e("NekoTest", "FAILED clip", e);
            }
            doc.thumbs.add(picture);
            doc.flags |= 1;
            list.messages.add(m);
        }
        MessagesStorage.getInstance(account).putMessages(list, dialog, -1, 0, false, 0, 0);
        open(account, dialog);
    }

    private static String pinch(String[] at, int percent) {
        final float x = Float.parseFloat(at[0]), y = Float.parseFloat(at[1]);
        final android.view.View root = LaunchActivity.instance.getWindow().getDecorView();
        final long down = android.os.SystemClock.uptimeMillis();
        final int second = android.view.MotionEvent.ACTION_POINTER_DOWN | 1 << android.view.MotionEvent.ACTION_POINTER_INDEX_SHIFT;
        touch(root, down, android.view.MotionEvent.ACTION_DOWN, 1, x, y, 100);
        touch(root, down, second, 2, x, y, 100);
        for (int i = 1; i <= 10; i++) touch(root, down, android.view.MotionEvent.ACTION_MOVE, 2, x, y, 100 + (percent - 100) * i / 10f);
        say("text size while pinching " + org.telegram.messenger.SharedConfig.fontSize);
        root.postDelayed(() -> {
            touch(root, down, android.view.MotionEvent.ACTION_POINTER_UP | 1 << android.view.MotionEvent.ACTION_POINTER_INDEX_SHIFT, 2, x, y, percent);
            touch(root, down, android.view.MotionEvent.ACTION_UP, 1, x, y, percent);
            say("text size " + org.telegram.messenger.SharedConfig.fontSize);
        }, 4000);
        return "pinch";
    }

    private static void touch(android.view.View root, long down, int action, int fingers, float x, float y, float percent) {
        final android.view.MotionEvent.PointerProperties[] ids = new android.view.MotionEvent.PointerProperties[fingers];
        final android.view.MotionEvent.PointerCoords[] places = new android.view.MotionEvent.PointerCoords[fingers];
        for (int i = 0; i < fingers; i++) {
            ids[i] = new android.view.MotionEvent.PointerProperties();
            ids[i].id = i;
            ids[i].toolType = android.view.MotionEvent.TOOL_TYPE_FINGER;
            places[i] = new android.view.MotionEvent.PointerCoords();
            places[i].x = i == 0 ? x : x + 200 * percent / 100;
            places[i].y = y;
            places[i].pressure = places[i].size = 1;
        }
        final android.view.MotionEvent e = android.view.MotionEvent.obtain(down, android.os.SystemClock.uptimeMillis(), action, fingers, ids, places, 0, 0, 1, 1, 0, 0, android.view.InputDevice.SOURCE_TOUCHSCREEN, 0);
        root.dispatchTouchEvent(e);
        e.recycle();
    }

    private static String chat(int account, long dialog, int n) {
        fill(account, dialog, n);
        open(account, dialog);
        return "chat " + dialog;
    }

    public static void open(int account, long dialog) {
        final android.os.Bundle args = new android.os.Bundle();
        args.putLong(dialog > 0 ? "user_id" : "chat_id", Math.abs(dialog));
        final BaseFragment top = LaunchActivity.getLastFragment();
        MessagesStorage.getInstance(account).getStorageQueue().postRunnable(() -> org.telegram.messenger.AndroidUtilities.runOnUIThread(
                () -> say("chat opened " + (top != null && top.presentFragment(new org.telegram.ui.ChatActivity(args))))));
    }

    private static void media(int account, long dialog, int n) {
        final TLGen_messages_Messages_messages list = new TLGen_messages_Messages_messages();
        for (int i = 1; i <= n * 8; i++) {
            final TLRPC.Message m = message(account, i).messageOwner;
            m.date = 1766600000 - i * 40_000;
            m.dialog_id = dialog;
            m.peer_id = MessagesController.getInstance(account).getPeer(dialog);
            m.from_id = new TLGen_Peer_peerUser();
            m.from_id.user_id = PEOPLE + 1 + i % 3;
            final TLRPC.Document doc = m.media.document;
            doc.id = 700000 - dialog * 1000 + i;
            final TLRPC.DocumentAttribute kind;
            switch (i % 8) {
                case 0:
                    m.media = new TLRPC.TL_messageMediaPhoto();
                    m.media.flags |= 1;
                    m.media.photo = new TLRPC.TL_photo();
                    m.media.photo.id = doc.id;
                    m.media.photo.file_reference = new byte[0];
                    final TLRPC.TL_photoSize size = new TLRPC.TL_photoSize();
                    size.type = "x";
                    size.w = 800;
                    size.h = 600;
                    size.size = 90000;
                    size.location = new TLRPC.TL_fileLocationToBeDeprecated();
                    size.location.volume_id = -m.media.photo.id; // as Telegram numbers it when it reads the message
                    size.location.local_id = 'x';
                    m.media.photo.sizes.add(size);
                    picture(account, m);
                    break;
                case 1:
                case 2:
                case 3:
                    doc.mime_type = "video/mp4";
                    kind = new TLRPC.TL_documentAttributeVideo();
                    kind.w = 640;
                    kind.h = 360;
                    kind.duration = 10 + i;
                    kind.round_message = i % 8 == 3;
                    doc.attributes.add(kind);
                    if (i % 8 == 2) doc.attributes.add(new TLRPC.TL_documentAttributeAnimated());
                    break;
                case 4:
                case 5:
                    doc.mime_type = i % 8 == 4 ? "audio/ogg" : "audio/mpeg";
                    kind = new TLRPC.TL_documentAttributeAudio();
                    kind.duration = 60 + i;
                    kind.voice = i % 8 == 4;
                    kind.title = "Song " + i;
                    kind.performer = "Singer " + i % 5;
                    kind.flags |= 3;
                    doc.attributes.add(kind);
                    break;
                case 6:
                    m.message = "https://example.com/page" + i;
                    m.media = new TLRPC.TL_messageMediaEmpty();
                    final TLRPC.TL_messageEntityUrl url = new TLRPC.TL_messageEntityUrl();
                    url.length = m.message.length();
                    m.entities.add(url);
                    m.flags |= 128;
                    break;
            }
            list.messages.add(m);
        }
        MessagesStorage.getInstance(account).putMessages(list, dialog, -1, 0, false, 0, 0);
    }

    /** Photos and videos are also kept as lists of their own, and every list has its count, as after an answer of the server. */
    private static String profile(int account, long dialog) {
        final TLGen_Chat own = MessagesController.getInstance(account).getChat(-dialog);
        if (own != null) own.creator = true;
        final MessagesStorage storage = MessagesStorage.getInstance(account);
        storage.getStorageQueue().postRunnable(() -> {
            try {
                for (String sql : new String[]{
                        "REPLACE INTO media_v4 SELECT mid, uid, date, 6, data FROM media_v4 WHERE type = 0 AND mid % 8 = 0 AND uid = ",
                        "REPLACE INTO media_v4 SELECT mid, uid, date, 7, data FROM media_v4 WHERE type = 0 AND mid % 8 = 1 AND uid = "}) {
                    storage.getDatabase().executeFast(sql + dialog).stepThis().dispose();
                }
                for (int type = 0; type < 9; type++) {
                    storage.getDatabase().executeFast("REPLACE INTO media_counts_v2 SELECT " + dialog + ", " + type + ", COUNT(*), 0 FROM media_v4 WHERE type = " + type + " AND uid = " + dialog).stepThis().dispose();
                }
            } catch (Exception e) {
                say("profile failed " + e);
            }
            final android.os.Bundle args = new android.os.Bundle();
            args.putLong("chat_id", -dialog);
            org.telegram.messenger.AndroidUtilities.runOnUIThread(() -> say("profile opened " + LaunchActivity.getLastFragment().presentFragment(new org.telegram.ui.ProfileActivity(args) {
                @Override
                public boolean onFragmentCreate() {
                    final boolean ok = super.onFragmentCreate();
                    myProfile = false; // without an account every group has the same user number as me: 0
                    return ok;
                }
            })));
        });
        return "profile " + dialog;
    }

    /** The pictures are really on the phone when the script has put qr.jpg into the folder of the app. */
    private static void picture(int account, TLRPC.Message m) {
        final java.io.File own = new java.io.File(org.telegram.messenger.ApplicationLoader.applicationContext.getExternalFilesDir(null), "qr.jpg");
        try {
            if (own.exists()) org.telegram.messenger.AndroidUtilities.copyFile(own, org.telegram.messenger.FileLoader.getInstance(account).getPathToMessage(m));
        } catch (Exception e) {
            say("picture failed " + e);
        }
    }

    public static MessageObject message(int account, int i) {
        final TLRPC.TL_message m = new TLRPC.TL_message();
        m.id = i;
        m.date = 1766600000 + i;
        m.peer_id = new TLGen_Peer_peerUser();
        m.peer_id.user_id = 777000;
        m.from_id = m.peer_id;
        m.dialog_id = 777000;
        m.message = "";
        final TLRPC.TL_document doc = new TLRPC.TL_document();
        doc.id = 900000 + i;
        doc.dc_id = 2;
        doc.size = i * 7_340_032L;
        doc.file_reference = new byte[0];
        doc.mime_type = i % 3 == 0 ? "video/mp4" : i % 3 == 1 ? "application/pdf" : "application/zip";
        final TLRPC.TL_documentAttributeFilename name = new TLRPC.TL_documentAttributeFilename();
        name.file_name = (i % 3 == 0 ? "Holiday video " + i + ".mp4" : i % 3 == 1 ? "Lecture notes with a rather long name for one line, part " + i + ".pdf" : "Archive " + i + ".zip");
        doc.attributes.add(name);
        final TLRPC.TL_messageMediaDocument media = new TLRPC.TL_messageMediaDocument();
        media.flags |= 1;
        media.document = doc;
        m.media = media;
        m.flags |= 512 | 256;
        return new MessageObject(account, m, false, false);
    }

    private static void say(String text) {
        Log.i("NekoTest", text);
    }
}
