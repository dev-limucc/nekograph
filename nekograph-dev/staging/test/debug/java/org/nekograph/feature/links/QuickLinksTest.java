package org.nekograph.feature.links;

import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.Check;
import org.nekograph.Proof;
import org.nekograph.feature.chatlist.MainMenu;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.LaunchActivity;

/** The quick links that nobody has changed, what a link may open, and what is said about a wrong address. */
public final class QuickLinksTest {

    private QuickLinksTest() {
    }

    public static void logic() {
        final StringBuilder first = new StringBuilder();
        for (QuickLink l : QuickLinks.load()) first.append(l.type == QuickLink.APP ? l.data : l.type == QuickLink.GAP ? "|" : l.type == QuickLink.BOTS ? "bots" : "?").append(' ');
        Check.same("the quick links begin with the entries of Telegraph", "downloads file_manager favorites categories contacts_changes id_finder special_contact contact_tracker ai_bot | bots ", first);

        final StringBuilder offered = new StringBuilder();
        for (String key : new String[]{MainMenu.SEARCH, MainMenu.NEW, MainMenu.BOTS, MainMenu.LOCK, MainMenu.CATEGORIES, "timeline"}) offered.append(QuickLinks.offers(MainMenu.SET.get(key))).append(' ');
        Check.same("a link opens neither what needs the chat list nor a lock without a code, but the page of categories without any", "false false false false true true ", offered);

        final StringBuilder names = new StringBuilder();
        for (String text : new String[]{"@tester_1", "https://t.me/tester_1", "T.me/Tester_1", "abc", "1tester", "two words"}) names.append(QuickLinks.username(text)).append(' ');
        Check.same("a username is taken in every form, nothing else is", "tester_1 tester_1 Tester_1 null null null ", names);
        final StringBuilder addresses = new StringBuilder();
        for (String text : new String[]{"example.com", "http://example.com/a?b=c", "tg://settings", "tg://", "example", "two words.com"}) addresses.append(QuickLinks.address(text)).append(' ');
        Check.same("an address is taken with and without its beginning, nothing else is", "https://example.com http://example.com/a?b=c tg://settings null null null ", addresses);
    }

    /** Two new links, both with a wrong address first. */
    public static void page(Proof proof) {
        proof.then(0, () -> top().presentFragment(new QuickLinksActivity(), false, true));
        add(proof, R.string.NekoLinksLink, "nonsense", R.string.NekoLinksBadAddress, "example.com");
        add(proof, R.string.NekoLinksChat, "two words", R.string.NekoLinksBadUsername, "@tester_1");
        proof.then(200, () -> top().finishFragment(false));
    }

    private static void add(Proof proof, int kind, String wrong, int reason, String right) {
        proof.then(600, () -> Check.press(top().getFragmentView(), getString(R.string.Add)))
                .then(400, () -> Proof.tap(getString(kind)))
                .then(400, () -> answer(wrong))
                .then(200, () -> {
                    Check.shows("a wrong address of a " + (kind == R.string.NekoLinksChat ? "chat" : "page") + ": the question stays and says why", Proof.dialog(), getString(reason), true);
                    answer(right);
                })
                .then(600, () -> {
                    Check.shows("a right one: the next question is the name", Proof.dialog(), getString(R.string.NekoLinksName), true);
                    top().getVisibleDialog().dismiss();
                });
    }

    private static BaseFragment top() {
        return LaunchActivity.getLastFragment();
    }

    private static void answer(String text) {
        Proof.write(text);
        Proof.press(AlertDialog.BUTTON_POSITIVE);
    }
}
