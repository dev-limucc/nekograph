package org.nekograph.feature.tabs;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ReplacementSpan;

import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesController.DialogFilter;
import org.telegram.messenger.R;
import org.telegram.ui.Components.FilterTabsView;

/** The icon of a tab as a piece of its title: the bar measures, colours and animates it like text, and the name stays readable for TalkBack. */
public final class TabTitle extends ReplacementSpan {

    static final int ICON = 0;
    private static final int NAME = 1;

    private final FilterTabsView bar;
    private final int id, slot;
    private final Drawable icon, filled;
    private final boolean withChar;
    private int color;
    private Drawable colored;

    private TabTitle(FilterTabsView bar, int id, int icon, int filled, int slot, boolean withChar) {
        this.bar = bar;
        this.id = id;
        this.slot = dp(slot);
        this.icon = bar.getContext().getDrawable(icon).mutate();
        this.filled = bar.getContext().getDrawable(filled).mutate();
        this.withChar = withChar;
    }

    public static CharSequence of(int account, FilterTabsView bar, int id, DialogFilter filter, CharSequence name) {
        return of(bar, id, icons(account, filter), filter.isDefault(), name);
    }

    /** icons: outline and filled */
    public static CharSequence of(FilterTabsView bar, int id, int[] icons, boolean first, CharSequence name) {
        final TabLook look = TabLook.of(bar);
        final int style = (look == null ? TabLook.LIST : look).style.get();
        if (style == NAME || name.length() == 0) return name;
        final SpannableStringBuilder title = new SpannableStringBuilder(style == ICON ? name.toString() : name);
        if (style == ICON) {
            title.setSpan(new TabTitle(bar, id, icons[0], icons[1], 28, false), 0, title.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        } else if (first) {
            // the bar compares this title with the plain name, so nothing may be added to it
            title.setSpan(new TabTitle(bar, id, icons[0], icons[1], 30, true), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        } else {
            title.insert(0, " ");
            title.setSpan(new TabTitle(bar, id, icons[0], icons[1], 30, false), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return title;
    }

    /** The official measuring counts the letters of the name although only the icon is drawn. */
    public static int width(CharSequence title, int measured) {
        if (!(title instanceof Spanned)) return measured;
        final TabTitle[] icon = ((Spanned) title).getSpans(0, title.length(), TabTitle.class);
        return icon.length == 1 && ((Spanned) title).getSpanEnd(icon[0]) == title.length() && !icon[0].withChar ? icon[0].slot : measured;
    }

    /** Outline and filled. A folder without an icon of its own gets that of its kind of chats. */
    static int[] icons(int account, DialogFilter f) {
        if (f.isDefault()) return new int[]{R.drawable.neko_tab_all, R.drawable.neko_tab_all_on};
        if (f instanceof LocalTab) {
            switch (((LocalTab) f).type) {
                case UNREAD: return new int[]{R.drawable.neko_tab_unread, R.drawable.neko_tab_unread_on};
                case FAVORITE: return new int[]{R.drawable.neko_tab_favorite, R.drawable.neko_tab_favorite_on};
                case USER: return new int[]{R.drawable.neko_tab_user, R.drawable.neko_tab_user_on};
                case SECRET: return new int[]{R.drawable.neko_tab_secret, R.drawable.neko_tab_secret_on};
                case GROUP: return new int[]{R.drawable.neko_tab_group, R.drawable.neko_tab_group_on};
                case CHANNEL: return new int[]{R.drawable.neko_tab_channel, R.drawable.neko_tab_channel_on};
                case BOT: return new int[]{R.drawable.neko_tab_bot, R.drawable.neko_tab_bot_on};
                default: return new int[]{R.drawable.neko_tab_admin, R.drawable.neko_tab_admin_on};
            }
        }
        final int[] chosen = FolderIcons.picture(FolderIcons.of(account, f.id));
        if (chosen != null) return chosen;
        final int kinds = f.flags & MessagesController.DIALOG_FILTER_FLAG_ALL_CHATS;
        if (f.alwaysShow.isEmpty() && kinds != 0) {
            if ((kinds & ~(MessagesController.DIALOG_FILTER_FLAG_CONTACTS | MessagesController.DIALOG_FILTER_FLAG_NON_CONTACTS)) == 0) return new int[]{R.drawable.neko_tab_user, R.drawable.neko_tab_user_on};
            if (kinds == MessagesController.DIALOG_FILTER_FLAG_GROUPS) return new int[]{R.drawable.neko_tab_group, R.drawable.neko_tab_group_on};
            if (kinds == MessagesController.DIALOG_FILTER_FLAG_CHANNELS) return new int[]{R.drawable.neko_tab_channel, R.drawable.neko_tab_channel_on};
            if (kinds == MessagesController.DIALOG_FILTER_FLAG_BOTS) return new int[]{R.drawable.neko_tab_bot, R.drawable.neko_tab_bot_on};
        }
        return new int[]{R.drawable.neko_tab_folder, R.drawable.neko_tab_folder_on};
    }

    @Override
    public int getSize(Paint paint, CharSequence text, int start, int end, Paint.FontMetricsInt fm) {
        if (fm != null) paint.getFontMetricsInt(fm);
        return slot + (withChar ? Math.round(paint.measureText(text, start, end)) : 0);
    }

    @Override
    public void draw(Canvas canvas, CharSequence text, int start, int end, float x, int top, int y, int bottom, Paint paint) {
        final Drawable d = Tabs.filled.on() && bar.getCurrentTabId() == id ? filled : icon;
        if (colored != d || color != paint.getColor()) {
            colored = d;
            color = paint.getColor();
            d.setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN));
        }
        final int size = dp(26), left = Math.round(x) + (dp(28) - size) / 2, up = (top + bottom - size) / 2;
        d.setBounds(left, up, left + size, up + size);
        d.draw(canvas);
        if (withChar) canvas.drawText(text, start, end, x + slot, y, paint);
    }
}
