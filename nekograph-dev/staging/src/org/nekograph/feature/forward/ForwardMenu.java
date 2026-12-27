package org.nekograph.feature.forward;

import static org.telegram.messenger.LocaleController.getString;

import org.nekograph.feature.select.MessageActions;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;

import java.util.ArrayList;

/** The three ways to forward what is selected, under the arrow of a selection bar. */
public final class ForwardMenu {

    public static final int PLAIN = 9420, QUOTE = 9421, SPECIAL = 9422;

    private ForwardMenu() {
    }

    public static void fill(ActionBarMenuItem arrow) {
        arrow.addSubItem(PLAIN, R.drawable.msg_forward, getString(R.string.Forward));
        arrow.addSubItem(QUOTE, R.drawable.neko_forward_quote, getString(R.string.NekoFwdQuote));
        arrow.addSubItem(SPECIAL, R.drawable.neko_forward_special, getString(R.string.NekoSf));
    }

    public static boolean has(int id) {
        return id >= PLAIN && id <= SPECIAL;
    }

    /** clear: ends the selection */
    public static void click(BaseFragment page, int id, ArrayList<MessageObject> messages, Runnable clear) {
        if (messages.isEmpty()) return;
        if (MessageActions.isProtected(page, messages) || MessageActions.isSecret(messages)) {
            BulletinFactory.of(page).createErrorBulletin(getString(R.string.NekoSfProtected)).show();
        } else if (id == SPECIAL) {
            clear.run();
            page.presentFragment(new SpecialForwardPage(messages));
        } else {
            ForwardSheet.start(page, messages, id == QUOTE, clear);
        }
    }
}
