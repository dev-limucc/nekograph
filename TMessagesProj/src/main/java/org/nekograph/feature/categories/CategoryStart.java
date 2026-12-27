package org.nekograph.feature.categories;

import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.design.Choices;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;

/** "Default category": what the chat list shows when the app starts. */
final class CategoryStart {

    private CategoryStart() {
    }

    static void choose(BaseFragment f) {
        final Choices choices = new Choices();
        for (int id : new int[]{Categories.LAST, Categories.ALL, Categories.NONE}) add(choices, id);
        for (Category c : Categories.manual()) add(choices, c.id);
        choices.show(f, getString(R.string.NekoCatStart));
    }

    private static void add(Choices choices, int id) {
        choices.add(id == Categories.startsWith() ? R.drawable.msg_text_check : 0, Categories.title(id), () -> Categories.start.setText(0, "" + id));
    }
}
