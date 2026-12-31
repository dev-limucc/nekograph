package org.nekograph.feature.people;

import static org.telegram.messenger.LocaleController.getString;

import android.app.NotificationManager;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.service.notification.StatusBarNotification;
import android.view.View;

import org.nekograph.Check;
import org.nekograph.Proof;
import org.nekograph.core.NekoDb;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.lock.Gate;
import org.nekograph.feature.lock.ManyLocksTest;
import org.nekograph.feature.profile.AccountAge;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.Vector;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.SimpleActionBarMenuItem;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.ProfileActivity;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Online times and the change log with made-up people: what the server would tell goes in, the rows of the database are compared. */
public final class PeopleTest {

    private static final int START = 1766600000;
    /** 880000001 to 880000024 belong to the made-up chat list. */
    private static final long LIST = 880_000_000L, FIRST = LIST + 100, PROFILE = LIST + 5, TALK = LIST + 2;

    /**
     * What is told, in seconds from START: "+t" online at t, "-t@s" last seen at t and told at s, "?t" only "recently".
     * Then the rows, newest first: start-end(last known moment), "?" when nobody saw the end.
     */
    private static final String[][] TIMES = {
            {"online twice within 6 minutes is one time", "+0 +300 -480@500", "0-480(480)"},
            {"online again after 7 minutes is a new time", "+0 +420", "420-?(420) 0-?(0)"},
            {"\"recently\" within 6 minutes ends the time", "+0 ?240", "0-240(240)"},
            {"\"recently\" after 10 minutes says nothing about the end", "+0 ?600", "0-?(0)"},
            {"last seen without a beginning is a point", "-0@5000", "0-0(0)"},
            {"the same last seen again is no new point", "-0 -30", "0-0(0)"},
            {"another last seen is a new point", "-0 -600", "600-600(600) 0-0(0)"},
            {"an end that was missed is a point", "+0 -450@480", "450-450(450) 0-?(0)"},
            {"last seen a little before the newest online", "+0 +300 -290@310", "0-290(290)"},
            {"a last seen from before the beginning that comes late does not end the time", "+120 -0@125", "120-?(120)"},
            {"after more than a minute it does", "+300 -100@400", "300-300(300)"},
            {"the same online again after the end is no new time", "+0 -60 +0@70", "0-60(60)"},
            {"a newer online after the end is one", "+0 -60 +90", "90-?(90) 0-60(60)"},
            {"\"recently\" alone is nothing", "?0", ""}};

    /** The same with a restart of the app after the second column. */
    private static final String[][] RESTART = {
            {"a time goes on after a restart", "+0", "+200 -250@260", "0-250(250)"},
            {"a time that is too old stays open after a restart", "+0", "+1000", "1000-?(1000) 0-?(0)"},
            {"the same last seen after a restart is no new point", "-0", "-0", "0-0(0)"}};

    private PeopleTest() {
    }

    public static String run(int account, String step) {
        switch (step) {
            case "times":
                times(account);
                for (int i = 0; i < RESTART.length; i++) watch(account, FIRST + 80 + i, RESTART[i][1]);
                break;
            case "after":
                after(account);
                break;
            case "log":
                everybody(account);
                log(account);
                // it keeps the database busy for a while
                later(1600, PeopleTest::newest);
                break;
            case "pages":
                pages(account);
                break;
            case "profile":
                profile(account);
                break;
            case "told":
                return told(account).run();
            case "notices":
                return notices(account).run();
            case "clear":
                return clear(account).run();
            case "old":
                old(account);
                break;
            case "again":
                return again(account).run();
            default:
                return "unknown " + step;
        }
        return step;
    }

    private static int now(int account) {
        return ConnectionsManager.getInstance(account).getCurrentTime();
    }

    private static void later(int delay, Runnable step) {
        AndroidUtilities.runOnUIThread(step, delay);
    }

    // region times

    private static void watch(int account, long person, String news) {
        Watch.setTracked(account, person, true);
        feed(account, person, START, news);
    }

