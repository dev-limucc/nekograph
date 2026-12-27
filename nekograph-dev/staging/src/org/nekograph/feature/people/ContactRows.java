package org.nekograph.feature.people;

import android.view.View;

import org.nekograph.feature.chatlist.MainMenu;
import org.nekograph.items.ItemSet;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCell;

/** Rows above the contacts that Telegram's page has not: after its own two, or on top of an empty list. Each opens a page of the main menu. */
public final class ContactRows {

    private static final class Row {
        private final String key;
        private final int top, bottom;

        private Row(String key, int top, int bottom) {
            this.key = key;
            this.top = top;
            this.bottom = bottom;
        }
    }

    private static final Row[] NONE = {}, NEW_MESSAGE = {new Row("new_secret", 0xFFF09F1B, 0xFFE18A11)}, CONTACTS = {
            new Row("contacts_changes", 0xFF4F85F6, 0xFF3568E8),
            new Row("special_contact", 0xFFF28B31, 0xFFE26314),
            new Row("contact_tracker", 0xFFC46EF4, 0xFF9F55DF)};
    private static final int OFFICIAL = 2;

    private final BaseFragment page;
    private final Row[] rows;

    /** choosing: somebody is picked for something; contacts: the page of all contacts, not "New message". */
    public ContactRows(BaseFragment page, boolean choosing, boolean contacts) {
        this.page = page;
        rows = choosing ? NONE : contacts ? CONTACTS : NEW_MESSAGE;
    }

    /** How many places the first section has in addition. On an empty list a gap follows, then its picture. */
    public int count(int section, boolean empty) {
        return section != 0 ? 0 : rows.length + (empty ? 1 : 0);
    }

    private Row at(int section, int position, boolean empty) {
        final int index = position - (empty ? 0 : OFFICIAL);
        return section == 0 && index >= 0 && index < rows.length ? rows[index] : null;
    }

    public boolean has(int section, int position, boolean empty) {
        return at(section, position, empty) != null;
    }

    public boolean isGap(int section, int position, boolean empty) {
        return empty && section == 0 && position == rows.length;
    }

    /** The place Telegram's code knows for one that is not ours. */
    public int official(int section, int position, boolean empty) {
        return section == 0 && position >= (empty ? 0 : OFFICIAL) ? position - count(0, empty) : position;
    }

    public boolean bind(View view, int section, int position, boolean empty) {
        final Row row = at(section, position, empty);
        if (row == null) return false;
        final ItemSet.Item item = MainMenu.SET.get(row.key);
        final TextCell cell = (TextCell) view;
        cell.setColors(Theme.key_windowBackgroundWhiteBlackText, Theme.key_windowBackgroundWhiteBlackText);
        cell.setTextAndValueAndColorfulIcon(MainMenu.label(item), "", false, MainMenu.icon(item), row.top, row.bottom, false);
        return true;
    }

    public boolean open(int section, int position, boolean empty) {
        final Row row = at(section, position, empty);
        if (row != null) MainMenu.run(page, row.key, null);
        return row != null;
    }
}
