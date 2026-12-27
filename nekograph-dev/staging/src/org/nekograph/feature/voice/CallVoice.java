package org.nekograph.feature.voice;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.view.View;

import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.DarkBlueThemeResourcesProvider;

/** The voice changer inside a call; the menu of a group call has it below the noise suppression. */
public final class CallVoice {

    private static final int ITEM = 100;

    private CallVoice() {
    }

    static void open(Context context) {
        VoicePage.sheet(context, new DarkBlueThemeResourcesProvider(), Voice.CALL, () -> { });
    }

    public static ActionBarMenuSubItem item(ActionBarMenuItem menu) {
        final ActionBarMenuSubItem item = menu.addSubItem(ITEM, R.drawable.neko_voice, null, getString(R.string.NekoVoice), true, false);
        final int color = Theme.getColor(Theme.key_voipgroup_actionBarItems);
        item.setColors(color, color);
        item.setItemHeight(56);
        item.setOnClickListener(v -> {
            menu.closeSubMenu();
            open(v.getContext());
        });
        return item;
    }

    /** There whenever the noise suppression is. */
    public static void refresh(ActionBarMenuSubItem item, View noise) {
        item.setVisibility(noise.getVisibility());
        item.setSubtext(getString(Voice.CALL.isOn() ? R.string.VoipNoiseCancellationEnabled : R.string.VoipNoiseCancellationDisabled));
    }
}
