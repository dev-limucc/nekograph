package org.nekograph.feature.files;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.content.pm.Signature;
import android.os.Build;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;

import org.nekograph.core.OpenChats;
import org.nekograph.core.Setting;
import org.nekograph.core.Texts;
import org.nekograph.design.Notes;
import org.nekograph.design.Readable;
import org.nekograph.feature.download.MediaFile;
import org.nekograph.feature.links.KnownNames;
import org.nekograph.feature.select.MessageActions;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.UserInfoCell;
import org.telegram.ui.Components.TypefaceSpan;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Says how risky an app from a chat is, what it is and what it can do, before Android is asked to install it. Read on the phone, nothing is sent. */
public final class AppCheck {

    public static final Setting on = Setting.toggle("app_check", R.string.NekoAppCheck, true).info(R.string.NekoAppCheckInfo).keywords("apk virus install warning security");

    @SuppressWarnings("deprecation")
    private static final int SIGNERS = Build.VERSION.SDK_INT >= 28 ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES;
    private static final int FLAGS = PackageManager.GET_PERMISSIONS | PackageManager.GET_SERVICES | PackageManager.GET_RECEIVERS | SIGNERS;

    private static final int NONE = 0, MEDIUM = 1, HIGH = 2;
    /** With one of these an app can take over accounts and money. */
    private static final Set<Integer> GRAVE = new HashSet<>(Arrays.asList(R.string.NekoAppCanScreen, R.string.NekoAppCanNotices, R.string.NekoAppCanAdmin, R.string.NekoAppCanSms));
    /** An account of so many months is a new one. */
    private static final int NEW = 3;

    /** The file the user has just said yes to, and the one that is being read for a question. */
    private static File accepted, reading;

    private AppCheck() {
    }

    /** What the question says. */
    private static final class Report {
        int risk;
        final StringBuilder why = new StringBuilder();
        final SpannableStringBuilder about = new SpannableStringBuilder();
        final List<String> sender = new ArrayList<>();
        int doubts;
        boolean canDelete;

        void warn(int risk, String text) {
            this.risk = Math.max(this.risk, risk);
            why.append("\n• ").append(text);
        }

        CharSequence text(Theme.ResourcesProvider colors) {
            final SpannableStringBuilder text = new SpannableStringBuilder(getString(risk == HIGH ? R.string.NekoAppRiskHigh : risk == MEDIUM ? R.string.NekoAppRiskMedium : R.string.NekoAppRiskNone));
            text.setSpan(risk == NONE ? new TypefaceSpan(AndroidUtilities.bold()) : new TypefaceSpan(AndroidUtilities.bold(), 0, Readable.text(Theme.getColor(risk == HIGH ? Theme.key_text_RedBold : Theme.key_color_orange, colors), Theme.getColor(Theme.key_dialogBackground, colors))), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            return text.append(why).append("\n\n").append(about).append("\n\n").append(getString(R.string.NekoAppTrust));
        }
    }

    /** Lists and viewers hand a file straight to Android; an app file takes the way it has in a chat. @return whether it did */
    public static boolean opens(File file, MessageObject message, Activity activity, BaseFragment page) {
        final TLRPC.Document document = message.getDocument();
        return activity != null && waits(document) && AndroidUtilities.openForView(file, message.getFileName(), document.mime_type, activity, page == null ? null : page.getResourceProvider(), false, message);
    }

    /** App files are loaded and opened only when the user really wants that. */
    public static boolean waits(TLRPC.Document document) {
        return document != null && on.on() && AppName.isApp(FileLoader.getDocumentFileName(document), document.mime_type);
    }

    /**
     * @param message null when the file is not from a message
     * @return whether open waits for an answer; it is called again after a yes
     */
    public static boolean ask(File file, String name, String mime, MessageObject message, Activity activity, Theme.ResourcesProvider colors, Runnable open) {
        if (activity == null || !on.on() || !AppName.isApp(name, mime)) return false;
        if (file.equals(accepted)) {
            // Android may want its own permission first and send the user away and back
            if (!AppName.PACKAGE.equals(mime) || canInstall(activity)) accepted = null;
            return false;
        }
        if (file.equals(reading)) return true;
        reading = file;
        final String shown = message == null || message.getDocument() == null ? name : FileLoader.getDocumentFileName(message.getDocument());
        final Report report = new Report();
        readSender(report, message);
        Utilities.globalQueue.postRunnable(() -> {
            try {
                readFile(report, activity, file, shown);
            } catch (RuntimeException e) {
                FileLog.e(e);
                report.warn(MEDIUM, getString(R.string.NekoAppUnknown));
            }
            report.canDelete = message != null && MessageActions.hasLoaded(Collections.singletonList(message));
            AndroidUtilities.runOnUIThread(() -> {
                reading = null;
                show(report, file, message, activity, colors, open);
            });
        });
        return true;
    }

