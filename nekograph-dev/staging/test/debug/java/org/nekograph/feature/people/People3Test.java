package org.nekograph.feature.people;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.formatPluralString;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.DatabaseUtils;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.os.Bundle;
import android.service.notification.StatusBarNotification;
import android.text.Editable;
import android.view.View;

import androidx.recyclerview.widget.LinearLayoutManager;

import org.nekograph.Check;
import org.nekograph.Hook;
import org.nekograph.Proof;
import org.nekograph.core.NekoDb;
import org.nekograph.feature.download.SaveTest;
import org.nekograph.feature.general.General;
import org.nekograph.feature.general.StatusDot;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.MediaController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.R;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.SimpleActionBar;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.CheckBoxCell;
import org.telegram.ui.Cells.UserCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.ChatRightsEditActivity;
import org.telegram.ui.ChatUsersActivity;
import org.telegram.ui.Components.ChatActivityEnterView;
import org.telegram.ui.Components.MentionsContainerView;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.URLSpanUserMention;
import org.telegram.ui.ContactsActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.NotificationsCustomSettingsActivity;
import org.telegram.ui.PrivacyControlActivity;
import org.telegram.ui.PrivacyUsersActivity;
import org.telegram.ui.ProfileActivity;

import java.io.File;
import java.util.List;

/** The lists of people with made-up ones: taps and holds on their rows are played, and what stands there afterwards is read. */
public final class People3Test {

    private interface Read {
        Object now() throws Exception;
    }

    /** LIST + 1 to LIST + 24 belong to the made-up chat list. */
    private static final long LIST = 880_000_000L, FIRST = LIST + 300, GROUP = 990_300L;
    private static final String[] NAMES = {"Ann", "Bob", "Cat", "Robot"};
    private static final int ANN = 0, BOB = 1, CAT = 2, ROBOT = 3, START = 1766600000;
    /** What a page needs to open, and a menu or a changed row to be there. */
    private static final int OPENS = 700, MOVES = 450, LONGEST = 4000;

    private static boolean seen;

    private final int account;
    private final MessagesController mc;
    private final Proof proof = new Proof("people3");
    private BaseFragment page;
    private RecyclerListView list;

    private People3Test(int account) {
        this.account = account;
        mc = MessagesController.getInstance(account);
    }

    /** parts: names with commas, or "seen" when the script has made its picture. */
    public static String run(int account, String parts) {
        if ("seen".equals(parts)) {
            seen = true;
            return parts;
        }
        final People3Test test = new People3Test(account);
        for (int i = 0; i < NAMES.length; i++) test.person(i);
        for (String part : parts.split(",")) test.add(part);
        return test.proof.run();
    }

    private void add(String part) {
        proof.then(MOVES, () -> Proof.say("- " + part));
        switch (part) {
            case "logic":
                logic();
                break;
            case "changes":
                changes();
                break;
            case "blocked":
                blocked();
                break;
            case "exceptions":
                exceptions();
                break;
            case "contacts":
                contacts();
                break;
            case "group":
                group();
                break;
            case "rights":
                rights();
                break;
            case "rules":
                rules();
                break;
            case "mention":
                mention();
                break;
            case "notice":
                notice();
                break;
            default:
                proof.then(0, () -> Proof.that(false, "there is such a part", part));
        }
    }

    // region made-up people

    private static long id(int who) {
        return FIRST + who;
    }

    private TLGen_User person(int who) {
        final TLGen_User_user u = new TLGen_User_user();
        u.id = id(who);
        u.access_hash = 1 + who;
        u.first_name = NAMES[who];
        u.bot = who == ROBOT;
        u.flags = 1 | 2;
        mc.putUser(u, false);
        return u;
    }

