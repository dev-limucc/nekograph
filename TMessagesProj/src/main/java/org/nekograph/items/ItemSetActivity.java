package org.nekograph.items;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.PorterDuff;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import org.nekograph.design.Ask;
import org.nekograph.design.ListPage;
import org.nekograph.design.RowDrag;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.Switch;

import java.util.List;

/** Editor of an {@link ItemSet}: hold or use the handle to move, tap to show or hide. Every change is saved at once. */
public final class ItemSetActivity extends ListPage {

    private static final int RESET = 1, HELP = 0, ZONE = 1, ITEM = 2, SWITCH = 3;
    /** Where the text of a row starts, as in the settings. */
    private static final int TEXT = 71;

    private final ItemSet set;
    /** Position of the first entry. Before it are the help text, in some sets a switch, and the title of the first zone. */
    private final int first;
    private List<ItemSet.Row> rows;
    private ItemTouchHelper touch;

    public ItemSetActivity(ItemSet set) {
        this.set = set;
        first = set.extra == null ? 2 : 3;
    }

    @Override
    public boolean onFragmentCreate() {
        rows = set.copy();
        return super.onFragmentCreate();
    }

    @Override
    protected CharSequence pageTitle() {
        return getString(set.setting.title);
    }

    @Override
    protected void fillMenu(SimpleActionBarMenu menu) {
        menu.addItem(RESET, R.drawable.msg_reset).setContentDescription(getString(R.string.Reset));
    }

    @Override
    @SuppressLint("NotifyDataSetChanged")
    protected void onMenu(int id) {
        if (id != RESET) return;
        Ask.confirm(this, getString(R.string.NekoReset), getString(R.string.NekoItemsReset), getString(R.string.Reset), true, () -> {
            set.setting.reset(currentAccount);
            if (set.extra != null) set.extra.reset(currentAccount);
            rows = set.copy();
            list.getAdapter().notifyDataSetChanged();
        });
    }

    @Override
    public View createView(Context context) {
        super.createView(context);
        list.setOnItemLongClickListener((view, position) -> {
            if (position < first) return false;
            touch.startDrag(list.getChildViewHolder(view));
            return true;
        });
        touch = new ItemTouchHelper(new Drag());
        touch.attachToRecyclerView(list);
        return fragmentView;
    }

    private ItemSet.Row row(int position) {
        final int i = position - first;
        return i < 0 || i >= rows.size() ? null : rows.get(i);
    }

    private boolean isItem(int position) {
        final ItemSet.Row row = row(position);
        return row != null && row.item != null;
    }

    @Override
    protected void onRow(View view, int position) {
        if (view instanceof TextCheckCell) {
            set.extra.set(!set.extra.on());
            ((TextCheckCell) view).setChecked(set.extra.on());
            return;
        }
        if (!isItem(position)) return;
        final ItemSet.Row row = row(position);
        if (row.item.isLocked()) {
            BulletinFactory.of(this).createSimpleBulletin(R.raw.info, getString(R.string.NekoItemLocked)).show();
            return;
        }
        row.shown = !row.shown;
        set.save(rows);
        fragmentView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        list.getAdapter().notifyItemChanged(position, true);
    }

    @Override
    protected RecyclerListView.SelectionAdapter createAdapter() {
        return new Adapter();
    }

    private final class Adapter extends RecyclerListView.SelectionAdapter {
        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            return holder.getItemViewType() == SWITCH || holder.getAdapterPosition() >= first;
        }

        @Override
        public int getItemViewType(int position) {
            if (position == 0) return HELP;
            return position == 1 && set.extra != null ? SWITCH : isItem(position) ? ITEM : ZONE;
        }

