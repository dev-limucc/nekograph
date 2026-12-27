package org.nekograph.feature.login;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.text.TextUtils;
import android.view.View;

import org.nekograph.design.Ask;
import org.nekograph.design.Choices;
import org.nekograph.design.FilePick;
import org.nekograph.design.Progress;
import org.nekograph.design.RowPage;
import org.telegram.SQLite.SQLiteDatabase;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.Components.AlertsCreator;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Set;

/** What can be done with an account that is a bot: its chats stand on this phone only. */
public final class BotPage extends RowPage {

    private static final int MESSAGES = 1, FOLDERS = 2, PEOPLE = 3, ADD = 4, DELETE = 5;
    private static final int FIRST_YEAR = 2013;

    @Override
    protected CharSequence getTitle() {
        return getString(R.string.NekoBotOps);
    }

    @Override
    protected void fillMenu(SimpleActionBarMenu menu) {
    }

    @Override
    protected void onMenu(int id) {
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.add(UItem.asTopView(getString(R.string.NekoBotOps), getString(R.string.NekoBotOpsInfo), R.raw.code_laptop));
        items.add(UItem.asButton(MESSAGES, R.drawable.msg_discussion, getString(R.string.NekoBotMessages)));
        items.add(UItem.asButton(FOLDERS, R.drawable.msg_folders, getString(R.string.NekoBotFolders)));
        items.add(UItem.asButton(PEOPLE, R.drawable.msg_groups, getString(R.string.NekoBotIds)));
        items.add(UItem.asButton(ADD, R.drawable.msg_contact_add, getString(R.string.NekoBotAdd)));
        items.add(UItem.asButton(DELETE, R.drawable.msg_delete, getString(R.string.NekoBotDelete)));
        items.add(UItem.asShadow(null));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case MESSAGES:
                choose(item.text, R.string.NekoBotMessagesInfo, this::saveMessages, () -> FilePick.open(this, uri -> BotBackup.restore(this, uri)));
                break;
            case FOLDERS:
                choose(item.text, R.string.NekoBotFoldersInfo, this::saveFolders, () -> BotFiles.choose(this, this::addFolders));
                break;
            case PEOPLE:
                Ask.confirm(this, item.text, getString(R.string.NekoBotIdsInfo), getString(R.string.Save), false, this::savePeople);
                break;
            case ADD:
                BotFiles.choose(this, text -> BotLists.addPeople(this, text));
                break;
            case DELETE:
                chooseFilter(item.text);
                break;
        }
    }

    private void choose(CharSequence title, int info, Runnable save, Runnable restore) {
        final String backup = getString(R.string.NekoBotBackup);
        new Choices()
                .add(R.drawable.msg_download, backup, () -> Ask.confirm(this, title, getString(info), backup, false, save))
                .add(R.drawable.msg_reset, getString(R.string.Restore), restore)
                .show(this, title);
    }

    private void saveMessages() {
        final int account = currentAccount;
        BotFiles.save(this, BotFiles.name(account, "chats", ".db"), (file, progress) -> BotBackup.write(account, file, progress));
    }

    private void saveFolders() {
        final List<String> folders = BotLists.folders(currentAccount);
        BotFiles.save(this, BotFiles.name(currentAccount, "folders", ".csv"), (file, progress) -> {
            BotFiles.fill(file, TextUtils.join("\n", folders));
            return folders.isEmpty() ? null : formatString(R.string.NekoBotSavedFolders, folders.size());
        });
    }

    private void addFolders(String text) {
        final int added = BotLists.addFolders(currentAccount, text);
        if (added > 0) say(R.raw.contact_check, formatString(R.string.NekoBotFoldersAdded, added));
        else BulletinFactory.of(this).createErrorBulletin(getString(R.string.NekoBotNothing)).show();
    }

    private void savePeople() {
        final int account = currentAccount;
        BotFiles.save(this, BotFiles.name(account, "user IDs", ".csv"), (file, progress) -> {
            final SQLiteDatabase store = BotChats.open(account);
            try {
                final Set<Long> people = BotChats.all(store, account, Integer.MAX_VALUE).keySet();
                BotFiles.fill(file, TextUtils.join(",", people));
                return people.isEmpty() ? null : formatString(R.string.NekoBotSavedIds, people.size());
            } finally {
                store.close();
            }
        });
    }

    private void chooseFilter(CharSequence title) {
        final String commands = getString(R.string.NekoBotCommands), stopped = getString(R.string.NekoBotStopped), before = getString(R.string.NekoBotBefore);
        new Choices()
                .add(R.drawable.msg_delete, commands, () -> find(BotChats.Filter.COMMANDS, Integer.MAX_VALUE, commands))
                .add(R.drawable.msg_block, stopped, () -> find(BotChats.Filter.STOPPED, Integer.MAX_VALUE, stopped))
                .add(R.drawable.msg_delete_auto, before, () -> chooseDay(before))
                .show(this, title);
    }

    private void chooseDay(String title) {
        final Calendar now = Calendar.getInstance();
        final int year = now.get(Calendar.YEAR);
        final AlertDialog.Builder wheels = AlertsCreator.createDatePickerDialog(getParentActivity(), FIRST_YEAR - year, 0, 0, now.get(Calendar.DAY_OF_MONTH), now.get(Calendar.MONTH), year, title, false, (y, month, day) -> {
            final Calendar end = new GregorianCalendar(y, month, 1, 23, 59, 59);
            // the wheel can still show the 31st after a shorter month was chosen
            end.set(Calendar.DAY_OF_MONTH, Math.min(day, end.getActualMaximum(Calendar.DAY_OF_MONTH)));
            find(BotChats.Filter.BEFORE, (int) (end.getTimeInMillis() / 1000), formatString(R.string.NekoBotBeforeDay, LocaleController.getInstance().getFormatterYearMax().format(end.getTime())));
        });
        if (wheels != null) showDialog(wheels.create());
    }

    private void find(BotChats.Filter filter, int until, String name) {
        final Progress progress = new Progress(this);
        progress.say(getString(R.string.Loading));
        BotChats.find(currentAccount, filter, until, progress, chats -> {
            progress.hide();
            if (progress.stopped) return;
            if (chats.isEmpty()) BulletinFactory.of(this).createErrorBulletin(getString(R.string.NoResult)).show();
            else presentFragment(new BotDeletePage(currentAccount, name, chats, deleted -> say(R.raw.ic_delete, formatString(R.string.NekoBotDeleted, deleted))));
        });
    }

    private void say(int animation, String text) {
        BulletinFactory.of(this).createSimpleBulletin(animation, text).show();
    }
}