    private static void feed(int account, long person, int zero, String news) {
        for (String one : news.split(" ")) {
            final String[] part = one.substring(1).split("@");
            final int at = zero + Integer.parseInt(part[0]), told = part.length == 1 ? at : zero + Integer.parseInt(part[1]);
            OnlineTimes.status(account, person, one.charAt(0) == '?' ? new TLGen_UserStatus_userStatusRecently() : status(one.charAt(0) == '+', at), told);
        }
    }

    private static TLGen_UserStatus status(boolean online, int at) {
        final TLGen_UserStatus status = online ? new TLGen_UserStatus_userStatusOnline() : new TLGen_UserStatus_userStatusOffline();
        status.expires = online ? at + 300 : at;
        return status;
    }

    private static void rows(int account, long person, Consumer<String> got) {
        OnlineTimes.load(account, person, all -> {
            final StringBuilder b = new StringBuilder();
            for (OnlineTimes.Period p : all) b.append(b.length() == 0 ? "" : " ").append(p.start - START).append('-').append(p.end == 0 ? "?" : String.valueOf(p.end - START)).append('(').append(p.seen - START).append(')');
            got.accept(b.toString());
        });
    }

    private static void times(int account) {
        final long stranger = FIRST + 50, often = FIRST + 51, update = FIRST + 60, user = FIRST + 61;
        for (int i = 0; i < TIMES.length; i++) watch(account, FIRST + i, TIMES[i][1]);
        feed(account, stranger, START, "+0 -100");
        Watch.setTracked(account, often, true);
        for (int i = 0; i < 203; i++) feed(account, often, START, "-" + i * 600);
        // the way of the server: an update, and a status inside a fresh user
        Watch.setTracked(account, update, true);
        Watch.setTracked(account, user, true);
        send(account, online(account, update));
        final TLGen_User fresh = person(61, "Fresh", "fresh_61", false);
        fresh.status = status(true, now(account));
        MessagesController.getInstance(account).putUser(fresh, false);
        later(800, () -> {
            for (int i = 0; i < TIMES.length; i++) {
                final String[] one = TIMES[i];
                rows(account, FIRST + i, got -> Check.same(one[0], one[2], got));
            }
            rows(account, stranger, got -> Check.same("nothing is kept of a person who is not on the list", "", got));
            OnlineTimes.load(account, often, all -> Check.same("200 times are kept, the newest", "200 from 1800 to 121200", all.size() + " from " + (all.get(all.size() - 1).start - START) + " to " + (all.get(0).start - START)));
            for (long person : new long[]{update, user}) OnlineTimes.load(account, person, all -> Check.shows(person == update ? "an update of the server is a time" : "the status of a fresh user is a time", all.isEmpty() ? "" : OnlineTimes.describe(all.get(0), now(account)), "online now", true));
        });
        later(1200, () -> {
            for (long person = FIRST; person <= user; person++) if (Watch.of(account, person).trackedSince != 0) Watch.setTracked(account, person, false);
            rows(account, FIRST, got -> Check.same("\"Stop tracking\" deletes the times", "", got));
        });
        texts();
        Check.same("asks: in front, in front and hidden, no answer yet, in the background", "0 45 900 900", OnlineTimes.every(true, false, false) + " " + OnlineTimes.every(true, true, false) + " " + OnlineTimes.every(true, true, true) + " " + OnlineTimes.every(false, false, false));
    }

    private static void texts() {
        final String from = time(START), until = time(START + 900);
        Check.same("a whole time", from + " \u2013 " + until + " (15 min)", OnlineTimes.describe(new OnlineTimes.Period(1, START, START + 900, START + 900), START + 5000));
        Check.same("the end is not known", from + " \u2013 ~" + until + " (15 min)", OnlineTimes.describe(new OnlineTimes.Period(1, START, 0, START + 900), START + 5000));
        Check.same("still online", from + " \u2013 online now", OnlineTimes.describe(new OnlineTimes.Period(1, START, 0, START + 900), START + 1000));
        Check.same("only last seen", from + " \u2013 last seen", OnlineTimes.describe(new OnlineTimes.Period(1, START, START, START), START + 5000));
        Check.same("less than a minute", from + " \u2013 " + time(START + 20) + " (1 min)", OnlineTimes.describe(new OnlineTimes.Period(1, START, START + 20, START + 20), START + 5000));
    }

