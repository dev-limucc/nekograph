package org.nekograph.feature.chatbar;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.annotation.SuppressLint;
import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.nekograph.design.ChatFace;
import org.nekograph.design.Hint;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Cells.HintDialogCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.blur3.BlurredBackgroundDrawableViewFactory;
import org.telegram.ui.Components.blur3.drawable.BlurredBackgroundDrawable;
import org.telegram.ui.Components.blur3.drawable.color.BlurredBackgroundColorProvider;
import org.telegram.ui.Components.blur3.drawable.color.impl.BlurredBackgroundProviderImpl;
import org.telegram.ui.Components.chat.buttons.ChatActivityBlurredRoundButton;

import java.util.ArrayList;
import java.util.List;

/** A round button at one side of the chat and the row of avatars it opens. */
@SuppressLint("ViewConstructor")
final class ChatBar extends FrameLayout {

    interface Owner {
        List<Long> chats();

        boolean isPinned(long id);

        void onOpen(ChatBar bar, boolean open);

        void onTap(long id);

        void onHold(long id);

        void onButtonHold(View button);
    }

    private static final int ROOM = 42, TIME = 200, CELL_W = 80, CELL_H = 86;

    private final Owner owner;
    private final boolean left;
    private final int height = ChatBars.height.get();
    private final Theme.ResourcesProvider colors;
    private final BlurredBackgroundDrawableViewFactory glass;
    private final View button, arrow;
    private FrameLayout panel;
    private BlurredBackgroundDrawable back;
    private RecyclerListView list;
    private List<Long> chats = new ArrayList<>();
    private boolean open, away;

    /** look: the colours of the round buttons at the bottom of the chat, so of the input bar */
    ChatBar(Context context, boolean left, int name, Theme.ResourcesProvider colors, BlurredBackgroundDrawableViewFactory glass, BlurredBackgroundColorProvider look, Owner owner) {
        super(context);
        this.owner = owner;
        this.left = left;
        this.colors = colors;
        this.glass = glass;
        final ChatActivityBlurredRoundButton round = ChatActivityBlurredRoundButton.create(context, glass, look, colors);
        round.setIcon(R.drawable.msg_arrowright);
        round.setContentDescription(getString(name));
        round.setOnClickListener(v -> setOpen(!open, true));
        round.setOnLongClickListener(v -> {
            owner.onButtonHold(v);
            return true;
        });
        button = round;
        arrow = round.getChildAt(0);
        arrow.setRotation(turn());
        addView(button, LayoutHelper.createFrame(48, 48, Gravity.TOP | (left ? Gravity.LEFT : Gravity.RIGHT)));
    }

    private Hint hint() {
        return left ? Hint.MEMBERS : Hint.RECENT;
    }

    void explain(BaseFragment page) {
        hint().point(page, button, true);
    }

    /** The arrow points to where the bar goes next. */
    private int turn() {
        return left == open ? 180 : 0;
    }

    boolean isOpen() {
        return open;
    }

    float openness() {
        return panel == null ? 0 : panel.getAlpha();
    }

    void setOpen(boolean open, boolean animated) {
        if (this.open == open) return;
        this.open = open;
        if (open && panel == null) build();
        if (open) {
            hint().done();
            refresh();
            panel.setVisibility(VISIBLE);
        }
        panel.setPivotX(left ? dp(10) : getMeasuredWidth() - dp(58));
        panel.setPivotY(dp(10));
        arrow.animate().rotation(turn()).setDuration(animated ? TIME : 0).start();
        panel.animate().alpha(open ? 1 : 0).scaleX(open ? 1 : .2f).scaleY(open ? 1 : .5f).setDuration(animated ? TIME : 0)
                .setUpdateListener(a -> owner.onOpen(this, this.open))
                .withEndAction(() -> {
                    if (!this.open) panel.setVisibility(GONE);
                    owner.onOpen(this, this.open);
                }).start();
        owner.onOpen(this, open);
    }

    /** Out of the way while the other bar is open. */
    void setAway(boolean away) {
        if (this.away == away) return;
        this.away = away;
        button.setEnabled(!away);
        if (!away) button.setVisibility(VISIBLE);
        button.animate().alpha(away ? 0 : 1).setDuration(TIME).withEndAction(() -> button.setVisibility(this.away ? GONE : VISIBLE)).start();
    }

