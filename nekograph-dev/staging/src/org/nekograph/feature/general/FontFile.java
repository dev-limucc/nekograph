package org.nekograph.feature.general;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.graphics.Typeface;
import android.text.SpannableString;

import org.nekograph.design.Choices;
import org.nekograph.design.Notes;
import org.nekograph.feature.download.MediaFile;
import org.nekograph.feature.select.MessageActions;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.TypefaceSpan;

import java.io.File;

/** A tap on a font in a chat shows how it looks. From there it comes into use here, or another app opens it. */
public final class FontFile {

    /** All letters that are needed here: Latin, Uzbek in both writings, Russian. */
    private static final String SAMPLE = "The quick brown fox 0123. Oʻzbek, gʻoz\nСъешь ещё булок. Ўзбек, қўй, ғоз, ҳаво";

    private FontFile() {
    }

    public static boolean is(MessageObject m) {
        return m.getDocument() != null && FileLoader.getDocumentFileName(m.getDocument()).matches("(?i).*\\.[ot]tf");
    }

    /** @return false for any other file: it opens as before */
    public static boolean open(BaseFragment page, MessageObject m) {
        final File file = is(m) ? MessageActions.file(page, m) : null;
        if (file == null) return false;
        MediaFile.disk.postRunnable(() -> {
            final Typeface look = Fonts.read(file);
            AndroidUtilities.runOnUIThread(() -> {
                if (look == null) elsewhere(page, m);
                else show(page, m, file, look);
            });
        });
        return true;
    }

    private static void show(BaseFragment page, MessageObject m, File file, Typeface look) {
        final String name = FileLoader.getDocumentFileName(m.getDocument());
        final SpannableString sample = new SpannableString(SAMPLE);
        sample.setSpan(new TypefaceSpan(look, dp(18)), 0, sample.length(), 0);
        new Choices().text(sample)
                .add(R.drawable.msg_text_outlined, getString(R.string.NekoFontApply), () -> Fonts.apply(page, file, name))
                .add(R.drawable.msg_openin, getString(R.string.OpenInExternalApp), () -> elsewhere(page, m))
                .show(page, name);
    }

    private static void elsewhere(BaseFragment page, MessageObject m) {
        if (page.getParentActivity() == null) return;
        try {
            AndroidUtilities.openForView(m, page.getParentActivity(), page.getResourceProvider(), false);
        } catch (RuntimeException e) {
            FileLog.e(e);
            Notes.HERE.bad(formatString(R.string.NoHandleAppInstalled, m.getDocument().mime_type));
        }
    }
}
