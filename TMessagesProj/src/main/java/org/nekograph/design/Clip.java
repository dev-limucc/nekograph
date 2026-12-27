package org.nekograph.design;

import static org.telegram.messenger.LocaleController.getString;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.net.Uri;

import androidx.core.content.FileProvider;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;

import java.io.File;
import java.util.Collection;

/** Copies something and says so. */
public final class Clip {

    private Clip() {
    }

    public static void text(BaseFragment page, CharSequence text) {
        if (AndroidUtilities.addToClipboard(text)) BulletinFactory.of(page).createCopyBulletin(getString(R.string.TextCopied)).show();
    }

    public static void picture(BaseFragment page, File file) {
        final Context context = ApplicationLoader.applicationContext;
        final Uri uri = FileProvider.getUriForFile(context, ApplicationLoader.getApplicationId() + ".provider", file);
        context.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newUri(context.getContentResolver(), file.getName(), uri));
        BulletinFactory.of(page).createCopyBulletin(getString(R.string.NekoPhotoCopied)).show();
    }

    /** What was copied last, as plain text without spaces around it. */
    public static String read() {
        final ClipData clip = ApplicationLoader.applicationContext.getSystemService(ClipboardManager.class).getPrimaryClip();
        final CharSequence text = clip == null || clip.getItemCount() == 0 ? null : clip.getItemAt(0).getText();
        return text == null ? "" : text.toString().trim();
    }

    /** One in each line. {@code copied} says what they are. */
    public static void lines(BaseFragment page, Collection<String> lines, int copied) {
        if (AndroidUtilities.addToClipboard(String.join("\n", lines))) BulletinFactory.of(page).createCopyBulletin(getString(copied)).show();
    }

    /** One in each line. */
    public static void links(BaseFragment page, Collection<String> links) {
        if (!links.isEmpty() && AndroidUtilities.addToClipboard(String.join("\n", links))) BulletinFactory.of(page).createCopyLinkBulletin().show();
    }
}
