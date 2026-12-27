package org.nekograph.feature.notify;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.nekograph.core.ChatFlags;
import org.nekograph.core.Setting;
import org.nekograph.core.Texts;
import org.nekograph.design.ChatFace;
import org.nekograph.feature.account.Accounts;
import org.nekograph.feature.lock.Locks;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_update;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.WebviewActivity;

import java.util.HashMap;
import java.util.Map;

/** Short lines over the app: who types, comes, goes or reads. They live in our own window and take no touches. */
public final class ToastNotice {

    private static final int TYPING = 1, ONLINE = 2, OFFLINE = 4, READ = 8;
    private static final int NAME_MAX = 26, STAY = 3000, TYPING_GAP = 8000;

    public static final Setting types = Setting.flags("toast_types", R.string.NekoTnTypes, 0, R.string.NekoTnTyping, R.string.NekoTnOnline, R.string.NekoTnOffline, R.string.NekoTnRead).none(R.string.NotificationDisabled).info(R.string.NekoTnTypesInfo);
    public static final Setting noGroups = Setting.toggle("toast_no_group_typing", R.string.NekoTnNoGroups, false).info(R.string.NekoTnNoGroupsInfo);
    public static final Setting favorites = Setting.toggle("toast_only_favorites", R.string.NekoTnFavorites, false).info(R.string.NekoTnFavoritesInfo);
    public static final Setting noGames = Setting.toggle("toast_not_in_games", R.string.NekoTnGames, false).info(R.string.NekoTnGamesInfo);
    public static final Setting bottom = Setting.toggle("toast_bottom", R.string.NekoTnBottom, false).info(R.string.NekoTnBottomInfo);
    public static final Setting textColor = Setting.color("toast_text_color", R.string.NekoTnTextColor, 0xffffffff).alpha();
    public static final Setting backColor = Setting.color("toast_back_color", R.string.NekoTnBackColor, 0x88000000).alpha();
    public static final Setting opacity = Setting.slider("toast_opacity", R.string.NekoTnOpacity, 100, 10, 100);
    public static final Setting side = Setting.pick("toast_side", R.string.NekoTnSide, 1, R.string.NekoTnLeft, R.string.NekoTnCenter, R.string.NekoTnRight).info(R.string.NekoTnSideInfo);
    public static final Setting size = Setting.slider("toast_size", R.string.NekoTnSize, 13, 8, 30);
    public static final Setting margin = Setting.slider("toast_margin", R.string.NekoTnMargin, 0, 0, 300);
    public static final Setting test = Setting.action("toast_test", R.string.NekoTnTest, f -> show(getString(R.string.NekoTnSample)));

    private static final Map<Long, Long> typed = new HashMap<>();
    private static final Runnable hide = ToastNotice::hide;
    private static TextView view;

    static {
        Locks.listen(hide);
    }

    private ToastNotice() {
    }

    /** Every update of the server, before Telegram applies it. */
    public static void update(int account, TLRPC.Update update) {
        if (types.get() == 0 || account != UserConfig.selectedAccount || Accounts.isQuiet(account)) return;
        if (update instanceof TL_update.TL_updateUserTyping) typing(account, ((TL_update.TL_updateUserTyping) update).user_id, 0);
        else if (update instanceof TL_update.TL_updateChatUserTyping) typing(account, -((TL_update.TL_updateChatUserTyping) update).chat_id, 0);
        else if (update instanceof TL_update.TL_updateChannelUserTyping) {
            final TL_update.TL_updateChannelUserTyping u = (TL_update.TL_updateChannelUserTyping) update;
            typing(account, -u.channel_id, u.top_msg_id);
        } else if (update instanceof TL_update.TL_updateUserStatus) status(account, (TL_update.TL_updateUserStatus) update);
        else if (update instanceof TL_update.TL_updateReadHistoryOutbox) {
            final TLRPC.Peer peer = ((TL_update.TL_updateReadHistoryOutbox) update).peer;
            if (peer instanceof TLRPC.TL_peerUser) tell(account, READ, peer.user_id, R.string.NekoSpRead);
        }
    }