    private static String time(int seconds) {
        return LocaleController.getInstance().getFormatterDay().format(seconds * 1000L);
    }

    private static void after(int account) {
        // the list of people comes from the database first
        Watch.ALL.of(account);
        later(500, () -> {
            for (int i = 0; i < RESTART.length; i++) feed(account, FIRST + 80 + i, START, RESTART[i][2]);
        });
        later(1300, () -> {
            for (int i = 0; i < RESTART.length; i++) {
                final String[] one = RESTART[i];
                rows(account, FIRST + 80 + i, got -> Check.same(one[0], one[3], got));
            }
            for (int i = 0; i < RESTART.length; i++) Watch.setTracked(account, FIRST + 80 + i, false);
        });
    }

    private static void everybody(int account) {
        final MessagesController mc = MessagesController.getInstance(account);
        final long contact = FIRST + 70, stranger = FIRST + 71, chat = LIST + 2, bot = LIST + 9;
        mc.putUser(person(70, "Contact", "contact_70", true), false);
        mc.putUser(person(71, "Stranger", "stranger_71", false), false);
        final TLGen_Contact row = new TLGen_Contact();
        row.user_id = contact;
        ContactsController.getInstance(account).contactsDict.put(contact, row);
        OnlineTimes.whose.set(1);
        for (long person : new long[]{contact, stranger, chat, bot}) feed(account, person, START, "+0");
        later(700, () -> {
            rows(account, contact, got -> Check.same("everybody: a contact", "0-?(0)", got));
            rows(account, chat, got -> Check.same("everybody: a person with a chat", "0-?(0)", got));
            rows(account, stranger, got -> Check.same("everybody: not a stranger", "", got));
            rows(account, bot, got -> Check.same("everybody: not a bot", "", got));
            Watch.setTracked(account, contact, true);
            Watch.setTracked(account, contact, false);
            rows(account, contact, got -> Check.same("everybody: the times of a contact who leaves the list stay", "0-?(0)", got));
        });
        later(1000, () -> {
            OnlineTimes.whose.set(0);
            Check.same("kept times stay in the profile when nobody writes them any more", true, OnlineTimes.isKnown(account, chat));
            OnlineTimes.delete(account, contact);
            OnlineTimes.delete(account, chat);
            ContactsController.getInstance(account).contactsDict.remove(contact);
        });
    }

    /** Telegram asks for the statuses of all contacts by itself and writes them straight into the people. Nobody has to read a page again when nothing was new. */
    private static Proof told(int account) {
        final long first = FIRST + 72, second = FIRST + 73;
        final int now = now(account);
        final int[] called = new int[2];
        final IntConsumer times = a -> called[0]++;
        final Runnable changes = () -> called[1]++;
        return new Proof("told")
                .then(0, () -> {
                    for (int i = 72; i <= 73; i++) {
                        MessagesController.getInstance(account).putUser(person(i, "Ann", "ann_" + i, true), false);
                        Watch.setTracked(account, FIRST + i, true);
                    }
                })
                .then(600, () -> {
                    OnlineTimes.listen(times);
                    PersonEvents.listen(changes);
                    ContactsController.getInstance(account).reloadContactsStatusesMaybe(true);
                })
                .until(3000, () -> Proof.asked(account, TLMethod_contacts_getStatuses.class) != null)
                .then(0, () -> Proof.answer(account, TLMethod_contacts_getStatuses.class, statuses(first, now - 5000)))
                .then(1000, () -> {
                    seen(account, first, "a status that Telegram has asked for by itself is written down");
                    Check.same("the page of the times is told, the page of the changes is not", "1 0", called[0] + " " + called[1]);
                    ContactsController.getInstance(account).reloadContactsStatusesMaybe(true);
                })
                .until(3000, () -> Proof.asked(account, TLMethod_contacts_getStatuses.class) != null)
                .then(0, () -> Proof.answer(account, TLMethod_contacts_getStatuses.class, statuses(first, now - 5000)))
                .then(1000, () -> {
                    Check.same("the same status again: no page is told", "1 0", called[0] + " " + called[1]);
                    OnlineTimes.unlisten(times);
                    PersonEvents.unlisten(changes);
                    Watch.tracker.set(false);
                    ContactsController.getInstance(account).reloadContactsStatusesMaybe(true);
                })
                .until(3000, () -> Proof.asked(account, TLMethod_contacts_getStatuses.class) != null)
                .then(0, () -> Proof.answer(account, TLMethod_contacts_getStatuses.class, statuses(second, now - 4000)))
                .then(800, () -> {
                    rows(account, second, got -> Check.same("nothing is written while the tracker is off", "", got));
                    Watch.tracker.set(true);
                    final Method answered = OnlineTimes.class.getDeclaredMethod("answered", int.class, Vector.class);
                    answered.setAccessible(true);
                    answered.invoke(null, account, statuses(second, now - 4000));
                })
                .then(800, () -> {
                    seen(account, second, "our own request brings it, although Telegram knows it already");
                    Watch.setTracked(account, first, false);
                    Watch.setTracked(account, second, false);
                });
    }

