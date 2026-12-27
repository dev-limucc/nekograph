package org.nekograph.design;

import android.text.SpannableString;
import android.text.Spanned;

import org.telegram.ui.Components.ColoredImageSpan;

/** The title of a tab that is only a picture. Its name stays for screen readers. */
public final class IconTitle extends ColoredImageSpan {

    private final String name;

    private IconTitle(int icon, String name) {
        super(icon);
        this.name = name;
    }

    public static CharSequence of(int icon, String name) {
        final SpannableString title = new SpannableString("*");
        title.setSpan(new IconTitle(icon, name), 0, 1, 0);
        return title;
    }

    public static CharSequence nameOf(CharSequence title) {
        if (!(title instanceof Spanned)) return title;
        final IconTitle[] icons = ((Spanned) title).getSpans(0, title.length(), IconTitle.class);
        return icons.length == 0 ? title : icons[0].name;
    }
}
