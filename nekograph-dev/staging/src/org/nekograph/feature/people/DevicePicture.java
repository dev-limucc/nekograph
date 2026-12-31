package org.nekograph.feature.people;

import static org.telegram.messenger.LocaleController.formatPluralString;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.Manifest;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.res.AssetFileDescriptor;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;
import android.text.TextUtils;

import org.nekograph.design.Ask;
import org.nekograph.design.Progress;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.PermissionRequest;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.function.Supplier;

/** Puts Telegram pictures of people into the contacts of the phone, found by their number. */
public final class DevicePicture {

    private DevicePicture() {
    }

    /** The newest picture of everybody. */
    public static void ask(BaseFragment page, List<TLGen_User> users, Runnable done) {
        if (users.isEmpty()) return;
        final TLGen_User one = users.size() == 1 ? users.get(0) : null;
        confirm(page, one == null ? formatPluralString("StoryPrivacyContacts", users.size()) : UserObject.getUserName(one), null, () -> {
            done.run();
            if (one == null) putAll(page, users);
            else putOne(page, one, () -> picture(page.getCurrentAccount(), one), null);
        });
    }

    /** One person and this picture, looked for in the background. tell: where the answer appears, null for the page. */
    public static void askOne(BaseFragment page, TLGen_User user, Supplier<File> picture, BulletinFactory tell) {
        confirm(page, UserObject.getUserName(user), tell, () -> putOne(page, user, picture, tell));
    }

    private static void confirm(BaseFragment page, String who, BulletinFactory tell, Runnable yes) {
        PermissionRequest.ensureAllPermissions(R.raw.permission_request_contacts, R.string.PermissionNoContactsSaving, new String[]{Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS}, allowed -> {
            if (allowed) Ask.confirm(page, getString(R.string.NekoDevicePicture), formatString(R.string.NekoDevicePictureAsk, who), getString(R.string.Update), false, yes);
            else say(page, tell, R.string.NekoDevicePictureDenied);
        });
    }

    /** problem: a text, 0 when the picture is in the contacts now. */
    private static void say(BaseFragment page, BulletinFactory tell, int problem) {
        if (tell == null && !BulletinFactory.canShowBulletin(page)) return;
        final BulletinFactory place = tell == null ? BulletinFactory.of(page) : tell;
        if (problem != 0) place.createErrorBulletin(getString(problem)).show();
        else place.createSimpleBulletin(R.raw.contact_check, formatString(R.string.NekoDevicePictureDone, 1, 1)).show();
    }

    private static void putOne(BaseFragment page, TLGen_User user, Supplier<File> picture, BulletinFactory tell) {
        Utilities.globalQueue.postRunnable(() -> {
            final int problem = put(user.phone, picture.get());
            AndroidUtilities.runOnUIThread(() -> say(page, tell, problem));
        });
    }

    private static void putAll(BaseFragment page, List<TLGen_User> users) {
        final Progress progress = new Progress(page);
        progress.say(getString(R.string.Loading));
        Utilities.globalQueue.postRunnable(() -> {
            int put = 0;
            for (TLGen_User user : users) {
                if (progress.stopped) break;
                if (put(user.phone, picture(page.getCurrentAccount(), user)) == 0) put++;
            }
            final int all = put;
            AndroidUtilities.runOnUIThread(() -> {
                progress.hide();
                if (page.getParentActivity() == null) return;
                final String text = formatString(R.string.NekoDevicePictureDone, all, users.size());
                if (all == 0) BulletinFactory.of(page).createErrorBulletin(text).show();
                else BulletinFactory.of(page).createSimpleBulletin(R.raw.contact_check, text).show();
            });
        });
    }

    /** The large picture if it is on this phone, else the small one. */
    public static File picture(int account, TLGen_User user) {
        if (user.photo == null) return null;
        for (TLRPC.FileLocation size : new TLRPC.FileLocation[]{user.photo.photo_big, user.photo.photo_small}) {
            final File file = size == null ? null : FileLoader.getInstance(account).getPathToAttach(size, true);
            if (file != null && file.length() > 0) return file;
        }
        return null;
    }

    /** @return why it did not work, as a text; 0 when it did */
    static int put(String phone, File picture) {
        if (picture == null || !picture.exists()) return R.string.NekoDevicePictureNone;
        if (TextUtils.isEmpty(phone)) return R.string.NekoDevicePictureUnknown;
        final ContentResolver resolver = ApplicationLoader.applicationContext.getContentResolver();
        final Uri number = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode("+" + phone));
        try (Cursor found = resolver.query(number, new String[]{ContactsContract.PhoneLookup._ID}, null, null, null)) {
            if (found == null || found.getCount() == 0) return R.string.NekoDevicePictureUnknown;
            while (found.moveToNext()) if (putToContact(resolver, found.getLong(0), picture)) return 0;
        } catch (SecurityException e) {
            return R.string.NekoDevicePictureDenied;
        } catch (Exception e) {
            FileLog.e(e);
        }
        return R.string.NekoDevicePictureFailed;
    }

    /** One person can come from several accounts of the phone; the first that takes a picture is enough. */
    private static boolean putToContact(ContentResolver resolver, long contact, File picture) {
        try (Cursor raw = resolver.query(ContactsContract.RawContacts.CONTENT_URI, new String[]{ContactsContract.RawContacts._ID}, ContactsContract.RawContacts.CONTACT_ID + " = ? AND " + ContactsContract.RawContacts.DELETED + " = 0 AND ("
                + ContactsContract.RawContacts.ACCOUNT_TYPE + " IS NULL OR " + ContactsContract.RawContacts.ACCOUNT_TYPE + " != ?)", new String[]{String.valueOf(contact), ApplicationLoader.applicationContext.getPackageName()}, null)) {
            while (raw != null && raw.moveToNext()) {
                final Uri place = Uri.withAppendedPath(ContentUris.withAppendedId(ContactsContract.RawContacts.CONTENT_URI, raw.getLong(0)), ContactsContract.RawContacts.DisplayPhoto.CONTENT_DIRECTORY);
                try (AssetFileDescriptor out = resolver.openAssetFileDescriptor(place, "rw"); OutputStream to = out.createOutputStream(); InputStream from = new FileInputStream(picture)) {
                    AndroidUtilities.copyFile(from, to);
                    return true;
                } catch (IOException | RuntimeException e) {
                    FileLog.e(e);
                }
            }
        }
        return false;
    }
}
