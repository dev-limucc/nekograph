package org.nekograph.feature.profile;

import org.nekograph.core.Setting;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.Cells.UserInfoCell;

/** The month an account was made: Telegram's own word, else a guess from the ID, because IDs grow with time. */
public final class AccountAge {

    public static final Setting guess = Setting.toggle("account_age", R.string.NekoAgeGuess, false).info(R.string.NekoAgeGuessInfo).keywords("account created registered registration age old since month id");

    /** An ID and the second it was given out. */
    static final long[][] KNOWN = {
            {2768409, 1383264000}, {7679610, 1388448000}, {11538514, 1391212000}, {44634663, 1399334000}, {54845238, 1411257000},
            {63263518, 1414454000}, {101260938, 1425600000}, {130029930, 1441324000}, {171295414, 1457481000}, {222021233, 1465344000},
            {278941742, 1473465000}, {337808429, 1487707000}, {400169472, 1501459000}, {805158066, 1563208000}, {1974255900, 1634000000},
            {5000000000L, 1640995200}, {6000000000L, 1677628800}, {7000000000L, 1706745600}, {7500000000L, 1727740800}, {8000000000L, 1748736000}};

    private AccountAge() {
    }

    /** "March 2019", as a guess "~ March 2019", or nothing. */
    static String of(TLRPC.User user, TLRPC.PeerSettings settings) {
        if (settings != null && settings.registration_month != null) return UserInfoCell.displayDate(settings.registration_month);
        if (!guess.on() || user.bot || UserObject.isDeleted(user) || MessagesController.isSupportUser(user)) return "";
        return "~ " + LocaleController.formatYearMont(estimate(user.id, System.currentTimeMillis() / 1000), true);
    }

    /** On the straight line between the two nearest known IDs, but not before the first one and not in the future. */
    static long estimate(long id, long now) {
        int i = 1;
        while (i < KNOWN.length - 1 && id > KNOWN[i][0]) i++;
        final long[] a = KNOWN[i - 1], b = KNOWN[i];
        final double way = (double) (id - a[0]) / (b[0] - a[0]);
        return Math.max(KNOWN[0][1], Math.min(now, a[1] + (long) (way * (b[1] - a[1]))));
    }
}
