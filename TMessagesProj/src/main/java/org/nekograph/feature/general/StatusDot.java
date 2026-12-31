package org.nekograph.feature.general;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.Theme;

/** The circle at a photo: coloured online, light grey within a day, grey longer ago, black unknown. */
public final class StatusDot {

    private static final int RECENTLY = 0xffcccccc, LONG_AGO = 0xff888888, UNKNOWN = Color.BLACK, DAY = 24 * 60 * 60;
    private static final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private StatusDot() {
    }

    public static void draw(Canvas canvas, int account, TLGen_User user, RectF photo, Theme.ResourcesProvider colors) {
        draw(canvas, account, user, LocaleController.isRTL ? photo.left + dp(6) : photo.right - dp(6), photo.bottom - dp(6), Theme.key_windowBackgroundWhite, colors);
    }

    /** For a row whose picture is a round view: on its edge below, towards the name. around: the colour behind the row. */
    public static void draw(Canvas canvas, int account, TLGen_User user, View photo, int around, Theme.ResourcesProvider colors) {
        final float half = photo.getWidth() / 2f, edge = .7f * half, x = photo.getX() + half;
        draw(canvas, account, user, x > ((View) photo.getParent()).getWidth() / 2f ? x - edge : x + edge, photo.getY() + half + edge, around, colors);
    }

    private static void draw(Canvas canvas, int account, TLGen_User user, float x, float y, int around, Theme.ResourcesProvider colors) {
        if (!General.statusDot.on() || !isPerson(user)) return;
        paint.setColor(Theme.getColor(around, colors));
        canvas.drawCircle(x, y, dp(7), paint);
        paint.setColor(color(account, user, Theme.getColor(Theme.key_chats_onlineCircle, colors)));
        canvas.drawCircle(x, y, dp(5), paint);
    }

    /** Not a bot, not me, nobody who is gone and not Telegram itself. */
    public static boolean isPerson(TLGen_User user) {
        return !UserObject.isDeleted(user) && !user.bot && !user.self && !MessagesController.isSupportUser(user)
                && !UserObject.isReplyUser(user) && !UserObject.isAnonymous(user) && user.id != UserObject.VERIFY && user.id != UserObject.OAUTH;
    }

    private static int color(int account, TLGen_User user, int online) {
        final TLGen_UserStatus status = user.status;
        final int now = ConnectionsManager.getInstance(account).getCurrentTime();
        if (status != null && status.expires > now || MessagesController.getInstance(account).onlinePrivacy.containsKey(user.id)) return online;
        if (status == null || status instanceof TLGen_UserStatus_userStatusEmpty) return UNKNOWN;
        if (status instanceof TLGen_UserStatus_userStatusRecently || status.expires == -100 || status.expires > now - DAY) return RECENTLY;
        return LONG_AGO;
    }
}
