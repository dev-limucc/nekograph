package org.nekograph.settings;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Build;

import org.json.JSONException;
import org.json.JSONObject;
import org.nekograph.core.BackupPart;
import org.nekograph.feature.account.AccountTheme;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.ui.ActionBar.Theme;

/** The themes of the day and of the night and when the night begins, in the backup. One that this phone does not have is not put on: the present one stays. */
final class ThemeChoice implements BackupPart.Own {

    private static final int DAY = 24 * 60;
    /** What the button for day and night goes back to. */
    private static final String[] LAST = {"lastDayTheme", "lastDarkTheme"};

    @Override
    public JSONObject save(int account) throws JSONException {
        final JSONObject all = new JSONObject().put("day", AccountTheme.ofAll()).put("night", Theme.getCurrentNightTheme() == null ? null : Theme.getCurrentNightTheme().getKey())
                .put("type", Theme.selectedAutoNightType).put("place", Theme.autoNightScheduleByLocation).put("from", Theme.autoNightDayStartTime).put("to", Theme.autoNightDayEndTime);
        for (String last : LAST) all.put(last, last().getString(last, null));
        return all;
    }

    /** The place of the user is not in the file: a night between sunset and sunrise stays one only where the place is known, elsewhere the two times count. */
    @Override
    public void load(int account, JSONObject saved) {
        AndroidUtilities.runOnUIThread(() -> {
            final Theme.ThemeInfo day = Theme.getTheme(saved.optString("day")), night = Theme.getTheme(saved.optString("night"));
            if (day == null && night == null) return;
            if (night != null) {
                Theme.setCurrentNightTheme(night);
                final int type = within(saved.optInt("type", Theme.selectedAutoNightType), Theme.AUTO_NIGHT_TYPE_SYSTEM);
                // the night of the phone can be chosen from Android 10 on
                if (type != Theme.AUTO_NIGHT_TYPE_SYSTEM || Build.VERSION.SDK_INT >= 29) Theme.selectedAutoNightType = type;
                Theme.autoNightScheduleByLocation &= saved.optBoolean("place");
                Theme.autoNightDayStartTime = within(saved.optInt("from", Theme.autoNightDayStartTime), DAY);
                Theme.autoNightDayEndTime = within(saved.optInt("to", Theme.autoNightDayEndTime), DAY);
                Theme.saveAutoNightThemeConfig();
            }
            for (String last : LAST) if (Theme.getTheme(saved.optString(last)) != null) last().edit().putString(last, saved.optString(last)).apply();
            if (day != null) AccountTheme.restored(day);
            Theme.checkAutoNightThemeConditions(true);
        });
    }

    private static SharedPreferences last() {
        return ApplicationLoader.applicationContext.getSharedPreferences("themeconfig", Activity.MODE_PRIVATE);
    }

    private static int within(int value, int most) {
        return Math.max(0, Math.min(most, value));
    }
}