    /** Ann made this small group, Bob is its admin. mine: then I have every right in it. */
    private TLGen_ChatFull_chatFull makeGroup(boolean mine) {
        final TLGen_Chat_chat group = new TLGen_Chat_chat();
        group.id = GROUP;
        group.title = "Small group";
        group.photo = new TLRPC.TL_chatPhotoEmpty();
        group.participants_count = NAMES.length;
        group.creator = mine;
        group.default_banned_rights = new TLRPC.TL_chatBannedRights();
        mc.putChat(group, false);
        final TLGen_ChatFull_chatFull full = new TLGen_ChatFull_chatFull();
        full.id = GROUP;
        full.participants = new TLGen_ChatParticipants_chatParticipants();
        full.participants.chat_id = GROUP;
        for (int i = 0; i < NAMES.length; i++) {
            final TLRPC.ChatParticipant p = i == ANN ? new TLRPC.TL_chatParticipantCreator() : i == BOB ? new TLRPC.TL_chatParticipantAdmin() : new TLRPC.TL_chatParticipant();
            p.user_id = id(i);
            p.inviter_id = id(ANN);
            p.date = START;
            full.participants.participants.add(p);
        }
        mc.putChatFull(full);
        return full;
    }

    // endregion
    // region pages and rows

    private void open(BaseFragment next, String listName) throws Exception {
        LaunchActivity.getLastFragment().presentFragment(next, false, true);
        page = next;
        list = (RecyclerListView) SaveTest.field(page, listName);
    }

    private void close() {
        proof.then(0, () -> page.finishFragment(false));
    }

    private View row(String text) {
        View view = Check.find(list, text);
        while (view != null && view.getParent() != list) view = (View) view.getParent();
        if (view == null) throw new IllegalStateException("no row \"" + text + "\" in " + Check.texts(list));
        return view;
    }

    private void tap(String text) {
        list.clickItem(row(text), list.getChildAdapterPosition(row(text)));
    }

    private void hold(String text) {
        if (!list.longClickItem(row(text), list.getChildAdapterPosition(row(text)))) Proof.that(false, "a hold on \"" + text + "\" does something", "nothing");
    }

    private boolean reads(String text) {
        return Check.texts(list).contains("|" + text + "|");
    }

    /** Who of my people stands in the list. */
    private String people() {
        final StringBuilder all = new StringBuilder();
        for (String name : NAMES) if (reads(name)) all.append(all.length() == 0 ? "" : " ").append(name);
        return all.toString();
    }

    /** Waits for it and says how it is. */
    private void becomes(String claim, Object wanted, Read read) {
        proof.until(LONGEST, () -> String.valueOf(wanted).equals(String.valueOf(read.now()))).then(0, () -> Check.same(claim, wanted, read.now()));
    }

    private void shows(String claim, String people) {
        becomes(claim, people, this::people);
    }

    private SimpleActionBar bar() {
        return page.getSimpleActionBar();
    }

    private static boolean press(View in, int text) {
        return Check.press(in, getString(text));
    }

    /** An entry under the three dots. */
    private void choose(int name) {
        proof.then(MOVES, () -> press(bar().getMenu(), R.string.AccDescrMoreOptions))
                .then(MOVES, () -> Proof.that(Proof.tap(getString(name)), "\"" + getString(name) + "\" is under the three dots", Proof.screen()));
    }

    /** One of the kinds behind the icon with this name. */
    private void filter(int icon, int kind) {
        proof.then(MOVES, () -> Proof.that(press(bar().getMenu(), icon), "there is a filter", Check.texts(bar())))
                .then(MOVES, () -> Proof.that(Proof.tap(getString(kind)), "it has \"" + getString(kind) + "\"", Proof.dialog()));
    }

    private String selected() {
        return bar().isActionModeShowed() ? String.valueOf(bar().getActionModeTitle().getText()) : "nobody";
    }

    /** An icon over the selection; null when none has this name now. */
    private View icon(int name) {
        return Check.find(bar().getActionMode(), getString(name));
    }

    private void selectAll(String first, int everybody) {
        proof.then(MOVES, () -> hold(first));
        becomes("a hold selects one", "1", this::selected);
        proof.then(MOVES, () -> press(bar().getActionMode(), R.string.NekoSelectAll));
        becomes("\"Select all\" takes everybody", everybody, this::selected);
        proof.then(MOVES, () -> press(bar().getActionMode(), R.string.NekoSelectAll));
        becomes("the second time it takes all back", "nobody", this::selected);
    }

    /** The question of the page in front has these words; then its answer. */
    private void answer(String claim, String words, int button) {
        proof.then(MOVES, () -> {
            Proof.that(Proof.dialog().contains(words), claim, Proof.dialog());
            Proof.press(button);
        });
    }

