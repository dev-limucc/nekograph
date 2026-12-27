package org.nekograph.design;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import org.nekograph.feature.general.StatusDot;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.CounterView;
import org.telegram.ui.Components.LayoutHelper;

/** One row of a list the user manages: name, a line under it, bin and gear, and if wanted an icon before and a badge behind the name. */
public final class ManageCell extends FrameLayout {

    private final TextView name, count;
    public final ImageView settings, remove;
    private final ImageView image;
    public BackupImageView avatar;
    /** Whose picture it is, 0 for none. */
    public long dialog;
    /** The person as they were, when the picture is one of that time. */
    public TLRPC.User past;
    private int account;
    private CounterView counter;
    private boolean divider;
    private boolean tall;

    public ManageCell(Context context) {
        super(context);
        setWillNotDraw(false);
        final boolean rtl = LocaleController.isRTL;
        final int start = (rtl ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP;
        name = text(16, Theme.key_windowBackgroundWhiteBlackText);
        addView(name, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, start, rtl ? 106 : 21, 10, rtl ? 21 : 106, 0));
        count = text(13, Theme.key_windowBackgroundWhiteGrayText2);
        addView(count, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, start, rtl ? 106 : 21, 35, rtl ? 21 : 106, 0));
        image = new ImageView(context);
        image.setScaleType(ImageView.ScaleType.CENTER);
        ThemeBind.colorFilter(image, Theme.key_windowBackgroundWhiteGrayIcon, PorterDuff.Mode.SRC_IN);
        image.setVisibility(GONE);
        addView(image, LayoutHelper.createFrame(40, 40, (rtl ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL, 13, 0, 13, 0));
        settings = button(R.drawable.msg_settings, R.string.Settings, 21);
        remove = button(R.drawable.msg_delete, R.string.Delete, 61);
    }

    private TextView text(int size, int color) {
        final TextView v = new TextView(getContext());
        v.setTextSize(TypedValue.COMPLEX_UNIT_DIP, size);
        ThemeBind.textColor(v, color);
        v.setSingleLine();
        v.setEllipsize(TextUtils.TruncateAt.END);
        return v;
    }

    private ImageView button(int icon, int description, int side) {
        final boolean rtl = LocaleController.isRTL;
        final ImageView v = new ImageView(getContext());
        v.setScaleType(ImageView.ScaleType.CENTER);
        v.setImageResource(icon);
        ThemeBind.colorFilter(v, Theme.key_windowBackgroundWhiteGrayIcon, PorterDuff.Mode.SRC_IN);
        Press.icon(v, null);
        v.setContentDescription(getString(description));
        addView(v, LayoutHelper.createFrame(40, 40, (rtl ? Gravity.LEFT : Gravity.RIGHT) | Gravity.CENTER_VERTICAL, rtl ? side : 0, 0, rtl ? 0 : side, 0));
        return v;
    }

    /** icon and badge: 0 for none; badgeName is read out by a screen reader. */
    public void set(int icon, CharSequence title, CharSequence text, int badge, CharSequence badgeName, boolean removable, boolean divider) {
        this.divider = divider;
        image.setVisibility(icon == 0 ? GONE : VISIBLE);
        if (icon != 0) image.setImageResource(icon);
        for (TextView v : new TextView[]{name, count}) {
            final MarginLayoutParams p = (MarginLayoutParams) v.getLayoutParams();
            if (LocaleController.isRTL) p.rightMargin = dp(icon == 0 ? 21 : 64);
            else p.leftMargin = dp(icon == 0 ? 21 : 64);
            v.setLayoutParams(p);
        }
        final boolean alone = TextUtils.isEmpty(text);
        final LayoutParams place = (LayoutParams) name.getLayoutParams();
        place.gravity = place.gravity & Gravity.HORIZONTAL_GRAVITY_MASK | (alone ? Gravity.CENTER_VERTICAL : Gravity.TOP);
        place.topMargin = alone ? 0 : dp(10);
        name.setText(title);
        tall = text != null && TextUtils.indexOf(text, '\n') >= 0;
        count.setSingleLine(!tall);
        if (tall) count.setMaxLines(3);
        count.setText(text);
        remove.setVisibility(removable ? VISIBLE : GONE);
        setContentDescription(title + (alone ? "" : ", " + text));
        setBadge(badge, badgeName, Theme.key_windowBackgroundWhiteBlackText);
        invalidate();
    }

