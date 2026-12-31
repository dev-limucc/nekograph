package org.nekograph.feature.select;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.formatPluralString;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.content.SharedPreferences;

import androidx.recyclerview.widget.RecyclerView;

import org.nekograph.design.Ask;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.R;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.NotificationsSettingsActivity.NotificationException;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntFunction;

/** Selecting several exceptions of the notifications, to delete them. */
public final class ExceptionSelection extends RowSelection<NotificationException> {

    private static final int DELETE = 9446;

    private final RecyclerView list;
    private final IntFunction<NotificationException> row;
    private final Consumer<List<NotificationException>> delete;

    public ExceptionSelection(BaseFragment page, RecyclerView list, IntFunction<NotificationException> row, Consumer<List<NotificationException>> delete) {
        super(page, page.getSimpleActionBar());
        this.list = list;
        this.row = row;
        this.delete = delete;
        bar.addItemWithWidth(DELETE, R.drawable.msg_delete, dp(48)).setContentDescription(getString(R.string.Delete));
    }

    @Override
    RecyclerView list() {
        return list;
    }

    /** Not those that Telegram makes itself for the people one often writes to. */
    @Override
    NotificationException at(int position) {
        final NotificationException exception = row.apply(position);
        return exception == null || exception.auto ? null : exception;
    }

    @Override
    long id(NotificationException exception) {
        return exception.did;
    }

    @Override
    void showIcons() {
    }

    @Override
    boolean act(int id) {
        if (id != DELETE) return false;
        final List<NotificationException> chosen = new ArrayList<>();
        for (int i = 0; i < selected.size(); i++) chosen.add(selected.valueAt(i));
        final String button = getString(R.string.Delete);
        Ask.confirm(fragment, button, formatString(R.string.NekoUnblockAsk, formatPluralString("Exception", chosen.size())), button, true, () -> {
            close();
            delete.accept(chosen);
        });
        return true;
    }

    /** These chats follow the general setting again. topic: the one the page is about, or 0. */
    public static void forget(int account, List<NotificationException> exceptions, int topic) {
        final MessagesController controller = MessagesController.getInstance(account);
        final SharedPreferences.Editor editor = MessagesController.getNotificationsSettings(account).edit();
        for (NotificationException exception : exceptions) {
            editor.remove("notify2_" + exception.did).remove("custom_" + exception.did);
            MessagesStorage.getInstance(account).setDialogFlags(exception.did, 0);
            final TLGen_Dialog dialog = controller.dialogs_dict.get(exception.did);
            if (dialog != null) dialog.notify_settings = new TLGen_PeerNotifySettings_peerNotifySettings();
        }
        editor.apply();
        for (NotificationException exception : exceptions) NotificationsController.getInstance(account).updateServerNotificationsSettings(exception.did, topic, false);
        NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.notificationsSettingsUpdated);
    }
}