    /** The script makes a picture of what stands there now. */
    private void look(String picture) {
        proof.then(MOVES, () -> {
            seen = false;
            Proof.say("look " + picture);
        }).until(2 * LONGEST, () -> seen);
    }

    // endregion
    // region parts

    private void logic() {
        final Context context = LaunchActivity.instance;
        proof.then(0, () -> {
            final TLRPC.TL_chatBannedRights rights = new TLRPC.TL_chatBannedRights(), all = new TLRPC.TL_chatBannedRights();
            final TLGen_Chat_channel group = new TLGen_Chat_channel();
            group.megagroup = true;
            group.default_banned_rights = rights;
            final StringBuilder names = new StringBuilder(StickerRights.names(group));
            rights.send_gifs = true;
            names.append(", ").append(StickerRights.names(group));
            rights.send_stickers = true;
            names.append(", ").append(StickerRights.names(group));
            rights.send_gifs = false;
            names.append(", ").append(StickerRights.names(group));
            Check.same("a group: both, only stickers, nothing, only GIFs", getString(R.string.SendMediaPermissionStickersGifs) + ", " + getString(R.string.StickersName) + ", null, " + getString(R.string.AccDescrGIFs), names);
            final CheckBoxCell row = new CheckBoxCell(context, 4, 21, null);
            StickerRights.bind(row, rights, null, false);
            Check.shows("the row of the rights counts what is allowed", Check.texts(row), "|3/4|", true);
            all.send_stickers = all.send_gifs = all.send_games = all.send_inline = true;
            Check.same("forbidden to the whole group: nothing is left for a member", "false true", StickerRights.any(rights, all) + " " + StickerRights.any(rights, null));
        }).then(0, () -> {
            Check.same("one photo of several is gone", getString(R.string.NekoPePhotoGone), PersonEvents.describe(PersonEvents.PHOTO_GONE, "", "5"));
            Check.same("the last photo is gone", getString(R.string.NekoPePhotoCleared), PersonEvents.describe(PersonEvents.PHOTO_GONE, "", "0"));
            final File picture = new File(context.getPackageCodePath());
            final String none = getString(R.string.NekoDevicePictureNone), unknown = getString(R.string.NekoDevicePictureUnknown);
            Check.same("device picture: no picture, no number, a number that is not in the phone", none + ", " + unknown + ", " + unknown,
                    getString(DevicePicture.put("1", null)) + ", " + getString(DevicePicture.put("", picture)) + ", " + getString(DevicePicture.put("12025550199", picture)));
        }).then(0, () -> {
            final TLGen_User user = person(CAT);
            General.statusDot.set(true);
            Check.same("the circle: nothing known", 0xff000000, dot(user));
            user.status = new TLGen_UserStatus_userStatusOnline();
            user.status.expires = ConnectionsManager.getInstance(account).getCurrentTime() + 300;
            Check.same("the circle: online", Theme.getColor(Theme.key_chats_onlineCircle), dot(user));
            user.status = new TLGen_UserStatus_userStatusRecently();
            Check.same("the circle: recently", 0xffcccccc, dot(user));
            user.status = new TLGen_UserStatus_userStatusLastMonth();
            Check.same("the circle: long ago", 0xff888888, dot(user));
            General.statusDot.set(false);
            Check.same("switched off: none", 0, dot(user));
            General.statusDot.reset(account);
            user.bot = true;
            Check.same("a bot has none", 0, dot(user));
            person(CAT);
        }).then(0, () -> {
            final TLGen_User user = person(CAT);
            user.mutual_contact = true;
            final UserCell cell = new UserCell(context, 14, 0, true);
            cell.setData(user, "Cat", "online", Hook.mutual(user));
            Check.same("the mark of a mutual contact is at the end of the row", View.VISIBLE, ((View) SaveTest.field(cell, "imageView")).getVisibility());
            cell.setAdminRole("admin", true, false, false, null);
            cell.setData(user, "Cat", "online", Hook.mutual(user));
            Check.same("the word \"admin\" goes first", View.GONE, ((View) SaveTest.field(cell, "imageView")).getVisibility());
            person(CAT);
        });
    }

