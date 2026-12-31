package org.nekograph.feature.stats;

import static org.telegram.messenger.LocaleController.formatPluralStringComma;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.view.View;

import org.nekograph.core.Peers;
import org.nekograph.core.StoredMessages;
import org.nekograph.design.ChatFace;
import org.nekograph.design.RowPage;
import org.nekograph.feature.kept.Kept;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.ProfileActivity;
import org.telegram.ui.StatisticActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Who wrote how much and when in one chat or topic, counted from the messages on this phone. */
public final class StatsPage extends RowPage implements NotificationCenter.NotificationCenterDelegate {

    private static final int EVERYTHING = 1, MEMBERS = 10, STEP = 5000;
    /** Telegram's kind, name, icon. */
    private static final int[][] MEDIA = {
            {MediaDataController.MEDIA_PHOTOS_ONLY, R.string.NekoFilesPhotos, R.drawable.neko_media_photos},
            {MediaDataController.MEDIA_VIDEOS_ONLY, R.string.NekoFilesVideos, R.drawable.neko_media_videos},
            {MediaDataController.MEDIA_GIF, R.string.SharedGIFsTab2, R.drawable.neko_media_gifs},
            {MediaDataController.MEDIA_FILE, R.string.SharedFilesTab2, R.drawable.neko_media_files},
            {MediaDataController.MEDIA_URL, R.string.SharedLinksTab2, R.drawable.neko_media_links},
            {MediaDataController.MEDIA_MUSIC, R.string.SharedMusicTab2, R.drawable.neko_media_music},
            {MediaDataController.MEDIA_AUDIO, R.string.SharedVoiceTab2, R.drawable.neko_media_voice},
            {MediaDataController.MEDIA_POLL, R.string.SharedPollTab, R.drawable.msg_stats}};

    private final long dialog, topic;
    /** The person who writes to a channel there, else the chat itself. */
    private final long partner;
    private final List<Source> sources = new ArrayList<>();
    /** By chat: how much there is of each kind. */
    private final Map<Long, int[]> media = new HashMap<>();
    /** null until everything is counted. */
    private Count count;
    private StatisticActivity.ChartViewData hours;
    private boolean whole, fromStart;
    private String note;
    private int soFar;
    private Walk walk;
    private volatile boolean closed;

    private StatsPage(ChatActivity chat) {
        dialog = chat.getDialogId();
        topic = chat.getTopicId();
        setCurrentAccount(chat.getCurrentAccount());
        partner = topic != 0 && ChatObject.isMonoForum(currentAccount, dialog) ? topic : dialog;
        sources.add(new Source(currentAccount, dialog, topic));
        // what was written before the group became a supergroup
        if (topic == 0 && chat.getMergeDialogId() != 0) sources.add(new Source(currentAccount, chat.getMergeDialogId(), 0));
    }

    public static void open(ChatActivity chat) {
        chat.presentFragment(new StatsPage(chat));
    }

    @Override
    public boolean onFragmentCreate() {
        getNotificationCenter().addObserver(this, NotificationCenter.mediaCountsDidLoad);
        Kept.whenLoaded(currentAccount, () -> countStored(sources.size() - 1, new Count(currentAccount, false), null));
        // Telegram has no such numbers for what one person writes to a channel
        if (partner == dialog) {
            for (Source source : sources) getMediaDataController().getMediaCounts(source.dialog, source.topic, classGuid);
        }
        return super.onFragmentCreate();
    }

    @Override
    public void onFragmentDestroy() {
        closed = true;
        if (walk != null) walk.end();
        getNotificationCenter().removeObserver(this, NotificationCenter.mediaCountsDidLoad);
        super.onFragmentDestroy();
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        for (Source source : sources) if ((Long) args[0] == source.dialog && (Long) args[1] == source.topic) media.put(source.dialog, (int[]) args[2]);
        update(true);
    }

    @Override
    protected CharSequence getTitle() {
        return getString(R.string.Statistics);
    }

    @Override
    protected CharSequence subtitle() {
        final TLRPC.TL_forumTopic of = topic == 0 || partner != dialog ? null : getMessagesController().getTopicsController().findTopic(-dialog, topic);
        return of == null ? ChatFace.name(currentAccount, partner) : of.title;
    }

    @Override
    protected void fillMenu(SimpleActionBarMenu menu) {
    }

    @Override
    protected void onMenu(int id) {
    }

    public long getDialogId() {
        return dialog;
    }

    private void update(boolean animated) {
        if (listView != null) listView.adapter.update(animated);
    }

    /** One part of the chat after the other, the oldest one first. older: what is missing of the parts before this one, null for none. */
    private void countStored(int part, Count into, Missing older) {
        final Source source = sources.get(part);
        StoredMessages.each(currentAccount, source.messages(), 0, false, m -> {
            if (into.add(m) && into.all() % STEP == 0) sayStored(into.all());
            return !closed;
        }, () -> {
            final Missing missing = Missing.of(source, 0, Integer.MAX_VALUE);
            if (older != null) missing.addBefore(older);
            if (part > 0) countStored(part - 1, into, missing);
            else show(into, !missing.any(), !missing.start, note(missing));
        });
    }

    private void sayStored(int number) {
        AndroidUtilities.runOnUIThread(() -> {
            if (count != null) return;
            soFar = number;
            update(false);
        });
    }

