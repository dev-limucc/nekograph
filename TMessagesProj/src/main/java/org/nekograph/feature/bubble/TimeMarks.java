package org.nekograph.feature.bubble;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.style.ReplacementSpan;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.nekograph.core.Setting;
import org.nekograph.feature.chatmenu.Bookmarks;
import org.nekograph.feature.ghost.GhostMarks;
import org.nekograph.feature.kept.Kept;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;

/** What stands before the time of a message: the bookmark, that it was read in Ghost mode, that it was deleted, and that it was edited. */
public final class TimeMarks {

    private static final int NONE = 0, PENCIL = 1, PENCIL_TIME = 2, TEXT = 3;

    public static final Setting type = Setting.pick("edited_mark", R.string.NekoEdited, PENCIL, R.string.NekoEditedNone, R.string.NekoEditedPencil, R.string.NekoEditedPencilTime, R.string.NekoEditedText);

    /** As wide as the two digits it stands for: the cell measures the plain text. */
    private static final class Icon extends ReplacementSpan {
        static final String TEXT = "00";
        final int icon;

        Icon(int icon) {
            this.icon = icon;
        }

        @Override
        public int getSize(@NonNull Paint paint, CharSequence text, int start, int end, @Nullable Paint.FontMetricsInt metrics) {
            return (int) Math.ceil(paint.measureText(TEXT));
        }

        @Override
        public void draw(@NonNull Canvas canvas, CharSequence text, int start, int end, float x, int top, int y, int bottom, @NonNull Paint paint) {
            final int size = Math.round(paint.getTextSize() * .95f);
            final int left = Math.round(x), base = Math.round(y + paint.getTextSize() * .08f);
            final Drawable image = SideIcons.get(ApplicationLoader.applicationContext, icon, paint.getColor());
            image.setBounds(left, base - size, left + size, base);
            image.draw(canvas);
        }
    }

    private TimeMarks() {
    }

    /** full contains the official text, maybe with a name before it. */
    public static CharSequence add(MessageObject m, MessageObject.GroupedMessages group, CharSequence full, String official, boolean edited, int editDate) {
        final boolean replace = edited && type.get() != TEXT && !official.isEmpty() && m.realDate == 0 && !m.isRepostPreview && !m.isEditing(), bookmark = Bookmarks.has(m), ghost = GhostMarks.has(m);
        final CharSequence bin = bin(m, group);
        if (!replace && !bookmark && !ghost && bin == null) return full;
        final SpannableStringBuilder b = new SpannableStringBuilder(full);
        final int at = full.toString().lastIndexOf(official);
        if (replace) {
            final SpannableStringBuilder mark = new SpannableStringBuilder();
            if (type.get() == PENCIL_TIME && editDate != 0) mark.append(time(editDate)).append(' ');
            if (type.get() != NONE) mark.append(icon(R.drawable.neko_pencil));
            b.replace(at, at + official.length(), mark.append(time(m.messageOwner.date)));
        }
        if (bin != null) b.insert(at, bin);
        if (ghost) b.insert(at, icon(R.drawable.neko_ghost_on));
        return bookmark ? b.insert(at, icon(R.drawable.neko_bookmark)) : b;
    }

    /** The time of an album stands for all of its parts: how many of them were deleted, when it is not all. */
    private static CharSequence bin(MessageObject m, MessageObject.GroupedMessages group) {
        final int all = group == null ? 0 : group.messages.size();
        if (all < 2) return Kept.isDeleted(m) ? icon(R.drawable.msg_delete) : null;
        int deleted = 0;
        for (MessageObject part : group.messages) if (Kept.isDeleted(part)) deleted++;
        if (deleted == 0) return null;
        return deleted == all ? icon(R.drawable.msg_delete) : new SpannableStringBuilder(icon(R.drawable.msg_delete)).append(deleted + "/" + all + " ");
    }

    private static CharSequence icon(int icon) {
        final SpannableStringBuilder b = new SpannableStringBuilder(Icon.TEXT).append(' ');
        b.setSpan(new Icon(icon), 0, Icon.TEXT.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        return b;
    }

    private static String time(int date) {
        return LocaleController.getInstance().getFormatterDay().format(date * 1000L);
    }
}