    /** The colour in the middle of the circle at a photo of 50 dp, 0 without one. */
    private int dot(TLGen_User user) {
        final Bitmap picture = Bitmap.createBitmap(dp(60), dp(60), Bitmap.Config.ARGB_8888);
        StatusDot.draw(new Canvas(picture), account, user, new RectF(0, 0, dp(50), dp(50)), null);
        return picture.getPixel(dp(44), dp(44));
    }

    private void changes() {
        proof.then(0, () -> {
            NekoDb.write(db -> {
                db.execSQL("DELETE FROM person_event");
                for (int i = 0; i < 3; i++) db.execSQL("INSERT INTO person_event(user_id, person_id, type, date, old, now, photo, seen) VALUES(0,?,?,?,'Old','New',NULL,0)", new Object[]{id(i == 2 ? BOB : ANN), PersonEvents.NAME, START + i});
            });
            open(new PersonEventsPage(), "list");
        });
        shows("contact changes: a row for each person", "Ann Bob");
        proof.then(0, () -> {
            Check.same("people have no kinds to choose from", View.GONE, Check.find(bar().getMenu(), getString(R.string.NekoPeFilter)).getVisibility());
            hold("Ann");
        });
        answer("a hold on a person asks about everything of them", getString(R.string.NekoPeDelete) + "|", AlertDialog.BUTTON_NEGATIVE);
        choose(R.string.NekoPeViewAll);
        becomes("all changes: a row for each", 3, () -> list.getAdapter().getItemCount());
        proof.then(MOVES, () -> {
            Check.same("now the filter is there", View.VISIBLE, Check.find(bar().getMenu(), getString(R.string.NekoPeFilter)).getVisibility());
            hold("Ann");
        });
        look("po1");
        proof.then(0, () -> {
            final String menu = Proof.screen();
            Proof.that(menu.contains(getString(R.string.NekoPeOfPerson)) && menu.contains(getString(R.string.OpenProfile)), "a hold on a change opens a menu", menu);
            Proof.that(Proof.tap(getString(R.string.NekoPeDeleteOne)), "with \"Delete this change\"", menu);
        });
        answer("it asks", getString(R.string.AreYouSure), AlertDialog.BUTTON_POSITIVE);
        becomes("this change is gone", 2, () -> list.getAdapter().getItemCount());
        kept("the other one of this person stays", "1 1");
        choose(R.string.NekoPeViewPeople);
        proof.then(MOVES, () -> hold("Ann"));
        answer("the question has the name", "Ann", AlertDialog.BUTTON_POSITIVE);
        shows("everything of the person is gone", "Bob");
        kept("in the database too", "0 1");
        close();
    }

    private void kept(String claim, String wanted) {
        proof.then(0, () -> NekoDb.queue.postRunnable(() -> Check.same(claim, wanted, count(ANN) + " " + count(BOB))));
    }

    /** On the database thread. */
    private static long count(int who) {
        return DatabaseUtils.longForQuery(NekoDb.db(), "SELECT COUNT(*) FROM person_event WHERE person_id=" + id(who), null);
    }

    private void blocked() {
        proof.then(0, () -> {
            mc.blockePeers.clear();
            for (int who : new int[]{ANN, BOB, ROBOT}) mc.blockePeers.put(id(who), 1);
            mc.totalBlockedCount = 3;
            mc.blockedEndReached = true;
            open(new PrivacyUsersActivity(), "listView");
        });
        shows("blocked people", "Ann Bob Robot");
        filter(R.string.NekoPfPeople, R.string.NekoPfBots);
        shows("only the bots", "Robot");
        proof.then(0, () -> Proof.that(reads(formatPluralString("BlockedUsersCount", 1)), "the number over the list is theirs", Check.texts(list)));
        filter(R.string.NekoPfPeople, R.string.NekoPfAll);
        shows("everybody again", "Ann Bob Robot");
        proof.then(0, () -> bar().openSearchField("ann", false));
        shows("the search finds a name", "Ann");
        proof.then(0, () -> bar().closeSearchField());
        shows("closed, everybody is back", "Ann Bob Robot");
        selectAll("Ann", 3);
        proof.then(MOVES, () -> {
            hold("Ann");
            tap("Bob");
        });
        look("po2");
        proof.then(0, () -> press(bar().getActionMode(), R.string.Unblock));
        answer("Unblock asks about both", formatPluralString("Users", 2), AlertDialog.BUTTON_POSITIVE);
        shows("both are off the list", "Robot");
        proof.then(0, () -> mc.blockePeers.clear());
        close();
    }