    private static Vector<TLGen_ContactStatus> statuses(long person, int seen) {
        final TLGen_ContactStatus one = new TLGen_ContactStatus();
        one.user_id = person;
        one.status = status(false, seen);
        final Vector<TLGen_ContactStatus> all = new Vector<>(TLGen_ContactStatus::TLdeserialize);
        all.objects.add(one);
        return all;
    }

    private static void seen(int account, long person, String what) {
        OnlineTimes.load(account, person, all -> Check.shows(what, all.isEmpty() ? "nothing" : OnlineTimes.describe(all.get(0), now(account)), "last seen", true));
    }

    /** The page with old times of somebody whose times nobody writes any more: there is a chat, but now only people on the list are tracked. */
    private static void old(int account) {
        Watch.tracker.set(true);
        OnlineTimes.whose.set(1);
        feed(account, TALK, START, "+0 +300 -600");
        later(900, () -> {
            OnlineTimes.whose.set(0);
            LaunchActivity.getLastFragment().presentFragment(new PersonEventsPage(TALK, PersonEvents.PRESENCE), false, true);
        });
    }

    /** What the menu of that page can do about it. Then the same person on the page of the tracker. */
    private static Proof again(int account) {
        final PersonEventsPage page = (PersonEventsPage) LaunchActivity.getLastFragment();
        final WatchPage list = new WatchPage(true);
        final long[] since = new long[1];
        return new Proof("again")
                .then(0, () -> {
                    menu("times of somebody who is not on the list", page, true, false);
                    Check.press(page.getSimpleActionBar(), getString(R.string.AccDescrMoreOptions));
                })
                .then(500, () -> Proof.tap(getString(R.string.NekoTrTrack)))
                .then(700, () -> {
                    since[0] = Watch.of(account, TALK).trackedSince;
                    Check.same("one tap in the menu starts it again", true, since[0] != 0);
                    menu("on the list", page, false, true);
                    Watch.tracker.set(false);
                    page.onResume();
                    menu("the tracker is off", page, true, false);
                    WatchPage.track(page, TALK);
                    Check.same("it goes on with the same place in the list", since[0] + " true", Watch.of(account, TALK).trackedSince + " " + Watch.tracker.on());
                    OnlineTimes.whose.set(1);
                    page.onResume();
                    menu("tracked as a chat anyway", page, false, false);
                    page.finishFragment(false);
                })
                .then(400, () -> LaunchActivity.getLastFragment().presentFragment(list, false, true))
                .then(500, () -> list.onBin(TALK))
                .then(600, () -> {
                    Check.shows("the bin of the list says that the times go on", Proof.dialog(), getString(R.string.NekoTrRemoveStays), true);
                    Proof.press(AlertDialog.BUTTON_POSITIVE);
                })
                .then(600, () -> {
                    Check.same("the person has left the list", 0, Watch.of(account, TALK).trackedSince);
                    rows(account, TALK, got -> Check.same("the times are still there", "0-600(600)", got));
                    OnlineTimes.whose.set(0);
                    OnlineTimes.delete(account, TALK);
                    list.finishFragment(false);
                });
    }