    private static boolean canInstall(Context context) {
        return Build.VERSION.SDK_INT < 26 || context.getPackageManager().canRequestPackageInstalls();
    }

    private static void show(Report report, File file, MessageObject message, Activity activity, Theme.ResourcesProvider colors, Runnable open) {
        if (!AndroidUtilities.isContextSafe(activity)) return;
        final AlertDialog.Builder question = new AlertDialog.Builder(activity, colors)
                .setTitle(getString(R.string.NekoAppInstall))
                .setMessage(report.text(colors))
                .setPositiveButton(getString(R.string.NekoAppInstallYes), (d, w) -> {
                    accepted = file;
                    proceed(file, open);
                })
                .setNegativeButton(getString(R.string.Cancel), null);
        if (report.canDelete) question.setNeutralButton(getString(R.string.NekoAppDelete), (d, w) -> delete(message));
        final AlertDialog dialog = question.show();
        if (report.risk != NONE) dialog.redPositive();
    }

    /** For a bundle of several parts there may be no app at all, and who started this waits no longer. */
    private static void proceed(File file, Runnable open) {
        try {
            open.run();
        } catch (RuntimeException e) {
            FileLog.e(e);
            Notes.HERE.bad(formatString(R.string.NoHandleAppInstalled, FileLoader.getFileExtension(file)));
        }
    }

    /** The message stays, its arrow loads the file again. */
    private static void delete(MessageObject message) {
        MediaFile.disk.postRunnable(() -> {
            MessageActions.removeFiles(Collections.singletonList(message));
            AndroidUtilities.runOnUIThread(() -> OpenChats.fileChanged(message));
        });
    }

    /** What this phone knows about who sent it. */
    private static void readSender(Report report, MessageObject message) {
        if (message == null || message.messageOwner == null || message.isOutOwner()) return;
        final MessagesController controller = MessagesController.getInstance(message.currentAccount);
        final TLGen_User user = controller.getUser(message.getSenderId());
        final TLGen_Chat chat = controller.getChat(-message.getDialogId());
        if (message.isForwarded() && message.getDialogId() != UserConfig.getInstance(message.currentAccount).getClientUserId()) report.sender.add(getString(R.string.NekoAppSenderForwarded));
        if (user != null && user.bot) report.sender.add(getString(R.string.NekoAppSenderBot));
        else if (user != null && !user.self && !user.contact && !user.verified) report.sender.add(getString(R.string.NekoAppSenderStranger));
        if (chat != null && !ChatObject.isChannelAndNotMegaGroup(chat)) report.sender.add(getString(R.string.NekoAppSenderGroup));
        report.doubts = report.sender.size();
        final TLGen_PeerSettings settings = user == null ? null : controller.getPeerSettings(user.id);
        if (settings != null && settings.registration_month != null) readAge(report, settings.registration_month);
    }

    /** @param month 08.2026, as Telegram gives it */
    private static void readAge(Report report, String month) {
        try {
            final String[] parts = month.split("\\.");
            final Calendar now = Calendar.getInstance();
            if ((now.get(Calendar.YEAR) - Integer.parseInt(parts[1])) * 12 + now.get(Calendar.MONTH) + 1 - Integer.parseInt(parts[0]) <= NEW) report.doubts++;
            report.sender.add(formatString(R.string.NekoAppSenderSince, UserInfoCell.displayDate(month)));
        } catch (RuntimeException e) {
            FileLog.e(e);
        }
    }

    private static void readFile(Report report, Context context, File file, String name) {
        final PackageManager pm = context.getPackageManager();
        final int trap = AppName.trap(name);
        if (trap != 0) report.warn(trap == R.string.NekoAppNameMedia ? MEDIUM : HIGH, getString(trap));
        String known = name == null ? null : KnownNames.in(name);
        final PackageInfo app = read(pm, file);
        boolean genuine = false;
        if (app == null) {
            report.warn(MEDIUM, getString(R.string.NekoAppUnknown));
            report.about.append(line(name), new TypefaceSpan(AndroidUtilities.bold()), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE).append('\n').append(AndroidUtilities.formatFileSize(file.length()));
        } else {
            // the name is read from the file itself
            app.applicationInfo.sourceDir = app.applicationInfo.publicSourceDir = file.getPath();
            final String label = line(app.applicationInfo.loadLabel(pm));
            if (known == null) known = KnownNames.in(label);
            if (known == null) known = KnownNames.in(app.packageName);
            genuine = describe(report, pm, app, label, file);
        }
        if (known != null && !genuine) report.warn(HIGH, formatString(R.string.NekoAppBorrowed, known));
        if (!report.sender.isEmpty()) {
            report.about.append("\n\n").append(getString(R.string.NekoAppSender));
            for (String fact : report.sender) report.about.append("\n• ").append(fact);
            if (report.risk == NONE && report.doubts > 1 && !genuine) report.risk = MEDIUM;
        }
    }

