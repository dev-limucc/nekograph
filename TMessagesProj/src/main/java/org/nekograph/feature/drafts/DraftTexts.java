package org.nekograph.feature.drafts;

import android.text.Editable;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.nekograph.core.RichText;
import org.nekograph.core.Setting;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.EditTextCaption;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Texts to write once and use in any chat. */
public final class DraftTexts {

    public static final Setting store = Setting.text("draft_texts", R.string.NekoDrafts, "").when(() -> false).keep();

    private DraftTexts() {
    }

    static List<DraftText> load() {
        final List<DraftText> list = new ArrayList<>();
        final String saved = store.getText(UserConfig.selectedAccount);
        if (saved.isEmpty()) return list;
        try {
            final JSONArray all = new JSONArray(saved);
            for (int i = 0; i < all.length(); i++) {
                final JSONObject o = all.getJSONObject(i);
                final DraftText d = new DraftText();
                d.title = o.getString("title");
                d.body = RichText.load(o);
                list.add(d);
            }
        } catch (JSONException | IllegalArgumentException e) {
            FileLog.e(e);
        }
        return list;
    }

    static void save(List<DraftText> list) {
        final JSONArray all = new JSONArray();
        try {
            for (DraftText d : list) all.put(d.body.save().put("title", d.title));
        } catch (JSONException e) {
            FileLog.e(e);
        }
        store.setText(UserConfig.selectedAccount, all.toString());
    }

    static boolean matches(DraftText d, String query) {
        return (d.title + "\n" + d.body.text).toLowerCase(Locale.getDefault()).contains(query);
    }

    /** At the cursor, in the place of what is selected. */
    static void insert(ChatActivity chat, DraftText d) {
        final EditTextCaption field = chat.getChatActivityEnterView() == null ? null : chat.getChatActivityEnterView().getEditField();
        if (field == null) return;
        final Editable text = field.getText();
        final int start = Math.max(0, field.getSelectionStart()), end = Math.max(0, field.getSelectionEnd()), from = Math.min(start, end);
        text.replace(from, Math.max(start, end), d.body.show(field.getPaint()));
        if (from > 0 && !Character.isWhitespace(text.charAt(from - 1))) text.insert(from, " ");
    }
}