    private static String note(Missing missing) {
        if (!missing.any()) return getString(R.string.NekoStatsWhole);
        if (!missing.start) return getString(R.string.NekoStatsGaps);
        return getString(R.string.NekoStatsOlder) + (missing.middle ? " " + getString(R.string.NekoStatsGaps) : "");
    }

    /** From any thread. whole: nothing is missing; fromStart: the first message is among them. */
    private void show(Count counted, boolean whole, boolean fromStart, String note) {
        final List<Long> members = new ArrayList<>();
        for (Map.Entry<Long, Integer> member : Count.top(counted.authors, MEMBERS)) members.add(member.getKey());
        Peers.load(currentAccount, members, Collections.emptyList(), () -> {
            if (closed) return;
            count = counted;
            hours = counted.days.isEmpty() ? null : StatRows.hours(counted, others());
            this.whole = whole;
            this.fromStart = fromStart;
            this.note = note;
            update(true);
        });
    }

    /** What the other side is called; null where there are no two sides. */
    private String others() {
        if (ChatFace.isSaved(currentAccount, dialog) || isChannel()) return null;
        final TLGen_User person = getMessagesController().getUser(partner);
        if (person == null) return getString(R.string.NekoStatsOthers);
        return UserObject.isDeleted(person) ? getString(R.string.HiddenName) : UserObject.getFirstName(person);
    }

    private boolean isChannel() {
        return ChatObject.isChannelAndNotMegaGroup(-dialog, currentAccount);
    }

    private boolean isGroup() {
        return dialog < 0 && partner == dialog && !isChannel();
    }

    private void countEverything() {
        final Count all = new Count(currentAccount, false);
        walk = new Walk(this, () -> {
            // what this phone has is better than less from Telegram
            if (all.all() > count.all()) show(all, false, false, getString(R.string.NekoStatsPartly));
        });
        ask(0, 0, all);
    }

    private void ask(int part, int before, Count into) {
        if (part == sources.size()) {
            walk.end();
            show(into, true, true, getString(R.string.NekoStatsWhole));
            return;
        }
        final Source source = sources.get(part);
        final int[] read = {before};
        walk.go(source.dialog, source::before, got -> {
            for (TLRPC.Message m : got.messages) into.add(m);
            read[0] += got.messages.size();
            final int of = Math.max(read[0], before + got.count);
            walk.say(formatString(R.string.NekoStatsOf, StatRows.number(read[0]), StatRows.number(of)), read[0], of);
            return true;
        }, () -> ask(part + 1, read[0], into), walk::fail);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        if (count == null) {
            items.add(UItem.asSettingsCell(R.string.MessagesChartTitle, getString(R.string.MessagesChartTitle), StatRows.number(soFar) + "…"));
            items.add(UItem.asShadow(getString(R.string.NekoStatsCounting)));
            return;
        }
        addNumbers(items);
        StatRows.addTimes(items, count, hours, true);
        StatRows.addEmojis(items, count);
        if (isGroup() && !count.authors.isEmpty()) {
            items.add(UItem.asHeader(getString(R.string.TopMembers)));
            for (Map.Entry<Long, Integer> member : Count.top(count.authors, MEMBERS)) items.add(member(member.getKey(), member.getValue()));
            items.add(UItem.asShadow(null));
        }
        addMedia(items);
    }

    private void addNumbers(List<UItem> items) {
        items.add(StatRows.number(R.string.MessagesChartTitle, count.all()));
        if (count.all() > 0) {
            final String others = others();
            if (others != null) {
                final int mine = Math.round(100f * count.messages[Count.MINE] / count.all());
                items.add(BarRow.of(getString(R.string.FromYou), count.messages[Count.MINE], mine, Theme.key_statisticChartLine_blue));
                items.add(BarRow.of(others, count.messages[Count.THEIRS], 100 - mine, Theme.key_statisticChartLine_green));
            }
            final int name = fromStart ? R.string.NekoJumpFirst : R.string.NekoStatsSince;
            items.add(UItem.asSettingsCell(name, getString(name), LocaleController.formatDateChat(count.first, true)));
        }
        if (!whole) items.add(UItem.asButton(EVERYTHING, R.drawable.neko_cloud, getString(R.string.NekoStatsAll)).accent());
        items.add(UItem.asShadow(whole ? note : note + "\n" + getString(R.string.NekoStatsAllInfo)));
    }

    private UItem member(long id, int messages) {
        final TLObject who = getMessagesController().getUserOrChat(id);
        final UItem row = UItem.asProfileCell(who == null ? new TLGen_User_userEmpty() : who);
        row.dialogId = id;
        row.subtext = formatPluralStringComma("messages", messages);
        return row;
    }

    private void addMedia(List<UItem> items) {
        final int start = items.size();
        for (int[] kind : MEDIA) {
            int number = 0;
            for (int[] of : media.values()) number += Math.max(0, of[kind[0]]);
            if (number > 0) items.add(UItem.asSettingsCell(kind[1], kind[2], getString(kind[1]), StatRows.number(number)));
        }
        if (items.size() == start) return;
        items.add(start, UItem.asHeader(getString(R.string.SharedMedia)));
        items.add(UItem.asShadow(getString(R.string.NekoStatsMedia)));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == EVERYTHING) countEverything();
        else if (item.dialogId != 0 && getMessagesController().getUserOrChat(item.dialogId) != null) presentFragment(ProfileActivity.of(item.dialogId));
    }
}
