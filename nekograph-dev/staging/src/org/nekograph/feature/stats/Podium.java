package org.nekograph.feature.stats;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import org.nekograph.design.ChatFace;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserObject;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.ScaleStateListAnimator;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.util.List;
import java.util.Map;
import java.util.function.LongConsumer;

/** The people with the most messages: the first one in the middle and highest, the second on the left. */
final class Podium extends UItem.UItemFactory<Podium.Stand> {
    static { setup(new Podium()); }

    static final int PLACES = 3;

    /** Who is on which place, the first one first. */
    private static final class Winners {
        final long[] chats;
        final int[] messages;
        final LongConsumer open;

        Winners(List<Map.Entry<Long, Integer>> best, LongConsumer open) {
            chats = new long[best.size()];
            messages = new int[best.size()];
            for (int i = 0; i < chats.length; i++) {
                chats[i] = best.get(i).getKey();
                messages[i] = best.get(i).getValue();
            }
            this.open = open;
        }
    }

    static UItem of(List<Map.Entry<Long, Integer>> best, LongConsumer open) {
        final UItem item = UItem.ofFactory(Podium.class);
        item.object = new Winners(best, open);
        return item;
    }

    @Override
    public Stand createView(Context context, RecyclerListView list, int account, int guid, Theme.ResourcesProvider colors) {
        return new Stand(context, account, colors);
    }

    @Override
    public void bindView(View view, UItem item, boolean divider, UniversalAdapter adapter, UniversalRecyclerView list) {
        ((Stand) view).show((Winners) item.object);
    }

    @Override
    public boolean isClickable() {
        return false;
    }

    /** A list has only one. */
    @Override
    public boolean equals(UItem a, UItem b) {
        return true;
    }

    static final class Stand extends LinearLayout {

        private static final int[] LEFT_TO_RIGHT = {1, 0, 2}, STEP = {64, 44, 30}, FACE = {68, 56, 56};

        private final int account;
        private final Place[] places = new Place[PLACES];

        Stand(Context context, int account, Theme.ResourcesProvider colors) {
            super(context);
            this.account = account;
            setLayoutParams(new RecyclerView.LayoutParams(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            setGravity(Gravity.BOTTOM);
            setPadding(dp(16), dp(8), dp(16), 0);
            for (int place : LEFT_TO_RIGHT) {
                places[place] = new Place(context, place, colors);
                addView(places[place], LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, Gravity.BOTTOM, 4, 0, 4, 0));
            }
        }

        void show(Winners winners) {
            for (int i = 0; i < PLACES; i++) {
                final Place place = places[i];
                place.setVisibility(i < winners.chats.length ? VISIBLE : INVISIBLE);
                if (i >= winners.chats.length) continue;
                final long chat = winners.chats[i];
                ChatFace.show(place.face, account, chat);
                place.name.setText(UserObject.getFirstName(MessagesController.getInstance(account).getUser(chat)));
                place.number.setText(StatRows.number(winners.messages[i]));
                place.setOnClickListener(v -> winners.open.accept(chat));
            }
        }
    }

    private static final class Place extends LinearLayout {

        final BackupImageView face;
        final TextView name, number;

        Place(Context context, int place, Theme.ResourcesProvider colors) {
            super(context);
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER_HORIZONTAL);
            ScaleStateListAnimator.apply(this, .04f, 1.2f);
            face = new BackupImageView(context);
            face.setRoundRadius(dp(Stand.FACE[place] / 2f));
            addView(face, LayoutHelper.createLinear(Stand.FACE[place], Stand.FACE[place]));
            name = StatRows.line(context, 14, Theme.key_windowBackgroundWhiteBlackText, colors);
            name.setTypeface(AndroidUtilities.bold());
            addView(name, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 6, 0, 0));
            number = StatRows.line(context, 13, Theme.key_windowBackgroundWhiteGrayText2, colors);
            addView(number, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 1, 0, 6));
            final TextView step = StatRows.line(context, 18, Theme.key_windowBackgroundWhiteBlueHeader, colors);
            step.setTypeface(AndroidUtilities.bold());
            step.setText(String.valueOf(place + 1));
            final float strength = .24f - .07f * place;
            ThemeBind.fillBackground(step, Theme.createRoundRectDrawable(dp(12), 0, Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhiteBlueHeader, colors), strength)),
                    ThemeBind.multAlpha(Theme.key_windowBackgroundWhiteBlueHeader, strength), colors);
            addView(step, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, Stand.STEP[place]));
        }
    }
}
