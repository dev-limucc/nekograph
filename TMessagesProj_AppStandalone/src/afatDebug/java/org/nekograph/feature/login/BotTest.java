package org.nekograph.feature.login;

import static org.telegram.messenger.LocaleController.formatPluralString;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.Proof;
import org.nekograph.feature.download.SaveTest;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.NativeByteBuffer;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.LoginActivity;

/** Logs in as a bot and keeps one alive, without a network: the first of two made-up accounts is a person, the second a bot, the third place is free. */
public final class BotTest {

    private static final int PERSON = 0, BOT = 1, FREE = 2;
    private static final String SECRET = ":abcdefghijklmnopqrstuvwxyz_ABCDE-123";

    private BotTest() {
    }

    public static String run() throws Exception {
        final Class<? extends TLObject> login = Class.forName("org.nekograph.feature.login.BotLogin$Request").asSubclass(TLObject.class);
        final long bot = UserConfig.getInstance(BOT).getClientUserId();
        return new Proof("bot")
                .then(0, () -> {
                    UserConfig.getInstance(BOT).getCurrentUser().bot = true;
                    LaunchActivity.getLastFragment().presentFragment(new LoginActivity(FREE));
                })
                .then(2000, () -> Proof.that(Proof.tap(getString(R.string.NekoBotLogin)), "the login page has a way for bots", Proof.screen()))
                .then(900, () -> {
                    Proof.that(Proof.dialog().contains(getString(R.string.NekoBotLoginInfo)), "the window says what does not work for bots", Proof.dialog());
                    final String before = Proof.write(bot + SECRET);
                    Proof.that(before.isEmpty(), "its text field is empty", before);
                    Proof.press(AlertDialog.BUTTON_POSITIVE);
                })
                .then(900, () -> {
                    Proof.that(Proof.note().contains(getString(R.string.AccountAlreadyLoggedIn)), "a bot that is on this phone already is refused", Proof.note());
                    Proof.that(Proof.asked(FREE, login) == null, "Telegram is not asked about it", "asked");
                    Proof.tap(getString(R.string.NekoBotLogin));
                })
                .then(900, () -> {
                    Proof.write("880000999" + SECRET);
                    Proof.press(AlertDialog.BUTTON_POSITIVE);
                })
                .until(3000, () -> Proof.asked(FREE, login) != null)
                .then(0, () -> Proof.refuse(FREE, login, 420, "FLOOD_WAIT_30"))
                .then(900, () -> {
                    final String wait = formatString(R.string.FloodWaitTime, formatPluralString("Seconds", 30));
                    Proof.that(Proof.dialog().contains(wait), "asked too often: it says how long to wait", Proof.dialog());
                    Proof.press(AlertDialog.BUTTON_POSITIVE);
                    BotLogin.failed(LaunchActivity.getLastFragment(), "ACCESS_TOKEN_INVALID");
                })
                .then(600, () -> {
                    Proof.that(Proof.note().contains(getString(R.string.NekoBotLoginWrong)), "a wrong token has its own words", Proof.note());
                    LaunchActivity.getLastFragment().finishFragment();
                    askWhatWasMissed();
                })
                .until(3000, () -> Proof.asked(PERSON, TLRPC.TL_updates_getDifference.class) != null && Proof.asked(BOT, TLRPC.TL_updates_getDifference.class) != null)
                .then(0, () -> {
                    Proof.that(isWaiting(PERSON) && isWaiting(BOT), "both accounts ask what they missed", isWaiting(PERSON) + " " + isWaiting(BOT));
                    for (int a : new int[]{PERSON, BOT}) Proof.refuse(a, TLRPC.TL_updates_getDifference.class, 500, "MADE_UP");
                })
                .then(900, () -> {
                    Proof.that(!isWaiting(BOT) && Proof.asked(BOT, TLRPC.TL_updates_getState.class) != null, "refused: the bot goes on from now", isWaiting(BOT));
                    Proof.that(!isWaiting(PERSON) && Proof.asked(PERSON, TLRPC.TL_updates_getState.class) == null, "refused: a person's account skips nothing", isWaiting(PERSON));
                    askWhatWasMissed();
                })
                .until(3000, () -> Proof.asked(PERSON, TLRPC.TL_updates_getDifference.class) != null && Proof.asked(BOT, TLRPC.TL_updates_getDifference.class) != null)
                .then(0, () -> {
                    for (int a : new int[]{PERSON, BOT}) garble(a, TLRPC.TL_updates_getDifference.class);
                })
                .then(900, () -> {
                    Proof.that(!isWaiting(BOT) && Proof.asked(BOT, TLRPC.TL_updates_getState.class) != null, "an answer nobody can read: the bot goes on from now", isWaiting(BOT));
                    Proof.that(Proof.asked(PERSON, TLRPC.TL_updates_getState.class) == null, "an answer nobody can read: a person's account is left as it was", "asked");
                    for (int a : new int[]{PERSON, BOT}) {
                        rest(a);
                        MediaDataController.getInstance(a).loadFeaturedStickers(false, false);
                        MessagesController.getInstance(a).forceResetDialogs();
                    }
                })
                .then(900, () -> {
                    Proof.that(Proof.asked(BOT, TLRPC.TL_messages_getFeaturedStickers.class) == null && Proof.asked(PERSON, TLRPC.TL_messages_getFeaturedStickers.class) != null, "only a person asks for popular stickers", "wrong");
                    Proof.that(Proof.asked(BOT, TLRPC.TL_messages_getDialogs.class) == null && Proof.asked(BOT, TLRPC.TL_messages_getPinnedDialogs.class) == null, "a bot does not ask for its chat list", "asked");
                    Proof.that(Proof.asked(PERSON, TLRPC.TL_messages_getDialogs.class) != null && Proof.asked(PERSON, TLRPC.TL_messages_getPinnedDialogs.class) != null, "a person does", "not asked");
                    Proof.that(Proof.asked(BOT, TLRPC.TL_updates_getState.class) != null, "too much was missed: the bot goes on from now", "not asked");
                })
                .run();
    }

    private static boolean isWaiting(int account) {
        return MessagesController.getInstance(account).gettingDifference;
    }

    /** As if nothing was asked before. */
    private static void rest(int account) throws Exception {
        final MessagesController mc = MessagesController.getInstance(account);
        mc.gettingDifference = mc.updatingState = false;
        ((boolean[]) SaveTest.field(MediaDataController.getInstance(account), "loadingFeaturedStickers"))[0] = false;
        Proof.forget(account, TLRPC.TL_updates_getState.class);
        Proof.forget(account, TLRPC.TL_updates_getDifference.class);
        Proof.forget(account, TLRPC.TL_messages_getDialogs.class);
        Proof.forget(account, TLRPC.TL_messages_getPinnedDialogs.class);
        Proof.forget(account, TLRPC.TL_messages_getFeaturedStickers.class);
    }

    private static void askWhatWasMissed() throws Exception {
        for (int a : new int[]{PERSON, BOT}) {
            rest(a);
            MessagesStorage.getInstance(a).setLastPtsValue(1000);
            MessagesController.getInstance(a).getDifference(1000, 1, 1, false);
        }
    }

    private static void garble(int account, Class<? extends TLObject> kind) throws Exception {
        final NativeByteBuffer answer = new NativeByteBuffer(8);
        answer.writeInt32(0x12345678);
        answer.writeInt32(0);
        ConnectionsManager.onRequestComplete(account, Proof.asked(account, kind).getKey(), (long) SaveTest.field(answer, "address"), 0, null, 0, 0, 0, 0);
    }
}