    /** A small icon after the name; 0 for none. */
    public void setBadge(int icon, CharSequence means, int color) {
        Drawable mark = null;
        if (icon != 0) {
            mark = getContext().getDrawable(icon).mutate();
            ThemeBind.drawableColorFilter(name, mark, color, PorterDuff.Mode.SRC_IN);
            setContentDescription(getContentDescription() + ", " + means);
        }
        name.setCompoundDrawablePadding(dp(4));
        name.setCompoundDrawablesRelativeWithIntrinsicBounds(null, null, mark, null);
    }

    /** The icon white on a round ground, and dots for a menu. */
    public void setRound(int icon, int color, CharSequence title, CharSequence text, boolean divider) {
        set(icon, title, text, 0, null, false, divider);
        ThemeBind.fillBackground(image, Theme.createCircleDrawable(dp(40), Theme.getColor(color)), ThemeBind.of(color));
        image.setColorFilter(new PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN));
        settings.setImageResource(R.drawable.ic_ab_other);
        settings.setContentDescription(getString(R.string.AccDescrMoreOptions));
    }

    /** A chat with its photo; there is nothing to set up, so no gear. */
    public void setChat(int account, long dialog, CharSequence text, boolean removable, boolean divider) {
        setPicture(ChatFace.name(account, dialog), text, removable, divider).setRoundRadius(dp(20));
        this.account = account;
        this.dialog = dialog;
        ChatFace.show(avatar, account, dialog);
    }

    public void setPast(TLRPC.User then) {
        past = then;
        avatar.setForUserOrChat(then, new AvatarDrawable(then));
    }

    /** A picture before the name and no gear; the caller fills the picture. */
    public BackupImageView setPicture(CharSequence title, CharSequence text, boolean removable, boolean divider) {
        if (avatar == null) {
            avatar = new BackupImageView(getContext());
            addView(avatar, LayoutHelper.createFrame(40, 40, (LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL, 13, 0, 13, 0));
        }
        dialog = 0;
        past = null;
        set(R.drawable.msg_openprofile, title, text, 0, null, removable, divider);
        image.setVisibility(GONE);
        setGear(false);
        return avatar;
    }

    /** Without the gear the bin takes its place. */
    public void setGear(boolean gear) {
        settings.setVisibility(gear ? VISIBLE : GONE);
        place(remove, gear ? 61 : 13);
    }

    private static void place(View v, int side) {
        final MarginLayoutParams p = (MarginLayoutParams) v.getLayoutParams();
        p.setMargins(LocaleController.isRTL ? dp(side) : 0, 0, LocaleController.isRTL ? 0 : dp(side), 0);
        v.setLayoutParams(p);
    }

    /** A round counter where the bin of other rows is, or before the gear. */
    public void setCounter(int count) {
        if (counter == null) {
            counter = new CounterView(getContext(), null);
            counter.setColors(Theme.key_chats_unreadCounterText, Theme.key_chats_unreadCounter);
            counter.setGravity(LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT);
            addView(counter, LayoutHelper.createFrame(60, 28, (LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT) | Gravity.CENTER_VERTICAL));
        }
        place(counter, settings.getVisibility() == VISIBLE ? 61 : 21);
        counter.setCount(count, false);
    }

    /** Greyed out: the entry is kept but hidden. */
    public void setOff(boolean off) {
        for (View v : new View[]{name, count, image}) v.setAlpha(off ? 0.4f : 1f);
        if (off) setContentDescription(getContentDescription() + ", " + getString(R.string.NekoHidden));
    }

    @Override
    protected void onMeasure(int w, int h) {
        final int width = MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(w), MeasureSpec.EXACTLY);
        super.onMeasure(width, MeasureSpec.makeMeasureSpec(dp(tall ? 80 : 64) + (divider ? 1 : 0), MeasureSpec.EXACTLY));
        if (tall && count.getLineCount() > 2) super.onMeasure(width, MeasureSpec.makeMeasureSpec(dp(80) + count.getLineHeight() + (divider ? 1 : 0), MeasureSpec.EXACTLY));
    }

    @Override
    protected boolean drawChild(Canvas canvas, View child, long time) {
        final boolean more = super.drawChild(canvas, child, time);
        if (child == avatar && dialog > 0) StatusDot.draw(canvas, account, MessagesController.getInstance(account).getUser(dialog), avatar, Theme.key_windowBackgroundWhite, null);
        return more;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (divider) canvas.drawLine(LocaleController.isRTL ? 0 : dp(21), getHeight() - 1, getWidth() - (LocaleController.isRTL ? dp(21) : 0), getHeight() - 1, Theme.dividerPaint);
    }
}