    private static PackageInfo read(PackageManager pm, File file) {
        try {
            final PackageInfo app = pm.getPackageArchiveInfo(file.getPath(), FLAGS);
            final PackageInfo rest = app != null ? app : pm.getPackageArchiveInfo(file.getPath(), FLAGS & ~SIGNERS);
            return rest == null || rest.applicationInfo == null ? null : rest;
        } catch (RuntimeException e) {
            FileLog.e(e);
            return null;
        }
    }

    /** @return whether it comes from the same people as the app that is installed */
    private static boolean describe(Report report, PackageManager pm, PackageInfo app, String label, File file) {
        report.about.append(label, new TypefaceSpan(AndroidUtilities.bold()), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE).append('\n').append(line(app.packageName)).append('\n')
                .append(version(app)).append(", ").append(AndroidUtilities.formatFileSize(file.length()));
        final PackageInfo old = installed(pm, app.packageName);
        final Signature[] was = old == null ? null : signers(old), is = signers(app);
        // not readable: Android itself checks it once more
        final boolean known = was != null && is != null, same = known && haveCommon(was, is);
        if (known && !same) report.warn(HIGH, getString(R.string.NekoAppOtherSigner));
        else if (old != null) report.about.append("\n\n").append(formatString(R.string.NekoAppUpdates, version(old)));
        final Set<Integer> can = powers(app);
        if (!can.isEmpty()) {
            report.about.append("\n\n").append(getString(R.string.NekoAppCan));
            for (int power : can) report.about.append("\n• ").append(getString(power));
            if (!same) report.risk = Math.max(report.risk, Collections.disjoint(can, GRAVE) ? MEDIUM : HIGH);
        }
        return same;
    }

    /** What a file says about itself, as one short line. */
    private static String line(CharSequence text) {
        return Texts.shortened(String.valueOf(text).replaceAll("[\\p{Cc}\\p{Cf}\\s]+", " ").trim(), 60);
    }

    @SuppressWarnings("deprecation")
    private static String version(PackageInfo app) {
        return line(TextUtils.isEmpty(app.versionName) ? "" + app.versionCode : app.versionName);
    }

    private static PackageInfo installed(PackageManager pm, String name) {
        try {
            return pm.getPackageInfo(name, SIGNERS);
        } catch (PackageManager.NameNotFoundException | RuntimeException e) {
            return null;
        }
    }

    @SuppressWarnings("deprecation")
    private static Signature[] signers(PackageInfo app) {
        if (Build.VERSION.SDK_INT < 28) return app.signatures;
        return app.signingInfo == null ? null : app.signingInfo.hasMultipleSigners() ? app.signingInfo.getApkContentsSigners() : app.signingInfo.getSigningCertificateHistory();
    }

    /** A key may have been replaced by a newer one, so one common key is enough. */
    private static boolean haveCommon(Signature[] one, Signature[] two) {
        return !Collections.disjoint(Arrays.asList(one), Arrays.asList(two));
    }

    /** What malware asks for and most apps do not. */
    private static Set<Integer> powers(PackageInfo app) {
        final Set<Integer> can = new LinkedHashSet<>();
        if (app.services != null) for (ServiceInfo s : app.services) {
            if (Manifest.permission.BIND_ACCESSIBILITY_SERVICE.equals(s.permission)) can.add(R.string.NekoAppCanScreen);
            if (Manifest.permission.BIND_NOTIFICATION_LISTENER_SERVICE.equals(s.permission)) can.add(R.string.NekoAppCanNotices);
        }
        if (app.receivers != null) for (ActivityInfo r : app.receivers) if (Manifest.permission.BIND_DEVICE_ADMIN.equals(r.permission)) can.add(R.string.NekoAppCanAdmin);
        if (app.requestedPermissions != null) for (String p : app.requestedPermissions) {
            switch (p) {
                case Manifest.permission.READ_SMS:
                case Manifest.permission.RECEIVE_SMS:
                case Manifest.permission.SEND_SMS:
                    can.add(R.string.NekoAppCanSms);
                    break;
                case Manifest.permission.READ_CALL_LOG:
                case Manifest.permission.PROCESS_OUTGOING_CALLS:
                    can.add(R.string.NekoAppCanCalls);
                    break;
                case Manifest.permission.CALL_PHONE:
                case Manifest.permission.ANSWER_PHONE_CALLS:
                    can.add(R.string.NekoAppCanPhone);
                    break;
                case Manifest.permission.READ_CONTACTS:
                    can.add(R.string.NekoAppCanContacts);
                    break;
                case Manifest.permission.SYSTEM_ALERT_WINDOW:
                    can.add(R.string.NekoAppCanOverlay);
                    break;
                case Manifest.permission.REQUEST_INSTALL_PACKAGES:
                    can.add(R.string.NekoAppCanInstall);
                    break;
                case Manifest.permission.REQUEST_DELETE_PACKAGES:
                    can.add(R.string.NekoAppCanDelete);
                    break;
            }
        }
        return can;
    }
}
