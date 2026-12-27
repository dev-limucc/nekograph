package org.nekograph.feature.links;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.provider.Settings;
import android.view.View;
import android.widget.LinearLayout;

import org.nekograph.core.Setting;
import org.nekograph.design.Ask;
import org.nekograph.design.Choices;
import org.nekograph.design.ManageCell;
import org.nekograph.design.Press;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;

import java.util.ArrayList;
import java.util.List;

/** The apps of one list of {@link InviteGuard}. A line of the setting is "package name": the name is kept, because an app that was removed has none. */
final class InviteApps {

    private InviteApps() {
    }

    /** A list without apps has no place on the page. */
    static boolean shows(Setting list) {
        return InviteGuard.on.on() && !list.getText(0).isEmpty();
    }

    static boolean has(Setting list, String app) {
        for (String line : lines(list)) if (id(line).equals(app)) return true;
        return false;
    }

    static void add(Setting list, String app) {
        if (has(list, app)) return;
        final List<String> lines = lines(list);
        lines.add(app + " " + name(app).replace('\n', ' '));
        list.setText(0, String.join("\n", lines));
    }

    /** What the phone calls this app; the package itself when it does not know it. */
    static String name(String app) {
        final PackageManager apps = ApplicationLoader.applicationContext.getPackageManager();
        try {
            return apps.getApplicationLabel(apps.getApplicationInfo(app, 0)).toString();
        } catch (PackageManager.NameNotFoundException e) {
            return app;
        }
    }

    private static List<String> lines(Setting list) {
        final List<String> lines = new ArrayList<>();
        for (String line : list.getText(0).split("\n")) if (!line.isEmpty()) lines.add(line);
        return lines;
    }

    private static String id(String line) {
        return line.split(" ", 2)[0];
    }

    static View rows(BaseFragment page, Setting list) {
        final LinearLayout box = new LinearLayout(page.getContext());
        box.setOrientation(LinearLayout.VERTICAL);
        final List<String> lines = lines(list);
        for (int i = 0; i < lines.size(); i++) box.addView(row(page, list, lines.get(i), i < lines.size() - 1), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 60));
        return box;
    }

    private static View row(BaseFragment page, Setting list, String line, boolean divider) {
        final Context context = page.getContext();
        final String app = id(line);
        final ManageCell cell = new ManageCell(context);
        final BackupImageView picture = cell.setPicture(line.substring(Math.min(line.length(), app.length() + 1)), app, false, divider);
        Press.row(cell, page.getResourceProvider());
        cell.setOnClickListener(v -> menu(page, list, line));
        Utilities.globalQueue.postRunnable(() -> {
            final Drawable icon = icon(context, app);
            if (icon != null) AndroidUtilities.runOnUIThread(() -> picture.setImageDrawable(icon));
        });
        return cell;
    }

    private static Drawable icon(Context context, String app) {
        try {
            return context.getPackageManager().getApplicationIcon(app);
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    private static void menu(BaseFragment page, Setting list, String line) {
        final String app = id(line);
        new Choices().add(R.drawable.msg_info, getString(R.string.NekoInviteApp), () -> open(page, app))
                .add(R.drawable.msg_delete, getString(R.string.NekoInviteRemove), () -> AndroidUtilities.runOnUIThread(() -> askRemove(page, list, line))).red()
                .show(page, app);
    }

    private static void askRemove(BaseFragment page, Setting list, String line) {
        Ask.confirm(page, getString(R.string.NekoInviteRemove), getString(R.string.NekoInviteRemoveAsk), getString(R.string.Delete), true, () -> {
            final List<String> lines = lines(list);
            lines.remove(line);
            list.setText(0, String.join("\n", lines));
            ((NekoSettingsActivity) page).applied(list);
        });
    }

    /** What Android knows about the app. */
    private static void open(BaseFragment page, String app) {
        try {
            page.getParentActivity().getPackageManager().getApplicationInfo(app, 0);
            page.getParentActivity().startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", app, null)));
        } catch (Exception e) {
            BulletinFactory.of(page).createErrorBulletin(getString(R.string.NekoInviteGone)).show();
        }
    }
}