    private void exceptions() {
        final SharedPreferences saved = MessagesController.getNotificationsSettings(account);
        final String ann = "notify2_" + id(ANN), bob = "notify2_" + id(BOB);
        proof.then(0, () -> {
            saved.edit().putInt(ann, 2).putInt(bob, 2).commit();
            open(new NotificationsCustomSettingsActivity(NotificationsController.TYPE_PRIVATE, null, null, true), "listView");
        }).until(LONGEST, () -> SaveTest.field(page, "exceptions") != null).then(MOVES, () -> list.scrollToPosition(list.getAdapter().getItemCount() - 1));
        shows("exceptions of the notifications", "Ann Bob");
        selectAll("Ann", 2);
        proof.then(MOVES, () -> hold("Ann")).then(MOVES, () -> press(bar().getActionMode(), R.string.Delete));
        answer("Delete asks", formatPluralString("Exception", 1), AlertDialog.BUTTON_POSITIVE);
        shows("the chosen one is gone", "Bob");
        proof.then(0, () -> {
            Check.same("it is no longer stored", "false true", saved.contains(ann) + " " + saved.contains(bob));
            saved.edit().remove(bob).apply();
        });
        close();
    }

    /** On the page that the command "people contacts 12" has opened. */
    private void contacts() {
        proof.then(0, () -> {
            page = LaunchActivity.getLastFragment();
            list = (RecyclerListView) SaveTest.field(page, "listView");
            mc.getUser(LIST + 1).mutual_contact = true;
            for (int i = 1; i <= 2; i++) mc.blockePeers.put(LIST + i, 1);
            list.getAdapter().notifyDataSetChanged();
        }).then(MOVES, () -> {
            Proof.that(reads(getString(R.string.NekoPeTitle)) && reads(getString(R.string.NekoSpTitle)) && reads(getString(R.string.NekoTrTitle)), "changes, special contacts and tracker stand over the contacts", Check.texts(list));
            Check.same("the mark of a mutual contact", View.VISIBLE + " " + View.GONE, mark("Person 1") + " " + mark("Person 2"));
            tap(getString(R.string.NekoSpTitle));
        }).then(OPENS, () -> {
            final BaseFragment special = LaunchActivity.getLastFragment();
            Proof.that(special instanceof WatchPage, "the row opens the special contacts", special);
            Check.shows("an empty list under its switch says so", Check.texts(special.getFragmentView()), "|" + getString(R.string.NekoListEmpty) + "|", true);
            special.finishFragment(false);
        });
        selectAll("Person 1", 12);
        proof.then(MOVES, () -> hold("Person 1"))
                .then(MOVES, () -> {
                    Proof.that(icon(R.string.Edit).getVisibility() == View.VISIBLE && icon(R.string.Unblock) != null, "a blocked one can be edited and unblocked", Check.texts(bar().getActionMode()));
                    tap("Person 2");
                })
                .then(MOVES, () -> {
                    Proof.that(icon(R.string.Edit).getVisibility() == View.GONE && icon(R.string.Unblock) != null, "two are not edited", Check.texts(bar().getActionMode()));
                    tap("Person 3");
                });
        look("po3");
        proof.then(0, () -> {
            Proof.that(icon(R.string.BlockContact) != null && icon(R.string.Unblock) == null, "with one who is not blocked it is \"Block\"", Check.texts(bar().getActionMode()));
            for (int i = 1; i <= 3; i++) tap("Person " + i);
        });
        choose(R.string.NekoPfTitle);
        proof.then(MOVES, () -> Proof.that(Proof.tap(getString(R.string.NekoPfBlocked)), "the filter has blocked contacts", Proof.dialog()));
        becomes("only the blocked ones are left", "true true false", () -> reads("Person 1") + " " + reads("Person 2") + " " + reads("Person 3"));
        proof.then(0, () -> mc.blockePeers.clear());
        close();
        proof.then(MOVES, () -> open(new ContactsActivity(new Bundle()), "listView"));
        becomes("\"New message\" has a row for a secret chat", true, () -> reads(getString(R.string.NewSecretChat)));
        close();
    }