    private static void status(int account, TL_update.TL_updateUserStatus update) {
        final TLRPC.User user = MessagesController.getInstance(account).getUser(update.user_id);
        if (!UserObject.isContact(user)) return;
        final int now = ConnectionsManager.getInstance(account).getCurrentTime();
        final boolean was = user.status != null && user.status.expires > now;
        final boolean is = update.status instanceof TLRPC.TL_userStatusOnline && update.status.expires > now;
        if (is && !was) tell(account, ONLINE, user.id, R.string.NekoSpOnline);
        else if (was && update.status instanceof TLRPC.TL_userStatusOffline) tell(account, OFFLINE, user.id, R.string.NekoSpOffline);
    }

    private static void tell(int account, int type, long person, int text) {
        if ((types.get() & type) == 0) return;
        AndroidUtilities.runOnUIThread(() -> {
            final TLRPC.User user = MessagesController.getInstance(account).getUser(person);
            if (user == null || user.self || user.bot || !wanted(account, person) || type == READ && isOpen(person)) return;
            show(formatString(text, name(account, person)));
        });
    }

    /** Telegram makes the words; they are ready a moment after the update. */
    private static void typing(int account, long dialog, int topic) {
        if ((types.get() & TYPING) == 0 || dialog < 0 && noGroups.on()) return;
        AndroidUtilities.runOnUIThread(() -> {
            final CharSequence words = MessagesController.getInstance(account).getPrintingString(dialog, topic, false);
            final long now = System.currentTimeMillis();
            if (TextUtils.isEmpty(words) || !wanted(account, dialog) || isOpen(dialog)) return;
            final Long last = typed.put(dialog, now);
            if (last == null || now - last > TYPING_GAP) show(name(account, dialog) + ": " + words.toString().replace("**oo**", "oo"));
        }, 300);
    }

    private static String name(int account, long dialog) {
        final String name = ChatFace.name(account, dialog).toString();
        return Texts.shortened(name, NAME_MAX);
    }

    /** In the hidden section only the hidden chats, outside only the others. */
    private static boolean wanted(int account, long dialog) {
        return !Locks.isLocked(account, dialog) && !Locks.excludes(account, dialog) && (!favorites.on() || ChatFlags.has(account, dialog, ChatFlags.FAVORITE));
    }

    private static boolean isOpen(long dialog) {
        final BaseFragment page = LaunchActivity.getLastFragment();
        return page instanceof ChatActivity && ((ChatActivity) page).getDialogId() == dialog;
    }

    private static void show(String line) {
        final LaunchActivity activity = LaunchActivity.instance;
        if (activity == null || !LaunchActivity.isResumed || ApplicationLoader.mainInterfacePaused || AndroidUtilities.needShowPasscode() || SharedConfig.isWaitingForPasscodeEnter) return;
        if (noGames.on() && LaunchActivity.getLastFragment() instanceof WebviewActivity) return;
        final String old = view == null ? "" : view.getText().toString();
        if (view != null && view.getContext() != activity) hide();
        final boolean fresh = view == null;
        if (fresh) {
            view = new TextView(activity);
            view.setPadding(dp(12), dp(7), dp(12), dp(7));
            ((ViewGroup) activity.getWindow().getDecorView()).addView(view);
        }
        view.setText(old.isEmpty() || old.equals(line) || old.indexOf('\n') >= 0 ? line : old + "\n" + line);
        view.setTextSize(TypedValue.COMPLEX_UNIT_DIP, size.get());
        view.setTextColor(textColor.get());
        view.setBackground(Theme.createRoundRectDrawable(dp(16), backColor.get()));
        final int edge = dp(8 + margin.get());
        final FrameLayout.LayoutParams place = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                (bottom.on() ? Gravity.BOTTOM : Gravity.TOP) | new int[]{Gravity.LEFT, Gravity.CENTER_HORIZONTAL, Gravity.RIGHT}[side.get()]);
        place.setMargins(dp(8), AndroidUtilities.statusBarHeight + edge, dp(8), AndroidUtilities.navigationBarHeight + edge);
        view.setLayoutParams(place);
        if (fresh) view.setAlpha(0f);
        view.animate().alpha(opacity.get() / 100f).setDuration(150).start();
        AndroidUtilities.cancelRunOnUIThread(hide);
        AndroidUtilities.runOnUIThread(hide, STAY);
    }

    private static void hide() {
        if (view != null && view.getParent() != null) ((ViewGroup) view.getParent()).removeView(view);
        view = null;
    }
}