    /** The line under the title says when nothing is written any more. The menu starts it again, or stops it where that is possible. */
    private static void menu(String when, PersonEventsPage page, boolean starts, boolean stops) {
        final String entries = Check.texts(((SimpleActionBarMenuItem) Check.find(page.getSimpleActionBar(), getString(R.string.AccDescrMoreOptions))).getPopupLayout());
        Check.same(when + ": the menu can start, stop", starts + " " + stops, entries.contains("|" + getString(R.string.NekoTrTrack) + "|") + " " + entries.contains("|" + getString(R.string.NekoTrRemove) + "|"));
        Check.same(when + ": the page " + (starts ? "says" : "does not say") + " that nothing is written", starts, getString(R.string.NekoTrOff).equals(page.getSimpleActionBar().getSubtitle()));
    }

    /** "Comes online" is told once for each time. */
    private static Proof notices(int account) {
        final long person = FIRST + 74;
        final TLGen_User ann = person(74, "Ann", "ann_74", true);
        return new Proof("notices")
                .then(0, () -> {
                    MessagesController.getInstance(account).putUser(ann, false);
                    Watch.setSpecial(account, person, PersonEvents.ONLINE);
                    send(account, online(account, person));
                })
                .then(900, () -> {
                    notice(account, person, "comes online", true);
                    send(account, online(account, person));
                })
                .then(900, () -> {
                    notice(account, person, "stays online", false);
                    runOut(account);
                    PersonEvents.told(account, person, ann, status(true, now(account)));
                })
                .then(900, () -> {
                    notice(account, person, "the last online has run out, and an answer says online: that may be the same time", false);
                    runOut(account);
                    send(account, online(account, person));
                })
                .then(900, () -> {
                    notice(account, person, "comes online after the last one has run out without an offline", true);
                    Watch.setSpecial(account, person, 0);
                });
    }

    private static TLGen_Update online(int account, long person) {
        final TLGen_Update_updateUserStatus news = new TLGen_Update_updateUserStatus();
        news.user_id = person;
        news.status = status(true, now(account));
        return news;
    }

    /** As if the last "online" of everybody had ended two minutes ago. */
    @SuppressWarnings("unchecked")
    private static void runOut(int account) throws Exception {
        final int then = now(account) - 120;
        ((Map<String, Integer>) SaveTest.field(PersonEvents.class, "online")).replaceAll((who, until) -> then);
    }

    /** Whether a notice about this person is there; then it goes. */
    private static void notice(int account, long person, String what, boolean wanted) {
        boolean there = false;
        for (StatusBarNotification one : ApplicationLoader.applicationContext.getSystemService(NotificationManager.class).getActiveNotifications()) there |= ("special_" + account + "_" + person).equals(one.getTag());
        Check.same(what + ": " + (wanted ? "a notice" : "no notice"), wanted, there);
        SpecialNotice.hide(account, person);
    }

    // endregion
    // region changes

    private static TLGen_User person(int i, String name, String login, boolean contact) {
        final TLGen_User_user u = new TLGen_User_user();
        u.id = FIRST + i;
        u.access_hash = i;
        u.first_name = name;
        u.username = login;
        u.contact = contact;
        u.flags = 1 | 2 | 8;
        return u;
    }

    private static void send(int account, TLGen_Update... updates) {
        final ArrayList<TLGen_Update> all = new ArrayList<>(Arrays.asList(updates));
        Utilities.stageQueue.postRunnable(() -> MessagesController.getInstance(account).processUpdateArray(all, null, null, false, 0));
    }