        @Override
        public int getItemCount() {
            return rows.size() + first;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            if (type == HELP) {
                final TextInfoPrivacyCell help = new TextInfoPrivacyCell(getContext());
                help.setText(getString(R.string.NekoItemsHelp));
                return new RecyclerListView.Holder(help);
            }
            if (type == SWITCH) return new RecyclerListView.Holder(new TextCheckCell(getContext(), resourceProvider));
            final RowView view = new RowView(getContext(), type == ZONE);
            final RecyclerListView.Holder holder = new RecyclerListView.Holder(view);
            view.handle.setOnTouchListener((v, e) -> {
                if (e.getAction() == MotionEvent.ACTION_DOWN && holder.getAdapterPosition() >= first) touch.startDrag(holder);
                return false;
            });
            return holder;
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            if (position == 0) return;
            if (holder.getItemViewType() == SWITCH) {
                ((TextCheckCell) holder.itemView).setTextAndCheck(getString(set.extra.title), set.extra.on(), false);
                return;
            }
            final RowView view = (RowView) holder.itemView;
            if (holder.getItemViewType() == ITEM) {
                view.setItem(row(position), isItem(position + 1), false);
                return;
            }
            int zone = 0;
            for (int i = first; i <= position; i++) {
                if (!isItem(i)) zone++;
            }
            view.setZone(zone);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position, @NonNull List payloads) {
            if (payloads.isEmpty() || holder.getItemViewType() != ITEM) onBindViewHolder(holder, position);
            else ((RowView) holder.itemView).setItem(row(position), isItem(position + 1), true);
        }
    }

    /** An entry in a card, or the title of a zone, which stands between the cards. */
    private final class RowView extends FrameLayout {
        final ImageView handle;
        private final ImageView icon;
        private final TextView title;
        private final Switch toggle;
        private boolean divider;

        RowView(Context context, boolean zone) {
            super(context);
            setWillNotDraw(zone);
            final RecyclerView.LayoutParams place = new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(zone ? 44 : 50));
            if (zone) {
                setTag(RecyclerListView.TAG_NOT_SECTION);
                place.leftMargin = place.rightMargin = dp(12);
            }
            setLayoutParams(place);
            final boolean rtl = LocaleController.isRTL;
            final int start = rtl ? Gravity.RIGHT : Gravity.LEFT, end = rtl ? Gravity.LEFT : Gravity.RIGHT;
            icon = image(context, Theme.key_windowBackgroundWhiteGrayIcon);
            title = new TextView(context);
            title.setSingleLine();
            title.setEllipsize(TextUtils.TruncateAt.END);
            title.setGravity(Gravity.CENTER_VERTICAL | start);
            title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, zone ? 14 : 16);
            ThemeBind.textColor(title, zone ? Theme.key_windowBackgroundWhiteBlueHeader : Theme.key_windowBackgroundWhiteBlackText, getResourceProvider());
            if (zone) title.setTypeface(AndroidUtilities.bold());
            handle = image(context, Theme.key_stickers_menu);
            handle.setImageResource(R.drawable.list_reorder);
            handle.setContentDescription(getString(R.string.NekoItemMove));
            toggle = zone ? null : new Switch(context, resourceProvider);
            if (toggle != null) {
                toggle.setColors(Theme.key_switchTrack, Theme.key_switchTrackChecked, Theme.key_windowBackgroundWhite, Theme.key_windowBackgroundWhite);
                addView(icon, LayoutHelper.createFrame(24, 24, Gravity.CENTER_VERTICAL | start, 21, 0, 21, 0));
                addView(toggle, LayoutHelper.createFrame(37, 20, Gravity.CENTER_VERTICAL | end, 60, 0, 60, 0));
            }
            final int side = zone ? 21 : TEXT, other = zone ? 56 : 108;
            addView(title, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, Gravity.CENTER_VERTICAL, rtl ? other : side, 0, rtl ? side : other, 0));
            addView(handle, LayoutHelper.createFrame(48, 48, Gravity.CENTER_VERTICAL | end, 6, 0, 6, 0));
        }

        private ImageView image(Context context, int color) {
            final ImageView v = new ImageView(context);
            v.setScaleType(ImageView.ScaleType.CENTER);
            ThemeBind.colorFilter(v, color, getResourceProvider(), PorterDuff.Mode.SRC_IN);
            return v;
        }

        void setZone(int zone) {
            title.setText(zone == 0 && set.firstMax > 0 ? formatString(R.string.NekoZoneMax, getString(set.zones[0]), set.firstMax) : getString(set.zones[zone]));
            handle.setVisibility(zone == 0 ? GONE : VISIBLE);
        }

        void setItem(ItemSet.Row row, boolean divider, boolean animated) {
            this.divider = divider;
            invalidate();
            title.setText(ItemSet.label(row.item));
            icon.setImageResource(row.item.icon);
            toggle.setChecked(row.shown, animated);
            toggle.setVisibility(row.item.isLocked() ? GONE : VISIBLE);
            final float alpha = row.shown ? 1f : .45f;
            for (View v : new View[]{title, icon}) {
                v.animate().cancel();
                if (animated) v.animate().alpha(alpha).setDuration(180).start();
                else v.setAlpha(alpha);
            }
            setContentDescription(title.getText() + ", " + getString(row.shown ? R.string.NotificationsOn : R.string.NotificationsOff));
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            if (divider) canvas.drawLine(LocaleController.isRTL ? 0 : dp(TEXT), getHeight() - 1, getWidth() - (LocaleController.isRTL ? dp(TEXT) : 0), getHeight() - 1, Theme.dividerPaint);
        }
    }

    private final class Drag extends RowDrag {

        Drag() {
            super(ItemSetActivity.this.list);
        }

        @Override
        public boolean isLongPressDragEnabled() {
            return false;
        }

        @Override
        protected boolean canMove(int position) {
            return position >= first;
        }

        @Override
        protected boolean move(int from, int to) {
            final int a = from - first, b = to - first;
            // two zone titles never pass each other
            if (rows.get(a).item == null) {
                for (int i = Math.min(a, b); i <= Math.max(a, b); i++) {
                    if (i != a && rows.get(i).item == null) return false;
                }
            }
            rows.add(b, rows.remove(a));
            return true;
        }

        @Override
        @SuppressLint("NotifyDataSetChanged")
        protected void dropped() {
            set.save(rows);
            // the last row of a card has no line under it
            list.post(() -> list.getAdapter().notifyDataSetChanged());
        }
    }
}
