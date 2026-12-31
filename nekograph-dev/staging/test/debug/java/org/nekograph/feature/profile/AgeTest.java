package org.nekograph.feature.profile;

import static org.nekograph.feature.profile.AccountAge.KNOWN;

import org.nekograph.Check;
import org.telegram.tlgen.*;

/** The estimated month of a registration. */
public final class AgeTest {

    private static final int NOW = 1766600000;

    private AgeTest() {
    }

    public static void run() {
        int wrong = 0, between = 0;
        for (int i = 0; i < KNOWN.length; i++) {
            if (AccountAge.estimate(KNOWN[i][0], NOW) != KNOWN[i][1]) wrong++;
            if (i > 0 && Math.abs(AccountAge.estimate((KNOWN[i - 1][0] + KNOWN[i][0]) / 2, NOW) - (KNOWN[i - 1][1] + KNOWN[i][1]) / 2) > 2) between++;
        }
        Check.same("the 20 known IDs", "20, wrong 0", KNOWN.length + ", wrong " + wrong);
        Check.same("half way between two of them", 0, between);
        boolean grows = true;
        for (long id = 1, last = 0; id < 9_000_000_000L; id += 9_000_000) {
            final long now = AccountAge.estimate(id, NOW);
            grows &= now >= last;
            last = now;
        }
        Check.same("a bigger ID is never older", true, grows);
        Check.same("before the first one", KNOWN[0][1], AccountAge.estimate(1, NOW));
        Check.same("never later than now", NOW, AccountAge.estimate(9_000_000_000L, NOW));

        final TLGen_User user = user(), bot = user(), gone = user();
        bot.bot = true;
        gone.deleted = true;
        final TLGen_PeerSettings told = new TLGen_PeerSettings_peerSettings();
        told.registration_month = "03.2019";
        final boolean before = AccountAge.guess.on();
        AccountAge.guess.set(false);
        Check.same("off: nothing is guessed", "", AccountAge.of(user, null));
        Check.same("off: the month of Telegram", "March 2019", AccountAge.of(user, told));
        AccountAge.guess.set(true);
        Check.same("on: a guess", "~ July 2017", AccountAge.of(user, null));
        Check.same("on: a guess when Telegram tells no month", "~ July 2017", AccountAge.of(user, new TLGen_PeerSettings_peerSettings()));
        Check.same("on: the month of Telegram wins", "March 2019", AccountAge.of(user, told));
        Check.same("on: not for a bot", "", AccountAge.of(bot, null));
        Check.same("on: not for a deleted account", "", AccountAge.of(gone, null));
        AccountAge.guess.set(before);
    }

    private static TLGen_User user() {
        final TLGen_User user = new TLGen_User_user();
        user.id = 400169472;
        return user;
    }
}
