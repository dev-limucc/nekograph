package org.nekograph.design;

import android.graphics.Canvas;
import android.view.View;

import org.nekograph.core.Setting;
import org.nekograph.feature.general.PersianCalendar;
import org.telegram.messenger.R;
import org.telegram.ui.Components.FireworksEffect;
import org.telegram.ui.Components.SnowflakesEffect;

import java.util.Calendar;

/** Snow or fireworks behind the title of the chat list and behind messages. */
public final class Holiday {

    private static final int OFF = 0, DATE = 1, SNOW = 2, FIREWORKS = 3;
    private static final long MINUTE = 60_000;

    public static final Setting title = pick("title_effect", "list_title_effect", R.string.NekoTitleEffect);
    public static final Setting chat = pick("background_effect", "chat_effect", R.string.NekoChatEffect);

    private static long looked;
    private static int today;

    private Holiday() {
    }

    /** OFF was the last one once. */
    private static Setting pick(String key, String former, int name) {
        return Setting.pick(key, name, DATE, R.string.Disable, R.string.NekoEffectDate, R.string.NekoTitleSnow, R.string.NekoTitleFireworks).was(former, i -> (i + 1) % 4);
    }

    public static boolean byDate(Setting place) {
        return place.get() == DATE;
    }

    /** What falls by date: snow on the first day of the usual year, fireworks on that of the Persian one, as in Telegraph. */
    public static int of(long time) {
        final Calendar usual = Calendar.getInstance(), persian = new PersianCalendar();
        usual.setTimeInMillis(time);
        persian.setTimeInMillis(time);
        return usual.get(Calendar.DAY_OF_YEAR) == 1 ? SNOW : persian.get(Calendar.DAY_OF_YEAR) == 1 ? FIREWORKS : OFF;
    }

    private static int now(Setting place) {
        if (!byDate(place)) return place.get();
        final long time = System.currentTimeMillis();
        if (Math.abs(time - looked) >= MINUTE) {
            looked = time;
            today = of(time);
        }
        // at the title Telegram's own snow falls by date
        return today == SNOW && place == title ? OFF : today;
    }

    /** The effect lives in a tag of its owner. */
    public static void draw(Setting place, View owner, View over, Canvas canvas) {
        final int effect = now(place);
        final Object old = owner.getTag(R.id.neko_icon);
        if (effect == SNOW) {
            final SnowflakesEffect snow = old instanceof SnowflakesEffect ? (SnowflakesEffect) old : new SnowflakesEffect(place == chat ? 1 : 0);
            if (old != snow) {
                if (place == chat) snow.setForcedColor(0xFFFFFFFF);
                owner.setTag(R.id.neko_icon, snow);
            }
            snow.onDraw(over, canvas);
        } else if (effect == FIREWORKS) {
            final FireworksEffect fireworks = old instanceof FireworksEffect ? (FireworksEffect) old : new FireworksEffect();
            if (old != fireworks) owner.setTag(R.id.neko_icon, fireworks);
            fireworks.onDraw(over, canvas);
        }
    }
}