    private int mark(String name) throws Exception {
        return ((View) SaveTest.field(row(name), "imageView")).getVisibility();
    }

    private void group() {
        final TLGen_ChatFull_chatFull[] full = {null};
        proof.then(0, () -> {
            full[0] = makeGroup(false);
            final Bundle args = new Bundle();
            args.putLong("chat_id", GROUP);
            open(new ProfileActivity(args) {
                @Override
                public boolean onFragmentCreate() {
                    final boolean ok = super.onFragmentCreate();
                    myProfile = false; // without an account every group has the same user number as me: 0
                    return ok;
                }
            }, "listView");
        }).then(OPENS, this::toMembers);
        shows("the members of a group in its profile", "Ann Bob Cat Robot");
        kind(R.string.NekoPfBots);
        shows("only the bots", "Robot");
        kind(R.string.NekoPfAdmins);
        shows("only the admins", "Ann Bob");
        look("po4");
        proof.then(0, () -> hold("Bob"))
                .then(MOVES, () -> Proof.that(Proof.tap(getString(R.string.EditAdmin)), "the rights of an admin can be read without being one", Proof.screen()))
                .then(OPENS, () -> {
                    final BaseFragment rights = LaunchActivity.getLastFragment();
                    Proof.that(rights instanceof ChatRightsEditActivity && Check.texts(rights.getFragmentView()).contains("|Bob|"), "they are those of the held person", rights + " " + Check.texts(rights.getFragmentView()));
                    rights.finishFragment(false);
                    Check.same("Telegram's own list keeps everybody", NAMES.length, full[0].participants.participants.size());
                });
        close();
    }

    private void toMembers() throws Exception {
        ((LinearLayoutManager) list.getLayoutManager()).scrollToPositionWithOffset((int) SaveTest.field(page, "nekoFilterRow"), dp(100));
    }

    private void kind(int name) {
        proof.then(MOVES, () -> tap(getString(R.string.NekoPfMembers)))
                .then(MOVES, () -> Proof.that(Proof.tap(getString(name)), "the filter has \"" + getString(name) + "\"", Proof.dialog()))
                .then(MOVES, this::toMembers);
    }

    private void rights() {
        final String four = getString(R.string.SendMediaPermissionStickersGifs);
        proof.then(0, () -> {
            final Bundle args = new Bundle();
            args.putLong("chat_id", GROUP);
            args.putInt("type", ChatUsersActivity.TYPE_KICKED);
            final TLGen_ChatFull_chatFull full = makeGroup(true);
            final ChatUsersActivity permissions = new ChatUsersActivity(args);
            permissions.setInfo(full);
            open(permissions, "listView");
        }).then(OPENS, () -> tap(getString(R.string.UserRestrictionsSendMedia)));
        becomes("the permissions of a group", true, () -> reads(four));
        proof.then(MOVES, () -> tap(four));
        look("po5");
        proof.then(0, () -> {
            final String boxes = Proof.dialog();
            Proof.that(boxes.contains(getString(R.string.StickersName) + "|") && boxes.contains(getString(R.string.AccDescrGIFs) + "|") && boxes.contains(getString(R.string.NekoRightInline) + "|"), "stickers, GIFs, games and inline bots have a box each", boxes);
            Proof.that(Proof.tap(getString(R.string.NekoRightGames)), "one box can be taken off", boxes);
            press(page.getVisibleDialog().getWindow().getDecorView(), R.string.OK);
        }).then(MOVES, () -> {
            Check.shows("three of four are left", Check.texts(row(four)), "|3/4|", true);
            final TLRPC.TL_chatBannedRights now = (TLRPC.TL_chatBannedRights) SaveTest.field(page, "defaultBannedRights");
            Check.same("only the games are forbidden", "true false false false", now.send_games + " " + now.send_stickers + " " + now.send_gifs + " " + now.send_inline);
        });
        close();
    }