    private void build() {
        final Context context = getContext();
        panel = new FrameLayout(context);
        back = glass.create(panel, BlurredBackgroundProviderImpl.topPanelChatActivity(colors)).setRadius(dp(18)).setPadding(dp(7));
        panel.setBackground(back);
        panel.setPadding(dp(7), dp(7), dp(7), dp(7));
        panel.setClipToPadding(true);
        panel.setAlpha(0);
        panel.setScaleX(.2f);
        panel.setScaleY(.5f);
        list = new RecyclerListView(context, colors);
        list.setItemAnimator(null);
        list.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false));
        list.setAdapter(new Adapter());
        // both come a moment after the finger: the list may be another one by then
        list.setOnItemClickListener((v, position) -> owner.onTap(((Item) v).id));
        list.setOnItemLongClickListener((v, position) -> {
            owner.onHold(((Item) v).id);
            return true;
        });
        panel.addView(list, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, height));
        final TextView empty = new TextView(context);
        empty.setText(getString(R.string.NekoListEmpty));
        empty.setTextSize(18);
        empty.setGravity(Gravity.CENTER);
        ThemeBind.textColor(empty, Theme.key_chat_messagePanelText, colors);
        panel.addView(empty, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        list.setEmptyView(empty);
        addView(panel, 0, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, height + 14, Gravity.TOP, left ? ROOM : 0, 0, left ? 0 : ROOM, 0));
    }

    void refresh() {
        if (!open) return;
        chats = owner.chats();
        list.getAdapter().notifyDataSetChanged();
    }

    void update(int mask) {
        if (!open) return;
        for (int i = 0; i < list.getChildCount(); i++) {
            ((Item) list.getChildAt(i)).cell.update(mask);
        }
    }

    void updateColors() {
        if (back != null) back.updateColors();
    }

    /** The official avatar cell, scaled to the height of the bar. */
    private final class Item extends FrameLayout implements Theme.Colorable {

        final HintDialogCell cell;
        private final View pin;
        private long id;

        Item(Context context) {
            super(context);
            final float scale = height / 100f;
            cell = new HintDialogCell(context, false, colors);
            cell.setPivotX(0);
            cell.setPivotY(0);
            cell.setScaleX(scale);
            cell.setScaleY(scale);
            addView(cell, LayoutHelper.createFrame(CELL_W, CELL_H));
            // two lines have to fit under the picture
            cell.nameTextView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10);
            cell.nameTextView.setIncludeFontPadding(false);
            cell.nameTextView.setLines(2);
            ((MarginLayoutParams) cell.nameTextView.getLayoutParams()).topMargin = dp(62);
            pin = new View(context);
            pin.setBackground(Theme.createCircleDrawableWithIcon(dp(18), R.drawable.list_pin));
            updateColors();
            pin.setPivotX(0);
            pin.setPivotY(0);
            pin.setScaleX(scale);
            pin.setScaleY(scale);
            addView(pin, LayoutHelper.createFrame(18, 18, Gravity.LEFT | Gravity.TOP, 11 * scale, 45 * scale, 0, 0));
        }

        @Override
        public void updateColors() {
            Theme.setCombinedDrawableColor(pin.getBackground(), Theme.getColor(Theme.key_chats_unreadCounterMuted, colors), false);
            Theme.setCombinedDrawableColor(pin.getBackground(), Theme.getColor(Theme.key_chats_unreadCounterText, colors), true);
        }

        @Override
        protected void onMeasure(int w, int h) {
            super.onMeasure(MeasureSpec.makeMeasureSpec(dp(CELL_W), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(dp(CELL_H), MeasureSpec.EXACTLY));
            setMeasuredDimension(dp(.8f * height), dp(height));
        }
    }

    private final class Adapter extends RecyclerListView.SelectionAdapter {

        Adapter() {
            // a view stays with its chat when the list changes under the finger
            setHasStableIds(true);
        }

        @Override
        public long getItemId(int position) {
            return chats.get(position);
        }

        @Override
        public int getItemCount() {
            return chats.size();
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            return true;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            return new RecyclerListView.Holder(new Item(parent.getContext()));
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            final Item item = (Item) holder.itemView;
            final long id = item.id = chats.get(position);
            final int account = UserConfig.selectedAccount;
            final MessagesController controller = MessagesController.getInstance(account);
            final boolean secret = DialogObject.isEncryptedDialog(id);
            item.cell.counterView.setColors(Theme.key_chats_unreadCounterText, controller.isDialogMuted(id, 0) ? Theme.key_chats_unreadCounterMuted : Theme.key_chats_unreadCounter);
            item.cell.setDialog(id, true, ChatFace.name(account, id));
            if (secret || ChatFace.isSaved(account, id)) ChatFace.show(item.cell.imageView, account, id);
            ThemeBind.textColor(item.cell.nameTextView, secret ? Theme.key_chats_secretName : Theme.key_chat_messagePanelText, colors);
            item.pin.setVisibility(owner.isPinned(id) ? VISIBLE : GONE);
        }
    }
}
