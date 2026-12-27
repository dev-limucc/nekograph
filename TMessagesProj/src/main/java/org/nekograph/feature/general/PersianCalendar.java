package org.nekograph.feature.general;

import android.text.TextUtils;

import org.nekograph.core.Setting;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.time.FastDateFormat;
import org.telegram.tgnet.tl.TL_account;
import org.telegram.ui.Components.NumberPicker;

import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;

/** The calendar of Iran: the year begins in spring, its first six months have 31 days. Days, months and years are read and set in it, the moment stays what it is. */
public final class PersianCalendar extends GregorianCalendar {

    public static final Setting on = Setting.toggle("persian_date", R.string.NekoPersianDate, false).info(R.string.NekoPersianDateInfo).onChange(PersianCalendar::changed).keywords("jalali shamsi iran solar date");

    private static final long DAY = 86_400_000;
    /** Days from the year 0 to 1970, and those of 33 years, of which 8 are leap years. Right from 1800 to 2250. */
    private static final int BEFORE_1970 = 492_633, CYCLE = 33 * 365 + 8;

    /** The calendar that the app shows its dates in. */
    public static Calendar now() {
        return on.on() ? new PersianCalendar() : Calendar.getInstance();
    }

    public static String[] months(String[] usual) {
        return on.on() ? names() : usual;
    }

    private static String[] names() {
        return LocaleController.getString(R.string.NekoPersianMonths).split(", ");
    }

    public static String month(int month, String usual) {
        return on.on() ? names()[month] : usual;
    }

    public static void nameMonths(NumberPicker wheel) {
        if (!on.on()) return;
        final String[] names = names();
        wheel.setFormatter(month -> names[month]);
    }

    /** A birthday as this calendar says it. One without a year is looked up in the present year, as the profile does. */
    public static TL_account.TL_birthday shown(TL_account.TL_birthday birthday) {
        if (!on.on() || birthday == null) return birthday;
        final Calendar usual = Calendar.getInstance();
        usual.set(birthday.year > 0 ? birthday.year : usual.get(YEAR), birthday.month - 1, birthday.day);
        return birthday(new PersianCalendar(), usual, birthday.flags);
    }

    /** What the wheels of a birthday say, as Telegram keeps it. Wheels that were not moved change nothing. */
    public static TL_account.TL_birthday chosen(TL_account.TL_birthday wheels, TL_account.TL_birthday before) {
        if (!on.on()) return wheels;
        final TL_account.TL_birthday shown = shown(before);
        if (shown != null && shown.day == wheels.day && shown.month == wheels.month && shown.year == wheels.year) return before;
        final Calendar date = new PersianCalendar(), usual = Calendar.getInstance();
        final int present = usual.get(YEAR), year = wheels.year > 0 ? wheels.year : present - 621;
        date.set(year, wheels.month - 1, wheels.day);
        final TL_account.TL_birthday chosen = birthday(usual, date, wheels.flags);
        // its last months lie in the next usual year
        if (wheels.year > 0 || usual.get(YEAR) == present) return chosen;
        date.set(year - 1, wheels.month - 1, wheels.day);
        return birthday(usual, date, wheels.flags);
    }

    private static TL_account.TL_birthday birthday(Calendar in, Calendar date, int flags) {
        in.setTimeInMillis(date.getTimeInMillis());
        final TL_account.TL_birthday birthday = new TL_account.TL_birthday();
        birthday.flags = flags;
        birthday.day = in.get(DAY_OF_MONTH);
        birthday.month = in.get(MONTH) + 1;
        if ((flags & 1) != 0) birthday.year = in.get(YEAR);
        return birthday;
    }

    public static int monthLength(int year, int month, int usual) {
        return on.on() ? length(year, month) : usual;
    }

    public static FastDateFormat dates(FastDateFormat usual) {
        return on.on() && usual.getPattern().replaceAll("'[^']*'", "").matches(".*[yMLd].*") ? new Format(usual) : usual;
    }

    private static void changed() {
        LocaleController.getInstance().recreateFormatters();
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.reloadInterface);
    }

    /** Days from 1970 to the first one of the year. */
    private static int start(int year) {
        return 365 * year + (8 * year + 21) / 33 - BEFORE_1970;
    }

    /** Days of the year before this month. */
    private static int before(int month) {
        return 30 * month + Math.min(month, 6);
    }

    private static int length(int year, int month) {
        return (month == 11 ? start(year + 1) - start(year) : before(month + 1)) - before(month);
    }

    /** Days from 1970 to this date. */
    private int day() {
        return (int) Math.floorDiv(getTimeInMillis() + super.get(ZONE_OFFSET) + super.get(DST_OFFSET), DAY);
    }

    @Override
    public int get(int field) {
        if (field != YEAR && field != MONTH && field != DAY_OF_MONTH && field != DAY_OF_YEAR) return super.get(field);
        final int today = day();
        int year = (int) ((today + BEFORE_1970) * 33L / CYCLE);
        if (today < start(year)) year--;
        else if (today >= start(year + 1)) year++;
        if (field == YEAR) return year;
        final int day = today - start(year), month = day < 186 ? day / 31 : (day - 6) / 30;
        return field == MONTH ? month : field == DAY_OF_YEAR ? day + 1 : day - before(month) + 1;
    }

    @Override
    public void set(int field, int value) {
        if (field == YEAR) go(value * 12 + get(MONTH));
        else if (field == MONTH) go(get(YEAR) * 12 + value);
        else if (field == DAY_OF_MONTH || field == DAY_OF_YEAR) super.add(DAY_OF_YEAR, value - get(field));
        else super.set(field, value);
    }

    /** To the same day of another month, or to its last one. */
    private void go(int months) {
        final int year = Math.floorDiv(months, 12), month = Math.floorMod(months, 12);
        super.add(DAY_OF_YEAR, start(year) + before(month) + Math.min(get(DAY_OF_MONTH), length(year, month)) - 1 - day());
    }

    @Override
    public void add(int field, int amount) {
        if (field == YEAR || field == MONTH) set(field, get(field) + amount);
        else super.add(field, amount);
    }

    @Override
    public int getActualMaximum(int field) {
        return field == DAY_OF_MONTH ? length(get(YEAR), get(MONTH)) : super.getActualMaximum(field);
    }

    /** Writes the numbers of this calendar. The names of the months come last, the format itself only knows the usual ones. */
    private static final class Format extends FastDateFormat {
        private static final String NAME = "\1";
        private final String[] months = names();

        Format(FastDateFormat usual) {
            super(marked(usual.getPattern()), usual.getTimeZone(), usual.getLocale());
        }

        /** What stands between ' is text. */
        private static String marked(String pattern) {
            final String[] parts = pattern.split("'", -1);
            for (int i = 0; i < parts.length; i += 2) parts[i] = parts[i].replaceAll("[ML]{3,}", NAME);
            return TextUtils.join("'", parts);
        }

        @Override
        public String format(long time) {
            final Calendar date = new PersianCalendar();
            date.setTimeZone(getTimeZone());
            date.setTimeInMillis(time);
            return super.format(date).replace(NAME, months[date.get(MONTH)]);
        }

        @Override
        public String format(Date date) {
            return format(date.getTime());
        }

        @Override
        public String format(Calendar date) {
            return format(date.getTimeInMillis());
        }
    }
}
