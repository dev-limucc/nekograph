package org.nekograph.feature.input;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.os.SystemClock;
import android.text.Layout;
import android.text.TextPaint;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.nekograph.Proof;
import org.nekograph.core.Section;
import org.nekograph.core.Setting;
import org.nekograph.core.SettingsRegistry;
import org.nekograph.settings.NekoSettingsActivity;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.tlgen.*;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.SimpleTextView;
import org.telegram.ui.Cells.Messages.ChatItemType;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.LaunchActivity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** What another alphabet makes longer: edited messages and captions, very long texts, and the names of the settings in their rows. */
public final class Uzbek2Test {

    /** The narrowest screen on which every name has to fit, and a height on which every row is there. */
    private static final int WIDTH = 393, HEIGHT = 12_000;
    private static final int PASTED = 20_000, LONGEST_MS = 2_000;

    private Uzbek2Test() {
    }

    /** n = the choice for the letters of the app */
    public static String run(int account, String what, int n) {
        switch (what) {
            case "edit": return edit(account);
            case "names": return names(n);
            default: return pasted();
        }
    }

    /** A text without a space is one word or one address for the patterns. */
    private static String pasted() {
        return new Proof("pasted").then(0, () -> {
            UzbekText.typed.set(UzbekText.CYRILLIC);
            for (String part : new String[]{"1.", "salom", "QmFzZTY0.eyJhbGci", "salom.a", "o'"}) {
                final String text = repeated(part, PASTED);
                final long start = SystemClock.uptimeMillis();
                UzbekText.outgoing(text);
                final long took = SystemClock.uptimeMillis() - start;
                Proof.that(took < LONGEST_MS, PASTED + " letters like " + part + part + " do not hold the app up", took + " ms");
            }
            UzbekText.typed.set(0);
        }).run();
    }

    private static String repeated(String part, int letters) {
        return new String(new char[letters / part.length() + 1]).replace("\0", part).substring(0, letters);
    }

    /** In Latin a Cyrillic text needs more letters, and an edited one cannot become two messages. */
    private static String edit(int account) {
        final ChatActivity chat = Proof.chat();
        final List<MessageObject> texts = new ArrayList<>(), files = new ArrayList<>();
        for (MessageObject m : chat.messages) if (m.contentType == ChatItemType.MESSAGE && m.getId() > 0) (m.getDocument() == null ? texts : files).add(m);
        final MessagesController limits = MessagesController.getInstance(account);
        final String message = repeated("шаҳарча, ", limits.getMaxMessageLength() - 1) + "!", caption = repeated("шаҳарча, ", limits.getCaptionMaxLengthLimit() - 1) + "!";
        final Proof proof = new Proof("edit").then(0, () -> UzbekText.typed.set(UzbekText.LATIN));
        edit(proof, account, texts.get(0), message, message, "the longest message is edited as it was typed");
        edit(proof, account, texts.get(1), "Яхши шаҳар", "Yaxshi shahar", "an ordinary one in Latin");
        edit(proof, account, files.get(0), caption, caption, "the longest caption is edited as it was typed");
        edit(proof, account, files.get(1), "Яхши шаҳар", "Yaxshi shahar", "an ordinary caption in Latin");
        return proof.then(0, () -> UzbekText.typed.set(0)).run();
    }

    /** The old text comes into the field a moment after the start. */
    private static void edit(Proof proof, int account, MessageObject message, String typed, String wanted, String claim) {
        proof.then(400, () -> {
            Proof.forget(account, TLMethod_messages_editMessage.class);
            Proof.chat().startEditingMessageObject(message);
        }).then(800, () -> {
            Proof.chat().getChatActivityEnterView().setFieldText(typed);
            Proof.chat().getChatActivityEnterView().doneEditingMessage();
        }).until(3000, () -> Proof.asked(account, TLMethod_messages_editMessage.class) != null).then(0, () -> {
            final Map.Entry<Integer, TLMethod_messages_editMessage> asked = Proof.asked(account, TLMethod_messages_editMessage.class);
            final String sent = asked == null ? "" : asked.getValue().message;
            Proof.that(wanted.equals(sent), claim, sent.length() + " letters, " + sent.substring(0, Math.min(40, sent.length())));
        });
    }

    /** Every page of the settings as {@link #WIDTH} dp show it. */
    private static String names(int letters) {
        return new Proof("names").then(0, () -> {
            final int before = UzbekScreen.letters.get(), screen = AndroidUtilities.displaySize.x;
            final List<String> cut = new ArrayList<>();
            String first = "";
            int all = 0;
            UzbekScreen.letters.set(letters);
            AndroidUtilities.displaySize.x = dp(WIDTH);
            try {
                first = getString(SettingsRegistry.sections().get(0).title);
                all += page(null, cut);
                for (Section section : SettingsRegistry.sections()) if (!section.isEmpty() && !section.inline && !section.direct) all += page(section, cut);
            } finally {
                AndroidUtilities.displaySize.x = screen;
                UzbekScreen.letters.set(before);
            }
            Proof.that(all > 150 && cut.isEmpty(), "letters " + letters + ": \"" + first + "\" and " + all + " names in all, none is cut off", cut);
        }).run();
    }

    private static int page(Section section, List<String> cut) {
        final BaseFragment top = LaunchActivity.getLastFragment();
        final Set<String> names = new HashSet<>();
        for (Section one : SettingsRegistry.sections()) {
            names.add(getString(one.title));
            for (Section.Group group : one.groups) for (Setting setting : group.settings) names.add(getString(setting.title));
        }
        final NekoSettingsActivity page = new NekoSettingsActivity(section, null);
        page.setParentLayout(top.getParentLayout());
        final View view = page.createView(top.getContext());
        view.measure(View.MeasureSpec.makeMeasureSpec(dp(WIDTH), View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(dp(HEIGHT), View.MeasureSpec.EXACTLY));
        view.layout(0, 0, view.getMeasuredWidth(), view.getMeasuredHeight());
        return look(page.listView, names, cut);
    }

    /** @return how many names stand there */
    private static int look(View view, Set<String> names, List<String> cut) {
        int found = 0;
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++) found += look(((ViewGroup) view).getChildAt(i), names, cut);
        final CharSequence text = view instanceof TextView ? ((TextView) view).getText() : view instanceof SimpleTextView ? ((SimpleTextView) view).getText() : null;
        if (text == null || view.getVisibility() != View.VISIBLE || !names.contains(text.toString())) return found;
        final TextPaint paint = view instanceof TextView ? ((TextView) view).getPaint() : ((SimpleTextView) view).getPaint();
        final float missing = Layout.getDesiredWidth(text, paint) - (view.getWidth() - view.getPaddingLeft() - view.getPaddingRight());
        if (missing > 1) cut.add(text + " " + Math.round(missing / AndroidUtilities.density) + " dp");
        return found + 1;
    }
}