    /** After the command "home 24". */
    private void rules() {
        final BaseFragment[] rule = {null};
        proof.then(0, () -> open(rule[0] = new PrivacyControlActivity(ContactsController.PRIVACY_RULES_TYPE_LASTSEEN), "listView"))
                .then(OPENS, () -> tap(getString(R.string.AlwaysShareWith)))
                .then(MOVES, () -> {
                    Proof.that(Proof.dialog().contains(getString(R.string.NekoRuleContacts)), "who a rule is for comes from the contacts", Proof.dialog());
                    Proof.that(Proof.tap(getString(R.string.NekoRuleChats)), "or from the private chats", Proof.dialog());
                })
                .then(OPENS, () -> {
                    page = LaunchActivity.getLastFragment();
                    list = (RecyclerListView) SaveTest.field(page, "list");
                    final List<?> offered = (List<?>) SaveTest.field(page, "chats");
                    Proof.that(offered.contains(LIST + 1) && !offered.contains(LIST + 9) && offered.stream().allMatch(id -> (long) id > 0), "only people stand there, no bots and no groups", offered);
                    tap("Person 1");
                })
                .then(MOVES, () -> press(page.getFragmentView(), R.string.Done))
                .then(OPENS, () -> {
                    page = rule[0];
                    Check.same("the chosen person is in the rule", "[" + (LIST + 1) + "]", SaveTest.field(page, "currentPlus"));
                });
        close();
    }

    private void mention() {
        final TLGen_ChatFull_chatFull[] full = {null};
        proof.then(0, () -> {
            full[0] = makeGroup(true);
            open(ChatActivity.of(-GROUP), "chatListView");
        }).then(OPENS, () -> {
            NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.chatInfoDidLoad, full[0], 0, false, false);
            list = ((MentionsContainerView) SaveTest.field(page, "mentionContainer")).getListView();
            input().setFieldText("Hi @an");
        });
        becomes("@ offers the members of the group", true, () -> reads("Ann"));
        proof.then(MOVES, () -> hold("Ann"))
                .then(MOVES, () -> {
                    Proof.that(Proof.dialog().contains(getString(R.string.NekoMentionName)), "a hold on a person asks for the name to show", Proof.dialog());
                    Check.same("their own name stands there", "Ann", Proof.write("Boss"));
                    Proof.press(AlertDialog.BUTTON_POSITIVE);
                })
                .then(MOVES, () -> {
                    final Editable text = input().getEditField().getText();
                    final URLSpanUserMention[] mentions = text.getSpans(0, text.length(), URLSpanUserMention.class);
                    Check.same("the other name is in the text", "Hi Boss ", text);
                    Check.same("and is a mention of this person", "Boss = " + id(ANN), mentions.length == 0 ? "none" : text.subSequence(text.getSpanStart(mentions[0]), text.getSpanEnd(mentions[0])) + " = " + mentions[0].getURL());
                    input().setFieldText("");
                });
        close();
    }

    private ChatActivityEnterView input() {
        return ((ChatActivity) page).getChatActivityEnterView();
    }

    private void notice() {
        proof.then(0, () -> {
            MediaController.getInstance().recordingAudio = new TLRPC.TL_document();
            SpecialNotice.show(account, mc.getUser(id(ANN)), PersonEvents.ONLINE, "");
        }).then(100, () -> {
            MediaController.getInstance().recordingAudio = null;
            SpecialNotice.show(account, mc.getUser(id(BOB)), PersonEvents.ONLINE, "");
        }).until(LONGEST, () -> shown(ANN) != null && shown(BOB) != null).then(0, () -> {
            final Notification quiet = shown(ANN), loud = shown(BOB);
            Proof.that(quiet != null && ("silent".equals(quiet.getGroup()) || (quiet.flags & 1 << 17) != 0), "\"Ann is online\" makes no sound while a voice message is recorded", quiet);
            Proof.that(loud != null && loud.getGroup() == null, "afterwards it does", loud);
            for (int who : new int[]{ANN, BOB}) notices().cancel(tag(who), PersonEvents.ONLINE);
        });
    }

    private static NotificationManager notices() {
        return ApplicationLoader.applicationContext.getSystemService(NotificationManager.class);
    }

    private String tag(int who) {
        return "special_" + account + "_" + id(who);
    }

    private Notification shown(int who) {
        for (StatusBarNotification notice : notices().getActiveNotifications()) if (tag(who).equals(notice.getTag())) return notice.getNotification();
        return null;
    }

    // endregion
}
