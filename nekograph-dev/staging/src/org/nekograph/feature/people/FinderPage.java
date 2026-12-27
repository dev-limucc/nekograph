package org.nekograph.feature.people;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.nekograph.design.ScrollPage;
import org.nekograph.design.TextPrompt;
import org.nekograph.feature.select.PeopleActions;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_account;
import org.telegram.ui.ActionBar.SimpleActionBarMenu;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.ProfileActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.function.Consumer;
import java.util.function.LongConsumer;

/** Finds an account by its username, its phone number or, when this phone knows it, its number. */
public final class FinderPage extends ScrollPage {

    private static final int TO_CHAT = 1, TO_EDITORS = 2, SHORTEST = 5, LONGEST = 32;

    private EditTextBoldCursor field;
    private TextView status;
    private int request;
    private final Runnable check = this::check;

    @Override
    protected CharSequence pageTitle() {
        return getString(R.string.NekoFinder);
    }

    @Override
    protected void onMenu(int id) {
        if (id == TO_CHAT) findUser(user -> PeopleActions.addToChat(this, new ArrayList<>(Collections.singleton(user)), () -> { }));
        else if (id == TO_EDITORS) findUser(user -> PeopleActions.addToEditors(this, user));
    }

    @Override
    protected void fillMenu(SimpleActionBarMenu menu) {
        menu.addItem(TO_EDITORS, R.drawable.msg_admin_add).setContentDescription(getString(R.string.NekoAddToEditors));
        menu.addItem(TO_CHAT, R.drawable.msg_addcontact).setContentDescription(getString(R.string.NekoAddToChat));
    }

    @Override
    protected void fillBox(Context context) {
        final FrameLayout frame = new FrameLayout(context);
        field = TextPrompt.field(this, frame, getString(R.string.NekoFinderHint), TextPrompt.ADDRESS);
        box.addView(frame, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 84));
        status = new TextView(context);
        status.setTag(RecyclerListView.TAG_NOT_SECTION);
        status.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        box.addView(status, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 12, 10, 12, 0));
        final TextInfoPrivacyCell info = new TextInfoPrivacyCell(context, 12, resourceProvider);
        info.setText(getString(R.string.NekoFinderInfo));
        box.addView(info, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        addButton(R.drawable.msg_arrow_forward, R.string.Next, v -> find(this::open));
        say(0, false);
        field.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                AndroidUtilities.cancelRunOnUIThread(check);
                getConnectionsManager().cancelRequest(request, true);
                final int wrong = wrong(text());
                say(wrong, wrong != 0);
                if (wrong != 0 || text().isEmpty() || isNumber(text())) return;
                say(R.string.UsernameChecking, false);
                AndroidUtilities.runOnUIThread(check, 300);
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        field.requestFocus();
        AndroidUtilities.showKeyboard(field);
    }

    @Override
    public void onFragmentDestroy() {
        AndroidUtilities.cancelRunOnUIThread(check);
        super.onFragmentDestroy();
    }

    private String text() {
        final String s = field.getText().toString().trim();
        return s.startsWith("@") ? s.substring(1) : s.startsWith("+") ? s.replaceAll("[^0-9]", "") : s;
    }

    private static boolean isNumber(String s) {
        return !s.isEmpty() && s.chars().allMatch(Character::isDigit);
    }

    /** What is wrong with a username, 0 for nothing. */
    private static int wrong(String s) {
        if (s.isEmpty() || isNumber(s)) return 0;
        if (Character.isDigit(s.charAt(0))) return R.string.UsernameInvalidStartNumber;
        if (!s.matches("[A-Za-z0-9_]*") || s.startsWith("_") || s.endsWith("_")) return R.string.UsernameInvalid;
        return s.length() < SHORTEST ? R.string.UsernameInvalidShort : s.length() > LONGEST ? R.string.UsernameInvalidLong : 0;
    }

    private void say(int text, boolean bad) {
        status.setVisibility(text == 0 ? View.GONE : View.VISIBLE);
        status.setText(text == 0 ? "" : getString(text));
        ThemeBind.textColor(status, bad ? Theme.key_text_RedRegular : text == R.string.NekoFinderFound ? Theme.key_windowBackgroundWhiteGreenText : Theme.key_windowBackgroundWhiteGrayText8, resourceProvider);
    }

    private void check() {
        final TL_account.checkUsername req = new TL_account.checkUsername();
        req.username = text();
        request = getConnectionsManager().sendRequest(req, (answer, error) -> AndroidUtilities.runOnUIThread(() -> {
            if (!req.username.equals(text())) return;
            // a name for sale belongs to nobody
            final boolean free = answer instanceof TLRPC.TL_boolTrue || error != null && "USERNAME_PURCHASE_AVAILABLE".equals(error.text);
            say(free ? R.string.NekoFinderNothing : R.string.NekoFinderFound, free);
        }));
    }

    private void find(LongConsumer found) {
        final String text = text();
        if (text.isEmpty() || wrong(text) != 0) {
            AndroidUtilities.shakeViewSpring((View) field.getParent());
            return;
        }
        if (isNumber(text)) {
            final long id = Utilities.parseLong(text);
            if (getMessagesController().getUser(id) != null || getMessagesController().getChat(id) != null) {
                found.accept(getMessagesController().getUser(id) != null ? id : -id);
                return;
            }
        }
        say(R.string.UsernameChecking, false);
        getMessagesController().getUserNameResolver().resolve(text, id -> {
            final boolean nothing = id == null || id == 0 || id == Long.MAX_VALUE;
            say(nothing ? R.string.NekoFinderNothing : R.string.NekoFinderFound, nothing);
            if (!nothing) found.accept(id);
        });
    }

    private void findUser(Consumer<TLRPC.User> found) {
        find(id -> {
            final TLRPC.User user = getMessagesController().getUser(id);
            if (user == null) say(R.string.NekoFinderNothing, true);
            else found.accept(user);
        });
    }

    private void open(long id) {
        presentFragment(id > 0 ? ProfileActivity.of(id) : ChatActivity.of(id));
    }
}
