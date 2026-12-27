package org.nekograph.design;

import static org.telegram.messenger.LocaleController.getString;

import android.widget.EditText;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;

import java.util.function.Consumer;

/** The search icon of a page. */
public final class HeaderSearch {

    private static final int ID = 99;

    private HeaderSearch() {
    }

    /** find gets every change of the text, and nothing when the search is closed. */
    public static ActionBarMenuItem add(SimpleActionBarMenu menu, Consumer<String> find) {
        final ActionBarMenuItem search = menu.addItem(ID, R.drawable.outline_header_search).setIsSearchField(true).setActionBarMenuItemSearchListener(new ActionBarMenuItem.ActionBarMenuItemSearchListener() {
            @Override
            public void onSearchCollapse() {
                find.accept("");
            }

            @Override
            public void onTextChanged(EditText field) {
                find.accept(field.getText().toString());
            }
        });
        search.setSearchFieldHint(getString(R.string.Search));
        search.setContentDescription(getString(R.string.Search));
        return search;
    }
}
