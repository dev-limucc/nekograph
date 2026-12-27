package org.nekograph.feature.account;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.nekograph.design.Readable;
import org.nekograph.feature.lock.HiddenAccounts;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;

/** Small round marks at the corners of an account's picture, for what is special about it. */
public final class AccountMarks extends Drawable {

    private static final int TOP_LEFT = 0, TOP_RIGHT = 1, BOTTOM_LEFT = 2, BOTTOM_RIGHT = 3;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Drawable[] icons = new Drawable[4];
    private final int[] grounds = new int[4];
    private final Theme.ResourcesProvider colors;

    private AccountMarks(Context context, int account, Theme.ResourcesProvider colors) {
        this.colors = colors;
        if (Accounts.isAlways(account)) set(context, TOP_LEFT, R.drawable.neko_account_always, Theme.key_featuredStickers_addButton);
        if (Accounts.isFirst(account)) set(context, TOP_RIGHT, R.drawable.neko_account_first, Theme.key_featuredStickers_addButton);
        if (HiddenAccounts.isHidden(account)) set(context, BOTTOM_LEFT, R.drawable.neko_account_hidden, Theme.key_featuredStickers_addButton);
        if (Accounts.isResting(account)) set(context, BOTTOM_RIGHT, R.drawable.neko_account_rests, Theme.key_chats_unreadCounterMuted);
        else if (Accounts.isOff(account)) set(context, BOTTOM_RIGHT, R.drawable.neko_account_off, Theme.key_text_RedBold);
        else if (Accounts.quietUntil(account) != 0) set(context, BOTTOM_RIGHT, R.drawable.neko_account_quiet, Theme.key_chats_unreadCounterMuted);
    }

    /** picture: a view of size dp in both directions; a row that is used again loses the marks of its last account. */
    public static void show(View picture, int size, int account, Theme.ResourcesProvider colors) {
        final AccountMarks marks = new AccountMarks(picture.getContext(), account, colors);
        marks.setBounds(0, 0, dp(size), dp(size));
        picture.getOverlay().clear();
        picture.getOverlay().add(marks);
        picture.setContentDescription(Accounts.state(account));
    }

    private void set(Context context, int corner, int icon, int ground) {
        icons[corner] = context.getDrawable(icon).mutate();
        grounds[corner] = ground;
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        final float round = Math.max(dp(6), getBounds().width() * .18f);
        for (int i = 0; i < icons.length; i++) {
            if (icons[i] == null) continue;
            final float x = i % 2 == 0 ? getBounds().left + round : getBounds().right - round;
            final float y = i < BOTTOM_LEFT ? getBounds().top + round : getBounds().bottom - round;
            paint.setColor(Theme.getColor(Theme.key_windowBackgroundWhite, colors));
            canvas.drawCircle(x, y, round, paint);
            paint.setColor(Theme.getColor(grounds[i], colors));
            canvas.drawCircle(x, y, round - dp(1), paint);
            final int half = Math.round(round * .66f);
            icons[i].setBounds(Math.round(x) - half, Math.round(y) - half, Math.round(x) + half, Math.round(y) + half);
            icons[i].setColorFilter(new PorterDuffColorFilter(Readable.seen(0xFFFFFFFF, Theme.getColor(grounds[i], colors)), PorterDuff.Mode.SRC_IN));
            icons[i].draw(canvas);
        }
    }

    @Override
    public void setAlpha(int alpha) {
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter filter) {
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