    /** The person has this name and a new username. */
    private static TLGen_Update named(long person, String name) {
        final TLGen_Update_updateUserName update = new TLGen_Update_updateUserName();
        update.user_id = person;
        update.first_name = name;
        update.last_name = "";
        final TLGen_Username login = new TLGen_Username();
        login.active = true;
        login.username = "new_" + person % 100;
        update.usernames.add(login);
        return update;
    }

    /** The server tells a new photo with the person, no longer with an update of its own (Telegram 13.5.0). */
    private static TLGen_User pictured(int i, boolean mine) {
        final TLGen_User update = person(i, "Ann", "old_" + i, false);
        update.flags |= 32;
        update.photo = new TLRPC.TL_userProfilePhoto();
        update.photo.photo_id = 7777;
        update.photo.personal = mine;
        update.photo.photo_small = new TLRPC.TL_fileLocationToBeDeprecated();
        update.photo.photo_big = new TLRPC.TL_fileLocationToBeDeprecated();
        return update;
    }

    private static void store(int account, TLGen_User... people) {
        MessagesStorage.getInstance(account).putUsersAndChats(new ArrayList<>(Arrays.asList(people)), null, true, true);
    }

    private static void log(int account) {
        final MessagesController mc = MessagesController.getInstance(account);
        for (int i = 10; i < 12; i++) mc.putUser(person(i, "Ann", "old_" + i, i == 10), false);
        send(account, named(FIRST + 10, "Renamed"), named(FIRST + 11, "Renamed"));
        // people who are only in Telegram's database
        store(account, person(12, "Ann", "old_12", false), person(13, "Ann", "old_13", false), person(14, "Ann", "old_14", false), person(15, "Ann", "old_15", false), person(16, "Ann", "old_16", true), person(18, "Ann", "old_18", false));
        MessagesStorage.getInstance(account).getStorageQueue().postRunnable(() -> later(0, () -> {
            final TLGen_User met = person(14, "Eve", "old_14", false), fresh = person(17, "Eve", "new_17", false);
            mc.putUser(met, false);
            mc.putUser(fresh, false);
            store(account, pictured(12, true), pictured(13, false), met, fresh, person(15, "Eve", "old_15", false), person(16, "Eve", "new_16", true));
            send(account, named(FIRST + 18, "Renamed"));
        }));
        later(1500, () -> NekoDb.queue.postRunnable(() -> {
            changes(account, 10, "the new name of a contact is none, the username is", "16:old_10>new_10");
            changes(account, 11, "a stranger has a new name and username", "8:Ann>Renamed 16:old_11>new_11");
            changes(account, 12, "a photo that I set for the person is no change", "");
            changes(account, 13, "a photo of their own is", "1:>7777");
            changes(account, 14, "a person who was not in memory is compared", "8:Ann>Eve");
            changes(account, 15, "so is one who is only stored", "8:Ann>Eve");
            changes(account, 16, "a contact who is only stored", "16:old_16>new_16");
            changes(account, 17, "a person seen for the first time has not changed", "");
            changes(account, 18, "an update for a person who is only stored", "8:Ann>Renamed 16:old_18>new_18");
            NekoDb.write(db -> db.execSQL("DELETE FROM person_event WHERE person_id>=?", new Object[]{FIRST}));
        }));
    }

