package org.nekograph.design;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.Cells.EditEmojiTextCell;
import org.telegram.ui.Components.EditTextEmoji;
import org.telegram.ui.Components.EmojiView;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.SizeNotifierFrameLayout;

import java.util.ArrayList;
import java.util.List;

/** A page to write text with emoji and styles. It asks before changes are lost. */
public abstract class TextPage extends ScrollPage {

    protected static final int TEXT_MAX = 4096;
    private static final int DONE = 1;

    private final List<EditEmojiTextCell> fields = new ArrayList<>();
    private SizeNotifierFrameLayout root;
    private boolean changed;

    /** Calls {@link #field} for each field. */
    protected abstract void addFields();

    protected abstract void store();

    protected boolean mayBeEmpty() {
        return false;
    }

    /** lines: several lines, with styles. */
    protected final EditEmojiTextCell field(int hint, boolean lines, int max, CharSequence old) {
        final EditEmojiTextCell cell = new EditEmojiTextCell(getContext(), root, getString(hint), lines, max, EditTextEmoji.STYLE_GIFT, resourceProvider) {
            @Override
            protected boolean keepsLines() {
                return lines;
            }

            @Override
            protected void onTextChanged(CharSequence now) {
                changed = true;
            }

            @Override
            protected void onFocusChanged(boolean focused) {
                for (EditEmojiTextCell other : fields) if (focused && other != this) other.editTextEmoji.hidePopup(false);
            }
        };
        cell.setAllowEntities(lines);
        if (lines) cell.editTextEmoji.getEditText().setRawInputType(cell.editTextEmoji.getEditText().getInputType() | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        cell.setShowLimitWhenNear(50);
        cell.setText(old);
        if (!fields.isEmpty()) fields.get(fields.size() - 1).setDivider(true);
        fields.add(cell);
        box.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        return cell;
    }

    @Override
    public void onInsets(int left, int top, int right, int bottom) {
        fragmentView.requestLayout();
    }

    @Override
    protected void fillMenu(SimpleActionBarMenu menu) {
        simpleActionBar.createDoneButton(DONE, getString(R.string.Save));
    }

    @Override
    protected void onMenu(int id) {
        if (id == DONE) save();
    }

    @Override
    protected void leave() {
        if (canLeave()) finishFragment();
    }

    @Override
    protected FrameLayout createRoot(Context context) {
        return root = new SizeNotifierFrameLayout(context) {
            @Override
            public void addView(View child) {
                if (child instanceof EmojiView) addView(child, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.BOTTOM));
                else super.addView(child);
            }

            @Override
            protected void onMeasure(int width, int height) {
                int emoji = 0;
                for (EditEmojiTextCell cell : fields) emoji = Math.max(emoji, cell.editTextEmoji.getEmojiPadding());
                box.setPadding(box.getPaddingLeft(), box.getPaddingTop(), box.getPaddingRight(), dp(12) + emoji);
                super.onMeasure(width, height);
            }

            @Override
            protected void onLayout(boolean changed, int l, int t, int r, int b) {
                super.onLayout(changed, l, t, r, b);
                for (int i = 0; i < getChildCount(); i++) {
                    if (getChildAt(i) instanceof EmojiView) getChildAt(i).offsetTopAndBottom(measureKeyboardHeight());
                }
            }
        };
    }

    @Override
    protected void fillBox(Context context) {
        fields.clear();
        addFields();
    }

    private void save() {
        for (EditEmojiTextCell cell : fields) {
            if (!cell.validate() || !mayBeEmpty() && TextUtils.getTrimmedLength(cell.getText()) == 0) {
                AndroidUtilities.shakeViewSpring(cell, 4);
                return;
            }
        }
        store();
        finishFragment();
    }

    private boolean canLeave() {
        if (changed) Ask.confirm(this, getString(R.string.NekoDraftDiscard), getString(R.string.NekoDraftDiscardInfo), getString(R.string.PassportDiscard), true, this::finishFragment);
        return !changed;
    }

    @Override
    public boolean onBackPressed(boolean invoked) {
        for (EditEmojiTextCell cell : fields) {
            if (cell.editTextEmoji.isPopupShowing()) {
                if (invoked) cell.editTextEmoji.hidePopup(true);
                return false;
            }
        }
        return !changed || invoked && canLeave();
    }

    @Override
    public void onResume() {
        super.onResume();
        AndroidUtilities.requestAdjustResize(getParentActivity(), classGuid);
        for (EditEmojiTextCell cell : fields) cell.editTextEmoji.onResume();
    }

    @Override
    public void onPause() {
        super.onPause();
        for (EditEmojiTextCell cell : fields) cell.editTextEmoji.onPause();
    }

    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
        for (EditEmojiTextCell cell : fields) cell.editTextEmoji.onDestroy();
    }
}
