package org.nekograph.feature.stats;

import static org.telegram.messenger.LocaleController.formatPluralStringComma;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.nekograph.design.ValueRow;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.StatisticActivity;

import java.util.Calendar;
import java.util.List;
import java.util.Map;

/** What the statistics of a chat and the monthly recap both show. */
final class StatRows {

    private StatRows() {
    }

    static String number(int n) {
        return LocaleController.formatNumber(n, ',');
    }

    static UItem number(int title, int n) {
        return UItem.asSettingsCell(title, getString(title), number(n));
    }

    /** The hours of the day as bars of Telegram's own statistics; others null draws them in one colour. Not for an empty count. */
    static StatisticActivity.ChartViewData hours(Count count, String others) {
        final StatisticActivity.ChartViewData data = new StatisticActivity.ChartViewData(getString(R.string.NekoStatsHours), StatisticActivity.VIEW_TYPE_STACKBAR);
        data.useHourFormat = true;
        try {
            final JSONArray x = new JSONArray().put("x");
            for (int hour = 0; hour < 24; hour++) x.put(hour);
            final JSONObject chart = new JSONObject().put("columns", new JSONArray().put(x)).put("names", new JSONObject()).put("colors", new JSONObject());
            if (others == null) {
                line(chart, getString(R.string.MessagesChartTitle), "BLUE#3497ED", count.everyHour());
            } else {
                line(chart, getString(R.string.FromYou), "BLUE#3497ED", count.hours[Count.MINE]);
                line(chart, others, "GREEN#4BD964", count.hours[Count.THEIRS]);
            }
            data.chartData = StatisticActivity.createChartData(chart, StatisticActivity.VIEW_TYPE_STACKBAR, false);
        } catch (JSONException e) {
            FileLog.e(e);
            data.isEmpty = true;
        }
        return data;
    }

    private static void line(JSONObject chart, String name, String color, int[] hours) throws JSONException {
        final String key = "y" + chart.getJSONArray("columns").length();
        final JSONArray column = new JSONArray().put(key);
        for (int hour : hours) column.put(hour);
        chart.getJSONArray("columns").put(column);
        chart.getJSONObject("names").put(key, name);
        chart.getJSONObject("colors").put(key, color);
    }

    /** The chart of the hours, then the busiest hour, weekday and day. Nothing when chart is null. */
    static void addTimes(List<UItem> items, Count count, StatisticActivity.ChartViewData chart, boolean withWeekday) {
        if (chart == null) return;
        items.add(UItem.asChart(StatisticActivity.VIEW_TYPE_STACKBAR, -1, chart));
        final int[] hours = count.everyHour();
        final int hour = Count.best(hours), weekday = Count.best(count.weekdays);
        final Map.Entry<Integer, Integer> day = Count.top(count.days, 1).get(0);
        items.add(busiest(R.string.NekoStatsHour, clock(hour) + " – " + clock(hour + 1), hours[hour]));
        if (withWeekday) items.add(busiest(R.string.NekoStatsWeekday, weekday(weekday), count.weekdays[weekday]));
        items.add(busiest(R.string.NekoStatsDay, LocaleController.formatDateChat(day.getKey(), true), day.getValue()));
        items.add(UItem.asShadow(null));
    }

    static void addEmojis(List<UItem> items, Count count) {
        final UItem emojis = EmojiRow.of(count);
        if (emojis == null) return;
        items.add(UItem.asHeader(getString(R.string.NekoStatsEmoji)));
        items.add(emojis);
        items.add(UItem.asShadow(null));
    }

    private static UItem busiest(int title, String when, int messages) {
        return ValueRow.of(title, getString(title), when + ", " + formatPluralStringComma("messages", messages)).setEnabled(false);
    }

    /** Of a day in January, when no country changes its clocks. */
    private static String clock(int hour) {
        final Calendar time = Calendar.getInstance();
        time.set(2024, Calendar.JANUARY, 15, hour % 24, 0);
        return LocaleController.getInstance().getFormatterConstDay().format(time);
    }

    private static String weekday(int day) {
        final Calendar time = Calendar.getInstance();
        time.set(2024, Calendar.JANUARY, 7 + day - Calendar.SUNDAY, 12, 0);
        return LocaleController.getInstance().getFormatterWeekLong().format(time);
    }

    /** One centred line of text. */
    static TextView line(Context context, int size, int color, Theme.ResourcesProvider colors) {
        final TextView line = new TextView(context);
        line.setTextSize(TypedValue.COMPLEX_UNIT_DIP, size);
        line.setGravity(Gravity.CENTER);
        line.setSingleLine();
        line.setEllipsize(TextUtils.TruncateAt.END);
        ThemeBind.textColor(line, color, colors);
        return line;
    }
}