    /** "Clear list" takes what the list shows: only photos under that filter, and nothing of somebody whose chat is locked. */
    private static Proof clear(int account) {
        final long open = LIST + 6, locked = LIST + 1;
        final long me = UserConfig.getInstance(account).getClientUserId();
        final PersonEventsPage page = new PersonEventsPage(0, PersonEvents.CHANGES);
        final String more = getString(R.string.AccDescrMoreOptions), empty = getString(R.string.NekoPeClear);
        return new Proof("clear")
                .then(0, () -> {
                    ManyLocksTest.guard(account, locked, false, true);
                    NekoDb.write(db -> {
                        for (long person : new long[]{open, locked}) {
                            for (int type : new int[]{PersonEvents.PHOTO, PersonEvents.NAME}) db.execSQL("INSERT INTO person_event(user_id, person_id, type, date, old, now, photo, seen) VALUES(?,?,?,?,'a','b',NULL,0)", new Object[]{me, person, type, START});
                        }
                    });
                    LaunchActivity.getLastFragment().presentFragment(page, false, true);
                })
                .then(800, () -> Check.press(page.getSimpleActionBar(), getString(R.string.NekoPeFilter)))
                .then(600, () -> Proof.tap(getString(R.string.NekoPePhoto)))
                .then(600, () -> Check.press(page.getSimpleActionBar(), more))
                .then(500, () -> Proof.tap(empty))
                .then(600, () -> Proof.press(AlertDialog.BUTTON_POSITIVE))
                .then(600, () -> {
                    left("the list shows only photos: the new name stays", open, "8");
                    left("a locked person is not in the list: nothing of them goes", locked, "1 8");
                    Check.press(page.getSimpleActionBar(), getString(R.string.NekoPeFilter));
                })
                .then(600, () -> Proof.tap(getString(R.string.NekoTrAll)))
                .then(600, () -> Check.press(page.getSimpleActionBar(), more))
                .then(500, () -> Proof.tap(empty))
                .then(600, () -> Proof.press(AlertDialog.BUTTON_POSITIVE))
                .then(600, () -> {
                    left("the list shows everything: everything goes", open, "");
                    left("but what it does not show", locked, "1 8");
                    page.finishFragment(false);
                    ManyLocksTest.guard(account, locked, false, false);
                    NekoDb.write(db -> db.execSQL("DELETE FROM person_event WHERE person_id=?", new Object[]{locked}));
                });
    }

    /** The kinds of change that are still kept of a person. */
    private static void left(String what, long person, String wanted) {
        NekoDb.queue.postRunnable(() -> {
            final StringBuilder kinds = new StringBuilder();
            try (Cursor c = NekoDb.db().rawQuery("SELECT type FROM person_event WHERE person_id=? ORDER BY type", new String[]{"" + person})) {
                while (c.moveToNext()) kinds.append(kinds.length() == 0 ? "" : " ").append(c.getInt(0));
            }
            Check.same(what, wanted, kinds);
        });
    }

    /** Two made-up accounts, the first with one change too many. */
    private static void newest() {
        NekoDb.write(db -> {
            for (int i = 1; i <= PersonEvents.MOST + 2; i++) db.execSQL("INSERT INTO person_event(user_id, person_id, type, date, old, now, photo, seen) VALUES(?,?,8,?,'','',NULL,0)", new Object[]{i > PersonEvents.MOST + 1 ? 98 : 99, FIRST, i});
            PersonEvents.trim(db, 99);
            Check.same("of 5001 changes the newest 5000 stay", "5000 from 2", DatabaseUtils.longForQuery(db, "SELECT COUNT(*) FROM person_event WHERE user_id=99", null) + " from " + DatabaseUtils.longForQuery(db, "SELECT MIN(date) FROM person_event WHERE user_id=99", null));
            Check.same("those of another account stay", 1, DatabaseUtils.longForQuery(db, "SELECT COUNT(*) FROM person_event WHERE user_id=98", null));
            db.execSQL("DELETE FROM person_event WHERE user_id IN(98, 99)");
        });
    }

    /** On the database thread. The rows of a person as type:old>new. */
    private static void changes(int account, int i, String what, String wanted) {
        final StringBuilder got = new StringBuilder();
        try (Cursor c = NekoDb.db().rawQuery("SELECT type, old, now FROM person_event WHERE user_id=? AND person_id=? ORDER BY id", new String[]{"" + UserConfig.getInstance(account).getClientUserId(), "" + (FIRST + i)})) {
            while (c.moveToNext()) got.append(got.length() == 0 ? "" : " ").append(c.getInt(0)).append(':').append(c.getString(1)).append('>').append(c.getString(2));
        }
        Check.same(what, wanted, got);
    }

    // endregion
    // region pages

