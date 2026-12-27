package org.nekograph.feature.people;

import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.formatUserStatus;
import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import org.nekograph.core.Peers;
import org.nekograph.core.Setting;
import org.nekograph.design.Ask;
import org.nekograph.design.Hint;
import org.nekograph.design.ManageCell;
import org.nekograph.design.ManagePage;
import org.nekograph.feature.lock.Locks;
import org.nekograph.feature.select.PeopleActions;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;

import java.util.Collections;
import java.util.List;
import java.util.function.IntConsumer;

/** The special contacts, or the people whose online times are kept. */
public final class WatchPage extends ManagePage<Long> {

    private static final int SOUND = 50;
    private static final int[] KINDS = {PersonEvents.ONLINE, PersonEvents.OFFLINE, PersonEvents.PHOTO | PersonEvents.PHOTO_GONE, PersonEvents.NAME, PersonEvents.USERNAME, PersonEvents.PHONE, PersonEvents.READ};
    private static final int[] NAMES = {R.string.NekoSpKindOnline, R.string.NekoSpKindOffline, R.string.NekoPePhoto, R.string.NekoPeName, R.string.NekoPeUsername, R.string.NekoPePhone, R.string.NekoPeRead};

    private final boolean tracked;
    private List<Long> people = Collections.emptyList();
    private final IntConsumer listener = account -> {
        if (account == currentAccount) read();
    };

    public WatchPage(boolean tracked) {
        this.tracked = tracked;
    }

    private void read() {
        final List<Long> found = Watch.people(currentAccount, tracked);
        found.removeIf(person -> Locks.isGuarded(currentAccount, person));
        Peers.load(currentAccount, found, Collections.emptyList(), () -> {
            people = found;
            refresh();
        });
    }

    @Override
    public boolean onFragmentCreate() {
        Watch.ALL.listen(listener);
        return super.onFragmentCreate();
    }

    @Override
    public void onFragmentDestroy() {
        Watch.ALL.unlisten(listener);
        super.onFragmentDestroy();
    }

    @Override
    public void onResume() {
        super.onResume();
        read();
        if (!tracked) Hint.SPECIAL.tell(this, null);
    }

    @Override
    protected CharSequence pageTitle() {
        return getString(tracked ? R.string.NekoTrTitle : R.string.NekoSpTitle);
    }

    @Override
    protected Setting head() {
        return tracked ? Watch.tracker : Watch.special;
    }

    @Override
    protected int emptyText() {
        return R.string.NekoListEmpty;
    }

    @Override
    protected List<Long> rows() {
        return people;
    }

    @Override
    protected void fillMenu(SimpleActionBarMenu menu) {
        menu.addItem(SOUND, R.drawable.msg_settings).setContentDescription(getString(R.string.Settings));
    }

    @Override
    protected void onMenu(int id) {
        if (id != SOUND) return;
        if (tracked) NekoSettingsActivity.open(this, Watch.tracker);
        else SpecialNotice.openSettings(this);
    }

    @Override
    protected void bind(ManageCell cell, Long person, boolean divider) {
        final TLRPC.User user = getMessagesController().getUser(person);
        cell.setChat(currentAccount, person, user == null ? "" : formatUserStatus(currentAccount, user), true, divider);
        cell.setGear(!tracked);
    }

    @Override
    protected void onTap(Long person) {
        presentFragment(tracked ? new PersonEventsPage(person, PersonEvents.PRESENCE) : ChatActivity.of(person));
    }

    @Override
    protected void onGear(Long person, View anchor) {
        askKinds(this, person);
    }

    @Override
    protected void onBin(Long person) {
        if (!tracked) {
            askRemove(R.string.NekoSpRemove, R.string.NekoSpRemoveAsk, () -> Watch.setSpecial(currentAccount, person, 0));
            return;
        }
        final boolean stays = OnlineTimes.isWatchedAnyway(currentAccount, person);
        askRemove(stays ? R.string.Remove : R.string.NekoTrRemove, stays ? R.string.NekoTrRemoveStays : R.string.NekoTrRemoveAsk, () -> Watch.setTracked(currentAccount, person, false));
    }

    private void askRemove(int title, int text, Runnable yes) {
        Ask.confirm(this, getString(title), getString(text), getString(R.string.Remove), true, yes);
    }

    @Override
    protected void onAdd(View anchor) {
        if (isFull(this, tracked)) return;
        PeopleActions.pickContact(this, user -> {
            if (tracked) Watch.setTracked(currentAccount, user.id, true);
            else askKinds(this, user.id);
        });
    }

    private static boolean isFull(BaseFragment page, boolean tracked) {
        if (Watch.people(page.getCurrentAccount(), tracked).size() < Watch.MOST) return false;
        BulletinFactory.of(page).createErrorBulletin(formatString(R.string.NekoPeFull, Watch.MOST)).show();
        return true;
    }

    /** From the profile, or from the page of the times when they are not written any more. */
    public static void track(BaseFragment page, long person) {
        if (Watch.of(page.getCurrentAccount(), person).trackedSince == 0 && isFull(page, true)) return;
        Watch.setTracked(page.getCurrentAccount(), person, true);
        BulletinFactory.of(page).createSimpleBulletin(R.raw.contact_check, getString(R.string.NekoTrTracked)).show();
    }

    @Override
    protected void saveOrder() {
    }

    @Override
    protected boolean canSort() {
        return false;
    }

    /** What to tell about one person; for a new one only that they come online. */
    public static void askKinds(BaseFragment page, long person) {
        final int now = Watch.of(page.getCurrentAccount(), person).kinds;
        int boxes = now == 0 ? 1 : 0;
        for (int i = 0; i < KINDS.length; i++) if ((now & KINDS[i]) != 0) boxes |= 1 << i;
        Ask.tick(page, getString(R.string.NekoSpKinds), boxes, NAMES, R.string.Save, chosen -> {
            int kinds = 0;
            for (int i = 0; i < KINDS.length; i++) if ((chosen >> i & 1) != 0) kinds |= KINDS[i];
            Watch.setSpecial(page.getCurrentAccount(), person, kinds);
        });
    }
}
