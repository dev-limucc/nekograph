package org.nekograph.feature.stats;

import static org.telegram.messenger.LocaleController.formatPluralString;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import org.nekograph.design.RowPage;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.ActionBar.SimpleActionBarMenuItem;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.StatisticActivity;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

/** What I wrote in a month, with whom and when. */
public final class RecapPage extends RowPage {

    /** Telegram is there since August 2013. */
    private static final int BEFORE = 1, AFTER = 2, COMPLETE = 3, OLDEST = 2013 * 12 + Calendar.AUGUST;

    private final int newest = Recap.month(Calendar.getInstance());
    private final Map<Integer, Recap> months = new HashMap<>();
    private int month = Recap.first(Calendar.getInstance()), done;
    private StatisticActivity.ChartViewData hours;
    private SimpleActionBarMenuItem before, after;
    private Walk walk;

    @Override
    public boolean onFragmentCreate() {
        show();
        return super.onFragmentCreate();
    }

    @Override
    public void onResume() {
        super.onResume();
        final Recap recap = months.get(month);
        if (recap.sum != null && recap.isOutdated()) changed();
    }

    @Override
    public void onFragmentDestroy() {
        for (Recap recap : months.values()) recap.stopped = true;
        if (walk != null) walk.end();
        super.onFragmentDestroy();
    }

    @Override
    protected CharSequence getTitle() {
        return getString(R.string.NekoRecap);
    }

    @Override
    protected CharSequence subtitle() {
        return getString(R.string.NekoRecapNote);
    }

    @Override
    protected void fillMenu(SimpleActionBarMenu menu) {
        before = menu.addItem(BEFORE, R.drawable.neko_month_before);
        before.setContentDescription(getString(R.string.NekoRecapBefore));
        after = menu.addItem(AFTER, R.drawable.neko_month_after);
        after.setContentDescription(getString(R.string.NekoRecapAfter));
        showArrows();
    }

    private void showArrows() {
        enable(before, month > OLDEST);
        enable(after, month < newest);
    }

    /** Both keep their places, so none slides under the finger. */
    private static void enable(SimpleActionBarMenuItem arrow, boolean on) {
        arrow.setEnabled(on);
        arrow.getIconView().setAlpha(on ? 1f : .4f);
    }

    @Override
    protected void onMenu(int id) {
        final Recap left = months.get(month);
        if (left.sum == null) {
            left.stopped = true;
            months.remove(month);
        }
        month += id == BEFORE ? -1 : 1;
        show();
        showArrows();
    }

    /** Counts the month, unless that is done already. */
    private void show() {
        if (months.containsKey(month)) {
            changed();
            return;
        }
        final Recap recap = new Recap(currentAccount, month);
        months.put(month, recap);
        done = 0;
        recap.count(chats -> {
            if (recap.stopped) return;
            done = chats;
            update(false);
        }, () -> {
            if (!recap.stopped) changed();
        });
        update(true);
    }

    private void changed() {
        final Recap recap = months.get(month);
        recap.add();
        hours = recap.sum.days.isEmpty() ? null : StatRows.hours(recap.sum, null);
        update(true);
    }

    private void update(boolean animated) {
        if (listView != null) listView.adapter.update(animated);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        final Recap recap = months.get(month);
        items.add(UItem.asHeader(LocaleController.formatYearMont(Recap.start(month), true)));
        if (recap.sum == null) {
            items.add(UItem.asSettingsCell(R.string.NekoRecapCounting, getString(R.string.NekoRecapCounting), recap.all == 0 ? "…" : formatString(R.string.NekoRecapChats, done, recap.all)));
            items.add(UItem.asShadow(null));
            return;
        }
        items.add(StatRows.number(R.string.NekoRecapSent, recap.sum.messages[Count.MINE]));
        items.add(StatRows.number(R.string.NekoRecapReceived, recap.sum.messages[Count.THEIRS]));
        items.add(StatRows.number(R.string.NekoRecapPeople, recap.people.size()));
        addMissing(items, recap);
        if (!recap.people.isEmpty()) {
            items.add(UItem.asHeader(getString(R.string.NekoRecapTop)));
            items.add(Podium.of(Count.top(recap.people, Podium.PLACES), chat -> presentFragment(ChatActivity.of(chat))));
            items.add(UItem.asShadow(null));
        }
        StatRows.addTimes(items, recap.sum, hours, false);
        StatRows.addEmojis(items, recap.sum);
    }

    /** What the numbers leave out, each in a line of its own. */
    private void addMissing(ArrayList<UItem> items, Recap recap) {
        final StringBuilder text = new StringBuilder();
        if (!recap.missing.isEmpty()) {
            items.add(UItem.asButton(COMPLETE, R.drawable.neko_cloud, getString(R.string.NekoRecapComplete)).accent());
            text.append(formatString(R.string.NekoRecapMissing, formatPluralString("Chats", recap.missing.size()))).append('\n');
        }
        if (recap.cut) text.append(getString(R.string.NekoRecapCut)).append('\n');
        if (recap.searched) text.append(getString(R.string.NekoRecapMasked)).append('\n');
        items.add(UItem.asShadow(text + getString(R.string.NekoRecapInfo)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id != COMPLETE) return;
        final Recap recap = months.get(month);
        walk = new Walk(this, this::changed);
        recap.complete(walk, () -> {
            if (recap.missing.isEmpty()) {
                walk.end();
                changed();
            } else walk.fail();
        });
    }
}