    /** After "events" people 1 and 2 are watched and have changed. Now 1 is locked, 2 is hidden, and 6 is neither. */
    private static void pages(int account) {
        final long locked = LIST + 1, hidden = LIST + 2, open = LIST + 6;
        Watch.setSpecial(account, open, PersonEvents.ONLINE);
        Watch.setTracked(account, open, true);
        send(account, named(open, "Person 6"));
        ManyLocksTest.guard(account, locked, false, true);
        ManyLocksTest.guard(account, hidden, true, true);
        later(300, () -> NekoDb.queue.postRunnable(() -> Check.same("the log and both lists know all three", "3 3 3", DatabaseUtils.longForQuery(NekoDb.db(), "SELECT COUNT(DISTINCT person_id) FROM person_event WHERE type&" + PersonEvents.CHANGES + "!=0 AND person_id IN (" + locked + "," + hidden + "," + open + ")", null)
                + " " + Watch.people(account, false).size() + " " + Watch.people(account, true).size())));
        later(400, () -> Check.visit(new PersonEventsPage(), changes -> Check.visit(new WatchPage(false), special -> Check.visit(new WatchPage(true), tracked -> {
            final String[] titles = {"changes", "special contacts", "tracker"}, seen = {changes, special, tracked};
            for (int i = 0; i < seen.length; i++) {
                Check.shows(titles[i] + ": a person of an open chat is there", seen[i], "|Person 6|", true);
                Check.shows(titles[i] + ": a locked person is not there", seen[i], "|Person 1|", false);
                Check.shows(titles[i] + ": a hidden person is not there", seen[i], "|Person 2|", false);
            }
            covered(locked, () -> {
                ManyLocksTest.guard(account, locked, false, false);
                ManyLocksTest.guard(account, hidden, true, false);
                Watch.setSpecial(account, open, 0);
                Watch.setTracked(account, open, false);
            });
        }))));
    }

    private static void covered(long locked, Runnable next) {
        final PersonEventsPage times = new PersonEventsPage(locked, PersonEvents.PRESENCE);
        LaunchActivity.getLastFragment().presentFragment(times, false, true);
        later(500, () -> {
            Check.same("the times of a locked person wait for the code", true, Gate.isCovered(times));
            times.finishFragment(false);
            next.run();
        });
    }

    /** Without an owner every profile counts as the own one. */
    private static void owner(int account, boolean there) {
        final TLGen_User_user owner = new TLGen_User_user();
        owner.id = 1;
        try {
            org.nekograph.Proof.put(org.telegram.messenger.UserConfig.getInstance(account), "currentUser", there ? owner : null);
        } catch (Exception e) {
            Check.say("FAIL owner: " + e);
        }
    }

    /** One tap in the menu of a profile starts the tracker. Then there are times of every form to look at. */
    private static void profile(int account) {
        owner(account, true);
        AccountAge.guess.set(true);
        final String more = getString(R.string.AccDescrMoreOptions);
        final ProfileActivity page = ProfileActivity.of(PROFILE);
        LaunchActivity.getLastFragment().presentFragment(page);
        later(1200, () -> {
            owner(account, false);
            Check.press(page.getSimpleActionBar(), more);
        });
        later(1700, () -> {
            final View menu = ((SimpleActionBarMenuItem) Check.find(page.getSimpleActionBar(), more)).getPopupLayout();
            Check.shows("the menu shows a guessed month of the registration", Check.texts(menu), getString(R.string.ContactInfoRegistration) + ": ~ ", true);
            AccountAge.guess.set(false);
            Check.same("no history without times", null, Check.find(menu, getString(R.string.NekoTrHistory)));
            Check.same("\"Track online times\" is in the menu", true, Check.press(menu, getString(R.string.NekoTrTrack)));
            Check.same("one tap starts the tracker", true, Watch.of(account, PROFILE).trackedSince != 0);
            Check.shows("a note says so", Check.note(), "|" + getString(R.string.NekoTrTracked) + "|", true);
            feed(account, PROFILE, now(account) - 7000, "+0 +300 +4000 +4300 -4600 -5800 +6880");
        });
    }

    // endregion
}
